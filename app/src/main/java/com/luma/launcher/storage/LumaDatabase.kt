package com.luma.launcher.storage

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        FavoriteAppEntity::class,
        HiddenAppEntity::class,
        AppFolderEntity::class,
        FolderAppCrossRef::class,
        AppUsageEntity::class,
        RecentSearchEntity::class,
        HomeWidgetEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class LumaDatabase : RoomDatabase() {
    abstract fun favoriteAppDao(): FavoriteAppDao
    abstract fun hiddenAppDao(): HiddenAppDao
    abstract fun folderDao(): FolderDao
    abstract fun appUsageDao(): AppUsageDao
    abstract fun recentSearchDao(): RecentSearchDao
    abstract fun homeWidgetDao(): HomeWidgetDao

    companion object {
        @Volatile
        private var INSTANCE: LumaDatabase? = null

        fun getInstance(context: Context): LumaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LumaDatabase::class.java,
                    "luma_launcher.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
