package com.zeronet.mobile.ui.engines

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zeronet.mobile.model.EnginesViewStyle
import com.zeronet.mobile.ui.theme.LocalReducedMotion
import com.zeronet.mobile.ui.theme.Vazirmatn
import com.zeronet.mobile.ui.theme.ZeroColors
import com.zeronet.mobile.ui.theme.ZeroTheme

/** Iran-tuned latency scale (`<300` good, `300-600` teal, `601-999` warn, `>=1000` bad). */
enum class PingQuality { GREAT, GOOD, SLOW, BAD, UNKNOWN }

fun pingQuality(ms: Long?, timedOut: Boolean = false): PingQuality = when {
    ms == null -> if (timedOut) PingQuality.BAD else PingQuality.UNKNOWN
    ms < 0 -> PingQuality.BAD
    ms < 300 -> PingQuality.GREAT
    ms <= 600 -> PingQuality.GOOD
    ms <= 999 -> PingQuality.SLOW
    else -> PingQuality.BAD
}

private val TEAL_GOOD = Color(0xFF2EC4B6)
private val CARD_SHADOW = Color(0x33000000)

@Immutable
data class EngineTokens(
    val light: Boolean,
    val bg: Color,
    val surface: Color,
    val surfaceHigh: Color,
    val stroke: Color,
    val text: Color,
    val textDim: Color,
    val textFaint: Color,
    val accent: Color,
    val onAccent: Color,
    val good: Color,
    val warn: Color,
    val bad: Color,
    val radius: Dp = 14.dp,
    val isCubeGrid: Boolean = false,
) {
    fun pingColor(ms: Long?, timedOut: Boolean = false): Color = when (pingQuality(ms, timedOut)) {
        PingQuality.GREAT -> good
        PingQuality.GOOD -> TEAL_GOOD
        PingQuality.SLOW -> warn
        PingQuality.BAD -> bad
        PingQuality.UNKNOWN -> textFaint
    }
}

/** Resolves Design 1 (warm cream / deep teal-slate / emerald) vs Design 2 (navy / violet) tokens. */
fun resolveEngineTokens(style: EnginesViewStyle, base: ZeroColors): EngineTokens {
    val amoled = base.isDark && base.bg == Color.Black
    return when (style) {
        EnginesViewStyle.List -> when {
            !base.isDark -> EngineTokens(
                light = true,
                bg = Color(0xFFF4F3EE),
                surface = Color.White,
                surfaceHigh = Color(0xFFEFEEE8),
                stroke = Color(0xFFE6E5DF),
                text = Color(0xFF1B2B2A),
                textDim = Color(0xFF6B7775),
                textFaint = Color(0xFF9AA19F),
                accent = Color(0xFF1F7A5C),
                onAccent = Color.White,
                good = Color(0xFF1F7A5C),
                warn = Color(0xFFC98A00),
                bad = Color(0xFFC0504D),
                radius = 14.dp,
                isCubeGrid = false,
            )
            amoled -> EngineTokens(
                light = false,
                bg = Color(0xFF000000),
                surface = Color(0xFF0F1013),
                surfaceHigh = Color(0xFF1A1C21),
                stroke = Color(0xFF25282E),
                text = Color(0xFFEEF3F4),
                textDim = Color(0xFF9AABB2),
                textFaint = Color(0xFF6E828B),
                accent = Color(0xFF4CD4A0),
                onAccent = Color(0xFF0E2A20),
                good = Color(0xFF4CD4A0),
                warn = Color(0xFFE0A100),
                bad = Color(0xFFE57373),
                radius = 14.dp,
                isCubeGrid = false,
            )
            else -> EngineTokens(
                light = false,
                bg = Color(0xFF14232B),
                surface = Color(0xFF1C2F38),
                surfaceHigh = Color(0xFF24414C),
                stroke = Color(0xFF28404B),
                text = Color(0xFFEEF3F4),
                textDim = Color(0xFF9AABB2),
                textFaint = Color(0xFF6E828B),
                accent = Color(0xFF4CD4A0),
                onAccent = Color(0xFF0E2A20),
                good = Color(0xFF4CD4A0),
                warn = Color(0xFFE0A100),
                bad = Color(0xFFE57373),
                radius = 14.dp,
                isCubeGrid = false,
            )
        }
        EnginesViewStyle.CubeGrid -> when {
            !base.isDark -> EngineTokens(
                light = true,
                bg = Color(0xFFF5F5F2),
                surface = Color.White,
                surfaceHigh = Color(0xFFEDEDE8),
                stroke = Color(0xFFE6E6E1),
                text = Color(0xFF16191D),
                textDim = Color(0xFF5F6670),
                textFaint = Color(0xFF9AA0A8),
                accent = Color(0xFF5E4FE0),
                onAccent = Color.White,
                good = Color(0xFF0B9A74),
                warn = Color(0xFFE07B00),
                bad = Color(0xFFD93B30),
                radius = 14.dp,
                isCubeGrid = true,
            )
            amoled -> EngineTokens(
                light = false,
                bg = Color(0xFF050505),
                surface = Color(0xFF141416),
                surfaceHigh = Color(0xFF202024),
                stroke = Color(0xFF26262B),
                text = Color(0xFFF5F5F7),
                textDim = Color(0xFF9C9CA3),
                textFaint = Color(0xFF64646B),
                accent = Color(0xFF8678F3),
                onAccent = Color.White,
                good = Color(0xFF30D158),
                warn = Color(0xFFFF9F0A),
                bad = Color(0xFFFF453A),
                radius = 14.dp,
                isCubeGrid = true,
            )
            else -> EngineTokens(
                light = false,
                bg = Color(0xFF0B1220),
                surface = Color(0xFF151E2C),
                surfaceHigh = Color(0xFF1C2738),
                stroke = Color(0xFF223047),
                text = Color(0xFFEEF2F7),
                textDim = Color(0xFF9AA6B8),
                textFaint = Color(0xFF5F6B7E),
                accent = Color(0xFF8678F3),
                onAccent = Color.White,
                good = Color(0xFF3FD1AE),
                warn = Color(0xFFFFA43A),
                bad = Color(0xFFFF6B66),
                radius = 14.dp,
                isCubeGrid = true,
            )
        }
    }
}

val LocalEngineTokens = staticCompositionLocalOf {
    resolveEngineTokens(EnginesViewStyle.List, com.zeronet.mobile.ui.theme.ZeroPalettes.dark(com.zeronet.mobile.model.Palette.GoldenDark))
}

@Composable
fun rememberEngineTokens(style: EnginesViewStyle): EngineTokens {
    val base = ZeroTheme.colors
    return remember(style, base.isDark, base.bg) { resolveEngineTokens(style, base) }
}

/** Isolates technical Latin tokens (protocol names, ports, chains) inside RTL sentences. */
fun isolateLtr(text: String): String = "\u2066$text\u2069"

// ------------------------------------------------------------------ modifiers & primitives

fun Modifier.sxCard(
    sx: EngineTokens,
    shape: Shape = RoundedCornerShape(sx.radius),
    highlight: Boolean = false,
): Modifier = this
    .then(
        if (sx.light) {
            Modifier.shadow(
                elevation = if (sx.isCubeGrid) 3.dp else 1.5.dp,
                shape = shape,
                clip = true,
                ambientColor = CARD_SHADOW,
                spotColor = CARD_SHADOW,
            )
        } else {
            Modifier.clip(shape)
        },
    )
    .background(if (highlight) lerp(sx.surface, sx.accent, 0.08f) else sx.surface)
    .then(
        when {
            highlight -> Modifier.border(1.dp, sx.accent.copy(alpha = 0.45f), shape)
            sx.isCubeGrid -> Modifier.border(1.dp, sx.stroke, shape)
            else -> Modifier
        },
    )

fun Modifier.selectionRing(selected: Boolean, color: Color, shape: Shape): Modifier =
    if (selected) this.border(1.5.dp, color, shape) else this

@Composable
fun Modifier.sxClick(
    onClick: () -> Unit,
    role: Role? = null,
): Modifier {
    val interaction = remember { MutableInteractionSource() }
    return this.clickable(interactionSource = interaction, indication = ripple(), role = role, onClick = onClick)
}

@Composable
fun Modifier.sxClick(
    source: MutableInteractionSource,
    onClick: () -> Unit,
    role: Role? = null,
): Modifier = this.clickable(interactionSource = source, indication = ripple(), role = role, onClick = onClick)

@Composable
fun Modifier.sxPressScale(source: MutableInteractionSource, pressed: Float = 0.965f): Modifier {
    if (LocalReducedMotion.current) return this
    val down by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (down) pressed else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = if (down) 1400f else 420f),
        label = "sx-press",
    )
    return this.graphicsLayer { scaleX = scale; scaleY = scale }
}

@Composable
fun SxRadio(selected: Boolean, modifier: Modifier = Modifier) {
    val sx = LocalEngineTokens.current
    val reduced = LocalReducedMotion.current
    val fill by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = if (reduced) tween(80) else spring(dampingRatio = 0.6f, stiffness = 600f),
        label = "sx-radio",
    )
    Box(
        modifier
            .size(22.dp)
            .border(1.8.dp, if (selected) sx.accent else sx.textFaint, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (fill > 0.01f) {
            Box(
                Modifier
                    .size(12.dp)
                    .graphicsLayer { scaleX = fill; scaleY = fill; alpha = fill.coerceIn(0f, 1f) }
                    .background(sx.accent, CircleShape),
            )
        }
    }
}

@Composable
fun IconBox(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    tint: Color = LocalEngineTokens.current.accent,
    filled: Boolean = false,
) {
    val sx = LocalEngineTokens.current
    Box(
        modifier
            .size(size)
            .clip(RoundedCornerShape(sx.radius.coerceAtMost(14.dp)))
            .background(if (filled) tint else tint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = if (filled) sx.onAccent else tint, modifier = Modifier.size(size * 0.5f))
    }
}

@Composable
fun STag(
    text: String,
    color: Color = LocalEngineTokens.current.accent,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .clip(RoundedCornerShape(7.dp))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 8.dp, vertical = 2.dp),
    ) {
        Text(
            text = text,
            style = TextStyle(fontFamily = Vazirmatn, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = color),
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
fun PingPill(
    ms: Long?,
    modifier: Modifier = Modifier,
    measuring: Boolean = false,
    failed: Boolean = false,
) {
    val sx = LocalEngineTokens.current
    val color = sx.pingColor(ms, timedOut = failed && ms == null)
    Row(
        modifier
            .clip(RoundedCornerShape(10.dp))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(6.dp).background(color, CircleShape))
        Spacer(Modifier.width(5.dp))
        val label = when {
            ms != null -> "$ms ms"
            measuring -> "…"
            failed -> "Timeout"
            else -> "—"
        }
        Text(
            text = label,
            style = TextStyle(
                fontFamily = Vazirmatn,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = color,
                textDirection = if (ms != null) TextDirection.Ltr else TextDirection.Content,
            ),
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
fun RowDivider(inset: Dp = 64.dp) {
    Box(Modifier.fillMaxWidth().padding(start = inset).height(1.dp).background(LocalEngineTokens.current.stroke))
}

@Composable
fun DividerLine(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(LocalEngineTokens.current.stroke))
}

@Composable
fun SChip(
    text: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    icon: ImageVector? = null,
    color: Color? = null,
    centered: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val sx = LocalEngineTokens.current
    val tint = color ?: if (selected) sx.accent else sx.textDim
    val press = remember { MutableInteractionSource() }
    Row(
        modifier
            .then(if (onClick != null) Modifier.sxPressScale(press, 0.94f) else Modifier)
            .clip(RoundedCornerShape(12.dp))
            .background(
                when {
                    selected -> sx.accent.copy(alpha = 0.18f)
                    color != null -> color.copy(alpha = 0.12f)
                    else -> sx.surfaceHigh.copy(alpha = if (sx.light) 0.9f else 0.72f)
                },
            )
            .then(
                if (selected) Modifier.border(1.dp, sx.accent.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                else Modifier.border(1.dp, sx.stroke.copy(alpha = 0.7f), RoundedCornerShape(12.dp)),
            )
            .then(if (onClick != null) Modifier.sxClick(press, onClick, role = Role.Button) else Modifier)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        horizontalArrangement = if (centered) Arrangement.Center else Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(5.dp))
        }
        Text(
            text = text,
            style = TextStyle(
                fontFamily = Vazirmatn,
                fontSize = 12.5.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = tint,
            ),
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
fun <T> SSegmented(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    modifier: Modifier = Modifier,
    onSelect: (T) -> Unit,
) {
    val sx = LocalEngineTokens.current
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(sx.surfaceHigh.copy(alpha = if (sx.light) 0.85f else 0.75f))
            .padding(4.dp),
    ) {
        options.forEach { option ->
            val on = option == selected
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (on) sx.surface else Color.Transparent)
                    .sxClick({ onSelect(option) }, role = Role.Tab)
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label(option),
                    style = TextStyle(
                        fontFamily = Vazirmatn,
                        fontSize = 12.5.sp,
                        fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                        color = if (on) sx.accent else sx.textDim,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun SNote(
    text: String,
    modifier: Modifier = Modifier,
    tone: Color = LocalEngineTokens.current.accent,
    icon: ImageVector = EngineIcons.Info,
) {
    val sx = LocalEngineTokens.current
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(sx.radius.coerceAtMost(18.dp)))
            .background(tone.copy(alpha = if (sx.light) 0.09f else 0.15f))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(icon, null, tint = tone, modifier = Modifier.size(19.dp))
        Spacer(Modifier.width(10.dp))
        Text(
            text = text,
            style = TextStyle(fontFamily = Vazirmatn, fontSize = 13.sp, lineHeight = 19.sp, color = sx.text),
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
fun SGroup(
    title: String? = null,
    modifier: Modifier = Modifier,
    footer: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val sx = LocalEngineTokens.current
    Column(modifier.fillMaxWidth()) {
        if (title != null) {
            Text(
                text = title,
                style = TextStyle(fontFamily = Vazirmatn, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = sx.textDim),
                modifier = Modifier
                    .padding(start = 6.dp, end = 6.dp, bottom = 8.dp, top = 6.dp)
                    .semantics { heading() },
            )
        }
        Column(Modifier.fillMaxWidth().sxCard(sx), content = content)
        if (footer != null) {
            Text(
                text = footer,
                style = TextStyle(fontFamily = Vazirmatn, fontSize = 12.sp, lineHeight = 17.sp, color = sx.textFaint),
                modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 6.dp),
            )
        }
    }
}

@Composable
fun SRow(
    icon: ImageVector?,
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    tint: Color = LocalEngineTokens.current.accent,
    subtitleColor: Color = LocalEngineTokens.current.textDim,
    titleLtr: Boolean = false,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    val sx = LocalEngineTokens.current
    val press = remember { MutableInteractionSource() }
    Row(
        modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.sxPressScale(press, 0.985f).sxClick(press, onClick, role = Role.Button) else Modifier)
            .defaultMinSize(minHeight = 60.dp)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            IconBox(icon, size = 38.dp, tint = tint)
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = TextStyle(
                    fontFamily = Vazirmatn,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = sx.text,
                    textDirection = if (titleLtr) TextDirection.Ltr else TextDirection.Content,
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = TextStyle(fontFamily = Vazirmatn, fontSize = 12.5.sp, lineHeight = 17.sp, color = subtitleColor),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        } else if (onClick != null) {
            Spacer(Modifier.width(4.dp))
            Icon(com.zeronet.mobile.ui.icons.ZeroIcons.ChevronEnd, null, tint = sx.textFaint, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
fun SToggleRow(
    icon: ImageVector?,
    title: String,
    subtitle: String?,
    checked: Boolean,
    enabled: Boolean = true,
    onChange: (Boolean) -> Unit,
) {
    SRow(
        icon = icon,
        title = title,
        subtitle = subtitle,
        onClick = if (enabled) ({ onChange(!checked) }) else null,
        trailing = { SToggle(checked, onChange, enabled) },
    )
}

@Composable
fun SToggle(checked: Boolean, onChange: (Boolean) -> Unit, enabled: Boolean = true) {
    val sx = LocalEngineTokens.current
    Switch(
        checked = checked,
        onCheckedChange = onChange,
        enabled = enabled,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = sx.accent,
            checkedBorderColor = sx.accent,
            uncheckedThumbColor = sx.textDim,
            uncheckedTrackColor = sx.surfaceHigh,
            uncheckedBorderColor = sx.stroke,
        ),
    )
}

@Composable
fun SRadioRow(
    title: String,
    subtitle: String?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val sx = LocalEngineTokens.current
    Row(
        Modifier
            .fillMaxWidth()
            .sxClick(onClick, role = Role.RadioButton)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SxRadio(selected)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = TextStyle(fontFamily = Vazirmatn, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = sx.text),
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = TextStyle(fontFamily = Vazirmatn, fontSize = 12.5.sp, lineHeight = 17.sp, color = sx.textDim),
                    maxLines = 3,
                )
            }
        }
    }
}

@Composable
fun SButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = true,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    color: Color? = null,
) {
    val sx = LocalEngineTokens.current
    val base = color ?: sx.accent
    val shape = RoundedCornerShape(sx.radius.coerceIn(12.dp, 18.dp))
    val bg = when {
        !enabled -> sx.surfaceHigh
        primary -> base
        else -> base.copy(alpha = 0.12f)
    }
    val fg = when {
        !enabled -> sx.textFaint
        primary -> if (color == null) sx.onAccent else Color.White
        else -> base
    }
    val press = remember { MutableInteractionSource() }
    Row(
        modifier
            .then(if (enabled) Modifier.sxPressScale(press, 0.96f) else Modifier)
            .clip(shape)
            .background(bg)
            .then(if (enabled) Modifier.sxClick(press, onClick, role = Role.Button) else Modifier)
            .defaultMinSize(minHeight = 46.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = fg, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = TextStyle(fontFamily = Vazirmatn, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = fg),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun SField(
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    ltr: Boolean = false,
    number: Boolean = false,
    minHeight: Dp = 48.dp,
    password: Boolean = false,
) {
    val sx = LocalEngineTokens.current
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(sx.surfaceHigh.copy(alpha = if (sx.light) 0.7f else 1f))
            .border(1.dp, sx.stroke, shape)
            .defaultMinSize(minHeight = minHeight)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (value.isEmpty()) {
            Text(
                text = placeholder,
                style = TextStyle(fontFamily = Vazirmatn, fontSize = 13.5.sp, color = sx.textFaint),
                maxLines = 2,
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = singleLine,
            keyboardOptions = when {
                password -> KeyboardOptions(keyboardType = KeyboardType.Password)
                number -> KeyboardOptions(keyboardType = KeyboardType.Number)
                else -> KeyboardOptions.Default
            },
            visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
            textStyle = TextStyle(
                fontFamily = if (ltr) androidx.compose.ui.text.font.FontFamily.Monospace else Vazirmatn,
                fontSize = 13.5.sp,
                color = sx.text,
                textDirection = if (ltr) TextDirection.Ltr else TextDirection.Content,
            ),
            cursorBrush = SolidColor(sx.accent),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun SubPage(
    title: String,
    onBack: () -> Unit,
    subtitle: String? = null,
    listState: LazyListState = rememberLazyListState(),
    bottomPadding: Dp = 28.dp,
    actions: @Composable RowScope.() -> Unit = {},
    content: LazyListScope.() -> Unit,
) {
    val sx = LocalEngineTokens.current
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val nav = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Column(Modifier.fillMaxSize().background(sx.bg)) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = top + 6.dp, start = 8.dp, end = 12.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(sx.surface)
                    .border(1.dp, sx.stroke, RoundedCornerShape(12.dp))
                    .sxClick(onBack, role = Role.Button),
                contentAlignment = Alignment.Center,
            ) {
                Icon(EngineIcons.Back, contentDescription = "Back", tint = sx.text, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = TextStyle(fontFamily = Vazirmatn, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = sx.text),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() },
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = TextStyle(fontFamily = Vazirmatn, fontSize = 12.5.sp, color = sx.textDim),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically, content = actions)
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = listState,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = nav + bottomPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}

@Composable
fun SxToast(visible: Boolean, text: String, modifier: Modifier = Modifier) {
    val sx = LocalEngineTokens.current
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(tween(150)) + slideInVertically(tween(180)) { it / 2 },
        exit = fadeOut(tween(150)) + slideOutVertically(tween(150)) { it / 2 },
    ) {
        Box(
            Modifier
                .padding(horizontal = 24.dp)
                .clip(CircleShape)
                .background(if (sx.light) sx.text else sx.surfaceHigh)
                .border(1.dp, sx.stroke, CircleShape)
                .padding(horizontal = 18.dp, vertical = 11.dp),
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(
                    color = if (sx.light) sx.surface else sx.text,
                    fontFamily = Vazirmatn,
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun EngineTitleText(text: String, size: TextUnit = 26.sp, modifier: Modifier = Modifier) {
    val sx = LocalEngineTokens.current
    Text(
        text = text,
        style = TextStyle(fontFamily = Vazirmatn, fontSize = size, fontWeight = FontWeight.Bold, color = sx.text),
        modifier = modifier.semantics { heading() },
    )
}
