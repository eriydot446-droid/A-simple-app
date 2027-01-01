package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.ScreenLockLandscape
import androidx.compose.material.icons.rounded.ScreenLockPortrait
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.flow.StateFlow
import com.example.R
import com.example.data.LibrarySortMode
import com.example.data.MediaItemEntity
import com.example.data.MediaTrackInfo
import com.example.data.OrientationLockMode
import com.example.data.SubtitleSizeOption
import com.example.data.VideoAspectMode
import com.example.data.VideoBrowseMode
import com.example.ui.HydrogenUiState
import com.example.ui.components.AnimatedValueLabel
import com.example.ui.components.GlassCapsule
import com.example.ui.components.GlassCapsuleButton
import com.example.ui.components.GlassIconCapsule
import com.example.ui.components.MediaArtwork
import com.example.ui.components.PlayPauseMorphIcon
import com.example.ui.components.PlayPulseRingOverlay
import com.example.ui.components.StaggeredEntrance
import com.example.ui.components.SubtleTagChip
import com.example.ui.components.WaveProgressBar
import com.example.ui.components.goldSheenSweep
import com.example.ui.components.pressSpring
import com.example.ui.components.rememberReducedMotion
import com.example.ui.formatDuration
import com.example.ui.theme.AlabasterCard
import com.example.ui.theme.CinemaEspresso
import com.example.ui.theme.LocalHydrogenPalette
import com.example.ui.theme.TabularTimestampStyle
import com.example.ui.theme.VideoGlassFill
import com.example.ui.theme.VideoIvoryText
import com.example.ui.theme.VideoMutedText
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun VideoScreen(
    state: HydrogenUiState,
    player: Player?,
    onRequestPermissions: () -> Unit,
    onRescan: () -> Unit,
    onPlayVideo: (MediaItemEntity, List<MediaItemEntity>) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    onSeekBy: (Long) -> Unit,
    onToggleFavorite: (MediaItemEntity) -> Unit,
    onToggleEdgeLighting: () -> Unit,
    onToggleAspectMode: () -> Unit,
    onSetFullscreen: (Boolean) -> Unit,
    onEnterPip: () -> Unit,
    onCycleVideoSpeed: () -> Unit,
    onShowTracksSheet: (Boolean) -> Unit,
    onSelectTrack: (MediaTrackInfo) -> Unit,
    onDisableSubtitles: () -> Unit,
    onPickSubtitleFile: () -> Unit,
    onCloseVideo: () -> Unit,
    onSearchChange: (String) -> Unit,
    onBrowseModeChange: (VideoBrowseMode) -> Unit,
    onSelectFolder: (String?) -> Unit,
    onRemoveItem: (MediaItemEntity) -> Unit,
    onSkipNextVideo: () -> Unit = {},
    onSkipPreviousVideo: () -> Unit = {},
    onCycleOrientationLock: () -> Unit = {},
    onHoldSpeedBoost: (Boolean) -> Unit = {},
    onToggleAutoPlayNext: () -> Unit = {},
    onToggleBackgroundAudio: () -> Unit = {},
    onSetSubtitleSize: (SubtitleSizeOption) -> Unit = {},
    onSetSubtitleBgOpacity: (Float) -> Unit = {},
    onAdjustSubtitleOffset: (Long) -> Unit = {},
    onResetSubtitleOffset: () -> Unit = {},
    onSetLoudnessGain: (Int) -> Unit = {},
    onEditMetadata: (MediaItemEntity) -> Unit = {},
    onOpenStudioTools: (MediaItemEntity) -> Unit = {},
    onVideoSortChange: (LibrarySortMode) -> Unit = {},
    onShowBookmarksSheet: (Boolean) -> Unit = {},
    contentBottomPadding: Dp,
    positionFlow: StateFlow<Long>? = null,
    bassEnergyFlow: StateFlow<Float>? = null,
    modifier: Modifier = Modifier
) {
    val activeVideo = state.activeMedia?.takeIf { it.isVideo }
    if (activeVideo != null) {
        CinemaVideoPlayerView(
            video = activeVideo,
            state = state,
            player = player,
            positionFlow = positionFlow,
            bassEnergyFlow = bassEnergyFlow,
            onBack = onCloseVideo,
            onTogglePlayPause = onTogglePlayPause,
            onSeek = onSeek,
            onSeekBy = onSeekBy,
            onSkipNextVideo = onSkipNextVideo,
            onSkipPreviousVideo = onSkipPreviousVideo,
            onToggleFavorite = { onToggleFavorite(activeVideo) },
            onToggleEdgeLighting = onToggleEdgeLighting,
            onToggleAspectMode = onToggleAspectMode,
            onToggleFullscreen = { onSetFullscreen(!state.isVideoFullscreen) },
            onCycleOrientationLock = onCycleOrientationLock,
            onHoldSpeedBoost = onHoldSpeedBoost,
            onEnterPip = onEnterPip,
            onCycleSpeed = onCycleVideoSpeed,
            onShowTracksSheet = onShowTracksSheet,
            onSelectTrack = onSelectTrack,
            onDisableSubtitles = onDisableSubtitles,
            onPickSubtitleFile = onPickSubtitleFile,
            onToggleAutoPlayNext = onToggleAutoPlayNext,
            onToggleBackgroundAudio = onToggleBackgroundAudio,
            onSetSubtitleSize = onSetSubtitleSize,
            onSetSubtitleBgOpacity = onSetSubtitleBgOpacity,
            onAdjustSubtitleOffset = onAdjustSubtitleOffset,
            onResetSubtitleOffset = onResetSubtitleOffset,
            onSetLoudnessGain = onSetLoudnessGain,
            onShowBookmarksSheet = onShowBookmarksSheet,
            modifier = modifier
        )
    } else {
        VideoLibraryView(
            state = state,
            onRequestPermissions = onRequestPermissions,
            onRescan = onRescan,
            onPlayVideo = { item -> onPlayVideo(item, state.filteredVideoItems) },
            onToggleFavorite = onToggleFavorite,
            onEditMetadata = onEditMetadata,
            onOpenStudioTools = onOpenStudioTools,
            onRemoveItem = onRemoveItem,
            onSearchChange = onSearchChange,
            onBrowseModeChange = onBrowseModeChange,
            onSelectFolder = onSelectFolder,
            onVideoSortChange = onVideoSortChange,
            contentBottomPadding = contentBottomPadding,
            modifier = modifier
        )
    }
}

@Composable
private fun VideoLibraryView(
    state: HydrogenUiState,
    onRequestPermissions: () -> Unit,
    onRescan: () -> Unit,
    onPlayVideo: (MediaItemEntity) -> Unit,
    onToggleFavorite: (MediaItemEntity) -> Unit,
    onEditMetadata: (MediaItemEntity) -> Unit,
    onOpenStudioTools: (MediaItemEntity) -> Unit,
    onRemoveItem: (MediaItemEntity) -> Unit,
    onSearchChange: (String) -> Unit,
    onBrowseModeChange: (VideoBrowseMode) -> Unit,
    onSelectFolder: (String?) -> Unit,
    onVideoSortChange: (LibrarySortMode) -> Unit,
    contentBottomPadding: Dp,
    modifier: Modifier = Modifier
) {
    val palette = LocalHydrogenPalette.current
    val listState = rememberLazyListState()
    val collapseFraction by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) 1f
            else (listState.firstVisibleItemScrollOffset / 150f).coerceIn(0f, 1f)
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 16.dp,
                bottom = contentBottomPadding
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "video_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            translationY = collapseFraction * 24.dp.toPx()
                            alpha = (1f - collapseFraction * 1.15f).coerceIn(0f, 1f)
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (state.videoBrowseMode == VideoBrowseMode.FOLDERS && state.selectedVideoFolder != null) {
                            IconButton(onClick = { onSelectFolder(null) }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back to folders",
                                    tint = palette.ink
                                )
                            }
                        }
                        Text(
                            text = state.selectedVideoFolder ?: stringResource(R.string.library_video),
                            style = MaterialTheme.typography.displayLarge,
                            color = palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.graphicsLayer {
                                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
                                val s = 1f - collapseFraction * 0.24f
                                scaleX = s
                                scaleY = s
                            }
                        )
                    }
                    GlassIconCapsule(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.rescan_library),
                        onClick = {
                            if (state.hasVideoPermission || state.hasPartialVisualPermission) onRescan()
                            else onRequestPermissions()
                        },
                        motionStyle = com.example.ui.components.IconMotionStyle.RADAR_SWEEP,
                        testTag = "video_rescan_button",
                        iconSize = 20.dp
                    )
                }
            }

            if (state.videoItems.isEmpty()) {
                item(key = "video_empty") {
                    GlassCapsule(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(32.dp),
                        elevation = 12.dp
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Image(
                                painter = painterResource(R.drawable.img_empty_artwork),
                                contentDescription = stringResource(R.string.empty_video_title),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 10f)
                            )
                            Column(
                                modifier = Modifier.padding(24.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = if (state.hasVideoPermission) {
                                        stringResource(R.string.empty_video_title)
                                    } else {
                                        stringResource(R.string.permission_home_title)
                                    },
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = palette.ink
                                )
                                Text(
                                    text = if (state.hasVideoPermission) {
                                        stringResource(R.string.empty_video_subtitle)
                                    } else {
                                        stringResource(R.string.permission_home_subtitle)
                                    },
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = palette.inkSecondary
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                GlassCapsuleButton(
                                    onClick = if (state.hasVideoPermission) onRescan else onRequestPermissions,
                                    isPrimary = true,
                                    testTag = "video_empty_action_button",
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    if (state.hasVideoPermission) {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = null,
                                            tint = AlabasterCard,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Text(
                                        text = if (state.hasVideoPermission) {
                                            stringResource(R.string.scan_again)
                                        } else {
                                            stringResource(R.string.allow_access)
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = AlabasterCard
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                item(key = "video_search") {
                    OutlinedTextField(
                        value = state.videoSearchQuery,
                        onValueChange = onSearchChange,
                        placeholder = { Text(stringResource(R.string.search_video_hint), color = palette.inkMuted) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = palette.inkMuted) },
                        trailingIcon = {
                            if (state.videoSearchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = palette.inkMuted)
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(50),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.primary,
                            unfocusedBorderColor = palette.glassBorderMid,
                            focusedContainerColor = palette.glassFillBottom,
                            unfocusedContainerColor = palette.glassFillBottom,
                            focusedTextColor = palette.ink,
                            unfocusedTextColor = palette.ink
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("video_search_input")
                    )
                }

                item(key = "video_filters") {
                    var showSortMenu by remember { mutableStateOf(false) }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            item {
                                SubtleTagChip(
                                    label = stringResource(R.string.filter_all),
                                    selected = state.videoBrowseMode == VideoBrowseMode.ALL,
                                    onClick = { onBrowseModeChange(VideoBrowseMode.ALL) },
                                    testTag = "video_filter_all"
                                )
                            }
                            item {
                                SubtleTagChip(
                                    label = stringResource(R.string.filter_favorites),
                                    selected = state.videoBrowseMode == VideoBrowseMode.FAVORITES,
                                    onClick = { onBrowseModeChange(VideoBrowseMode.FAVORITES) },
                                    testTag = "video_filter_favorites"
                                )
                            }
                            item {
                                SubtleTagChip(
                                    label = "Folders",
                                    selected = state.videoBrowseMode == VideoBrowseMode.FOLDERS,
                                    onClick = { onBrowseModeChange(VideoBrowseMode.FOLDERS) },
                                    testTag = "video_filter_folders"
                                )
                            }
                        }
                        Box {
                            GlassIconCapsule(
                                icon = Icons.Rounded.Sort,
                                contentDescription = "Sort videos",
                                onClick = { showSortMenu = true },
                                testTag = "video_sort_button",
                                iconSize = 20.dp
                            )
                            DropdownMenu(
                                expanded = showSortMenu,
                                onDismissRequest = { showSortMenu = false },
                                containerColor = palette.card
                            ) {
                                LibrarySortMode.entries.forEach { mode ->
                                    val selected = state.settings.videoSort == mode
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = mode.label,
                                                color = if (selected) palette.deepAccent else palette.ink
                                            )
                                        },
                                        onClick = {
                                            showSortMenu = false
                                            onVideoSortChange(mode)
                                        },
                                        modifier = Modifier.testTag("video_sort_${mode.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                }

                if (state.videoBrowseMode == VideoBrowseMode.FOLDERS && state.selectedVideoFolder == null) {
                    itemsIndexed(state.videoFolders, key = { _, it -> "vf_${it.first}" }) { idx, (folder, count) ->
                        StaggeredEntrance(index = idx, animKey = state.videoBrowseMode) {
                            GlassCapsule(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectFolder(folder) },
                                shape = RoundedCornerShape(22.dp),
                                elevation = 6.dp
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 18.dp, vertical = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Folder,
                                        contentDescription = null,
                                        tint = palette.deepAccent,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(folder, style = MaterialTheme.typography.titleMedium, color = palette.ink)
                                        Text(
                                            text = if (count == 1) "1 video" else "$count videos",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.inkMuted
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else if (state.filteredVideoItems.isEmpty()) {
                    item(key = "video_no_results") {
                        Text(
                            text = "No videos match your filter.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.inkMuted,
                            modifier = Modifier.padding(vertical = 32.dp)
                        )
                    }
                } else {
                    itemsIndexed(state.filteredVideoItems, key = { _, v -> v.id }) { idx, video ->
                        StaggeredEntrance(
                            index = idx.coerceAtMost(9),
                            animKey = "${state.videoBrowseMode}_${state.settings.videoSort}_${state.videoSearchQuery}"
                        ) {
                            VideoLibraryCard(
                                video = video,
                                onPlay = { onPlayVideo(video) },
                                onToggleFavorite = { onToggleFavorite(video) },
                                onEditMetadata = { onEditMetadata(video) },
                                onOpenStudioTools = { onOpenStudioTools(video) },
                                onRemove = { onRemoveItem(video) }
                            )
                        }
                    }
                }
            }
        }
        // Sleek frosted pinned bar fading in as the large display title collapses
        if (collapseFraction > 0.45f) {
            val barAlpha = ((collapseFraction - 0.45f) / 0.55f).coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .widthIn(max = 648.dp)
                    .graphicsLayer {
                        alpha = barAlpha
                        translationY = (1f - barAlpha) * -14.dp.toPx()
                    }
            ) {
                GlassCapsule(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(50),
                    elevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = state.selectedVideoFolder ?: stringResource(R.string.library_video),
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        GlassIconCapsule(
                            icon = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.rescan_library),
                            onClick = {
                                if (state.hasVideoPermission || state.hasPartialVisualPermission) onRescan()
                                else onRequestPermissions()
                            },
                            motionStyle = com.example.ui.components.IconMotionStyle.RADAR_SWEEP,
                            iconSize = 18.dp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoLibraryCard(
    video: MediaItemEntity,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEditMetadata: () -> Unit,
    onOpenStudioTools: () -> Unit,
    onRemove: () -> Unit
) {
    val palette = LocalHydrogenPalette.current
    var menuExpanded by remember { mutableStateOf(false) }
    GlassCapsule(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPlay),
        shape = RoundedCornerShape(24.dp),
        elevation = 8.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 8.6f)
            ) {
                MediaArtwork(
                    artworkPath = video.artworkPath,
                    contentDescription = video.title,
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.42f))
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(VideoGlassFill),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Play video",
                        tint = palette.highlight,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(50))
                        .background(VideoGlassFill)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = formatDuration(video.durationMs),
                        style = TabularTimestampStyle,
                        color = VideoIvoryText
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = video.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.ink,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${video.displayFolder} · ${video.artist}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (video.isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (video.isFavorite) palette.deepAccent else palette.inkSecondary,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Video options",
                            tint = palette.inkSecondary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = palette.card
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.studio_tools), color = palette.ink) },
                            leadingIcon = { Icon(Icons.Rounded.ContentCut, contentDescription = null, tint = palette.deepAccent) },
                            onClick = {
                                menuExpanded = false
                                onOpenStudioTools()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.edit_details), color = palette.ink) },
                            leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null, tint = palette.deepAccent) },
                            onClick = {
                                menuExpanded = false
                                onEditMetadata()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.remove_from_library), color = palette.ink) },
                            leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = palette.inkMuted) },
                            onClick = {
                                menuExpanded = false
                                onRemove()
                            }
                        )
                    }
                }
            }
        }
    }
}

@kotlin.OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@OptIn(UnstableApi::class)
@Composable
private fun CinemaVideoPlayerView(
    video: MediaItemEntity,
    state: HydrogenUiState,
    player: Player?,
    onBack: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    onSeekBy: (Long) -> Unit,
    onSkipNextVideo: () -> Unit,
    onSkipPreviousVideo: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleEdgeLighting: () -> Unit,
    onToggleAspectMode: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onCycleOrientationLock: () -> Unit,
    onHoldSpeedBoost: (Boolean) -> Unit,
    onEnterPip: () -> Unit,
    onCycleSpeed: () -> Unit,
    onShowTracksSheet: (Boolean) -> Unit,
    onSelectTrack: (MediaTrackInfo) -> Unit,
    onDisableSubtitles: () -> Unit,
    onPickSubtitleFile: () -> Unit,
    onToggleAutoPlayNext: () -> Unit,
    onToggleBackgroundAudio: () -> Unit,
    onSetSubtitleSize: (SubtitleSizeOption) -> Unit,
    onSetSubtitleBgOpacity: (Float) -> Unit,
    onAdjustSubtitleOffset: (Long) -> Unit,
    onResetSubtitleOffset: () -> Unit,
    onSetLoudnessGain: (Int) -> Unit,
    onShowBookmarksSheet: (Boolean) -> Unit = {},
    positionFlow: StateFlow<Long>? = null,
    bassEnergyFlow: StateFlow<Float>? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }
    val haptic = LocalHapticFeedback.current

    var controlsVisible by remember { mutableStateOf(true) }
    var touchLocked by remember { mutableStateOf(false) }

    var brightnessHudValue by remember { mutableStateOf<Float?>(null) }
    var volumeHudValue by remember { mutableStateOf<Float?>(null) }
    var seekRippleText by remember { mutableStateOf<String?>(null) }
    var aspectToastText by remember { mutableStateOf<String?>(null) }
    var scrubDeltaMs by remember { mutableLongStateOf(0L) }
    var scrubStartPosMs by remember { mutableLongStateOf(0L) }
    var isHorizontalScrubbing by remember { mutableStateOf(false) }

    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    var currentBrightness by remember {
        mutableFloatStateOf(
            activity?.window?.attributes?.screenBrightness?.takeIf { it > 0f } ?: 0.5f
        )
    }

    val palette = LocalHydrogenPalette.current
    val adaptiveAccent = state.artworkAccentArgb?.let { Color(it) } ?: palette.highlight
    val doubleTapSeekSec = state.settings.doubleTapSeekSec.coerceIn(5, 60)
    val durationMs = state.durationMs.coerceAtLeast(video.durationMs).coerceAtLeast(1L)

    BackHandler(enabled = !touchLocked) {
        if (state.isVideoFullscreen) {
            onToggleFullscreen()
        } else {
            onBack()
        }
    }

    DisposableEffect(state.isVideoFullscreen, state.videoOrientationLock) {
        activity?.requestedOrientation = when (state.videoOrientationLock) {
            OrientationLockMode.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            OrientationLockMode.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
            OrientationLockMode.AUTO -> if (state.isVideoFullscreen) {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            } else {
                ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    LaunchedEffect(video.id) {
        zoomScale = 1f
        panOffset = Offset.Zero
    }

    LaunchedEffect(controlsVisible, state.isPlaying, touchLocked) {
        if (controlsVisible && state.isPlaying && !touchLocked) {
            delay(4000L)
            controlsVisible = false
        }
    }

    LaunchedEffect(seekRippleText) {
        if (seekRippleText != null) {
            delay(750L)
            seekRippleText = null
        }
    }

    LaunchedEffect(aspectToastText) {
        if (aspectToastText != null) {
            delay(1100L)
            aspectToastText = null
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CinemaEspresso)
            // Release observer for long-press 2× speed boost
            .pointerInput(state.isHoldSpeedBoostActive) {
                if (!state.isHoldSpeedBoostActive) return@pointerInput
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.type == PointerEventType.Release || event.changes.none { it.pressed }) {
                            onHoldSpeedBoost(false)
                            break
                        }
                    }
                }
            }
            // Pinch-to-zoom & pan when zoomed
            .pointerInput(touchLocked, state.isInPipMode) {
                if (touchLocked || state.isInPipMode) return@pointerInput
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val pointerCount = event.changes.count { it.pressed }
                        if (pointerCount >= 2 || zoomScale > 1.05f) {
                            val zoomChange = event.calculateZoom()
                            val panChange = event.calculatePan()
                            val nextScale = (zoomScale * zoomChange).coerceIn(1f, 4f)
                            if (nextScale != zoomScale || pointerCount >= 2) {
                                zoomScale = nextScale
                            }
                            if (zoomScale > 1.05f) {
                                val maxX = size.width * (zoomScale - 1f) * 0.5f
                                val maxY = size.height * (zoomScale - 1f) * 0.5f
                                panOffset = Offset(
                                    x = (panOffset.x + panChange.x).coerceIn(-maxX, maxX),
                                    y = (panOffset.y + panChange.y).coerceIn(-maxY, maxY)
                                )
                            } else {
                                panOffset = Offset.Zero
                            }
                            if (pointerCount >= 2) {
                                event.changes.forEach { it.consume() }
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            }
            // Tap / Double-tap seek / Long-press 2× speed boost
            .pointerInput(touchLocked, state.isInPipMode, doubleTapSeekSec) {
                if (state.isInPipMode) return@pointerInput
                detectTapGestures(
                    onTap = {
                        if (!touchLocked) controlsVisible = !controlsVisible
                    },
                    onDoubleTap = { offset ->
                        if (touchLocked) return@detectTapGestures
                        val isLeft = offset.x < size.width / 2f
                        val deltaMs = doubleTapSeekSec * 1000L
                        if (isLeft) {
                            onSeekBy(-deltaMs)
                            seekRippleText = "−${doubleTapSeekSec}s"
                        } else {
                            onSeekBy(deltaMs)
                            seekRippleText = "+${doubleTapSeekSec}s"
                        }
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    },
                    onLongPress = {
                        if (!touchLocked) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onHoldSpeedBoost(true)
                        }
                    }
                )
            }
            // Horizontal swipe-to-seek (only when not zoomed in)
            .pointerInput(touchLocked, state.isInPipMode, zoomScale, durationMs) {
                if (touchLocked || state.isInPipMode || zoomScale > 1.05f) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = {
                        isHorizontalScrubbing = true
                        scrubStartPosMs = positionFlow?.value ?: state.positionMs
                        scrubDeltaMs = 0L
                    },
                    onDragEnd = {
                        if (isHorizontalScrubbing && abs(scrubDeltaMs) >= 500L) {
                            val target = (scrubStartPosMs + scrubDeltaMs).coerceIn(0L, durationMs)
                            onSeek(target)
                        }
                        isHorizontalScrubbing = false
                        scrubDeltaMs = 0L
                    },
                    onDragCancel = {
                        isHorizontalScrubbing = false
                        scrubDeltaMs = 0L
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        val widthPx = size.width.coerceAtLeast(1).toFloat()
                        val deltaMs = ((dragAmount / widthPx) * 90_000f).toLong()
                        scrubDeltaMs = (scrubDeltaMs + deltaMs).coerceIn(-scrubStartPosMs, durationMs - scrubStartPosMs)
                    }
                )
            }
            // Vertical brightness (left) & volume (right) drag (only when not zoomed in)
            .pointerInput(touchLocked, state.isInPipMode, zoomScale) {
                if (touchLocked || state.isInPipMode || zoomScale > 1.05f) return@pointerInput
                detectVerticalDragGestures(
                    onDragEnd = {
                        brightnessHudValue = null
                        volumeHudValue = null
                    },
                    onDragCancel = {
                        brightnessHudValue = null
                        volumeHudValue = null
                    },
                    onVerticalDrag = { change, dragAmount ->
                        val delta = (-dragAmount / (size.height.coerceAtLeast(1) * 0.65f))
                        if (change.position.x < size.width / 2f) {
                            currentBrightness = (currentBrightness + delta).coerceIn(0.05f, 1.0f)
                            activity?.window?.let { win ->
                                val attrs = win.attributes
                                attrs.screenBrightness = currentBrightness
                                win.attributes = attrs
                            }
                            brightnessHudValue = currentBrightness
                        } else if (audioManager != null) {
                            val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                            val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                            val targetNorm = ((curVol.toFloat() / maxVol) + delta).coerceIn(0f, 1f)
                            val targetVol = (targetNorm * maxVol).toInt().coerceIn(0, maxVol)
                            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, 0)
                            volumeHudValue = targetNorm
                        }
                    }
                )
            }
    ) {
        if (player != null) {
            val playerContainerModifier = when (state.videoAspectMode) {
                VideoAspectMode.RATIO_16_9 -> Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                VideoAspectMode.RATIO_4_3 -> Modifier
                    .align(Alignment.Center)
                    .fillMaxHeight()
                    .aspectRatio(4f / 3f)
                else -> Modifier.fillMaxSize()
            }
            val targetResizeMode = when (state.videoAspectMode) {
                VideoAspectMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                VideoAspectMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                VideoAspectMode.STRETCH -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                VideoAspectMode.RATIO_16_9 -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                VideoAspectMode.RATIO_4_3 -> AspectRatioFrameLayout.RESIZE_MODE_FILL
            }
            val bgAlpha = (state.settings.subtitleBgOpacity.coerceIn(0f, 1f) * 255).roundToInt()
            val captionStyle = remember(bgAlpha) {
                CaptionStyleCompat(
                    Color.White.toArgb(),
                    android.graphics.Color.argb(bgAlpha, 0, 0, 0),
                    android.graphics.Color.TRANSPARENT,
                    CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW,
                    android.graphics.Color.BLACK,
                    null
                )
            }
            val subFraction = state.settings.subtitleSizeOption.captionFraction

            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                        this.player = player
                        resizeMode = targetResizeMode
                        subtitleView?.apply {
                            setStyle(captionStyle)
                            setFractionalTextSize(subFraction)
                        }
                    }
                },
                update = { view ->
                    view.player = player
                    view.resizeMode = targetResizeMode
                    view.subtitleView?.apply {
                        setStyle(captionStyle)
                        setFractionalTextSize(subFraction)
                    }
                },
                modifier = playerContainerModifier.graphicsLayer {
                    scaleX = zoomScale
                    scaleY = zoomScale
                    translationX = panOffset.x
                    translationY = panOffset.y
                }
            )
        }

        // Long-press 2× speed boost indicator
        AnimatedVisibility(
            visible = state.isHoldSpeedBoostActive && !state.isInPipMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 74.dp)
        ) {
            GlassCapsule(shape = RoundedCornerShape(50), darkCinema = true, elevation = 10.dp) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FastForward,
                        contentDescription = null,
                        tint = palette.highlight,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "2× Speed",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.highlight
                    )
                }
            }
        }

        // Reset zoom chip when zoomed in
        AnimatedVisibility(
            visible = zoomScale > 1.05f && !state.isInPipMode && !touchLocked,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 74.dp)
        ) {
            GlassCapsule(
                shape = RoundedCornerShape(50),
                darkCinema = true,
                elevation = 10.dp,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable {
                        zoomScale = 1f
                        panOffset = Offset.Zero
                    }
                    .testTag("video_reset_zoom_chip")
            ) {
                Text(
                    text = "${"%.1f".format(zoomScale)}× · Reset zoom",
                    style = TabularTimestampStyle,
                    color = palette.highlight,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }

        // Live horizontal swipe-to-seek preview pill
        AnimatedVisibility(
            visible = isHorizontalScrubbing && !state.isInPipMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            val targetMs = (scrubStartPosMs + scrubDeltaMs).coerceIn(0L, durationMs)
            val sign = if (scrubDeltaMs >= 0) "+" else "−"
            GlassCapsule(shape = RoundedCornerShape(50), darkCinema = true, elevation = 12.dp) {
                Text(
                    text = "$sign${formatDuration(abs(scrubDeltaMs))} · ${formatDuration(targetMs)}",
                    style = MaterialTheme.typography.headlineSmall,
                    color = palette.highlight,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                )
            }
        }

        // Double-tap seek / aspect ratio champagne feedback pill
        val centerPillText = seekRippleText ?: aspectToastText
        AnimatedVisibility(
            visible = centerPillText != null && !isHorizontalScrubbing && !state.isInPipMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            GlassCapsule(shape = RoundedCornerShape(50), darkCinema = true, elevation = 10.dp) {
                Text(
                    text = centerPillText.orEmpty(),
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.highlight,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                )
            }
        }

        // Left brightness vertical frosted indicator
        AnimatedVisibility(
            visible = brightnessHudValue != null && !state.isInPipMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 24.dp)
        ) {
            VerticalGestureHud(
                icon = Icons.Rounded.BrightnessHigh,
                value = brightnessHudValue ?: 0.5f
            )
        }

        // Right volume vertical frosted indicator
        AnimatedVisibility(
            visible = volumeHudValue != null && !state.isInPipMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 24.dp)
        ) {
            VerticalGestureHud(
                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                value = volumeHudValue ?: 0.5f
            )
        }

        // Minimal unlock capsule when gestures & HUD are locked
        if (touchLocked && !state.isInPipMode) {
            GlassIconCapsule(
                icon = Icons.Rounded.Lock,
                contentDescription = "Unlock screen controls",
                onClick = {
                    touchLocked = false
                    controlsVisible = true
                },
                active = true,
                darkCinema = true,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(16.dp)
                    .testTag("video_unlock_button")
            )
        }

        AnimatedVisibility(
            visible = controlsVisible && !touchLocked && !state.isInPipMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0x99120F0C),
                                Color.Transparent,
                                Color.Transparent,
                                Color(0xB3120F0C)
                            )
                        )
                    )
            ) {
                // Top Glass Capsule Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlassIconCapsule(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to videos",
                        onClick = {
                            if (state.isVideoFullscreen) onToggleFullscreen() else onBack()
                        },
                        darkCinema = true,
                        testTag = "video_back_button"
                    )
                    GlassCapsule(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(50),
                        darkCinema = true,
                        elevation = 0.dp
                    ) {
                        Text(
                            text = video.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = VideoIvoryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                    GlassIconCapsule(
                        icon = Icons.Rounded.BookmarkBorder,
                        contentDescription = "Bookmarks",
                        onClick = { onShowBookmarksSheet(true) },
                        darkCinema = true,
                        testTag = "video_bookmarks_button"
                    )
                    GlassIconCapsule(
                        icon = Icons.Rounded.Subtitles,
                        contentDescription = "Subtitles and audio tracks",
                        onClick = { onShowTracksSheet(true) },
                        darkCinema = true,
                        testTag = "video_tracks_button"
                    )
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        GlassIconCapsule(
                            icon = Icons.Rounded.PictureInPictureAlt,
                            contentDescription = "Picture in picture",
                            onClick = onEnterPip,
                            darkCinema = true,
                            testTag = "video_pip_button"
                        )
                    }
                    GlassIconCapsule(
                        icon = Icons.Rounded.LockOpen,
                        contentDescription = "Lock touch controls",
                        onClick = { touchLocked = true },
                        darkCinema = true,
                        testTag = "video_lock_button"
                    )
                }

                // Bottom Floating Espresso Glass Capsule Controls
                GlassCapsule(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 18.dp)
                        .widthIn(max = 640.dp)
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(30.dp),
                    darkCinema = true,
                    elevation = 16.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WaveProgressBar(
                            positionMs = state.positionMs,
                            durationMs = state.durationMs.coerceAtLeast(video.durationMs),
                            isPlaying = state.isPlaying,
                            bassEnergy = state.bassEnergy,
                            onSeek = onSeek,
                            darkCinema = true,
                            accentColor = adaptiveAccent,
                            testTag = "video_wave_progress",
                            positionFlow = positionFlow,
                            bassEnergyFlow = bassEnergyFlow
                        )
                        val controlScope = rememberCoroutineScope()
                        val reducedMotion = rememberReducedMotion()
                        var videoPlayPulse by remember { mutableIntStateOf(0) }
                        val prevNudge = remember { Animatable(0f) }
                        var rewindSpinTarget by remember { mutableFloatStateOf(0f) }
                        var forwardSpinTarget by remember { mutableFloatStateOf(0f) }
                        val rewindSpin by animateFloatAsState(
                            targetValue = rewindSpinTarget,
                            animationSpec = spring(dampingRatio = 0.52f, stiffness = 300f),
                            label = "video_rewind_spin"
                        )
                        val forwardSpin by animateFloatAsState(
                            targetValue = forwardSpinTarget,
                            animationSpec = spring(dampingRatio = 0.52f, stiffness = 300f),
                            label = "video_forward_spin"
                        )
                        val rewindGhost = remember { Animatable(1f) }
                        val forwardGhost = remember { Animatable(1f) }
                        val fullscreenPop = remember { Animatable(1f) }
                        var fullscreenInitialized by remember { mutableStateOf(false) }
                        LaunchedEffect(state.isVideoFullscreen) {
                            if (!fullscreenInitialized) {
                                fullscreenInitialized = true
                                return@LaunchedEffect
                            }
                            if (reducedMotion) return@LaunchedEffect
                            fullscreenPop.snapTo(if (state.isVideoFullscreen) 1.32f else 0.76f)
                            fullscreenPop.animateTo(1f, spring(dampingRatio = 0.44f, stiffness = 380f))
                        }
                        val nextNudge = remember { Animatable(0f) }
                        val playInteraction = remember { MutableInteractionSource() }
                        val prevInteraction = remember { MutableInteractionSource() }
                        val rewindInteraction = remember { MutableInteractionSource() }
                        val forwardInteraction = remember { MutableInteractionSource() }
                        val nextInteraction = remember { MutableInteractionSource() }
                        val fullscreenInteraction = remember { MutableInteractionSource() }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                GlassCapsuleButton(
                                    onClick = onCycleSpeed,
                                    darkCinema = true,
                                    testTag = "video_speed_button"
                                ) {
                                    AnimatedValueLabel(
                                        text = "${state.settings.videoPlaybackSpeed}x".replace(".0x", "x")
                                    ) { speedLabel ->
                                        Text(
                                            text = speedLabel,
                                            style = TabularTimestampStyle,
                                            color = palette.highlight
                                        )
                                    }
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        if (!reducedMotion) {
                                            controlScope.launch {
                                                prevNudge.snapTo(-6f)
                                                prevNudge.animateTo(0f, spring(dampingRatio = 0.52f, stiffness = 460f))
                                            }
                                        }
                                        onSkipPreviousVideo()
                                    },
                                    interactionSource = prevInteraction,
                                    modifier = Modifier
                                        .pressSpring(prevInteraction, pressedScale = 0.86f)
                                        .testTag("video_prev_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SkipPrevious,
                                        contentDescription = "Previous video",
                                        tint = VideoIvoryText,
                                        modifier = Modifier
                                            .size(22.dp)
                                            .graphicsLayer { translationX = prevNudge.value.dp.toPx() }
                                    )
                                }
                                Box(contentAlignment = Alignment.Center) {
                                    if (rewindGhost.value < 0.99f) {
                                        Text(
                                            text = "-${doubleTapSeekSec}s",
                                            style = TabularTimestampStyle,
                                            color = palette.highlight,
                                            modifier = Modifier.graphicsLayer {
                                                val t = rewindGhost.value
                                                translationX = (-14f - 28f * t).dp.toPx()
                                                translationY = (-16f - 10f * t).dp.toPx()
                                                alpha = (1f - t).coerceIn(0f, 1f)
                                                val s = 0.85f + 0.30f * t
                                                scaleX = s
                                                scaleY = s
                                            }
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            if (!reducedMotion) {
                                                rewindSpinTarget -= 360f
                                                controlScope.launch {
                                                    rewindGhost.snapTo(0f)
                                                    rewindGhost.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
                                                }
                                            }
                                            onSeekBy(-(doubleTapSeekSec * 1000L))
                                        },
                                        interactionSource = rewindInteraction,
                                        modifier = Modifier
                                            .pressSpring(rewindInteraction, pressedScale = 0.84f)
                                            .testTag("video_rewind_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Replay10,
                                            contentDescription = "Rewind $doubleTapSeekSec seconds",
                                            tint = VideoIvoryText,
                                            modifier = Modifier
                                                .size(24.dp)
                                                .graphicsLayer { rotationZ = if (reducedMotion) 0f else rewindSpin }
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier.size(66.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    PlayPulseRingOverlay(
                                        trigger = videoPlayPulse,
                                        color = palette.highlight,
                                        size = 66.dp
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(54.dp)
                                            .pressSpring(playInteraction, pressedScale = 0.90f)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(palette.highlight, palette.primary, palette.deepAccent)
                                                )
                                            )
                                            .goldSheenSweep(trigger = videoPlayPulse)
                                            .testTag("video_play_pause_button")
                                            .clickable(
                                                interactionSource = playInteraction,
                                                indication = null
                                            ) {
                                                videoPlayPulse++
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onTogglePlayPause()
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        PlayPauseMorphIcon(
                                            isPlaying = state.isPlaying,
                                            tint = AlabasterCard,
                                            size = 28.dp
                                        )
                                    }
                                }
                                Box(contentAlignment = Alignment.Center) {
                                    if (forwardGhost.value < 0.99f) {
                                        Text(
                                            text = "+${doubleTapSeekSec}s",
                                            style = TabularTimestampStyle,
                                            color = palette.highlight,
                                            modifier = Modifier.graphicsLayer {
                                                val t = forwardGhost.value
                                                translationX = (14f + 28f * t).dp.toPx()
                                                translationY = (-16f - 10f * t).dp.toPx()
                                                alpha = (1f - t).coerceIn(0f, 1f)
                                                val s = 0.85f + 0.30f * t
                                                scaleX = s
                                                scaleY = s
                                            }
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            if (!reducedMotion) {
                                                forwardSpinTarget += 360f
                                                controlScope.launch {
                                                    forwardGhost.snapTo(0f)
                                                    forwardGhost.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
                                                }
                                            }
                                            onSeekBy(doubleTapSeekSec * 1000L)
                                        },
                                        interactionSource = forwardInteraction,
                                        modifier = Modifier
                                            .pressSpring(forwardInteraction, pressedScale = 0.84f)
                                            .testTag("video_forward_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Forward10,
                                            contentDescription = "Forward $doubleTapSeekSec seconds",
                                            tint = VideoIvoryText,
                                            modifier = Modifier
                                                .size(24.dp)
                                                .graphicsLayer { rotationZ = if (reducedMotion) 0f else forwardSpin }
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        if (!reducedMotion) {
                                            controlScope.launch {
                                                nextNudge.snapTo(6f)
                                                nextNudge.animateTo(0f, spring(dampingRatio = 0.52f, stiffness = 460f))
                                            }
                                        }
                                        onSkipNextVideo()
                                    },
                                    interactionSource = nextInteraction,
                                    modifier = Modifier
                                        .pressSpring(nextInteraction, pressedScale = 0.86f)
                                        .testTag("video_next_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SkipNext,
                                        contentDescription = "Next video",
                                        tint = VideoIvoryText,
                                        modifier = Modifier
                                            .size(22.dp)
                                            .graphicsLayer { translationX = nextNudge.value.dp.toPx() }
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                val edgeInteraction = remember { MutableInteractionSource() }
                                IconButton(
                                    onClick = onToggleEdgeLighting,
                                    interactionSource = edgeInteraction,
                                    modifier = Modifier.pressSpring(edgeInteraction, pressedScale = 0.86f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = stringResource(R.string.edge_lighting),
                                        tint = if (state.settings.edgeLightingEnabled) palette.highlight else VideoMutedText,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val modes = VideoAspectMode.entries
                                        val nextMode = modes[(state.videoAspectMode.ordinal + 1) % modes.size]
                                        aspectToastText = nextMode.label
                                        onToggleAspectMode()
                                    },
                                    modifier = Modifier.testTag("video_aspect_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AspectRatio,
                                        contentDescription = "Cycle aspect ratio",
                                        tint = if (state.videoAspectMode != VideoAspectMode.FIT) palette.highlight else VideoMutedText,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val locks = OrientationLockMode.entries
                                        val nextLock = locks[(state.videoOrientationLock.ordinal + 1) % locks.size]
                                        aspectToastText = "Rotation: ${nextLock.label}"
                                        onCycleOrientationLock()
                                    },
                                    modifier = Modifier.testTag("video_orientation_button")
                                ) {
                                    val lockIcon = when (state.videoOrientationLock) {
                                        OrientationLockMode.LANDSCAPE -> Icons.Rounded.ScreenLockLandscape
                                        OrientationLockMode.PORTRAIT -> Icons.Rounded.ScreenLockPortrait
                                        OrientationLockMode.AUTO -> Icons.Rounded.ScreenRotation
                                    }
                                    Icon(
                                        imageVector = lockIcon,
                                        contentDescription = "Orientation lock",
                                        tint = if (state.videoOrientationLock != OrientationLockMode.AUTO) palette.highlight else VideoMutedText,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                IconButton(onClick = onToggleFavorite) {
                                    Icon(
                                        imageVector = if (video.isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                        contentDescription = "Favorite",
                                        tint = if (video.isFavorite) palette.highlight else VideoMutedText,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                IconButton(
                                    onClick = onToggleFullscreen,
                                    interactionSource = fullscreenInteraction,
                                    modifier = Modifier
                                        .pressSpring(fullscreenInteraction, pressedScale = 0.84f)
                                        .testTag("video_fullscreen_button")
                                ) {
                                    Icon(
                                        imageVector = if (state.isVideoFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                                        contentDescription = "Toggle fullscreen",
                                        tint = VideoIvoryText,
                                        modifier = Modifier
                                            .size(21.dp)
                                            .graphicsLayer {
                                                scaleX = fullscreenPop.value
                                                scaleY = fullscreenPop.value
                                            }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (state.showTracksSheet && !state.isInPipMode) {
        val sliderColors = SliderDefaults.colors(
            thumbColor = palette.highlight,
            activeTrackColor = palette.highlight,
            inactiveTrackColor = VideoMutedText.copy(alpha = 0.3f)
        )
        ModalBottomSheet(
            onDismissRequest = { onShowTracksSheet(false) },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = CinemaEspresso,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Audio, Subtitles & Playback",
                    style = MaterialTheme.typography.headlineMedium,
                    color = VideoIvoryText
                )

                Text(
                    text = "AUDIO TRACKS",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.highlight
                )
                if (state.availableAudioTracks.isEmpty()) {
                    Text("Default audio track active", style = MaterialTheme.typography.bodySmall, color = VideoMutedText)
                } else {
                    state.availableAudioTracks.forEach { track ->
                        TrackSelectRow(
                            icon = Icons.Rounded.Audiotrack,
                            label = track.label,
                            selected = track.isSelected,
                            onClick = { onSelectTrack(track) }
                        )
                    }
                }

                // Dialogue / Loudness Boost
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "DIALOGUE / LOUDNESS BOOST",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.highlight
                        )
                        Text(
                            text = "+%.1f dB".format(state.settings.loudnessGainMb / 100f),
                            style = TabularTimestampStyle,
                            color = VideoIvoryText
                        )
                    }
                    Slider(
                        value = state.settings.loudnessGainMb.toFloat(),
                        onValueChange = { onSetLoudnessGain(it.roundToInt()) },
                        valueRange = 0f..1000f,
                        colors = sliderColors,
                        modifier = Modifier.testTag("video_loudness_slider")
                    )
                }

                HorizontalDivider(color = VideoMutedText.copy(alpha = 0.25f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "SUBTITLES",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.highlight
                    )
                    TextButton(onClick = {
                        onShowTracksSheet(false)
                        onPickSubtitleFile()
                    }) {
                        Text("Load .srt / .vtt", color = palette.highlight)
                    }
                }

                TrackSelectRow(
                    icon = Icons.Rounded.Close,
                    label = "Off",
                    selected = state.availableSubtitleTracks.none { it.isSelected },
                    onClick = onDisableSubtitles
                )
                state.availableSubtitleTracks.forEach { sub ->
                    TrackSelectRow(
                        icon = Icons.Rounded.Subtitles,
                        label = sub.label,
                        selected = sub.isSelected,
                        onClick = { onSelectTrack(sub) }
                    )
                }

                // Subtitle Size
                Text(
                    text = "SUBTITLE SIZE",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.highlight
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SubtitleSizeOption.entries.forEach { opt ->
                        SubtleTagChip(
                            label = opt.label,
                            selected = state.settings.subtitleSizeOption == opt,
                            onClick = { onSetSubtitleSize(opt) },
                            testTag = "video_sub_size_${opt.name.lowercase()}"
                        )
                    }
                }

                // Subtitle Background Opacity
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "SUBTITLE BACKGROUND",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.highlight
                        )
                        Text(
                            text = "${(state.settings.subtitleBgOpacity * 100).roundToInt()}%",
                            style = TabularTimestampStyle,
                            color = VideoIvoryText
                        )
                    }
                    Slider(
                        value = state.settings.subtitleBgOpacity,
                        onValueChange = onSetSubtitleBgOpacity,
                        valueRange = 0f..1f,
                        colors = sliderColors,
                        modifier = Modifier.testTag("video_sub_opacity_slider")
                    )
                }

                // Subtitle Timing Offset
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "SUBTITLE SYNC",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.highlight
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onAdjustSubtitleOffset(-500L) }) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Delay subtitles", tint = VideoIvoryText)
                        }
                        Text(
                            text = if (state.settings.subtitleOffsetMs == 0L) "0.0s"
                            else "%+.1fs".format(state.settings.subtitleOffsetMs / 1000f),
                            style = TabularTimestampStyle,
                            color = palette.highlight
                        )
                        IconButton(onClick = { onAdjustSubtitleOffset(500L) }) {
                            Icon(Icons.Rounded.Add, contentDescription = "Advance subtitles", tint = VideoIvoryText)
                        }
                        if (state.settings.subtitleOffsetMs != 0L) {
                            IconButton(onClick = onResetSubtitleOffset) {
                                Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset subtitle sync", tint = VideoMutedText)
                            }
                        }
                    }
                }

                HorizontalDivider(color = VideoMutedText.copy(alpha = 0.25f))

                // Auto-play next & Background video audio
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Auto-play next video", style = MaterialTheme.typography.bodyLarge, color = VideoIvoryText)
                    Switch(
                        checked = state.settings.autoPlayNextVideo,
                        onCheckedChange = { onToggleAutoPlayNext() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = CinemaEspresso,
                            checkedTrackColor = palette.highlight
                        )
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Keep audio in background", style = MaterialTheme.typography.bodyLarge, color = VideoIvoryText)
                    Switch(
                        checked = state.settings.backgroundVideoAudio,
                        onCheckedChange = { onToggleBackgroundAudio() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = CinemaEspresso,
                            checkedTrackColor = palette.highlight
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun VerticalGestureHud(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: Float
) {
    val palette = LocalHydrogenPalette.current
    GlassCapsule(shape = RoundedCornerShape(50), darkCinema = true, elevation = 10.dp) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.highlight,
                modifier = Modifier.size(20.dp)
            )
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(100.dp)
                    .clip(RoundedCornerShape(50))
                    .background(VideoIvoryText.copy(alpha = 0.22f)),
                contentAlignment = Alignment.BottomCenter
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(value.coerceIn(0.05f, 1f))
                        .clip(RoundedCornerShape(50))
                        .background(palette.highlight)
                )
            }
        }
    }
}

@Composable
private fun TrackSelectRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalHydrogenPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) palette.primary.copy(alpha = 0.20f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) palette.highlight else VideoMutedText,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (selected) palette.highlight else VideoIvoryText
        )
    }
}
