package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.EqBandInfo
import com.example.ui.theme.AlabasterCard
import com.example.ui.theme.LocalHydrogenPalette
import com.example.ui.theme.TabularTimestampStyle
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Interactive glowing cubic-Bezier equalizer graph.
 * Drag any node up/down, sweep across bands to sculpt a curve in one motion,
 * and double-tap a node or tap a band label to snap back to 0 dB.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun InteractiveEqCurve(
    bands: List<EqBandInfo>,
    onSetBandLevel: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (bands.isEmpty()) return

    val palette = LocalHydrogenPalette.current
    val haptic = LocalHapticFeedback.current
    var activeBandIndex by remember { mutableIntStateOf(-1) }
    val lastSignMap = remember { mutableStateMapOf<Int, Int>() }

    // Smooth visual levels so preset switches glide gracefully
    val animatedFractions = bands.map { band ->
        val range = (band.maxMb - band.minMb).coerceAtLeast(1).toFloat()
        val target = ((band.levelMb - band.minMb).toFloat() / range).coerceIn(0f, 1f)
        val isDragging = activeBandIndex == band.index
        animateFloatAsState(
            targetValue = target,
            animationSpec = if (isDragging) spring(stiffness = 1400f) else spring(dampingRatio = 0.76f, stiffness = 300f),
            label = "eq_band_frac_${band.index}"
        ).value
    }

    val curvePath = remember { Path() }
    val fillPath = remember { Path() }
    val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f) }

    val glassShape = RoundedCornerShape(24.dp)
    val maxDbLabel = "+${bands.maxOf { it.maxMb } / 100} dB"
    val minDbLabel = "${bands.minOf { it.minMb } / 100} dB"

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(glassShape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        palette.glassFillTop.copy(alpha = if (palette.isDark) 0.72f else 0.78f),
                        palette.glassFillBottom.copy(alpha = if (palette.isDark) 0.62f else 0.68f)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        palette.glassBorderTop.copy(alpha = 0.7f),
                        palette.glassBorderBottom.copy(alpha = 0.3f)
                    )
                ),
                shape = glassShape
            )
            .padding(horizontal = 14.dp, vertical = 14.dp)
            .testTag("interactive_eq_curve")
    ) {
        // Subtle header hint + active floating readout
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Drag curve · double-tap to zero",
                style = MaterialTheme.typography.labelSmall,
                color = palette.inkMuted
            )
            val activeBand = bands.firstOrNull { it.index == activeBandIndex }
            if (activeBand != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(palette.primary)
                        .padding(horizontal = 9.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "${activeBand.label}  %+.1f dB".format(activeBand.levelMb / 100f),
                        style = TabularTimestampStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                        color = AlabasterCard
                    )
                }
            } else {
                Text(
                    text = "$maxDbLabel / $minDbLabel",
                    style = TabularTimestampStyle.copy(fontSize = 10.sp),
                    color = palette.inkMuted.copy(alpha = 0.75f)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Interactive Canvas Curve
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(186.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(bands) {
                        fun updateAt(pos: Offset) {
                            val padX = 24.dp.toPx()
                            val padY = 18.dp.toPx()
                            val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                            val usableH = (size.height - padY * 2f).coerceAtLeast(1f)
                            val count = bands.size
                            val nearestIdx = if (count <= 1) {
                                0
                            } else {
                                (((pos.x - padX) / usableW) * (count - 1))
                                    .roundToInt()
                                    .coerceIn(0, count - 1)
                            }
                            val band = bands[nearestIdx]
                            val frac = (1f - (pos.y - padY) / usableH).coerceIn(0f, 1f)
                            var level = (band.minMb + frac * (band.maxMb - band.minMb)).roundToInt()
                            // Gentle magnetic detent around 0 dB
                            if (abs(level) <= 45) {
                                level = 0
                            } else {
                                // Crisp 0.5 dB stepping (50 mB)
                                level = ((level / 50f).roundToInt() * 50).coerceIn(band.minMb, band.maxMb)
                            }
                            val prevSign = lastSignMap[band.index]
                            val newSign = when {
                                level == 0 -> 0
                                level > 0 -> 1
                                else -> -1
                            }
                            if (prevSign != null && prevSign != newSign && newSign == 0) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            lastSignMap[band.index] = newSign
                            activeBandIndex = band.index
                            onSetBandLevel(band.index, level)
                        }

                        detectDragGestures(
                            onDragStart = { startOffset ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                updateAt(startOffset)
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                updateAt(change.position)
                            },
                            onDragEnd = { activeBandIndex = -1 },
                            onDragCancel = { activeBandIndex = -1 }
                        )
                    }
                    .pointerInput(bands) {
                        detectTapGestures(
                            onDoubleTap = { tapOffset ->
                                val padX = 24.dp.toPx()
                                val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                                val nearestIdx = if (bands.size <= 1) 0 else {
                                    (((tapOffset.x - padX) / usableW) * (bands.size - 1))
                                        .roundToInt()
                                        .coerceIn(0, bands.size - 1)
                                }
                                val band = bands[nearestIdx]
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSetBandLevel(band.index, 0)
                            },
                            onTap = { tapOffset ->
                                val padX = 24.dp.toPx()
                                val padY = 18.dp.toPx()
                                val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                                val usableH = (size.height - padY * 2f).coerceAtLeast(1f)
                                val nearestIdx = if (bands.size <= 1) 0 else {
                                    (((tapOffset.x - padX) / usableW) * (bands.size - 1))
                                        .roundToInt()
                                        .coerceIn(0, bands.size - 1)
                                }
                                val band = bands[nearestIdx]
                                val frac = (1f - (tapOffset.y - padY) / usableH).coerceIn(0f, 1f)
                                var level = (band.minMb + frac * (band.maxMb - band.minMb)).roundToInt()
                                level = if (abs(level) <= 45) 0 else ((level / 50f).roundToInt() * 50).coerceIn(band.minMb, band.maxMb)
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSetBandLevel(band.index, level)
                            }
                        )
                    }
            ) {
                val w = size.width
                val h = size.height
                val padX = 24.dp.toPx()
                val padY = 18.dp.toPx()
                val usableW = (w - padX * 2f).coerceAtLeast(1f)
                val usableH = (h - padY * 2f).coerceAtLeast(1f)
                val zeroY = padY + usableH * 0.5f

                // Reference horizontal gridlines (+max, +half, 0 dB, -half, -max)
                listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { f ->
                    val y = padY + usableH * f
                    val isZero = f == 0.5f
                    drawLine(
                        color = if (isZero) palette.deepAccent.copy(alpha = 0.42f) else palette.divider.copy(alpha = 0.35f),
                        start = Offset(padX * 0.4f, y),
                        end = Offset(w - padX * 0.4f, y),
                        strokeWidth = if (isZero) 1.3.dp.toPx() else 0.8.dp.toPx(),
                        pathEffect = if (isZero) dashEffect else null
                    )
                }

                // Band node coordinates
                val count = bands.size
                val points = List(count) { idx ->
                    val x = if (count <= 1) w * 0.5f else padX + usableW * (idx.toFloat() / (count - 1))
                    val y = padY + usableH * (1f - animatedFractions[idx])
                    Offset(x, y)
                }

                // Faint vertical guide stems anchored to 0 dB
                points.forEachIndexed { idx, pt ->
                    val isFocused = bands[idx].index == activeBandIndex
                    drawLine(
                        color = if (isFocused) palette.primary.copy(alpha = 0.48f) else palette.divider.copy(alpha = 0.28f),
                        start = Offset(pt.x, padY),
                        end = Offset(pt.x, h - padY),
                        strokeWidth = if (isFocused) 1.6.dp.toPx() else 0.9.dp.toPx()
                    )
                    // Active stem energy segment from 0 dB to node
                    drawLine(
                        color = palette.primary.copy(alpha = if (isFocused) 0.72f else 0.34f),
                        start = Offset(pt.x, zeroY),
                        end = pt,
                        strokeWidth = if (isFocused) 3.dp.toPx() else 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Smooth Catmull-Rom -> cubic Bezier curve passing through every band node
                curvePath.reset()
                if (points.isNotEmpty()) {
                    curvePath.moveTo(0f, points.first().y)
                    curvePath.lineTo(points.first().x, points.first().y)
                    for (i in 0 until points.lastIndex) {
                        val p0 = points[(i - 1).coerceAtLeast(0)]
                        val p1 = points[i]
                        val p2 = points[i + 1]
                        val p3 = points[(i + 2).coerceAtMost(points.lastIndex)]
                        val cp1 = Offset(
                            p1.x + (p2.x - p0.x) / 6f,
                            (p1.y + (p2.y - p0.y) / 6f).coerceIn(padY * 0.5f, h - padY * 0.5f)
                        )
                        val cp2 = Offset(
                            p2.x - (p3.x - p1.x) / 6f,
                            (p2.y - (p3.y - p1.y) / 6f).coerceIn(padY * 0.5f, h - padY * 0.5f)
                        )
                        curvePath.cubicTo(cp1.x, cp1.y, cp2.x, cp2.y, p2.x, p2.y)
                    }
                    curvePath.lineTo(w, points.last().y)
                }

                // Translucent gradient fill anchored to the 0 dB baseline
                fillPath.reset()
                fillPath.addPath(curvePath)
                fillPath.lineTo(w, zeroY)
                fillPath.lineTo(0f, zeroY)
                fillPath.close()

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            palette.highlight.copy(alpha = if (palette.isDark) 0.34f else 0.32f),
                            palette.primary.copy(alpha = 0.16f),
                            palette.deepAccent.copy(alpha = if (palette.isDark) 0.24f else 0.18f)
                        ),
                        startY = padY,
                        endY = h - padY
                    )
                )

                // Soft wide outer glow under curve
                drawPath(
                    path = curvePath,
                    color = palette.primary.copy(alpha = if (palette.isDark) 0.34f else 0.24f),
                    style = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                // Luminous core curve line
                drawPath(
                    path = curvePath,
                    brush = Brush.horizontalGradient(
                        listOf(palette.deepAccent, palette.primary, palette.highlight, palette.primary)
                    ),
                    style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // Glowing draggable band nodes
                points.forEachIndexed { idx, pt ->
                    val band = bands[idx]
                    val isFocused = band.index == activeBandIndex
                    val haloRadius = if (isFocused) 18.dp.toPx() else 12.dp.toPx()
                    val outerRadius = if (isFocused) 9.5.dp.toPx() else 7.dp.toPx()
                    val innerRadius = if (isFocused) 4.dp.toPx() else 3.dp.toPx()

                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                palette.highlight.copy(alpha = if (isFocused) 0.62f else 0.32f),
                                Color.Transparent
                            ),
                            center = pt,
                            radius = haloRadius
                        ),
                        radius = haloRadius,
                        center = pt
                    )
                    drawCircle(
                        color = palette.primary,
                        radius = outerRadius,
                        center = pt
                    )
                    drawCircle(
                        color = AlabasterCard,
                        radius = innerRadius,
                        center = pt
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Frequency labels & live dB readouts (tap/double-tap a column to snap that band to 0 dB)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            bands.forEach { band ->
                val isFocused = band.index == activeBandIndex
                val db = band.levelMb / 100f
                val dbText = if (abs(db) < 0.05f) "0" else "%+.1f".format(db).removeSuffix(".0")
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .combinedClickable(
                            onClick = {},
                            onDoubleClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSetBandLevel(band.index, 0)
                            }
                        )
                        .padding(vertical = 4.dp)
                        .testTag("eq_curve_band_${band.index}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = dbText,
                        style = TabularTimestampStyle.copy(
                            fontSize = 11.sp,
                            fontWeight = if (isFocused || band.levelMb != 0) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        color = if (isFocused || band.levelMb != 0) palette.deepAccent else palette.inkMuted,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = band.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = if (isFocused) palette.ink else palette.inkSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
