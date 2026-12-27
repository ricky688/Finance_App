@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.example.vibefinance.ui.home

import com.example.vibefinance.ui.common.EntranceEffect

import com.example.vibefinance.ui.common.expressiveCardClickable
import com.example.vibefinance.ui.common.rememberExpressiveCardPress

import com.example.vibefinance.ui.components.connectedSpatialMotion
import com.example.vibefinance.ui.components.rememberCompletePressProgress

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import com.example.vibefinance.theme.ScallopBadgeShape
import com.example.vibefinance.theme.scallopToSunnyShape
import com.example.vibefinance.ui.preferences.PrivacyText as Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.Role
import com.example.vibefinance.util.rememberVibeHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.vibefinance.R
import com.example.vibefinance.ui.FinanceUiState
import com.example.vibefinance.ui.components.rememberConnectedButtonColorMotion
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

enum class DailyChartMode {
    CUMULATIVE,
    DAILY
}

enum class DailyTrendFlow {
    EXPENSE,
    INCOME
}

@Composable
fun DailySpendingLineChart(
    state: FinanceUiState,
    modifier: Modifier = Modifier,
    extraBarHeight: androidx.compose.ui.unit.Dp = 0.dp
) {
    // 1. Gather daily spending & genuine income for the last 7 days including today
    val today = LocalDate.now()
    val last7Days = remember(today) {
        (0..6).map { today.minusDays(it.toLong()) }.reversed()
    }
    val zone = ZoneId.systemDefault()
    val spendingDays = remember(state.transactions, last7Days, zone) {
        spendingTrendDays(state.transactions, last7Days, zone)
    }
    val incomeDays = remember(state.transactions, last7Days, zone) {
        incomeTrendDays(state.transactions, last7Days, zone)
    }

    // Flow Mode (Expense vs Income) & Aggregation Mode (Cumulative vs Single-Day)
    var flowMode by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(DailyTrendFlow.EXPENSE) }
    var chartMode by remember { mutableStateOf(DailyChartMode.CUMULATIVE) }
    val isIncome = flowMode == DailyTrendFlow.INCOME

    val dailySeries = remember(spendingDays, incomeDays, isIncome) {
        if (isIncome) incomeDays.map { it.date to it.total }
        else spendingDays.map { it.date to it.daily }
    }

    val cumulativeSeries = remember(dailySeries) {
        var cumSum = 0.0
        dailySeries.map { (date, value) ->
            cumSum += value
            date to cumSum
        }
    }

    val activeDataset = if (chartMode == DailyChartMode.CUMULATIVE) cumulativeSeries else dailySeries

    val rawDailyBudgetGoal = state.budgetInfo?.dailyAllowance?.takeIf { it > 0.0 } ?: 0.0
    val dailyBudgetGoal = if (isIncome) 0.0 else rawDailyBudgetGoal
    val maxSpending = remember(activeDataset, spendingDays, chartMode, dailyBudgetGoal, isIncome) {
        val maxVal = if (chartMode == DailyChartMode.DAILY)
            maxOf(
                if (isIncome) activeDataset.maxOfOrNull { it.second } ?: 0.0
                else spendingDays.maxOfOrNull { it.daily + it.nonDaily } ?: 0.0,
                dailyBudgetGoal
            )
        else maxOf(
            activeDataset.maxOfOrNull { it.second } ?: 0.0,
            dailyBudgetGoal * 7.0
        )
        if (maxVal < 10.0) 50.0 else maxVal * 1.12
    }

    val motion = com.example.vibefinance.ui.preferences.LocalExperience.current.motion
    val chartMotionSpec = when (motion) {
        com.example.vibefinance.ui.preferences.MotionLevel.FULL -> MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
        com.example.vibefinance.ui.preferences.MotionLevel.REDUCED -> MaterialTheme.motionScheme.fastEffectsSpec<Float>()
        com.example.vibefinance.ui.preferences.MotionLevel.MINIMAL -> snap<Float>()
    }
    val detailMotionSpec = if (motion == com.example.vibefinance.ui.preferences.MotionLevel.MINIMAL)
        snap<Float>() else MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    // Read the point states in Canvas so curve morphing invalidates drawing rather than the whole card.
    val pointRatios = activeDataset.mapIndexed { index, (_, value) ->
        animateFloatAsState(
            targetValue = (value / maxSpending).toFloat().coerceIn(0f, 1f),
            animationSpec = chartMotionSpec,
            label = "spendingTrendPoint_$index",
        )
    }
    val nonDailyRatios = spendingDays.mapIndexed { index, day ->
        animateFloatAsState(
            targetValue = if (!isIncome && chartMode == DailyChartMode.DAILY) (day.nonDaily / maxSpending).toFloat() else 0f,
            animationSpec = chartMotionSpec,
            label = "spendingTrendNonDaily_$index",
        )
    }
    val dailyDetailAlpha = animateFloatAsState(
        targetValue = if (!isIncome && chartMode == DailyChartMode.DAILY) 1f else 0f,
        animationSpec = detailMotionSpec,
        label = "spendingTrendDailyDetails",
    )

    val avgDailySpending = remember(dailySeries) {
        val sum = dailySeries.sumOf { it.second }
        if (dailySeries.isNotEmpty()) sum / dailySeries.size else 0.0
    }

    val averageRatio = animateFloatAsState(
        targetValue = (avgDailySpending / maxSpending).toFloat().coerceIn(0f, 1f),
        animationSpec = chartMotionSpec,
        label = "spendingTrendAverage",
    )

    // 2. Interactive Touch/Scrub state + Staggered Entrance trigger (M3E cascade)
    var selectedIndex by remember { mutableStateOf<Int?>(null) }
    var lastFocusedSlot by remember { mutableStateOf(6) }
    var isDragging by remember { mutableStateOf(false) }
    val isFocused = selectedIndex != null
    LaunchedEffect(selectedIndex) {
        selectedIndex?.let { lastFocusedSlot = it }
    }
    val seen = com.example.vibefinance.ui.common.LocalTabContentEntranceState.current
    val alreadyEntered = seen?.revealed?.get("daily-spending-bars") == true
    val barEntered = remember(seen) {
        val initial = motion == com.example.vibefinance.ui.preferences.MotionLevel.MINIMAL || alreadyEntered
        androidx.compose.runtime.mutableStateListOf(
            initial, initial, initial, initial, initial, initial, initial
        )
    }
    EntranceEffect(motion, seen) {
        when (motion) {
            com.example.vibefinance.ui.preferences.MotionLevel.MINIMAL -> {
                for (i in 0..6) barEntered[i] = true
                seen?.revealed?.set("daily-spending-bars", true)
            }
            com.example.vibefinance.ui.preferences.MotionLevel.REDUCED -> {
                for (i in 0..6) barEntered[i] = true
                seen?.revealed?.set("daily-spending-bars", true)
            }
            com.example.vibefinance.ui.preferences.MotionLevel.FULL -> {
                for (i in 0..6) {
                    if (!barEntered[i]) {
                        kotlinx.coroutines.delay(if (i == 0) 90L else 75L)
                        barEntered[i] = true
                    }
                }
                seen?.revealed?.set("daily-spending-bars", true)
            }
        }
    }
    val goalLineAlpha by animateFloatAsState(
        targetValue = if (barEntered.any { it }) 1f else 0f,
        animationSpec = if (motion == com.example.vibefinance.ui.preferences.MotionLevel.MINIMAL)
            snap() else com.example.vibefinance.theme.VibeMotion.slowEffects(),
        label = "goalLineEntranceAlpha"
    )

    val activeIndex = selectedIndex ?: 6 // fallback to today for unfocused summary readout
    val activeItem = cumulativeSeries.getOrNull(activeIndex)
    val activeDailyItem = dailySeries.getOrNull(activeIndex)
    val activeIncomeDay = incomeDays.getOrNull(activeIndex)

    val haptic = rememberVibeHapticFeedback()
    var previousIdx by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(selectedIndex) {
        if (selectedIndex != previousIdx) {
            if (selectedIndex != null) {
                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
            }
            previousIdx = selectedIndex
        }
    }

    val pressState = rememberExpressiveCardPress()
    val cardShape = pressState.shape

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        shape = cardShape,
        modifier = modifier
            .fillMaxWidth()
            .expressiveCardClickable(pressState, hoverEnabled = false) {
                if (selectedIndex != null) {
                    selectedIndex = null
                }
            }
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f), cardShape)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            // Header Row: Title & Subtitle on left, M3 Expressive Mode Switch on right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f, fill = false)) {
                    AnimatedContent(
                        targetState = isIncome,
                        transitionSpec = {
                            fadeIn(com.example.vibefinance.theme.VibeMotion.fastEffects()) togetherWith
                                fadeOut(com.example.vibefinance.theme.VibeMotion.fastEffects())
                        },
                        label = "trendCardTitleSwap"
                    ) { incomeActive ->
                        Text(
                            text = stringResource(if (incomeActive) R.string.chart_income_trend else R.string.chart_spending_trend),
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = stringResource(R.string.chart_last_7_days),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                var pressedIndex by remember { mutableStateOf<Int?>(null) }
                // Material 3 Expressive Mode Switch Pill
                val colors = MaterialTheme.colorScheme
                val trackColor = colors.surfaceContainerHigh.copy(alpha = 0.65f)
                val trackBackdrop = trackColor.compositeOver(
                    colors.surfaceVariant.copy(alpha = 0.4f).compositeOver(colors.background)
                )
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(trackColor)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f), CircleShape)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    DailyChartMode.entries.forEachIndexed { index, mode ->
                        val isSel = chartMode == mode
                        val interactionSource = remember { MutableInteractionSource() }
                        val isPressed by interactionSource.collectIsPressedAsState()
                        LaunchedEffect(isPressed) {
                            if (isPressed) pressedIndex = index
                            else if (pressedIndex == index) pressedIndex = null
                        }
                        DisposableEffect(interactionSource) {
                            onDispose { if (pressedIndex == index) pressedIndex = null }
                        }
                        val spatialMotion = connectedSpatialMotion(index, pressedIndex, isPressed)
                        val buttonDensity = LocalDensity.current
                        var measuredButtonHeight by remember { mutableStateOf(28.dp) }
                        val shapeProgress by rememberCompletePressProgress(interactionSource)
                        val cornerRadius = androidx.compose.ui.unit.lerp(measuredButtonHeight / 2, 6.dp, shapeProgress)
                        val buttonShape = RoundedCornerShape(
                            topStart = if (index == 0) measuredButtonHeight / 2 else cornerRadius,
                            bottomStart = if (index == 0) measuredButtonHeight / 2 else cornerRadius,
                            topEnd = if (index == DailyChartMode.entries.lastIndex) measuredButtonHeight / 2 else cornerRadius,
                            bottomEnd = if (index == DailyChartMode.entries.lastIndex) measuredButtonHeight / 2 else cornerRadius
                        )
                        val colorMotion = rememberConnectedButtonColorMotion(
                            isSelected = isSel,
                            isPressed = isPressed,
                            inactiveContainerColor = Color.Transparent,
                            inactiveContentColor = colors.onSurfaceVariant,
                            backdropColor = trackBackdrop
                        )
                        Box(
                            modifier = Modifier
                                .testTag("SpendingTrendMode_${mode.name}")
                                .semantics { selected = isSel }
                                .onSizeChanged { size ->
                                    measuredButtonHeight = with(buttonDensity) { size.height.toDp() }
                                }
                                .then(spatialMotion)
                                .clip(buttonShape)
                                .background(colorMotion.containerColor)
                                .clickable(
                                    interactionSource = interactionSource,
                                    role = Role.RadioButton,
                                    indication = ripple(bounded = true, color = colorMotion.rippleColor)
                                ) {
                                    chartMode = mode
                                    haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                }
                                .then(colorMotion.contentModifier)
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = when (mode) {
                                    DailyChartMode.CUMULATIVE -> stringResource(R.string.chart_mode_cumulative)
                                    DailyChartMode.DAILY -> stringResource(R.string.chart_mode_daily)
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                color = colorMotion.contentColor
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Expense / Income flow switcher pill (M3E Connected Button Group)
            com.example.vibefinance.ui.components.ExpressiveConnectedButtonGroup(
                items = DailyTrendFlow.entries,
                selectedIndex = if (isIncome) 1 else 0,
                onItemSelected = { idx ->
                    val nextFlow = DailyTrendFlow.entries[idx]
                    if (flowMode != nextFlow) {
                        flowMode = nextFlow
                        selectedIndex = null
                        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                    }
                },
                itemModifierProvider = { idx -> Modifier.testTag("SpendingTrendFlow_${DailyTrendFlow.entries[idx].name}") },
                compact = true,
                modifier = Modifier.width(156.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)),
                activeContainerColor = if (isIncome) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                activeContentColor = if (isIncome) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onPrimary,
                inactiveContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh
            ) { flow ->
                stringResource(if (flow == DailyTrendFlow.INCOME) R.string.filter_income else R.string.filter_expense)
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Google Health M3E Hero Value Row (Big Bold Tabular Numeral + Selected Day Context)
            if (activeItem != null && activeDailyItem != null) {
                val displayAmount = if (chartMode == DailyChartMode.CUMULATIVE) activeItem.second else activeDailyItem.second
                val formattedDate = activeItem.first.format(
                    DateTimeFormatter.ofPattern("EEE, d MMM", androidx.compose.ui.platform.LocalConfiguration.current.locales[0])
                )
                val focusedIncomeCategory = activeIncomeDay?.topCategory
                    ?.takeIf { isIncome && isFocused && chartMode == DailyChartMode.DAILY && activeIncomeDay.total > 0.0 }
                    ?.let { getCategoryDisplayName(it) }
                val contextLabel = when {
                    focusedIncomeCategory != null -> "$focusedIncomeCategory · $formattedDate"
                    isFocused -> formattedDate
                    chartMode == DailyChartMode.CUMULATIVE -> "${stringResource(R.string.chart_mode_cumulative)} · $formattedDate"
                    else -> "${stringResource(R.string.date_today)} · $formattedDate"
                }
                val activeIsOver = !isIncome && dailyBudgetGoal > 0.0 && chartMode == DailyChartMode.DAILY && activeDailyItem.second > dailyBudgetGoal
                val contextColor by animateColorAsState(
                    targetValue = when {
                        isFocused && activeIsOver -> MaterialTheme.colorScheme.error
                        isFocused && isIncome -> MaterialTheme.colorScheme.tertiary
                        isFocused -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    animationSpec = if (motion == com.example.vibefinance.ui.preferences.MotionLevel.MINIMAL)
                        snap() else com.example.vibefinance.theme.VibeMotion.fastEffects(),
                    label = "trendHeroContextColor"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    com.example.vibefinance.ui.components.RollingNumberText(
                        modifier = Modifier.testTag("SpendingTrendSummaryValue"),
                        text = String.format(Locale.US, "HK$ %,.2f", displayAmount),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    AnimatedContent(
                        targetState = contextLabel,
                        transitionSpec = {
                            fadeIn(com.example.vibefinance.theme.VibeMotion.fastEffects()) togetherWith
                                fadeOut(com.example.vibefinance.theme.VibeMotion.fastEffects())
                        },
                        label = "trendHeroContextLabel"
                    ) { labelText ->
                        Text(
                            text = labelText,
                            style = MaterialTheme.typography.labelMedium,
                            color = contextColor,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Google Health M3E "Energy Burned" Pill-Capsule Bar Chart
            val goalValue = when {
                dailyBudgetGoal > 0.0 && chartMode == DailyChartMode.DAILY -> dailyBudgetGoal
                dailyBudgetGoal > 0.0 && chartMode == DailyChartMode.CUMULATIVE -> dailyBudgetGoal * 7.0
                chartMode == DailyChartMode.DAILY && avgDailySpending > 0.0 -> avgDailySpending
                else -> 0.0
            }
            val targetGoalRatio = if (goalValue > 0.0) (goalValue / maxSpending).toFloat().coerceIn(0.08f, 0.94f) else 0f
            val goalRatio by animateFloatAsState(
                targetValue = targetGoalRatio,
                animationSpec = chartMotionSpec,
                label = "spendingTrendGoalRatio"
            )
            val onTargetCount = remember(dailySeries, dailyBudgetGoal, avgDailySpending, isIncome) {
                if (isIncome) {
                    dailySeries.count { it.second > 0.0 }
                } else {
                    val threshold = if (dailyBudgetGoal > 0.0) dailyBudgetGoal else avgDailySpending
                    if (threshold <= 0.0) 0 else dailySeries.count { it.second <= threshold }
                }
            }
            val total7d = remember(dailySeries) { dailySeries.sumOf { it.second } }

            val targetBaseChartHeight = if (maxSpending <= 50.0 && dailyBudgetGoal <= 0.0) 96.dp else 136.dp
            val baseChartHeight by animateDpAsState(
                targetValue = targetBaseChartHeight,
                animationSpec = if (motion == com.example.vibefinance.ui.preferences.MotionLevel.MINIMAL)
                    snap() else com.example.vibefinance.theme.VibeMotion.defaultSpatial(),
                label = "spendingTrendBaseHeight"
            )
            val barTopHeadroom = 8.dp
            val chartHeight = baseChartHeight + extraBarHeight.coerceAtLeast(0.dp)
            val maxBarHeight = (chartHeight - barTopHeadroom).coerceAtLeast(48.dp)
            val chartColors = MaterialTheme.colorScheme
            val spotlightIdx = selectedIndex ?: lastFocusedSlot
            val activeIsOverGoal = !isIncome && dailyBudgetGoal > 0.0 && chartMode == DailyChartMode.DAILY &&
                (dailySeries.getOrNull(spotlightIdx)?.second ?: 0.0) > dailyBudgetGoal
            val spotlightColor by animateColorAsState(
                targetValue = when {
                    activeIsOverGoal -> chartColors.errorContainer.copy(alpha = 0.45f)
                    isIncome -> chartColors.tertiaryContainer.copy(alpha = 0.45f)
                    else -> chartColors.secondaryContainer.copy(alpha = 0.45f)
                },
                animationSpec = if (motion == com.example.vibefinance.ui.preferences.MotionLevel.MINIMAL)
                    snap() else com.example.vibefinance.theme.VibeMotion.fastEffects(),
                label = "columnSpotlightColor"
            )
            val spotlightAlpha = animateFloatAsState(
                targetValue = if (isFocused) 1f else 0f,
                animationSpec = if (motion == com.example.vibefinance.ui.preferences.MotionLevel.MINIMAL)
                    snap() else com.example.vibefinance.theme.VibeMotion.fastEffects(),
                label = "columnSpotlightAlpha"
            )
            val spotlightSlot = remember { androidx.compose.animation.core.Animatable(lastFocusedSlot.toFloat()) }
            LaunchedEffect(selectedIndex) {
                val idx = selectedIndex ?: return@LaunchedEffect
                if (spotlightAlpha.value < 0.05f || motion == com.example.vibefinance.ui.preferences.MotionLevel.MINIMAL) {
                    spotlightSlot.snapTo(idx.toFloat())
                } else {
                    spotlightSlot.animateTo(idx.toFloat(), com.example.vibefinance.theme.VibeMotion.fastSpatial())
                }
            }

            // Unified interactive column container so the soft tonal spotlight wraps BOTH the bar AND weekday pill!
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val columnSlotWidth = maxWidth / 7
                Box(
                    modifier = Modifier
                        .offset(x = columnSlotWidth * spotlightSlot.value)
                        .width(columnSlotWidth)
                        .height(chartHeight + 52.dp)
                        .graphicsLayer { alpha = spotlightAlpha.value }
                        .clip(RoundedCornerShape(16.dp))
                        .background(spotlightColor)
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 8.dp)
                ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(chartHeight)
                        .testTag("SpendingTrendCanvas")
                    .pointerInput(activeDataset) {
                        detectTapGestures(
                            onTap = { offset ->
                                val idx = ((offset.x / size.width.coerceAtLeast(1)) * 7f).toInt().coerceIn(0, 6)
                                selectedIndex = if (selectedIndex == idx) null else idx
                            }
                        )
                    }
                    .pointerInput(activeDataset) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                isDragging = true
                                selectedIndex = ((offset.x / size.width.coerceAtLeast(1)) * 7f).toInt().coerceIn(0, 6)
                            },
                            onDragEnd = { isDragging = false },
                            onDragCancel = { isDragging = false },
                            onDrag = { change, _ ->
                                selectedIndex = ((change.position.x / size.width.coerceAtLeast(1)) * 7f).toInt().coerceIn(0, 6)
                            }
                        )
                    }
            ) {
                val colors = MaterialTheme.colorScheme
                val goalLineColor = colors.outlineVariant
                val barSlotWidth = maxWidth / 7
                val capsuleWidth = (barSlotWidth - 8.dp).coerceIn(22.dp, 44.dp)

                // Subtle horizontal goal/average line spanning across all 7 capsules (behind badges)
                if (goalRatio > 0.001f) {
                    val density = LocalDensity.current
                    val maxBarHeightPx = with(density) { maxBarHeight.toPx() }
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val lineY = (size.height - maxBarHeightPx * goalRatio).coerceIn(0f, size.height)
                        drawLine(
                            color = goalLineColor.copy(alpha = goalLineColor.alpha * goalLineAlpha),
                            start = Offset(0f, lineY),
                            end = Offset(size.width, lineY),
                            strokeWidth = 1.5.dp.toPx()
                        )
                    }
                }

                // 7 ultra-rounded vertical pill capsules with staggered entrance & expressive selection
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.Bottom
                ) {
                    activeDataset.forEachIndexed { idx, (date, amount) ->
                        val dailyAmount = dailySeries.getOrNull(idx)?.second ?: 0.0
                        val nonDailyAmount = if (!isIncome && chartMode == DailyChartMode.DAILY) spendingDays.getOrNull(idx)?.nonDaily ?: 0.0 else 0.0
                        val isToday = date == today
                        val isSelected = selectedIndex == idx
                        val ratio = pointRatios[idx].value.coerceIn(0f, 1f)
                        val nonDailyRatio = nonDailyRatios[idx].value.coerceIn(0f, 1f)
                        val threshold = if (dailyBudgetGoal > 0.0) dailyBudgetGoal else avgDailySpending
                        val isOverGoal = !isIncome && dailyBudgetGoal > 0.0 && chartMode == DailyChartMode.DAILY && dailyAmount > dailyBudgetGoal
                        val showSeal = if (isIncome) {
                            dailyAmount > 0.0
                        } else {
                            threshold > 0.0 && !isOverGoal && (
                                (chartMode == DailyChartMode.DAILY && dailyAmount <= threshold) ||
                                    (chartMode == DailyChartMode.CUMULATIVE && amount <= threshold * 7.0)
                                ) && !(isToday && dailyAmount == 0.0 && dailyBudgetGoal == 0.0)
                        }
                        val shouldDisplaySeal = if (isIncome) showSeal else (showSeal && dailyBudgetGoal > 0.0) || (showSeal && idx < 6 && dailyAmount > 0.0)

                        // Strict Material 3 semantic color roles (zero ad-hoc lerp/hex):
                        // Expense -> primary/primaryContainer (+ error when over budget)
                        // Income -> tertiary/tertiaryContainer
                        val accentFill = if (isIncome) colors.tertiary else colors.primary
                        val accentContainer = if (isIncome) colors.tertiaryContainer else colors.primaryContainer
                        val onAccentFill = if (isIncome) colors.onTertiary else colors.onPrimary
                        val targetBarColor = when {
                            isOverGoal && isSelected -> colors.error
                            isOverGoal -> colors.errorContainer
                            isSelected -> accentFill
                            isToday && !isFocused && (amount > 0.0 || !isIncome) -> accentFill
                            amount <= 0.0 && nonDailyAmount <= 0.0 -> colors.surfaceContainerHighest
                            else -> accentContainer
                        }
                        val barIsEmphasized = (isSelected || (isToday && !isFocused && (amount > 0.0 || !isIncome))) && !isOverGoal
                        val animatedBarColor by animateColorAsState(
                            targetValue = targetBarColor,
                            animationSpec = if (motion == com.example.vibefinance.ui.preferences.MotionLevel.MINIMAL)
                                snap() else com.example.vibefinance.theme.VibeMotion.fastEffects(),
                            label = "barColor_$idx"
                        )
                        val entered = barEntered.getOrElse(idx) { true }
                        val entranceScaleY by animateFloatAsState(
                            targetValue = if (entered) 1f else 0f,
                            animationSpec = when (motion) {
                                com.example.vibefinance.ui.preferences.MotionLevel.FULL ->
                                    com.example.vibefinance.theme.VibeMotion.slowSpatial()
                                com.example.vibefinance.ui.preferences.MotionLevel.REDUCED ->
                                    com.example.vibefinance.theme.VibeMotion.slowEffects()
                                com.example.vibefinance.ui.preferences.MotionLevel.MINIMAL -> snap()
                            },
                            label = "barEntranceY_$idx"
                        )
                        val selectionScaleX by animateFloatAsState(
                            targetValue = if (isSelected) (if (isDragging) 1.12f else 1.07f) else 1f,
                            animationSpec = if (motion == com.example.vibefinance.ui.preferences.MotionLevel.MINIMAL)
                                snap() else com.example.vibefinance.theme.VibeMotion.fastSpatial(),
                            label = "barSelectX_$idx"
                        )
                        val selectionScaleY by animateFloatAsState(
                            targetValue = if (isSelected) (if (isDragging) 1.05f else 1.03f) else 1f,
                            animationSpec = if (motion == com.example.vibefinance.ui.preferences.MotionLevel.MINIMAL)
                                snap() else com.example.vibefinance.theme.VibeMotion.fastSpatial(),
                            label = "barSelectY_$idx"
                        )
                        val barAlpha by animateFloatAsState(
                            targetValue = if (!isFocused || isSelected) 1f else 0.38f,
                            animationSpec = if (motion == com.example.vibefinance.ui.preferences.MotionLevel.MINIMAL)
                                snap() else com.example.vibefinance.theme.VibeMotion.fastEffects(),
                            label = "barAlpha_$idx"
                        )
                        val sealVisibility by animateFloatAsState(
                            targetValue = if (entered && shouldDisplaySeal) 1f else 0f,
                            animationSpec = when (motion) {
                                com.example.vibefinance.ui.preferences.MotionLevel.FULL ->
                                    com.example.vibefinance.theme.VibeMotion.defaultSpatial()
                                com.example.vibefinance.ui.preferences.MotionLevel.REDUCED ->
                                    com.example.vibefinance.theme.VibeMotion.slowEffects()
                                com.example.vibefinance.ui.preferences.MotionLevel.MINIMAL -> snap()
                            },
                            label = "sealVis_$idx"
                        )
                        val sealScale by animateFloatAsState(
                            targetValue = if (!entered) 0f else if (isSelected) 1.14f else 1f,
                            animationSpec = when (motion) {
                                com.example.vibefinance.ui.preferences.MotionLevel.FULL ->
                                    com.example.vibefinance.theme.VibeMotion.defaultSpatial()
                                com.example.vibefinance.ui.preferences.MotionLevel.REDUCED ->
                                    com.example.vibefinance.theme.VibeMotion.slowEffects()
                                com.example.vibefinance.ui.preferences.MotionLevel.MINIMAL -> snap()
                            },
                            label = "sealScale_$idx"
                        )
                        val sealMorphProgress by animateFloatAsState(
                            targetValue = if (isSelected) 1f else 0f,
                            animationSpec = if (motion == com.example.vibefinance.ui.preferences.MotionLevel.MINIMAL)
                                snap() else com.example.vibefinance.theme.VibeMotion.fastSpatial(),
                            label = "sealMorph_$idx"
                        )
                        val sealRotation by animateFloatAsState(
                            targetValue = if (isSelected) 15f else 0f,
                            animationSpec = if (motion == com.example.vibefinance.ui.preferences.MotionLevel.MINIMAL)
                                snap() else com.example.vibefinance.theme.VibeMotion.fastSpatial(),
                            label = "sealRot_$idx"
                        )
                        val sealBg by animateColorAsState(
                            targetValue = if (barIsEmphasized) onAccentFill else accentFill,
                            animationSpec = if (motion == com.example.vibefinance.ui.preferences.MotionLevel.MINIMAL)
                                snap() else com.example.vibefinance.theme.VibeMotion.fastEffects(),
                            label = "sealBg_$idx"
                        )
                        val sealFg by animateColorAsState(
                            targetValue = if (barIsEmphasized) accentFill else onAccentFill,
                            animationSpec = if (motion == com.example.vibefinance.ui.preferences.MotionLevel.MINIMAL)
                                snap() else com.example.vibefinance.theme.VibeMotion.fastEffects(),
                            label = "sealFg_$idx"
                        )

                        val minBarHeight = if (shouldDisplaySeal) 38.dp else 26.dp
                        val totalRatio = (ratio + nonDailyRatio).coerceIn(0f, 1f)
                        val targetCapsuleHeight = maxOf(minBarHeight, maxBarHeight * totalRatio)
                        val sealSize = (capsuleWidth - 6.dp).coerceIn(18.dp, 28.dp)

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .zIndex(if (isSelected) 1f else 0f),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            // Full-height subtle pill track (Google Health M3E style) so zero/low-spend days stay structured
                            Box(
                                modifier = Modifier
                                    .width(capsuleWidth)
                                    .height(maxBarHeight)
                                    .graphicsLayer { scaleX = selectionScaleX }
                                    .clip(RoundedCornerShape(percent = 50))
                                    .background(colors.surfaceContainerHighest)
                            )
                            // Active filled capsule rising from bottom with staggered spring entrance & selection pop
                            Box(
                                modifier = Modifier
                                    .width(capsuleWidth)
                                    .height(targetCapsuleHeight)
                                    .graphicsLayer {
                                        alpha = barAlpha * entranceScaleY.coerceIn(0f, 1f)
                                        scaleX = selectionScaleX
                                        val effectiveEntranceScale =
                                            if (motion == com.example.vibefinance.ui.preferences.MotionLevel.FULL) entranceScaleY else 1f
                                        scaleY = (effectiveEntranceScale * selectionScaleY).coerceAtLeast(0.01f)
                                        transformOrigin = TransformOrigin(0.5f, 1f)
                                    }
                                    .clip(RoundedCornerShape(percent = 50))
                                    .background(animatedBarColor)
                            ) {
                                // Smooth non-daily top cap inside DAILY mode pill
                                val nonDailyFrac = (nonDailyRatio / (ratio + nonDailyRatio).coerceAtLeast(0.0001f)).coerceIn(0f, 1f)
                                if (nonDailyFrac > 0.002f && dailyDetailAlpha.value > 0.01f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .fillMaxHeight(nonDailyFrac)
                                            .align(Alignment.TopCenter)
                                            .graphicsLayer { alpha = dailyDetailAlpha.value }
                                            .background(colors.tertiaryContainer)
                                    )
                                }
                            }
                            // Unclipped scalloped/sunny checkmark seal riding smoothly at the top of the capsule
                            if (sealVisibility > 0.01f) {
                                val sealShape = scallopToSunnyShape(sealMorphProgress)
                                Box(
                                    modifier = Modifier
                                        .width(capsuleWidth)
                                        .height(targetCapsuleHeight)
                                        .graphicsLayer {
                                            val topPadPx = 4.dp.toPx()
                                            val sealPx = sealSize.toPx()
                                            val rawOffset = (1f - entranceScaleY * selectionScaleY) * size.height
                                            translationY = rawOffset.coerceAtMost(
                                                (size.height - sealPx - topPadPx * 2f).coerceAtLeast(0f)
                                            )
                                        },
                                    contentAlignment = Alignment.TopCenter
                                ) {
                                    Surface(
                                        shape = sealShape,
                                        color = sealBg,
                                        modifier = Modifier
                                            .padding(top = 4.dp)
                                            .size(sealSize)
                                            .graphicsLayer {
                                                alpha = sealVisibility.coerceIn(0f, 1f) * entranceScaleY.coerceIn(0f, 1f)
                                                scaleX = sealScale * sealVisibility
                                                scaleY = sealScale * sealVisibility
                                                rotationZ = sealRotation
                                            }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = sealFg,
                                                modifier = Modifier
                                                    .size(sealSize * 0.56f)
                                                    .graphicsLayer { rotationZ = -sealRotation }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // X-Axis Labels (Circular highlighted badge on Today / Selected day, matching Google Health)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                last7Days.forEachIndexed { idx, date ->
                    val dayAbbrev = date.format(
                        DateTimeFormatter.ofPattern("E", androidx.compose.ui.platform.LocalConfiguration.current.locales[0])
                    ).take(2)
                    val isSelected = selectedIndex == idx
                    val isToday = date == today

                    val pillBg by animateColorAsState(
                        targetValue = when {
                            isSelected -> MaterialTheme.colorScheme.inverseSurface
                            isToday -> MaterialTheme.colorScheme.secondaryContainer
                            else -> Color.Transparent
                        },
                        animationSpec = tween(180),
                        label = "dayPillBg_$idx"
                    )
                    val labelColor by animateColorAsState(
                        targetValue = when {
                            isSelected -> MaterialTheme.colorScheme.inverseOnSurface
                            isToday -> MaterialTheme.colorScheme.onSecondaryContainer
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        animationSpec = tween(180),
                        label = "labelColor_$idx"
                    )

                    val labelScale by animateFloatAsState(
                        targetValue = if (isSelected) 1.08f else 1.0f,
                        animationSpec = if (motion == com.example.vibefinance.ui.preferences.MotionLevel.MINIMAL)
                            snap() else com.example.vibefinance.theme.VibeMotion.fastSpatial(),
                        label = "dayPillScale_$idx"
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                selectedIndex = if (selectedIndex == idx) null else idx
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .height(26.dp)
                                .widthIn(min = 28.dp)
                                .graphicsLayer {
                                    scaleX = labelScale
                                    scaleY = labelScale
                                }
                                .clip(CircleShape)
                                .background(pillBg)
                                .padding(horizontal = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = dayAbbrev,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                color = labelColor,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Bottom M3E Status Pill Row (mirrors Google Health's "301 cal left" / "Goal met" pill)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isIncome) {
                    val hasIncomeDays = onTargetCount > 0
                    Surface(
                        shape = CircleShape,
                        color = if (hasIncomeDays) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = stringResource(R.string.trend_income_days_count, onTargetCount, 7),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (hasIncomeDays) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                        Text(
                            text = stringResource(R.string.trend_income_total_7d_pill, String.format(Locale.US, "$%,.0f", total7d)),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                        Text(
                            text = stringResource(R.string.trend_income_daily_avg_pill, String.format(Locale.US, "$%,.0f", avgDailySpending)),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                } else {
                    val statusBg = if (dailyBudgetGoal > 0.0 && onTargetCount >= 5) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                    val statusFg = if (dailyBudgetGoal > 0.0 && onTargetCount >= 5) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    val statusLabel = if (dailyBudgetGoal > 0.0) {
                        stringResource(R.string.trend_within_budget_count, onTargetCount, 7)
                    } else {
                        stringResource(R.string.trend_daily_avg_pill, String.format(Locale.US, "$%,.0f", avgDailySpending))
                    }
                    Surface(shape = CircleShape, color = statusBg) {
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = statusFg,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                        Text(
                            text = stringResource(R.string.trend_total_7d_pill, String.format(Locale.US, "$%,.0f", total7d)),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    val nonDailySelected = spendingDays.getOrNull(activeIndex)?.nonDaily ?: 0.0
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (nonDailySelected > 0.0) 1f else 0.7f)
                    ) {
                        Text(
                            text = stringResource(R.string.non_daily_expense_badge) + ": " +
                                String.format(Locale.US, "$%,.2f", nonDailySelected),
                            modifier = Modifier
                                .testTag("SpendingTrendNonDailyValue")
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
