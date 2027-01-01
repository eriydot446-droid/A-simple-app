package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.AllInclusive
import com.example.data.LoopMode
import com.example.data.RoomReverbPreset
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.StateFlow
import com.example.R
import com.example.data.EqPreset
import com.example.data.LibrarySortMode
import com.example.data.MediaItemEntity
import com.example.data.MusicBrowseMode
import com.example.data.RepeatModeState
import com.example.data.SleepTimerOption
import com.example.data.SmartPlaylistKind
import com.example.data.SubtitleSizeOption
import com.example.ui.HydrogenUiState
import com.example.ui.components.AnimatedValueLabel
import com.example.ui.components.FavoriteBurstCapsule
import com.example.ui.components.GlassCapsule
import com.example.ui.components.GlassCapsuleButton
import com.example.ui.components.GlassIconCapsule
import com.example.ui.components.IconMotionStyle
import com.example.ui.components.LiquidPlayPauseButton
import com.example.ui.components.MediaArtwork
import com.example.ui.components.ReactiveWaveformHalo
import com.example.ui.components.WaveProgressBar
import com.example.ui.components.pressSpring
import com.example.ui.components.rememberReducedMotion
import com.example.ui.formatCountdown
import com.example.ui.theme.AlabasterCard
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.LocalHydrogenPalette
import com.example.ui.theme.TabularTimestampStyle
import kotlin.math.abs

@Composable
fun MusicScreen(
    state: HydrogenUiState,
    onRequestPermissions: () -> Unit,
    onRescan: () -> Unit,
    onPlayMedia: (MediaItemEntity, List<MediaItemEntity>?) -> Unit,
    onPlayNext: (MediaItemEntity) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: (MediaItemEntity) -> Unit,
    onToggleEdgeLighting: () -> Unit,
    onSetMusicSpeed: (Float) -> Unit,
    onSetSleepTimer: (SleepTimerOption) -> Unit,
    onSetEqPreset: (EqPreset) -> Unit,
    onSetBandLevel: (Int, Int) -> Unit,
    onSetBassBoost: (Int) -> Unit,
    onSetLoudnessGain: (Int) -> Unit,
    onToggleSkipSilence: () -> Unit,
    onToggleLyricsInline: () -> Unit,
    onAdjustLyricsOffset: (Long) -> Unit,
    onResetLyricsOffset: () -> Unit,
    onSetLyricsTextSize: (SubtitleSizeOption) -> Unit,
    onPickLrcFile: () -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onRemoveFromQueue: (MediaItemEntity) -> Unit,
    onClearQueue: () -> Unit,
    onSaveQueueAsPlaylist: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onBrowseModeChange: (MusicBrowseMode) -> Unit,
    onSelectGroup: (String?) -> Unit,
    onSelectPlaylist: (Long?) -> Unit,
    onSelectSmartPlaylist: (SmartPlaylistKind?) -> Unit = {},
    onEditMetadata: (MediaItemEntity) -> Unit = {},
    onOpenStudioTools: (MediaItemEntity) -> Unit = {},
    onSetSleepFadeOutSec: (Int) -> Unit = {},
    onCreatePlaylist: (String) -> Unit,
    onRenamePlaylist: (Long, String) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onAddTrackToPlaylist: (Long, MediaItemEntity) -> Unit,
    onRemoveTrackFromPlaylist: (Long, Long) -> Unit,
    onRemoveItem: (MediaItemEntity) -> Unit,
    onShowLibrarySheet: (Boolean) -> Unit,
    onShowQueueSheet: (Boolean) -> Unit,
    onShowEqSheet: (Boolean) -> Unit,
    onShowFullLyricsSheet: (Boolean) -> Unit,
    contentBottomPadding: Dp,
    onImportAudio: () -> Unit = {},
    onMusicSortChange: (LibrarySortMode) -> Unit = {},
    onAddTracksToPlaylist: (Long, List<MediaItemEntity>) -> Unit = { _, _ -> },
    onRemoveItems: (List<MediaItemEntity>) -> Unit = {},
    onSetReverbPreset: (RoomReverbPreset) -> Unit = {},
    onSetAudioBalance: (Float) -> Unit = {},
    onShowBookmarksSheet: (Boolean) -> Unit = {},
    onShareLyricCard: (String, Boolean, Int) -> Unit = { _, _, _ -> },
    onExportPlaylistM3u: () -> Unit = {},
    onImportPlaylistM3u: () -> Unit = {},
    onOpenLoopSheet: () -> Unit = {},
    onAddTrackToLoop: (MediaItemEntity) -> Unit = {},
    positionFlow: StateFlow<Long>? = null,
    bassEnergyFlow: StateFlow<Float>? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalHydrogenPalette.current
    val haptic = LocalHapticFeedback.current
    val reducedMotion = rememberReducedMotion()
    val currentTrack = state.activeMedia?.takeIf { !it.isVideo } ?: state.audioItems.firstOrNull()
    val adaptiveAccent = if (state.settings.albumArtHaloEnabled) {
        state.artworkAccentArgb?.let { Color(it) } ?: palette.highlight
    } else {
        palette.highlight
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = contentBottomPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top glass capsule utility bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GlassIconCapsule(
                    icon = Icons.Rounded.LibraryMusic,
                    contentDescription = "Audio library",
                    onClick = { onShowLibrarySheet(true) },
                    motionStyle = IconMotionStyle.FAN_LIFT,
                    testTag = "music_library_button"
                )
                Text(
                    text = "NOW PLAYING",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                    color = palette.deepAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    var showTopMenu by remember { mutableStateOf(false) }
                    Box {
                        GlassIconCapsule(
                            icon = Icons.Rounded.MoreVert,
                            contentDescription = "More options",
                            onClick = { showTopMenu = true },
                            testTag = "music_more_button"
                        )
                        DropdownMenu(
                            expanded = showTopMenu,
                            onDismissRequest = { showTopMenu = false },
                            containerColor = palette.card
                        ) {
                            if (currentTrack != null) {
                                DropdownMenuItem(
                                    text = { Text("Bookmarks", color = palette.ink) },
                                    leadingIcon = { Icon(Icons.Rounded.BookmarkBorder, contentDescription = null, tint = palette.deepAccent) },
                                    onClick = {
                                        showTopMenu = false
                                        onShowBookmarksSheet(true)
                                    },
                                    modifier = Modifier.testTag("music_bookmarks_button")
                                )
                            }
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (state.settings.edgeLightingEnabled) "Hide edge glow" else "Show edge glow",
                                        color = palette.ink
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = if (state.settings.edgeLightingEnabled) palette.deepAccent else palette.inkMuted
                                    )
                                },
                                onClick = {
                                    showTopMenu = false
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleEdgeLighting()
                                },
                                modifier = Modifier.testTag("music_edge_light_toggle")
                            )
                        }
                    }
                    GlassIconCapsule(
                        icon = Icons.AutoMirrored.Rounded.QueueMusic,
                        contentDescription = stringResource(R.string.queue_title),
                        onClick = { onShowQueueSheet(true) },
                        motionStyle = IconMotionStyle.FAN_LIFT,
                        testTag = "music_queue_button"
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (currentTrack == null) {
                EmptyMusicView(
                    hasPermission = state.hasAudioPermission,
                    onRequestPermissions = onRequestPermissions,
                    onRescan = onRescan,
                    onImportAudio = onImportAudio
                )
            } else {
                val isCurrentActive = state.activeMedia?.id == currentTrack.id
                val isTrackPlaying = isCurrentActive && state.isPlaying
                val haloBreathState = if (isTrackPlaying && !reducedMotion) {
                    val breathTransition = rememberInfiniteTransition(label = "art_halo_breath")
                    breathTransition.animateFloat(
                        initialValue = 0.94f,
                        targetValue = 1.08f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(durationMillis = 2800),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "art_halo_scale"
                    )
                } else {
                    remember { mutableFloatStateOf(1f) }
                }

                // Track skip direction so vinyl/artwork slide & tilt match Next vs Previous
                var skipDir by remember { mutableIntStateOf(1) }
                // Sculpted album artwork frame (swipe left/right to skip) <-> inline editorial synced lyrics card
                var artworkDragX by remember { mutableFloatStateOf(0f) }
                val animatedDragX by animateFloatAsState(
                    targetValue = artworkDragX,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f),
                    label = "artwork_swipe_offset"
                )

                AnimatedContent(
                    targetState = state.showLyricsInline,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "artwork_lyrics_switch"
                ) { showingLyrics ->
                    if (showingLyrics) {
                        InlineLyricsCard(
                            state = state,
                            onSeek = { ms -> if (isCurrentActive) onSeek(ms) },
                            onPickLrcFile = onPickLrcFile,
                            onExpand = { onShowFullLyricsSheet(true) },
                            modifier = Modifier
                                .widthIn(max = 316.dp)
                                .fillMaxWidth(0.86f)
                                .aspectRatio(1f)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .widthIn(max = 316.dp)
                                .fillMaxWidth(0.84f)
                                .aspectRatio(1f)
                                .pointerInput(currentTrack.id) {
                                    detectHorizontalDragGestures(
                                        onDragEnd = {
                                            if (artworkDragX < -110f) {
                                                skipDir = 1
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onSkipNext()
                                            } else if (artworkDragX > 110f) {
                                                skipDir = -1
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onSkipPrevious()
                                            }
                                            artworkDragX = 0f
                                        },
                                        onDragCancel = { artworkDragX = 0f },
                                        onHorizontalDrag = { _, dragAmount ->
                                            artworkDragX = (artworkDragX + dragAmount).coerceIn(-180f, 180f)
                                        }
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            ReactiveWaveformHalo(
                                energy = if (isCurrentActive) state.bassEnergy else 0f,
                                isPlaying = isTrackPlaying,
                                accentColor = adaptiveAccent,
                                artworkFraction = 0.82f,
                                artworkCornerRadius = 32.dp,
                                glowEnabled = state.settings.albumArtHaloEnabled,
                                energyFlow = if (isCurrentActive) bassEnergyFlow else null,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        val s = if (isTrackPlaying && !reducedMotion) {
                                            0.99f + (haloBreathState.value - 0.94f) * 0.16f
                                        } else {
                                            1f
                                        }
                                        scaleX = s
                                        scaleY = s
                                    }
                            )
                            AnimatedContent(
                                targetState = currentTrack,
                                transitionSpec = {
                                    if (reducedMotion) {
                                        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                                    } else {
                                        val dir = if (skipDir >= 0) 1 else -1
                                        val silk = androidx.compose.animation.core.CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
                                        (androidx.compose.animation.slideInHorizontally(
                                            animationSpec = tween(400, easing = silk),
                                            initialOffsetX = { w -> dir * (w * 0.72f).toInt() }
                                        ) + androidx.compose.animation.scaleIn(
                                            initialScale = 0.80f,
                                            animationSpec = spring(dampingRatio = 0.66f, stiffness = 300f)
                                        ) + fadeIn(tween(240))) togetherWith (androidx.compose.animation.slideOutHorizontally(
                                            animationSpec = tween(320, easing = silk),
                                            targetOffsetX = { w -> -dir * (w * 0.72f).toInt() }
                                        ) + androidx.compose.animation.scaleOut(
                                            targetScale = 0.80f,
                                            animationSpec = tween(300, easing = silk)
                                        ) + fadeOut(tween(200)))
                                    }
                                },
                                contentKey = { it.id },
                                label = "vinyl_artwork_change",
                                modifier = Modifier.fillMaxSize(0.82f)
                            ) { trackForArt ->
                                BassPulsingArtworkCard(
                                    artworkPath = trackForArt.artworkPath,
                                    title = trackForArt.title,
                                    isTrackPlaying = isTrackPlaying && trackForArt.id == currentTrack.id,
                                    fallbackEnergy = if (isCurrentActive) state.bassEnergy else 0f,
                                    energyFlow = if (isCurrentActive) bassEnergyFlow else null,
                                    animatedDragX = animatedDragX,
                                    adaptiveAccent = adaptiveAccent,
                                    onToggleLyricsInline = onToggleLyricsInline,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }

                // Subtle audio quality status badge
                val qualityText = state.audioQuality?.displayText.orEmpty()
                if (qualityText.isNotBlank()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    GlassCapsule(
                        shape = RoundedCornerShape(50),
                        elevation = 2.dp,
                        modifier = Modifier.testTag("music_quality_badge")
                    ) {
                        Text(
                            text = qualityText,
                            style = TabularTimestampStyle,
                            color = palette.deepAccent,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Title, artist, and favorite heart glass capsule
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AnimatedContent(
                        targetState = currentTrack,
                        transitionSpec = {
                            if (reducedMotion) {
                                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                            } else {
                                (androidx.compose.animation.slideInVertically(tween(280)) { h -> h / 2 } + fadeIn(tween(220))) togetherWith
                                    (androidx.compose.animation.slideOutVertically(tween(220)) { h -> -h / 2 } + fadeOut(tween(160)))
                            }
                        },
                        contentKey = { it.id },
                        label = "track_title_slide",
                        modifier = Modifier.weight(1f)
                    ) { shownTrack ->
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = shownTrack.title,
                                style = MaterialTheme.typography.headlineLarge,
                                color = palette.ink,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${shownTrack.artist} · ${shownTrack.album}",
                                style = MaterialTheme.typography.bodyLarge,
                                color = palette.inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    FavoriteBurstCapsule(
                        isFavorite = currentTrack.isFavorite,
                        onToggle = { onToggleFavorite(currentTrack) },
                        testTag = "music_favorite_button"
                    )
                }

                // Compact active Loop status chip below the track title (tap to edit or clear)
                val activeLoopMode = state.settings.activeLoopMode
                if (activeLoopMode != LoopMode.OFF) {
                    Spacer(modifier = Modifier.height(10.dp))
                    val loopCount = state.resolvedLoopTracks.size
                    val limit = state.settings.loopRepeatLimit
                    val chipText = when (activeLoopMode) {
                        LoopMode.ONE -> if (limit > 0) "Looping this song · ${limit}×" else "Looping this song"
                        LoopMode.SELECTED_ORDER -> "Looping $loopCount songs · Order"
                        LoopMode.ALL_RANDOM -> "All songs · Random"
                        LoopMode.SELECTED_RANDOM -> "Looping $loopCount songs · Random"
                        LoopMode.OFF -> ""
                    }
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Surface(
                            onClick = onOpenLoopSheet,
                            shape = RoundedCornerShape(50),
                            color = palette.primary.copy(alpha = if (palette.isDark) 0.18f else 0.12f),
                            border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.48f)),
                            modifier = Modifier.testTag("music_active_loop_chip")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = when (activeLoopMode) {
                                        LoopMode.ONE -> Icons.Rounded.RepeatOne
                                        LoopMode.ALL_RANDOM -> Icons.Rounded.AllInclusive
                                        LoopMode.SELECTED_RANDOM -> Icons.Rounded.Shuffle
                                        else -> Icons.Rounded.Repeat
                                    },
                                    contentDescription = null,
                                    tint = palette.deepAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = chipText,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                    color = palette.ink
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Signature smooth flowing gold & muted beige progress wave
                WaveProgressBar(
                    positionMs = if (isCurrentActive) state.positionMs else currentTrack.lastPositionMs,
                    durationMs = if (isCurrentActive) state.durationMs.coerceAtLeast(currentTrack.durationMs) else currentTrack.durationMs,
                    isPlaying = isTrackPlaying,
                    bassEnergy = if (isCurrentActive) state.bassEnergy else 0f,
                    onSeek = { targetMs ->
                        if (isCurrentActive) onSeek(targetMs) else onPlayMedia(currentTrack, state.audioItems)
                    },
                    accentColor = ChampagneGold,
                    testTag = "music_wave_progress",
                    positionFlow = if (isCurrentActive) positionFlow else null,
                    bassEnergyFlow = if (isCurrentActive) bassEnergyFlow else null
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Floating transport cluster with bold per-button GPU choreography
                val scope = rememberCoroutineScope()

                val shuffleInteraction = remember { MutableInteractionSource() }
                val shuffleTint by animateColorAsState(
                    targetValue = if (state.settings.shuffleEnabled) palette.deepAccent else palette.inkMuted,
                    animationSpec = tween(200),
                    label = "shuffle_tint"
                )
                val shuffleFlipY = remember { Animatable(0f) }
                val shufflePop = remember { Animatable(1f) }

                val repeatInteraction = remember { MutableInteractionSource() }
                val activeLoop = state.settings.activeLoopMode
                val loopIsActive = activeLoop != LoopMode.OFF
                val repeatTint by animateColorAsState(
                    targetValue = if (loopIsActive) palette.deepAccent else palette.inkMuted,
                    animationSpec = tween(200),
                    label = "repeat_tint"
                )
                var repeatSpinCount by remember { mutableIntStateOf(0) }
                val repeatRotation by animateFloatAsState(
                    targetValue = repeatSpinCount * 360f,
                    animationSpec = spring(dampingRatio = 0.54f, stiffness = 280f),
                    label = "repeat_rotation"
                )
                val repeatBounceY = remember { Animatable(0f) }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (!reducedMotion) {
                                scope.launch {
                                    shuffleFlipY.snapTo(0f)
                                    shuffleFlipY.animateTo(360f, spring(dampingRatio = 0.58f, stiffness = 280f))
                                    shuffleFlipY.snapTo(0f)
                                }
                                scope.launch {
                                    shufflePop.snapTo(1.30f)
                                    shufflePop.animateTo(1f, spring(dampingRatio = 0.44f, stiffness = 360f))
                                }
                            }
                            onToggleShuffle()
                        },
                        interactionSource = shuffleInteraction,
                        modifier = Modifier
                            .pressSpring(shuffleInteraction, pressedScale = 0.84f)
                            .testTag("music_shuffle_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Shuffle,
                                contentDescription = "Shuffle",
                                tint = shuffleTint,
                                modifier = Modifier
                                    .size(23.dp)
                                    .graphicsLayer {
                                        rotationY = shuffleFlipY.value
                                        scaleX = shufflePop.value
                                        scaleY = shufflePop.value
                                        cameraDistance = 12f * density
                                    }
                            )
                        }
                    }

                    GlassIconCapsule(
                        icon = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous",
                        onClick = {
                            skipDir = -1
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSkipPrevious()
                        },
                        motionStyle = IconMotionStyle.CONVEYOR_LEFT,
                        testTag = "music_prev_button",
                        iconSize = 24.dp
                    )

                    LiquidPlayPauseButton(
                        trackId = currentTrack.id,
                        isPlaying = isTrackPlaying,
                        positionMs = if (isCurrentActive) state.positionMs else currentTrack.lastPositionMs,
                        durationMs = if (isCurrentActive) state.durationMs.coerceAtLeast(currentTrack.durationMs) else currentTrack.durationMs,
                        onClick = {
                            if (isCurrentActive) onTogglePlayPause() else onPlayMedia(currentTrack, state.audioItems)
                        },
                        positionFlow = if (isCurrentActive) positionFlow else null,
                        bassEnergyFlow = if (isCurrentActive) bassEnergyFlow else null,
                        fallbackBassEnergy = if (isCurrentActive) state.bassEnergy else 0f,
                        testTag = "music_play_pause_button"
                    )

                    GlassIconCapsule(
                        icon = Icons.Rounded.SkipNext,
                        contentDescription = "Next",
                        onClick = {
                            skipDir = 1
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSkipNext()
                        },
                        motionStyle = IconMotionStyle.CONVEYOR_RIGHT,
                        testTag = "music_next_button",
                        iconSize = 24.dp
                    )

                    @OptIn(ExperimentalFoundationApi::class)
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .pressSpring(repeatInteraction, pressedScale = 0.84f)
                            .testTag("music_repeat_button")
                            .combinedClickable(
                                interactionSource = repeatInteraction,
                                indication = ripple(bounded = true, color = palette.primary),
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (!reducedMotion) {
                                        repeatSpinCount++
                                        scope.launch {
                                            repeatBounceY.snapTo(-5f)
                                            repeatBounceY.animateTo(0f, spring(dampingRatio = 0.45f, stiffness = 380f))
                                        }
                                    }
                                    onOpenLoopSheet()
                                },
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onCycleRepeat()
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = when (activeLoop) {
                                    LoopMode.ONE -> Icons.Rounded.RepeatOne
                                    LoopMode.ALL_RANDOM, LoopMode.SELECTED_RANDOM -> Icons.Rounded.Shuffle
                                    else -> Icons.Rounded.Repeat
                                },
                                contentDescription = "Loop mode",
                                tint = repeatTint,
                                modifier = Modifier
                                    .size(23.dp)
                                    .graphicsLayer {
                                        rotationZ = repeatRotation
                                        translationY = repeatBounceY.value.dp.toPx()
                                    }
                            )
                            val badgeText = when (activeLoop) {
                                LoopMode.ONE -> if (state.settings.loopRepeatLimit > 0) "${state.settings.loopRepeatLimit}×" else "1"
                                LoopMode.SELECTED_ORDER, LoopMode.SELECTED_RANDOM -> state.resolvedLoopTracks.size.takeIf { it >= 2 }?.toString()
                                LoopMode.ALL_RANDOM -> "∞"
                                LoopMode.OFF -> null
                            }
                            if (badgeText != null) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 0.dp, end = 0.dp)
                                        .graphicsLayer {
                                            translationX = 8.dp.toPx()
                                            translationY = (-6).dp.toPx()
                                        }
                                        .clip(CircleShape)
                                        .background(palette.primary)
                                        .padding(horizontal = 4.dp, vertical = 1.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = badgeText,
                                        color = AlabasterCard,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        lineHeight = 9.sp
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Calm listening tools glass capsule (Lyrics, Sleep, Speed)
                // Bottom equalizer removed from main player; full Studio EQ remains accessible inside Queue & Tools.
                GlassCapsule(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(50),
                    elevation = 6.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MiniToolAction(
                            icon = Icons.Rounded.Lyrics,
                            label = "Lyrics",
                            active = state.showLyricsInline,
                            motion = MiniToolMotion.LYRICS_FLIP,
                            onClick = onToggleLyricsInline,
                            testTag = "music_lyrics_toggle"
                        )
                        MiniToolAction(
                            icon = Icons.Rounded.Bedtime,
                            label = when {
                                state.sleepTimerOption == SleepTimerOption.END_OF_TRACK -> "Track"
                                state.isSleepFadingOut -> "Fade"
                                state.isSleepTimerActive -> formatCountdown(state.sleepRemainingSec)
                                else -> "Sleep"
                            },
                            active = state.isSleepTimerActive,
                            motion = MiniToolMotion.SLEEP_ROCK,
                            onClick = { onShowQueueSheet(true) },
                            testTag = "music_sleep_button"
                        )
                        MiniToolAction(
                            icon = Icons.Rounded.Speed,
                            label = "${"%.2f".format(state.settings.musicPlaybackSpeed).trimEnd('0').trimEnd('.')}x",
                            active = abs(state.settings.musicPlaybackSpeed - 1.0f) > 0.01f,
                            motion = MiniToolMotion.SPEED_ROLL,
                            onClick = { onShowQueueSheet(true) },
                            testTag = "music_speed_button"
                        )
                    }
                }
            }
        }
    }

    if (state.showMusicLibrarySheet) {
        MusicLibrarySheet(
            state = state,
            onDismiss = { onShowLibrarySheet(false) },
            onRescan = onRescan,
            onRequestPermissions = onRequestPermissions,
            onSearchChange = onSearchChange,
            onBrowseModeChange = onBrowseModeChange,
            onSelectGroup = onSelectGroup,
            onSelectPlaylist = onSelectPlaylist,
            onSelectSmartPlaylist = onSelectSmartPlaylist,
            onEditMetadata = onEditMetadata,
            onOpenStudioTools = onOpenStudioTools,
            onCreatePlaylist = onCreatePlaylist,
            onRenamePlaylist = onRenamePlaylist,
            onDeletePlaylist = onDeletePlaylist,
            onAddTrackToPlaylist = onAddTrackToPlaylist,
            onRemoveTrackFromPlaylist = onRemoveTrackFromPlaylist,
            onPlayMedia = { item, list -> onPlayMedia(item, list) },
            onPlayNext = onPlayNext,
            onToggleFavorite = onToggleFavorite,
            onRemoveItem = onRemoveItem,
            onImportAudio = onImportAudio,
            onSortChange = onMusicSortChange,
            onAddTracksToPlaylist = onAddTracksToPlaylist,
            onRemoveItems = onRemoveItems,
            onExportPlaylistM3u = onExportPlaylistM3u,
            onImportPlaylistM3u = onImportPlaylistM3u,
            onAddTrackToLoop = onAddTrackToLoop
        )
    }

    if (state.showQueueSheet) {
        QueueAndToolsSheet(
            state = state,
            onDismiss = { onShowQueueSheet(false) },
            onSetMusicSpeed = onSetMusicSpeed,
            onSetSleepTimer = onSetSleepTimer,
            onSetSleepFadeOutSec = onSetSleepFadeOutSec,
            onSetEqPreset = onSetEqPreset,
            onPlayMedia = { item, list -> onPlayMedia(item, list) },
            onMoveQueueItem = onMoveQueueItem,
            onRemoveFromQueue = onRemoveFromQueue,
            onClearQueue = onClearQueue,
            onSaveQueueAsPlaylist = onSaveQueueAsPlaylist,
            onEditMetadata = onEditMetadata,
            onOpenStudioTools = onOpenStudioTools,
            onOpenStudioEq = {
                onShowQueueSheet(false)
                onShowEqSheet(true)
            }
        )
    }

    if (state.showEqSheet) {
        AudioEqualizerSheet(
            state = state,
            onDismiss = { onShowEqSheet(false) },
            onSetPreset = onSetEqPreset,
            onSetBandLevel = onSetBandLevel,
            onSetBassBoost = onSetBassBoost,
            onSetLoudnessGain = onSetLoudnessGain,
            onToggleSkipSilence = onToggleSkipSilence,
            onSetReverbPreset = onSetReverbPreset,
            onSetAudioBalance = onSetAudioBalance
        )
    }

    if (state.showFullLyricsSheet) {
        val accentArgb = android.graphics.Color.argb(
            255,
            (adaptiveAccent.red * 255).toInt(),
            (adaptiveAccent.green * 255).toInt(),
            (adaptiveAccent.blue * 255).toInt()
        )
        FullScreenLyricsSheet(
            state = state,
            onDismiss = { onShowFullLyricsSheet(false) },
            onSeek = onSeek,
            onAdjustOffset = onAdjustLyricsOffset,
            onResetOffset = onResetLyricsOffset,
            onSetTextSize = onSetLyricsTextSize,
            onPickLrcFile = onPickLrcFile,
            onShareLyricCard = { line -> onShareLyricCard(line, palette.isDark, accentArgb) }
        )
    }
}

@Composable
private fun InlineLyricsCard(
    state: HydrogenUiState,
    onSeek: (Long) -> Unit,
    onPickLrcFile: () -> Unit,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalHydrogenPalette.current
    val listState = rememberLazyListState()
    val activeIdx = state.activeLyricIndex

    LaunchedEffect(activeIdx) {
        if (activeIdx >= 0) {
            listState.animateScrollToItem((activeIdx - 2).coerceAtLeast(0))
        }
    }

    GlassCapsule(
        modifier = modifier.testTag("music_lyrics_card"),
        shape = RoundedCornerShape(32.dp),
        elevation = 12.dp
    ) {
        if (state.lyrics.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lyrics,
                    contentDescription = null,
                    tint = palette.deepAccent,
                    modifier = Modifier.size(32.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "No lyrics found",
                    style = MaterialTheme.typography.headlineSmall,
                    color = palette.ink
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Place a matching .lrc file beside the song or load one below.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.inkMuted,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                TextButton(onClick = onPickLrcFile) {
                    Text("Load .lrc file", color = palette.deepAccent)
                }
            }
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 40.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    itemsIndexed(state.lyrics, key = { idx, line -> "${idx}_${line.timestampMs}" }) { idx, line ->
                        val isActive = idx == activeIdx
                        val nextTs = state.lyrics.getOrNull(idx + 1)?.timestampMs ?: (line.timestampMs + 4000L)
                        val spanMs = (nextTs - line.timestampMs).coerceAtLeast(800L)
                        val effPos = state.positionMs - state.settings.lyricsOffsetMs
                        val lineProgress = if (isActive && line.timestampMs >= 0L) {
                            ((effPos - line.timestampMs).toFloat() / spanMs.toFloat()).coerceIn(0f, 1f)
                        } else {
                            0f
                        }
                        com.example.ui.components.KaraokeLyricLine(
                            text = line.text,
                            isActive = isActive,
                            distanceFromActive = if (activeIdx >= 0) kotlin.math.abs(idx - activeIdx) else 1,
                            progress = lineProgress,
                            style = if (isActive) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.bodyLarge,
                            activeColor = palette.deepAccent,
                            highlightColor = palette.primary,
                            inactiveColor = palette.inkMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = line.timestampMs >= 0L) {
                                    onSeek(line.timestampMs)
                                }
                                .padding(vertical = 3.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onExpand,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .testTag("music_expand_lyrics_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInFull,
                        contentDescription = "Expand lyrics",
                        tint = palette.deepAccent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun BassPulsingArtworkCard(
    artworkPath: String?,
    title: String,
    isTrackPlaying: Boolean,
    fallbackEnergy: Float,
    energyFlow: StateFlow<Float>?,
    animatedDragX: Float,
    adaptiveAccent: Color,
    onToggleLyricsInline: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalHydrogenPalette.current
    val liveEnergy = if (energyFlow != null) {
        val observed by energyFlow.collectAsStateWithLifecycle()
        observed
    } else {
        fallbackEnergy
    }
    val artworkScale by animateFloatAsState(
        targetValue = if (isTrackPlaying) 1.0f + liveEnergy * 0.028f else 0.94f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 240f),
        label = "album_art_pulse"
    )
    val shape = remember { RoundedCornerShape(32.dp) }
    Box(
        modifier = modifier
            .graphicsLayer {
                translationX = animatedDragX * 0.45f
                rotationZ = animatedDragX * 0.025f
                scaleX = artworkScale
                scaleY = artworkScale
            }
            .shadow(
                elevation = 14.dp,
                shape = shape,
                ambientColor = palette.shadow,
                spotColor = palette.shadow
            )
            .border(
                width = 1.dp,
                brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                    colors = listOf(
                        palette.glassBorderTop.copy(alpha = if (palette.isDark) 0.42f else 0.78f),
                        adaptiveAccent.copy(alpha = if (palette.isDark) 0.24f else 0.16f),
                        palette.glassBorderBottom.copy(alpha = if (palette.isDark) 0.22f else 0.36f)
                    )
                ),
                shape = shape
            )
            .testTag("music_artwork_card")
            .clickable { onToggleLyricsInline() }
    ) {
        MediaArtwork(
            artworkPath = artworkPath,
            contentDescription = title,
            shape = shape,
            modifier = Modifier.fillMaxSize()
        )
    }
}


private enum class MiniToolMotion {
    LYRICS_FLIP,
    SLEEP_ROCK,
    LOOP_CLAMP,
    SPEED_ROLL
}

@Composable
private fun MiniToolAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    motion: MiniToolMotion,
    onClick: () -> Unit,
    testTag: String
) {
    val palette = LocalHydrogenPalette.current
    val reducedMotion = rememberReducedMotion()
    val scope = rememberCoroutineScope()
    val interactionSource = remember { MutableInteractionSource() }
    val bgColor by animateColorAsState(
        targetValue = if (active) palette.highlight.copy(alpha = if (palette.isDark) 0.24f else 0.34f) else Color.Transparent,
        animationSpec = tween(180),
        label = "mini_tool_bg"
    )
    val iconTint by animateColorAsState(
        targetValue = if (active) palette.deepAccent else palette.inkMuted,
        animationSpec = tween(180),
        label = "mini_tool_icon"
    )
    val textTint by animateColorAsState(
        targetValue = if (active) palette.deepAccent else palette.inkSecondary,
        animationSpec = tween(180),
        label = "mini_tool_text"
    )

    val iconFlipY = remember { Animatable(0f) }
    val iconRotZ = remember { Animatable(0f) }
    val iconLiftY = remember { Animatable(0f) }
    val clampScaleX = remember { Animatable(1f) }
    val starRise = remember { Animatable(1f) }

    fun fireMotion() {
        if (reducedMotion) return
        when (motion) {
            MiniToolMotion.LYRICS_FLIP -> {
                scope.launch {
                    iconFlipY.snapTo(0f)
                    iconFlipY.animateTo(360f, spring(dampingRatio = 0.62f, stiffness = 320f))
                    iconFlipY.snapTo(0f)
                }
                scope.launch {
                    iconLiftY.snapTo(-4f)
                    iconLiftY.animateTo(0f, spring(dampingRatio = 0.48f, stiffness = 380f))
                }
            }
            MiniToolMotion.SLEEP_ROCK -> {
                scope.launch {
                    iconRotZ.animateTo(-24f, tween(90))
                    iconRotZ.animateTo(18f, tween(110))
                    iconRotZ.animateTo(-10f, tween(90))
                    iconRotZ.animateTo(0f, spring(dampingRatio = 0.48f, stiffness = 360f))
                }
                scope.launch {
                    starRise.snapTo(0f)
                    starRise.animateTo(1f, tween(520))
                }
            }
            MiniToolMotion.LOOP_CLAMP -> {
                scope.launch {
                    clampScaleX.snapTo(0.74f)
                    clampScaleX.animateTo(1.18f, tween(110))
                    clampScaleX.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 400f))
                }
            }
            MiniToolMotion.SPEED_ROLL -> {
                scope.launch {
                    iconRotZ.snapTo(0f)
                    iconRotZ.animateTo(32f, tween(110))
                    iconRotZ.animateTo(0f, spring(dampingRatio = 0.46f, stiffness = 360f))
                }
            }
        }
    }

    Box(contentAlignment = Alignment.Center) {
        if (motion == MiniToolMotion.SLEEP_ROCK && !reducedMotion && starRise.value in 0.01f..0.99f) {
            val p = starRise.value
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .graphicsLayer {
                        translationX = 6.dp.toPx() * p
                        translationY = (-4.dp - 16.dp * p).toPx()
                        alpha = (1f - p)
                        scaleX = 1.1f - 0.5f * p
                        scaleY = 1.1f - 0.5f * p
                    }
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(palette.primary)
            )
        }
        Row(
            modifier = Modifier
                .testTag(testTag)
                .height(48.dp)
                .graphicsLayer { scaleX = clampScaleX.value }
                .pressSpring(interactionSource, pressedScale = 0.88f)
                .clip(RoundedCornerShape(50))
                .background(bgColor)
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(color = palette.primary),
                    onClick = {
                        fireMotion()
                        onClick()
                    }
                )
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier
                    .size(16.dp)
                    .graphicsLayer {
                        rotationY = iconFlipY.value
                        rotationZ = iconRotZ.value
                        translationY = iconLiftY.value.dp.toPx()
                        cameraDistance = 12f * density
                    }
            )
            AnimatedValueLabel(text = label) { currentLabel ->
                Text(
                    text = currentLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = textTint,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun EmptyMusicView(
    hasPermission: Boolean,
    onRequestPermissions: () -> Unit,
    onRescan: () -> Unit,
    onImportAudio: () -> Unit = {}
) {
    val palette = LocalHydrogenPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        GlassCapsule(
            modifier = Modifier
                .fillMaxWidth(0.76f)
                .aspectRatio(1f),
            shape = RoundedCornerShape(32.dp),
            elevation = 14.dp
        ) {
            Image(
                painter = painterResource(R.drawable.img_default_album),
                contentDescription = stringResource(R.string.empty_music_title),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = if (hasPermission) stringResource(R.string.empty_music_title) else stringResource(R.string.permission_home_title),
                style = MaterialTheme.typography.headlineLarge,
                color = palette.ink,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (hasPermission) stringResource(R.string.empty_music_subtitle) else stringResource(R.string.permission_home_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = palette.inkSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GlassCapsuleButton(
                onClick = if (hasPermission) onRescan else onRequestPermissions,
                isPrimary = true,
                testTag = "music_empty_action_button",
                modifier = Modifier.fillMaxWidth()
            ) {
                if (hasPermission) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = AlabasterCard,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = if (hasPermission) stringResource(R.string.scan_again) else stringResource(R.string.allow_access),
                    style = MaterialTheme.typography.labelLarge,
                    color = AlabasterCard
                )
            }
            GlassCapsuleButton(
                onClick = onImportAudio,
                isPrimary = false,
                testTag = "music_empty_import_button",
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Rounded.LibraryAdd,
                    contentDescription = null,
                    tint = palette.deepAccent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.import_audio),
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.ink
                )
            }
        }
    }
}
