package com.localvideo.player

import android.Manifest
import android.app.Activity
import android.app.RecoverableSecurityException
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.localvideo.player.data.model.PlayerSettings
import com.localvideo.player.data.model.VideoFolder
import com.localvideo.player.data.model.VideoItem
import com.localvideo.player.ui.screens.FolderListScreen
import com.localvideo.player.ui.screens.PlayerScreen
import com.localvideo.player.ui.screens.SettingsScreen
import com.localvideo.player.ui.screens.VideoListScreen
import com.localvideo.player.ui.theme.LocalVideoPlayerTheme
import kotlinx.coroutines.launch
import kotlin.random.Random

private sealed interface AppScreen {
    data object Folders : AppScreen
    data class Videos(val folderId: Long) : AppScreen
    data class Player(val folderId: Long, val videoId: Long) : AppScreen
    data object Settings : AppScreen
}

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Enforce strict manual rotation: start in portrait, never follow sensor
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        enableEdgeToEdge()

        val app = application as LocalVideoApp

        setContent {
            LocalVideoPlayerTheme {
                val scope = rememberCoroutineScope()
                val settings by app.settingsStore.settingsFlow.collectAsState(initial = PlayerSettings())

                var currentScreen by remember { mutableStateOf<AppScreen>(AppScreen.Folders) }
                var previousScreenBeforeSettings by remember { mutableStateOf<AppScreen>(AppScreen.Folders) }

                var folders by remember { mutableStateOf<List<VideoFolder>>(emptyList()) }
                var videosByFolder by remember { mutableStateOf<Map<Long, List<VideoItem>>>(emptyMap()) }
                var isLoading by remember { mutableStateOf(false) }
                var isShuffleEnabled by remember { mutableStateOf(false) }

                // Track video pending Scoped Storage deletion
                var pendingDeleteVideo by remember { mutableStateOf<VideoItem?>(null) }

                val requiredPermission = remember {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        Manifest.permission.READ_MEDIA_VIDEO
                    } else {
                        Manifest.permission.READ_EXTERNAL_STORAGE
                    }
                }

                var hasPermission by remember {
                    mutableStateOf(
                        ContextCompat.checkSelfPermission(this, requiredPermission) ==
                            PackageManager.PERMISSION_GRANTED
                    )
                }

                fun refreshLibrary() {
                    if (!hasPermission) return
                    scope.launch {
                        isLoading = true
                        val (loadedFolders, loadedMap) = app.mediaRepository.loadFoldersAndVideos()
                        folders = loadedFolders
                        videosByFolder = loadedMap
                        isLoading = false
                    }
                }

                fun pickNextVideo(folderId: Long, currentVideoId: Long, excludeDeletedId: Long? = null): VideoItem? {
                    val list = videosByFolder[folderId]
                        ?.filter { it.id != excludeDeletedId }
                        .orEmpty()
                    if (list.isEmpty()) return null

                    if (isShuffleEnabled) {
                        // Prefer unwatched videos first (1 full cycle without duplicates)
                        val unwatched = list.filter { !it.isWatchedInCycle && it.id != currentVideoId }
                        if (unwatched.isNotEmpty()) {
                            return unwatched[Random.nextInt(unwatched.size)]
                        }
                        val fallbackUnwatched = list.filter { !it.isWatchedInCycle }
                        if (fallbackUnwatched.isNotEmpty()) {
                            return fallbackUnwatched.first()
                        }
                        // All videos watched in current cycle -> notify and pick another random
                        val others = list.filter { it.id != currentVideoId }
                        return if (others.isNotEmpty()) others[Random.nextInt(others.size)] else list.first()
                    } else {
                        val idx = list.indexOfFirst { it.id == currentVideoId }
                        return if (idx in list.indices) list[(idx + 1) % list.size] else list.first()
                    }
                }

                fun pickPrevVideo(folderId: Long, currentVideoId: Long): VideoItem? {
                    val list = videosByFolder[folderId].orEmpty()
                    if (list.isEmpty()) return null
                    val idx = list.indexOfFirst { it.id == currentVideoId }
                    return if (idx in list.indices) {
                        list[(idx - 1 + list.size) % list.size]
                    } else {
                        list.first()
                    }
                }

                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { granted ->
                    hasPermission = granted
                    if (granted) refreshLibrary()
                }

                val deleteLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.StartIntentSenderForResult()
                ) { result ->
                    val deleted = pendingDeleteVideo
                    pendingDeleteVideo = null
                    if (result.resultCode == Activity.RESULT_OK && deleted != null) {
                        app.thumbnailLoader.evict(deleted.id)
                        val next = pickNextVideo(deleted.folderId, deleted.id, excludeDeletedId = deleted.id)
                        scope.launch {
                            app.mediaRepository.removeDeletedVideoRecords(deleted.id)
                            val (loadedFolders, loadedMap) = app.mediaRepository.loadFoldersAndVideos()
                            folders = loadedFolders
                            videosByFolder = loadedMap
                            Toast.makeText(this@MainActivity, "영상을 삭제했습니다.", Toast.LENGTH_SHORT).show()
                            currentScreen = if (next != null) {
                                AppScreen.Player(deleted.folderId, next.id)
                            } else {
                                AppScreen.Folders
                            }
                        }
                    }
                }

                fun requestDelete(video: VideoItem) {
                    pendingDeleteVideo = video
                    try {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            val pendingIntent = MediaStore.createDeleteRequest(
                                contentResolver,
                                listOf(video.uri)
                            )
                            deleteLauncher.launch(
                                IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                            )
                        } else if (Build.VERSION.SDK_INT == Build.VERSION_CODES.Q) {
                            try {
                                contentResolver.delete(video.uri, null, null)
                                pendingDeleteVideo = null
                                app.thumbnailLoader.evict(video.id)
                                val next = pickNextVideo(video.folderId, video.id, excludeDeletedId = video.id)
                                scope.launch {
                                    app.mediaRepository.removeDeletedVideoRecords(video.id)
                                    val (f, m) = app.mediaRepository.loadFoldersAndVideos()
                                    folders = f
                                    videosByFolder = m
                                    currentScreen = if (next != null) AppScreen.Player(video.folderId, next.id) else AppScreen.Folders
                                }
                            } catch (rse: RecoverableSecurityException) {
                                deleteLauncher.launch(
                                    IntentSenderRequest.Builder(rse.userAction.actionIntent.intentSender).build()
                                )
                            }
                        } else {
                            contentResolver.delete(video.uri, null, null)
                            pendingDeleteVideo = null
                            app.thumbnailLoader.evict(video.id)
                            val next = pickNextVideo(video.folderId, video.id, excludeDeletedId = video.id)
                            scope.launch {
                                app.mediaRepository.removeDeletedVideoRecords(video.id)
                                val (f, m) = app.mediaRepository.loadFoldersAndVideos()
                                folders = f
                                videosByFolder = m
                                currentScreen = if (next != null) AppScreen.Player(video.folderId, next.id) else AppScreen.Folders
                            }
                        }
                    } catch (e: Exception) {
                        pendingDeleteVideo = null
                        Toast.makeText(this@MainActivity, "삭제 요청 실패: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                }

                // Hide system bars during video playback for immersive viewing
                LaunchedEffect(currentScreen) {
                    val controller = WindowCompat.getInsetsController(window, window.decorView)
                    if (currentScreen is AppScreen.Player) {
                        controller.systemBarsBehavior =
                            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                        controller.hide(WindowInsetsCompat.Type.systemBars())
                    } else {
                        controller.show(WindowInsetsCompat.Type.systemBars())
                    }
                }

                LaunchedEffect(hasPermission) {
                    if (hasPermission) {
                        refreshLibrary()
                    }
                }

                when (val screen = currentScreen) {
                    is AppScreen.Folders -> {
                        FolderListScreen(
                            folders = folders,
                            hasPermission = hasPermission,
                            isLoading = isLoading,
                            thumbnailLoader = app.thumbnailLoader,
                            onRequestPermission = { permissionLauncher.launch(requiredPermission) },
                            onRefresh = { refreshLibrary() },
                            onFolderClick = { folder -> currentScreen = AppScreen.Videos(folder.id) },
                            onOpenSettings = {
                                previousScreenBeforeSettings = currentScreen
                                currentScreen = AppScreen.Settings
                            }
                        )
                    }

                    is AppScreen.Videos -> {
                        val folder = folders.firstOrNull { it.id == screen.folderId }
                        val list = videosByFolder[screen.folderId].orEmpty()
                        if (folder == null) {
                            currentScreen = AppScreen.Folders
                        } else {
                            VideoListScreen(
                                folder = folder,
                                videos = list,
                                thumbnailLoader = app.thumbnailLoader,
                                onBack = {
                                    requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                                    currentScreen = AppScreen.Folders
                                },
                                onResetWatched = {
                                    scope.launch {
                                        app.mediaRepository.resetFolderWatched(folder.id)
                                        refreshLibrary()
                                        Toast.makeText(this@MainActivity, "시청 기록을 초기화했습니다.", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onPlayShuffle = {
                                    isShuffleEnabled = true
                                    val unwatched = list.filter { !it.isWatchedInCycle }
                                    val target = if (unwatched.isNotEmpty()) {
                                        unwatched[Random.nextInt(unwatched.size)]
                                    } else {
                                        list[Random.nextInt(list.size)]
                                    }
                                    currentScreen = AppScreen.Player(folder.id, target.id)
                                },
                                onVideoClick = { video ->
                                    currentScreen = AppScreen.Player(folder.id, video.id)
                                }
                            )
                        }
                    }

                    is AppScreen.Player -> {
                        val folder = folders.firstOrNull { it.id == screen.folderId }
                        val list = videosByFolder[screen.folderId].orEmpty()
                        val video = list.firstOrNull { it.id == screen.videoId } ?: list.firstOrNull()
                        if (folder == null || video == null) {
                            currentScreen = AppScreen.Folders
                        } else {
                            PlayerScreen(
                                folderName = folder.name,
                                videos = list,
                                currentVideo = video,
                                isShuffleEnabled = isShuffleEnabled,
                                settings = settings,
                                repository = app.mediaRepository,
                                thumbnailLoader = app.thumbnailLoader,
                                onBack = {
                                    requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                                    refreshLibrary()
                                    currentScreen = AppScreen.Videos(folder.id)
                                },
                                onSelectVideo = { selected ->
                                    currentScreen = AppScreen.Player(folder.id, selected.id)
                                },
                                onToggleShuffle = {
                                    isShuffleEnabled = !isShuffleEnabled
                                    Toast.makeText(
                                        this@MainActivity,
                                        if (isShuffleEnabled) "일순 랜덤 재생 켜짐" else "순차 재생 모드",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                onNextVideo = {
                                    pickNextVideo(folder.id, video.id)?.let { next ->
                                        currentScreen = AppScreen.Player(folder.id, next.id)
                                    }
                                },
                                onPrevVideo = {
                                    pickPrevVideo(folder.id, video.id)?.let { prev ->
                                        currentScreen = AppScreen.Player(folder.id, prev.id)
                                    }
                                },
                                onToggleOrientation = {
                                    val isCurrentlyLandscape =
                                        resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
                                    requestedOrientation = if (isCurrentlyLandscape) {
                                        ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                                    } else {
                                        ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                                    }
                                },
                                onResetWatched = {
                                    scope.launch {
                                        app.mediaRepository.resetFolderWatched(folder.id)
                                        refreshLibrary()
                                        Toast.makeText(this@MainActivity, "시청 기록을 초기화했습니다.", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onRequestDeleteVideo = { toDelete -> requestDelete(toDelete) },
                                onVideoMarkedWatched = { refreshLibrary() },
                                onOpenSettings = {
                                    previousScreenBeforeSettings = currentScreen
                                    currentScreen = AppScreen.Settings
                                },
                                onUpdatePanelLayout = { isLandscape, config ->
                                    scope.launch {
                                        app.settingsStore.setPanelLayout(isLandscape, config)
                                    }
                                }
                            )
                        }
                    }

                    is AppScreen.Settings -> {
                        SettingsScreen(
                            settings = settings,
                            onBack = { currentScreen = previousScreenBeforeSettings },
                            onSensitivityChange = { value ->
                                scope.launch { app.settingsStore.setDragScrubSensitivity(value) }
                            },
                            onAutoHideChange = { seconds ->
                                scope.launch { app.settingsStore.setAutoHideSeconds(seconds) }
                            },
                            onPortraitListDefaultChange = { visible ->
                                scope.launch { app.settingsStore.setPortraitListDefaultVisible(visible) }
                            },
                            onPortraitPanelChange = { config ->
                                scope.launch { app.settingsStore.setPanelLayout(false, config) }
                            },
                            onLandscapePanelChange = { config ->
                                scope.launch { app.settingsStore.setPanelLayout(true, config) }
                            }
                        )
                    }
                }
            }
        }
    }
}
