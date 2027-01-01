package com.example.ui.components

import android.os.Build
import android.view.RoundedCorner
import android.view.View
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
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
import kotlin.math.pow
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

    fun readCurrentRadii(): DisplayCornerRadii {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val insets = view.rootWindowInsets
            // Distinguish null (unavailable) from explicit 0 (square display/emulator)
            val tl = insets?.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT)?.radius?.toFloat()
            val tr = insets?.getRoundedCorner(RoundedCorner.POSITION_TOP_RIGHT)?.radius?.toFloat()
            val br = insets?.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_RIGHT)?.radius?.toFloat()
            val bl = insets?.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_LEFT)?.radius?.toFloat()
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

    var radii by remember(view, fallbackPx) { mutableStateOf(readCurrentRadii()) }

    DisposableEffect(view, fallbackPx) {
        val listener = View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            val updated = readCurrentRadii()
            if (updated != radii) radii = updated
        }
        view.addOnLayoutChangeListener(listener)
        val updatedNow = readCurrentRadii()
        if (updatedNow != radii) radii = updatedNow
        onDispose { view.removeOnLayoutChangeListener(listener) }
    }

    return radii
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
    colorMode: VisualizerColorMode = VisualizerColorMode.THEME,
    isPlaying: Boolean = true,
    modifier: Modifier = Modifier,
    energyFlow: StateFlow<Float>? = null
) {
    val palette = LocalHydrogenPalette.current
    val reducedMotion = rememberReducedMotion()
    val litePerf = com.example.ui.theme.LocalLitePerformance.current

    val liveEnergy = if (energyFlow != null) {
        val observed by energyFlow.collectAsStateWithLifecycle()
        observed
    } else {
        energy
    }

    val rawTarget = if (enabled && isPlaying) liveEnergy.coerceIn(0f, 1f) else 0f
    // Track previous target so fast attack runs only on rising bass kicks and silky decay runs on drops
    val prevTargetRef = remember { mutableFloatStateOf(0f) }
    val isAttacking = rawTarget > prevTargetRef.floatValue
    SideEffect { prevTargetRef.floatValue = rawTarget }

    val smoothEnergy by animateFloatAsState(
        targetValue = rawTarget,
        animationSpec = if (isAttacking) {
            spring(dampingRatio = 0.76f, stiffness = 310f)
        } else {
            tween(durationMillis = 420, easing = LinearEasing)
        },
        label = "horizon_dual_pulse_energy"
    )

    val phaseState = rememberAnimatedWavePhase(
        active = enabled && isPlaying && !reducedMotion && !litePerf,
        durationMs = 6400,
        label = "horizon_dual_pulse_phase"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        if (!enabled) return@Canvas
        drawHorizonDualPulse(
            energy = smoothEnergy,
            intensityPreset = intensityPreset,
            phaseRad = if (reducedMotion || litePerf) 0f else phaseState.value,
            deepColor = palette.deepAccent,
            primaryColor = palette.primary,
            highlightColor = palette.highlight,
            isDark = palette.isDark,
            isPlaying = isPlaying,
            liteMode = litePerf
        )
    }
}

/**
 * Modifier variant of Horizon Dual-Pulse strictly hugging the left/right edges behind foreground content.
 */
fun Modifier.bassReactiveEdgeLighting(
    energy: Float,
    enabled: Boolean,
    darkCinema: Boolean = false,
    intensityPreset: EdgeLightIntensity = EdgeLightIntensity.BALANCED,
    accentColor: Color = VioletPrimary
): Modifier = drawWithContent {
    if (enabled && energy > 0.004f) {
        drawHorizonDualPulse(
            energy = energy.coerceIn(0f, 1f),
            intensityPreset = intensityPreset,
            phaseRad = 0f,
            deepColor = accentColor,
            primaryColor = accentColor,
            highlightColor = accentColor,
            isDark = darkCinema,
            isPlaying = true
        )
    }
    drawContent()
}

private fun DrawScope.drawHorizonDualPulse(
    energy: Float,
    intensityPreset: EdgeLightIntensity,
    phaseRad: Float,
    deepColor: Color,
    primaryColor: Color,
    highlightColor: Color,
    isDark: Boolean,
    isPlaying: Boolean,
    liteMode: Boolean = false
) {
    val w = size.width
    val h = size.height
    if (w <= 4f || h <= 4f) return

    val scaled = (energy * intensityPreset.multiplier).coerceIn(0f, 1.45f)
    // Strong resting ambient presence while playing so the glow is unmistakably visible
    val quietBreath = if (isPlaying) 0.42f + 0.08f * sin(phaseRad) else 0.14f
    val pulseStrength = (quietBreath + scaled * 0.88f).coerceIn(0f, 1.40f)
    if (pulseStrength <= 0.01f) return

    // Soft vertical drift so the two side horizons feel alive and liquid without distracting
    val leftCenterY = h * (0.50f + 0.055f * sin(phaseRad))
    val rightCenterY = h * (0.50f - 0.055f * sin(phaseRad + 0.7f))

    val spreadX = (w * (0.34f + scaled * 0.16f)).coerceAtMost(w * 0.54f)
    val spreadY = (h * (0.38f + scaled * 0.14f)).coerceAtMost(h * 0.58f)
    val baseAlpha = (if (isDark) 0.62f else 0.56f) * pulseStrength.coerceIn(0f, 1.25f)

    // Wide feathered elliptical bloom (2 optimized layers per side: deeper saturation on Light mode)
    val leftCenter = Offset(0f, leftCenterY)
    val rightCenter = Offset(w, rightCenterY)
    val outerColor = if (isDark) deepColor else deepColor
    val innerColor = if (isDark) highlightColor else primaryColor

    val bloomLayers = if (liteMode) {
        listOf(Triple(0.84f, 0.90f, 0.76f))
    } else {
        listOf(
            Triple(1.00f, 1.00f, 0.58f),
            Triple(0.56f, 0.70f, 0.84f)
        )
    }
    bloomLayers.forEachIndexed { idx, (rxFrac, ryFrac, alphaMul) ->
        val rx = spreadX * rxFrac
        val ry = spreadY * ryFrac
        val layerColor = if (idx == 0) outerColor else innerColor
        val maxCap = if (isDark) 0.78f else 0.68f
        val a = (baseAlpha * alphaMul).coerceIn(0f, maxCap)

        // Left horizon glow
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(layerColor.copy(alpha = a), layerColor.copy(alpha = a * 0.42f), Color.Transparent),
                center = leftCenter,
                radius = maxOf(rx, ry)
            ),
            topLeft = Offset(-rx, leftCenterY - ry),
            size = Size(rx * 2f, ry * 2f)
        )
        // Right horizon glow (symmetrical counterpart)
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(layerColor.copy(alpha = a), layerColor.copy(alpha = a * 0.42f), Color.Transparent),
                center = rightCenter,
                radius = maxOf(rx, ry)
            ),
            topLeft = Offset(w - rx, rightCenterY - ry),
            size = Size(rx * 2f, ry * 2f)
        )
    }

    // Luminous inner edge core ribbons strictly flanking the left & right mid-arcs
    val coreAlpha = (if (isDark) 0.90f else 0.78f) * pulseStrength.coerceIn(0f, 1.15f)
    val coreHalfH = spreadY * 0.72f
    val coreStroke = (4.2.dp.toPx() + scaled * 3.6.dp.toPx()).coerceAtMost(8.5.dp.toPx())

    val leftCoreBrush = Brush.verticalGradient(
        colors = listOf(
            Color.Transparent,
            primaryColor.copy(alpha = (coreAlpha * 0.76f).coerceAtMost(0.95f)),
            (if (isDark) highlightColor else deepColor).copy(alpha = coreAlpha.coerceAtMost(1f)),
            primaryColor.copy(alpha = (coreAlpha * 0.76f).coerceAtMost(0.95f)),
            Color.Transparent
        ),
        startY = leftCenterY - coreHalfH,
        endY = leftCenterY + coreHalfH
    )
    drawLine(
        brush = leftCoreBrush,
        start = Offset(coreStroke * 0.45f, leftCenterY - coreHalfH),
        end = Offset(coreStroke * 0.45f, leftCenterY + coreHalfH),
        strokeWidth = coreStroke,
        cap = StrokeCap.Round
    )

    val rightCoreBrush = Brush.verticalGradient(
        colors = listOf(
            Color.Transparent,
            primaryColor.copy(alpha = (coreAlpha * 0.76f).coerceAtMost(0.95f)),
            (if (isDark) highlightColor else deepColor).copy(alpha = coreAlpha.coerceAtMost(1f)),
            primaryColor.copy(alpha = (coreAlpha * 0.76f).coerceAtMost(0.95f)),
            Color.Transparent
        ),
        startY = rightCenterY - coreHalfH,
        endY = rightCenterY + coreHalfH
    )
    drawLine(
        brush = rightCoreBrush,
        start = Offset(w - coreStroke * 0.45f, rightCenterY - coreHalfH),
        end = Offset(w - coreStroke * 0.45f, rightCenterY + coreHalfH),
        strokeWidth = coreStroke,
        cap = StrokeCap.Round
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
 * Luxury rounded-rectangle reactive halo hugging the Now Playing album artwork contour.
 * Matches the artwork's exact corner geometry so no circular ring collides with or hides behind corners.
 */
@Composable
fun ReactiveWaveformHalo(
    energy: Float,
    isPlaying: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
    artworkFraction: Float = 0.82f,
    artworkCornerRadius: Dp = 32.dp,
    glowEnabled: Boolean = true,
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

    val clampedLive = liveEnergy.coerceIn(0f, 1f)
    val smoothBass by animateFloatAsState(
        targetValue = if (isPlaying && !reducedMotion) clampedLive else 0f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 240f),
        label = "halo_bass_smooth"
    )

    val activity by animateFloatAsState(
        targetValue = if (isPlaying && !reducedMotion) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 180f),
        label = "halo_wave_activity"
    )

    val phaseState = rememberAnimatedWavePhase(
        active = glowEnabled && isPlaying && !reducedMotion,
        durationMs = 7400,
        label = "halo_wave_phase"
    )

    Canvas(modifier = modifier) {
        if (!glowEnabled) return@Canvas

        val center = Offset(size.width / 2f, size.height / 2f)
        val minDim = size.minDimension.coerceAtLeast(1f)
        val artHalf = minDim * (artworkFraction.coerceIn(0.4f, 0.96f) * 0.5f)
        val artCornerPx = artworkCornerRadius.toPx().coerceAtMost(artHalf)
        val maxMargin = (minDim * 0.5f - artHalf).coerceAtLeast(4.dp.toPx())
        val activePhase = if (reducedMotion) 0f else phaseState.value

        // 1. Feathered rounded-rect ambient glow matching the album card silhouette (no hard square cutoff)
        val ambientStrength = ((if (palette.isDark) 0.28f else 0.18f) + smoothBass * 0.18f) * (0.45f + 0.55f * activity)
        val glowLayers = 6
        val maxGlowSpread = (maxMargin * (0.98f + smoothBass * 0.14f)).coerceAtLeast(8.dp.toPx())
        val glowBrush = Brush.linearGradient(
            colors = listOf(
                accentColor.copy(alpha = 0.95f),
                palette.primary.copy(alpha = 0.78f),
                palette.highlight.copy(alpha = 0.86f)
            ),
            start = Offset(
                center.x - artHalf + artHalf * 0.5f * sin(activePhase),
                center.y - artHalf
            ),
            end = Offset(
                center.x + artHalf - artHalf * 0.5f * cos(activePhase),
                center.y + artHalf
            )
        )
        for (i in glowLayers downTo 1) {
            val t = i.toFloat() / glowLayers.toFloat()
            val spread = maxGlowSpread * t
            val strokeW = (maxGlowSpread / glowLayers.toFloat()) * 2.2f
            val r = (artCornerPx + spread * 0.72f).coerceAtLeast(0f)
            val half = artHalf + spread * 0.55f
            val falloff = (1f - t).pow(1.6f)
            drawRoundRect(
                brush = glowBrush,
                topLeft = Offset(center.x - half, center.y - half),
                size = Size(half * 2f, half * 2f),
                cornerRadius = CornerRadius(r, r),
                alpha = (ambientStrength * (0.06f + 0.20f * falloff)).coerceIn(0f, 0.34f),
                style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        // 2. Two silky rounded-rectangle reactive contour ribbons orbiting evenly outside all 4 corners
        val innerExpand = (maxMargin * 0.24f) + smoothBass * (maxMargin * 0.14f) * activity
        val outerExpand = (maxMargin * 0.52f) + smoothBass * (maxMargin * 0.20f) * activity
        val innerWaveAmp = (maxMargin * (0.03f + smoothBass * 0.08f)) * activity
        val outerWaveAmp = (maxMargin * (0.05f + smoothBass * 0.11f)) * activity

        buildRoundedRectWavePath(
            target = innerPath,
            center = center,
            halfSize = artHalf + innerExpand,
            cornerRadius = (artCornerPx + innerExpand * 0.85f).coerceAtMost(artHalf + innerExpand),
            amplitudePx = innerWaveAmp,
            phaseRad = activePhase,
            lobesA = 4,
            lobesB = 6,
            samples = 96
        )
        buildRoundedRectWavePath(
            target = outerPath,
            center = center,
            halfSize = artHalf + outerExpand,
            cornerRadius = (artCornerPx + outerExpand * 0.85f).coerceAtMost(artHalf + outerExpand),
            amplitudePx = outerWaveAmp,
            phaseRad = -activePhase * 0.85f + 0.9f,
            lobesA = 3,
            lobesB = 5,
            samples = 96
        )

        val innerAlpha = ((if (palette.isDark) 0.42f else 0.30f) + smoothBass * 0.26f) * (0.38f + 0.62f * activity)
        val outerAlpha = ((if (palette.isDark) 0.26f else 0.18f) + smoothBass * 0.22f) * (0.28f + 0.72f * activity)

        val ribbonBrush = Brush.sweepGradient(
            colors = listOf(
                accentColor.copy(alpha = 0.92f),
                palette.primary.copy(alpha = 0.42f),
                palette.highlight.copy(alpha = 0.88f),
                accentColor.copy(alpha = 0.34f),
                accentColor.copy(alpha = 0.92f)
            ),
            center = center
        )

        drawPath(
            path = outerPath,
            brush = ribbonBrush,
            alpha = outerAlpha.coerceIn(0f, 0.72f),
            style = Stroke(
                width = (1.0.dp.toPx() + smoothBass * 0.6.dp.toPx()),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
        drawPath(
            path = innerPath,
            brush = ribbonBrush,
            alpha = innerAlpha.coerceIn(0f, 0.86f),
            style = Stroke(
                width = (1.4.dp.toPx() + smoothBass * 0.8.dp.toPx()),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

/**
 * Samples a rounded-rectangle perimeter uniformly by arc length and applies smooth normal-axis
 * harmonic ripples fitted with quadratic Bezier curves so corners never clip or look faceted.
 */
private fun buildRoundedRectWavePath(
    target: Path,
    center: Offset,
    halfSize: Float,
    cornerRadius: Float,
    amplitudePx: Float,
    phaseRad: Float,
    lobesA: Int,
    lobesB: Int,
    samples: Int
) {
    target.reset()
    val r = cornerRadius.coerceIn(0f, halfSize)
    val straightHalf = (halfSize - r).coerceAtLeast(0f)
    val straightLen = straightHalf * 2f
    val arcLen = (PI * 0.5).toFloat() * r
    val perimeter = (4f * straightLen + 4f * arcLen).coerceAtLeast(1f)
    val twoPi = (2.0 * PI).toFloat()

    val xs = FloatArray(samples)
    val ys = FloatArray(samples)

    for (i in 0 until samples) {
        val t = i.toFloat() / samples.toFloat()
        var s = t * perimeter
        var px: Float
        var py: Float
        var nx: Float
        var ny: Float

        when {
            // Top edge (left -> right)
            s < straightLen -> {
                px = center.x - straightHalf + s
                py = center.y - halfSize
                nx = 0f
                ny = -1f
            }
            // Top-right corner
            s < straightLen + arcLen -> {
                val u = (s - straightLen) / arcLen.coerceAtLeast(1e-4f)
                val angle = -PI.toFloat() * 0.5f + u * (PI.toFloat() * 0.5f)
                nx = cos(angle)
                ny = sin(angle)
                px = center.x + straightHalf + nx * r
                py = center.y - straightHalf + ny * r
            }
            // Right edge (top -> bottom)
            s < 2f * straightLen + arcLen -> {
                val u = s - (straightLen + arcLen)
                px = center.x + halfSize
                py = center.y - straightHalf + u
                nx = 1f
                ny = 0f
            }
            // Bottom-right corner
            s < 2f * straightLen + 2f * arcLen -> {
                val u = (s - (2f * straightLen + arcLen)) / arcLen.coerceAtLeast(1e-4f)
                val angle = u * (PI.toFloat() * 0.5f)
                nx = cos(angle)
                ny = sin(angle)
                px = center.x + straightHalf + nx * r
                py = center.y + straightHalf + ny * r
            }
            // Bottom edge (right -> left)
            s < 3f * straightLen + 2f * arcLen -> {
                val u = s - (2f * straightLen + 2f * arcLen)
                px = center.x + straightHalf - u
                py = center.y + halfSize
                nx = 0f
                ny = 1f
            }
            // Bottom-left corner
            s < 3f * straightLen + 3f * arcLen -> {
                val u = (s - (3f * straightLen + 2f * arcLen)) / arcLen.coerceAtLeast(1e-4f)
                val angle = PI.toFloat() * 0.5f + u * (PI.toFloat() * 0.5f)
                nx = cos(angle)
                ny = sin(angle)
                px = center.x - straightHalf + nx * r
                py = center.y + straightHalf + ny * r
            }
            // Left edge (bottom -> top)
            s < 4f * straightLen + 3f * arcLen -> {
                val u = s - (3f * straightLen + 3f * arcLen)
                px = center.x - halfSize
                py = center.y + straightHalf - u
                nx = -1f
                ny = 0f
            }
            // Top-left corner
            else -> {
                val u = (s - (4f * straightLen + 3f * arcLen)) / arcLen.coerceAtLeast(1e-4f)
                val angle = PI.toFloat() + u * (PI.toFloat() * 0.5f)
                nx = cos(angle)
                ny = sin(angle)
                px = center.x - straightHalf + nx * r
                py = center.y - straightHalf + ny * r
            }
        }

        val wave = (
            sin(twoPi * lobesA * t + phaseRad) * 0.65f +
                cos(twoPi * lobesB * t - phaseRad * 1.1f) * 0.35f
            ) * amplitudePx
        xs[i] = px + nx * wave
        ys[i] = py + ny * wave
    }

    // Closed quadratic midpoint spline for silky smooth curvature across every edge & corner
    val startMidX = (xs[samples - 1] + xs[0]) * 0.5f
    val startMidY = (ys[samples - 1] + ys[0]) * 0.5f
    target.moveTo(startMidX, startMidY)
    for (i in 0 until samples) {
        val next = (i + 1) % samples
        val midX = (xs[i] + xs[next]) * 0.5f
        val midY = (ys[i] + ys[next]) * 0.5f
        target.quadraticTo(xs[i], ys[i], midX, midY)
    }
    target.close()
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
