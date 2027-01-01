package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.AlabasterCard
import com.example.ui.theme.LocalHydrogenPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

private data class BubbleSeed(
    val xFraction: Float,
    val phaseOffset: Float,
    val speed: Float,
    val radiusFraction: Float,
    val driftAmplitude: Float,
    val maxAlpha: Float
)

private val VesselBubbleSeeds = listOf(
    BubbleSeed(0.16f, 0.08f, 0.34f, 0.022f, 0.028f, 0.56f),
    BubbleSeed(0.28f, 0.44f, 0.46f, 0.016f, 0.022f, 0.48f),
    BubbleSeed(0.39f, 0.72f, 0.28f, 0.026f, 0.024f, 0.42f),
    BubbleSeed(0.51f, 0.19f, 0.52f, 0.014f, 0.018f, 0.62f),
    BubbleSeed(0.62f, 0.57f, 0.31f, 0.024f, 0.026f, 0.44f),
    BubbleSeed(0.73f, 0.85f, 0.42f, 0.018f, 0.020f, 0.54f),
    BubbleSeed(0.84f, 0.31f, 0.37f, 0.020f, 0.025f, 0.46f),
    BubbleSeed(0.22f, 0.91f, 0.58f, 0.012f, 0.016f, 0.50f),
    BubbleSeed(0.68f, 0.12f, 0.49f, 0.013f, 0.018f, 0.58f)
)

/**
 * Glass vessel Play/Pause button combining:
 * 1. Dual-wave liquid fill synced to track progress with adaptive dual-color icon clipping.
 * 2. Bass-reactive surface ripples and rising micro-bubbles.
 * 3. Splash/slosh spring on tap, drain-and-refill transition on track change, and smooth scrub tracking.
 * 4. Curved top-left specular caustic glass reflection and bottom refracted glow.
 * 5. Fluid shape morph: relaxed rounded-square while paused -> taut breathing circle while playing.
 */
@Composable
fun LiquidPlayPauseButton(
    trackId: Long,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    buttonSize: Dp = 78.dp,
    iconSize: Dp = 36.dp,
    testTag: String = "music_play_pause_button",
    positionFlow: StateFlow<Long>? = null,
    bassEnergyFlow: StateFlow<Float>? = null,
    fallbackBassEnergy: Float = 0f
) {
    val palette = LocalHydrogenPalette.current
    val haptic = LocalHapticFeedback.current
    val reducedMotion = rememberReducedMotion()
    val litePerf = com.example.ui.theme.LocalLitePerformance.current
    val calmMode = reducedMotion || litePerf
    val scope = rememberCoroutineScope()

    val livePosMs = if (positionFlow != null) {
        positionFlow.collectAsStateWithLifecycle().value
    } else {
        positionMs
    }
    val rawBass = if (bassEnergyFlow != null) {
        bassEnergyFlow.collectAsStateWithLifecycle().value
    } else {
        fallbackBassEnergy
    }

    val safeDuration = durationMs.coerceAtLeast(1L)
    val rawProgress = (livePosMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)

    // Track drain & refill choreography when switching tracks
    var lastTrackId by remember { mutableStateOf(trackId) }
    val drainMultiplier = remember { Animatable(1f) }
    val sloshTilt = remember { Animatable(0f) }
    val splashAmp = remember { Animatable(0f) }
    var pulseTrigger by remember { mutableIntStateOf(0) }

    LaunchedEffect(trackId) {
        if (lastTrackId != trackId) {
            lastTrackId = trackId
            if (!reducedMotion) {
                drainMultiplier.snapTo(drainMultiplier.value)
                drainMultiplier.animateTo(0f, tween(durationMillis = 220, easing = FastOutLinearInEasing))
                delay(35)
                scope.launch {
                    sloshTilt.snapTo(-0.85f)
                    sloshTilt.animateTo(0f, spring(dampingRatio = 0.36f, stiffness = 210f))
                }
                scope.launch {
                    splashAmp.snapTo(0.95f)
                    splashAmp.animateTo(0f, spring(dampingRatio = 0.42f, stiffness = 190f))
                }
                drainMultiplier.animateTo(1f, spring(dampingRatio = 0.68f, stiffness = 140f))
            } else {
                drainMultiplier.snapTo(1f)
            }
        }
    }

    // Gentle slosh ripple whenever playback starts/stops
    var wasPlaying by remember { mutableStateOf(isPlaying) }
    LaunchedEffect(isPlaying) {
        if (wasPlaying != isPlaying) {
            wasPlaying = isPlaying
            if (!reducedMotion) {
                val direction = if (isPlaying) 1f else -0.7f
                scope.launch {
                    sloshTilt.snapTo(direction * 0.8f)
                    sloshTilt.animateTo(0f, spring(dampingRatio = 0.34f, stiffness = 220f))
                }
                scope.launch {
                    splashAmp.snapTo(if (isPlaying) 0.9f else 0.55f)
                    splashAmp.animateTo(0f, spring(dampingRatio = 0.44f, stiffness = 200f))
                }
            }
        }
    }

    // Smooth fill glides naturally during playback and across scrubs
    val targetFill = (rawProgress * drainMultiplier.value).coerceIn(0f, 1f)
    val smoothFill by animateFloatAsState(
        targetValue = targetFill,
        animationSpec = if (reducedMotion) tween(0) else spring(dampingRatio = 0.78f, stiffness = 100f),
        label = "liquid_fill_level"
    )

    // Continuous wave motion, smoothed bass response, and rising bubble clock
    var wavePhase by remember { mutableFloatStateOf(0f) }
    var bubbleClock by remember { mutableFloatStateOf(0f) }
    var smoothedBass by remember { mutableFloatStateOf(0f) }

    val activityFactor by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0f,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 420),
        label = "liquid_activity_factor"
    )

    LaunchedEffect(isPlaying, calmMode) {
        if (calmMode) {
            wavePhase = 0f
            smoothedBass = 0f
            return@LaunchedEffect
        }
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                val dt = if (lastNanos == 0L) 0.016f else ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = now

                val targetBass = if (isPlaying) rawBass.coerceIn(0f, 1f) else 0f
                val alpha = if (targetBass > smoothedBass) 0.34f else 0.09f
                smoothedBass += (targetBass - smoothedBass) * alpha

                val phaseSpeed = if (isPlaying) {
                    2.6f + smoothedBass * 2.2f + splashAmp.value * 2.4f
                } else {
                    0.55f + splashAmp.value * 2.4f
                }
                wavePhase = (wavePhase + dt * phaseSpeed) % (2f * PI.toFloat() * 100f)

                val bubbleSpeed = if (isPlaying) 1f + smoothedBass * 1.45f else 0.14f
                bubbleClock = (bubbleClock + dt * bubbleSpeed) % 1000f
            }
            if (!isPlaying && splashAmp.value < 0.01f && abs(sloshTilt.value) < 0.01f && smoothedBass < 0.01f) {
                // Keep a calm slow drift when paused rather than stopping abruptly
                delay(16)
            }
        }
    }

    // Fluid shape morph: relaxed rounded-square when paused -> taut breathing circle when playing
    val breathVal = if (isPlaying && !calmMode) {
        val transition = rememberInfiniteTransition(label = "liquid_vessel_breath")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2600, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "liquid_breath_curve"
        ).value
    } else {
        0f
    }

    val cornerPercent by animateFloatAsState(
        targetValue = if (isPlaying) 48f + breathVal * 2f else 28f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 260f),
        label = "liquid_shape_morph"
    )
    val vesselShape = RoundedCornerShape(percent = cornerPercent.toInt().coerceIn(22, 50))

    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) 0.88f else if (isPlaying && !reducedMotion) 1f + breathVal * 0.025f else 1f,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = 420f),
        label = "liquid_press_scale"
    )

    // Pre-allocated Path objects to avoid per-frame allocations in draw scope
    val backWavePath = remember { Path() }
    val frontWavePath = remember { Path() }
    val crestStrokePath = remember { Path() }
    val iconClipPath = remember { Path() }
    val causticPath = remember { Path() }

    val glassBaseColor = if (palette.isDark) {
        palette.glassFillTop.copy(alpha = 0.42f)
    } else {
        Color.White.copy(alpha = 0.54f)
    }
    val glassBottomTint = if (palette.isDark) {
        palette.deepAccent.copy(alpha = 0.16f)
    } else {
        palette.primary.copy(alpha = 0.10f)
    }
    val borderBrush = remember(palette.highlight, palette.primary, palette.deepAccent, palette.isDark) {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = if (palette.isDark) 0.52f else 0.88f),
                palette.highlight.copy(alpha = 0.58f),
                palette.primary.copy(alpha = 0.46f),
                palette.deepAccent.copy(alpha = 0.36f)
            )
        )
    }
    val dryIconTint = remember(palette.deepAccent, palette.highlight, palette.isDark) {
        if (palette.isDark) palette.highlight else palette.deepAccent
    }

    Box(
        modifier = modifier.size(buttonSize + 26.dp),
        contentAlignment = Alignment.Center
    ) {
        PlayPulseRingOverlay(
            trigger = pulseTrigger,
            color = palette.primary,
            size = buttonSize + 26.dp
        )

        Box(
            modifier = Modifier
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                }
                .size(buttonSize)
                .shadow(
                    elevation = if (pressed) 8.dp else 18.dp,
                    shape = vesselShape,
                    ambientColor = palette.primary.copy(alpha = 0.28f + smoothFill * 0.26f),
                    spotColor = palette.primary.copy(alpha = 0.26f + smoothFill * 0.26f)
                )
                .clip(vesselShape)
                .background(
                    Brush.verticalGradient(listOf(glassBaseColor, glassBottomTint))
                )
                .border(
                    width = 1.25.dp,
                    brush = borderBrush,
                    shape = vesselShape
                )
                .testTag(testTag)
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(color = palette.highlight),
                    onClick = {
                        pulseTrigger++
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (!reducedMotion) {
                            scope.launch {
                                sloshTilt.snapTo(if (isPlaying) -0.9f else 0.9f)
                                sloshTilt.animateTo(0f, spring(dampingRatio = 0.34f, stiffness = 220f))
                            }
                            scope.launch {
                                splashAmp.snapTo(1f)
                                splashAmp.animateTo(0f, spring(dampingRatio = 0.40f, stiffness = 190f))
                            }
                        }
                        onClick()
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            // 1. Dual-wave liquid fill, bubbles, and glass caustics
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val fill = smoothFill
                val bass = smoothedBass
                val splash = splashAmp.value
                val tilt = sloshTilt.value

                // Keep a tiny visible liquid sliver when near 0% so the vessel already whispers theme color
                val effectiveFill = (fill * 0.96f + 0.04f).coerceIn(0f, 1f)
                val baseWaterY = h * (1f - effectiveFill)
                val amplitude = if (reducedMotion) {
                    0f
                } else {
                    val calm = (0.6.dp.toPx() * (1f - activityFactor) + 2.8.dp.toPx() * activityFactor)
                    val endFade = (sin(effectiveFill.coerceIn(0.02f, 0.98f) * PI).toFloat()).coerceIn(0.22f, 1f)
                    (calm + bass * 3.4.dp.toPx() + splash * 4.5.dp.toPx()) * endFade
                }
                val tiltPx = if (reducedMotion) 0f else tilt * 9.dp.toPx()

                // Back swell wave (softer, deeper, counter-phase)
                buildWavePath(
                    path = backWavePath,
                    width = w,
                    height = h,
                    baseY = baseWaterY - (if (reducedMotion) 0f else 1.4.dp.toPx() * (0.4f + activityFactor * 0.6f)),
                    amplitude = amplitude * 0.85f,
                    phase = -wavePhase * 0.82f + 1.4f,
                    tiltPx = -tiltPx * 0.55f,
                    bass = bass * 0.7f
                )
                drawPath(
                    path = backWavePath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            palette.highlight.copy(alpha = 0.44f),
                            palette.primary.copy(alpha = 0.52f),
                            palette.deepAccent.copy(alpha = 0.64f)
                        ),
                        startY = (baseWaterY - amplitude).coerceAtLeast(0f),
                        endY = h
                    )
                )

                // Front primary crest wave
                buildWavePath(
                    path = frontWavePath,
                    width = w,
                    height = h,
                    baseY = baseWaterY,
                    amplitude = amplitude,
                    phase = wavePhase,
                    tiltPx = tiltPx,
                    bass = bass,
                    crestOut = crestStrokePath
                )
                drawPath(
                    path = frontWavePath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            lerp(palette.primary, palette.highlight, 0.46f).copy(alpha = 0.88f),
                            palette.primary.copy(alpha = 0.94f),
                            palette.deepAccent.copy(alpha = 0.98f)
                        ),
                        startY = (baseWaterY - amplitude).coerceAtLeast(0f),
                        endY = h
                    )
                )

                // Bubbles + refracted bottom caustic strictly clipped inside the front liquid
                clipPath(frontWavePath) {
                    // Bottom caustic light pool
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                palette.highlight.copy(alpha = 0.34f + bass * 0.16f),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.5f, h * 0.92f),
                            radius = w * 0.58f
                        ),
                        radius = w * 0.58f,
                        center = Offset(w * 0.5f, h * 0.92f)
                    )

                    if (!calmMode && effectiveFill > 0.08f) {
                        val liquidHeight = (h - baseWaterY).coerceAtLeast(1f)
                        for (seed in VesselBubbleSeeds) {
                            val life = ((bubbleClock * seed.speed + seed.phaseOffset) % 1f)
                            val y = h - life * (liquidHeight + 6.dp.toPx())
                            if (y in baseWaterY..(h - 1f)) {
                                val sway = sin((bubbleClock * 1.9f + seed.phaseOffset * 12f).toDouble()).toFloat()
                                val x = w * (seed.xFraction + sway * seed.driftAmplitude)
                                val surfaceFade = ((y - baseWaterY) / 14.dp.toPx()).coerceIn(0f, 1f)
                                val birthFade = (life / 0.12f).coerceIn(0f, 1f)
                                val bubbleAlpha = seed.maxAlpha * surfaceFade * birthFade * (0.45f + activityFactor * 0.55f)
                                val radius = w * seed.radiusFraction * (1f + bass * 0.25f) * (1f - life * 0.22f)
                                if (bubbleAlpha > 0.02f && radius > 0.5f) {
                                    drawCircle(
                                        color = Color.White.copy(alpha = bubbleAlpha),
                                        radius = radius,
                                        center = Offset(x, y)
                                    )
                                    drawCircle(
                                        color = Color.White.copy(alpha = bubbleAlpha * 0.9f),
                                        radius = radius * 0.35f,
                                        center = Offset(x - radius * 0.28f, y - radius * 0.28f)
                                    )
                                }
                            }
                        }
                    }
                }

                // Luminous meniscus crest line across the front wave
                if (effectiveFill > 0.02f && effectiveFill < 0.985f) {
                    drawPath(
                        path = crestStrokePath,
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                palette.highlight.copy(alpha = 0.25f),
                                Color.White.copy(alpha = 0.68f + bass * 0.24f),
                                palette.highlight.copy(alpha = 0.62f),
                                Color.White.copy(alpha = 0.30f)
                            )
                        ),
                        style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // Curved top-left glass specular caustic reflection
                drawGlassCaustic(causticPath, w, h, (cornerPercent / 100f).coerceIn(0.22f, 0.50f))
            }

            // 2. Dry icon layer (above the waterline) — crisp accent tone + primary TalkBack label
            PlayPauseMorphIcon(
                isPlaying = isPlaying,
                tint = dryIconTint,
                size = iconSize
            )

            // 3. Wet icon layer (inside the liquid) — luminous alabaster white clipped strictly to the wave path
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clearAndSetSemantics {}
                    .drawWithContent {
                        val w = size.width
                        val h = size.height
                        val effectiveFill = (smoothFill * 0.96f + 0.04f).coerceIn(0f, 1f)
                        val baseWaterY = h * (1f - effectiveFill)
                        val amplitude = if (reducedMotion) {
                            0f
                        } else {
                            val calm = (0.6.dp.toPx() * (1f - activityFactor) + 2.8.dp.toPx() * activityFactor)
                            val endFade = (sin(effectiveFill.coerceIn(0.02f, 0.98f) * PI).toFloat()).coerceIn(0.22f, 1f)
                            (calm + smoothedBass * 3.4.dp.toPx() + splashAmp.value * 4.5.dp.toPx()) * endFade
                        }
                        val tiltPx = if (reducedMotion) 0f else sloshTilt.value * 9.dp.toPx()
                        buildWavePath(
                            path = iconClipPath,
                            width = w,
                            height = h,
                            baseY = baseWaterY,
                            amplitude = amplitude,
                            phase = wavePhase,
                            tiltPx = tiltPx,
                            bass = smoothedBass
                        )
                        clipPath(iconClipPath) {
                            this@drawWithContent.drawContent()
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                PlayPauseMorphIcon(
                    isPlaying = isPlaying,
                    tint = AlabasterCard,
                    size = iconSize
                )
            }
        }
    }
}

private fun buildWavePath(
    path: Path,
    width: Float,
    height: Float,
    baseY: Float,
    amplitude: Float,
    phase: Float,
    tiltPx: Float,
    bass: Float,
    crestOut: Path? = null
) {
    path.reset()
    crestOut?.reset()
    val steps = 28
    val twoPi = (2.0 * PI).toFloat()

    for (i in 0..steps) {
        val t = i.toFloat() / steps
        val x = t * width
        val slant = (t - 0.5f) * 2f * tiltPx
        val primary = sin((t * twoPi * 1.15f + phase).toDouble()).toFloat()
        val ripple = sin((t * twoPi * 2.4f - phase * 1.55f).toDouble()).toFloat() * (0.18f + bass * 0.34f)
        val y = (baseY + slant + (primary + ripple) * amplitude).coerceIn(-6f, height + 6f)
        if (i == 0) {
            path.moveTo(x, y)
            crestOut?.moveTo(x, y)
        } else {
            path.lineTo(x, y)
            crestOut?.lineTo(x, y)
        }
    }
    path.lineTo(width, height + 8f)
    path.lineTo(0f, height + 8f)
    path.close()
}

private fun DrawScope.drawGlassCaustic(causticPath: Path, w: Float, h: Float, cornerFraction: Float) {
    // Soft curved top-left crystal highlight arc
    causticPath.reset()
    causticPath.moveTo(w * 0.16f, h * 0.34f)
    causticPath.quadraticTo(w * 0.22f, h * 0.14f, w * 0.52f, h * 0.11f)
    causticPath.quadraticTo(w * 0.32f, h * 0.19f, w * 0.21f, h * 0.37f)
    causticPath.close()
    drawPath(
        path = causticPath,
        brush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.52f),
                Color.White.copy(alpha = 0.04f)
            ),
            start = Offset(w * 0.16f, h * 0.11f),
            end = Offset(w * 0.45f, h * 0.38f)
        )
    )

    // Tiny glossy jewel dot near upper-left shoulder
    drawRoundRect(
        color = Color.White.copy(alpha = 0.46f),
        topLeft = Offset(w * 0.58f, h * 0.105f),
        size = Size(w * 0.09f, h * 0.032f),
        cornerRadius = CornerRadius(h * 0.02f, h * 0.02f)
    )

    // Delicate inner glass rim reflection matched to the live vessel morph
    val innerRadius = w * cornerFraction * 0.92f
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.24f),
                Color.Transparent,
                Color.White.copy(alpha = 0.14f)
            )
        ),
        topLeft = Offset(w * 0.04f, h * 0.04f),
        size = Size(w * 0.92f, h * 0.92f),
        cornerRadius = CornerRadius(innerRadius, innerRadius),
        style = Stroke(width = 0.8.dp.toPx())
    )
}
