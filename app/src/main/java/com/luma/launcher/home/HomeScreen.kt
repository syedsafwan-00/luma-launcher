package com.luma.launcher.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.mandatorySystemGestures
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.luma.launcher.appdrawer.AlphabetFastScroller
import com.luma.launcher.apps.AppFolderUi
import com.luma.launcher.apps.AppInfo
import com.luma.launcher.apps.AppRepository
import com.luma.launcher.storage.HomeWidgetEntity
import com.luma.launcher.storage.LumaSettings
import com.luma.launcher.themes.HomeMode
import com.luma.launcher.themes.LocalLumaColors
import com.luma.launcher.ui.components.AppIconView
import com.luma.launcher.ui.components.LumaCard
import com.luma.launcher.ui.components.SectionHeader
import com.luma.launcher.widgets.LumaAppWidgetHost
import com.luma.launcher.widgets.LumaWidgetCard
import com.luma.launcher.widgets.WidgetRepository
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    apps: List<AppInfo>,
    favorites: List<AppInfo>,
    folders: List<AppFolderUi>,
    widgets: List<HomeWidgetEntity>,
    settings: LumaSettings,
    appRepository: AppRepository,
    widgetHost: LumaAppWidgetHost,
    widgetRepository: WidgetRepository,
    isEditingWidgets: Boolean,
    onToggleEditWidgets: () -> Unit,
    onLaunchApp: (AppInfo) -> Unit,
    onLongPressApp: (AppInfo) -> Unit,
    onOpenFolder: (AppFolderUi) -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenWidgetPicker: (Int) -> Unit,
    onSwipeUpGesture: () -> Unit,
    onSwipeDownGesture: () -> Unit,
    onDoubleTapGesture: () -> Unit,
    onMoveWidget: (HomeWidgetEntity, Int) -> Unit,
    onMoveWidgetPage: (HomeWidgetEntity) -> Unit,
    onResizeWidget: (HomeWidgetEntity, Int) -> Unit,
    onConfigureWidget: (HomeWidgetEntity) -> Unit,
    onRemoveWidget: (HomeWidgetEntity) -> Unit,
    onWeatherNoteConfigure: () -> Unit
) {
    val colors = LocalLumaColors.current
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val pageCount = if (settings.gestureConfig.horizontalPagesEnabled) 2 else 1
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { pageCount })

    val safeDrawingPadding = WindowInsets.safeDrawing.asPaddingValues()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val topInset = safeDrawingPadding.calculateTopPadding()
    val startInset = safeDrawingPadding.calculateStartPadding(layoutDirection)
    val endInset = safeDrawingPadding.calculateEndPadding(layoutDirection)

    val bottomFloatingReserve = (if (settings.showHomeSearchBar) 66.dp else 0.dp) + 22.dp
    val listBottomPadding = navBarBottom + bottomFloatingReserve + 12.dp

    val mandatoryGestures = WindowInsets.mandatorySystemGestures
    val topSystemGesturePx = mandatoryGestures.getTop(density).toFloat()
    val bottomSystemGesturePx = mandatoryGestures.getBottom(density).toFloat()

    var dragAccum by remember { mutableFloatStateOf(0f) }
    var dragStartedInSystemZone by remember { mutableStateOf(false) }
    var overscrollAccum by remember { mutableFloatStateOf(0f) }

    val gestureNestedScroll = remember(onSwipeUpGesture, onSwipeDownGesture) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source == NestedScrollSource.UserInput && available.y != 0f) {
                    overscrollAccum += available.y
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (overscrollAccum > 180f || available.y > 1400f) {
                    onSwipeDownGesture()
                } else if (overscrollAccum < -180f || available.y < -1400f) {
                    onSwipeUpGesture()
                }
                overscrollAccum = 0f
                return Velocity.Zero
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.scrimBackground)
            .nestedScroll(gestureNestedScroll)
            .pointerInput(onDoubleTapGesture) {
                detectTapGestures(onDoubleTap = { onDoubleTapGesture() })
            }
            .pointerInput(onSwipeUpGesture, onSwipeDownGesture, topSystemGesturePx, bottomSystemGesturePx) {
                detectVerticalDragGestures(
                    onDragStart = { startOffset ->
                        dragAccum = 0f
                        // Never compete with Android's native top shade or bottom Home/Recents gesture zones
                        val inTopZone = startOffset.y < topSystemGesturePx
                        val inBottomZone = startOffset.y > (size.height - bottomSystemGesturePx)
                        dragStartedInSystemZone = inTopZone || inBottomZone
                    },
                    onVerticalDrag = { _, dragAmount ->
                        if (!dragStartedInSystemZone) {
                            dragAccum += dragAmount
                        }
                    },
                    onDragEnd = {
                        if (!dragStartedInSystemZone) {
                            if (dragAccum < -120f) onSwipeUpGesture()
                            else if (dragAccum > 120f) onSwipeDownGesture()
                        }
                        dragAccum = 0f
                        dragStartedInSystemZone = false
                    },
                    onDragCancel = {
                        dragAccum = 0f
                        dragStartedInSystemZone = false
                    }
                )
            }
    ) {
        val isWideLayout = maxWidth >= 680.dp

        Box(modifier = Modifier.fillMaxSize()) {
            // Content extends fully edge-to-edge behind both status bar and transparent gesture bar
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                if (page == 0) {
                    val page0Widgets = remember(widgets) { widgets.filter { it.pageIndex == 0 } }
                    if (isWideLayout) {
                        TabletHomePage(
                            apps = apps,
                            favorites = favorites,
                            folders = folders,
                            widgets = page0Widgets,
                            settings = settings,
                            appRepository = appRepository,
                            widgetHost = widgetHost,
                            widgetRepository = widgetRepository,
                            isEditingWidgets = isEditingWidgets,
                            topInset = topInset,
                            bottomInset = listBottomPadding,
                            startInset = startInset,
                            endInset = endInset,
                            onToggleEditWidgets = onToggleEditWidgets,
                            onLaunchApp = onLaunchApp,
                            onLongPressApp = onLongPressApp,
                            onOpenFolder = onOpenFolder,
                            onOpenDrawer = onOpenDrawer,
                            onOpenSearch = onOpenSearch,
                            onOpenSettings = onOpenSettings,
                            onOpenWidgetPicker = { onOpenWidgetPicker(0) },
                            onMoveWidget = onMoveWidget,
                            onMoveWidgetPage = onMoveWidgetPage,
                            onResizeWidget = onResizeWidget,
                            onConfigureWidget = onConfigureWidget,
                            onRemoveWidget = onRemoveWidget,
                            onWeatherNoteConfigure = onWeatherNoteConfigure
                        )
                    } else {
                        PhoneHomePage(
                            apps = apps,
                            favorites = favorites,
                            folders = folders,
                            widgets = page0Widgets,
                            settings = settings,
                            appRepository = appRepository,
                            widgetHost = widgetHost,
                            widgetRepository = widgetRepository,
                            isEditingWidgets = isEditingWidgets,
                            topInset = topInset,
                            bottomInset = listBottomPadding,
                            startInset = startInset,
                            endInset = endInset,
                            onToggleEditWidgets = onToggleEditWidgets,
                            onLaunchApp = onLaunchApp,
                            onLongPressApp = onLongPressApp,
                            onOpenFolder = onOpenFolder,
                            onOpenDrawer = onOpenDrawer,
                            onOpenSearch = onOpenSearch,
                            onOpenSettings = onOpenSettings,
                            onOpenWidgetPicker = { onOpenWidgetPicker(0) },
                            onMoveWidget = onMoveWidget,
                            onMoveWidgetPage = onMoveWidgetPage,
                            onResizeWidget = onResizeWidget,
                            onConfigureWidget = onConfigureWidget,
                            onRemoveWidget = onRemoveWidget,
                            onWeatherNoteConfigure = onWeatherNoteConfigure
                        )
                    }
                } else {
                    val page1Widgets = remember(widgets) { widgets.filter { it.pageIndex != 0 } }
                    WidgetBoardPage(
                        widgets = page1Widgets,
                        settings = settings,
                        widgetHost = widgetHost,
                        widgetRepository = widgetRepository,
                        isEditingWidgets = isEditingWidgets,
                        topInset = topInset,
                        bottomInset = listBottomPadding,
                        startInset = startInset,
                        endInset = endInset,
                        onToggleEditWidgets = onToggleEditWidgets,
                        onOpenWidgetPicker = { onOpenWidgetPicker(1) },
                        onMoveWidget = onMoveWidget,
                        onMoveWidgetPage = onMoveWidgetPage,
                        onResizeWidget = onResizeWidget,
                        onConfigureWidget = onConfigureWidget,
                        onRemoveWidget = onRemoveWidget,
                        onWeatherNoteConfigure = onWeatherNoteConfigure
                    )
                }
            }

            // Floating bottom search bar & subtle page dots — zero opaque navigation bar background
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .padding(bottom = navBarBottom + 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (settings.showHomeSearchBar) {
                    MinimalSearchBar(
                        onOpenSearch = onOpenSearch,
                        onOpenDrawer = onOpenDrawer,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenDrawer)
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (pageCount > 1) {
                        repeat(pageCount) { index ->
                            val active = pagerState.currentPage == index
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 4.dp)
                                    .size(width = if (active) 18.dp else 6.dp, height = 6.dp)
                                    .clip(CircleShape)
                                    .background(if (active) colors.accent else colors.textSecondary.copy(alpha = 0.4f))
                            )
                        }
                    } else {
                        Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Swipe up for apps", tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PhoneHomePage(
    apps: List<AppInfo>,
    favorites: List<AppInfo>,
    folders: List<AppFolderUi>,
    widgets: List<HomeWidgetEntity>,
    settings: LumaSettings,
    appRepository: AppRepository,
    widgetHost: LumaAppWidgetHost,
    widgetRepository: WidgetRepository,
    isEditingWidgets: Boolean,
    topInset: Dp,
    bottomInset: Dp,
    startInset: Dp,
    endInset: Dp,
    onToggleEditWidgets: () -> Unit,
    onLaunchApp: (AppInfo) -> Unit,
    onLongPressApp: (AppInfo) -> Unit,
    onOpenFolder: (AppFolderUi) -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenWidgetPicker: () -> Unit,
    onMoveWidget: (HomeWidgetEntity, Int) -> Unit,
    onMoveWidgetPage: (HomeWidgetEntity) -> Unit,
    onResizeWidget: (HomeWidgetEntity, Int) -> Unit,
    onConfigureWidget: (HomeWidgetEntity) -> Unit,
    onRemoveWidget: (HomeWidgetEntity) -> Unit,
    onWeatherNoteConfigure: () -> Unit
) {
    val colors = LocalLumaColors.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val showWidgetsOnHome = settings.homeMode == HomeMode.WIDGET_RICH
    val grouped = remember(apps) { apps.groupBy { it.firstLetter }.toSortedMap() }
    val letters = remember(grouped) { grouped.keys.toList() }

    val letterIndexMap = remember(grouped, showWidgetsOnHome, widgets, favorites, folders, settings.showAppListOnHome) {
        var idx = 1 // header
        if (showWidgetsOnHome && widgets.isNotEmpty()) idx += 1 + widgets.size
        if (favorites.isNotEmpty()) idx += 1 + favorites.size
        if (folders.isNotEmpty()) idx += 1 + folders.size
        val map = mutableMapOf<Char, Int>()
        if (settings.showAppListOnHome) {
            grouped.forEach { (ch, list) ->
                map[ch] = idx
                idx += 1 + list.size
            }
        }
        map
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = topInset,
                bottom = bottomInset,
                start = startInset,
                end = endInset + if (settings.showAlphabetScrollbar && settings.showAppListOnHome) 26.dp else 0.dp
            )
        ) {
            item {
                Spacer(Modifier.height(14.dp))
                HomeClockHeader(
                    settings = settings,
                    onOpenSettings = onOpenSettings,
                    onOpenWidgetPicker = onOpenWidgetPicker
                )
            }

            if (showWidgetsOnHome && widgets.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "WIDGETS",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.accent
                        )
                        TextButton(onClick = onToggleEditWidgets) {
                            Icon(
                                imageVector = if (isEditingWidgets) Icons.Rounded.Check else Icons.Rounded.Edit,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(if (isEditingWidgets) "Done" else "Edit", color = colors.accent)
                        }
                    }
                }
                items(widgets, key = { "hw_${it.id}" }) { entity ->
                    val idx = widgets.indexOf(entity)
                    LumaWidgetCard(
                        entity = entity,
                        widgetHost = widgetHost,
                        widgetRepository = widgetRepository,
                        settings = settings,
                        isEditing = isEditingWidgets,
                        canMoveUp = idx > 0,
                        canMoveDown = idx < widgets.lastIndex,
                        onMoveUp = { onMoveWidget(entity, -1) },
                        onMoveDown = { onMoveWidget(entity, +1) },
                        onMovePage = { onMoveWidgetPage(entity) },
                        onResizeHeight = { h -> onResizeWidget(entity, h) },
                        onConfigure = { onConfigureWidget(entity) },
                        onRemove = { onRemoveWidget(entity) },
                        onWeatherNoteConfigure = onWeatherNoteConfigure,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                    )
                }
            }

            if (favorites.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(8.dp))
                    SectionHeader("Favourites")
                }
                items(favorites, key = { "fav_${it.componentKey}" }) { app ->
                    HomeAppRow(
                        app = app,
                        appRepository = appRepository,
                        iconPackKey = settings.iconPackPackage,
                        showIcon = settings.showIconsInList,
                        iconSize = settings.iconSizeDp,
                        onLaunch = { onLaunchApp(app) },
                        onLongPress = { onLongPressApp(app) }
                    )
                }
            }

            if (folders.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(6.dp))
                    SectionHeader("Folders")
                }
                items(folders, key = { "fld_${it.id}" }) { folder ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenFolder(folder) }
                            .padding(horizontal = 24.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size((settings.iconSizeDp - 4).coerceAtLeast(30).dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Folder, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(16.dp))
                        Text(folder.name, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, modifier = Modifier.weight(1f))
                        Text("${folder.apps.size}", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                    }
                }
            }

            if (settings.showAppListOnHome) {
                grouped.forEach { (letter, appsInLetter) ->
                    item(key = "hl_$letter") {
                        Text(
                            text = letter.toString(),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.accent,
                            modifier = Modifier.padding(start = 24.dp, top = 14.dp, bottom = 4.dp)
                        )
                    }
                    items(appsInLetter, key = { "ha_${it.componentKey}" }) { app ->
                        HomeAppRow(
                            app = app,
                            appRepository = appRepository,
                            iconPackKey = settings.iconPackPackage,
                            showIcon = settings.showIconsInList,
                            iconSize = settings.iconSizeDp,
                            onLaunch = { onLaunchApp(app) },
                            onLongPress = { onLongPressApp(app) }
                        )
                    }
                }
            } else {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 24.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onOpenDrawer,
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = colors.cardSurfaceElevated,
                                contentColor = colors.textPrimary
                            )
                        ) {
                            Text("Open All Apps (${apps.size})")
                        }
                    }
                }
            }
        }

        if (settings.showAlphabetScrollbar && settings.showAppListOnHome && letters.size > 1) {
            AlphabetFastScroller(
                letters = letters,
                onLetterSelected = { letter ->
                    scope.launch {
                        letterIndexMap[letter]?.let { listState.scrollToItem(it) }
                    }
                },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .padding(top = topInset + 16.dp, bottom = bottomInset, end = endInset + 4.dp)
            )
        }
    }
}

@Composable
private fun TabletHomePage(
    apps: List<AppInfo>,
    favorites: List<AppInfo>,
    folders: List<AppFolderUi>,
    widgets: List<HomeWidgetEntity>,
    settings: LumaSettings,
    appRepository: AppRepository,
    widgetHost: LumaAppWidgetHost,
    widgetRepository: WidgetRepository,
    isEditingWidgets: Boolean,
    topInset: Dp,
    bottomInset: Dp,
    startInset: Dp,
    endInset: Dp,
    onToggleEditWidgets: () -> Unit,
    onLaunchApp: (AppInfo) -> Unit,
    onLongPressApp: (AppInfo) -> Unit,
    onOpenFolder: (AppFolderUi) -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenWidgetPicker: () -> Unit,
    onMoveWidget: (HomeWidgetEntity, Int) -> Unit,
    onMoveWidgetPage: (HomeWidgetEntity) -> Unit,
    onResizeWidget: (HomeWidgetEntity, Int) -> Unit,
    onConfigureWidget: (HomeWidgetEntity) -> Unit,
    onRemoveWidget: (HomeWidgetEntity) -> Unit,
    onWeatherNoteConfigure: () -> Unit
) {
    val colors = LocalLumaColors.current
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = startInset + 12.dp, end = endInset + 12.dp)
    ) {
        // Left pane: Clock, favourites, widgets
        LazyColumn(
            modifier = Modifier.weight(1.05f).fillMaxHeight(),
            contentPadding = PaddingValues(top = topInset, bottom = bottomInset)
        ) {
            item {
                HomeClockHeader(
                    settings = settings,
                    onOpenSettings = onOpenSettings,
                    onOpenWidgetPicker = onOpenWidgetPicker
                )
            }
            if (favorites.isNotEmpty()) {
                item { SectionHeader("Favourites") }
                items(favorites, key = { "tfav_${it.componentKey}" }) { app ->
                    HomeAppRow(
                        app = app,
                        appRepository = appRepository,
                        iconPackKey = settings.iconPackPackage,
                        showIcon = settings.showIconsInList,
                        iconSize = settings.iconSizeDp,
                        onLaunch = { onLaunchApp(app) },
                        onLongPress = { onLongPressApp(app) }
                    )
                }
            }
            if (widgets.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("WIDGETS", style = MaterialTheme.typography.labelSmall, color = colors.accent)
                        TextButton(onClick = onToggleEditWidgets) {
                            Text(if (isEditingWidgets) "Done" else "Edit", color = colors.accent)
                        }
                    }
                }
                items(widgets, key = { "tw_${it.id}" }) { entity ->
                    val idx = widgets.indexOf(entity)
                    LumaWidgetCard(
                        entity = entity,
                        widgetHost = widgetHost,
                        widgetRepository = widgetRepository,
                        settings = settings,
                        isEditing = isEditingWidgets,
                        canMoveUp = idx > 0,
                        canMoveDown = idx < widgets.lastIndex,
                        onMoveUp = { onMoveWidget(entity, -1) },
                        onMoveDown = { onMoveWidget(entity, +1) },
                        onMovePage = { onMoveWidgetPage(entity) },
                        onResizeHeight = { h -> onResizeWidget(entity, h) },
                        onConfigure = { onConfigureWidget(entity) },
                        onRemove = { onRemoveWidget(entity) },
                        onWeatherNoteConfigure = onWeatherNoteConfigure,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Right pane: Alphabetical app stream & folders
        val grouped = remember(apps) { apps.groupBy { it.firstLetter }.toSortedMap() }
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            contentPadding = PaddingValues(top = topInset + 12.dp, bottom = bottomInset)
        ) {
            if (folders.isNotEmpty()) {
                item { SectionHeader("Folders") }
                items(folders, key = { "tfld_${it.id}" }) { folder ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenFolder(folder) }
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Folder, contentDescription = null, tint = colors.accent)
                        Spacer(Modifier.width(14.dp))
                        Text(folder.name, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                }
            }
            grouped.forEach { (letter, appsInLetter) ->
                item(key = "thl_$letter") {
                    Text(
                        letter.toString(),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.accent,
                        modifier = Modifier.padding(start = 20.dp, top = 10.dp, bottom = 4.dp)
                    )
                }
                items(appsInLetter, key = { "tha_${it.componentKey}" }) { app ->
                    HomeAppRow(
                        app = app,
                        appRepository = appRepository,
                        iconPackKey = settings.iconPackPackage,
                        showIcon = settings.showIconsInList,
                        iconSize = settings.iconSizeDp,
                        onLaunch = { onLaunchApp(app) },
                        onLongPress = { onLongPressApp(app) }
                    )
                }
            }
        }
    }
}

@Composable
private fun WidgetBoardPage(
    widgets: List<HomeWidgetEntity>,
    settings: LumaSettings,
    widgetHost: LumaAppWidgetHost,
    widgetRepository: WidgetRepository,
    isEditingWidgets: Boolean,
    topInset: Dp,
    bottomInset: Dp,
    startInset: Dp,
    endInset: Dp,
    onToggleEditWidgets: () -> Unit,
    onOpenWidgetPicker: () -> Unit,
    onMoveWidget: (HomeWidgetEntity, Int) -> Unit,
    onMoveWidgetPage: (HomeWidgetEntity) -> Unit,
    onResizeWidget: (HomeWidgetEntity, Int) -> Unit,
    onConfigureWidget: (HomeWidgetEntity) -> Unit,
    onRemoveWidget: (HomeWidgetEntity) -> Unit,
    onWeatherNoteConfigure: () -> Unit
) {
    val colors = LocalLumaColors.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = startInset + 20.dp,
            end = endInset + 20.dp,
            top = topInset + 16.dp,
            bottom = bottomInset
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Widgets", style = MaterialTheme.typography.headlineLarge, color = colors.textPrimary)
                    Text("Native Android & LUMA utility cards", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onToggleEditWidgets) {
                        Text(if (isEditingWidgets) "Done" else "Edit", color = colors.accent)
                    }
                    FilledTonalButton(
                        onClick = onOpenWidgetPicker,
                        shape = CircleShape,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = colors.accent,
                            contentColor = androidx.compose.ui.graphics.Color(0xFF0E1117)
                        )
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add")
                    }
                }
            }
        }

        if (widgets.isEmpty()) {
            item {
                LumaCard(
                    containerColor = colors.cardSurfaceElevated,
                    onClick = onOpenWidgetPicker
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("No widgets on this page yet", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Tap Add to place native Android widgets (Clock, Calendar, Weather, Music, Battery, or any third-party widget).",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }
            }
        } else {
            items(widgets, key = { "wb_${it.id}" }) { entity ->
                val idx = widgets.indexOf(entity)
                LumaWidgetCard(
                    entity = entity,
                    widgetHost = widgetHost,
                    widgetRepository = widgetRepository,
                    settings = settings,
                    isEditing = isEditingWidgets,
                    canMoveUp = idx > 0,
                    canMoveDown = idx < widgets.lastIndex,
                    onMoveUp = { onMoveWidget(entity, -1) },
                    onMoveDown = { onMoveWidget(entity, +1) },
                    onMovePage = { onMoveWidgetPage(entity) },
                    onResizeHeight = { h -> onResizeWidget(entity, h) },
                    onConfigure = { onConfigureWidget(entity) },
                    onRemove = { onRemoveWidget(entity) },
                    onWeatherNoteConfigure = onWeatherNoteConfigure
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeAppRow(
    app: AppInfo,
    appRepository: AppRepository,
    iconPackKey: String?,
    showIcon: Boolean,
    iconSize: Int,
    onLaunch: () -> Unit,
    onLongPress: () -> Unit
) {
    val colors = LocalLumaColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onLaunch, onLongClick = onLongPress)
            .padding(horizontal = 24.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showIcon) {
            AppIconView(
                app = app,
                appRepository = appRepository,
                iconPackKey = iconPackKey,
                size = (iconSize - 4).coerceAtLeast(30).dp
            )
            Spacer(Modifier.width(16.dp))
        }
        Text(
            text = app.label,
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
