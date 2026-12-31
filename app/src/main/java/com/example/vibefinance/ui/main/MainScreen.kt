@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class
)

package com.example.vibefinance.ui.main

import com.example.vibefinance.ui.common.MotionSection
import com.example.vibefinance.ui.motion.paneEntrance
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.draw.rotate
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Sync
import com.example.vibefinance.ui.components.AppButtonDefaults

import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.rememberModalBottomSheetState
import com.example.vibefinance.ui.components.AppModalBottomSheet
import com.example.vibefinance.ui.components.ExpressiveConnectedButtonGroup
import com.example.vibefinance.ui.components.RollingNumberText
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.Image
import android.graphics.Bitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.vectorResource
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.graphics.vector.ImageVector
import android.content.res.Resources
import com.example.vibefinance.theme.LocalIsDarkTheme
import com.example.vibefinance.theme.MotionTokens
import com.example.vibefinance.ui.accounts.AssetEditorHost
import com.example.vibefinance.ui.accounts.assetEditorBackgroundMotion
import com.example.vibefinance.ui.accounts.rememberAssetEditorState
import com.example.vibefinance.ui.recurring.SubscriptionEntryHost
import com.example.vibefinance.ui.recurring.rememberSubscriptionEditorState
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.clearAndSetSemantics

import com.example.vibefinance.ui.components.rememberCompletePressProgress
import com.example.vibefinance.ui.components.connectedSpatialMotion
import com.example.vibefinance.ui.components.completePressShape

import com.example.vibefinance.ui.components.CompletePressButton

import com.example.vibefinance.ui.common.ScrollBlurContainer
import com.example.vibefinance.ui.common.horizontalFadingEdge
import androidx.compose.ui.platform.testTag
import com.example.vibefinance.ui.common.verticalFadingEdge
import com.example.vibefinance.ui.components.SubtleGlass
import com.example.vibefinance.ui.components.SubtleGlassTransition
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.produceState
import com.example.vibefinance.ui.home.RecalcBudgetSheet
import android.widget.Toast
import com.example.vibefinance.data.currency.ExchangeRateLoader
import com.example.vibefinance.data.currency.ExchangeRateRepository
import com.example.vibefinance.data.currency.ExchangeRateResult
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.togetherWith
import androidx.compose.animation.fadeIn
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.foundation.layout.ime
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.ripple
import com.example.vibefinance.ui.components.AppSwitch
import androidx.compose.foundation.selection.toggleable
import com.example.vibefinance.ui.components.rememberConnectedButtonColorMotion
import com.example.vibefinance.ui.components.ConnectedButtonRipple
import com.example.vibefinance.util.VibeHaptics
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.draw.shadow
import com.example.vibefinance.ui.common.bouncyClickable
import com.example.vibefinance.ui.common.pressBounce
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import com.example.vibefinance.util.rememberVibeHapticFeedback
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalView
import android.view.SoundEffectConstants
import androidx.compose.material.icons.filled.Paid
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.animation.animateContentSize
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material.icons.filled.Savings
import com.example.vibefinance.ui.components.TapIconEffect
import com.example.vibefinance.ui.components.rememberTapIconMotion
import com.example.vibefinance.ui.components.transactionFabIconMotion
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import androidx.compose.animation.core.updateTransition
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.delay
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import com.example.vibefinance.data.entity.AccountEntity
import com.example.vibefinance.data.InMemoryDatabase
import com.example.vibefinance.service.PendingPayment
import com.example.vibefinance.service.PendingPaymentStore
import com.example.vibefinance.data.entity.AccountType
import com.example.vibefinance.ui.home.CategoryIcon
import com.example.vibefinance.ui.components.AnimatedCategoryIcon
import com.example.vibefinance.ui.components.AnimatedAddCategoryIcon
import androidx.compose.foundation.clickable
import kotlinx.coroutines.coroutineScope
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AppBarRow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.FloatingActionButtonMenu
import androidx.compose.material3.FloatingActionButtonMenuItem
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.ToggleFloatingActionButton
import androidx.compose.material3.ToggleFloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationItemIconPosition
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.ShortNavigationBarItemDefaults
import androidx.compose.material.icons.filled.AutoMode
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AutoMode
import androidx.compose.material3.RadioButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import com.example.vibefinance.ui.preferences.PrivacyText as Text
import androidx.compose.ui.res.stringResource
import com.example.vibefinance.R
import com.example.vibefinance.ui.AppLanguage
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import com.example.vibefinance.ui.components.KeyboardButton
import com.example.vibefinance.ui.components.KeyboardButtonType
import com.example.vibefinance.ui.components.GlassmorphicCard
import com.example.vibefinance.ui.components.VibeFinanceIcon
import androidx.compose.material3.Surface
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarDuration
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import com.example.vibefinance.ui.home.LocalAmbientMotionEnabled
import androidx.compose.runtime.toMutableStateList
import androidx.compose.foundation.horizontalScroll
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.draw.scale
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import com.example.vibefinance.util.CurrencyEngine
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.vibefinance.data.repository.DailyBudgetInfo
import com.example.vibefinance.theme.ThemeMode
import com.example.vibefinance.ui.FinanceIntent
import com.example.vibefinance.ui.FinanceUiState
import com.example.vibefinance.ui.FinanceUiEvent
import com.example.vibefinance.ui.FinanceViewModel
import com.example.vibefinance.ui.accounts.AccountsScreen
import com.example.vibefinance.ui.components.ObsidianGradientBackground
import com.example.vibefinance.ui.components.FlyingCashOverlay
import com.example.vibefinance.ui.components.EasterEggTriggerDetector
import com.example.vibefinance.ui.history.HistoryScreen
import com.example.vibefinance.ui.home.HomeScreen
import com.example.vibefinance.ui.home.LocalPeriodSpendingMap
import com.example.vibefinance.ui.home.PeriodSpendingMapHostState
import com.example.vibefinance.ui.home.PeriodSpendingMapOverlay
import java.time.Instant
import java.time.ZoneId
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.roundToInt
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Palette
import com.example.vibefinance.ui.components.datepicker.DatePicker
import com.example.vibefinance.ui.components.datepicker.CalendarState
import com.example.vibefinance.ui.components.datepicker.CalendarSelectionMode
import com.example.vibefinance.ui.components.datepicker.selectedDatesFormatted
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.draw.drawWithContent
import com.example.vibefinance.ui.recurring.RecurringScreen
import androidx.compose.runtime.saveable.rememberSaveable
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

import com.example.vibefinance.ui.radar.RadarScreen
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.outlined.GpsFixed

enum class TabItem { HOME, ACCOUNTS, RECURRING, HISTORY }

private enum class EntryGuideStep { CATEGORY, SOURCE, DESTINATION }

enum class TransactionMode {
    EXPENSE,
    INCOME,
    TRANSFER
}

private data class TopBarPageText(val primary: String, val supporting: String)

@Composable
private fun topBarPageText(tab: TabItem, state: FinanceUiState): TopBarPageText {
    val primary = when (tab) {
        TabItem.HOME -> stringResource(R.string.topbar_vibe_overview)
        TabItem.ACCOUNTS -> stringResource(R.string.topbar_assets_cards)
        TabItem.RECURRING -> stringResource(R.string.subscriptions_title)
        TabItem.HISTORY -> stringResource(R.string.topbar_activity_history)
    }
    val translation = when (tab) {
        TabItem.HOME -> stringResource(R.string.topbar_alt_vibe_overview)
        TabItem.ACCOUNTS -> stringResource(R.string.topbar_alt_assets_cards)
        TabItem.RECURRING -> stringResource(R.string.topbar_alt_subscriptions)
        TabItem.HISTORY -> stringResource(R.string.topbar_alt_activity_history)
    }
    val detail = when (tab) {
        TabItem.HOME -> stringResource(R.string.topbar_daily_flow)
        TabItem.ACCOUNTS -> stringResource(R.string.topbar_cards_assets_count, state.accounts.size)
        TabItem.RECURRING -> stringResource(R.string.active_count_format, state.subscriptions.size)
        TabItem.HISTORY -> stringResource(R.string.topbar_transactions_logged, state.transactions.size)
    }
    return TopBarPageText(primary, "$translation · $detail")
}

@Composable
internal fun ExpressiveCollapsingTopBar(
    selectedTab: TabItem,
    state: FinanceUiState,
    isExpanded: Boolean,
    hazeState: HazeState,
    backgroundObscured: Boolean,
    actions: @Composable RowScope.() -> Unit,
    modifier: Modifier = Modifier,
    canNavigateBack: Boolean = false,
    onNavigateBack: () -> Unit = {},
    showBrandPill: Boolean = true,
    onAppIconEasterEggTrigger: () -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    val topBlurIntensity = com.example.vibefinance.ui.preferences.LocalExperience.current.blur
    val topRowHeight = 64.dp +
        32.dp * (LocalDensity.current.fontScale - 1f).coerceAtLeast(0f)
    val springFloat = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )
    val specularEdge = Brush.horizontalGradient(
        0f to Color.Transparent,
        0.22f to colors.outlineVariant.copy(alpha = 0.18f),
        0.50f to colors.surfaceTint.copy(alpha = 0.25f),
        0.78f to colors.outlineVariant.copy(alpha = 0.18f),
        1f to Color.Transparent
    )

    val easterEggDetector = remember { EasterEggTriggerDetector(requiredTaps = 5, timeoutMillis = 1800L) }
    val iconScale = remember { Animatable(1f) }
    val iconRotation = remember { Animatable(0f) }
    val iconScope = rememberCoroutineScope()
    val iconFeedbackView = androidx.compose.ui.platform.LocalView.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("MainTopBar")
            .hazeEffect(
                state = hazeState,
                style = SubtleGlass.style(colors.surface, topBlurIntensity),
                block = { blurEnabled = !backgroundObscured && topBlurIntensity > 0f }
            )
            .background(colors.surface.copy(alpha = 0.90f))
            .drawWithContent {
                drawContent()
                drawLine(
                    brush = specularEdge,
                    start = Offset(0f, size.height - 1.dp.toPx()),
                    end = Offset(size.width, size.height - 1.dp.toPx()),
                    strokeWidth = 1.dp.toPx()
                )
            }
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(topRowHeight)
                .padding(start = 4.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (canNavigateBack) {
                IconButton(onClick = onNavigateBack) {
                    Icon(Icons.Default.ArrowBack, contentDescription = stringResource(R.string.nav_back))
                }
            } else if (showBrandPill) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = false, radius = 24.dp)
                        ) {
                            val now = android.os.SystemClock.uptimeMillis()
                            val triggered = easterEggDetector.registerTap(now)
                            iconScope.launch {
                                iconScale.animateTo(0.85f, spring(stiffness = Spring.StiffnessHigh))
                                iconScale.animateTo(
                                    1f,
                                    com.example.vibefinance.theme.VibeMotion.defaultSpatial()
                                )
                            }
                            if (triggered) {
                                com.example.vibefinance.util.VibeHaptics.successConfirm(iconFeedbackView)
                                iconScope.launch {
                                    iconRotation.snapTo(0f)
                                    iconRotation.animateTo(
                                        360f,
                                        com.example.vibefinance.theme.VibeMotion.defaultSpatial()
                                    )
                                }
                                onAppIconEasterEggTrigger()
                            } else {
                                com.example.vibefinance.util.VibeHaptics.lightTick(iconFeedbackView)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        modifier = Modifier
                            .size(36.dp)
                            .graphicsLayer {
                                scaleX = iconScale.value
                                scaleY = iconScale.value
                                rotationZ = iconRotation.value
                            },
                        shape = CircleShape,
                        color = colors.primaryContainer,
                        border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.3f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            VibeFinanceIcon(
                                size = 22.dp,
                                showBackground = false
                            )
                        }
                    }
                }
            }

            AnimatedContent(
                targetState = if (isExpanded) null else selectedTab,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = if (showBrandPill || canNavigateBack) 0.dp else 16.dp),
                contentAlignment = Alignment.CenterStart,
                transitionSpec = {
                    val enter = fadeIn(animationSpec = springFloat) + slideInVertically(
                        animationSpec = com.example.vibefinance.theme.VibeMotion.defaultSpatial()
                    ) { -it / 2 }
                    val exit = fadeOut(animationSpec = springFloat) + slideOutVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ) { it / 2 }
                    (enter togetherWith exit).using(
                        SizeTransform(clip = false) { _, _ ->
                            spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        }
                    )
                },
                label = "topRowBrandToCompactTitle"
            ) { compactTab ->
                if (compactTab == null) {
                    if (showBrandPill) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                    }
                } else {
                    val page = topBarPageText(compactTab, state)
                    Column {
                        Text(
                            text = page.primary,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                        Text(
                            text = page.supporting,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                    }
                }
            }
            actions()
        }

        AnimatedVisibility(
            visible = isExpanded,
            enter = expandVertically(
                expandFrom = Alignment.Top,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) + fadeIn(animationSpec = springFloat) + slideInVertically(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) { -it / 4 },
            exit = shrinkVertically(
                shrinkTowards = Alignment.Top,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) + fadeOut(animationSpec = springFloat) + slideOutVertically(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) { -it / 4 }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("MainSecondaryTopBar")
                    .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Line 1: Primary Title (Finance Overview) with energetic medium-bouncy vertical spring
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        val enter = fadeIn(animationSpec = springFloat) + slideInVertically(
                            animationSpec = com.example.vibefinance.theme.VibeMotion.defaultSpatial()
                        ) { -it / 2 }
                        val exit = fadeOut(animationSpec = springFloat) + slideOutVertically(
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMedium
                            )
                        ) { it / 2 }
                        enter togetherWith exit
                    },
                    label = "largePagePrimaryTitle"
                ) { tab ->
                    val page = topBarPageText(tab, state)
                    Text(
                        text = page.primary,
                        fontSize = 26.sp,
                        lineHeight = 32.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                }

                // Line 2: Supporting Subtitle (English word / subtext below) with separate, staggered softer spring
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        val enter = fadeIn(
                            animationSpec = tween(
                                durationMillis = 260,
                                delayMillis = 65,
                                easing = FastOutSlowInEasing
                            )
                        ) + slideInVertically(
                            animationSpec = com.example.vibefinance.theme.VibeMotion.slowSpatial()
                        ) { -it * 3 / 4 }
                        val exit = fadeOut(
                            animationSpec = tween(durationMillis = 140)
                        ) + slideOutVertically(
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        ) { it * 3 / 4 }
                        enter togetherWith exit
                    },
                    label = "largePageSupportingTitle"
                ) { tab ->
                    val page = topBarPageText(tab, state)
                    Text(
                        text = page.supporting,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MainScreen(
    viewModel: FinanceViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptic = rememberVibeHapticFeedback()
    val hapticView = androidx.compose.ui.platform.LocalView.current
    // Cache history ranking while the page is loaded, not during every sheet's first frame.
    val categoryFrequency = remember(state.transactions) {
        state.transactions.groupingBy { it.category }.eachCount()
    }
    val accountFrequency = remember(state.transactions) {
        state.transactions.groupingBy { it.accountId }.eachCount()
    }
    var selectedTab by rememberSaveable { mutableStateOf(TabItem.HOME) }
    var historyAccountFilterId by rememberSaveable { mutableStateOf<Long?>(null) }
    var historyCategoryFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var requestedHistoryDetailId by rememberSaveable { mutableStateOf<Long?>(null) }
    val periodSpendingMap = remember { PeriodSpendingMapHostState() }
    LaunchedEffect(selectedTab) {
        if (selectedTab != TabItem.HOME) periodSpendingMap.dismiss()
    }
    LaunchedEffect(state.categoryMergeRules) {
        historyCategoryFilter = historyCategoryFilter?.let {
            state.categoryMergeRules.resolve(it, com.example.vibefinance.data.entity.CategoryKind.EXPENSE)
        }
    }
    val requestedIncomeReminder by viewModel.requestedIncomeReminder.collectAsStateWithLifecycle()
    var historyEditorActive by remember { mutableStateOf(false) }
    val requestedTab by viewModel.requestedTab.collectAsStateWithLifecycle()
    val requestedPaymentCategory by viewModel.requestedPaymentCategory.collectAsStateWithLifecycle()
    var editingPaymentCategoryId by rememberSaveable { mutableStateOf<String?>(null) }
    var savingPaymentCategory by remember { mutableStateOf(false) }
    var paymentCategoryError by remember { mutableStateOf(false) }
    val paymentCategoryScope = rememberCoroutineScope()
    LaunchedEffect(requestedPaymentCategory) {
        requestedPaymentCategory?.let {
            editingPaymentCategoryId = it
            paymentCategoryError = false
            viewModel.clearRequestedPaymentCategory()
        }
    }
    val notificationTransactions by com.example.vibefinance.data.InMemoryDatabase.transactions.collectAsStateWithLifecycle()
    val paymentCategoryTransaction = notificationTransactions.firstOrNull {
        it.groupId == "notification:$editingPaymentCategoryId"
    }
    LaunchedEffect(editingPaymentCategoryId, paymentCategoryTransaction, state.isLoading) {
        if (editingPaymentCategoryId != null && !state.isLoading && paymentCategoryTransaction == null) {
            editingPaymentCategoryId = null
            android.widget.Toast.makeText(context, R.string.nf_transaction_unavailable, android.widget.Toast.LENGTH_SHORT).show()
        }
    }
    LaunchedEffect(requestedTab) {
        requestedTab?.let {
            selectedTab = it
            viewModel.clearRequestedTab()
        }
    }
    var budgetSheetDestination by rememberSaveable { mutableStateOf(BudgetSheetDestination.NONE) }
    val showBudgetDialog = budgetSheetDestination.showsSettings
    val budgetConfigurationOnly = budgetSheetDestination == BudgetSheetDestination.EDIT_PERIOD
    val showNewPeriodSheet = budgetSheetDestination == BudgetSheetDestination.NEW_PERIOD
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var showInterceptedNotifications by rememberSaveable { mutableStateOf(false) }
    var homeFabMenuExpanded by rememberSaveable { mutableStateOf(false) }
    var openReceiptScannerOnAdd by rememberSaveable { mutableStateOf(false) }
    val dailyFabIconMotion = transactionFabIconMotion(showAddDialog)
    var showAddRecurringSheet by remember { mutableStateOf(false) }
    var showLoadingIndicator by remember { mutableStateOf(false) }
    var prefilledTransferCardId by rememberSaveable { mutableStateOf<Long?>(null) }
    var activeTransactionMode by rememberSaveable { mutableStateOf(TransactionMode.EXPENSE) }
    val snackbarHostState = remember { SnackbarHostState() }
    val pendingPayments by PendingPaymentStore.pending.collectAsStateWithLifecycle()
    var deferredPaymentIds by remember { mutableStateOf(emptySet<String>()) }
    var savingPaymentId by remember { mutableStateOf<String?>(null) }
    var settlingEditorPaymentId by remember { mutableStateOf<String?>(null) }
    val assetEditorState = rememberAssetEditorState()
    val assetDraft = com.example.vibefinance.ui.accounts.rememberAssetEditorDraft(state, assetEditorState)
    LaunchedEffect(selectedTab) {
        if (selectedTab != TabItem.ACCOUNTS && assetEditorState.overviewAccountId != null) {
            assetEditorState.close()
            assetEditorState.closeOverview()
        }
    }
    val subscriptionEditorState = rememberSubscriptionEditorState()
    val recurringFabIconMotion = transactionFabIconMotion(subscriptionEditorState.isOpen)
    val accountSaveResult by viewModel.accountSaveResult.collectAsStateWithLifecycle()
    val pendingChoiceScope = rememberCoroutineScope()
    LaunchedEffect(context) { PendingPaymentStore.initialize(context) }
    val paymentToChoose = if (assetEditorState.isOpen || editingPaymentCategoryId != null) null
        else pendingPayments.firstOrNull {
            it.id !in deferredPaymentIds &&
                it.id != settlingEditorPaymentId
        }

    // Scroll state tracking
    val density = LocalDensity.current
    var measuredBottomBarHeightPx by remember { mutableFloatStateOf(0f) }

    var isFabExpanded by remember { mutableStateOf(true) }
    var isNavBarVisible by remember { mutableStateOf(true) }
    val dailyListState = androidx.compose.foundation.lazy.rememberLazyListState()
    val assetsListState = androidx.compose.foundation.lazy.rememberLazyListState()
    val recurringListState = androidx.compose.foundation.lazy.rememberLazyListState()
    val historyListState = androidx.compose.foundation.lazy.rememberLazyListState()
    val activePageListState = when (selectedTab) {
        TabItem.HOME -> dailyListState
        TabItem.ACCOUNTS -> assetsListState
        TabItem.RECURRING -> recurringListState
        TabItem.HISTORY -> historyListState
    }
    val topBarState = rememberPageTopBarState(activePageListState)
    val hazeState = rememberHazeState()
    val overlayTopBar = LocalConfiguration.current.screenWidthDp < 600

    val navBarOffsetY by animateDpAsState(
        targetValue = if (isNavBarVisible) 0.dp else 140.dp,
        animationSpec = spring(stiffness = Spring.StiffnessLow, dampingRatio = Spring.DampingRatioNoBouncy),
        label = "navBarOffsetY"
    )

    val navBarInsetsBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val fabMaxTranslation = if (measuredBottomBarHeightPx > 0f) {
        (with(density) { measuredBottomBarHeightPx.toDp() } - navBarInsetsBottom).coerceIn(60.dp, 96.dp)
    } else {
        80.dp
    }

    val fabOffsetY by animateDpAsState(
        targetValue = if (isNavBarVisible) 0.dp else fabMaxTranslation,
        animationSpec = spring(stiffness = Spring.StiffnessLow, dampingRatio = Spring.DampingRatioNoBouncy),
        label = "fabOffsetY"
    )

    val nestedScrollConnection = remember(showAddDialog, topBarState) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (showAddDialog) {
                    return Offset.Zero
                }
                val delta = available.y
                topBarState.onScroll(delta)
                
                // M3 Motion: Scroll down slides Navigation Bar off-screen, scroll up slides on-screen
                if (delta < -8f) {
                    isFabExpanded = false
                    isNavBarVisible = false
                } else if (delta > 8f) {
                    isFabExpanded = true
                    isNavBarVisible = true
                }
 
                return Offset.Zero
            }
        }
    }

    // Reset navigation/FAB visibility when changing tabs; the title follows each page's position.
    LaunchedEffect(selectedTab) {
        isFabExpanded = true
        isNavBarVisible = true
    }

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

    var showRecalcSheet by remember { mutableStateOf(false) }
    var isRecalcSheetMandatory by remember { mutableStateOf(false) }

    // --- PREDICTIVE BACK NAVIGATION HANDLERS ---
    // If user is on a secondary tab (History, Recurring, Assets, Radar), predictive back returns to HOME
    var tabBackProgress by remember { mutableFloatStateOf(0f) }
    val animatedTabBackProgress by animateFloatAsState(
        targetValue = tabBackProgress,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "tabBackProgress"
    )

    val isAnyModalActive = assetEditorState.isOpen || subscriptionEditorState.isOpen || editingPaymentCategoryId != null || showBudgetDialog || showAddDialog || showInterceptedNotifications || showAddRecurringSheet || showRecalcSheet || showNewPeriodSheet || state.importPreview != null
    val requestedOccurrence by viewModel.requestedCalendarOccurrence.collectAsStateWithLifecycle()
    if (requestedOccurrence != null && !state.isLoading) {
        val pending by com.example.vibefinance.service.CalendarCashflowNotification.dueItems.collectAsStateWithLifecycle()
        pending.firstOrNull { it.occurrenceKey == requestedOccurrence }?.let { item ->
            com.example.vibefinance.ui.calendar.CalendarConfirmationDialog(
                item, state.accounts, viewModel::dispatch
            ) { viewModel.requestCalendarOccurrence(null) }
        }
    }
    LaunchedEffect(requestedIncomeReminder, state.isLoading) {
        if (requestedIncomeReminder && !state.isLoading) {
            viewModel.clearRequestedIncomeReminder()
            if (isAnyModalActive || paymentToChoose != null || (selectedTab == TabItem.HISTORY && historyEditorActive)) {
                Toast.makeText(context, R.string.income_reminder_draft, Toast.LENGTH_SHORT).show()
            } else {
                if (selectedTab != TabItem.HOME && selectedTab != TabItem.HISTORY) selectedTab = TabItem.HOME
                prefilledTransferCardId = null
                activeTransactionMode = TransactionMode.INCOME
                showAddDialog = true
            }
        }
    }
    val isAnySheetOpen = showRecalcSheet || showNewPeriodSheet
    // One bounded clock for depth, read in the layer rather than recomposing the page each frame.
    val sheetDepthProgress = animateFloatAsState(
        targetValue = if (isAnySheetOpen) 1f else 0f,
        animationSpec = MotionTokens.emphasizedEnter(220),
        label = "sheetDepthProgress"
    )
    val windowFocused = androidx.compose.ui.platform.LocalWindowInfo.current.isWindowFocused
    val isBackgroundObscured by remember(isAnyModalActive, paymentToChoose, windowFocused) {
        derivedStateOf {
            !windowFocused || isAnyModalActive || paymentToChoose != null || sheetDepthProgress.value > 0f
        }
    }
    LaunchedEffect(selectedTab, showAddDialog) {
        if (selectedTab != TabItem.HOME || showAddDialog) {
            homeFabMenuExpanded = false
        }
    }
    androidx.activity.compose.PredictiveBackHandler(
        enabled = homeFabMenuExpanded && selectedTab == TabItem.HOME && !isAnyModalActive
    ) { progressFlow ->
        try {
            progressFlow.collect { }
            homeFabMenuExpanded = false
        } catch (_: kotlinx.coroutines.CancellationException) {
            // gesture cancelled
        }
    }
    androidx.activity.compose.PredictiveBackHandler(
        enabled = selectedTab != TabItem.HOME && !isAnyModalActive
    ) { progressFlow ->
        try {
            progressFlow.collect { backEvent ->
                tabBackProgress = backEvent.progress
            }
            selectedTab = TabItem.HOME
        } catch (e: kotlinx.coroutines.CancellationException) {
            // gesture cancelled
        } finally {
            tabBackProgress = 0f
        }
    }

    val periodEndExclusive = remember(budgetInfo.endDate) {
        if (budgetInfo.endDate > 0L) {
            Instant.ofEpochMilli(budgetInfo.endDate).atZone(ZoneId.systemDefault()).toLocalDate()
                .plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        } else 0L
    }
    val isPeriodEnded = budgetInfo.totalMonthlyBudget > 0 &&
        (budgetInfo.daysLeft <= 0 || (periodEndExclusive > 0L && System.currentTimeMillis() >= periodEndExclusive))

    // Automatic New-Day Rollover Recalculation & Period Ended Trigger
    val entranceGate = com.example.vibefinance.ui.common.LocalEntranceGate.current
    val prefs = remember(context) { com.example.vibefinance.util.CoordinatedPreferences.get(context, "vibefinance_prefs") }
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val autoSheetScope = rememberCoroutineScope()
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                deferredPaymentIds = emptySet()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var hasAutoTriggeredForSession by remember { mutableStateOf(false) }

    fun computeYesterdayRemainingBudget(): Double {
        if (budgetInfo.totalMonthlyBudget <= 0 || budgetInfo.startDate <= 0 || budgetInfo.endDate <= 0) return 0.0
        return budgetInfo.cumulativePastLeftover
    }

    fun checkAndTriggerAutoSheets() {
        if (hasAutoTriggeredForSession || assetEditorState.isOpen) return
        autoSheetScope.launch {
            entranceGate?.let { gate -> snapshotFlow { gate.value }.first { it } }
            delay(400L) // Let the first cards settle before covering them with a sheet.
            if (hasAutoTriggeredForSession) return@launch
            if (assetEditorState.isOpen) return@launch
            if (isPeriodEnded) {
                hasAutoTriggeredForSession = true
                budgetSheetDestination = BudgetSheetDestination.NEW_PERIOD
            } else {
                val currentDateStr = java.time.LocalDate.now().toString()
                val lastCheckedDate = prefs.getString("last_daily_recalc_date", "")
                if (lastCheckedDate != currentDateStr && budgetInfo.totalMonthlyBudget > 0 && budgetInfo.daysLeft > 0) {
                    val yesterdayLeft = computeYesterdayRemainingBudget()
                    val autoRemember = prefs.getBoolean("auto_apply_recalc_choice", false)
                    if (yesterdayLeft <= 0.001 || autoRemember) {
                        hasAutoTriggeredForSession = true
                        prefs.edit().putString("last_daily_recalc_date", currentDateStr).apply()
                    } else {
                        hasAutoTriggeredForSession = true
                        isRecalcSheetMandatory = true
                        showRecalcSheet = true
                    }
                }
            }
        }
    }

    LaunchedEffect(state.isLoading, isPeriodEnded) {
        if (!state.isLoading) {
            checkAndTriggerAutoSheets()
        }
    }

    // Avoid a loading flash when local data is ready almost immediately.
    LaunchedEffect(state.isLoading) {
        showLoadingIndicator = false
        if (state.isLoading) {
            delay(250)
            showLoadingIndicator = true
        }
    }

    DisposableEffect(lifecycleOwner, budgetInfo.totalMonthlyBudget, isPeriodEnded) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                if (!state.isLoading) {
                    checkAndTriggerAutoSheets()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }



    val feedbackView = androidx.compose.ui.platform.LocalView.current
    val batchResult by viewModel.batchResult.collectAsState()
    val reimbursementResult by viewModel.reimbursementResult.collectAsState()
    val transactionEditResult by viewModel.transactionEditResult.collectAsState()
    // Event listener for MVI one-use toasts
    LaunchedEffect(Unit) {
        viewModel.uiEvents.collect { event ->
            when (event) {
                is FinanceUiEvent.ShowToast -> {
                    Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
                }
                is FinanceUiEvent.ShowSnackbar -> {
                    val result = snackbarHostState.showSnackbar(
                        message = event.message,
                        actionLabel = event.actionLabel,
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed && event.actionIntent != null) {
                        viewModel.dispatch(event.actionIntent)
                    }
                }
                FinanceUiEvent.HapticSuccess -> com.example.vibefinance.util.VibeHaptics.successConfirm(feedbackView)
                FinanceUiEvent.SeedCompleted -> {
                    // Seed completed successfully
                }
            }
        }
    }

    val settingsDrawerState = androidx.compose.material3.rememberDrawerState(androidx.compose.material3.DrawerValue.Closed)
    val showSettingsDrawer = showBudgetDialog && !budgetConfigurationOnly
    var selectedEndDateMillis by rememberSaveable(budgetInfo.endDate, showBudgetDialog) {
        mutableStateOf<Long?>(budgetInfo.endDate.takeIf { it > 0 })
    }
    var showDatePickerModal by rememberSaveable(showBudgetDialog) { mutableStateOf(false) }
    LaunchedEffect(showSettingsDrawer) {
        // Settings owns normal dismissal. Destination changes can also leave it directly.
        if (!showSettingsDrawer) settingsDrawerState.close()
    }
    var flyingCashTriggerKey by remember { mutableLongStateOf(0L) }
    val assetEditorTransition = androidx.compose.animation.core.updateTransition(
        assetEditorState.isOpen, label = "Asset editor navigation"
    )
    val transactionEditorTransition = androidx.compose.animation.core.updateTransition(
        showAddDialog, label = "Transaction editor navigation"
    )
    val interceptedNotificationsTransition = androidx.compose.animation.core.updateTransition(
        showInterceptedNotifications, label = "Intercepted notifications navigation"
    )
    val subscriptionDraft = com.example.vibefinance.ui.recurring.rememberSubscriptionDraft(state, subscriptionEditorState)
    val subscriptionEditorTransition = androidx.compose.animation.core.updateTransition(
        subscriptionEditorState.isOpen, label = "Subscription editor navigation"
    )
    val isWideScreen = (LocalMainWindowWidth.current ?: LocalConfiguration.current.screenWidthDp.dp) >= 600.dp
    // Own the same draft above the compact and in-pane hosts during a live resize.
    val transactionDraft = if ((selectedTab == TabItem.HOME || selectedTab == TabItem.HISTORY) && (showAddDialog || transactionEditorTransition.currentState)) {
        rememberSaveable(saver = AddTransactionDraft.Saver) {
            AddTransactionDraft(activeTransactionMode,
                state.accounts.sortedByDescending { accountFrequency[it.id] ?: 0 }
                    .firstOrNull { it.id != prefilledTransferCardId }?.id,
                prefilledTransferCardId)
        }
    } else null
    val assetEditorHost: @Composable (Boolean) -> Unit = { inPane ->
        // In the pane the editor is composed only once it opens, so it runs its own transition
        // starting from "closed"; the shared one would already have settled and the card would
        // appear in place instead of flying in.
        val paneEditorState = remember { androidx.compose.animation.core.MutableTransitionState(false) }
        paneEditorState.targetState = assetEditorState.isOpen
        val paneEditorTransition = androidx.compose.animation.core.rememberTransition(paneEditorState, label = "Asset editor pane")
        AssetEditorHost(
            state = state, editorState = assetEditorState, onIntent = viewModel::dispatch,
            transition = if (inPane) paneEditorTransition else assetEditorTransition,
            saveResult = accountSaveResult,
            onAccountCreated = { account ->
                val paymentId = assetEditorState.originPaymentId
                val originTab = assetEditorState.originTab
                if (paymentId != null) {
                    settlingEditorPaymentId = paymentId
                    pendingChoiceScope.launch {
                        val recorded = runCatching {
                            PendingPaymentStore.accept(context, paymentId, account.id, rememberChoice = true)
                        }.getOrDefault(false)
                        settlingEditorPaymentId = null
                        if (!recorded) deferredPaymentIds = deferredPaymentIds + paymentId
                        snackbarHostState.showSnackbar(if (recorded) context.getString(R.string.pending_payment_quick_created, account.name)
                            else context.getString(R.string.pending_payment_failed))
                    }
                }
                originTab?.let { selectedTab = TabItem.valueOf(it) }
            },
            onDismissCreate = {
                assetEditorState.originPaymentId?.let { deferredPaymentIds = deferredPaymentIds + it }
                assetEditorState.originTab?.let { selectedTab = TabItem.valueOf(it) }
            },
            inPane = inPane,
            draft = assetDraft,
            onViewAccountHistory = { id ->
                historyAccountFilterId = id
                historyCategoryFilter = null
                selectedTab = TabItem.HISTORY
            },
        )
    }
    val fullScreenEditorTransition = androidx.compose.animation.core.updateTransition(
        showInterceptedNotifications || (!isWideScreen && (assetEditorState.isOpen || showAddDialog || subscriptionEditorState.isOpen)),
        label = "Full-screen editor background"
    )
    val shouldSlideBackground = showInterceptedNotifications || (!isWideScreen && (showAddDialog || subscriptionEditorState.isOpen) && !assetEditorState.isOpen)
    Box(
        Modifier
            .fillMaxSize()
            .assetEditorBackgroundMotion(fullScreenEditorTransition, enableSlide = shouldSlideBackground)
            .semantics { if (fullScreenEditorTransition.currentState || fullScreenEditorTransition.targetState) hideFromAccessibility() }
    ) {
    com.example.vibefinance.ui.settings.SettingsDrawerHost(
        drawerState = settingsDrawerState,
        drawerContent = {
            if (showSettingsDrawer) {
                com.example.vibefinance.ui.settings.SettingsSheet(
                    state = state,
                    budgetInfo = budgetInfo,
                    viewModel = viewModel,
                    onDismiss = { budgetSheetDestination = budgetSheetDestination.dismissSettings() },
                    onOpenNewPeriod = { budgetSheetDestination = BudgetSheetDestination.NEW_PERIOD },
                    onOpenDatePicker = { showDatePickerModal = true },
                    selectedEndDateMillis = selectedEndDateMillis,
                    drawerState = settingsDrawerState,
                    onOpenInterceptedNotifications = { showInterceptedNotifications = true }
                )
            }
        }
    ) {
    ObsidianGradientBackground {
        val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
        val driveAuthState by com.example.vibefinance.util.GoogleDriveSyncEngine.authState.collectAsStateWithLifecycle()
        val driveSyncStatus by com.example.vibefinance.util.GoogleDriveSyncEngine.syncStatus.collectAsStateWithLifecycle()
        val isSyncing = driveSyncStatus is com.example.vibefinance.util.GoogleDriveSyncStatus.Syncing
        val localContext = androidx.compose.ui.platform.LocalContext.current
        val syncScope = androidx.compose.runtime.rememberCoroutineScope()

        // Large screens: the add-transaction editor lives in the page's own right side
        // (History's detail pane, Daily's right column) instead of an overlay.
        val dismissTransactionEntry = { showAddDialog = false; prefilledTransferCardId = null }
        val transactionEntryPane: (@Composable () -> Unit)? = if (isWideScreen && showAddDialog) {
            {
                TransactionEntryPane(
                    sharedDraft = transactionDraft,
                    state = state, onIntent = viewModel::dispatch, onDismiss = dismissTransactionEntry,
                    initialMode = activeTransactionMode, categoryFrequency = categoryFrequency,
                    accountFrequency = accountFrequency, prefilledDestinationAccountId = prefilledTransferCardId,
                    reimbursementResult = reimbursementResult
                )
            }
        } else null

        AdaptiveMainFrame(
            selectedTab = selectedTab,
            onSelect = { tab ->
                com.example.vibefinance.util.VibeHaptics.selection(hapticView)
                if (selectedTab != tab) {
                    if (tab == TabItem.HISTORY) { historyAccountFilterId = null; historyCategoryFilter = null }
                    // Leaving a page closes any add/edit page opened on it, so it never reappears by itself.
                    showAddDialog = false
                    prefilledTransferCardId = null
                    if (subscriptionEditorState.isOpen) subscriptionEditorState.close()
                    showAddRecurringSheet = false
                    if (assetEditorState.isOpen && assetEditorState.originPaymentId == null) assetEditorState.close()
                    assetEditorState.closeOverview()
                    selectedTab = tab
                }
            },
            onAddTransaction = {
                com.example.vibefinance.util.VibeHaptics.selection(hapticView)
                // Only Daily and History have a right side for the editor; open it beside the records.
                if (isWideScreen && selectedTab != TabItem.HOME && selectedTab != TabItem.HISTORY) {
                    historyAccountFilterId = null; historyCategoryFilter = null
                    selectedTab = TabItem.HISTORY
                }
                activeTransactionMode = TransactionMode.EXPENSE
                showAddDialog = true
            },
            onAddSubscription = {
                com.example.vibefinance.util.VibeHaptics.selection(hapticView)
                if (selectedTab != TabItem.RECURRING) {
                    selectedTab = TabItem.RECURRING
                }
                subscriptionEditorState.open()
            },
            onAddAccount = {
                com.example.vibefinance.util.VibeHaptics.selection(hapticView)
                if (selectedTab != TabItem.ACCOUNTS) {
                    selectedTab = TabItem.ACCOUNTS
                }
                assetEditorState.open()
            },
            onSettings = {
                com.example.vibefinance.util.VibeHaptics.selection(hapticView)
                budgetSheetDestination = BudgetSheetDestination.SETTINGS
            },
            onTogglePrivacy = {
                viewModel.dispatch(FinanceIntent.SetHideAmounts(!state.hideAmounts))
            },
            onToggleTheme = {
                viewModel.dispatch(FinanceIntent.SetThemeMode(if (isDarkTheme) com.example.vibefinance.theme.ThemeMode.LIGHT else com.example.vibefinance.theme.ThemeMode.DARK))
            },
            onTriggerSync = if (driveAuthState.isAuthenticated) {
                {
                    if (!isSyncing) {
                        syncScope.launch {
                            com.example.vibefinance.util.GoogleDriveSyncEngine.sync(localContext, silent = false)
                        }
                    }
                }
            } else null,
            isPrivacyHidden = state.hideAmounts,
            isDarkTheme = isDarkTheme,
            isSyncing = isSyncing
        ) { useRail ->
        Box(Modifier.fillMaxSize()) {
        Scaffold(
            modifier = modifier
                .fillMaxSize()
                .nestedScroll(nestedScrollConnection)
                .semantics { if (periodSpendingMap.expanded && !useRail) hideFromAccessibility() },
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                if (!useRail) {
                    ExpressiveCollapsingTopBar(
                        selectedTab = selectedTab,
                        state = state,
                        isExpanded = topBarState.expanded,
                        hazeState = hazeState,
                        backgroundObscured = isBackgroundObscured,
                        showBrandPill = true,
                        onAppIconEasterEggTrigger = { flyingCashTriggerKey = System.currentTimeMillis() },
                        actions = {
                            val actionView = androidx.compose.ui.platform.LocalView.current
                            val topBarWidth = LocalMainWindowWidth.current ?: LocalConfiguration.current.screenWidthDp.dp
                            val maxTopActions = if (topBarWidth < 380.dp) 2 else 4
                            val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
                            var topBarSettingsTrigger by remember { mutableIntStateOf(0) }
                            val iconTint by animateColorAsState(
                                targetValue = if (isDarkTheme) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessLow
                                ),
                                label = "themeIconTint"
                            )
                            val privacyLabel = stringResource(if (state.hideAmounts) R.string.privacy_show_amounts else R.string.privacy_hide_amounts)
                            val syncLabel = stringResource(R.string.google_drive_sync_title)
                            val themeLabel = stringResource(R.string.theme_mode_label)
                            val settingsLabel = stringResource(R.string.settings_title)

                            AppBarRow(
                                maxItemCount = maxTopActions,
                                overflowIndicator = { menuState ->
                                    IconButton(onClick = { if (menuState.isShowing) menuState.dismiss() else menuState.show() }) {
                                        Icon(Icons.Default.MoreVert, contentDescription = settingsLabel)
                                    }
                                }
                            ) {
                                customItem(
                                    appbarContent = {
                                        IconButton(
                                            onClick = {
                                                VibeHaptics.selection(actionView)
                                                viewModel.dispatch(FinanceIntent.SetHideAmounts(!state.hideAmounts))
                                            },
                                            modifier = Modifier.testTag("ToggleAmountPrivacy")
                                        ) {
                                            com.example.vibefinance.ui.components.PrivacyVisibilityMsIcon(
                                                hidden = state.hideAmounts,
                                                contentDescription = privacyLabel
                                            )
                                        }
                                    },
                                    menuContent = { menuState ->
                                        DropdownMenuItem(
                                            text = { Text(privacyLabel) },
                                            leadingIcon = {
                                                Icon(
                                                    if (state.hideAmounts) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                                    contentDescription = null
                                                )
                                            },
                                            onClick = {
                                                menuState.dismiss()
                                                viewModel.dispatch(FinanceIntent.SetHideAmounts(!state.hideAmounts))
                                            }
                                        )
                                    }
                                )
                                if (driveAuthState.isAuthenticated) {
                                    customItem(
                                        appbarContent = {
                                            IconButton(
                                                onClick = {
                                                    if (!isSyncing) {
                                                        com.example.vibefinance.util.VibeHaptics.lightTick(actionView)
                                                        syncScope.launch {
                                                            com.example.vibefinance.util.GoogleDriveSyncEngine.sync(localContext, silent = false)
                                                        }
                                                    }
                                                },
                                                modifier = Modifier.testTag("GoogleDriveSyncTopBarBtn")
                                            ) {
                                                com.example.vibefinance.ui.components.SyncStatusIndicator(
                                                    isSyncing = isSyncing,
                                                    contentDescription = syncLabel
                                                )
                                            }
                                        },
                                        menuContent = { menuState ->
                                            DropdownMenuItem(
                                                text = { Text(syncLabel) },
                                                leadingIcon = { Icon(Icons.Default.CloudDone, contentDescription = null) },
                                                onClick = {
                                                    menuState.dismiss()
                                                    if (!isSyncing) {
                                                        com.example.vibefinance.util.VibeHaptics.lightTick(actionView)
                                                        syncScope.launch {
                                                            com.example.vibefinance.util.GoogleDriveSyncEngine.sync(localContext, silent = false)
                                                        }
                                                    }
                                                }
                                            )
                                        }
                                    )
                                }
                                customItem(
                                    appbarContent = {
                                        IconButton(onClick = {
                                            VibeHaptics.selection(actionView)
                                            val nextMode = if (isDarkTheme) ThemeMode.LIGHT else ThemeMode.DARK
                                            viewModel.dispatch(FinanceIntent.SetThemeMode(nextMode))
                                        }) {
                                            com.example.vibefinance.ui.components.ThemeModeMsIcon(
                                                isDark = isDarkTheme,
                                                contentDescription = themeLabel,
                                                tint = iconTint
                                            )
                                        }
                                    },
                                    menuContent = { menuState ->
                                        DropdownMenuItem(
                                            text = { Text(themeLabel) },
                                            leadingIcon = {
                                                Icon(
                                                    if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                                                    contentDescription = null
                                                )
                                            },
                                            onClick = {
                                                menuState.dismiss()
                                                val nextMode = if (isDarkTheme) ThemeMode.LIGHT else ThemeMode.DARK
                                                viewModel.dispatch(FinanceIntent.SetThemeMode(nextMode))
                                            }
                                        )
                                    }
                                )
                                customItem(
                                    appbarContent = {
                                        IconButton(onClick = {
                                            VibeHaptics.lightTick(hapticView)
                                            topBarSettingsTrigger++
                                            budgetSheetDestination = BudgetSheetDestination.SETTINGS
                                        }) {
                                            com.example.vibefinance.ui.components.SettingsGearMsIcon(
                                                trigger = topBarSettingsTrigger,
                                                contentDescription = settingsLabel
                                            )
                                        }
                                    },
                                    menuContent = { menuState ->
                                        DropdownMenuItem(
                                            text = { Text(settingsLabel) },
                                            leadingIcon = { Icon(Icons.Default.Settings, contentDescription = null) },
                                            onClick = {
                                                menuState.dismiss()
                                                VibeHaptics.lightTick(hapticView)
                                                budgetSheetDestination = BudgetSheetDestination.SETTINGS
                                            }
                                        )
                                    }
                                )
                            }
                        }
                    )
                }
            },
            floatingActionButton = {
                val fabTab = when {
                    useRail -> null
                    selectedTab == TabItem.HOME && !showAddDialog -> TabItem.HOME
                    selectedTab == TabItem.RECURRING && !showAddRecurringSheet && !subscriptionEditorState.isOpen -> TabItem.RECURRING
                    else -> null
                }
                AnimatedContent(
                    targetState = fabTab,
                    contentAlignment = Alignment.BottomEnd,
                    transitionSpec = {
                        val enter = fadeIn(animationSpec = MotionTokens.emphasizedEnter(180)) +
                            scaleIn(
                                initialScale = 0.78f,
                                transformOrigin = TransformOrigin(1f, 1f),
                                animationSpec = com.example.vibefinance.theme.VibeMotion.defaultSpatial()
                            )
                        val exit = fadeOut(animationSpec = MotionTokens.emphasizedExit(120)) +
                            scaleOut(
                                targetScale = 0.78f,
                                transformOrigin = TransformOrigin(1f, 1f),
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            )
                        // The modal covers the FAB: avoid a second layout/scale spring while
                        // the sheet is first composed. Keep the expressive tab-to-tab motion.
                        if (targetState == null || initialState == null) {
                            (fadeIn(MotionTokens.standardEnter(120)) togetherWith fadeOut(MotionTokens.standardExit(90))).using(null)
                        } else {
                            (enter togetherWith exit).using(
                                SizeTransform(clip = false) { _, _ ->
                                    com.example.vibefinance.theme.VibeMotion.defaultSpatial()
                                }
                            )
                        }
                    },
                    label = "dailyRecurringFabTransition"
                ) { targetTab ->
                    when (targetTab) {
                        TabItem.HOME -> FloatingActionButtonMenu(
                            expanded = homeFabMenuExpanded,
                            modifier = Modifier.graphicsLayer {
                                translationY = if (useRail) 0f else with(density) { fabOffsetY.toPx() }
                            },
                            button = {
                                ToggleFloatingActionButton(
                                    checked = homeFabMenuExpanded,
                                    onCheckedChange = { next ->
                                        if (selectedTab != TabItem.HOME || showAddDialog) return@ToggleFloatingActionButton
                                        if (next) VibeHaptics.impactMedium(hapticView) else VibeHaptics.selection(hapticView)
                                        homeFabMenuExpanded = next
                                    },
                                    modifier = Modifier.testTag("DailyAddFab"),
                                    containerSize = ToggleFloatingActionButtonDefaults.containerSize(56.dp, 56.dp),
                                    containerCornerRadius = ToggleFloatingActionButtonDefaults.containerCornerRadius(16.dp, 28.dp),
                                    containerColor = ToggleFloatingActionButtonDefaults.containerColor(
                                        initialColor = MaterialTheme.colorScheme.primaryContainer,
                                        finalColor = MaterialTheme.colorScheme.primary
                                    ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val iconTint = if (checkedProgress > 0.5f) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    }
                                    Icon(
                                        imageVector = if (checkedProgress > 0.5f) Icons.Default.Close else Icons.Default.Add,
                                        contentDescription = stringResource(R.string.ui_main_add_transaction),
                                        tint = iconTint,
                                        modifier = with(ToggleFloatingActionButtonDefaults) {
                                            Modifier
                                                .size(24.dp)
                                                .animateIcon(checkedProgress = { checkedProgress })
                                                .then(if (checkedProgress <= 0.5f) dailyFabIconMotion else Modifier)
                                                .testTag("DailyAddFabIcon")
                                        }
                                    )
                                }
                            }
                        ) {
                            listOf(
                                Triple(TransactionMode.EXPENSE, Icons.Default.ShoppingCart, R.string.history_kind_expense),
                                Triple(TransactionMode.INCOME, Icons.Default.Savings, R.string.history_kind_income),
                                Triple(TransactionMode.TRANSFER, Icons.Default.SwapHoriz, R.string.history_kind_transfer)
                            ).forEach { (mode, itemIcon, labelRes) ->
                                FloatingActionButtonMenuItem(
                                    onClick = {
                                        homeFabMenuExpanded = false
                                        VibeHaptics.impactMedium(hapticView)
                                        openReceiptScannerOnAdd = false
                                        activeTransactionMode = mode
                                        prefilledTransferCardId = null
                                        showAddDialog = true
                                    },
                                    modifier = Modifier.testTag("DailyAddFabMenuItem_${mode.name}"),
                                    icon = { Icon(itemIcon, contentDescription = null) },
                                    text = { Text(stringResource(labelRes), maxLines = 1, softWrap = false) }
                                )
                            }
                            FloatingActionButtonMenuItem(
                                onClick = {
                                    homeFabMenuExpanded = false
                                    VibeHaptics.impactMedium(hapticView)
                                    openReceiptScannerOnAdd = true
                                    activeTransactionMode = TransactionMode.EXPENSE
                                    prefilledTransferCardId = null
                                    showAddDialog = true
                                },
                                modifier = Modifier.testTag("DailyAddFabMenuItem_SCAN_RECEIPT"),
                                icon = { Icon(Icons.Default.DocumentScanner, contentDescription = null) },
                                text = { Text(stringResource(R.string.quick_scan_receipt), maxLines = 1, softWrap = false) }
                            )
                        }
                        TabItem.RECURRING -> ExtendedFloatingActionButton(
                            expanded = isFabExpanded,
                            onClick = {
                                if (selectedTab != TabItem.RECURRING || subscriptionEditorState.isOpen) return@ExtendedFloatingActionButton
                                com.example.vibefinance.util.VibeHaptics.impactMedium(hapticView)
                                subscriptionEditorState.open()
                            },
                            icon = { Icon(Icons.Default.Add, contentDescription = stringResource(R.string.btn_add), modifier = Modifier.then(recurringFabIconMotion)) },
                            text = { Text(stringResource(R.string.btn_add), fontWeight = FontWeight.Bold) },
                            modifier = Modifier.testTag("RecurringAddFab")
                                .graphicsLayer {
                                    translationY = if (useRail) 0f else with(density) { fabOffsetY.toPx() }
                                }
                                .clip(RoundedCornerShape(16.dp)),
                            shape = RoundedCornerShape(16.dp),
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        else -> Unit
                    }
                }
            },
            bottomBar = {
                if (!useRail) Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { coordinates ->
                            if (coordinates.size.height > 0) {
                                measuredBottomBarHeightPx = coordinates.size.height.toFloat()
                            }
                        }
                        .graphicsLayer {
                            translationY = with(density) { navBarOffsetY.toPx() }
                        }
                ) {
                    val motion = com.example.vibefinance.ui.preferences.LocalExperience.current.motion
                    val isStartupAnimationActive = state.launchAnimationEnabled &&
                        motion == com.example.vibefinance.ui.preferences.MotionLevel.FULL
                    val isNavBarAppEntered = entranceGate?.value != false

                    val outlineVariant = MaterialTheme.colorScheme.outlineVariant
                    val isMediumShortBar = LocalNavigationSuiteType.current ==
                        androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType.ShortNavigationBarMedium
                    val itemIconPosition = if (isMediumShortBar) {
                        NavigationItemIconPosition.Start
                    } else {
                        NavigationItemIconPosition.Top
                    }
                    // Do NOT pass Modifier.fillMaxWidth() to ShortNavigationBar: material3 1.5.0's
                    // EqualWeightContentMeasurePolicy calls constraints.constrain(fixed(itemWidth))
                    // which clamps every item to minWidth when minWidth == maxWidth. Inside a
                    // fillMaxWidth Box (minWidth = 0, maxWidth = screenWidth), ShortNavigationBar
                    // still lays out at full maxWidth while dividing itemWidth cleanly across tabs.
                    ShortNavigationBar(
                        modifier = Modifier
                            .hazeEffect(hazeState, SubtleGlass.style(MaterialTheme.colorScheme.surfaceContainer, state.blurIntensity)) {
                                blurEnabled = !isBackgroundObscured && state.blurIntensity > 0f
                            }
                            .drawBehind {
                                drawLine(
                                    color = outlineVariant.copy(alpha = 0.35f),
                                    start = Offset(0f, 0f),
                                    end = Offset(size.width, 0f),
                                    strokeWidth = 1f
                                )
                            }
                            .testTag("PhoneShortNavigationBar"),
                        containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f)
                    ) {
                        val tabs = listOf(
                            TabItem.HOME to Triple(
                                stringResource(R.string.nav_daily),
                                androidx.compose.ui.graphics.vector.ImageVector.vectorResource(R.drawable.ms_today_filled),
                                androidx.compose.ui.graphics.vector.ImageVector.vectorResource(R.drawable.ms_today_outlined)
                            ),
                            TabItem.ACCOUNTS to Triple(
                                stringResource(R.string.nav_assets),
                                androidx.compose.ui.graphics.vector.ImageVector.vectorResource(R.drawable.ms_wallet_filled),
                                androidx.compose.ui.graphics.vector.ImageVector.vectorResource(R.drawable.ms_wallet_outlined)
                            ),
                            TabItem.RECURRING to Triple(
                                stringResource(R.string.nav_recurring),
                                androidx.compose.ui.graphics.vector.ImageVector.vectorResource(R.drawable.ms_event_repeat_filled),
                                androidx.compose.ui.graphics.vector.ImageVector.vectorResource(R.drawable.ms_event_repeat_outlined)
                            ),
                            TabItem.HISTORY to Triple(
                                stringResource(R.string.nav_history),
                                androidx.compose.ui.graphics.vector.ImageVector.vectorResource(R.drawable.ms_receipt_long_filled),
                                androidx.compose.ui.graphics.vector.ImageVector.vectorResource(R.drawable.ms_receipt_long_outlined)
                            )
                        )
                        val tabClickCounts = remember { mutableStateMapOf<TabItem, Int>() }

                        tabs.forEachIndexed { index, (tab, tripleInfo) ->
                            val (title, filledIcon, outlinedIcon) = tripleInfo
                            val isSelected = selectedTab == tab

                            // Staggered Left-to-Right Pop Entrance & Staggered Right-to-Left Pop Exit Animation
                            val popProgress = remember { androidx.compose.animation.core.Animatable(if (motion == com.example.vibefinance.ui.preferences.MotionLevel.MINIMAL && isNavBarVisible) 1f else 0f) }
                            LaunchedEffect(isNavBarVisible, isNavBarAppEntered) {
                                if (isNavBarAppEntered) {
                                    if (isNavBarVisible) {
                                        if (motion == com.example.vibefinance.ui.preferences.MotionLevel.MINIMAL) {
                                            popProgress.snapTo(1f)
                                        } else {
                                            val staggerDelay = if (isStartupAnimationActive) {
                                                index * 50L + 20L // Standard splash exit stagger
                                            } else {
                                                index * 35L + 10L // Early snappy pop entrance when startup animation is off
                                            }
                                            delay(staggerDelay)
                                            popProgress.animateTo(
                                                targetValue = 1f,
                                                animationSpec = com.example.vibefinance.theme.VibeMotion.defaultSpatial()
                                            )
                                        }
                                    } else {
                                        if (motion == com.example.vibefinance.ui.preferences.MotionLevel.MINIMAL) {
                                            popProgress.snapTo(0f)
                                        } else {
                                            delay((3 - index) * 40L) // Staggered right-to-left pop exit
                                            popProgress.animateTo(
                                                targetValue = 0f,
                                                animationSpec = com.example.vibefinance.theme.VibeMotion.defaultSpatial()
                                            )
                                        }
                                    }
                                } else {
                                    popProgress.snapTo(0f)
                                }
                            }

                            ShortNavigationBarItem(
                                selected = isSelected,
                                onClick = {
                                    com.example.vibefinance.util.VibeHaptics.selection(hapticView)
                                    if (selectedTab != tab) {
                                        if (tab == TabItem.HISTORY) {
                                            historyAccountFilterId = null
                                            historyCategoryFilter = null
                                        }
                                        selectedTab = tab
                                    }
                                    tabClickCounts[tab] = (tabClickCounts[tab] ?: 0) + 1
                                },
                                icon = {
                                    BottomNavigationIcon(
                                        tab = tab,
                                        selected = isSelected,
                                        title = title,
                                        filledIcon = filledIcon,
                                        outlinedIcon = outlinedIcon,
                                        trigger = tabClickCounts[tab] ?: 0
                                    )
                                },
                                label = {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                },
                                iconPosition = itemIconPosition,
                                colors = ShortNavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColorTopIconPosition = MaterialTheme.colorScheme.primary,
                                    selectedTextColorStartIconPosition = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedIndicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                                ),
                                modifier = Modifier.testTag("BottomNav_${tab.name}").graphicsLayer {
                                    val progress = popProgress.value
                                    translationY = with(density) { ((1f - progress) * 56.dp.toPx()) }
                                    scaleX = progress.coerceAtLeast(0.01f)
                                    scaleY = progress.coerceAtLeast(0.01f)
                                    alpha = progress
                                }
                            )
                        }
                    }
                }
            }
        ) { paddingValues ->
            // Scaffold reports the animated visible height, including status-bar insets.
            // Reserve that height only; retaining the expanded maximum leaves a blank band.
            val pageTopPadding = (if (overlayTopBar) paddingValues.calculateTopPadding() else 0.dp) + 16.dp
            Box(
                modifier = Modifier
                    .fillMaxSize()
            ) {
                // 1. Screen content (takes up whole screen, padded horizontally and top, bottom extends to screen edge)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .widthIn(max = 1200.dp)
                        .fillMaxSize()
                        .padding(
                            top = if (overlayTopBar) 0.dp else paddingValues.calculateTopPadding(),
                            start = paddingValues.calculateStartPadding(LocalLayoutDirection.current),
                            end = paddingValues.calculateEndPadding(LocalLayoutDirection.current),
                            bottom = 0.dp
                        )
                        .graphicsLayer {
                            val backScale = 1f - (animatedTabBackProgress * 0.08f)
                            val depth = sheetDepthProgress.value
                            val depthScale = 1f - 0.05f * depth
                            scaleX = depthScale * backScale
                            scaleY = depthScale * backScale
                            val backCorner = animatedTabBackProgress * 28.dp.toPx()
                            val totalCorner = (24.dp.toPx() * depth + backCorner).coerceAtLeast(0f)
                            clip = depth > 0f || animatedTabBackProgress > 0f
                            shape = RoundedCornerShape(totalCorner)
                        }
                ) {
                    AnimatedContent(
                        targetState = selectedTab,
                        transitionSpec = {
                            // Official Material 3 Top-Level Destination Motion Spec (Fade + Scale In from 94%)
                            val enterTransition = fadeIn(
                                animationSpec = MotionTokens.emphasizedEnter(210)
                            ) + scaleIn(
                                initialScale = 0.96f,
                                transformOrigin = TransformOrigin.Center,
                                animationSpec = MotionTokens.emphasizedEnter(210)
                            )
                            val exitTransition = fadeOut(
                                animationSpec = MotionTokens.emphasizedExit(90)
                            )
                            enterTransition togetherWith exitTransition
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .hazeSource(state = hazeState),
                        label = "tabChangeTopLevel"
                    ) { targetTab ->
                        // One visit owns its reveal history. Keep it through scrolling, drop it on departure.
                        val tabEntranceState = remember(targetTab) {
                            com.example.vibefinance.ui.common.ContentEntranceState()
                        }
                        val pageTopVisibilityInset = if (overlayTopBar) paddingValues.calculateTopPadding() else 0.dp
                        val pageBottomVisibilityInset: () -> Dp = {
                            if (useRail) {
                                navBarInsetsBottom
                            } else {
                                val barHeight = if (measuredBottomBarHeightPx > 0f) {
                                    with(density) { measuredBottomBarHeightPx.toDp() }
                                } else {
                                    64.dp + navBarInsetsBottom
                                }
                                val glassLip = if (state.blurIntensity > 0f) SubtleGlass.bottomTransition / 2f else 0.dp
                                (barHeight + glassLip - navBarOffsetY).coerceAtLeast(navBarInsetsBottom)
                            }
                        }
                        CompositionLocalProvider(
                            com.example.vibefinance.ui.common.LocalTabContentEntranceState provides tabEntranceState
                        ) {
                        when (targetTab) {
                            TabItem.HOME -> CompositionLocalProvider(
                                LocalAmbientMotionEnabled provides (!isBackgroundObscured && !periodSpendingMap.expanded),
                                LocalPeriodSpendingMap provides periodSpendingMap
                            ) {
                                HomeScreen(
                                    state = state,
                                    onPayCard = { id -> prefilledTransferCardId = id; activeTransactionMode = TransactionMode.TRANSFER; showAddDialog = true },
                                    onIntent = viewModel::dispatch,
                                    modifier = Modifier.padding(horizontal = if (LocalConfiguration.current.screenWidthDp < 400) 12.dp else 16.dp),
                                    listState = dailyListState,
                                    topContentPadding = pageTopPadding,
                                    topVisibilityInset = pageTopVisibilityInset,
                                    bottomVisibilityInsetProvider = pageBottomVisibilityInset,
                                    onViewAllClick = {
                                        historyAccountFilterId = null
                                        historyCategoryFilter = null
                                        selectedTab = TabItem.HISTORY
                                    },
                                    onCategoryClick = { category ->
                                        historyAccountFilterId = null
                                        historyCategoryFilter = category
                                        selectedTab = TabItem.HISTORY
                                    },
                                    showAddDialog = showAddDialog,
                                    onDismissAddDialog = { showAddDialog = false; prefilledTransferCardId = null },
                                    addPane = transactionEntryPane,
                                    onOpenBudgetDialog = {
                                        budgetSheetDestination = BudgetSheetDestination.fromDaily(budgetInfo.totalMonthlyBudget)
                                    },
                                    onOpenRecalcSheet = {
                                        val isBudgetEnd = budgetInfo.monthlyRemaining <= 0.0 || (budgetInfo.dailyRemaining < 0.0 && budgetInfo.newDailyBudget <= 0.0)
                                        if (isPeriodEnded || isBudgetEnd) {
                                            budgetSheetDestination = BudgetSheetDestination.NEW_PERIOD
                                        } else {
                                            isRecalcSheetMandatory = false
                                            showRecalcSheet = true
                                        }
                                    },
                                    useRail = useRail
                                )
                            }
                            TabItem.ACCOUNTS -> AccountsScreen(
                                state = state,
                                onIntent = viewModel::dispatch,
                                modifier = Modifier.fillMaxSize(),
                                listState = assetsListState,
                                topContentPadding = pageTopPadding,
                                topVisibilityInset = pageTopVisibilityInset,
                                bottomVisibilityInsetProvider = pageBottomVisibilityInset,
                                onViewAccountHistory = { accountId ->
                                    assetEditorState.closeOverview()
                                    historyAccountFilterId = accountId
                                    historyCategoryFilter = null
                                    selectedTab = TabItem.HISTORY
                                },
                                editorState = assetEditorState,
                                renderEditor = false,
                                editorPane = if (isWideScreen) { { assetEditorHost(true) } } else null
                            )
                            TabItem.RECURRING -> RecurringScreen(
                                sharedDraft = subscriptionDraft,
                                state = state,
                                onIntent = viewModel::dispatch,
                                modifier = Modifier.fillMaxSize(),
                                listState = recurringListState,
                                topContentPadding = pageTopPadding,
                                topVisibilityInset = pageTopVisibilityInset,
                                bottomVisibilityInsetProvider = pageBottomVisibilityInset,
                                showAddSheet = showAddRecurringSheet,
                                onDismissAddSheet = { showAddRecurringSheet = false },
                                editorState = subscriptionEditorState,
                                renderEditor = false
                            )
                            TabItem.HISTORY -> HistoryScreen(
                                state = state,
                                editResult = { transactionEditResult },
                                batchResult = batchResult,
                                reimbursementResult = reimbursementResult,
                                onIntent = viewModel::dispatch,
                                modifier = Modifier.fillMaxSize(),
                                horizontalContentPadding = 16.dp,
                                listState = historyListState,
                                topContentPadding = pageTopPadding,
                                topVisibilityInset = pageTopVisibilityInset,
                                bottomVisibilityInsetProvider = pageBottomVisibilityInset,
                                accountFilterId = historyAccountFilterId,
                                onClearAccountFilter = { historyAccountFilterId = null },
                                categoryFilter = historyCategoryFilter,
                                requestedDetailId = requestedHistoryDetailId,
                                onDetailRequestConsumed = { requestedHistoryDetailId = null },
                                onClearCategoryFilter = { historyCategoryFilter = null },
                                onAddTransaction = {
                                    activeTransactionMode = TransactionMode.EXPENSE
                                    showAddDialog = true
                                },
                                addPane = transactionEntryPane,
                                onDismissAddPane = dismissTransactionEntry,
                                onRequestDefaultAddPane = {
                                    activeTransactionMode = TransactionMode.EXPENSE
                                    showAddDialog = true
                                },
                                onEditorActiveChanged = { historyEditorActive = it }
                            )
                        }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = showLoadingIndicator,
                    modifier = Modifier.align(Alignment.Center),
                    enter = fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) +
                        scaleIn(initialScale = 0.82f, animationSpec = com.example.vibefinance.theme.VibeMotion.defaultSpatial()),
                    exit = fadeOut(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) +
                        scaleOut(targetScale = 0.9f, animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        tonalElevation = 6.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ContainedLoadingIndicator(modifier = Modifier.size(72.dp))
                            Text(
                                text = stringResource(R.string.loading_finances),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                SubtleGlassTransition(
                    state = hazeState, top = true, obscured = isBackgroundObscured,
                    modifier = Modifier.align(Alignment.TopCenter)
                        .offset(y = paddingValues.calculateTopPadding())
                )
                if (!useRail) SubtleGlassTransition(
                    state = hazeState, top = false, obscured = isBackgroundObscured,
                    modifier = Modifier.align(Alignment.BottomCenter).offset {
                        val barHeight = if (measuredBottomBarHeightPx > 0f) measuredBottomBarHeightPx else 100.dp.toPx()
                        IntOffset(0, -(barHeight - navBarOffsetY.toPx()).roundToInt())
                    }
                )

                FlyingCashOverlay(
                    triggerKey = flyingCashTriggerKey,
                    onCompleted = { flyingCashTriggerKey = 0L }
                )
            }
        }
        PeriodSpendingMapOverlay(
            host = periodSpendingMap,
            wide = useRail,
            modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight()
                .fillMaxWidth(if (useRail) 0.55f else 1f),
            onOpenTransaction = { id ->
                periodSpendingMap.dismiss()
                historyAccountFilterId = null
                historyCategoryFilter = null
                requestedHistoryDetailId = id
                selectedTab = TabItem.HISTORY
            }
        )
        // Large screens: the add-transaction editor renders inside the page's own right side
        // (History detail pane / Daily right column), see transactionEntryPane below.
    }
    }

    }

    }

    }

    if (!isWideScreen) {
        TransactionEntryHost(
            sharedDraft = transactionDraft,
            visible = showAddDialog, state = state, onIntent = viewModel::dispatch,
            onDismiss = { showAddDialog = false; prefilledTransferCardId = null; openReceiptScannerOnAdd = false },
            initialMode = activeTransactionMode, categoryFrequency = categoryFrequency,
            accountFrequency = accountFrequency, prefilledDestinationAccountId = prefilledTransferCardId,
            transition = transactionEditorTransition,
            reimbursementResult = reimbursementResult,
            useSideSheet = false,
            autoLaunchReceiptScanner = openReceiptScannerOnAdd
        )

        SubscriptionEntryHost(
            sharedDraft = subscriptionDraft,
            visible = subscriptionEditorState.isOpen,
            state = state,
            editorState = subscriptionEditorState,
            onIntent = viewModel::dispatch,
            onDismiss = {
                subscriptionEditorState.close()
                showAddRecurringSheet = false
            },
            transition = subscriptionEditorTransition,
        )
    }

    com.example.vibefinance.ui.settings.InterceptedNotificationsHost(
        visible = showInterceptedNotifications,
        onDismiss = { showInterceptedNotifications = false },
        transition = interceptedNotificationsTransition
    )

    // Large screens: the Assets tab shows the editor inside its right pane (assetEditorPane).
    if (!(isWideScreen && selectedTab == TabItem.ACCOUNTS)) assetEditorHost(false)

    if (!assetEditorState.isOpen) paymentCategoryTransaction?.let { transaction ->
        NotificationCategorySheet(
            transaction = transaction, state = state, saving = savingPaymentCategory,
            error = paymentCategoryError,
            onDismiss = { if (!savingPaymentCategory) editingPaymentCategoryId = null },
            onSave = { category ->
                val paymentId = editingPaymentCategoryId
                if (!savingPaymentCategory && paymentId != null) {
                    savingPaymentCategory = true
                    paymentCategoryError = false
                    paymentCategoryScope.launch {
                        val saved = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            runCatching { PendingPaymentStore.changeCategory(context, paymentId, category) }.getOrDefault(false)
                        }
                        savingPaymentCategory = false
                        if (saved) {
                            if (editingPaymentCategoryId == paymentId) editingPaymentCategoryId = null
                        } else paymentCategoryError = true
                    }
                }
            }
        )
    }

    paymentToChoose?.let { payment ->
        PendingPaymentChoiceDialog(
            payment = payment,
            accounts = state.accounts,
            saving = savingPaymentId == payment.id,
            onRecord = { accountId, rememberChoice ->
                savingPaymentId = payment.id
                pendingChoiceScope.launch {
                    val recorded = runCatching {
                        PendingPaymentStore.accept(context, payment.id, accountId, rememberChoice)
                    }.getOrDefault(false)
                    savingPaymentId = null
                    snackbarHostState.showSnackbar(
                        context.getString(
                            if (recorded) R.string.pending_payment_recorded
                            else R.string.pending_payment_failed
                        )
                    )
                }
            },
            onQuickCreate = { suggestedAccount ->
                savingPaymentId = payment.id
                pendingChoiceScope.launch {
                    val newAccountId = runCatching {
                        com.example.vibefinance.data.InMemoryDatabase.insertAccount(suggestedAccount)
                    }.getOrDefault(0L)
                    if (newAccountId > 0L) {
                        val recorded = runCatching {
                            PendingPaymentStore.accept(context, payment.id, newAccountId, rememberChoice = true)
                        }.getOrDefault(false)
                        savingPaymentId = null
                        snackbarHostState.showSnackbar(
                            if (recorded) context.getString(R.string.pending_payment_quick_created, suggestedAccount.name)
                            else context.getString(R.string.pending_payment_failed)
                        )
                    } else {
                        savingPaymentId = null
                        snackbarHostState.showSnackbar(context.getString(R.string.pending_payment_failed))
                    }
                }
            },
            onDetailCreate = { prefillAccount ->
                assetEditorState.open(prefill = prefillAccount, paymentId = payment.id, tab = selectedTab.name)
            },
            onLater = { deferredPaymentIds = deferredPaymentIds + payment.id },
            onIgnore = { PendingPaymentStore.ignore(context, payment.id) }
        )
    }

    // Focused budget configuration and its date picker retain their modal treatment.
    if (showBudgetDialog) {
        if (showDatePickerModal) {
            val context = LocalContext.current
            val initialDate = selectedEndDateMillis?.let {
                Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate()
            }
            val startDate = if (budgetInfo.startDate > 0) {
                Instant.ofEpochMilli(budgetInfo.startDate).atZone(ZoneId.systemDefault()).toLocalDate()
            } else {
                LocalDate.now()
            }
            val calendarState = remember {
                CalendarState(
                    context = context,
                    selectionMode = CalendarSelectionMode.RANGE,
                    selectDate = initialDate,
                    disableBeforeDate = startDate,
                )
            }

            AlertDialog(
                onDismissRequest = { showDatePickerModal = false },
                properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
                confirmButton = {},
                dismissButton = {},
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(460.dp)
                            .padding(horizontal = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(onClick = { showDatePickerModal = false }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    contentDescription = stringResource(R.string.btn_close)
                                )
                            }

                            CompletePressButton(
                                onClick = {
                                    com.example.vibefinance.util.VibeHaptics.selection(hapticView)
                                    val end = calendarState.calendarUiState.value.selectedEndDate
                                    if (end != null) {
                                        selectedEndDateMillis = end.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                                    }
                                    showDatePickerModal = false
                                },
                                enabled = calendarState.calendarUiState.value.hasSelectedDates,
                                shapes = com.example.vibefinance.ui.components.AppButtonDefaults.shapes(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                    disabledContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                                    disabledContentColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.4f)
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = stringResource(R.string.btn_confirm),
                                    modifier = Modifier.size(ButtonDefaults.IconSize).then(com.example.vibefinance.ui.components.LocalPostPressIconBounce.current)
                                )
                                Spacer(modifier = Modifier.size(ButtonDefaults.IconSpacing))
                                Text(stringResource(R.string.btn_confirm))
                            }
                        }

                        // Selection info text
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            val locale = LocalConfiguration.current.locales[0]
                            val hasSel = calendarState.calendarUiState.value.hasSelectedDates
                            val selectedText = if (!hasSel) {
                                stringResource(R.string.settings_select_end_date)
                            } else {
                                selectedDatesFormatted(calendarState, locale)
                            }
                            Text(
                                text = selectedText,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            val daysCount = if (hasSel) {
                                val sDate = calendarState.calendarUiState.value.selectedStartDate ?: startDate
                                val eDate = calendarState.calendarUiState.value.selectedEndDate ?: sDate
                                (ChronoUnit.DAYS.between(sDate, eDate) + 1).coerceAtLeast(1).toInt()
                            } else {
                                0
                            }
                            if (daysCount > 0) {
                                Text(
                                    text = stringResource(R.string.days_count_format, daysCount),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                                .height(1.dp)
                                .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        )

                        DatePicker(
                            calendarState = calendarState,
                            onDayClicked = { date ->
                                calendarState.setSelectedDay(date)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                },
                containerColor = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .widthIn(max = 400.dp)
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(28.dp))
            )
        }

        if (budgetConfigurationOnly) com.example.vibefinance.ui.settings.SettingsSheet(
            state = state,
            budgetInfo = budgetInfo,
            viewModel = viewModel,
            onDismiss = { budgetSheetDestination = budgetSheetDestination.dismissSettings() },
            onOpenNewPeriod = {
                budgetSheetDestination = BudgetSheetDestination.NEW_PERIOD
            },
            onOpenDatePicker = { showDatePickerModal = true },
            selectedEndDateMillis = selectedEndDateMillis,
            budgetConfigurationOnly = budgetConfigurationOnly
        )
    }

    if (showRecalcSheet) {
        val yesterdayRemainingBudget = computeYesterdayRemainingBudget()
        val currentDateStr = java.time.LocalDate.now().toString()
        RecalcBudgetSheet(
            budgetInfo = budgetInfo,
            yesterdayLeftover = yesterdayRemainingBudget,
            isMandatory = isRecalcSheetMandatory,
            isToday = false,
            onSelectMode = { selectedMode, rememberChoice ->
                val finalStart = if (budgetInfo.startDate > 0) budgetInfo.startDate else System.currentTimeMillis()
                viewModel.dispatch(
                    FinanceIntent.SetCustomPeriodBudget(
                        amount = budgetInfo.totalMonthlyBudget,
                        startDate = finalStart,
                        endDate = budgetInfo.endDate,
                        rolloverMode = selectedMode,
                        categoryBudgets = budgetInfo.categoryBudgets.associate { it.symbol.name to it.budgetAmount }
                    )
                )
                prefs.edit().putString("last_daily_recalc_date", currentDateStr).apply()
                if (rememberChoice) {
                    prefs.edit().putBoolean("auto_apply_recalc_choice", true).apply()
                }
                showRecalcSheet = false
            },
            onDismiss = {
                if (!isRecalcSheetMandatory) {
                    showRecalcSheet = false
                }
            }
        )
    }

    if (showNewPeriodSheet) {
        com.example.vibefinance.ui.home.NewPeriodBudgetSheet(
            budgetInfo = budgetInfo,
            onConfirmNewPeriod = { amount, startDate, endDate, categoryBudgets ->
                viewModel.dispatch(
                    FinanceIntent.SetCustomPeriodBudget(
                        amount = amount,
                        startDate = startDate,
                        endDate = endDate,
                        categoryBudgets = categoryBudgets,
                        showToast = true
                    )
                )
                val currentDateStr = java.time.LocalDate.now().toString()
                prefs.edit().putString("last_daily_recalc_date", currentDateStr).apply()
                budgetSheetDestination = BudgetSheetDestination.NONE
            },
            onDismiss = {
                budgetSheetDestination = budgetSheetDestination.dismissNewPeriod()
            }
        )
    }

    val importPreview = state.importPreview
    if (importPreview != null) {
        com.example.vibefinance.ui.settings.ImportDataPreviewSheet(
            preview = importPreview,
            isImporting = state.isImporting,
            onConfirm = { replaceExisting ->
                viewModel.dispatch(FinanceIntent.ConfirmImport(replaceExisting))
            },
            onDismiss = {
                viewModel.dispatch(FinanceIntent.DismissImportPreview)
            }
        )
    }
}

@Composable
fun <T> ExpressiveSegmentedButtonGroup(
    items: List<T>,
    selectedIndex: Int,
    onItemSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    isScrollable: Boolean = false,
    iconProvider: @Composable ((T, Color) -> Unit)? = null,
    trailingContent: @Composable (() -> Unit)? = null,
    itemModifierProvider: ((Int) -> Modifier)? = null,
    fadeTagPrefix: String? = null,
    selectionRevealRequest: Int = 0,
    preserveContentColors: Boolean = false,
    hapticsEnabled: Boolean = true,
    corners: ConnectedButtonCorners = ConnectedButtonCorners.Standard,
    spatialMotionEnabled: Boolean = true,
    labelProvider: @Composable (T) -> String
) {
    val groupScroll = rememberScrollState()
    var pressedIndex by remember(items.size) { mutableStateOf<Int?>(null) }
    ScrollBlurContainer(groupScroll, modifier.fillMaxWidth(), enabled = isScrollable, tagPrefix = fadeTagPrefix) { sourceModifier ->
    Row(
        modifier = if (isScrollable) {
            sourceModifier.fillMaxWidth().horizontalScroll(groupScroll)
        } else {
            sourceModifier.fillMaxWidth()
        },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEachIndexed { index, item ->
            val isSelected = index == selectedIndex
            val revealRequester = remember { BringIntoViewRequester() }
            LaunchedEffect(selectionRevealRequest, isSelected) {
                if (isScrollable && isSelected && selectionRevealRequest > 0) {
                    // Wait for the newly selected label/check layout before locating its bounds.
                    withFrameNanos { }
                    revealRequester.bringIntoView()
                }
            }
            val interactionSource = remember { MutableInteractionSource() }
            val isPressed = interactionSource.collectIsPressedAsState()
            LaunchedEffect(isPressed.value) {
                if (isPressed.value) pressedIndex = index
                else if (pressedIndex == index) pressedIndex = null
            }
            DisposableEffect(interactionSource) {
                onDispose { if (pressedIndex == index) pressedIndex = null }
            }
            val spatialMotion = if (spatialMotionEnabled) {
                connectedSpatialMotion(index, pressedIndex, isPressed.value)
            } else Modifier
            val shapeProgress by rememberCompletePressProgress(interactionSource)

            val restingCorner = corners.selected
            val restingTopStart = if (isScrollable || isSelected) restingCorner else (if (index == 0) corners.outer else corners.inner)
            val restingBottomStart = restingTopStart
            val restingTopEnd = if (isScrollable || isSelected) restingCorner else (if (index == items.size - 1) corners.outer else corners.inner)
            val restingBottomEnd = restingTopEnd

            val pressedCorner = corners.pressed

            val topStart by animateDpAsState(
                targetValue = restingTopStart,
                animationSpec = com.example.vibefinance.theme.VibeMotion.defaultSpatial(),
                label = "topStart_$index"
            )
            val bottomStart by animateDpAsState(
                targetValue = restingBottomStart,
                animationSpec = com.example.vibefinance.theme.VibeMotion.defaultSpatial(),
                label = "bottomStart_$index"
            )
            val topEnd by animateDpAsState(
                targetValue = restingTopEnd,
                animationSpec = com.example.vibefinance.theme.VibeMotion.defaultSpatial(),
                label = "topEnd_$index"
            )
            val bottomEnd by animateDpAsState(
                targetValue = restingBottomEnd,
                animationSpec = com.example.vibefinance.theme.VibeMotion.defaultSpatial(),
                label = "bottomEnd_$index"
            )
            
            val shape = completePressShape(
                RoundedCornerShape(
                    topStart = topStart, bottomStart = bottomStart,
                    topEnd = topEnd, bottomEnd = bottomEnd
                ),
                RoundedCornerShape(pressedCorner),
                shapeProgress
            )

            val colorMotion = rememberConnectedButtonColorMotion(
                isSelected = isSelected,
                isPressed = isPressed.value,
                preserveContentColors = preserveContentColors
            )
            
            val itemModifier = if (isScrollable) Modifier else Modifier.weight(1f)
            
            val haptic = rememberVibeHapticFeedback()
    val hapticView = androidx.compose.ui.platform.LocalView.current
            val view = LocalView.current

            Surface(
                color = colorMotion.containerColor,
                contentColor = colorMotion.contentColor,
                shape = shape,
                modifier = itemModifier
                    .then(itemModifierProvider?.invoke(index) ?: Modifier)
                    .then(if (isScrollable) Modifier.bringIntoViewRequester(revealRequester) else Modifier)
                    .then(spatialMotion)
                    .clip(shape)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = ripple(bounded = true, color = colorMotion.rippleColor),
                        onClick = {
                            if (hapticsEnabled) {
                                com.example.vibefinance.util.VibeHaptics.selection(hapticView)
                            }
                            view.playSoundEffect(SoundEffectConstants.CLICK)
                            onItemSelected(index)
                        }
                    )
            ) {
                Row(
                    modifier = Modifier
                        .then(colorMotion.contentModifier)
                        // Animate each chip's width, so following siblings move continuously.
                        // A fill-width parent alone cannot animate its children's positions.
                        .then(if (isScrollable) Modifier.animateContentSize(
                            com.example.vibefinance.theme.VibeMotion.defaultSpatial()
                        ) else Modifier)
                        .padding(vertical = 8.dp, horizontal = if (isScrollable) 12.dp else 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AnimatedVisibility(
                        visible = isSelected,
                        enter = fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + expandHorizontally(
                            animationSpec = com.example.vibefinance.theme.VibeMotion.defaultSpatial()
                        ),
                        exit = fadeOut(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + shrinkHorizontally(
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                        )
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = colorMotion.contentColor
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                    }
                    
                    if (iconProvider != null) {
                        iconProvider(item, colorMotion.contentColor)
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    
                    Text(
                        text = labelProvider(item),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = colorMotion.contentColor,
                        maxLines = 1,
                        softWrap = false,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                }
            }
        }
        trailingContent?.invoke()
    }
}
}

@Composable
fun ExpressiveAddButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    restingCorner: Dp = 24.dp,
    pressedCorner: Dp = 8.dp
) {
    val interactionSource = remember { MutableInteractionSource() }
    val view = LocalView.current
    val hapticView = androidx.compose.ui.platform.LocalView.current
    val shapeProgress by rememberCompletePressProgress(interactionSource)
    val cornerRadius = androidx.compose.ui.unit.lerp(restingCorner, pressedCorner, shapeProgress)
    val shape = RoundedCornerShape(cornerRadius)
    var clickTrigger by remember { mutableIntStateOf(0) }
    val iconBounceModifier = com.example.vibefinance.ui.components.rememberPostPressIconBounce(
        selected = false,
        clickTrigger = clickTrigger,
        restingSelectedScale = 1f
    )

    ConnectedButtonRipple {
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
            contentColor = MaterialTheme.colorScheme.primary,
            shape = shape,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            modifier = modifier
                .clip(shape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true),
                    onClick = {
                        view.playSoundEffect(SoundEffectConstants.CLICK)
                        com.example.vibefinance.util.VibeHaptics.selection(hapticView)
                        clickTrigger++
                        onClick()
                    }
                )
        ) {
            Row(
                modifier = Modifier.padding(vertical = 8.dp, horizontal = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp).then(iconBounceModifier),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    softWrap = false,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun ModeSwitcherAnimatedIcon(
    mode: TransactionMode,
    tint: Color,
    isSelected: Boolean,
    clickTrigger: Int,
    modifier: Modifier = Modifier,
    iconSize: androidx.compose.ui.unit.Dp = 18.dp
) {
    val reducedMotion = com.example.vibefinance.ui.preferences.LocalExperience.current.motion != com.example.vibefinance.ui.preferences.MotionLevel.FULL
    val density = LocalDensity.current
    val densityFactor = density.density
    val iconSizePx = with(density) { iconSize.toPx() }
    val scale = iconSizePx / 24f

    // Kinetic active scale (Material 3 Expressive pop when selected)
    val animScale = remember { Animatable(if (isSelected) 1.08f else 1f) }

    // Stroke draw-in / trim paths progress for Expense and Income (0f -> 1f)
    val drawProgress = remember { Animatable(1f) }

    // Directional slide offsets for Transfer:
    // Upper arrow slides right (positive X offset)
    // Lower arrow slides left (negative X offset)
    val upperSlideX = remember { Animatable(0f) }
    val lowerSlideX = remember { Animatable(0f) }

    // Pre-create and cache vector paths and PathMeasures for 0-allocation 120 FPS rendering
    val expenseLinePath = remember(scale) {
        Path().apply {
            moveTo(2.5f * scale, 7.5f * scale)
            lineTo(9.5f * scale, 14.5f * scale)
            lineTo(13.5f * scale, 10.5f * scale)
            lineTo(21.0f * scale, 18.0f * scale)
        }
    }
    val expenseHead1Path = remember(scale) {
        Path().apply {
            moveTo(21.0f * scale, 18.0f * scale)
            lineTo(15.0f * scale, 18.0f * scale)
        }
    }
    val expenseHead2Path = remember(scale) {
        Path().apply {
            moveTo(21.0f * scale, 18.0f * scale)
            lineTo(21.0f * scale, 12.0f * scale)
        }
    }

    val incomeLinePath = remember(scale) {
        Path().apply {
            moveTo(2.5f * scale, 16.5f * scale)
            lineTo(9.5f * scale, 9.5f * scale)
            lineTo(13.5f * scale, 13.5f * scale)
            lineTo(21.0f * scale, 6.0f * scale)
        }
    }
    val incomeHead1Path = remember(scale) {
        Path().apply {
            moveTo(21.0f * scale, 6.0f * scale)
            lineTo(15.0f * scale, 6.0f * scale)
        }
    }
    val incomeHead2Path = remember(scale) {
        Path().apply {
            moveTo(21.0f * scale, 6.0f * scale)
            lineTo(21.0f * scale, 12.0f * scale)
        }
    }

    val transferUpperPath = remember(scale) {
        Path().apply {
            moveTo(21f * scale, 9f * scale)
            lineTo(17.01f * scale, 5f * scale)
            lineTo(17.01f * scale, 8f * scale)
            lineTo(10f * scale, 8f * scale)
            lineTo(10f * scale, 10f * scale)
            lineTo(17.01f * scale, 10f * scale)
            lineTo(17.01f * scale, 13f * scale)
            close()
        }
    }
    val transferLowerPath = remember(scale) {
        Path().apply {
            moveTo(6.99f * scale, 11f * scale)
            lineTo(3f * scale, 15f * scale)
            lineTo(6.99f * scale, 19f * scale)
            lineTo(6.99f * scale, 16f * scale)
            lineTo(14f * scale, 16f * scale)
            lineTo(14f * scale, 14f * scale)
            lineTo(6.99f * scale, 14f * scale)
            close()
        }
    }

    val expenseLineMeasure = remember(expenseLinePath) {
        PathMeasure().apply { setPath(expenseLinePath, false) }
    }
    val expenseHead1Measure = remember(expenseHead1Path) {
        PathMeasure().apply { setPath(expenseHead1Path, false) }
    }
    val expenseHead2Measure = remember(expenseHead2Path) {
        PathMeasure().apply { setPath(expenseHead2Path, false) }
    }

    val incomeLineMeasure = remember(incomeLinePath) {
        PathMeasure().apply { setPath(incomeLinePath, false) }
    }
    val incomeHead1Measure = remember(incomeHead1Path) {
        PathMeasure().apply { setPath(incomeHead1Path, false) }
    }
    val incomeHead2Measure = remember(incomeHead2Path) {
        PathMeasure().apply { setPath(incomeHead2Path, false) }
    }

    val drawSegment = remember { Path() }
    val strokeWidthPx = with(density) { (iconSize.value * 2.1f / 18f).dp.toPx() }
    val strokeStyle = remember(strokeWidthPx) {
        Stroke(
            width = strokeWidthPx,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    }

    LaunchedEffect(isSelected) {
        if (reducedMotion) {
            animScale.snapTo(if (isSelected) 1.08f else 1f)
        } else {
            animScale.animateTo(
                targetValue = if (isSelected) 1.08f else 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
    }

    LaunchedEffect(clickTrigger, isSelected) {
        if (clickTrigger == 0 && !isSelected) {
            drawProgress.snapTo(1f)
            upperSlideX.snapTo(0f)
            lowerSlideX.snapTo(0f)
            return@LaunchedEffect
        }

        if (reducedMotion) {
            drawProgress.snapTo(1f)
            upperSlideX.snapTo(0f)
            lowerSlideX.snapTo(0f)
            return@LaunchedEffect
        }

        when (mode) {
            TransactionMode.EXPENSE, TransactionMode.INCOME -> {
                if (isSelected) {
                    drawProgress.snapTo(0f)
                    drawProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(
                            durationMillis = 1200,
                            easing = FastOutSlowInEasing
                        )
                    )
                } else {
                    drawProgress.snapTo(1f)
                }
            }
            TransactionMode.TRANSFER -> {
                if (isSelected) {
                    launch {
                        upperSlideX.snapTo(0f)
                        upperSlideX.animateTo(
                            targetValue = 4.5f,
                            animationSpec = tween(durationMillis = 280, easing = MotionTokens.EmphasizedDecelerate)
                        )
                        upperSlideX.animateTo(
                            targetValue = 0f,
                            animationSpec = com.example.vibefinance.theme.VibeMotion.slowSpatial()
                        )
                    }
                    launch {
                        lowerSlideX.snapTo(0f)
                        lowerSlideX.animateTo(
                            targetValue = -4.5f,
                            animationSpec = tween(durationMillis = 280, easing = MotionTokens.EmphasizedDecelerate)
                        )
                        lowerSlideX.animateTo(
                            targetValue = 0f,
                            animationSpec = com.example.vibefinance.theme.VibeMotion.slowSpatial()
                        )
                    }
                } else {
                    upperSlideX.snapTo(0f)
                    lowerSlideX.snapTo(0f)
                }
            }
        }
    }

    Canvas(
        modifier = modifier
            .size(iconSize)
            .graphicsLayer {
                scaleX = animScale.value
                scaleY = animScale.value
            }
    ) {
        when (mode) {
            TransactionMode.EXPENSE -> {
                val p = drawProgress.value
                val lineProgress = (p / 0.78f).coerceIn(0f, 1f)
                val headProgress = ((p - 0.65f) / 0.35f).coerceIn(0f, 1f)

                if (lineProgress > 0f) {
                    drawSegment.reset()
                    expenseLineMeasure.getSegment(0f, expenseLineMeasure.length * lineProgress, drawSegment, true)
                    drawPath(drawSegment, color = tint, style = strokeStyle)
                }

                if (headProgress > 0f) {
                    drawSegment.reset()
                    expenseHead1Measure.getSegment(0f, expenseHead1Measure.length * headProgress, drawSegment, true)
                    drawPath(drawSegment, color = tint, style = strokeStyle)

                    drawSegment.reset()
                    expenseHead2Measure.getSegment(0f, expenseHead2Measure.length * headProgress, drawSegment, true)
                    drawPath(drawSegment, color = tint, style = strokeStyle)
                }
            }
            TransactionMode.INCOME -> {
                val p = drawProgress.value
                val lineProgress = (p / 0.78f).coerceIn(0f, 1f)
                val headProgress = ((p - 0.65f) / 0.35f).coerceIn(0f, 1f)

                if (lineProgress > 0f) {
                    drawSegment.reset()
                    incomeLineMeasure.getSegment(0f, incomeLineMeasure.length * lineProgress, drawSegment, true)
                    drawPath(drawSegment, color = tint, style = strokeStyle)
                }

                if (headProgress > 0f) {
                    drawSegment.reset()
                    incomeHead1Measure.getSegment(0f, incomeHead1Measure.length * headProgress, drawSegment, true)
                    drawPath(drawSegment, color = tint, style = strokeStyle)

                    drawSegment.reset()
                    incomeHead2Measure.getSegment(0f, incomeHead2Measure.length * headProgress, drawSegment, true)
                    drawPath(drawSegment, color = tint, style = strokeStyle)
                }
            }
            TransactionMode.TRANSFER -> {
                translate(left = upperSlideX.value * densityFactor, top = 0f) {
                    drawPath(transferUpperPath, color = tint)
                }
                translate(left = lowerSlideX.value * densityFactor, top = 0f) {
                    drawPath(transferLowerPath, color = tint)
                }
            }
        }
    }
}

@Composable
internal fun AddExpenseSheetContent(
    state: com.example.vibefinance.ui.FinanceUiState,
    onIntent: (com.example.vibefinance.ui.FinanceIntent) -> Unit,
    onDismissAddDialog: () -> Unit,
    initialMode: TransactionMode = TransactionMode.EXPENSE,
    categoryFrequency: Map<String, Int>,
    accountFrequency: Map<Long, Int>,
    modifier: Modifier = Modifier,
    exchangeRateLoader: ExchangeRateLoader? = null,
    prefilledDestinationAccountId: Long? = null,
    selectorNavigationReady: Boolean = true,
    sharedDraft: AddTransactionDraft? = null,
    reimbursementResult: com.example.vibefinance.ui.BatchTransactionResult? = null,
    autoLaunchReceiptScanner: Boolean = false
) {
    val context = LocalContext.current
    val localFocusManager = LocalFocusManager.current
    val haptic = rememberVibeHapticFeedback()
    val hapticView = androidx.compose.ui.platform.LocalView.current
    val draft = sharedDraft ?: rememberSaveable(saver = AddTransactionDraft.Saver) {
        AddTransactionDraft(initialMode,
            state.accounts.sortedByDescending { accountFrequency[it.id] ?: 0 }
                .firstOrNull { it.id != prefilledDestinationAccountId }?.id,
            prefilledDestinationAccountId)
    }
    var typedAmount by draft.amount
    var calculatorEvaluated by draft.evaluated
    var entrySubmitting by remember { mutableStateOf(false) }
    var repaymentEnabled by rememberSaveable { mutableStateOf(false) }
    var repaymentExpenseId by rememberSaveable { mutableLongStateOf(0L) }
    val repaymentRequestId = rememberSaveable { java.util.UUID.randomUUID().toString() }
    val repaymentOperation = reimbursementResult?.takeIf { it.requestId == repaymentRequestId }
    LaunchedEffect(repaymentOperation) {
        if (repaymentOperation != null) {
            entrySubmitting = repaymentOperation.processing
            if (!repaymentOperation.processing && repaymentOperation.success) onDismissAddDialog()
        }
    }
    val calculatorView = androidx.compose.ui.platform.LocalView.current
    val calculatorPress: (String) -> Unit = { key ->
        val next = com.example.vibefinance.util.KeypadCalculatorEngine.press(
            com.example.vibefinance.util.KeypadCalculatorEngine.State(typedAmount, calculatorEvaluated), key)
        typedAmount = next.expression; calculatorEvaluated = next.evaluated
    }
    var descriptionText by draft.description
    var expenseIcon by rememberSaveable { mutableStateOf<String?>(null) }
    var userPickedExpenseIcon by rememberSaveable { mutableStateOf(false) }
    var isDailyBudget by rememberSaveable { mutableStateOf(true) }

    val entryMotion = com.example.vibefinance.ui.preferences.LocalExperience.current.motion
    val repaymentEnter = if (entryMotion == com.example.vibefinance.ui.preferences.MotionLevel.MINIMAL) EnterTransition.None
        else fadeIn(MotionTokens.emphasizedEnter(180)) + expandVertically(animationSpec = MotionTokens.emphasized(240))
    val repaymentExit = if (entryMotion == com.example.vibefinance.ui.preferences.MotionLevel.MINIMAL) ExitTransition.None
        else fadeOut(MotionTokens.emphasizedExit(120)) + shrinkVertically(animationSpec = MotionTokens.emphasized(240))
    fun AnimatedContentTransitionScope<TransactionMode>.entryModeTransform(): ContentTransform {
        val minimal = entryMotion == com.example.vibefinance.ui.preferences.MotionLevel.MINIMAL
        return (if (minimal) EnterTransition.None togetherWith ExitTransition.None
            else fadeIn(tween(150)) togetherWith fadeOut(tween(120)))
            .using(SizeTransform(clip = true) { _, _ ->
                if (minimal) snap() else tween(240, easing = FastOutSlowInEasing)
            })
    }
    val transactionMode by draft.mode
    val isRepaymentActive = transactionMode == TransactionMode.INCOME && repaymentEnabled
    val repaymentExpense = state.transactions.firstOrNull { it.id == repaymentExpenseId &&
        com.example.vibefinance.util.Reimbursements.isExpense(it) && it.timestamp <= System.currentTimeMillis() }
    BackHandler(enabled = isRepaymentActive && entrySubmitting) { }
    val isTransfer = transactionMode == TransactionMode.TRANSFER
    var selectedCurrency by draft.currency
    val defaultRateLoader = remember(context.applicationContext) {
        ExchangeRateRepository(java.io.File(context.applicationContext.cacheDir, "exchange_rates"))
    }
    val rateLoader = exchangeRateLoader ?: defaultRateLoader
    var rateResult by remember { mutableStateOf<ExchangeRateResult?>(null) }
    var rateLoading by remember { mutableStateOf(false) }
    var rateRefreshRequest by remember { mutableIntStateOf(0) }
    var lastRequestedCurrency by remember { mutableStateOf<String?>(null) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { rateRefreshRequest++ }
    LaunchedEffect(selectedCurrency, rateRefreshRequest, rateLoader) {
        val forceRefresh = lastRequestedCurrency == selectedCurrency
        lastRequestedCurrency = selectedCurrency
        rateResult = null
        rateLoading = selectedCurrency != "HKD"
        if (selectedCurrency != "HKD") {
            rateResult = rateLoader.load(selectedCurrency, forceRefresh)
            rateLoading = false
        }
    }
    // A result from the previous currency cannot be used between selection and its effect.
    val rateQuote = rateResult?.quote?.takeIf { it.currencyCode == selectedCurrency }
    val rawAmount = com.example.vibefinance.util.KeypadCalculatorEngine.result(typedAmount)?.toDouble()?.takeIf { it.isFinite() && it >= 0 }
    fun convertToHkd(amount: Double?): Double? = amount?.let {
        if (selectedCurrency == "HKD") it else rateQuote?.let { quote ->
            runCatching { quote.convert(it) }.getOrNull()
        }
    }
    val convertedAmount = convertToHkd(rawAmount)
    val repaymentAmount = convertedAmount?.let { java.math.BigDecimal.valueOf(it).setScale(2, java.math.RoundingMode.HALF_UP) }
    // A trailing operator keeps the completed expression's prediction while Apply stays disabled.
    val calculationPreview = com.example.vibefinance.util.KeypadCalculatorEngine.preview(typedAmount)
    val convertedPreviewAmount = convertToHkd(calculationPreview?.toDouble()?.takeIf { it.isFinite() && it >= 0 })
    val parsedAmount = typedAmount.toDoubleOrNull() ?: (rawAmount ?: (calculationPreview?.toDouble() ?: 0.0))
    val liveEffectiveAmount = convertToHkd(parsedAmount) ?: parsedAmount


    val expenseCategories = remember(state.categoryMergeRules) {
        com.example.vibefinance.data.entity.categoryChoices(com.example.vibefinance.data.entity.CategoryKind.EXPENSE,
            state.transactions, state.subscriptions, state.categoryLimits, state.categoryMergeRules).toMutableStateList()
    }
    val incomeCategories = remember(state.categoryMergeRules) {
        com.example.vibefinance.data.entity.categoryChoices(com.example.vibefinance.data.entity.CategoryKind.INCOME,
            state.transactions, state.subscriptions, state.categoryLimits, state.categoryMergeRules).toMutableStateList()
    }

    val sortedExpenseCategories = remember(expenseCategories.toList(), categoryFrequency) {
        expenseCategories.sortedWith(
            compareByDescending<String> { categoryFrequency[it] ?: 0 }
        )
    }
    val sortedIncomeCategories = remember(incomeCategories.toList(), categoryFrequency) {
        incomeCategories.sortedWith(
            compareByDescending<String> { categoryFrequency[it] ?: 0 }
        )
    }
    val sortedAccounts = remember(state.accounts, accountFrequency, transactionMode) {
        state.accounts.sortedWith(
            compareByDescending<AccountEntity> { (accountFrequency[it.id] ?: 0) > 0 }
                .thenByDescending { accountFrequency[it.id] ?: 0 }
                .thenBy { account ->
                    when (transactionMode) {
                        TransactionMode.EXPENSE -> when (account.type) {
                            AccountType.CC -> 0
                            AccountType.DEBIT -> 1
                            AccountType.CASH -> 2
                            AccountType.BANK -> 3
                            AccountType.INVESTMENT -> 4
                        }
                        TransactionMode.INCOME -> when (account.type) {
                            AccountType.BANK -> 0
                            AccountType.CASH -> 1
                            AccountType.DEBIT -> 2
                            AccountType.CC -> 3
                            AccountType.INVESTMENT -> 4
                        }
                        TransactionMode.TRANSFER -> when (account.type) {
                            AccountType.BANK -> 0
                            AccountType.CASH -> 1
                            AccountType.DEBIT -> 2
                            AccountType.CC -> 3
                            AccountType.INVESTMENT -> 4
                        }
                    }
                }
                .thenByDescending { it.balance }
                .thenBy { it.name.lowercase(Locale.ROOT) }
        )
    }

    val initialExpenseCat = remember { sortedExpenseCategories.firstOrNull() ?: "Food" }
    val initialIncomeCat = remember { sortedIncomeCategories.firstOrNull() ?: "Salary" }
    var expenseCategoryText by rememberSaveable { mutableStateOf(initialExpenseCat) }
    var incomeCategoryText by rememberSaveable { mutableStateOf(initialIncomeCat) }

    var selectedAccountId by draft.sourceAccountId
    var selectedToAccountId by draft.destinationAccountId
    val selectedAccount = state.accounts.firstOrNull { it.id == selectedAccountId }
    val selectedToAccount = state.accounts.firstOrNull { it.id == selectedToAccountId }
    var transferAutoSelectHint by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(transactionMode, state.accounts) {
        if (transactionMode != TransactionMode.TRANSFER) return@LaunchedEffect
        if (draft.transferAutoSelectApplied.value) return@LaunchedEffect
        if (draft.userEditedSource.value && draft.userEditedDestination.value) return@LaunchedEffect
        if (!com.example.vibefinance.util.RecentBankAppDetector.isEnabled(context)) return@LaunchedEffect
        val selection = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val recent = com.example.vibefinance.util.RecentBankAppDetector.queryRecentForegroundPackages(context)
            com.example.vibefinance.util.RecentBankAppDetector.resolveTransferAccounts(
                recentPackages = recent,
                accounts = state.accounts,
                accountFrequency = accountFrequency,
                prefilledDestinationAccountId = prefilledDestinationAccountId,
            )
        } ?: return@LaunchedEffect

        var changed = false
        if (!draft.userEditedSource.value && selection.sourceAccountId != null) {
            selectedAccountId = selection.sourceAccountId
            if (selectedToAccountId == selection.sourceAccountId) {
                selectedToAccountId = null
            }
            changed = true
        }
        if (!draft.userEditedDestination.value && prefilledDestinationAccountId == null && selection.destinationAccountId != null) {
            if (selection.destinationAccountId != selectedAccountId) {
                selectedToAccountId = selection.destinationAccountId
                changed = true
            }
        }
        if (changed) {
            draft.transferAutoSelectApplied.value = true
            transferAutoSelectHint = selection.matchedAccountNames.joinToString(" → ")
        }
    }

    var showInlineAddCategory by remember { mutableStateOf(false) }
    var isCategoryExpanded by rememberSaveable { mutableStateOf(false) }
    val categoryExpansion = updateTransition(isCategoryExpanded, label = "EntryCategoryExpansion")
    var showAccountPickerSheet by rememberSaveable { mutableStateOf(false) }
    var isPickingDestination by rememberSaveable { mutableStateOf(false) }
    var showInlineAddAccountInSheet by remember { mutableStateOf(false) }

    val selectorOverlay = rememberSaveable(saver = EntrySelectorOverlayState.Saver) {
        EntrySelectorOverlayState(null)
    }
    BackHandler(enabled = selectorOverlay.activeTag != null || selectorOverlay.pendingTag != null) { selectorOverlay.close() }
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    var guideStep by rememberSaveable { mutableStateOf<EntryGuideStep?>(null) }
    val categoryReveal = remember { BringIntoViewRequester() }
    var categoryCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var entryViewportCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val accountReveal = remember { BringIntoViewRequester() }
    val repaymentReveal = remember { BringIntoViewRequester() }
    val destinationReveal = remember { BringIntoViewRequester() }
    val amountKeyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    fun changeRepayment(value: Boolean) {
        repaymentEnabled = value
        guideStep = null
        selectorOverlay.close()
    }
    val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    LaunchedEffect(guideStep, transactionMode, imeVisible) {
        // Wait for the keyboard to leave before revealing the next choice in the resized form.
        if (!imeVisible) {
            withFrameNanos { }
            when (guideStep) {
                EntryGuideStep.CATEGORY -> {
                    snapshotFlow { categoryExpansion.currentState && !categoryExpansion.isRunning }.first { it }
                    withFrameNanos { }
                    categoryReveal.bringIntoView()
                    val category = categoryCoordinates
                    val viewport = entryViewportCoordinates
                    if (category?.isAttached == true && viewport?.isAttached == true) {
                        val target = (scrollState.value + viewport.localPositionOf(category, Offset.Zero).y)
                            .roundToInt().coerceIn(0, scrollState.maxValue)
                        if (entryMotion == com.example.vibefinance.ui.preferences.MotionLevel.MINIMAL) scrollState.scrollTo(target)
                        else scrollState.animateScrollTo(target)
                    }
                }
                EntryGuideStep.SOURCE -> {
                    accountReveal.bringIntoView()
                    isPickingDestination = false
                    showAccountPickerSheet = true
                }
                EntryGuideStep.DESTINATION -> {
                    destinationReveal.bringIntoView()
                    isPickingDestination = true
                    showAccountPickerSheet = true
                }
                null -> Unit
            }
        }
    }
    fun advanceAfterCategory() {
        if (guideStep == EntryGuideStep.CATEGORY) {
            isCategoryExpanded = false
            guideStep = EntryGuideStep.SOURCE
        }
    }
    var isScanningReceipt by remember { mutableStateOf(false) }
    var receiptCaptureOpening by remember { mutableStateOf(false) }
    var showReceiptCaptureSheet by rememberSaveable(autoLaunchReceiptScanner) { mutableStateOf(autoLaunchReceiptScanner) }
    var pendingReceiptCrop by remember { mutableStateOf<PendingReceiptCrop?>(null) }
    var receiptScanStatus by remember { mutableStateOf<ReceiptScanStatus?>(null) }
    var lastScannedReceipt by remember { mutableStateOf<com.example.vibefinance.ai.ScannedReceipt?>(null) }
    var appliedReceiptDateMillis by remember { mutableStateOf<Long?>(null) }
    var viewingReceiptRawText by remember { mutableStateOf(false) }
    var receiptImagePath by draft.receiptImagePath
    var previewingReceiptPhoto by remember { mutableStateOf(false) }
    val scannerMotion = rememberTapIconMotion(TapIconEffect.SCANNER)

    LaunchedEffect(receiptScanStatus) {
        if (receiptScanStatus is ReceiptScanStatus.Success || receiptScanStatus is ReceiptScanStatus.Error) {
            kotlinx.coroutines.delay(3500L)
            receiptScanStatus = null
        }
    }

    val knownReceiptMerchants = remember(state.transactions) {
        state.transactions
            .asSequence()
            .filter { !it.isBalanceAdjustment && it.toAccountId == null && it.description.isNotBlank() }
            .map { it.description.trim() }
            .distinct()
            .take(200)
            .toList()
    }

    fun runOcrOnPreparedReceipt(storedPath: String, photoUri: android.net.Uri) {
        val previousPhoto = receiptImagePath
        receiptImagePath = storedPath
        if (previousPhoto != null && previousPhoto != storedPath) {
            scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                com.example.vibefinance.ai.ReceiptImagePreprocessor.deleteReceiptPhoto(context, previousPhoto)
            }
        }
        isScanningReceipt = true
        receiptScanStatus = ReceiptScanStatus.Scanning
        scope.launch {
            try {
                val scanned = com.example.vibefinance.ai.ReceiptScannerEngine.scanReceipt(
                    context = context,
                    imageUri = photoUri,
                    defaultCurrencyCode = selectedCurrency,
                    knownMerchants = knownReceiptMerchants,
                    expenseCategories = expenseCategories.toList(),
                    categoryMergeRules = state.categoryMergeRules,
                )
                if (scanned != null && (scanned.totalAmount > 0.0 || scanned.merchantName.isNotBlank())) {
                    lastScannedReceipt = scanned
                    appliedReceiptDateMillis = null
                    val matchedCurrency = CurrencyEngine.supportedCurrencies.firstOrNull {
                        it.code.equals(scanned.currencyCode, ignoreCase = true)
                    }
                    if (matchedCurrency != null) {
                        selectedCurrency = matchedCurrency.code
                    }
                    val resolvedCurrency = matchedCurrency?.code
                        ?: scanned.currencyCode.ifBlank { selectedCurrency }
                    if (scanned.totalAmount > 0.0) {
                        typedAmount = com.example.vibefinance.data.InMemoryDatabase.formatEditableMoney(scanned.totalAmount)
                        calculatorEvaluated = false
                    }
                    if (scanned.merchantName.isNotBlank()) {
                        descriptionText = scanned.merchantName
                    }
                    val matchedExpense = expenseCategories.firstOrNull {
                        it.equals(scanned.category, ignoreCase = true)
                    }
                    val matchedIncome = incomeCategories.firstOrNull {
                        it.equals(scanned.category, ignoreCase = true)
                    }
                    if (matchedExpense != null) {
                        expenseCategoryText = matchedExpense
                    } else if (matchedIncome != null) {
                        incomeCategoryText = matchedIncome
                    }
                    val displayAmount = if (scanned.totalAmount > 0.0) {
                        formatScannedDisplayAmount(scanned.totalAmount, resolvedCurrency)
                    } else {
                        "—"
                    }
                    receiptScanStatus = ReceiptScanStatus.Success(
                        currencyCode = resolvedCurrency,
                        formattedAmount = displayAmount,
                        merchantName = scanned.merchantName,
                    )
                    com.example.vibefinance.util.VibeHaptics.successConfirm(hapticView)
                } else {
                    lastScannedReceipt = scanned
                    receiptScanStatus = ReceiptScanStatus.Error(
                        context.getString(R.string.receipt_scan_failed_retry)
                    )
                    com.example.vibefinance.util.VibeHaptics.warningAlert(hapticView)
                }
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (_: Throwable) {
                receiptScanStatus = ReceiptScanStatus.Error(
                    context.getString(R.string.receipt_scan_failed_retry)
                )
                com.example.vibefinance.util.VibeHaptics.warningAlert(hapticView)
            } finally {
                isScanningReceipt = false
            }
        }
    }

    val receiptCaptureController = rememberReceiptCaptureController(
        onImageSelected = { uri, tempFile ->
            showReceiptCaptureSheet = false
            pendingReceiptCrop = PendingReceiptCrop(uri = uri, tempFile = tempFile)
        },
        onCameraLaunchError = {
            receiptScanStatus = ReceiptScanStatus.Error(
                context.getString(R.string.receipt_scan_camera_error)
            )
            com.example.vibefinance.util.VibeHaptics.warningAlert(hapticView)
        },
    )

    val expressionPreview = if (typedAmount.drop(1).any { it == '+' || it == '-' }) {
        calculationPreview?.setScale(2)?.toPlainString() ?: "—"
    } else null
    CompositionLocalProvider(LocalEntrySelectorOverlay provides selectorOverlay,
        LocalEntrySelectorNavigationReady provides selectorNavigationReady) {
        BoxWithConstraints(modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface).testTag("EntryForm")) {
            // Short viewports (landscape/IME/large text) keep fields reachable by allowing the
            // hero to scroll with the form. The navigation row and 54dp keypad stay fixed.
            val scrollHero = maxHeight < 520.dp || LocalDensity.current.fontScale > 1.5f
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.paneEntrance(0)) {
                    TransactionEntryTopBar(transactionMode, selectedCurrency, { selectedCurrency = it }, { if (!entrySubmitting) onDismissAddDialog() })
                }
                ScrollBlurContainer(scrollState, Modifier.weight(1f).fillMaxWidth().testTag("EntryScrollContent")
                    .onGloballyPositioned { entryViewportCoordinates = it },
                    vertical = true, tagPrefix = "EntryScrollContent", blurActive = selectorOverlay.activeTag == null) { source ->
                    Column(source.fillMaxWidth().verticalScroll(scrollState).padding(horizontal = 16.dp)) {
                        val modeChoices = remember { listOf(TransactionMode.EXPENSE, TransactionMode.INCOME, TransactionMode.TRANSFER) }
                        val isDarkTheme = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f)
                        ExpressiveConnectedButtonGroup(
                            items = modeChoices,
                            selectedIndex = modeChoices.indexOf(transactionMode),
                            onItemSelected = { index ->
                                if (!entrySubmitting && draft.switchMode(modeChoices[index])) {
                                    guideStep = null
                                    showInlineAddCategory = false
                                    isCategoryExpanded = false
                                    com.example.vibefinance.util.VibeHaptics.selection(hapticView)
                                }
                            },
                            modifier = Modifier
                                .paneEntrance(1)
                                .fillMaxWidth()
                                .padding(top = 4.dp, bottom = 12.dp)
                                .testTag("TransactionModeSwitcher"),
                            inactiveContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            activeContainerColor = if (isDarkTheme) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.primary,
                            activeContentColor = if (isDarkTheme) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onPrimary,
                            focusBackdropColor = MaterialTheme.colorScheme.surface,
                            itemModifierProvider = { index ->
                                Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("TransactionMode_${modeChoices[index].name}")
                            },
                            animatedIconProvider = { mode, tint, isSelected, clickTrigger ->
                                ModeSwitcherAnimatedIcon(
                                    mode = mode,
                                    tint = tint,
                                    isSelected = isSelected,
                                    clickTrigger = clickTrigger
                                )
                            },
                            labelProvider = { mode ->
                                stringResource(
                                    when (mode) {
                                        TransactionMode.EXPENSE -> R.string.filter_expense
                                        TransactionMode.INCOME -> R.string.filter_income
                                        TransactionMode.TRANSFER -> R.string.filter_transfer
                                    }
                                )
                            }
                        )

                        val currencyInfo = remember(selectedCurrency) {
                            CurrencyEngine.supportedCurrencies.firstOrNull { it.code == selectedCurrency }
                                ?: CurrencyEngine.supportedCurrencies.first()
                        }
                        val currencySymbol = if (selectedCurrency == "HKD") "HK$" else currencyInfo.symbol
                        val amountFocusRequester = remember { FocusRequester() }
                        // Request once after entry motion; mode changes retain the same field/focus.
                        LaunchedEffect(selectorNavigationReady) {
                            if (selectorNavigationReady) {
                                amountFocusRequester.requestFocus()
                                withFrameNanos { }
                                amountKeyboard?.show()
                            }
                        }


                        Row(
                            modifier = Modifier
                                .paneEntrance(2)
                                .fillMaxWidth()
                                .padding(vertical = 12.dp)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    amountFocusRequester.requestFocus()
                                },
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "$currencySymbol ",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontSize = 40.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            )
                            TransactionEntryAmount(
                                amount = typedAmount, onAmountChange = { typedAmount = it },
                                onDone = {
                                    if (!entrySubmitting && rawAmount != null && rawAmount > 0) {
                                        localFocusManager.clearFocus()
                                        amountKeyboard?.hide()
                                        isCategoryExpanded = !isTransfer && !isRepaymentActive
                                        guideStep = if (isRepaymentActive) null else if (isTransfer) EntryGuideStep.SOURCE else EntryGuideStep.CATEGORY
                                        if (isRepaymentActive) scope.launch { withFrameNanos { }; repaymentReveal.bringIntoView() }
                                    }
                                },
                                focusRequester = amountFocusRequester,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (typedAmount.isNotEmpty() && typedAmount != "0") {
                                Spacer(modifier = Modifier.width(6.dp))
                                IconButton(
                                    onClick = {
                                        typedAmount = "0"
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    },
                                    modifier = Modifier.size(48.dp).testTag("ClearButton48dp")
                                ) {
                                    Icon(
                                        Icons.Default.Clear,
                                        contentDescription = "Clear",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        MotionSection(selectedCurrency != "HKD") {
                            CurrencyRateStatus(selectedCurrency,
                                rateResult?.takeIf { it.quote == null || it.quote.currencyCode == selectedCurrency },
                                rateLoading || rateResult == null, convertedPreviewAmount,
                                onRefresh = { rateRefreshRequest++ })
                        }

                        // ==========================================
                        // BENTO CARD 1: Budget & Note (RoundedCornerShape(22.dp))
                        // ==========================================
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .paneEntrance(3)
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                AnimatedContent(
                                    targetState = transactionMode,
                                    transitionSpec = { entryModeTransform() },
                                    contentAlignment = Alignment.TopStart,
                                    modifier = Modifier.fillMaxWidth().testTag("EntryModePreview"),
                                    label = "Entry mode preview"
                                ) { previewMode ->
                                    when (previewMode) {
                                        TransactionMode.EXPENSE -> {
                            Column(Modifier.fillMaxWidth().testTag("EntryBudgetSection")) {
                                // 1. Count in Daily Budget Switch Card
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                isDailyBudget = !isDailyBudget
                                                com.example.vibefinance.util.VibeHaptics.selection(hapticView)
                                            }
                                            .padding(horizontal = 14.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stringResource(R.string.daily_budget_toggle_title),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = if (isDailyBudget) stringResource(R.string.daily_budget_toggle_desc_on) else stringResource(R.string.daily_budget_toggle_desc_off),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        AppSwitch(
                                            checked = isDailyBudget,
                                            onCheckedChange = {
                                                isDailyBudget = it
                                                com.example.vibefinance.util.VibeHaptics.selection(hapticView)
                                            }
                                        )
                                    }
                                }

                                // 2. Budget Preview Card (Dynamic calculation / Non-daily notice)
                                val budgetInfo = state.budgetInfo
                                if (budgetInfo != null && convertedPreviewAmount != null) {
                                    val inputAmount = convertedPreviewAmount
                                    val currentDailyRem = budgetInfo.dailyRemaining
                                    val simDailyRem = currentDailyRem - inputAmount
                                    val isOverBudget = simDailyRem < 0

                                    val futureDays = (budgetInfo.daysLeft - 1).coerceAtLeast(1)
                                    val newMonthlyRem = (budgetInfo.monthlyRemaining - inputAmount).coerceAtLeast(0.0)
                                    val newDailyForRest = newMonthlyRem / futureDays

                                    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f

                                    AnimatedContent(
                                        targetState = isDailyBudget,
                                        transitionSpec = {
                                            (fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) +
                                             expandVertically(animationSpec = com.example.vibefinance.theme.VibeMotion.defaultSpatial()))
                                                .togetherWith(fadeOut(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) +
                                                 shrinkVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)))
                                        },
                                        label = "budgetPreviewTransition"
                                    ) { isDaily ->
                                        if (isDaily) {
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = if (isOverBudget) {
                                                    if (isDarkTheme) Color(0xFF3B1414) else Color(0xFFFFF0F0)
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceContainerLow
                                                },
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (isOverBudget) {
                                                        if (isDarkTheme) Color(0xFFFF5252).copy(alpha = 0.5f) else Color(0xFFE57373)
                                                    } else {
                                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                                    }
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(bottom = 8.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = if (isOverBudget) Color(0xFFFF5252).copy(alpha = 0.18f) else Color(0xFF00E676).copy(alpha = 0.18f),
                                                        modifier = Modifier.size(36.dp)
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(
                                                                imageVector = if (isOverBudget) Icons.Default.Warning else Icons.Default.TrendingDown,
                                                                contentDescription = null,
                                                                tint = if (isOverBudget) Color(0xFFFF5252) else Color(0xFF00E676),
                                                                modifier = Modifier.size(20.dp)
                                                            )
                                                        }
                                                    }
                                                    Spacer(modifier = Modifier.width(12.dp))
                                                    Column {
                                                        Text(
                                                            text = if (isOverBudget) stringResource(R.string.ui_main_budget_warning) else stringResource(R.string.ui_main_budget_preview),
                                                            style = MaterialTheme.typography.titleSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (isOverBudget) (if (isDarkTheme) Color(0xFFFF8A80) else Color(0xFFB71C1C)) else MaterialTheme.colorScheme.onSurface
                                                        )
                                                        Text(
                                                            text = if (isOverBudget) {
                                                                stringResource(R.string.ui_main_budget_preview_over, String.format(Locale.US, "%.0f", -simDailyRem), String.format(Locale.US, "%.0f", newDailyForRest))
                                                            } else {
                                                                stringResource(R.string.ui_main_budget_preview_remaining, String.format(Locale.US, "%.0f", simDailyRem))
                                                            },
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                            }
                                        } else {
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = if (isDarkTheme) 0.35f else 0.5f),
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(bottom = 8.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f),
                                                        modifier = Modifier.size(36.dp)
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(
                                                                imageVector = Icons.Default.ShoppingCart,
                                                                contentDescription = null,
                                                                tint = MaterialTheme.colorScheme.secondary,
                                                                modifier = Modifier.size(20.dp)
                                                            )
                                                        }
                                                    }
                                                    Spacer(modifier = Modifier.width(12.dp))
                                                    Column {
                                                        Text(
                                                            text = stringResource(R.string.non_daily_preview_title),
                                                            style = MaterialTheme.typography.titleSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.secondary
                                                        )
                                                        Text(
                                                            text = stringResource(R.string.non_daily_preview_desc),
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                                        }
                                        TransactionMode.TRANSFER -> {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                AnimatedVisibility(
                                    visible = transferAutoSelectHint != null,
                                    enter = fadeIn(com.example.vibefinance.theme.VibeMotion.defaultEffects()) + expandVertically(com.example.vibefinance.theme.VibeMotion.fastSpatial()),
                                    exit = fadeOut(com.example.vibefinance.theme.VibeMotion.fastEffects()) + shrinkVertically(com.example.vibefinance.theme.VibeMotion.fastSpatial()),
                                ) {
                                    val hintLabel = transferAutoSelectHint.orEmpty()
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp).testTag("TransferAutoSelectHint"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.SwapHoriz,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Text(
                                                text = stringResource(R.string.transfer_auto_selected_banner, hintLabel),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            if (selectedAccountId != null && selectedToAccountId != null) {
                                                TextButton(
                                                    onClick = {
                                                        com.example.vibefinance.util.VibeHaptics.selection(hapticView)
                                                        val prevSource = selectedAccountId
                                                        selectedAccountId = selectedToAccountId
                                                        selectedToAccountId = prevSource
                                                        draft.userEditedSource.value = true
                                                        draft.userEditedDestination.value = true
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                    modifier = Modifier.heightIn(min = 32.dp).testTag("TransferAutoSelectSwap"),
                                                ) {
                                                    Text(stringResource(R.string.transfer_swap_accounts))
                                                }
                                            }
                                        }
                                    }
                                }
                                LiveTransferBalanceFlowCard(
                                    sourceAccount = selectedAccount,
                                    destAccount = selectedToAccount,
                                    amount = liveEffectiveAmount,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 8.dp)
                                )
                            }
                                        }
                                        TransactionMode.INCOME -> {
                            LiveIncomeAssetBoostCard(
                                receivingAccount = selectedAccount,
                                allAccounts = state.accounts,
                                amount = liveEffectiveAmount,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp)
                            )
                                        }
                                    }
                                }

                        OutlinedTextField(
                            value = descriptionText,
                            onValueChange = { input ->
                                descriptionText = input
                                val suggested = com.example.vibefinance.ai.MerchantRuleEngine.suggestClassification(context, input)
                                if (transactionMode == TransactionMode.INCOME) {
                                    if (suggested != null && incomeCategories.contains(suggested.category)) {
                                        incomeCategoryText = suggested.category
                                    }
                                } else {
                                    if (suggested != null && expenseCategories.contains(suggested.category)) {
                                        expenseCategoryText = suggested.category
                                    }
                                    if (transactionMode == TransactionMode.EXPENSE && !userPickedExpenseIcon) {
                                        expenseIcon = suggested?.customIcon
                                    }
                                }
                            },
                            placeholder = { Text(stringResource(when (transactionMode) {
                                TransactionMode.EXPENSE -> R.string.ui_main_note_hint_expense
                                TransactionMode.INCOME -> R.string.ui_main_note_hint_income
                                TransactionMode.TRANSFER -> R.string.ui_main_note_hint_transfer
                            }), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f), style = MaterialTheme.typography.bodyMedium) },
                            singleLine = true,
                            trailingIcon = {
                                IconButton(
                                    enabled = !isScanningReceipt && !receiptCaptureOpening && !showReceiptCaptureSheet && !scannerMotion.isRunning,
                                    onClick = {
                                        if (scannerMotion.start()) {
                                            receiptCaptureOpening = true
                                            scope.launch {
                                                try {
                                                    scannerMotion.awaitIdle()
                                                    showReceiptCaptureSheet = true
                                                } finally {
                                                    receiptCaptureOpening = false
                                                }
                                            }
                                        }
                                    },
                                    modifier = Modifier.size(48.dp).testTag("ReceiptScannerAction")
                                ) {
                                    if (isScanningReceipt) {
                                        androidx.compose.material3.LoadingIndicator(
                                            modifier = Modifier.size(20.dp),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.CameraAlt,
                                            contentDescription = stringResource(R.string.quick_scan_receipt),
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .then(
                                                    scannerMotion.shutterModifier(
                                                        ink = MaterialTheme.colorScheme.primary,
                                                        surface = MaterialTheme.colorScheme.surfaceContainerLow
                                                    )
                                                )
                                                .testTag("ReceiptScannerIcon")
                                        )
                                    }
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("EntryDescription")
                        )
                        ReceiptScanStatusPill(
                            status = receiptScanStatus,
                            onDismiss = { receiptScanStatus = null },
                        )
                        com.example.vibefinance.ui.components.EntryReceiptAttachmentChip(
                            receiptImagePath = receiptImagePath,
                            onPreview = { previewingReceiptPhoto = true },
                            onRemove = {
                                val toRemove = receiptImagePath
                                receiptImagePath = null
                                lastScannedReceipt = null
                                appliedReceiptDateMillis = null
                                if (toRemove != null) {
                                    scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                                        com.example.vibefinance.ai.ReceiptImagePreprocessor.deleteReceiptPhoto(context, toRemove)
                                    }
                                }
                            },
                        )
                        com.example.vibefinance.ui.components.ReceiptScanReviewStrip(
                            scanned = lastScannedReceipt,
                            currentTypedAmount = typedAmount,
                            appliedDateMillis = appliedReceiptDateMillis,
                            onSelectAmount = { picked ->
                                typedAmount = com.example.vibefinance.data.InMemoryDatabase.formatEditableMoney(picked)
                                calculatorEvaluated = false
                            },
                            onToggleReceiptDate = { dateMs ->
                                appliedReceiptDateMillis = dateMs
                            },
                            onViewRawText = { viewingReceiptRawText = true },
                        )
                        AnimatedVisibility(visible = transactionMode == TransactionMode.INCOME,
                            enter = repaymentEnter, exit = repaymentExit) {
                            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).toggleable(
                                value = repaymentEnabled, enabled = !entrySubmitting,
                                role = androidx.compose.ui.semantics.Role.Switch,
                                onValueChange = {
                                    changeRepayment(it)
                                    com.example.vibefinance.util.VibeHaptics.selection(hapticView)
                                }).padding(12.dp).testTag("IncomeReimbursement"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(stringResource(R.string.reimbursement_title), style = MaterialTheme.typography.titleSmall)
                                    Text(stringResource(R.string.income_reimbursement_hint), style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                AppSwitch(checked = repaymentEnabled, onCheckedChange = ::changeRepayment, enabled = !entrySubmitting,
                                    modifier = Modifier.clearAndSetSemantics { })
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = isRepaymentActive, enter = repaymentEnter, exit = repaymentExit,
                    modifier = Modifier.testTag("IncomeReimbursementExpansion")) {
                    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp).bringIntoViewRequester(repaymentReveal)
                            .testTag("IncomeReimbursementOptions")) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            ReimbursementExpenseSelector(state.transactions, repaymentExpenseId,
                                enabled = !entrySubmitting, onClear = { repaymentExpenseId = 0L }, onSelect = { repaymentExpenseId = it.id })
                            if (repaymentExpense?.isExcludedFromDailyBudget == true) {
                                Text(stringResource(R.string.reimbursement_excluded_hint), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                val budget = state.budgetInfo
                                val received = repaymentAmount?.toDouble()
                                if (budget != null && received != null && received > 0 && budget.totalMonthlyBudget > 0) {
                                    val zone = ZoneId.systemDefault()
                                    val today = LocalDate.now(zone)
                                    val start = Instant.ofEpochMilli(budget.startDate).atZone(zone).toLocalDate()
                                    val end = Instant.ofEpochMilli(budget.endDate).atZone(zone).toLocalDate()
                                    if (today in start..end && System.currentTimeMillis() >= budget.startDate) {
                                        val days = java.time.temporal.ChronoUnit.DAYS.between(today, end).toInt() + 1
                                        val increase = budget.reimbursementIncreaseToday(received, days)
                                        Text(
                                            stringResource(R.string.reimbursement_budget_preview, days, CurrencyEngine.formatHkd(increase)),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            if (selectedAccount?.type == com.example.vibefinance.data.entity.AccountType.INVESTMENT) {
                                Text(stringResource(R.string.reimbursement_payment_account_required), color = MaterialTheme.colorScheme.error)
                            }
                            repaymentOperation?.error?.let {
                                Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("ReimbursementError"))
                            }
                        }
                    }
                }

                val resources = LocalContext.current.resources
                val isZh = remember(resources) {
                    resources.configuration.locales[0].language.startsWith("zh")
                }

                // ==========================================
                // BENTO CARD 2: Classification & Asset (RoundedCornerShape(22.dp))
                // ==========================================
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .paneEntrance(4)
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                ) {
                    AnimatedContent(
                        targetState = transactionMode,
                        transitionSpec = { entryModeTransform() },
                        contentAlignment = Alignment.TopStart,
                        modifier = Modifier.fillMaxWidth().testTag("EntryModeClassification"),
                        label = "Entry mode classification"
                    ) { classificationMode ->
                        val transactionMode = classificationMode
                        val isTransfer = classificationMode == TransactionMode.TRANSFER
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        // Keep the category gap inside the animated bounds so it cannot disappear a frame later.
                        AnimatedVisibility(
                            visible = !isTransfer && !isRepaymentActive,
                            enter = repaymentEnter,
                            exit = repaymentExit
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp).bringIntoViewRequester(categoryReveal)
                                .onGloballyPositioned { categoryCoordinates = it }.clipToBounds()) {
                                // Header Row: Label + Expand/Collapse Toggle
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (transactionMode == TransactionMode.INCOME)
                                            stringResource(R.string.ui_main_income_category)
                                        else
                                            stringResource(R.string.sub_category_label),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                                    )
                                    val categoryArrowRotation by animateFloatAsState(
                                        targetValue = if (isCategoryExpanded) 180f else 0f,
                                        animationSpec = com.example.vibefinance.theme.VibeMotion.defaultSpatial(),
                                        label = "EntryCategory_arrowRotation"
                                    )
                                    Surface(
                                        onClick = {
                                            com.example.vibefinance.util.VibeHaptics.selection(hapticView)
                                            isCategoryExpanded = !isCategoryExpanded
                                        },
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                        modifier = Modifier.testTag("EntryCategory_toggle")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            val toggleText = if (isCategoryExpanded) {
                                                if (isZh) "收合" else stringResource(R.string.settings_section_collapsed)
                                            } else {
                                                if (isZh) "展開全部" else stringResource(R.string.settings_section_expanded)
                                            }
                                            Text(
                                                text = toggleText,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Icon(
                                                imageVector = Icons.Default.KeyboardArrowDown,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier
                                                    .size(14.dp)
                                                    .graphicsLayer { rotationZ = categoryArrowRotation }
                                            )
                                        }
                                    }
                                }

                                AnimatedVisibility(
                                    visible = showInlineAddCategory && !isTransfer,
                                    enter = expandVertically() + fadeIn(),
                                    exit = shrinkVertically() + fadeOut()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 8.dp)
                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        var newCatName by remember { mutableStateOf("") }
                                        Text(stringResource(R.string.ui_main_add_category), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            OutlinedTextField(
                                                value = newCatName,
                                                onValueChange = { newCatName = it },
                                                placeholder = { Text(stringResource(R.string.ui_main_category_hint)) },
                                                singleLine = true,
                                                modifier = Modifier.weight(1f),
                                                textStyle = MaterialTheme.typography.bodyMedium
                                            )
                                            CompletePressButton(
                                                onClick = {
                                                    com.example.vibefinance.util.VibeHaptics.selection(hapticView)
                                                    val name = newCatName.trim()
                                                    if (transactionMode == TransactionMode.INCOME) {
                                                        if (name.isNotEmpty() && !incomeCategories.contains(name)) {
                                                            incomeCategories.add(0, name)
                                                            incomeCategoryText = name
                                                            advanceAfterCategory()
                                                        }
                                                    } else {
                                                        if (name.isNotEmpty() && !expenseCategories.contains(name)) {
                                                            expenseCategories.add(0, name)
                                                            expenseCategoryText = name
                                                            advanceAfterCategory()
                                                        }
                                                    }
                                                    newCatName = ""
                                                    showInlineAddCategory = false
                                                },
                                                shapes = com.example.vibefinance.ui.components.AppButtonDefaults.shapes(),
                                            ) {
                                                Icon(
                                                    Icons.Default.Add,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp).then(com.example.vibefinance.ui.components.LocalPostPressIconBounce.current)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(stringResource(R.string.btn_add))
                                            }
                                        }
                                    }
                                }

                                androidx.compose.runtime.key(transactionMode) {
                                    val incomeMode = transactionMode == TransactionMode.INCOME
                                    val currentCategories = if (incomeMode) sortedIncomeCategories else sortedExpenseCategories
                                    val currentCategoryText = if (incomeMode) incomeCategoryText else expenseCategoryText
                                    val deduplicatedCategories = remember(currentCategories, resources) {
                                        currentCategories.distinctBy { getCategoryDisplayNameFromResources(resources, it) }
                                    }
                                    val categoryListState = rememberLazyListState()
                                    val categoryClickTriggers = remember { mutableStateMapOf<String, Int>() }
                                    var addCategoryClickTrigger by remember { mutableIntStateOf(0) }
                                    LaunchedEffect(currentCategoryText, deduplicatedCategories.size) {
                                        val selectedIdx = deduplicatedCategories.indexOfFirst {
                                            getCategoryDisplayNameFromResources(resources, it).equals(getCategoryDisplayNameFromResources(resources, currentCategoryText), ignoreCase = true)
                                        }
                                        if (selectedIdx >= 0) {
                                            categoryListState.animateScrollToItem((selectedIdx - 1).coerceAtLeast(0))
                                        }
                                    }

                                    categoryExpansion.AnimatedContent(
                                        transitionSpec = {
                                            (if (entryMotion == com.example.vibefinance.ui.preferences.MotionLevel.MINIMAL)
                                                EnterTransition.None togetherWith ExitTransition.None
                                            else fadeIn(MotionTokens.emphasized(160)) togetherWith fadeOut(MotionTokens.emphasized(100)))
                                                .using(SizeTransform(clip = true) { _, _ ->
                                                    if (entryMotion == com.example.vibefinance.ui.preferences.MotionLevel.MINIMAL) snap()
                                                    else MotionTokens.emphasized(240)
                                                })
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) { expanded ->
                                        if (!expanded) {
                                            LazyRow(
                                                state = categoryListState,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .horizontalFadingEdge(categoryListState, 16.dp)
                                                    .testTag("EntryCategory")
                                            ) {
                                                items(deduplicatedCategories, key = { it }) { cat ->
                                                    val isSelected = getCategoryDisplayNameFromResources(resources, currentCategoryText).equals(getCategoryDisplayNameFromResources(resources, cat), ignoreCase = true)
                                                    FilterChip(
                                                        selected = isSelected,
                                                        onClick = {
                                                            com.example.vibefinance.util.VibeHaptics.selection(hapticView)
                                                            categoryClickTriggers[cat] = (categoryClickTriggers[cat] ?: 0) + 1
                                                            if (incomeMode) {
                                                                incomeCategoryText = cat
                                                            } else {
                                                                expenseCategoryText = cat
                                                            }
                                                            advanceAfterCategory()
                                                        },
                                                        leadingIcon = {
                                                            AnimatedCategoryIcon(
                                                                category = cat,
                                                                isSelected = isSelected,
                                                                trigger = categoryClickTriggers[cat] ?: 0,
                                                                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                                iconSize = 18.dp,
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                        },
                                                        label = {
                                                            Text(
                                                                com.example.vibefinance.ui.home.getCategoryDisplayName(cat),
                                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                                maxLines = 1,
                                                                softWrap = false,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        },
                                                        shape = RoundedCornerShape(12.dp),
                                                        modifier = Modifier.testTag("EntryCategory_row_$cat")
                                                    )
                                                }
                                                item(key = "__add_category__") {
                                                    FilterChip(
                                                        selected = showInlineAddCategory,
                                                        onClick = {
                                                            com.example.vibefinance.util.VibeHaptics.selection(hapticView)
                                                            addCategoryClickTrigger++
                                                            showInlineAddCategory = !showInlineAddCategory
                                                        },
                                                        leadingIcon = {
                                                            AnimatedAddCategoryIcon(
                                                                isExpanded = showInlineAddCategory,
                                                                trigger = addCategoryClickTrigger,
                                                                modifier = Modifier.size(14.dp)
                                                            )
                                                        },
                                                        label = { Text(stringResource(R.string.btn_add)) },
                                                        shape = RoundedCornerShape(12.dp),
                                                        modifier = Modifier.testTag("EntryCategory_row_add")
                                                    )
                                                }
                                            }
                                        } else {
                                            FlowRow(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("EntryCategory_cloud"),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                deduplicatedCategories.forEach { cat ->
                                                    val isSelected = getCategoryDisplayNameFromResources(resources, currentCategoryText).equals(getCategoryDisplayNameFromResources(resources, cat), ignoreCase = true)
                                                    FilterChip(
                                                        selected = isSelected,
                                                        onClick = {
                                                            com.example.vibefinance.util.VibeHaptics.selection(hapticView)
                                                            categoryClickTriggers[cat] = (categoryClickTriggers[cat] ?: 0) + 1
                                                            if (incomeMode) {
                                                                incomeCategoryText = cat
                                                            } else {
                                                                expenseCategoryText = cat
                                                            }
                                                            advanceAfterCategory()
                                                            isCategoryExpanded = false
                                                            scope.launch {
                                                                val idx = deduplicatedCategories.indexOf(cat)
                                                                if (idx >= 0) {
                                                                    categoryListState.animateScrollToItem((idx - 1).coerceAtLeast(0))
                                                                }
                                                            }
                                                        },
                                                        leadingIcon = {
                                                            AnimatedCategoryIcon(
                                                                category = cat,
                                                                isSelected = isSelected,
                                                                trigger = categoryClickTriggers[cat] ?: 0,
                                                                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                                iconSize = 18.dp,
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                        },
                                                        label = {
                                                            Text(
                                                                com.example.vibefinance.ui.home.getCategoryDisplayName(cat),
                                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                                maxLines = 1,
                                                                softWrap = false,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        },
                                                        shape = RoundedCornerShape(12.dp),
                                                        modifier = Modifier.testTag("EntryCategory_row_$cat")
                                                    )
                                                }
                                                FilterChip(
                                                    selected = showInlineAddCategory,
                                                    onClick = {
                                                        com.example.vibefinance.util.VibeHaptics.selection(hapticView)
                                                        addCategoryClickTrigger++
                                                        showInlineAddCategory = !showInlineAddCategory
                                                    },
                                                    leadingIcon = {
                                                        AnimatedAddCategoryIcon(
                                                            isExpanded = showInlineAddCategory,
                                                            trigger = addCategoryClickTrigger,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    },
                                                    label = { Text(stringResource(R.string.btn_add)) },
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier.testTag("EntryCategory_row_add")
                                                )
                                            }
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                            }
                        }

                        MotionSection(transactionMode == TransactionMode.EXPENSE) {
                            Column {
                                com.example.vibefinance.ui.components.ExpenseIconChoice(
                                    value = expenseIcon,
                                    category = expenseCategoryText,
                                    onValueChange = {
                                        userPickedExpenseIcon = true
                                        expenseIcon = it
                                    }
                                )
                                Spacer(Modifier.height(8.dp))
                            }
                        }

                        // 3. Full-Width Selected Asset Card + Quick-Pick Carousel & Transfer Swap Connector
                        val quickSourceAccounts = remember(sortedAccounts, isRepaymentActive) {
                            sortedAccounts.filter { !isRepaymentActive || it.type != com.example.vibefinance.data.entity.AccountType.INVESTMENT }
                        }
                        var transferSwapCount by remember { mutableIntStateOf(0) }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("EntryAssetSection")
                                .bringIntoViewRequester(accountReveal),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (isTransfer) stringResource(R.string.transfer_from) else stringResource(R.string.ui_main_asset_selection),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                            )

                            SelectedAccountCard(
                                account = selectedAccount,
                                isDestination = false,
                                roleTint = if (isTransfer) MaterialTheme.colorScheme.error.copy(alpha = 0.08f) else null,
                                onClick = {
                                    com.example.vibefinance.util.VibeHaptics.lightTick(hapticView)
                                    isPickingDestination = false
                                    showAccountPickerSheet = true
                                },
                                modifier = Modifier.testTag("EntryAccount_card")
                            )

                            if (!isTransfer) {
                                QuickAccountCarousel(
                                    accounts = quickSourceAccounts,
                                    selectedAccountId = selectedAccountId,
                                    isDestination = false,
                                    onSelect = { acc ->
                                        selectedAccountId = acc.id
                                        draft.userEditedSource.value = true
                                    },
                                    onOpenAll = {
                                        isPickingDestination = false
                                        showAccountPickerSheet = true
                                    }
                                )
                            }

                            // Destination Account Card in Transfer mode with spring-rotating Swap connector
                            AnimatedVisibility(
                                visible = isTransfer,
                                enter = fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + expandVertically(
                                    animationSpec = com.example.vibefinance.theme.VibeMotion.defaultSpatial(),
                                    expandFrom = Alignment.Top
                                ),
                                exit = fadeOut(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + shrinkVertically(
                                    animationSpec = com.example.vibefinance.theme.VibeMotion.defaultSpatial(),
                                    shrinkTowards = Alignment.Top
                                )
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    TransferAccountSwapDivider(
                                        canSwap = selectedAccountId != null && selectedToAccountId != null,
                                        swapCount = transferSwapCount,
                                        onSwap = {
                                            val prevSource = selectedAccountId
                                            selectedAccountId = selectedToAccountId
                                            selectedToAccountId = prevSource
                                            draft.userEditedSource.value = true
                                            draft.userEditedDestination.value = true
                                            transferSwapCount++
                                        }
                                    )
                                    Text(
                                        text = stringResource(R.string.ui_main_destination_account),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                                    )
                                    SelectedAccountCard(
                                        account = selectedToAccount,
                                        isDestination = true,
                                        roleTint = Color(0xFF2E7D32).copy(alpha = 0.08f),
                                        onClick = {
                                            com.example.vibefinance.util.VibeHaptics.lightTick(hapticView)
                                            isPickingDestination = true
                                            showAccountPickerSheet = true
                                        },
                                        modifier = Modifier.testTag("EntryDestination_card").bringIntoViewRequester(destinationReveal)
                                    )
                                }
                            }
                        }
                    }
                    }
                }

                Spacer(Modifier.height(6.dp))
                    }
                }
                val amt = rawAmount
                val isApplyEnabled = !entrySubmitting && amt != null && amt > 0 && convertedAmount != null &&
                    (selectedCurrency == "HKD" || (!rateLoading && rateQuote != null)) &&
                    draft.hasValidAccounts(selectedAccount?.id, selectedToAccount?.id) &&
                    (!isRepaymentActive || ((repaymentExpenseId == 0L || repaymentExpense != null) && repaymentAmount != null &&
                        repaymentAmount > java.math.BigDecimal.ZERO &&
                        selectedAccount?.type != com.example.vibefinance.data.entity.AccountType.INVESTMENT))
                Surface(
                    modifier = Modifier
                        .paneEntrance(5)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .testTag("EntryKeypad")
                        .onGloballyPositioned { selectorOverlay.keypadBounds = it.boundsInWindow() },
                    color = Color.Transparent
                ) {
                    com.example.vibefinance.ui.components.CompletePressButton(
                        onClick = {
                            val accId = selectedAccount?.id
                            if (isApplyEnabled && accId != null && amt != null && !entrySubmitting) {
                                entrySubmitting = true
                                if (!isRepaymentActive) com.example.vibefinance.util.VibeHaptics.successConfirm(calculatorView)
                                val finalHkdAmt = convertedAmount
                                val descWithFx = if (selectedCurrency != "HKD") {
                                    val origStr = com.example.vibefinance.util.CurrencyEngine.formatOriginal(amt, selectedCurrency)
                                    val quote = rateQuote ?: return@CompletePressButton
                                    val detail = "$origStr; 1 ${quote.currencyCode} = ${quote.rateText()} HKD; ${quote.source} ${quote.rateDate}"
                                    "${descriptionText.ifEmpty { if (isTransfer) "Transfer" else if (transactionMode == TransactionMode.INCOME) "Income" else "Purchase" }} ($detail)"
                                } else {
                                    descriptionText.ifEmpty { "Purchase" }
                                }

                                val effectiveTimestamp = appliedReceiptDateMillis ?: System.currentTimeMillis()
                                val loc = com.example.vibefinance.util.GnssLocationManager.getInstantLocation(context)
                                if (isRepaymentActive) {
                                    onIntent(com.example.vibefinance.ui.FinanceIntent.RecordReimbursement(repaymentRequestId,
                                        repaymentExpense, requireNotNull(repaymentAmount).toDouble(), accId,
                                        if (selectedCurrency != "HKD") descWithFx else descriptionText,
                                        latitude = loc?.latitude, longitude = loc?.longitude, locationName = loc?.locationName))
                                } else if (transactionMode == TransactionMode.TRANSFER && selectedToAccount != null) {
                                    onIntent(
                                        com.example.vibefinance.ui.FinanceIntent.AddTransaction(
                                            amount = finalHkdAmt,
                                            category = "Transfer",
                                            accountId = accId,
                                            toAccountId = selectedToAccount?.id,
                                            isExcludedFromDailyBudget = true,
                                            description = if (selectedCurrency != "HKD") descWithFx else descriptionText.ifEmpty { "CC Payment Transfer" },
                                            latitude = loc?.latitude,
                                            longitude = loc?.longitude,
                                            locationName = loc?.locationName,
                                            receiptImagePath = receiptImagePath,
                                            timestamp = effectiveTimestamp
                                        )
                                    )
                                } else if (transactionMode == TransactionMode.INCOME) {
                                    onIntent(
                                        com.example.vibefinance.ui.FinanceIntent.AddTransaction(
                                            amount = -finalHkdAmt,
                                            category = incomeCategoryText.ifEmpty { "Income" },
                                            accountId = accId,
                                            description = descWithFx,
                                            latitude = loc?.latitude,
                                            longitude = loc?.longitude,
                                            locationName = loc?.locationName,
                                            userEnteredIncome = true,
                                            receiptImagePath = receiptImagePath,
                                            timestamp = effectiveTimestamp
                                        )
                                    )
                                } else {
                                    onIntent(
                                        com.example.vibefinance.ui.FinanceIntent.AddTransaction(
                                            amount = finalHkdAmt,
                                            category = expenseCategoryText,
                                            accountId = accId,
                                            description = descWithFx,
                                            isExcludedFromDailyBudget = !isDailyBudget,
                                            customIcon = expenseIcon,
                                            latitude = loc?.latitude,
                                            longitude = loc?.longitude,
                                            locationName = loc?.locationName,
                                            receiptImagePath = receiptImagePath,
                                            timestamp = effectiveTimestamp
                                        )
                                    )
                                }
                                receiptImagePath = null
                                lastScannedReceipt = null
                                appliedReceiptDateMillis = null
                                if (!isRepaymentActive) onDismissAddDialog()
                            }
                        },
                        enabled = isApplyEnabled,
                        shapes = com.example.vibefinance.ui.components.AppButtonDefaults.largeShapes(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("EntrySubmit"),
                        elevation = AppButtonDefaults.elevation(),
                    ) {
                        if (entrySubmitting && isRepaymentActive) androidx.compose.material3.LoadingIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        else Icon(
                            Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp).then(com.example.vibefinance.ui.components.LocalPostPressIconBounce.current)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(
                                if (isRepaymentActive) R.string.btn_save_reimbursement else when (transactionMode) {
                                    TransactionMode.EXPENSE -> R.string.btn_save_expense
                                    TransactionMode.INCOME -> R.string.btn_save_income
                                    TransactionMode.TRANSFER -> R.string.btn_confirm_transfer
                                }
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

            }
        }
    }

    if (showReceiptCaptureSheet) {
        ReceiptCaptureSheet(
            hasCameraApp = receiptCaptureController.hasCameraApp,
            isScanning = isScanningReceipt,
            onTakePhoto = { receiptCaptureController.launchCamera() },
            onChooseFromGallery = { receiptCaptureController.launchGallery() },
            onDismiss = { showReceiptCaptureSheet = false },
        )
    }
    val activeCrop = pendingReceiptCrop
    if (activeCrop != null) {
        ReceiptCropAdjustDialog(
            pending = activeCrop,
            onDismiss = {
                com.example.vibefinance.ai.ReceiptImagePreprocessor.cleanupTempFile(activeCrop.tempFile)
                pendingReceiptCrop = null
            },
            onConfirmWarped = { storedPath, photoUri ->
                com.example.vibefinance.ai.ReceiptImagePreprocessor.cleanupTempFile(activeCrop.tempFile)
                pendingReceiptCrop = null
                runOcrOnPreparedReceipt(storedPath, photoUri)
            },
        )
    }
    if (previewingReceiptPhoto) {
        com.example.vibefinance.ui.components.ReceiptPhotoViewerDialog(
            receiptImagePath = receiptImagePath,
            onDismiss = { previewingReceiptPhoto = false }
        )
    }
    if (viewingReceiptRawText) {
        com.example.vibefinance.ui.components.ReceiptRawTextDialog(
            rawText = lastScannedReceipt?.rawText,
            onDismiss = { viewingReceiptRawText = false }
        )
    }

    if (showAccountPickerSheet) {
        val selectableAccounts = remember(sortedAccounts, selectedAccountId, isPickingDestination, isRepaymentActive) {
            sortedAccounts.filter {
                (!isPickingDestination || it.id != selectedAccountId) &&
                    (!isRepaymentActive || it.type != com.example.vibefinance.data.entity.AccountType.INVESTMENT)
            }
        }
        AppModalBottomSheet(
            onDismissRequest = {
                guideStep = null
                showAccountPickerSheet = false
                showInlineAddAccountInSheet = false
            },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .navigationBarsPadding()
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp).testTag("AccountPickerHeader"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(if (isPickingDestination) R.string.ui_main_destination_account else R.string.ui_main_asset_selection),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = {
                        guideStep = null
                        showAccountPickerSheet = false
                        showInlineAddAccountInSheet = false
                    }) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                var selectedAccountFilterType by rememberSaveable { mutableStateOf<AccountType?>(null) }
                val availableTypes = remember(selectableAccounts) {
                    selectableAccounts.map { it.type }.distinct()
                }
                if (availableTypes.size > 1) {
                    val accountFilterListState = androidx.compose.foundation.lazy.rememberLazyListState()
                    androidx.compose.foundation.lazy.LazyRow(
                        state = accountFilterListState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalFadingEdge(accountFilterListState, 16.dp)
                            .padding(bottom = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            FilterChip(
                                selected = selectedAccountFilterType == null,
                                onClick = {
                                    com.example.vibefinance.util.VibeHaptics.lightTick(hapticView)
                                    selectedAccountFilterType = null
                                },
                                label = { Text(stringResource(R.string.filter_all)) },
                                shape = RoundedCornerShape(99.dp)
                            )
                        }
                        items(availableTypes) { type ->
                            FilterChip(
                                selected = selectedAccountFilterType == type,
                                onClick = {
                                    com.example.vibefinance.util.VibeHaptics.lightTick(hapticView)
                                    selectedAccountFilterType = if (selectedAccountFilterType == type) null else type
                                },
                                label = { Text(accountTypeLabel(type)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = getAccountIcon(type),
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                },
                                shape = RoundedCornerShape(99.dp)
                            )
                        }
                    }
                }

                GroupedAccountPickerList(
                    selectableAccounts = selectableAccounts,
                    accountFrequency = accountFrequency,
                    selectedAccountId = if (isPickingDestination) selectedToAccountId else selectedAccountId,
                    selectedFilterType = selectedAccountFilterType,
                    isPickingDestination = isPickingDestination,
                    transactionMode = transactionMode,
                    onSelect = { acc ->
                        com.example.vibefinance.util.VibeHaptics.selection(hapticView)
                        if (isPickingDestination) {
                            selectedToAccountId = acc.id
                            draft.userEditedDestination.value = true
                        } else {
                            selectedAccountId = acc.id
                            draft.userEditedSource.value = true
                            if (isTransfer && selectedToAccountId == selectedAccountId) {
                                selectedToAccountId = null
                            }
                        }
                        val continueToDestination = guideStep == EntryGuideStep.SOURCE && isTransfer && !isPickingDestination
                        guideStep = if (continueToDestination) EntryGuideStep.DESTINATION else null
                        showAccountPickerSheet = continueToDestination
                        showInlineAddAccountInSheet = false
                    }
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Inline "+ 新增帳戶" Toggle & Form
                com.example.vibefinance.ui.components.CompletePressOutlinedButton(
                    onClick = {
                        showInlineAddAccountInSheet = !showInlineAddAccountInSheet
                        com.example.vibefinance.util.VibeHaptics.lightTick(hapticView)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("AccountPicker_AddAccountToggle"),
                    shapes = com.example.vibefinance.ui.components.AppButtonDefaults.shapes(),
                ) {
                    Icon(
                        imageVector = if (showInlineAddAccountInSheet) Icons.Default.Close else Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp).then(com.example.vibefinance.ui.components.LocalPostPressIconBounce.current)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (showInlineAddAccountInSheet) stringResource(R.string.btn_cancel) else stringResource(R.string.ui_main_add_account))
                }

                AnimatedVisibility(
                    visible = showInlineAddAccountInSheet,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        var newAssetName by remember { mutableStateOf("") }
                        var selectedType by remember { mutableStateOf(AccountType.CASH) }
                        var initialBalanceText by remember { mutableStateOf("") }

                        Text(stringResource(R.string.ui_main_add_account), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)

                        OutlinedTextField(
                            value = newAssetName,
                            onValueChange = { newAssetName = it },
                            placeholder = { Text(stringResource(R.string.ui_main_account_hint)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(stringResource(R.string.ui_main_account_type), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(0.25f))
                            ExpressiveSegmentedButtonGroup(
                                corners = ConnectedButtonCorners.Entry,
                                spatialMotionEnabled = false,
                                items = AccountType.entries,
                                selectedIndex = AccountType.entries.indexOf(selectedType),
                                onItemSelected = { selectedType = AccountType.entries[it] },
                                modifier = Modifier.weight(1f),
                                isScrollable = true,
                                labelProvider = {
                                    when (it) {
                                        AccountType.CASH -> stringResource(R.string.acc_type_cash)
                                        AccountType.BANK -> stringResource(R.string.ui_main_bank_short)
                                        AccountType.DEBIT -> stringResource(R.string.ui_main_debit_short)
                                        AccountType.CC -> stringResource(R.string.ui_main_credit_short)
                                        AccountType.INVESTMENT -> stringResource(R.string.assets_type_investment)
                                    }
                                }
                            )
                        }

                        if (selectedType == AccountType.INVESTMENT) {
                            Text(
                                stringResource(R.string.assets_investment_notice),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                visualTransformation = if (com.example.vibefinance.ui.preferences.LocalExperience.current.hideAmounts)
                                    androidx.compose.ui.text.input.PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
                                value = initialBalanceText,
                                onValueChange = { initialBalanceText = it },
                                placeholder = { Text(if (selectedType == AccountType.CC) stringResource(R.string.ui_main_credit_limit_hint) else stringResource(R.string.ui_main_initial_balance_hint)) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            CompletePressButton(
                                onClick = {
                                    com.example.vibefinance.util.VibeHaptics.selection(hapticView)
                                    val name = newAssetName.trim()
                                    val bal = initialBalanceText.toDoubleOrNull() ?: 0.0
                                    if (name.isNotEmpty()) {
                                        val newAccount = AccountEntity(
                                            name = name,
                                            type = selectedType,
                                            balance = if (selectedType == AccountType.CC) 0.0 else bal,
                                            icon = when (selectedType) {
                                                AccountType.CASH -> "wallet"
                                                AccountType.BANK -> "bank"
                                                AccountType.DEBIT -> "debit_card"
                                                AccountType.CC -> "credit_card"
                                                AccountType.INVESTMENT -> "investment"
                                            },
                                            creditLimit = if (selectedType == AccountType.CC) bal else null
                                        )
                                        onIntent(com.example.vibefinance.ui.FinanceIntent.SaveAccount(newAccount))
                                    }
                                    newAssetName = ""
                                    initialBalanceText = ""
                                    showInlineAddAccountInSheet = false
                                    showAccountPickerSheet = false
                                },
                                shapes = com.example.vibefinance.ui.components.AppButtonDefaults.largeShapes(),
                                modifier = Modifier
                                    .height(48.dp)
                            ) {
                                Icon(
                                    Icons.Default.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp).then(com.example.vibefinance.ui.components.LocalPostPressIconBounce.current)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(stringResource(R.string.btn_save))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun LinkedAppIconBadge(
    packageName: String?,
    size: Dp = 15.dp,
    shapeRadius: Dp = 4.dp,
    modifier: Modifier = Modifier
) {
    if (packageName.isNullOrBlank() || packageName.equals("none", ignoreCase = true)) return
    val context = LocalContext.current
    val appIcon by produceState<Bitmap?>(initialValue = null, key1 = context, key2 = packageName) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            com.example.vibefinance.util.LocalAppManager.getAppIcon(context, packageName)
        }
    }
    appIcon?.let { bmp ->
        Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = null,
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(shapeRadius))
                .border(1.dp, MaterialTheme.colorScheme.surface, RoundedCornerShape(shapeRadius))
        )
    }
}

@Composable
internal fun SelectedAccountCard(
    account: AccountEntity?,
    isDestination: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    roleTint: Color? = null,
) {
    val baseColor = MaterialTheme.colorScheme.surfaceContainerLow
    val containerColor = if (roleTint != null) {
        androidx.compose.ui.graphics.Color(
            red = baseColor.red * (1f - roleTint.alpha) + roleTint.red * roleTint.alpha,
            green = baseColor.green * (1f - roleTint.alpha) + roleTint.green * roleTint.alpha,
            blue = baseColor.blue * (1f - roleTint.alpha) + roleTint.blue * roleTint.alpha,
            alpha = 1f,
        )
    } else {
        baseColor
    }
    val shape = RoundedCornerShape(18.dp)
    Surface(
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .bouncyClickable(shape = shape, onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MiniAccountCardThumbnail(
                account = account,
                width = 52.dp,
                height = 34.dp,
                cornerRadius = 10.dp,
                showOverlayBadge = true,
            )

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = account?.let { accountDisplayTitle(it) }
                            ?: stringResource(if (isDestination) R.string.ui_main_destination_account else R.string.ui_main_asset_selection),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    account?.let { acc ->
                        accountMaskedLast4(acc)?.let { last4 ->
                            Text(
                                text = last4,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = com.example.vibefinance.theme.JetBrainsMonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
                        ) {
                            Text(
                                text = accountTypeLabel(acc.type),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }

                account?.let { acc ->
                    val formattedBal = CurrencyEngine.formatSignedCompact(acc.balance, prefix = "HK$")
                    val creditAvail = if (acc.type == AccountType.CC && acc.creditLimit != null && acc.creditLimit > 0.0) {
                        (acc.creditLimit - acc.balance).coerceAtLeast(0.0)
                    } else null
                    val balanceLine = if (creditAvail != null) {
                        "${stringResource(R.string.ui_recurring_account_owing, formattedBal)} · ${stringResource(R.string.entry_account_credit_left, CurrencyEngine.formatSignedCompact(creditAvail, prefix = "HK$"))}"
                    } else if (acc.type == AccountType.CC) {
                        stringResource(R.string.ui_recurring_account_owing, formattedBal)
                    } else {
                        stringResource(R.string.ui_recurring_account_balance, formattedBal)
                    }
                    Text(
                        text = balanceLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (acc.type == AccountType.CC && acc.balance > 0.0) {
                            MaterialTheme.colorScheme.error.copy(alpha = 0.85f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = stringResource(R.string.ui_main_asset_selection),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

internal fun getAccountIcon(type: AccountType?): ImageVector {
    return when (type) {
        AccountType.CASH -> Icons.Default.Savings
        AccountType.BANK -> Icons.Default.AccountBalance
        AccountType.DEBIT -> Icons.Default.CreditCard
        AccountType.CC -> Icons.Default.ShoppingCart
        AccountType.INVESTMENT -> Icons.AutoMirrored.Filled.TrendingUp
        null -> Icons.Default.AccountBalance
    }
}

internal fun getCategoryDisplayNameFromResources(resources: Resources, category: String): String {
    val normalized = category.trim().replaceFirst(Regex("^[^\\p{L}\\p{N}]+"), "").lowercase(Locale.US).trim()
    return when (normalized) {
        "food", "food & drink", "restaurant", "food & dining" -> resources.getString(R.string.cat_food)
        "transport", "transit", "commute", "bus", "taxi" -> resources.getString(R.string.cat_transport)
        "shopping", "clothing" -> resources.getString(R.string.cat_shopping)
        "groceries", "supermarket" -> resources.getString(R.string.cat_groceries)
        "electronics", "gadgets" -> resources.getString(R.string.cat_electronics)
        "entertainment", "movie", "games", "gaming" -> resources.getString(R.string.cat_entertainment)
        "utilities", "electricity", "water", "bills" -> resources.getString(R.string.cat_utilities)
        "housing", "rent" -> resources.getString(R.string.cat_housing)
        "health", "medical", "health & medical" -> resources.getString(R.string.cat_health)
        "software / ai", "software", "ai", "subscription", "recurring" -> resources.getString(R.string.cat_software_ai)
        "education", "tuition" -> resources.getString(R.string.cat_education)
        "salary", "paycheck", "wages", "income" -> resources.getString(R.string.cat_salary)
        "bonus", "reward" -> resources.getString(R.string.cat_bonus)
        "investment", "dividend", "stocks" -> resources.getString(R.string.cat_investment)
        "transfer" -> resources.getString(R.string.filter_transfer)
        "part-time", "freelance", "side hustle" -> resources.getString(R.string.loc_cat_part_time)
        "gift", "redpocket", "allowance" -> resources.getString(R.string.loc_cat_gift)
        "other income" -> resources.getString(R.string.loc_cat_other_income)
        "fitness", "gym" -> resources.getString(R.string.loc_cat_fitness)
        "travel", "holiday" -> resources.getString(R.string.loc_cat_travel)
        "others", "other" -> resources.getString(R.string.cat_others)
        else -> category
    }
}

private fun Modifier.layoutSize(
    widthState: () -> androidx.compose.ui.unit.Dp,
    heightState: () -> androidx.compose.ui.unit.Dp
) = this.layout { measurable, constraints ->
    val w = widthState().roundToPx()
    val h = heightState().roundToPx()
    val placeable = measurable.measure(androidx.compose.ui.unit.Constraints.fixed(w, h))
    layout(w, h) {
        placeable.place(0, 0)
    }
}

private fun formatLiveBalance(v: Double): String =
    if (v < 0.0) String.format(Locale.US, "-$%,.2f", kotlin.math.abs(v))
    else String.format(Locale.US, "$%,.2f", v)

@Composable
private fun LiveTransferBalanceFlowCard(
    sourceAccount: AccountEntity?,
    destAccount: AccountEntity?,
    amount: Double,
    modifier: Modifier = Modifier
) {
    val isSourceCc = sourceAccount?.type == AccountType.CC
    val isDestCc = destAccount?.type == AccountType.CC
    val sourceInitial = sourceAccount?.balance ?: 0.0
    val sourceProjected = if (isSourceCc) sourceInitial + amount else sourceInitial - amount
    val isInsufficient = !isSourceCc && amount > 0.0 && sourceInitial < amount
    val destInitial = destAccount?.balance ?: 0.0
    val destProjected = if (isDestCc) destInitial - amount else destInitial + amount
    val isDebtCleared = isDestCc && amount > 0.0 && destProjected <= 0.0

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(
            1.dp,
            if (isInsufficient) MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
        ),
        modifier = modifier.testTag("LiveTransferBalanceFlowCard")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.SwapHoriz,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.live_transfer_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (isInsufficient) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.live_transfer_insufficient),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                } else if (isDebtCleared) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.live_transfer_debt_cleared),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Source account column
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = stringResource(R.string.live_transfer_from),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = sourceAccount?.let { it.nickname ?: it.name } ?: "—",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.live_transfer_current, formatLiveBalance(sourceInitial)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "➔ ",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isInsufficient) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        )
                        RollingNumberText(
                            text = formatLiveBalance(sourceProjected),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isInsufficient) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Transfer Arrow & Amount indicator in the middle
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    if (amount > 0.0) {
                        RollingNumberText(
                            text = formatLiveBalance(amount),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // Destination account column
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = stringResource(R.string.live_transfer_to),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (destAccount == null) {
                        Text(
                            text = stringResource(R.string.live_transfer_select_dest),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            maxLines = 2
                        )
                    } else {
                        Text(
                            text = destAccount.nickname ?: destAccount.name,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.live_transfer_current, formatLiveBalance(destInitial)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "➔ ",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            RollingNumberText(
                                text = formatLiveBalance(destProjected),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isDebtCleared) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveIncomeAssetBoostCard(
    receivingAccount: AccountEntity?,
    allAccounts: List<AccountEntity>,
    amount: Double,
    modifier: Modifier = Modifier
) {
    val isCc = receivingAccount?.type == AccountType.CC
    val isInvestment = receivingAccount?.type == AccountType.INVESTMENT
    val initialBalance = receivingAccount?.balance ?: 0.0
    val projectedBalance = if (isCc) initialBalance - amount else initialBalance + amount
    val liquidAccounts = allAccounts.filter { it.type != AccountType.CC && it.type != AccountType.INVESTMENT }
    val currentLiquidTotal = liquidAccounts.sumOf { it.balance }
    val projectedLiquidTotal = currentLiquidTotal + if (!isCc && !isInvestment) amount else 0.0

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
        modifier = modifier.testTag("LiveIncomeAssetBoostCard")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.live_income_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (amount > 0.0) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                    ) {
                        Text(
                            text = stringResource(R.string.live_income_boost_badge, formatLiveBalance(amount)),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Left metric: Receiving Account
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = receivingAccount?.let { it.nickname ?: it.name } ?: stringResource(R.string.live_income_account_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.live_income_current, formatLiveBalance(initialBalance)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "➔ ",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            RollingNumberText(
                                text = formatLiveBalance(projectedBalance),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                // Right metric: Total Liquid Assets
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = stringResource(R.string.live_income_total_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.live_income_current, formatLiveBalance(currentLiquidTotal)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "➔ ",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            RollingNumberText(
                                text = formatLiveBalance(projectedLiquidTotal),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}
