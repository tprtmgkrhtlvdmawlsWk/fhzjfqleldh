package com.localvideo.player.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface VideoDao {
    @Query("SELECT * FROM video_progress")
    fun observeAllProgress(): Flow<List<VideoProgressEntity>>

    @Query("SELECT * FROM video_progress")
    suspend fun getAllProgress(): List<VideoProgressEntity>

    @Query("SELECT * FROM video_progress WHERE mediaId = :mediaId LIMIT 1")
    suspend fun getProgress(mediaId: Long): VideoProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgress(entity: VideoProgressEntity)

    @Query("DELETE FROM video_progress WHERE mediaId = :mediaId")
    suspend fun deleteProgress(mediaId: Long)

    @Query("SELECT * FROM folder_watched_history WHERE folderId = :folderId")
    fun observeWatchedInFolder(folderId: Long): Flow<List<FolderWatchedEntity>>

    @Query("SELECT * FROM folder_watched_history")
    fun observeAllWatched(): Flow<List<FolderWatchedEntity>>

    @Query("SELECT mediaId FROM folder_watched_history WHERE folderId = :folderId")
    suspend fun getWatchedIdsInFolder(folderId: Long): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun markWatched(entity: FolderWatchedEntity)

    @Query("DELETE FROM folder_watched_history WHERE folderId = :folderId")
    suspend fun resetFolderWatched(folderId: Long)

    @Query("DELETE FROM folder_watched_history WHERE mediaId = :mediaId")
    suspend fun deleteWatched(mediaId: Long)
}
