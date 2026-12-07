package com.zeronet.mobile.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Test
import java.net.URI

class UpdateReleasePolicyTest {
    private val canonical = "https://github.com/ZeroNetTeam/ZeroNet-Mobile"
    private val apk = "ZeroNet-Android-arm64-v8a.apk"
    private val asset = "$canonical/releases/download/v0.4.2/$apk"

    @Test fun publishedMobileReleasesAreTheOnlyInitialSource() {
        assertEquals("https://api.github.com/repos/ZeroNetTeam/ZeroNet-Mobile/releases/latest", UpdateReleasePolicy.LATEST_API)
        assertEquals("0.4.2", UpdateReleasePolicy.version("v0.4.2"))
        assertEquals("$canonical/releases/tag/v0.4.2", UpdateReleasePolicy.page("v0.4.2"))
        assertEquals(asset, UpdateReleasePolicy.asset("v0.4.2", apk, asset))
        val sums = "$canonical/releases/download/v0.4.2/SHA256SUMS.txt"
        assertEquals(sums, UpdateReleasePolicy.asset("v0.4.2", "SHA256SUMS.txt", sums))
        assertNull(UpdateReleasePolicy.asset("v0.4.2", apk, asset.replace("ZeroNetTeam/ZeroNet-Mobile", "zeghostwriter/ZeroNet")))
        assertNull(UpdateReleasePolicy.asset("v0.4.2", apk, asset.replace("v0.4.2", "v0.4.1")))
        assertNull(UpdateReleasePolicy.asset("v0.4.2", apk, "$asset?next=other"))
        for (bad in listOf("nightly", "v0.4.2-beta", "v0.4.2/../../x", "v0.004.2", "v0.4000.2")) {
            assertNull(UpdateReleasePolicy.version(bad))
        }
    }

    @Test fun githubAssetRedirectsStayHttpsAndOnTheExpectedHosts() {
        val cdn = "https://release-assets.githubusercontent.com/path?signature=fixture"
        assertEquals(cdn, UpdateReleasePolicy.redirect(URI(asset), cdn)?.toString())
        assertEquals(
            "$canonical/releases/download/v0.4.2/SHA256SUMS.txt",
            UpdateReleasePolicy.redirect(URI(asset), "SHA256SUMS.txt")?.toString(),
        )
        for (bad in listOf(
            "http://release-assets.githubusercontent.com/path",
            "https://release-assets.githubusercontent.com.attacker.invalid/path",
            "https://alice@release-assets.githubusercontent.com/path",
            "https://release-assets.githubusercontent.com:7443/path",
            "//attacker.invalid/a", "#fragment", "file:///sdcard/another.apk",
        )) assertNull(bad, UpdateReleasePolicy.redirect(URI(asset), bad))
        assertNull(UpdateReleasePolicy.redirect(URI(UpdateReleasePolicy.LATEST_API), cdn))
        assertNull(UpdateReleasePolicy.redirect(URI(UpdateReleasePolicy.LATEST_API), "/repos/example/other/releases/latest"))
    }

    @Test fun sizesAndPackagedIdentityMustMatchBeforeSigningComparison() {
        assertEquals(25_000_000L, UpdateReleasePolicy.apkSize(25_000_000))
        assertNull(UpdateReleasePolicy.apkSize(0))
        assertNull(UpdateReleasePolicy.apkSize(UpdateReleasePolicy.MAX_APK_BYTES + 1))
        val expected = "com.zeronet.mobile"
        assertTrue(UpdateReleasePolicy.validApkIdentity(expected, expected, "0.4.2", "0.4.2", 4002, 4001))
        assertFalse(UpdateReleasePolicy.validApkIdentity("$expected.alt", expected, "0.4.2", "0.4.2", 4002, 4001))
        assertFalse(UpdateReleasePolicy.validApkIdentity(expected, expected, "0.4.1", "0.4.2", 4002, 4001))
        assertFalse(UpdateReleasePolicy.validApkIdentity(expected, expected, "0.4.2", "0.4.2", 4001, 4001))
        assertFalse(UpdateReleasePolicy.validApkIdentity(expected, expected, "0.4.2", "0.4.2", 4000, 4001))
    }

    @Test fun updateDiscoveryChecksTheOfficialMatchingAssetBeforeFetchingMetadata() {
        val sums = "$canonical/releases/download/v0.4.2/SHA256SUMS.txt"
        val calls = mutableListOf<String>()
        val manifest = JSONObject()
            .put("tag_name", "v0.4.2")
            .put("draft", false).put("prerelease", false)
            .put("html_url", "https://elsewhere.invalid/wrong-release-page")
            .put("assets", JSONArray()
                .put(JSONObject().put("name", apk).put("state", "uploaded").put("browser_download_url", asset).put("size", 30_000_000))
                .put(JSONObject().put("name", "SHA256SUMS.txt").put("state", "uploaded").put("browser_download_url", sums)))
        val digest = "a".repeat(64)
        val parsed = UpdateReleasePolicy.parseRelease(manifest, listOf(apk), "0.4.1") {
            calls += it
            "$digest  $apk"
        }
        assertEquals(listOf(sums), calls)
        assertEquals("$canonical/releases/tag/v0.4.2", parsed?.page)
        assertEquals(digest, parsed?.sha256)
        assertNull(UpdateReleasePolicy.parseRelease(manifest, listOf(apk), "0.4.2") {
            error("An already installed release must not download checksums")
        })
        for (bad in listOf(JSONObject.NULL, "false", true)) {
            manifest.put("draft", bad)
            assertThrows(IllegalStateException::class.java) {
                UpdateReleasePolicy.parseRelease(manifest, listOf(apk), "0.4.1") {
                    throw AssertionError("Unconfirmed published state must not fetch assets")
                }
            }
        }
        manifest.put("draft", false)
        val releaseApk = manifest.getJSONArray("assets").getJSONObject(0)
        releaseApk.put("state", "new")
        assertThrows(IllegalStateException::class.java) {
            UpdateReleasePolicy.parseRelease(manifest, listOf(apk), "0.4.1") {
                throw AssertionError("Unuploaded APKs must not be offered")
            }
        }
        releaseApk.put("state", "uploaded")
        manifest.getJSONArray("assets").getJSONObject(1)
            .put("browser_download_url", "https://elsewhere.invalid/SHA256SUMS.txt")
        assertThrows(IllegalStateException::class.java) {
            UpdateReleasePolicy.parseRelease(manifest, listOf(apk), "0.4.1") {
                throw AssertionError("Untrusted checksum target must not be fetched")
            }
        }
    }

    @Test fun duplicateOrMalformedChecksumsFailClosed() {
        val hash = "a".repeat(64)
        assertEquals(hash, Versions.checksumFor("$hash  $apk\n", apk))
        assertNull(Versions.checksumFor("$hash  $apk\n$hash *$apk\n", apk))
        assertNull(Versions.checksumFor("garbage  $apk\n$hash  $apk\n", apk))
        assertNull(Versions.checksumFor("$hash  $apk.old\n", apk))
    }
}
