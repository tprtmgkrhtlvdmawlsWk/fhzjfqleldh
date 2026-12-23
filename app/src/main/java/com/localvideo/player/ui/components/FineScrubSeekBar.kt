package com.localvideo.player.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.localvideo.player.ui.theme.AccentAmber
import com.localvideo.player.ui.theme.AccentCyan
import com.localvideo.player.util.Haptics
import com.localvideo.player.util.formatDuration

enum class FineScrubTier(val multiplier: Float, val label: String) {
    NORMAL(1.0f, "일반 탐색 1.0x"),
    HALF(0.5f, "반속 탐색 0.5x"),
    FINE(0.2f, "정밀 탐색 0.2x")
}

@Composable
fun FineScrubSeekBar(
    positionMs: Long,
    durationMs: Long,
    onScrubStart: () -> Unit,
    onScrubChange: (targetMs: Long, tier: FineScrubTier) -> Unit,
    onScrubEnd: (finalMs: Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current

    val currentPos by rememberUpdatedState(positionMs)
    val currentDur by rememberUpdatedState(durationMs.coerceAtLeast(1L))
    val onStart by rememberUpdatedState(onScrubStart)
    val onChange by rememberUpdatedState(onScrubChange)
    val onEnd by rememberUpdatedState(onScrubEnd)

    var trackWidthPx by remember { mutableFloatStateOf(1f) }
    var isDragging by remember { mutableStateOf(false) }
    var previewPositionMs by remember { mutableLongStateOf(positionMs) }
    var currentTier by remember { mutableStateOf(FineScrubTier.NORMAL) }

    val displayPosMs = if (isDragging) previewPositionMs else positionMs
    val progress = if (durationMs > 0L) (displayPosMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    Column(modifier = modifier.fillMaxWidth()) {
        if (isDragging) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(bottom = 4.dp)
                    .background(
                        color = if (currentTier == FineScrubTier.NORMAL) Color(0xCC1E293B) else AccentAmber.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(8.dp)
                    )
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "${currentTier.label}  ·  ${formatDuration(previewPositionMs)}",
                    color = if (currentTier == FineScrubTier.NORMAL) Color.White else Color.Black,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formatDuration(displayPosMs),
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = formatDuration(durationMs),
                color = Color(0xFFCBD5E1),
                fontSize = 11.sp
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                .pointerInput(Unit) {
                    val halfThresholdPx = with(density) { 36.dp.toPx() }
                    val fineThresholdPx = with(density) { 96.dp.toPx() }

                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()

                        val startY = down.position.y
                        var lastX = down.position.x
                        var activeTier = FineScrubTier.NORMAL

                        val initialFraction = (down.position.x / trackWidthPx).coerceIn(0f, 1f)
                        var workingMs = (initialFraction * currentDur).toLong()

                        isDragging = true
                        previewPositionMs = workingMs
                        currentTier = activeTier
                        onStart()
                        onChange(workingMs, activeTier)

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            change.consume()

                            val dragUpPx = (startY - change.position.y).coerceAtLeast(0f)
                            val newTier = when {
                                dragUpPx >= fineThresholdPx -> FineScrubTier.FINE
                                dragUpPx >= halfThresholdPx -> FineScrubTier.HALF
                                else -> FineScrubTier.NORMAL
                            }

                            if (newTier != activeTier) {
                                activeTier = newTier
                                currentTier = newTier
                                Haptics.tick(context)
                            }

                            val dx = change.position.x - lastX
                            lastX = change.position.x

                            val deltaMs = (dx / trackWidthPx) * currentDur * activeTier.multiplier
                            workingMs = (workingMs + deltaMs.toLong()).coerceIn(0L, currentDur)
                            previewPositionMs = workingMs
                            onChange(workingMs, activeTier)
                        }

                        isDragging = false
                        currentTier = FineScrubTier.NORMAL
                        onEnd(workingMs)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp)
            ) {
                val trackHeight = 5.dp.toPx()
                val cy = size.height / 2f
                val corner = CornerRadius(trackHeight / 2f, trackHeight / 2f)

                drawRoundRect(
                    color = Color(0x55FFFFFF),
                    topLeft = Offset(0f, cy - trackHeight / 2f),
                    size = Size(size.width, trackHeight),
                    cornerRadius = corner
                )

                val activeColor = when (currentTier) {
                    FineScrubTier.NORMAL -> AccentCyan
                    FineScrubTier.HALF -> Color(0xFF34D399)
                    FineScrubTier.FINE -> AccentAmber
                }

                val filledWidth = (size.width * progress).coerceIn(0f, size.width)
                drawRoundRect(
                    color = activeColor,
                    topLeft = Offset(0f, cy - trackHeight / 2f),
                    size = Size(filledWidth, trackHeight),
                    cornerRadius = corner
                )

                drawCircle(
                    color = if (isDragging) Color.White else activeColor,
                    radius = if (isDragging) 8.5.dp.toPx() else 6.5.dp.toPx(),
                    center = Offset(filledWidth, cy)
                )
            }
        }
    }
}
