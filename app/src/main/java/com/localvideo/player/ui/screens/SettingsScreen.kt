package com.localvideo.player.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.localvideo.player.data.model.PanelLayoutConfig
import com.localvideo.player.data.model.PlayerSettings
import com.localvideo.player.ui.components.PanelPositionEditor
import com.localvideo.player.ui.theme.AccentCyan
import com.localvideo.player.ui.theme.SurfaceCard
import com.localvideo.player.ui.theme.SurfaceDark
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: PlayerSettings,
    onBack: () -> Unit,
    onSensitivityChange: (Float) -> Unit,
    onAutoHideChange: (Int) -> Unit,
    onPortraitListDefaultChange: (Boolean) -> Unit,
    onPortraitPanelChange: (PanelLayoutConfig) -> Unit,
    onLandscapePanelChange: (PanelLayoutConfig) -> Unit
) {
    Scaffold(
        containerColor = Color(0xFF0B0F19),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = SurfaceDark,
                    titleContentColor = Color.White
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "뒤로", tint = Color.White)
                    }
                },
                title = { Text("플레이어 설정", fontWeight = FontWeight.Bold) }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Section 1: Drag scrub sensitivity
            SettingsCard {
                Text(
                    text = "드래그 탐색 감도",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "화면을 0.3초 이상 꾹 누른 뒤 좌우로 드래그할 때 이동하는 속도를 조절합니다.",
                    color = Color(0xFF94A3B8),
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "현재 감도: ${String.format(Locale.US, "%.2fx", settings.dragScrubSensitivity)}",
                    color = AccentCyan,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Slider(
                    value = settings.dragScrubSensitivity,
                    onValueChange = onSensitivityChange,
                    valueRange = 0.25f..3.0f
                )
            }

            // Section 2: Auto-hide timeout
            SettingsCard {
                Text(
                    text = "조작창 자동 숨김 시간",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                val options = listOf(2 to "2초", 3 to "3초", 5 to "5초", 0 to "끄기")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    options.forEach { (seconds, label) ->
                        FilterChip(
                            selected = settings.autoHideSeconds == seconds,
                            onClick = { onAutoHideChange(seconds) },
                            label = { Text(label) }
                        )
                    }
                }
            }

            // Section 3: Portrait list default visibility
            SettingsCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "세로 모드 목록 기본 표시",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "끄면 전체 화면으로 몰입 재생되며, 목록 버튼이나 위로 스와이프로 열 수 있습니다.",
                            color = Color(0xFF94A3B8),
                            fontSize = 12.sp
                        )
                    }
                    Switch(
                        checked = settings.portraitListDefaultVisible,
                        onCheckedChange = onPortraitListDefaultChange
                    )
                }
            }

            // Section 4: Portrait floating panel layout (saved independently)
            SettingsCard {
                PanelPositionEditor(
                    title = "세로 모드 조작부 위치 · 크기 (스마트폰)",
                    config = settings.portraitPanel,
                    isLandscapePreview = false,
                    onChange = onPortraitPanelChange
                )
            }

            // Section 5: Landscape floating panel layout (saved independently)
            SettingsCard {
                PanelPositionEditor(
                    title = "가로 모드 조작부 위치 · 크기 (태블릿/전체화면)",
                    config = settings.landscapePanel,
                    isLandscapePreview = true,
                    onChange = onLandscapePanelChange
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(SurfaceCard, RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        content()
    }
}
