package com.mirageshots.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ScreenshotDao {
    @Query("SELECT * FROM folders ORDER BY sortOrder ASC, name ASC")
    fun observeFolders(): Flow<List<FolderEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertFolders(folders: List<FolderEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFolder(folder: FolderEntity)

    @Query("SELECT * FROM screenshots ORDER BY capturedAtMillis DESC")
    fun observeAllScreenshots(): Flow<List<ScreenshotEntity>>

    @Query("SELECT * FROM screenshots WHERE folderId = :folderId ORDER BY capturedAtMillis DESC")
    fun observeScreenshotsInFolder(folderId: String): Flow<List<ScreenshotEntity>>

    @Query(
        """
        SELECT * FROM screenshots
        WHERE displayName LIKE '%' || :query || '%'
           OR aiDescription LIKE '%' || :query || '%'
           OR ocrText LIKE '%' || :query || '%'
           OR objectsJson LIKE '%' || :query || '%'
           OR folderId LIKE '%' || :query || '%'
        ORDER BY capturedAtMillis DESC
        """
    )
    fun searchScreenshots(query: String): Flow<List<ScreenshotEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM screenshots WHERE id = :id)")
    suspend fun exists(id: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertScreenshot(screenshot: ScreenshotEntity)

    @Query("UPDATE screenshots SET folderId = :newFolderId WHERE id = :screenshotId")
    suspend fun moveToFolder(screenshotId: String, newFolderId: String)

    @Query("UPDATE screenshots SET isStarred = :starred WHERE id = :screenshotId")
    suspend fun setStarred(screenshotId: String, starred: Boolean)

    @Query("DELETE FROM screenshots WHERE id = :screenshotId")
    suspend fun deleteById(screenshotId: String)
}
