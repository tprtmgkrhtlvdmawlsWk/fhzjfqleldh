package com.localvideo.player.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.localvideo.player.data.ThumbnailLoader
import com.localvideo.player.data.model.VideoFolder
import com.localvideo.player.data.model.VideoItem
import com.localvideo.player.ui.components.VideoThumbnail
import com.localvideo.player.ui.theme.AccentCyan
import com.localvideo.player.ui.theme.AccentEmerald
import com.localvideo.player.ui.theme.SurfaceCard
import com.localvideo.player.ui.theme.SurfaceDark
import com.localvideo.player.util.formatDuration

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoListScreen(
    folder: VideoFolder,
    videos: List<VideoItem>,
    thumbnailLoader: ThumbnailLoader,
    onBack: () -> Unit,
    onResetWatched: () -> Unit,
    onPlayShuffle: () -> Unit,
    onVideoClick: (VideoItem) -> Unit
) {
    val watchedCount = videos.count { it.isWatchedInCycle }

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
                title = {
                    Column {
                        Text(
                            text = folder.name,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "시청 진행: $watchedCount / ${videos.size}",
                            color = AccentEmerald,
                            fontSize = 12.sp
                        )
                    }
                },
                actions = {
                    TextButton(onClick = onResetWatched) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = AccentCyan
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("기록 초기화", fontSize = 12.sp, color = AccentCyan)
                    }
                }
            )
        },
        floatingActionButton = {
            if (videos.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = onPlayShuffle,
                    containerColor = AccentEmerald,
                    contentColor = Color(0xFF04261B),
                    icon = { Icon(Icons.Rounded.Shuffle, contentDescription = null) },
                    text = { Text("일순 랜덤 재생", fontWeight = FontWeight.Bold) }
                )
            }
        }
    ) { padding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            val columns = when {
                maxWidth >= 960.dp -> 4
                maxWidth >= 680.dp -> 3
                maxWidth >= 460.dp -> 2
                else -> 1
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(videos, key = { it.id }) { video ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onVideoClick(video) },
                        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
                            ) {
                                VideoThumbnail(
                                    videoId = video.id,
                                    uri = video.uri,
                                    loader = thumbnailLoader,
                                    modifier = Modifier.fillMaxSize()
                                )

                                if (video.isWatchedInCycle) {
                                    Row(
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(8.dp)
                                            .background(Color(0xCC064E3B), RoundedCornerShape(6.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = "이미 본 영상",
                                            tint = AccentEmerald,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text("시청 완료", color = Color.White, fontSize = 10.sp)
                                    }
                                }

                                Text(
                                    text = formatDuration(video.durationMs),
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(8.dp)
                                        .background(Color(0xB3000000), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )

                                if (video.progressFraction > 0.01f) {
                                    LinearProgressIndicator(
                                        progress = { video.progressFraction },
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth()
                                            .height(4.dp),
                                        color = AccentCyan,
                                        trackColor = Color(0x88000000)
                                    )
                                }
                            }

                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = video.displayName,
                                    color = Color.White,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (video.lastPositionMs > 1000L) {
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = "이어보기 ${formatDuration(video.lastPositionMs)}",
                                        color = AccentCyan,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
