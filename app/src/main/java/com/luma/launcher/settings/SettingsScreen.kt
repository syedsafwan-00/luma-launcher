package com.luma.launcher.settings

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.luma.launcher.animations.AnimationIntensity
import com.luma.launcher.apps.AppInfo
import com.luma.launcher.apps.AppLauncher
import com.luma.launcher.apps.IconPackInfo
import com.luma.launcher.apps.IconPackManager
import com.luma.launcher.gestures.GestureAction
import com.luma.launcher.launcher.DefaultLauncherHelper
import com.luma.launcher.launcher.LumaAccessibilityService
import com.luma.launcher.storage.LumaSettings
import com.luma.launcher.themes.DrawerLayoutMode
import com.luma.launcher.themes.FontChoice
import com.luma.launcher.themes.HomeMode
import com.luma.launcher.themes.LocalLumaColors
import com.luma.launcher.themes.ThemeMode
import com.luma.launcher.ui.components.LumaCard
import com.luma.launcher.ui.components.LumaSegmentedSelector
import com.luma.launcher.ui.components.LumaSettingsRow
import com.luma.launcher.ui.components.LumaSwitchRow
import com.luma.launcher.ui.components.LumaTopBar
import com.luma.launcher.ui.components.PillBadge
import com.luma.launcher.ui.components.SectionHeader
import com.luma.launcher.ui.components.rememberResumeTick

enum class SettingsRoute(val id: String, val title: String) {
    DASHBOARD("dashboard", "Customisation Centre"),
    HOME("home", "Home Screen"),
    DRAWER("drawer", "App Drawer"),
    APPEARANCE("appearance", "Theme & Appearance"),
    ICON_PACK("icon_pack", "Icon Packs"),
    GESTURES("gestures", "Gestures"),
    ANIMATIONS("animations", "Animations"),
    WIDGETS("widgets", "Widgets"),
    HIDDEN_APPS("hidden", "Hidden Applications"),
    BACKUP("backup", "Backup & Restore"),
    PRIVACY("privacy", "Privacy & About");

    companion object {
        fun fromId(id: String?): SettingsRoute = entries.firstOrNull { it.id == id } ?: DASHBOARD
    }
}

@Composable
fun SettingsScreen(
    initialRoute: SettingsRoute = SettingsRoute.DASHBOARD,
    settings: LumaSettings,
    allApps: List<AppInfo>,
    hiddenKeys: Set<String>,
    widgetCount: Int,
    iconPackManager: IconPackManager,
    backupStatus: String?,
    onClose: () -> Unit,
    onUpdateSettings: ((LumaSettings) -> LumaSettings) -> Unit,
    onUnhideApp: (AppInfo) -> Unit,
    onOpenWidgetPicker: () -> Unit,
    onRequestSetDefaultLauncher: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onReplayOnboarding: () -> Unit
) {
    val colors = LocalLumaColors.current
    val context = LocalContext.current
    val resumeTick = rememberResumeTick()
    var route by remember(initialRoute) { mutableStateOf(initialRoute) }

    // Respect Android's native Back gesture inside nested Settings sub-screens
    BackHandler(enabled = route != SettingsRoute.DASHBOARD) {
        route = when (route) {
            SettingsRoute.ICON_PACK -> SettingsRoute.APPEARANCE
            SettingsRoute.HIDDEN_APPS -> SettingsRoute.DRAWER
            else -> SettingsRoute.DASHBOARD
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.scrimBackground.copy(alpha = 0.97f))
    ) {
        AnimatedContent(
            targetState = route,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "settingsNav"
        ) { current ->
            when (current) {
                SettingsRoute.DASHBOARD -> SettingsDashboard(
                    settings = settings,
                    hiddenCount = hiddenKeys.size,
                    widgetCount = widgetCount,
                    isDefault = remember(resumeTick) { DefaultLauncherHelper.isDefaultLauncher(context) },
                    onBack = onClose,
                    onNavigate = { route = it },
                    onRequestDefault = onRequestSetDefaultLauncher
                )
                SettingsRoute.HOME -> HomeSettingsSubScreen(
                    settings = settings,
                    onBack = { route = SettingsRoute.DASHBOARD },
                    onUpdateSettings = onUpdateSettings
                )
                SettingsRoute.DRAWER -> DrawerSettingsSubScreen(
                    settings = settings,
                    hiddenCount = hiddenKeys.size,
                    onBack = { route = SettingsRoute.DASHBOARD },
                    onUpdateSettings = onUpdateSettings,
                    onOpenHidden = { route = SettingsRoute.HIDDEN_APPS }
                )
                SettingsRoute.APPEARANCE -> AppearanceSettingsSubScreen(
                    settings = settings,
                    onBack = { route = SettingsRoute.DASHBOARD },
                    onUpdateSettings = onUpdateSettings,
                    onOpenIconPacks = { route = SettingsRoute.ICON_PACK },
                    onOpenWallpaper = { AppLauncher.openWallpaperPicker(context) }
                )
                SettingsRoute.ICON_PACK -> IconPackSubScreen(
                    settings = settings,
                    iconPackManager = iconPackManager,
                    onBack = { route = SettingsRoute.APPEARANCE },
                    onSelectPack = { pkg -> onUpdateSettings { it.copy(iconPackPackage = pkg) } }
                )
                SettingsRoute.GESTURES -> GesturesSettingsSubScreen(
                    settings = settings,
                    onBack = { route = SettingsRoute.DASHBOARD },
                    onUpdateSettings = onUpdateSettings
                )
                SettingsRoute.ANIMATIONS -> AnimationsSettingsSubScreen(
                    settings = settings,
                    onBack = { route = SettingsRoute.DASHBOARD },
                    onUpdateSettings = onUpdateSettings
                )
                SettingsRoute.WIDGETS -> WidgetsSettingsSubScreen(
                    widgetCount = widgetCount,
                    settings = settings,
                    onBack = { route = SettingsRoute.DASHBOARD },
                    onOpenWidgetPicker = onOpenWidgetPicker,
                    onUpdateSettings = onUpdateSettings
                )
                SettingsRoute.HIDDEN_APPS -> HiddenAppsSubScreen(
                    allApps = allApps,
                    hiddenKeys = hiddenKeys,
                    onBack = { route = SettingsRoute.DRAWER },
                    onUnhide = onUnhideApp
                )
                SettingsRoute.BACKUP -> BackupSubScreen(
                    statusMessage = backupStatus,
                    onBack = { route = SettingsRoute.DASHBOARD },
                    onExport = onExportBackup,
                    onImport = onImportBackup
                )
                SettingsRoute.PRIVACY -> PrivacyAboutSubScreen(
                    onBack = { route = SettingsRoute.DASHBOARD },
                    onReplayOnboarding = onReplayOnboarding
                )
            }
        }
    }
}

@Composable
private fun SettingsDashboard(
    settings: LumaSettings,
    hiddenCount: Int,
    widgetCount: Int,
    isDefault: Boolean,
    onBack: () -> Unit,
    onNavigate: (SettingsRoute) -> Unit,
    onRequestDefault: () -> Unit
) {
    val colors = LocalLumaColors.current
    Column(modifier = Modifier.fillMaxSize()) {
        LumaTopBar(title = "LUMA Settings", subtitle = "Less Clutter. More Control.", onBack = onBack)
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!isDefault) {
                item {
                    LumaCard(containerColor = colors.accent.copy(alpha = 0.14f)) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text("Set as Default Launcher", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Make LUMA your default HOME screen to enable the Home button and native app shortcuts.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = onRequestDefault,
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = Color(0xFF0E1117))
                            ) {
                                Text("Set Default")
                            }
                        }
                    }
                }
            }

            item {
                LumaCard {
                    LumaSettingsRow(Icons.Rounded.Home, "Home Screen", "${settings.homeMode.label} mode • Clock, greeting & layout", { onNavigate(SettingsRoute.HOME) })
                    HorizontalDivider(color = colors.subtleBorder, modifier = Modifier.padding(horizontal = 18.dp))
                    LumaSettingsRow(Icons.Rounded.Apps, "App Drawer", "${settings.drawerLayoutMode.label} • ${settings.gridColumns} cols • $hiddenCount hidden", { onNavigate(SettingsRoute.DRAWER) })
                    HorizontalDivider(color = colors.subtleBorder, modifier = Modifier.padding(horizontal = 18.dp))
                    LumaSettingsRow(Icons.Rounded.Widgets, "Widgets", "$widgetCount active widgets configured", { onNavigate(SettingsRoute.WIDGETS) })
                }
            }

            item {
                LumaCard {
                    LumaSettingsRow(Icons.Rounded.Palette, "Theme & Appearance", "${settings.themeMode.label} • ${settings.fontChoice.label}", { onNavigate(SettingsRoute.APPEARANCE) })
                    HorizontalDivider(color = colors.subtleBorder, modifier = Modifier.padding(horizontal = 18.dp))
                    LumaSettingsRow(Icons.Rounded.Gesture, "Gestures", "Swipe up/down, double-tap lock & pages", { onNavigate(SettingsRoute.GESTURES) })
                    HorizontalDivider(color = colors.subtleBorder, modifier = Modifier.padding(horizontal = 18.dp))
                    LumaSettingsRow(Icons.Rounded.Animation, "Animations", settings.animationIntensity.label, { onNavigate(SettingsRoute.ANIMATIONS) })
                }
            }

            item {
                LumaCard {
                    LumaSettingsRow(Icons.Rounded.Backup, "Backup & Restore", "Local JSON export & import", { onNavigate(SettingsRoute.BACKUP) })
                    HorizontalDivider(color = colors.subtleBorder, modifier = Modifier.padding(horizontal = 18.dp))
                    LumaSettingsRow(Icons.Rounded.PrivacyTip, "Privacy & About", "100% ad-free, offline & private", { onNavigate(SettingsRoute.PRIVACY) })
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun HomeSettingsSubScreen(
    settings: LumaSettings,
    onBack: () -> Unit,
    onUpdateSettings: ((LumaSettings) -> LumaSettings) -> Unit
) {
    val colors = LocalLumaColors.current
    Column(modifier = Modifier.fillMaxSize()) {
        LumaTopBar(title = "Home Screen", onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 16.dp,
                bottom = WindowInsets.navigationBars.union(WindowInsets.ime).asPaddingValues().calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                LumaCard {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text("Home Screen Mode", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Spacer(Modifier.height(4.dp))
                        Text(settings.homeMode.subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        Spacer(Modifier.height(12.dp))
                        LumaSegmentedSelector(
                            options = HomeMode.entries,
                            selected = settings.homeMode,
                            labelProvider = { it.label },
                            onSelect = { mode -> onUpdateSettings { it.copy(homeMode = mode) } }
                        )
                    }
                }
            }

            item {
                LumaCard {
                    Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
                        OutlinedTextField(
                            value = settings.userName,
                            onValueChange = { v -> onUpdateSettings { it.copy(userName = v) } },
                            label = { Text("Personal Greeting Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    LumaSwitchRow("Show Greeting", "Time-aware greeting above clock", settings.showGreeting) { v ->
                        onUpdateSettings { it.copy(showGreeting = v) }
                    }
                    LumaSwitchRow("Show Date & Day", null, settings.showDate) { v ->
                        onUpdateSettings { it.copy(showDate = v) }
                    }
                    LumaSwitchRow("24-Hour Clock", null, settings.use24HourClock) { v ->
                        onUpdateSettings { it.copy(use24HourClock = v) }
                    }
                    LumaSwitchRow("Show Minimal Search Bar", null, settings.showHomeSearchBar) { v ->
                        onUpdateSettings { it.copy(showHomeSearchBar = v) }
                    }
                    LumaSwitchRow("Vertical App List on Home", "Show alphabetical stream directly on home screen", settings.showAppListOnHome) { v ->
                        onUpdateSettings { it.copy(showAppListOnHome = v) }
                    }
                    LumaSwitchRow("Alphabet Fast Scrollbar", null, settings.showAlphabetScrollbar) { v ->
                        onUpdateSettings { it.copy(showAlphabetScrollbar = v) }
                    }
                    LumaSwitchRow("Show Icons in List", "Disable for ultra-minimal text-only look", settings.showIconsInList) { v ->
                        onUpdateSettings { it.copy(showIconsInList = v) }
                    }
                }
            }

            item {
                LumaCard {
                    LumaSwitchRow(
                        "Optional Weather Note",
                        "Offline local label (no internet permission required)",
                        settings.showWeatherInfo
                    ) { v -> onUpdateSettings { it.copy(showWeatherInfo = v) } }
                    if (settings.showWeatherInfo) {
                        Column(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = settings.weatherCityLabel,
                                onValueChange = { v -> onUpdateSettings { it.copy(weatherCityLabel = v) } },
                                label = { Text("City / Location Label") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = settings.weatherNoteText,
                                onValueChange = { v -> onUpdateSettings { it.copy(weatherNoteText = v) } },
                                label = { Text("Conditions Note (or pin a weather widget)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerSettingsSubScreen(
    settings: LumaSettings,
    hiddenCount: Int,
    onBack: () -> Unit,
    onUpdateSettings: ((LumaSettings) -> LumaSettings) -> Unit,
    onOpenHidden: () -> Unit
) {
    val colors = LocalLumaColors.current
    Column(modifier = Modifier.fillMaxSize()) {
        LumaTopBar(title = "App Drawer", onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 16.dp,
                bottom = WindowInsets.navigationBars.union(WindowInsets.ime).asPaddingValues().calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                LumaCard {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text("Drawer Layout", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Spacer(Modifier.height(10.dp))
                        LumaSegmentedSelector(
                            options = DrawerLayoutMode.entries,
                            selected = settings.drawerLayoutMode,
                            labelProvider = { it.label },
                            onSelect = { m -> onUpdateSettings { it.copy(drawerLayoutMode = m) } }
                        )
                    }
                }
            }

            item {
                LumaCard {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text("Grid Columns: ${settings.gridColumns}", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Slider(
                            value = settings.gridColumns.toFloat(),
                            onValueChange = { v -> onUpdateSettings { it.copy(gridColumns = v.toInt()) } },
                            valueRange = 3f..6f,
                            steps = 2,
                            colors = SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text("Icon Size: ${settings.iconSizeDp}dp", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Slider(
                            value = settings.iconSizeDp.toFloat(),
                            onValueChange = { v -> onUpdateSettings { it.copy(iconSizeDp = v.toInt()) } },
                            valueRange = 34f..60f,
                            colors = SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent)
                        )
                    }
                    LumaSwitchRow("Recently Used Apps", "Tracked strictly on-device inside LUMA", settings.showRecentApps) { v ->
                        onUpdateSettings { it.copy(showRecentApps = v) }
                    }
                }
            }

            item {
                LumaCard {
                    LumaSettingsRow(Icons.Rounded.Visibility, "Hidden Applications", "$hiddenCount hidden", onOpenHidden)
                }
            }
        }
    }
}

@Composable
private fun AppearanceSettingsSubScreen(
    settings: LumaSettings,
    onBack: () -> Unit,
    onUpdateSettings: ((LumaSettings) -> LumaSettings) -> Unit,
    onOpenIconPacks: () -> Unit,
    onOpenWallpaper: () -> Unit
) {
    val colors = LocalLumaColors.current
    Column(modifier = Modifier.fillMaxSize()) {
        LumaTopBar(title = "Theme & Appearance", onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 16.dp,
                bottom = WindowInsets.navigationBars.union(WindowInsets.ime).asPaddingValues().calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                LumaCard {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text("Theme Mode", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Spacer(Modifier.height(10.dp))
                        LumaSegmentedSelector(
                            options = ThemeMode.entries,
                            selected = settings.themeMode,
                            labelProvider = { it.label },
                            onSelect = { m -> onUpdateSettings { it.copy(themeMode = m) } }
                        )
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        LumaSwitchRow("Material You Dynamic Colours", "Follow system wallpaper palette (Android 12+)", settings.useDynamicColors) { v ->
                            onUpdateSettings { it.copy(useDynamicColors = v) }
                        }
                    }
                    LumaSwitchRow("Wallpaper-Based Accent", "Extract primary accent colour from active wallpaper", settings.useWallpaperAccent) { v ->
                        onUpdateSettings { it.copy(useWallpaperAccent = v) }
                    }
                    Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)) {
                        Text("Wallpaper Dimming: ${(settings.wallpaperDimAlpha * 100).toInt()}%", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Slider(
                            value = settings.wallpaperDimAlpha,
                            onValueChange = { v -> onUpdateSettings { it.copy(wallpaperDimAlpha = v) } },
                            valueRange = 0.2f..0.95f,
                            colors = SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent)
                        )
                    }
                }
            }

            item {
                LumaCard {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text("Typography", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Spacer(Modifier.height(8.dp))
                        FontChoice.entries.forEach { font ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onUpdateSettings { it.copy(fontChoice = font) } }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = settings.fontChoice == font,
                                    onClick = { onUpdateSettings { it.copy(fontChoice = font) } },
                                    colors = RadioButtonDefaults.colors(selectedColor = colors.accent)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(font.label, style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
                            }
                        }
                    }
                }
            }

            item {
                LumaCard {
                    LumaSettingsRow(
                        Icons.Rounded.Apps,
                        "Icon Pack",
                        settings.iconPackPackage ?: "System Default Icons",
                        onOpenIconPacks
                    )
                    HorizontalDivider(color = colors.subtleBorder, modifier = Modifier.padding(horizontal = 18.dp))
                    LumaSettingsRow(Icons.Rounded.Wallpaper, "Change Wallpaper", "Open Android wallpaper chooser", onOpenWallpaper)
                }
            }
        }
    }
}

@Composable
private fun IconPackSubScreen(
    settings: LumaSettings,
    iconPackManager: IconPackManager,
    onBack: () -> Unit,
    onSelectPack: (String?) -> Unit
) {
    val colors = LocalLumaColors.current
    var packs by remember { mutableStateOf<List<IconPackInfo>>(emptyList()) }
    LaunchedEffect(Unit) { packs = iconPackManager.discoverIconPacks() }

    Column(modifier = Modifier.fillMaxSize()) {
        LumaTopBar(title = "Icon Packs", onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 16.dp,
                bottom = WindowInsets.navigationBars.union(WindowInsets.ime).asPaddingValues().calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                LumaCard(onClick = { onSelectPack(null) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("System Default Icons", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Text("Original application icons", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                        if (settings.iconPackPackage == null) Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.accent)
                    }
                }
            }
            if (packs.isEmpty()) {
                item {
                    Text(
                        "No compatible third-party icon packs (ADW/Nova/Apex format) are installed on this device.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp)
                    )
                }
            } else {
                items(packs, key = { it.packageName }) { pack ->
                    LumaCard(onClick = { onSelectPack(pack.packageName) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pack.label, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                Text(pack.packageName, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            }
                            if (settings.iconPackPackage == pack.packageName) Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.accent)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GesturesSettingsSubScreen(
    settings: LumaSettings,
    onBack: () -> Unit,
    onUpdateSettings: ((LumaSettings) -> LumaSettings) -> Unit
) {
    val colors = LocalLumaColors.current
    val context = LocalContext.current
    val resumeTick = rememberResumeTick()
    val lockServiceOn = remember(resumeTick) { LumaAccessibilityService.isEnabled() }

    Column(modifier = Modifier.fillMaxSize()) {
        LumaTopBar(title = "Gestures", onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 16.dp,
                bottom = WindowInsets.navigationBars.union(WindowInsets.ime).asPaddingValues().calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                LumaCard {
                    GesturePickerBlock(
                        title = "Swipe Up",
                        selected = settings.gestureConfig.swipeUp,
                        onSelect = { act -> onUpdateSettings { it.copy(gestureConfig = it.gestureConfig.copy(swipeUp = act)) } }
                    )
                    HorizontalDivider(color = colors.subtleBorder, modifier = Modifier.padding(horizontal = 18.dp))
                    GesturePickerBlock(
                        title = "Swipe Down",
                        selected = settings.gestureConfig.swipeDown,
                        onSelect = { act -> onUpdateSettings { it.copy(gestureConfig = it.gestureConfig.copy(swipeDown = act)) } }
                    )
                    HorizontalDivider(color = colors.subtleBorder, modifier = Modifier.padding(horizontal = 18.dp))
                    GesturePickerBlock(
                        title = "Double Tap Empty Area",
                        selected = settings.gestureConfig.doubleTap,
                        onSelect = { act -> onUpdateSettings { it.copy(gestureConfig = it.gestureConfig.copy(doubleTap = act)) } }
                    )
                    HorizontalDivider(color = colors.subtleBorder, modifier = Modifier.padding(horizontal = 18.dp))
                    LumaSwitchRow(
                        "Horizontal Home Pages",
                        "Swipe sideways to reach your dedicated widget board",
                        settings.gestureConfig.horizontalPagesEnabled
                    ) { v ->
                        onUpdateSettings { it.copy(gestureConfig = it.gestureConfig.copy(horizontalPagesEnabled = v)) }
                    }
                }
            }

            item {
                LumaCard(containerColor = colors.cardSurfaceElevated) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = colors.accent)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Double-Tap Lock Permission", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Text(
                                if (lockServiceOn) "Enabled — screen lock gesture is ready."
                                else "Requires enabling 'LUMA Double-Tap Lock' in Android Accessibility Settings (API 28+).",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        if (!lockServiceOn) {
                            TextButton(onClick = { DefaultLauncherHelper.openAccessibilitySettings(context) }) {
                                Text("Enable", color = colors.accent)
                            }
                        } else {
                            PillBadge("Active", colors.success)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GesturePickerBlock(
    title: String,
    selected: GestureAction,
    onSelect: (GestureAction) -> Unit
) {
    val colors = LocalLumaColors.current
    Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
        Spacer(Modifier.height(6.dp))
        GestureAction.entries.forEach { action ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelect(action) }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = action == selected,
                    onClick = { onSelect(action) },
                    colors = RadioButtonDefaults.colors(selectedColor = colors.accent)
                )
                Spacer(Modifier.width(6.dp))
                Column {
                    Text(action.label, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    if (action.requiresAccessibility) {
                        Text("Needs Accessibility Service (Android 9+)", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimationsSettingsSubScreen(
    settings: LumaSettings,
    onBack: () -> Unit,
    onUpdateSettings: ((LumaSettings) -> LumaSettings) -> Unit
) {
    val colors = LocalLumaColors.current
    Column(modifier = Modifier.fillMaxSize()) {
        LumaTopBar(title = "Animations", onBack = onBack)
        Column(
            modifier = Modifier
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LumaCard {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("Animation Intensity", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(Modifier.height(10.dp))
                    AnimationIntensity.entries.forEach { mode ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onUpdateSettings { it.copy(animationIntensity = mode) } }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = settings.animationIntensity == mode,
                                onClick = { onUpdateSettings { it.copy(animationIntensity = mode) } },
                                colors = RadioButtonDefaults.colors(selectedColor = colors.accent)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(mode.label, style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
                                Text(mode.description, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetsSettingsSubScreen(
    widgetCount: Int,
    settings: LumaSettings,
    onBack: () -> Unit,
    onOpenWidgetPicker: () -> Unit,
    onUpdateSettings: ((LumaSettings) -> LumaSettings) -> Unit
) {
    val colors = LocalLumaColors.current
    Column(modifier = Modifier.fillMaxSize()) {
        LumaTopBar(title = "Widgets", onBack = onBack)
        Column(
            modifier = Modifier
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LumaCard {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("$widgetCount Active Widgets", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "LUMA uses native Android AppWidgetHost APIs so real system and third-party widgets render and update accurately. Tap Edit on the Home or Widget page to resize, reorder, configure, or remove them.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = onOpenWidgetPicker,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = Color(0xFF0E1117))
                    ) {
                        Text("Add Widget")
                    }
                }
                LumaSwitchRow(
                    "Show Widgets on Home Page",
                    "Switches between Widget-Rich and Minimalist mode",
                    settings.homeMode == HomeMode.WIDGET_RICH
                ) { rich ->
                    onUpdateSettings { it.copy(homeMode = if (rich) HomeMode.WIDGET_RICH else HomeMode.MINIMALIST) }
                }
            }
        }
    }
}

@Composable
private fun HiddenAppsSubScreen(
    allApps: List<AppInfo>,
    hiddenKeys: Set<String>,
    onBack: () -> Unit,
    onUnhide: (AppInfo) -> Unit
) {
    val colors = LocalLumaColors.current
    val hiddenApps = remember(allApps, hiddenKeys) { allApps.filter { it.componentKey in hiddenKeys } }

    Column(modifier = Modifier.fillMaxSize()) {
        LumaTopBar(title = "Hidden Applications", onBack = onBack)
        if (hiddenApps.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    "No hidden apps. Long-press any app to hide it.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textSecondary
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 16.dp,
                    bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(hiddenApps, key = { it.componentKey }) { app ->
                    LumaCard {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(app.label, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                Text(app.packageName, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            }
                            TextButton(onClick = { onUnhide(app) }) {
                                Text("Unhide", color = colors.accent)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BackupSubScreen(
    statusMessage: String?,
    onBack: () -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit
) {
    val colors = LocalLumaColors.current
    Column(modifier = Modifier.fillMaxSize()) {
        LumaTopBar(title = "Backup & Restore", onBack = onBack)
        Column(
            modifier = Modifier
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LumaCard {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Local JSON Backup", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                    Text(
                        "Exports favourites, hidden apps, folders, theme, gestures, and layout preferences to a file you choose on your device. No cloud upload or storage permission required.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    Button(
                        onClick = onExport,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = Color(0xFF0E1117))
                    ) {
                        Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Export Backup JSON")
                    }
                    OutlinedButton(
                        onClick = onImport,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp), tint = colors.accent)
                        Spacer(Modifier.width(8.dp))
                        Text("Restore from Backup", color = colors.textPrimary)
                    }
                    if (!statusMessage.isNullOrBlank()) {
                        Text(statusMessage, style = MaterialTheme.typography.bodySmall, color = colors.accent)
                    }
                }
            }
        }
    }
}

@Composable
private fun PrivacyAboutSubScreen(
    onBack: () -> Unit,
    onReplayOnboarding: () -> Unit
) {
    val colors = LocalLumaColors.current
    Column(modifier = Modifier.fillMaxSize()) {
        LumaTopBar(title = "Privacy & About", onBack = onBack)
        Column(
            modifier = Modifier
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LumaCard {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("LUMA Launcher", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
                    Text("Less Clutter. More Control. • v${com.luma.launcher.BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodySmall, color = colors.accent)
                    Spacer(Modifier.height(6.dp))
                    Text("• No INTERNET permission requested", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    Text("• No ads, analytics SDKs, or tracking", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    Text("• No account or forced registration", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    Text("• All search history & preferences stay local", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                }
            }
            LumaCard {
                LumaSettingsRow(Icons.Rounded.RestartAlt, "Replay Onboarding", "Walk through initial setup steps again", onReplayOnboarding)
            }
        }
    }
}
