package com.example.vibefinance.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.vibefinance.theme.MotionTokens
import com.example.vibefinance.theme.VibeMotion
import com.example.vibefinance.ui.common.EntranceEffect
import com.example.vibefinance.ui.common.LocalTabContentEntranceState
import com.example.vibefinance.ui.preferences.LocalExperience
import com.example.vibefinance.ui.preferences.MotionLevel
import kotlin.math.atan2
import kotlin.math.hypot

internal sealed interface DonutTapResult {
    data class Category(val key: String) : DonutTapResult
    data object Center : DonutTapResult
    data object Outside : DonutTapResult
}

internal data class DonutArcSpec(
    val key: String,
    val startAngle: Float,
    val sweepAngle: Float,
)

/**
 * Scales the donut chart cleanly from compact phones up to tablets/foldables
 * so wider analytics cards never leave an undersized ring.
 */
internal fun computeAdaptiveDonutSize(
    maxWidth: Dp,
    stackLegendItems: Boolean,
): Dp = when {
    maxWidth < 300.dp -> 112.dp
    stackLegendItems -> 118.dp
    maxWidth >= 460.dp -> 156.dp
    maxWidth >= 380.dp -> 140.dp
    else -> 128.dp
}

/**
 * Keeps center monetary values on a single crisp line inside the donut inner hole without
 * colliding with the ring or truncating with ellipses.
 */
internal fun computeDonutCenterAmountFontSize(
    amountText: String,
    donutSize: Dp,
): TextUnit {
    val baseSp = when {
        donutSize >= 152.dp -> 18f
        donutSize >= 136.dp -> 16f
        donutSize >= 124.dp -> 15f
        else -> 13.5f
    }
    val length = amountText.length
    val scaled = when {
        length <= 5 -> baseSp
        length <= 7 -> baseSp * 0.88f
        length <= 9 -> baseSp * 0.76f
        length <= 11 -> baseSp * 0.67f
        else -> baseSp * 0.58f
    }
    return scaled.coerceIn(10f, 18f).sp
}

/**
 * Pure geometry helper computing non-overlapping arc segments with clean inter-slice gaps
 * and optional progressive reveal sweep (0f..1f).
 */
internal fun computeDonutArcSpecs(
    segments: List<Pair<String, Double>>,
    total: Double,
    sweepProgress: Float = 1f,
    minimumSweep: Float = 1.2f,
    maxGapDegrees: Float = 360f,
): List<DonutArcSpec> {
    if (segments.isEmpty() || total <= 0.0) return emptyList()
    val progress = sweepProgress.coerceIn(0f, 1f)
    if (progress <= 0f) return emptyList()
    val gapAngle = when {
        segments.size <= 1 -> 0f
        segments.size <= 4 -> 5.5f
        segments.size <= 8 -> 3.8f
        else -> 2.5f
    }
    val totalSweepBudget = 360f * progress
    var cursor = 0f
    return buildList(segments.size) {
        for ((key, amount) in segments) {
            if (amount <= 0.0) continue
            val rawSweep = ((amount / total) * 360.0).toFloat()
            val remainingBudget = (totalSweepBudget - cursor).coerceAtLeast(0f)
            if (remainingBudget <= 0f) break
            val visibleRaw = rawSweep.coerceAtMost(remainingBudget)
            val effectiveGap = if (segments.size > 1) minOf(gapAngle, maxGapDegrees, rawSweep * 0.45f) else 0f
            val drawnSweep = (visibleRaw - effectiveGap).coerceAtLeast(if (visibleRaw > 0.5f) minimumSweep else 0f)
            if (drawnSweep > 0f) {
                add(
                    DonutArcSpec(
                        key = key,
                        startAngle = -90f + cursor + (effectiveGap / 2f),
                        sweepAngle = drawnSweep,
                    )
                )
            }
            cursor += rawSweep
        }
    }
}

/**
 * Radial + angular hit testing for donut segments.
 * Taps inside the center hole return [DonutTapResult.Center] (allowing quick reset),
 * taps on the ring return the matching [DonutTapResult.Category], and taps outside return [DonutTapResult.Outside].
 */
internal fun hitTestDonutCategory(
    tapOffset: Offset,
    canvasSize: IntSize,
    segments: List<Pair<String, Double>>,
    total: Double,
    innerHoleFraction: Float = 0.42f,
): DonutTapResult {
    if (canvasSize.width <= 0 || canvasSize.height <= 0) return DonutTapResult.Outside
    val cx = canvasSize.width / 2f
    val cy = canvasSize.height / 2f
    val dx = tapOffset.x - cx
    val dy = tapOffset.y - cy
    val radius = minOf(cx, cy)
    val distance = hypot(dx.toDouble(), dy.toDouble()).toFloat()
    if (distance > radius * 1.06f) return DonutTapResult.Outside
    if (distance < radius * innerHoleFraction) return DonutTapResult.Center
    if (segments.isEmpty() || total <= 0.0) return DonutTapResult.Center

    val angleDeg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
    var relAngle = (angleDeg + 90f) % 360f
    if (relAngle < 0f) relAngle += 360f

    var currentAngle = 0f
    for ((key, amount) in segments) {
        if (amount <= 0.0) continue
        val sweep = ((amount / total) * 360.0).toFloat()
        if (relAngle >= currentAngle && relAngle < currentAngle + sweep) {
            return DonutTapResult.Category(key)
        }
        currentAngle += sweep
    }
    return DonutTapResult.Category(segments.last().first)
}

/**
 * Shared Material 3 Expressive Donut Chart Ring used on Daily and Recurring analytics cards:
 * - Insets arcs by half the maximum focused stroke so thick focused rings never clip at edges.
 * - Draws a subtle background ring track and elevates the focused segment above neighbors.
 * - Plays a smooth clockwise reveal sweep once on mount (disabled in [MotionLevel.MINIMAL]).
 * - Supports slice tap & center tap-to-reset gestures.
 */
@Composable
internal fun ExpressiveDonutRing(
    segments: List<Pair<String, Double>>,
    total: Double,
    categoryColors: Map<String, Color>,
    selectedCategory: String?,
    donutSize: Dp,
    accessibilityDescription: String,
    onCategoryTap: (String) -> Unit,
    onCenterTap: () -> Unit,
    modifier: Modifier = Modifier,
    centerContent: @Composable BoxScope.(innerHoleWidth: Dp) -> Unit,
) {
    val motion = LocalExperience.current.motion
    val minimalMotion = motion == MotionLevel.MINIMAL
    val tabEntrance = LocalTabContentEntranceState.current
    val revealKey = "expressive-donut-ring:$accessibilityDescription"
    val alreadyRevealed = tabEntrance?.revealed?.get(revealKey) == true
    val isAnyFocused = selectedCategory != null
    val defaultColor = MaterialTheme.colorScheme.outlineVariant
    val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f)

    val baseStrokeDp = if (donutSize >= 140.dp) 18.dp else 15.dp
    val focusedStrokeDp = if (donutSize >= 140.dp) 24.dp else 21.dp
    val dimmedStrokeDp = if (donutSize >= 140.dp) 13.dp else 11.dp

    // One-shot clockwise reveal animation gated by LocalEntranceGate (3/4 visibility);
    // settled immediately in MINIMAL motion or after already playing during this tab visit.
    val revealProgress = remember { Animatable(if (minimalMotion || alreadyRevealed) 1f else 0f) }
    EntranceEffect(total > 0.0, motion) {
        if (minimalMotion || tabEntrance?.revealed?.get(revealKey) == true) {
            revealProgress.snapTo(1f)
            tabEntrance?.revealed?.set(revealKey, true)
        } else if (total > 0.0 && revealProgress.value < 1f) {
            if (motion == MotionLevel.REDUCED) {
                revealProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
                )
            } else {
                kotlinx.coroutines.delay(90L)
                revealProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 900, easing = MotionTokens.EmphasizedDecelerate)
                )
            }
            tabEntrance?.revealed?.set(revealKey, true)
        } else if (total <= 0.0) {
            revealProgress.snapTo(1f)
        }
    }

    val categoryAnimProps = segments.associate { (cat, _) ->
        val isFocused = selectedCategory == cat
        val targetStroke = when {
            isFocused -> focusedStrokeDp
            isAnyFocused -> dimmedStrokeDp
            else -> baseStrokeDp
        }
        val targetAlpha = if (isFocused || !isAnyFocused) 1.0f else 0.24f

        val strokeState = animateDpAsState(
            targetValue = targetStroke,
            animationSpec = if (minimalMotion) snap() else VibeMotion.fastSpatial(),
            label = "donut_stroke_$cat"
        )
        val alphaState = animateFloatAsState(
            targetValue = targetAlpha,
            animationSpec = if (minimalMotion) snap() else VibeMotion.fastEffects(),
            label = "donut_alpha_$cat"
        )
        cat to (strokeState to alphaState)
    }

    val innerHoleWidth = (donutSize - focusedStrokeDp * 2 - 8.dp).coerceAtLeast(58.dp)

    Box(
        modifier = modifier
            .size(donutSize)
            .semantics { contentDescription = accessibilityDescription }
            .pointerInput(segments, total, onCategoryTap, onCenterTap) {
                detectTapGestures { offset ->
                    when (val hit = hitTestDonutCategory(offset, size, segments, total)) {
                        is DonutTapResult.Category -> onCategoryTap(hit.key)
                        DonutTapResult.Center -> onCenterTap()
                        DonutTapResult.Outside -> Unit
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val maxStrokePx = focusedStrokeDp.toPx()
            val inset = maxStrokePx / 2f
            val arcSize = Size(
                width = (size.width - maxStrokePx).coerceAtLeast(1f),
                height = (size.height - maxStrokePx).coerceAtLeast(1f)
            )
            val arcTopLeft = Offset(inset, inset)

            // Subtle base track keeps empty states and segment gaps crisp and intentional.
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = baseStrokeDp.toPx(), cap = StrokeCap.Butt)
            )

            if (total > 0.0 && segments.isNotEmpty()) {
                val specs = computeDonutArcSpecs(
                    segments = segments,
                    total = total,
                    sweepProgress = revealProgress.value
                )
                // Draw non-focused segments first, then focused segment last so expanded caps sit cleanly on top.
                val drawOrder = if (selectedCategory != null) {
                    specs.sortedBy { it.key == selectedCategory }
                } else {
                    specs
                }
                drawOrder.forEach { spec ->
                    val color = categoryColors[spec.key] ?: defaultColor
                    val props = categoryAnimProps[spec.key]
                    val strokePx = props?.first?.value?.toPx() ?: baseStrokeDp.toPx()
                    val alpha = props?.second?.value ?: 1f
                    drawArc(
                        color = color.copy(alpha = alpha),
                        startAngle = spec.startAngle,
                        sweepAngle = spec.sweepAngle,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }
            }
        }

        Box(
            modifier = Modifier.widthIn(max = innerHoleWidth),
            contentAlignment = Alignment.Center
        ) {
            centerContent(innerHoleWidth)
        }
    }
}
