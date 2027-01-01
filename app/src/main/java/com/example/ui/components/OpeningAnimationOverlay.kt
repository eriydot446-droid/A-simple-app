package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppIconStyle
import com.example.ui.theme.LocalHydrogenPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/**
 * Calm ~1.0s editorial logo & wordmark reveal.
 * Always honors the active theme & custom accent color (never overridden by icon style),
 * drawing the Hydrogen emblem mark, hairline acoustic wave, and a glint matched to the text width.
 */
@Composable
fun OpeningAnimationOverlay(
    onFinished: () -> Unit,
    iconStyle: AppIconStyle = AppIconStyle.OBSIDIAN_GOLD,
    modifier: Modifier = Modifier
) {
    val palette = LocalHydrogenPalette.current
    val reducedMotion = rememberReducedMotion()

    // Always mirror the user's active theme / custom picked color with safe light/dark contrast
    val accentPrimary = palette.primary
    val accentHighlight = palette.highlight
    val accentDeep = palette.deepAccent

    val logoScale = remember { Animatable(0.84f) }
    val waveReveal = remember { Animatable(0f) }
    val waveSettle = remember { Animatable(0f) }
    val wordmarkProgress = remember { Animatable(0f) }
    val glintProgress = remember { Animatable(-0.4f) }
    val overlayAlpha = remember { Animatable(1f) }
    val overlayScale = remember { Animatable(1f) }
    var wordmarkWidthPx by remember { mutableFloatStateOf(0f) }

    val wavePath = remember { Path() }
    val silkEasing = remember { CubicBezierEasing(0.22f, 1f, 0.36f, 1f) }

    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            logoScale.snapTo(1f)
            waveReveal.snapTo(1f)
            waveSettle.snapTo(1f)
            wordmarkProgress.snapTo(1f)
            delay(220)
            onFinished()
            return@LaunchedEffect
        }

        launch {
            logoScale.animateTo(1f, tween(durationMillis = 460, easing = silkEasing))
        }
        launch {
            waveReveal.animateTo(1f, tween(durationMillis = 420, easing = silkEasing))
        }
        launch {
            delay(180)
            waveSettle.animateTo(1f, tween(durationMillis = 460, easing = silkEasing))
        }
        launch {
            delay(110)
            wordmarkProgress.animateTo(1f, tween(durationMillis = 460, easing = silkEasing))
        }
        launch {
            delay(280)
            glintProgress.animateTo(1.4f, tween(durationMillis = 520, easing = FastOutSlowInEasing))
        }

        delay(760)
        launch {
            overlayScale.animateTo(1.025f, tween(durationMillis = 280, easing = FastOutSlowInEasing))
        }
        overlayAlpha.animateTo(0f, tween(durationMillis = 280, easing = FastOutSlowInEasing))
        onFinished()
    }

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = overlayAlpha.value
                scaleX = overlayScale.value
                scaleY = overlayScale.value
            }
            .background(palette.background)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onFinished
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .padding(horizontal = 36.dp)
                .semantics { contentDescription = "Hydrogen" },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            val wp = wordmarkProgress.value
            val wr = waveReveal.value

            // Live theme-matched Hydrogen emblem logo with orbital ring draw-in
            HydrogenEmblemMark(
                strokeColor = if (palette.isDark) accentPrimary else accentDeep,
                highlightColor = accentHighlight,
                ringProgress = wr,
                modifier = Modifier
                    .size(64.dp)
                    .graphicsLayer {
                        alpha = wr.coerceIn(0f, 1f)
                        scaleX = logoScale.value
                        scaleY = logoScale.value
                    }
            )

            Spacer(modifier = Modifier.height(16.dp))

            val trackingSp = (3.0f + 5.5f * wp).sp
            val glintPos = glintProgress.value
            val inkColor = palette.ink
            val sheenColor = if (palette.isDark) {
                accentHighlight.copy(alpha = 0.96f)
            } else {
                accentDeep.copy(alpha = 0.94f)
            }
            val effectiveGlintEnd = wordmarkWidthPx.coerceAtLeast(180f)
            val wordmarkBrush = if (glintPos in 0.0f..1.0f) {
                Brush.linearGradient(
                    colorStops = arrayOf(
                        0f to inkColor,
                        (glintPos - 0.18f).coerceIn(0f, 1f) to inkColor,
                        glintPos.coerceIn(0f, 1f) to sheenColor,
                        (glintPos + 0.18f).coerceIn(0f, 1f) to inkColor,
                        1f to inkColor
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(effectiveGlintEnd, 0f)
                )
            } else {
                null
            }

            Text(
                text = "HYDROGEN",
                style = if (wordmarkBrush != null) {
                    TextStyle(
                        brush = wordmarkBrush,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Light,
                        fontSize = 26.sp,
                        letterSpacing = trackingSp
                    )
                } else {
                    TextStyle(
                        color = inkColor,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Light,
                        fontSize = 26.sp,
                        letterSpacing = trackingSp
                    )
                },
                modifier = Modifier
                    .onSizeChanged { wordmarkWidthPx = it.width.toFloat() }
                    .graphicsLayer {
                        alpha = wp
                        translationY = (1f - wp) * 14.dp.toPx()
                    }
            )

            Spacer(modifier = Modifier.height(18.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
            ) {
                if (size.width <= 1f || size.height <= 1f) return@Canvas
                val w = size.width
                val cy = size.height / 2f
                val reveal = waveReveal.value
                val settle = waveSettle.value
                val halfSpan = (w * 0.44f) * reveal
                val startX = w / 2f - halfSpan
                val endX = w / 2f + halfSpan
                val amplitude = size.height * 0.36f * (1f - settle) * (0.3f + 0.7f * reveal)
                val segments = 48

                wavePath.reset()
                for (i in 0..segments) {
                    val t = i.toFloat() / segments.toFloat()
                    val x = startX + (endX - startX) * t
                    val envelope = sin(t * PI).toFloat()
                    val wave = sin(t * PI * 3.0 + settle * PI * 0.85).toFloat()
                    val y = cy + wave * amplitude * envelope * envelope
                    if (i == 0) {
                        wavePath.moveTo(x, y)
                    } else {
                        wavePath.lineTo(x, y)
                    }
                }

                val ruleBrush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        accentDeep.copy(alpha = 0.55f * reveal),
                        accentPrimary.copy(alpha = 0.88f * reveal),
                        accentDeep.copy(alpha = 0.55f * reveal),
                        Color.Transparent
                    ),
                    startX = startX,
                    endX = endX.coerceAtLeast(startX + 1f)
                )

                drawPath(
                    path = wavePath,
                    brush = ruleBrush,
                    style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
                )

                // Whisper-thin metallic glint sweeping cleanly along the resting divider rule
                val gp = glintProgress.value
                if (gp in 0.0f..1.0f) {
                    val glintCenterX = startX + (endX - startX) * gp
                    val glintHalf = (endX - startX) * 0.2f
                    val fadeEdge = sin(gp * PI).toFloat()
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                accentHighlight.copy(alpha = 0.92f * fadeEdge),
                                Color.Transparent
                            ),
                            startX = glintCenterX - glintHalf,
                            endX = glintCenterX + glintHalf
                        ),
                        start = Offset((glintCenterX - glintHalf).coerceAtLeast(startX), cy),
                        end = Offset((glintCenterX + glintHalf).coerceAtMost(endX), cy),
                        strokeWidth = 1.9.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}
