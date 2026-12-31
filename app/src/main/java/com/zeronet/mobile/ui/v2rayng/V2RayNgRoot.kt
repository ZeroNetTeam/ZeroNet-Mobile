package com.zeronet.mobile.ui.v2rayng

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zeronet.mobile.R
import com.zeronet.mobile.data.Subscription
import com.zeronet.mobile.model.ConnState
import com.zeronet.mobile.model.ConnectTarget
import com.zeronet.mobile.model.ConnectionMode
import com.zeronet.mobile.model.Server
import com.zeronet.mobile.model.UiStyle
import com.zeronet.mobile.ui.AppController
import com.zeronet.mobile.ui.components.Badge
import com.zeronet.mobile.ui.components.LocalOverlayHost
import com.zeronet.mobile.ui.components.LocalRootHaze
import com.zeronet.mobile.ui.components.OverlayHost
import com.zeronet.mobile.ui.components.OverlayLayer
import com.zeronet.mobile.ui.components.Segmented
import com.zeronet.mobile.ui.components.ZeroTextField
import com.zeronet.mobile.ui.icons.ZeroIcons
import com.zeronet.mobile.ui.engines.EngineIcons
import com.zeronet.mobile.ui.engines.EnginesRoute
import com.zeronet.mobile.ui.myserver.MyServerSheet
import com.zeronet.mobile.ui.scanner.ScannerRoute
import com.zeronet.mobile.ui.servers.ImportSheet
import com.zeronet.mobile.ui.servers.ServerDetailSheet
import com.zeronet.mobile.ui.servers.WarpConsentSheet
import com.zeronet.mobile.ui.servers.WarpSheet
import com.zeronet.mobile.ui.settings.DiagnosticsSheet
import com.zeronet.mobile.ui.settings.LogsSheet
import com.zeronet.mobile.ui.settings.SettingsRoute
import com.zeronet.mobile.ui.shell.LocalAppMessages
import com.zeronet.mobile.ui.shell.LocalBottomBarSpace
import com.zeronet.mobile.ui.shell.MessagePill
import com.zeronet.mobile.ui.theme.ZeroTheme
import com.zeronet.mobile.ui.update.UpdateActions
import com.zeronet.mobile.ui.update.UpdateSheet
import com.zeronet.mobile.ui.util.Num
import com.zeronet.mobile.ui.util.currentLocale
import com.zeronet.mobile.ui.util.formatDelay
import com.zeronet.mobile.ui.util.formatRate
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.launch

private enum class V2RayNgPage { Profiles, Engines, Scanner, Settings }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun V2RayNgRoot(controller: AppController) {
    val c = ZeroTheme.colors
    val context = LocalContext.current
    val resources = androidx.compose.ui.platform.LocalResources.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val overlayHost = remember { OverlayHost() }
    val haze = rememberHazeState()

    val settings by controller.settings.settings.collectAsStateWithLifecycle()
    val servers by controller.servers.servers.collectAsStateWithLifecycle()
    val subscriptions by controller.servers.subscriptions.collectAsStateWithLifecycle()
    val conn by controller.engine.state.collectAsStateWithLifecycle()
    val stats by controller.engine.stats.collectAsStateWithLifecycle()
    val testProgress by controller.engine.testProgress.collectAsStateWithLifecycle()
    val diagnosis by controller.engine.diagnosis.collectAsStateWithLifecycle()
    val warp by controller.engine.warp.collectAsStateWithLifecycle()
    val update by controller.updater.state.collectAsStateWithLifecycle()

    var page by rememberSaveable { mutableStateOf(V2RayNgPage.Profiles) }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var sort by rememberSaveable { mutableStateOf(V2RayNgSort.Default) }
    var groupKey by rememberSaveable { mutableStateOf("all") }
    var addMenuOpen by remember { mutableStateOf(false) }
    var moreMenuOpen by remember { mutableStateOf(false) }

    var detailKey by rememberSaveable { mutableStateOf<String?>(null) }
    var importOpen by rememberSaveable { mutableStateOf(false) }
    var importText by remember { mutableStateOf<String?>(null) }
    var warpOpen by rememberSaveable { mutableStateOf(false) }
    var diagOpen by rememberSaveable { mutableStateOf(false) }
    var logsOpen by rememberSaveable { mutableStateOf(false) }

    val pending = controller.pendingImport
    if (pending != null) {
        importText = pending
        importOpen = true
        controller.pendingImport = null
    }

    val groups = remember(subscriptions) {
        buildList<Pair<String, V2RayNgGroup>> {
            add("all" to V2RayNgGroup.All)
            add("fastest" to V2RayNgGroup.Fastest)
            add("mine" to V2RayNgGroup.Mine)
            subscriptions.forEach { sub ->
                val title = sub.name.ifBlank { sub.url.substringAfter("://").substringBefore('/') }
                add("sub:${sub.id}" to V2RayNgGroup.Sub(sub.id, title))
            }
        }
    }
    val selectedGroup = groups.firstOrNull { it.first == groupKey }?.second ?: V2RayNgGroup.All
    val locale = currentLocale()
    val visibleServers = remember(servers, selectedGroup, query, sort, locale) {
        V2RayNgModel.filterAndSort(servers, selectedGroup, query, sort, locale)
    }

    val activeKey = (conn as? ConnState.Connected)?.server?.key
    val selectedTarget = remember(settings.lastTarget) { ConnectTarget.decode(settings.lastTarget) }
    val selectedKey = (selectedTarget as? ConnectTarget.Specific)?.key

    BackHandler(enabled = drawerState.isOpen || page != V2RayNgPage.Profiles || searchOpen) {
        when {
            drawerState.isOpen -> scope.launch { drawerState.close() }
            searchOpen -> {
                searchOpen = false
                query = ""
            }
            page != V2RayNgPage.Profiles -> page = V2RayNgPage.Profiles
        }
    }

    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    CompositionLocalProvider(
        LocalOverlayHost provides overlayHost,
        LocalRootHaze provides haze,
        LocalAppMessages provides controller.messages,
        LocalBottomBarSpace provides navBottom,
    ) {
        Box(Modifier.fillMaxSize().background(c.bg)) {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    V2RayNgDrawerContent(
                        currentPage = page,
                        mode = settings.mode,
                        uiStyle = settings.uiStyle,
                        onSelectPage = { next ->
                            page = next
                            scope.launch { drawerState.close() }
                        },
                        onOpenImport = {
                            importText = null
                            importOpen = true
                            scope.launch { drawerState.close() }
                        },
                        onOpenMyServer = {
                            controller.myServer.show()
                            scope.launch { drawerState.close() }
                        },
                        onOpenDiagnostics = {
                            diagOpen = true
                            scope.launch { drawerState.close() }
                        },
                        onSwitchStyle = { style ->
                            controller.update { it.copy(uiStyle = style) }
                        },
                    )
                },
            ) {
                AnimatedContent(
                    targetState = page,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "v2rayng_page",
                ) { activePage ->
                    when (activePage) {
                        V2RayNgPage.Profiles -> {
                            V2RayNgProfilesView(
                                hazeState = haze,
                                searchOpen = searchOpen,
                                query = query,
                                sort = sort,
                                groups = groups,
                                selectedGroupKey = groupKey,
                                selectedGroup = selectedGroup,
                                allServers = servers,
                                visibleServers = visibleServers,
                                conn = conn,
                                upRate = stats.upRate,
                                downRate = stats.downRate,
                                selectedTarget = selectedTarget,
                                activeKey = activeKey,
                                selectedKey = selectedKey,
                                testing = testProgress != null,
                                addMenuOpen = addMenuOpen,
                                moreMenuOpen = moreMenuOpen,
                                onOpenDrawer = { scope.launch { drawerState.open() } },
                                onToggleSearch = {
                                    searchOpen = !searchOpen
                                    if (!searchOpen) query = ""
                                },
                                onQuery = { query = it },
                                onToggleAddMenu = { addMenuOpen = it },
                                onToggleMoreMenu = { moreMenuOpen = it },
                                onSelectGroup = { groupKey = it },
                                onTestVisible = {
                                    val keys = if (visibleServers.isEmpty()) emptyList() else visibleServers.map { it.key }
                                    controller.engine.test(keys)
                                },
                                onImportClipboard = {
                                    addMenuOpen = false
                                    val text = controller.readClipboard().trim()
                                    importText = text.ifEmpty { null }
                                    importOpen = true
                                },
                                onImportManual = {
                                    addMenuOpen = false
                                    importText = null
                                    importOpen = true
                                },
                                onWarp = {
                                    addMenuOpen = false
                                    warpOpen = true
                                },
                                onSort = { nextSort ->
                                    sort = nextSort
                                    moreMenuOpen = false
                                },
                                onRefresh = {
                                    moreMenuOpen = false
                                    controller.engine.refresh()
                                },
                                onSwitchToZeroNet = {
                                    moreMenuOpen = false
                                    controller.update { it.copy(uiStyle = UiStyle.ZeroNet) }
                                },
                                onToggleConnect = { controller.toggle() },
                                onTestSelected = {
                                    val targetKey = activeKey ?: selectedKey
                                    if (targetKey != null) {
                                        controller.engine.test(listOf(targetKey))
                                    } else {
                                        controller.engine.test(emptyList())
                                    }
                                },
                                onSelectTarget = { target -> controller.selectTarget(target) },
                                onOpenDetails = { key -> detailKey = key },
                                onToggleFavorite = { key, favorite ->
                                    controller.servers.setFavorite(key, favorite)
                                },
                            )
                        }
                        V2RayNgPage.Engines -> {
                            Scaffold(
                                containerColor = c.bg,
                                topBar = {
                                    TopAppBar(
                                        title = { Text(stringResource(R.string.tab_engines), color = c.text) },
                                        navigationIcon = {
                                            IconButton(onClick = { page = V2RayNgPage.Profiles }) {
                                                Icon(ZeroIcons.Back, contentDescription = null, tint = c.text)
                                            }
                                        },
                                        colors = TopAppBarDefaults.topAppBarColors(containerColor = c.surface),
                                    )
                                },
                            ) { pad ->
                                Box(Modifier.fillMaxSize().padding(pad)) {
                                    EnginesRoute(onOpenScanner = { page = V2RayNgPage.Scanner })
                                }
                            }
                        }
                        V2RayNgPage.Scanner -> {
                            Scaffold(
                                containerColor = c.bg,
                                topBar = {
                                    TopAppBar(
                                        title = { Text(stringResource(R.string.tab_scanner), color = c.text) },
                                        navigationIcon = {
                                            IconButton(onClick = { page = V2RayNgPage.Profiles }) {
                                                Icon(ZeroIcons.Back, contentDescription = null, tint = c.text)
                                            }
                                        },
                                        colors = TopAppBarDefaults.topAppBarColors(containerColor = c.surface),
                                    )
                                },
                            ) { pad ->
                                Box(Modifier.fillMaxSize().padding(pad)) {
                                    ScannerRoute()
                                }
                            }
                        }
                        V2RayNgPage.Settings -> {
                            Scaffold(
                                containerColor = c.bg,
                                topBar = {
                                    TopAppBar(
                                        title = { Text(stringResource(R.string.tab_settings), color = c.text) },
                                        navigationIcon = {
                                            IconButton(onClick = { page = V2RayNgPage.Profiles }) {
                                                Icon(ZeroIcons.Back, contentDescription = null, tint = c.text)
                                            }
                                        },
                                        colors = TopAppBarDefaults.topAppBarColors(containerColor = c.surface),
                                    )
                                },
                            ) { pad ->
                                Box(Modifier.fillMaxSize().padding(pad)) {
                                    SettingsRoute()
                                }
                            }
                        }
                    }
                }
            }

            MessagePill(
                messages = controller.messages,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = navBottom + 72.dp),
            )
            OverlayLayer(overlayHost)

            val detail = remember(detailKey, servers) { detailKey?.let { k -> servers.firstOrNull { it.key == k } } }
            ServerDetailSheet(
                server = detail,
                subscriptions = subscriptions,
                testing = testProgress != null,
                now = System.currentTimeMillis(),
                onConnect = {
                    detailKey = null
                    controller.selectTarget(ConnectTarget.Specific(it.key))
                },
                onTest = { controller.engine.test(listOf(it.key)) },
                onCopyLink = { controller.copy(it.link, sensitive = true) },
                onFavorite = { s, fav -> controller.servers.setFavorite(s.key, fav) },
                onExcluded = { s, excluded -> controller.servers.setExcluded(s.key, excluded) },
                onDelete = {
                    controller.servers.delete(listOf(it.key))
                    detailKey = null
                    controller.messages.show(resources.getString(R.string.msg_deleted))
                },
                onDismiss = { detailKey = null },
            )

            ImportSheet(
                visible = importOpen,
                initialText = importText,
                profiles = servers,
                onImport = { text -> controller.engine.import(text) },
                onAddSubscription = { name, url ->
                    controller.engine.addSubscription(name, url)
                    controller.messages.show(resources.getString(R.string.msg_subscription_added))
                    importOpen = false
                },
                readClipboard = controller::readClipboard,
                onWarp = { importOpen = false; warpOpen = true },
                onDismiss = { importOpen = false },
            )

            MyServerSheet(controller.myServer)

            WarpSheet(
                visible = warpOpen,
                state = warp,
                onStart = { controller.engine.warpStart() },
                onCancel = { controller.engine.warpCancel() },
                onDismiss = { warpOpen = false; controller.engine.warpCancel() },
            )

            DiagnosticsSheet(
                visible = diagOpen,
                diagnosis = diagnosis,
                onRun = { controller.engine.diagnose() },
                onLogs = {
                    diagOpen = false
                    logsOpen = true
                },
                onDismiss = { diagOpen = false },
            )

            LogsSheet(
                visible = logsOpen,
                detailed = settings.logs,
                onDismiss = { logsOpen = false },
                onCopy = { text -> controller.copy(text) },
            )

            val updateActions = remember(controller) {
                UpdateActions(
                    onUpdate = controller.updater::download,
                    onLater = controller::dismissUpdate,
                    onCancel = controller.updater::cancel,
                    onInstall = controller::installUpdate,
                    onOpenPage = controller.platform::openUrl,
                    canInstall = controller.updater::canInstall,
                )
            }
            UpdateSheet(controller.updateSheetOpen, update, updateActions)
            WarpConsentSheet(controller.warpConsentOpen, controller::answerWarpConsent)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun V2RayNgProfilesView(
    groups: List<Pair<String, V2RayNgGroup>>,
    selectedGroupKey: String,
    selectedGroup: V2RayNgGroup,
    allServers: List<Server>,
    visibleServers: List<Server>,
    conn: ConnState,
    upRate: Long,
    downRate: Long,
    selectedTarget: ConnectTarget,
    activeKey: String?,
    selectedKey: String?,
    hazeState: HazeState? = null,
    searchOpen: Boolean = false,
    query: String = "",
    sort: V2RayNgSort = V2RayNgSort.Default,
    testing: Boolean = false,
    addMenuOpen: Boolean = false,
    moreMenuOpen: Boolean = false,
    onOpenDrawer: () -> Unit = {},
    onToggleSearch: () -> Unit = {},
    onQuery: (String) -> Unit = {},
    onToggleAddMenu: (Boolean) -> Unit = {},
    onToggleMoreMenu: (Boolean) -> Unit = {},
    onSelectGroup: (String) -> Unit = {},
    onTestVisible: () -> Unit = {},
    onImportClipboard: () -> Unit = {},
    onImportManual: () -> Unit = {},
    onWarp: () -> Unit = {},
    onSort: (V2RayNgSort) -> Unit = {},
    onRefresh: () -> Unit = {},
    onSwitchToZeroNet: () -> Unit = {},
    onToggleConnect: () -> Unit = {},
    onTestSelected: () -> Unit = {},
    onSelectTarget: (ConnectTarget) -> Unit = {},
    onOpenDetails: (String) -> Unit = {},
    onToggleFavorite: (String, Boolean) -> Unit = { _, _ -> },
) {
    val c = ZeroTheme.colors
    Scaffold(
        containerColor = c.bg,
        modifier = Modifier.fillMaxSize().let { base ->
            if (hazeState != null) base.hazeSource(hazeState) else base
        },
        topBar = {
            V2RayNgTopBar(
                searchOpen = searchOpen,
                query = query,
                testing = testing,
                addMenuOpen = addMenuOpen,
                moreMenuOpen = moreMenuOpen,
                sort = sort,
                onOpenDrawer = onOpenDrawer,
                onToggleSearch = onToggleSearch,
                onQuery = onQuery,
                onToggleAddMenu = onToggleAddMenu,
                onToggleMoreMenu = onToggleMoreMenu,
                onTestVisible = onTestVisible,
                onImportClipboard = onImportClipboard,
                onImportManual = onImportManual,
                onWarp = onWarp,
                onSort = onSort,
                onRefresh = onRefresh,
                onSwitchToZeroNet = onSwitchToZeroNet,
            )
        },
        floatingActionButton = {
            V2RayNgFab(
                conn = conn,
                onClick = onToggleConnect,
            )
        },
        bottomBar = {
            V2RayNgBottomBar(
                conn = conn,
                upRate = upRate,
                downRate = downRate,
                selectedServer = allServers.firstOrNull { it.key == (activeKey ?: selectedKey) },
                testing = testing,
                onTestSelected = onTestSelected,
            )
        },
    ) { innerPadding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            V2RayNgGroupTabs(
                groups = groups,
                selectedKey = selectedGroupKey,
                servers = allServers,
                onSelect = onSelectGroup,
            )
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (selectedGroup == V2RayNgGroup.All || selectedGroup == V2RayNgGroup.Fastest) {
                    item(key = "auto_fastest") {
                        AutoFastestCard(
                            selected = selectedTarget == ConnectTarget.Fastest,
                            active = conn is ConnState.Connected && selectedTarget == ConnectTarget.Fastest,
                            onClick = { onSelectTarget(ConnectTarget.Fastest) },
                        )
                    }
                }
                if (visibleServers.isEmpty()) {
                    item(key = "empty") {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                stringResource(R.string.v2rayng_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.muted,
                            )
                        }
                    }
                } else {
                    items(visibleServers, key = { it.key }) { server ->
                        V2RayNgServerCard(
                            server = server,
                            selected = server.key == selectedKey,
                            connected = server.key == activeKey,
                            onSelect = { onSelectTarget(ConnectTarget.Specific(server.key)) },
                            onDetails = { onOpenDetails(server.key) },
                            onFavorite = { onToggleFavorite(server.key, !server.favorite) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun V2RayNgDrawerContent(
    currentPage: V2RayNgPage,
    mode: ConnectionMode,
    uiStyle: UiStyle,
    onSelectPage: (V2RayNgPage) -> Unit,
    onOpenImport: () -> Unit,
    onOpenMyServer: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onSwitchStyle: (UiStyle) -> Unit,
) {
    val c = ZeroTheme.colors
    val itemColors = NavigationDrawerItemDefaults.colors(
        selectedContainerColor = c.accent.copy(alpha = 0.14f),
        selectedIconColor = c.accent,
        selectedTextColor = c.text,
        unselectedIconColor = c.muted,
        unselectedTextColor = c.text,
    )
    ModalDrawerSheet(drawerContainerColor = c.surface) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(ZeroIcons.Shield, null, tint = c.accent, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleMedium, color = c.text)
                    Text(
                        if (mode == ConnectionMode.Vpn) stringResource(R.string.settings_mode_vpn) else stringResource(R.string.settings_mode_proxy),
                        style = MaterialTheme.typography.labelMedium,
                        color = c.muted,
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Segmented(
                options = UiStyle.entries,
                selected = uiStyle,
                onSelect = onSwitchStyle,
                label = {
                    stringResource(
                        when (it) {
                            UiStyle.ZeroNet -> R.string.ui_style_zeronet
                            UiStyle.V2RayNg -> R.string.ui_style_v2rayng
                        },
                    )
                },
            )
        }
        HorizontalDivider(color = c.hairline)
        Spacer(Modifier.height(8.dp))
        NavigationDrawerItem(
            label = { Text(stringResource(R.string.v2rayng_menu_profiles)) },
            selected = currentPage == V2RayNgPage.Profiles,
            onClick = { onSelectPage(V2RayNgPage.Profiles) },
            icon = { Icon(ZeroIcons.Globe, null) },
            colors = itemColors,
            modifier = Modifier.padding(horizontal = 12.dp),
        )
        NavigationDrawerItem(
            label = { Text(stringResource(R.string.tab_engines)) },
            selected = currentPage == V2RayNgPage.Engines,
            onClick = { onSelectPage(V2RayNgPage.Engines) },
            icon = { Icon(EngineIcons.Layers, null) },
            colors = itemColors,
            modifier = Modifier.padding(horizontal = 12.dp),
        )
        NavigationDrawerItem(
            label = { Text(stringResource(R.string.v2rayng_menu_subscriptions)) },
            selected = false,
            onClick = onOpenImport,
            icon = { Icon(ZeroIcons.Plus, null) },
            colors = itemColors,
            modifier = Modifier.padding(horizontal = 12.dp),
        )
        NavigationDrawerItem(
            label = { Text(stringResource(R.string.tab_scanner)) },
            selected = currentPage == V2RayNgPage.Scanner,
            onClick = { onSelectPage(V2RayNgPage.Scanner) },
            icon = { Icon(ZeroIcons.Radar, null) },
            colors = itemColors,
            modifier = Modifier.padding(horizontal = 12.dp),
        )
        NavigationDrawerItem(
            label = { Text(stringResource(R.string.ms_card_title)) },
            selected = false,
            onClick = onOpenMyServer,
            icon = { Icon(ZeroIcons.Shield, null) },
            colors = itemColors,
            modifier = Modifier.padding(horizontal = 12.dp),
        )
        NavigationDrawerItem(
            label = { Text(stringResource(R.string.v2rayng_menu_diagnostics)) },
            selected = false,
            onClick = onOpenDiagnostics,
            icon = { Icon(ZeroIcons.Signal, null) },
            colors = itemColors,
            modifier = Modifier.padding(horizontal = 12.dp),
        )
        NavigationDrawerItem(
            label = { Text(stringResource(R.string.tab_settings)) },
            selected = currentPage == V2RayNgPage.Settings,
            onClick = { onSelectPage(V2RayNgPage.Settings) },
            icon = { Icon(ZeroIcons.Settings, null) },
            colors = itemColors,
            modifier = Modifier.padding(horizontal = 12.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun V2RayNgTopBar(
    searchOpen: Boolean,
    query: String,
    testing: Boolean,
    addMenuOpen: Boolean,
    moreMenuOpen: Boolean,
    sort: V2RayNgSort,
    onOpenDrawer: () -> Unit,
    onToggleSearch: () -> Unit,
    onQuery: (String) -> Unit,
    onToggleAddMenu: (Boolean) -> Unit,
    onToggleMoreMenu: (Boolean) -> Unit,
    onTestVisible: () -> Unit,
    onImportClipboard: () -> Unit,
    onImportManual: () -> Unit,
    onWarp: () -> Unit,
    onSort: (V2RayNgSort) -> Unit,
    onRefresh: () -> Unit,
    onSwitchToZeroNet: () -> Unit,
) {
    val c = ZeroTheme.colors
    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = c.surface),
        navigationIcon = {
            IconButton(onClick = onOpenDrawer) {
                Icon(ZeroIcons.Menu, contentDescription = null, tint = c.text)
            }
        },
        title = {
            if (searchOpen) {
                ZeroTextField(
                    value = query,
                    onValueChange = onQuery,
                    placeholder = stringResource(R.string.servers_search),
                    leading = ZeroIcons.Search,
                    clearLabel = stringResource(R.string.action_clear),
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                Text(
                    stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    color = c.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        actions = {
            IconButton(onClick = onToggleSearch) {
                Icon(if (searchOpen) ZeroIcons.Close else ZeroIcons.Search, contentDescription = null, tint = c.text)
            }
            Box {
                IconButton(onClick = { onToggleAddMenu(true) }) {
                    Icon(ZeroIcons.Plus, contentDescription = null, tint = c.text)
                }
                DropdownMenu(expanded = addMenuOpen, onDismissRequest = { onToggleAddMenu(false) }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.v2rayng_import_clipboard)) },
                        leadingIcon = { Icon(ZeroIcons.Paste, null) },
                        onClick = onImportClipboard,
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.v2rayng_import_manual)) },
                        leadingIcon = { Icon(ZeroIcons.Qr, null) },
                        onClick = onImportManual,
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.v2rayng_add_subscription)) },
                        leadingIcon = { Icon(ZeroIcons.Link, null) },
                        onClick = onImportManual,
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.v2rayng_free_warp)) },
                        leadingIcon = { Icon(ZeroIcons.Bolt, null) },
                        onClick = onWarp,
                    )
                }
            }
            IconButton(onClick = onTestVisible, enabled = !testing) {
                if (testing) {
                    CircularProgressIndicator(Modifier.size(20.dp), color = c.accent, strokeWidth = 2.dp)
                } else {
                    Icon(ZeroIcons.Bolt, contentDescription = null, tint = c.text)
                }
            }
            Box {
                IconButton(onClick = { onToggleMoreMenu(true) }) {
                    Icon(ZeroIcons.MoreVert, contentDescription = null, tint = c.text)
                }
                DropdownMenu(expanded = moreMenuOpen, onDismissRequest = { onToggleMoreMenu(false) }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.v2rayng_switch_zeronet)) },
                        leadingIcon = { Icon(ZeroIcons.Home, null) },
                        onClick = onSwitchToZeroNet,
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_refresh_servers)) },
                        leadingIcon = { Icon(ZeroIcons.Refresh, null) },
                        onClick = onRefresh,
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.v2rayng_sort_default)) },
                        trailingIcon = if (sort == V2RayNgSort.Default) ({ Icon(ZeroIcons.Check, null) }) else null,
                        onClick = { onSort(V2RayNgSort.Default) },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.v2rayng_sort_delay)) },
                        trailingIcon = if (sort == V2RayNgSort.DelayAsc) ({ Icon(ZeroIcons.Check, null) }) else null,
                        onClick = { onSort(V2RayNgSort.DelayAsc) },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.v2rayng_sort_name)) },
                        trailingIcon = if (sort == V2RayNgSort.NameAsc) ({ Icon(ZeroIcons.Check, null) }) else null,
                        onClick = { onSort(V2RayNgSort.NameAsc) },
                    )
                }
            }
        },
    )
}

@Composable
private fun V2RayNgGroupTabs(
    groups: List<Pair<String, V2RayNgGroup>>,
    selectedKey: String,
    servers: List<Server>,
    onSelect: (String) -> Unit,
) {
    val c = ZeroTheme.colors
    val locale = currentLocale()
    val selectedIdx = groups.indexOfFirst { it.first == selectedKey }.coerceAtLeast(0)
    ScrollableTabRow(
        selectedTabIndex = selectedIdx,
        containerColor = c.surface,
        contentColor = c.accent,
        edgePadding = 12.dp,
        indicator = { positions ->
            if (selectedIdx in positions.indices) {
                TabRowDefaults.SecondaryIndicator(
                    Modifier.tabIndicatorOffset(positions[selectedIdx]),
                    color = c.accent,
                )
            }
        },
    ) {
        groups.forEach { (key, group) ->
            val label = when (group) {
                V2RayNgGroup.All -> "${stringResource(R.string.v2rayng_group_all)} (${Num.int(servers.size, locale)})"
                V2RayNgGroup.Fastest -> stringResource(R.string.v2rayng_group_fastest)
                V2RayNgGroup.Mine -> stringResource(R.string.v2rayng_group_mine)
                is V2RayNgGroup.Sub -> group.name
            }
            Tab(
                selected = key == selectedKey,
                onClick = { onSelect(key) },
                text = {
                    Text(
                        label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = if (key == selectedKey) c.accent else c.muted,
                    )
                },
            )
        }
    }
}

@Composable
private fun AutoFastestCard(
    selected: Boolean,
    active: Boolean,
    onClick: () -> Unit,
) {
    val c = ZeroTheme.colors
    val stripeColor = when {
        active -> c.ok
        selected -> c.accent
        else -> Color.Transparent
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(c.surfaceHi)
            .border(1.dp, if (active || selected) stripeColor.copy(alpha = 0.55f) else c.border, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .heightIn(min = 60.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .width(5.dp)
                .height(60.dp)
                .background(stripeColor),
        )
        Spacer(Modifier.width(12.dp))
        Icon(ZeroIcons.Bolt, null, tint = if (active) c.ok else c.accent, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f).padding(vertical = 10.dp)) {
            Text(stringResource(R.string.v2rayng_auto_title), style = MaterialTheme.typography.titleSmall, color = c.text, fontWeight = FontWeight.SemiBold)
            Text(stringResource(R.string.v2rayng_auto_subtitle), style = MaterialTheme.typography.bodySmall, color = c.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(12.dp))
    }
}

@Composable
private fun V2RayNgServerCard(
    server: Server,
    selected: Boolean,
    connected: Boolean,
    onSelect: () -> Unit,
    onDetails: () -> Unit,
    onFavorite: () -> Unit,
) {
    val c = ZeroTheme.colors
    val context = LocalContext.current
    val locale = currentLocale()
    val stripeColor = when {
        connected -> c.ok
        selected -> c.accent
        else -> Color.Transparent
    }
    val delayColor = when (V2RayNgModel.delayTier(server)) {
        DelayTier.Good -> c.ok
        DelayTier.Fair -> c.warn
        DelayTier.Slow, DelayTier.Bad -> c.err
        DelayTier.Untested -> c.muted
    }
    val delayText = if (server.delayMs < 0 && server.lastTestedAt > 0) {
        stringResource(R.string.delay_failed)
    } else {
        formatDelay(context, server.delayMs, locale)
    }
    val proto = V2RayNgModel.protocolTag(server)
    val xport = V2RayNgModel.transportSummary(server)

    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(c.surface)
            .border(1.dp, if (connected || selected) stripeColor.copy(alpha = 0.55f) else c.hairline, RoundedCornerShape(12.dp))
            .clickable(onClick = onSelect)
            .heightIn(min = 68.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .width(5.dp)
                .height(68.dp)
                .background(stripeColor),
        )
        Spacer(Modifier.width(12.dp))
        Column(
            Modifier
                .weight(1f)
                .padding(vertical = 10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    server.name.ifBlank { server.host },
                    style = MaterialTheme.typography.titleSmall,
                    color = c.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (server.country.isNotBlank()) {
                    Spacer(Modifier.width(6.dp))
                    Badge(server.country, c.info)
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Badge(if (xport.isNotBlank()) "$proto · $xport" else proto, c.accent)
                Spacer(Modifier.width(8.dp))
                Text(
                    "${server.host}:${server.port}",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Text(
            delayText,
            style = MaterialTheme.typography.labelMedium,
            color = delayColor,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 6.dp),
        )
        IconButton(onClick = onFavorite) {
            Icon(
                if (server.favorite) ZeroIcons.StarFilled else ZeroIcons.Star,
                contentDescription = null,
                tint = if (server.favorite) c.accent else c.muted,
                modifier = Modifier.size(19.dp),
            )
        }
        IconButton(onClick = onDetails) {
            Icon(
                ZeroIcons.Info,
                contentDescription = null,
                tint = c.muted,
                modifier = Modifier.size(19.dp),
            )
        }
    }
}

@Composable
private fun V2RayNgFab(
    conn: ConnState,
    onClick: () -> Unit,
) {
    val c = ZeroTheme.colors
    val busy = conn is ConnState.Searching || conn is ConnState.Connecting || conn is ConnState.Reconnecting || conn is ConnState.Disconnecting
    val container = when (conn) {
        is ConnState.Connected -> c.ok
        is ConnState.Failed -> c.err
        else -> c.accent
    }
    FloatingActionButton(
        onClick = onClick,
        shape = CircleShape,
        containerColor = container,
        contentColor = c.bg,
    ) {
        when {
            busy -> CircularProgressIndicator(Modifier.size(24.dp), color = c.bg, strokeWidth = 2.5.dp)
            conn is ConnState.Connected -> Icon(ZeroIcons.Stop, contentDescription = stringResource(R.string.orb_action_disconnect), tint = c.bg)
            else -> Icon(ZeroIcons.Play, contentDescription = stringResource(R.string.action_connect), tint = c.bg)
        }
    }
}

@Composable
private fun V2RayNgBottomBar(
    conn: ConnState,
    upRate: Long,
    downRate: Long,
    selectedServer: Server?,
    testing: Boolean,
    onTestSelected: () -> Unit,
) {
    val c = ZeroTheme.colors
    val context = LocalContext.current
    val locale = currentLocale()
    val statusText = when (conn) {
        is ConnState.Connected -> stringResource(R.string.state_connected_to, conn.server.name.ifBlank { conn.server.host })
        is ConnState.Searching -> stringResource(R.string.state_connecting)
        is ConnState.Connecting -> stringResource(R.string.state_connecting)
        is ConnState.Reconnecting -> stringResource(R.string.stage_reconnecting)
        is ConnState.Disconnecting -> stringResource(R.string.stage_disconnecting)
        is ConnState.Failed -> stringResource(R.string.orb_failed)
        ConnState.Idle -> stringResource(R.string.state_disconnected)
    }
    val dotColor = when (conn) {
        is ConnState.Connected -> c.ok
        is ConnState.Failed -> c.err
        is ConnState.Searching, is ConnState.Connecting, is ConnState.Reconnecting -> c.accent
        else -> c.muted
    }
    val up = formatRate(context, upRate, locale)
    val down = formatRate(context, downRate, locale)
    val testLabel = when {
        conn is ConnState.Connected && conn.delayMs >= 0 -> formatDelay(context, conn.delayMs, locale)
        selectedServer != null && selectedServer.delayMs >= 0 -> formatDelay(context, selectedServer.delayMs, locale)
        else -> stringResource(R.string.v2rayng_tap_to_test)
    }

    Surface(
        color = c.surface,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(dotColor))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(statusText, style = MaterialTheme.typography.labelLarge, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (conn is ConnState.Connected) {
                    Text(
                        "↑ ${up.number} ${up.unit}   ↓ ${down.number} ${down.unit}",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.muted,
                        maxLines = 1,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Text(
                testLabel,
                style = MaterialTheme.typography.labelMedium,
                color = if (testing) c.muted else c.accent,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(enabled = !testing, onClick = onTestSelected)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
    }
}
