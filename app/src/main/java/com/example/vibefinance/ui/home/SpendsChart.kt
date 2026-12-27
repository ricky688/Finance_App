package com.example.vibefinance.ui.home

import com.example.vibefinance.ui.common.EntranceEffect

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.vibefinance.data.entity.TransactionEntity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

private val RideDecelerateEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

/** Evaluates y on a horizontal-tangent cubic Bezier segment matching SpendsChart's ridge path. */
private fun evalRidgeY(points: List<Offset>, x: Float): Float {
    if (points.isEmpty()) return 0f
    if (x <= points.first().x) return points.first().y
    if (x >= points.last().x) return points.last().y
    for (i in 1 until points.size) {
        val p0 = points[i - 1]
        val p3 = points[i]
        if (x <= p3.x) {
            val midX = (p0.x + p3.x) * 0.5f
            var lo = 0f
            var hi = 1f
            var t = 0.5f
            repeat(12) {
                t = (lo + hi) * 0.5f
                val u = 1f - t
                val bx = u * u * u * p0.x + 3f * u * u * t * midX + 3f * u * t * t * midX + t * t * t * p3.x
                if (bx < x) lo = t else hi = t
            }
            val u = 1f - t
            return u * u * u * p0.y + 3f * u * u * t * p0.y + 3f * u * t * t * p3.y + t * t * t * p3.y
        }
    }
    return points.last().y
}

@Composable
fun SpendsChart(
    modifier: Modifier = Modifier,
    spends: List<TransactionEntity>,
    markedTransaction: TransactionEntity? = null,
    showBeforeMarked: Int = spends.size,
    showAfterMarked: Int = spends.size,
    chartPadding: PaddingValues = PaddingValues(0.dp),
    colorMin: Color = Color(0xFF185ED6),
    colorMax: Color = Color(0xFFDD1414),
    entranceDelayMs: Long = 0L,
) {
    if (spends.isEmpty()) return

    val colors = listOf(colorMax, colorMin)
    val sortedSpends = remember(spends) { spends.sortedBy { it.timestamp } }

    val minSpentValue = remember(sortedSpends) { sortedSpends.minOfOrNull { it.amount } ?: 0.0 }
    val maxSpentValue = remember(sortedSpends) { sortedSpends.maxOfOrNull { it.amount } ?: 0.0 }
    val range = maxSpentValue - minSpentValue
    val localDensity = LocalDensity.current

    val layoutDirection = LayoutDirection.Ltr
    val topOffset = with(localDensity) { chartPadding.calculateTopPadding().toPx() }
    val bottomOffset = with(localDensity) { chartPadding.calculateBottomPadding().toPx() }
    val startOffset = with(localDensity) { chartPadding.calculateStartPadding(layoutDirection).toPx() }
    val endOffset = with(localDensity) { chartPadding.calculateEndPadding(layoutDirection).toPx() }

    val (indexMarked, firstShowIndex, lastShowIndex) = if (markedTransaction != null) {
        val index = sortedSpends.indexOfFirst { it.id == markedTransaction.id || (it.timestamp == markedTransaction.timestamp && it.amount == markedTransaction.amount) }
        Triple(
            index,
            (index - showBeforeMarked).coerceAtLeast(0),
            (index + showAfterMarked + 1).coerceAtMost(sortedSpends.size),
        )
    } else {
        Triple(null, 0, sortedSpends.size)
    }

    val displaySpends = remember(sortedSpends, firstShowIndex, lastShowIndex) {
        sortedSpends.subList(firstShowIndex, lastShowIndex)
    }

    val motion = com.example.vibefinance.ui.preferences.LocalExperience.current.motion
    val seen = com.example.vibefinance.ui.common.LocalTabContentEntranceState.current
    val revealKey = "daily-spends-chart-$entranceDelayMs"
    val alreadyEntered = seen?.revealed?.get(revealKey) == true
    val hillProgress = remember(seen, revealKey) {
        Animatable(if (motion == com.example.vibefinance.ui.preferences.MotionLevel.MINIMAL || alreadyEntered) 1f else 0f)
    }
    val rideProgress = remember(seen, revealKey) {
        Animatable(if (motion != com.example.vibefinance.ui.preferences.MotionLevel.FULL || alreadyEntered) 1f else 0f)
    }
    val haloPop = remember {
        Animatable(1f)
    }
    EntranceEffect(motion, entranceDelayMs, seen) {
        when (motion) {
            com.example.vibefinance.ui.preferences.MotionLevel.MINIMAL -> {
                hillProgress.snapTo(1f)
                rideProgress.snapTo(1f)
                haloPop.snapTo(1f)
                seen?.revealed?.set(revealKey, true)
            }
            com.example.vibefinance.ui.preferences.MotionLevel.REDUCED -> {
                rideProgress.snapTo(1f)
                haloPop.snapTo(1f)
                if (hillProgress.value < 1f) {
                    hillProgress.animateTo(1f, tween(durationMillis = 460, easing = FastOutSlowInEasing))
                }
                seen?.revealed?.set(revealKey, true)
            }
            com.example.vibefinance.ui.preferences.MotionLevel.FULL -> {
                if (hillProgress.value >= 1f && rideProgress.value >= 1f) return@EntranceEffect
                delay(90L + entranceDelayMs)
                launch {
                    hillProgress.animateTo(1f, com.example.vibefinance.theme.VibeMotion.slowSpatial())
                }
                delay(260L)
                rideProgress.animateTo(1f, tween(durationMillis = 760, easing = RideDecelerateEasing))
                haloPop.animateTo(1.42f, com.example.vibefinance.theme.VibeMotion.defaultSpatial())
                haloPop.animateTo(1f, com.example.vibefinance.theme.VibeMotion.defaultSpatial())
                seen?.revealed?.set(revealKey, true)
            }
        }
    }

    Canvas(modifier = modifier) {
        if (displaySpends.isEmpty()) return@Canvas

        val width = this.size.width
        val height = this.size.height
        val heightWithPaddings = height - topOffset - bottomOffset
        val widthWithPaddings = width - startOffset - endOffset
        val size = (displaySpends.size - 1).toFloat().coerceAtLeast(1f)
        val hillP = hillProgress.value
        val ridgePoints = ArrayList<Offset>(displaySpends.size)

        val trianglePath = Path().apply {
            var lastY = 0f

            displaySpends.forEachIndexed { index, spent ->
                val scale = if (range <= 0.0) {
                    0.5f
                } else {
                    ((spent.amount - minSpentValue) / range).toFloat()
                }
                val px = startOffset + widthWithPaddings * (index / size)
                val py = topOffset + heightWithPaddings * (1f - scale)
                ridgePoints.add(Offset(px, py))

                if (index == 0) {
                    lastY = py
                    moveTo(0f, lastY)
                }

                cubicTo(
                    startOffset + widthWithPaddings * ((index - 0.5f).coerceAtLeast(0f) / size),
                    lastY,
                    startOffset + widthWithPaddings * ((index - 0.5f).coerceAtLeast(0f) / size),
                    py,
                    px,
                    py,
                )

                lastY = py
            }

            lineTo(width, lastY)
            lineTo(width, height)
            lineTo(0f, height)
        }

        val chartColors = if (markedTransaction != null) {
            val scale = if (range <= 0.0) {
                0.5f
            } else {
                1f - ((markedTransaction.amount - minSpentValue) / range).toFloat()
            }

            colors.mapIndexed { index, color ->
                color.copy(alpha = (0.25f - abs(scale - (index.toFloat() / (colors.size - 1))) * 0.15f) * hillP.coerceIn(0f, 1f))
            }
        } else {
            colors.mapIndexed { index, color ->
                color.copy(alpha = (0.25f - (index.toFloat() / (colors.size - 1)) * 0.15f) * hillP.coerceIn(0f, 1f))
            }
        }

        val hillScaleY = if (motion == com.example.vibefinance.ui.preferences.MotionLevel.FULL) {
            hillP.coerceAtLeast(0.001f)
        } else {
            1f
        }
        // Phase 1: Pop the hill upward from the bottom edge without distorting the circular marker.
        withTransform({
            scale(scaleX = 1f, scaleY = hillScaleY, pivot = Offset(width * 0.5f, height))
        }) {
            drawPath(
                path = trianglePath,
                Brush.verticalGradient(colors = chartColors),
                style = Fill
            )
        }

        // Phase 2: Ride the marker point smoothly along the Bezier ridge from the left edge to target.
        if (markedTransaction != null && indexMarked != null && indexMarked >= firstShowIndex && indexMarked < lastShowIndex) {
            val color = if (markedTransaction.id == sortedSpends.maxByOrNull { it.amount }?.id) colorMax else colorMin
            val rideP = rideProgress.value
            val targetX = startOffset + widthWithPaddings * ((indexMarked - firstShowIndex) / size)
            val currentX = targetX * rideP
            val ridgeY = evalRidgeY(ridgePoints, currentX)
            val currentY = height - (height - ridgeY) * hillScaleY
            val dotAlpha = if (motion == com.example.vibefinance.ui.preferences.MotionLevel.FULL) {
                (rideP / 0.12f).coerceIn(0f, 1f)
            } else {
                hillP.coerceIn(0f, 1f)
            }
            val haloScale = haloPop.value

            drawCircle(
                color = color.copy(0.16f * dotAlpha),
                radius = with(localDensity) { 8.dp.toPx() } * haloScale,
                center = Offset(currentX, currentY)
            )

            drawCircle(
                color = color.copy(alpha = dotAlpha),
                radius = with(localDensity) { 3.dp.toPx() } * (0.9f + 0.1f * dotAlpha),
                center = Offset(currentX, currentY)
            )
        }
    }
}
