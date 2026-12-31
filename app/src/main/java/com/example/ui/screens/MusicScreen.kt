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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.material.icons.rounded.Close
import com.example.data.RoomReverbPreset
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.ui.components.MediaArtwork
import com.example.ui.components.PlayPauseMorphIcon
import com.example.ui.components.PlayPulseRingOverlay
import com.example.ui.components.ReactiveWaveformHalo
import com.example.ui.components.WaveProgressBar
import com.example.ui.components.goldSheenSweep
import com.example.ui.components.pressSpring
import com.example.ui.components.rememberReducedMotion
import com.example.ui.formatCountdown
import com.example.ui.formatDuration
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
    onToggleAbLoop: () -> Unit,
    onClearAbLoop: () -> Unit,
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
                .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = contentBottomPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top glass capsule utility bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                GlassIconCapsule(
                    icon = Icons.Rounded.LibraryMusic,
                    contentDescription = "Audio library",
                    onClick = { onShowLibrarySheet(true) },
                    testTag = "music_library_button"
                )
                Text(
                    text = "NOW PLAYING",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp),
                    color = palette.deepAccent
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (currentTrack != null) {
                        GlassIconCapsule(
                            icon = Icons.Rounded.BookmarkBorder,
                            contentDescription = "Bookmarks",
                            onClick = { onShowBookmarksSheet(true) },
                            testTag = "music_bookmarks_button"
                        )
                    }
                    GlassIconCapsule(
                        icon = Icons.Rounded.AutoAwesome,
                        contentDescription = stringResource(R.string.edge_lighting),
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleEdgeLighting()
                        },
                        active = state.settings.edgeLightingEnabled,
                        testTag = "music_edge_light_toggle"
                    )
                    GlassIconCapsule(
                        icon = Icons.AutoMirrored.Rounded.QueueMusic,
                        contentDescription = stringResource(R.string.queue_title),
                        onClick = { onShowQueueSheet(true) },
                        testTag = "music_queue_button"
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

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
                                .fillMaxWidth(0.92f)
                                .aspectRatio(1f)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.88f)
                                .aspectRatio(1f)
                                .pointerInput(currentTrack.id) {
                                    detectHorizontalDragGestures(
                                        onDragEnd = {
                                            if (artworkDragX < -110f) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onSkipNext()
                                            } else if (artworkDragX > 110f) {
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
                            if (state.settings.albumArtHaloEnabled && state.artworkAccentArgb != null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize(1.06f)
                                        .graphicsLayer {
                                            val s = if (isTrackPlaying && !reducedMotion) {
                                                0.98f + (haloBreathState.value - 0.94f) * 0.45f
                                            } else {
                                                1f
                                            }
                                            scaleX = s
                                            scaleY = s
                                        }
                                        .background(
                                            androidx.compose.ui.graphics.Brush.radialGradient(
                                                colors = listOf(
                                                    adaptiveAccent.copy(alpha = if (palette.isDark) 0.24f else 0.16f),
                                                    Color.Transparent
                                                )
                                            )
                                        )
                                )
                            }
                            ReactiveWaveformHalo(
                                energy = if (isCurrentActive) state.bassEnergy else 0f,
                                isPlaying = isTrackPlaying,
                                accentColor = adaptiveAccent,
                                energyFlow = if (isCurrentActive) bassEnergyFlow else null,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        val s = 1.06f * if (isTrackPlaying && !reducedMotion) {
                                            0.98f + (haloBreathState.value - 0.94f) * 0.25f
                                        } else {
                                            1f
                                        }
                                        scaleX = s
                                        scaleY = s
                                    }
                            )
                            BassPulsingArtworkCard(
                                artworkPath = currentTrack.artworkPath,
                                title = currentTrack.title,
                                isTrackPlaying = isTrackPlaying,
                                fallbackEnergy = if (isCurrentActive) state.bassEnergy else 0f,
                                energyFlow = if (isCurrentActive) bassEnergyFlow else null,
                                animatedDragX = animatedDragX,
                                adaptiveAccent = adaptiveAccent,
                                onToggleLyricsInline = onToggleLyricsInline,
                                modifier = Modifier.fillMaxSize(0.84f)
                            )
                        }
                    }
                }

                // Subtle audio quality + A–B loop status strip
                val qualityText = state.audioQuality?.displayText.orEmpty()
                val hasAbLoop = state.abLoopStartMs != null
                if (qualityText.isNotBlank() || hasAbLoop) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (qualityText.isNotBlank()) {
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
                        if (hasAbLoop) {
                            val loopLabel = when {
                                state.abLoopEndMs != null ->
                                    "A ${formatDuration(state.abLoopStartMs!!)} – B ${formatDuration(state.abLoopEndMs!!)}"
                                else ->
                                    "A ${formatDuration(state.abLoopStartMs!!)} · Tap B"
                            }
                            GlassCapsule(
                                shape = RoundedCornerShape(50),
                                elevation = 2.dp,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable(onClick = onClearAbLoop)
                                    .testTag("music_ab_clear_pill")
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 12.dp, end = 8.dp, top = 5.dp, bottom = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = loopLabel,
                                        style = TabularTimestampStyle,
                                        color = palette.deepAccent
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Clear A–B loop",
                                        tint = palette.deepAccent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(26.dp))

                // Title, artist, and favorite heart glass capsule
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = currentTrack.title,
                            style = MaterialTheme.typography.headlineLarge,
                            color = palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${currentTrack.artist} · ${currentTrack.album}",
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    FavoriteBurstCapsule(
                        isFavorite = currentTrack.isFavorite,
                        onToggle = { onToggleFavorite(currentTrack) },
                        testTag = "music_favorite_button"
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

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

                // Floating transport cluster with GPU spring, pulse ring, sheen, and icon reactions
                val scope = rememberCoroutineScope()
                val playInteraction = remember { MutableInteractionSource() }
                val playPressed by playInteraction.collectIsPressedAsState()
                var playPulseTrigger by remember { mutableIntStateOf(0) }
                val playScale by animateFloatAsState(
                    targetValue = if (playPressed && !reducedMotion) 0.91f else 1f,
                    animationSpec = spring(dampingRatio = 0.65f, stiffness = 480f),
                    label = "play_button_press"
                )
                val shuffleInteraction = remember { MutableInteractionSource() }
                val shuffleTint by animateColorAsState(
                    targetValue = if (state.settings.shuffleEnabled) palette.deepAccent else palette.inkMuted,
                    animationSpec = tween(180),
                    label = "shuffle_tint"
                )
                val shuffleTilt = remember { Animatable(0f) }

                val repeatInteraction = remember { MutableInteractionSource() }
                val repeat = state.settings.repeatState
                val repeatTint by animateColorAsState(
                    targetValue = if (repeat != RepeatModeState.OFF) palette.deepAccent else palette.inkMuted,
                    animationSpec = tween(180),
                    label = "repeat_tint"
                )
                var repeatSpinCount by remember { mutableIntStateOf(0) }
                val repeatRotation by animateFloatAsState(
                    targetValue = repeatSpinCount * 180f,
                    animationSpec = spring(dampingRatio = 0.66f, stiffness = 340f),
                    label = "repeat_rotation"
                )

                val playBgBrush = remember(palette.highlight, palette.primary, palette.deepAccent) {
                    Brush.linearGradient(listOf(palette.highlight, palette.primary, palette.deepAccent))
                }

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
                                    shuffleTilt.snapTo(-18f)
                                    shuffleTilt.animateTo(0f, spring(dampingRatio = 0.45f, stiffness = 420f))
                                }
                            }
                            onToggleShuffle()
                        },
                        interactionSource = shuffleInteraction,
                        modifier = Modifier
                            .pressSpring(shuffleInteraction, pressedScale = 0.86f)
                            .testTag("music_shuffle_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = "Shuffle",
                            tint = shuffleTint,
                            modifier = Modifier
                                .size(22.dp)
                                .graphicsLayer { rotationZ = shuffleTilt.value }
                        )
                    }

                    GlassIconCapsule(
                        icon = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous",
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSkipPrevious()
                        },
                        nudgeDirectionX = -1f,
                        testTag = "music_prev_button",
                        iconSize = 24.dp
                    )

                    Box(
                        modifier = Modifier.size(92.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        PlayPulseRingOverlay(
                            trigger = playPulseTrigger,
                            color = palette.primary,
                            size = 92.dp
                        )
                        Box(
                            modifier = Modifier
                                .graphicsLayer {
                                    scaleX = playScale
                                    scaleY = playScale
                                }
                                .size(76.dp)
                                .shadow(
                                    elevation = if (playPressed) 10.dp else 18.dp,
                                    shape = CircleShape,
                                    ambientColor = palette.primary.copy(alpha = 0.48f),
                                    spotColor = palette.primary.copy(alpha = 0.42f)
                                )
                                .clip(CircleShape)
                                .background(playBgBrush)
                                .goldSheenSweep(trigger = playPulseTrigger)
                                .border(
                                    width = 1.dp,
                                    color = Color.White.copy(alpha = 0.42f),
                                    shape = CircleShape
                                )
                                .testTag("music_play_pause_button")
                                .clickable(
                                    interactionSource = playInteraction,
                                    indication = ripple(color = Color.White),
                                    onClick = {
                                        playPulseTrigger++
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (isCurrentActive) onTogglePlayPause() else onPlayMedia(currentTrack, state.audioItems)
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            PlayPauseMorphIcon(
                                isPlaying = isTrackPlaying,
                                tint = AlabasterCard,
                                size = 34.dp
                            )
                        }
                    }

                    GlassIconCapsule(
                        icon = Icons.Rounded.SkipNext,
                        contentDescription = "Next",
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSkipNext()
                        },
                        nudgeDirectionX = 1f,
                        testTag = "music_next_button",
                        iconSize = 24.dp
                    )

                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (!reducedMotion) repeatSpinCount++
                            onCycleRepeat()
                        },
                        interactionSource = repeatInteraction,
                        modifier = Modifier
                            .pressSpring(repeatInteraction, pressedScale = 0.86f)
                            .testTag("music_repeat_button")
                    ) {
                        Icon(
                            imageVector = if (repeat == RepeatModeState.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                            contentDescription = "Repeat",
                            tint = repeatTint,
                            modifier = Modifier
                                .size(22.dp)
                                .graphicsLayer { rotationZ = repeatRotation }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                // Calm listening tools glass capsule (Lyrics, Sleep, Loop, Speed)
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
                            onClick = { onShowQueueSheet(true) },
                            testTag = "music_sleep_button"
                        )
                        MiniToolAction(
                            icon = Icons.Rounded.Repeat,
                            label = when {
                                state.abLoopEndMs != null -> "A–B"
                                state.abLoopStartMs != null -> "Set B"
                                else -> "Loop"
                            },
                            active = state.abLoopStartMs != null,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleAbLoop()
                            },
                            testTag = "music_ab_loop_button"
                        )
                        MiniToolAction(
                            icon = Icons.Rounded.Speed,
                            label = "${"%.2f".format(state.settings.musicPlaybackSpeed).trimEnd('0').trimEnd('.')}x",
                            active = abs(state.settings.musicPlaybackSpeed - 1.0f) > 0.01f,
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
            onImportPlaylistM3u = onImportPlaylistM3u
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
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(state.lyrics, key = { idx, line -> "${idx}_${line.timestampMs}" }) { idx, line ->
                        val isActive = idx == activeIdx
                        Text(
                            text = line.text,
                            style = if (isActive) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.bodyLarge,
                            color = if (isActive) palette.deepAccent else palette.inkMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = line.timestampMs >= 0L) {
                                    onSeek(line.timestampMs)
                                }
                                .padding(vertical = 2.dp)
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
                elevation = 18.dp,
                shape = shape,
                ambientColor = adaptiveAccent.copy(alpha = if (palette.isDark) 0.36f else 0.24f),
                spotColor = palette.shadow
            )
            .border(
                width = 1.dp,
                color = palette.glassBorderTop.copy(alpha = if (palette.isDark) 0.35f else 0.65f),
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


@Composable
private fun MiniToolAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val palette = LocalHydrogenPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val bgColor by animateColorAsState(
        targetValue = if (active) palette.highlight.copy(alpha = if (palette.isDark) 0.20f else 0.28f) else Color.Transparent,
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
    Row(
        modifier = Modifier
            .testTag(testTag)
            .height(48.dp)
            .pressSpring(interactionSource, pressedScale = 0.91f)
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = palette.primary),
                onClick = onClick
            )
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = iconTint,
            modifier = Modifier.size(16.dp)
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
