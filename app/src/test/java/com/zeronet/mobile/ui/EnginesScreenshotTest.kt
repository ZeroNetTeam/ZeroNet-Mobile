package com.zeronet.mobile.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.zeronet.mobile.model.CarrierPreset
import com.zeronet.mobile.model.ChainSelections
import com.zeronet.mobile.model.ConnState
import com.zeronet.mobile.model.ConnectTarget
import com.zeronet.mobile.model.DirectChain
import com.zeronet.mobile.model.EngineCatalog
import com.zeronet.mobile.model.EngineConfigFields
import com.zeronet.mobile.model.EngineFirewallConfig
import com.zeronet.mobile.model.EngineSettings
import com.zeronet.mobile.model.EngineState
import com.zeronet.mobile.model.EnginesViewStyle
import com.zeronet.mobile.model.FirewallEngine
import com.zeronet.mobile.model.ManualFirewallConfig
import com.zeronet.mobile.model.ThemeMode
import com.zeronet.mobile.ui.engines.AutoSettingsScreen
import com.zeronet.mobile.ui.engines.EngineDetailScreen
import com.zeronet.mobile.ui.engines.EnginesScreen
import com.zeronet.mobile.ui.engines.GameDnsToolScreen
import com.zeronet.mobile.ui.engines.LocalEngineTokens
import com.zeronet.mobile.ui.engines.rememberEngineTokens
import com.zeronet.mobile.ui.home.HomeScreen
import com.zeronet.mobile.ui.home.HomeState
import com.zeronet.mobile.ui.shell.Tab
import com.zeronet.mobile.ui.shell.ZeroRoot
import com.zeronet.mobile.ui.theme.ZeroTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val PHONE = "w411dp-h891dp-xxhdpi"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = PHONE)
class EnginesScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val sampleRuntime = EngineState(
        activeEngineId = "v2_multi",
        isConnected = true,
        lastPingMs = mapOf(
            "v2_multi" to 142L,
            "zray" to 218L,
            "masque_edge" to 390L,
            "wireguard" to 712L,
            "warp" to 184L,
            "psiphon" to 1120L,
            "direct" to 260L,
        ),
    )

    private val listSettings = EngineSettings(
        selectedId = EngineCatalog.AUTO_ID,
        autoEnabled = true,
        viewStyle = EnginesViewStyle.List,
        chainSelections = ChainSelections(
            warp = com.zeronet.mobile.model.WarpChain.PSIPHON_EXIT,
            direct = DirectChain.TOR,
        ),
    )

    private val gridSettings = listSettings.copy(
        selectedId = "masque_edge",
        autoEnabled = false,
        viewStyle = EnginesViewStyle.CubeGrid,
    )

    @Test
    fun engines_design1_dark() = compose.shot("engines_design1_dark", dark = true, tab = Tab.Engines) {
        EnginesScreen(
            settings = listSettings,
            runtime = sampleRuntime,
        )
    }

    @Test
    fun engines_design1_light() = compose.shot("engines_design1_light", dark = false, tab = Tab.Engines) {
        EnginesScreen(
            settings = listSettings.copy(selectedId = "zray", autoEnabled = false),
            runtime = sampleRuntime.copy(activeEngineId = "zray"),
        )
    }

    @Test
    fun engines_cube_grid_dark() = compose.shot("engines_cube_grid_dark", dark = true, tab = Tab.Engines) {
        EnginesScreen(
            settings = gridSettings,
            runtime = sampleRuntime.copy(activeEngineId = "masque_edge"),
        )
    }

    @Test
    fun engines_auto_settings_dark() = compose.engineSubShot("engines_auto_settings_dark", dark = true) {
        AutoSettingsScreen(
            settings = listSettings.copy(exitRotation = true),
            onBack = {},
            onToggleMaster = {},
            onMove = { _, _ -> },
            onInclude = { _, _ -> },
            onUpdateOption = {},
        )
    }

    @Test
    fun engines_detail_direct_firewall_dark() = compose.engineSubShot("engines_detail_direct_firewall_dark", dark = true) {
        val fw = ManualFirewallConfig().updateEngine(
            FirewallEngine.MASQUE,
            EngineFirewallConfig(activeCarrier = CarrierPreset.Mci)
                .withCarrierSni(CarrierPreset.Mci, "edge.example.com")
                .withEndpoint("162.159.198.1", 443),
        )
        EngineDetailScreen(
            engine = EngineCatalog.find("masque_edge")!!,
            settings = listSettings.copy(
                manualFirewall = fw,
                fields = EngineConfigFields(directShapingPreset = "s02"),
            ),
            connected = true,
            onBack = {},
            onUpdateSettings = {},
            onUpdateChains = {},
            onSaveFirewall = { _, _ -> },
            initialFirewallExpanded = true,
        )
    }

    @Test
    fun engines_detail_direct_chain_dark() = compose.engineSubShot("engines_detail_direct_chain_dark", dark = true) {
        val fw = ManualFirewallConfig().updateEngine(
            FirewallEngine.DIRECT,
            EngineFirewallConfig(activeCarrier = CarrierPreset.Irancell)
                .withCarrierSni(CarrierPreset.Irancell, "static.example.org"),
        )
        EngineDetailScreen(
            engine = EngineCatalog.find("direct")!!,
            settings = listSettings.copy(
                chainSelections = ChainSelections(direct = DirectChain.TOR),
                manualFirewall = fw,
                fields = EngineConfigFields(directShapingPreset = "s05"),
            ),
            connected = false,
            onBack = {},
            onUpdateSettings = {},
            onUpdateChains = {},
            onSaveFirewall = { _, _ -> },
            initialFirewallExpanded = true,
        )
    }

    @Test
    fun home_with_engine_card_dark() = compose.shot("home_with_engine_card_dark", dark = true, tab = Tab.Home) {
        HomeScreen(
            state = HomeState(
                conn = ConnState.Connected(server = Fixtures.germany, since = Fixtures.NOW - 754_000, delayMs = 142, pool = 6),
                stats = Fixtures.stats,
                target = ConnectTarget.Fastest,
                now = Fixtures.NOW,
                selectedEngineLabel = "Auto",
                activeEngineLabel = "V2 Multi",
                engineAutoEnabled = true,
            ),
            onOrbClick = {},
            onRetry = {},
            onPickServer = {},
            onPickEngine = {},
        )
    }

    @Test
    fun engines_tools_bottom_dark() = compose.shot("engines_tools_bottom_dark", dark = true, tab = Tab.Engines) {
        EnginesScreen(
            settings = listSettings,
            runtime = sampleRuntime,
            initialScrollIndex = 5,
        )
    }

    @Test
    fun engines_gamedns_tool_dark() = compose.engineSubShot("engines_gamedns_tool_dark", dark = true) {
        GameDnsToolScreen(
            settings = listSettings,
            onBack = {},
            onUpdateFields = {},
        )
    }

    @Test
    fun engines_detail_geph_bridge_dark() = compose.engineSubShot("engines_detail_geph_bridge_dark", dark = true) {
        EngineDetailScreen(
            engine = EngineCatalog.find("geph")!!,
            settings = listSettings,
            connected = false,
            onBack = {},
            onUpdateSettings = {},
            onUpdateChains = {},
            onSaveFirewall = { _, _ -> },
        )
    }
}

private fun ComposeContentTestRule.engineSubShot(
    name: String,
    dark: Boolean = true,
    style: EnginesViewStyle = EnginesViewStyle.List,
    content: @androidx.compose.runtime.Composable () -> Unit,
) {
    mainClock.autoAdvance = false
    setContent {
        ZeroTheme(themeMode = if (dark) ThemeMode.Dark else ThemeMode.Light) {
            val sx = rememberEngineTokens(style)
            ZeroRoot(showBottomBar = false, tab = Tab.Engines, onTab = {}) {
                CompositionLocalProvider(LocalEngineTokens provides sx, content = content)
            }
        }
    }
    mainClock.advanceTimeBy(1_600)
    onRoot().captureRoboImage("build/outputs/roborazzi/$name.png")
}
