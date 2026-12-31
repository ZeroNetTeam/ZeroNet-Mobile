package com.zeronet.mobile.model

import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONObject

@Immutable
data class FirewallOverride(
    val sni: String = "",
    val host: String = "",
    val port: Int? = null,
    val resolver: String = "",
) {
    val hasSni: Boolean get() = sni.isNotBlank()
    val hasEndpoint: Boolean get() = host.isNotBlank() || port != null || resolver.isNotBlank()
    val isEmpty: Boolean get() = !hasSni && !hasEndpoint

    fun toJson(): JSONObject = JSONObject()
        .put("sni", sni)
        .put("host", host)
        .put("port", port ?: JSONObject.NULL)
        .put("resolver", resolver)

    companion object {
        fun fromJson(o: JSONObject?): FirewallOverride {
            if (o == null) return FirewallOverride()
            val portVal = if (o.isNull("port")) null else o.optInt("port", -1).takeIf { it in 1..65535 }
            return FirewallOverride(
                sni = o.optString("sni", ""),
                host = o.optString("host", ""),
                port = portVal,
                resolver = o.optString("resolver", ""),
            )
        }
    }
}

@Immutable
data class EngineFirewallConfig(
    val activeCarrier: CarrierPreset = CarrierPreset.Auto,
    val byCarrier: Map<CarrierPreset, FirewallOverride> = emptyMap(),
) {
    fun forCarrier(carrier: CarrierPreset): FirewallOverride = byCarrier[carrier] ?: FirewallOverride()

    val hasAnySni: Boolean get() = byCarrier.values.any { it.hasSni }
    val hasAnyEndpoint: Boolean get() = byCarrier.values.any { it.hasEndpoint }

    fun withCarrierSni(carrier: CarrierPreset, sni: String): EngineFirewallConfig {
        val current = forCarrier(carrier)
        val next = current.copy(sni = sni.trim())
        val map = byCarrier.toMutableMap()
        if (next.isEmpty) map.remove(carrier) else map[carrier] = next
        return copy(byCarrier = map)
    }

    fun withoutSnis(): EngineFirewallConfig {
        val map = mutableMapOf<CarrierPreset, FirewallOverride>()
        byCarrier.forEach { (k, v) ->
            val cleared = v.copy(sni = "")
            if (!cleared.isEmpty) map[k] = cleared
        }
        return copy(activeCarrier = CarrierPreset.Auto, byCarrier = map)
    }

    fun withEndpoint(host: String, port: Int?, resolver: String = ""): EngineFirewallConfig {
        val current = forCarrier(CarrierPreset.Auto)
        val next = current.copy(host = host.trim(), port = port, resolver = resolver.trim())
        val map = byCarrier.toMutableMap()
        if (next.isEmpty) map.remove(CarrierPreset.Auto) else map[CarrierPreset.Auto] = next
        return copy(byCarrier = map)
    }

    fun withoutEndpoint(): EngineFirewallConfig {
        val map = mutableMapOf<CarrierPreset, FirewallOverride>()
        byCarrier.forEach { (k, v) ->
            val cleared = v.copy(host = "", port = null, resolver = "")
            if (!cleared.isEmpty) map[k] = cleared
        }
        return copy(byCarrier = map)
    }

    val endpoint: FirewallOverride get() = forCarrier(CarrierPreset.Auto)

    fun toJson(): JSONObject {
        val carriers = JSONObject()
        byCarrier.forEach { (carrier, ov) ->
            if (!ov.isEmpty) carriers.put(carrier.id, ov.toJson())
        }
        return JSONObject()
            .put("activeCarrier", activeCarrier.id)
            .put("carriers", carriers)
    }

    companion object {
        fun fromJson(o: JSONObject?): EngineFirewallConfig {
            if (o == null) return EngineFirewallConfig()
            val active = CarrierPreset.entries.firstOrNull { it.id == o.optString("activeCarrier") } ?: CarrierPreset.Auto
            val carriersObj = o.optJSONObject("carriers")
            val map = mutableMapOf<CarrierPreset, FirewallOverride>()
            if (carriersObj != null) {
                CarrierPreset.entries.forEach { preset ->
                    val ov = FirewallOverride.fromJson(carriersObj.optJSONObject(preset.id))
                    if (!ov.isEmpty) map[preset] = ov
                }
            }
            return EngineFirewallConfig(activeCarrier = active, byCarrier = map)
        }
    }
}

@Immutable
data class ManualFirewallConfig(
    val entries: Map<FirewallEngine, EngineFirewallConfig> = emptyMap(),
) {
    fun forEngine(engine: FirewallEngine): EngineFirewallConfig = entries[engine] ?: EngineFirewallConfig()

    fun updateEngine(engine: FirewallEngine, next: EngineFirewallConfig): ManualFirewallConfig {
        val map = entries.toMutableMap()
        if (next.activeCarrier == CarrierPreset.Auto && next.byCarrier.isEmpty()) {
            map.remove(engine)
        } else {
            map[engine] = next
        }
        return copy(entries = map)
    }

    fun toJson(): JSONObject {
        val root = JSONObject()
        entries.forEach { (engine, cfg) -> root.put(engine.id, cfg.toJson()) }
        return root
    }

    companion object {
        fun fromJson(o: JSONObject?): ManualFirewallConfig {
            if (o == null) return ManualFirewallConfig()
            val map = mutableMapOf<FirewallEngine, EngineFirewallConfig>()
            FirewallEngine.entries.forEach { engine ->
                val raw = o.optJSONObject(engine.id)
                if (raw != null) map[engine] = EngineFirewallConfig.fromJson(raw)
            }
            return ManualFirewallConfig(map)
        }
    }
}

/** Per-engine configuration fields edited in `EngineDetailScreen` and Smart Tools pages. */
@Immutable
data class EngineConfigFields(
    val directShapingPreset: String = "s01",
    val outlinePrefix: String = "TLS Hello",
    val outlineSsconfUrl: String = "",
    val operaRegion: String = "EU",
    val operaFakeSni: String = "",
    val fluxcoreMode: String = "AUTO",
    val openrungRelay: String = "",
    val warpMode: String = "AUTO",
    val v2FragmentMode: String = "tcp",
    val v2MuxMode: String = "off",
    val v2Noise: Boolean = false,
    val wireguardConfig: String = "",
    val cloudflareWorkerHost: String = "",
    val cloudflareUuid: String = "",
    val cloudflareWsPath: String = "/",
    val torBridgeLine: String = "",
    val snowflakeBridgeLine: String = "",
    val sstpServer: String = "",
    val sstpSni: String = "",
    val sstpUsername: String = "",
    val openvpnProfileName: String = "",
    val amneziaPreset: String = "Jc=4 / Jmin=40 / Jmax=70",
    val amneziaConfig: String = "",
    val quicLinks: String = "",
    val quicPrivacyAccepted: Boolean = false,
    val naiveProxyUrl: String = "",
    val shadowTlsConfig: String = "",
    val mtprotoMode: String = "ee (FakeTLS)",
    val mtprotoLink: String = "",
    val dnsttDomain: String = "",
    val dnsttPubkeyHex: String = "",
    val dnsttResolver: String = "",
    val dnsttMode: String = "UDP",
    val lanternJsonHint: String = "",
    val unboundedFreddieUrl: String = "",
    val unboundedEgressUrl: String = "",
    val gephAccount: String = "",
    val gephExit: String = "Auto",
    val urnetworkJwt: String = "",
    val urnetworkExit: String = "Auto",
    val fluxPreferredCountries: String = "DE, NL, FI",
    val fluxIpVersion: String = "Auto",
    val gameDnsPort: Int = 10853,
    val gameDnsCustomResolvers: List<String> = emptyList(),
) {
    fun toJson(): JSONObject = JSONObject()
        .put("directShapingPreset", directShapingPreset)
        .put("outlinePrefix", outlinePrefix)
        .put("outlineSsconfUrl", outlineSsconfUrl)
        .put("operaRegion", operaRegion)
        .put("operaFakeSni", operaFakeSni)
        .put("fluxcoreMode", fluxcoreMode)
        .put("openrungRelay", openrungRelay)
        .put("warpMode", warpMode)
        .put("v2FragmentMode", v2FragmentMode)
        .put("v2MuxMode", v2MuxMode)
        .put("v2Noise", v2Noise)
        .put("wireguardConfig", wireguardConfig)
        .put("cloudflareWorkerHost", cloudflareWorkerHost)
        .put("cloudflareUuid", cloudflareUuid)
        .put("cloudflareWsPath", cloudflareWsPath)
        .put("torBridgeLine", torBridgeLine)
        .put("snowflakeBridgeLine", snowflakeBridgeLine)
        .put("sstpServer", sstpServer)
        .put("sstpSni", sstpSni)
        .put("sstpUsername", sstpUsername)
        .put("openvpnProfileName", openvpnProfileName)
        .put("amneziaPreset", amneziaPreset)
        .put("amneziaConfig", amneziaConfig)
        .put("quicLinks", quicLinks)
        .put("quicPrivacyAccepted", quicPrivacyAccepted)
        .put("naiveProxyUrl", naiveProxyUrl)
        .put("shadowTlsConfig", shadowTlsConfig)
        .put("mtprotoMode", mtprotoMode)
        .put("mtprotoLink", mtprotoLink)
        .put("dnsttDomain", dnsttDomain)
        .put("dnsttPubkeyHex", dnsttPubkeyHex)
        .put("dnsttResolver", dnsttResolver)
        .put("dnsttMode", dnsttMode)
        .put("lanternJsonHint", lanternJsonHint)
        .put("unboundedFreddieUrl", unboundedFreddieUrl)
        .put("unboundedEgressUrl", unboundedEgressUrl)
        .put("gephAccount", gephAccount)
        .put("gephExit", gephExit)
        .put("urnetworkJwt", urnetworkJwt)
        .put("urnetworkExit", urnetworkExit)
        .put("fluxPreferredCountries", fluxPreferredCountries)
        .put("fluxIpVersion", fluxIpVersion)
        .put("gameDnsPort", gameDnsPort)
        .put("gameDnsCustomResolvers", JSONArray(gameDnsCustomResolvers))

    companion object {
        fun fromJson(o: JSONObject?): EngineConfigFields {
            val d = EngineConfigFields()
            if (o == null) return d
            val arr = o.optJSONArray("gameDnsCustomResolvers")
            val customDns = if (arr != null) List(arr.length()) { arr.optString(it) }.filter { it.isNotBlank() } else emptyList()
            val v2Frag = when {
                o.has("v2FragmentMode") -> o.optString("v2FragmentMode", d.v2FragmentMode)
                o.has("v2Fragment") -> if (o.optBoolean("v2Fragment", true)) "tcp" else "off"
                else -> d.v2FragmentMode
            }
            val v2Mux = when {
                o.has("v2MuxMode") -> o.optString("v2MuxMode", d.v2MuxMode)
                o.has("v2Mux") -> if (o.optBoolean("v2Mux", false)) "smux" else "off"
                else -> d.v2MuxMode
            }
            return EngineConfigFields(
                directShapingPreset = o.optString("directShapingPreset", d.directShapingPreset),
                outlinePrefix = o.optString("outlinePrefix", d.outlinePrefix),
                outlineSsconfUrl = o.optString("outlineSsconfUrl", d.outlineSsconfUrl),
                operaRegion = o.optString("operaRegion", d.operaRegion),
                operaFakeSni = o.optString("operaFakeSni", d.operaFakeSni),
                fluxcoreMode = o.optString("fluxcoreMode", d.fluxcoreMode),
                openrungRelay = o.optString("openrungRelay", d.openrungRelay),
                warpMode = o.optString("warpMode", d.warpMode),
                v2FragmentMode = v2Frag,
                v2MuxMode = v2Mux,
                v2Noise = o.optBoolean("v2Noise", d.v2Noise),
                wireguardConfig = o.optString("wireguardConfig", d.wireguardConfig),
                cloudflareWorkerHost = o.optString("cloudflareWorkerHost", d.cloudflareWorkerHost),
                cloudflareUuid = o.optString("cloudflareUuid", d.cloudflareUuid),
                cloudflareWsPath = o.optString("cloudflareWsPath", d.cloudflareWsPath),
                torBridgeLine = o.optString("torBridgeLine", d.torBridgeLine),
                snowflakeBridgeLine = o.optString("snowflakeBridgeLine", d.snowflakeBridgeLine),
                sstpServer = o.optString("sstpServer", d.sstpServer),
                sstpSni = o.optString("sstpSni", d.sstpSni),
                sstpUsername = o.optString("sstpUsername", d.sstpUsername),
                openvpnProfileName = o.optString("openvpnProfileName", d.openvpnProfileName),
                amneziaPreset = o.optString("amneziaPreset", d.amneziaPreset),
                amneziaConfig = o.optString("amneziaConfig", d.amneziaConfig),
                quicLinks = o.optString("quicLinks", d.quicLinks),
                quicPrivacyAccepted = o.optBoolean("quicPrivacyAccepted", d.quicPrivacyAccepted),
                naiveProxyUrl = o.optString("naiveProxyUrl", d.naiveProxyUrl),
                shadowTlsConfig = o.optString("shadowTlsConfig", d.shadowTlsConfig),
                mtprotoMode = o.optString("mtprotoMode", d.mtprotoMode),
                mtprotoLink = o.optString("mtprotoLink", d.mtprotoLink),
                dnsttDomain = o.optString("dnsttDomain", d.dnsttDomain),
                dnsttPubkeyHex = o.optString("dnsttPubkeyHex", d.dnsttPubkeyHex),
                dnsttResolver = o.optString("dnsttResolver", d.dnsttResolver),
                dnsttMode = o.optString("dnsttMode", d.dnsttMode),
                lanternJsonHint = o.optString("lanternJsonHint", d.lanternJsonHint),
                unboundedFreddieUrl = o.optString("unboundedFreddieUrl", d.unboundedFreddieUrl),
                unboundedEgressUrl = o.optString("unboundedEgressUrl", d.unboundedEgressUrl),
                gephAccount = o.optString("gephAccount", d.gephAccount),
                gephExit = o.optString("gephExit", d.gephExit),
                urnetworkJwt = o.optString("urnetworkJwt", d.urnetworkJwt),
                urnetworkExit = o.optString("urnetworkExit", d.urnetworkExit),
                fluxPreferredCountries = o.optString("fluxPreferredCountries", d.fluxPreferredCountries),
                fluxIpVersion = o.optString("fluxIpVersion", d.fluxIpVersion),
                gameDnsPort = o.optInt("gameDnsPort", d.gameDnsPort).coerceIn(1, 65535),
                gameDnsCustomResolvers = customDns,
            )
        }
    }
}

@Immutable
data class EngineSettings(
    val selectedId: String = EngineCatalog.AUTO_ID,
    val autoEnabled: Boolean = true,
    val autoOrder: List<String> = EngineCatalog.defaultAutoOrder,
    val autoIncluded: Set<String> = EngineCatalog.defaultAutoIncluded,
    // 6 smart toggles matching AutoSettingsScreen
    val networkMemory: Boolean = true,
    val smartRace: Boolean = true,
    val learnOrder: Boolean = true,
    val autoReconnect: Boolean = true,
    val failover: Boolean = true,
    val exitRotation: Boolean = false,
    val chainSelections: ChainSelections = ChainSelections(),
    val manualFirewall: ManualFirewallConfig = ManualFirewallConfig(),
    val fields: EngineConfigFields = EngineConfigFields(),
    val viewStyle: EnginesViewStyle = EnginesViewStyle.List,
) {
    fun normalized(): EngineSettings {
        val normOrder = EngineCatalog.normalizeOrder(autoOrder)
        val normIncluded = autoIncluded.filter { it in EngineCatalog.allIds }.toSet()
        val normSelected = if (selectedId == EngineCatalog.AUTO_ID || EngineCatalog.find(selectedId)?.visible == true) {
            selectedId
        } else {
            EngineCatalog.AUTO_ID
        }
        return copy(
            selectedId = normSelected,
            autoOrder = normOrder,
            autoIncluded = normIncluded,
        )
    }

    /** The ordered list of included engine titles previewed inside the Auto card. */
    fun autoPreviewChain(limit: Int = 5): String {
        val included = autoOrder.filter { it in autoIncluded }
        if (included.isEmpty()) return ""
        val head = included.take(limit).joinToString("  →  ") { EngineCatalog.titleFor(it) }
        return if (included.size > limit) "$head  →  …" else head
    }

    fun toJson(): JSONObject = JSONObject()
        .put("selectedId", selectedId)
        .put("autoEnabled", autoEnabled)
        .put("autoOrder", JSONArray(autoOrder))
        .put("autoIncluded", JSONArray(autoIncluded.toList()))
        .put("networkMemory", networkMemory)
        .put("smartRace", smartRace)
        .put("learnOrder", learnOrder)
        .put("autoReconnect", autoReconnect)
        .put("failover", failover)
        .put("exitRotation", exitRotation)
        .put("chainWarp", chainSelections.warp.id)
        .put("chainPsiphon", chainSelections.psiphon.id)
        .put("chainDirect", chainSelections.direct.id)
        .put("chainTor", chainSelections.tor.id)
        .put("chainLantern", chainSelections.lantern.id)
        .put("chainUrnetwork", chainSelections.urnetwork.id)
        .put("manualFirewall", manualFirewall.toJson())
        .put("fields", fields.toJson())
        .put("viewStyle", viewStyle.name)

    /**
     * Serializes this state into Rust `zero_engines::config::EngineBundleConfig`
     * JSON (snake_case fields, `#[serde(default)]`-compatible) for JNI calls.
     */
    fun toEngineBundleJson(): JSONObject {
        val autoObj = JSONObject()
            .put("enabled", autoEnabled)
            .put("order", JSONArray(autoOrder.filter { it != EngineCatalog.AUTO_ID }))
            .put("included", JSONArray(autoIncluded.filter { it != EngineCatalog.AUTO_ID }.sorted()))
            .put("network_memory", networkMemory)
            .put("smart_race", smartRace)
            .put("learn_order", learnOrder)
            .put("auto_reconnect", autoReconnect)
            .put("failover", failover)
            .put("exit_rotation", exitRotation)

        val chainsObj = JSONObject()
            .put("warp_psiphon", chainSelections.warp == WarpChain.PSIPHON_EXIT || chainSelections.psiphon == PsiphonUnder.WARP)
            .put("direct_tor", chainSelections.direct == DirectChain.TOR || chainSelections.tor == TorUnder.DIRECT)
            .put("direct_psiphon", chainSelections.direct == DirectChain.PSIPHON || chainSelections.psiphon == PsiphonUnder.DIRECT)
            .put("direct_urnetwork", chainSelections.direct == DirectChain.URNETWORK || chainSelections.urnetwork == UrnetworkUnder.DIRECT)
            .put("unbounded", chainSelections.lantern == LanternVia.UNBOUNDED)

        val fwEntries = JSONObject()
        manualFirewall.entries.forEach { (engine, cfg) ->
            val carrierMap = JSONObject()
            cfg.byCarrier.forEach { (carrier, ov) ->
                if (!ov.isEmpty) {
                    val ovJson = JSONObject()
                    if (ov.sni.isNotBlank()) ovJson.put("sni", ov.sni)
                    if (ov.host.isNotBlank()) ovJson.put("host", ov.host)
                    if (ov.host.isNotBlank() && ov.port != null) ovJson.put("port", ov.port)
                    if (ov.resolver.isNotBlank()) ovJson.put("resolver", ov.resolver)
                    if (ovJson.length() > 0) carrierMap.put(carrier.id, ovJson)
                }
            }
            if (carrierMap.length() > 0) fwEntries.put(engine.id, carrierMap)
        }

        val outlinePrefixWire = when (fields.outlinePrefix.lowercase()) {
            "tls hello", "tls_hello" -> "tls_hello"
            "http post", "post" -> "post"
            "http get", "get" -> "get"
            "ssh" -> "ssh"
            else -> "none"
        }
        val fluxcoreWire = when (fields.fluxcoreMode.uppercase()) {
            "WG" -> "wg"
            "AWG" -> "awg"
            "WG-TLS" -> "wg_tls"
            else -> "auto"
        }
        val warpWire = when (fields.warpMode) {
            "WireGuard" -> "wireguard"
            "MASQUE H2", "MASQUE H3" -> "masque"
            else -> "auto"
        }
        val warpRecipe = ""
        val selectedWire = if (autoEnabled) EngineCatalog.AUTO_ID else selectedId

        fun linesOrEmpty(s: String): JSONArray =
            if (s.isBlank()) JSONArray() else JSONArray(s.lines().map { it.trim() }.filter { it.isNotEmpty() })

        fun docOrEmpty(s: String): JSONArray =
            if (s.isBlank()) JSONArray() else JSONArray(listOf(s.trim()))

        return JSONObject()
            .put("auto", autoObj)
            .put("chains", chainsObj)
            .put("firewall", JSONObject().put("entries", fwEntries))
            .put("selected_engine", selectedWire)
            .put("direct_preset", fields.directShapingPreset)
            .put("outline_prefix", outlinePrefixWire)
            .put("outline_keys", linesOrEmpty(fields.outlineSsconfUrl))
            .put("opera_region", fields.operaRegion)
            .put("opera_fake_sni", fields.operaFakeSni)
            .put("fluxcore_transport", fluxcoreWire)
            .put("openrung_relay", fields.openrungRelay)
            .put("sstp_servers", linesOrEmpty(fields.sstpServer))
            .put("openvpn_profiles", docOrEmpty(fields.openvpnProfileName))
            .put("wireguard_configs", docOrEmpty(fields.wireguardConfig))
            .put("amnezia_configs", docOrEmpty(fields.amneziaConfig))
            .put("v2_fragment", fields.v2FragmentMode)
            .put("v2_mux", fields.v2MuxMode)
            .put("v2_noise", fields.v2Noise)
            .put("quic_privacy_accepted", fields.quicPrivacyAccepted)
            .put("quic_links", linesOrEmpty(fields.quicLinks))
            .put("dnstt_domain", fields.dnsttDomain)
            .put("dnstt_pubkey_hex", fields.dnsttPubkeyHex)
            .put("dnstt_resolver", fields.dnsttResolver)
            .put("warp_outer_transport", warpWire)
            .put("warp_link_recipe", warpRecipe)
            .put("cloudflare_worker_host", fields.cloudflareWorkerHost)
            .put("cloudflare_uuid", fields.cloudflareUuid)
            .put("cloudflare_ws_path", fields.cloudflareWsPath)
            .put("tor_bridges", linesOrEmpty(fields.torBridgeLine))
            .put("snowflake_bridges", linesOrEmpty(fields.snowflakeBridgeLine))
            .put("naive_url", fields.naiveProxyUrl)
            .put("shadowtls_config", fields.shadowTlsConfig)
            .put("mtproto_links", linesOrEmpty(fields.mtprotoLink))
            .put("lantern_outbounds_json", docOrEmpty(fields.lanternJsonHint))
            .put("unbounded_freddie_url", fields.unboundedFreddieUrl)
            .put("unbounded_egress_url", fields.unboundedEgressUrl)
            .put("geph_secret_or_user", fields.gephAccount)
            .put("geph_exit_country", fields.gephExit)
            .put("urnetwork_auth", fields.urnetworkJwt)
            .put("urnetwork_exit_country", fields.urnetworkExit)
            .put("game_dns_port", fields.gameDnsPort.coerceIn(1, 65535))
            .put("game_dns_user_resolvers", JSONArray(fields.gameDnsCustomResolvers))
    }

    companion object {
        fun fromJson(o: JSONObject): EngineSettings {
            val d = EngineSettings()
            val orderArr = o.optJSONArray("autoOrder")
            val order = if (orderArr != null) {
                List(orderArr.length()) { orderArr.optString(it) }
            } else {
                d.autoOrder
            }
            val incArr = o.optJSONArray("autoIncluded")
            val included = if (incArr != null) {
                List(incArr.length()) { incArr.optString(it) }.toSet()
            } else {
                d.autoIncluded
            }
            val chains = ChainSelections(
                warp = WarpChain.entries.firstOrNull { it.id == o.optString("chainWarp") } ?: WarpChain.NONE,
                psiphon = PsiphonUnder.entries.firstOrNull { it.id == o.optString("chainPsiphon") } ?: PsiphonUnder.NONE,
                direct = DirectChain.entries.firstOrNull { it.id == o.optString("chainDirect") } ?: DirectChain.NONE,
                tor = TorUnder.entries.firstOrNull { it.id == o.optString("chainTor") } ?: TorUnder.NONE,
                lantern = LanternVia.entries.firstOrNull { it.id == o.optString("chainLantern") } ?: LanternVia.BOX,
                urnetwork = UrnetworkUnder.entries.firstOrNull { it.id == o.optString("chainUrnetwork") } ?: UrnetworkUnder.NONE,
            )
            val style = EnginesViewStyle.entries.firstOrNull { it.name == o.optString("viewStyle") } ?: d.viewStyle
            return EngineSettings(
                selectedId = o.optString("selectedId", d.selectedId),
                autoEnabled = o.optBoolean("autoEnabled", d.autoEnabled),
                autoOrder = order,
                autoIncluded = included,
                networkMemory = o.optBoolean("networkMemory", d.networkMemory),
                smartRace = o.optBoolean("smartRace", d.smartRace),
                learnOrder = o.optBoolean("learnOrder", d.learnOrder),
                autoReconnect = o.optBoolean("autoReconnect", d.autoReconnect),
                failover = o.optBoolean("failover", d.failover),
                exitRotation = o.optBoolean("exitRotation", d.exitRotation),
                chainSelections = chains,
                manualFirewall = ManualFirewallConfig.fromJson(o.optJSONObject("manualFirewall")),
                fields = EngineConfigFields.fromJson(o.optJSONObject("fields")),
                viewStyle = style,
            ).normalized()
        }
    }
}

/** Live engine runtime status shown in the Engines list, cube grid, and Home card. */
@Immutable
data class EngineState(
    val activeEngineId: String? = null,
    val activeProtocolLabel: String? = null,
    val isConnected: Boolean = false,
    val isConnecting: Boolean = false,
    val connectingStep: String? = null,
    val lastPingMs: Map<String, Long> = emptyMap(),
    val lastStatus: Map<String, String> = emptyMap(),
) {
    fun pingFor(engineId: String): Long? = lastPingMs[engineId]
}
