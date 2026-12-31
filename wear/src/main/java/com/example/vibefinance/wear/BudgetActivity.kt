package com.example.vibefinance.wear

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalScrollCaptureInProgress
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.wear.compose.foundation.CurvedLayout
import androidx.wear.compose.foundation.CurvedModifier
import androidx.wear.compose.foundation.LocalAmbientModeManager
import androidx.wear.compose.foundation.SwipeToDismissValue
import androidx.wear.compose.foundation.angularSizeDp
import androidx.wear.compose.foundation.curvedBox
import androidx.wear.compose.foundation.curvedRow
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.foundation.pager.HorizontalPager
import androidx.wear.compose.foundation.pager.PagerDefaults
import androidx.wear.compose.foundation.pager.rememberPagerState
import androidx.wear.compose.foundation.rememberAmbientModeManager
import androidx.wear.compose.foundation.rememberSwipeToDismissBoxState
import androidx.wear.compose.material3.*
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import androidx.wear.compose.material3.onehandedgesture.OneHandedGestureAction
import androidx.wear.compose.material3.onehandedgesture.OneHandedGestureClickIndicator
import androidx.wear.compose.material3.onehandedgesture.OneHandedGestureClickIndicatorState
import androidx.wear.compose.material3.onehandedgesture.OneHandedGestureDefaults
import androidx.wear.compose.material3.onehandedgesture.OneHandedGestureHorizontalPageIndicator
import androidx.wear.compose.material3.onehandedgesture.OneHandedGesturePageIndicatorState
import androidx.wear.compose.material3.onehandedgesture.OneHandedGesturePriority
import androidx.wear.compose.material3.onehandedgesture.oneHandedGesture
import androidx.wear.compose.material3.onehandedgesture.rememberOneHandedGestureConfiguration
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import androidx.wear.compose.ui.tooling.preview.WearPreviewFontScales
import com.example.vibefinance.wear.contract.*
import kotlinx.coroutines.*
import java.text.DateFormat
import java.util.Date
import java.util.UUID

class BudgetActivity : ComponentActivity() {
    private var launchRoute = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        launchRoute.value = intent?.getStringExtra(BudgetTileService.EXTRA_WEAR_ROUTE)
        setContent {
            val context = LocalContext.current
            val companionChanges by CompanionCache.changes.collectAsState()
            val budgetChanges by BudgetCache.changes.collectAsState()
            val motionMode = remember(companionChanges, budgetChanges) {
                CompanionCache(context).read().snapshot?.motion
                    ?: BudgetCache(context).read().snapshot?.motion
                    ?: "FULL"
            }
            val motionScheme = if (motionMode == "FULL") MotionScheme.expressive() else MotionScheme.standard()
            val ambientModeManager = rememberAmbientModeManager()
            CompositionLocalProvider(LocalAmbientModeManager provides ambientModeManager) {
                MaterialTheme(
                    colorScheme = vibeWearColorScheme(context),
                    typography = VibeWearTypography,
                    motionScheme = motionScheme
                ) {
                    LiveBudgetScreen(
                        initialRouteHint = launchRoute.value,
                        onConsumeRouteHint = { launchRoute.value = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        launchRoute.value = intent.getStringExtra(BudgetTileService.EXTRA_WEAR_ROUTE)
    }
}

private sealed interface WearRoute {
    data object Home : WearRoute
    data object Pending : WearRoute
    data object QuickAdd : WearRoute
    data class RecentDetail(val tx: WearRecentTransaction, val startInCategoryPicker: Boolean = false) : WearRoute
}

private sealed interface HomeDialogState {
    data object None : HomeDialogState
    data class Success(val text: String) : HomeDialogState
    data class Failure(val text: String) : HomeDialogState
    data object OpenOnPhone : HomeDialogState
}

@Composable
private fun LiveBudgetScreen(
    initialRouteHint: String?,
    onConsumeRouteHint: () -> Unit
) {
    val context = LocalContext.current
    val budgetCache = remember(context) { BudgetCache(context) }
    val companionCache = remember(context) { CompanionCache(context) }
    val budgetChanges by BudgetCache.changes.collectAsState()
    val companionChanges by CompanionCache.changes.collectAsState()

    var budget by remember { mutableStateOf(budgetCache.read()) }
    var companion by remember { mutableStateOf(companionCache.read()) }
    var queuedCount by remember { mutableIntStateOf(companionCache.queuedCommands().size) }
    var refreshing by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var route by remember { mutableStateOf<WearRoute>(WearRoute.Home) }
    var homeDialog by remember { mutableStateOf<HomeDialogState>(HomeDialogState.None) }

    val scope = rememberCoroutineScope()
    val transport = remember(context) { WearBudgetTransport(context) }
    val doneText = stringResource(R.string.pending_done)
    val failedText = stringResource(R.string.pending_failed)
    val openPhoneCurved = stringResource(R.string.opened_on_phone_curved)

    fun reloadCaches() {
        budget = budgetCache.read()
        companion = companionCache.read()
        queuedCount = companionCache.queuedCommands().size
    }

    // Deep-link from Tile curved EdgeButton straight into Pending Review or Quick Log
    LaunchedEffect(initialRouteHint) {
        when (initialRouteHint) {
            BudgetTileService.ROUTE_PENDING -> {
                if (companion.snapshot?.pendingItems?.isNotEmpty() == true) {
                    route = WearRoute.Pending
                }
                onConsumeRouteHint()
            }
            BudgetTileService.ROUTE_QUICK_ADD -> {
                if (companion.snapshot?.recentEnabled == true && companion.snapshot?.quickEntryAccounts?.isNotEmpty() == true) {
                    route = WearRoute.QuickAdd
                }
                onConsumeRouteHint()
            }
        }
    }

    val refresh: () -> Unit = {
        if (!refreshing) scope.launch {
            refreshing = true
            failed = false
            try {
                transport.flushQueuedCommands()
                transport.refresh()
            } catch (_: TimeoutCancellationException) {
                failed = true
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                failed = true
            } finally {
                refreshing = false
                reloadCaches()
            }
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        reloadCaches()
        refresh()
    }
    LaunchedEffect(budgetChanges, companionChanges) { reloadCaches() }
    LaunchedEffect(budget.snapshot?.revision, companion.snapshot?.revision) {
        val nextExpiry = companion.snapshot?.expiresAt ?: budget.snapshot?.expiresAt ?: return@LaunchedEffect
        delay((nextExpiry - System.currentTimeMillis()).coerceAtLeast(0))
        reloadCaches()
    }

    val effectiveBudget = remember(budget, companion) {
        val compSnap = companion.snapshot
        if (compSnap != null && !companion.expired) {
            CachedBudget(
                snapshot = WearBudgetSnapshot(
                    revision = compSnap.revision,
                    status = compSnap.status,
                    generatedAt = compSnap.generatedAt,
                    expiresAt = compSnap.freshUntil,
                    calculationDate = compSnap.calculationDate,
                    zoneId = compSnap.zoneId,
                    dailyAmount = compSnap.dailyAmount,
                    periodAmount = compSnap.periodAmount,
                    daysLeft = compSnap.daysLeft,
                    motion = compSnap.motion
                ),
                expired = false
            )
        } else {
            budget
        }
    }

    val fullMotion = effectiveBudget.snapshot?.motion == "FULL"

    val sendCommand: suspend (WearCommand) -> WearCommandResult? = { cmd ->
        try {
            transport.sendCommand(cmd)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        } finally {
            reloadCaches()
        }
    }

    val spatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val renderHome: @Composable () -> Unit = {
        BudgetScreen(
            budget = effectiveBudget,
            refreshing = refreshing,
            failed = failed,
            refresh = refresh,
            companion = companion,
            queuedCount = queuedCount,
            onOpenPending = { route = WearRoute.Pending },
            onOpenQuickAdd = { route = WearRoute.QuickAdd },
            onOpenRecent = { tx -> route = WearRoute.RecentDetail(tx) },
            onQuickUndoRecent = { tx ->
                val paymentId = tx.groupId.removePrefix("notification:")
                if (paymentId.isNotBlank()) {
                    scope.launch {
                        val res = sendCommand(
                            WearCommand(
                                requestId = UUID.randomUUID().toString(),
                                issuedAt = System.currentTimeMillis(),
                                action = WearCommandAction.UNDO_NOTIFICATION_PAYMENT,
                                paymentId = paymentId
                            )
                        )
                        homeDialog = if (res?.status == WearCommandStatus.SUCCESS) {
                            HomeDialogState.Success(doneText)
                        } else {
                            HomeDialogState.Failure(res?.message?.ifBlank { failedText } ?: failedText)
                        }
                    }
                }
            },
            onQuickCategoryRecent = { tx -> route = WearRoute.RecentDetail(tx, startInCategoryPicker = true) },
            onFlushQueued = { refresh() }
        )
    }

    val swipeState = rememberSwipeToDismissBoxState()
    LaunchedEffect(swipeState.currentValue, route) {
        if (swipeState.currentValue == SwipeToDismissValue.Dismissed && route != WearRoute.Home) {
            swipeState.snapTo(SwipeToDismissValue.Default)
            route = WearRoute.Home
        }
    }

    AppScaffold(timeText = {}) {
        AnimatedContent(
            targetState = route,
            transitionSpec = {
                if (fullMotion) {
                    (fadeIn(effectsSpec) + scaleIn(initialScale = 0.94f, animationSpec = spatialSpec))
                        .togetherWith(fadeOut(effectsSpec))
                } else {
                    fadeIn(snap()).togetherWith(fadeOut(snap()))
                }
            },
            label = "budget route"
        ) { current ->
            when (current) {
                WearRoute.Home -> renderHome()
                else -> SwipeToDismissBox(
                    state = swipeState,
                    onDismissed = { route = WearRoute.Home }
                ) { isBackground ->
                    if (isBackground) {
                        renderHome()
                    } else {
                        when (current) {
                            WearRoute.Pending -> WearPendingScreen(
                                items = companion.snapshot?.pendingItems.orEmpty(),
                                fullMotion = fullMotion,
                                onSendCommand = sendCommand,
                                onOpenOnPhone = { target -> transport.openOnPhone(target) },
                                onClose = { route = WearRoute.Home }
                            )
                            WearRoute.QuickAdd -> WearQuickAddScreen(
                                categories = companion.snapshot?.quickEntryCategories.orEmpty(),
                                accounts = companion.snapshot?.quickEntryAccounts.orEmpty(),
                                fullMotion = fullMotion,
                                onSendCommand = sendCommand,
                                onEnqueueOffline = { cmd ->
                                    companionCache.enqueueOfflineCommand(cmd)
                                    reloadCaches()
                                },
                                onClose = { route = WearRoute.Home }
                            )
                            is WearRoute.RecentDetail -> RecentTransactionDetailScreen(
                                tx = current.tx,
                                startInCategoryPicker = current.startInCategoryPicker,
                                categories = companion.snapshot?.quickEntryCategories.orEmpty(),
                                fullMotion = fullMotion,
                                onSendCommand = sendCommand,
                                onOpenOnPhone = { target -> transport.openOnPhone(target) },
                                onClose = { route = WearRoute.Home }
                            )
                            WearRoute.Home -> Unit
                        }
                    }
                }
            }
        }
    }

    val curvedStyle = ConfirmationDialogDefaults.curvedTextStyle
    val phoneCurvedStyle = OpenOnPhoneDialogDefaults.curvedTextStyle
    when (val dlg = homeDialog) {
        is HomeDialogState.Success -> SuccessConfirmationDialog(
            visible = true,
            onDismissRequest = { homeDialog = HomeDialogState.None },
            curvedText = { confirmationDialogCurvedText(dlg.text, curvedStyle) }
        )
        is HomeDialogState.Failure -> FailureConfirmationDialog(
            visible = true,
            onDismissRequest = { homeDialog = HomeDialogState.None },
            curvedText = { confirmationDialogCurvedText(dlg.text, curvedStyle) }
        )
        HomeDialogState.OpenOnPhone -> OpenOnPhoneDialog(
            visible = true,
            onDismissRequest = { homeDialog = HomeDialogState.None },
            curvedText = { openOnPhoneDialogCurvedText(openPhoneCurved, phoneCurvedStyle) }
        )
        HomeDialogState.None -> Unit
    }
}

/** Preserved overload for existing component regression tests (`BudgetScreenTest`). */
@Composable
internal fun BudgetScreen(budget: CachedBudget, refreshing: Boolean, failed: Boolean, refresh: () -> Unit) {
    BudgetScreen(
        budget = budget,
        refreshing = refreshing,
        failed = failed,
        refresh = refresh,
        companion = null,
        queuedCount = 0,
        onOpenPending = {},
        onOpenQuickAdd = {},
        onOpenRecent = {},
        onQuickUndoRecent = {},
        onQuickCategoryRecent = {},
        onFlushQueued = {}
    )
}

@Composable
internal fun BudgetScreen(
    budget: CachedBudget,
    refreshing: Boolean,
    failed: Boolean,
    refresh: () -> Unit,
    companion: CachedCompanion?,
    queuedCount: Int,
    onOpenPending: () -> Unit,
    onOpenQuickAdd: () -> Unit,
    onOpenRecent: (WearRecentTransaction) -> Unit,
    onQuickUndoRecent: (WearRecentTransaction) -> Unit,
    onQuickCategoryRecent: (WearRecentTransaction) -> Unit,
    onFlushQueued: () -> Unit
) {
    val snapshot = budget.snapshot
    val compSnap = companion?.snapshot
    val fullMotion = snapshot?.motion == "FULL"
    val isAmbient = rememberIsAmbient()
    val scrollCapture = LocalScrollCaptureInProgress.current
    val isStale = companion?.stale == true

    val pendingCount = compSnap?.pendingItems?.size ?: 0
    val canQuickLog = compSnap?.recentEnabled == true && compSnap.quickEntryAccounts.isNotEmpty()
    val showEdgeAction = !isAmbient && snapshot?.status == BudgetStatus.READY && (pendingCount > 0 || canQuickLog)
    val edgeLabel = when {
        pendingCount > 0 -> stringResource(R.string.tile_edge_pending, pendingCount)
        else -> stringResource(R.string.quick_log_button)
    }
    val edgeAction: () -> Unit = if (pendingCount > 0) onOpenPending else onOpenQuickAdd
    val pinchConfig = rememberOneHandedGestureConfiguration(
        action = OneHandedGestureAction.Primary,
        priority = OneHandedGesturePriority.Clickable
    )

    val bgColor = if (isAmbient) Color.Black else MaterialTheme.colorScheme.background
    Box(modifier = Modifier.fillMaxSize().background(bgColor)) {
        if (snapshot?.status == BudgetStatus.READY) {
            val pagerState = rememberPagerState(pageCount = { 2 })
            val pagerGestureConfig = rememberOneHandedGestureConfiguration(
                action = OneHandedGestureAction.Primary,
                priority = OneHandedGesturePriority.Scrollable
            )
            val pagerIndicatorState = remember { OneHandedGesturePageIndicatorState() }
            val pagerScope = rememberCoroutineScope()
            HorizontalPagerScaffold(
                pagerState = pagerState,
                pageIndicator = {
                    if (!isAmbient) {
                        OneHandedGestureHorizontalPageIndicator(
                            gestureConfiguration = pagerGestureConfig,
                            indicatorState = pagerIndicatorState,
                            pagerState = pagerState
                        )
                    }
                }
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = if (!isAmbient) {
                        Modifier.oneHandedGesture(
                            gestureConfiguration = pagerGestureConfig,
                            onGestureLabel = stringResource(R.string.budget_title),
                            onGestureAvailable = {
                                pagerScope.launch { pagerIndicatorState.showIndicator() }
                            }
                        ) {
                            OneHandedGestureDefaults.scrollToNextPage(pagerState)
                        }
                    } else Modifier,
                    flingBehavior = PagerDefaults.snapFlingBehavior(
                        state = pagerState,
                        maxFlingPages = 1,
                        snapPositionalThreshold = PagerScaffoldDefaults.HighSnapPositionalThreshold,
                        snapAnimationSpec = if (fullMotion) MaterialTheme.motionScheme.defaultSpatialSpec() else snap()
                    ),
                    rotaryScrollableBehavior = null
                ) { page ->
                    AnimatedPage(pageIndex = page, pagerState = pagerState) {
                        if (page == 0) {
                            BudgetHeroPage(
                                snapshot = snapshot,
                                compSnap = compSnap,
                                fullMotion = fullMotion,
                                isAmbient = isAmbient,
                                isStale = isStale,
                                scrollCapture = scrollCapture,
                                pendingCount = pendingCount,
                                showEdgeAction = showEdgeAction,
                                edgeLabel = edgeLabel,
                                edgeAction = edgeAction,
                                pinchConfig = pinchConfig,
                                onOpenPending = onOpenPending
                            )
                        } else {
                            BudgetDetailsPage(
                                snapshot = snapshot,
                                compSnap = compSnap,
                                refreshing = refreshing,
                                failed = failed,
                                fullMotion = fullMotion,
                                isAmbient = isAmbient,
                                isStale = isStale,
                                scrollCapture = scrollCapture,
                                pendingCount = pendingCount,
                                queuedCount = queuedCount,
                                refresh = refresh,
                                onOpenPending = onOpenPending,
                                onOpenRecent = onOpenRecent,
                                onQuickUndoRecent = onQuickUndoRecent,
                                onQuickCategoryRecent = onQuickCategoryRecent,
                                onFlushQueued = onFlushQueued
                            )
                        }
                    }
                }
            }
        } else {
            BudgetStatusPage(
                budget = budget,
                refreshing = refreshing,
                failed = failed,
                fullMotion = fullMotion,
                isAmbient = isAmbient,
                isStale = isStale,
                scrollCapture = scrollCapture,
                refresh = refresh
            )
        }
    }
}

@Composable
private fun BudgetHeroPage(
    snapshot: WearBudgetSnapshot,
    compSnap: WearCompanionSnapshot?,
    fullMotion: Boolean,
    isAmbient: Boolean,
    isStale: Boolean,
    scrollCapture: Boolean,
    pendingCount: Int,
    showEdgeAction: Boolean,
    edgeLabel: String,
    edgeAction: () -> Unit,
    pinchConfig: androidx.wear.compose.material3.onehandedgesture.OneHandedGestureConfiguration,
    onOpenPending: () -> Unit
) {
    val edgeInteraction = remember { MutableInteractionSource() }
    val edgeIndicatorState = remember { OneHandedGestureClickIndicatorState() }
    val heroScope = rememberCoroutineScope()
    val dailyTitle = stringResource(R.string.daily_title)
    val daysShort = stringResource(R.string.days_left_short, snapshot.daysLeft)
    Box(modifier = Modifier.fillMaxSize()) {
        // 270-degree bezel progress arc: expressive segmented/continuous in active mode,
        // ultra-thin 1.5dp low-luminance outline in Ambient (AOD) mode (<15% OLED pixel budget).
        if (compSnap != null && !scrollCapture) {
            val targetProgress = if (compSnap.isOverspent) 1f else compSnap.dailyProgress.coerceIn(0f, 1f)
            val animatedProgress by animateFloatAsState(
                targetValue = targetProgress,
                animationSpec = if (fullMotion && !isAmbient) MaterialTheme.motionScheme.slowSpatialSpec() else snap(),
                label = "budget bezel progress"
            )
            val indicatorColor = if (isAmbient) {
                Color(0xFF6B6B6B)
            } else {
                when {
                    compSnap.isOverspent -> MaterialTheme.colorScheme.error
                    compSnap.dailyProgress < 0.2f -> MaterialTheme.colorScheme.tertiary
                    else -> MaterialTheme.colorScheme.primary
                }
            }
            val trackColor = if (isAmbient) Color(0xFF1A1A1A) else MaterialTheme.colorScheme.surfaceContainerHigh
            val colors = ProgressIndicatorDefaults.colors(
                indicatorColor = indicatorColor,
                trackColor = trackColor
            )
            val stroke = if (isAmbient) 1.5.dp else 4.dp
            if (!isAmbient && compSnap.daysLeft in 2..14) {
                SegmentedCircularProgressIndicator(
                    segmentCount = compSnap.daysLeft,
                    progress = { animatedProgress },
                    startAngle = 225f,
                    endAngle = 315f,
                    colors = colors,
                    strokeWidth = stroke,
                    modifier = Modifier.fillMaxSize().padding(3.dp)
                )
            } else {
                CircularProgressIndicator(
                    progress = { animatedProgress },
                    startAngle = 225f,
                    endAngle = 315f,
                    colors = colors,
                    strokeWidth = stroke,
                    modifier = Modifier.fillMaxSize().padding(3.dp)
                )
            }
        }

        // Curved top bezel header tucked neatly inside the 270-degree bezel ring
        if (!scrollCapture) {
            val curvedColor = if (isAmbient) Color(0xFF8A8A8A) else MaterialTheme.colorScheme.onSurfaceVariant
            val curvedAccent = if (isAmbient) Color(0xFF8A8A8A) else MaterialTheme.colorScheme.primary
            val arcStyle = MaterialTheme.typography.arcSmall
            CurvedLayout(modifier = Modifier.fillMaxSize().padding(11.dp)) {
                curvedRow {
                    curvedText(
                        text = dailyTitle,
                        style = arcStyle.copy(color = curvedColor),
                        maxSweepAngle = 110f,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (snapshot.daysLeft > 0) {
                        curvedBox(CurvedModifier.angularSizeDp(4.dp)) {}
                        curvedText(
                            text = "·",
                            style = arcStyle.copy(color = curvedColor)
                        )
                        curvedBox(CurvedModifier.angularSizeDp(4.dp)) {}
                        curvedText(
                            text = daysShort,
                            style = arcStyle.copy(color = curvedAccent),
                            maxSweepAngle = 40f,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        val heroScrollState = rememberScrollState()
        val contentColor = if (isAmbient) Color(0xFFB8B8B8) else when {
            snapshot.dailyAmount.startsWith("-") -> MaterialTheme.colorScheme.error
            isStale -> MaterialTheme.colorScheme.onSurfaceVariant
            else -> MaterialTheme.colorScheme.primary
        }
        val spatial = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
        val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(heroScrollState)
                .padding(
                    start = 18.dp,
                    end = 18.dp,
                    top = 42.dp,
                    bottom = if (showEdgeAction) 60.dp else 24.dp
                )
                .testTag("BudgetHeroList"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
        ) {
            AnimatedContent(
                targetState = snapshot.dailyAmount,
                transitionSpec = {
                    if (fullMotion && !isAmbient) {
                        (fadeIn(effects) + scaleIn(spatial, initialScale = 0.92f)) togetherWith fadeOut(effects)
                    } else {
                        fadeIn(snap()) togetherWith fadeOut(snap())
                    }
                },
                label = "hero daily amount"
            ) { amount ->
                FullAmount(amount, "DailyAmount", MaterialTheme.typography.numeralMedium, contentColor)
            }
            if (!isAmbient) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.84f)
                        .background(
                            MaterialTheme.colorScheme.surfaceContainerLow,
                            RoundedCornerShape(20.dp)
                        )
                        .then(
                            if (pendingCount > 0) {
                                Modifier.clickable(onClick = onOpenPending)
                            } else Modifier
                        )
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        FullAmount(
                            snapshot.periodAmount,
                            "PeriodAmount",
                            MaterialTheme.typography.numeralSmall,
                            MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.days_left, snapshot.daysLeft),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            } else {
                FullAmount(
                    snapshot.periodAmount,
                    "PeriodAmount",
                    MaterialTheme.typography.numeralSmall,
                    Color(0xFF9A9A9A)
                )
            }
        }

        if (showEdgeAction) {
            EdgeButton(
                onClick = edgeAction,
                buttonSize = EdgeButtonSize.ExtraSmall,
                interactionSource = edgeInteraction,
                colors = if (pendingCount > 0) ButtonDefaults.buttonColors() else ButtonDefaults.filledTonalButtonColors(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp)
                    .testTag(if (pendingCount > 0) "PendingEdgeButton" else "QuickLogEdgeButton")
                    .oneHandedGesture(
                        gestureConfiguration = pinchConfig,
                        interactionSource = edgeInteraction,
                        onGestureLabel = edgeLabel,
                        onGestureAvailable = {
                            heroScope.launch { edgeIndicatorState.showIndicator() }
                        },
                        onGesture = { edgeAction() }
                    )
            ) {
                OneHandedGestureClickIndicator(pinchConfig, edgeIndicatorState) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = if (pendingCount > 0) Icons.Filled.Notifications else Icons.Filled.Add,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = edgeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BudgetDetailsPage(
    snapshot: WearBudgetSnapshot,
    compSnap: WearCompanionSnapshot?,
    refreshing: Boolean,
    failed: Boolean,
    fullMotion: Boolean,
    isAmbient: Boolean,
    isStale: Boolean,
    scrollCapture: Boolean,
    pendingCount: Int,
    queuedCount: Int,
    refresh: () -> Unit,
    onOpenPending: () -> Unit,
    onOpenRecent: (WearRecentTransaction) -> Unit,
    onQuickUndoRecent: (WearRecentTransaction) -> Unit,
    onQuickCategoryRecent: (WearRecentTransaction) -> Unit,
    onFlushQueued: () -> Unit
) {
    val listState = rememberTransformingLazyColumnState()
    val transformation = rememberTransformationSpec()
    val animateTransform = fullMotion && !isAmbient
    val syncPlaceholderState = rememberPlaceholderState(isVisible = refreshing && !isAmbient)
    ScreenScaffold(
        scrollState = listState,
        scrollIndicator = { if (!scrollCapture && !isAmbient) ScrollIndicator(listState) }
    ) { padding ->
        TransformingLazyColumn(
            state = listState,
            contentPadding = padding,
            modifier = Modifier.fillMaxSize().testTag("BudgetList")
        ) {
            item {
                ListHeader(
                    modifier = Modifier.then(if (animateTransform) Modifier.transformedHeight(this, transformation) else Modifier),
                    transformation = if (animateTransform) SurfaceTransformation(transformation) else null
                ) {
                    Text(stringResource(R.string.budget_title))
                }
            }
            if (pendingCount > 0) {
                item {
                    Button(
                        onClick = onOpenPending,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("PendingBanner")
                            .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding)
                            .then(if (animateTransform) Modifier.transformedHeight(this, transformation) else Modifier),
                        transformation = if (animateTransform) SurfaceTransformation(transformation) else null
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Notifications, contentDescription = null, modifier = Modifier.size(18.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(stringResource(R.string.pending_banner_title, pendingCount), style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                Text(stringResource(R.string.pending_banner_subtitle), style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            }
                        }
                    }
                }
            }
            item {
                TitleCard(
                    onClick = {},
                    enabled = false,
                    title = {
                        Text(
                            stringResource(R.string.period_title),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    subtitle = {
                        Text(
                            stringResource(R.string.days_left, snapshot.daysLeft),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .placeholderShimmer(syncPlaceholderState)
                        .then(if (animateTransform) Modifier.transformedHeight(this, transformation) else Modifier),
                    transformation = if (animateTransform) SurfaceTransformation(transformation) else null
                ) {
                    Spacer(Modifier.height(2.dp))
                    FullAmount(snapshot.periodAmount, "PeriodDetailAmount", MaterialTheme.typography.numeralSmall)
                }
            }

                        if (queuedCount > 0) {
                            item {
                                OutlinedButton(
                                    onClick = onFlushQueued,
                                    enabled = !refreshing,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("RetryQueuedBtn")
                                        .then(if (fullMotion) Modifier.transformedHeight(this, transformation) else Modifier),
                                    transformation = if (fullMotion) SurfaceTransformation(transformation) else null
                                ) {
                                    Text(
                                        text = stringResource(R.string.quick_add_retry_queued, queuedCount),
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }

                        val upcoming = compSnap?.upcomingBill
                        if (upcoming != null) {
                            item {
                                TitleCard(
                                    onClick = {},
                                    enabled = false,
                                    title = {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = upcoming.name,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = upcoming.amountText,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    },
                                    subtitle = {
                                        Text(
                                            text = if (upcoming.daysUntilDue == 0) {
                                                "${stringResource(R.string.upcoming_bill_title)} · ${stringResource(R.string.upcoming_due_today)}"
                                            } else {
                                                "${stringResource(R.string.upcoming_bill_title)} · ${stringResource(R.string.upcoming_due_in, upcoming.daysUntilDue, upcoming.dueDateText)}"
                                            },
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("UpcomingBillCard")
                                        .then(if (fullMotion) Modifier.transformedHeight(this, transformation) else Modifier),
                                    transformation = if (fullMotion) SurfaceTransformation(transformation) else null
                                ) {}
                            }
                        }

                        val recents = compSnap?.recentTransactions.orEmpty()
                        if (recents.isNotEmpty()) {
                            item {
                                ListHeader(
                                    modifier = Modifier.then(if (fullMotion) Modifier.transformedHeight(this, transformation) else Modifier),
                                    transformation = if (fullMotion) SurfaceTransformation(transformation) else null
                                ) {
                                    Text(stringResource(R.string.recent_title))
                                }
                            }
                            items(recents.size) { idx ->
                                val tx = recents[idx]
                                val cardContent: @Composable () -> Unit = {
                                    TitleCard(
                                        onClick = { onOpenRecent(tx) },
                                        title = {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = tx.merchant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = tx.amountText,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (tx.amountText.startsWith("+")) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurface
                                                    },
                                                    maxLines = 1
                                                )
                                            }
                                        },
                                        subtitle = {
                                            Text(
                                                text = if (tx.accountName.isNotBlank()) "${tx.category} · ${tx.accountName}" else tx.category,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("RecentTx_$idx")
                                            .then(if (fullMotion) Modifier.transformedHeight(this, transformation) else Modifier),
                                        transformation = if (fullMotion) SurfaceTransformation(transformation) else null
                                    )
                                }

                                val catLabel = stringResource(R.string.recent_change_category)
                                if (tx.canQuickUndo) {
                                    val undoLabel = stringResource(R.string.recent_undo)
                                    SwipeToReveal(
                                        primaryAction = {
                                            PrimaryActionButton(
                                                onClick = { onQuickUndoRecent(tx) },
                                                icon = { Icon(Icons.Filled.Delete, contentDescription = undoLabel) },
                                                text = { Text(undoLabel) }
                                            )
                                        },
                                        secondaryAction = {
                                            SecondaryActionButton(
                                                onClick = { onQuickCategoryRecent(tx) },
                                                icon = { Icon(Icons.Filled.Edit, contentDescription = catLabel) }
                                            )
                                        },
                                        onSwipePrimaryAction = { onQuickUndoRecent(tx) }
                                    ) {
                                        cardContent()
                                    }
                                } else {
                                    SwipeToReveal(
                                        primaryAction = {
                                            PrimaryActionButton(
                                                onClick = { onQuickCategoryRecent(tx) },
                                                icon = { Icon(Icons.Filled.Edit, contentDescription = catLabel) },
                                                text = { Text(catLabel) }
                                            )
                                        },
                                        onSwipePrimaryAction = { onQuickCategoryRecent(tx) }
                                    ) {
                                        cardContent()
                                    }
                                }
                            }
                        }
                    item {
                        val timeText = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(snapshot.generatedAt))
                        Text(
                            stringResource(if (isStale) R.string.stale_notice else R.string.updated, timeText),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (failed) item {
                        Text(
                            stringResource(R.string.cached_offline),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().testTag("RefreshStatus")
                        )
                    }
                    item {
                        FilledTonalButton(
                            onClick = refresh,
                            enabled = !refreshing,
                            modifier = Modifier.fillMaxWidth().testTag("RefreshBudget")
                                .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding)
                                .then(if (animateTransform) Modifier.transformedHeight(this, transformation) else Modifier),
                            transformation = if (animateTransform) SurfaceTransformation(transformation) else null
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text(stringResource(if (refreshing) R.string.refreshing else R.string.refresh), maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

@Composable
private fun BudgetStatusPage(
    budget: CachedBudget,
    refreshing: Boolean,
    failed: Boolean,
    fullMotion: Boolean,
    isAmbient: Boolean,
    isStale: Boolean,
    scrollCapture: Boolean,
    refresh: () -> Unit
) {
    val snapshot = budget.snapshot
    val listState = rememberTransformingLazyColumnState()
    val transformation = rememberTransformationSpec()
    val animateTransform = fullMotion && !isAmbient
    val syncPlaceholderState = rememberPlaceholderState(isVisible = refreshing && !isAmbient)
    ScreenScaffold(
        scrollState = listState,
        scrollIndicator = { if (!scrollCapture && !isAmbient) ScrollIndicator(listState) }
    ) { padding ->
        TransformingLazyColumn(
            state = listState,
            contentPadding = padding,
            modifier = Modifier.fillMaxSize().testTag("BudgetList")
        ) {
            item {
                ListHeader(
                    modifier = Modifier.then(if (animateTransform) Modifier.transformedHeight(this, transformation) else Modifier),
                    transformation = if (animateTransform) SurfaceTransformation(transformation) else null
                ) {
                    Text(stringResource(R.string.budget_title))
                }
            }
            item {
                Text(
                    stringResource(
                        when {
                            refreshing && snapshot == null -> R.string.refreshing
                            budget.expired -> R.string.expired
                            snapshot?.status == BudgetStatus.HIDDEN -> R.string.hidden
                            snapshot?.status == BudgetStatus.NO_BUDGET -> R.string.no_budget
                            snapshot?.status == BudgetStatus.ERROR -> R.string.invalid
                            else -> R.string.waiting
                        }
                    ),
                    color = if (isAmbient) Color(0xFFB8B8B8) else MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp).testTag("BudgetStatus")
                )
            }
            if (snapshot != null) item {
                val timeText = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(snapshot.generatedAt))
                Text(
                    stringResource(if (isStale) R.string.stale_notice else R.string.updated, timeText),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (failed) item {
                Text(
                    stringResource(R.string.refresh_failed),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().testTag("RefreshStatus")
                )
            }
            item {
                FilledTonalButton(
                    onClick = refresh,
                    enabled = !refreshing,
                    modifier = Modifier.fillMaxWidth().testTag("RefreshBudget")
                        .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding)
                        .then(if (animateTransform) Modifier.transformedHeight(this, transformation) else Modifier),
                    transformation = if (animateTransform) SurfaceTransformation(transformation) else null
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(stringResource(if (refreshing) R.string.refreshing else R.string.refresh), maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentTransactionDetailScreen(
    tx: WearRecentTransaction,
    startInCategoryPicker: Boolean,
    categories: List<String>,
    fullMotion: Boolean,
    onSendCommand: suspend (WearCommand) -> WearCommandResult?,
    onOpenOnPhone: suspend (String) -> Boolean,
    onClose: () -> Unit
) {
    val listState = rememberTransformingLazyColumnState()
    val transformation = rememberTransformationSpec()
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var pickingCategory by remember(tx.id, startInCategoryPicker) { mutableStateOf(startInCategoryPicker) }
    var dialogState by remember(tx.id) { mutableStateOf<HomeDialogState>(HomeDialogState.None) }

    val paymentId = tx.groupId.removePrefix("notification:")
    val doneText = stringResource(R.string.pending_done)
    val failedText = stringResource(R.string.pending_failed)
    val openPhoneCurved = stringResource(R.string.opened_on_phone_curved)

    ScreenScaffold(
        scrollState = listState,
        scrollIndicator = { ScrollIndicator(listState) },
        edgeButton = {
            EdgeButton(
                onClick = {
                    if (pickingCategory) pickingCategory = false else onClose()
                },
                colors = ButtonDefaults.filledTonalButtonColors(),
                enabled = !busy
            ) {
                Text(stringResource(R.string.quick_add_back), maxLines = 1)
            }
        }
    ) { padding ->
            TransformingLazyColumn(state = listState, contentPadding = padding, modifier = Modifier.fillMaxSize()) {
                item {
                    ListHeader(
                        modifier = Modifier.then(if (fullMotion) Modifier.transformedHeight(this, transformation) else Modifier),
                        transformation = if (fullMotion) SurfaceTransformation(transformation) else null
                    ) {
                        Text(if (pickingCategory) stringResource(R.string.quick_add_category_title) else tx.category)
                    }
                }
                if (pickingCategory) {
                    val cats = categories.ifEmpty {
                        listOf("Food & Drink", "Transport", "Groceries", "Shopping", "Entertainment", "Utilities", "Other")
                    }
                    items(cats.size) { i ->
                        val cat = cats[i]
                        FilledTonalButton(
                            onClick = {
                                if (busy) return@FilledTonalButton
                                scope.launch {
                                    busy = true
                                    val res = onSendCommand(
                                        WearCommand(
                                            requestId = UUID.randomUUID().toString(),
                                            issuedAt = System.currentTimeMillis(),
                                            action = WearCommandAction.CHANGE_NOTIFICATION_CATEGORY,
                                            paymentId = paymentId,
                                            category = cat
                                        )
                                    )
                                    busy = false
                                    dialogState = if (res?.status == WearCommandStatus.SUCCESS) {
                                        HomeDialogState.Success(doneText)
                                    } else {
                                        pickingCategory = false
                                        HomeDialogState.Failure(res?.message?.ifBlank { failedText } ?: failedText)
                                    }
                                }
                            },
                            enabled = !busy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (fullMotion) Modifier.transformedHeight(this, transformation) else Modifier),
                            transformation = if (fullMotion) SurfaceTransformation(transformation) else null
                        ) {
                            Text(cat, maxLines = 1, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                        }
                    }
                } else {
                    item {
                        TitleCard(
                            onClick = {},
                            enabled = false,
                            title = { Text(tx.merchant, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                            subtitle = {
                                if (tx.accountName.isNotBlank()) Text(tx.accountName, maxLines = 1)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (fullMotion) Modifier.transformedHeight(this, transformation) else Modifier),
                            transformation = if (fullMotion) SurfaceTransformation(transformation) else null
                        ) {
                            Spacer(Modifier.height(4.dp))
                            FullAmount(tx.amountText, "RecentDetailAmount", MaterialTheme.typography.numeralMedium)
                        }
                    }
                    if (tx.canQuickUndo && paymentId.isNotBlank()) {
                        item {
                            val catInteraction = remember { MutableInteractionSource() }
                            val undoInteraction = remember { MutableInteractionSource() }
                            ButtonGroup(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(if (fullMotion) Modifier.transformedHeight(this, transformation) else Modifier),
                                transformation = if (fullMotion) SurfaceTransformation(transformation) else null
                            ) {
                                FilledTonalButton(
                                    onClick = { pickingCategory = true },
                                    enabled = !busy,
                                    interactionSource = catInteraction,
                                    modifier = Modifier.weight(1f).animateWidth(catInteraction)
                                ) {
                                    Text(
                                        stringResource(R.string.recent_change_category),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        if (busy) return@OutlinedButton
                                        scope.launch {
                                            busy = true
                                            val res = onSendCommand(
                                                WearCommand(
                                                    requestId = UUID.randomUUID().toString(),
                                                    issuedAt = System.currentTimeMillis(),
                                                    action = WearCommandAction.UNDO_NOTIFICATION_PAYMENT,
                                                    paymentId = paymentId
                                                )
                                            )
                                            busy = false
                                            dialogState = if (res?.status == WearCommandStatus.SUCCESS) {
                                                HomeDialogState.Success(doneText)
                                            } else {
                                                HomeDialogState.Failure(res?.message?.ifBlank { failedText } ?: failedText)
                                            }
                                        }
                                    },
                                    enabled = !busy,
                                    interactionSource = undoInteraction,
                                    modifier = Modifier.weight(1f).animateWidth(undoInteraction)
                                ) {
                                    Text(
                                        stringResource(R.string.recent_undo),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                    item {
                        Button(
                            onClick = {
                                scope.launch {
                                    dialogState = HomeDialogState.OpenOnPhone
                                    onOpenOnPhone("history")
                                }
                            },
                            enabled = !busy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (fullMotion) Modifier.transformedHeight(this, transformation) else Modifier),
                            transformation = if (fullMotion) SurfaceTransformation(transformation) else null
                        ) {
                            Text(stringResource(R.string.pending_open_phone), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }

    val curvedStyle = ConfirmationDialogDefaults.curvedTextStyle
    val phoneCurvedStyle = OpenOnPhoneDialogDefaults.curvedTextStyle
    when (val dlg = dialogState) {
        is HomeDialogState.Success -> SuccessConfirmationDialog(
            visible = true,
            onDismissRequest = {
                dialogState = HomeDialogState.None
                onClose()
            },
            curvedText = { confirmationDialogCurvedText(dlg.text, curvedStyle) }
        )
        is HomeDialogState.Failure -> FailureConfirmationDialog(
            visible = true,
            onDismissRequest = { dialogState = HomeDialogState.None },
            curvedText = { confirmationDialogCurvedText(dlg.text, curvedStyle) }
        )
        HomeDialogState.OpenOnPhone -> OpenOnPhoneDialog(
            visible = true,
            onDismissRequest = { dialogState = HomeDialogState.None },
            curvedText = { openOnPhoneDialogCurvedText(openPhoneCurved, phoneCurvedStyle) }
        )
        HomeDialogState.None -> Unit
    }
}

@Composable
internal fun FullAmount(
    amount: String,
    tag: String,
    baseStyle: TextStyle = MaterialTheme.typography.numeralMedium,
    color: Color = MaterialTheme.colorScheme.onSurface
) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val available = with(density) { maxWidth.roundToPx() }
        val style = remember(amount, available, density.fontScale, baseStyle) {
            var candidate = baseStyle.copy(fontFeatureSettings = "tnum")
            // Preserve the full string and a readable floor; extreme amounts remain scrollable.
            while (candidate.fontSize > 14.sp && measurer.measure(amount, candidate, softWrap = false).size.width > available) {
                candidate = candidate.copy(fontSize = (candidate.fontSize.value - 1).coerceAtLeast(14f).sp)
            }
            candidate
        }
        Text(
            amount,
            style = style,
            color = color,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Visible,
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).testTag(tag)
        )
    }
}

@WearPreviewDevices
@WearPreviewFontScales
@Composable
private fun BudgetPreview() {
    MaterialTheme(
        typography = VibeWearTypography,
        motionScheme = MotionScheme.expressive()
    ) {
        BudgetScreen(
            CachedBudget(
                WearBudgetSnapshot(
                    1, BudgetStatus.READY, 1, 2,
                    "1970-01-01", "UTC", "-HK$ 1,234,567", "HK$ 2,439.50", 3
                )
            ), false, false, {}
        )
    }
}
