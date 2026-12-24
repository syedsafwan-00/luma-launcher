package com.luma.launcher.settings

import android.content.Context
import android.net.Uri
import com.luma.launcher.animations.AnimationIntensity
import com.luma.launcher.gestures.GestureAction
import com.luma.launcher.gestures.GestureConfig
import com.luma.launcher.storage.AppFolderEntity
import com.luma.launcher.storage.FavoriteAppEntity
import com.luma.launcher.storage.FolderAppCrossRef
import com.luma.launcher.storage.HiddenAppEntity
import com.luma.launcher.storage.LumaDatabase
import com.luma.launcher.storage.LumaSettings
import com.luma.launcher.storage.PreferencesManager
import com.luma.launcher.themes.DrawerLayoutMode
import com.luma.launcher.themes.FontChoice
import com.luma.launcher.themes.HomeMode
import com.luma.launcher.themes.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Local JSON backup and restore using Android Storage Access Framework (SAF).
 * Zero storage permissions or cloud services required.
 */
object BackupRestoreManager {

    suspend fun exportToUri(
        context: Context,
        uri: Uri,
        database: LumaDatabase,
        preferencesManager: PreferencesManager
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val s = preferencesManager.settingsFlow.first()
            val root = JSONObject().apply {
                put("format", "luma-launcher-backup")
                put("version", 1)
                put("exportedAtMillis", System.currentTimeMillis())

                put("settings", JSONObject().apply {
                    put("userName", s.userName)
                    put("showGreeting", s.showGreeting)
                    put("showDate", s.showDate)
                    put("showWeatherInfo", s.showWeatherInfo)
                    put("weatherCityLabel", s.weatherCityLabel)
                    put("weatherNoteText", s.weatherNoteText)
                    put("showHomeSearchBar", s.showHomeSearchBar)
                    put("showAlphabetScrollbar", s.showAlphabetScrollbar)
                    put("showAppListOnHome", s.showAppListOnHome)
                    put("showIconsInList", s.showIconsInList)
                    put("use24HourClock", s.use24HourClock)
                    put("homeMode", s.homeMode.name)
                    put("drawerLayoutMode", s.drawerLayoutMode.name)
                    put("showRecentApps", s.showRecentApps)
                    put("gridColumns", s.gridColumns)
                    put("iconSizeDp", s.iconSizeDp)
                    put("themeMode", s.themeMode.name)
                    put("useDynamicColors", s.useDynamicColors)
                    put("useWallpaperAccent", s.useWallpaperAccent)
                    put("wallpaperDimAlpha", s.wallpaperDimAlpha.toDouble())
                    put("fontChoice", s.fontChoice.name)
                    put("animationIntensity", s.animationIntensity.name)
                    put("iconPackPackage", s.iconPackPackage ?: "")
                    put("gestureSwipeUp", s.gestureConfig.swipeUp.name)
                    put("gestureSwipeDown", s.gestureConfig.swipeDown.name)
                    put("gestureDoubleTap", s.gestureConfig.doubleTap.name)
                    put("gestureHorizontalPages", s.gestureConfig.horizontalPagesEnabled)
                })

                val favs = JSONArray()
                database.favoriteAppDao().getAll().forEach {
                    favs.put(JSONObject().apply {
                        put("componentKey", it.componentKey)
                        put("packageName", it.packageName)
                        put("position", it.position)
                    })
                }
                put("favorites", favs)

                val hidden = JSONArray()
                database.hiddenAppDao().getAll().forEach {
                    hidden.put(JSONObject().apply {
                        put("componentKey", it.componentKey)
                        put("packageName", it.packageName)
                    })
                }
                put("hidden", hidden)

                val foldersArr = JSONArray()
                val folderApps = database.folderDao().getFolderApps().groupBy { it.folderId }
                database.folderDao().getFolders().forEach { folder ->
                    val appsArr = JSONArray()
                    folderApps[folder.id].orEmpty().forEach { appsArr.put(it.componentKey) }
                    foldersArr.put(JSONObject().apply {
                        put("name", folder.name)
                        put("position", folder.position)
                        put("apps", appsArr)
                    })
                }
                put("folders", foldersArr)
            }

            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(root.toString(2).toByteArray(Charsets.UTF_8))
            } ?: error("Could not open backup destination.")
        }
    }

    suspend fun importFromUri(
        context: Context,
        uri: Uri,
        database: LumaDatabase,
        preferencesManager: PreferencesManager
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader(Charsets.UTF_8).readText()
            } ?: error("Could not read backup file.")

            val root = JSONObject(raw)
            if (root.optString("format") != "luma-launcher-backup") {
                error("This file is not a valid LUMA Launcher backup.")
            }

            root.optJSONObject("settings")?.let { o ->
                preferencesManager.update { cur ->
                    cur.copy(
                        onboardingCompleted = true,
                        userName = o.optString("userName", cur.userName),
                        showGreeting = o.optBoolean("showGreeting", cur.showGreeting),
                        showDate = o.optBoolean("showDate", cur.showDate),
                        showWeatherInfo = o.optBoolean("showWeatherInfo", cur.showWeatherInfo),
                        weatherCityLabel = o.optString("weatherCityLabel", cur.weatherCityLabel),
                        weatherNoteText = o.optString("weatherNoteText", cur.weatherNoteText),
                        showHomeSearchBar = o.optBoolean("showHomeSearchBar", cur.showHomeSearchBar),
                        showAlphabetScrollbar = o.optBoolean("showAlphabetScrollbar", cur.showAlphabetScrollbar),
                        showAppListOnHome = o.optBoolean("showAppListOnHome", cur.showAppListOnHome),
                        showIconsInList = o.optBoolean("showIconsInList", cur.showIconsInList),
                        use24HourClock = o.optBoolean("use24HourClock", cur.use24HourClock),
                        homeMode = parseEnum(o.optString("homeMode"), cur.homeMode),
                        drawerLayoutMode = parseEnum(o.optString("drawerLayoutMode"), cur.drawerLayoutMode),
                        showRecentApps = o.optBoolean("showRecentApps", cur.showRecentApps),
                        gridColumns = o.optInt("gridColumns", cur.gridColumns).coerceIn(3, 6),
                        iconSizeDp = o.optInt("iconSizeDp", cur.iconSizeDp).coerceIn(32, 64),
                        themeMode = parseEnum(o.optString("themeMode"), cur.themeMode),
                        useDynamicColors = o.optBoolean("useDynamicColors", cur.useDynamicColors),
                        useWallpaperAccent = o.optBoolean("useWallpaperAccent", cur.useWallpaperAccent),
                        wallpaperDimAlpha = o.optDouble("wallpaperDimAlpha", cur.wallpaperDimAlpha.toDouble()).toFloat().coerceIn(0.18f, 0.96f),
                        fontChoice = parseEnum(o.optString("fontChoice"), cur.fontChoice),
                        animationIntensity = parseEnum(o.optString("animationIntensity"), cur.animationIntensity),
                        iconPackPackage = o.optString("iconPackPackage").takeIf { it.isNotBlank() },
                        gestureConfig = GestureConfig(
                            swipeUp = parseEnum(o.optString("gestureSwipeUp"), cur.gestureConfig.swipeUp),
                            swipeDown = parseEnum(o.optString("gestureSwipeDown"), cur.gestureConfig.swipeDown),
                            doubleTap = parseEnum(o.optString("gestureDoubleTap"), cur.gestureConfig.doubleTap),
                            horizontalPagesEnabled = o.optBoolean("gestureHorizontalPages", cur.gestureConfig.horizontalPagesEnabled)
                        )
                    )
                }
            }

            root.optJSONArray("favorites")?.let { arr ->
                database.favoriteAppDao().clearAll()
                for (i in 0 until arr.length()) {
                    val item = arr.getJSONObject(i)
                    database.favoriteAppDao().upsert(
                        FavoriteAppEntity(
                            componentKey = item.getString("componentKey"),
                            packageName = item.optString("packageName", ""),
                            position = item.optInt("position", i)
                        )
                    )
                }
            }

            root.optJSONArray("hidden")?.let { arr ->
                database.hiddenAppDao().clearAll()
                for (i in 0 until arr.length()) {
                    val item = arr.getJSONObject(i)
                    database.hiddenAppDao().upsert(
                        HiddenAppEntity(
                            componentKey = item.getString("componentKey"),
                            packageName = item.optString("packageName", "")
                        )
                    )
                }
            }

            root.optJSONArray("folders")?.let { arr ->
                database.folderDao().clearAllFolderApps()
                database.folderDao().clearAllFolders()
                for (i in 0 until arr.length()) {
                    val f = arr.getJSONObject(i)
                    val id = database.folderDao().insertFolder(
                        AppFolderEntity(name = f.getString("name"), position = f.optInt("position", i))
                    )
                    val appsArr = f.optJSONArray("apps") ?: continue
                    for (j in 0 until appsArr.length()) {
                        database.folderDao().addAppToFolder(
                            FolderAppCrossRef(folderId = id, componentKey = appsArr.getString(j), position = j)
                        )
                    }
                }
            }
            Unit
        }
    }

    private inline fun <reified T : Enum<T>> parseEnum(raw: String, fallback: T): T {
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(fallback)
    }
}
