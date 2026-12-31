package com.zeronet.mobile.model

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.zeronet.mobile.data.EngineStore
import com.zeronet.mobile.ui.engines.PingQuality
import com.zeronet.mobile.ui.engines.pingQuality
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class EngineCatalogTest {

    private val expectedVisibleIds = listOf(
        "v2_multi", "zray", "masque_edge", "wireguard", "warp",
        "psiphon", "direct", "cloudflare", "tor", "snowflake",
        "opera", "fluxcore", "openrung", "sstp", "openvpn",
        "amnezia", "outline", "quic", "naive", "shadowtls",
        "mtproto", "dnstt", "lantern", "geph", "urnetwork",
    )

    private val expectedFoldedIds = setOf(
        "warp_psiphon", "direct_tor", "direct_psiphon", "direct_urnetwork", "unbounded",
    )

    @Test
    fun catalogMatchesExactCanonical30Ids() {
        assertEquals(25, EngineCatalog.visibleManual.size)
        assertEquals(expectedVisibleIds, EngineCatalog.visibleManual.map { it.id })
        assertEquals(5, EngineCatalog.folded.size)
        assertEquals(expectedFoldedIds, EngineCatalog.foldedIds)
        assertEquals(30, EngineCatalog.all.size)
        assertEquals(30, EngineCatalog.allIds.toSet().size)
        assertEquals(12, EngineCatalog.shapingPresets.size)
        assertEquals(11, FirewallEngine.entries.size)
        assertEquals(5, CarrierPreset.entries.size)
        val rustDefaultIncluded = setOf(
            "v2_multi", "zray", "masque_edge", "warp", "psiphon", "direct",
            "cloudflare", "tor", "snowflake", "opera", "fluxcore", "sstp",
            "openvpn", "warp_psiphon", "direct_tor", "direct_psiphon",
        )
        assertEquals(rustDefaultIncluded, EngineCatalog.defaultAutoIncluded)
        assertEquals(16, EngineCatalog.defaultAutoIncluded.size)
    }

    @Test
    fun bridgeAdaptersAndChainsAreMappedHonestly() {
        assertEquals(SupportTier.BRIDGE_ADAPTER, EngineCatalog.find("geph")?.tier)
        assertEquals(SupportTier.BRIDGE_ADAPTER, EngineCatalog.find("urnetwork")?.tier)
        assertEquals(SupportTier.BRIDGE_ADAPTER, EngineCatalog.find("openrung")?.tier)
        assertEquals(SupportTier.BRIDGE_ADAPTER, EngineCatalog.find("direct_urnetwork")?.tier)
        assertEquals(SupportTier.BRIDGE_ADAPTER, EngineCatalog.find("unbounded")?.tier)
        assertEquals(SupportTier.NATIVE_FULL, EngineCatalog.find("zray")?.tier)
        assertEquals(SupportTier.NATIVE_FULL, EngineCatalog.find("direct")?.tier)
        assertEquals(SupportTier.NATIVE_CHAIN, EngineCatalog.find("warp_psiphon")?.tier)
        assertEquals(SupportTier.NATIVE_CHAIN, EngineCatalog.find("direct_tor")?.tier)
        assertEquals(SupportTier.NATIVE_CHAIN, EngineCatalog.find("direct_psiphon")?.tier)

        // Exact foldedInto, category, firewallEngine, and slowStart parity vs Rust zero-engines
        assertEquals("warp", EngineCatalog.find("warp_psiphon")?.foldedInto)
        assertEquals("tor", EngineCatalog.find("direct_tor")?.foldedInto)
        assertEquals("psiphon", EngineCatalog.find("direct_psiphon")?.foldedInto)
        assertEquals("urnetwork", EngineCatalog.find("direct_urnetwork")?.foldedInto)
        assertEquals("lantern", EngineCatalog.find("unbounded")?.foldedInto)
        assertEquals("tor", EngineCatalog.visibleRowIdFor("direct_tor"))
        assertEquals("psiphon", EngineCatalog.visibleRowIdFor("direct_psiphon"))
        assertEquals("urnetwork", EngineCatalog.visibleRowIdFor("direct_urnetwork"))
        assertEquals("lantern", EngineCatalog.visibleRowIdFor("unbounded"))

        assertEquals(EngineCategory.BuiltIn, EngineCatalog.find("fluxcore")?.category)
        assertEquals(EngineCategory.Stealth, EngineCatalog.find("snowflake")?.category)
        assertEquals(EngineCategory.Pool, EngineCatalog.find("openvpn")?.category)
        assertEquals(EngineCategory.Relay, EngineCatalog.find("geph")?.category)
        assertEquals(EngineCategory.Config, EngineCatalog.find("unbounded")?.category)
        assertEquals(EngineCategory.Chain, EngineCatalog.find("warp_psiphon")?.category)
        assertEquals(EngineCategory.Chain, EngineCatalog.find("direct_tor")?.category)
        assertEquals(EngineCategory.Chain, EngineCatalog.find("direct_psiphon")?.category)
        assertEquals(EngineCategory.Chain, EngineCatalog.find("direct_urnetwork")?.category)

        assertFalse(EngineCatalog.find("urnetwork")!!.slowStart)
        assertFalse(EngineCatalog.find("direct_urnetwork")!!.slowStart)
        assertFalse(EngineCatalog.find("unbounded")!!.slowStart)

        assertEquals(FirewallEngine.V2, EngineCatalog.find("zray")?.firewallEngine)
        assertEquals(FirewallEngine.MASQUE, EngineCatalog.find("warp")?.firewallEngine)
        assertEquals(FirewallEngine.MASQUE, EngineCatalog.find("warp_psiphon")?.firewallEngine)
        assertEquals(FirewallEngine.TOR, EngineCatalog.find("direct_tor")?.firewallEngine)
        assertEquals(FirewallEngine.DIRECT, EngineCatalog.find("direct_psiphon")?.firewallEngine)
        assertEquals(FirewallEngine.DIRECT, EngineCatalog.find("direct_urnetwork")?.firewallEngine)
        assertEquals(FirewallEngine.LANTERN, EngineCatalog.find("unbounded")?.firewallEngine)

        // Exact Rust serde IDs
        assertEquals("donated_quic", FirewallEngine.QUIC.id)
        assertEquals("tor_webtunnel", FirewallEngine.TOR.id)
        assertEquals("tor_snowflake", FirewallEngine.SNOWFLAKE.id)

        val chains = ChainSelections(
            warp = WarpChain.PSIPHON_EXIT,
            psiphon = PsiphonUnder.DIRECT,
            direct = DirectChain.TOR,
            tor = TorUnder.DIRECT,
            lantern = LanternVia.UNBOUNDED,
            urnetwork = UrnetworkUnder.DIRECT,
        )
        assertEquals("warp_psiphon", EngineCatalog.resolveEffectiveId("warp", chains))
        assertEquals("direct_psiphon", EngineCatalog.resolveEffectiveId("psiphon", chains))
        assertEquals("direct_tor", EngineCatalog.resolveEffectiveId("direct", chains))
        assertEquals("direct_tor", EngineCatalog.resolveEffectiveId("tor", chains))
        assertEquals("unbounded", EngineCatalog.resolveEffectiveId("lantern", chains))
        assertEquals("direct_urnetwork", EngineCatalog.resolveEffectiveId("urnetwork", chains))
    }

    @Test
    fun firewallEnginesMatch11TlsEnginesAndCapabilities() {
        val withFw = EngineCatalog.visibleManual.filter { it.firewallEngine != null }.map { it.firewallEngine!! }.toSet()
        assertEquals(FirewallEngine.entries.toSet(), withFw)
        assertFalse(FirewallEngine.DNSTT.sni)
        assertTrue(FirewallEngine.DNSTT.endpoint)
        assertTrue(FirewallEngine.DIRECT.sni)
        assertFalse(FirewallEngine.DIRECT.endpoint)
        assertTrue(FirewallEngine.MASQUE.sni)
        assertTrue(FirewallEngine.MASQUE.endpoint)
    }

    @Test
    fun firewallValidatorEnforcesStrictRules() {
        assertNull(EngineFirewallValidator.sniError(""))
        assertNull(EngineFirewallValidator.sniError("example.com"))
        assertNull(EngineFirewallValidator.sniError("sub.example.ir."))
        assertEquals(FirewallInputError.SNI_INVALID, EngineFirewallValidator.sniError("https://example.com"))
        assertEquals(FirewallInputError.SNI_INVALID, EngineFirewallValidator.sniError("example.com/path"))
        assertEquals(FirewallInputError.SNI_INVALID, EngineFirewallValidator.sniError("1.1.1.1"))
        assertEquals(FirewallInputError.SNI_INVALID, EngineFirewallValidator.sniError("localhost"))

        assertNull(EngineFirewallValidator.endpointError("", ""))
        assertNull(EngineFirewallValidator.endpointError("1.1.1.1", "443"))
        assertNull(EngineFirewallValidator.endpointError("[2606:4700:4700::1111]", "443"))
        assertNull(EngineFirewallValidator.endpointError("edge.example.com", ""))
        assertEquals(FirewallInputError.PORT_WITHOUT_HOST, EngineFirewallValidator.endpointError("", "443"))
        assertEquals(FirewallInputError.HOST_HAS_PORT, EngineFirewallValidator.endpointError("1.1.1.1:443", ""))
        assertEquals(FirewallInputError.HOST_HAS_PORT, EngineFirewallValidator.endpointError("[::1]:443", ""))
        assertEquals(FirewallInputError.PORT_INVALID, EngineFirewallValidator.endpointError("1.1.1.1", "0"))
        assertEquals(FirewallInputError.PORT_INVALID, EngineFirewallValidator.endpointError("1.1.1.1", "70000"))
        assertNull(EngineFirewallValidator.resolverError("https://1.1.1.1/dns-query"))
        assertNull(EngineFirewallValidator.resolverError("dot:1.1.1.1:853"))
        assertNull(EngineFirewallValidator.resolverError("udp:8.8.8.8:53"))
        assertNull(EngineFirewallValidator.resolverError("1.1.1.1"))
        assertNull(EngineFirewallValidator.endpointError("https://1.1.1.1/dns-query", "", isResolver = true))
        assertEquals(FirewallInputError.RESOLVER_INVALID, EngineFirewallValidator.endpointError("ftp://1.1.1.1", "", isResolver = true))
        assertEquals(FirewallInputError.RESOLVER_INVALID, EngineFirewallValidator.endpointError("1.1.1.1", "53", isResolver = true))
        assertEquals("example.com", EngineFirewallValidator.normalizeDomain("https://Example.COM./path"))
    }

    @Test
    fun engineSettingsJsonRoundTripAndNormalization() {
        val original = EngineSettings(
            selectedId = "direct",
            autoEnabled = false,
            autoOrder = listOf("zray", "direct", "zray", "unknown_id"),
            autoIncluded = setOf("zray", "unknown_id"),
            networkMemory = false,
            smartRace = true,
            learnOrder = false,
            autoReconnect = true,
            failover = false,
            exitRotation = true,
            chainSelections = ChainSelections(direct = DirectChain.PSIPHON, lantern = LanternVia.UNBOUNDED),
            manualFirewall = ManualFirewallConfig().updateEngine(
                FirewallEngine.DIRECT,
                EngineFirewallConfig(activeCarrier = CarrierPreset.Mci)
                    .withCarrierSni(CarrierPreset.Mci, "cdn.example.com"),
            ),
            fields = EngineConfigFields(directShapingPreset = "s07", operaRegion = "AS", fluxcoreMode = "WG-TLS"),
            viewStyle = EnginesViewStyle.CubeGrid,
        ).normalized()

        assertEquals(30, original.autoOrder.size)
        assertEquals("zray", original.autoOrder[0])
        assertEquals("direct", original.autoOrder[1])
        assertEquals(setOf("zray"), original.autoIncluded)

        val decoded = EngineSettings.fromJson(JSONObject(original.toJson().toString()))
        assertEquals(original, decoded)
        assertEquals("cdn.example.com", decoded.manualFirewall.forEngine(FirewallEngine.DIRECT).forCarrier(CarrierPreset.Mci).sni)
        assertEquals("s07", decoded.fields.directShapingPreset)
        assertEquals("AS", decoded.fields.operaRegion)
        assertEquals("WG-TLS", decoded.fields.fluxcoreMode)
    }

    @Test
    fun engineStoreReorderToggleAndSwitchGuardPersist() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences(EngineStore.PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        EngineStore.resetForTests()
        val store = EngineStore.get(context)
        val initialFirst = store.current.autoOrder[0]
        val initialSecond = store.current.autoOrder[1]

        // Switch guard blocks changing engines while connected
        assertFalse(store.pickEngine("wireguard", connected = true))
        assertTrue(store.pickEngine("wireguard", connected = false))
        assertEquals("wireguard", store.current.selectedId)
        assertFalse(store.current.autoEnabled)

        // Reorder & toggle include
        store.reorderAuto(initialSecond, -1)
        assertEquals(initialSecond, store.current.autoOrder[0])
        assertEquals(initialFirst, store.current.autoOrder[1])

        store.toggleAutoInclude("geph", true)
        assertTrue("geph" in store.current.autoIncluded)
        store.toggleAutoInclude("geph", false)
        assertFalse("geph" in store.current.autoIncluded)

        val reloaded = EngineStore.load(prefs)
        assertEquals(store.current, reloaded)
        assertNotNull(reloaded.manualFirewall)
    }

    @Test
    fun pingQualityFollowsIranTunedThresholds() {
        assertEquals(PingQuality.GREAT, pingQuality(120))
        assertEquals(PingQuality.GREAT, pingQuality(299))
        assertEquals(PingQuality.GOOD, pingQuality(300))
        assertEquals(PingQuality.GOOD, pingQuality(600))
        assertEquals(PingQuality.SLOW, pingQuality(601))
        assertEquals(PingQuality.SLOW, pingQuality(999))
        assertEquals(PingQuality.BAD, pingQuality(1000))
        assertEquals(PingQuality.BAD, pingQuality(null, timedOut = true))
        assertEquals(PingQuality.UNKNOWN, pingQuality(null, timedOut = false))
    }

    @Test
    fun engineBundleJsonMatchesRustSerdeSchemaAndBridgeFallsBackSafely() {
        val settings = EngineSettings(
            selectedId = "direct",
            autoEnabled = false,
            chainSelections = ChainSelections(direct = DirectChain.TOR, warp = WarpChain.PSIPHON_EXIT),
            manualFirewall = ManualFirewallConfig()
                .updateEngine(
                    FirewallEngine.QUIC,
                    EngineFirewallConfig(activeCarrier = CarrierPreset.Mci)
                        .withCarrierSni(CarrierPreset.Mci, "edge.example.com"),
                )
                .updateEngine(
                    FirewallEngine.TOR,
                    EngineFirewallConfig(activeCarrier = CarrierPreset.Auto)
                        .withCarrierSni(CarrierPreset.Auto, "bridge.example.org"),
                ),
            fields = EngineConfigFields(
                directShapingPreset = "s05",
                outlinePrefix = "Custom",
                operaRegion = "AS",
                fluxcoreMode = "WG-TLS",
                openrungRelay = "relay.example.com:443",
                warpMode = "MASQUE H3",
                v2FragmentMode = "both",
                v2MuxMode = "h2mux",
                wireguardConfig = "[Interface]\nPrivateKey=abc",
                amneziaConfig = "[Interface]\nJc=4",
                quicLinks = "hysteria2://pass@example.com:443",
                quicPrivacyAccepted = true,
                sstpServer = "vpn.example.com:443",
                openvpnProfileName = "eu.ovpn",
                snowflakeBridgeLine = "snowflake 192.0.2.3:80 ABCD url=https://snowflake.example",
                shadowTlsConfig = "shadowtls://pass@example.com:443?sni=gateway.icloud.com",
                mtprotoLink = "tg://proxy?server=example.com&port=443&secret=ee1234",
                dnsttDomain = "t.example.com",
                dnsttPubkeyHex = "a".repeat(64),
                dnsttResolver = "https://1.1.1.1/dns-query",
                unboundedFreddieUrl = "https://broker.example",
                unboundedEgressUrl = "https://egress.example",
                gameDnsPort = 53,
            ),
        ).normalized()

        val bundle = settings.toEngineBundleJson()
        assertEquals("direct", bundle.getString("selected_engine"))
        assertEquals("s05", bundle.getString("direct_preset"))
        assertEquals("none", bundle.getString("outline_prefix"))
        assertEquals("AS", bundle.getString("opera_region"))
        assertEquals("wg_tls", bundle.getString("fluxcore_transport"))
        assertEquals("relay.example.com:443", bundle.getString("openrung_relay"))
        assertEquals("masque", bundle.getString("warp_outer_transport"))
        assertEquals("", bundle.getString("warp_link_recipe"))
        assertEquals("both", bundle.getString("v2_fragment"))
        assertEquals("h2mux", bundle.getString("v2_mux"))
        assertEquals(true, bundle.getBoolean("quic_privacy_accepted"))
        assertEquals(1, bundle.getJSONArray("quic_links").length())
        assertEquals(1, bundle.getJSONArray("wireguard_configs").length())
        assertEquals(1, bundle.getJSONArray("amnezia_configs").length())
        assertEquals(1, bundle.getJSONArray("sstp_servers").length())
        assertEquals(1, bundle.getJSONArray("openvpn_profiles").length())
        assertEquals("a".repeat(64), bundle.getString("dnstt_pubkey_hex"))
        assertEquals("https://1.1.1.1/dns-query", bundle.getString("dnstt_resolver"))
        assertEquals("shadowtls://pass@example.com:443?sni=gateway.icloud.com", bundle.getString("shadowtls_config"))
        assertEquals("https://broker.example", bundle.getString("unbounded_freddie_url"))
        assertEquals("https://egress.example", bundle.getString("unbounded_egress_url"))
        assertEquals(53, bundle.getInt("game_dns_port"))

        val auto = bundle.getJSONObject("auto")
        assertFalse(auto.getBoolean("enabled"))
        assertEquals(30, auto.getJSONArray("order").length())

        val chains = bundle.getJSONObject("chains")
        assertTrue(chains.getBoolean("direct_tor"))
        assertTrue(chains.getBoolean("warp_psiphon"))

        // ManualFirewallConfig.toJson() uses Rust's exact serde keys directly (zero remapping)
        val rawFw = settings.manualFirewall.toJson()
        assertTrue(rawFw.has("donated_quic"))
        assertTrue(rawFw.has("tor_webtunnel"))
        val entries = bundle.getJSONObject("firewall").getJSONObject("entries")
        assertEquals(
            "edge.example.com",
            entries.getJSONObject("donated_quic").getJSONObject("mci").getString("sni"),
        )
        assertEquals(
            "bridge.example.org",
            entries.getJSONObject("tor_webtunnel").getJSONObject("auto").getString("sni"),
        )

        // Bridge handles missing native library cleanly on JVM (no UnsatisfiedLinkError crash)
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = EngineStore.get(context)
        val plan = store.planAutoAttempts("wifi:test")
        assertTrue(plan.isNotEmpty())
        assertTrue(store.validateEngine("direct").isEmpty())
    }
}
