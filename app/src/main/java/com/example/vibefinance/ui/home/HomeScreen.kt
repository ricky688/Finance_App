package com.example.vibefinance.ui.home

import com.example.vibefinance.ui.components.LayoutIcon
import com.example.vibefinance.ui.components.rememberTapIconMotion
import com.example.vibefinance.ui.components.TapIconEffect
import com.example.vibefinance.ui.common.EntranceEffect

import com.example.vibefinance.ui.common.motionItem
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.vibefinance.service.CalendarCashflowNotification
import com.example.vibefinance.ui.components.AppButtonDefaults

import androidx.compose.animation.animateColorAsState
import androidx.compose.ui.res.stringResource
import com.example.vibefinance.R
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.ui.layout.layout
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import com.example.vibefinance.ui.main.measuredContentPlan
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.snap
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import com.example.vibefinance.ui.common.bouncyClickable
import com.example.vibefinance.ui.common.rememberExpressiveCardPress
import com.example.vibefinance.ui.common.expressiveCardClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import com.example.vibefinance.theme.BentoCardShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalView
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.TextButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.carousel.HorizontalUncontainedCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.material3.OutlinedTextFieldDefaults
import com.example.vibefinance.ui.preferences.PrivacyText as Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.vibefinance.data.entity.AccountEntity
import com.example.vibefinance.data.entity.AccountType
import com.example.vibefinance.data.entity.TransactionEntity
import com.example.vibefinance.data.repository.DailyBudgetInfo
import com.example.vibefinance.ui.FinanceIntent
import com.example.vibefinance.ui.FinanceUiState
import com.example.vibefinance.ui.components.GlassmorphicCard
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/**
 * Constrains DaysLeftCard size between 120dp and 156dp for vertical stack mode.
 */
fun calculateStackedDaysSize(maxWidth: Dp): Dp {
    return minOf(maxWidth * 0.45f, 156.dp).coerceAtLeast(120.dp)
}

/**
 * Square tile size for the stacked daily Bento row (days left + lowest + highest day), or null
 * when three tiles would drop below a legible minimum (100dp, scaled with large fonts up to 1.3x).
 * Days stays square and capped at 156dp; the min/max cards share the remaining width.
 */
fun resolveStackedBentoTiles(maxWidth: Dp, bentoSpacing: Dp, fontScale: Float): Dp? {
    val minTile = 100.dp * fontScale.coerceIn(1f, 1.3f)
    val evenTile = (maxWidth - bentoSpacing * 2) / 3
    return if (evenTile < minTile) null else minOf(evenTile, 156.dp)
}

/**
 * Determines whether the daily bento layout should stack vertically:
 * - Ultra-narrow widths (< 340dp)
 * - Amount overflow at 12sp floor in side-by-side mode
 * - High font scale (> 1.25) where available width is constrained
 */
fun shouldStackBento(
    maxWidth: Dp,
    bentoSpacing: Dp,
    fontScale: Float,
    isUltraNarrowThreshold: Dp = 300.dp,
    remTextWidthAt12sp: Float = 0f,
    spentTextWidthAt12sp: Float = 0f,
    candidateAvailableWidthPx: Float = Float.MAX_VALUE,
): Boolean {
    if (maxWidth < isUltraNarrowThreshold) return true
    val maxTextWidth = maxOf(remTextWidthAt12sp, spentTextWidthAt12sp)
    if (maxTextWidth > candidateAvailableWidthPx) return true
    if (fontScale > 1.25f && maxTextWidth > candidateAvailableWidthPx * 0.85f) return true
    return false
}

/**
 * Determines whether CategoryDonutChart legend items should stack the category name
 * above the expense amount when the card width is too narrow for side-by-side display.
 */
fun shouldStackCategoryLegendItem(cardWidth: Dp, fontScale: Float = 1f): Boolean {
    return cardWidth < 380.dp * fontScale.coerceIn(1f, 1.35f)
}

@Composable
fun CategoryIcon(category: String, tint: Color, modifier: Modifier = Modifier) {
    val normalized = category.trim().replaceFirst(Regex("^[^\\p{L}\\p{N}]+"), "").lowercase(Locale.US).trim()
    val icon = when (normalized) {
        "food", "food & drink", "restaurant", "food & dining" -> Icons.Default.Restaurant
        "coffee", "cafe" -> Icons.Default.LocalCafe
        "transport", "transit", "commute", "bus", "taxi" -> Icons.Default.Commute
        "car", "driving", "fuel", "gas" -> Icons.Default.DirectionsCar
        "shopping", "clothing", "groceries", "supermarket" -> Icons.Default.ShoppingBag
        "bills" -> Icons.Default.ReceiptLong
        "utilities", "electricity", "water", "bills", "electronics", "gadgets" -> Icons.Default.ReceiptLong
        "transfer" -> Icons.Default.SwapHoriz
        "movies" -> Icons.Default.Movie
        "entertainment", "movie", "netflix", "premium", "subscription", "recurring" -> Icons.Default.Movie
        "game", "games", "gaming" -> Icons.Default.SportsEsports
        "education", "tuition", "school" -> Icons.Default.School
        "housing", "rent", "home" -> Icons.Default.Home
        "health", "medical", "health & medical" -> Icons.Default.LocalHospital
        "software / ai", "software", "ai" -> Icons.Default.Memory
        "fitness", "gym" -> Icons.Default.FitnessCenter
        "travel", "holiday", "flight" -> Icons.Default.Flight
        "salary", "paycheck", "wages", "income" -> Icons.Default.Savings
        "bonus", "reward" -> Icons.Default.Add
        "investment", "dividend", "stocks" -> Icons.AutoMirrored.Filled.TrendingUp
        "work" -> Icons.Default.Work
        "part-time", "freelance", "side hustle" -> Icons.Default.Work
        "gift", "redpocket", "allowance", "petty cash" -> Icons.Default.CardGiftcard
        "pets", "pet" -> Icons.Default.Pets
        "修改結餘" -> Icons.Default.Tune
        "借錢", "還錢" -> Icons.Default.SwapHoriz
        else -> Icons.Default.Category
    }
    Icon(icon, contentDescription = category, tint = tint, modifier = modifier)
}

/**
 * Resolves responsive Bento grid column and item spacing based on available screen width.
 */
fun resolveBentoSpacing(screenWidthDp: Int): Dp = if (screenWidthDp < 400) 12.dp else 16.dp

/**
 * Resolves responsive screen horizontal/vertical outer padding based on available screen width.
 */
fun resolveScreenPadding(screenWidthDp: Int): Dp = if (screenWidthDp < 400) 12.dp else 16.dp

/**
 * Resolves responsive top bar horizontal padding based on available screen width.
 */
fun resolveTopBarPadding(screenWidthDp: Int): Dp = if (screenWidthDp < 400) 12.dp else 20.dp

/**
 * Daily financial vibe health categories based on daily spending ratio.
 */
enum class DailyVibeCategory {
    SAVING_VIBE,
    STEADY_VIBE,
    OVERSPENT_ALERT
}

/**
 * Categorizes current day's financial health vibe according to spending ratio.
 */
fun resolveDailyVibeCategory(dailyAllowance: Double, dailyRemaining: Double): DailyVibeCategory {
    val spentToday = dailyAllowance - dailyRemaining
    val ratioSpent = if (dailyAllowance > 0) spentToday / dailyAllowance else 0.0
    return when {
        ratioSpent <= 0.5 -> DailyVibeCategory.SAVING_VIBE
        ratioSpent <= 1.0 -> DailyVibeCategory.STEADY_VIBE
        else -> DailyVibeCategory.OVERSPENT_ALERT
    }
}

/**
 * Calculates total period duration in days between start and end epochs.
 */
fun calculatePeriodTotalDays(startDate: Long, endDate: Long): Int {
    return if (startDate > 0 && endDate > 0) {
        val startLocal = Instant.ofEpochMilli(startDate).atZone(ZoneId.systemDefault()).toLocalDate()
        val endLocal = Instant.ofEpochMilli(endDate).atZone(ZoneId.systemDefault()).toLocalDate()
        (ChronoUnit.DAYS.between(startLocal, endLocal) + 1).toInt()
    } else {
        30
    }
}

@Composable
fun getCategoryDisplayName(category: String): String =
    categoryDisplayNameResource(category)?.let { stringResource(it) } ?: category

internal fun categoryDisplayNameResource(category: String): Int? {
    val normalized = category.trim().replaceFirst(Regex("^[^\\p{L}\\p{N}]+"), "").lowercase(Locale.US).trim()
    return when (normalized) {
        "food", "food & drink", "restaurant", "food & dining" -> R.string.cat_food
        "transport", "transit", "commute", "bus", "taxi" -> R.string.cat_transport
        "shopping", "clothing" -> R.string.cat_shopping
        "groceries", "supermarket" -> R.string.cat_groceries
        "electronics", "gadgets" -> R.string.cat_electronics
        "entertainment", "movie", "games", "gaming" -> R.string.cat_entertainment
        "utilities", "electricity", "water", "bills" -> R.string.cat_utilities
        "housing", "rent" -> R.string.cat_housing
        "health", "medical", "health & medical" -> R.string.cat_health
        "software / ai", "software", "ai", "subscription", "recurring" -> R.string.cat_software_ai
        "education", "tuition" -> R.string.cat_education
        "salary", "paycheck", "wages", "income" -> R.string.cat_salary
        "bonus", "reward" -> R.string.cat_bonus
        "investment", "dividend", "stocks" -> R.string.cat_investment
        "transfer" -> R.string.filter_transfer
        "part-time", "freelance", "side hustle" -> R.string.loc_cat_part_time
        "gift", "redpocket", "allowance" -> R.string.loc_cat_gift
        "other income" -> R.string.loc_cat_other_income
        "fitness", "gym" -> R.string.loc_cat_fitness
        "travel", "holiday" -> R.string.loc_cat_travel
        "others", "other" -> R.string.cat_others
        else -> null
    }
}

internal fun categoryAnalyticsKey(category: String): Any =
    categoryDisplayNameResource(category) ?: category.trim().lowercase(Locale.ROOT)

val LEFT_COLUMN_CARD_KEYS = setOf(
    "daily-hero",
    "daily-transactions",
    "daily-spending-chart"
)

val RIGHT_COLUMN_CARD_KEYS = setOf(
    "daily-bento",
    "daily-category-budgets",
    "daily-category-chart",
    "daily-calendar"
)

@Composable
fun resolveDailyCardTitle(cardKey: String): String = when (cardKey) {
    "daily-hero" -> stringResource(R.string.loc_daily_budget_hero)
    "daily-period" -> stringResource(R.string.loc_whole_budget_card)
    "daily-bento" -> stringResource(R.string.loc_bento_metrics)
    "daily-category-budgets" -> stringResource(R.string.loc_category_budgets_card)
    "daily-transactions" -> stringResource(R.string.loc_total_expenses)
    "daily-spending-chart" -> stringResource(R.string.loc_spending_trend)
    "daily-category-chart" -> stringResource(R.string.loc_category_analytics)
    "daily-calendar" -> stringResource(R.string.loc_financial_rhythm)
    else -> cardKey
}

@Composable
fun DualColumnPaneHeader(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f, fill = false),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.3).sp
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            actions()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HomeScreen(
    state: FinanceUiState,
    onIntent: (FinanceIntent) -> Unit,
    modifier: Modifier = Modifier,
    topContentPadding: Dp = 16.dp,
    topVisibilityInset: Dp = 0.dp,
    bottomVisibilityInset: Dp = 0.dp,
    onViewAllClick: () -> Unit = {},
    onCategoryClick: (String) -> Unit = {},
    showAddDialog: Boolean = false,
    onDismissAddDialog: () -> Unit = {},
    onOpenBudgetDialog: () -> Unit = {},
    onOpenRecalcSheet: () -> Unit = {},
    onPayCard: (Long) -> Unit = {},
    listState: androidx.compose.foundation.lazy.LazyListState = androidx.compose.foundation.lazy.rememberLazyListState(),
    bottomVisibilityInsetProvider: () -> Dp = { bottomVisibilityInset },
    useRail: Boolean = false,
    /** Large screens: the add-transaction editor, shown in place of the right column while non-null. */
    addPane: (@Composable () -> Unit)? = null
) {
    val pendingCalendar by CalendarCashflowNotification.dueItems.collectAsStateWithLifecycle()
    val budgetInfo = state.budgetInfo ?: DailyBudgetInfo(
        totalMonthlyBudget = 0.0,
        totalSpentThisMonth = 0.0,
        monthlyRemaining = 0.0,
        dailyAllowance = 0.0,
        dailyRemaining = 0.0,
        daysLeft = 0,
        startDate = 0L,
        endDate = 0L
    )

    // Dynamic glow color based on Daily Spent ratio
    val dailyVibe = resolveDailyVibeCategory(budgetInfo.dailyAllowance, budgetInfo.dailyRemaining)

    val glowColorAnimated by animateColorAsState(
        targetValue = when (dailyVibe) {
            DailyVibeCategory.SAVING_VIBE -> MaterialTheme.colorScheme.primary // Saving Vibe
            DailyVibeCategory.STEADY_VIBE -> MaterialTheme.colorScheme.secondary // Steady Vibe
            DailyVibeCategory.OVERSPENT_ALERT -> MaterialTheme.colorScheme.tertiary // Overspent Alert
        },
        animationSpec = tween(durationMillis = 600),
        label = "glowColor"
    )

    val dateLocale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
    val startDateText = remember(budgetInfo.startDate, dateLocale) {
        if (budgetInfo.startDate > 0) {
            LocalDateTime.ofInstant(Instant.ofEpochMilli(budgetInfo.startDate), ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern("dd MMM", dateLocale))
        } else {
            "—"
        }
    }
    val endDateText = remember(budgetInfo.endDate, dateLocale) {
        if (budgetInfo.endDate > 0) {
            LocalDateTime.ofInstant(Instant.ofEpochMilli(budgetInfo.endDate), ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern("dd MMM", dateLocale))
        } else {
            "—"
        }
    }
    val totalDays = remember(budgetInfo.startDate, budgetInfo.endDate) {
        calculatePeriodTotalDays(budgetInfo.startDate, budgetInfo.endDate)
    }

    // Dynamic extraction of lowest and highest expense values (aligned with BudgetRepository period boundaries)
    val periodExpenses = remember(state.transactions, budgetInfo.startDate, budgetInfo.endDate) {
        val zone = ZoneId.systemDefault()
        val periodStartMillis = if (budgetInfo.startDate > 0L) {
            Instant.ofEpochMilli(budgetInfo.startDate).atZone(zone).toLocalDate()
                .atStartOfDay(zone).toInstant().toEpochMilli()
        } else {
            0L
        }
        val endExclusive = Instant.ofEpochMilli(budgetInfo.endDate)
            .atZone(zone).toLocalDate().plusDays(1)
            .atStartOfDay(zone).toInstant().toEpochMilli()
        state.transactions.filter {
            it.toAccountId == null &&
            !it.isExcludedFromDailyBudget &&
            !it.isBalanceAdjustment &&
            it.amount > 0 &&
            it.timestamp >= periodStartMillis &&
            budgetInfo.endDate > 0L && it.timestamp < endExclusive
        }.sortedBy { it.timestamp }
    }
    val lowestExpense = remember(periodExpenses) {
        periodExpenses.minByOrNull { it.amount }
    }
    val highestExpense = remember(periodExpenses) {
        periodExpenses.maxByOrNull { it.amount }
    }

    val hapticView = LocalView.current
    var isEditMode by rememberSaveable { mutableStateOf(false) }

    val headerActions: @Composable RowScope.() -> Unit = {
        val recalc = rememberTapIconMotion(TapIconEffect.RECALCULATE)
        FilledTonalIconButton(
            onClick = {
                com.example.vibefinance.util.VibeHaptics.selection(hapticView)
                isEditMode = !isEditMode
            },
            modifier = Modifier.size(48.dp).testTag("DualColumnCustomLayoutBtn"),
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = if (isEditMode) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f),
                contentColor = if (isEditMode) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
            )
        ) {
            LayoutIcon(isEditMode, stringResource(R.string.loc_custom_bento_layout), Modifier.size(18.dp))
        }

        // Recalculate Daily Budget
        FilledTonalIconButton(
            onClick = {
                com.example.vibefinance.util.VibeHaptics.lightTick(hapticView)
                recalc.start()
                onOpenRecalcSheet()
            },
            modifier = Modifier.size(48.dp).testTag("DualColumnRecalcBtn"),
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f),
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        ) {
            Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = stringResource(R.string.btn_recalculate_budget),
                modifier = Modifier.size(18.dp).then(recalc.modifier)
            )
        }
    }

    val effectiveCardOrder = remember(state.dailyCardOrder) {
        val current = state.dailyCardOrder.filter { it in com.example.vibefinance.ui.DEFAULT_DAILY_CARD_ORDER }.toMutableList()
        com.example.vibefinance.ui.DEFAULT_DAILY_CARD_ORDER.forEach { if (!current.contains(it)) current.add(it) }
        current
    }

    com.example.vibefinance.ui.common.ContentEntranceViewport(
        modifier = modifier.fillMaxSize(), topVisibilityInset = topVisibilityInset,
        bottomVisibilityInsetProvider = bottomVisibilityInsetProvider, tagPrefix = "DailyArrival"
    ) {
        AnimatedContent(
            targetState = state.isLoading,
            transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(300)) },
            label = "homeSkeletonCrossfade"
        ) { isLoading ->
            if (isLoading) {
                com.example.vibefinance.ui.components.HomeScreenSkeleton()
            } else {
                val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

                var windowX by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
                BoxWithConstraints(Modifier.fillMaxSize().onGloballyPositioned { windowX = it.positionInWindow().x }) {
                    val availableWidth = maxWidth
                    val canvasWidth = minOf(maxWidth, if (maxWidth >= 1600.dp) 1440.dp else 1240.dp)
                    val origin = windowX + with(LocalDensity.current) { ((maxWidth - canvasWidth) / 2).toPx() }
                    val plan = measuredContentPlan(canvasWidth, maxHeight, daily = true, windowX = origin)
                    val isDualColumn = plan.split

                    val leftKeys = remember(effectiveCardOrder) {
                        effectiveCardOrder.filter { it in LEFT_COLUMN_CARD_KEYS }
                    }
                    val rightKeys = remember(effectiveCardOrder) {
                        effectiveCardOrder.filter { it !in LEFT_COLUMN_CARD_KEYS }
                    }
                    val rightColumnCards = remember(rightKeys) {
                        rightKeys.filter { it != "daily-calendar" }
                    }
                    val fullWidthSpanCards = remember(effectiveCardOrder) {
                        effectiveCardOrder.filter { it == "daily-calendar" }
                    }

                    // The editor replaces the right column: the column's cards fade away underneath it.
                    val showingEditor = addPane != null
                    val coverFeed = showingEditor && !plan.editorBeside
                    val minimal = com.example.vibefinance.ui.preferences.LocalExperience.current.motion ==
                        com.example.vibefinance.ui.preferences.MotionLevel.MINIMAL
                    val fade = if (minimal) androidx.compose.animation.core.snap<Float>()
                        else com.example.vibefinance.theme.VibeMotion.defaultEffects<Float>()
                    val feedAlpha = animateFloatAsState(if (coverFeed) 0f else 1f, fade, label = "dailyFeed")
                    val rightColumnAlpha = animateFloatAsState(
                        if (showingEditor && plan.editorBeside) 0f else 1f, fade, label = "dailyInsights"
                    )
                    val homeRefreshContext = androidx.compose.ui.platform.LocalContext.current
                    val homeRefreshScope = rememberCoroutineScope()
                    var isHomeRefreshing by remember { mutableStateOf(false) }
                    val homePullRefreshState = rememberPullToRefreshState()
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                      Box(
                          modifier = Modifier
                              .fillMaxHeight()
                              .widthIn(max = canvasWidth)
                              .absolutePadding(left = plan.insetLeft, right = plan.insetRight)
                              .fillMaxWidth()
                      ) {
                        PullToRefreshBox(
                            isRefreshing = isHomeRefreshing,
                            onRefresh = {
                                if (isHomeRefreshing) return@PullToRefreshBox
                                isHomeRefreshing = true
                                com.example.vibefinance.util.VibeHaptics.selection(hapticView)
                                homeRefreshScope.launch {
                                    val startMs = System.currentTimeMillis()
                                    runCatching {
                                        com.example.vibefinance.data.repository.BudgetRepository.refreshForCurrentDate()
                                    }
                                    if (com.example.vibefinance.util.GoogleDriveSyncEngine.authState.value.isAuthenticated) {
                                        runCatching {
                                            com.example.vibefinance.util.GoogleDriveSyncEngine.sync(homeRefreshContext, silent = false)
                                        }
                                    }
                                    val elapsed = System.currentTimeMillis() - startMs
                                    if (elapsed < 450L) kotlinx.coroutines.delay(450L - elapsed)
                                    isHomeRefreshing = false
                                    com.example.vibefinance.util.VibeHaptics.successConfirm(hapticView)
                                }
                            },
                            state = homePullRefreshState,
                            indicator = {
                                PullToRefreshDefaults.LoadingIndicator(
                                    state = homePullRefreshState,
                                    isRefreshing = isHomeRefreshing,
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .padding(top = topContentPadding)
                                )
                            },
                            modifier = Modifier.fillMaxSize().testTag("DailyPullToRefresh")
                        ) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .dailyVisibility(feedAlpha)
                                .testTag("DailyCardsList"),
                            contentPadding = PaddingValues(top = topContentPadding),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            if (isEditMode) {
                                item(key = "daily-edit-header") {
                                    Surface(
                                        modifier = motionItem()
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 4.dp),
                                        shape = RoundedCornerShape(20.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.DashboardCustomize,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Text(
                                                    text = stringResource(R.string.loc_custom_bento_layout),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                com.example.vibefinance.ui.components.CompletePressTextButton(
                                                    onClick = {
                                                        com.example.vibefinance.util.VibeHaptics.selection(hapticView)
                                                        onIntent(com.example.vibefinance.ui.FinanceIntent.ResetDailyCardOrder)
                                                    },
                                                    shapes = AppButtonDefaults.shapes(),
                                                ) {
                                                    Text(
                                                        text = stringResource(R.string.loc_reset),
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                                    )
                                                }
                                                com.example.vibefinance.ui.components.CompletePressFilledTonalButton(
                                                    onClick = {
                                                        com.example.vibefinance.util.VibeHaptics.successConfirm(hapticView)
                                                        isEditMode = false
                                                    },
                                                    shapes = AppButtonDefaults.shapes(),
                                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                                                    modifier = Modifier.height(34.dp),
                                                    elevation = AppButtonDefaults.tonalElevation(),
                                                ) {
                                                    Text(
                                                        text = stringResource(R.string.loc_done),
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (pendingCalendar.isNotEmpty() && !isEditMode && !isDualColumn) {
                                item(key = "pending-calendar") {
                                    com.example.vibefinance.ui.common.PageContentEntrance("pending-calendar") {
                                        com.example.vibefinance.ui.calendar.PendingCalendarCashflowCard(
                                            pendingCalendar, state.accounts, onIntent)
                                    }
                                }
                            }
                            if (isDualColumn) {
                                item(key = "daily-dual-column-body") {
                                    val density = LocalDensity.current
                                    var leftColumnHeightPx by remember { mutableIntStateOf(0) }
                                    var rightColumnHeightPx by remember { mutableIntStateOf(0) }
                                    var rightHeaderHeightPx by remember { mutableIntStateOf(0) }
                                    val otherRightCardHeights = remember { mutableStateMapOf<String, Int>() }
                                    var trendCardMeasuredHeightPx by remember { mutableIntStateOf(0) }
                                    var appliedTrendExtraPx by remember { mutableIntStateOf(0) }
                                    val maxExtraTrendPx = with(density) { 160.dp.roundToPx() }
                                    val trendExtraHeightDp = if (!isEditMode && rightColumnHeightPx > 0 && leftColumnHeightPx > 0 && "daily-spending-chart" in leftKeys) {
                                        val deltaPx = rightColumnHeightPx - (leftColumnHeightPx - appliedTrendExtraPx)
                                        val clampedPx = deltaPx.coerceIn(0, maxExtraTrendPx)
                                        if (clampedPx != appliedTrendExtraPx) {
                                            androidx.compose.runtime.SideEffect { appliedTrendExtraPx = clampedPx }
                                        }
                                        with(density) { clampedPx.toDp() }
                                    } else {
                                        0.dp
                                    }
                                    val columnSpacingPx = with(density) { 16.dp.roundToPx() }
                                    val rightHeaderTotalPx = if (useRail && rightHeaderHeightPx > 0) rightHeaderHeightPx + columnSpacingPx else 0
                                    val otherRightCardsTotalPx = rightColumnCards
                                        .filter { it != "daily-category-chart" }
                                        .sumOf { otherRightCardHeights[it] ?: 0 }
                                    val rightGapsTotalPx = (rightColumnCards.size - 1).coerceAtLeast(0) * columnSpacingPx
                                    // Natural content height (Option C v3): never force-stretch sparse category analytics into dead whitespace.
                                    val categoryChartMinHeight = 0.dp

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("DailyDualColumn"),
                                        horizontalArrangement = Arrangement.spacedBy(plan.gap),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        // Left Column: Primary Budget & Action Pane
                                        Column(
                                            modifier = Modifier
                                                .width(plan.left)
                                                .onSizeChanged { leftColumnHeightPx = it.height }
                                                .testTag("DailyLeftColumn"),
                                            verticalArrangement = Arrangement.spacedBy(16.dp)
                                        ) {
                                            if (useRail) {
                                                com.example.vibefinance.ui.common.PageContentEntrance("dual-left-header") {
                                                    DualColumnPaneHeader(
                                                        title = stringResource(R.string.dual_column_left_title),
                                                        subtitle = stringResource(R.string.dual_column_left_subtitle),
                                                        modifier = Modifier
                                                            .padding(bottom = 2.dp)
                                                            .testTag("DualColumnLeftHeader")
                                                    )
                                                }
                                            }

                                            if (pendingCalendar.isNotEmpty() && !isEditMode) {
                                                com.example.vibefinance.ui.common.PageContentEntrance("pending-calendar") {
                                                    com.example.vibefinance.ui.calendar.PendingCalendarCashflowCard(
                                                        pendingCalendar, state.accounts, onIntent)
                                                }
                                            }
                                            leftKeys.forEachIndexed { index, cardKey ->
                                                DailyBentoCardWrapper(
                                                    title = resolveDailyCardTitle(cardKey),
                                                    index = index,
                                                    totalCount = leftKeys.size,
                                                    isEditMode = isEditMode,
                                                    modifier = Modifier
                                                        .then(
                                                            if (cardKey == "daily-spending-chart") {
                                                                Modifier.onSizeChanged { trendCardMeasuredHeightPx = it.height }
                                                            } else Modifier
                                                        )
                                                        .testTag("DailyCard_$cardKey"),
                                                    onLongPress = { isEditMode = true },
                                                    onMoveUp = {
                                                        if (index > 0) {
                                                            com.example.vibefinance.util.VibeHaptics.selection(hapticView)
                                                            val newLeft = leftKeys.toMutableList()
                                                            java.util.Collections.swap(newLeft, index, index - 1)
                                                            val newOrder = newLeft + rightColumnCards + fullWidthSpanCards
                                                            onIntent(com.example.vibefinance.ui.FinanceIntent.SetDailyCardOrder(newOrder))
                                                        }
                                                    },
                                                    onMoveDown = {
                                                        if (index < leftKeys.size - 1) {
                                                            com.example.vibefinance.util.VibeHaptics.selection(hapticView)
                                                            val newLeft = leftKeys.toMutableList()
                                                            java.util.Collections.swap(newLeft, index, index + 1)
                                                            val newOrder = newLeft + rightColumnCards + fullWidthSpanCards
                                                            onIntent(com.example.vibefinance.ui.FinanceIntent.SetDailyCardOrder(newOrder))
                                                        }
                                                    }
                                                ) {
                                                    DailyCardContent(
                                                        cardKey = cardKey,
                                                        budgetInfo = budgetInfo,
                                                        state = state,
                                                        periodExpenses = periodExpenses,
                                                        isDark = isDark,
                                                        onOpenRecalcSheet = onOpenRecalcSheet,
                                                        onOpenBudgetDialog = onOpenBudgetDialog,
                                                        onViewAllClick = onViewAllClick,
                                                        onCategoryClick = onCategoryClick,
                                                        onPayCard = onPayCard,
                                                        onIntent = onIntent,
                                                        trendExtraBarHeight = if (cardKey == "daily-spending-chart") trendExtraHeightDp else 0.dp
                                                    )
                                                }
                                            }
                                        }

                                        // Right Column: Analytics & Bento Pane
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .onSizeChanged { rightColumnHeightPx = it.height }
                                                .dailyVisibility(rightColumnAlpha)
                                                .testTag("DailyRightColumn"),
                                            verticalArrangement = Arrangement.spacedBy(16.dp)
                                        ) {
                                            if (useRail) {
                                                com.example.vibefinance.ui.common.PageContentEntrance("dual-right-header", delayMillis = 60) {
                                                    DualColumnPaneHeader(
                                                        title = stringResource(R.string.dual_column_right_title),
                                                        subtitle = stringResource(R.string.dual_column_right_subtitle),
                                                        modifier = Modifier
                                                            .onSizeChanged { rightHeaderHeightPx = it.height }
                                                            .padding(bottom = 2.dp)
                                                            .testTag("DualColumnRightHeader"),
                                                        actions = headerActions
                                                    )
                                                }
                                            }

                                            rightColumnCards.forEachIndexed { index, cardKey ->
                                                DailyBentoCardWrapper(
                                                    title = resolveDailyCardTitle(cardKey),
                                                    index = index,
                                                    totalCount = rightColumnCards.size,
                                                    isEditMode = isEditMode,
                                                    modifier = Modifier
                                                        .then(
                                                            if (cardKey != "daily-category-chart") {
                                                                Modifier.onSizeChanged { otherRightCardHeights[cardKey] = it.height }
                                                            } else {
                                                                Modifier
                                                            }
                                                        )
                                                        .testTag("DailyCard_$cardKey"),
                                                    onLongPress = { isEditMode = true },
                                                    onMoveUp = {
                                                        if (index > 0) {
                                                            com.example.vibefinance.util.VibeHaptics.selection(hapticView)
                                                            val newRight = rightColumnCards.toMutableList()
                                                            java.util.Collections.swap(newRight, index, index - 1)
                                                            val newOrder = leftKeys + newRight + fullWidthSpanCards
                                                            onIntent(com.example.vibefinance.ui.FinanceIntent.SetDailyCardOrder(newOrder))
                                                        }
                                                    },
                                                    onMoveDown = {
                                                        if (index < rightColumnCards.size - 1) {
                                                            com.example.vibefinance.util.VibeHaptics.selection(hapticView)
                                                            val newRight = rightColumnCards.toMutableList()
                                                            java.util.Collections.swap(newRight, index, index + 1)
                                                            val newOrder = leftKeys + newRight + fullWidthSpanCards
                                                            onIntent(com.example.vibefinance.ui.FinanceIntent.SetDailyCardOrder(newOrder))
                                                        }
                                                    }
                                                ) {
                                                    DailyCardContent(
                                                        cardKey = cardKey,
                                                        budgetInfo = budgetInfo,
                                                        state = state,
                                                        periodExpenses = periodExpenses,
                                                        isDark = isDark,
                                                        onOpenRecalcSheet = onOpenRecalcSheet,
                                                        onOpenBudgetDialog = onOpenBudgetDialog,
                                                        onViewAllClick = onViewAllClick,
                                                        onCategoryClick = onCategoryClick,
                                                        onPayCard = onPayCard,
                                                        onIntent = onIntent,
                                                        categoryChartMinHeight = categoryChartMinHeight
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                fullWidthSpanCards.forEach { cardKey ->
                                    item(key = cardKey) {
                                        DailyBentoCardWrapper(
                                            title = resolveDailyCardTitle(cardKey),
                                            index = 0,
                                            totalCount = 1,
                                            isEditMode = isEditMode,
                                            modifier = Modifier.fillMaxWidth().animateItem().testTag("DailyCard_$cardKey"),
                                            onLongPress = { isEditMode = true },
                                            onMoveUp = {},
                                            onMoveDown = {}
                                        ) {
                                            DailyCardContent(
                                                cardKey = cardKey,
                                                budgetInfo = budgetInfo,
                                                state = state,
                                                periodExpenses = periodExpenses,
                                                isDark = isDark,
                                                onOpenRecalcSheet = onOpenRecalcSheet,
                                                onOpenBudgetDialog = onOpenBudgetDialog,
                                                onViewAllClick = onViewAllClick,
                                                onCategoryClick = onCategoryClick,
                                                onPayCard = onPayCard,
                                                onIntent = onIntent
                                            )
                                        }
                                    }
                                }
                            } else {
                                if (useRail) {
                                    item(key = "daily-single-column-header") {
                                        com.example.vibefinance.ui.common.PageContentEntrance("single-column-header") {
                                            DualColumnPaneHeader(
                                                title = stringResource(R.string.dual_column_left_title),
                                                subtitle = stringResource(R.string.dual_column_left_subtitle),
                                                modifier = Modifier
                                                    .padding(horizontal = 4.dp, vertical = 4.dp)
                                                    .testTag("DailySingleColumnHeader"),
                                                actions = headerActions
                                            )
                                        }
                                    }
                                }
                                effectiveCardOrder.forEachIndexed { index, cardKey ->
                                    item(key = cardKey) {
                                        DailyBentoCardWrapper(
                                            title = resolveDailyCardTitle(cardKey),
                                            index = index,
                                            totalCount = effectiveCardOrder.size,
                                            isEditMode = isEditMode,
                                            onLongPress = { isEditMode = true },
                                            onMoveUp = {
                                                if (index > 0) {
                                                    com.example.vibefinance.util.VibeHaptics.selection(hapticView)
                                                    val newOrder = effectiveCardOrder.toMutableList()
                                                    java.util.Collections.swap(newOrder, index, index - 1)
                                                    onIntent(com.example.vibefinance.ui.FinanceIntent.SetDailyCardOrder(newOrder))
                                                }
                                            },
                                            onMoveDown = {
                                                if (index < effectiveCardOrder.size - 1) {
                                                    com.example.vibefinance.util.VibeHaptics.selection(hapticView)
                                                    val newOrder = effectiveCardOrder.toMutableList()
                                                    java.util.Collections.swap(newOrder, index, index + 1)
                                                    onIntent(com.example.vibefinance.ui.FinanceIntent.SetDailyCardOrder(newOrder))
                                                }
                                            },
                                            modifier = Modifier.animateItem().testTag("DailyCard_$cardKey")
                                        ) {
                                            DailyCardContent(
                                                cardKey = cardKey,
                                                budgetInfo = budgetInfo,
                                                state = state,
                                                periodExpenses = periodExpenses,
                                                isDark = isDark,
                                                onOpenRecalcSheet = onOpenRecalcSheet,
                                                onOpenBudgetDialog = onOpenBudgetDialog,
                                                onViewAllClick = onViewAllClick,
                                                onCategoryClick = onCategoryClick,
                                                onPayCard = onPayCard,
                                                onIntent = onIntent
                                            )
                                        }
                                    }
                                }
                            }

                            // Bottom space
                            item(key = "daily-bottom-space") {
                                Spacer(modifier = Modifier.height(100.dp))
                            }
                        }
                        }
                        // The editor owns its staggered exit. Keep one slot while resizing and
                        // never compose a second transaction form to animate between widths.
                        if (addPane != null) {
                            Box(
                                Modifier.fillMaxSize()
                                    .padding(start = if (plan.editorBeside) plan.left + plan.gap else 0.dp,
                                        top = topContentPadding, bottom = 16.dp)
                                    .testTag("DailyAddPane")
                            ) { addPane() }
                        }
                      }
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyCardContent(
    cardKey: String,
    budgetInfo: DailyBudgetInfo,
    state: FinanceUiState,
    periodExpenses: List<com.example.vibefinance.data.entity.TransactionEntity>,
    isDark: Boolean,
    onOpenRecalcSheet: () -> Unit,
    onOpenBudgetDialog: () -> Unit,
    onViewAllClick: () -> Unit,
    onCategoryClick: (String) -> Unit,
    onPayCard: (Long) -> Unit,
    onIntent: (FinanceIntent) -> Unit,
    modifier: Modifier = Modifier,
    categoryChartMinHeight: Dp = 0.dp,
    trendExtraBarHeight: Dp = 0.dp
) {
    when (cardKey) {
        "daily-hero" -> {
            com.example.vibefinance.ui.common.PageContentEntrance("hero", modifier = modifier) {
                HeroDailyBudgetCard(budgetInfo, onOpenRecalcSheet, onOpenBudgetDialog)
            }
        }
        "daily-period" -> {
            com.example.vibefinance.ui.common.PageContentEntrance("period", delayMillis = 80, modifier = modifier) {
                WholeBudgetCard(
                    budget = budgetInfo.totalMonthlyBudget,
                    startDate = budgetInfo.startDate,
                    endDate = budgetInfo.endDate,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    onClick = onOpenBudgetDialog
                )
            }
        }
        "daily-category-budgets" -> {
            com.example.vibefinance.ui.common.PageContentEntrance("category-budgets", delayMillis = 100, modifier = modifier) {
                CategoryBudgetsCard(
                    budgetInfo = budgetInfo,
                    onOpenBudgetDialog = onOpenBudgetDialog,
                    onSaveCategoryBudgets = { limits ->
                        onIntent(FinanceIntent.SetCategoryBudgets(budgetInfo.startDate, budgetInfo.endDate, limits))
                    }
                )
            }
        }
        "daily-bento" -> {
            val screenWidthDp = LocalConfiguration.current.screenWidthDp
            val bentoSpacing = resolveBentoSpacing(screenWidthDp)

            Column(
                verticalArrangement = Arrangement.spacedBy(bentoSpacing),
                modifier = modifier.fillMaxWidth()
            ) {
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val bentoMaxWidth = maxWidth
                    val daysSide = minOf(((bentoMaxWidth - bentoSpacing) * 0.4f), 156.dp).coerceAtLeast(110.dp)
                    val candidateRestWidth = bentoMaxWidth - bentoSpacing - daysSide
                    val candidateRestPadding = (candidateRestWidth * 0.12f).coerceIn(12.dp, 18.dp) * 2
                    val candidateTextWidthPx = with(LocalDensity.current) { (candidateRestWidth - candidateRestPadding).toPx() }

                    val measurer = rememberTextMeasurer()
                    val measuringStyle = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)

                    val remText = formatBudgetCardAmount(budgetInfo.monthlyRemaining)
                    val spentText = formatBudgetCardAmount((budgetInfo.totalMonthlyBudget - budgetInfo.monthlyRemaining).coerceAtLeast(0.0))

                    val remWidthAt12 = measurer.measure(
                        text = AnnotatedString(remText),
                        style = measuringStyle.copy(fontSize = 12.sp),
                        softWrap = false,
                        maxLines = 1,
                    ).size.width
                    val spentWidthAt12 = measurer.measure(
                        text = AnnotatedString(spentText),
                        style = measuringStyle.copy(fontSize = 12.sp),
                        softWrap = false,
                        maxLines = 1,
                    ).size.width

                    var childReportedOverflow by remember { mutableStateOf(false) }

                    val shouldStack = shouldStackBento(
                        maxWidth = bentoMaxWidth,
                        bentoSpacing = bentoSpacing,
                        fontScale = LocalDensity.current.fontScale,
                        remTextWidthAt12sp = remWidthAt12.toFloat(),
                        spentTextWidthAt12sp = spentWidthAt12.toFloat(),
                        candidateAvailableWidthPx = candidateTextWidthPx
                    ) || childReportedOverflow

                    val totalPeriodDays = remember(budgetInfo.startDate, budgetInfo.endDate) {
                        calculatePeriodTotalDays(budgetInfo.startDate, budgetInfo.endDate)
                    }

                    val minMaxRow: @Composable (Modifier, androidx.compose.ui.unit.Dp) -> Unit = { rowModifier, cardHeight ->
                        Row(
                            modifier = rowModifier,
                            horizontalArrangement = Arrangement.spacedBy(bentoSpacing),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            com.example.vibefinance.ui.common.PageContentEntrance(
                                "lowest",
                                modifier = Modifier
                                    .weight(1f)
                                    .height(cardHeight)
                            ) {
                                MinMaxSpentCard(
                                    modifier = Modifier.fillMaxSize(), isMin = true,
                                    spends = periodExpenses, isDarkTheme = isDark
                                )
                            }
                            com.example.vibefinance.ui.common.PageContentEntrance(
                                "highest", delayMillis = 90,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(cardHeight)
                            ) {
                                MinMaxSpentCard(
                                    modifier = Modifier.fillMaxSize(), isMin = false,
                                    spends = periodExpenses, isDarkTheme = isDark
                                )
                            }
                        }
                    }

                    if (shouldStack) {
                        // Stacked Option B Bento mosaic: full-width remaining card above an asymmetric
                        // 2-column mosaic with DaysLeftCard (left tall) and lowest/highest day cards stacked right.
                        val mosaicSubCardHeight = 104.dp
                        val mosaicTotalHeight = mosaicSubCardHeight * 2 + bentoSpacing
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(bentoSpacing),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            com.example.vibefinance.ui.common.PageContentEntrance(
                                "remaining", delayMillis = 90,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                RestAndSpentBudgetCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(144.dp),
                                    remainingBudget = budgetInfo.monthlyRemaining,
                                    totalBudget = budgetInfo.totalMonthlyBudget,
                                    isDarkTheme = isDark,
                                    onOverflowChanged = { childReportedOverflow = it }
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(mosaicTotalHeight)
                                    .testTag("DailyBentoTripleRow"),
                                horizontalArrangement = Arrangement.spacedBy(bentoSpacing),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                com.example.vibefinance.ui.common.PageContentEntrance(
                                    "days", delayMillis = 150,
                                    modifier = Modifier
                                        .weight(0.46f)
                                        .fillMaxHeight()
                                ) {
                                    DaysLeftCard(
                                        modifier = Modifier.fillMaxSize(),
                                        daysLeft = budgetInfo.daysLeft,
                                        totalDays = totalPeriodDays,
                                        enforceSquare = false
                                    )
                                }
                                Column(
                                    modifier = Modifier
                                        .weight(0.54f)
                                        .fillMaxHeight(),
                                    verticalArrangement = Arrangement.spacedBy(bentoSpacing)
                                ) {
                                    com.example.vibefinance.ui.common.PageContentEntrance(
                                        "lowest",
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f)
                                    ) {
                                        MinMaxSpentCard(
                                            modifier = Modifier.fillMaxSize(),
                                            isMin = true,
                                            spends = periodExpenses,
                                            isDarkTheme = isDark
                                        )
                                    }
                                    com.example.vibefinance.ui.common.PageContentEntrance(
                                        "highest", delayMillis = 90,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f)
                                    ) {
                                        MinMaxSpentCard(
                                            modifier = Modifier.fillMaxSize(),
                                            isMin = false,
                                            spends = periodExpenses,
                                            isDarkTheme = isDark
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(bentoSpacing)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(daysSide),
                                horizontalArrangement = Arrangement.spacedBy(bentoSpacing),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                com.example.vibefinance.ui.common.PageContentEntrance(
                                    "remaining", delayMillis = 90,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                ) {
                                    RestAndSpentBudgetCard(
                                        modifier = Modifier.fillMaxSize(),
                                        remainingBudget = budgetInfo.monthlyRemaining,
                                        totalBudget = budgetInfo.totalMonthlyBudget,
                                        isDarkTheme = isDark,
                                        onOverflowChanged = { childReportedOverflow = it }
                                    )
                                }
                                com.example.vibefinance.ui.common.PageContentEntrance(
                                    "days", delayMillis = 150,
                                    modifier = Modifier.size(daysSide)
                                ) {
                                    DaysLeftCard(
                                        modifier = Modifier.fillMaxSize(),
                                        daysLeft = budgetInfo.daysLeft,
                                        totalDays = totalPeriodDays
                                    )
                                }
                            }
                            minMaxRow(Modifier.fillMaxWidth(), 128.dp)
                        }
                    }
                }
            }
        }
        "daily-transactions" -> {
            com.example.vibefinance.ui.common.PageContentEntrance("transactions", modifier = modifier) {
                TotalExpensesRow(state = state, onViewAllClick = onViewAllClick)
            }
        }
        "daily-spending-chart" -> {
            com.example.vibefinance.ui.common.PageContentEntrance("spending-chart", modifier = modifier) {
                DailySpendingLineChart(state = state, extraBarHeight = trendExtraBarHeight)
            }
        }
        "daily-category-chart" -> {
            com.example.vibefinance.ui.common.PageContentEntrance("category-chart", modifier = modifier) {
                CategoryDonutChart(state = state, onCategoryClick = onCategoryClick, minHeight = categoryChartMinHeight)
            }
        }
        "daily-calendar" -> {
            com.example.vibefinance.ui.common.PageContentEntrance("calendar", modifier = modifier) {
                SpendsCalendar(state = state, onPayCard = onPayCard, onIntent = onIntent)
            }
        }
    }
}

// The amount opens all history. Only the progress bar compares against the active period.
internal fun DailyBudgetInfo.periodUsageRatio(): Double =
    if (totalMonthlyBudget > 0.0) totalSpentThisMonth.coerceAtLeast(0.0) / totalMonthlyBudget else 0.0

@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TotalExpensesRow(
    state: FinanceUiState,
    onViewAllClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalCount = state.transactions.size
    val totalExpenses = state.budgetInfo?.totalSpentThisMonth?.coerceAtLeast(0.0)
        ?: run {
            val budgetAmounts = com.example.vibefinance.util.Reimbursements.effectiveBudgetAmounts(state.transactions)
            state.transactions.filter {
                it.toAccountId == null && !it.isExcludedFromDailyBudget && !it.isBalanceAdjustment &&
                    (it.amount > 0 || it.isReimbursement)
            }.sumOf { budgetAmounts[it] ?: it.amount }.coerceAtLeast(0.0)
        }
    val totalBudget = state.budgetInfo?.totalMonthlyBudget?.takeIf { it > 0.0 } ?: 0.0
    val periodUsage = state.budgetInfo?.periodUsageRatio() ?: 0.0
    val budgetUsedRatio = periodUsage.toFloat()
    val budgetUsedPct = (periodUsage * 100).toInt()
    val isOverBudget = periodUsage > 1.0
    val motion = com.example.vibefinance.ui.preferences.LocalExperience.current.motion
    val seen = com.example.vibefinance.ui.common.LocalTabContentEntranceState.current
    val alreadyEntered = seen?.revealed?.get("daily-total-expenses-bar") == true
    var barEntered by remember(seen) {
        mutableStateOf(motion == com.example.vibefinance.ui.preferences.MotionLevel.MINIMAL || alreadyEntered)
    }
    EntranceEffect(motion, seen) {
        when (motion) {
            com.example.vibefinance.ui.preferences.MotionLevel.MINIMAL -> {
                barEntered = true
                seen?.revealed?.set("daily-total-expenses-bar", true)
            }
            com.example.vibefinance.ui.preferences.MotionLevel.REDUCED -> {
                barEntered = true
                seen?.revealed?.set("daily-total-expenses-bar", true)
            }
            com.example.vibefinance.ui.preferences.MotionLevel.FULL -> {
                if (!barEntered) {
                    kotlinx.coroutines.delay(140L)
                    barEntered = true
                }
                seen?.revealed?.set("daily-total-expenses-bar", true)
            }
        }
    }
    val animatedBudgetRatio by animateFloatAsState(
        targetValue = if (barEntered) budgetUsedRatio.coerceIn(0f, 1f) else 0f,
        animationSpec = when (motion) {
            com.example.vibefinance.ui.preferences.MotionLevel.FULL -> com.example.vibefinance.theme.VibeMotion.slowSpatial()
            com.example.vibefinance.ui.preferences.MotionLevel.REDUCED -> com.example.vibefinance.theme.VibeMotion.slowEffects()
            com.example.vibefinance.ui.preferences.MotionLevel.MINIMAL -> snap()
        },
        label = "totalExpensesBarEntrance"
    )
    val badgeEntrance by animateFloatAsState(
        targetValue = if (barEntered) 1f else 0f,
        animationSpec = if (motion == com.example.vibefinance.ui.preferences.MotionLevel.MINIMAL)
            snap() else com.example.vibefinance.theme.VibeMotion.slowEffects(),
        label = "totalExpensesBadgeEntrance"
    )

    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val isCompact = screenWidthDp < 400
    val colorScheme = MaterialTheme.colorScheme
    val barColor = if (isOverBudget) colorScheme.error else colorScheme.primary

    val pressState = com.example.vibefinance.ui.common.rememberExpressiveCardPress(
        restingCorner = 24.dp,
        pressedCorner = 16.dp
    )

    Surface(
        color = colorScheme.surfaceContainerLow,
        shape = pressState.shape,
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .expressiveCardClickable(
                pressState = pressState,
                rippleColor = colorScheme.primary
            ) { onViewAllClick() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (isCompact) 16.dp else 20.dp, vertical = if (isCompact) 14.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                ) {
                    Surface(
                        shape = com.example.vibefinance.theme.ScallopBadgeShape,
                        color = colorScheme.secondaryContainer,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                                contentDescription = null,
                                tint = colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(18.dp).testTag("DailyExpenseReceipt").receiptPaperEntrance(colorScheme.onSecondaryContainer)
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.total_expenses),
                            style = MaterialTheme.typography.titleMediumEmphasized.copy(
                                fontFamily = androidx.compose.ui.text.font.FontFamily.SansSerif,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.transactions_logged_count, totalCount),
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = String.format(Locale.US, "$%,.2f", totalExpenses),
                        style = MaterialTheme.typography.headlineSmallEmphasized.copy(
                            fontFamily = androidx.compose.ui.text.font.FontFamily.SansSerif,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.3).sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (isOverBudget) colorScheme.error else colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = stringResource(R.string.view_details),
                        tint = colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
            }

            if (totalBudget > 0.0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LinearProgressIndicator(
                        progress = { animatedBudgetRatio.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .weight(1f)
                            .height(8.dp),
                        color = barColor,
                        trackColor = colorScheme.surfaceContainerHighest,
                        strokeCap = StrokeCap.Round,
                        gapSize = 4.dp
                    )
                    Surface(
                        shape = CircleShape,
                        color = if (isOverBudget) colorScheme.errorContainer else colorScheme.surfaceContainerHigh,
                        modifier = Modifier.graphicsLayer {
                            alpha = badgeEntrance.coerceIn(0f, 1f)
                            if (motion == com.example.vibefinance.ui.preferences.MotionLevel.FULL) {
                                val s = 0.85f + 0.15f * badgeEntrance
                                scaleX = s
                                scaleY = s
                            }
                        }
                    ) {
                        Text(
                            text = stringResource(R.string.budget_used_ratio_format, budgetUsedPct),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = if (isOverBudget) colorScheme.onErrorContainer else colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

private fun blendColors(colorA: Color, colorB: Color, angle: Float): Color {
    val a = angle.coerceIn(0f, 1f)
    return Color(
        red = colorA.red * (1f - a) + colorB.red * a,
        green = colorA.green * (1f - a) + colorB.green * a,
        blue = colorA.blue * (1f - a) + colorB.blue * a,
        alpha = colorA.alpha * (1f - a) + colorB.alpha * a
    )
}



/**
 * Expressive categorical color palette for the daily donut chart.
 * Uses unified ChartColors for 100% color scheme consistency across all 4 pages.
 */
fun getDailySemanticCategoryColor(category: String, isDark: Boolean): Color? =
    com.example.vibefinance.theme.ChartColors.getSemanticCategoryColor(category, isDark)

fun getDailyFallbackPalette(isDark: Boolean): List<Color> =
    com.example.vibefinance.theme.ChartColors.getFallbackPalette(isDark)

fun buildDailyCategoryColorMap(
    categories: List<String>,
    isDark: Boolean,
    primaryColor: Color
): Map<String, Color> =
    com.example.vibefinance.theme.ChartColors.buildCategoryColorMap(categories, isDark, primaryColor)

data class VibeInsight(
    val title: String,
    val message: String,
    val color: Color,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)

@Preview(name = "Daily Bento Standard Side-by-Side Light (380dp)", showBackground = true, widthDp = 380)
@Composable
fun PreviewDailyBentoSideBySide() {
    MaterialTheme(colorScheme = lightColorScheme()) {
        Box(modifier = Modifier.padding(16.dp)) {
            val bentoSpacing = 16.dp
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp),
                horizontalArrangement = Arrangement.spacedBy(bentoSpacing),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RestAndSpentBudgetCard(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    remainingBudget = 2439.5,
                    totalBudget = 2500.0,
                    isDarkTheme = false
                )
                DaysLeftCard(
                    modifier = Modifier.size(140.dp),
                    daysLeft = 18,
                    totalDays = 30
                )
            }
        }
    }
}

@Preview(name = "Daily Bento Narrow Stacked (320dp)", showBackground = true, widthDp = 320)
@Composable
fun PreviewDailyBentoNarrowStacked() {
    MaterialTheme(colorScheme = lightColorScheme()) {
        Box(modifier = Modifier.padding(12.dp)) {
            val bentoSpacing = 12.dp
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(bentoSpacing),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                RestAndSpentBudgetCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(144.dp),
                    remainingBudget = -12345.67,
                    totalBudget = 3000.0,
                    isDarkTheme = false
                )
                DaysLeftCard(
                    modifier = Modifier.size(140.dp),
                    daysLeft = 5,
                    totalDays = 30
                )
            }
        }
    }
}

@Preview(name = "Daily Bento High Font Scale (1.5x) Stacked", showBackground = true, widthDp = 360, fontScale = 1.5f)
@Composable
fun PreviewDailyBentoHighFontScaleStacked() {
    MaterialTheme(colorScheme = lightColorScheme()) {
        Box(modifier = Modifier.padding(12.dp)) {
            val bentoSpacing = 12.dp
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(bentoSpacing),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                RestAndSpentBudgetCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(144.dp),
                    remainingBudget = -1234567.89,
                    totalBudget = 5000.0,
                    isDarkTheme = false
                )
                DaysLeftCard(
                    modifier = Modifier.size(140.dp),
                    daysLeft = 12,
                    totalDays = 30
                )
            }
        }
    }
}

@Preview(name = "Daily Bento Dark Theme Side-by-Side", showBackground = true, widthDp = 380)
@Composable
fun PreviewDailyBentoDark() {
    MaterialTheme(colorScheme = darkColorScheme()) {
        Box(modifier = Modifier.padding(16.dp)) {
            val bentoSpacing = 16.dp
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp),
                horizontalArrangement = Arrangement.spacedBy(bentoSpacing),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RestAndSpentBudgetCard(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    remainingBudget = 1800.0,
                    totalBudget = 2500.0,
                    isDarkTheme = true
                )
                DaysLeftCard(
                    modifier = Modifier.size(140.dp),
                    daysLeft = 20,
                    totalDays = 30
                )
            }
        }
    }
}

// Keep the feed measured for scroll restoration, but remove hidden cards from hit testing.
private fun Modifier.dailyVisibility(opacity: androidx.compose.runtime.State<Float>) =
    layout { measurable, constraints ->
        val content = measurable.measure(constraints)
        layout(content.width, content.height) {
            if (opacity.value > 0f) content.placeWithLayer(0, 0) { alpha = opacity.value }
        }
    }
