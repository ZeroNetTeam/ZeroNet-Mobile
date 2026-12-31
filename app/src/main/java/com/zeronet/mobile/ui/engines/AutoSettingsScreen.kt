package com.zeronet.mobile.ui.engines

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zeronet.mobile.R
import com.zeronet.mobile.model.EngineCatalog
import com.zeronet.mobile.model.EngineSettings
import com.zeronet.mobile.model.SupportTier
import com.zeronet.mobile.ui.theme.Vazirmatn

/**
 * «Auto order & options»: master toggle, accessible Up/Down arrow reorder
 * over all 30 normalized engine IDs with numbered rank circle + per-engine
 * include toggle, and the 6 smart toggles.
 */
@Composable
fun AutoSettingsScreen(
    settings: EngineSettings,
    onBack: () -> Unit,
    onToggleMaster: (Boolean) -> Unit,
    onMove: (engineId: String, delta: Int) -> Unit,
    onInclude: (engineId: String, included: Boolean) -> Unit,
    onUpdateOption: ((EngineSettings) -> EngineSettings) -> Unit,
) {
    val sx = LocalEngineTokens.current
    SubPage(
        title = stringResource(R.string.auto_settings_title),
        subtitle = stringResource(R.string.auto_settings_subtitle),
        onBack = onBack,
    ) {
        item(key = "master") {
            SGroup {
                SToggleRow(
                    icon = EngineIcons.Sparkle,
                    title = stringResource(R.string.auto_master_title),
                    subtitle = stringResource(R.string.auto_master_sub),
                    checked = settings.autoEnabled,
                    onChange = onToggleMaster,
                )
            }
        }
        item(key = "options") {
            SGroup(title = stringResource(R.string.auto_options_section)) {
                SToggleRow(
                    icon = EngineIcons.Wifi,
                    title = stringResource(R.string.auto_opt_memory),
                    subtitle = stringResource(R.string.auto_opt_memory_sub),
                    checked = settings.networkMemory,
                    onChange = { on -> onUpdateOption { it.copy(networkMemory = on) } },
                )
                RowDivider()
                SToggleRow(
                    icon = EngineIcons.Sparkle,
                    title = stringResource(R.string.auto_opt_race),
                    subtitle = stringResource(R.string.auto_opt_race_sub),
                    checked = settings.smartRace,
                    onChange = { on -> onUpdateOption { it.copy(smartRace = on) } },
                )
                RowDivider()
                SToggleRow(
                    icon = EngineIcons.Layers,
                    title = stringResource(R.string.auto_opt_learn),
                    subtitle = stringResource(R.string.auto_opt_learn_sub),
                    checked = settings.learnOrder,
                    onChange = { on -> onUpdateOption { it.copy(learnOrder = on) } },
                )
                RowDivider()
                SToggleRow(
                    icon = EngineIcons.Refresh,
                    title = stringResource(R.string.auto_opt_reconnect),
                    subtitle = stringResource(R.string.auto_opt_reconnect_sub),
                    checked = settings.autoReconnect,
                    onChange = { on -> onUpdateOption { it.copy(autoReconnect = on) } },
                )
                RowDivider()
                SToggleRow(
                    icon = EngineIcons.Route,
                    title = stringResource(R.string.auto_opt_failover),
                    subtitle = stringResource(R.string.auto_opt_failover_sub),
                    checked = settings.failover,
                    onChange = { on -> onUpdateOption { it.copy(failover = on) } },
                )
                RowDivider()
                SToggleRow(
                    icon = EngineIcons.Globe,
                    title = stringResource(R.string.auto_opt_exit_rotation),
                    subtitle = stringResource(R.string.auto_opt_exit_rotation_sub),
                    checked = settings.exitRotation,
                    onChange = { on -> onUpdateOption { it.copy(exitRotation = on) } },
                )
            }
        }
        item(key = "order") {
            SGroup(
                title = stringResource(R.string.auto_order_section, settings.autoIncluded.size, settings.autoOrder.size),
                footer = stringResource(R.string.auto_order_footer),
            ) {
                settings.autoOrder.forEachIndexed { index, id ->
                    if (index > 0) RowDivider(16.dp)
                    AutoOrderRow(
                        engineId = id,
                        index = index,
                        last = index == settings.autoOrder.lastIndex,
                        included = id in settings.autoIncluded,
                        onInclude = { on -> onInclude(id, on) },
                        onMove = { delta -> onMove(id, delta) },
                    )
                }
            }
        }
    }
}

@Composable
private fun AutoOrderRow(
    engineId: String,
    index: Int,
    last: Boolean,
    included: Boolean,
    onInclude: (Boolean) -> Unit,
    onMove: (Int) -> Unit,
) {
    val sx = LocalEngineTokens.current
    val desc = EngineCatalog.find(engineId)
    val title = desc?.title ?: engineId
    val isChain = desc?.tier == SupportTier.NATIVE_CHAIN
    val isBridge = desc?.tier == SupportTier.BRIDGE_ADAPTER

    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .sxClick({ if (index > 0) onMove(-1) }, role = Role.Button)
                    .semantics { contentDescription = "Move $title up" },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    EngineIcons.ChevronUp,
                    contentDescription = null,
                    tint = if (index == 0) sx.textFaint.copy(alpha = 0.3f) else sx.textDim,
                    modifier = Modifier.size(19.dp),
                )
            }
            Box(
                Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .sxClick({ if (!last) onMove(1) }, role = Role.Button)
                    .semantics { contentDescription = "Move $title down" },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    EngineIcons.ChevronDown,
                    contentDescription = null,
                    tint = if (last) sx.textFaint.copy(alpha = 0.3f) else sx.textDim,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
        Spacer(Modifier.width(6.dp))
        Box(
            Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(if (included) sx.accent.copy(alpha = 0.14f) else sx.surfaceHigh),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "${index + 1}",
                style = TextStyle(
                    fontFamily = Vazirmatn,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (included) sx.accent else sx.textFaint,
                    textDirection = TextDirection.Ltr,
                ),
            )
        }
        Spacer(Modifier.width(10.dp))
        Icon(
            EngineIcons.forEngine(engineId),
            contentDescription = null,
            tint = if (included) sx.text else sx.textFaint,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = TextStyle(
                        fontFamily = Vazirmatn,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (included) sx.text else sx.textFaint,
                        textDirection = TextDirection.Ltr,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (isChain) {
                    Spacer(Modifier.width(6.dp))
                    STag(stringResource(R.string.engines_badge_chain), sx.accent)
                } else if (isBridge) {
                    Spacer(Modifier.width(6.dp))
                    STag(stringResource(R.string.engines_badge_bridge), sx.warn)
                }
            }
            if (desc?.foldedInto != null) {
                Text(
                    text = "Folded under ${EngineCatalog.titleFor(desc.foldedInto)}",
                    style = TextStyle(fontFamily = Vazirmatn, fontSize = 11.sp, color = sx.textFaint),
                    maxLines = 1,
                )
            }
        }
        Spacer(Modifier.width(6.dp))
        SToggle(checked = included, onChange = onInclude)
    }
}
