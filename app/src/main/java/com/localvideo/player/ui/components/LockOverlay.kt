package com.localvideo.player.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.localvideo.player.ui.theme.AccentCyan
import com.localvideo.player.util.Haptics
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@Composable
fun LockOverlay(
    panelAlignmentBiasX: Float,
    panelAlignmentBiasY: Float,
    onUnlock: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showUnlockButton by remember { mutableStateOf(true) }
    var interactionTick by remember { mutableIntStateOf(0) }
    var holdProgress by remember { mutableFloatStateOf(0f) }
    var lastTapTimeMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(showUnlockButton, interactionTick) {
        if (showUnlockButton) {
            delay(2500L)
            if (holdProgress == 0f) {
                showUnlockButton = false
            }
        }
    }

    // Full-screen blocker absorbs ALL gestures when locked
    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = true)
                    down.consume()
                    showUnlockButton = true
                    interactionTick++
                    while (true) {
                        val event = awaitPointerEvent()
                        event.changes.forEach { it.consume() }
                        if (event.changes.none { it.pressed }) break
                    }
                }
            }
    ) {
        // Position translucent unlock button near the saved floating control panel area
        val alignment = androidx.compose.ui.BiasAlignment(
            horizontalBias = (panelAlignmentBiasX * 2f - 1f).coerceIn(-0.85f, 0.85f),
            verticalBias = (panelAlignmentBiasY * 2f - 1f).coerceIn(-0.75f, 0.85f)
        )

        AnimatedVisibility(
            visible = showUnlockButton,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(alignment)
                .padding(24.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .background(Color(0x990F172A), RoundedCornerShape(18.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(Color(0x55FFFFFF))
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = true)
                                down.consume()
                                interactionTick++

                                val now = System.currentTimeMillis()
                                val isDoubleTap = (now - lastTapTimeMs) <= 350L
                                lastTapTimeMs = now

                                if (isDoubleTap) {
                                    Haptics.confirm(context)
                                    holdProgress = 0f
                                    onUnlock()
                                    return@awaitEachGesture
                                }

                                val holdStart = System.currentTimeMillis()
                                val targetMs = 800L
                                var unlocked = false

                                val progressJob = scope.launch {
                                    while (isActive) {
                                        val elapsed = System.currentTimeMillis() - holdStart
                                        val fraction = (elapsed.toFloat() / targetMs).coerceIn(0f, 1f)
                                        holdProgress = fraction
                                        if (fraction >= 1f) {
                                            unlocked = true
                                            Haptics.confirm(context)
                                            onUnlock()
                                            break
                                        }
                                        delay(16L)
                                    }
                                }

                                while (true) {
                                    val event = awaitPointerEvent()
                                    val c = event.changes.firstOrNull { it.id == down.id } ?: break
                                    c.consume()
                                    if (!c.pressed) break
                                }

                                progressJob.cancel()
                                if (!unlocked) {
                                    holdProgress = 0f
                                    interactionTick++
                                }
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeWidth = 4.dp.toPx()
                        drawArc(
                            color = Color(0x33FFFFFF),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f),
                            size = Size(size.width - strokeWidth, size.height - strokeWidth),
                            style = Stroke(width = strokeWidth)
                        )
                        if (holdProgress > 0f) {
                            drawArc(
                                color = AccentCyan,
                                startAngle = -90f,
                                sweepAngle = 360f * holdProgress,
                                useCenter = false,
                                topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f),
                                size = Size(size.width - strokeWidth, size.height - strokeWidth),
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "잠금 해제",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Text(
                    text = "길게 누르기(0.8초) 또는 두 번 탭",
                    color = Color(0xFFE2E8F0),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }
    }
}
