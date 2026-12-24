package com.luma.launcher.storage

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteAppDao {
    @Query("SELECT * FROM favorite_apps ORDER BY position ASC")
    fun observeAll(): Flow<List<FavoriteAppEntity>>

    @Query("SELECT * FROM favorite_apps ORDER BY position ASC")
    suspend fun getAll(): List<FavoriteAppEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: FavoriteAppEntity)

    @Query("DELETE FROM favorite_apps WHERE componentKey = :componentKey")
    suspend fun delete(componentKey: String)

    @Query("DELETE FROM favorite_apps")
    suspend fun clearAll()
}

@Dao
interface HiddenAppDao {
    @Query("SELECT * FROM hidden_apps")
    fun observeAll(): Flow<List<HiddenAppEntity>>

    @Query("SELECT * FROM hidden_apps")
    suspend fun getAll(): List<HiddenAppEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: HiddenAppEntity)

    @Query("DELETE FROM hidden_apps WHERE componentKey = :componentKey")
    suspend fun delete(componentKey: String)

    @Query("DELETE FROM hidden_apps")
    suspend fun clearAll()
}

@Dao
interface FolderDao {
    @Query("SELECT * FROM app_folders ORDER BY position ASC, name ASC")
    fun observeFolders(): Flow<List<AppFolderEntity>>

    @Query("SELECT * FROM app_folders ORDER BY position ASC, name ASC")
    suspend fun getFolders(): List<AppFolderEntity>

    @Query("SELECT * FROM folder_apps ORDER BY position ASC")
    fun observeFolderApps(): Flow<List<FolderAppCrossRef>>

    @Query("SELECT * FROM folder_apps ORDER BY position ASC")
    suspend fun getFolderApps(): List<FolderAppCrossRef>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolder(folder: AppFolderEntity): Long

    @Query("UPDATE app_folders SET name = :name WHERE id = :folderId")
    suspend fun renameFolder(folderId: Long, name: String)

    @Query("DELETE FROM app_folders WHERE id = :folderId")
    suspend fun deleteFolder(folderId: Long)

    @Query("DELETE FROM folder_apps WHERE folderId = :folderId")
    suspend fun clearFolderApps(folderId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addAppToFolder(crossRef: FolderAppCrossRef)

    @Query("DELETE FROM folder_apps WHERE folderId = :folderId AND componentKey = :componentKey")
    suspend fun removeAppFromFolder(folderId: Long, componentKey: String)

    @Query("DELETE FROM folder_apps")
    suspend fun clearAllFolderApps()

    @Query("DELETE FROM app_folders")
    suspend fun clearAllFolders()
}

@Dao
interface AppUsageDao {
    @Query("SELECT * FROM app_usage ORDER BY lastLaunchedMillis DESC LIMIT 12")
    fun observeRecent(): Flow<List<AppUsageEntity>>

    @Query("SELECT * FROM app_usage WHERE componentKey = :componentKey LIMIT 1")
    suspend fun getByKey(componentKey: String): AppUsageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AppUsageEntity)

    @Query("DELETE FROM app_usage")
    suspend fun clearAll()
}

@Dao
interface RecentSearchDao {
    @Query("SELECT * FROM recent_searches ORDER BY timestampMillis DESC LIMIT 10")
    fun observeRecent(): Flow<List<RecentSearchEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: RecentSearchEntity)

    @Query("DELETE FROM recent_searches WHERE query = :query")
    suspend fun delete(query: String)

    @Query("DELETE FROM recent_searches")
    suspend fun clearAll()
}

@Dao
interface HomeWidgetDao {
    @Query("SELECT * FROM home_widgets ORDER BY pageIndex ASC, sortOrder ASC, id ASC")
    fun observeAll(): Flow<List<HomeWidgetEntity>>

    @Query("SELECT * FROM home_widgets ORDER BY pageIndex ASC, sortOrder ASC, id ASC")
    suspend fun getAll(): List<HomeWidgetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: HomeWidgetEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun update(entity: HomeWidgetEntity)

    @Query("DELETE FROM home_widgets WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM home_widgets WHERE appWidgetId = :appWidgetId AND appWidgetId != -1")
    suspend fun deleteByAppWidgetId(appWidgetId: Int)

    @Query("DELETE FROM home_widgets")
    suspend fun clearAll()
}
