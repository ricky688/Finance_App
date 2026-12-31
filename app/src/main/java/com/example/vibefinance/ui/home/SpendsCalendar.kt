package com.example.vibefinance.ui.home

import com.example.vibefinance.ui.common.EntranceEffect

import com.example.vibefinance.ui.common.motionItem
import com.example.vibefinance.ui.common.MotionSwap
import com.example.vibefinance.ui.common.expressiveCardClickable
import com.example.vibefinance.ui.common.rememberExpressiveCardPress

import com.example.vibefinance.ui.components.AppModalBottomSheet
import com.example.vibefinance.ui.components.rememberSheetDismissAction

import com.example.vibefinance.ui.components.rememberCompletePressProgress
import com.example.vibefinance.ui.components.connectedSpatialMotion
import com.example.vibefinance.ui.components.completePressShape
import com.example.vibefinance.ui.components.AppButton
import com.example.vibefinance.ui.components.AppTextButton
import com.example.vibefinance.theme.MotionTokens
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.ui.unit.IntOffset

import com.example.vibefinance.R
import androidx.compose.ui.res.stringResource
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.Spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import com.example.vibefinance.ui.preferences.PrivacyText as Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import com.example.vibefinance.util.rememberVibeHapticFeedback
import androidx.compose.ui.platform.LocalView
import android.view.SoundEffectConstants
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.vibefinance.data.entity.TransactionEntity
import com.example.vibefinance.ui.FinanceUiState
import com.example.vibefinance.ui.components.rememberConnectedButtonColorMotion
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.pow

enum class CalendarDisplayMode {
    HEATMAP,
    CALENDAR,
    MAP
}

@Composable
fun ExpressiveDualViewSwitcher(
    currentMode: CalendarDisplayMode,
    onModeSelected: (CalendarDisplayMode) -> Unit,
    modifier: Modifier = Modifier,
    includeHeatmap: Boolean = true,
    includeMap: Boolean = false
) {
    val modes = remember(includeHeatmap, includeMap) {
        CalendarDisplayMode.entries.filter { mode ->
            when (mode) {
                CalendarDisplayMode.HEATMAP -> includeHeatmap
                CalendarDisplayMode.CALENDAR -> true
                CalendarDisplayMode.MAP -> includeMap
            }
        }
    }
    val selectedIndex = modes.indexOf(currentMode).coerceAtLeast(0)
    var pressedIndex by remember { mutableStateOf<Int?>(null) }
    val haptic = rememberVibeHapticFeedback()
    val view = LocalView.current
    val colors = MaterialTheme.colorScheme
    val trackColor = colors.surfaceContainerHighest.copy(alpha = 0.35f)
    val trackBackdrop = trackColor.compositeOver(blendColors(colors.surface, colors.surfaceVariant, 0.3f))

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = trackColor,
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
        ),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            modes.forEachIndexed { index, mode ->
                val isSelected = index == selectedIndex
                val interactionSource = remember { MutableInteractionSource() }
                val isPressed = interactionSource.collectIsPressedAsState()
                LaunchedEffect(isPressed.value) {
                    if (isPressed.value) pressedIndex = index
                    else if (pressedIndex == index) pressedIndex = null
                }
                DisposableEffect(interactionSource) {
                    onDispose { if (pressedIndex == index) pressedIndex = null }
                }
                val spatialMotion = connectedSpatialMotion(index, pressedIndex, isPressed.value)
                val shapeProgress by rememberCompletePressProgress(interactionSource)

                // Material 3 Expressive Connected Button Geometry:
                // Outer corners retain 18.dp rounding; inner adjacent corners are 4.dp when unselected.
                // When selected, inner corners smoothly expand to 18.dp for a distinct expressive pill!
                // Press only morphs the joining corners; the group's outer ends stay rounded.
                val restingTopStart = if (isSelected) 18.dp else (if (index == 0) 18.dp else 4.dp)
                val restingBottomStart = if (isSelected) 18.dp else (if (index == 0) 18.dp else 4.dp)
                val restingTopEnd = if (isSelected) 18.dp else (if (index == modes.size - 1) 18.dp else 4.dp)
                val restingBottomEnd = if (isSelected) 18.dp else (if (index == modes.size - 1) 18.dp else 4.dp)

                val pressedCorner = 6.dp

                val topStart by animateDpAsState(
                    targetValue = restingTopStart,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "switcherTopStart_$index"
                )
                val bottomStart by animateDpAsState(
                    targetValue = restingBottomStart,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "switcherBottomStart_$index"
                )
                val topEnd by animateDpAsState(
                    targetValue = restingTopEnd,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "switcherTopEnd_$index"
                )
                val bottomEnd by animateDpAsState(
                    targetValue = restingBottomEnd,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "switcherBottomEnd_$index"
                )

                val buttonShape = completePressShape(
                    RoundedCornerShape(
                        topStart = topStart, bottomStart = bottomStart,
                        topEnd = topEnd, bottomEnd = bottomEnd
                    ),
                    RoundedCornerShape(
                        topStart = if (index == 0) topStart else pressedCorner,
                        bottomStart = if (index == 0) bottomStart else pressedCorner,
                        topEnd = if (index == modes.lastIndex) topEnd else pressedCorner,
                        bottomEnd = if (index == modes.lastIndex) bottomEnd else pressedCorner
                    ),
                    shapeProgress
                )

                val colorMotion = rememberConnectedButtonColorMotion(
                    isSelected = isSelected,
                    isPressed = isPressed.value,
                    inactiveContainerColor = Color.Transparent,
                    inactiveContentColor = colors.onSurfaceVariant,
                    backdropColor = trackBackdrop
                )

                Surface(
                    color = colorMotion.containerColor,
                    contentColor = colorMotion.contentColor,
                    shape = buttonShape,
                    modifier = Modifier
                        .then(spatialMotion)
                        .clip(buttonShape)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = ripple(bounded = true, color = colorMotion.rippleColor),
                            onClick = {
                                if (!isSelected) {
                                    view.playSoundEffect(SoundEffectConstants.CLICK)
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onModeSelected(mode)
                                }
                            }
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .then(colorMotion.contentModifier)
                            .padding(horizontal = 6.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        AnimatedVisibility(
                            visible = isSelected,
                            enter = fadeIn(animationSpec = MotionTokens.standardEnter()) +
                                    expandHorizontally(animationSpec = MotionTokens.emphasizedEnter()),
                            exit = fadeOut(animationSpec = MotionTokens.standardExit()) +
                                    shrinkHorizontally(animationSpec = MotionTokens.emphasizedExit())
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(13.dp),
                                    tint = colorMotion.contentColor
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                            }
                        }

                        Icon(
                            imageVector = when (mode) {
                                CalendarDisplayMode.HEATMAP -> Icons.Default.GridView
                                CalendarDisplayMode.CALENDAR -> Icons.Default.CalendarMonth
                                CalendarDisplayMode.MAP -> Icons.Default.Map
                            },
                            contentDescription = null,
                            tint = colorMotion.contentColor,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = stringResource(when (mode) {
                                CalendarDisplayMode.HEATMAP -> R.string.loc_habit
                                CalendarDisplayMode.CALENDAR -> R.string.loc_month
                                CalendarDisplayMode.MAP -> R.string.spending_map_tab
                            }),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = colorMotion.contentColor,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

private val CELL_SIZE = 48.dp

private fun blendColors(colorA: Color, colorB: Color, angle: Float = 0.5f): Color {
    val colorAPart = (1f - angle) * 2f
    val colorBPart = angle * 2f
    return Color(
        red = ((colorA.red * colorAPart + colorB.red * colorBPart) / 2f).coerceIn(0f, 1f),
        green = ((colorA.green * colorAPart + colorB.green * colorBPart) / 2f).coerceIn(0f, 1f),
        blue = ((colorA.blue * colorAPart + colorB.blue * colorBPart) / 2f).coerceIn(0f, 1f),
    )
}

private data class CalendarHarmonizedColorPalette(
    val main: Color,
    val onMain: Color,
    val container: Color,
    val onContainer: Color
)

private fun combineColorsList(colors: List<Color>, angle: Float = 0.5f): Color {
    val approximateIndex = (colors.size - 1) * angle
    val floorIdx = kotlin.math.floor(approximateIndex).toInt()
    val ceilIdx = kotlin.math.ceil(approximateIndex).toInt()
    val colorA = colors[floorIdx]
    val colorB = colors[ceilIdx]
    return blendColors(colorA, colorB, approximateIndex - floorIdx)
}

private fun getHarmonizedPalette(
    color: Color,
    primaryColor: Color,
    isDarkTheme: Boolean
): CalendarHarmonizedColorPalette {
    val harmonized = blendColors(color, primaryColor, 0.15f)
    return if (isDarkTheme) {
        CalendarHarmonizedColorPalette(
            main = harmonized,
            onMain = blendColors(harmonized, Color.White, 0.8f),
            container = blendColors(harmonized, Color.Black, 0.7f),
            onContainer = blendColors(harmonized, Color.White, 0.75f)
        )
    } else {
        CalendarHarmonizedColorPalette(
            main = harmonized,
            onMain = blendColors(harmonized, Color.Black, 0.6f),
            container = blendColors(harmonized, Color.White, 0.85f),
            onContainer = blendColors(harmonized, Color.Black, 0.55f)
        )
    }
}

private fun verticalGridMeasurePolicy(columns: Int) = MeasurePolicy { measurables, constraints ->
    val cellWidth = constraints.maxWidth / columns

    val cells = mutableListOf<Int>()
    var cellsCount = 0

    val placeables = measurables.mapIndexed { index, it ->
        val span = if (it.layoutId == "fullWidth") columns else 1
        cells.add(span)
        cellsCount += span

        it.measure(
            constraints.copy(
                minWidth = 0,
                maxWidth = cellWidth * span,
                minHeight = 0,
                maxHeight = constraints.maxHeight
            )
        )
    }

    layout(
        constraints.maxWidth,
        (cellsCount + columns - 1) / columns * CELL_SIZE.roundToPx(),
    ) {
        var cellsOffset = 0

        placeables.forEachIndexed { index, it ->
            val cellIndex = cellsOffset
            val span = cells[index]
            cellsOffset += span
            it.place(
                cellWidth * (cellIndex % columns),
                CELL_SIZE.roundToPx() * (cellIndex / columns),
                0f
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SpendsCalendar(
    state: FinanceUiState,
    modifier: Modifier = Modifier,
    onPayCard: (Long) -> Unit = {},
    onIntent: (com.example.vibefinance.ui.FinanceIntent) -> Unit = {},
) {
    val budgetInfo = state.budgetInfo?.takeIf {
        it.startDate > 0L && it.endDate >= it.startDate && it.totalMonthlyBudget > 0.0
    }
    val clockTick = com.example.vibefinance.ui.accounts.rememberFinancialNow()
    val now = remember(state.transactions, clockTick) { System.currentTimeMillis() }
    val calculator = remember(now) { com.example.vibefinance.util.CreditCardCycleCalculator() }
    val today = calculator.today
    val startLocal = budgetInfo?.startDate?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate() } ?: today.withDayOfMonth(1)
    val endLocal = budgetInfo?.endDate?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate() } ?: today.withDayOfMonth(today.lengthOfMonth())
    val cardAccounts = state.accounts.filter { it.type == com.example.vibefinance.data.entity.AccountType.CC }
    val context = androidx.compose.ui.platform.LocalContext.current
    val calendarView = LocalView.current
    LaunchedEffect(context) {
        com.example.vibefinance.data.calendar.CalendarLinkStore.initialize(context)
    }
    val calendarLinkSnapshot by com.example.vibefinance.data.calendar.CalendarLinkStore.snapshot.collectAsState()
    var calendarCashflowByDate by remember {
        mutableStateOf<Map<LocalDate, List<com.example.vibefinance.data.calendar.PendingCalendarCashflowItem>>>(emptyMap())
    }
    LaunchedEffect(calendarLinkSnapshot, startLocal, endLocal) {
        if (!calendarLinkSnapshot.enabled || calendarLinkSnapshot.rules.isEmpty()) {
            calendarCashflowByDate = emptyMap()
            return@LaunchedEffect
        }
        val source = com.example.vibefinance.data.calendar.AndroidCalendarEventDataSource(context)
        if (!source.hasReadPermission()) {
            calendarCashflowByDate = emptyMap()
            return@LaunchedEffect
        }
        val zone = ZoneId.systemDefault()
        val windowStart = startLocal.minusDays(7).atStartOfDay(zone).toInstant().toEpochMilli()
        val windowEnd = endLocal.plusMonths(2).atStartOfDay(zone).toInstant().toEpochMilli()
        val instances = source.queryInstances(calendarLinkSnapshot.selectedCalendarIds, windowStart, windowEnd)
        val matched = com.example.vibefinance.util.CalendarCashflowMatcher.buildItems(
            rules = calendarLinkSnapshot.rules.filter { it.calendarId in calendarLinkSnapshot.selectedCalendarIds },
            instances = instances,
            resolutions = calendarLinkSnapshot.resolutions,
            nowMillis = System.currentTimeMillis(),
        )
        calendarCashflowByDate = matched.groupBy { item ->
            Instant.ofEpochMilli(item.beginMillis).atZone(zone).toLocalDate()
        }
    }
    val months = remember(startLocal, endLocal) {
        val list = mutableListOf<YearMonth>()
        var curr = YearMonth.from(startLocal)
        val endLimit = YearMonth.from(endLocal)
        while (!curr.isAfter(endLimit)) {
            list.add(curr)
            curr = curr.plusMonths(1)
        }
        list
    }

    val dailyBudget = budgetInfo?.dailyAllowance ?: 0.0

    val daySpending = remember(state.transactions, startLocal, endLocal) {
        val map = mutableMapOf<LocalDate, Double>()
        val budgetAmounts = com.example.vibefinance.util.Reimbursements.effectiveBudgetAmounts(state.transactions)
        state.transactions.forEach { tx ->
            if (tx.toAccountId == null && !tx.isExcludedFromDailyBudget && !tx.isBalanceAdjustment && (tx.amount > 0 || tx.isReimbursement)) {
                val date = Instant.ofEpochMilli(tx.timestamp).atZone(ZoneId.systemDefault()).toLocalDate()
                if (!date.isBefore(startLocal) && !date.isAfter(endLocal)) {
                    map[date] = (map[date] ?: 0.0) + (budgetAmounts[tx] ?: tx.amount)
                }
            }
        }
        map.mapValues { (_, v) -> v.coerceAtLeast(0.0) }
    }

    val hasMap = LocalPeriodSpendingMap.current != null
    var displayMode by androidx.compose.runtime.saveable.rememberSaveable(budgetInfo != null) { mutableStateOf(if (budgetInfo == null) CalendarDisplayMode.CALENDAR else CalendarDisplayMode.HEATMAP) }
    val localDateSaver = remember {
        androidx.compose.runtime.saveable.Saver<LocalDate?, String>(
            save = { it?.toString().orEmpty() },
            restore = { it.takeIf(String::isNotBlank)?.let(LocalDate::parse) }
        )
    }
    var selectedDate by androidx.compose.runtime.saveable.rememberSaveable(stateSaver = localDateSaver) { mutableStateOf<LocalDate?>(null) }
    var showDetailSheet by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val cardBg = blendColors(
        MaterialTheme.colorScheme.surface,
        MaterialTheme.colorScheme.surfaceVariant,
        0.3f
    )

    val pressState = rememberExpressiveCardPress()
    val cardShape = pressState.shape

    Card(
        colors = CardDefaults.cardColors(
            containerColor = cardBg
        ),
        shape = cardShape,
        modifier = modifier
            .fillMaxWidth()
            .expressiveCardClickable(pressState, hoverEnabled = false) {}
            .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f), cardShape)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Header: Title & Expressive Dual-View Switcher
            val screenWidthDp = LocalConfiguration.current.screenWidthDp
            val titleFontSize = if (screenWidthDp < 380) 13.sp else 14.5.sp

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = when (displayMode) {
                            CalendarDisplayMode.HEATMAP -> Icons.Default.GridView
                            CalendarDisplayMode.CALENDAR -> Icons.Default.CalendarToday
                            CalendarDisplayMode.MAP -> Icons.Default.Map
                        },
                        tint = MaterialTheme.colorScheme.primary,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(if (displayMode == CalendarDisplayMode.CALENDAR && !hasMap)
                            R.string.loc_spending_calendar else R.string.loc_financial_rhythm),
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = titleFontSize),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                // Expressive Dual-View Switcher Connected Button Group
                if (budgetInfo != null && !hasMap) ExpressiveDualViewSwitcher(
                    currentMode = displayMode,
                    onModeSelected = { displayMode = it }
                )
            }

            if (hasMap) {
                Spacer(Modifier.height(8.dp))
                ExpressiveDualViewSwitcher(
                    currentMode = displayMode,
                    onModeSelected = { displayMode = it },
                    includeHeatmap = budgetInfo != null,
                    includeMap = true
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            @OptIn(ExperimentalMaterial3ExpressiveApi::class)
            val effectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()

            val motion = com.example.vibefinance.ui.preferences.LocalExperience.current.motion
            AnimatedContent(
                targetState = displayMode,
                transitionSpec = {
                    val spatial = com.example.vibefinance.theme.VibeMotion.defaultSpatial<androidx.compose.ui.unit.IntOffset>()
                    if (motion == com.example.vibefinance.ui.preferences.MotionLevel.MINIMAL) {
                        androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None
                    } else if (motion == com.example.vibefinance.ui.preferences.MotionLevel.REDUCED) {
                        fadeIn(effectsSpec) togetherWith fadeOut(effectsSpec)
                    } else if (targetState.ordinal > initialState.ordinal) {
                        (slideInHorizontally(animationSpec = spatial) { width -> width / 3 } + fadeIn(animationSpec = effectsSpec))
                            .togetherWith(slideOutHorizontally(animationSpec = spatial) { width -> -width / 3 } + fadeOut(animationSpec = effectsSpec))
                    } else {
                        (slideInHorizontally(animationSpec = spatial) { width -> -width / 3 } + fadeIn(animationSpec = effectsSpec))
                            .togetherWith(slideOutHorizontally(animationSpec = spatial) { width -> width / 3 } + fadeOut(animationSpec = effectsSpec))
                    }
                },
                label = "dualViewModeTransition"
            ) { mode ->
                when (mode) {
                    CalendarDisplayMode.HEATMAP -> {
                        M3ExpressiveHeatmap(
                            transactions = state.transactions,
                            dailyBudget = dailyBudget,
                            selectedDate = selectedDate,
                            onDateSelected = { selectedDate = it },
                            onViewTransactionsForDate = { date ->
                                selectedDate = date
                                showDetailSheet = true
                            }
                        )
                    }
                    CalendarDisplayMode.MAP -> PeriodSpendingMapPreview(
                        transactions = state.transactions, start = startLocal, end = endLocal, now = now
                    )
                    CalendarDisplayMode.CALENDAR -> {
                        val primaryColor = MaterialTheme.colorScheme.primary
                        val healthyPalette = getHarmonizedPalette(Color(0xFF40AC02), primaryColor, isDark)
                        val moderatePalette = getHarmonizedPalette(Color(0xFFFABC20), primaryColor, isDark)
                        val overLimitPalette = getHarmonizedPalette(Color(0xFFC70909), primaryColor, isDark)
                        val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]

                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            val showDualMonths = maxWidth >= 560.dp
                            val upcomingMonth = remember(months) { months.lastOrNull()?.plusMonths(1) }
                            val displayMonths = remember(months, showDualMonths, upcomingMonth) {
                                if (showDualMonths && months.size % 2 == 1 && upcomingMonth != null) {
                                    months + upcomingMonth
                                } else {
                                    months
                                }
                            }

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                // Budget comparisons are omitted when no budget is configured.
                                if (budgetInfo != null) Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .widthIn(max = 520.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.4f))
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    LegendChip(color = healthyPalette.main, label = stringResource(R.string.loc_healthy))
                                    LegendChip(color = moderatePalette.main, label = stringResource(R.string.loc_moderate))
                                    LegendChip(color = overLimitPalette.main, label = stringResource(R.string.loc_over_limit))
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                val rows = remember(displayMonths, showDualMonths) {
                                    if (showDualMonths) displayMonths.chunked(2) else displayMonths.map { listOf(it) }
                                }
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    rows.forEach { rowMonths ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .then(
                                                    if (rowMonths.size == 2) Modifier.testTag("CalendarDualMonthRow")
                                                    else Modifier
                                                ),
                                            horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            rowMonths.forEach { month ->
                                                val isUpcomingMonth = showDualMonths && month == upcomingMonth && month !in months
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f, fill = showDualMonths)
                                                        .widthIn(max = 380.dp)
                                                        .then(
                                                            if (isUpcomingMonth) Modifier.testTag("CalendarUpcomingMonth")
                                                            else Modifier
                                                        )
                                                ) {
                                                    CalendarMonthGrid(
                                                        month = month,
                                                        locale = locale,
                                                        startLocal = startLocal,
                                                        endLocal = endLocal,
                                                        today = today,
                                                        daySpending = daySpending,
                                                        dailyBudget = dailyBudget,
                                                        selectedDate = selectedDate,
                                                        isDark = isDark,
                                                        cardAccounts = cardAccounts,
                                                        calculator = calculator,
                                                        calendarCashflowByDate = calendarCashflowByDate,
                                                        onSelectDate = { cellDay ->
                                                            com.example.vibefinance.util.VibeHaptics.selection(calendarView)
                                                            selectedDate = cellDay
                                                            showDetailSheet = true
                                                        }
                                                    )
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

    // Modal Bottom Sheet for Day Expense Details
    val activeDetailDate = selectedDate
    if (showDetailSheet && activeDetailDate != null) {
        val date = activeDetailDate
        val dayTxList = remember(state.transactions, date) {
            state.transactions.filter { tx ->
                val txDate = Instant.ofEpochMilli(tx.timestamp).atZone(ZoneId.systemDefault()).toLocalDate()
                txDate == date && tx.toAccountId == null && !tx.isExcludedFromDailyBudget && !tx.isBalanceAdjustment && (tx.amount > 0 || tx.isReimbursement)
            }
        }
        val dateSpent = remember(state.transactions, dayTxList) {
            val budgetAmounts = com.example.vibefinance.util.Reimbursements.effectiveBudgetAmounts(state.transactions)
            dayTxList.sumOf { budgetAmounts[it] ?: it.amount }.coerceAtLeast(0.0)
        }
        val sheetState = rememberModalBottomSheetState()
        val dismissDetails = rememberSheetDismissAction(sheetState)

        AppModalBottomSheet(
            onDismissRequest = { showDetailSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 10.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = (LocalConfiguration.current.screenHeightDp * 0.8f).dp)
                    .verticalScroll(androidx.compose.foundation.rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 16.dp)
            ) {
                // Sheet Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = date.format(DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy", androidx.compose.ui.platform.LocalConfiguration.current.locales[0])),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (date == today) stringResource(R.string.loc_today_expenses) else stringResource(R.string.loc_historical_spending),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    IconButton(onClick = { dismissDetails { showDetailSheet = false } }) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = stringResource(R.string.btn_close))
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                com.example.vibefinance.ui.calendar.CalendarDayLinkedCashflowSection(
                    items = calendarCashflowByDate[date].orEmpty(),
                    accounts = state.accounts,
                    onIntent = onIntent,
                )

                cardAccounts.filter { calculator.dueDate(it, YearMonth.from(date)) == date }.sortedBy { it.name }.forEach { card ->
                    val cycle = calculator.statementCycle(card, date)
                    val amount = calculator.metrics(card, state.transactions, cycle).spent
                    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp).testTag("CalendarReminder_${card.id}")) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(stringResource(R.string.calendar_due_badge), style = MaterialTheme.typography.titleMedium)
                            Text((card.nickname?.takeIf { it.isNotBlank() } ?: card.name) + (card.cardLast4?.takeIf { it.isNotBlank() }?.let { " •••• $it" } ?: ""))
                            Text(stringResource(R.string.calendar_statement_period, cycle.start.toString(), cycle.closing.toString()))
                            Text(stringResource(R.string.calendar_statement_estimate, amount))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AppButton(onClick = { dismissDetails { showDetailSheet = false; onPayCard(card.id) } }, modifier = Modifier.testTag("CalendarPay_${card.id}")) { Text(stringResource(R.string.calendar_pay_now), maxLines = 1) }
                                AppTextButton(onClick = { com.example.vibefinance.util.CalendarSyncHelper.addCardDeadlineToSystemCalendar(context, card, date) }) { Text(stringResource(R.string.calendar_add), maxLines = 1) }
                            }
                        }
                    }
                }
                // Day Budget Comparison Card
                if (budgetInfo != null) Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.loc_day_spent),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                            Text(
                                text = String.format(Locale.US, "$%,.2f", dateSpent),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (dateSpent > dailyBudget) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = stringResource(R.string.loc_daily_limit),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                            Text(
                                text = String.format(Locale.US, "$%,.2f", dailyBudget),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = stringResource(R.string.loc_transactions_with_count, dayTxList.size),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))

                MotionSwap(dayTxList, { it.isEmpty() }) { records ->
                    if (records.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.loc_no_day_expenses),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 240.dp)
                        ) {
                            itemsIndexed(records, key = { _, tx -> tx.id }) { index, tx ->
                                val rowShape = com.example.vibefinance.ui.main.rememberConnectedListRowShape(
                                    isFirst = index == 0,
                                    isLast = index == records.lastIndex
                                )
                                Surface(
                                    shape = rowShape,
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                                    modifier = motionItem().fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Box(modifier = Modifier.padding(6.dp)) {
                                                    if (tx.customIcon != null) {
                                                        com.example.vibefinance.ui.components.ExpenseEventIcon(
                                                            tx.customIcon, tx.category, MaterialTheme.colorScheme.primary,
                                                            Modifier.size(16.dp)
                                                        )
                                                    } else Icon(
                                                        imageVector = Icons.Default.ReceiptLong,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                            Column {
                                                Text(
                                                    text = tx.description.ifBlank { getCategoryDisplayName(tx.category) },
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = getCategoryDisplayName(tx.category),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                                )
                                            }
                                        }
                                        Text(
                                            text = String.format(Locale.US, "$%.2f", tx.amount),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun CalendarMonthGrid(
    month: YearMonth,
    locale: Locale,
    startLocal: LocalDate,
    endLocal: LocalDate,
    today: LocalDate,
    daySpending: Map<LocalDate, Double>,
    dailyBudget: Double,
    selectedDate: LocalDate?,
    isDark: Boolean,
    cardAccounts: List<com.example.vibefinance.data.entity.AccountEntity>,
    calculator: com.example.vibefinance.util.CreditCardCycleCalculator,
    calendarCashflowByDate: Map<LocalDate, List<com.example.vibefinance.data.calendar.PendingCalendarCashflowItem>> = emptyMap(),
    onSelectDate: (LocalDate) -> Unit
) {
    val motion = com.example.vibefinance.ui.preferences.LocalExperience.current.motion
    val seen = com.example.vibefinance.ui.common.LocalTabContentEntranceState.current
    val monthKey = "daily-calendar-month-$month"
    val alreadyEntered = seen?.revealed?.get(monthKey) == true
    val maxWeekRows = 6
    val rowEntered = remember(month, seen) {
        val initial = motion == com.example.vibefinance.ui.preferences.MotionLevel.MINIMAL || alreadyEntered
        MutableList(maxWeekRows) { initial }.toMutableStateList()
    }
    EntranceEffect(month, motion, seen) {
        when (motion) {
            com.example.vibefinance.ui.preferences.MotionLevel.MINIMAL,
            com.example.vibefinance.ui.preferences.MotionLevel.REDUCED -> {
                for (i in rowEntered.indices) rowEntered[i] = true
                seen?.revealed?.set(monthKey, true)
            }
            com.example.vibefinance.ui.preferences.MotionLevel.FULL -> {
                for (i in rowEntered.indices) {
                    if (!rowEntered[i]) {
                        kotlinx.coroutines.delay(if (i == 0) 80L else 70L)
                        rowEntered[i] = true
                    }
                }
                seen?.revealed?.set(monthKey, true)
            }
        }
    }
    val rowProgress = List(maxWeekRows) { rowIdx ->
        animateFloatAsState(
            targetValue = if (rowEntered.getOrElse(rowIdx) { true }) 1f else 0f,
            animationSpec = when (motion) {
                com.example.vibefinance.ui.preferences.MotionLevel.FULL -> com.example.vibefinance.theme.VibeMotion.slowSpatial()
                com.example.vibefinance.ui.preferences.MotionLevel.REDUCED -> com.example.vibefinance.theme.VibeMotion.slowEffects()
                com.example.vibefinance.ui.preferences.MotionLevel.MINIMAL -> snap()
            },
            label = "calendarRowEntrance_${month}_$rowIdx"
        )
    }

    Layout(
        modifier = Modifier.fillMaxWidth(),
        measurePolicy = verticalGridMeasurePolicy(7),
        content = {
            // 1. Month Header
            Box(
                modifier = Modifier
                    .layoutId("fullWidth")
                    .height(CELL_SIZE),
                contentAlignment = Alignment.BottomStart
            ) {
                val monthStr = remember(month, locale) {
                    month.format(DateTimeFormatter.ofPattern("MMMM yyyy", locale))
                }
                Text(
                    text = monthStr,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }

            // 2. Weekday Headers
            val headers = remember { listOf(java.time.DayOfWeek.SUNDAY) + java.time.DayOfWeek.values().take(6) }
            val localizedHeaders = remember(locale) {
                headers.map { com.example.vibefinance.ui.components.datepicker.prettyWeekDay(it, locale) }
            }
            localizedHeaders.forEach { h ->
                Box(
                    modifier = Modifier
                        .height(CELL_SIZE)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = h,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                        textAlign = TextAlign.Center
                    )
                }
            }

            // 3. Days Grid
            val daysInMonth = month.lengthOfMonth()
            val firstDayOfWeek = month.atDay(1).dayOfWeek.value // Mon = 1, ..., Sun = 7
            val blanksCount = firstDayOfWeek % 7

            repeat(blanksCount) {
                Box(modifier = Modifier.size(CELL_SIZE))
            }

            for (dayNum in 1..daysInMonth) {
                val cellDay = month.atDay(dayNum)
                val spent = daySpending[cellDay] ?: 0.0
                val percent = if (dailyBudget > 0.0) (spent / dailyBudget).toFloat() else 0f
                val zIndexVal = if (spent > 0.0) -percent + 1000f else 0f
                val isSelected = selectedDate == cellDay
                val isToday = cellDay == today
                val isInPeriod = !cellDay.isBefore(startLocal) && !cellDay.isAfter(endLocal)
                val rowIdx = ((blanksCount + dayNum - 1) / 7).coerceIn(0, maxWeekRows - 1)

                Box(
                    modifier = Modifier
                        .height(CELL_SIZE)
                        .fillMaxWidth()
                        .testTag("CalendarDay_$cellDay")
                        .zIndex(zIndexVal)
                        .graphicsLayer {
                            val p = rowProgress[rowIdx].value
                            alpha = p.coerceIn(0f, 1f)
                            if (motion == com.example.vibefinance.ui.preferences.MotionLevel.FULL) {
                                val s = 0.88f + 0.12f * p
                                scaleX = s
                                scaleY = s
                                translationY = (1f - p) * 12.dp.toPx()
                            }
                        }
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectDate(cellDay) },
                    contentAlignment = Alignment.Center
                ) {
                    val linkedDayItems = calendarCashflowByDate[cellDay].orEmpty()
                    DayCell(
                        day = cellDay,
                        spent = spent,
                        dailyBudget = dailyBudget,
                        isDarkTheme = isDark,
                        percent = percent,
                        isSelected = isSelected,
                        isToday = isToday,
                        isInPeriod = isInPeriod,
                        hasPaymentDue = cardAccounts.any { calculator.dueDate(it, month) == cellDay },
                        hasCalendarIncome = linkedDayItems.any { it.rule.type == com.example.vibefinance.data.calendar.CalendarCashflowType.INCOME },
                        hasCalendarExpense = linkedDayItems.any { it.rule.type == com.example.vibefinance.data.calendar.CalendarCashflowType.EXPENSE },
                    )
                }
            }
        }
    )
}

@Composable
private fun LegendChip(
    color: Color,
    label: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
            fontSize = 10.sp,
            maxLines = 1,
            softWrap = false,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DayCell(
    day: LocalDate,
    spent: Double,
    dailyBudget: Double,
    isDarkTheme: Boolean,
    percent: Float,
    isSelected: Boolean,
    isToday: Boolean,
    isInPeriod: Boolean,
    hasPaymentDue: Boolean = false,
    hasCalendarIncome: Boolean = false,
    hasCalendarExpense: Boolean = false,
) {
    val hasSpending = isInPeriod && spent > 0.0

    val cellBgColor = if (isInPeriod) {
        blendColors(
            MaterialTheme.colorScheme.surface,
            MaterialTheme.colorScheme.surfaceVariant,
            angle = 0.3f
        ).copy(alpha = 0.8f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f)
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val palette = if (hasSpending) {
        val rawColor = if (dailyBudget <= 0.0) primaryColor else if (spent <= dailyBudget) {
            combineColorsList(listOf(Color(0xFFFABC20), Color(0xFF40AC02)), 1f - percent.coerceIn(0f, 1f))
        } else {
            Color(0xFFC70909)
        }
        getHarmonizedPalette(rawColor, primaryColor, isDarkTheme)
    } else {
        null
    }

    val borderColor = when {
        isSelected -> MaterialTheme.colorScheme.primary
        isToday -> MaterialTheme.colorScheme.secondary
        hasSpending && palette != null -> palette.container.copy(alpha = if (percent < 1f) 0.4f else 1f)
        else -> Color.Transparent
    }

    val borderThickness by animateDpAsState(
        targetValue = if (isSelected) 2.5.dp else if (isToday) 1.5.dp else 1.dp,
        animationSpec = com.example.vibefinance.theme.VibeMotion.fastSpatial(),
        label = "cellBorderThickness"
    )

    Box(
        modifier = Modifier
            .size(CELL_SIZE)
            .padding(2.dp)
            .drawBehind {
                if (hasSpending && palette != null) {
                    val glowColor = palette.main.copy(alpha = 0.15f)
                    val glowRadius = (CELL_SIZE * percent.coerceIn(0.6f, 2.5f) * 0.7f).toPx()
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(glowColor, Color.Transparent),
                            radius = glowRadius
                        ),
                        radius = glowRadius
                    )
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(CELL_SIZE - 2.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    color = cellBgColor,
                    shape = RoundedCornerShape(10.dp)
                )
                .border(
                    width = borderThickness,
                    color = borderColor,
                    shape = RoundedCornerShape(10.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (hasSpending && palette != null) {
                val innerAlpha = if (percent > 1f) {
                    (1f - (percent.coerceIn(1f, 3f) - 1f) / 2f) * 0.3f + 0.2f
                } else {
                    0.5f
                }
                val innerShapeRadius = 10.dp * percent.coerceAtLeast(0.7f).toDouble().pow(1.8).toFloat()
                Box(
                    modifier = Modifier
                        .requiredSize(CELL_SIZE * percent.coerceIn(0.3f, 1f))
                        .clip(RoundedCornerShape(innerShapeRadius))
                        .background(
                            color = palette.container.copy(alpha = innerAlpha),
                            shape = RoundedCornerShape(innerShapeRadius)
                        )
                )
            }
            
            if (hasCalendarIncome || hasCalendarExpense) {
                Row(
                    modifier = Modifier.align(Alignment.TopStart).padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (hasCalendarIncome) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF10B981))
                        )
                    }
                    if (hasCalendarExpense) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.error)
                        )
                    }
                }
            }
            if (hasPaymentDue) Icon(Icons.Default.CreditCard, stringResource(R.string.calendar_due_badge),
                modifier = Modifier.align(Alignment.TopEnd).padding(3.dp).size(12.dp), tint = MaterialTheme.colorScheme.primary)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = day.dayOfMonth.toString(),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isSelected || isToday) FontWeight.ExtraBold else FontWeight.Bold,
                    color = when {
                        isToday -> MaterialTheme.colorScheme.primary
                        hasSpending && palette != null -> palette.onContainer
                        isInPeriod -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                        else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
                    }
                )
                if (isToday) {
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                    )
                }
            }
        }
    }
}
