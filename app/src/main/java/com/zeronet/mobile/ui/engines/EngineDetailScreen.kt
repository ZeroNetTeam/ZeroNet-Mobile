package com.zeronet.mobile.ui.engines

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import com.zeronet.mobile.R
import com.zeronet.mobile.model.CarrierPreset
import com.zeronet.mobile.model.ChainSelections
import com.zeronet.mobile.model.DirectChain
import com.zeronet.mobile.model.EngineCatalog
import com.zeronet.mobile.model.EngineConfigFields
import com.zeronet.mobile.model.EngineDescriptor
import com.zeronet.mobile.model.EngineFirewallConfig
import com.zeronet.mobile.model.EngineFirewallValidator
import com.zeronet.mobile.model.EngineSettings
import com.zeronet.mobile.model.FirewallEngine
import com.zeronet.mobile.model.FirewallInputError
import com.zeronet.mobile.model.LanternVia
import com.zeronet.mobile.model.PsiphonUnder
import com.zeronet.mobile.model.SupportTier
import com.zeronet.mobile.model.TorUnder
import com.zeronet.mobile.model.UrnetworkUnder
import com.zeronet.mobile.model.WarpChain
import com.zeronet.mobile.ui.theme.Vazirmatn

@Composable
fun EngineDetailScreen(
    engine: EngineDescriptor,
    settings: EngineSettings,
    connected: Boolean,
    onBack: () -> Unit,
    onUpdateSettings: ((EngineSettings) -> EngineSettings) -> Unit,
    onUpdateChains: ((ChainSelections) -> ChainSelections) -> Unit,
    onSaveFirewall: (FirewallEngine, EngineFirewallConfig) -> Unit,
    initialFirewallExpanded: Boolean = false,
) {
    val sx = LocalEngineTokens.current
    val updateFields: ((EngineConfigFields) -> EngineConfigFields) -> Unit = { transform ->
        onUpdateSettings { it.copy(fields = transform(it.fields)) }
    }

    SubPage(
        title = engine.title,
        subtitle = engine.subtitle,
        onBack = onBack,
    ) {
        if (engine.tier == SupportTier.BRIDGE_ADAPTER) {
            item(key = "bridge-note") {
                SNote(
                    text = stringResource(R.string.engines_bridge_note, engine.title),
                    tone = sx.warn,
                )
            }
        }

        if (connected) {
            item(key = "connected-note") {
                SNote(
                    text = stringResource(R.string.engines_apply_next_connect),
                    tone = sx.accent,
                )
            }
        }

        if (EngineCatalog.hasChainOptions(engine.id)) {
            item(key = "chain") {
                ChainUnderSection(
                    engineId = engine.id,
                    chains = settings.chainSelections,
                    onUpdate = onUpdateChains,
                )
            }
        }

        item(key = "engine-config") {
            EngineSpecificConfigSection(
                engineId = engine.id,
                fields = settings.fields,
                onUpdateFields = updateFields,
            )
        }

        engine.firewallEngine?.let { fw ->
            item(key = "manual-firewall") {
                ManualFirewallSection(
                    engine = fw,
                    config = settings.manualFirewall.forEngine(fw),
                    initiallyExpanded = initialFirewallExpanded,
                    onSave = { next -> onSaveFirewall(fw, next) },
                )
            }
        }

        item(key = "auto-include") {
            val included = engine.id in settings.autoIncluded
            SGroup(title = stringResource(R.string.engines_auto_membership)) {
                SToggleRow(
                    icon = EngineIcons.Sparkle,
                    title = stringResource(R.string.engines_include_in_auto),
                    subtitle = stringResource(R.string.engines_include_in_auto_sub),
                    checked = included,
                    onChange = { on ->
                        onUpdateSettings { s ->
                            s.copy(autoIncluded = if (on) s.autoIncluded + engine.id else s.autoIncluded - engine.id)
                        }
                    },
                )
            }
        }
    }
}

// ------------------------------------------------------------------ folded chain selector

@Composable
fun ChainUnderSection(
    engineId: String,
    chains: ChainSelections,
    onUpdate: ((ChainSelections) -> ChainSelections) -> Unit,
) {
    when (engineId) {
        "warp" -> SGroup(
            title = stringResource(R.string.chain_title_warp),
            footer = stringResource(R.string.chain_footer_generic, "Cloudflare WARP"),
        ) {
            SRadioRow("WARP only", "Traffic exits directly through Cloudflare WARP", chains.warp == WarpChain.NONE) {
                onUpdate { it.copy(warp = WarpChain.NONE) }
            }
            RowDivider()
            SRadioRow("Psiphon exit", "Two-layer chain: WARP first, Psiphon selects exit (warp_psiphon)", chains.warp == WarpChain.PSIPHON_EXIT) {
                onUpdate { it.copy(warp = WarpChain.PSIPHON_EXIT) }
            }
            RowDivider()
            SRadioRow("WARP over Worker", "Run WARP WireGuard over your own Cloudflare Worker VLESS link", chains.warp == WarpChain.WORKER) {
                onUpdate { it.copy(warp = WarpChain.WORKER) }
            }
        }
        "psiphon" -> SGroup(
            title = stringResource(R.string.chain_title_under),
            footer = stringResource(R.string.chain_footer_generic, "Psiphon"),
        ) {
            SRadioRow("None", "Psiphon connects directly", chains.psiphon == PsiphonUnder.NONE) {
                onUpdate { it.copy(psiphon = PsiphonUnder.NONE) }
            }
            RowDivider()
            SRadioRow("Over WARP", "Two-layer chain: Psiphon inside WARP (warp_psiphon)", chains.psiphon == PsiphonUnder.WARP) {
                onUpdate { it.copy(psiphon = PsiphonUnder.WARP) }
            }
            RowDivider()
            SRadioRow("Over Direct", "Psiphon carried through Direct DPI shaping (direct_psiphon)", chains.psiphon == PsiphonUnder.DIRECT) {
                onUpdate { it.copy(psiphon = PsiphonUnder.DIRECT) }
            }
        }
        "direct" -> SGroup(
            title = stringResource(R.string.chain_title_direct),
            footer = stringResource(R.string.chain_footer_generic, "Direct DPI"),
        ) {
            SRadioRow("Direct only", "Serverless ClientHello shaping without an exit server", chains.direct == DirectChain.NONE) {
                onUpdate { it.copy(direct = DirectChain.NONE) }
            }
            RowDivider()
            SRadioRow("Tor over Direct", "Tor WebTunnel bridges carried over Direct DPI (direct_tor)", chains.direct == DirectChain.TOR) {
                onUpdate { it.copy(direct = DirectChain.TOR) }
            }
            RowDivider()
            SRadioRow("Psiphon over Direct", "Psiphon exit carried over Direct DPI (direct_psiphon)", chains.direct == DirectChain.PSIPHON) {
                onUpdate { it.copy(direct = DirectChain.PSIPHON) }
            }
            RowDivider()
            SRadioRow("URnetwork over Direct", "URnetwork tunnel carried over Direct DPI (direct_urnetwork)", chains.direct == DirectChain.URNETWORK) {
                onUpdate { it.copy(direct = DirectChain.URNETWORK) }
            }
        }
        "tor" -> SGroup(
            title = stringResource(R.string.chain_title_under),
            footer = stringResource(R.string.chain_footer_generic, "Tor + WebTunnel"),
        ) {
            SRadioRow("None", "WebTunnel bridges connect directly", chains.tor == TorUnder.NONE) {
                onUpdate { it.copy(tor = TorUnder.NONE) }
            }
            RowDivider()
            SRadioRow("Over Direct", "WebTunnel handshake carried through Direct DPI (direct_tor)", chains.tor == TorUnder.DIRECT) {
                onUpdate { it.copy(tor = TorUnder.DIRECT) }
            }
        }
        "lantern" -> SGroup(
            title = stringResource(R.string.chain_title_lantern),
            footer = stringResource(R.string.chain_footer_generic, "Lantern Config"),
        ) {
            SRadioRow("Lantern JSON", "Run sing-box / Lantern outbound JSON definitions (lantern)", chains.lantern == LanternVia.BOX) {
                onUpdate { it.copy(lantern = LanternVia.BOX) }
            }
            RowDivider()
            SRadioRow("Unbounded", "Volunteer WebRTC peer transport folded into Lantern (unbounded)", chains.lantern == LanternVia.UNBOUNDED) {
                onUpdate { it.copy(lantern = LanternVia.UNBOUNDED) }
            }
        }
        "urnetwork" -> SGroup(
            title = stringResource(R.string.chain_title_under),
            footer = stringResource(R.string.chain_footer_generic, "URnetwork"),
        ) {
            SRadioRow("None", "URnetwork connects directly", chains.urnetwork == UrnetworkUnder.NONE) {
                onUpdate { it.copy(urnetwork = UrnetworkUnder.NONE) }
            }
            RowDivider()
            SRadioRow("Over Direct", "URnetwork login and tunnel carried over Direct DPI (direct_urnetwork)", chains.urnetwork == UrnetworkUnder.DIRECT) {
                onUpdate { it.copy(urnetwork = UrnetworkUnder.DIRECT) }
            }
        }
    }
}

// ------------------------------------------------------------------ engine-specific config

@Composable
private fun EngineSpecificConfigSection(
    engineId: String,
    fields: EngineConfigFields,
    onUpdateFields: ((EngineConfigFields) -> EngineConfigFields) -> Unit,
) {
    val sx = LocalEngineTokens.current
    when (engineId) {
        "direct" -> SGroup(
            title = stringResource(R.string.engine_cfg_shaping),
            footer = stringResource(R.string.engine_cfg_shaping_footer),
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Active preset: ${isolateLtr(fields.directShapingPreset)}",
                    style = TextStyle(fontFamily = Vazirmatn, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = sx.accent),
                )
                EngineCatalog.shapingPresets.chunked(3).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { preset ->
                            SChip(
                                text = preset.id.uppercase(),
                                selected = fields.directShapingPreset == preset.id,
                                centered = true,
                                onClick = { onUpdateFields { it.copy(directShapingPreset = preset.id) } },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
                val current = EngineCatalog.shapingPresets.firstOrNull { it.id == fields.directShapingPreset }
                if (current != null) {
                    Text(
                        "${current.label} — ${current.detail}",
                        style = TextStyle(fontFamily = Vazirmatn, fontSize = 12.5.sp, color = sx.textDim),
                    )
                }
            }
        }
        "v2_multi" -> SGroup(title = stringResource(R.string.engine_cfg_title)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("TLS Fragment", style = TextStyle(fontFamily = Vazirmatn, fontSize = 13.sp, color = sx.textDim))
                SSegmented(
                    options = EngineCatalog.v2FragmentModes,
                    selected = fields.v2FragmentMode,
                    label = { it.uppercase() },
                    onSelect = { m -> onUpdateFields { it.copy(v2FragmentMode = m) } },
                )
                Text("Multiplex (Mux)", style = TextStyle(fontFamily = Vazirmatn, fontSize = 13.sp, color = sx.textDim))
                SSegmented(
                    options = EngineCatalog.v2MuxModes,
                    selected = fields.v2MuxMode,
                    label = { it.uppercase() },
                    onSelect = { m -> onUpdateFields { it.copy(v2MuxMode = m) } },
                )
            }
            RowDivider()
            SToggleRow(EngineIcons.Wifi, "UDP Noise", "Send lightweight padding packets before UDP flows", fields.v2Noise) { on ->
                onUpdateFields { it.copy(v2Noise = on) }
            }
        }
        "warp" -> SGroup(title = stringResource(R.string.engine_cfg_title)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Transport mode", style = TextStyle(fontFamily = Vazirmatn, fontSize = 13.sp, color = sx.textDim))
                SSegmented(
                    options = EngineCatalog.warpModes,
                    selected = fields.warpMode,
                    label = { it },
                    onSelect = { mode -> onUpdateFields { it.copy(warpMode = mode) } },
                )
            }
        }
        "opera" -> SGroup(title = stringResource(R.string.engine_cfg_title)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Proxy region", style = TextStyle(fontFamily = Vazirmatn, fontSize = 13.sp, color = sx.textDim))
                SSegmented(
                    options = EngineCatalog.operaRegions,
                    selected = fields.operaRegion,
                    label = { it },
                    onSelect = { reg -> onUpdateFields { it.copy(operaRegion = reg) } },
                )
                Text("Fake SNI (optional)", style = TextStyle(fontFamily = Vazirmatn, fontSize = 13.sp, color = sx.textDim))
                SField(
                    value = fields.operaFakeSni,
                    onChange = { v -> onUpdateFields { it.copy(operaFakeSni = v.take(253)) } },
                    placeholder = "Engine default",
                    ltr = true,
                )
            }
        }
        "fluxcore" -> SGroup(title = stringResource(R.string.engine_cfg_title)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("WireGuard carrier mode", style = TextStyle(fontFamily = Vazirmatn, fontSize = 13.sp, color = sx.textDim))
                SSegmented(
                    options = EngineCatalog.fluxcoreModes,
                    selected = fields.fluxcoreMode,
                    label = { it },
                    onSelect = { m -> onUpdateFields { it.copy(fluxcoreMode = m) } },
                )
            }
        }
        "outline" -> SGroup(title = stringResource(R.string.engine_cfg_title)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Prefix obfuscation preset", style = TextStyle(fontFamily = Vazirmatn, fontSize = 13.sp, color = sx.textDim))
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EngineCatalog.outlinePrefixes.forEach { preset ->
                        SChip(
                            text = preset,
                            selected = fields.outlinePrefix == preset,
                            onClick = { onUpdateFields { it.copy(outlinePrefix = preset) } },
                        )
                    }
                }
                Text("Access key or ssconf:// URL", style = TextStyle(fontFamily = Vazirmatn, fontSize = 13.sp, color = sx.textDim))
                SField(
                    value = fields.outlineSsconfUrl,
                    onChange = { v -> onUpdateFields { it.copy(outlineSsconfUrl = v) } },
                    placeholder = "ss://… or ssconf://…",
                    ltr = true,
                )
            }
        }
        "cloudflare" -> SGroup(title = stringResource(R.string.engine_cfg_title)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Worker host", style = TextStyle(fontFamily = Vazirmatn, fontSize = 13.sp, color = sx.textDim))
                SField(fields.cloudflareWorkerHost, { v -> onUpdateFields { it.copy(cloudflareWorkerHost = v) } }, "worker.example.workers.dev", ltr = true)
                Text("UUID", style = TextStyle(fontFamily = Vazirmatn, fontSize = 13.sp, color = sx.textDim))
                SField(fields.cloudflareUuid, { v -> onUpdateFields { it.copy(cloudflareUuid = v) } }, "00000000-0000-0000-0000-000000000000", ltr = true)
                Text("WebSocket / XHTTP path", style = TextStyle(fontFamily = Vazirmatn, fontSize = 13.sp, color = sx.textDim))
                SField(fields.cloudflareWsPath, { v -> onUpdateFields { it.copy(cloudflareWsPath = v) } }, "/", ltr = true)
            }
        }
        "tor" -> SGroup(title = stringResource(R.string.engine_cfg_title)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("WebTunnel bridge line (optional)", style = TextStyle(fontFamily = Vazirmatn, fontSize = 13.sp, color = sx.textDim))
                SField(fields.torBridgeLine, { v -> onUpdateFields { it.copy(torBridgeLine = v) } }, "webtunnel [ip]:443 … url=https://…", singleLine = false, minHeight = 76.dp, ltr = true)
            }
        }
        "snowflake" -> SGroup(title = stringResource(R.string.engine_cfg_title)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Snowflake bridge line(s)", style = TextStyle(fontFamily = Vazirmatn, fontSize = 13.sp, color = sx.textDim))
                SField(fields.snowflakeBridgeLine, { v -> onUpdateFields { it.copy(snowflakeBridgeLine = v) } }, "snowflake 192.0.2.3:80 … url=https://… front=…", singleLine = false, minHeight = 76.dp, ltr = true)
            }
        }
        "openrung" -> SGroup(title = stringResource(R.string.engine_cfg_title)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Relay URL / endpoint", style = TextStyle(fontFamily = Vazirmatn, fontSize = 13.sp, color = sx.textDim))
                SField(fields.openrungRelay, { v -> onUpdateFields { it.copy(openrungRelay = v) } }, "relay.example.com:443", ltr = true)
            }
        }
        "wireguard" -> SGroup(title = stringResource(R.string.engine_cfg_title)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("WireGuard config (.conf)", style = TextStyle(fontFamily = Vazirmatn, fontSize = 13.sp, color = sx.textDim))
                SField(fields.wireguardConfig, { v -> onUpdateFields { it.copy(wireguardConfig = v) } }, "[Interface] / [Peer]", singleLine = false, minHeight = 84.dp, ltr = true)
            }
        }
        "quic" -> SGroup(title = stringResource(R.string.engine_cfg_title)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Hysteria2 / TUIC / Juicity links", style = TextStyle(fontFamily = Vazirmatn, fontSize = 13.sp, color = sx.textDim))
                SField(fields.quicLinks, { v -> onUpdateFields { it.copy(quicLinks = v) } }, "hysteria2://… or tuic://…", singleLine = false, minHeight = 76.dp, ltr = true)
            }
            RowDivider()
            SToggleRow(EngineIcons.Shield, "Accept UDP/QUIC privacy notice", "Acknowledge that QUIC reveals server endpoint characteristics", fields.quicPrivacyAccepted) { on ->
                onUpdateFields { it.copy(quicPrivacyAccepted = on) }
            }
        }
        "sstp" -> SGroup(title = stringResource(R.string.engine_cfg_title)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("SSTP server (host:port)", style = TextStyle(fontFamily = Vazirmatn, fontSize = 13.sp, color = sx.textDim))
                SField(fields.sstpServer, { v -> onUpdateFields { it.copy(sstpServer = v) } }, "vpn.example.com:443", ltr = true)
                Text("Username", style = TextStyle(fontFamily = Vazirmatn, fontSize = 13.sp, color = sx.textDim))
                SField(fields.sstpUsername, { v -> onUpdateFields { it.copy(sstpUsername = v) } }, "vpn", ltr = true)
                Text("Custom SNI (optional)", style = TextStyle(fontFamily = Vazirmatn, fontSize = 13.sp, color = sx.textDim))
                SField(fields.sstpSni, { v -> onUpdateFields { it.copy(sstpSni = v) } }, "Engine default", ltr = true)
            }
        }
        "openvpn" -> SGroup(title = stringResource(R.string.engine_cfg_title)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Active .ovpn profile / VPN Gate entry", style = TextStyle(fontFamily = Vazirmatn, fontSize = 13.sp, color = sx.textDim))
                SField(fields.openvpnProfileName, { v -> onUpdateFields { it.copy(openvpnProfileName = v) } }, "No profile selected", ltr = true)
            }
        }
        "amnezia" -> SGroup(title = stringResource(R.string.engine_cfg_title)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Junk & header parameters", style = TextStyle(fontFamily = Vazirmatn, fontSize = 13.sp, color = sx.textDim))
                SField(fields.amneziaPreset, { v -> onUpdateFields { it.copy(amneziaPreset = v) } }, "Jc=4 / Jmin=40 / Jmax=70", ltr = true)
            }
        }
        "naive" -> SGroup(title = stringResource(R.string.engine_cfg_title)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("NaiveProxy endpoint URL", style = TextStyle(fontFamily = Vazirmatn, fontSize = 13.sp, color = sx.textDim))
                SField(fields.naiveProxyUrl, { v -> onUpdateFields { it.copy(naiveProxyUrl = v) } }, "https://user:pass@host:443", ltr = true)
            }
        }
        "shadowtls" -> SGroup(title = stringResource(R.string.engine_cfg_title)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("ShadowTLS share link (shadowtls://)", style = TextStyle(fontFamily = Vazirmatn, fontSize = 13.sp, color = sx.textDim))
                SField(fields.shadowTlsConfig, { v -> onUpdateFields { it.copy(shadowTlsConfig = v) } }, "shadowtls://pass@host:443?sni=gateway.icloud.com", ltr = true)
            }
        }
        "mtproto" -> SGroup(title = stringResource(R.string.engine_cfg_title)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Secret mode", style = TextStyle(fontFamily = Vazirmatn, fontSize = 13.sp, color = sx.textDim))
                SSegmented(EngineCatalog.mtprotoModes, fields.mtprotoMode, { it }) { m ->
                    onUpdateFields { it.copy(mtprotoMode = m) }
                }
                Text("MTProto proxy link", style = TextStyle(fontFamily = Vazirmatn, fontSize = 13.sp, color = sx.textDim))
                SField(fields.mtprotoLink, { v -> onUpdateFields { it.copy(mtprotoLink = v) } }, "tg://proxy?server=…&port=443&secret=ee…", ltr = true)
            }
        }
        "dnstt" -> SGroup(title = stringResource(R.string.engine_cfg_title)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Resolver protocol", style = TextStyle(fontFamily = Vazirmatn, fontSize = 13.sp, color = sx.textDim))
                SSegmented(EngineCatalog.dnsttModes, fields.dnsttMode, { it }) { m ->
                    onUpdateFields { it.copy(dnsttMode = m) }
                }
                Text("Tunnel domain", style = TextStyle(fontFamily = Vazirmatn, fontSize = 13.sp, color = sx.textDim))
                SField(fields.dnsttDomain, { v -> onUpdateFields { it.copy(dnsttDomain = v) } }, "t.example.com", ltr = true)
                Text("Public key (64 hex chars)", style = TextStyle(fontFamily = Vazirmatn, fontSize = 13.sp, color = sx.textDim))
                SField(fields.dnsttPubkeyHex, { v -> onUpdateFields { it.copy(dnsttPubkeyHex = v) } }, "0123abcd…", ltr = true)
                Text("Resolver (udp: / dot: / https://)", style = TextStyle(fontFamily = Vazirmatn, fontSize = 13.sp, color = sx.textDim))
                SField(fields.dnsttResolver, { v -> onUpdateFields { it.copy(dnsttResolver = v) } }, "https://1.1.1.1/dns-query", ltr = true)
            }
        }
        "lantern" -> SGroup(title = stringResource(R.string.engine_cfg_title)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("sing-box / Lantern outbound JSON", style = TextStyle(fontFamily = Vazirmatn, fontSize = 13.sp, color = sx.textDim))
                SField(fields.lanternJsonHint, { v -> onUpdateFields { it.copy(lanternJsonHint = v) } }, "{ \"type\": \"vless\", … }", singleLine = false, minHeight = 84.dp, ltr = true)
                Text("Unbounded broker URL (optional)", style = TextStyle(fontFamily = Vazirmatn, fontSize = 13.sp, color = sx.textDim))
                SField(fields.unboundedFreddieUrl, { v -> onUpdateFields { it.copy(unboundedFreddieUrl = v) } }, "https://broker.example", ltr = true)
                Text("Unbounded egress URL (optional)", style = TextStyle(fontFamily = Vazirmatn, fontSize = 13.sp, color = sx.textDim))
                SField(fields.unboundedEgressUrl, { v -> onUpdateFields { it.copy(unboundedEgressUrl = v) } }, "https://egress.example", ltr = true)
            }
        }
        "geph" -> SGroup(title = stringResource(R.string.engine_cfg_title)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Account / token", style = TextStyle(fontFamily = Vazirmatn, fontSize = 13.sp, color = sx.textDim))
                SField(fields.gephAccount, { v -> onUpdateFields { it.copy(gephAccount = v) } }, "Account ID or password", password = true, ltr = true)
                Text("Preferred exit", style = TextStyle(fontFamily = Vazirmatn, fontSize = 13.sp, color = sx.textDim))
                SField(fields.gephExit, { v -> onUpdateFields { it.copy(gephExit = v) } }, "Auto", ltr = true)
            }
        }
        "urnetwork" -> SGroup(title = stringResource(R.string.engine_cfg_title)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("JWT / auth token", style = TextStyle(fontFamily = Vazirmatn, fontSize = 13.sp, color = sx.textDim))
                SField(fields.urnetworkJwt, { v -> onUpdateFields { it.copy(urnetworkJwt = v) } }, "eyJ…", password = true, ltr = true)
                Text("Preferred exit region", style = TextStyle(fontFamily = Vazirmatn, fontSize = 13.sp, color = sx.textDim))
                SField(fields.urnetworkExit, { v -> onUpdateFields { it.copy(urnetworkExit = v) } }, "Auto", ltr = true)
            }
        }
        else -> SGroup(title = stringResource(R.string.engine_cfg_title)) {
            SRow(
                icon = EngineIcons.forEngine(engineId),
                title = "Built-in Rust engine",
                subtitle = "Compiled directly into ZeroNet. No separate core download is required; manage profiles from the Servers tab.",
            )
        }
    }
}

// ------------------------------------------------------------------ collapsible Manual Firewall

@Composable
fun ManualFirewallSection(
    engine: FirewallEngine,
    config: EngineFirewallConfig,
    initiallyExpanded: Boolean = false,
    onSave: (EngineFirewallConfig) -> Unit,
) {
    val sx = LocalEngineTokens.current
    var openSni by remember { mutableStateOf(initiallyExpanded && engine.sni) }
    var openEndpoint by remember { mutableStateOf(initiallyExpanded && engine.endpoint) }
    var sniDraft by remember(config) {
        mutableStateOf(
            CarrierPreset.entries.associateWith { config.forCarrier(it).sni },
        )
    }
    var sniErrors by remember(config) { mutableStateOf(emptySet<CarrierPreset>()) }
    var host by remember(config) { mutableStateOf(config.endpoint.host) }
    var port by remember(config) { mutableStateOf(config.endpoint.port?.toString().orEmpty()) }
    var resolver by remember(config) { mutableStateOf(config.endpoint.resolver) }
    var endpointError by remember(config) { mutableStateOf<FirewallInputError?>(null) }
    var note by remember { mutableStateOf<String?>(null) }

    SGroup(
        title = stringResource(R.string.fw_section_title),
        footer = stringResource(R.string.fw_section_footer),
    ) {
        if (engine.sni) {
            SRow(
                icon = EngineIcons.Globe,
                title = stringResource(R.string.fw_sni_title),
                subtitle = if (config.hasAnySni) stringResource(R.string.fw_custom_set) else stringResource(R.string.fw_engine_default),
                onClick = { openSni = !openSni },
            )
            AnimatedVisibility(visible = openSni) {
                Column(
                    Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        stringResource(R.string.fw_sni_hint),
                        style = TextStyle(fontFamily = Vazirmatn, fontSize = 12.5.sp, color = sx.textDim),
                    )
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CarrierPreset.entries.forEach { preset ->
                            SChip(
                                text = preset.label,
                                selected = config.activeCarrier == preset,
                                onClick = {
                                    onSave(config.copy(activeCarrier = preset))
                                    note = "Carrier preset saved."
                                },
                            )
                        }
                    }
                    val editCarrier = config.activeCarrier
                    val draftValue = sniDraft[editCarrier].orEmpty()
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "${editCarrier.label} SNI",
                            style = TextStyle(fontFamily = Vazirmatn, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = sx.accent),
                        )
                        STag(if (draftValue.isBlank()) "Default" else "Custom", if (draftValue.isBlank()) sx.textDim else sx.accent)
                    }
                    SField(
                        value = draftValue,
                        onChange = { v ->
                            sniDraft = sniDraft.toMutableMap().apply { put(editCarrier, v.take(253)) }
                            sniErrors = sniErrors - editCarrier
                            note = null
                        },
                        placeholder = stringResource(R.string.fw_engine_default),
                        ltr = true,
                    )
                    if (editCarrier in sniErrors) {
                        Text(
                            stringResource(R.string.fw_err_sni),
                            style = TextStyle(fontFamily = Vazirmatn, fontSize = 12.sp, color = sx.bad),
                        )
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SButton(
                            text = stringResource(R.string.action_save),
                            onClick = {
                                val err = EngineFirewallValidator.sniError(draftValue)
                                if (err != null) {
                                    sniErrors = sniErrors + editCarrier
                                } else {
                                    val clean = EngineFirewallValidator.normalizeDomain(draftValue)
                                    onSave(config.withCarrierSni(editCarrier, clean))
                                    note = "Saved. Takes effect on next connect."
                                }
                            },
                            modifier = Modifier.weight(1f),
                        )
                        SButton(
                            text = stringResource(R.string.fw_reset),
                            onClick = {
                                sniDraft = CarrierPreset.entries.associateWith { "" }
                                sniErrors = emptySet()
                                onSave(config.withoutSnis())
                                note = "Reset to engine default."
                            },
                            primary = false,
                            enabled = config.hasAnySni || config.activeCarrier != CarrierPreset.Auto,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        if (engine.sni && engine.endpoint) RowDivider()

        if (engine.endpoint) {
            val isDnstt = engine == FirewallEngine.DNSTT
            SRow(
                icon = EngineIcons.Dns,
                title = stringResource(if (isDnstt) R.string.fw_resolver_title else R.string.fw_endpoint_title),
                subtitle = if (config.hasAnyEndpoint) stringResource(R.string.fw_custom_set) else stringResource(R.string.fw_engine_default),
                onClick = { openEndpoint = !openEndpoint },
            )
            AnimatedVisibility(visible = openEndpoint) {
                Column(
                    Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        stringResource(if (isDnstt) R.string.fw_resolver_hint else R.string.fw_endpoint_hint),
                        style = TextStyle(fontFamily = Vazirmatn, fontSize = 12.5.sp, color = sx.textDim),
                    )
                    Text(
                        stringResource(if (isDnstt) R.string.fw_resolver_label else R.string.fw_host_label),
                        style = TextStyle(fontFamily = Vazirmatn, fontSize = 12.5.sp, color = sx.textDim),
                    )
                    SField(
                        value = if (isDnstt) resolver else host,
                        onChange = { v ->
                            val cut = v.take(253)
                            if (isDnstt) resolver = cut else host = cut
                            endpointError = null
                            note = null
                        },
                        placeholder = stringResource(R.string.fw_engine_default),
                        ltr = true,
                    )
                    if (!isDnstt) {
                        Text(
                            stringResource(R.string.fw_port_label),
                            style = TextStyle(fontFamily = Vazirmatn, fontSize = 12.5.sp, color = sx.textDim),
                        )
                        SField(
                            value = port,
                            onChange = { v ->
                                port = v.filter { it in '0'..'9' }.take(5)
                                endpointError = null
                                note = null
                            },
                            placeholder = "Default: 443",
                            ltr = true,
                            number = true,
                        )
                    }
                    endpointError?.let { err ->
                        Text(
                            firewallErrorText(err),
                            style = TextStyle(fontFamily = Vazirmatn, fontSize = 12.sp, color = sx.bad),
                        )
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SButton(
                            text = stringResource(R.string.action_save),
                            onClick = {
                                val target = if (isDnstt) resolver else host
                                val err = if (isDnstt) {
                                    EngineFirewallValidator.resolverError(target)
                                } else {
                                    EngineFirewallValidator.endpointError(target, port, isResolver = false)
                                }
                                endpointError = err
                                if (err == null) {
                                    val cleanHost = EngineFirewallValidator.normalizeHost(target)
                                    val parsedPort = if (isDnstt) null else EngineFirewallValidator.parsePort(port)
                                    if (isDnstt) {
                                        onSave(config.withEndpoint(host = "", port = null, resolver = cleanHost))
                                    } else {
                                        onSave(config.withEndpoint(host = cleanHost, port = parsedPort, resolver = ""))
                                    }
                                    note = "Saved. Takes effect on next connect."
                                }
                            },
                            modifier = Modifier.weight(1f),
                        )
                        SButton(
                            text = stringResource(R.string.fw_reset),
                            onClick = {
                                host = ""
                                port = ""
                                resolver = ""
                                endpointError = null
                                onSave(config.withoutEndpoint())
                                note = "Reset to engine default."
                            },
                            primary = false,
                            enabled = config.hasAnyEndpoint || host.isNotEmpty() || port.isNotEmpty() || resolver.isNotEmpty(),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        note?.let { msg ->
            Column(Modifier.padding(horizontal = 14.dp)) {
                Text(msg, style = TextStyle(fontFamily = Vazirmatn, fontSize = 12.sp, color = sx.accent))
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

private fun firewallErrorText(error: FirewallInputError): String = when (error) {
    FirewallInputError.SNI_INVALID -> "Enter a valid domain like example.com (without https:// or path)."
    FirewallInputError.HOST_INVALID -> "Enter a valid IPv4, IPv6, or domain name."
    FirewallInputError.HOST_HAS_PORT -> "Put the port in the Port field, not after the address."
    FirewallInputError.PORT_INVALID -> "Port must be between 1 and 65535."
    FirewallInputError.PORT_WITHOUT_HOST -> "Enter a server address before specifying a custom port."
    FirewallInputError.RESOLVER_INVALID -> "Enter a valid DNS resolver IP or hostname."
}

// ------------------------------------------------------------------ Smart & Tools sub-pages

@Composable
fun FluxToolScreen(
    settings: EngineSettings,
    onBack: () -> Unit,
    onUpdateFields: ((EngineConfigFields) -> EngineConfigFields) -> Unit,
) {
    val sx = LocalEngineTokens.current
    val f = settings.fields
    SubPage(
        title = stringResource(R.string.engines_tool_flux),
        subtitle = stringResource(R.string.engines_tool_flux_sub),
        onBack = onBack,
    ) {
        item(key = "info") {
            SNote(
                text = "Flux races eligible routes on each network and remembers the lowest-latency working path per carrier and Wi-Fi SSID.",
                tone = sx.accent,
            )
        }
        item(key = "prefs") {
            SGroup(title = "Route preferences") {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Preferred exit countries", style = TextStyle(fontFamily = Vazirmatn, fontSize = 13.sp, color = sx.textDim))
                    SField(
                        value = f.fluxPreferredCountries,
                        onChange = { v -> onUpdateFields { it.copy(fluxPreferredCountries = v.take(64)) } },
                        placeholder = "DE, NL, FI",
                        ltr = true,
                    )
                    Text("IP version", style = TextStyle(fontFamily = Vazirmatn, fontSize = 13.sp, color = sx.textDim))
                    SSegmented(
                        options = EngineCatalog.ipVersions,
                        selected = f.fluxIpVersion,
                        label = { it },
                        onSelect = { v -> onUpdateFields { it.copy(fluxIpVersion = v) } },
                    )
                }
            }
        }
    }
}

@Composable
fun GameDnsToolScreen(
    settings: EngineSettings,
    onBack: () -> Unit,
    onUpdateFields: ((EngineConfigFields) -> EngineConfigFields) -> Unit,
) {
    val sx = LocalEngineTokens.current
    val f = settings.fields
    var portDraft by remember(f.gameDnsPort) { mutableStateOf(f.gameDnsPort.toString()) }
    var portError by remember { mutableStateOf<String?>(null) }
    SubPage(
        title = stringResource(R.string.engines_tool_gamedns),
        subtitle = stringResource(R.string.engines_tool_gamedns_sub),
        onBack = onBack,
    ) {
        item(key = "note") {
            SNote(
                text = "Local UDP DNS racer & proxy forwarding gaming queries to the fastest answering resolver with automatic failover.",
                tone = sx.accent,
            )
        }
        item(key = "port") {
            SGroup(title = "Local DNS listener") {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("UDP port (1–65535, default 10853)", style = TextStyle(fontFamily = Vazirmatn, fontSize = 13.sp, color = sx.textDim))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SField(
                            value = portDraft,
                            onChange = {
                                portDraft = it.filter { c -> c in '0'..'9' }.take(5)
                                portError = null
                            },
                            placeholder = "10853",
                            ltr = true,
                            number = true,
                            modifier = Modifier.weight(1f),
                        )
                        SButton(
                            text = stringResource(R.string.action_save),
                            onClick = {
                                val parsed = portDraft.toIntOrNull()?.takeIf { it in 1..65535 }
                                if (parsed == null) {
                                    portError = "Enter a valid UDP port between 1 and 65535."
                                } else {
                                    portError = null
                                    onUpdateFields { it.copy(gameDnsPort = parsed) }
                                }
                            },
                        )
                    }
                    portError?.let { err ->
                        Text(err, style = TextStyle(fontFamily = Vazirmatn, fontSize = 12.sp, color = sx.bad))
                    }
                }
            }
        }
        item(key = "resolvers") {
            SGroup(title = "Built-in gaming resolvers") {
                EngineCatalog.defaultGameDnsResolvers.forEachIndexed { idx, preset ->
                    if (idx > 0) RowDivider(16.dp)
                    SRow(
                        icon = EngineIcons.Dns,
                        title = preset.name,
                        subtitle = isolateLtr(preset.ip),
                        titleLtr = true,
                        trailing = {
                            STag("Ready", sx.good)
                        },
                    )
                }
            }
        }
    }
}
