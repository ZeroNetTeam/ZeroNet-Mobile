package com.zeronet.mobile.update

import org.json.JSONObject
import java.net.URI
import java.net.URISyntaxException
import java.util.Locale

/** Where published ZeroNet Android builds come from, before checking their checksum and signing key. */
internal object UpdateReleasePolicy {
    const val REPOSITORY = "ZeroNetTeam/ZeroNet-Mobile"
    const val LATEST_API = "https://api.github.com/repos/$REPOSITORY/releases/latest"
    const val CHECKSUM_FILE = "SHA256SUMS.txt"
    const val MAX_METADATA_BYTES = 1024 * 1024
    const val MAX_APK_BYTES = 128L * 1024 * 1024
    const val MAX_REDIRECTS = 4

    private val tagPattern = Regex("v(0|[1-9][0-9]{0,3})\\.(0|[1-9][0-9]{0,2})\\.(0|[1-9][0-9]{0,2})")
    private val apkNames = setOf(
        "ZeroNet-Android-arm64-v8a.apk", "ZeroNet-Android-armeabi-v7a.apk", "ZeroNet-Android-universal.apk",
    )
    private val assetHosts = setOf("github.com", "release-assets.githubusercontent.com", "objects.githubusercontent.com")

    fun version(tag: String): String? = tag.takeIf(tagPattern::matches)?.drop(1)

    fun page(tag: String): String {
        require(version(tag) != null)
        return "https://github.com/$REPOSITORY/releases/tag/$tag"
    }

    fun asset(tag: String, name: String, advertisedUrl: String): String? {
        if (version(tag) == null || name != CHECKSUM_FILE && name !in apkNames) return null
        val expected = "https://github.com/$REPOSITORY/releases/download/$tag/$name"
        return advertisedUrl.takeIf { it == expected }
    }

    fun parseRelease(
        json: JSONObject, apkCandidates: List<String>, installedVersion: String, readChecksum: (String) -> String,
    ): ReleaseInfo? {
        check(json.opt("draft") == false && json.opt("prerelease") == false) {
            "the release is not a published stable build"
        }
        val tag = json.getString("tag_name")
        val version = version(tag) ?: error("the release tag is not a supported stable version")
        if (!Versions.isNewer(version, installedVersion)) return null
        val assets = json.optJSONArray("assets") ?: error("the release has no files")
        val byName = (0 until assets.length()).map { assets.getJSONObject(it) }.groupBy { it.optString("name") }
        fun urlFor(name: String): String? {
            val releaseAsset = byName[name]?.singleOrNull() ?: return null
            if (releaseAsset.opt("state") != "uploaded") return null
            return asset(tag, name, releaseAsset.optString("browser_download_url"))
        }
        val apkName = apkCandidates.firstOrNull { byName.containsKey(it) } ?: error("the release has no Android app")
        val apkUrl = urlFor(apkName) ?: error("the release has an invalid Android asset")
        val sizeValue = byName.getValue(apkName).single().opt("size")
        val apkSize = when (sizeValue) {
            is Int -> apkSize(sizeValue.toLong())
            is Long -> apkSize(sizeValue)
            else -> null
        } ?: error("the Android asset has an invalid size")
        val checksumUrl = urlFor(CHECKSUM_FILE)
            ?: error("the release does not include a trusted checksum file")
        val checksum = Versions.checksumFor(readChecksum(checksumUrl), apkName)
            ?: error("the release does not include a unique valid checksum for this APK")
        return ReleaseInfo(
            version = version,
            page = page(tag),
            notes = Versions.releaseNotes(json.optString("body")),
            apkName = apkName,
            apkUrl = apkUrl,
            apkSize = apkSize,
            sha256 = checksum,
        )
    }

    fun apkSize(size: Long): Long? = size.takeIf { it in 1..MAX_APK_BYTES }

    fun validApkIdentity(
        packageName: String?, expectedPackage: String, archiveVersion: String?, expectedVersion: String,
        archiveCode: Long, installedCode: Long,
    ): Boolean =
        packageName == expectedPackage && archiveVersion == expectedVersion && archiveCode > installedCode

    fun redirect(from: URI, location: String): URI? {
        val next = try {
            from.resolve(URI(location))
        } catch (_: URISyntaxException) {
            return null
        } catch (_: IllegalArgumentException) {
            return null
        }
        if (!"https".equals(next.scheme, ignoreCase = true) || next.rawUserInfo != null ||
            next.rawFragment != null || next.port !in setOf(-1, 443) || next.host == null
        ) return null
        val host = next.host.lowercase(Locale.ROOT)
        val previousHost = from.host?.lowercase(Locale.ROOT)
        if (previousHost == "api.github.com") {
            // An analogous endpoint for another repo is not an authorized source.
            return next.takeIf { it == URI(LATEST_API) }
        }
        return next.takeIf { previousHost in assetHosts && host in assetHosts }
    }
}
