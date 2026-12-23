package com.localvideo.player.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "video_progress")
data class VideoProgressEntity(
    @PrimaryKey val mediaId: Long,
    val uriString: String,
    val folderId: Long,
    val lastPositionMs: Long,
    val durationMs: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "folder_watched_history",
    primaryKeys = ["folderId", "mediaId"]
)
data class FolderWatchedEntity(
    val folderId: Long,
    val mediaId: Long,
    val watchedAt: Long
)
