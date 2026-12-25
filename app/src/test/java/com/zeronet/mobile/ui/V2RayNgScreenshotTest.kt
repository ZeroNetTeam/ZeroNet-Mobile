package com.zeronet.mobile.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.zeronet.mobile.model.ConnState
import com.zeronet.mobile.model.ConnectTarget
import com.zeronet.mobile.model.Settings
import com.zeronet.mobile.model.ThemeMode
import com.zeronet.mobile.model.UiStyle
import com.zeronet.mobile.ui.settings.SettingsActions
import com.zeronet.mobile.ui.settings.SettingsScreen
import com.zeronet.mobile.ui.settings.SettingsUiState
import com.zeronet.mobile.ui.shell.Tab
import com.zeronet.mobile.ui.theme.ZeroTheme
import com.zeronet.mobile.ui.v2rayng.V2RayNgGroup
import com.zeronet.mobile.ui.v2rayng.V2RayNgProfilesView
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class V2RayNgScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val groups: List<Pair<String, V2RayNgGroup>> = listOf(
        "all" to V2RayNgGroup.All,
        "fastest" to V2RayNgGroup.Fastest,
        "mine" to V2RayNgGroup.Mine,
        "sub:s1" to V2RayNgGroup.Sub("s1", "My provider"),
    )

    private fun captureV2RayNg(
        name: String,
        dark: Boolean,
        conn: ConnState,
        target: ConnectTarget,
        activeKey: String?,
        selectedKey: String?,
        upRate: Long,
        downRate: Long,
    ) {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            ZeroTheme(themeMode = if (dark) ThemeMode.Dark else ThemeMode.Light) {
                V2RayNgProfilesView(
                    groups = groups,
                    selectedGroupKey = "all",
                    selectedGroup = V2RayNgGroup.All,
                    allServers = Fixtures.servers,
                    visibleServers = Fixtures.servers,
                    conn = conn,
                    upRate = upRate,
                    downRate = downRate,
                    selectedTarget = target,
                    activeKey = activeKey,
                    selectedKey = selectedKey,
                )
            }
        }
        compose.mainClock.advanceTimeBy(1_600)
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/$name.png")
    }

    @Test
    fun v2rayng_connected_dark() {
        val connected = ConnState.Connected(
            server = Fixtures.germany,
            since = Fixtures.NOW - 754_000,
            delayMs = 142,
            pool = 6,
        )
        captureV2RayNg(
            name = "v2rayng_connected_dark",
            dark = true,
            conn = connected,
            target = ConnectTarget.Specific("de1"),
            activeKey = "de1",
            selectedKey = "de1",
            upRate = Fixtures.stats.upRate,
            downRate = Fixtures.stats.downRate,
        )
    }

    @Test
    fun v2rayng_idle_light() {
        captureV2RayNg(
            name = "v2rayng_idle_light",
            dark = false,
            conn = ConnState.Idle,
            target = ConnectTarget.Fastest,
            activeKey = null,
            selectedKey = null,
            upRate = 0L,
            downRate = 0L,
        )
    }

    @Test
    fun settings_ui_style_dark() {
        val state = SettingsUiState(
            settings = Settings(uiStyle = UiStyle.ZeroNet),
            connected = true,
            subscriptions = Fixtures.subscriptions,
            knownCountries = listOf("DE", "NL", "FI"),
            discoveredCount = 11,
            versionName = "0.1.0",
            versionCode = 1,
        )
        compose.shot("settings_ui_style_dark", tab = Tab.Settings) {
            SettingsScreen(state, SettingsActions(), initialQuery = "style")
        }
    }
}
