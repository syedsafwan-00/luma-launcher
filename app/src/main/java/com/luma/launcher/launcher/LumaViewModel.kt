package com.luma.launcher.launcher

import android.app.Application
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.luma.launcher.LumaApplication
import com.luma.launcher.apps.AppFolderUi
import com.luma.launcher.apps.AppInfo
import com.luma.launcher.apps.AppLauncher
import com.luma.launcher.settings.BackupRestoreManager
import com.luma.launcher.storage.AppFolderEntity
import com.luma.launcher.storage.AppUsageEntity
import com.luma.launcher.storage.FavoriteAppEntity
import com.luma.launcher.storage.FolderAppCrossRef
import com.luma.launcher.storage.HiddenAppEntity
import com.luma.launcher.storage.HomeWidgetEntity
import com.luma.launcher.storage.LumaSettings
import com.luma.launcher.storage.RecentSearchEntity
import com.luma.launcher.themes.DrawerLayoutMode
import com.luma.launcher.widgets.BuiltInWidgetOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LumaViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as LumaApplication
    private val db = app.database
    val preferencesManager = app.preferencesManager
    val appRepository = app.appRepository
    val iconPackManager = app.iconPackManager
    val widgetHost = app.widgetHost
    val widgetRepository = app.widgetRepository

    val settings: StateFlow<LumaSettings> = preferencesManager.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, LumaSettings())

    val installedApps: StateFlow<List<AppInfo>> = appRepository.installedApps

    val hiddenKeys: StateFlow<Set<String>> = db.hiddenAppDao().observeAll()
        .map { list -> list.map { it.componentKey }.toSet() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val visibleApps: StateFlow<List<AppInfo>> = combine(installedApps, hiddenKeys) { apps, hidden ->
        apps.filter { it.componentKey !in hidden }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val favorites: StateFlow<List<AppInfo>> = combine(
        db.favoriteAppDao().observeAll(),
        visibleApps
    ) { favEntities, apps ->
        val byKey = apps.associateBy { it.componentKey }
        favEntities.mapNotNull { byKey[it.componentKey] }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val favoriteKeys: StateFlow<Set<String>> = db.favoriteAppDao().observeAll()
        .map { list -> list.map { it.componentKey }.toSet() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val recentApps: StateFlow<List<AppInfo>> = combine(
        db.appUsageDao().observeRecent(),
        visibleApps
    ) { usage, apps ->
        val byKey = apps.associateBy { it.componentKey }
        usage.mapNotNull { byKey[it.componentKey] }.take(8)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val folders: StateFlow<List<AppFolderUi>> = combine(
        db.folderDao().observeFolders(),
        db.folderDao().observeFolderApps(),
        visibleApps
    ) { folderEntities, refs, apps ->
        val byKey = apps.associateBy { it.componentKey }
        val refsByFolder = refs.groupBy { it.folderId }
        folderEntities.map { f ->
            AppFolderUi(
                id = f.id,
                name = f.name,
                apps = refsByFolder[f.id].orEmpty().mapNotNull { byKey[it.componentKey] }
            )
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val recentSearches: StateFlow<List<String>> = db.recentSearchDao().observeRecent()
        .map { list -> list.map { it.query } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val widgets: StateFlow<List<HomeWidgetEntity>> = widgetRepository.widgetsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _backupStatus = MutableStateFlow<String?>(null)
    val backupStatus: StateFlow<String?> = _backupStatus

    init {
        viewModelScope.launch {
            widgetRepository.ensureDefaultBuiltInWidgets()
        }
        viewModelScope.launch {
            settings
                .map { it.iconPackPackage }
                .collect { pack ->
                    appRepository.refreshApps(pack)
                }
        }
    }

    fun refreshApps() {
        viewModelScope.launch {
            appRepository.refreshApps(settings.value.iconPackPackage)
        }
    }

    fun updateSettings(block: (LumaSettings) -> LumaSettings) {
        viewModelScope.launch {
            preferencesManager.update(block)
        }
    }

    fun toggleDrawerLayoutMode() {
        updateSettings { cur ->
            val next = if (cur.drawerLayoutMode == DrawerLayoutMode.LIST) {
                DrawerLayoutMode.GRID
            } else {
                DrawerLayoutMode.LIST
            }
            cur.copy(drawerLayoutMode = next)
        }
    }

    fun launchApp(context: Context, appInfo: AppInfo) {
        val launched = AppLauncher.launchApp(context, appInfo)
        if (launched) {
            viewModelScope.launch {
                val existing = db.appUsageDao().getByKey(appInfo.componentKey)
                db.appUsageDao().upsert(
                    AppUsageEntity(
                        componentKey = appInfo.componentKey,
                        packageName = appInfo.packageName,
                        launchCount = (existing?.launchCount ?: 0) + 1,
                        lastLaunchedMillis = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    fun toggleFavorite(appInfo: AppInfo) {
        viewModelScope.launch {
            if (appInfo.componentKey in favoriteKeys.value) {
                db.favoriteAppDao().delete(appInfo.componentKey)
            } else {
                val nextPos = (db.favoriteAppDao().getAll().maxOfOrNull { it.position } ?: -1) + 1
                db.favoriteAppDao().upsert(
                    FavoriteAppEntity(
                        componentKey = appInfo.componentKey,
                        packageName = appInfo.packageName,
                        position = nextPos
                    )
                )
            }
        }
    }

    fun hideApp(appInfo: AppInfo) {
        viewModelScope.launch {
            db.hiddenAppDao().upsert(HiddenAppEntity(appInfo.componentKey, appInfo.packageName))
            db.favoriteAppDao().delete(appInfo.componentKey)
        }
    }

    fun unhideApp(appInfo: AppInfo) {
        viewModelScope.launch {
            db.hiddenAppDao().delete(appInfo.componentKey)
        }
    }

    fun createFolder(name: String, apps: List<AppInfo>) {
        viewModelScope.launch {
            val id = db.folderDao().insertFolder(AppFolderEntity(name = name))
            apps.forEachIndexed { idx, info ->
                db.folderDao().addAppToFolder(FolderAppCrossRef(id, info.componentKey, idx))
            }
        }
    }

    fun addAppToFolder(folderId: Long, appInfo: AppInfo) {
        viewModelScope.launch {
            db.folderDao().addAppToFolder(
                FolderAppCrossRef(folderId = folderId, componentKey = appInfo.componentKey)
            )
        }
    }

    fun removeAppFromFolder(folderId: Long, appInfo: AppInfo) {
        viewModelScope.launch {
            db.folderDao().removeAppFromFolder(folderId, appInfo.componentKey)
        }
    }

    fun renameFolder(folderId: Long, name: String) {
        viewModelScope.launch {
            db.folderDao().renameFolder(folderId, name)
        }
    }

    fun deleteFolder(folderId: Long) {
        viewModelScope.launch {
            db.folderDao().clearFolderApps(folderId)
            db.folderDao().deleteFolder(folderId)
        }
    }

    fun saveRecentSearch(query: String) {
        if (query.isBlank()) return
        viewModelScope.launch {
            db.recentSearchDao().upsert(RecentSearchEntity(query.trim(), System.currentTimeMillis()))
        }
    }

    fun removeRecentSearch(query: String) {
        viewModelScope.launch { db.recentSearchDao().delete(query) }
    }

    fun clearRecentSearches() {
        viewModelScope.launch { db.recentSearchDao().clearAll() }
    }

    fun addBuiltInWidget(option: BuiltInWidgetOption, pageIndex: Int) {
        viewModelScope.launch {
            widgetRepository.addBuiltInWidget(option, pageIndex)
        }
    }

    fun addNativeWidget(appWidgetId: Int, info: AppWidgetProviderInfo, pageIndex: Int) {
        viewModelScope.launch {
            widgetRepository.addNativeWidget(appWidgetId, info, pageIndex)
        }
    }

    fun moveWidget(entity: HomeWidgetEntity, delta: Int) {
        viewModelScope.launch {
            val samePage = widgets.value.filter { it.pageIndex == entity.pageIndex }.toMutableList()
            val idx = samePage.indexOfFirst { it.id == entity.id }
            val target = idx + delta
            if (idx !in samePage.indices || target !in samePage.indices) return@launch
            val temp = samePage[idx]
            samePage[idx] = samePage[target]
            samePage[target] = temp
            samePage.forEachIndexed { order, item ->
                widgetRepository.updateWidget(item.copy(sortOrder = order))
            }
        }
    }

    fun moveWidgetPage(entity: HomeWidgetEntity) {
        viewModelScope.launch {
            val newPage = if (entity.pageIndex == 0) 1 else 0
            val nextOrder = (widgets.value.filter { it.pageIndex == newPage }.maxOfOrNull { it.sortOrder } ?: -1) + 1
            widgetRepository.updateWidget(entity.copy(pageIndex = newPage, sortOrder = nextOrder))
        }
    }

    fun resizeWidget(entity: HomeWidgetEntity, newHeightDp: Int) {
        viewModelScope.launch {
            widgetRepository.updateWidget(entity.copy(heightDp = newHeightDp.coerceIn(88, 420)))
        }
    }

    fun removeWidget(entity: HomeWidgetEntity) {
        viewModelScope.launch {
            widgetRepository.removeWidget(entity, widgetHost)
        }
    }

    fun exportBackup(context: Context, uri: Uri) {
        viewModelScope.launch {
            val result = BackupRestoreManager.exportToUri(context, uri, db, preferencesManager)
            _backupStatus.value = if (result.isSuccess) {
                "Backup saved locally."
            } else {
                "Backup failed: ${result.exceptionOrNull()?.message ?: "unknown error"}"
            }
        }
    }

    fun importBackup(context: Context, uri: Uri) {
        viewModelScope.launch {
            val result = BackupRestoreManager.importFromUri(context, uri, db, preferencesManager)
            _backupStatus.value = if (result.isSuccess) {
                "Backup restored successfully."
            } else {
                "Restore failed: ${result.exceptionOrNull()?.message ?: "unknown error"}"
            }
        }
    }
}
