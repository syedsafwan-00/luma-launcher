package com.luma.launcher.launcher

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import android.view.WindowManager
import com.luma.launcher.animations.LocalAnimationIntensity
import com.luma.launcher.animations.LumaMotion
import com.luma.launcher.appdrawer.AddToFolderDialog
import com.luma.launcher.appdrawer.AppContextMenuSheet
import com.luma.launcher.appdrawer.AppDrawerScreen
import com.luma.launcher.appdrawer.CreateFolderDialog
import com.luma.launcher.appdrawer.FolderViewSheet
import com.luma.launcher.apps.AppFolderUi
import com.luma.launcher.apps.AppInfo
import com.luma.launcher.apps.AppLauncher
import com.luma.launcher.apps.AppPackageReceiver
import com.luma.launcher.gestures.GestureHandler
import com.luma.launcher.home.HomeScreen
import com.luma.launcher.onboarding.OnboardingScreen
import com.luma.launcher.search.SearchScreen
import com.luma.launcher.settings.SettingsRoute
import com.luma.launcher.settings.SettingsScreen
import com.luma.launcher.themes.LocalLumaColors
import com.luma.launcher.themes.LumaTheme
import com.luma.launcher.widgets.WidgetPickerSheet

private enum class LumaOverlay {
    NONE,
    DRAWER,
    SEARCH,
    SETTINGS
}

class MainActivity : ComponentActivity() {

    private val viewModel: LumaViewModel by viewModels()
    private lateinit var packageReceiver: AppPackageReceiver
    private var returnHomeTrigger by mutableIntStateOf(0)

    // Pending widget state for ActivityResult bind/configure flows
    private var pendingWidgetId: Int = -1
    private var pendingWidgetInfo: AppWidgetProviderInfo? = null
    private var pendingWidgetPage: Int = 0

    private val configureWidgetLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val id = pendingWidgetId
        val info = pendingWidgetInfo
        val page = pendingWidgetPage
        pendingWidgetId = -1
        pendingWidgetInfo = null
        if (result.resultCode == Activity.RESULT_OK && id != -1 && info != null) {
            viewModel.addNativeWidget(id, info, page)
        } else if (id != -1 && info != null) {
            // Cancelled configuration: clean up allocated ID
            runCatching { viewModel.widgetHost.deleteAppWidgetId(id) }
        }
    }

    private val bindWidgetLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val id = pendingWidgetId
        val info = pendingWidgetInfo
        val page = pendingWidgetPage
        if (result.resultCode == Activity.RESULT_OK && id != -1 && info != null) {
            finishOrConfigureWidget(id, info, page)
        } else {
            if (id != -1) runCatching { viewModel.widgetHost.deleteAppWidgetId(id) }
            pendingWidgetId = -1
            pendingWidgetInfo = null
        }
    }

    private val defaultLauncherRequest = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { /* Role/Home status re-evaluated dynamically */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                Color.Transparent.toArgb(),
                Color.Transparent.toArgb()
            ),
            navigationBarStyle = SystemBarStyle.auto(
                Color.Transparent.toArgb(),
                Color.Transparent.toArgb()
            )
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isStatusBarContrastEnforced = false
            window.isNavigationBarContrastEnforced = false
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.attributes.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }

        packageReceiver = AppPackageReceiver { viewModel.refreshApps() }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(packageReceiver, AppPackageReceiver.intentFilter(), Context.RECEIVER_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            registerReceiver(packageReceiver, AppPackageReceiver.intentFilter())
        }

        setContent {
            val settings by viewModel.settings.collectAsState()
            LumaTheme(
                themeMode = settings.themeMode,
                useDynamicColors = settings.useDynamicColors,
                useWallpaperAccent = settings.useWallpaperAccent,
                fontChoice = settings.fontChoice,
                animationIntensity = settings.animationIntensity,
                wallpaperDimAlpha = settings.wallpaperDimAlpha
            ) {
                LumaLauncherRoot(
                    viewModel = viewModel,
                    returnHomeSignal = returnHomeTrigger,
                    onRequestAddNativeWidget = { info, page -> startNativeWidgetFlow(info, page) },
                    onRequestConfigureExistingWidget = { appWidgetId ->
                        runCatching {
                            val info = viewModel.widgetRepository.getProviderInfo(appWidgetId) ?: return@runCatching
                            if (info.configure != null) {
                                viewModel.widgetHost.startAppWidgetConfigureActivityForResult(
                                    this@MainActivity,
                                    appWidgetId,
                                    0,
                                    REQUEST_RECONFIGURE_WIDGET,
                                    null
                                )
                            }
                        }
                    },
                    onRequestSetDefaultLauncher = {
                        runCatching {
                            val intent = DefaultLauncherHelper.createDefaultLauncherRequestIntent(this@MainActivity)
                            defaultLauncherRequest.launch(intent)
                        }.onFailure {
                            DefaultLauncherHelper.openHomeSettings(this@MainActivity)
                        }
                    }
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        runCatching { viewModel.widgetHost.startListening() }
    }

    override fun onStop() {
        super.onStop()
        runCatching { viewModel.widgetHost.stopListening() }
    }

    override fun onDestroy() {
        super.onDestroy()
        runCatching { unregisterReceiver(packageReceiver) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            // Pressing Home button smoothly resets overlays back to the home screen
            returnHomeTrigger += 1
        }
    }

    private fun startNativeWidgetFlow(info: AppWidgetProviderInfo, pageIndex: Int) {
        val appWidgetId = runCatching { viewModel.widgetHost.allocateAppWidgetId() }.getOrDefault(-1)
        if (appWidgetId == -1) return
        pendingWidgetId = appWidgetId
        pendingWidgetInfo = info
        pendingWidgetPage = pageIndex

        if (viewModel.widgetRepository.canBindWidget(appWidgetId, info)) {
            finishOrConfigureWidget(appWidgetId, info, pageIndex)
        } else {
            val bindIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
            }
            bindWidgetLauncher.launch(bindIntent)
        }
    }

    private fun finishOrConfigureWidget(appWidgetId: Int, info: AppWidgetProviderInfo, pageIndex: Int) {
        val configureComponent = info.configure
        if (configureComponent != null) {
            val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                component = configureComponent
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            runCatching {
                configureWidgetLauncher.launch(intent)
            }.onFailure {
                // If configure activity fails to start, add directly
                viewModel.addNativeWidget(appWidgetId, info, pageIndex)
                pendingWidgetId = -1
                pendingWidgetInfo = null
            }
        } else {
            viewModel.addNativeWidget(appWidgetId, info, pageIndex)
            pendingWidgetId = -1
            pendingWidgetInfo = null
        }
    }

    companion object {
        private const val REQUEST_RECONFIGURE_WIDGET = 2048
    }
}

@Composable
private fun LumaLauncherRoot(
    viewModel: LumaViewModel,
    returnHomeSignal: Int,
    onRequestAddNativeWidget: (AppWidgetProviderInfo, Int) -> Unit,
    onRequestConfigureExistingWidget: (Int) -> Unit,
    onRequestSetDefaultLauncher: () -> Unit
) {
    val context = LocalContext.current
    val intensity = LocalAnimationIntensity.current

    val settings by viewModel.settings.collectAsState()
    val allApps by viewModel.installedApps.collectAsState()
    val visibleApps by viewModel.visibleApps.collectAsState()
    val favorites by viewModel.favorites.collectAsState()
    val favoriteKeys by viewModel.favoriteKeys.collectAsState()
    val hiddenKeys by viewModel.hiddenKeys.collectAsState()
    val recentApps by viewModel.recentApps.collectAsState()
    val folders by viewModel.folders.collectAsState()
    val recentSearches by viewModel.recentSearches.collectAsState()
    val widgets by viewModel.widgets.collectAsState()
    val backupStatus by viewModel.backupStatus.collectAsState()

    var overlay by remember(returnHomeSignal) { mutableStateOf(LumaOverlay.NONE) }
    var settingsRoute by remember { mutableStateOf(SettingsRoute.DASHBOARD) }
    var isEditingWidgets by remember { mutableStateOf(false) }

    var showWidgetPickerForPage by remember { mutableStateOf<Int?>(null) }
    var contextMenuApp by remember { mutableStateOf<AppInfo?>(null) }
    var addToFolderApp by remember { mutableStateOf<AppInfo?>(null) }
    var openFolder by remember { mutableStateOf<AppFolderUi?>(null) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var showWeatherNoteDialog by remember { mutableStateOf(false) }

    LaunchedEffect(returnHomeSignal) {
        isEditingWidgets = false
        showWidgetPickerForPage = null
        contextMenuApp = null
        addToFolderApp = null
        openFolder = null
        showCreateFolderDialog = false
        showWeatherNoteDialog = false
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) viewModel.exportBackup(context, uri)
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importBackup(context, uri)
    }

    // Never exit the HOME launcher when pressing back on home; dismiss overlays first
    BackHandler(enabled = true) {
        when {
            overlay != LumaOverlay.NONE -> overlay = LumaOverlay.NONE
            isEditingWidgets -> isEditingWidgets = false
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        HomeScreen(
            apps = visibleApps,
            favorites = favorites,
            folders = folders,
            widgets = widgets,
            settings = settings,
            appRepository = viewModel.appRepository,
            widgetHost = viewModel.widgetHost,
            widgetRepository = viewModel.widgetRepository,
            isEditingWidgets = isEditingWidgets,
            onToggleEditWidgets = { isEditingWidgets = !isEditingWidgets },
            onLaunchApp = { viewModel.launchApp(context, it) },
            onLongPressApp = { contextMenuApp = it },
            onOpenFolder = { openFolder = it },
            onOpenDrawer = { overlay = LumaOverlay.DRAWER },
            onOpenSearch = { overlay = LumaOverlay.SEARCH },
            onOpenSettings = {
                settingsRoute = SettingsRoute.DASHBOARD
                overlay = LumaOverlay.SETTINGS
            },
            onOpenWidgetPicker = { page -> showWidgetPickerForPage = page },
            onSwipeUpGesture = {
                GestureHandler.executeAction(
                    context = context,
                    action = settings.gestureConfig.swipeUp,
                    onOpenDrawer = { overlay = LumaOverlay.DRAWER },
                    onOpenSearch = { overlay = LumaOverlay.SEARCH },
                    onOpenSettings = {
                        settingsRoute = SettingsRoute.DASHBOARD
                        overlay = LumaOverlay.SETTINGS
                    },
                    onOpenWidgetPicker = { showWidgetPickerForPage = 0 }
                )
            },
            onSwipeDownGesture = {
                GestureHandler.executeAction(
                    context = context,
                    action = settings.gestureConfig.swipeDown,
                    onOpenDrawer = { overlay = LumaOverlay.DRAWER },
                    onOpenSearch = { overlay = LumaOverlay.SEARCH },
                    onOpenSettings = {
                        settingsRoute = SettingsRoute.DASHBOARD
                        overlay = LumaOverlay.SETTINGS
                    },
                    onOpenWidgetPicker = { showWidgetPickerForPage = 0 }
                )
            },
            onDoubleTapGesture = {
                GestureHandler.executeAction(
                    context = context,
                    action = settings.gestureConfig.doubleTap,
                    onOpenDrawer = { overlay = LumaOverlay.DRAWER },
                    onOpenSearch = { overlay = LumaOverlay.SEARCH },
                    onOpenSettings = {
                        settingsRoute = SettingsRoute.DASHBOARD
                        overlay = LumaOverlay.SETTINGS
                    },
                    onOpenWidgetPicker = { showWidgetPickerForPage = 0 }
                )
            },
            onMoveWidget = { entity, delta -> viewModel.moveWidget(entity, delta) },
            onMoveWidgetPage = { entity -> viewModel.moveWidgetPage(entity) },
            onResizeWidget = { entity, height -> viewModel.resizeWidget(entity, height) },
            onConfigureWidget = { entity -> onRequestConfigureExistingWidget(entity.appWidgetId) },
            onRemoveWidget = { entity -> viewModel.removeWidget(entity) },
            onWeatherNoteConfigure = { showWeatherNoteDialog = true }
        )

        // Animated App Drawer overlay
        AnimatedVisibility(
            visible = overlay == LumaOverlay.DRAWER,
            enter = fadeIn(LumaMotion.fadeSpec(intensity)) +
                slideInVertically(LumaMotion.offsetSpring(intensity)) { it / 5 },
            exit = fadeOut(LumaMotion.fadeSpec(intensity, 180)) +
                slideOutVertically(LumaMotion.offsetSpring(intensity)) { it / 5 }
        ) {
            AppDrawerScreen(
                apps = visibleApps,
                favorites = favorites,
                recentApps = recentApps,
                folders = folders,
                settings = settings,
                appRepository = viewModel.appRepository,
                onClose = { overlay = LumaOverlay.NONE },
                onLaunchApp = {
                    overlay = LumaOverlay.NONE
                    viewModel.launchApp(context, it)
                },
                onLongPressApp = { contextMenuApp = it },
                onOpenFolder = { openFolder = it },
                onCreateFolder = { showCreateFolderDialog = true },
                onToggleLayoutMode = { viewModel.toggleDrawerLayoutMode() }
            )
        }

        // Animated Universal Search overlay
        AnimatedVisibility(
            visible = overlay == LumaOverlay.SEARCH,
            enter = fadeIn(LumaMotion.fadeSpec(intensity)) +
                scaleIn(LumaMotion.floatSpring(intensity), initialScale = 0.96f),
            exit = fadeOut(LumaMotion.fadeSpec(intensity, 160)) +
                scaleOut(LumaMotion.floatSpring(intensity), targetScale = 0.96f)
        ) {
            SearchScreen(
                apps = allApps,
                favorites = favorites,
                hiddenKeys = hiddenKeys,
                folders = folders,
                recentSearches = recentSearches,
                iconPackKey = settings.iconPackPackage,
                appRepository = viewModel.appRepository,
                onClose = { overlay = LumaOverlay.NONE },
                onSaveRecentSearch = { viewModel.saveRecentSearch(it) },
                onRemoveRecentSearch = { viewModel.removeRecentSearch(it) },
                onClearRecentSearches = { viewModel.clearRecentSearches() },
                onLaunchApp = {
                    overlay = LumaOverlay.NONE
                    viewModel.launchApp(context, it)
                },
                onOpenFolder = { openFolder = it },
                onOpenSettingsSection = { id ->
                    settingsRoute = SettingsRoute.fromId(id)
                    overlay = LumaOverlay.SETTINGS
                }
            )
        }

        // Animated Settings Customisation Centre overlay
        AnimatedVisibility(
            visible = overlay == LumaOverlay.SETTINGS,
            enter = fadeIn(LumaMotion.fadeSpec(intensity)) +
                slideInVertically(LumaMotion.offsetSpring(intensity)) { it / 12 },
            exit = fadeOut(LumaMotion.fadeSpec(intensity, 180)) +
                slideOutVertically(LumaMotion.offsetSpring(intensity)) { it / 12 }
        ) {
            SettingsScreen(
                initialRoute = settingsRoute,
                settings = settings,
                allApps = allApps,
                hiddenKeys = hiddenKeys,
                widgetCount = widgets.size,
                iconPackManager = viewModel.iconPackManager,
                backupStatus = backupStatus,
                onClose = { overlay = LumaOverlay.NONE },
                onUpdateSettings = { viewModel.updateSettings(it) },
                onUnhideApp = { viewModel.unhideApp(it) },
                onOpenWidgetPicker = { showWidgetPickerForPage = 0 },
                onRequestSetDefaultLauncher = onRequestSetDefaultLauncher,
                onExportBackup = { exportBackupLauncher.launch("luma_launcher_backup.json") },
                onImportBackup = { importBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                onReplayOnboarding = {
                    overlay = LumaOverlay.NONE
                    viewModel.updateSettings { it.copy(onboardingCompleted = false) }
                }
            )
        }

        // First-launch Onboarding experience
        AnimatedVisibility(
            visible = !settings.onboardingCompleted,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            OnboardingScreen(
                settings = settings,
                onUpdateSettings = { viewModel.updateSettings(it) },
                onRequestSetDefaultLauncher = onRequestSetDefaultLauncher,
                onFinish = { viewModel.updateSettings { it.copy(onboardingCompleted = true) } }
            )
        }
    }

    // Modal sheets & dialogs
    showWidgetPickerForPage?.let { page ->
        WidgetPickerSheet(
            widgetRepository = viewModel.widgetRepository,
            targetPage = page,
            onDismiss = { showWidgetPickerForPage = null },
            onAddBuiltIn = { option ->
                viewModel.addBuiltInWidget(option, page)
                showWidgetPickerForPage = null
            },
            onAddAndroidWidget = { widget ->
                showWidgetPickerForPage = null
                onRequestAddNativeWidget(widget.info, page)
            }
        )
    }

    contextMenuApp?.let { appInfo ->
        AppContextMenuSheet(
            app = appInfo,
            appRepository = viewModel.appRepository,
            iconPackKey = settings.iconPackPackage,
            isFavorite = appInfo.componentKey in favoriteKeys,
            onDismiss = { contextMenuApp = null },
            onLaunch = { viewModel.launchApp(context, appInfo) },
            onToggleFavorite = { viewModel.toggleFavorite(appInfo) },
            onAddToFolder = { addToFolderApp = appInfo },
            onHide = { viewModel.hideApp(appInfo) },
            onAppInfo = { AppLauncher.openAppInfo(context, appInfo.packageName) },
            onUninstall = { AppLauncher.requestUninstall(context, appInfo.packageName) }
        )
    }

    addToFolderApp?.let { appInfo ->
        AddToFolderDialog(
            app = appInfo,
            folders = folders,
            onDismiss = { addToFolderApp = null },
            onSelectFolder = { folderId -> viewModel.addAppToFolder(folderId, appInfo) },
            onCreateFolderAndAdd = { name -> viewModel.createFolder(name, listOf(appInfo)) }
        )
    }

    openFolder?.let { folder ->
        // Keep folder contents reactive
        val latest = folders.firstOrNull { it.id == folder.id } ?: folder
        FolderViewSheet(
            folder = latest,
            appRepository = viewModel.appRepository,
            iconPackKey = settings.iconPackPackage,
            onDismiss = { openFolder = null },
            onLaunchApp = { viewModel.launchApp(context, it) },
            onRemoveApp = { viewModel.removeAppFromFolder(latest.id, it) },
            onRenameFolder = { newName -> viewModel.renameFolder(latest.id, newName) },
            onDeleteFolder = { viewModel.deleteFolder(latest.id) }
        )
    }

    if (showCreateFolderDialog) {
        CreateFolderDialog(
            apps = visibleApps,
            onDismiss = { showCreateFolderDialog = false },
            onCreate = { name, selectedApps -> viewModel.createFolder(name, selectedApps) }
        )
    }

    if (showWeatherNoteDialog) {
        val colors = LocalLumaColors.current
        var city by remember { mutableStateOf(settings.weatherCityLabel) }
        var note by remember { mutableStateOf(settings.weatherNoteText) }
        AlertDialog(
            onDismissRequest = { showWeatherNoteDialog = false },
            containerColor = colors.cardSurfaceElevated,
            title = { Text("Local Weather Note", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it },
                        label = { Text("City / Location") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Note (e.g. 24°C • Clear)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.updateSettings {
                            it.copy(weatherCityLabel = city.trim(), weatherNoteText = note.trim())
                        }
                        showWeatherNoteDialog = false
                    }
                ) { Text("Save", color = colors.accent) }
            },
            dismissButton = {
                TextButton(onClick = { showWeatherNoteDialog = false }) { Text("Cancel", color = colors.textSecondary) }
            }
        )
    }
}
