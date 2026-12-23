package com.localvideo.player.data

import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore
import com.localvideo.player.data.db.FolderWatchedEntity
import com.localvideo.player.data.db.VideoDao
import com.localvideo.player.data.db.VideoProgressEntity
import com.localvideo.player.data.model.VideoFolder
import com.localvideo.player.data.model.VideoItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MediaStoreRepository(
    private val context: Context,
    private val videoDao: VideoDao
) {
    suspend fun loadAllVideos(): List<VideoItem> = withContext(Dispatchers.IO) {
        val progressMap = videoDao.getAllProgress().associateBy { it.mediaId }
        val result = mutableListOf<VideoItem>()

        val collection = MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.BUCKET_ID,
            MediaStore.Video.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Video.Media.DATE_MODIFIED,
            MediaStore.Video.Media.WIDTH,
            MediaStore.Video.Media.HEIGHT
        )
        val sortOrder = "${MediaStore.Video.Media.DATE_MODIFIED} DESC"

        context.contentResolver.query(collection, projection, null, null, sortOrder)?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
            val durCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
            val bucketIdCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.BUCKET_ID)
            val bucketNameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
            val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_MODIFIED)
            val widthCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.WIDTH)
            val heightCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.HEIGHT)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val folderId = cursor.getLong(bucketIdCol)
                val uri = ContentUris.withAppendedId(collection, id)
                val name = cursor.getString(nameCol) ?: "video_$id"
                val duration = cursor.getLong(durCol).coerceAtLeast(0L)
                val size = cursor.getLong(sizeCol).coerceAtLeast(0L)
                val folderName = cursor.getString(bucketNameCol)?.takeIf { it.isNotBlank() } ?: "내부 저장소"
                val dateMod = cursor.getLong(dateCol)
                val width = cursor.getInt(widthCol)
                val height = cursor.getInt(heightCol)
                val progress = progressMap[id]

                result.add(
                    VideoItem(
                        id = id,
                        uri = uri,
                        displayName = name,
                        durationMs = duration,
                        sizeBytes = size,
                        folderId = folderId,
                        folderName = folderName,
                        dateModifiedSec = dateMod,
                        width = width,
                        height = height,
                        lastPositionMs = progress?.lastPositionMs ?: 0L
                    )
                )
            }
        }
        result
    }

    suspend fun loadFoldersAndVideos(): Pair<List<VideoFolder>, Map<Long, List<VideoItem>>> =
        withContext(Dispatchers.IO) {
            val allVideos = loadAllVideos()
            val grouped = allVideos.groupBy { it.folderId }
            val enrichedMap = mutableMapOf<Long, List<VideoItem>>()
            val folders = mutableListOf<VideoFolder>()

            for ((folderId, videos) in grouped) {
                val watchedIds = videoDao.getWatchedIdsInFolder(folderId).toSet()
                val enriched = videos.map { it.copy(isWatchedInCycle = watchedIds.contains(it.id)) }
                enrichedMap[folderId] = enriched
                val cover = enriched.firstOrNull()
                folders.add(
                    VideoFolder(
                        id = folderId,
                        name = cover?.folderName ?: "폴더",
                        videoCount = enriched.size,
                        watchedCount = enriched.count { it.isWatchedInCycle },
                        totalDurationMs = enriched.sumOf { it.durationMs },
                        coverVideoId = cover?.id,
                        coverVideoUri = cover?.uri
                    )
                )
            }

            folders.sortBy { it.name.lowercase() }
            folders to enrichedMap
        }

    suspend fun saveProgress(video: VideoItem, positionMs: Long, durationMs: Long) {
        val safeDuration = durationMs.coerceAtLeast(video.durationMs)
        val completedThreshold = 3000L
        val normalizedPos = if (safeDuration > 0L && (safeDuration - positionMs) <= completedThreshold) {
            0L
        } else {
            positionMs.coerceAtLeast(0L)
        }
        videoDao.upsertProgress(
            VideoProgressEntity(
                mediaId = video.id,
                uriString = video.uri.toString(),
                folderId = video.folderId,
                lastPositionMs = normalizedPos,
                durationMs = safeDuration,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun getSavedPosition(mediaId: Long): Long {
        return videoDao.getProgress(mediaId)?.lastPositionMs ?: 0L
    }

    suspend fun markWatched(folderId: Long, mediaId: Long) {
        videoDao.markWatched(
            FolderWatchedEntity(
                folderId = folderId,
                mediaId = mediaId,
                watchedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun resetFolderWatched(folderId: Long) {
        videoDao.resetFolderWatched(folderId)
    }

    suspend fun removeDeletedVideoRecords(mediaId: Long) {
        videoDao.deleteProgress(mediaId)
        videoDao.deleteWatched(mediaId)
    }
}
