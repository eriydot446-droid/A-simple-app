package com.example.ui.components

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.EdgeLightIntensity
import com.example.ui.formatDuration
import com.example.ui.theme.LocalHydrogenPalette
import com.example.ui.theme.TabularTimestampStyle
import com.example.ui.theme.VideoGlassFill
import com.example.ui.theme.VideoIvoryText
import com.example.ui.theme.VideoMutedText
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Flowing wave progress scrubber with spring-damped amplitude settle when pausing,
 * bass-reactive modulation, floating scrub timestamp capsule, and ThemeAccent harmony.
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
    accentColor: Color = LocalHydrogenPalette.current.highlight,
    testTag: String = "wave_progress_bar"
) {
    val palette = LocalHydrogenPalette.current
    val useDark = darkCinema || palette.isDark
    val reducedMotion = rememberReducedMotion()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    var trackWidthPx by remember { mutableFloatStateOf(1f) }

    val actualFraction = if (durationMs > 0L) {
        (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val displayFraction = if (isDragging) dragFraction else actualFraction

    // Spring-dampen wave amplitude smoothly when pausing instead of snapping straight to flat
    val waveActivity by animateFloatAsState(
        targetValue = if (isPlaying && !reducedMotion) 1f else 0.16f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 200f),
        label = "wave_activity"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "wave_phase")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    val displayMs = if (isDragging) (dragFraction * durationMs).toLong() else positionMs

    Column(modifier = modifier.fillMaxWidth()) {
        Box(modifier = Modifier.fillMaxWidth()) {
            androidx.compose.animation.AnimatedVisibility(
                visible = isDragging && durationMs > 0L,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset {
                        val approxHalfPillPx = with(density) { 28.dp.toPx() }
                        val usable = (trackWidthPx - approxHalfPillPx * 2f).coerceAtLeast(1f)
                        IntOffset(x = (dragFraction * usable).roundToInt(), y = with(density) { (-28).dp.roundToPx() })
                    }
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (useDark) VideoGlassFill else palette.ink.copy(alpha = 0.88f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = formatDuration(displayMs),
                        style = TabularTimestampStyle,
                        color = if (useDark) accentColor else Color.White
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

                val inactiveColor = if (useDark) {
                    VideoIvoryText.copy(alpha = 0.24f)
                } else {
                    palette.divider.copy(alpha = 0.85f)
                }

                drawLine(
                    color = inactiveColor,
                    start = Offset(thumbX, midY),
                    end = Offset(trackEnd, midY),
                    strokeWidth = 2.6.dp.toPx(),
                    cap = StrokeCap.Round
                )

                val activeWidth = (thumbX - trackStart).coerceAtLeast(0f)
                if (activeWidth > 1f) {
                    val baseAmp = 4.6.dp.toPx() * waveActivity
                    val amp = (baseAmp + bassEnergy * 4.4.dp.toPx() * waveActivity).coerceAtMost(size.height * 0.34f)
                    val wavelength = 34.dp.toPx()
                    val activePhase = if (reducedMotion) 0f else phase

                    val path = Path()
                    val shadowPath = Path()
                    val steps = (activeWidth / 2.5f).toInt().coerceIn(8, 220)
                    for (i in 0..steps) {
                        val t = i.toFloat() / steps.toFloat()
                        val x = trackStart + activeWidth * t
                        val envelope = sin(t * PI).toFloat().coerceAtLeast(0f)
                        val primary = sin((x / wavelength) * 2f * PI - activePhase).toFloat()
                        val harmonic = 0.28f * sin((x / (wavelength * 0.55f)) * 2f * PI + activePhase * 1.4f).toFloat()
                        val y = midY + (primary + harmonic) * amp * (0.28f + 0.72f * envelope)
                        if (i == 0) {
                            path.moveTo(x, y)
                            shadowPath.moveTo(x, y + 1.5.dp.toPx())
                        } else {
                            path.lineTo(x, y)
                            shadowPath.lineTo(x, y + 1.5.dp.toPx())
                        }
                    }

                    drawPath(
                        path = shadowPath,
                        color = accentColor.copy(alpha = if (useDark) 0.30f else 0.40f),
                        style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                    )

                    val waveBrush = Brush.horizontalGradient(
                        colors = if (useDark) {
                            listOf(palette.deepAccent, accentColor, palette.highlight)
                        } else {
                            listOf(palette.deepAccent, palette.primary, accentColor)
                        },
                        startX = trackStart,
                        endX = thumbX.coerceAtLeast(trackStart + 1f)
                    )
                    drawPath(
                        path = path,
                        brush = waveBrush,
                        style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                val outerGlowRadius = ((if (isDragging) 14.dp else 10.dp).toPx() + bassEnergy * 3.dp.toPx()).coerceAtLeast(1f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accentColor.copy(alpha = 0.55f), Color.Transparent),
                        center = Offset(thumbX, midY),
                        radius = outerGlowRadius
                    ),
                    radius = outerGlowRadius,
                    center = Offset(thumbX, midY)
                )
                drawCircle(
                    color = if (useDark) accentColor else palette.primary,
                    radius = (if (isDragging) 7.dp else 5.5.dp).toPx(),
                    center = Offset(thumbX, midY)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.92f),
                    radius = (if (isDragging) 3.dp else 2.4.dp).toPx(),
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

@Composable
fun MiniWaveProgressLine(
    progress: Float,
    isPlaying: Boolean,
    bassEnergy: Float,
    modifier: Modifier = Modifier
) {
    val palette = LocalHydrogenPalette.current
    val reducedMotion = rememberReducedMotion()
    val waveActivity by animateFloatAsState(
        targetValue = if (isPlaying && !reducedMotion) 1f else 0.1f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 220f),
        label = "mini_wave_activity"
    )
    val infiniteTransition = rememberInfiniteTransition(label = "mini_wave")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "mini_phase"
    )
    Canvas(modifier = modifier.height(6.dp)) {
        val midY = size.height / 2f
        val clamped = progress.coerceIn(0f, 1f)
        val endX = size.width * clamped

        drawLine(
            color = palette.highlight.copy(alpha = 0.44f),
            start = Offset(0f, midY),
            end = Offset(size.width, midY),
            strokeWidth = 1.6.dp.toPx(),
            cap = StrokeCap.Round
        )

        if (endX > 2f) {
            val path = Path()
            val amp = (1.3.dp.toPx() * waveActivity) + bassEnergy * 1.1.dp.toPx() * waveActivity
            val steps = (endX / 4f).toInt().coerceIn(4, 90)
            for (i in 0..steps) {
                val t = i.toFloat() / steps.toFloat()
                val x = endX * t
                val y = midY + sin((x / 20.dp.toPx()) * 2f * PI - if (reducedMotion) 0f else phase).toFloat() * amp
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(
                path = path,
                brush = Brush.horizontalGradient(listOf(palette.deepAccent, palette.primary, palette.highlight)),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            )
        }
    }
}

/**
 * Subtle bass-reactive edge lighting supporting intensity presets and adaptive artwork/theme accent.
 */
fun Modifier.bassReactiveEdgeLighting(
    energy: Float,
    enabled: Boolean,
    darkCinema: Boolean = false,
    intensityPreset: EdgeLightIntensity = EdgeLightIntensity.BALANCED,
    accentColor: Color = Color(0xFFDEC48E)
): Modifier = drawWithContent {
    drawContent()
    if (!enabled || energy <= 0.008f) return@drawWithContent

    val scaled = (energy * intensityPreset.multiplier).coerceIn(0f, 1.35f)
    val baseAlpha = ((if (darkCinema) 0.14f else 0.10f) + scaled * (if (darkCinema) 0.30f else 0.24f)).coerceIn(0f, 0.58f)
    val borderDepth = (20.dp.toPx() + scaled * 36.dp.toPx()).coerceAtMost(size.minDimension * 0.24f)
    val midTone = accentColor.copy(alpha = 0.85f)

    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(accentColor.copy(alpha = baseAlpha * 0.9f), midTone.copy(alpha = baseAlpha * 0.25f), Color.Transparent),
            startY = 0f,
            endY = borderDepth
        )
    )
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color.Transparent, midTone.copy(alpha = baseAlpha * 0.28f), accentColor.copy(alpha = baseAlpha * 0.95f)),
            startY = (size.height - borderDepth).coerceAtLeast(0f),
            endY = size.height
        )
    )
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(accentColor.copy(alpha = baseAlpha * 0.85f), midTone.copy(alpha = baseAlpha * 0.22f), Color.Transparent),
            startX = 0f,
            endX = borderDepth * 0.85f
        )
    )
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(Color.Transparent, midTone.copy(alpha = baseAlpha * 0.22f), accentColor.copy(alpha = baseAlpha * 0.85f)),
            startX = (size.width - borderDepth * 0.85f).coerceAtLeast(0f),
            endX = size.width
        )
    )

    val rimAlpha = (0.16f + scaled * 0.40f).coerceIn(0f, 0.68f)
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(
                accentColor.copy(alpha = rimAlpha),
                midTone.copy(alpha = rimAlpha * 0.55f),
                accentColor.copy(alpha = rimAlpha)
            )
        ),
        style = Stroke(width = (1.2.dp.toPx() + scaled * 1.4.dp.toPx()))
    )
}

/**
 * Luxury subtle reactive waveform halo orbiting behind Now Playing album artwork.
 * Uses smooth polar harmonics modulated by bass energy and spring-damped activity when paused.
 */
@Composable
fun ReactiveWaveformHalo(
    energy: Float,
    isPlaying: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalHydrogenPalette.current
    val reducedMotion = rememberReducedMotion()

    val activity by animateFloatAsState(
        targetValue = if (isPlaying && !reducedMotion) 1f else 0.12f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 170f),
        label = "halo_wave_activity"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "halo_wave_phase")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "halo_phase"
    )

    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val maxR = (size.minDimension / 2f).coerceAtLeast(1f)
        val clampedEnergy = energy.coerceIn(0f, 1f)
        val activePhase = if (reducedMotion) 0f else phase

        // Soft diffused aura beneath artwork
        val auraAlpha = ((if (palette.isDark) 0.24f else 0.18f) + clampedEnergy * 0.18f) * (0.45f + 0.55f * activity)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    accentColor.copy(alpha = auraAlpha),
                    palette.primary.copy(alpha = auraAlpha * 0.42f),
                    Color.Transparent
                ),
                center = center,
                radius = maxR * (0.94f + clampedEnergy * 0.06f)
            ),
            radius = maxR * (0.94f + clampedEnergy * 0.06f),
            center = center
        )

        // Subtle reactive outer ribbon + gentle inner harmonic wave
        val samples = 72
        val baseRingR = maxR * (0.81f + clampedEnergy * 0.045f * activity)
        val waveAmp = maxR * (0.018f + clampedEnergy * 0.065f) * activity
        val outerPath = Path()
        val innerPath = Path()
        val innerBaseR = maxR * (0.76f + clampedEnergy * 0.025f * activity)

        for (i in 0..samples) {
            val theta = (i.toFloat() / samples.toFloat()) * (2f * PI).toFloat()
            val w1 = sin(theta * 6f + activePhase).toFloat()
            val w2 = 0.45f * sin(theta * 11f - activePhase * 1.6f).toFloat()
            val w3 = 0.25f * cos(theta * 3f + activePhase * 0.8f).toFloat()
            val rOuter = (baseRingR + (w1 + w2 + w3) * waveAmp).coerceAtMost(maxR * 0.99f)
            val ox = center.x + cos(theta) * rOuter
            val oy = center.y + sin(theta) * rOuter

            val iw = sin(theta * 8f - activePhase * 1.2f).toFloat() * (waveAmp * 0.52f)
            val rInner = (innerBaseR + iw).coerceAtMost(maxR * 0.95f)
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

        val ribbonAlpha = ((if (palette.isDark) 0.42f else 0.34f) + clampedEnergy * 0.28f) * activity
        if (ribbonAlpha > 0.02f) {
            drawPath(
                path = outerPath,
                brush = Brush.sweepGradient(
                    colors = listOf(
                        accentColor.copy(alpha = ribbonAlpha),
                        palette.primary.copy(alpha = ribbonAlpha * 0.45f),
                        palette.highlight.copy(alpha = ribbonAlpha * 0.85f),
                        accentColor.copy(alpha = ribbonAlpha * 0.35f),
                        accentColor.copy(alpha = ribbonAlpha)
                    ),
                    center = center
                ),
                style = Stroke(width = (1.6.dp.toPx() + clampedEnergy * 1.4.dp.toPx()), cap = StrokeCap.Round)
            )
            drawPath(
                path = innerPath,
                color = palette.highlight.copy(alpha = ribbonAlpha * 0.52f),
                style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // Delicate radial micro-spokes softly rising with bass energy
        val spokeCount = 36
        val spokeAlpha = ((if (palette.isDark) 0.36f else 0.28f) + clampedEnergy * 0.34f) * activity
        if (spokeAlpha > 0.02f) {
            for (s in 0 until spokeCount) {
                val theta = (s.toFloat() / spokeCount.toFloat()) * (2f * PI).toFloat()
                val mod = (0.5f + 0.5f * sin(theta * 5f + activePhase * 1.8f).toFloat())
                val len = maxR * (0.015f + clampedEnergy * 0.075f * mod) * activity
                val rStart = maxR * 0.82f
                val rEnd = (rStart + len).coerceAtMost(maxR * 0.99f)
                drawLine(
                    color = accentColor.copy(alpha = spokeAlpha * (0.45f + 0.55f * mod)),
                    start = Offset(center.x + cos(theta) * rStart, center.y + sin(theta) * rStart),
                    end = Offset(center.x + cos(theta) * rEnd, center.y + sin(theta) * rEnd),
                    strokeWidth = 1.8.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
    }
}


/**
 * Luxury subtle reactive waveform halo orbiting behind Now Playing album artwork.
 * Uses smooth polar harmonics modulated by bass energy and spring-damped activity when paused.
 */
@Composable
fun ReactiveWaveformHalo(
    energy: Float,
    isPlaying: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalHydrogenPalette.current
    val reducedMotion = rememberReducedMotion()

    val activity by animateFloatAsState(
        targetValue = if (isPlaying && !reducedMotion) 1f else 0.12f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 170f),
        label = "halo_wave_activity"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "halo_wave_phase")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "halo_phase"
    )

    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val maxR = (size.minDimension / 2f).coerceAtLeast(1f)
        val clampedEnergy = energy.coerceIn(0f, 1f)
        val activePhase = if (reducedMotion) 0f else phase

        // Soft diffused aura beneath artwork
        val auraAlpha = ((if (palette.isDark) 0.24f else 0.18f) + clampedEnergy * 0.18f) * (0.45f + 0.55f * activity)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    accentColor.copy(alpha = auraAlpha),
                    palette.primary.copy(alpha = auraAlpha * 0.42f),
                    Color.Transparent
                ),
                center = center,
                radius = maxR * (0.94f + clampedEnergy * 0.06f)
            ),
            radius = maxR * (0.94f + clampedEnergy * 0.06f),
            center = center
        )

        // Subtle reactive outer ribbon + gentle inner harmonic wave
        val samples = 72
        val baseRingR = maxR * (0.81f + clampedEnergy * 0.045f * activity)
        val waveAmp = maxR * (0.018f + clampedEnergy * 0.065f) * activity
        val outerPath = Path()
        val innerPath = Path()
        val innerBaseR = maxR * (0.76f + clampedEnergy * 0.025f * activity)

        for (i in 0..samples) {
            val theta = (i.toFloat() / samples.toFloat()) * (2f * PI).toFloat()
            val w1 = sin(theta * 6f + activePhase).toFloat()
            val w2 = 0.45f * sin(theta * 11f - activePhase * 1.6f).toFloat()
            val w3 = 0.25f * cos(theta * 3f + activePhase * 0.8f).toFloat()
            val rOuter = (baseRingR + (w1 + w2 + w3) * waveAmp).coerceAtMost(maxR * 0.99f)
            val ox = center.x + cos(theta) * rOuter
            val oy = center.y + sin(theta) * rOuter

            val iw = sin(theta * 8f - activePhase * 1.2f).toFloat() * (waveAmp * 0.52f)
            val rInner = (innerBaseR + iw).coerceAtMost(maxR * 0.95f)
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

        val ribbonAlpha = ((if (palette.isDark) 0.42f else 0.34f) + clampedEnergy * 0.28f) * activity
        if (ribbonAlpha > 0.02f) {
            drawPath(
                path = outerPath,
                brush = Brush.sweepGradient(
                    colors = listOf(
                        accentColor.copy(alpha = ribbonAlpha),
                        palette.primary.copy(alpha = ribbonAlpha * 0.45f),
                        palette.highlight.copy(alpha = ribbonAlpha * 0.85f),
                        accentColor.copy(alpha = ribbonAlpha * 0.35f),
                        accentColor.copy(alpha = ribbonAlpha)
                    ),
                    center = center
                ),
                style = Stroke(width = (1.6.dp.toPx() + clampedEnergy * 1.4.dp.toPx()), cap = StrokeCap.Round)
            )
            drawPath(
                path = innerPath,
                color = palette.highlight.copy(alpha = ribbonAlpha * 0.52f),
                style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // Delicate radial micro-spokes softly rising with bass energy
        val spokeCount = 36
        val spokeAlpha = ((if (palette.isDark) 0.36f else 0.28f) + clampedEnergy * 0.34f) * activity
        if (spokeAlpha > 0.02f) {
            for (s in 0 until spokeCount) {
                val theta = (s.toFloat() / spokeCount.toFloat()) * (2f * PI).toFloat()
                val mod = (0.5f + 0.5f * sin(theta * 5f + activePhase * 1.8f).toFloat())
                val len = maxR * (0.015f + clampedEnergy * 0.075f * mod) * activity
                val rStart = maxR * 0.82f
                val rEnd = (rStart + len).coerceAtMost(maxR * 0.99f)
                drawLine(
                    color = accentColor.copy(alpha = spokeAlpha * (0.45f + 0.55f * mod)),
                    start = Offset(center.x + cos(theta) * rStart, center.y + sin(theta) * rStart),
                    end = Offset(center.x + cos(theta) * rEnd, center.y + sin(theta) * rEnd),
                    strokeWidth = 1.8.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

