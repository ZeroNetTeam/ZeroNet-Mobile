package com.zeronet.mobile.ui.engines

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp
import com.zeronet.mobile.ui.icons.ZeroIcons

/**
 * Lightweight 24-dp outline icons for the Engines UI, matching [ZeroIcons]
 * stroke width (1.8), round caps, and round joins without pulling in
 * `material-icons-extended`.
 */
object EngineIcons {
    private const val STROKE = 1.8f

    private fun icon(
        name: String,
        autoMirror: Boolean = false,
        vararg paths: String,
        filled: List<String> = emptyList(),
    ): ImageVector {
        val b = ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = autoMirror,
        )
        paths.forEach { d ->
            b.addPath(
                pathData = addPathNodes(d),
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = STROKE,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
        filled.forEach { d ->
            b.addPath(pathData = addPathNodes(d), fill = SolidColor(Color.Black), pathFillType = PathFillType.EvenOdd)
        }
        return b.build()
    }

    val Sparkle = icon(
        "engine_sparkle", false,
        "M12 3.5l1.6 4.9 4.9 1.6-4.9 1.6L12 16.5l-1.6-4.9-4.9-1.6 4.9-1.6Z",
        "M18.5 15.5l.7 2.1 2.1.7-2.1.7-.7 2.1-.7-2.1-2.1-.7 2.1-.7Z",
    )
    val Layers = icon(
        "engine_layers", false,
        "M12 4 3.5 8.5 12 13l8.5-4.5Z",
        "M3.5 12.5 12 17l8.5-4.5",
        "M3.5 16.5 12 21l8.5-4.5",
    )
    val Cloud = icon(
        "engine_cloud", false,
        "M7 18h10.5a3.5 3.5 0 0 0 .6-6.95A5.5 5.5 0 0 0 7.4 9.5 4.25 4.25 0 0 0 7 18Z",
    )
    val Plane = icon(
        "engine_plane", false,
        "M3.5 11.5 20.5 4l-6.5 16.5-2.8-6.2Z",
        "M11.2 14.3 20.5 4",
    )
    val Route = icon(
        "engine_route", false,
        "M6 19a2 2 0 1 1 0-4 2 2 0 0 1 0 4Z",
        "M18 9a2 2 0 1 1 0-4 2 2 0 0 1 0 4Z",
        "M8 17h4.5a3.5 3.5 0 0 0 0-7h-1a3.5 3.5 0 0 1 0-7H16",
    )
    val Key = icon(
        "engine_key", false,
        "M9 15.5a4 4 0 1 1 0-8 4 4 0 0 1 0 8Z",
        "M12.5 11.5H21",
        "M17.5 11.5V15",
        "M20.5 11.5V14",
    )
    val Sun = icon(
        "engine_sun", false,
        "M12 16a4 4 0 1 1 0-8 4 4 0 0 1 0 8Z",
        "M12 2.5v2.2", "M12 19.3v2.2",
        "M2.5 12h2.2", "M19.3 12h2.2",
        "M5.3 5.3l1.6 1.6", "M17.1 17.1l1.6 1.6",
        "M18.7 5.3l-1.6 1.6", "M6.9 17.1l-1.6 1.6",
    )
    val Mask = icon(
        "engine_mask", false,
        "M4 7.5c0-1.1.9-2 2-2h12a2 2 0 0 1 2 2v3.5c0 4.5-3.6 7.5-8 7.5s-8-3-8-7.5Z",
        "M8 11.5c1-1 2.2-1 3 0",
        "M13 11.5c1-1 2.2-1 3 0",
    )
    val Snowflake = icon(
        "engine_snowflake", false,
        "M12 3v18", "M4.2 7.5l15.6 9", "M19.8 7.5l-15.6 9",
        "M9.5 4.8L12 6.8l2.5-2", "M9.5 19.2L12 17.2l2.5 2",
    )
    val Terminal = icon(
        "engine_terminal", false,
        "M4.5 6.5h15a1.5 1.5 0 0 1 1.5 1.5v8a1.5 1.5 0 0 1-1.5 1.5h-15A1.5 1.5 0 0 1 3 16V8a1.5 1.5 0 0 1 1.5-1.5Z",
        "M7.5 10l2.5 2-2.5 2",
        "M12 14h4.5",
    )
    val Dns = icon(
        "engine_dns", false,
        "M4 5.5h16a1 1 0 0 1 1 1v3a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1v-3a1 1 0 0 1 1-1Z",
        "M4 13.5h16a1 1 0 0 1 1 1v3a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1v-3a1 1 0 0 1 1-1Z",
        filled = listOf(
            "M7 8a.9.9 0 1 1 0-1.8A.9.9 0 0 1 7 8Z",
            "M7 16a.9.9 0 1 1 0-1.8A.9.9 0 0 1 7 16Z",
        ),
    )
    val Lantern = icon(
        "engine_lantern", false,
        "M9 4.5h6", "M10.5 2.5h3",
        "M8.5 7.5h7l1.2 4.5-1.2 5.5h-7L7.3 12Z",
        "M9.5 19.5h5",
    )
    val Gamepad = icon(
        "engine_gamepad", false,
        "M6.5 8.5h11a4 4 0 0 1 3.8 5.2l-1 3A2.4 2.4 0 0 1 16 17l-1.5-2h-5L8 17a2.4 2.4 0 0 1-4.3-.3l-1-3A4 4 0 0 1 6.5 8.5Z",
        "M7.5 11v3", "M6 12.5h3",
        filled = listOf(
            "M16.2 11.7a.85.85 0 1 1 0-1.7.85.85 0 0 1 0 1.7Z",
            "M18.2 13.6a.85.85 0 1 1 0-1.7.85.85 0 0 1 0 1.7Z",
        ),
    )
    val Broom = icon(
        "engine_broom", false,
        "M15.5 4.5l4 4",
        "M17.5 6.5L11 13",
        "M5.5 19.5l3.5-8 5 5-8 3.5Z",
    )
    val ListView = icon(
        "engine_list", false,
        "M8 6.5h12", "M8 12h12", "M8 17.5h12",
        filled = listOf(
            "M4.5 7.4a.9.9 0 1 1 0-1.8.9.9 0 0 1 0 1.8Z",
            "M4.5 12.9a.9.9 0 1 1 0-1.8.9.9 0 0 1 0 1.8Z",
            "M4.5 18.4a.9.9 0 1 1 0-1.8.9.9 0 0 1 0 1.8Z",
        ),
    )
    val GridView = icon(
        "engine_grid", false,
        "M4 4h6.5v6.5H4Z", "M13.5 4H20v6.5h-6.5Z",
        "M4 13.5h6.5V20H4Z", "M13.5 13.5H20V20h-6.5Z",
    )
    val ChevronUp = icon("engine_chevron_up", false, "M6 14.5l6-6 6 6")
    val ChevronDown = icon("engine_chevron_down", false, "M6 9.5l6 6 6-6")
    val Tower = icon(
        "engine_tower", false,
        "M12 10v11", "M8 21h8", "M9.5 16h5",
        "M6.5 6.5a7.8 7.8 0 0 1 11 0",
        "M9 9a4.2 4.2 0 0 1 6 0",
        filled = listOf("M12 11a1.2 1.2 0 1 1 0-2.4 1.2 1.2 0 0 1 0 2.4Z"),
    )
    val Hub = icon(
        "engine_hub", false,
        "M12 7.5a2.5 2.5 0 1 1 0-5 2.5 2.5 0 0 1 0 5Z",
        "M5.5 20.5a2.5 2.5 0 1 1 0-5 2.5 2.5 0 0 1 0 5Z",
        "M18.5 20.5a2.5 2.5 0 1 1 0-5 2.5 2.5 0 0 1 0 5Z",
        "M10.7 7.2L6.8 15.8", "M13.3 7.2l3.9 8.6", "M8 18h8",
    )
    val Send = icon(
        "engine_send", false,
        "M21 4L3.5 10.8l6.8 2.9 2.9 6.8Z",
        "M10.3 13.7L21 4",
    )
    val CheckCircle = icon(
        "engine_check_circle", false,
        "M21 12a9 9 0 1 1-18 0 9 9 0 0 1 18 0Z",
        "M8.5 12.5l2.5 2.5 4.8-5.2",
    )
    val Tune = ZeroIcons.Sliders
    val Shield = ZeroIcons.Shield
    val Lock = ZeroIcons.Lock
    val Bolt = ZeroIcons.Bolt
    val Globe = ZeroIcons.Globe
    val Settings = ZeroIcons.Settings
    val Back = ZeroIcons.Back
    val Refresh = ZeroIcons.Refresh
    val Info = ZeroIcons.Info
    val Link = ZeroIcons.Link
    val Wifi = ZeroIcons.Wifi

    fun forEngine(id: String): ImageVector = when (id) {
        "auto" -> Sparkle
        "v2_multi" -> Layers
        "zray" -> Plane
        "masque_edge" -> Shield
        "wireguard" -> Key
        "warp" -> Sun
        "psiphon" -> Cloud
        "direct" -> Bolt
        "cloudflare" -> Cloud
        "tor" -> Mask
        "snowflake" -> Snowflake
        "opera" -> Globe
        "fluxcore" -> Route
        "openrung" -> Layers
        "sstp" -> Lock
        "openvpn" -> Shield
        "amnezia" -> Terminal
        "outline" -> Key
        "quic" -> Bolt
        "naive" -> Mask
        "shadowtls" -> Lock
        "mtproto" -> Send
        "dnstt" -> Dns
        "lantern" -> Lantern
        "geph" -> Hub
        "urnetwork" -> Hub
        "warp_psiphon" -> Layers
        "direct_tor" -> Mask
        "direct_psiphon" -> Cloud
        "direct_urnetwork" -> Hub
        "unbounded" -> Hub
        else -> Sparkle
    }
}
