package com.luma.launcher.search

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.luma.launcher.apps.AppFolderUi
import com.luma.launcher.apps.AppInfo
import com.luma.launcher.apps.AppRepository
import com.luma.launcher.apps.AppShortcutItem
import com.luma.launcher.apps.ShortcutHelper
import com.luma.launcher.themes.LocalLumaColors
import com.luma.launcher.ui.components.AppIconView
import com.luma.launcher.ui.components.LumaCard
import com.luma.launcher.ui.components.SectionHeader

@Composable
fun SearchScreen(
    apps: List<AppInfo>,
    favorites: List<AppInfo>,
    hiddenKeys: Set<String>,
    folders: List<AppFolderUi>,
    recentSearches: List<String>,
    iconPackKey: String?,
    appRepository: AppRepository,
    onClose: () -> Unit,
    onSaveRecentSearch: (String) -> Unit,
    onRemoveRecentSearch: (String) -> Unit,
    onClearRecentSearches: () -> Unit,
    onLaunchApp: (AppInfo) -> Unit,
    onOpenFolder: (AppFolderUi) -> Unit,
    onOpenSettingsSection: (String) -> Unit
) {
    val colors = LocalLumaColors.current
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var allShortcuts by remember { mutableStateOf<List<AppShortcutItem>>(emptyList()) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
        allShortcuts = ShortcutHelper.getAllShortcuts(context, apps)
    }

    val results = remember(query, apps, hiddenKeys, allShortcuts, folders) {
        UniversalSearchEngine.search(query, apps, hiddenKeys, allShortcuts, folders)
    }

    val bottomInset = WindowInsets.navigationBars.union(WindowInsets.ime).asPaddingValues().calculateBottomPadding()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.scrimBackground.copy(alpha = 0.96f))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onClose) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = colors.textPrimary)
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search apps, shortcuts, settings…", color = colors.textSecondary) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.accent) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = colors.textSecondary)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = {
                        val trimmed = query.trim()
                        if (trimmed.isNotEmpty()) {
                            onSaveRecentSearch(trimmed)
                            results.apps.firstOrNull()?.let { onLaunchApp(it) }
                        }
                    }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colors.cardSurface,
                        unfocusedContainerColor = colors.cardSurface,
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.subtleBorder,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                        .focusRequester(focusRequester)
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
                contentPadding = PaddingValues(bottom = bottomInset + 24.dp)
            ) {
                if (query.isBlank()) {
                    if (favorites.isNotEmpty()) {
                        item { SectionHeader("Favourites") }
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 16.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                favorites.forEach { app ->
                                    Column(
                                        modifier = Modifier
                                            .width(68.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable { onLaunchApp(app) }
                                            .padding(vertical = 8.dp, horizontal = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        AppIconView(app, appRepository, iconPackKey, size = 44.dp)
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            app.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (recentSearches.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(end = 20.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                SectionHeader("Recent Searches (Local)")
                                Text(
                                    text = "Clear",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.accent,
                                    modifier = Modifier.clickable(onClick = onClearRecentSearches)
                                )
                            }
                        }
                        items(recentSearches, key = { it }) { itemQuery ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { query = itemQuery }
                                    .padding(horizontal = 20.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.History, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(14.dp))
                                Text(itemQuery, style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary, modifier = Modifier.weight(1f))
                                IconButton(onClick = { onRemoveRecentSearch(itemQuery) }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Remove", tint = colors.textSecondary, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }

                    item {
                        LumaCard(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                            containerColor = colors.cardSurfaceElevated
                        ) {
                            Text(
                                text = "Private & On-Device Search",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                                modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 16.dp)
                            )
                            Text(
                                text = "Search runs 100% locally across installed apps, shortcuts, folders, and settings. Nothing leaves your phone.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 16.dp)
                            )
                        }
                    }
                } else if (results.isEmpty) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No local results for \"$query\"",
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.textSecondary
                            )
                        }
                    }
                } else {
                    if (results.apps.isNotEmpty()) {
                        item { SectionHeader("Applications") }
                        items(results.apps, key = { it.componentKey }) { app ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSaveRecentSearch(query.trim())
                                        onLaunchApp(app)
                                    }
                                    .padding(horizontal = 20.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AppIconView(app, appRepository, iconPackKey, size = 42.dp)
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(app.label, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                    Text(app.packageName, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }

                    if (results.shortcuts.isNotEmpty()) {
                        item { SectionHeader("App Shortcuts") }
                        items(results.shortcuts, key = { "${it.packageName}:${it.id}" }) { sc ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSaveRecentSearch(query.trim())
                                        ShortcutHelper.launchShortcut(context, sc)
                                    }
                                    .padding(horizontal = 20.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val bm = sc.iconBitmap
                                if (bm != null) {
                                    Image(
                                        bitmap = bm.asImageBitmap(),
                                        contentDescription = sc.label,
                                        modifier = Modifier.size(34.dp).clip(CircleShape)
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier.size(34.dp).clip(CircleShape).background(colors.accent.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
                                    }
                                }
                                Spacer(Modifier.width(14.dp))
                                Column {
                                    Text(sc.label, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                    Text(sc.appLabel, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                }
                            }
                        }
                    }

                    if (results.folders.isNotEmpty()) {
                        item { SectionHeader("Folders") }
                        items(results.folders, key = { it.id }) { folder ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenFolder(folder) }
                                    .padding(horizontal = 20.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Folder, contentDescription = null, tint = colors.accent)
                                Spacer(Modifier.width(14.dp))
                                Text("${folder.name} (${folder.apps.size})", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            }
                        }
                    }

                    if (results.settingsLinks.isNotEmpty()) {
                        item { SectionHeader("LUMA Settings") }
                        items(results.settingsLinks, key = { it.id }) { link ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenSettingsSection(link.id) }
                                    .padding(horizontal = 20.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Tune, contentDescription = null, tint = colors.accent)
                                Spacer(Modifier.width(14.dp))
                                Column {
                                    Text(link.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                    Text(link.subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
