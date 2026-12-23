package com.localvideo.player.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.localvideo.player.ui.theme.AccentAmber
import com.localvideo.player.ui.theme.AccentCyan
import com.localvideo.player.ui.theme.AccentEmerald

@Composable
fun FloatingControlPanel(
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    playbackSpeed: Float,
    isLooping: Boolean,
    isShuffleEnabled: Boolean,
    watchedCount: Int,
    totalCount: Int,
    scaleFactor: Float,
    onInteraction: () -> Unit,
    onScrubStart: () -> Unit,
    onScrubChange: (Long, FineScrubTier) -> Unit,
    onScrubEnd: (Long) -> Unit,
    onPrevClick: () -> Unit,
    onPlayPauseClick: () -> Unit,
    onNextClick: () -> Unit,
    onSpeedToggle: () -> Unit,
    onLoopToggle: () -> Unit,
    onRotateClick: () -> Unit,
    onShuffleToggle: () -> Unit,
    onLockClick: () -> Unit,
    onListClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onQuickSettingsClick: () -> Unit,
    onCollapseClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val panelWidth: Dp = (324f * scaleFactor).dp
    val btnSize: Dp = (40f * scaleFactor).dp
    val mainBtnSize: Dp = (48f * scaleFactor).dp
    val iconSize: Dp = (21f * scaleFactor).dp

    Surface(
        modifier = modifier.width(panelWidth),
        color = Color(0xCC0F172A),
        shape = RoundedCornerShape(22.dp),
        tonalElevation = 8.dp,
        shadowElevation = 12.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            // Top micro bar: shuffle progress badge + Quick Position Settings + Collapse button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isShuffleEnabled) "랜덤 $watchedCount/$totalCount" else "재생 $watchedCount/$totalCount",
                    color = if (isShuffleEnabled) AccentEmerald else Color(0xFF94A3B8),
                    fontSize = (10.5f * scaleFactor).sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .background(Color(0x33FFFFFF), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MiniChipIcon(
                        icon = Icons.Rounded.Tune,
                        contentDescription = "조작부 위치 설정",
                        size = (26f * scaleFactor).dp,
                        onClick = {
                            onInteraction()
                            onQuickSettingsClick()
                        }
                    )
                    MiniChipIcon(
                        icon = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "조작창 숨기기",
                        size = (26f * scaleFactor).dp,
                        onClick = onCollapseClick
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Top: One-handed Fine Scrubbing SeekBar
            FineScrubSeekBar(
                positionMs = positionMs,
                durationMs = durationMs,
                onScrubStart = {
                    onInteraction()
                    onScrubStart()
                },
                onScrubChange = { targetMs, tier ->
                    onInteraction()
                    onScrubChange(targetMs, tier)
                },
                onScrubEnd = { finalMs ->
                    onInteraction()
                    onScrubEnd(finalMs)
                }
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Row 1: Primary Playback (Speed | Prev | Play/Pause | Next | Loop)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SpeedToggleButton(
                    isDoubleSpeed = playbackSpeed >= 1.5f,
                    size = btnSize,
                    onClick = {
                        onInteraction()
                        onSpeedToggle()
                    }
                )
                ControlIconButton(
                    icon = Icons.Rounded.SkipPrevious,
                    contentDescription = "이전 영상",
                    size = btnSize,
                    iconSize = iconSize,
                    onClick = {
                        onInteraction()
                        onPrevClick()
                    }
                )
                ControlIconButton(
                    icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "일시정지" else "재생",
                    size = mainBtnSize,
                    iconSize = (28f * scaleFactor).dp,
                    containerColor = AccentCyan,
                    tint = Color(0xFF06202E),
                    onClick = {
                        onInteraction()
                        onPlayPauseClick()
                    }
                )
                ControlIconButton(
                    icon = Icons.Rounded.SkipNext,
                    contentDescription = "다음 영상",
                    size = btnSize,
                    iconSize = iconSize,
                    onClick = {
                        onInteraction()
                        onNextClick()
                    }
                )
                ControlIconButton(
                    icon = Icons.Rounded.RepeatOne,
                    contentDescription = "단일 반복 재생",
                    size = btnSize,
                    iconSize = iconSize,
                    active = isLooping,
                    activeColor = AccentCyan,
                    onClick = {
                        onInteraction()
                        onLoopToggle()
                    }
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Row 2: Utility Controls (Rotate | Shuffle | Lock | List | Delete)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ControlIconButton(
                    icon = Icons.Rounded.ScreenRotation,
                    contentDescription = "수동 화면 회전",
                    size = btnSize,
                    iconSize = iconSize,
                    onClick = {
                        onInteraction()
                        onRotateClick()
                    }
                )
                ControlIconButton(
                    icon = Icons.Rounded.Shuffle,
                    contentDescription = "비중복 랜덤 재생",
                    size = btnSize,
                    iconSize = iconSize,
                    active = isShuffleEnabled,
                    activeColor = AccentEmerald,
                    onClick = {
                        onInteraction()
                        onShuffleToggle()
                    }
                )
                ControlIconButton(
                    icon = Icons.Rounded.LockOpen,
                    contentDescription = "화면 잠금",
                    size = btnSize,
                    iconSize = iconSize,
                    activeColor = AccentAmber,
                    onClick = {
                        onInteraction()
                        onLockClick()
                    }
                )
                ControlIconButton(
                    icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                    contentDescription = "폴더 영상 목록",
                    size = btnSize,
                    iconSize = iconSize,
                    onClick = {
                        onInteraction()
                        onListClick()
                    }
                )
                ControlIconButton(
                    icon = Icons.Rounded.DeleteOutline,
                    contentDescription = "현재 영상 삭제",
                    size = btnSize,
                    iconSize = iconSize,
                    tint = Color(0xFFFCA5A5),
                    onClick = {
                        onInteraction()
                        onDeleteClick()
                    }
                )
            }
        }
    }
}

@Composable
private fun SpeedToggleButton(
    isDoubleSpeed: Boolean,
    size: Dp,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(if (isDoubleSpeed) AccentAmber else Color(0x33FFFFFF))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (isDoubleSpeed) "2x" else "1x",
            color = if (isDoubleSpeed) Color.Black else Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
private fun ControlIconButton(
    icon: ImageVector,
    contentDescription: String,
    size: Dp,
    iconSize: Dp,
    active: Boolean = false,
    activeColor: Color = AccentCyan,
    containerColor: Color = if (active) activeColor.copy(alpha = 0.25f) else Color(0x28FFFFFF),
    tint: Color = if (active) activeColor else Color.White,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(containerColor)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
private fun MiniChipIcon(
    icon: ImageVector,
    contentDescription: String,
    size: Dp,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Color(0x33FFFFFF))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color(0xFFE2E8F0),
            modifier = Modifier.size(size * 0.65f)
        )
    }
}
