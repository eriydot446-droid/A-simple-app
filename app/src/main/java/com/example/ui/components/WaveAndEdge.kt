package com.example.ui.components

import android.os.Build
import android.view.RoundedCorner
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.StateFlow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.EdgeLightIntensity
import com.example.data.VisualizerColorMode
import com.example.ui.formatDuration
import com.example.ui.theme.AntiqueBronze
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.LocalHydrogenPalette
import com.example.ui.theme.LuminousChampagne
import com.example.ui.theme.PaleChampagne
import com.example.ui.theme.ParchmentMist
import com.example.ui.theme.RoseGoldDeep
import com.example.ui.theme.RoseGoldHighlight
import com.example.ui.theme.RoseGoldPrimary
import com.example.ui.theme.SoftDivider
import com.example.ui.theme.TabularTimestampStyle
import com.example.ui.theme.VideoGlassFill
import com.example.ui.theme.VideoIvoryText
import com.example.ui.theme.VideoMutedText
import com.example.ui.theme.OceanDeep
import com.example.ui.theme.OceanHighlight
import com.example.ui.theme.OceanPrimary
import com.example.ui.theme.VioletDeep
import com.example.ui.theme.VioletHighlight
import com.example.ui.theme.VioletPrimary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Continuous, smooth flowing wave progress scrubber.
 * Uses gold for played progress and muted beige for remaining progress,
 * with silky sine-curve smoothing, gentle pause settling, and drag-to-seek preview.
 */
@Composable
fun WaveProgressBar(
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    bassEnergy: Float,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
    darkCinema: Boolean = false,
    showTimestamps: Boolean = true,
    accentColor: Color = ChampagneGold,
    testTag: String = "wave_progress_bar",
    positionFlow: StateFlow<Long>? = null,
    bassEnergyFlow: StateFlow<Float>? = null
) {
    val palette = LocalHydrogenPalette.current
    val useDark = darkCinema || palette.isDark
    val reducedMotion = rememberReducedMotion()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    val livePositionMs = if (positionFlow != null) {
        val observed by positionFlow.collectAsStateWithLifecycle()
        observed
    } else {
        positionMs
    }
    val liveBassEnergy = if (bassEnergyFlow != null) {
        val observed by bassEnergyFlow.collectAsStateWithLifecycle()
        observed
    } else {
        bassEnergy
    }

    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    var trackWidthPx by remember { mutableFloatStateOf(1f) }

    val playedPath = remember { Path() }
    val restPath = remember { Path() }

    val actualFraction = if (durationMs > 0L) {
        (livePositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val displayFraction = if (isDragging) dragFraction else actualFraction

    // Smooth spring-damped amplitude settle when pausing or reducing motion
    val waveActivity by animateFloatAsState(
        targetValue = if (isPlaying && !reducedMotion) 1f else 0.14f,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = 175f),
        label = "wave_activity"
    )

    val smoothBass by animateFloatAsState(
        targetValue = if (isPlaying && !reducedMotion) liveBassEnergy.coerceIn(0f, 1f) else 0f,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = 240f),
        label = "wave_bass_smooth"
    )

    val phaseState = rememberAnimatedWavePhase(
        active = isPlaying && !reducedMotion,
        durationMs = 3400,
        label = "wave_phase"
    )

    val displayMs = if (isDragging) (dragFraction * durationMs).toLong() else livePositionMs

    val playedStart = if (useDark) ChampagneGold else AntiqueBronze
    val playedMid = if (useDark) LuminousChampagne else ChampagneGold
    val playedEnd = if (useDark) PaleChampagne else LuminousChampagne
    val remainingBeige = if (useDark) Color(0x5CE6D8BF) else SoftDivider.copy(alpha = 0.92f)
    val remainingTrackGlow = if (useDark) Color(0x1EE6D8BF) else ParchmentMist.copy(alpha = 0.65f)
    val thumbFill = if (useDark) LuminousChampagne else ChampagneGold

    Column(modifier = modifier.fillMaxWidth()) {
        Box(modifier = Modifier.fillMaxWidth()) {
            androidx.compose.animation.AnimatedVisibility(
                visible = isDragging && durationMs > 0L,
                enter = fadeIn(tween(140)),
                exit = fadeOut(tween(160)),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset {
                        val approxHalfPillPx = with(density) { 28.dp.toPx() }
                        val usable = (trackWidthPx - approxHalfPillPx * 2f).coerceAtLeast(1f)
                        IntOffset(
                            x = (dragFraction * usable).roundToInt(),
                            y = with(density) { (-30).dp.toPx() }.roundToInt()
                        )
                    }
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (useDark) VideoGlassFill else palette.ink.copy(alpha = 0.90f))
                        .padding(horizontal = 11.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = formatDuration(displayMs),
                        style = TabularTimestampStyle,
                        color = if (useDark) LuminousChampagne else PaleChampagne
                    )
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                    .testTag(testTag)
                    .pointerInput(durationMs) {
                        if (durationMs <= 0L) return@pointerInput
                        detectTapGestures { offset ->
                            val frac = (offset.x / size.width).coerceIn(0f, 1f)
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSeek((frac * durationMs).toLong())
                        }
                    }
                    .pointerInput(durationMs) {
                        if (durationMs <= 0L) return@pointerInput
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                isDragging = true
                                dragFraction = (offset.x / size.width).coerceIn(0f, 1f)
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                dragFraction = (change.position.x / size.width).coerceIn(0f, 1f)
                            },
                            onDragEnd = {
                                val targetMs = (dragFraction * durationMs).toLong()
                                isDragging = false
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSeek(targetMs)
                            },
                            onDragCancel = {
                                isDragging = false
                            }
                        )
                    }
            ) {
                val midY = size.height / 2f
                val hPad = 10.dp.toPx()
                val trackStart = hPad
                val trackEnd = size.width - hPad
                val trackWidth = (trackEnd - trackStart).coerceAtLeast(1f)
                val thumbX = trackStart + trackWidth * displayFraction

                val activeWidth = (thumbX - trackStart).coerceAtLeast(0f)
                val wavelength = 62.dp.toPx()
                val activePhase = if (reducedMotion) 0f else phaseState.value
                val baseAmp = 3.2.dp.toPx() * waveActivity
                val amp = (baseAmp + smoothBass * 2.4.dp.toPx() * waveActivity).coerceAtMost(size.height * 0.24f)

                // Continuous, smooth remaining muted-beige wave track from thumb to end
                val remainingWidth = (trackEnd - thumbX).coerceAtLeast(0f)
                if (remainingWidth > 1f) {
                    val restAmp = (1.5.dp.toPx() * waveActivity).coerceAtMost(size.height * 0.14f)
                    buildSmoothSinePath(
                        target = restPath,
                        startX = thumbX,
                        endX = trackEnd,
                        midY = midY,
                        wavelengthPx = wavelength,
                        amplitudePx = restAmp,
                        phaseRad = activePhase,
                        taperStart = true,
                        taperEnd = true
                    )
                    // Subtle soft base underline for calm clarity
                    drawLine(
                        color = remainingTrackGlow,
                        start = Offset(thumbX, midY),
                        end = Offset(trackEnd, midY),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawPath(
                        path = restPath,
                        color = remainingBeige,
                        style = Stroke(
                            width = 2.6.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }

                // Continuous, smooth played gold flowing wave
                if (activeWidth > 1f) {
                    buildSmoothSinePath(
                        target = playedPath,
                        startX = trackStart,
                        endX = thumbX,
                        midY = midY,
                        wavelengthPx = wavelength,
                        amplitudePx = amp,
                        phaseRad = activePhase,
                        taperStart = true,
                        taperEnd = true
                    )

                    val waveBrush = Brush.horizontalGradient(
                        colors = listOf(playedStart, playedMid, playedEnd),
                        startX = trackStart,
                        endX = thumbX.coerceAtLeast(trackStart + 1f)
                    )

                    // Soft warm under-ribbon strictly subtle for silky depth
                    drawPath(
                        path = playedPath,
                        color = ChampagneGold.copy(alpha = if (useDark) 0.20f else 0.24f),
                        style = Stroke(
                            width = 5.4.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                    drawPath(
                        path = playedPath,
                        brush = waveBrush,
                        style = Stroke(
                            width = 3.1.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }

                // Refined gold bead thumb with smooth drag expansion
                val thumbScale = if (isDragging) 1.26f else 1f
                val haloRadius = (9.5.dp.toPx() * thumbScale + smoothBass * 2.dp.toPx()).coerceAtLeast(1f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            LuminousChampagne.copy(alpha = if (isDragging) 0.56f else 0.36f),
                            Color.Transparent
                        ),
                        center = Offset(thumbX, midY),
                        radius = haloRadius
                    ),
                    radius = haloRadius,
                    center = Offset(thumbX, midY)
                )
                drawCircle(
                    color = thumbFill,
                    radius = 5.4.dp.toPx() * thumbScale,
                    center = Offset(thumbX, midY)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.94f),
                    radius = 2.2.dp.toPx() * thumbScale,
                    center = Offset(thumbX, midY)
                )
            }
        }

        if (showTimestamps) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatDuration(displayMs),
                    style = TabularTimestampStyle,
                    color = if (useDark) VideoIvoryText else palette.inkMuted
                )
                Text(
                    text = formatDuration(durationMs),
                    style = TabularTimestampStyle,
                    color = if (useDark) VideoMutedText else palette.inkMuted
                )
            }
        }
    }
}

/**
 * Builds a single pure, continuous sine wave curve smoothed with quadratic Bezier segments.
 * No high-frequency secondary harmonics so it flows smoothly without looking jagged or scribbly.
 */
private fun buildSmoothSinePath(
    target: Path,
    startX: Float,
    endX: Float,
    midY: Float,
    wavelengthPx: Float,
    amplitudePx: Float,
    phaseRad: Float,
    taperStart: Boolean,
    taperEnd: Boolean
): Path {
    target.reset()
    val span = (endX - startX).coerceAtLeast(0f)
    if (span <= 0.5f) return target

    val stepPx = 12f
    val segments = (span / stepPx).roundToInt().coerceIn(8, 72)
    val safeWavelength = wavelengthPx.coerceAtLeast(12f)
    val twoPi = (2.0 * PI).toFloat()

    var prevX = startX
    var prevY = midY
    target.moveTo(prevX, prevY)

    for (i in 1..segments) {
        val t = i.toFloat() / segments.toFloat()
        val x = startX + span * t

        // Smooth ease-in/ease-out envelope at endpoints so wave anchors cleanly to the thumb & cap
        val startEnv = if (taperStart) (t / 0.14f).coerceIn(0f, 1f) else 1f
        val endEnv = if (taperEnd) ((1f - t) / 0.14f).coerceIn(0f, 1f) else 1f
        val env = smoothStep(startEnv) * smoothStep(endEnv)

        val y = midY + sin((x / safeWavelength) * twoPi - phaseRad) * amplitudePx * env

        if (i == segments) {
            target.quadraticTo(prevX, prevY, x, y)
        } else {
            val midSegX = (prevX + x) * 0.5f
            val midSegY = (prevY + y) * 0.5f
            target.quadraticTo(prevX, prevY, midSegX, midSegY)
        }
        prevX = x
        prevY = y
    }
    return target
}

private fun smoothStep(value: Float): Float {
    val x = value.coerceIn(0f, 1f)
    return x * x * (3f - 2f * x)
}

@Composable
fun MiniWaveProgressLine(
    progress: Float,
    isPlaying: Boolean,
    bassEnergy: Float,
    modifier: Modifier = Modifier,
    positionFlow: StateFlow<Long>? = null,
    durationMs: Long = 0L,
    bassEnergyFlow: StateFlow<Float>? = null
) {
    val palette = LocalHydrogenPalette.current
    val reducedMotion = rememberReducedMotion()
    val liveProgress = if (positionFlow != null && durationMs > 0L) {
        val pos by positionFlow.collectAsStateWithLifecycle()
        (pos.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        progress
    }
    val liveBassEnergy = if (bassEnergyFlow != null) {
        val observed by bassEnergyFlow.collectAsStateWithLifecycle()
        observed
    } else {
        bassEnergy
    }
    val wavePath = remember { Path() }

    val waveActivity by animateFloatAsState(
        targetValue = if (isPlaying && !reducedMotion) 1f else 0.12f,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = 200f),
        label = "mini_wave_activity"
    )
    val smoothBass by animateFloatAsState(
        targetValue = if (isPlaying && !reducedMotion) liveBassEnergy.coerceIn(0f, 1f) else 0f,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = 240f),
        label = "mini_wave_bass"
    )
    val phaseState = rememberAnimatedWavePhase(
        active = isPlaying && !reducedMotion,
        durationMs = 3000,
        label = "mini_wave"
    )

    val remainingBeige = if (palette.isDark) Color(0x4AE6D8BF) else SoftDivider.copy(alpha = 0.86f)
    val playedColors = remember(palette.isDark) {
        if (palette.isDark) {
            listOf(ChampagneGold, LuminousChampagne, PaleChampagne)
        } else {
            listOf(AntiqueBronze, ChampagneGold, LuminousChampagne)
        }
    }

    Canvas(modifier = modifier.height(7.dp)) {
        val midY = size.height / 2f
        val clamped = liveProgress.coerceIn(0f, 1f)
        val endX = size.width * clamped

        // Calm muted beige remaining line
        drawLine(
            color = remainingBeige,
            start = Offset(endX, midY),
            end = Offset(size.width, midY),
            strokeWidth = 1.7.dp.toPx(),
            cap = StrokeCap.Round
        )

        if (endX > 2f) {
            val amp = ((1.2.dp.toPx() * waveActivity) + smoothBass * 1.1.dp.toPx() * waveActivity)
                .coerceAtMost(size.height * 0.42f)
            val activePhase = if (reducedMotion) 0f else phaseState.value
            buildSmoothSinePath(
                target = wavePath,
                startX = 0f,
                endX = endX,
                midY = midY,
                wavelengthPx = 34.dp.toPx(),
                amplitudePx = amp,
                phaseRad = activePhase,
                taperStart = true,
                taperEnd = true
            )
            drawPath(
                path = wavePath,
                brush = Brush.horizontalGradient(
                    colors = playedColors,
                    startX = 0f,
                    endX = endX.coerceAtLeast(1f)
                ),
                style = Stroke(width = 2.1.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}

/**
 * Hardware rounded-corner radii snapshot for the current display (API 31+ exact radii,
 * with graceful rounded fallback on API 24–30).
 */
data class DisplayCornerRadii(
    val topLeftPx: Float,
    val topRightPx: Float,
    val bottomRightPx: Float,
    val bottomLeftPx: Float
)

@Composable
fun rememberDisplayCornerRadii(fallbackDp: Dp = 28.dp): DisplayCornerRadii {
    val view = LocalView.current
    val fallbackPx = with(LocalDensity.current) { fallbackDp.toPx() }
    return remember(view, fallbackPx) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val insets = view.rootWindowInsets
            val tl = insets?.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT)?.radius?.takeIf { it > 0 }?.toFloat()
            val tr = insets?.getRoundedCorner(RoundedCorner.POSITION_TOP_RIGHT)?.radius?.takeIf { it > 0 }?.toFloat()
            val br = insets?.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_RIGHT)?.radius?.takeIf { it > 0 }?.toFloat()
            val bl = insets?.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_LEFT)?.radius?.takeIf { it > 0 }?.toFloat()
            DisplayCornerRadii(
                topLeftPx = tl ?: fallbackPx,
                topRightPx = tr ?: fallbackPx,
                bottomRightPx = br ?: fallbackPx,
                bottomLeftPx = bl ?: fallbackPx
            )
        } else {
            DisplayCornerRadii(fallbackPx, fallbackPx, fallbackPx, fallbackPx)
        }
    }
}

private data class VisualizerColorTriplet(
    val deep: Color,
    val primary: Color,
    val highlight: Color
)

@Composable
private fun rememberVisualizerColorTriplet(mode: VisualizerColorMode): VisualizerColorTriplet {
    val palette = LocalHydrogenPalette.current
    return remember(mode, palette.primary, palette.highlight, palette.deepAccent) {
        when (mode) {
            VisualizerColorMode.VIOLET -> VisualizerColorTriplet(VioletDeep, VioletPrimary, VioletHighlight)
            VisualizerColorMode.GOLD -> VisualizerColorTriplet(AntiqueBronze, ChampagneGold, LuminousChampagne)
            VisualizerColorMode.ROSE -> VisualizerColorTriplet(RoseGoldDeep, RoseGoldPrimary, RoseGoldHighlight)
            VisualizerColorMode.OCEAN -> VisualizerColorTriplet(OceanDeep, OceanPrimary, OceanHighlight)
            VisualizerColorMode.THEME -> VisualizerColorTriplet(palette.deepAccent, palette.primary, palette.highlight)
        }
    }
}

/**
 * Bass-reactive visualizer tracing all four INNER edges of the phone display,
 * accurately following the rounded corners. Clipped strictly inside the screen bounds
 * with absolutely no external glow and zero obstruction of the center interface.
 */
@Composable
fun InnerEdgeBassVisualizer(
    energy: Float,
    enabled: Boolean,
    intensityPreset: EdgeLightIntensity = EdgeLightIntensity.BALANCED,
    colorMode: VisualizerColorMode = VisualizerColorMode.VIOLET,
    isPlaying: Boolean = true,
    modifier: Modifier = Modifier,
    energyFlow: StateFlow<Float>? = null
) {
    val reducedMotion = rememberReducedMotion()
    val corners = rememberDisplayCornerRadii(fallbackDp = 28.dp)
    val colors = rememberVisualizerColorTriplet(colorMode)
    val reusablePath = remember { Path() }

    val liveEnergy = if (energyFlow != null) {
        val observed by energyFlow.collectAsStateWithLifecycle()
        observed
    } else {
        energy
    }

    val rawTarget = if (enabled && isPlaying) liveEnergy.coerceIn(0f, 1f) else 0f
    // Fast attack on bass kicks, silky smooth exponential fade-out when quiet or paused
    val smoothEnergy by animateFloatAsState(
        targetValue = rawTarget,
        animationSpec = if (rawTarget > liveEnergy * 0.5f) {
            spring(dampingRatio = 0.84f, stiffness = 380f)
        } else {
            tween(durationMillis = 360)
        },
        label = "inner_edge_bass_energy"
    )

    val phaseState = rememberAnimatedWavePhase(
        active = enabled && isPlaying && !reducedMotion && smoothEnergy > 0.012f,
        durationMs = 4600,
        label = "inner_edge_purple_phase"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        if (!enabled || smoothEnergy <= 0.008f) return@Canvas
        drawInnerEdgePerimeter(
            energy = smoothEnergy,
            intensityPreset = intensityPreset,
            corners = corners,
            phaseRad = if (reducedMotion) 0f else phaseState.value,
            deepColor = colors.deep,
            primaryColor = colors.primary,
            highlightColor = colors.highlight,
            reusablePath = reusablePath
        )
    }
}

/**
 * Modifier variant of the strictly-inner rounded-corner bass visualizer.
 * Keeps all drawing strictly inside the display rounded rectangle with no external glow.
 */
fun Modifier.bassReactiveEdgeLighting(
    energy: Float,
    enabled: Boolean,
    darkCinema: Boolean = false,
    intensityPreset: EdgeLightIntensity = EdgeLightIntensity.BALANCED,
    accentColor: Color = VioletPrimary
): Modifier = drawWithContent {
    drawContent()
    if (!enabled || energy <= 0.008f) return@drawWithContent
    val fallback = 28.dp.toPx()
    drawInnerEdgePerimeter(
        energy = energy.coerceIn(0f, 1f),
        intensityPreset = intensityPreset,
        corners = DisplayCornerRadii(fallback, fallback, fallback, fallback),
        phaseRad = 0f,
        deepColor = VioletDeep,
        primaryColor = accentColor,
        highlightColor = VioletHighlight,
        reusablePath = null
    )
}

private fun DrawScope.drawInnerEdgePerimeter(
    energy: Float,
    intensityPreset: EdgeLightIntensity,
    corners: DisplayCornerRadii,
    phaseRad: Float,
    deepColor: Color,
    primaryColor: Color,
    highlightColor: Color,
    reusablePath: Path?
) {
    val w = size.width
    val h = size.height
    if (w <= 4f || h <= 4f) return

    val scaled = (energy * intensityPreset.multiplier).coerceIn(0f, 1.35f)
    if (scaled <= 0.008f) return

    // Confine maximum depth strictly along the outer margin so the center is never obstructed
    val maxRibbonWidth = (10.dp.toPx() + scaled * 13.dp.toPx()).coerceAtMost(size.minDimension * 0.082f)
    val baseAlpha = (0.14f + scaled * 0.56f).coerceIn(0f, 0.78f)
    val p1 = 0.5f + 0.5f * sin(phaseRad)
    val p2 = 0.5f + 0.5f * cos(phaseRad)

    val edgeBrush = Brush.linearGradient(
        colors = listOf(
            deepColor.copy(alpha = 0.88f),
            primaryColor.copy(alpha = 1f),
            highlightColor.copy(alpha = 0.96f),
            primaryColor.copy(alpha = 0.82f),
            deepColor.copy(alpha = 0.90f)
        ),
        start = Offset(w * (0.15f + 0.70f * p1), 0f),
        end = Offset(w * (0.85f - 0.70f * p2), h)
    )

    val uniformRadius = corners.topLeftPx
    val isSymmetric =
        corners.topLeftPx == corners.topRightPx &&
            corners.topLeftPx == corners.bottomRightPx &&
            corners.topLeftPx == corners.bottomLeftPx

    // Draw 3 inward feathered layers strictly flush inside [0..w, 0..h] with ZERO clipPath stencil
    val layerCount = 3
    for (layer in layerCount downTo 1) {
        val frac = layer.toFloat() / layerCount.toFloat()
        val strokeW = maxRibbonWidth * frac
        val inset = strokeW * 0.5f
        val alphaFactor = when (layer) {
            3 -> 0.16f
            2 -> 0.34f
            else -> 0.88f
        }
        drawInsetStroke(
            w = w,
            h = h,
            inset = inset,
            strokeW = strokeW,
            corners = corners,
            isSymmetric = isSymmetric,
            uniformRadius = uniformRadius,
            brush = edgeBrush,
            alpha = (baseAlpha * alphaFactor).coerceIn(0f, 1f),
            reusablePath = reusablePath
        )
    }

    // Crisp luminous inner hairline hugging all four inner rounded corners
    val hairlineWidth = (1.8.dp.toPx() + scaled * 1.4.dp.toPx()).coerceAtMost(3.6.dp.toPx())
    val pulseWave = 0.82f + 0.18f * sin(phaseRad * 1.5f)
    val hairlineBrush = Brush.linearGradient(
        colors = listOf(
            highlightColor.copy(alpha = (baseAlpha * 1.05f * pulseWave).coerceIn(0f, 0.96f)),
            primaryColor.copy(alpha = (baseAlpha * 0.90f).coerceIn(0f, 0.90f)),
            highlightColor.copy(alpha = (baseAlpha * (1.05f - pulseWave * 0.18f)).coerceIn(0f, 0.96f))
        ),
        start = Offset(0f, h * p2),
        end = Offset(w, h * (1f - p2))
    )
    drawInsetStroke(
        w = w,
        h = h,
        inset = hairlineWidth * 0.5f,
        strokeW = hairlineWidth,
        corners = corners,
        isSymmetric = isSymmetric,
        uniformRadius = uniformRadius,
        brush = hairlineBrush,
        alpha = 1f,
        reusablePath = reusablePath
    )
}

private fun DrawScope.drawInsetStroke(
    w: Float,
    h: Float,
    inset: Float,
    strokeW: Float,
    corners: DisplayCornerRadii,
    isSymmetric: Boolean,
    uniformRadius: Float,
    brush: Brush,
    alpha: Float,
    reusablePath: Path?
) {
    val safeInset = inset.coerceAtLeast(0f).coerceAtMost(minOf(w, h) * 0.45f)
    val rectW = (w - safeInset * 2f).coerceAtLeast(1f)
    val rectH = (h - safeInset * 2f).coerceAtLeast(1f)
    if (isSymmetric || reusablePath == null) {
        val r = (uniformRadius - safeInset).coerceAtLeast(0f)
        drawRoundRect(
            brush = brush,
            topLeft = Offset(safeInset, safeInset),
            size = Size(rectW, rectH),
            cornerRadius = CornerRadius(r, r),
            alpha = alpha,
            style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    } else {
        reusablePath.reset()
        reusablePath.addRoundRect(
            RoundRect(
                left = safeInset,
                top = safeInset,
                right = w - safeInset,
                bottom = h - safeInset,
                topLeftCornerRadius = CornerRadius((corners.topLeftPx - safeInset).coerceAtLeast(0f)),
                topRightCornerRadius = CornerRadius((corners.topRightPx - safeInset).coerceAtLeast(0f)),
                bottomRightCornerRadius = CornerRadius((corners.bottomRightPx - safeInset).coerceAtLeast(0f)),
                bottomLeftCornerRadius = CornerRadius((corners.bottomLeftPx - safeInset).coerceAtLeast(0f))
            )
        )
        drawPath(
            path = reusablePath,
            brush = brush,
            alpha = alpha,
            style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

/**
 * Luxury subtle reactive waveform halo orbiting behind Now Playing album artwork.
 * Kept understated in cream-and-gold harmony so it complements the purple inner-edge visualizer.
 */
@Composable
fun ReactiveWaveformHalo(
    energy: Float,
    isPlaying: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
    energyFlow: StateFlow<Float>? = null
) {
    val palette = LocalHydrogenPalette.current
    val reducedMotion = rememberReducedMotion()
    val outerPath = remember { Path() }
    val innerPath = remember { Path() }

    val liveEnergy = if (energyFlow != null) {
        val observed by energyFlow.collectAsStateWithLifecycle()
        observed
    } else {
        energy
    }

    val activity by animateFloatAsState(
        targetValue = if (isPlaying && !reducedMotion) 1f else 0.12f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 170f),
        label = "halo_wave_activity"
    )

    val phaseState = rememberAnimatedWavePhase(
        active = isPlaying && !reducedMotion,
        durationMs = 6200,
        label = "halo_wave_phase"
    )

    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val maxR = (size.minDimension / 2f).coerceAtLeast(1f)
        val clampedEnergy = liveEnergy.coerceIn(0f, 1f)
        val activePhase = if (reducedMotion) 0f else phaseState.value

        // Soft diffused cream-gold aura beneath artwork
        val auraAlpha = ((if (palette.isDark) 0.18f else 0.14f) + clampedEnergy * 0.12f) * (0.45f + 0.55f * activity)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    accentColor.copy(alpha = auraAlpha),
                    palette.primary.copy(alpha = auraAlpha * 0.35f),
                    Color.Transparent
                ),
                center = center,
                radius = maxR * (0.94f + clampedEnergy * 0.05f)
            ),
            radius = maxR * (0.94f + clampedEnergy * 0.05f),
            center = center
        )

        val samples = 48
        val baseRingR = maxR * (0.82f + clampedEnergy * 0.032f * activity)
        val waveAmp = maxR * (0.012f + clampedEnergy * 0.038f) * activity
        outerPath.reset()
        innerPath.reset()
        val innerBaseR = maxR * (0.77f + clampedEnergy * 0.018f * activity)

        for (i in 0..samples) {
            val theta = (i.toFloat() / samples.toFloat()) * (2f * PI).toFloat()
            val w1 = sin(theta * 5f + activePhase).toFloat()
            val w2 = 0.30f * cos(theta * 3f - activePhase * 0.9f).toFloat()
            val rOuter = (baseRingR + (w1 + w2) * waveAmp).coerceAtMost(maxR * 0.98f)
            val ox = center.x + cos(theta) * rOuter
            val oy = center.y + sin(theta) * rOuter

            val iw = sin(theta * 4f - activePhase * 1.1f).toFloat() * (waveAmp * 0.45f)
            val rInner = (innerBaseR + iw).coerceAtMost(maxR * 0.94f)
            val ix = center.x + cos(theta) * rInner
            val iy = center.y + sin(theta) * rInner

            if (i == 0) {
                outerPath.moveTo(ox, oy)
                innerPath.moveTo(ix, iy)
            } else {
                outerPath.lineTo(ox, oy)
                innerPath.lineTo(ix, iy)
            }
        }
        outerPath.close()
        innerPath.close()

        val ribbonAlpha = ((if (palette.isDark) 0.28f else 0.22f) + clampedEnergy * 0.18f) * activity
        if (ribbonAlpha > 0.02f) {
            drawPath(
                path = outerPath,
                brush = Brush.sweepGradient(
                    colors = listOf(
                        accentColor.copy(alpha = ribbonAlpha),
                        palette.primary.copy(alpha = ribbonAlpha * 0.38f),
                        palette.highlight.copy(alpha = ribbonAlpha * 0.72f),
                        accentColor.copy(alpha = ribbonAlpha * 0.28f),
                        accentColor.copy(alpha = ribbonAlpha)
                    ),
                    center = center
                ),
                style = Stroke(width = (1.3.dp.toPx() + clampedEnergy * 0.9.dp.toPx()), cap = StrokeCap.Round)
            )
            drawPath(
                path = innerPath,
                color = palette.highlight.copy(alpha = ribbonAlpha * 0.45f),
                style = Stroke(width = 0.9.dp.toPx(), cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
private fun rememberAnimatedWavePhase(
    active: Boolean,
    durationMs: Int,
    label: String
): State<Float> {
    return if (active) {
        val transition = rememberInfiniteTransition(label = label)
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = durationMs, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "${label}_value"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }
}
