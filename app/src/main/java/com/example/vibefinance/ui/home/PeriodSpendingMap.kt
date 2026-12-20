@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.vibefinance.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.vibefinance.R
import com.example.vibefinance.data.entity.TransactionEntity
import com.example.vibefinance.theme.VibeMotion
import com.example.vibefinance.ui.components.AppModalBottomSheet
import com.example.vibefinance.ui.history.SpendingMapPoint
import com.example.vibefinance.ui.history.TransactionLocationMap
import com.example.vibefinance.ui.motion.PredictiveBackPageState
import com.example.vibefinance.ui.motion.LocalSharedContentScope
import com.example.vibefinance.ui.motion.predictiveBackPage
import com.example.vibefinance.ui.motion.rememberPredictiveBackPage
import com.example.vibefinance.ui.motion.sharedTransitionBounds
import com.example.vibefinance.ui.preferences.LocalExperience
import com.example.vibefinance.ui.preferences.MotionLevel
import com.example.vibefinance.ui.preferences.PrivacyText
import com.example.vibefinance.util.CurrencyEngine
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

internal data class PeriodSpendingMapData(
    val periodLabel: String,
    val records: List<TransactionEntity>,
    val points: List<SpendingMapPoint>,
    val mappedAmount: Double
)

internal class PeriodSpendingMapHostState {
    var expanded by mutableStateOf(false)
    var data by mutableStateOf<PeriodSpendingMapData?>(null)
        private set
    var showRecords by mutableStateOf(false)
    var selectedIds by mutableStateOf<Set<Long>?>(null)
    var fitRequest by mutableIntStateOf(0)
    var bottomInsetPx by mutableIntStateOf(0)
    val map: @Composable (Modifier) -> Unit = movableContentOf { modifier: Modifier ->
        data?.let { current ->
            if (current.points.isEmpty()) {
                EmptySpendingMap(modifier)
            } else {
                val initial = current.points.first()
                TransactionLocationMap(
                    latitude = initial.latitude,
                    longitude = initial.longitude,
                    startLatitude = null,
                    startLongitude = null,
                    description = stringResource(R.string.spending_map_title),
                    interactive = expanded,
                    cornerRadius = 0.dp,
                    spendingPoints = current.points,
                    fitRequest = fitRequest,
                    overviewBottomInsetPx = bottomInsetPx,
                    onSpendingPointsClick = { ids ->
                        selectedIds = ids
                        showRecords = true
                    },
                    modifier = modifier
                )
            }
        }
    }

    fun update(newData: PeriodSpendingMapData) {
        if (data?.periodLabel != newData.periodLabel) fitRequest++
        data = newData
    }

    fun dismiss() {
        showRecords = false
        selectedIds = null
        expanded = false
    }
}

internal val LocalPeriodSpendingMap = staticCompositionLocalOf<PeriodSpendingMapHostState?> { null }

@Composable
internal fun PeriodSpendingMapPreview(
    transactions: List<TransactionEntity>,
    start: LocalDate,
    end: LocalDate,
    now: Long
) {
    val host = LocalPeriodSpendingMap.current ?: return
    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val locale = configuration.locales[0]
    val zone = ZoneId.systemDefault()
    val formatter = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale) }
    val period = remember(start, end, formatter) { "${start.format(formatter)} – ${end.format(formatter)}" }
    val startMillis = remember(start, zone) { start.atStartOfDay(zone).toInstant().toEpochMilli() }
    val endMillis = remember(end, zone) { end.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() }
    val data = remember(transactions, startMillis, endMillis, now, period) {
        val records = transactions.filter {
            it.timestamp in startMillis until endMillis && it.timestamp <= now && it.amount.isFinite() &&
                it.amount > 0.0 && it.toAccountId == null && !it.isBalanceAdjustment && !it.isReimbursement
        }.sortedByDescending { it.timestamp }
        val points = records.mapNotNull { tx ->
            val latitude = tx.latitude?.takeIf { it.isFinite() && it in -85.0..85.0 }
            val longitude = tx.longitude?.takeIf { it.isFinite() && it in -180.0..180.0 }
            if (latitude != null && longitude != null) SpendingMapPoint(tx.id, latitude, longitude) else null
        }
        val mappedIds = points.mapTo(hashSetOf()) { it.id }
        PeriodSpendingMapData(period, records, points, records.filter { it.id in mappedIds }.sumOf { it.amount })
    }
    SideEffect { host.update(data) }
    val motion = LocalExperience.current.motion
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(period, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val widePreview = maxWidth >= 600.dp && data.points.isNotEmpty()
            val previewHeight = if (maxWidth >= 520.dp) 260.dp else 180.dp
            val mapBox: @Composable (Modifier) -> Unit = { mapMod ->
                Box(mapMod.height(previewHeight)) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = !host.expanded,
                        enter = if (motion == MotionLevel.MINIMAL) EnterTransition.None else fadeIn(VibeMotion.fastEffects()),
                        exit = if (motion == MotionLevel.MINIMAL) ExitTransition.None else fadeOut(VibeMotion.fastEffects()),
                    ) {
                        CompositionLocalProvider(LocalSharedContentScope provides this@AnimatedVisibility) {
                            val frame = if (motion == MotionLevel.FULL) {
                                Modifier.sharedTransitionBounds("daily-period-map", contentScale = ContentScale.Crop,
                                    alignment = Alignment.Center)
                            } else Modifier
                            Surface(
                                modifier = frame.fillMaxSize().testTag("PeriodSpendingMapPreview"),
                                shape = RoundedCornerShape(24.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Box {
                                    if (!host.expanded && (data.points.isEmpty() || host.data != null)) {
                                        if (data.points.isEmpty()) EmptySpendingMap(Modifier.matchParentSize())
                                        else host.map(Modifier.matchParentSize())
                                    }
                                    if (data.records.isNotEmpty()) {
                                        val openLabel = stringResource(R.string.tx_detail_fullscreen_map)
                                        Box(Modifier.matchParentSize().clickable(onClickLabel = openLabel) {
                                            host.expanded = true
                                        })
                                        val expandPop = remember { Animatable(if (motion == MotionLevel.MINIMAL) 1f else 0f) }
                                        LaunchedEffect(motion) {
                                            when (motion) {
                                                MotionLevel.MINIMAL -> expandPop.snapTo(1f)
                                                MotionLevel.REDUCED -> expandPop.animateTo(1f, tween(220, easing = FastOutSlowInEasing))
                                                MotionLevel.FULL -> {
                                                    delay(180L)
                                                    expandPop.animateTo(1f, VibeMotion.fastSpatial())
                                                }
                                            }
                                        }
                                        FilledTonalIconButton(
                                            onClick = { host.expanded = true },
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(8.dp)
                                                .graphicsLayer {
                                                    val p = expandPop.value
                                                    alpha = p.coerceIn(0f, 1f)
                                                    val s = 0.72f + 0.28f * p
                                                    scaleX = s
                                                    scaleY = s
                                                }
                                        ) { Icon(Icons.Default.OpenInFull, openLabel) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (widePreview) {
                val mappedIds = remember(data.points) { data.points.mapTo(hashSetOf()) { it.id } }
                val topMapped = remember(data.records, mappedIds) {
                    data.records.filter { it.id in mappedIds }.take(3)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    mapBox(Modifier.weight(0.6f))
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.weight(0.4f).height(previewHeight)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(14.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = stringResource(R.string.spending_map_top_locations),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                topMapped.forEachIndexed { idx, tx ->
                                    val rowAnim = remember(tx.id) { Animatable(if (motion == MotionLevel.MINIMAL) 1f else 0f) }
                                    LaunchedEffect(tx.id, motion) {
                                        when (motion) {
                                            MotionLevel.MINIMAL -> rowAnim.snapTo(1f)
                                            MotionLevel.REDUCED -> rowAnim.animateTo(1f, tween(220, easing = FastOutSlowInEasing))
                                            MotionLevel.FULL -> {
                                                delay(80L + idx * 45L)
                                                rowAnim.animateTo(1f, VibeMotion.defaultSpatial())
                                            }
                                        }
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .graphicsLayer {
                                                val p = rowAnim.value
                                                alpha = p.coerceIn(0f, 1f)
                                                if (motion == MotionLevel.FULL) translationY = (1f - p) * 10.dp.toPx()
                                            },
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = tx.locationName?.takeIf { it.isNotBlank() }
                                                ?: tx.description?.takeIf { it.isNotBlank() }
                                                ?: tx.category,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                                        )
                                        PrivacyText(
                                            text = CurrencyEngine.formatSignedAmount(tx.amount, prefix = "HK$"),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                            SpendingMapSummary(data)
                        }
                    }
                }
            } else {
                mapBox(Modifier.fillMaxWidth())
            }
        }
        if (data.points.isEmpty()) SpendingMapSummary(data)
        else {
            // Summary already shown inside wide split card; keep visible on compact screens.
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                if (maxWidth < 600.dp) SpendingMapSummary(data)
            }
        }
    }
}

@Composable
private fun EmptySpendingMap(modifier: Modifier = Modifier) {
    Surface(modifier, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Box(Modifier.padding(16.dp), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.spending_map_empty), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun SpendingMapSummary(data: PeriodSpendingMapData) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        if (data.points.isNotEmpty()) {
            PrivacyText(
                stringResource(R.string.spending_map_mapped_amount, data.points.size,
                    CurrencyEngine.formatSignedAmount(data.mappedAmount, prefix = "HK$")),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        val missing = data.records.size - data.points.size
        if (missing > 0) Text(stringResource(R.string.spending_map_missing_count, missing),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun PeriodSpendingMapOverlay(
    host: PeriodSpendingMapHostState,
    wide: Boolean,
    onOpenTransaction: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val motion = LocalExperience.current.motion
    val close = { host.dismiss() }
    AnimatedVisibility(
        visible = host.expanded,
        modifier = modifier,
        enter = if (motion == MotionLevel.MINIMAL) EnterTransition.None else fadeIn(VibeMotion.fastEffects()),
        exit = if (motion == MotionLevel.MINIMAL) ExitTransition.None else fadeOut(VibeMotion.defaultEffects()),
    ) {
        val backState = rememberPredictiveBackPage(enabled = host.expanded && !host.showRecords, onBack = close)
        val data = host.data ?: return@AnimatedVisibility
        CompositionLocalProvider(LocalSharedContentScope provides this@AnimatedVisibility) {
            val frame = if (motion == MotionLevel.FULL) {
                Modifier.sharedTransitionBounds("daily-period-map", contentScale = ContentScale.Crop,
                    alignment = Alignment.Center)
            } else Modifier
            ExpandedSpendingMap(host, frame, wide, close, backState, data)
        }
    }
    if (host.showRecords && host.expanded) {
        val data = host.data ?: return
        val records = remember(data, host.selectedIds) {
            val ids = host.selectedIds
            if (ids == null) data.records else data.records.filter { it.id in ids }
        }
        val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
        val formatter = remember(locale) {
            DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
        }
        AppModalBottomSheet(onDismissRequest = { host.showRecords = false }) {
            Text(stringResource(if (host.selectedIds == null) R.string.spending_map_period_records else R.string.spending_map_place_records),
                Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                style = MaterialTheme.typography.titleLarge)
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 440.dp).testTag("PeriodSpendingRecords"),
                contentPadding = PaddingValues(bottom = 20.dp)
            ) {
                items(records, key = { it.id }) { tx ->
                    ListItem(
                        modifier = Modifier.clickable { onOpenTransaction(tx.id) },
                        headlineContent = {
                            val title = tx.description.ifBlank { getCategoryDisplayName(tx.category) }
                            PrivacyText(title)
                        },
                        supportingContent = {
                            val date = Instant.ofEpochMilli(tx.timestamp).atZone(ZoneId.systemDefault()).toLocalDate()
                            val place = tx.locationName?.takeIf { it.isNotBlank() }
                            Text(if (place == null) date.format(formatter) else "${date.format(formatter)} · $place")
                        },
                        trailingContent = {
                            PrivacyText(CurrencyEngine.formatSignedAmount(tx.amount, prefix = "HK$"),
                                style = MaterialTheme.typography.labelLarge)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpandedSpendingMap(
    host: PeriodSpendingMapHostState,
    frame: Modifier,
    wide: Boolean,
    onClose: () -> Unit,
    backState: PredictiveBackPageState,
    data: PeriodSpendingMapData
) {
    val motion = LocalExperience.current.motion
    var showClose by remember { mutableStateOf(motion != MotionLevel.FULL) }
    var showSummary by remember { mutableStateOf(motion != MotionLevel.FULL) }
    LaunchedEffect(host.expanded, motion) {
        if (host.expanded && motion == MotionLevel.FULL) {
            delay(45)
            showClose = true
            delay(35)
            showSummary = true
        } else {
            showClose = host.expanded
            showSummary = host.expanded
        }
    }
    Box(
        Modifier.fillMaxSize()
            .predictiveBackPage(backState)
            .clip(RoundedCornerShape(if (wide) 28.dp else 0.dp))
            .pointerInput(Unit) {
                awaitPointerEventScope { while (true) awaitPointerEvent() }
            }
            .testTag("PeriodSpendingFullMap")
    ) {
        Surface(frame.matchParentSize(), color = MaterialTheme.colorScheme.surface) {
            if (host.expanded) host.map(Modifier.fillMaxSize())
        }
        val topInsets = if (wide) Modifier else Modifier.windowInsetsPadding(
            WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
        )
        AnimatedVisibility(
            visible = showClose,
            modifier = Modifier.align(Alignment.TopStart).then(topInsets).padding(16.dp),
            enter = if (motion == MotionLevel.FULL) fadeIn(VibeMotion.fastEffects()) +
                scaleIn(VibeMotion.fastSpatial(), initialScale = 0.92f) +
                slideInVertically(VibeMotion.fastSpatial()) { -it / 4 } else EnterTransition.None,
            exit = if (motion == MotionLevel.MINIMAL) ExitTransition.None else fadeOut(VibeMotion.fastEffects()),
        ) {
            FilledTonalIconButton(onClick = onClose, modifier = Modifier.testTag("ClosePeriodSpendingMap")) {
                Icon(Icons.Default.Close, stringResource(R.string.btn_close))
            }
        }
        AnimatedVisibility(
            visible = showSummary,
            modifier = Modifier.align(Alignment.BottomCenter)
                .onSizeChanged { host.bottomInsetPx = it.height }
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                .padding(16.dp),
            enter = if (motion == MotionLevel.FULL) fadeIn(VibeMotion.fastEffects()) +
                scaleIn(VibeMotion.defaultSpatial(), initialScale = 0.95f) +
                slideInVertically(VibeMotion.defaultSpatial()) { it / 5 } else EnterTransition.None,
            exit = if (motion == MotionLevel.FULL) fadeOut(VibeMotion.fastEffects()) +
                scaleOut(VibeMotion.fastSpatial(), targetScale = 0.96f) +
                slideOutVertically(VibeMotion.fastSpatial()) { it / 5 } else ExitTransition.None,
        ) {
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.spending_map_title), style = MaterialTheme.typography.titleMedium)
                    Text(data.periodLabel, style = MaterialTheme.typography.labelMedium)
                    SpendingMapSummary(data)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (data.points.isNotEmpty()) TextButton(onClick = { host.fitRequest++ }) {
                            Text(stringResource(R.string.spending_map_fit_all))
                        }
                        FilledTonalButton(
                            enabled = data.records.isNotEmpty(),
                            onClick = {
                                host.selectedIds = null
                                host.showRecords = true
                            }
                        ) { Text(stringResource(R.string.spending_map_period_records)) }
                    }
                }
            }
        }
    }
}
