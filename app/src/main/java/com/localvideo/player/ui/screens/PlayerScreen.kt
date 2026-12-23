package com.localvideo.player.ui.screens

import android.content.res.Configuration
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.localvideo.player.data.MediaStoreRepository
import com.localvideo.player.data.ThumbnailLoader
import com.localvideo.player.data.model.PanelLayoutConfig
import com.localvideo.player.data.model.PlayerSettings
import com.localvideo.player.data.model.VideoItem
import com.localvideo.player.ui.components.FloatingControlPanel
import com.localvideo.player.ui.components.FolderVideoSheetContent
import com.localvideo.player.ui.components.LockOverlay
import com.localvideo.player.ui.components.PanelPositionEditor
import com.localvideo.player.ui.theme.AccentCyan
import com.localvideo.player.util.Haptics
import com.localvideo.player.util.formatDuration
import com.localvideo.player.util.formatSignedDelta
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun PlayerScreen(
    folderName: String,
    videos: List<VideoItem>,
    currentVideo: VideoItem,
    isShuffleEnabled: Boolean,
    settings: PlayerSettings,
    repository: MediaStoreRepository,
    thumbnailLoader: ThumbnailLoader,
    onBack: () -> Unit,
    onSelectVideo: (VideoItem) -> Unit,
    onToggleShuffle: () -> Unit,
    onNextVideo: () -> Unit,
    onPrevVideo: () -> Unit,
    onToggleOrientation: () -> Unit,
    onResetWatched: () -> Unit,
    onRequestDeleteVideo: (VideoItem) -> Unit,
    onVideoMarkedWatched: () -> Unit,
    onOpenSettings: () -> Unit,
    onUpdatePanelLayout: (isLandscape: Boolean, PanelLayoutConfig) -> Unit
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val panelConfig = if (isLandscape) settings.landscapePanel else settings.portraitPanel

    var controlsVisible by remember { mutableStateOf(true) }
    var interactionTick by remember { mutableIntStateOf(0) }
    var isLocked by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(true) }
    var isLooping by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }

    var positionMs by remember { mutableLongStateOf(currentVideo.lastPositionMs) }
    var durationMs by remember { mutableLongStateOf(currentVideo.durationMs) }
    var isSeekBarDragging by remember { mutableStateOf(false) }

    // Requirement 4: Press-and-hold 0.3s drag scrub overlay state
    var isHoldScrubbing by remember { mutableStateOf(false) }
    var holdScrubTargetMs by remember { mutableLongStateOf(0L) }
    var holdScrubDeltaMs by remember { mutableLongStateOf(0L) }

    // Requirement 12: Portrait list sheet (hidden by default unless user setting says otherwise)
    var showVideoListSheet by remember {
        mutableStateOf(!isLandscape && settings.portraitListDefaultVisible)
    }
    var showQuickPanelSettings by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val watchedCount = videos.count { it.isWatchedInCycle }

    val updatedVideo by rememberUpdatedState(currentVideo)
    val updatedIsLooping by rememberUpdatedState(isLooping)
    val updatedOnNext by rememberUpdatedState(onNextVideo)
    val updatedOnMarkedWatched by rememberUpdatedState(onVideoMarkedWatched)

    val exoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            playWhenReady = true
        }
    }

    // Load video and resume from last saved position
    LaunchedEffect(currentVideo.id) {
        val savedPos = repository.getSavedPosition(currentVideo.id)
        positionMs = savedPos
        durationMs = currentVideo.durationMs
        exoPlayer.setMediaItem(MediaItem.fromUri(currentVideo.uri))
        exoPlayer.prepare()
        if (savedPos > 1000L && (currentVideo.durationMs == 0L || currentVideo.durationMs - savedPos > 3000L)) {
            exoPlayer.seekTo(savedPos)
        }
        exoPlayer.setPlaybackSpeed(playbackSpeed)
        exoPlayer.repeatMode = if (isLooping) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
        exoPlayer.playWhenReady = true
    }

    // Listener for ExoPlayer state updates & video completion
    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                if (!playing) {
                    val pos = exoPlayer.currentPosition
                    val dur = exoPlayer.duration.takeIf { it > 0L } ?: updatedVideo.durationMs
                    scope.launch {
                        repository.saveProgress(updatedVideo, pos, dur)
                    }
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    val d = exoPlayer.duration
                    if (d > 0L) durationMs = d
                } else if (playbackState == Player.STATE_ENDED) {
                    scope.launch {
                        // Reset saved position to 0 on completion & mark watched in shuffle cycle
                        repository.saveProgress(updatedVideo, 0L, durationMs)
                        repository.markWatched(updatedVideo.folderId, updatedVideo.id)
                        updatedOnMarkedWatched()
                        if (!updatedIsLooping) {
                            updatedOnNext()
                        }
                    }
                }
            }
        }
        exoPlayer.addListener(listener)

        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                val pos = exoPlayer.currentPosition
                val dur = exoPlayer.duration.takeIf { it > 0L } ?: updatedVideo.durationMs
                scope.launch {
                    repository.saveProgress(updatedVideo, pos, dur)
                }
                exoPlayer.pause()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            val pos = exoPlayer.currentPosition
            val dur = exoPlayer.duration.takeIf { it > 0L } ?: updatedVideo.durationMs
            scope.launch {
                repository.saveProgress(updatedVideo, pos, dur)
            }
            lifecycleOwner.lifecycle.removeObserver(observer)
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    // Periodic progress polling & saving (every 3s while playing)
    LaunchedEffect(exoPlayer, currentVideo.id) {
        var saveCounter = 0
        while (isActive) {
            if (!isSeekBarDragging && !isHoldScrubbing) {
                positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                val dur = exoPlayer.duration
                if (dur > 0L) durationMs = dur
            }
            if (exoPlayer.isPlaying) {
                saveCounter++
                if (saveCounter >= 12) { // ~3 seconds (250ms * 12)
                    saveCounter = 0
                    val pos = exoPlayer.currentPosition
                    val dur = exoPlayer.duration.takeIf { it > 0L } ?: currentVideo.durationMs
                    repository.saveProgress(currentVideo, pos, dur)
                    // Mark watched once within 3s of end or past 95%
                    if (dur > 0L && (dur - pos <= 3000L)) {
                        repository.markWatched(currentVideo.folderId, currentVideo.id)
                        onVideoMarkedWatched()
                    }
                }
            }
            delay(250L)
        }
    }

    // Auto-hide controls after configured seconds (default 3s; 0 = off)
    LaunchedEffect(controlsVisible, interactionTick, isSeekBarDragging, isHoldScrubbing, showQuickPanelSettings, showVideoListSheet, settings.autoHideSeconds) {
        if (controlsVisible &&
            settings.autoHideSeconds > 0 &&
            !isSeekBarDragging &&
            !isHoldScrubbing &&
            !showQuickPanelSettings &&
            !showVideoListSheet &&
            !isLocked
        ) {
            delay(settings.autoHideSeconds * 1000L)
            controlsVisible = false
        }
    }

    BackHandler {
        when {
            isLocked -> { /* Ignore back button when screen lock is active */ }
            showQuickPanelSettings -> showQuickPanelSettings = false
            showVideoListSheet -> showVideoListSheet = false
            else -> onBack()
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        val screenWidthPx = with(density) { maxWidth.toPx().coerceAtLeast(1f) }
        val screenHeightPx = with(density) { maxHeight.toPx().coerceAtLeast(1f) }

        // Video surface (ExoPlayer)
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            },
            update = { playerView ->
                if (playerView.player !== exoPlayer) {
                    playerView.player = exoPlayer
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Gesture layer (inactive when locked!)
        if (!isLocked) {
            val sensitivity by rememberUpdatedState(settings.dragScrubSensitivity)
            val currentPosState by rememberUpdatedState(positionMs)
            val currentDurState by rememberUpdatedState(durationMs.coerceAtLeast(1L))
            val isPortraitState by rememberUpdatedState(!isLandscape)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        val bottomSwipeZonePx = with(density) { 80.dp.toPx() }
                        val swipeUpThresholdPx = with(density) { 56.dp.toPx() }
                        val touchSlopPx = viewConfiguration.touchSlop

                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val startX = down.position.x
                            val startY = down.position.y
                            val downTime = System.currentTimeMillis()
                            val isBottomEdge = startY >= (screenHeightPx - bottomSwipeZonePx)

                            var holdModeActive = false
                            var movedTooMuchBeforeHold = false
                            var swipeOpenedSheet = false
                            val scrubBaseMs = currentPosState

                            val holdJob = scope.launch {
                                delay(300L)
                                if (!movedTooMuchBeforeHold) {
                                    holdModeActive = true
                                    isHoldScrubbing = true
                                    holdScrubTargetMs = scrubBaseMs
                                    holdScrubDeltaMs = 0L
                                    Haptics.tick(context)
                                }
                            }

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    change.consume()
                                    break
                                }

                                val dx = change.position.x - startX
                                val dy = change.position.y - startY

                                if (holdModeActive) {
                                    change.consume()
                                    // Full screen width drag at 1.0x sensitivity ~ 90 seconds
                                    val deltaMs = ((dx / screenWidthPx) * 90_000f * sensitivity).toLong()
                                    val target = (scrubBaseMs + deltaMs).coerceIn(0L, currentDurState)
                                    holdScrubDeltaMs = target - scrubBaseMs
                                    holdScrubTargetMs = target
                                } else {
                                    if (abs(dx) > touchSlopPx || abs(dy) > touchSlopPx) {
                                        movedTooMuchBeforeHold = true
                                        holdJob.cancel()
                                    }
                                    if (isPortraitState && isBottomEdge && dy < -swipeUpThresholdPx && !swipeOpenedSheet) {
                                        swipeOpenedSheet = true
                                        change.consume()
                                        showVideoListSheet = true
                                    }
                                }
                            }

                            holdJob.cancel()
                            val elapsed = System.currentTimeMillis() - downTime

                            if (holdModeActive) {
                                val finalTarget = holdScrubTargetMs
                                isHoldScrubbing = false
                                exoPlayer.seekTo(finalTarget)
                                positionMs = finalTarget
                                // Keep playback running after releasing scrub
                                if (!exoPlayer.isPlaying) {
                                    exoPlayer.play()
                                }
                                interactionTick++
                            } else if (!movedTooMuchBeforeHold && !swipeOpenedSheet && elapsed < 300L) {
                                // Short single tap toggles controls visibility smoothly
                                controlsVisible = !controlsVisible
                                if (controlsVisible) interactionTick++
                            }
                        }
                    }
            )
        }

        // Top Title Bar (smooth fade)
        AnimatedVisibility(
            visible = controlsVisible && !isLocked && !isHoldScrubbing,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0x99000000))
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "뒤로", tint = Color.White)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = currentVideo.displayName,
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$folderName  ·  $watchedCount/${videos.size}",
                        color = Color(0xFFCBD5E1),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = {
                    interactionTick++
                    onOpenSettings()
                }) {
                    Icon(Icons.Rounded.Settings, contentDescription = "설정", tint = Color.White)
                }
            }
        }

        // Requirement 4: Large center overlay while press-and-hold dragging
        AnimatedVisibility(
            visible = isHoldScrubbing,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .background(Color(0xCC0F172A), RoundedCornerShape(18.dp))
                    .padding(horizontal = 24.dp, vertical = 14.dp)
            ) {
                Text(
                    text = formatDuration(holdScrubTargetMs),
                    color = Color.White,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "(${formatSignedDelta(holdScrubDeltaMs)})",
                    color = AccentCyan,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Requirement 11: Repositionable One-Handed Floating Control Panel
        AnimatedVisibility(
            visible = controlsVisible && !isLocked && !isHoldScrubbing,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val panelW = with(density) { (324f * panelConfig.scale).dp.toPx() }
                val panelH = with(density) { (196f * panelConfig.scale).dp.toPx() }
                val maxX = (with(density) { maxWidth.toPx() } - panelW).coerceAtLeast(0f)
                val maxY = (with(density) { maxHeight.toPx() } - panelH).coerceAtLeast(0f)

                FloatingControlPanel(
                    isPlaying = isPlaying,
                    positionMs = positionMs,
                    durationMs = durationMs,
                    playbackSpeed = playbackSpeed,
                    isLooping = isLooping,
                    isShuffleEnabled = isShuffleEnabled,
                    watchedCount = watchedCount,
                    totalCount = videos.size,
                    scaleFactor = panelConfig.scale,
                    onInteraction = { interactionTick++ },
                    onScrubStart = { isSeekBarDragging = true },
                    onScrubChange = { targetMs, _ ->
                        positionMs = targetMs
                    },
                    onScrubEnd = { finalMs ->
                        isSeekBarDragging = false
                        exoPlayer.seekTo(finalMs)
                        positionMs = finalMs
                    },
                    onPrevClick = onPrevVideo,
                    onPlayPauseClick = {
                        if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                    },
                    onNextClick = onNextVideo,
                    onSpeedToggle = {
                        playbackSpeed = if (playbackSpeed >= 1.5f) 1.0f else 2.0f
                        exoPlayer.setPlaybackSpeed(playbackSpeed)
                    },
                    onLoopToggle = {
                        isLooping = !isLooping
                        exoPlayer.repeatMode = if (isLooping) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
                    },
                    onRotateClick = onToggleOrientation,
                    onShuffleToggle = onToggleShuffle,
                    onLockClick = {
                        isLocked = true
                        controlsVisible = false
                        showVideoListSheet = false
                        showQuickPanelSettings = false
                    },
                    onListClick = {
                        showVideoListSheet = !showVideoListSheet
                    },
                    onDeleteClick = {
                        showDeleteConfirm = true
                    },
                    onQuickSettingsClick = {
                        showQuickPanelSettings = true
                    },
                    onCollapseClick = {
                        controlsVisible = false
                    },
                    modifier = Modifier.offset {
                        IntOffset(
                            (panelConfig.xFraction * maxX).roundToInt(),
                            (panelConfig.yFraction * maxY).roundToInt()
                        )
                    }
                )
            }
        }

        // Requirement 12: Video List Bottom Sheet (toggled by button / swipe-up, tap outside to dismiss)
        AnimatedVisibility(
            visible = showVideoListSheet && !isLocked,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0x66000000))
                        .clickable { showVideoListSheet = false }
                )
                FolderVideoSheetContent(
                    folderName = folderName,
                    videos = videos,
                    currentVideoId = currentVideo.id,
                    thumbnailLoader = thumbnailLoader,
                    onSelectVideo = { selected ->
                        onSelectVideo(selected)
                        showVideoListSheet = false
                    },
                    onResetWatched = onResetWatched,
                    onClose = { showVideoListSheet = false },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxHeight(if (isLandscape) 0.72f else 0.56f)
                )
            }
        }

        // Quick Panel Position Settings Dialog inside Player
        if (showQuickPanelSettings && !isLocked) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x88000000))
                    .clickable { showQuickPanelSettings = false },
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFF1E293B),
                    modifier = Modifier
                        .fillMaxWidth(if (isLandscape) 0.62f else 0.92f)
                        .padding(16.dp)
                        .clickable(enabled = false) {}
                ) {
                    Column(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isLandscape) "가로 모드 조작부 위치" else "세로 모드 조작부 위치",
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(onClick = { showQuickPanelSettings = false }) {
                                Icon(Icons.Rounded.Close, contentDescription = "닫기", tint = Color.White)
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        PanelPositionEditor(
                            title = "현재 화면 방향에 자동 저장됩니다",
                            config = panelConfig,
                            isLandscapePreview = isLandscape,
                            onChange = { updated -> onUpdatePanelLayout(isLandscape, updated) }
                        )
                    }
                }
            }
        }

        // Requirement 10: Quick Delete confirmation dialog (triggers Scoped Storage createDeleteRequest)
        if (showDeleteConfirm) {
            AlertDialog(
                onDismissRequest = { showDeleteConfirm = false },
                title = { Text("영상 삭제") },
                text = { Text("'${currentVideo.displayName}' 영상을 기기에서 삭제할까요? 삭제 후 다음 영상으로 이동합니다.") },
                confirmButton = {
                    TextButton(onClick = {
                        showDeleteConfirm = false
                        onRequestDeleteVideo(currentVideo)
                    }) {
                        Text("삭제", color = Color(0xFFEF4444), fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteConfirm = false }) {
                        Text("취소")
                    }
                }
            )
        }

        // Requirement 6: Lock Overlay on top of everything when locked
        if (isLocked) {
            LockOverlay(
                panelAlignmentBiasX = panelConfig.xFraction,
                panelAlignmentBiasY = panelConfig.yFraction,
                onUnlock = {
                    isLocked = false
                    controlsVisible = true
                    interactionTick++
                }
            )
        }
    }
}
