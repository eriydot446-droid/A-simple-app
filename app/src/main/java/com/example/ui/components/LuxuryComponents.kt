package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.AlabasterCard
import com.example.ui.theme.LocalHydrogenPalette
import com.example.ui.theme.VideoGlassBorder
import com.example.ui.theme.VideoGlassFill
import com.example.ui.theme.VideoIvoryText
import java.io.File

@Composable
fun IvoryAtmosphereBackground(
    modifier: Modifier = Modifier,
    ambientTint: Color = LocalHydrogenPalette.current.highlight.copy(alpha = 0.20f),
    secondaryTint: Color? = null,
    isPlaying: Boolean = false,
    bassEnergyFlow: kotlinx.coroutines.flow.StateFlow<Float>? = null
) {
    val palette = LocalHydrogenPalette.current
    val reducedMotion = rememberReducedMotion()
    val litePerf = com.example.ui.theme.LocalLitePerformance.current
    val animateAmbient = !reducedMotion && !litePerf && isPlaying
    val liveBassState = if (!litePerf) bassEnergyFlow?.collectAsStateWithLifecycle() else null
    val bass = if (isPlaying && !litePerf) (liveBassState?.value ?: 0f).coerceIn(0f, 1f) else 0f

    val driftTransition = if (animateAmbient) {
        androidx.compose.animation.core.rememberInfiniteTransition(label = "aurora_drift")
    } else {
        null
    }
    val driftPhase by if (driftTransition != null) {
        driftTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                animation = tween(durationMillis = 16_000, easing = androidx.compose.animation.core.LinearEasing),
                repeatMode = androidx.compose.animation.core.RepeatMode.Restart
            ),
            label = "aurora_phase"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    val grainPoints = remember {
        val rng = java.util.Random(42L)
        List(72) {
            Offset(rng.nextFloat(), rng.nextFloat()) to (0.018f + rng.nextFloat() * 0.022f)
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        palette.background,
                        palette.surface.copy(alpha = if (palette.isDark) 0.90f else 0.72f),
                        palette.background
                    )
                )
            )
    ) {
        if (size.width <= 1f || size.height <= 1f) return@Canvas
        val dx1 = if (reducedMotion) 0f else cos(driftPhase.toDouble()).toFloat() * 0.09f
        val dy1 = if (reducedMotion) 0f else sin((driftPhase * 0.7f).toDouble()).toFloat() * 0.06f
        val dx2 = if (reducedMotion) 0f else sin((driftPhase * 0.8f).toDouble()).toFloat() * 0.10f
        val dy2 = if (reducedMotion) 0f else cos((driftPhase * 0.6f).toDouble()).toFloat() * 0.07f

        val breathBoost = 1f + bass * 0.28f
        val primaryAlphaScale = 1f + bass * 0.65f
        val orb1Center = Offset(size.width * (0.82f + dx1), size.height * (0.16f + dy1))
        val primaryRadius = (size.width * 0.98f * breathBoost).coerceAtLeast(1f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    ambientTint.copy(alpha = (ambientTint.alpha * primaryAlphaScale).coerceAtMost(0.42f)),
                    Color.Transparent
                ),
                center = orb1Center,
                radius = primaryRadius
            ),
            radius = primaryRadius,
            center = orb1Center
        )

        val orb2Color = secondaryTint ?: palette.mist.copy(alpha = if (palette.isDark) 0.52f else 0.44f)
        val orb2Center = Offset(size.width * (0.16f + dx2), size.height * (0.80f + dy2))
        val secondaryRadius = (size.width * 0.90f * (1f + bass * 0.22f)).coerceAtLeast(1f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    orb2Color.copy(alpha = (orb2Color.alpha * (1f + bass * 0.45f)).coerceAtMost(0.40f)),
                    Color.Transparent
                ),
                center = orb2Center,
                radius = secondaryRadius
            ),
            radius = secondaryRadius,
            center = orb2Center
        )

        // Subtle drifting top metallic velvet sheen
        if (animateAmbient) {
            val sheenX = size.width * (0.5f + sin((driftPhase * 0.5f).toDouble()).toFloat() * 0.45f)
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        palette.highlight.copy(alpha = if (palette.isDark) 0.045f + bass * 0.03f else 0.075f + bass * 0.04f),
                        Color.Transparent
                    ),
                    start = Offset(sheenX - size.width * 0.45f, 0f),
                    end = Offset(sheenX + size.width * 0.25f, size.height * 0.55f)
                )
            )
        }

        // Tactile paper / velvet grain stipple (skipped in Lite Performance Mode to eliminate 72 draw calls/frame)
        if (!litePerf) {
            val grainColor = if (palette.isDark) Color.White else palette.ink
            grainPoints.forEach { (norm, alpha) ->
                drawCircle(
                    color = grainColor.copy(alpha = alpha),
                    radius = 1.15.dp.toPx(),
                    center = Offset(norm.x * size.width, norm.y * size.height)
                )
            }
        }
    }
}

@Composable
fun GlassCapsule(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    darkCinema: Boolean = false,
    elevation: Dp = 10.dp,
    fillBrush: Brush? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalHydrogenPalette.current
    val useDark = darkCinema || palette.isDark

    val backgroundBrush = fillBrush ?: remember(
        darkCinema,
        palette.glassFillTop,
        palette.glassFillBottom
    ) {
        if (darkCinema) {
            Brush.linearGradient(colors = listOf(VideoGlassFill, Color(0x8814120F)))
        } else {
            Brush.linearGradient(colors = listOf(palette.glassFillTop, palette.glassFillBottom))
        }
    }

    val borderBrush = remember(
        darkCinema,
        palette.glassBorderTop,
        palette.glassBorderMid,
        palette.glassBorderBottom
    ) {
        if (darkCinema) {
            Brush.linearGradient(
                colors = listOf(VideoGlassBorder, Color(0x1AF5EFE4), VideoGlassBorder.copy(alpha = 0.25f))
            )
        } else {
            Brush.linearGradient(
                colors = listOf(palette.glassBorderTop, palette.glassBorderMid, palette.glassBorderBottom)
            )
        }
    }

    Box(
        modifier = modifier
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = if (useDark) Color.Black.copy(alpha = 0.42f) else palette.shadow,
                spotColor = if (useDark) Color.Black.copy(alpha = 0.42f) else palette.shadow
            )
            .clip(shape)
            .background(backgroundBrush)
            .drawWithContent {
                drawContent()
                // Subtle optical top-rim specular sheen
                if (size.width > 2f && size.height > 2f) {
                    val sheenHeight = (size.height * 0.42f).coerceAtMost(48.dp.toPx())
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (useDark) 0.10f else 0.30f),
                                Color.Transparent
                            ),
                            startY = 0f,
                            endY = sheenHeight
                        )
                    )
                }
            }
            .border(width = 0.9.dp, brush = borderBrush, shape = shape),
        content = content
    )
}

@Composable
fun GlassCapsuleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null,
    isPrimary: Boolean = false,
    darkCinema: Boolean = false,
    shape: Shape = RoundedCornerShape(50),
    content: @Composable RowScope.() -> Unit
) {
    val palette = LocalHydrogenPalette.current
    val reducedMotion = rememberReducedMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    var sheenTrigger by remember { mutableIntStateOf(0) }
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) 0.95f else 1f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 500f),
        label = "capsule_press"
    )

    val fillBrush = remember(
        isPrimary,
        darkCinema,
        palette.highlight,
        palette.primary,
        palette.deepAccent,
        palette.glassFillTop,
        palette.glassFillBottom
    ) {
        when {
            isPrimary -> Brush.linearGradient(
                colors = listOf(palette.highlight, palette.primary, palette.deepAccent)
            )
            darkCinema -> Brush.linearGradient(colors = listOf(VideoGlassFill, Color(0x8814120F)))
            else -> Brush.linearGradient(colors = listOf(palette.glassFillTop, palette.glassFillBottom))
        }
    }

    val borderColor = when {
        isPrimary -> Color.White.copy(alpha = 0.45f)
        darkCinema -> VideoGlassBorder
        else -> palette.glassBorderMid
    }

    val finalMod = modifier
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .let { if (testTag != null) it.testTag(testTag) else it }

    Box(
        modifier = finalMod
            .shadow(
                elevation = if (isPrimary) 12.dp else 6.dp,
                shape = shape,
                ambientColor = if (isPrimary) palette.primary.copy(alpha = 0.35f) else palette.shadow,
                spotColor = if (isPrimary) palette.primary.copy(alpha = 0.35f) else palette.shadow
            )
            .clip(shape)
            .background(fillBrush)
            .goldSheenSweep(
                trigger = sheenTrigger,
                enabled = isPrimary
            )
            .border(BorderStroke(1.dp, borderColor), shape)
            .heightIn(min = 48.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = if (isPrimary) Color.White else palette.primary),
                role = Role.Button,
                onClick = {
                    if (isPrimary) sheenTrigger++
                    onClick()
                }
            )
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            content = content
        )
    }
}

@Composable
fun GlassIconCapsule(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null,
    active: Boolean = false,
    darkCinema: Boolean = false,
    iconSize: Dp = 20.dp,
    nudgeDirectionX: Float = 0f,
    motionStyle: IconMotionStyle = IconMotionStyle.NONE
) {
    val palette = LocalHydrogenPalette.current
    val reducedMotion = rememberReducedMotion()
    val scope = rememberCoroutineScope()
    val useDark = darkCinema || palette.isDark
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val effectiveMotion = when {
        motionStyle != IconMotionStyle.NONE -> motionStyle
        nudgeDirectionX < 0f -> IconMotionStyle.CONVEYOR_LEFT
        nudgeDirectionX > 0f -> IconMotionStyle.CONVEYOR_RIGHT
        else -> IconMotionStyle.NONE
    }

    val capsuleNudgeX = remember { Animatable(0f) }
    val iconTranslateX = remember { Animatable(0f) }
    val iconTranslateY = remember { Animatable(0f) }
    val iconRotationZ = remember { Animatable(0f) }
    val iconScaleX = remember { Animatable(1f) }
    val iconScaleY = remember { Animatable(1f) }
    val burstProgress = remember { Animatable(1f) }
    var sheenTrigger by remember { mutableIntStateOf(0) }

    val pressScale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) 0.86f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 480f),
        label = "icon_capsule_press"
    )

    val bgColor by animateColorAsState(
        targetValue = when {
            active && useDark -> palette.primary.copy(alpha = 0.34f)
            active -> palette.highlight.copy(alpha = 0.38f)
            darkCinema -> VideoGlassFill
            else -> palette.glassFillBottom
        },
        animationSpec = tween(180),
        label = "icon_capsule_bg"
    )

    val tint by animateColorAsState(
        targetValue = when {
            active && useDark -> palette.highlight
            active -> palette.deepAccent
            darkCinema -> VideoIvoryText
            else -> palette.ink
        },
        animationSpec = tween(180),
        label = "icon_capsule_tint"
    )

    val borderColor = when {
        active -> palette.primary.copy(alpha = 0.72f)
        darkCinema -> VideoGlassBorder
        else -> palette.glassBorderMid
    }

    fun triggerIconMotion() {
        if (reducedMotion) return
        when (effectiveMotion) {
            IconMotionStyle.CONVEYOR_LEFT, IconMotionStyle.CONVEYOR_RIGHT -> {
                val dir = if (effectiveMotion == IconMotionStyle.CONVEYOR_RIGHT) 1f else -1f
                scope.launch {
                    capsuleNudgeX.snapTo(dir * 7f)
                    capsuleNudgeX.animateTo(0f, spring(dampingRatio = 0.48f, stiffness = 380f))
                }
                scope.launch {
                    iconTranslateX.animateTo(dir * 22f, tween(durationMillis = 120, easing = FastOutSlowInEasing))
                    iconTranslateX.snapTo(-dir * 22f)
                    iconTranslateX.animateTo(0f, spring(dampingRatio = 0.56f, stiffness = 420f))
                }
            }
            IconMotionStyle.SPARKLE_FLARE -> {
                sheenTrigger++
                scope.launch {
                    burstProgress.snapTo(0f)
                    burstProgress.animateTo(1f, tween(durationMillis = 520, easing = FastOutSlowInEasing))
                }
                scope.launch {
                    iconScaleX.snapTo(1.42f)
                    iconScaleY.snapTo(1.42f)
                    iconScaleX.animateTo(1f, spring(dampingRatio = 0.46f, stiffness = 360f))
                    iconScaleY.animateTo(1f, spring(dampingRatio = 0.46f, stiffness = 360f))
                }
                scope.launch {
                    iconRotationZ.snapTo(0f)
                    iconRotationZ.animateTo(180f, spring(dampingRatio = 0.52f, stiffness = 320f))
                    iconRotationZ.snapTo(0f)
                }
            }
            IconMotionStyle.STAMP_DROP -> {
                scope.launch {
                    burstProgress.snapTo(0f)
                    burstProgress.animateTo(1f, tween(durationMillis = 420, easing = FastOutSlowInEasing))
                }
                scope.launch {
                    iconTranslateY.snapTo(-6f)
                    iconTranslateY.animateTo(7f, tween(durationMillis = 110, easing = FastOutSlowInEasing))
                    iconTranslateY.animateTo(0f, spring(dampingRatio = 0.42f, stiffness = 420f))
                }
                scope.launch {
                    iconScaleY.snapTo(1.22f)
                    iconScaleY.animateTo(0.86f, tween(durationMillis = 100))
                    iconScaleY.animateTo(1f, spring(dampingRatio = 0.48f, stiffness = 380f))
                }
            }
            IconMotionStyle.FAN_LIFT -> {
                scope.launch {
                    burstProgress.snapTo(0f)
                    burstProgress.animateTo(1f, tween(durationMillis = 420, easing = FastOutSlowInEasing))
                }
                scope.launch {
                    iconRotationZ.snapTo(-14f)
                    iconRotationZ.animateTo(10f, tween(durationMillis = 110))
                    iconRotationZ.animateTo(0f, spring(dampingRatio = 0.46f, stiffness = 380f))
                }
                scope.launch {
                    iconTranslateY.snapTo(-5f)
                    iconTranslateY.animateTo(0f, spring(dampingRatio = 0.5f, stiffness = 400f))
                }
            }
            IconMotionStyle.RADAR_SWEEP -> {
                scope.launch {
                    burstProgress.snapTo(0f)
                    burstProgress.animateTo(1f, tween(durationMillis = 620, easing = FastOutSlowInEasing))
                }
                scope.launch {
                    val start = iconRotationZ.value
                    iconRotationZ.animateTo(start + 360f, spring(dampingRatio = 0.62f, stiffness = 240f))
                }
            }
            IconMotionStyle.GEAR_RATCHET -> {
                sheenTrigger++
                scope.launch {
                    val start = iconRotationZ.value
                    iconRotationZ.animateTo(start + 120f, spring(dampingRatio = 0.50f, stiffness = 340f))
                }
            }
            IconMotionStyle.BAR_WAVE -> {
                scope.launch {
                    iconScaleY.snapTo(0.45f)
                    iconScaleY.animateTo(1.28f, tween(durationMillis = 130, easing = FastOutSlowInEasing))
                    iconScaleY.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 380f))
                }
                scope.launch {
                    iconTranslateY.snapTo(-3f)
                    iconTranslateY.animateTo(0f, spring(dampingRatio = 0.52f, stiffness = 400f))
                }
            }
            IconMotionStyle.NONE -> Unit
        }
    }

    Box(modifier = modifier.size(48.dp), contentAlignment = Alignment.Center) {
        val bp = burstProgress.value
        if (!reducedMotion && bp in 0.001f..0.999f) {
            Canvas(modifier = Modifier.size(72.dp)) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                when (effectiveMotion) {
                    IconMotionStyle.SPARKLE_FLARE -> {
                        val inner = size.minDimension * (0.28f + 0.14f * bp)
                        val outer = size.minDimension * (0.34f + 0.18f * bp)
                        for (i in 0 until 6) {
                            val angle = (i * 60.0 + 15.0) * PI / 180.0
                            drawLine(
                                color = palette.highlight.copy(alpha = (1f - bp) * 0.92f),
                                start = Offset(cx + cos(angle).toFloat() * inner, cy + sin(angle).toFloat() * inner),
                                end = Offset(cx + cos(angle).toFloat() * outer, cy + sin(angle).toFloat() * outer),
                                strokeWidth = 2.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                    }
                    IconMotionStyle.RADAR_SWEEP,
                    IconMotionStyle.STAMP_DROP,
                    IconMotionStyle.FAN_LIFT -> {
                        val r = size.minDimension * (0.30f + 0.22f * bp)
                        drawCircle(
                            color = palette.primary.copy(alpha = (1f - bp) * 0.65f),
                            radius = r,
                            style = Stroke(width = (2.2.dp.toPx() * (1f - bp * 0.65f)).coerceAtLeast(0.8f))
                        )
                    }
                    else -> Unit
                }
            }
        }

        Surface(
            onClick = {
                triggerIconMotion()
                onClick()
            },
            modifier = Modifier
                .size(48.dp)
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                    translationX = capsuleNudgeX.value.dp.toPx()
                }
                .let { if (testTag != null) it.testTag(testTag) else it },
            shape = CircleShape,
            color = bgColor,
            border = BorderStroke(1.dp, borderColor),
            shadowElevation = if (useDark) 0.dp else 4.dp,
            interactionSource = interactionSource
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .goldSheenSweep(
                        trigger = sheenTrigger,
                        enabled = effectiveMotion == IconMotionStyle.GEAR_RATCHET || effectiveMotion == IconMotionStyle.SPARKLE_FLARE
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = tint,
                    modifier = Modifier
                        .size(iconSize)
                        .graphicsLayer {
                            translationX = iconTranslateX.value.dp.toPx()
                            translationY = iconTranslateY.value.dp.toPx()
                            rotationZ = iconRotationZ.value
                            scaleX = iconScaleX.value
                            scaleY = iconScaleY.value
                            if (effectiveMotion == IconMotionStyle.BAR_WAVE) {
                                transformOrigin = TransformOrigin(0.5f, 1f)
                            }
                        }
                )
            }
        }
    }
}

@Composable
fun MediaArtwork(
    artworkPath: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp)
) {
    val palette = LocalHydrogenPalette.current
    val model: Any? = remember(artworkPath) {
        when {
            artworkPath.isNullOrBlank() -> null
            artworkPath.startsWith("content://") || artworkPath.startsWith("file://") ->
                android.net.Uri.parse(artworkPath)
            else -> File(artworkPath)
        }
    }
    Box(
        modifier = modifier
            .clip(shape)
            .background(palette.surface)
    ) {
        if (model != null) {
            AsyncImage(
                model = model,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                error = painterResource(R.drawable.img_default_album),
                placeholder = painterResource(R.drawable.img_default_album)
            )
        } else {
            Image(
                painter = painterResource(R.drawable.img_default_album),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun SubtleTagChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    val palette = LocalHydrogenPalette.current
    val shape = RoundedCornerShape(50)
    val interactionSource = remember { MutableInteractionSource() }
    val bgColor by animateColorAsState(
        targetValue = if (selected) palette.primary else palette.glassFillBottom,
        animationSpec = tween(160),
        label = "chip_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) palette.primary else palette.glassBorderMid,
        animationSpec = tween(160),
        label = "chip_border"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) {
            if (palette.isDark) palette.background else AlabasterCard
        } else {
            palette.ink
        },
        animationSpec = tween(160),
        label = "chip_text"
    )
    Box(
        modifier = modifier
            .let { if (testTag != null) it.testTag(testTag) else it }
            .heightIn(min = 48.dp)
            .pressSpring(interactionSource, pressedScale = 0.93f)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = if (selected) Color.White else palette.primary),
                role = Role.Tab,
                onClick = onClick
            )
            .padding(vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = shape,
            color = bgColor,
            border = BorderStroke(width = 1.dp, color = borderColor)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = textColor,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                maxLines = 1
            )
        }
    }
}

/**
 * Unified Hydrogen emblem mark matching the user's slanted H + center play triangle + orbital ribbon logo.
 */
@Composable
fun HydrogenEmblemMark(
    modifier: Modifier = Modifier,
    strokeColor: Color = LocalHydrogenPalette.current.deepAccent,
    highlightColor: Color = LocalHydrogenPalette.current.highlight,
    ringProgress: Float = 1f
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = (w * 0.055f).coerceAtLeast(1.1f)

        // Symmetrically centered bars around x = 0.50
        val leftBar = Path().apply {
            moveTo(w * 0.26f, h * 0.26f)
            lineTo(w * 0.37f, h * 0.20f)
            lineTo(w * 0.37f, h * 0.74f)
            lineTo(w * 0.26f, h * 0.80f)
            close()
        }
        val rightBar = Path().apply {
            moveTo(w * 0.63f, h * 0.26f)
            lineTo(w * 0.74f, h * 0.20f)
            lineTo(w * 0.74f, h * 0.74f)
            lineTo(w * 0.63f, h * 0.80f)
            close()
        }
        val fillBrush = Brush.verticalGradient(listOf(highlightColor, strokeColor))
        drawPath(leftBar, brush = fillBrush)
        drawPath(rightBar, brush = fillBrush)

        // Centered play triangle balanced inside the gap (0.37..0.63)
        val playTri = Path().apply {
            moveTo(w * 0.43f, h * 0.40f)
            lineTo(w * 0.58f, h * 0.50f)
            lineTo(w * 0.43f, h * 0.60f)
            close()
        }
        drawPath(playTri, color = highlightColor)

        rotate(degrees = -26f, pivot = Offset(w * 0.5f, h * 0.5f)) {
            drawArc(
                color = strokeColor.copy(alpha = 0.85f),
                startAngle = -140f,
                sweepAngle = 360f * ringProgress.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = Offset(w * 0.06f, h * 0.32f),
                size = Size(w * 0.88f, h * 0.36f),
                style = Stroke(width = stroke * 0.65f, cap = StrokeCap.Round)
            )
        }
    }
}

/**
 * Vertical frosted glass capsule hosting 3 small animated Hydrogen emblem logos stacked vertically.
 * Replaces the standard settings gear with a signature animated three-dot brand control.
 */
@Composable
fun HydrogenTripleSettingsCapsule(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String = "Settings",
    testTag: String = "home_settings_button"
) {
    val palette = LocalHydrogenPalette.current
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val reducedMotion = rememberReducedMotion()
    val litePerf = com.example.ui.theme.LocalLitePerformance.current
    val staticMode = reducedMotion || litePerf
    val interaction = remember { MutableInteractionSource() }
    val scope = rememberCoroutineScope()

    val infinite = if (!staticMode) {
        androidx.compose.animation.core.rememberInfiniteTransition(label = "triple_logo_wave")
    } else {
        null
    }
    val wavePhase = infinite?.animateFloat(
        initialValue = 0f,
        targetValue = (2f * Math.PI).toFloat(),
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(durationMillis = 2800, easing = androidx.compose.animation.core.LinearEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Restart
        ),
        label = "triple_logo_phase"
    )
    val tapPulse = remember {
        listOf(
            androidx.compose.animation.core.Animatable(1f),
            androidx.compose.animation.core.Animatable(1f),
            androidx.compose.animation.core.Animatable(1f)
        )
    }

    Box(
        modifier = modifier
            .size(width = 48.dp, height = 56.dp)
            .pressSpring(interaction, pressedScale = 0.90f)
            .testTag(testTag)
            .semantics {
                this.contentDescription = contentDescription
                this.role = androidx.compose.ui.semantics.Role.Button
            }
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = {
                    haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                    if (!reducedMotion) {
                        tapPulse.forEachIndexed { idx, anim ->
                            scope.launch {
                                kotlinx.coroutines.delay(idx * 55L)
                                anim.snapTo(1.38f)
                                anim.animateTo(
                                    targetValue = 1f,
                                    animationSpec = androidx.compose.animation.core.spring(
                                        dampingRatio = 0.44f,
                                        stiffness = 380f
                                    )
                                )
                            }
                        }
                    }
                    onClick()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        GlassCapsule(
            modifier = Modifier.size(width = 30.dp, height = 50.dp),
            shape = RoundedCornerShape(50),
            elevation = if (litePerf) 2.dp else 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 5.dp),
                verticalArrangement = Arrangement.SpaceEvenly,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                for (i in 0 until 3) {
                    HydrogenEmblemMark(
                        strokeColor = if (palette.isDark) palette.primary else palette.deepAccent,
                        highlightColor = palette.highlight,
                        ringProgress = 1f,
                        modifier = Modifier
                            .size(13.dp)
                            .graphicsLayer {
                                // Read animated wave phase strictly in draw/layer phase -> zero per-frame recomposition
                                val phase = (wavePhase?.value ?: 0f) - i * 0.9f
                                val w = 0.5f + 0.5f * kotlin.math.sin(phase.toDouble()).toFloat()
                                val breath = if (staticMode) 1f else 0.88f + 0.14f * w
                                val s = breath * tapPulse[i].value
                                scaleX = s
                                scaleY = s
                                alpha = if (staticMode) 0.94f else 0.64f + 0.34f * w
                            }
                    )
                }
            }
        }
    }
}
