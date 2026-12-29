package com.example

import android.Manifest
import android.app.PictureInPictureParams
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.HydrogenTab
import com.example.ui.HydrogenViewModel
import com.example.ui.components.GlassCapsule
import com.example.ui.components.IvoryAtmosphereBackground
import com.example.ui.components.MagneticDock
import com.example.ui.components.MagneticNavRail
import com.example.ui.components.MiniPlayerGlassCapsule
import com.example.ui.components.OpeningAnimationOverlay
import com.example.ui.components.bassReactiveEdgeLighting
import com.example.ui.components.rememberReducedMotion
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MetadataEditDialog
import com.example.ui.screens.MusicScreen
import com.example.ui.screens.SettingsSheet
import com.example.ui.screens.VideoScreen
import com.example.ui.theme.HydrogenTheme
import com.example.ui.theme.LocalHydrogenPalette
import kotlin.math.abs

class MainActivity : ComponentActivity() {

    private val hydrogenViewModel: HydrogenViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        setContent {
            val state by hydrogenViewModel.uiState.collectAsStateWithLifecycle()
            HydrogenTheme(
                themeMode = state.settings.appThemeMode,
                themeAccent = state.settings.accentTheme
            ) {
                HydrogenApp(
                    viewModel = hydrogenViewModel,
                    onEnterPip = ::enterVideoPiP
                )
            }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        val state = hydrogenViewModel.uiState.value
        if (state.currentTab == HydrogenTab.VIDEO &&
            state.activeMedia?.isVideo == true &&
            state.isPlaying &&
            !state.settings.backgroundVideoAudio
        ) {
            enterVideoPiP()
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        hydrogenViewModel.setInPipMode(isInPictureInPictureMode)
    }

    private fun enterVideoPiP() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                val params = PictureInPictureParams.Builder()
                    .setAspectRatio(Rational(16, 9))
                    .build()
                enterPictureInPictureMode(params)
            }
        }
    }
}

private fun requiredMediaPermissions(): Array<String> = when {
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> arrayOf(
        Manifest.permission.READ_MEDIA_AUDIO,
        Manifest.permission.READ_MEDIA_VIDEO,
        Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
    )
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> arrayOf(
        Manifest.permission.READ_MEDIA_AUDIO,
        Manifest.permission.READ_MEDIA_VIDEO
    )
    else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
}

private data class MediaPermissionSnapshot(
    val hasAudio: Boolean,
    val hasVideo: Boolean,
    val hasPartialVisual: Boolean
)

private fun checkMediaPermissions(context: Context): MediaPermissionSnapshot = when {
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> {
        val audio = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_MEDIA_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        val video = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_MEDIA_VIDEO
        ) == PackageManager.PERMISSION_GRANTED
        val partial = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
        ) == PackageManager.PERMISSION_GRANTED
        MediaPermissionSnapshot(audio, video, partial && !video)
    }
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
        val audio = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_MEDIA_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        val video = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_MEDIA_VIDEO
        ) == PackageManager.PERMISSION_GRANTED
        MediaPermissionSnapshot(audio, video, false)
    }
    else -> {
        val legacy = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_EXTERNAL_STORAGE
        ) == PackageManager.PERMISSION_GRANTED
        MediaPermissionSnapshot(legacy, legacy, false)
    }
}

@Composable
fun HydrogenApp(
    viewModel: HydrogenViewModel,
    onEnterPip: () -> Unit = {}
) {
    val context = LocalContext.current
    val view = LocalView.current
    val palette = LocalHydrogenPalette.current
    val reducedMotion = rememberReducedMotion()
    val activity = context as? ComponentActivity
    val lifecycleOwner = LocalLifecycleOwner.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val player by viewModel.playerReady.collectAsStateWithLifecycle()

    var askedNotificationOnce by remember { mutableStateOf(false) }
    var askedMediaPermissionOnce by remember { mutableStateOf(false) }
    var permanentlyDenied by remember { mutableStateOf(false) }

    val mediaPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        val snap = checkMediaPermissions(context)
        val any = snap.hasAudio || snap.hasVideo || snap.hasPartialVisual
        viewModel.updateMediaPermissionsAndScan(
            hasAudio = snap.hasAudio,
            hasVideo = snap.hasVideo,
            hasPartialVisual = snap.hasPartialVisual,
            forceScan = any
        )
        if (!any && activity != null) {
            val perms = requiredMediaPermissions()
            permanentlyDenied = perms.none { perm ->
                ActivityCompat.shouldShowRequestPermissionRationale(activity, perm)
            }
        } else {
            permanentlyDenied = false
        }
    }

    val lrcPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.loadLyricsFromUri(uri)
        }
    }

    val subtitlePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.attachExternalSubtitle(uri)
        }
    }

    val coverPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.setPendingMetadataCover(uri)
        }
    }

    val coverPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.setPendingMetadataCover(uri)
        }
    }

    val requestMediaPermissions: () -> Unit = {
        mediaPermissionLauncher.launch(requiredMediaPermissions())
    }

    val openAppSettings: () -> Unit = {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    // Automatically check permissions & scan local device when opening completes.
    LaunchedEffect(state.hasPlayedOpening) {
        if (state.hasPlayedOpening) {
            val snap = checkMediaPermissions(context)
            if (snap.hasAudio || snap.hasVideo || snap.hasPartialVisual) {
                viewModel.updateMediaPermissionsAndScan(
                    hasAudio = snap.hasAudio,
                    hasVideo = snap.hasVideo,
                    hasPartialVisual = snap.hasPartialVisual,
                    forceScan = true
                )
            } else if (!askedMediaPermissionOnce && lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                askedMediaPermissionOnce = true
                runCatching { requestMediaPermissions() }
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val snap = checkMediaPermissions(context)
                if (snap.hasAudio || snap.hasVideo || snap.hasPartialVisual) {
                    permanentlyDenied = false
                    viewModel.updateMediaPermissionsAndScan(
                        hasAudio = snap.hasAudio,
                        hasVideo = snap.hasVideo,
                        hasPartialVisual = snap.hasPartialVisual,
                        forceScan = true
                    )
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* Playback works gracefully regardless of notification grant. */ }

    LaunchedEffect(state.isPlaying) {
        if (state.isPlaying && !askedNotificationOnce && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            askedNotificationOnce = true
            runCatching { notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
        }
    }

    val isVideoPlayingNow = state.currentTab == HydrogenTab.VIDEO && state.activeMedia?.isVideo == true
    val useDarkSystemBars = palette.isDark || !state.hasPlayedOpening || isVideoPlayingNow
    LaunchedEffect(useDarkSystemBars, view) {
        activity?.window?.let { window ->
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !useDarkSystemBars
            controller.isAppearanceLightNavigationBars = !useDarkSystemBars
        }
    }

    BackHandler(enabled = state.currentTab != HydrogenTab.HOME && !isVideoPlayingNow) {
        viewModel.selectTab(HydrogenTab.HOME)
    }

    val showMiniPlayer = state.activeMedia != null &&
        !isVideoPlayingNow &&
        state.currentTab != HydrogenTab.MUSIC &&
        !state.isInPipMode

    val showChromeDock = !isVideoPlayingNow && !state.isInPipMode
    val adaptiveAccent = state.artworkAccentArgb?.let { Color(it) } ?: palette.highlight

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .bassReactiveEdgeLighting(
                energy = if (isVideoPlayingNow) 0f else state.bassEnergy,
                enabled = state.settings.edgeLightingEnabled && state.hasPlayedOpening && !state.isInPipMode,
                darkCinema = palette.isDark,
                intensityPreset = state.settings.edgeIntensity,
                accentColor = adaptiveAccent
            )
    ) {
        val isExpanded = maxWidth >= 840.dp
        val contentBottomPadding = when {
            isExpanded -> 40.dp
            showMiniPlayer -> 182.dp
            else -> 114.dp
        }

        if (!isVideoPlayingNow) {
            IvoryAtmosphereBackground(
                ambientTint = adaptiveAccent.copy(
                    alpha = (if (palette.isDark) 0.14f else 0.18f) + (state.bassEnergy * 0.16f).coerceAtMost(0.20f)
                )
            )
        }

        Row(modifier = Modifier.fillMaxSize()) {
            if (isExpanded && showChromeDock) {
                MagneticNavRail(
                    selectedTab = state.currentTab,
                    onSelectTab = viewModel::selectTab
                )
            }

            Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                AnimatedContent(
                    targetState = state.currentTab,
                    transitionSpec = {
                        if (reducedMotion) {
                            fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                        } else {
                            val forward = targetState.ordinal > initialState.ordinal
                            val silk = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
                            (slideInHorizontally(
                                animationSpec = tween(durationMillis = 320, easing = silk),
                                initialOffsetX = { w -> if (forward) w / 6 else -w / 6 }
                            ) + fadeIn(tween(240)) + scaleIn(
                                initialScale = 0.985f,
                                animationSpec = tween(320, easing = silk)
                            )) togetherWith (slideOutHorizontally(
                                animationSpec = tween(durationMillis = 260, easing = silk),
                                targetOffsetX = { w -> if (forward) -w / 10 else w / 10 }
                            ) + fadeOut(tween(180)))
                        }
                    },
                    label = "hydrogen_tab_transition"
                ) { tab ->
                    when (tab) {
                        HydrogenTab.HOME -> HomeScreen(
                            state = state,
                            onRequestPermissions = requestMediaPermissions,
                            onOpenSettings = openAppSettings,
                            onOpenAppPreferences = { viewModel.setShowSettingsSheet(true) },
                            onOpenSleepTools = {
                                viewModel.selectTab(HydrogenTab.MUSIC)
                                viewModel.setShowQueueSheet(true)
                            },
                            onRescan = { viewModel.scanDeviceMedia() },
                            onSelectTab = viewModel::selectTab,
                            onPlayMedia = { item -> viewModel.playMedia(item) },
                            onTogglePlayPause = viewModel::togglePlayPause,
                            onToggleShowAll = viewModel::toggleShowAllHome,
                            onSearchChange = viewModel::updateHomeSearch,
                            permissionPermanentlyDenied = permanentlyDenied,
                            contentBottomPadding = contentBottomPadding
                        )

                        HydrogenTab.MUSIC -> MusicScreen(
                            state = state,
                            onRequestPermissions = requestMediaPermissions,
                            onRescan = {
                                viewModel.scanDeviceMedia(
                                    scanAudio = true,
                                    scanVideo = state.hasVideoPermission || state.hasPartialVisualPermission
                                )
                            },
                            onPlayMedia = { item, queue -> viewModel.playMedia(item, queue) },
                            onPlayNext = viewModel::playNext,
                            onTogglePlayPause = viewModel::togglePlayPause,
                            onSeek = viewModel::seekTo,
                            onSkipNext = viewModel::skipNext,
                            onSkipPrevious = viewModel::skipPrevious,
                            onToggleShuffle = viewModel::toggleShuffle,
                            onCycleRepeat = viewModel::cycleRepeatMode,
                            onToggleFavorite = viewModel::toggleFavorite,
                            onToggleEdgeLighting = viewModel::toggleEdgeLighting,
                            onSetMusicSpeed = { spd -> viewModel.setPlaybackSpeedForType(isVideo = false, speed = spd) },
                            onSetSleepTimer = viewModel::setSleepTimer,
                            onSetEqPreset = viewModel::setEqPreset,
                            onSetBandLevel = viewModel::setCustomEqBand,
                            onSetBassBoost = viewModel::setBassBoostStrength,
                            onSetLoudnessGain = viewModel::setLoudnessGainMb,
                            onToggleSkipSilence = viewModel::toggleSkipSilence,
                            onToggleLyricsInline = viewModel::toggleLyricsInline,
                            onAdjustLyricsOffset = viewModel::adjustLyricsOffset,
                            onResetLyricsOffset = viewModel::resetLyricsOffset,
                            onSetLyricsTextSize = viewModel::setLyricsTextSize,
                            onPickLrcFile = { runCatching { lrcPickerLauncher.launch(arrayOf("text/*", "application/octet-stream")) } },
                            onToggleAbLoop = viewModel::toggleAbLoopPoint,
                            onClearAbLoop = viewModel::clearAbLoop,
                            onMoveQueueItem = viewModel::moveQueueItem,
                            onRemoveFromQueue = viewModel::removeFromQueue,
                            onClearQueue = viewModel::clearQueue,
                            onSaveQueueAsPlaylist = viewModel::saveQueueAsPlaylist,
                            onSearchChange = viewModel::updateMusicSearch,
                            onBrowseModeChange = viewModel::setMusicBrowseMode,
                            onSelectGroup = viewModel::selectMusicGroup,
                            onSelectPlaylist = viewModel::selectActivePlaylist,
                            onCreatePlaylist = viewModel::createPlaylist,
                            onRenamePlaylist = viewModel::renamePlaylist,
                            onDeletePlaylist = viewModel::deletePlaylist,
                            onAddTrackToPlaylist = viewModel::addTrackToPlaylist,
                            onRemoveTrackFromPlaylist = viewModel::removeTrackFromPlaylist,
                            onRemoveItem = viewModel::removeFromLibrary,
                            onShowLibrarySheet = viewModel::setShowMusicLibrarySheet,
                            onShowQueueSheet = viewModel::setShowQueueSheet,
                            onShowEqSheet = viewModel::setShowEqSheet,
                            onShowFullLyricsSheet = viewModel::setShowFullLyricsSheet,
                            onOpenSettings = { viewModel.setShowSettingsSheet(true) },
                            onSelectSmartPlaylist = viewModel::selectSmartPlaylist,
                            onEditMetadata = viewModel::openMetadataEditor,
                            onSetSleepFadeOutSec = viewModel::setSleepFadeOutSec,
                            contentBottomPadding = contentBottomPadding
                        )

                        HydrogenTab.VIDEO -> VideoScreen(
                            state = state,
                            player = player,
                            onRequestPermissions = requestMediaPermissions,
                            onRescan = {
                                viewModel.scanDeviceMedia(
                                    scanAudio = state.hasAudioPermission,
                                    scanVideo = true
                                )
                            },
                            onPlayVideo = { item, queue -> viewModel.playMedia(item, queue) },
                            onTogglePlayPause = viewModel::togglePlayPause,
                            onSeek = viewModel::seekTo,
                            onSeekBy = viewModel::seekBy,
                            onToggleFavorite = viewModel::toggleFavorite,
                            onToggleEdgeLighting = viewModel::toggleEdgeLighting,
                            onToggleAspectMode = viewModel::toggleVideoAspectMode,
                            onSetFullscreen = viewModel::setVideoFullscreen,
                            onEnterPip = onEnterPip,
                            onCycleVideoSpeed = {
                                val options = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
                                val idx = options.indexOfFirst {
                                    abs(it - state.settings.videoPlaybackSpeed) < 0.01f
                                }
                                val next = options[(idx + 1) % options.size]
                                viewModel.setPlaybackSpeedForType(isVideo = true, speed = next)
                            },
                            onShowTracksSheet = viewModel::setShowTracksSheet,
                            onSelectTrack = viewModel::selectTrack,
                            onDisableSubtitles = viewModel::disableSubtitles,
                            onPickSubtitleFile = {
                                runCatching {
                                    subtitlePickerLauncher.launch(arrayOf("application/x-subrip", "text/vtt", "text/*", "application/octet-stream"))
                                }
                            },
                            onCloseVideo = viewModel::closeVideoPlaybackToLibrary,
                            onSearchChange = viewModel::updateVideoSearch,
                            onBrowseModeChange = viewModel::setVideoBrowseMode,
                            onSelectFolder = viewModel::selectVideoFolder,
                            onRemoveItem = viewModel::removeFromLibrary,
                            onSkipNextVideo = viewModel::skipNext,
                            onSkipPreviousVideo = viewModel::skipPrevious,
                            onCycleOrientationLock = viewModel::cycleOrientationLock,
                            onHoldSpeedBoost = viewModel::setHoldSpeedBoost,
                            onToggleAutoPlayNext = viewModel::toggleAutoPlayNextVideo,
                            onToggleBackgroundAudio = viewModel::toggleBackgroundVideoAudio,
                            onSetSubtitleSize = viewModel::setSubtitleSize,
                            onSetSubtitleBgOpacity = viewModel::setSubtitleBgOpacity,
                            onAdjustSubtitleOffset = viewModel::adjustSubtitleOffset,
                            onResetSubtitleOffset = viewModel::resetSubtitleOffset,
                            onSetLoudnessGain = viewModel::setLoudnessGainMb,
                            onEditMetadata = viewModel::openMetadataEditor,
                            contentBottomPadding = contentBottomPadding
                        )
                    }
                }

                // Floating Mini-Player Glass Capsule + Magnetic Dock (compact & medium widths)
                if (showChromeDock && !isExpanded) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AnimatedVisibility(
                            visible = showMiniPlayer,
                            enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
                            exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut()
                        ) {
                            state.activeMedia?.let { active ->
                                MiniPlayerGlassCapsule(
                                    media = active,
                                    isPlaying = state.isPlaying,
                                    progress = state.currentProgress,
                                    bassEnergy = state.bassEnergy,
                                    onOpen = viewModel::openActiveMediaPlayer,
                                    onTogglePlay = viewModel::togglePlayPause,
                                    onNext = viewModel::skipNext
                                )
                            }
                        }
                        MagneticDock(
                            selectedTab = state.currentTab,
                            onSelectTab = viewModel::selectTab
                        )
                    }
                } else if (showMiniPlayer && isExpanded) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = 20.dp)
                    ) {
                        state.activeMedia?.let { active ->
                            MiniPlayerGlassCapsule(
                                media = active,
                                isPlaying = state.isPlaying,
                                progress = state.currentProgress,
                                bassEnergy = state.bassEnergy,
                                onOpen = viewModel::openActiveMediaPlayer,
                                onTogglePlay = viewModel::togglePlayPause,
                                onNext = viewModel::skipNext
                            )
                        }
                    }
                }

                // Subtle transient status pill
                androidx.compose.animation.AnimatedVisibility(
                    visible = state.statusNotice != null && state.errorMessage == null && !state.isInPipMode,
                    enter = fadeIn() + slideInVertically(initialOffsetY = { -it }),
                    exit = fadeOut() + slideOutVertically(targetOffsetY = { -it }),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 60.dp, start = 20.dp, end = 20.dp)
                ) {
                    GlassCapsule(shape = RoundedCornerShape(50), elevation = 10.dp) {
                        Text(
                            text = state.statusNotice.orEmpty(),
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.ink,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                        )
                    }
                }

                // Frosted error recovery capsule
                androidx.compose.animation.AnimatedVisibility(
                    visible = state.errorMessage != null && !state.isInPipMode,
                    enter = fadeIn() + slideInVertically(initialOffsetY = { -it }),
                    exit = fadeOut() + slideOutVertically(targetOffsetY = { -it }),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 64.dp, start = 20.dp, end = 20.dp)
                ) {
                    GlassCapsule(
                        modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        elevation = 14.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = state.errorMessage.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.ink,
                                modifier = Modifier.weight(1f)
                            )
                            state.errorItem?.let { broken ->
                                TextButton(onClick = { viewModel.removeFromLibrary(broken) }) {
                                    Text(
                                        text = stringResource(R.string.remove),
                                        color = palette.deepAccent
                                    )
                                }
                            }
                            TextButton(onClick = viewModel::dismissError) {
                                Text(
                                    text = stringResource(R.string.dismiss),
                                    color = palette.inkSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        if (state.showSettingsSheet) {
            SettingsSheet(
                state = state,
                onDismiss = { viewModel.setShowSettingsSheet(false) },
                onSetThemeMode = viewModel::setThemeMode,
                onSetThemeAccent = viewModel::setThemeAccent,
                onSetAppIconStyle = viewModel::setAppIconStyle,
                onReplayOpening = viewModel::replayOpeningAnimation,
                onToggleEdgeLighting = viewModel::toggleEdgeLighting,
                onSetEdgeLightIntensity = viewModel::setEdgeLightIntensity,
                onSetEqPreset = viewModel::setEqPreset,
                onSetHomeSortMode = viewModel::setHomeSortMode,
                onSetHomeLimitCount = viewModel::setHomeLimitCount,
                onSetMinAudioDurationMs = viewModel::setMinAudioDurationMs,
                onToggleExcludedFolder = viewModel::toggleExcludedFolder,
                onSetCrossfadeMs = viewModel::setCrossfadeMs,
                onSetDoubleTapSeekSec = viewModel::setDoubleTapSeekSec,
                onToggleResumeVideo = viewModel::toggleResumeVideoEnabled,
                onToggleAutoPlayNextVideo = viewModel::toggleAutoPlayNextVideo,
                onToggleBackgroundVideoAudio = viewModel::toggleBackgroundVideoAudio,
                onToggleSkipSilence = viewModel::toggleSkipSilence,
                onSetSleepFadeOutSec = viewModel::setSleepFadeOutSec
            )
        }

        state.editingMetadataItem?.let { editing ->
            MetadataEditDialog(
                item = editing,
                pendingCoverUri = state.pendingMetadataCoverUri,
                onPickCover = {
                    runCatching {
                        coverPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                },
                onDismiss = viewModel::dismissMetadataEditor,
                onSave = viewModel::saveMetadataEdits
            )
        }

        // One-time choreographed Hydrogen opening animation overlay (also replayable from Settings)
        if (!state.hasPlayedOpening && !state.isInPipMode) {
            OpeningAnimationOverlay(
                onFinished = viewModel::markOpeningPlayed,
                iconStyle = state.settings.iconStyle
            )
        }
    }
}
