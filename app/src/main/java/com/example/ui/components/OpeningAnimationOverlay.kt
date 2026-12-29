package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppIconStyle
import com.example.ui.theme.AntiqueBronze
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.LocalHydrogenPalette
import com.example.ui.theme.LuminousChampagne
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PaleChampagne
import com.example.ui.theme.VioletDeep
import com.example.ui.theme.VioletHighlight
import com.example.ui.theme.VioletPrimary
import com.example.ui.theme.WarmIvory
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class StarParticle(
    val xFrac: Float,
    val yFrac: Float,
    val radiusDp: Float,
    val phaseOffset: Float,
    val driftDp: Float
)

private val StarParticles = listOf(
    StarParticle(0.18f, 0.28f, 1.8f, 0.0f, 16f),
    StarParticle(0.82f, 0.26f, 2.2f, 1.1f, 20f),
    StarParticle(0.12f, 0.52f, 1.4f, 2.4f, 12f),
    StarParticle(0.88f, 0.58f, 1.6f, 0.7f, 18f),
    StarParticle(0.24f, 0.74f, 2.0f, 3.0f, 14f),
    StarParticle(0.76f, 0.72f, 1.5f, 1.9f, 22f),
    StarParticle(0.36f, 0.20f, 1.3f, 2.2f, 10f),
    StarParticle(0.64f, 0.18f, 1.7f, 0.4f, 15f),
    StarParticle(0.42f, 0.80f, 1.5f, 1.5f, 14f),
    StarParticle(0.58f, 0.78f, 1.9f, 2.8f, 17f),
    StarParticle(0.28f, 0.40f, 1.2f, 0.9f, 12f),
    StarParticle(0.72f, 0.42f, 1.3f, 2.6f, 11f)
)

/**
 * Choreographed Hydrogen opening animation that automatically adapts its icon artwork,
 * seamless backdrop, soundwave bars, orbital spark, sheen, and four-point sparkle to
 * the user's selected AppIconStyle and ThemeAccent.
 */
@Composable
fun OpeningAnimationOverlay(
    onFinished: () -> Unit,
    iconStyle: AppIconStyle = AppIconStyle.OBSIDIAN_GOLD,
    modifier: Modifier = Modifier
) {
    val palette = LocalHydrogenPalette.current
    val reducedMotion = rememberReducedMotion()

    val iconRes = when (iconStyle) {
        AppIconStyle.OBSIDIAN_GOLD -> R.drawable.hydrogen_icon_emblem
        AppIconStyle.IVORY_GOLD -> R.drawable.hydrogen_icon_ivory
        AppIconStyle.ELECTRIC_VIOLET -> R.drawable.hydrogen_icon_violet
    }
    val backdropColor = when (iconStyle) {
        AppIconStyle.OBSIDIAN_GOLD -> ObsidianBg
        AppIconStyle.IVORY_GOLD -> WarmIvory
        AppIconStyle.ELECTRIC_VIOLET -> Color(0xFF020008)
    }
    val isLightBackdrop = iconStyle == AppIconStyle.IVORY_GOLD
    val accentPrimary = when (iconStyle) {
        AppIconStyle.ELECTRIC_VIOLET -> VioletPrimary
        AppIconStyle.IVORY_GOLD -> if (palette.accent == com.example.data.ThemeAccent.CHAMPAGNE) ChampagneGold else palette.primary
        AppIconStyle.OBSIDIAN_GOLD -> if (palette.accent == com.example.data.ThemeAccent.CHAMPAGNE) ChampagneGold else palette.deepAccent
    }
    val accentGlow = when (iconStyle) {
        AppIconStyle.ELECTRIC_VIOLET -> VioletHighlight
        else -> if (palette.accent == com.example.data.ThemeAccent.CHAMPAGNE) LuminousChampagne else palette.highlight
    }
    val accentHighlight = when (iconStyle) {
        AppIconStyle.ELECTRIC_VIOLET -> Color(0xFFEBD6FF)
        AppIconStyle.IVORY_GOLD -> AntiqueBronze
        AppIconStyle.OBSIDIAN_GOLD -> if (palette.accent == com.example.data.ThemeAccent.CHAMPAGNE) PaleChampagne else palette.highlight
    }
    val accentDeep = when (iconStyle) {
        AppIconStyle.ELECTRIC_VIOLET -> VioletDeep
        else -> AntiqueBronze
    }

    val auraAlpha = remember { Animatable(0f) }
    val waveProgress = remember { Animatable(0f) }
    val orbitProgress = remember { Animatable(0f) }
    val emblemScale = remember { Animatable(0.72f) }
    val emblemAlpha = remember { Animatable(0f) }
    val sheenProgress = remember { Animatable(-0.5f) }
    val sparkleProgress = remember { Animatable(0f) }
    val particleDrift = remember { Animatable(0f) }
    val overlayAlpha = remember { Animatable(1f) }
    val overlayScale = remember { Animatable(1f) }

    val silkEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

    LaunchedEffect(iconStyle, reducedMotion) {
        if (reducedMotion) {
            emblemAlpha.snapTo(1f)
            emblemScale.snapTo(1f)
            sparkleProgress.snapTo(1f)
            delay(280)
            onFinished()
            return@LaunchedEffect
        }
        launch {
            particleDrift.animateTo(1f, tween(durationMillis = 1900, easing = LinearEasing))
        }
        launch {
            auraAlpha.animateTo(1f, tween(durationMillis = 520, easing = FastOutSlowInEasing))
        }
        launch {
            waveProgress.animateTo(1f, tween(durationMillis = 680, easing = silkEasing))
        }
        launch {
            delay(80)
            emblemAlpha.animateTo(1f, tween(durationMillis = 480, easing = FastOutSlowInEasing))
        }
        launch {
            delay(80)
            emblemScale.animateTo(1.0f, tween(durationMillis = 760, easing = silkEasing))
        }
        launch {
            delay(180)
            orbitProgress.animateTo(1f, tween(durationMillis = 820, easing = silkEasing))
        }
        launch {
            delay(520)
            sheenProgress.animateTo(1.6f, tween(durationMillis = 620, easing = FastOutSlowInEasing))
        }
        launch {
            delay(620)
            sparkleProgress.animateTo(1f, tween(durationMillis = 480, easing = silkEasing))
        }

        delay(1480)
        launch {
            overlayScale.animateTo(1.08f, tween(durationMillis = 400, easing = FastOutSlowInEasing))
        }
        overlayAlpha.animateTo(0f, tween(durationMillis = 380, easing = FastOutSlowInEasing))
        onFinished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .alpha(overlayAlpha.value)
            .scale(overlayScale.value)
            .background(backdropColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinished
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (size.minDimension <= 1f) return@Canvas
            val cx = size.width / 2f
            val cy = size.height / 2f
            val maxGlow = (size.minDimension * 0.72f).coerceAtLeast(1f)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentPrimary.copy(alpha = (if (isLightBackdrop) 0.16f else 0.24f) * auraAlpha.value),
                        accentDeep.copy(alpha = (if (isLightBackdrop) 0.08f else 0.12f) * auraAlpha.value),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = maxGlow
                ),
                radius = maxGlow,
                center = Offset(cx, cy)
            )

            val innerGlow = (size.minDimension * 0.36f).coerceAtLeast(1f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentGlow.copy(alpha = 0.18f * auraAlpha.value * (0.7f + 0.3f * sin(particleDrift.value * PI).toFloat())),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = innerGlow
                ),
                radius = innerGlow,
                center = Offset(cx, cy)
            )

            StarParticles.forEach { p ->
                val driftY = -p.driftDp.dp.toPx() * particleDrift.value
                val twinkle = 0.35f + 0.65f * ((sin(particleDrift.value * PI * 2.0 + p.phaseOffset) + 1.0) / 2.0).toFloat()
                drawCircle(
                    color = accentHighlight.copy(alpha = twinkle * auraAlpha.value * (if (isLightBackdrop) 0.45f else 0.72f)),
                    radius = p.radiusDp.dp.toPx(),
                    center = Offset(size.width * p.xFrac, size.height * p.yFrac + driftY)
                )
            }
        }

        Canvas(modifier = Modifier.size(340.dp)) {
            if (size.minDimension <= 1f) return@Canvas
            val cx = size.width / 2f
            val cy = size.height / 2f

            val heights = listOf(0.22f, 0.42f, 0.68f, 0.48f, 0.85f, 0.56f, 0.30f)
            val barWidth = 3.2.dp.toPx()
            val spacing = 7.dp.toPx()
            val startOffsetFromEdge = 104.dp.toPx()
            val maxBarH = 54.dp.toPx()
            val fadeOut = (1f - (waveProgress.value - 0.82f).coerceAtLeast(0f) / 0.18f * 0.45f).coerceIn(0f, 1f)

            heights.forEachIndexed { idx, frac ->
                val waveGate = (waveProgress.value * 1.35f - idx * 0.08f).coerceIn(0f, 1f)
                val pulse = 0.86f + 0.14f * sin(particleDrift.value * PI * 3.0 + idx * 0.8).toFloat()
                val h = (maxBarH * frac * waveGate * pulse).coerceAtLeast(barWidth)
                val xDist = startOffsetFromEdge + idx * spacing
                val alpha = (0.35f + 0.55f * frac) * waveGate * fadeOut
                val brush = Brush.verticalGradient(
                    colors = listOf(
                        accentHighlight.copy(alpha = alpha),
                        accentPrimary.copy(alpha = alpha),
                        accentDeep.copy(alpha = alpha * 0.65f)
                    ),
                    startY = cy - h / 2f,
                    endY = cy + h / 2f
                )

                drawRoundRect(
                    brush = brush,
                    topLeft = Offset(cx - xDist - barWidth / 2f, cy - h / 2f),
                    size = Size(barWidth, h),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                )
                drawRoundRect(
                    brush = brush,
                    topLeft = Offset(cx + xDist - barWidth / 2f, cy - h / 2f),
                    size = Size(barWidth, h),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                )
            }

            val orbitFade = (1f - (orbitProgress.value - 0.72f).coerceAtLeast(0f) / 0.28f * 0.55f).coerceIn(0f, 1f)
            val ovalW = size.width * 0.86f
            val ovalH = size.height * 0.34f
            val topLeft = Offset((size.width - ovalW) / 2f, (size.height - ovalH) / 2f)
            val sweep = 360f * orbitProgress.value

            rotate(degrees = -26f, pivot = Offset(cx, cy)) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color.Transparent,
                            accentDeep.copy(alpha = 0.55f * orbitFade),
                            accentPrimary.copy(alpha = 0.85f * orbitFade),
                            accentHighlight.copy(alpha = 0.95f * orbitFade)
                        ),
                        center = Offset(cx, cy)
                    ),
                    startAngle = -140f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = Size(ovalW, ovalH),
                    style = Stroke(width = 2.0.dp.toPx(), cap = StrokeCap.Round)
                )

                if (orbitProgress.value in 0.02f..0.98f) {
                    val angleRad = ((-140f + sweep) * PI / 180.0)
                    val sx = cx + (ovalW / 2f) * cos(angleRad).toFloat()
                    val sy = cy + (ovalH / 2f) * sin(angleRad).toFloat()
                    val sparkGlow = 14.dp.toPx().coerceAtLeast(1f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFFFF8EA), accentGlow.copy(alpha = 0.78f), Color.Transparent),
                            center = Offset(sx, sy),
                            radius = sparkGlow
                        ),
                        radius = sparkGlow,
                        center = Offset(sx, sy)
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .size(216.dp)
                .scale(emblemScale.value)
                .alpha(emblemAlpha.value),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = iconRes),
                contentDescription = "Hydrogen",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(46.dp))
            )

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(46.dp))
            ) {
                if (size.minDimension <= 1f) return@Canvas
                val sheenX = size.width * sheenProgress.value
                val band = size.width * 0.38f
                if (sheenProgress.value in -0.35f..1.45f) {
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                accentHighlight.copy(alpha = 0.24f),
                                Color(0xFFFFF8EA).copy(alpha = if (isLightBackdrop) 0.55f else 0.36f),
                                accentPrimary.copy(alpha = 0.16f),
                                Color.Transparent
                            ),
                            start = Offset(sheenX - band, 0f),
                            end = Offset(sheenX + band, size.height)
                        )
                    )
                }
            }
        }

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .size(width = 180.dp, height = 280.dp)
                    .alpha(sparkleProgress.value)
            ) {
                if (size.minDimension <= 1f) return@Canvas
                val cx = size.width / 2f
                val lineY = size.height / 2f + 128.dp.toPx()
                val halfLen = (size.width * 0.36f) * sparkleProgress.value

                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, accentPrimary, accentHighlight),
                        startX = cx - halfLen - 14.dp.toPx(),
                        endX = cx - 10.dp.toPx()
                    ),
                    start = Offset(cx - halfLen - 10.dp.toPx(), lineY),
                    end = Offset(cx - 10.dp.toPx(), lineY),
                    strokeWidth = 1.4.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(accentHighlight, accentPrimary, Color.Transparent),
                        startX = cx + 10.dp.toPx(),
                        endX = cx + halfLen + 10.dp.toPx()
                    ),
                    start = Offset(cx + 10.dp.toPx(), lineY),
                    end = Offset(cx + halfLen + 10.dp.toPx(), lineY),
                    strokeWidth = 1.4.dp.toPx(),
                    cap = StrokeCap.Round
                )

                val r = 6.5.dp.toPx() * (0.4f + 0.6f * sparkleProgress.value)
                val inner = r * 0.24f
                val star = Path().apply {
                    moveTo(cx, lineY - r)
                    lineTo(cx + inner, lineY - inner)
                    lineTo(cx + r, lineY)
                    lineTo(cx + inner, lineY + inner)
                    lineTo(cx, lineY + r)
                    lineTo(cx - inner, lineY + inner)
                    lineTo(cx - r, lineY)
                    lineTo(cx - inner, lineY - inner)
                    close()
                }
                drawPath(path = star, color = accentHighlight)
            }
        }
    }
}
