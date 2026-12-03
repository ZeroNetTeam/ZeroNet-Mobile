package com.zeronet.mobile.ui.servers

import android.net.Uri
import android.util.Base64
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ProfileLinksTest {
    private fun payload(link: String): JSONObject {
        val encoded = link.substringAfter("://profile/").substringBefore('#')
        assertTrue(encoded.matches(Regex("[A-Za-z0-9_-]+")))
        return JSONObject(Base64.decode(encoded, Base64.URL_SAFE).toString(Charsets.UTF_8))
    }

    @Test fun signedListAndProxyRoundTripWithoutLeakingToTheFragment() {
        val proxy = "socks5://user:p%40ss@proxy.example.test:1080"
        val link = psiphonProfileLink(
            PsiphonScheme.Psiphon, "  تهران #1  ", "", " https://servers.example.test/list ",
            " signing-key ", " $proxy ", " US ",
        )
        assertTrue(link.startsWith("psiphon://profile/"))
        assertEquals("تهران #1", Uri.decode(link.substringAfter('#')))
        val settings = payload(link)
        assertEquals("https://servers.example.test/list", settings.getJSONArray("remoteServerListUrls").getString(0))
        assertEquals("signing-key", settings.getString("serverEntrySignaturePublicKey"))
        assertEquals(proxy, settings.getString("upstreamProxyUrl"))
        assertEquals("US", settings.getString("egressRegion"))
        assertFalse(settings.has("serverEntries"))
    }

    @Test fun aetherAndChainKeepTheirSchemesAndCarryTheOriginalProfiles() {
        val entries = """[{"data":"fixture"}]"""
        val carrier = psiphonProfileLink(PsiphonScheme.Aether, "", " $entries ", "", "key", "", "")
        assertTrue(carrier.startsWith("aether://profile/"))
        assertEquals("AETHER", carrier.substringAfter('#'))
        assertEquals(entries, payload(carrier).getString("serverEntries"))
        val primary = "trojan://fixture@exit.example.test:443#exit"
        val chain = chainProfileLink(" testing + chain ", primary, carrier)
        assertTrue(chain.startsWith("chain://profile/"))
        assertEquals("testing + chain", Uri.decode(chain.substringAfter('#')))
        assertEquals(primary, payload(chain).getString("primaryLink"))
        assertEquals(carrier, payload(chain).getString("carrierLink"))
    }
}
