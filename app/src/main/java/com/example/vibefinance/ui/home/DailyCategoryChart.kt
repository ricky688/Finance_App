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
import androidx.compose.ui.layout.findRootCoordinates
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

private data class CategoryAnalyticsSnapshot(
    val week: List<CategorySlice>,
    val month: List<CategorySlice>,
    val palette: Map<String, Color>,
    val incomeMode: Boolean,
)

internal fun dailySlices(
    transactions: List<TransactionEntity>, today: LocalDate, zone: ZoneId, month: Boolean
): List<CategorySlice> {
    val start = (if (month) today.withDayOfMonth(1) else today.minusDays(6))
        .atStartOfDay(zone).toInstant().toEpochMilli()
    val end = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
    val budgetAmounts = com.example.vibefinance.util.Reimbursements.effectiveBudgetAmounts(transactions)
    return transactions.filter {
        it.timestamp in start until end && it.toAccountId == null && !it.isBalanceAdjustment &&
            !it.isExcludedFromDailyBudget && (it.amount > 0 || it.isReimbursement)
    }.groupBy { categoryAnalyticsKey(it.category) }.values.mapNotNull { rows ->
        val net = rows.sumOf { budgetAmounts[it] ?: it.amount }.coerceAtLeast(0.0)
        if (net <= 0.0) null else CategorySlice(rows.first().category, net, rows.count { !it.isReimbursement })
    }.sortedByDescending { it.amount }
}

/** Genuine income category slices, strictly excluding transfers, balance adjustments and reimbursements. */
internal fun dailyIncomeSlices(
    transactions: List<TransactionEntity>, today: LocalDate, zone: ZoneId, month: Boolean
): List<CategorySlice> {
    val start = (if (month) today.withDayOfMonth(1) else today.minusDays(6))
        .atStartOfDay(zone).toInstant().toEpochMilli()
    val end = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
    return transactions.filter {
        it.timestamp in start until end && it.toAccountId == null && !it.isBalanceAdjustment &&
            !it.isReimbursement && it.amount.isFinite() && it.amount < 0.0
    }.groupBy { categoryAnalyticsKey(it.category) }.values.mapNotNull { rows ->
        val total = rows.sumOf { -it.amount }.coerceAtLeast(0.0)
        if (total <= 0.0) null else CategorySlice(rows.first().category, total, rows.size)
    }.sortedByDescending { it.amount }
}

private fun money(value: Double) = String.format(Locale.US, "$%,.2f", value)

private const val CATEGORY_ENTRANCE_DURATION_MS = 1080

internal fun isCategoryModuleThreeQuartersVisible(
    visibleHeightPx: Float,
    moduleHeightPx: Float,
    viewportHeightPx: Float = Float.POSITIVE_INFINITY,
): Boolean {
    if (moduleHeightPx <= 0f || visibleHeightPx <= 0f) return false
    val requiredHeight = minOf(moduleHeightPx * 0.75f, viewportHeightPx * 0.75f)
    return visibleHeightPx >= requiredHeight
}

// Keep the sweep and stagger on one clock. Lazy prefetch must not consume the entrance.
@Composable
private fun rememberArrival(): Animatable<Float, AnimationVector1D> {
    val minimal = LocalExperience.current.motion == MotionLevel.MINIMAL
    val seen = LocalTabContentEntranceState.current
    return remember { Animatable(if (minimal || seen?.revealed?.get("daily-ring") == true) 1f else 0f) }
}

private fun Modifier.arrive(
    clock: Animatable<Float, AnimationVector1D>,
    delayMs: Int,
    fullMotion: Boolean,
) = graphicsLayer {
    if (!fullMotion) {
        alpha = MotionTokens.StandardDecelerate.transform(clock.value.coerceIn(0f, 1f))
        translationY = 0f
        return@graphicsLayer
    }
    val fraction = ((clock.value * CATEGORY_ENTRANCE_DURATION_MS - delayMs) / 460f).coerceIn(0f, 1f)
    alpha = MotionTokens.StandardDecelerate.transform(fraction)
    translationY = 20.dp.toPx() * (1f - MotionTokens.FancyTransitionEasing.transform(fraction))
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
    var showIncome by rememberSaveable { mutableStateOf(false) }
    val expenseWeek = remember(state.transactions, today, zone) { dailySlices(state.transactions, today, zone, false) }
    val expenseMonth = remember(state.transactions, today, zone, expenseWeek) {
        // Aliases of one category must retain a single arc and colour across both periods.
        val names = expenseWeek.associate { categoryAnalyticsKey(it.name) to it.name }
        dailySlices(state.transactions, today, zone, true).map {
            it.copy(name = names[categoryAnalyticsKey(it.name)] ?: it.name)
        }
    }
    val incomeWeek = remember(state.transactions, today, zone) { dailyIncomeSlices(state.transactions, today, zone, false) }
    val incomeMonth = remember(state.transactions, today, zone, incomeWeek) {
        val names = incomeWeek.associate { categoryAnalyticsKey(it.name) to it.name }
        dailyIncomeSlices(state.transactions, today, zone, true).map {
            it.copy(name = names[categoryAnalyticsKey(it.name)] ?: it.name)
        }
    }
    val week = if (showIncome) incomeWeek else expenseWeek
    val month = if (showIncome) incomeMonth else expenseMonth
    var monthly by rememberSaveable { mutableStateOf(false) }
    var focus by rememberSaveable { mutableStateOf<String?>(null) }
    val slices = if (monthly) month else week
    val chosen = slices.find { it.name == focus }
    val colors = MaterialTheme.colorScheme
    val palette = remember(week, month, showIncome, colors) {
        buildDailyCategoryColorMap((week + month).map { it.name }.distinct(),
            colors.background.luminance() < 0.5f, if (showIncome) colors.tertiary else colors.primary)
    }
    val motionLevel = LocalExperience.current.motion
    val motion = motionLevel == MotionLevel.FULL
    val seen = LocalTabContentEntranceState.current
    val hasParentGate = LocalEntranceGate.current != null
    val clock = rememberArrival()
    var visible by remember(hasParentGate) { mutableStateOf(hasParentGate) }
    EntranceEffect(visible, motionLevel, slices.isNotEmpty()) {
        if (motionLevel == MotionLevel.MINIMAL) {
            clock.snapTo(1f)
            seen?.revealed?.set("daily-ring", true)
        } else if (visible && slices.isNotEmpty() && clock.value < 1f) {
            val spec = if (motionLevel == MotionLevel.FULL) {
                tween<Float>(CATEGORY_ENTRANCE_DURATION_MS, easing = LinearEasing)
            } else {
                tween<Float>(460, easing = FastOutSlowInEasing)
            }
            clock.animateTo(1f, spec)
            seen?.revealed?.set("daily-ring", true)
        }
    }
    val press = rememberExpressiveCardPress()
    val select: (String) -> Unit = { focus = if (focus == it) null else it }
    Card(
        modifier = modifier.fillMaxWidth().heightIn(min = minHeight)
            .testTag("DailyCategoryAnalyticsCard")
            .onGloballyPositioned { coords ->
                if (!hasParentGate && !visible) {
                    val windowBounds = coords.boundsInWindow()
                    val rootHeight = coords.findRootCoordinates().size.height.toFloat()
                    if (windowBounds.width > 0f && isCategoryModuleThreeQuartersVisible(
                            visibleHeightPx = windowBounds.height,
                            moduleHeightPx = coords.size.height.toFloat(),
                            viewportHeightPx = if (rootHeight > 0f) rootHeight else Float.POSITIVE_INFINITY,
                        )
                    ) {
                        visible = true
                    }
                }
            }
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
                        Text(
                            stringResource(if (showIncome) R.string.category_income_analytics_title else R.string.category_analytics_title),
                            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold
                        )
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.loc_category_details))
                    }
                    ExpressiveConnectedButtonGroup(
                        items = listOf(R.string.category_period_7d, R.string.category_period_month),
                        selectedIndex = if (monthly) 1 else 0,
                        onItemSelected = { if (monthly != (it == 1)) { focus = null; monthly = it == 1 } },
                        itemModifierProvider = { Modifier.testTag("DailyCategoryScope_$it") },
                        compact = true, modifier = Modifier.width(150.dp * scale.coerceAtLeast(1f)),
                        activeContainerColor = if (showIncome) colors.tertiary else colors.primary,
                        activeContentColor = if (showIncome) colors.onTertiary else colors.onPrimary,
                        inactiveContainerColor = colors.surfaceContainerHighest
                    ) { stringResource(it) }
                }
                ExpressiveConnectedButtonGroup(
                    items = listOf(R.string.filter_expense, R.string.filter_income),
                    selectedIndex = if (showIncome) 1 else 0,
                    onItemSelected = { if (showIncome != (it == 1)) { focus = null; showIncome = it == 1 } },
                    itemModifierProvider = { Modifier.testTag("DailyCategoryFlow_$it") },
                    compact = true, modifier = Modifier.width(156.dp * scale.coerceAtLeast(1f)),
                    activeContainerColor = if (showIncome) colors.tertiary else colors.primary,
                    activeContentColor = if (showIncome) colors.onTertiary else colors.onPrimary,
                    inactiveContainerColor = colors.surfaceContainerHighest
                ) { stringResource(it) }
                val snapshot = CategoryAnalyticsSnapshot(week, month, palette, showIncome)
                MotionSwap(snapshot, { Pair(it.incomeMode, (if (monthly) it.month else it.week).isEmpty()) }) { snap ->
                    val snapDisplayed = if (monthly) snap.month else snap.week
                    val activePalette = snap.palette
                    val incomeMode = snap.incomeMode
                    val snapChosen = snapDisplayed.find { it.name == focus }
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) body@{
                        if (snapDisplayed.isEmpty()) {
                            Text(
                                stringResource(if (incomeMode) R.string.category_analytics_no_income_period else R.string.category_analytics_no_expenses_period),
                                Modifier.padding(vertical = 16.dp), color = colors.onSurfaceVariant
                            )
                            return@body
                        }
                        val count = (snapChosen?.count ?: snapDisplayed.sumOf { it.count }).coerceAtLeast(1)
                        val value = snapChosen?.amount ?: snapDisplayed.sumOf { it.amount }
                        val limit = if (incomeMode) null else snapChosen?.let { item ->
                            state.categoryLimits[item.name] ?: state.categoryLimits.entries.firstOrNull {
                                categoryAnalyticsKey(it.key) == categoryAnalyticsKey(item.name)
                            }?.value
                        }?.takeIf { it > 0 }
                        val caption = if (limit != null && snapChosen != null) {
                            val spent = snap.month.find { it.name == snapChosen.name }
                            stringResource(R.string.daily_category_month_limit, (spent?.amount ?: 0.0) * 100 / limit)
                        } else stringResource(R.string.category_tx_count_avg, count, money(value / count))
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                DailyRing(
                                    snap.week, snap.month,
                                    monthly, snapChosen?.name, activePalette, ringSize, clock, select
                                ) { focus = null }
                                androidx.compose.animation.AnimatedVisibility(
                                    visible = snapChosen != null,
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
                            Column(Modifier.weight(1f).arrive(clock, 120, motion)) {
                                SummaryLine(snapChosen?.let { getCategoryDisplayName(it.name) }
                                    ?: stringResource(if (incomeMode) R.string.analytics_total_income else R.string.analytics_total_spending), motion)
                                ChartAmount(money(value), large = true)
                                SummaryLine(caption, motion)
                            }
                        }
                        Crossfade(monthly, animationSpec = if (motion) VibeMotion.slowEffects() else snap(),
                            label = "category ranks") { showMonth ->
                            val data = (if (showMonth) snap.month else snap.week).ifEmpty { snapDisplayed }
                            val top = data.take(5)
                            val rows = if (snapChosen != null && snapChosen in data && snapChosen !in top) top.take(4) + snapChosen else top
                            val sum = data.sumOf { it.amount }.coerceAtLeast(0.01)
                            val fallbackColor = if (incomeMode) colors.tertiary else colors.primary
                            androidx.compose.ui.layout.LookaheadScope {
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    rows.forEachIndexed { index, slice ->
                                        val last = index == rows.lastIndex
                                        key(if (index == 4) null else slice.name) {
                                            val placement = if (motion) Modifier.animateBounds(this@LookaheadScope,
                                                boundsTransform = { _, _ -> VibeMotion.defaultSpatial() }) else Modifier
                                            Box(placement.arrive(clock, 220 + 95 * index, motion)) {
                                                val sliceTint = activePalette[slice.name] ?: fallbackColor
                                                MotionSwap(slice to sliceTint, { it.first.name }) { (item, tint) ->
                                                    CategoryRow(item, sum, tint, item.name == snapChosen?.name,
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
    val motionLevel = LocalExperience.current.motion
    val motion = motionLevel == MotionLevel.FULL
    val haptics = rememberVibeHapticFeedback()
    // A stable order allows categories to grow from or shrink to zero without swapping colours.
    val shares = remember(week, month) {
        val a = week.sumOf { it.amount }
        val b = month.sumOf { it.amount }
        val weekly = if (a > 0.0) week.associate { it.name to it.amount / a } else emptyMap()
        val monthlyShares = if (b > 0.0) month.associate { it.name to it.amount / b } else emptyMap()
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
    val fallbackArcColor = MaterialTheme.colorScheme.primary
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
        val sweep = if (motionLevel == MotionLevel.FULL) {
            MotionTokens.Standard.transform(
                (clock.value * CATEGORY_ENTRANCE_DURATION_MS / 920f).coerceAtMost(1f)
            )
        } else {
            1f
        }
        val ringAlpha = if (motionLevel == MotionLevel.FULL) 1f else clock.value.coerceIn(0f, 1f)
        if (sweep < 1f) drawCircle(track, side / 2, style = Stroke(15.dp.toPx()), alpha = (1f - sweep) * ringAlpha)
        computeDonutArcSpecs(segments(), 1.0, sweep, minimumSweep = 0f, maxGapDegrees = 1.5f).forEach { arc ->
            val (width, alpha) = emphasis[arc.key] ?: return@forEach
            val sliceColor = palette[arc.key] ?: fallbackArcColor
            drawRoundedSlice(slicePath, sliceColor, arc.startAngle, arc.sweepAngle,
                side / 2, width.value.toPx(), alpha.value * ringAlpha)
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
