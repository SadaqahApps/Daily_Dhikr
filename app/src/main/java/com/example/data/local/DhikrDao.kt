package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DhikrDao {

    // Bookmarks
    @Query("SELECT * FROM bookmarks ORDER BY bookmarkedAt DESC")
    fun observeBookmarks(): Flow<List<BookmarkEntity>>

    @Query("SELECT dhikrId FROM bookmarks ORDER BY bookmarkedAt DESC")
    suspend fun getBookmarkIdsSync(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(entity: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE dhikrId = :dhikrId")
    suspend fun deleteBookmark(dhikrId: String)

    @Query("SELECT EXISTS(SELECT 1 FROM bookmarks WHERE dhikrId = :dhikrId)")
    suspend fun isBookmarked(dhikrId: String): Boolean

    // Custom Folders
    @Query("SELECT * FROM custom_folders ORDER BY createdAt ASC")
    fun observeFolders(): Flow<List<CustomFolderEntity>>

    @Query("SELECT * FROM custom_folders ORDER BY createdAt ASC")
    suspend fun getFoldersSync(): List<CustomFolderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolder(folder: CustomFolderEntity): Long

    @Update
    suspend fun updateFolder(folder: CustomFolderEntity)

    @Query("DELETE FROM custom_folders WHERE id = :folderId")
    suspend fun deleteFolder(folderId: Long)

    @Query("UPDATE custom_dhikrs SET folderId = NULL WHERE folderId = :folderId")
    suspend fun clearFolderFromDhikrs(folderId: Long)

    // Custom Dhikrs
    @Query("SELECT * FROM custom_dhikrs ORDER BY createdAt DESC")
    fun observeCustomDhikrs(): Flow<List<CustomDhikrEntity>>

    @Query("SELECT * FROM custom_dhikrs ORDER BY createdAt DESC")
    suspend fun getCustomDhikrsSync(): List<CustomDhikrEntity>

    @Query("SELECT * FROM custom_dhikrs WHERE id = :id LIMIT 1")
    suspend fun getCustomDhikrByIdSync(id: Long): CustomDhikrEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomDhikr(entity: CustomDhikrEntity): Long

    @Update
    suspend fun updateCustomDhikr(entity: CustomDhikrEntity)

    @Query("DELETE FROM custom_dhikrs WHERE id = :id")
    suspend fun deleteCustomDhikr(id: Long)

    @Query("UPDATE custom_dhikrs SET folderId = :folderId WHERE id = :id")
    suspend fun updateCustomDhikrFolderId(id: Long, folderId: Long?)

    // Daily Progress
    @Query("SELECT * FROM daily_progress WHERE dateKey = :dateKey")
    fun observeProgressForDate(dateKey: String): Flow<List<ProgressEntity>>

    @Query("SELECT * FROM daily_progress WHERE dateKey = :dateKey AND categoryId = :categoryId")
    suspend fun getProgressForCategorySync(dateKey: String, categoryId: String): List<ProgressEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgress(entity: ProgressEntity)

    @Query("DELETE FROM daily_progress WHERE dateKey = :dateKey AND categoryId = :categoryId")
    suspend fun resetCategoryProgress(dateKey: String, categoryId: String)

    @Query("DELETE FROM daily_progress WHERE dateKey = :dateKey AND categoryId = :categoryId AND dhikrId LIKE :suffixPattern")
    suspend fun resetProgressForSuffix(dateKey: String, categoryId: String, suffixPattern: String)

    @Query("SELECT * FROM daily_progress WHERE categoryId = :categoryId AND completed = 1")
    fun observeCompletedProgressForCategory(categoryId: String): Flow<List<ProgressEntity>>

    @Query("SELECT COALESCE(SUM(CASE WHEN completed = 1 THEN 1 ELSE 0 END), 0) FROM daily_progress WHERE categoryId IN ('morning', 'evening', 'bedtime')")
    fun observeTotalCompletedDhikrs(): Flow<Int>

    // Streak Records (Morning, Evening, Bedtime ONLY)
    @Query("SELECT * FROM streak_records ORDER BY dateKey DESC")
    fun observeStreakRecords(): Flow<List<StreakRecordEntity>>

    @Query("SELECT * FROM streak_records WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getStreakRecordSync(dateKey: String): StreakRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStreakRecord(entity: StreakRecordEntity)
}
