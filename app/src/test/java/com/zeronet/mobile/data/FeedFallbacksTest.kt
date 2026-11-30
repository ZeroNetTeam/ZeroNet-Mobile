package com.zeronet.mobile.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedFallbacksTest {
    @Test
    fun alternateUrlsPutTheCanonicalAddressFirstThenTheMirror() {
        val s = FeedSource.withFallbacks("x", "X", "o/r", "https://raw.githubusercontent.com/o/r/main/a.txt", listOf("https://f.example/a.txt"), 1)
        assertEquals("https://raw.githubusercontent.com/o/r/main/a.txt", s.url)
        assertEquals(listOf("https://raw.githubusercontent.com/o/r/main/a.txt", "https://f.example/a.txt"), s.urls)
    }

    @Test
    fun aDuplicateMirrorIsListedOnce() {
        val u = "https://raw.githubusercontent.com/o/r/main/a.txt"
        assertEquals(listOf(u), FeedSource.withFallbacks("x", "X", "o/r", u, listOf(u), 1).urls)
    }

    @Test
    fun alternateUrlsSurviveTheRequestJsonAndOlderEventsStillParse() {
        val s = FeedSource.withFallbacks("x", "X", "o/r", "https://raw.githubusercontent.com/o/r/main/a.txt", listOf("https://f.example/a.txt"), 1)
        val back = FeedSource.fromJson(s.toJson())!!
        assertEquals(s.urls, back.urls)
        assertEquals(s.sigUrl, back.sigUrl)
        // An event from an app version before this change carries only `url`.
        val old = JSONObject().put("id", "y").put("url", "https://h/y.txt").put("tier", 2)
        val parsed = FeedSource.fromJson(old)!!
        assertEquals(listOf("https://h/y.txt"), parsed.urls)
        // A malformed source is dropped, never half-read.
        assertEquals(null, FeedSource.fromJson(JSONObject().put("id", "z")))
    }

    @Test
    fun everyRawGithubFeedAlsoHasItsJsDelivrCopy() {
        val raw = Sources.builtIn.filter { it.url.startsWith("https://raw.githubusercontent.com/") }
        assertTrue("the built-in feeds are expected to use raw.githubusercontent.com", raw.isNotEmpty())
        for (f in raw) {
            assertTrue("${f.id} has no jsDelivr fallback", f.urls.any { it.startsWith("https://cdn.jsdelivr.net/gh/") })
            assertEquals("${f.id} tries its canonical address first", f.url, f.urls.first())
            // Same repository, branch and file: `<raw host>/<owner>/<repo>/<branch>/<path>`
            // against `cdn.jsdelivr.net/gh/<owner>/<repo>@<branch>/<path>`.
            val repo = f.repo
            val after = f.url.removePrefix("https://raw.githubusercontent.com/$repo/")
            val slash = after.indexOf('/')
            val branch = after.substring(0, slash)
            val path = after.substring(slash + 1)
            assertEquals(f.urls, listOf(f.url, "https://cdn.jsdelivr.net/gh/$repo@$branch/$path"))
        }
    }

    @Test
    fun theSignedTierZeroFeedKeepsItsSignatureAddress() {
        val tier0 = Sources.builtIn.single { it.id == "zeronet" }
        assertEquals("https://cdn.jsdelivr.net/gh/ZeroNetTeam/Zray-Core@crowd-data/verified.txt", tier0.url)
        assertEquals("${tier0.url}.sig", tier0.sigUrl)
        assertFalse(tier0.urls.any { it.contains("raw.githubusercontent.com") })
    }
}
