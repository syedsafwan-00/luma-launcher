package com.luma.launcher.appdrawer

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.luma.launcher.apps.AppFolderUi
import com.luma.launcher.apps.AppInfo
import com.luma.launcher.apps.AppRepository
import com.luma.launcher.storage.LumaSettings
import com.luma.launcher.themes.DrawerLayoutMode
import com.luma.launcher.themes.LocalLumaColors
import com.luma.launcher.ui.components.LumaCard
import com.luma.launcher.ui.components.AppIconView
import com.luma.launcher.ui.components.SectionHeader
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppDrawerScreen(
    apps: List<AppInfo>,
    favorites: List<AppInfo>,
    recentApps: List<AppInfo>,
    folders: List<AppFolderUi>,
    settings: LumaSettings,
    appRepository: AppRepository,
    onClose: () -> Unit,
    onLaunchApp: (AppInfo) -> Unit,
    onLongPressApp: (AppInfo) -> Unit,
    onOpenFolder: (AppFolderUi) -> Unit,
    onCreateFolder: () -> Unit,
    onToggleLayoutMode: () -> Unit
) {
    val colors = LocalLumaColors.current
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }

    val filtered = remember(apps, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) apps
        else apps.filter { it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q) }
    }

    val grouped = remember(filtered) {
        filtered.groupBy { it.firstLetter }.toSortedMap()
    }
    val letters = remember(grouped) { grouped.keys.toList() }

    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()

    val showSections = query.isBlank()

    // Calculate scroll index per letter for the vertical list
    val listLetterIndex = remember(grouped, showSections, favorites, recentApps, folders, settings.showRecentApps) {
        var idx = 0
        if (showSections && favorites.isNotEmpty()) idx += 2
        if (showSections && settings.showRecentApps && recentApps.isNotEmpty()) idx += 2
        if (showSections && folders.isNotEmpty()) idx += 2
        val map = mutableMapOf<Char, Int>()
        grouped.forEach { (ch, itemsInLetter) ->
            map[ch] = idx
            idx += 1 + itemsInLetter.size
        }
        map
    }

    val gridLetterIndex = remember(grouped, showSections, favorites, recentApps, folders, settings.showRecentApps) {
        var idx = 0
        if (showSections && favorites.isNotEmpty()) idx += 2
        if (showSections && settings.showRecentApps && recentApps.isNotEmpty()) idx += 2
        if (showSections && folders.isNotEmpty()) idx += 2
        val map = mutableMapOf<Char, Int>()
        grouped.forEach { (ch, itemsInLetter) ->
            map[ch] = idx
            idx += 1 + itemsInLetter.size
        }
        map
    }

    val bottomInset = WindowInsets.navigationBars.union(WindowInsets.ime).asPaddingValues().calculateBottomPadding()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.scrimBackground.copy(alpha = 0.94f))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onClose) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Close Drawer", tint = colors.textPrimary)
                }
                Text(
                    text = "Apps",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onCreateFolder) {
                    Icon(Icons.Rounded.CreateNewFolder, contentDescription = "Create Folder", tint = colors.textSecondary)
                }
                IconButton(onClick = onToggleLayoutMode) {
                    Icon(
                        imageVector = if (settings.drawerLayoutMode == DrawerLayoutMode.LIST)
                            Icons.Rounded.GridView else Icons.Rounded.ViewAgenda,
                        contentDescription = "Toggle Grid or List",
                        tint = colors.accent
                    )
                }
            }

            // Local app search field
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Filter ${apps.size} apps…", color = colors.textSecondary) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.textSecondary) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = colors.textSecondary)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(20.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colors.cardSurface,
                    unfocusedContainerColor = colors.cardSurface,
                    focusedBorderColor = colors.accent,
                    unfocusedBorderColor = colors.subtleBorder,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            ) {
                if (settings.drawerLayoutMode == DrawerLayoutMode.LIST) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(end = if (settings.showAlphabetScrollbar) 28.dp else 0.dp),
                        contentPadding = PaddingValues(bottom = bottomInset + 24.dp)
                    ) {
                        if (showSections && favorites.isNotEmpty()) {
                            item { SectionHeader("Favourites") }
                            item {
                                QuickAppsRow(
                                    apps = favorites,
                                    appRepository = appRepository,
                                    iconPackKey = settings.iconPackPackage,
                                    iconSize = settings.iconSizeDp,
                                    onLaunch = onLaunchApp,
                                    onLongPress = onLongPressApp
                                )
                            }
                        }

                        if (showSections && settings.showRecentApps && recentApps.isNotEmpty()) {
                            item { SectionHeader("Recently Used") }
                            item {
                                QuickAppsRow(
                                    apps = recentApps,
                                    appRepository = appRepository,
                                    iconPackKey = settings.iconPackPackage,
                                    iconSize = settings.iconSizeDp,
                                    onLaunch = onLaunchApp,
                                    onLongPress = onLongPressApp
                                )
                            }
                        }

                        if (showSections && folders.isNotEmpty()) {
                            item { SectionHeader("Folders") }
                            item {
                                FoldersRow(folders = folders, onOpenFolder = onOpenFolder)
                            }
                        }

                        grouped.forEach { (letter, appsInLetter) ->
                            item(key = "hdr_$letter") {
                                Text(
                                    text = letter.toString(),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.accent,
                                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 8.dp)
                                )
                            }
                            items(appsInLetter, key = { it.componentKey }) { app ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .combinedClickable(
                                            onClick = { onLaunchApp(app) },
                                            onLongClick = { onLongPressApp(app) }
                                        )
                                        .padding(horizontal = 20.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (settings.showIconsInList) {
                                        AppIconView(
                                            app = app,
                                            appRepository = appRepository,
                                            iconPackKey = settings.iconPackPackage,
                                            size = settings.iconSizeDp.dp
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
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(settings.gridColumns),
                        state = gridState,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(end = if (settings.showAlphabetScrollbar) 28.dp else 4.dp),
                        contentPadding = PaddingValues(start = 12.dp, end = 8.dp, bottom = bottomInset + 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (showSections && favorites.isNotEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }) { SectionHeader("Favourites") }
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                QuickAppsRow(
                                    apps = favorites,
                                    appRepository = appRepository,
                                    iconPackKey = settings.iconPackPackage,
                                    iconSize = settings.iconSizeDp,
                                    onLaunch = onLaunchApp,
                                    onLongPress = onLongPressApp
                                )
                            }
                        }

                        if (showSections && settings.showRecentApps && recentApps.isNotEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }) { SectionHeader("Recently Used") }
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                QuickAppsRow(
                                    apps = recentApps,
                                    appRepository = appRepository,
                                    iconPackKey = settings.iconPackPackage,
                                    iconSize = settings.iconSizeDp,
                                    onLaunch = onLaunchApp,
                                    onLongPress = onLongPressApp
                                )
                            }
                        }

                        if (showSections && folders.isNotEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }) { SectionHeader("Folders") }
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                FoldersRow(folders = folders, onOpenFolder = onOpenFolder)
                            }
                        }

                        grouped.forEach { (letter, appsInLetter) ->
                            item(key = "ghdr_$letter", span = { GridItemSpan(maxLineSpan) }) {
                                Text(
                                    text = letter.toString(),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.accent,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            gridItems(appsInLetter, key = { it.componentKey }) { app ->
                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(18.dp))
                                        .combinedClickable(
                                            onClick = { onLaunchApp(app) },
                                            onLongClick = { onLongPressApp(app) }
                                        )
                                        .padding(vertical = 8.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    AppIconView(
                                        app = app,
                                        appRepository = appRepository,
                                        iconPackKey = settings.iconPackPackage,
                                        size = (settings.iconSizeDp + 4).dp
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }

                if (settings.showAlphabetScrollbar && letters.size > 1) {
                    AlphabetFastScroller(
                        letters = letters,
                        onLetterSelected = { letter ->
                            scope.launch {
                                if (settings.drawerLayoutMode == DrawerLayoutMode.LIST) {
                                    listLetterIndex[letter]?.let { listState.scrollToItem(it) }
                                } else {
                                    gridLetterIndex[letter]?.let { gridState.scrollToItem(it) }
                                }
                            }
                        },
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(top = 8.dp, bottom = bottomInset + 12.dp, end = 4.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun QuickAppsRow(
    apps: List<AppInfo>,
    appRepository: AppRepository,
    iconPackKey: String?,
    iconSize: Int,
    onLaunch: (AppInfo) -> Unit,
    onLongPress: (AppInfo) -> Unit
) {
    val colors = LocalLumaColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        apps.forEach { app ->
            Column(
                modifier = Modifier
                    .width(68.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .combinedClickable(
                        onClick = { onLaunch(app) },
                        onLongClick = { onLongPress(app) }
                    )
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AppIconView(app, appRepository, iconPackKey, size = iconSize.dp)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = app.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun FoldersRow(
    folders: List<AppFolderUi>,
    onOpenFolder: (AppFolderUi) -> Unit
) {
    val colors = LocalLumaColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        folders.forEach { folder ->
            LumaCard(
                cornerRadius = 18.dp,
                containerColor = colors.cardSurfaceElevated,
                onClick = { onOpenFolder(folder) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(colors.accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Folder, contentDescription = null, tint = colors.accent, modifier = Modifier.size(17.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(folder.name, style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                        Text("${folder.apps.size} apps", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                    }
                }
            }
        }
    }
}
