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
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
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
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import com.example.data.HydrogenTab
import com.example.ui.HydrogenViewModel
import com.example.ui.components.GlassCapsule
import com.example.ui.components.InnerEdgeBassVisualizer
import com.example.ui.components.IvoryAtmosphereBackground
import com.example.ui.components.LoopModeSheet
import com.example.ui.components.MagneticDock
import com.example.ui.components.MagneticNavRail
import com.example.ui.components.MiniPlayerGlassCapsule
import com.example.ui.components.OpeningAnimationOverlay
import com.example.ui.components.rememberReducedMotion
import com.example.ui.screens.BookmarksSheet
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ListeningInsightsSheet
import com.example.ui.screens.MetadataEditDialog
import com.example.ui.screens.MusicScreen
import com.example.ui.screens.SettingsSheet
import com.example.ui.screens.StudioToolsSheet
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
        if (savedInstanceState == null) {
            handleIncomingIntent(intent)
        }
        setContent {
            val themeConfig by remember {
                hydrogenViewModel.uiState
                    .map {
                        listOf(
                            it.settings.appThemeMode,
                            it.settings.accentTheme,
                            it.settings.hapticsEnabled,
                            it.artworkAccentArgb,
                            it.settings.customAccentArgb,
                            it.settings.matchAlbumArtColor,
                            it.settings.litePerformanceMode
                        )
                    }
                    .distinctUntilChanged()
            }.collectAsStateWithLifecycle(
                initialValue = with(hydrogenViewModel.uiState.value) {
                    listOf(
                        settings.appThemeMode,
                        settings.accentTheme,
                        settings.hapticsEnabled,
                        artworkAccentArgb,
                        settings.customAccentArgb,
                        settings.matchAlbumArtColor,
                        settings.litePerformanceMode
                    )
                }
            )
            HydrogenTheme(
                themeMode = themeConfig[0] as com.example.data.AppThemeMode,
                themeAccent = themeConfig[1] as com.example.data.ThemeAccent,
                hapticsEnabled = themeConfig[2] as Boolean,
                dynamicAccentArgb = themeConfig[3] as Int?,
                customAccentArgb = themeConfig[4] as Int?,
                matchAlbumArt = themeConfig[5] as Boolean,
                litePerformanceMode = themeConfig[6] as Boolean
            ) {
                HydrogenApp(
                    viewModel = hydrogenViewModel,
                    onEnterPip = ::enterVideoPiP
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.action == Intent.ACTION_VIEW && intent.data != null) {
            hydrogenViewModel.handleExternalMediaIntent(intent.data!!, intent.type)
        } else {
            hydrogenViewModel.handleShortcutAction(intent.action)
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

    val importAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importAudioFiles(uris)
        }
    }

    val importM3uLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importPlaylistM3uFromUri(uri)
        }
    }

    val exportM3uLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("audio/x-mpegurl")
    ) { uri ->
        if (uri != null) {
            viewModel.exportPlaylistM3uToUri(uri)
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

    DisposableEffect(lifecycleOwner, state.hasPlayedOpening) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && state.hasPlayedOpening) {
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
        modifier = Modifier.fillMaxSize()
    ) {
        val density = LocalDensity.current
        val isExpanded = maxWidth >= 840.dp
        val navBarInsetDp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        var measuredBottomChromePx by remember { mutableIntStateOf(0) }
        val measuredBottomChromeDp = with(density) { measuredBottomChromePx.toDp() }
        // Exact clearance matching live measured dock + mini-player + system nav bar (+ 24.dp breathing buffer)
        val fallbackBottomDp = when {
            isExpanded && showMiniPlayer -> 116.dp + navBarInsetDp
            isExpanded -> 40.dp + navBarInsetDp
            showMiniPlayer -> 196.dp + navBarInsetDp
            else -> 112.dp + navBarInsetDp
        }
        val contentBottomPadding = when {
            isExpanded && !showMiniPlayer -> 40.dp + navBarInsetDp
            !showChromeDock && !showMiniPlayer -> 28.dp + navBarInsetDp
            measuredBottomChromePx > 0 -> maxOf(measuredBottomChromeDp + 24.dp, fallbackBottomDp)
            else -> fallbackBottomDp
        }

        if (!isVideoPlayingNow) {
            IvoryAtmosphereBackground(
                ambientTint = palette.highlight.copy(
                    alpha = if (palette.isDark) 0.14f else 0.18f
                ),
                secondaryTint = if (state.artworkAccentArgb != null && state.settings.albumArtHaloEnabled) {
                    adaptiveAccent.copy(alpha = if (palette.isDark) 0.14f else 0.10f)
                } else {
                    null
                },
                isPlaying = state.isPlaying,
                bassEnergyFlow = viewModel.bassEnergyFlow
            )
        }

        // Horizon Dual-Pulse sits behind ALL screens, buttons, mini-player, and dock so controls float above it
        if (state.hasPlayedOpening && !state.isInPipMode) {
            InnerEdgeBassVisualizer(
                energy = state.bassEnergy,
                enabled = state.settings.edgeLightingEnabled,
                intensityPreset = state.settings.edgeIntensity,
                isPlaying = state.isPlaying,
                colorMode = state.settings.visualizerColor,
                energyFlow = viewModel.bassEnergyFlow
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
                            val silk = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
                            val enteringMusic = targetState == HydrogenTab.MUSIC && initialState != HydrogenTab.MUSIC
                            val leavingMusic = initialState == HydrogenTab.MUSIC && targetState != HydrogenTab.MUSIC
                            when {
                                // Expanding lift-and-scale morph from Mini-Player into full Now Playing screen
                                enteringMusic -> (slideInVertically(
                                    animationSpec = tween(durationMillis = 380, easing = silk),
                                    initialOffsetY = { h -> h / 3 }
                                ) + scaleIn(
                                    initialScale = 0.84f,
                                    animationSpec = tween(380, easing = silk)
                                ) + fadeIn(tween(240))) togetherWith (fadeOut(tween(200)) + scaleOut(
                                    targetScale = 0.94f,
                                    animationSpec = tween(260, easing = silk)
                                ))
                                // Soft shrink-back down toward the dock when exiting Now Playing
                                leavingMusic -> (fadeIn(tween(240)) + scaleIn(
                                    initialScale = 0.94f,
                                    animationSpec = tween(320, easing = silk)
                                )) togetherWith (slideOutVertically(
                                    animationSpec = tween(durationMillis = 300, easing = silk),
                                    targetOffsetY = { h -> h / 3 }
                                ) + scaleOut(
                                    targetScale = 0.85f,
                                    animationSpec = tween(300, easing = silk)
                                ) + fadeOut(tween(200)))
                                else -> {
                                    val forward = targetState.ordinal > initialState.ordinal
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
                            }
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
                            onOpenInsights = { viewModel.setShowInsightsSheet(true) },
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
                            contentBottomPadding = contentBottomPadding,
                            positionFlow = viewModel.positionFlow,
                            bassEnergyFlow = viewModel.bassEnergyFlow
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
                            onOpenLoopSheet = { viewModel.setShowLoopSheet(true) },
                            onAddTrackToLoop = viewModel::addTrackToLoop,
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
                            onSelectSmartPlaylist = viewModel::selectSmartPlaylist,
                            onEditMetadata = viewModel::openMetadataEditor,
                            onOpenStudioTools = viewModel::openStudioTools,
                            onSetSleepFadeOutSec = viewModel::setSleepFadeOutSec,
                            onImportAudio = {
                                runCatching {
                                    importAudioLauncher.launch(arrayOf("audio/*"))
                                }
                            },
                            onMusicSortChange = viewModel::setMusicSortMode,
                            onAddTracksToPlaylist = viewModel::addTracksToPlaylist,
                            onRemoveItems = viewModel::removeTracksFromLibrary,
                            onSetReverbPreset = viewModel::setReverbPreset,
                            onSetAudioBalance = viewModel::setAudioBalance,
                            onShowBookmarksSheet = viewModel::setShowBookmarksSheet,
                            onShareLyricCard = viewModel::shareLyricQuote,
                            onExportPlaylistM3u = {
                                val suggested = viewModel.buildActivePlaylistM3u()?.first ?: "playlist.m3u"
                                runCatching { exportM3uLauncher.launch(suggested) }
                            },
                            onImportPlaylistM3u = {
                                runCatching {
                                    importM3uLauncher.launch(arrayOf("audio/x-mpegurl", "audio/mpegurl", "application/vnd.apple.mpegurl", "text/*", "application/octet-stream"))
                                }
                            },
                            contentBottomPadding = contentBottomPadding,
                            positionFlow = viewModel.positionFlow,
                            bassEnergyFlow = viewModel.bassEnergyFlow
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
                            onOpenStudioTools = viewModel::openStudioTools,
                            onVideoSortChange = viewModel::setVideoSortMode,
                            onShowBookmarksSheet = viewModel::setShowBookmarksSheet,
                            contentBottomPadding = contentBottomPadding,
                            positionFlow = viewModel.positionFlow,
                            bassEnergyFlow = viewModel.bassEnergyFlow
                        )
                    }
                }

                // Floating Mini-Player Glass Capsule + Magnetic Dock (compact & medium widths)
                if (showChromeDock && !isExpanded) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .onSizeChanged { sz -> measuredBottomChromePx = sz.height },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AnimatedVisibility(
                            visible = showMiniPlayer,
                            enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
                            exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut()
                        ) {
                            state.activeMedia?.let { active ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    MiniPlayerGlassCapsule(
                                        media = active,
                                        isPlaying = state.isPlaying,
                                        progress = state.currentProgress,
                                        bassEnergy = state.bassEnergy,
                                        onOpen = viewModel::openActiveMediaPlayer,
                                        onTogglePlay = viewModel::togglePlayPause,
                                        onNext = viewModel::skipNext,
                                        onPrevious = viewModel::skipPrevious,
                                        onDismiss = viewModel::dismissMiniPlayer,
                                        positionFlow = viewModel.positionFlow,
                                        durationMs = state.durationMs.coerceAtLeast(active.durationMs),
                                        bassEnergyFlow = viewModel.bassEnergyFlow
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                }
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
                            .onSizeChanged { sz -> measuredBottomChromePx = sz.height + with(density) { 20.dp.roundToPx() } }
                    ) {
                        state.activeMedia?.let { active ->
                            MiniPlayerGlassCapsule(
                                media = active,
                                isPlaying = state.isPlaying,
                                progress = state.currentProgress,
                                bassEnergy = state.bassEnergy,
                                onOpen = viewModel::openActiveMediaPlayer,
                                onTogglePlay = viewModel::togglePlayPause,
                                onNext = viewModel::skipNext,
                                onPrevious = viewModel::skipPrevious,
                                onDismiss = viewModel::dismissMiniPlayer,
                                positionFlow = viewModel.positionFlow,
                                durationMs = state.durationMs.coerceAtLeast(active.durationMs),
                                bassEnergyFlow = viewModel.bassEnergyFlow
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
                onSetSleepFadeOutSec = viewModel::setSleepFadeOutSec,
                onSetVisualizerColorMode = viewModel::setVisualizerColorMode,
                onToggleAutoResumeOnHeadset = viewModel::toggleAutoResumeOnHeadset,
                onToggleHaptics = viewModel::toggleHapticsEnabled,
                onToggleAlbumArtHalo = viewModel::toggleAlbumArtHaloEnabled,
                onSetCustomAccentArgb = viewModel::setCustomAccentArgb,
                onToggleMatchAlbumArtColor = viewModel::toggleMatchAlbumArtColor,
                onToggleLitePerformanceMode = viewModel::toggleLitePerformanceMode
            )
        }

        if (state.showInsightsSheet) {
            ListeningInsightsSheet(
                state = state,
                onDismiss = { viewModel.setShowInsightsSheet(false) },
                onPlayMedia = { item -> viewModel.playMedia(item) }
            )
        }

        if (state.showBookmarksSheet) {
            val active = state.activeMedia
            if (active != null) {
                val posNow by viewModel.positionFlow.collectAsStateWithLifecycle()
                BookmarksSheet(
                    title = active.title,
                    currentPositionMs = posNow.coerceAtLeast(state.positionMs),
                    bookmarks = state.activeBookmarks,
                    onDismiss = { viewModel.setShowBookmarksSheet(false) },
                    onAddBookmark = viewModel::addBookmarkAtCurrent,
                    onJumpTo = viewModel::seekTo,
                    onDelete = viewModel::deleteBookmark
                )
            }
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

        state.studioToolItem?.let { studioItem ->
            StudioToolsSheet(
                item = studioItem,
                waveform = state.studioWaveform,
                exportState = state.studioExportState,
                onDismiss = viewModel::dismissStudioTools,
                onExport = viewModel::startStudioExport,
                onCancelExport = viewModel::cancelStudioExport,
                onPlayExportedCopy = viewModel::playStudioExportedCopy
            )
        }

        if (state.showLoopSheet) {
            LoopModeSheet(
                state = state,
                onDismiss = { viewModel.setShowLoopSheet(false) },
                onSelectMode = { mode, ids, start -> viewModel.setLoopMode(mode, ids, start) },
                onSetRepeatLimit = viewModel::setLoopRepeatLimit,
                onSaveAsPlaylist = viewModel::saveLoopAsPlaylist
            )
        }

        // One-time choreographed Hydrogen opening animation overlay
        if (!state.hasPlayedOpening && !state.isInPipMode) {
            OpeningAnimationOverlay(
                onFinished = viewModel::markOpeningPlayed,
                iconStyle = state.settings.iconStyle
            )
        }
    }
}
