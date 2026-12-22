package com.example.vibefinance.ui.home

import com.example.vibefinance.ui.common.EntranceEffect

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.animateBounds
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.example.vibefinance.R
import com.example.vibefinance.data.entity.TransactionEntity
import com.example.vibefinance.theme.MotionTokens
import com.example.vibefinance.theme.VibeMotion
import com.example.vibefinance.ui.FinanceUiState
import com.example.vibefinance.ui.common.*
import com.example.vibefinance.ui.components.*
import com.example.vibefinance.ui.preferences.LocalExperience
import com.example.vibefinance.ui.preferences.MotionLevel
import com.example.vibefinance.ui.preferences.PrivacyText as Text
import com.example.vibefinance.util.rememberVibeHapticFeedback
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin

internal data class CategorySlice(val name: String, val amount: Double, val count: Int)

internal fun dailySlices(
    transactions: List<TransactionEntity>, today: LocalDate, zone: ZoneId, month: Boolean
): List<CategorySlice> {
    val start = (if (month) today.withDayOfMonth(1) else today.minusDays(6))
        .atStartOfDay(zone).toInstant().toEpochMilli()
    val end = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
    return transactions.filter {
        it.timestamp in start until end && it.toAccountId == null && !it.isBalanceAdjustment &&
            !it.isExcludedFromDailyBudget && it.amount > 0
    }.groupBy { categoryAnalyticsKey(it.category) }.values.map { rows ->
        CategorySlice(rows.first().category, rows.sumOf { it.amount }, rows.size)
    }.sortedByDescending { it.amount }
}

private fun money(value: Double) = String.format(Locale.US, "$%,.2f", value)

// Keep the sweep and stagger on one clock. Lazy prefetch must not consume the entrance.
@Composable
private fun rememberArrival(): Animatable<Float, AnimationVector1D> {
    val reduced = LocalExperience.current.motion != MotionLevel.FULL
    val seen = LocalTabContentEntranceState.current
    return remember { Animatable(if (reduced || seen?.revealed?.get("daily-ring") == true) 1f else 0f) }
}

private fun Modifier.arrive(clock: Animatable<Float, AnimationVector1D>, delayMs: Int) = graphicsLayer {
    val fraction = ((clock.value * 640f - delayMs) / 300f).coerceIn(0f, 1f)
    alpha = MotionTokens.StandardDecelerate.transform(fraction)
    translationY = 16.dp.toPx() * (1f - MotionTokens.FancyTransitionEasing.transform(fraction))
}

@OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)
@Composable
fun CategoryDonutChart(
    state: FinanceUiState,
    modifier: Modifier = Modifier,
    onCategoryClick: (String) -> Unit = {},
    minHeight: Dp = 0.dp
) {
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    val week = remember(state.transactions, today, zone) { dailySlices(state.transactions, today, zone, false) }
    val month = remember(state.transactions, today, zone, week) {
        // Aliases of one category must retain a single arc and colour across both periods.
        val names = week.associate { categoryAnalyticsKey(it.name) to it.name }
        dailySlices(state.transactions, today, zone, true).map {
            it.copy(name = names[categoryAnalyticsKey(it.name)] ?: it.name)
        }
    }
    var monthly by rememberSaveable { mutableStateOf(false) }
    var focus by rememberSaveable { mutableStateOf<String?>(null) }
    val slices = if (monthly) month else week
    val chosen = slices.find { it.name == focus }
    val colors = MaterialTheme.colorScheme
    val palette = remember(week, month, colors) {
        buildDailyCategoryColorMap((week + month).map { it.name }.distinct(),
            colors.background.luminance() < 0.5f, colors.primary)
    }
    val motion = LocalExperience.current.motion == MotionLevel.FULL
    val seen = LocalTabContentEntranceState.current
    val clock = rememberArrival()
    var visible by remember { mutableStateOf(false) }
    EntranceEffect(visible, motion, slices.isNotEmpty()) {
        if (!motion) clock.snapTo(1f)
        if (visible && slices.isNotEmpty() && clock.value < 1f) {
            clock.animateTo(1f, tween(640, easing = LinearEasing))
            seen?.revealed?.set("daily-ring", true)
        }
    }
    val press = rememberExpressiveCardPress()
    val select: (String) -> Unit = { focus = if (focus == it) null else it }
    Card(
        modifier = modifier.fillMaxWidth().heightIn(min = minHeight)
            .testTag("DailyCategoryAnalyticsCard")
            .expressiveCardClickable(press, hoverEnabled = false) {}
            .animateContentSize(if (motion) VibeMotion.defaultSpatial() else snap())
            .border(1.dp, colors.outlineVariant.copy(alpha = .45f), press.shape),
        shape = press.shape, colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLow)
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth().padding(16.dp)) {
            val scale = LocalDensity.current.fontScale
            val narrow = maxWidth < 280.dp * scale
            val ringSize = (maxWidth * .32f).coerceIn(80.dp, 116.dp)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                FlowRow(
                    Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.Center
                ) {
                    Row(
                        Modifier.heightIn(min = 48.dp).testTag("DailyCategoryAnalyticsTitle")
                            .bouncyClickable(enabled = slices.isNotEmpty(), shape = CircleShape) {
                                (chosen ?: slices.firstOrNull())?.let { onCategoryClick(it.name) }
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.category_analytics_title),
                            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.loc_category_details))
                    }
                    ExpressiveConnectedButtonGroup(
                        items = listOf(R.string.category_period_7d, R.string.category_period_month),
                        selectedIndex = if (monthly) 1 else 0,
                        onItemSelected = { if (monthly != (it == 1)) { focus = null; monthly = it == 1 } },
                        itemModifierProvider = { Modifier.testTag("DailyCategoryScope_$it") },
                        compact = true, modifier = Modifier.width(150.dp * scale.coerceAtLeast(1f)),
                        activeContainerColor = colors.primary, activeContentColor = colors.onPrimary,
                        inactiveContainerColor = colors.surfaceContainerHighest
                    ) { stringResource(it) }
                }
                MotionSwap(slices to palette, { it.first.isEmpty() }) { (displayed, activePalette) ->
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) body@{
                        if (displayed.isEmpty()) {
                            Text(stringResource(R.string.category_analytics_no_expenses_period),
                                Modifier.padding(vertical = 16.dp), color = colors.onSurfaceVariant)
                            return@body
                        }
                        val count = chosen?.count ?: displayed.sumOf { it.count }
                        val value = chosen?.amount ?: displayed.sumOf { it.amount }
                        val limit = chosen?.let { item ->
                            state.categoryLimits[item.name] ?: state.categoryLimits.entries.firstOrNull {
                                categoryAnalyticsKey(it.key) == categoryAnalyticsKey(item.name)
                            }?.value
                        }?.takeIf { it > 0 }
                        val caption = if (limit != null) {
                            val spent = month.find { it.name == chosen.name }
                            stringResource(R.string.daily_category_month_limit, (spent?.amount ?: 0.0) * 100 / limit)
                        } else stringResource(R.string.category_tx_count_avg, count, money(value / count))
                        Row(
                            Modifier.fillMaxWidth().onGloballyPositioned {
                                if (!visible && it.boundsInWindow().height >= it.size.height * .15f) visible = true
                            },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                DailyRing(
                                    if (monthly) week else displayed, if (monthly) displayed else month,
                                    monthly, chosen?.name, activePalette, ringSize, clock, select
                                ) { focus = null }
                                androidx.compose.animation.AnimatedVisibility(
                                    visible = chosen != null,
                                    enter = fadeIn(if (motion) VibeMotion.fastEffects() else snap()),
                                    exit = fadeOut(if (motion) VibeMotion.fastEffects() else snap())
                                ) {
                                    Icon(
                                        Icons.Default.Close, stringResource(R.string.reset_filter),
                                        Modifier.size(48.dp).testTag("DailyCategoryReset")
                                            .bouncyClickable(shape = CircleShape) { focus = null }
                                            .padding(14.dp),
                                        tint = colors.onSurface
                                    )
                                }
                            }
                            Column(Modifier.weight(1f).arrive(clock, 45)) {
                                SummaryLine(chosen?.let { getCategoryDisplayName(it.name) }
                                    ?: stringResource(R.string.analytics_total_spending), motion)
                                ChartAmount(money(value), large = true)
                                SummaryLine(caption, motion)
                            }
                        }
                        Crossfade(monthly, animationSpec = if (motion) VibeMotion.slowEffects() else snap(),
                            label = "category ranks") { showMonth ->
                            val data = if (slices.isEmpty()) displayed else if (showMonth) month else week
                            val top = data.take(5)
                            val rows = if (chosen != null && chosen in data && chosen !in top) top.take(4) + chosen else top
                            val sum = data.sumOf { it.amount }
                            androidx.compose.ui.layout.LookaheadScope {
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    rows.forEachIndexed { index, slice ->
                                        val last = index == rows.lastIndex
                                        key(if (index == 4) null else slice.name) {
                                            val placement = if (motion) Modifier.animateBounds(this@LookaheadScope,
                                                boundsTransform = { _, _ -> VibeMotion.defaultSpatial() }) else Modifier
                                            Box(placement.arrive(clock, 120 + 45 * index)) {
                                                MotionSwap(slice to activePalette.getValue(slice.name), { it.first.name }) { (item, tint) ->
                                                    CategoryRow(item, sum, tint, item.name == chosen?.name,
                                                        index == 0, last, narrow, motion, Modifier) { select(item.name) }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryLine(label: String, motion: Boolean) {
    Crossfade(label, animationSpec = if (motion) VibeMotion.defaultEffects() else snap(), label = "category caption") {
        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ChartAmount(amount: String, large: Boolean = false) {
    val typography = MaterialTheme.typography
    val style = (if (large) typography.headlineMedium else typography.titleSmall)
        .copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum")
    val measurer = rememberTextMeasurer()
    BoxWithConstraints {
        val width = measurer.measure(amount, style, softWrap = false).size.width
        val factor = (constraints.maxWidth / (width + amount.length).toFloat()).coerceAtMost(1f)
        val full = LocalExperience.current.motion == MotionLevel.FULL
        val animated by animateFloatAsState(factor, if (full) VibeMotion.fastEffects() else snap(),
            label = "chart amount fit")
        RollingNumberText(amount, style.copy(fontSize = style.fontSize * minOf(animated, factor)),
            color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun CategoryRow(
    slice: CategorySlice, total: Double, color: Color, focused: Boolean, first: Boolean,
    last: Boolean, narrow: Boolean, motion: Boolean, modifier: Modifier, onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val rounding by animateFloatAsState(
        if (focused) 1f else 0f,
        if (motion) VibeMotion.fastSpatial() else snap(), label = "category rounding"
    )
    val top = lerp(if (first) 18.dp else 6.dp, 24.dp, rounding)
    val bottom = lerp(if (last) 18.dp else 6.dp, 24.dp, rounding)
    val shape = RoundedCornerShape(top, top, bottom, bottom)
    val fill by animateColorAsState(
        if (focused) color.copy(alpha = .22f).compositeOver(colors.surface) else colors.surface,
        if (motion) VibeMotion.fastEffects() else snap(), label = "category selection"
    )
    Row(
        modifier.fillMaxWidth().heightIn(min = 48.dp).clip(shape).background(fill)
            .testTag("DailyCategoryAnalyticsItem_${slice.name}").semantics { selected = focused }
            .bouncyClickable(shape = shape, onClick = onClick).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(Modifier.size(10.dp).background(color, CircleShape))
        val amount = money(slice.amount)
        Column(Modifier.weight(1f)) {
            Text(getCategoryDisplayName(slice.name), style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold)
            if (narrow) ChartAmount(amount)
        }
        if (!narrow) Box(Modifier.weight(.9f), contentAlignment = Alignment.CenterEnd) { ChartAmount(amount) }
        Text(String.format(Locale.US, "%.1f%%", slice.amount * 100 / total),
            modifier = Modifier.widthIn(min = 48.dp * LocalDensity.current.fontScale),
            textAlign = TextAlign.End, style = MaterialTheme.typography.labelMedium,
            color = colors.onSurfaceVariant)
    }
}

@Composable
private fun DailyRing(
    week: List<CategorySlice>, month: List<CategorySlice>, monthly: Boolean, focused: String?,
    palette: Map<String, Color>, diameter: Dp, clock: Animatable<Float, AnimationVector1D>,
    onSelect: (String) -> Unit, onReset: () -> Unit
) {
    val motion = LocalExperience.current.motion == MotionLevel.FULL
    val haptics = rememberVibeHapticFeedback()
    // A stable order allows categories to grow from or shrink to zero without swapping colours.
    val shares = remember(week, month) {
        val a = week.sumOf { it.amount }
        val b = month.sumOf { it.amount }
        val weekly = week.associate { it.name to it.amount / a }
        val monthlyShares = month.associate { it.name to it.amount / b }
        (weekly.keys + monthlyShares.keys).associateWith {
            (weekly[it] ?: 0.0) to (monthlyShares[it] ?: 0.0)
        }
    }
    val fraction = animateFloatAsState(if (monthly) 1f else 0f,
        if (motion) tween(420, easing = MotionTokens.Emphasized) else snap(), label = "chart period")
    val emphasis = shares.keys.associateWith { name ->
        key(name) {
            val width = animateDpAsState(when {
                focused == name -> 20.dp
                focused != null -> 11.dp
                else -> 15.dp
            }, if (motion) VibeMotion.fastSpatial() else snap(), label = "arc width")
            val alpha = animateFloatAsState(if (focused == null || focused == name) 1f else .26f,
                if (motion) VibeMotion.fastEffects() else snap(), label = "arc opacity")
            width to alpha
        }
    }
    fun segments(): List<Pair<String, Double>> {
        val t = fraction.value.toDouble()
        return shares.map { (name, pair) -> name to (pair.first * (1 - t) + pair.second * t) }
            .filter { it.second > 0 }
    }
    val active = if (monthly) month else week
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    val slicePath = remember { Path() }
    Canvas(Modifier.size(diameter).testTag("DailyCategoryDonutRing")
        .pointerInput(shares, active, onSelect, onReset) {
            detectTapGestures { tap ->
                when (val hit = hitTestDonutCategory(tap, size, segments(), 1.0, .5f)) {
                    is DonutTapResult.Category -> if (active.any { it.name == hit.key }) {
                        haptics.performHapticFeedback(HapticFeedbackType.VirtualKey)
                        onSelect(hit.key)
                    }
                    DonutTapResult.Center -> onReset()
                    DonutTapResult.Outside -> Unit
                }
            }
        }) {
        val inset = 11.dp.toPx()
        val side = size.minDimension - 2 * inset
        val sweep = MotionTokens.Standard.transform((clock.value * 640 / 560).coerceAtMost(1f))
        if (sweep < 1f) drawCircle(track, side / 2, style = Stroke(15.dp.toPx()), alpha = 1 - sweep)
        computeDonutArcSpecs(segments(), 1.0, sweep, minimumSweep = 0f, maxGapDegrees = 1.5f).forEach { arc ->
            val (width, alpha) = emphasis.getValue(arc.key)
            drawRoundedSlice(slicePath, palette.getValue(arc.key), arc.startAngle, arc.sweepAngle,
                side / 2, width.value.toPx(), alpha.value)
        }
    }
}

private fun DrawScope.drawRoundedSlice(
    path: Path, color: Color, start: Float, sweep: Float, radius: Float, width: Float, opacity: Float
) {
    if (sweep >= 360f) {
        drawCircle(color, radius, alpha = opacity, style = Stroke(width))
        return
    }
    // Keep the inner and outer edges concentric, including on very short slices.
    // Limit each corner to roughly a fifth of the inner arc so the curve stays visible.
    val inner = radius - width / 2
    val outer = radius + width / 2
    val corner = minOf(width * .32f, inner * Math.toRadians(sweep.toDouble()).toFloat() * .22f)
    val end = start + sweep
    fun trim(distance: Float) = Math.toDegrees(asin((corner / distance).toDouble())).toFloat()
    val outerTrim = trim(outer - corner)
    val innerTrim = trim(inner + corner)

    // Each corner circle is tangent to a radial edge and its adjacent circular edge.
    fun roundEdge(distance: Float, angle: Float, from: Float, degrees: Float) {
        val radians = Math.toRadians(angle.toDouble())
        val point = center + Offset(cos(radians).toFloat(), sin(radians).toFloat()) * distance
        path.arcTo(Rect(point, corner), from, degrees, false)
    }
    path.rewind()
    path.arcTo(Rect(center, outer), start + outerTrim, sweep - 2 * outerTrim, true)
    roundEdge(outer - corner, end - outerTrim, end - outerTrim, 90f + outerTrim)
    roundEdge(inner + corner, end - innerTrim, end + 90f, 90f - innerTrim)
    path.arcTo(Rect(center, inner), end - innerTrim, 2 * innerTrim - sweep, false)
    roundEdge(inner + corner, start + innerTrim, start + innerTrim + 180f, 90f - innerTrim)
    roundEdge(outer - corner, start + outerTrim, start - 90f, 90f + outerTrim)
    path.close()
    drawPath(path, color, alpha = opacity)
}
