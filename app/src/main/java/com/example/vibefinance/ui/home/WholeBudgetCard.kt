package com.example.vibefinance.ui.home

import com.example.vibefinance.ui.common.EntranceEffect

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import com.example.vibefinance.ui.preferences.PrivacyText as Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.example.vibefinance.R
import com.example.vibefinance.theme.BentoCardShape
import com.example.vibefinance.theme.VibeMotion
import com.example.vibefinance.ui.common.rememberExpressiveCardPress
import com.example.vibefinance.ui.common.expressiveCardClickable
import com.example.vibefinance.ui.preferences.LocalExperience
import com.example.vibefinance.ui.preferences.MotionLevel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun WholeBudgetCard(
    modifier: Modifier = Modifier,
    budget: Double,
    startDate: Long,
    endDate: Long,
    colors: CardColors = CardDefaults.cardColors(),
    onClick: () -> Unit = {},
) {
    val pressState = com.example.vibefinance.ui.common.rememberExpressiveCardPress(
        restingCorner = 24.dp,
        pressedCorner = 16.dp
    )
    val dateLocale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
    val formatter = remember(dateLocale) { DateTimeFormatter.ofPattern("dd MMM", dateLocale) }
    val startLocalDate = remember(startDate) {
        if (startDate > 0L) Instant.ofEpochMilli(startDate).atZone(ZoneId.systemDefault()).toLocalDate() else null
    }
    val endLocalDate = remember(endDate) {
        if (endDate > 0L) Instant.ofEpochMilli(endDate).atZone(ZoneId.systemDefault()).toLocalDate() else null
    }
    val daysCount = remember(startLocalDate, endLocalDate) {
        if (startLocalDate != null && endLocalDate != null) {
            ChronoUnit.DAYS.between(startLocalDate, endLocalDate) + 1
        } else {
            0L
        }
    }
    val today = remember { LocalDate.now() }
    val elapsedDays = remember(startLocalDate, endLocalDate, daysCount, today) {
        if (startLocalDate == null || daysCount <= 0L) 0L
        else (ChronoUnit.DAYS.between(startLocalDate, today) + 1L).coerceIn(0L, daysCount)
    }
    val elapsedFraction = if (daysCount > 0L) (elapsedDays.toFloat() / daysCount.toFloat()).coerceIn(0f, 1f) else 0f
    val motion = LocalExperience.current.motion
    val seen = com.example.vibefinance.ui.common.LocalTabContentEntranceState.current
    val alreadyEntered = seen?.revealed?.get("daily-whole-budget-progress") == true
    val progressAnim = remember(seen) {
        Animatable(if (motion == MotionLevel.MINIMAL || alreadyEntered) elapsedFraction else 0f)
    }
    val pillEntrance = remember(seen) {
        Animatable(if (motion == MotionLevel.MINIMAL || alreadyEntered) 1f else 0f)
    }
    val dotHalo = remember { Animatable(0f) }
    EntranceEffect(elapsedFraction, motion, seen) {
        when (motion) {
            MotionLevel.MINIMAL -> {
                progressAnim.snapTo(elapsedFraction)
                pillEntrance.snapTo(1f)
                dotHalo.snapTo(0f)
                seen?.revealed?.set("daily-whole-budget-progress", true)
            }
            MotionLevel.REDUCED -> {
                if (pillEntrance.value < 1f) {
                    launch { pillEntrance.animateTo(1f, tween(450, easing = FastOutSlowInEasing)) }
                }
                progressAnim.animateTo(elapsedFraction, tween(500, easing = FastOutSlowInEasing))
                seen?.revealed?.set("daily-whole-budget-progress", true)
            }
            MotionLevel.FULL -> {
                val firstPlay = seen?.revealed?.get("daily-whole-budget-progress") != true && pillEntrance.value < 1f
                if (firstPlay) {
                    launch {
                        delay(140L)
                        pillEntrance.animateTo(1f, VibeMotion.slowSpatial())
                    }
                    delay(180L)
                    progressAnim.animateTo(elapsedFraction, VibeMotion.slowSpatial())
                    if (elapsedFraction > 0f) {
                        dotHalo.snapTo(1f)
                        dotHalo.animateTo(0f, tween(680, easing = FastOutSlowInEasing))
                    }
                    seen?.revealed?.set("daily-whole-budget-progress", true)
                } else {
                    pillEntrance.snapTo(1f)
                    progressAnim.animateTo(elapsedFraction, VibeMotion.defaultSpatial())
                }
            }
        }
    }

    val startDateText = remember(startLocalDate, formatter) { startLocalDate?.format(formatter) ?: "—" }
    val endDateText = remember(endLocalDate, formatter) { endLocalDate?.format(formatter) ?: "—" }
    val amountText = remember(budget) { String.format(Locale.US, "HK$ %,.2f", budget) }
    val colorScheme = MaterialTheme.colorScheme

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .expressiveCardClickable(
                pressState = pressState,
                rippleColor = colorScheme.primary,
                onClick = onClick
            ),
        shape = pressState.shape,
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Header: Emphasized label + duration pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BudgetWalletBadge()
                Text(
                    modifier = Modifier.weight(1f).padding(start = 12.dp, end = 8.dp),
                    text = stringResource(R.string.start_budget),
                    style = MaterialTheme.typography.titleSmallEmphasized.copy(
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Bold
                    ),
                    color = colorScheme.onSurfaceVariant
                )
                if (daysCount > 0L) {
                    Surface(
                        shape = CircleShape,
                        color = colorScheme.primaryContainer,
                        modifier = Modifier.graphicsLayer {
                            val p = pillEntrance.value
                            alpha = p.coerceIn(0f, 1f)
                            if (motion == MotionLevel.FULL) {
                                val s = 0.86f + 0.14f * p
                                scaleX = s
                                scaleY = s
                                translationY = (1f - p) * 6.dp.toPx()
                            }
                        }
                    ) {
                        Text(
                            text = stringResource(R.string.days_count_format, daysCount.toInt()),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            // Hero M3E Emphasized Amount (SansSerif ExtraBold + Tabular Numerals, no robotic monospace)
            Text(
                text = amountText,
                style = MaterialTheme.typography.headlineLargeEmphasized.copy(
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp,
                    fontFeatureSettings = "tnum"
                ),
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            // Google Health M3E Timeline Progress Pill (Canvas draw-only for zero recomposition)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp)
            ) {
                val trackHeightPx = 10.dp.toPx()
                val trackTop = (size.height - trackHeightPx) / 2f
                val trackRadius = CornerRadius(trackHeightPx / 2f, trackHeightPx / 2f)
                drawRoundRect(
                    color = colorScheme.surfaceContainerHighest,
                    topLeft = Offset(0f, trackTop),
                    size = Size(size.width, trackHeightPx),
                    cornerRadius = trackRadius
                )
                val p = progressAnim.value.coerceIn(0f, 1f)
                if (p > 0f) {
                    val fillW = (size.width * p).coerceAtLeast(trackHeightPx).coerceAtMost(size.width)
                    drawRoundRect(
                        color = colorScheme.primary,
                        topLeft = Offset(0f, trackTop),
                        size = Size(fillW, trackHeightPx),
                        cornerRadius = trackRadius
                    )
                }
                if (daysCount > 0L) {
                    val dotRadius = 7.dp.toPx()
                    val strokePad = 2.dp.toPx()
                    val maxX = (size.width - dotRadius * 2f).coerceAtLeast(0f)
                    val cx = dotRadius + maxX * p
                    val cy = size.height / 2f
                    val halo = dotHalo.value.coerceIn(0f, 1f)
                    if (halo > 0.001f) {
                        val expand = (1f - halo) * 10.dp.toPx()
                        drawCircle(
                            color = colorScheme.primary.copy(alpha = halo * 0.35f),
                            radius = dotRadius + strokePad + expand,
                            center = Offset(cx, cy)
                        )
                    }
                    drawCircle(
                        color = colorScheme.surfaceContainerLow,
                        radius = dotRadius + strokePad,
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        color = colorScheme.primary,
                        radius = dotRadius * (0.85f + 0.15f * p.coerceIn(0f, 1f)),
                        center = Offset(cx, cy)
                    )
                }
            }

            // Date Endpoints + Elapsed Status Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = startDateText,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false
                )
                if (daysCount > 0L) {
                    Surface(
                        shape = CircleShape,
                        color = colorScheme.surfaceContainerHigh,
                        modifier = Modifier.graphicsLayer {
                            val p = pillEntrance.value
                            alpha = p.coerceIn(0f, 1f)
                            if (motion == MotionLevel.FULL) {
                                val s = 0.86f + 0.14f * p
                                scaleX = s
                                scaleY = s
                                translationY = (1f - p) * 6.dp.toPx()
                            }
                        }
                    ) {
                        Text(
                            text = stringResource(R.string.period_elapsed_format, elapsedDays.toInt(), daysCount.toInt()),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                Text(
                    text = endDateText,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
fun CountDaysChip(modifier: Modifier = Modifier, daysCount: Int) {
    Surface(
        modifier = modifier.requiredHeight(24.dp),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
        color = LocalContentColor.current,
        contentColor = MaterialTheme.colorScheme.surface,
    ) {
        Box(
            contentAlignment = Alignment.Center,
        ) {
            Text(
                modifier = Modifier.padding(horizontal = 8.dp),
                text = if (daysCount > 0) {
                    androidx.compose.ui.res.stringResource(com.example.vibefinance.R.string.days_count_format, daysCount)
                } else {
                    "—"
                },
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                maxLines = 1,
                softWrap = false,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun Arrow(
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
) {
    Canvas(modifier = modifier) {
        val width = this.size.width
        val height = this.size.height
        val heightHalf = height / 2

        val thickness = 6
        val thicknessHalf = thickness / 2

        val trianglePath = Path().let {
            it.moveTo(11f, heightHalf - thicknessHalf)
            it.lineTo(width - 22.4f, heightHalf - thicknessHalf)
            it.lineTo(width - 37.4f, heightHalf - 18)
            it.lineTo(width - 33, heightHalf - 22.4f)
            it.lineTo(width - 10.5f, heightHalf)
            it.lineTo(width - 33, heightHalf + 22.4f)
            it.lineTo(width - 37.4f, heightHalf + 18)
            it.lineTo(width - 22.4f, heightHalf + thicknessHalf)
            it.lineTo(width - 22.4f, heightHalf + thicknessHalf)
            it.lineTo(11f, heightHalf + thicknessHalf)

            it.close()
            it
        }

        drawPath(
            path = trianglePath,
            SolidColor(tint),
            style = Fill
        )
    }
}

fun growByMiddleChildRowMeasurePolicy(localDensity: Density) =
    MeasurePolicy { measurables, constraints ->
        val minMiddleWidth = with(localDensity) { 48.dp.toPx().toInt() }

        val first = measurables[0]
            .measure(
                constraints.copy(
                    maxWidth = ((constraints.maxWidth - minMiddleWidth) / 2).coerceAtLeast(0)
                )
            )
        val last = measurables[2]
            .measure(
                constraints.copy(
                    maxWidth = ((constraints.maxWidth - minMiddleWidth) / 2).coerceAtLeast(0)
                )
            )

        val height = listOf(first, last).minOf { it.height }

        layout(constraints.maxWidth, height) {
            first.placeRelative(0, 0, 0f)

            val middleWidth =
                (constraints.maxWidth - first.width - last.width).coerceAtLeast(minMiddleWidth)

            val middle = measurables[1]
                .measure(
                    constraints.copy(
                        maxWidth = middleWidth,
                        minWidth = middleWidth,
                    )
                )

            middle.placeRelative(first.width, 0, 0f)
            last.placeRelative(constraints.maxWidth - last.width, 0, 0f)
        }
    }
