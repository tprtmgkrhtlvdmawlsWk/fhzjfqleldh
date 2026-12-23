package com.localvideo.player.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.localvideo.player.data.model.PanelLayoutConfig
import com.localvideo.player.data.model.PanelPreset
import com.localvideo.player.data.model.PanelScale
import com.localvideo.player.ui.theme.AccentCyan
import kotlin.math.roundToInt

@Composable
fun PanelPositionEditor(
    title: String,
    config: PanelLayoutConfig,
    isLandscapePreview: Boolean,
    onChange: (PanelLayoutConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val previewHeight = if (isLandscapePreview) 136.dp else 184.dp

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = title,
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(6.dp))

        // Quick Presets
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PanelPreset.entries.forEach { preset ->
                val selected = kotlin.math.abs(config.xFraction - preset.xFraction) < 0.05f &&
                    kotlin.math.abs(config.yFraction - preset.yFraction) < 0.05f
                FilterChip(
                    selected = selected,
                    onClick = {
                        onChange(config.copy(xFraction = preset.xFraction, yFraction = preset.yFraction))
                    },
                    label = { Text(preset.label, fontSize = 11.sp) }
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Draggable mini preview box
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(previewHeight)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF0B1120))
                .border(1.dp, Color(0xFF334155), RoundedCornerShape(14.dp))
        ) {
            val containerW = with(density) { maxWidth.toPx() }
            val containerH = with(density) { maxHeight.toPx() }
            val chipW = with(density) { (78f * config.scale).dp.toPx() }
            val chipH = with(density) { (36f * config.scale).dp.toPx() }
            val maxX = (containerW - chipW).coerceAtLeast(1f)
            val maxY = (containerH - chipH).coerceAtLeast(1f)

            Text(
                text = "드래그하여 직접 배치",
                color = Color(0xFF64748B),
                fontSize = 11.sp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 8.dp)
            )

            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (config.xFraction * maxX).roundToInt(),
                            (config.yFraction * maxY).roundToInt()
                        )
                    }
                    .size(width = (78f * config.scale).dp, height = (36f * config.scale).dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(AccentCyan.copy(alpha = 0.85f))
                    .pointerInput(containerW, containerH, config.scale) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            val nx = (config.xFraction + dragAmount.x / maxX).coerceIn(0f, 1f)
                            val ny = (config.yFraction + dragAmount.y / maxY).coerceIn(0f, 1f)
                            onChange(config.copy(xFraction = nx, yFraction = ny))
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "조작 패널",
                    color = Color(0xFF06202E),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Fine X / Y Sliders
        Text(
            text = "가로(X) 위치: ${(config.xFraction * 100).roundToInt()}%",
            color = Color(0xFFCBD5E1),
            fontSize = 12.sp
        )
        Slider(
            value = config.xFraction,
            onValueChange = { onChange(config.copy(xFraction = it)) },
            valueRange = 0f..1f
        )

        Text(
            text = "세로(Y) 위치: ${(config.yFraction * 100).roundToInt()}%",
            color = Color(0xFFCBD5E1),
            fontSize = 12.sp
        )
        Slider(
            value = config.yFraction,
            onValueChange = { onChange(config.copy(yFraction = it)) },
            valueRange = 0f..1f
        )

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "버튼 묶음 크기",
            color = Color(0xFFCBD5E1),
            fontSize = 12.sp
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val currentScale = PanelScale.fromFactor(config.scale)
            PanelScale.entries.forEach { scale ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (currentScale == scale) AccentCyan else Color(0xFF1F2937))
                        .clickable { onChange(config.copy(scale = scale.factor)) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = scale.label,
                        color = if (currentScale == scale) Color(0xFF06202E) else Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
