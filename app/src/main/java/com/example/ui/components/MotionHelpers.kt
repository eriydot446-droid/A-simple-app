package com.example.ui.components

import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalHydrogenPalette
import com.example.ui.theme.VideoGlassBorder
import com.example.ui.theme.VideoGlassFill
import com.example.ui.theme.VideoIvoryText
import kotlinx.coroutines.delay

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
 * Smooth scale + fade morph between Play and Pause glyphs.
 */
@Composable
fun PlayPauseMorphIcon(
    isPlaying: Boolean,
    tint: Color,
    size: Dp = 24.dp,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotion()
    AnimatedContent(
        targetState = isPlaying,
        transitionSpec = {
            if (reducedMotion) {
                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
            } else {
                (fadeIn(tween(150)) + scaleIn(initialScale = 0.72f, animationSpec = tween(180))) togetherWith
                    (fadeOut(tween(120)) + scaleOut(targetScale = 0.72f, animationSpec = tween(140)))
            }
        },
        label = "play_pause_morph",
        modifier = modifier
    ) { playing ->
        Icon(
            imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = if (playing) "Pause" else "Play",
            tint = tint,
            modifier = Modifier.size(size)
        )
    }
}

/**
 * Glass capsule favorite button with spring bounce and subtle expanding accent burst ring.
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

    LaunchedEffect(isFavorite) {
        if (isFavorite && !reducedMotion) {
            burstProgress.snapTo(0f)
            popScale.snapTo(1.28f)
            popScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 420f))
            burstProgress.animateTo(1f, tween(durationMillis = 480, easing = FastOutSlowInEasing))
        }
    }

    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 500f),
        label = "fav_press"
    )

    val activeColor = if (useDark) palette.highlight else palette.deepAccent
    val bgColor = when {
        isFavorite && useDark -> palette.primary.copy(alpha = 0.30f)
        isFavorite -> palette.highlight.copy(alpha = 0.32f)
        darkCinema -> VideoGlassFill
        else -> palette.glassFillBottom
    }
    val borderColor = when {
        isFavorite -> palette.primary.copy(alpha = 0.65f)
        darkCinema -> VideoGlassBorder
        else -> palette.glassBorderMid
    }

    Box(modifier = modifier.size(48.dp), contentAlignment = Alignment.Center) {
        if (!reducedMotion && burstProgress.value in 0.01f..0.99f) {
            Canvas(modifier = Modifier.size(64.dp)) {
                val r = size.minDimension * (0.28f + 0.24f * burstProgress.value)
                drawCircle(
                    color = palette.primary.copy(alpha = (1f - burstProgress.value) * 0.65f),
                    radius = r,
                    style = Stroke(width = 2.dp.toPx() * (1f - burstProgress.value * 0.6f))
                )
            }
        }
        Surface(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onToggle()
            },
            modifier = Modifier
                .size(48.dp)
                .scale(pressScale * popScale.value)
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
                    modifier = Modifier.size(20.dp)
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
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val reducedMotion = rememberReducedMotion()
    val progress = remember { Animatable(if (reducedMotion) 1f else 0f) }

    LaunchedEffect(Unit) {
        if (!reducedMotion) {
            delay((index.coerceAtMost(7) * 42L))
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 360,
                    easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
                )
            )
        }
    }

    Box(
        modifier = modifier
            .alpha(progress.value)
            .graphicsLayer {
                translationY = (1f - progress.value) * 20.dp.toPx()
            }
    ) {
        content()
    }
}
