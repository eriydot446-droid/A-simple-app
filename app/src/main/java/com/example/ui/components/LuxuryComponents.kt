package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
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
    ambientTint: Color = LocalHydrogenPalette.current.highlight.copy(alpha = 0.20f)
) {
    val palette = LocalHydrogenPalette.current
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
        val primaryRadius = (size.width * 0.95f).coerceAtLeast(1f)
        val secondaryRadius = (size.width * 0.85f).coerceAtLeast(1f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(ambientTint, Color.Transparent),
                center = Offset(size.width * 0.85f, size.height * 0.14f),
                radius = primaryRadius
            ),
            radius = primaryRadius,
            center = Offset(size.width * 0.85f, size.height * 0.14f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    palette.mist.copy(alpha = if (palette.isDark) 0.55f else 0.45f),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.12f, size.height * 0.82f),
                radius = secondaryRadius
            ),
            radius = secondaryRadius,
            center = Offset(size.width * 0.12f, size.height * 0.82f)
        )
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
    nudgeDirectionX: Float = 0f
) {
    val palette = LocalHydrogenPalette.current
    val reducedMotion = rememberReducedMotion()
    val scope = rememberCoroutineScope()
    val useDark = darkCinema || palette.isDark
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val nudgeX = remember { Animatable(0f) }
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.66f, stiffness = 520f),
        label = "icon_capsule_press"
    )

    val bgColor by animateColorAsState(
        targetValue = when {
            active && useDark -> palette.primary.copy(alpha = 0.30f)
            active -> palette.highlight.copy(alpha = 0.34f)
            darkCinema -> VideoGlassFill
            else -> palette.glassFillBottom
        },
        animationSpec = tween(160),
        label = "icon_capsule_bg"
    )

    val tint by animateColorAsState(
        targetValue = when {
            active && useDark -> palette.highlight
            active -> palette.deepAccent
            darkCinema -> VideoIvoryText
            else -> palette.ink
        },
        animationSpec = tween(160),
        label = "icon_capsule_tint"
    )

    val borderColor = when {
        active -> palette.primary.copy(alpha = 0.65f)
        darkCinema -> VideoGlassBorder
        else -> palette.glassBorderMid
    }

    Surface(
        onClick = {
            if (!reducedMotion && nudgeDirectionX != 0f) {
                scope.launch {
                    nudgeX.snapTo(nudgeDirectionX * 6f)
                    nudgeX.animateTo(0f, spring(dampingRatio = 0.52f, stiffness = 460f))
                }
            }
            onClick()
        },
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .size(48.dp)
            .let { if (testTag != null) it.testTag(testTag) else it },
        shape = CircleShape,
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = if (useDark) 0.dp else 4.dp,
        interactionSource = interactionSource
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier
                    .size(iconSize)
                    .graphicsLayer {
                        translationX = nudgeX.value.dp.toPx()
                    }
            )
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
        val stroke = (w * 0.055f).coerceAtLeast(2f)

        val leftBar = Path().apply {
            moveTo(w * 0.28f, h * 0.26f)
            lineTo(w * 0.39f, h * 0.20f)
            lineTo(w * 0.39f, h * 0.74f)
            lineTo(w * 0.28f, h * 0.80f)
            close()
        }
        val rightBar = Path().apply {
            moveTo(w * 0.61f, h * 0.26f)
            lineTo(w * 0.72f, h * 0.20f)
            lineTo(w * 0.72f, h * 0.74f)
            lineTo(w * 0.61f, h * 0.80f)
            close()
        }
        val fillBrush = Brush.verticalGradient(listOf(highlightColor, strokeColor))
        drawPath(leftBar, brush = fillBrush)
        drawPath(rightBar, brush = fillBrush)

        val playTri = Path().apply {
            moveTo(w * 0.44f, h * 0.40f)
            lineTo(w * 0.60f, h * 0.50f)
            lineTo(w * 0.44f, h * 0.60f)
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
                style = Stroke(width = stroke * 0.6f, cap = StrokeCap.Round)
            )
        }
    }
}
