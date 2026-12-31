package com.zeronet.mobile.model

import androidx.compose.runtime.Immutable

/**
 * How an engine runs inside ZeroNet's Rust core.
 *
 * - [NATIVE_FULL]: built directly into ZeroNet's compiled Rust binaries (no download or external peer required).
 * - [NATIVE_CHAIN]: built-in two-layer chain folded into its base engine detail page.
 * - [BRIDGE_ADAPTER]: bridge/adapter mode requiring an account, JWT, or external peer configuration.
 */
enum class SupportTier { NATIVE_FULL, NATIVE_CHAIN, BRIDGE_ADAPTER }

enum class EngineCategory {
    All,
    BuiltIn,
    Config,
    Stealth,
    Relay,
    Pool,
    Chain;

    companion object {
        /** Visible filter chips in the Engines screen (chains are folded into their base engines). */
        val filterTabs: List<EngineCategory> = listOf(All, BuiltIn, Config, Stealth, Relay, Pool)
    }
}

enum class EnginesViewStyle { List, CubeGrid }

/**
 * The 11 engines that support manual firewall SNI / endpoint overrides.
 * Mirrors Rust `zero-config::firewall::FirewallEngine` IDs 1:1.
 */
enum class FirewallEngine(
    val id: String,
    val engineId: String,
    val sni: Boolean,
    val endpoint: Boolean,
) {
    MASQUE("masque", "masque_edge", sni = true, endpoint = true),
    DIRECT("direct", "direct", sni = true, endpoint = false),
    V2("v2", "v2_multi", sni = true, endpoint = true),
    QUIC("donated_quic", "quic", sni = true, endpoint = true),
    LANTERN("lantern", "lantern", sni = true, endpoint = true),
    SSTP("sstp", "sstp", sni = true, endpoint = true),
    OPERA("opera", "opera", sni = true, endpoint = true),
    CLOUDFLARE("cloudflare", "cloudflare", sni = true, endpoint = true),
    TOR("tor_webtunnel", "tor", sni = true, endpoint = false),
    SNOWFLAKE("tor_snowflake", "snowflake", sni = true, endpoint = false),
    DNSTT("dnstt", "dnstt", sni = false, endpoint = true),
}

enum class CarrierPreset(val id: String, val label: String) {
    Auto("auto", "Auto"),
    Mci("mci", "MCI"),
    Irancell("irancell", "Irancell"),
    Rightel("rightel", "Rightel"),
    Other("other", "Other"),
}

// ------------------------------------------------------------------ folded chain options

enum class WarpChain(val id: String) { NONE("none"), PSIPHON_EXIT("psiphon_exit"), WORKER("worker") }
enum class PsiphonUnder(val id: String) { NONE("none"), WARP("warp"), DIRECT("direct") }
enum class DirectChain(val id: String) { NONE("none"), TOR("tor"), PSIPHON("psiphon"), URNETWORK("urnetwork") }
enum class TorUnder(val id: String) { NONE("none"), DIRECT("direct") }
enum class LanternVia(val id: String) { BOX("box"), UNBOUNDED("unbounded") }
enum class UrnetworkUnder(val id: String) { NONE("none"), DIRECT("direct") }

@Immutable
data class ChainSelections(
    val warp: WarpChain = WarpChain.NONE,
    val psiphon: PsiphonUnder = PsiphonUnder.NONE,
    val direct: DirectChain = DirectChain.NONE,
    val tor: TorUnder = TorUnder.NONE,
    val lantern: LanternVia = LanternVia.BOX,
    val urnetwork: UrnetworkUnder = UrnetworkUnder.NONE,
)

// ------------------------------------------------------------------ catalog descriptor

@Immutable
data class EngineDescriptor(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: EngineCategory,
    val tier: SupportTier,
    val firewallEngine: FirewallEngine? = null,
    val visible: Boolean = true,
    val foldedInto: String? = null,
    val slowStart: Boolean = false,
)

@Immutable
data class ShapingPreset(val id: String, val label: String, val detail: String)

@Immutable
data class GameDnsPreset(val name: String, val ip: String)

/**
 * Exact canonical ZeroNet engine catalog (1:1 with Rust `zero-engines`).
 *
 * 1 meta mode (`auto`) + 25 visible manual rows + 5 folded IDs
 * (`warp_psiphon`, `direct_tor`, `direct_psiphon`, `direct_urnetwork`, `unbounded`)
 * = 30 normalized engine IDs for Auto ordering and inclusion toggles.
 */
object EngineCatalog {
    const val AUTO_ID = "auto"

    val shapingPresets: List<ShapingPreset> = listOf(
        ShapingPreset("s01", "s01 · Tiny split", "Small TCP record splits before SNI"),
        ShapingPreset("s02", "s02 · SNI midpoint", "Cuts ClientHello straight through server name"),
        ShapingPreset("s03", "s03 · Random frag", "Jittered segment sizes and short delays"),
        ShapingPreset("s04", "s04 · TCP urgent", "Urgent-pointer mixed framing"),
        ShapingPreset("s05", "s05 · Decoy TTL", "Low-TTL decoy packet ahead of hello"),
        ShapingPreset("s06", "s06 · Decoy MD5", "Bad-checksum decoy where kernel allows"),
        ShapingPreset("s07", "s07 · Two-stage", "Dual-pass ClientHello segmentation"),
        ShapingPreset("s08", "s08 · Record pad", "TLS record padding & ALPS mimicry"),
        ShapingPreset("s09", "s09 · Conservative", "Minimal safe split for strict links"),
        ShapingPreset("s10", "s10 · Aggressive", "Heavy split + noise for deep DPI"),
        ShapingPreset("s11", "s11 · Mobile fast", "Low-overhead preset tuned for LTE/5G"),
        ShapingPreset("s12", "s12 · QUIC safe", "UDP-safe fallback with clean TCP hello"),
    )

    val outlinePrefixes: List<String> = listOf("None", "TLS Hello", "HTTP POST", "HTTP GET", "SSH", "Custom")
    val operaRegions: List<String> = listOf("EU", "AS", "AM")
    val fluxcoreModes: List<String> = listOf("AUTO", "WG", "AWG", "WG-TLS")
    val warpModes: List<String> = listOf("AUTO", "WireGuard", "MASQUE H2", "MASQUE H3")
    val dnsttModes: List<String> = listOf("UDP", "DoT", "DoH")
    val mtprotoModes: List<String> = listOf("ee (FakeTLS)", "dd (Secure)", "plain")
    val ipVersions: List<String> = listOf("Auto", "IPv4", "IPv6")

    val v2FragmentModes: List<String> = listOf("off", "tcp", "record", "both")
    val v2MuxModes: List<String> = listOf("off", "smux", "yamux", "h2mux")

    val defaultGameDnsResolvers: List<GameDnsPreset> = listOf(
        GameDnsPreset("Cloudflare", "1.1.1.1"),
        GameDnsPreset("Google", "8.8.8.8"),
        GameDnsPreset("Quad9", "9.9.9.9"),
        GameDnsPreset("Radar Game", "10.202.10.10"),
        GameDnsPreset("Electro", "78.157.42.100"),
        GameDnsPreset("Shecan", "178.22.122.100"),
        GameDnsPreset("403.online", "10.202.10.202"),
        GameDnsPreset("Begzar", "185.55.226.26"),
    )

    val visibleManual: List<EngineDescriptor> = listOf(
        EngineDescriptor(
            id = "v2_multi",
            title = "V2 Multi",
            subtitle = "sing-box/Clash/URI multi-protocol, fragment, mux, noise",
            category = EngineCategory.Config,
            tier = SupportTier.NATIVE_FULL,
            firewallEngine = FirewallEngine.V2,
        ),
        EngineDescriptor(
            id = "zray",
            title = "Zray",
            subtitle = "VLESS, VMess, Trojan, SS/2022, AnyTLS, REALITY, XHTTP, uTLS",
            category = EngineCategory.Config,
            tier = SupportTier.NATIVE_FULL,
            firewallEngine = FirewallEngine.V2,
        ),
        EngineDescriptor(
            id = "masque_edge",
            title = "MASQUE Edge",
            subtitle = "MASQUE H2/H3 & edge anti-filter, Firefox/CF style",
            category = EngineCategory.BuiltIn,
            tier = SupportTier.NATIVE_FULL,
            firewallEngine = FirewallEngine.MASQUE,
        ),
        EngineDescriptor(
            id = "wireguard",
            title = "WireGuard",
            subtitle = "WireGuard & junk-packet tweaks, .conf/QR",
            category = EngineCategory.Config,
            tier = SupportTier.NATIVE_FULL,
        ),
        EngineDescriptor(
            id = "warp",
            title = "Cloudflare WARP",
            subtitle = "WireGuard / MASQUE H2 & H3",
            category = EngineCategory.BuiltIn,
            tier = SupportTier.NATIVE_FULL,
            firewallEngine = FirewallEngine.MASQUE,
        ),
        EngineDescriptor(
            id = "psiphon",
            title = "Psiphon",
            subtitle = "Built-in Rust Psiphon, OSSH/TLS-OSSH/meek",
            category = EngineCategory.BuiltIn,
            tier = SupportTier.NATIVE_FULL,
            slowStart = true,
        ),
        EngineDescriptor(
            id = "direct",
            title = "Direct DPI",
            subtitle = "Serverless ClientHello shaping s01–s12 & adaptive bypass",
            category = EngineCategory.Stealth,
            tier = SupportTier.NATIVE_FULL,
            firewallEngine = FirewallEngine.DIRECT,
        ),
        EngineDescriptor(
            id = "cloudflare",
            title = "Cloudflare",
            subtitle = "Worker VLESS/WS/XHTTP, clean IP, WARP",
            category = EngineCategory.Config,
            tier = SupportTier.NATIVE_FULL,
            firewallEngine = FirewallEngine.CLOUDFLARE,
        ),
        EngineDescriptor(
            id = "tor",
            title = "Tor + WebTunnel",
            subtitle = "Embedded Arti Tor + WebTunnel bridges",
            category = EngineCategory.Stealth,
            tier = SupportTier.NATIVE_FULL,
            firewallEngine = FirewallEngine.TOR,
            slowStart = true,
        ),
        EngineDescriptor(
            id = "snowflake",
            title = "Tor Snowflake",
            subtitle = "Volunteer bridge fronting & PT",
            category = EngineCategory.Stealth,
            tier = SupportTier.NATIVE_FULL,
            firewallEngine = FirewallEngine.SNOWFLAKE,
            slowStart = true,
        ),
        EngineDescriptor(
            id = "opera",
            title = "Opera Proxy",
            subtitle = "HTTPS CONNECT proxy, regions EU/AS/AM, fake SNI",
            category = EngineCategory.BuiltIn,
            tier = SupportTier.NATIVE_FULL,
            firewallEngine = FirewallEngine.OPERA,
        ),
        EngineDescriptor(
            id = "fluxcore",
            title = "Fluxcore",
            subtitle = "WireGuard / AmneziaWG / WG-TLS",
            category = EngineCategory.BuiltIn,
            tier = SupportTier.NATIVE_FULL,
        ),
        EngineDescriptor(
            id = "openrung",
            title = "OpenRung",
            subtitle = "uTLS-shaped relay transport",
            category = EngineCategory.Relay,
            tier = SupportTier.BRIDGE_ADAPTER,
        ),
        EngineDescriptor(
            id = "sstp",
            title = "SSTP Proxy",
            subtitle = "MS-SSTP over TLS, custom SNI, PPP framing",
            category = EngineCategory.Relay,
            tier = SupportTier.NATIVE_FULL,
            firewallEngine = FirewallEngine.SSTP,
        ),
        EngineDescriptor(
            id = "openvpn",
            title = "OpenVPN",
            subtitle = ".ovpn profiles & VPN Gate list",
            category = EngineCategory.Pool,
            tier = SupportTier.NATIVE_FULL,
            slowStart = true,
        ),
        EngineDescriptor(
            id = "amnezia",
            title = "AmneziaWG",
            subtitle = "Obfuscated WireGuard Jc/Jmin/Jmax/S1/S2/H1–H4",
            category = EngineCategory.Config,
            tier = SupportTier.NATIVE_FULL,
        ),
        EngineDescriptor(
            id = "outline",
            title = "Outline",
            subtitle = "Shadowsocks + prefix obfuscation & ssconf://",
            category = EngineCategory.Config,
            tier = SupportTier.NATIVE_FULL,
        ),
        EngineDescriptor(
            id = "quic",
            title = "Hysteria2 / TUIC",
            subtitle = "QUIC/H3, Salamander, Juicity pin",
            category = EngineCategory.Config,
            tier = SupportTier.NATIVE_FULL,
            firewallEngine = FirewallEngine.QUIC,
        ),
        EngineDescriptor(
            id = "naive",
            title = "NaiveProxy",
            subtitle = "HTTP/2 CONNECT padded stealth proxy",
            category = EngineCategory.Stealth,
            tier = SupportTier.NATIVE_FULL,
        ),
        EngineDescriptor(
            id = "shadowtls",
            title = "ShadowTLS v3",
            subtitle = "TLS handshake mimicry + Shadowsocks",
            category = EngineCategory.Stealth,
            tier = SupportTier.NATIVE_FULL,
        ),
        EngineDescriptor(
            id = "mtproto",
            title = "MTProto FakeTLS",
            subtitle = "Telegram FakeTLS proxy plain/dd/ee",
            category = EngineCategory.Stealth,
            tier = SupportTier.NATIVE_FULL,
        ),
        EngineDescriptor(
            id = "dnstt",
            title = "DNS Tunnel",
            subtitle = "MasterDns + DNSTT Base32/TXT/Noise",
            category = EngineCategory.Stealth,
            tier = SupportTier.NATIVE_FULL,
            firewallEngine = FirewallEngine.DNSTT,
            slowStart = true,
        ),
        EngineDescriptor(
            id = "lantern",
            title = "Lantern Config",
            subtitle = "sing-box/Lantern JSON outbounds",
            category = EngineCategory.Config,
            tier = SupportTier.NATIVE_FULL,
            firewallEngine = FirewallEngine.LANTERN,
        ),
        EngineDescriptor(
            id = "geph",
            title = "Geph",
            subtitle = "Bridge/adapter; account/exit configuration",
            category = EngineCategory.Relay,
            tier = SupportTier.BRIDGE_ADAPTER,
            slowStart = true,
        ),
        EngineDescriptor(
            id = "urnetwork",
            title = "URnetwork",
            subtitle = "Bridge/adapter; account/JWT/exit",
            category = EngineCategory.Pool,
            tier = SupportTier.BRIDGE_ADAPTER,
            slowStart = false,
        ),
    )

    val folded: List<EngineDescriptor> = listOf(
        EngineDescriptor(
            id = "warp_psiphon",
            title = "WARP → Psiphon",
            subtitle = "Psiphon exit chained inside Cloudflare WARP",
            category = EngineCategory.Chain,
            tier = SupportTier.NATIVE_CHAIN,
            firewallEngine = FirewallEngine.MASQUE,
            visible = false,
            foldedInto = "warp",
            slowStart = true,
        ),
        EngineDescriptor(
            id = "direct_tor",
            title = "Direct → Tor",
            subtitle = "Tor chained over Direct DPI shaping",
            category = EngineCategory.Chain,
            tier = SupportTier.NATIVE_CHAIN,
            firewallEngine = FirewallEngine.TOR,
            visible = false,
            foldedInto = "tor",
            slowStart = true,
        ),
        EngineDescriptor(
            id = "direct_psiphon",
            title = "Direct → Psiphon",
            subtitle = "Psiphon chained over Direct DPI shaping",
            category = EngineCategory.Chain,
            tier = SupportTier.NATIVE_CHAIN,
            firewallEngine = FirewallEngine.DIRECT,
            visible = false,
            foldedInto = "psiphon",
            slowStart = true,
        ),
        EngineDescriptor(
            id = "direct_urnetwork",
            title = "Direct → URnetwork",
            subtitle = "URnetwork chained over Direct DPI shaping",
            category = EngineCategory.Chain,
            tier = SupportTier.BRIDGE_ADAPTER,
            firewallEngine = FirewallEngine.DIRECT,
            visible = false,
            foldedInto = "urnetwork",
            slowStart = false,
        ),
        EngineDescriptor(
            id = "unbounded",
            title = "Unbounded",
            subtitle = "Unbounded outbound variant folded under Lantern",
            category = EngineCategory.Config,
            tier = SupportTier.BRIDGE_ADAPTER,
            firewallEngine = FirewallEngine.LANTERN,
            visible = false,
            foldedInto = "lantern",
            slowStart = false,
        ),
    )

    val all: List<EngineDescriptor> = visibleManual + folded

    val allIds: List<String> = all.map { it.id }

    val foldedIds: Set<String> = folded.map { it.id }.toSet()

    val defaultAutoOrder: List<String> = allIds

    val defaultAutoIncluded: Set<String> = setOf(
        // Exact 1:1 match with Rust zero-engines AutoSettings::default() (16 engines).
        "v2_multi",
        "zray",
        "masque_edge",
        "warp",
        "psiphon",
        "direct",
        "cloudflare",
        "tor",
        "snowflake",
        "opera",
        "fluxcore",
        "sstp",
        "openvpn",
        "warp_psiphon",
        "direct_tor",
        "direct_psiphon",
    )

    private val byId: Map<String, EngineDescriptor> = all.associateBy { it.id }

    fun find(id: String): EngineDescriptor? = byId[id]

    fun titleFor(id: String): String = when (id) {
        AUTO_ID -> "Auto"
        else -> byId[id]?.title ?: id
    }

    fun visibleRowIdFor(id: String): String = byId[id]?.foldedInto ?: id

    fun hasChainOptions(engineId: String): Boolean =
        engineId in setOf("warp", "psiphon", "direct", "tor", "lantern", "urnetwork")

    fun resolveEffectiveId(choiceId: String, chains: ChainSelections): String = when (choiceId) {
        "warp" -> if (chains.warp == WarpChain.PSIPHON_EXIT) "warp_psiphon" else "warp"
        "psiphon" -> when (chains.psiphon) {
            PsiphonUnder.WARP -> "warp_psiphon"
            PsiphonUnder.DIRECT -> "direct_psiphon"
            PsiphonUnder.NONE -> "psiphon"
        }
        "direct" -> when (chains.direct) {
            DirectChain.TOR -> "direct_tor"
            DirectChain.PSIPHON -> "direct_psiphon"
            DirectChain.URNETWORK -> "direct_urnetwork"
            DirectChain.NONE -> "direct"
        }
        "tor" -> if (chains.tor == TorUnder.DIRECT) "direct_tor" else "tor"
        "lantern" -> if (chains.lantern == LanternVia.UNBOUNDED) "unbounded" else "lantern"
        "urnetwork" -> if (chains.urnetwork == UrnetworkUnder.DIRECT) "direct_urnetwork" else "urnetwork"
        else -> choiceId
    }

    fun chainSummary(engineId: String, chains: ChainSelections): String? = when (engineId) {
        "warp" -> when (chains.warp) {
            WarpChain.NONE -> null
            WarpChain.PSIPHON_EXIT -> "Psiphon exit"
            WarpChain.WORKER -> "Over Worker"
        }
        "psiphon" -> when (chains.psiphon) {
            PsiphonUnder.NONE -> null
            PsiphonUnder.WARP -> "Over WARP"
            PsiphonUnder.DIRECT -> "Over Direct"
        }
        "direct" -> when (chains.direct) {
            DirectChain.NONE -> null
            DirectChain.TOR -> "Tor exit"
            DirectChain.PSIPHON -> "Psiphon exit"
            DirectChain.URNETWORK -> "URnetwork exit"
        }
        "tor" -> if (chains.tor == TorUnder.DIRECT) "Over Direct" else null
        "lantern" -> if (chains.lantern == LanternVia.UNBOUNDED) "Unbounded" else null
        "urnetwork" -> if (chains.urnetwork == UrnetworkUnder.DIRECT) "Over Direct" else null
        else -> null
    }

    fun firewallFor(engineId: String): FirewallEngine? = byId[engineId]?.firewallEngine

    fun filterByCategory(category: EngineCategory): List<EngineDescriptor> =
        if (category == EngineCategory.All) visibleManual else visibleManual.filter { it.category == category }

    fun normalizeOrder(saved: List<String>): List<String> {
        val valid = saved.filter { it in byId }.distinct()
        val missing = defaultAutoOrder.filter { it !in valid }
        return valid + missing
    }
}

// ------------------------------------------------------------------ firewall validation

enum class FirewallInputError {
    SNI_INVALID,
    HOST_INVALID,
    HOST_HAS_PORT,
    PORT_INVALID,
    PORT_WITHOUT_HOST,
    RESOLVER_INVALID,
}

object EngineFirewallValidator {
    private val labelRegex = Regex("^[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?$")
    private val ipv4Regex = Regex("^(?:\\d{1,3}\\.){3}\\d{1,3}$")
    private val ipv6CharsRegex = Regex("^[0-9A-Fa-f:.]+$")

    /** Normalizes a hostname by stripping optional schemes, paths, whitespace, and trailing dots. */
    fun normalizeDomain(raw: String): String {
        val s = raw.trim()
        if (s.isEmpty()) return ""
        val withoutScheme = s.substringAfter("://", s)
        val withoutPath = withoutScheme.substringBefore('/').substringBefore('?').substringBefore('#')
        return withoutPath.trimEnd('.').lowercase()
    }

    fun sniError(raw: String): FirewallInputError? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        if ("://" in trimmed || '/' in trimmed || '?' in trimmed || '#' in trimmed) {
            return FirewallInputError.SNI_INVALID
        }
        val clean = trimmed.trimEnd('.')
        if (clean.length !in 1..253 || ':' in clean || ' ' in clean || '.' !in clean) {
            return FirewallInputError.SNI_INVALID
        }
        if (isValidIpv4(clean)) return FirewallInputError.SNI_INVALID
        val labels = clean.split('.')
        if (labels.any { !labelRegex.matches(it) }) return FirewallInputError.SNI_INVALID
        return null
    }

    fun resolverError(raw: String): FirewallInputError? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        if (trimmed.any { it.isWhitespace() || it.code < 0x20 || it.code == 0x7f }) {
            return FirewallInputError.RESOLVER_INVALID
        }
        val lower = trimmed.lowercase()
        val authority = when {
            lower.startsWith("https://") -> {
                val rest = lower.removePrefix("https://")
                rest.substringBefore('/')
            }
            lower.startsWith("dot:") -> lower.removePrefix("dot:")
            lower.startsWith("udp:") -> lower.removePrefix("udp:")
            "://" in lower -> return FirewallInputError.RESOLVER_INVALID
            else -> lower
        }
        if (authority.isEmpty()) return FirewallInputError.RESOLVER_INVALID
        return if (isValidAddrOptionalPort(authority)) null else FirewallInputError.RESOLVER_INVALID
    }

    fun endpointError(hostRaw: String, portRaw: String, isResolver: Boolean = false): FirewallInputError? {
        if (isResolver) {
            if (portRaw.isNotBlank()) return FirewallInputError.RESOLVER_INVALID
            return resolverError(hostRaw)
        }
        val host = hostRaw.trim()
        val port = portRaw.trim()
        if (host.isEmpty() && port.isEmpty()) return null
        if (host.isEmpty() && port.isNotEmpty()) return FirewallInputError.PORT_WITHOUT_HOST
        if ("://" in host || '/' in host || '?' in host || '#' in host || ' ' in host) {
            return FirewallInputError.HOST_INVALID
        }
        if (isBracketedIpv6WithPort(host) || isHostWithPort(host)) {
            return FirewallInputError.HOST_HAS_PORT
        }
        val unbracketed = host.removePrefix("[").removeSuffix("]")
        val validHost = isValidIpv4(unbracketed) || isValidIpv6(unbracketed) || isValidDomain(unbracketed)
        if (!validHost) {
            return FirewallInputError.HOST_INVALID
        }
        if (port.isNotEmpty()) {
            val n = port.toIntOrNull()
            if (n == null || n !in 1..65535) return FirewallInputError.PORT_INVALID
        }
        return null
    }

    private fun isValidAddrOptionalPort(raw: String): Boolean {
        if (raw.startsWith('[')) {
            val close = raw.indexOf(']')
            if (close < 0) return false
            val ip = raw.substring(1, close)
            if (!isValidIpv6(ip)) return false
            val rest = raw.substring(close + 1)
            if (rest.isEmpty()) return true
            if (!rest.startsWith(':')) return false
            val port = rest.substring(1).toIntOrNull() ?: return false
            return port in 1..65535
        }
        val colons = raw.count { it == ':' }
        return when {
            colons == 0 -> isValidIpv4(raw) || isValidDomain(raw)
            colons == 1 -> {
                val host = raw.substringBefore(':')
                val port = raw.substringAfter(':').toIntOrNull() ?: return false
                (isValidIpv4(host) || isValidDomain(host)) && port in 1..65535
            }
            else -> isValidIpv6(raw)
        }
    }

    fun parsePort(raw: String): Int? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val n = trimmed.toIntOrNull() ?: return null
        return n.takeIf { it in 1..65535 }
    }

    fun normalizeHost(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        return trimmed.trimEnd('.')
    }

    private fun isValidIpv4(s: String): Boolean {
        if (!ipv4Regex.matches(s)) return false
        return s.split('.').all { part ->
            val n = part.toIntOrNull() ?: return false
            n in 0..255
        }
    }

    private fun isValidIpv6(s: String): Boolean {
        if (':' !in s || !ipv6CharsRegex.matches(s)) return false
        val doubleColons = s.split("::").size - 1
        if (doubleColons > 1) return false
        val groups = s.split(':').filter { it.isNotEmpty() }
        return if (doubleColons == 1) groups.size in 1..7 else groups.size == 8
    }

    private fun isValidDomain(s: String): Boolean {
        val clean = s.trimEnd('.')
        if (clean.length !in 1..253 || '.' !in clean) return false
        return clean.split('.').all { labelRegex.matches(it) }
    }

    private fun isBracketedIpv6WithPort(host: String): Boolean =
        host.startsWith('[') && "]:" in host

    private fun isHostWithPort(host: String): Boolean {
        if (host.startsWith('[') && host.endsWith(']')) return false
        val colons = host.count { it == ':' }
        return colons == 1 && host.substringAfter(':').isNotEmpty()
    }
}
