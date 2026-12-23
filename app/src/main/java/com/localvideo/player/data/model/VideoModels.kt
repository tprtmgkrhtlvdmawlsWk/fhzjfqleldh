package com.localvideo.player.data.model

import android.net.Uri

data class VideoItem(
    val id: Long,
    val uri: Uri,
    val displayName: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val folderId: Long,
    val folderName: String,
    val dateModifiedSec: Long,
    val width: Int,
    val height: Int,
    val lastPositionMs: Long = 0L,
    val isWatchedInCycle: Boolean = false
) {
    val progressFraction: Float
        get() = if (durationMs > 0L) (lastPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
}

data class VideoFolder(
    val id: Long,
    val name: String,
    val videoCount: Int,
    val watchedCount: Int,
    val totalDurationMs: Long,
    val coverVideoId: Long?,
    val coverVideoUri: Uri?
)

enum class PanelPreset(val label: String, val xFraction: Float, val yFraction: Float) {
    BOTTOM_LEFT("좌측 하단", 0.04f, 0.96f),
    BOTTOM_CENTER("중앙 하단", 0.50f, 0.96f),
    BOTTOM_RIGHT("우측 하단", 0.96f, 0.96f)
}

enum class PanelScale(val label: String, val factor: Float) {
    SMALL("작게", 0.85f),
    MEDIUM("보통", 1.0f),
    LARGE("크게", 1.15f);

    companion object {
        fun fromFactor(value: Float): PanelScale {
            return entries.minByOrNull { kotlin.math.abs(it.factor - value) } ?: MEDIUM
        }
    }
}

data class PanelLayoutConfig(
    val xFraction: Float,
    val yFraction: Float,
    val scale: Float
)

data class PlayerSettings(
    val dragScrubSensitivity: Float = 1.0f,
    val autoHideSeconds: Int = 3, // 2, 3, 5, 0 (off)
    val portraitListDefaultVisible: Boolean = false,
    val portraitPanel: PanelLayoutConfig = PanelLayoutConfig(0.50f, 0.96f, 1.0f),
    val landscapePanel: PanelLayoutConfig = PanelLayoutConfig(0.94f, 0.94f, 1.0f)
)
