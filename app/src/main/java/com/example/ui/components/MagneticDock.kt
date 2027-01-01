package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.Animatable
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.StateFlow
import androidx.compose.ui.unit.dp
import com.example.data.HydrogenTab
import com.example.data.MediaItemEntity
import com.example.ui.theme.AlabasterCard
import com.example.ui.theme.LocalHydrogenPalette
import kotlin.math.abs

private data class DockEntry(
    val tab: HydrogenTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val DockEntries = listOf(
    DockEntry(HydrogenTab.HOME, "Home", Icons.Rounded.Home, Icons.Outlined.Home, "dock_home"),
    DockEntry(HydrogenTab.MUSIC, "Music", Icons.Rounded.MusicNote, Icons.Outlined.MusicNote, "dock_music"),
    DockEntry(HydrogenTab.VIDEO, "Video", Icons.Rounded.PlayCircle, Icons.Outlined.PlayCircleOutline, "dock_video")
)

/**
 * Floating translucent frosted-glass Magnetic Dock featuring:
 * - Elastic stretch-and-settle pill indicator
 * - Interactive drag-to-scrub tab switching with haptic detents
 * - Luminous top-edge sheen harmonized to the active ThemeAccent
 */
@Composable
fun MagneticDock(
    selectedTab: HydrogenTab,
    onSelectTab: (HydrogenTab) -> Unit,
    modifier: Modifier = Modifier,
    darkCinema: Boolean = false
) {
    val palette = LocalHydrogenPalette.current
    val useDark = darkCinema || palette.isDark
    val haptic = LocalHapticFeedback.current
    val selectedIndex = DockEntries.indexOfFirst { it.tab == selectedTab }.coerceAtLeast(0)
    var lastDragIndex by remember(selectedIndex) { mutableIntStateOf(selectedIndex) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        GlassCapsule(
            modifier = Modifier
                .widthIn(max = 380.dp)
                .fillMaxWidth()
                .height(64.dp),
            shape = RoundedCornerShape(50),
            darkCinema = darkCinema,
            elevation = if (useDark) 14.dp else 12.dp
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .padding(5.dp)
                    .pointerInput(selectedTab) {
                        detectHorizontalDragGestures(
                            onHorizontalDrag = { change, _ ->
                                val idx = ((change.position.x / size.width.coerceAtLeast(1)) * DockEntries.size)
                                    .toInt()
                                    .coerceIn(0, DockEntries.lastIndex)
                                if (idx != lastDragIndex) {
                                    lastDragIndex = idx
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectTab(DockEntries[idx].tab)
                                }
                            }
                        )
                    }
            ) {
                val segmentWidth = maxWidth / DockEntries.size
                // Dual-edge elastic spring: leading edge moves faster than trailing edge for stretch-and-settle
                val targetLeft = segmentWidth * selectedIndex
                val animatedLeft by animateDpAsState(
                    targetValue = targetLeft,
                    animationSpec = spring(dampingRatio = 0.56f, stiffness = 400f),
                    label = "dock_pill_left"
                )
                val animatedLag by animateDpAsState(
                    targetValue = targetLeft,
                    animationSpec = spring(dampingRatio = 0.70f, stiffness = 230f),
                    label = "dock_pill_lag"
                )
                val pillStart = minOf(animatedLeft, animatedLag)
                val stretch = abs((animatedLeft - animatedLag).value).dp.coerceAtMost(segmentWidth * 0.58f)
                val stretchFrac = (stretch.value / segmentWidth.value.coerceAtLeast(1f)).coerceIn(0f, 0.58f)

                Box(
                    modifier = Modifier
                        .offset { IntOffset(pillStart.roundToPx(), 0) }
                        .width(segmentWidth + stretch)
                        .fillMaxHeight()
                        .graphicsLayer {
                            scaleY = 1f - stretchFrac * 0.16f
                        }
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (useDark) {
                                Brush.linearGradient(
                                    listOf(palette.deepAccent.copy(alpha = 0.50f), palette.primary.copy(alpha = 0.34f))
                                )
                            } else {
                                Brush.linearGradient(
                                    listOf(palette.highlight.copy(alpha = 0.64f), palette.primary.copy(alpha = 0.34f))
                                )
                            }
                        )
                        .border(
                            width = 0.9.dp,
                            brush = Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = if (useDark) 0.28f else 0.72f), Color.Transparent)
                            ),
                            shape = RoundedCornerShape(50)
                        )
                )

                val dockScope = rememberCoroutineScope()
                val dockReducedMotion = rememberReducedMotion()
                Row(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
                    DockEntries.forEach { entry ->
                        val isSelected = entry.tab == selectedTab
                        val itemScale by animateFloatAsState(
                            targetValue = if (isSelected) 1.07f else 0.94f,
                            animationSpec = spring(dampingRatio = 0.50f, stiffness = 420f),
                            label = "dock_item_scale"
                        )
                        val contentColor by animateColorAsState(
                            targetValue = when {
                                isSelected && useDark -> palette.highlight
                                isSelected -> palette.ink
                                useDark -> Color(0xFFD6CEC0)
                                else -> palette.inkSecondary
                            },
                            label = "dock_item_color"
                        )

                        val iconOffsetX = remember { Animatable(0f) }
                        val iconOffsetY = remember { Animatable(0f) }
                        val iconRot = remember { Animatable(0f) }
                        val iconPop = remember { Animatable(1f) }

                        fun playTabReaction() {
                            if (dockReducedMotion) return
                            dockScope.launch {
                                iconPop.snapTo(1.30f)
                                iconPop.animateTo(1f, spring(dampingRatio = 0.44f, stiffness = 380f))
                            }
                            when (entry.tab) {
                                HydrogenTab.HOME -> {
                                    dockScope.launch {
                                        iconOffsetY.snapTo(-6f)
                                        iconOffsetY.animateTo(0f, spring(dampingRatio = 0.42f, stiffness = 380f))
                                    }
                                }
                                HydrogenTab.MUSIC -> {
                                    dockScope.launch {
                                        iconRot.snapTo(-18f)
                                        iconRot.animateTo(14f, androidx.compose.animation.core.tween(95))
                                        iconRot.animateTo(0f, spring(dampingRatio = 0.44f, stiffness = 360f))
                                    }
                                }
                                HydrogenTab.VIDEO -> {
                                    dockScope.launch {
                                        iconOffsetX.snapTo(6f)
                                        iconOffsetX.animateTo(0f, spring(dampingRatio = 0.42f, stiffness = 380f))
                                    }
                                }
                            }
                        }

                        val itemInteraction = remember { MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .pressSpring(itemInteraction, pressedScale = 0.88f)
                                .clip(RoundedCornerShape(50))
                                .testTag(entry.testTag)
                                .clickable(
                                    interactionSource = itemInteraction,
                                    indication = null,
                                    role = Role.Tab
                                ) {
                                    playTabReaction()
                                    if (!isSelected) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    onSelectTab(entry.tab)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                modifier = Modifier.graphicsLayer {
                                    scaleX = itemScale
                                    scaleY = itemScale
                                },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (isSelected) entry.selectedIcon else entry.unselectedIcon,
                                    contentDescription = entry.label,
                                    tint = contentColor,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .graphicsLayer {
                                            translationX = iconOffsetX.value.dp.toPx()
                                            translationY = iconOffsetY.value.dp.toPx()
                                            rotationZ = iconRot.value
                                            scaleX = iconPop.value
                                            scaleY = iconPop.value
                                        }
                                )
                                Text(
                                    text = entry.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = contentColor,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MagneticNavRail(
    selectedTab: HydrogenTab,
    onSelectTab: (HydrogenTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalHydrogenPalette.current
    val haptic = LocalHapticFeedback.current
    val selectedIndex = DockEntries.indexOfFirst { it.tab == selectedTab }.coerceAtLeast(0)
    val itemHeight = 68.dp
    val spacing = 10.dp
    val pillY by animateDpAsState(
        targetValue = (itemHeight + spacing) * selectedIndex,
        animationSpec = spring(dampingRatio = 0.70f, stiffness = 360f),
        label = "rail_pill_offset"
    )

    GlassCapsule(
        modifier = modifier
            .padding(start = 16.dp, top = 24.dp, bottom = 24.dp)
            .width(88.dp),
        shape = RoundedCornerShape(36.dp),
        elevation = 10.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 20.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            HydrogenEmblemMark(modifier = Modifier.size(38.dp))
            Spacer(modifier = Modifier.height(22.dp))
            Box(modifier = Modifier.fillMaxWidth()) {
                // Spring-sliding pill indicator matching bottom dock
                Box(
                    modifier = Modifier
                        .offset { IntOffset(0, pillY.roundToPx()) }
                        .fillMaxWidth()
                        .height(itemHeight)
                        .clip(RoundedCornerShape(22.dp))
                        .background(palette.highlight.copy(alpha = if (palette.isDark) 0.28f else 0.44f))
                )
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(spacing)
                ) {
                    DockEntries.forEach { entry ->
                        val isSelected = entry.tab == selectedTab
                        val tint by animateColorAsState(
                            targetValue = if (isSelected) {
                                if (palette.isDark) palette.highlight else palette.ink
                            } else {
                                palette.inkSecondary
                            },
                            label = "rail_tint"
                        )
                        val railInteraction = remember { MutableInteractionSource() }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(itemHeight)
                                .pressSpring(railInteraction, pressedScale = 0.92f)
                                .clip(RoundedCornerShape(22.dp))
                                .testTag("${entry.testTag}_rail")
                                .clickable(
                                    interactionSource = railInteraction,
                                    indication = null,
                                    role = Role.Tab
                                ) {
                                    if (!isSelected) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectTab(entry.tab)
                                },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (isSelected) entry.selectedIcon else entry.unselectedIcon,
                                contentDescription = entry.label,
                                tint = tint,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = entry.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = tint,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MiniPlayerGlassCapsule(
    media: MediaItemEntity,
    isPlaying: Boolean,
    progress: Float,
    bassEnergy: Float,
    onOpen: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit = {},
    onDismiss: () -> Unit = {},
    modifier: Modifier = Modifier,
    positionFlow: StateFlow<Long>? = null,
    durationMs: Long = 0L,
    bassEnergyFlow: StateFlow<Float>? = null
) {
    val palette = LocalHydrogenPalette.current
    val haptic = LocalHapticFeedback.current
    val reducedMotion = rememberReducedMotion()
    val scope = rememberCoroutineScope()

    val swipeX = remember { Animatable(0f) }
    val swipeY = remember { Animatable(0f) }
    val nextNudgeX = remember { Animatable(0f) }
    var playPulseTick by remember { mutableIntStateOf(0) }

    val cardInteraction = remember { MutableInteractionSource() }
    val playInteraction = remember { MutableInteractionSource() }
    val nextInteraction = remember { MutableInteractionSource() }

    val playBgBrush = remember(palette.highlight, palette.primary) {
        Brush.linearGradient(listOf(palette.highlight, palette.primary))
    }

    GlassCapsule(
        modifier = modifier
            .widthIn(max = 460.dp)
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .graphicsLayer {
                translationX = swipeX.value
                translationY = swipeY.value
                alpha = (1f - (abs(swipeX.value) / 360f) * 0.25f - (swipeY.value / 190f) * 0.35f)
                    .coerceIn(0.55f, 1f)
            }
            .pointerInput(media.id) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        val delta = swipeX.value
                        if (delta < -96f) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onNext()
                        } else if (delta > 96f) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onPrevious()
                        }
                        scope.launch {
                            swipeX.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(dampingRatio = 0.72f, stiffness = 380f)
                            )
                        }
                    },
                    onDragCancel = {
                        scope.launch { swipeX.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = 380f)) }
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        scope.launch {
                            swipeX.snapTo((swipeX.value + dragAmount).coerceIn(-160f, 160f))
                        }
                    }
                )
            }
            .pointerInput(media.id, onDismiss) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (swipeY.value > 84f) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onDismiss()
                        }
                        scope.launch {
                            swipeY.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(dampingRatio = 0.76f, stiffness = 380f)
                            )
                        }
                    },
                    onDragCancel = {
                        scope.launch { swipeY.animateTo(0f, spring(dampingRatio = 0.76f, stiffness = 380f)) }
                    },
                    onVerticalDrag = { _, dragAmount ->
                        if (dragAmount > 0f || swipeY.value > 0f) {
                            scope.launch {
                                swipeY.snapTo((swipeY.value + dragAmount).coerceIn(0f, 140f))
                            }
                        }
                    }
                )
            }
            .pressSpring(cardInteraction, pressedScale = 0.985f)
            .testTag("mini_player_capsule")
            .clickable(
                interactionSource = cardInteraction,
                indication = null,
                onClick = onOpen
            ),
        shape = RoundedCornerShape(28.dp),
        elevation = 10.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MiniBassArtwork(
                    artworkPath = media.artworkPath,
                    title = media.title,
                    isPlaying = isPlaying,
                    fallbackEnergy = bassEnergy,
                    energyFlow = bassEnergyFlow
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = media.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = media.artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier.size(48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    PlayPulseRingOverlay(
                        trigger = playPulseTick,
                        color = palette.highlight,
                        size = 46.dp
                    )
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            playPulseTick++
                            onTogglePlay()
                        },
                        interactionSource = playInteraction,
                        modifier = Modifier
                            .pressSpring(playInteraction, pressedScale = 0.88f)
                            .testTag("mini_play_pause_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(playBgBrush)
                                .goldSheenSweep(trigger = playPulseTick, enabled = !reducedMotion),
                            contentAlignment = Alignment.Center
                        ) {
                            PlayPauseMorphIcon(
                                isPlaying = isPlaying,
                                tint = if (palette.isDark) palette.background else AlabasterCard,
                                size = 20.dp
                            )
                        }
                    }
                }
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (!reducedMotion) {
                            scope.launch {
                                nextNudgeX.snapTo(6f)
                                nextNudgeX.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(dampingRatio = 0.55f, stiffness = 420f)
                                )
                            }
                        }
                        onNext()
                    },
                    interactionSource = nextInteraction,
                    modifier = Modifier
                        .pressSpring(nextInteraction, pressedScale = 0.88f)
                        .testTag("mini_next_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next",
                        tint = palette.ink,
                        modifier = Modifier
                            .size(22.dp)
                            .graphicsLayer {
                                translationX = nextNudgeX.value.dp.toPx()
                            }
                    )
                }
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onDismiss()
                    },
                    modifier = Modifier.testTag("mini_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close mini player",
                        tint = palette.inkSecondary,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
            MiniWaveProgressLine(
                progress = progress,
                isPlaying = isPlaying,
                bassEnergy = bassEnergy,
                positionFlow = positionFlow,
                durationMs = durationMs,
                bassEnergyFlow = bassEnergyFlow,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun MiniBassArtwork(
    artworkPath: String?,
    title: String,
    isPlaying: Boolean,
    fallbackEnergy: Float,
    energyFlow: StateFlow<Float>?
) {
    val liveBassState = energyFlow?.collectAsStateWithLifecycle()
    MediaArtwork(
        artworkPath = artworkPath,
        contentDescription = title,
        shape = CircleShape,
        modifier = Modifier
            .size(44.dp)
            .graphicsLayer {
                val energy = if (isPlaying) (liveBassState?.value ?: fallbackEnergy) else 0f
                val s = if (isPlaying) 1f + energy * 0.08f else 0.96f
                scaleX = s
                scaleY = s
            }
    )
}
