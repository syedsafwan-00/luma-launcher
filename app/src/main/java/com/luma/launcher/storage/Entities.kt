package com.luma.launcher.storage

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "favorite_apps")
data class FavoriteAppEntity(
    @PrimaryKey val componentKey: String,
    val packageName: String,
    val position: Int
)

@Entity(tableName = "hidden_apps")
data class HiddenAppEntity(
    @PrimaryKey val componentKey: String,
    val packageName: String
)

@Entity(tableName = "app_folders")
data class AppFolderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val position: Int = 0
)

@Entity(
    tableName = "folder_apps",
    primaryKeys = ["folderId", "componentKey"]
)
data class FolderAppCrossRef(
    val folderId: Long,
    val componentKey: String,
    val position: Int = 0
)

@Entity(tableName = "app_usage")
data class AppUsageEntity(
    @PrimaryKey val componentKey: String,
    val packageName: String,
    val launchCount: Int,
    val lastLaunchedMillis: Long
)

@Entity(tableName = "recent_searches")
data class RecentSearchEntity(
    @PrimaryKey val query: String,
    val timestampMillis: Long
)

/**
 * Persists both native Android AppWidgetHost widgets (kind = "APP_WIDGET")
 * and LUMA built-in live utility widgets (kind = "BUILTIN_*").
 */
@Entity(tableName = "home_widgets")
data class HomeWidgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val kind: String,
    val appWidgetId: Int = -1,
    val providerComponent: String? = null,
    val label: String = "",
    val pageIndex: Int = 0,
    val sortOrder: Int = 0,
    val heightDp: Int = 140,
    val columnSpan: Int = 2
) {
    companion object {
        const val KIND_APP_WIDGET = "APP_WIDGET"
        const val KIND_BUILTIN_CLOCK = "BUILTIN_CLOCK"
        const val KIND_BUILTIN_CALENDAR = "BUILTIN_CALENDAR"
        const val KIND_BUILTIN_BATTERY = "BUILTIN_BATTERY"
        const val KIND_BUILTIN_MEDIA = "BUILTIN_MEDIA"
        const val KIND_BUILTIN_WEATHER_NOTE = "BUILTIN_WEATHER_NOTE"
    }
}
