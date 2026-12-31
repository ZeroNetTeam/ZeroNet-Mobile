package com.zeronet.mobile.ui.engines

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zeronet.mobile.R
import com.zeronet.mobile.model.ConnState
import com.zeronet.mobile.model.EngineCatalog
import com.zeronet.mobile.model.EngineCategory
import com.zeronet.mobile.model.EngineDescriptor
import com.zeronet.mobile.model.EngineSettings
import com.zeronet.mobile.model.EngineState
import com.zeronet.mobile.model.EnginesViewStyle
import com.zeronet.mobile.model.SupportTier
import com.zeronet.mobile.ui.LocalController
import com.zeronet.mobile.ui.icons.ZeroIcons
import com.zeronet.mobile.ui.shell.LocalBottomBarSpace
import com.zeronet.mobile.ui.theme.LocalReducedMotion
import com.zeronet.mobile.ui.theme.Vazirmatn
import kotlinx.coroutines.delay

sealed interface EnginesSubPage {
    data object None : EnginesSubPage
    data object AutoSettings : EnginesSubPage
    data class Detail(val engineId: String) : EnginesSubPage
    data object Flux : EnginesSubPage
    data object GameDns : EnginesSubPage
}

@Composable
fun EnginesRoute(onOpenScanner: () -> Unit) {
    val controller = LocalController.current
    val store = controller.engines
    val settings by store.settings.collectAsStateWithLifecycle()
    val runtime by store.runtime.collectAsStateWithLifecycle()
    val conn by controller.engine.state.collectAsStateWithLifecycle()
    val connected = conn is ConnState.Connected
    val guardMsg = stringResource(R.string.engines_disconnect_first)

    var subPageKey by rememberSaveable { mutableStateOf("none") }
    val subPage = remember(subPageKey) { decodeSubPage(subPageKey) }
    var category by rememberSaveable { mutableStateOf(EngineCategory.All) }
    var toast by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(toast) {
        if (toast != null) {
            delay(2_400L)
            toast = null
        }
    }

    val effectiveRuntime = remember(runtime, conn, settings) {
        runtime.copy(
            isConnected = connected || runtime.isConnected,
            activeEngineId = runtime.activeEngineId ?: if (connected) settings.selectedId else null,
        )
    }

    BackHandler(enabled = subPage != EnginesSubPage.None) { subPageKey = "none" }

    val sx = rememberEngineTokens(settings.viewStyle)
    CompositionLocalProvider(LocalEngineTokens provides sx) {
        AnimatedContent(
            targetState = subPage,
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
            label = "engines-subpage",
        ) { page ->
            when (page) {
                EnginesSubPage.None -> EnginesScreen(
                    settings = settings,
                    runtime = effectiveRuntime,
                    category = category,
                    toast = toast,
                    onCategory = { category = it },
                    onToggleViewStyle = { next -> store.update { it.copy(viewStyle = next) } },
                    onPickEngine = { id ->
                        if (!store.pickEngine(id, connected)) {
                            toast = guardMsg
                        }
                    },
                    onOpenAutoSettings = { subPageKey = "auto" },
                    onOpenEngineDetail = { id -> subPageKey = "detail:$id" },
                    onOpenFlux = { subPageKey = "flux" },
                    onOpenScanner = onOpenScanner,
                    onOpenGameDns = { subPageKey = "gamedns" },
                )
                EnginesSubPage.AutoSettings -> AutoSettingsScreen(
                    settings = settings,
                    onBack = { subPageKey = "none" },
                    onToggleMaster = { on ->
                        if (on) {
                            if (!store.pickEngine(EngineCatalog.AUTO_ID, connected)) {
                                store.update { it.copy(autoEnabled = true) }
                            }
                        } else {
                            store.update { it.copy(autoEnabled = false) }
                        }
                    },
                    onMove = { id, delta -> store.reorderAuto(id, delta) },
                    onInclude = { id, on -> store.toggleAutoInclude(id, on) },
                    onUpdateOption = { transform -> store.update(transform) },
                )
                is EnginesSubPage.Detail -> {
                    val desc = EngineCatalog.find(page.engineId) ?: EngineCatalog.visibleManual.first()
                    EngineDetailScreen(
                        engine = desc,
                        settings = settings,
                        connected = connected,
                        onBack = { subPageKey = "none" },
                        onUpdateSettings = { transform -> store.update(transform) },
                        onUpdateChains = { transform -> store.updateChains(transform) },
                        onSaveFirewall = { fw, cfg -> store.saveFirewall(fw, cfg) },
                    )
                }
                EnginesSubPage.Flux -> FluxToolScreen(
                    settings = settings,
                    onBack = { subPageKey = "none" },
                    onUpdateFields = { transform -> store.update { it.copy(fields = transform(it.fields)) } },
                )
                EnginesSubPage.GameDns -> GameDnsToolScreen(
                    settings = settings,
                    onBack = { subPageKey = "none" },
                    onUpdateFields = { transform -> store.update { it.copy(fields = transform(it.fields)) } },
                )
            }
        }
    }
}

private fun decodeSubPage(key: String): EnginesSubPage = when {
    key == "auto" -> EnginesSubPage.AutoSettings
    key == "flux" -> EnginesSubPage.Flux
    key == "gamedns" -> EnginesSubPage.GameDns
    key.startsWith("detail:") -> EnginesSubPage.Detail(key.removePrefix("detail:"))
    else -> EnginesSubPage.None
}

@Composable
fun EnginesScreen(
    settings: EngineSettings,
    runtime: EngineState,
    category: EngineCategory = EngineCategory.All,
    toast: String? = null,
    onCategory: (EngineCategory) -> Unit = {},
    onToggleViewStyle: (EnginesViewStyle) -> Unit = {},
    onPickEngine: (String) -> Unit = {},
    onOpenAutoSettings: () -> Unit = {},
    onOpenEngineDetail: (String) -> Unit = {},
    onOpenFlux: () -> Unit = {},
    onOpenScanner: () -> Unit = {},
    onOpenGameDns: () -> Unit = {},
    bottomBarSpace: Dp? = null,
    initialScrollIndex: Int = 0,
) {
    val sx = rememberEngineTokens(settings.viewStyle)
    val barSpace = bottomBarSpace ?: LocalBottomBarSpace.current
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = statusTop + 14.dp, bottom = barSpace + 40.dp)

    CompositionLocalProvider(LocalEngineTokens provides sx) {
        Box(Modifier.fillMaxSize().background(sx.bg)) {
            if (settings.viewStyle == EnginesViewStyle.CubeGrid) {
                EnginesCubeGridContent(
                    settings = settings,
                    runtime = runtime,
                    category = category,
                    contentPadding = contentPadding,
                    onCategory = onCategory,
                    onToggleViewStyle = onToggleViewStyle,
                    onPickEngine = onPickEngine,
                    onOpenAutoSettings = onOpenAutoSettings,
                    onOpenEngineDetail = onOpenEngineDetail,
                    onOpenFlux = onOpenFlux,
                    onOpenScanner = onOpenScanner,
                    onOpenGameDns = onOpenGameDns,
                )
            } else {
                EnginesListContent(
                    settings = settings,
                    runtime = runtime,
                    category = category,
                    contentPadding = contentPadding,
                    onCategory = onCategory,
                    onToggleViewStyle = onToggleViewStyle,
                    onPickEngine = onPickEngine,
                    onOpenAutoSettings = onOpenAutoSettings,
                    onOpenEngineDetail = onOpenEngineDetail,
                    onOpenFlux = onOpenFlux,
                    onOpenScanner = onOpenScanner,
                    onOpenGameDns = onOpenGameDns,
                    initialScrollIndex = initialScrollIndex,
                )
            }
            SxToast(
                visible = toast != null,
                text = toast.orEmpty(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = barSpace + 12.dp),
            )
        }
    }
}

// ------------------------------------------------------------------ Design 1: List

@Composable
private fun EnginesListContent(
    settings: EngineSettings,
    runtime: EngineState,
    category: EngineCategory,
    contentPadding: PaddingValues,
    onCategory: (EngineCategory) -> Unit,
    onToggleViewStyle: (EnginesViewStyle) -> Unit,
    onPickEngine: (String) -> Unit,
    onOpenAutoSettings: () -> Unit,
    onOpenEngineDetail: (String) -> Unit,
    onOpenFlux: () -> Unit,
    onOpenScanner: () -> Unit,
    onOpenGameDns: () -> Unit,
    initialScrollIndex: Int = 0,
) {
    val sx = LocalEngineTokens.current
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialScrollIndex)
    val filtered = remember(category) { EngineCatalog.filterByCategory(category) }
    val selected = if (settings.autoEnabled) EngineCatalog.AUTO_ID else settings.selectedId
    val activeVisibleRow = runtime.activeEngineId?.let { EngineCatalog.visibleRowIdFor(it) }
    val chainPreview = remember(settings.autoOrder, settings.autoIncluded) {
        settings.autoPreviewChain(limit = 5)
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "head") {
            EnginesHeader(
                viewStyle = settings.viewStyle,
                onToggleViewStyle = onToggleViewStyle,
            )
        }
        item(key = "auto") {
            AutoCard(
                selected = selected == EngineCatalog.AUTO_ID,
                chain = chainPreview,
                running = runtime.isConnected && settings.autoEnabled,
                onPick = { onPickEngine(EngineCatalog.AUTO_ID) },
                onSettings = onOpenAutoSettings,
            )
        }
        item(key = "categories") {
            CategoryFilterStrip(
                selected = category,
                onSelect = onCategory,
            )
        }
        item(key = "manual-header") {
            Text(
                text = stringResource(R.string.engines_manual_section),
                style = TextStyle(fontFamily = Vazirmatn, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = sx.text),
                modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp, bottom = 2.dp),
            )
        }
        item(key = "manual-list") {
            Column(Modifier.fillMaxWidth().sxCard(sx)) {
                filtered.forEachIndexed { idx, engine ->
                    if (idx > 0) RowDivider(56.dp)
                    val isRunning = runtime.isConnected && !settings.autoEnabled && activeVisibleRow == engine.id
                    val chainLabel = EngineCatalog.chainSummary(engine.id, settings.chainSelections)
                    val pingMs = runtime.pingFor(EngineCatalog.resolveEffectiveId(engine.id, settings.chainSelections))
                        ?: runtime.pingFor(engine.id)
                    EngineChoiceRow(
                        engine = engine,
                        selected = selected == engine.id,
                        running = isRunning,
                        chainLabel = chainLabel,
                        pingMs = pingMs,
                        onSettings = { onOpenEngineDetail(engine.id) },
                        onClick = { onPickEngine(engine.id) },
                    )
                }
            }
        }
        item(key = "tools-header") {
            Text(
                text = stringResource(R.string.engines_tools_section),
                style = TextStyle(fontFamily = Vazirmatn, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = sx.text),
                modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 12.dp, bottom = 2.dp),
            )
        }
        item(key = "tools-card") {
            Column(Modifier.fillMaxWidth().sxCard(sx)) {
                SRow(
                    icon = EngineIcons.Sparkle,
                    title = stringResource(R.string.engines_tool_flux),
                    subtitle = stringResource(R.string.engines_tool_flux_sub),
                    titleLtr = true,
                    onClick = onOpenFlux,
                )
                RowDivider()
                SRow(
                    icon = EngineIcons.Broom,
                    title = stringResource(R.string.engines_tool_scanner),
                    subtitle = stringResource(R.string.engines_tool_scanner_sub),
                    onClick = onOpenScanner,
                )
                RowDivider()
                SRow(
                    icon = EngineIcons.Gamepad,
                    title = stringResource(R.string.engines_tool_gamedns),
                    subtitle = stringResource(R.string.engines_tool_gamedns_sub),
                    onClick = onOpenGameDns,
                )
            }
        }
    }
}

@Composable
private fun EnginesHeader(
    viewStyle: EnginesViewStyle,
    onToggleViewStyle: (EnginesViewStyle) -> Unit,
) {
    val sx = LocalEngineTokens.current
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            EngineTitleText(stringResource(R.string.tab_engines), modifier = Modifier.weight(1f))
            ViewStyleToggle(viewStyle = viewStyle, onToggle = onToggleViewStyle)
        }
        Text(
            text = stringResource(R.string.engines_subtitle),
            style = TextStyle(fontFamily = Vazirmatn, fontSize = 13.5.sp, lineHeight = 19.sp, color = sx.textDim),
            modifier = Modifier.padding(start = 2.dp, end = 2.dp, bottom = 4.dp),
        )
    }
}

@Composable
private fun ViewStyleToggle(
    viewStyle: EnginesViewStyle,
    onToggle: (EnginesViewStyle) -> Unit,
) {
    val sx = LocalEngineTokens.current
    Row(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(sx.surface)
            .border(1.dp, sx.stroke, RoundedCornerShape(12.dp))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        StyleToggleButton(
            icon = EngineIcons.ListView,
            label = stringResource(R.string.engines_view_list),
            selected = viewStyle == EnginesViewStyle.List,
            onClick = { onToggle(EnginesViewStyle.List) },
        )
        StyleToggleButton(
            icon = EngineIcons.GridView,
            label = stringResource(R.string.engines_view_grid),
            selected = viewStyle == EnginesViewStyle.CubeGrid,
            onClick = { onToggle(EnginesViewStyle.CubeGrid) },
        )
    }
}

@Composable
private fun StyleToggleButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val sx = LocalEngineTokens.current
    Box(
        Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) sx.accent.copy(alpha = 0.16f) else Color.Transparent)
            .sxClick(onClick, role = Role.Tab)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = if (selected) sx.accent else sx.textFaint, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun CategoryFilterStrip(
    selected: EngineCategory,
    onSelect: (EngineCategory) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(top = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        EngineCategory.filterTabs.forEach { cat ->
            SChip(
                text = categoryLabel(cat),
                selected = cat == selected,
                onClick = { onSelect(cat) },
            )
        }
    }
}

@Composable
private fun categoryLabel(category: EngineCategory): String = stringResource(
    when (category) {
        EngineCategory.All -> R.string.engines_cat_all
        EngineCategory.BuiltIn -> R.string.engines_cat_builtin
        EngineCategory.Config -> R.string.engines_cat_config
        EngineCategory.Stealth -> R.string.engines_cat_stealth
        EngineCategory.Relay -> R.string.engines_cat_relay
        EngineCategory.Pool -> R.string.engines_cat_pool
        EngineCategory.Chain -> R.string.engines_badge_chain
    },
)

@Composable
private fun AutoCard(
    selected: Boolean,
    chain: String,
    running: Boolean,
    onPick: () -> Unit,
    onSettings: () -> Unit,
) {
    val sx = LocalEngineTokens.current
    val press = remember { MutableInteractionSource() }
    Column(
        Modifier
            .fillMaxWidth()
            .sxPressScale(press, 0.985f)
            .sxCard(sx, highlight = selected),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .sxClick(press, onPick, role = Role.RadioButton)
                .padding(start = 14.dp, end = 12.dp, top = 14.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SxRadio(selected)
            Spacer(Modifier.width(12.dp))
            IconBox(EngineIcons.Sparkle, size = 40.dp, filled = selected)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.engines_auto_title),
                        style = TextStyle(
                            fontFamily = Vazirmatn,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = sx.text,
                            textDirection = TextDirection.Ltr,
                        ),
                    )
                    Spacer(Modifier.width(8.dp))
                    STag(stringResource(R.string.engines_recommended), sx.accent)
                    if (running) {
                        Spacer(Modifier.width(6.dp))
                        STag(stringResource(R.string.engines_connected), sx.good)
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.engines_auto_subtitle),
                    style = TextStyle(fontFamily = Vazirmatn, fontSize = 12.5.sp, lineHeight = 17.sp, color = sx.textDim),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        DividerLine()
        Row(
            Modifier
                .fillMaxWidth()
                .sxClick(onSettings, role = Role.Button)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(EngineIcons.Tune, null, tint = sx.accent, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.engines_auto_order_options),
                    style = TextStyle(fontFamily = Vazirmatn, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = sx.accent),
                )
                Text(
                    text = if (chain.isEmpty()) stringResource(R.string.engines_auto_empty) else isolateLtr(chain),
                    style = TextStyle(
                        fontFamily = Vazirmatn,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = sx.textDim,
                        textDirection = TextDirection.Ltr,
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(ZeroIcons.ChevronEnd, null, tint = sx.textFaint, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun EngineChoiceRow(
    engine: EngineDescriptor,
    selected: Boolean,
    running: Boolean,
    chainLabel: String?,
    pingMs: Long?,
    onSettings: () -> Unit,
    onClick: () -> Unit,
) {
    val sx = LocalEngineTokens.current
    val reduced = LocalReducedMotion.current
    val tint by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = if (reduced) snap() else tween(200),
        label = "row-sel",
    )
    val wash = lerp(sx.surface, sx.accent, 0.07f)
    val iconTint by animateColorAsState(if (selected) sx.accent else sx.textDim, tween(160), label = "row-icon")

    Row(
        Modifier
            .fillMaxWidth()
            .drawBehind { if (tint > 0.01f) drawRect(wash.copy(alpha = tint)) }
            .sxClick(onClick, role = Role.RadioButton)
            .padding(start = 14.dp, end = 4.dp, top = 11.dp, bottom = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SxRadio(selected)
        Spacer(Modifier.width(12.dp))
        Icon(EngineIcons.forEngine(engine.id), null, tint = iconTint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = engine.title,
                    style = TextStyle(
                        fontFamily = Vazirmatn,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = sx.text,
                        textDirection = TextDirection.Ltr,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (running) {
                    Spacer(Modifier.width(6.dp))
                    STag(stringResource(R.string.engines_connected), sx.good)
                } else if (engine.tier == SupportTier.BRIDGE_ADAPTER) {
                    Spacer(Modifier.width(6.dp))
                    STag(stringResource(R.string.engines_badge_bridge), sx.warn)
                }
            }
            val subText = if (chainLabel != null) "${isolateLtr(chainLabel)} · ${engine.subtitle}" else engine.subtitle
            Text(
                text = subText,
                style = TextStyle(fontFamily = Vazirmatn, fontSize = 12.sp, lineHeight = 16.sp, color = sx.textDim),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (pingMs != null) {
            Spacer(Modifier.width(6.dp))
            PingPill(ms = pingMs)
        }
        Box(
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .sxClick(onSettings, role = Role.Button)
                .semantics { contentDescription = "Configure ${engine.title}" },
            contentAlignment = Alignment.Center,
        ) {
            Icon(EngineIcons.Settings, contentDescription = null, tint = sx.textDim, modifier = Modifier.size(21.dp))
        }
    }
}

// ------------------------------------------------------------------ Design 2: Cube Grid

@Composable
private fun EnginesCubeGridContent(
    settings: EngineSettings,
    runtime: EngineState,
    category: EngineCategory,
    contentPadding: PaddingValues,
    onCategory: (EngineCategory) -> Unit,
    onToggleViewStyle: (EnginesViewStyle) -> Unit,
    onPickEngine: (String) -> Unit,
    onOpenAutoSettings: () -> Unit,
    onOpenEngineDetail: (String) -> Unit,
    onOpenFlux: () -> Unit,
    onOpenScanner: () -> Unit,
    onOpenGameDns: () -> Unit,
) {
    val sx = LocalEngineTokens.current
    val filtered = remember(category) { EngineCatalog.filterByCategory(category) }
    val selected = if (settings.autoEnabled) EngineCatalog.AUTO_ID else settings.selectedId
    val activeVisibleRow = runtime.activeEngineId?.let { EngineCatalog.visibleRowIdFor(it) }
    val gap = 12.dp

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val dir = LocalLayoutDirection.current
        val inner = maxWidth - contentPadding.calculateStartPadding(dir) - contentPadding.calculateEndPadding(dir)
        val cubeMin = ((inner - gap) / 2).coerceAtLeast(148.dp)
        val gridState = rememberLazyGridState()

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            state = gridState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            item(key = "head", span = { GridItemSpan(2) }) {
                Column(Modifier.fillMaxWidth().sxCard(sx).padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        EngineTitleText(stringResource(R.string.tab_engines), size = 21.sp, modifier = Modifier.weight(1f))
                        ViewStyleToggle(viewStyle = settings.viewStyle, onToggle = onToggleViewStyle)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.engines_subtitle),
                        style = TextStyle(fontFamily = Vazirmatn, fontSize = 13.sp, lineHeight = 18.sp, color = sx.textDim),
                        maxLines = 2,
                    )
                }
            }
            item(key = "auto", span = { GridItemSpan(2) }) {
                AutoWideCard(
                    selected = selected == EngineCatalog.AUTO_ID,
                    running = runtime.isConnected && settings.autoEnabled,
                    onPick = { onPickEngine(EngineCatalog.AUTO_ID) },
                    onSettings = onOpenAutoSettings,
                )
            }
            item(key = "cats", span = { GridItemSpan(2) }) {
                CategoryFilterStrip(selected = category, onSelect = onCategory)
            }
            item(key = "manual-h", span = { GridItemSpan(2) }) {
                Text(
                    text = stringResource(R.string.engines_manual_section),
                    style = TextStyle(fontFamily = Vazirmatn, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = sx.textDim),
                    modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 4.dp),
                )
            }
            items(count = filtered.size, key = { filtered[it].id }) { idx ->
                val engine = filtered[idx]
                val isSel = selected == engine.id
                val isRunning = runtime.isConnected && !settings.autoEnabled && activeVisibleRow == engine.id
                val isBridge = engine.tier == SupportTier.BRIDGE_ADAPTER
                val statusText = when {
                    isRunning -> stringResource(R.string.engines_connected)
                    isSel -> stringResource(R.string.engines_status_selected)
                    isBridge -> stringResource(R.string.engines_badge_bridge)
                    else -> stringResource(R.string.engines_status_ready)
                }
                val statusColor = when {
                    isRunning -> sx.good
                    isSel -> sx.accent
                    isBridge -> sx.warn
                    else -> sx.textDim
                }
                val pingMs = runtime.pingFor(EngineCatalog.resolveEffectiveId(engine.id, settings.chainSelections))
                    ?: runtime.pingFor(engine.id)
                EngineCubeCard(
                    icon = EngineIcons.forEngine(engine.id),
                    title = engine.title,
                    status = statusText,
                    statusColor = statusColor,
                    description = engine.subtitle,
                    selected = isSel,
                    pingMs = pingMs,
                    minHeight = cubeMin,
                    onSettings = { onOpenEngineDetail(engine.id) },
                    onClick = { onPickEngine(engine.id) },
                )
            }
            item(key = "tools-h", span = { GridItemSpan(2) }) {
                Text(
                    text = stringResource(R.string.engines_tools_section),
                    style = TextStyle(fontFamily = Vazirmatn, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = sx.textDim),
                    modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp),
                )
            }
            item(key = "tool-flux") {
                EngineCubeCard(
                    icon = EngineIcons.Sparkle,
                    title = stringResource(R.string.engines_tool_flux),
                    status = stringResource(R.string.engines_status_tool),
                    statusColor = sx.textDim,
                    description = stringResource(R.string.engines_tool_flux_sub),
                    selected = false,
                    pingMs = null,
                    minHeight = cubeMin,
                    onSettings = null,
                    onClick = onOpenFlux,
                )
            }
            item(key = "tool-scan") {
                EngineCubeCard(
                    icon = EngineIcons.Broom,
                    title = stringResource(R.string.engines_tool_scanner),
                    status = stringResource(R.string.engines_status_tool),
                    statusColor = sx.textDim,
                    description = stringResource(R.string.engines_tool_scanner_sub),
                    selected = false,
                    pingMs = null,
                    minHeight = cubeMin,
                    onSettings = null,
                    onClick = onOpenScanner,
                )
            }
            item(key = "tool-gamedns") {
                EngineCubeCard(
                    icon = EngineIcons.Gamepad,
                    title = stringResource(R.string.engines_tool_gamedns),
                    status = stringResource(R.string.engines_status_tool),
                    statusColor = sx.textDim,
                    description = stringResource(R.string.engines_tool_gamedns_sub),
                    selected = false,
                    pingMs = null,
                    minHeight = cubeMin,
                    onSettings = null,
                    onClick = onOpenGameDns,
                )
            }
        }
    }
}

@Composable
private fun AutoWideCard(
    selected: Boolean,
    running: Boolean,
    onPick: () -> Unit,
    onSettings: () -> Unit,
) {
    val sx = LocalEngineTokens.current
    val press = remember { MutableInteractionSource() }
    Row(
        Modifier
            .fillMaxWidth()
            .sxPressScale(press, 0.985f)
            .sxCard(sx, highlight = selected)
            .sxClick(press, onPick, role = Role.RadioButton)
            .padding(start = 16.dp, end = 6.dp, top = 14.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(EngineIcons.Sparkle, null, tint = sx.accent, modifier = Modifier.size(26.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.engines_smart_auto),
                style = TextStyle(fontFamily = Vazirmatn, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = sx.text),
            )
            Text(
                text = stringResource(R.string.engines_auto_subtitle),
                style = TextStyle(fontFamily = Vazirmatn, fontSize = 12.sp, lineHeight = 16.sp, color = sx.textDim),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (running) {
            Spacer(Modifier.width(6.dp))
            STag(stringResource(R.string.engines_connected), sx.good)
        } else if (selected) {
            Spacer(Modifier.width(6.dp))
            Icon(EngineIcons.CheckCircle, null, tint = sx.accent, modifier = Modifier.size(20.dp))
        }
        Box(
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .sxClick(onSettings, role = Role.Button)
                .semantics { contentDescription = "Auto order & options" },
            contentAlignment = Alignment.Center,
        ) {
            Icon(EngineIcons.Tune, contentDescription = null, tint = sx.textDim, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
private fun EngineCubeCard(
    icon: ImageVector,
    title: String,
    status: String,
    statusColor: Color,
    description: String,
    selected: Boolean,
    pingMs: Long?,
    minHeight: Dp,
    onSettings: (() -> Unit)?,
    onClick: () -> Unit,
) {
    val sx = LocalEngineTokens.current
    val press = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(sx.radius)
    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .sxPressScale(press)
            .sxCard(sx, shape = shape)
            .selectionRing(selected, sx.accent, shape)
            .sxClick(press, onClick, role = Role.Button)
            .padding(start = 14.dp, end = 8.dp, top = 12.dp, bottom = 14.dp),
    ) {
        Row(Modifier.fillMaxWidth().align(Alignment.TopStart), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(sx.accent.copy(alpha = if (selected) 0.2f else 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, null, tint = sx.accent, modifier = Modifier.size(21.dp))
            }
            if (selected) {
                Spacer(Modifier.width(6.dp))
                Icon(EngineIcons.CheckCircle, null, tint = sx.accent, modifier = Modifier.size(17.dp))
            }
            Spacer(Modifier.weight(1f))
            if (onSettings != null) {
                Box(
                    Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .sxClick(onSettings, role = Role.Button)
                        .semantics { contentDescription = "Configure $title" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(EngineIcons.Settings, contentDescription = null, tint = sx.textFaint, modifier = Modifier.size(19.dp))
                }
            }
        }
        Column(Modifier.align(Alignment.BottomStart).padding(top = 52.dp, end = 6.dp)) {
            Text(
                text = title,
                style = TextStyle(
                    fontFamily = Vazirmatn,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = sx.text,
                    textDirection = TextDirection.Ltr,
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(statusColor))
                Spacer(Modifier.width(5.dp))
                Text(
                    text = status,
                    style = TextStyle(fontFamily = Vazirmatn, fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = statusColor),
                    maxLines = 1,
                )
                if (pingMs != null) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "$pingMs ms",
                        style = TextStyle(
                            fontFamily = Vazirmatn,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = sx.pingColor(pingMs),
                            textDirection = TextDirection.Ltr,
                        ),
                        maxLines = 1,
                    )
                }
            }
            Spacer(Modifier.height(5.dp))
            Text(
                text = description,
                style = TextStyle(fontFamily = Vazirmatn, fontSize = 11.5.sp, lineHeight = 15.sp, color = sx.textDim),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
