package com.example.ui.components

import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AlabasterCard
import com.example.ui.theme.LocalHydrogenPalette
import com.example.ui.theme.VideoGlassBorder
import com.example.ui.theme.VideoGlassFill
import com.example.ui.theme.VideoIvoryText
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Distinct per-button GPU-accelerated tap animations shared across GlassIconCapsule buttons.
 */
enum class IconMotionStyle {
    NONE,
    CONVEYOR_LEFT,
    CONVEYOR_RIGHT,
    SPARKLE_FLARE,
    STAMP_DROP,
    FAN_LIFT,
    RADAR_SWEEP,
    GEAR_RATCHET,
    BAR_WAVE
}

/**
 * Respects the device's system Animator Duration Scale so users who prefer reduced motion
 * get clean, instant transitions instead of extended choreography.
 */
@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            val scale = Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
            scale == 0f
        }.getOrDefault(false)
    }
}

/**
 * GPU-only press-and-release spring scale modifier for tactile button/card feedback.
 * Never triggers layout passes while animating and automatically honors reduced motion.
 */
fun Modifier.pressSpring(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.96f,
    stiffness: Float = 520f,
    dampingRatio: Float = 0.68f
): Modifier = composed {
    val reducedMotion = rememberReducedMotion()
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) pressedScale else 1f,
        animationSpec = spring(dampingRatio = dampingRatio, stiffness = stiffness),
        label = "press_spring_scale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Soft champagne-gold highlight glint that sweeps diagonally across a button when triggered.
 * Draws only while sweeping so resting frames incur zero GPU cost.
 */
@Composable
fun Modifier.goldSheenSweep(
    trigger: Int,
    enabled: Boolean = true,
    sheenColor: Color = Color.White.copy(alpha = 0.42f)
): Modifier {
    val reducedMotion = rememberReducedMotion()
    val progress = remember { Animatable(1f) }
    LaunchedEffect(trigger) {
        if (enabled && !reducedMotion && trigger > 0) {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 460, easing = FastOutSlowInEasing)
            )
        }
    }
    return this.drawWithContent {
        drawContent()
        val p = progress.value
        if (enabled && !reducedMotion && p in 0.001f..0.999f && size.width > 2f && size.height > 2f) {
            val bandW = size.width * 0.42f
            val x = -bandW + (size.width + bandW * 2f) * p
            val brush = Brush.linearGradient(
                colors = listOf(Color.Transparent, sheenColor, Color.Transparent),
                start = Offset(x, 0f),
                end = Offset(x + bandW, size.height)
            )
            drawRect(brush = brush)
        }
    }
}

/**
 * Double staggered expanding gold sonic shockwave rings emitted on Play/Pause taps.
 */
@Composable
fun PlayPulseRingOverlay(
    trigger: Int,
    color: Color,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotion()
    val progress = remember { Animatable(1f) }
    LaunchedEffect(trigger) {
        if (!reducedMotion && trigger > 0) {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing)
            )
        }
    }
    val p = progress.value
    if (!reducedMotion && p in 0.001f..0.999f) {
        Canvas(modifier = modifier.size(size)) {
            val minD = this.size.minDimension
            // Primary shockwave ring
            val p1 = (p / 0.78f).coerceIn(0f, 1f)
            if (p1 < 1f) {
                val r1 = minD * (0.31f + 0.27f * p1)
                drawCircle(
                    color = color.copy(alpha = (1f - p1) * 0.78f),
                    radius = r1,
                    style = Stroke(width = (3.4.dp.toPx() * (1f - p1 * 0.65f)).coerceAtLeast(1f))
                )
            }
            // Secondary staggered outer echo ring
            val p2 = ((p - 0.18f) / 0.82f).coerceIn(0f, 1f)
            if (p2 > 0f && p2 < 1f) {
                val r2 = minD * (0.33f + 0.34f * p2)
                drawCircle(
                    color = color.copy(alpha = (1f - p2) * 0.52f),
                    radius = r2,
                    style = Stroke(width = (2.2.dp.toPx() * (1f - p2 * 0.7f)).coerceAtLeast(0.8f))
                )
            }
        }
    }
}

/**
 * Springy checkmark badge that pops in cleanly when an accent swatch, icon card, or item is selected.
 */
@Composable
fun SpringCheckBadge(
    visible: Boolean,
    containerColor: Color,
    tint: Color = AlabasterCard,
    badgeSize: Dp = 20.dp,
    iconSize: Dp = 13.dp,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotion()
    AnimatedVisibility(
        visible = visible,
        enter = if (reducedMotion) {
            fadeIn(tween(0))
        } else {
            scaleIn(
                initialScale = 0.3f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = 480f
                )
            ) + fadeIn(tween(120))
        },
        exit = if (reducedMotion) {
            fadeOut(tween(0))
        } else {
            scaleOut(targetScale = 0.4f, animationSpec = tween(120)) + fadeOut(tween(100))
        },
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .size(badgeSize)
                .clip(CircleShape)
                .background(containerColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Selected",
                tint = tint,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

/**
 * Compact value label (such as playback speed `1.25x` or rotation `90°`) with a crisp odometer roll.
 */
@Composable
fun AnimatedValueLabel(
    text: String,
    content: @Composable (String) -> Unit
) {
    val reducedMotion = rememberReducedMotion()
    AnimatedContent(
        targetState = text,
        transitionSpec = {
            if (reducedMotion) {
                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
            } else {
                (slideInVertically(tween(240, easing = FastOutSlowInEasing)) { h -> h } +
                    fadeIn(tween(180)) +
                    scaleIn(
                        initialScale = 0.72f,
                        animationSpec = spring(dampingRatio = 0.56f, stiffness = 420f)
                    )) togetherWith
                    (slideOutVertically(tween(190)) { h -> -h } + fadeOut(tween(140)))
            }
        },
        label = "animated_value_label"
    ) { value ->
        content(value)
    }
}

/**
 * Play/Pause morph with a crisp twist and elastic overshoot pop.
 */
@Composable
fun PlayPauseMorphIcon(
    isPlaying: Boolean,
    tint: Color,
    size: Dp = 24.dp,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotion()
    val twist = remember { Animatable(0f) }
    LaunchedEffect(isPlaying) {
        if (!reducedMotion) {
            twist.snapTo(if (isPlaying) -35f else 35f)
            twist.animateTo(0f, spring(dampingRatio = 0.50f, stiffness = 420f))
        }
    }
    AnimatedContent(
        targetState = isPlaying,
        transitionSpec = {
            if (reducedMotion) {
                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
            } else {
                (fadeIn(tween(180)) + scaleIn(
                    initialScale = 0.48f,
                    animationSpec = spring(dampingRatio = 0.52f, stiffness = 420f)
                )) togetherWith
                    (fadeOut(tween(130)) + scaleOut(targetScale = 0.55f, animationSpec = tween(140)))
            }
        },
        label = "play_pause_morph",
        modifier = modifier
    ) { playing ->
        Icon(
            imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = if (playing) "Pause" else "Play",
            tint = tint,
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    rotationZ = twist.value
                }
        )
    }
}

/**
 * Glass capsule favorite button with bold elastic heartbeat overshoot and 8 radiating gold sparks.
 */
@Composable
fun FavoriteBurstCapsule(
    isFavorite: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    darkCinema: Boolean = false,
    testTag: String? = null
) {
    val palette = LocalHydrogenPalette.current
    val haptic = LocalHapticFeedback.current
    val reducedMotion = rememberReducedMotion()
    val useDark = darkCinema || palette.isDark
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val burstProgress = remember { Animatable(0f) }
    val popScale = remember { Animatable(1f) }
    val heartTilt = remember { Animatable(0f) }

    LaunchedEffect(isFavorite) {
        if (isFavorite && !reducedMotion) {
            burstProgress.snapTo(0f)
            popScale.snapTo(0.68f)
            heartTilt.snapTo(-16f)
            popScale.animateTo(1.42f, tween(durationMillis = 120, easing = FastOutSlowInEasing))
            popScale.animateTo(1f, spring(dampingRatio = 0.40f, stiffness = 360f))
            heartTilt.animateTo(0f, spring(dampingRatio = 0.42f, stiffness = 360f))
        }
    }
    LaunchedEffect(isFavorite) {
        if (isFavorite && !reducedMotion) {
            burstProgress.snapTo(0f)
            burstProgress.animateTo(1f, tween(durationMillis = 540, easing = FastOutSlowInEasing))
        }
    }

    val pressScale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) 0.86f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 480f),
        label = "fav_press"
    )

    val activeColor = if (useDark) palette.highlight else palette.deepAccent
    val bgColor = when {
        isFavorite && useDark -> palette.primary.copy(alpha = 0.34f)
        isFavorite -> palette.highlight.copy(alpha = 0.38f)
        darkCinema -> VideoGlassFill
        else -> palette.glassFillBottom
    }
    val borderColor = when {
        isFavorite -> palette.primary.copy(alpha = 0.78f)
        darkCinema -> VideoGlassBorder
        else -> palette.glassBorderMid
    }

    Box(modifier = modifier.size(48.dp), contentAlignment = Alignment.Center) {
        if (!reducedMotion && burstProgress.value in 0.01f..0.99f) {
            val bp = burstProgress.value
            Canvas(modifier = Modifier.size(92.dp)) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val r = size.minDimension * (0.24f + 0.24f * bp)
                drawCircle(
                    color = palette.primary.copy(alpha = (1f - bp) * 0.72f),
                    radius = r,
                    style = Stroke(width = (2.6.dp.toPx() * (1f - bp * 0.65f)).coerceAtLeast(0.8f))
                )
                // 8 radiating gold petal sparks
                for (i in 0 until 8) {
                    val angle = (i * 45.0) * PI / 180.0
                    val dist = size.minDimension * (0.22f + 0.28f * bp)
                    val px = cx + cos(angle).toFloat() * dist
                    val py = cy + sin(angle).toFloat() * dist
                    val dotRadius = (if (i % 2 == 0) 3.4.dp else 2.3.dp).toPx() * (1f - bp * 0.65f)
                    drawCircle(
                        color = (if (i % 2 == 0) palette.primary else palette.highlight)
                            .copy(alpha = (1f - bp) * 0.92f),
                        radius = dotRadius.coerceAtLeast(0.8f),
                        center = Offset(px, py)
                    )
                }
            }
        }
        Surface(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onToggle()
            },
            modifier = Modifier
                .size(48.dp)
                .graphicsLayer {
                    val s = pressScale * (1f + (popScale.value - 1f) * 0.35f)
                    scaleX = s
                    scaleY = s
                }
                .let { if (testTag != null) it.testTag(testTag) else it },
            shape = CircleShape,
            color = bgColor,
            border = BorderStroke(1.dp, borderColor),
            shadowElevation = if (useDark) 0.dp else 4.dp,
            interactionSource = interactionSource
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = "Favorite",
                    tint = if (isFavorite) activeColor else if (darkCinema) VideoIvoryText else palette.ink,
                    modifier = Modifier
                        .size(21.dp)
                        .graphicsLayer {
                            scaleX = popScale.value
                            scaleY = popScale.value
                            rotationZ = heartTilt.value
                        }
                )
            }
        }
    }
}

/**
 * Subtle staggered vertical rise & fade entrance for gallery cards and rows.
 */
@Composable
fun StaggeredEntrance(
    index: Int,
    animKey: Any = Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val reducedMotion = rememberReducedMotion()
    val progress = remember(animKey) { Animatable(if (reducedMotion) 1f else 0f) }

    LaunchedEffect(animKey) {
        if (!reducedMotion) {
            delay((index.coerceAtMost(9) * 34L))
            progress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.78f,
                    stiffness = 340f
                )
            )
        }
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                val p = progress.value.coerceIn(0f, 1.08f)
                alpha = p.coerceIn(0f, 1f)
                translationY = (1f - p) * 28.dp.toPx()
                val s = 0.94f + 0.06f * p
                scaleX = s
                scaleY = s
            }
    ) {
        content()
    }
}

/**
 * Synced lyric line featuring focus zoom, proximity fade, and a smooth
 * left-to-right karaoke gold/accent fill sweep across the active line.
 */
@Composable
fun KaraokeLyricLine(
    text: String,
    isActive: Boolean,
    distanceFromActive: Int,
    progress: Float,
    style: androidx.compose.ui.text.TextStyle,
    activeColor: Color,
    highlightColor: Color,
    inactiveColor: Color,
    textAlign: androidx.compose.ui.text.style.TextAlign = androidx.compose.ui.text.style.TextAlign.Center,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotion()
    val targetScale = when {
        reducedMotion -> 1f
        isActive -> 1.07f
        distanceFromActive == 1 -> 0.96f
        else -> 0.92f
    }
    val targetAlpha = when {
        isActive -> 1f
        distanceFromActive == 1 -> 0.72f
        distanceFromActive == 2 -> 0.50f
        else -> 0.34f
    }
    val animatedScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(dampingRatio = 0.66f, stiffness = 360f),
        label = "lyric_focus_scale"
    )
    val animatedAlpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = tween(durationMillis = 280),
        label = "lyric_focus_alpha"
    )
    val sweep by animateFloatAsState(
        targetValue = if (isActive) progress.coerceIn(0.02f, 1f) else 0f,
        animationSpec = tween(durationMillis = if (isActive) 180 else 120),
        label = "lyric_karaoke_sweep"
    )

    Box(
        modifier = modifier.graphicsLayer {
            scaleX = animatedScale
            scaleY = animatedScale
            alpha = animatedAlpha
        },
        contentAlignment = Alignment.Center
    ) {
        if (isActive && !reducedMotion && text.isNotBlank()) {
            androidx.compose.material3.Text(
                text = text,
                style = style.copy(
                    brush = Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0f to activeColor,
                            sweep.coerceIn(0.01f, 0.98f) to highlightColor,
                            (sweep + 0.08f).coerceIn(0.02f, 1f) to inactiveColor.copy(alpha = 0.52f),
                            1f to inactiveColor.copy(alpha = 0.42f)
                        )
                    )
                ),
                textAlign = textAlign
            )
        } else {
            androidx.compose.material3.Text(
                text = text,
                style = style,
                color = if (isActive) activeColor else inactiveColor,
                textAlign = textAlign
            )
        }
    }
}

/**
 * Compact 3-bar GPU-accelerated equalizer indicator shown on the currently active track.
 * Rests calmly when paused or when reduced motion is enabled.
 */
@Composable
fun NowPlayingBars(
    isPlaying: Boolean,
    color: Color,
    barWidth: Dp = 2.8.dp,
    maxBarHeight: Dp = 14.dp,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotion()
    val animate = isPlaying && !reducedMotion

    val infiniteTransition = if (animate) {
        androidx.compose.animation.core.rememberInfiniteTransition(label = "now_playing_bars")
    } else {
        null
    }

    val bar1 by if (infiniteTransition != null) {
        infiniteTransition.animateFloat(
            initialValue = 0.28f,
            targetValue = 0.95f,
            animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                animation = tween(durationMillis = 420, easing = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)),
                repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
            ),
            label = "bar1"
        )
    } else {
        remember(isPlaying) { mutableFloatStateOf(if (isPlaying) 0.55f else 0.30f) }
    }

    val bar2 by if (infiniteTransition != null) {
        infiniteTransition.animateFloat(
            initialValue = 0.92f,
            targetValue = 0.24f,
            animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                animation = tween(durationMillis = 560, easing = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)),
                repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
            ),
            label = "bar2"
        )
    } else {
        remember(isPlaying) { mutableFloatStateOf(if (isPlaying) 0.85f else 0.45f) }
    }

    val bar3 by if (infiniteTransition != null) {
        infiniteTransition.animateFloat(
            initialValue = 0.36f,
            targetValue = 0.84f,
            animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                animation = tween(durationMillis = 480, easing = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)),
                repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
            ),
            label = "bar3"
        )
    } else {
        remember(isPlaying) { mutableFloatStateOf(if (isPlaying) 0.65f else 0.28f) }
    }

    Row(
        modifier = modifier.height(maxBarHeight),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        listOf(bar1, bar2, bar3).forEach { fraction ->
            Box(
                modifier = Modifier
                    .width(barWidth)
                    .height(maxBarHeight)
                    .graphicsLayer {
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
                        scaleY = fraction.coerceIn(0.2f, 1f)
                    }
                    .clip(RoundedCornerShape(50))
                    .background(color)
            )
        }
    }
}
