@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class,
)

package com.example.vibefinance.ui.calendar

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.delay
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.vibefinance.R
import com.example.vibefinance.data.calendar.AndroidCalendarEventDataSource
import com.example.vibefinance.data.calendar.CalendarCashflowRule
import com.example.vibefinance.data.calendar.CalendarCashflowType
import com.example.vibefinance.data.calendar.CalendarEventInstance
import com.example.vibefinance.data.calendar.CalendarLinkScope
import com.example.vibefinance.data.calendar.CalendarLinkStore
import com.example.vibefinance.data.calendar.OccurrenceResolutionStatus
import com.example.vibefinance.data.calendar.PendingCalendarCashflowItem
import com.example.vibefinance.data.calendar.SystemCalendarInfo
import com.example.vibefinance.data.entity.AccountEntity
import com.example.vibefinance.data.entity.AccountType
import com.example.vibefinance.data.entity.CategoryKind
import com.example.vibefinance.data.entity.categoryChoices
import com.example.vibefinance.service.CalendarCashflowNotification
import com.example.vibefinance.theme.VibeMotion
import com.example.vibefinance.ui.FinanceIntent
import com.example.vibefinance.ui.FinanceUiState
import com.example.vibefinance.ui.home.getCategoryDisplayName
import com.example.vibefinance.ui.components.AppButtonDefaults
import com.example.vibefinance.ui.components.AppSwitch
import com.example.vibefinance.ui.components.CompletePressButton
import com.example.vibefinance.ui.components.CompletePressFilledTonalButton
import com.example.vibefinance.ui.components.CompletePressOutlinedButton
import com.example.vibefinance.ui.components.CompletePressTextButton
import com.example.vibefinance.ui.preferences.LocalExperience
import com.example.vibefinance.ui.preferences.MotionLevel
import com.example.vibefinance.ui.settings.SettingsSectionContainer
import com.example.vibefinance.util.CalendarCashflowMatcher
import com.example.vibefinance.util.VibeHaptics
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.launch

@Composable
internal fun CalendarCashflowSettingsSection(
    state: FinanceUiState,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val minimalMotion = LocalExperience.current.motion == MotionLevel.MINIMAL
    LaunchedEffect(context) { CalendarLinkStore.initialize(context) }

    val snapshot by CalendarLinkStore.snapshot.collectAsStateWithLifecycle()
    val dataSource = remember(context) { AndroidCalendarEventDataSource(context) }
    var hasPermission by remember { mutableStateOf(dataSource.hasReadPermission()) }
    var calendars by remember { mutableStateOf<List<SystemCalendarInfo>>(emptyList()) }
    var showEventPicker by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        if (granted) {
            CalendarLinkStore.setEnabled(true)
            scope.launch {
                val loaded = dataSource.listCalendars()
                calendars = loaded
                if (CalendarLinkStore.snapshot.value.selectedCalendarIds.isEmpty() && loaded.isNotEmpty()) {
                    val primaries = loaded.filter { it.isPrimary }.map { it.calendarId }.toSet()
                    CalendarLinkStore.setSelectedCalendarIds(
                        primaries.ifEmpty { setOf(loaded.first().calendarId) }
                    )
                }
                CalendarCashflowNotification.requestRefresh(context)
            }
        }
    }

    LaunchedEffect(expanded, hasPermission, snapshot.enabled) {
        if (expanded && hasPermission && snapshot.enabled) {
            val loaded = dataSource.listCalendars()
            calendars = loaded
            if (snapshot.selectedCalendarIds.isEmpty() && loaded.isNotEmpty()) {
                val primaries = loaded.filter { it.isPrimary }.map { it.calendarId }.toSet()
                CalendarLinkStore.setSelectedCalendarIds(primaries.ifEmpty { setOf(loaded.first().calendarId) })
                CalendarCashflowNotification.requestRefresh(context)
            }
        }
    }

    SettingsSectionContainer(
        title = stringResource(R.string.cal_settings_title),
        icon = Icons.Filled.CalendarMonth,
        expanded = expanded,
        onToggle = onToggle,
        contentHorizontalPadding = 16.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(if (minimalMotion) snap() else VibeMotion.defaultSpatial()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.cal_settings_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.cal_settings_enable),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                AppSwitch(
                    checked = snapshot.enabled && hasPermission,
                    modifier = Modifier.testTag("CalendarCashflowEnableSwitch"),
                    onCheckedChange = { checked ->
                        VibeHaptics.lightTick(view)
                        if (checked) {
                            if (dataSource.hasReadPermission()) {
                                hasPermission = true
                                CalendarLinkStore.setEnabled(true)
                                CalendarCashflowNotification.requestRefresh(context)
                            } else {
                                permissionLauncher.launch(Manifest.permission.READ_CALENDAR)
                            }
                        } else {
                            CalendarLinkStore.setEnabled(false)
                            CalendarCashflowNotification.requestRefresh(context)
                        }
                    }
                )
            }

            AnimatedVisibility(visible = snapshot.enabled && hasPermission) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.cal_settings_live_reminder),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = stringResource(R.string.cal_settings_live_reminder_desc),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        AppSwitch(
                            checked = snapshot.liveReminderEnabled,
                            onCheckedChange = { checked ->
                                VibeHaptics.lightTick(view)
                                CalendarLinkStore.setLiveReminderEnabled(checked)
                                CalendarCashflowNotification.requestRefresh(context)
                            }
                        )
                    }

                    if (calendars.isNotEmpty()) {
                        Text(
                            text = stringResource(R.string.cal_settings_select_calendars),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            calendars.forEach { cal ->
                                val selected = cal.calendarId in snapshot.selectedCalendarIds
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        VibeHaptics.lightTick(view)
                                        val next = if (selected) {
                                            snapshot.selectedCalendarIds - cal.calendarId
                                        } else {
                                            snapshot.selectedCalendarIds + cal.calendarId
                                        }
                                        CalendarLinkStore.setSelectedCalendarIds(next)
                                        CalendarCashflowNotification.requestRefresh(context)
                                    },
                                    label = {
                                        Text(cal.displayName, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    },
                                    leadingIcon = {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(Color(cal.colorInt))
                                        )
                                    }
                                )
                            }
                        }
                    }

                    CompletePressFilledTonalButton(
                        onClick = {
                            VibeHaptics.selection(view)
                            showEventPicker = true
                        },
                        shapes = AppButtonDefaults.shapes(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("CalendarCashflowPickEventButton")
                    ) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.cal_settings_pick_events))
                    }

                    if (snapshot.rules.isNotEmpty()) {
                        Text(
                            text = stringResource(R.string.cal_settings_linked_rules, snapshot.rules.size),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            snapshot.rules.forEach { rule ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = rule.cachedTitle,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (rule.scope == CalendarLinkScope.RECURRING_SERIES) {
                                                    Icon(
                                                        imageVector = Icons.Filled.EventRepeat,
                                                        contentDescription = stringResource(R.string.cal_recurring_badge),
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                            val sign = if (rule.type == CalendarCashflowType.INCOME) "+" else "-"
                                            val scopeLabel = if (rule.scope == CalendarLinkScope.RECURRING_SERIES) {
                                                stringResource(R.string.cal_scope_series_short)
                                            } else {
                                                stringResource(R.string.cal_scope_single_short)
                                            }
                                            Text(
                                                text = "$sign${rule.currencyCode} ${String.format(Locale.US, "%,.2f", rule.expectedAmount)} · $scopeLabel",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (rule.type == CalendarCashflowType.INCOME) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.error
                                                }
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                VibeHaptics.lightTick(view)
                                                CalendarLinkStore.removeRule(rule.ruleId)
                                                CalendarCashflowNotification.requestRefresh(context)
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Delete,
                                                contentDescription = stringResource(R.string.btn_delete),
                                                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                                                modifier = Modifier.size(18.dp)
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

    if (showEventPicker) {
        CalendarEventLinkDialog(
            state = state,
            onDismiss = { showEventPicker = false }
        )
    }
}

@Composable
internal fun CalendarEventLinkDialog(
    state: FinanceUiState,
    onDismiss: () -> Unit,
) {
    val accounts = remember(state.accounts) { state.accounts.filter { it.type != AccountType.INVESTMENT } }
    val expenseCategories = remember(state.transactions, state.subscriptions, state.categoryLimits, state.categoryMergeRules) {
        categoryChoices(CategoryKind.EXPENSE, state.transactions, state.subscriptions, state.categoryLimits, state.categoryMergeRules)
    }
    val incomeCategories = remember(state.transactions, state.subscriptions, state.categoryLimits, state.categoryMergeRules) {
        categoryChoices(CategoryKind.INCOME, state.transactions, state.subscriptions, state.categoryLimits, state.categoryMergeRules)
    }
    val context = LocalContext.current
    val view = LocalView.current
    val snapshot by CalendarLinkStore.snapshot.collectAsStateWithLifecycle()
    val dataSource = remember(context) { AndroidCalendarEventDataSource(context) }

    var events by remember { mutableStateOf<List<CalendarEventInstance>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var editingEvent by remember { mutableStateOf<CalendarEventInstance?>(null) }

    LaunchedEffect(snapshot.selectedCalendarIds) {
        loading = true
        val now = System.currentTimeMillis()
        events = dataSource.queryInstances(
            calendarIds = snapshot.selectedCalendarIds,
            windowStartMillis = now - 3L * 86_400_000L,
            windowEndMillis = now + 45L * 86_400_000L,
        )
        loading = false
    }

    val formatter = remember {
        DateTimeFormatter.ofPattern("MM/dd HH:mm", Locale.getDefault())
    }
    val zone = remember { ZoneId.systemDefault() }

    val selectedEvent = editingEvent
    if (selectedEvent != null) {
        var cashflowType by remember(selectedEvent) { mutableStateOf(CalendarCashflowType.EXPENSE) }
        var amountText by remember(selectedEvent) { mutableStateOf("") }
        val activeCategories = if (cashflowType == CalendarCashflowType.INCOME) incomeCategories else expenseCategories
        var selectedCategory by remember(selectedEvent, cashflowType) {
            mutableStateOf(activeCategories.firstOrNull() ?: if (cashflowType == CalendarCashflowType.INCOME) "Income" else "Other")
        }
        var selectedAccountId by remember(selectedEvent) { mutableStateOf(accounts.firstOrNull()?.id) }
        var linkScope by remember(selectedEvent) {
            mutableStateOf(
                if (selectedEvent.isRecurring) CalendarLinkScope.RECURRING_SERIES
                else CalendarLinkScope.SINGLE_OCCURRENCE
            )
        }
        val parsedAmount = amountText.toDoubleOrNull()
        val canSave = parsedAmount != null && parsedAmount.isFinite() && parsedAmount > 0.0

        AlertDialog(
            onDismissRequest = { editingEvent = null },
            shape = RoundedCornerShape(28.dp),
            title = {
                Text(
                    text = selectedEvent.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val cashflowModes = listOf(CalendarCashflowType.EXPENSE, CalendarCashflowType.INCOME)
                    com.example.vibefinance.ui.components.ExpressiveConnectedButtonGroup(
                        items = cashflowModes,
                        selectedIndex = cashflowModes.indexOf(cashflowType).coerceAtLeast(0),
                        onItemSelected = { idx -> cashflowType = cashflowModes[idx] },
                        compact = true,
                        labelProvider = { type ->
                            stringResource(
                                if (type == CalendarCashflowType.EXPENSE) R.string.cal_type_expense
                                else R.string.cal_type_income
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { input ->
                            if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                                amountText = input
                            }
                        },
                        label = { Text(stringResource(R.string.cal_expected_amount)) },
                        prefix = { Text("HK$ ") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (selectedEvent.isRecurring) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.EventRepeat,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.cal_recurring_detected),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            val scopeModes = listOf(CalendarLinkScope.RECURRING_SERIES, CalendarLinkScope.SINGLE_OCCURRENCE)
                            com.example.vibefinance.ui.components.ExpressiveConnectedButtonGroup(
                                items = scopeModes,
                                selectedIndex = scopeModes.indexOf(linkScope).coerceAtLeast(0),
                                onItemSelected = { idx -> linkScope = scopeModes[idx] },
                                compact = true,
                                labelProvider = { scope ->
                                    stringResource(
                                        if (scope == CalendarLinkScope.RECURRING_SERIES) R.string.cal_scope_series
                                        else R.string.cal_scope_single
                                    )
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    if (accounts.isNotEmpty()) {
                        Text(
                            text = stringResource(R.string.cal_default_account),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            accounts.take(6).forEach { acc ->
                                FilterChip(
                                    selected = selectedAccountId == acc.id,
                                    onClick = { selectedAccountId = acc.id },
                                    label = { Text(acc.nickname?.ifBlank { acc.name } ?: acc.name, maxLines = 1) }
                                )
                            }
                        }
                    }

                    Text(
                        text = stringResource(R.string.cal_category_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        activeCategories.take(12).forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(getCategoryDisplayName(cat), maxLines = 1) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                CompletePressButton(
                    enabled = canSave,
                    shapes = AppButtonDefaults.shapes(),
                    onClick = {
                        val amt = parsedAmount ?: return@CompletePressButton
                        VibeHaptics.selection(view)
                        CalendarLinkStore.upsertRule(
                            CalendarCashflowRule(
                                calendarId = selectedEvent.calendarId,
                                eventId = selectedEvent.eventId,
                                scope = linkScope,
                                anchorBeginMillis = selectedEvent.beginMillis,
                                anchorEndMillis = selectedEvent.endMillis,
                                cachedTitle = selectedEvent.title,
                                type = cashflowType,
                                expectedAmount = amt,
                                category = selectedCategory.ifBlank {
                                    if (cashflowType == CalendarCashflowType.INCOME) "Income" else "Other"
                                },
                                accountId = selectedAccountId,
                            )
                        )
                        CalendarCashflowNotification.requestRefresh(context)
                        editingEvent = null
                    }
                ) { Text(stringResource(R.string.btn_save)) }
            },
            dismissButton = {
                CompletePressTextButton(onClick = { editingEvent = null }, shapes = AppButtonDefaults.shapes()) {
                    Text(stringResource(R.string.btn_cancel))
                }
            }
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                text = stringResource(R.string.cal_settings_pick_events),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            if (loading) {
                Text(stringResource(R.string.cal_loading_events), style = MaterialTheme.typography.bodyMedium)
            } else if (events.isEmpty()) {
                Text(
                    text = stringResource(R.string.cal_no_upcoming_events),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(events, key = { it.occurrenceKey }) { event ->
                        val startStr = Instant.ofEpochMilli(event.beginMillis).atZone(zone).format(formatter)
                        val linkedRule = snapshot.rules.firstOrNull {
                            it.calendarId == event.calendarId && it.eventId == event.eventId &&
                                (it.scope == CalendarLinkScope.RECURRING_SERIES || it.anchorBeginMillis == event.beginMillis)
                        }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { editingEvent = event },
                            shape = RoundedCornerShape(16.dp),
                            color = if (linkedRule != null) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            border = BorderStroke(
                                1.dp,
                                if (linkedRule != null) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = event.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (event.isRecurring) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.EventRepeat,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Text(
                                                    text = stringResource(R.string.cal_recurring_badge),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                                )
                                            }
                                        }
                                    }
                                }
                                Text(
                                    text = startStr,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (linkedRule != null) {
                                    val sign = if (linkedRule.type == CalendarCashflowType.INCOME) "+" else "-"
                                    Text(
                                        text = "$sign${linkedRule.currencyCode} ${String.format(Locale.US, "%,.2f", linkedRule.expectedAmount)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            CompletePressTextButton(onClick = onDismiss, shapes = AppButtonDefaults.shapes()) {
                Text(stringResource(R.string.btn_close))
            }
        }
    )
}

/**
 * Embedded inside the Daily SpendsCalendar day-detail bottom sheet whenever a tapped date has
 * linked system calendar income/expense events. Never auto-deducts until explicitly confirmed.
 */
@Composable
internal fun CalendarDayLinkedCashflowSection(
    items: List<PendingCalendarCashflowItem>,
    accounts: List<AccountEntity>,
    onIntent: (FinanceIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return
    val context = LocalContext.current
    val view = LocalView.current
    var confirmingItem by remember { mutableStateOf<PendingCalendarCashflowItem?>(null) }
    val paymentAccounts = remember(accounts) { accounts.filter { it.type != AccountType.INVESTMENT } }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .testTag("CalendarDayLinkedCashflowSection"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.NotificationsActive,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.cal_pending_card_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            items.forEach { item ->
                val isIncome = item.rule.type == CalendarCashflowType.INCOME
                val sign = if (isIncome) "+" else "-"
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$sign${item.rule.currencyCode} ${String.format(Locale.US, "%,.2f", item.rule.expectedAmount)} · ${getCategoryDisplayName(item.rule.category)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isIncome) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                            )
                        }
                        CompletePressOutlinedButton(
                            onClick = {
                                VibeHaptics.lightTick(view)
                                CalendarLinkStore.markOccurrenceResolved(
                                    occurrenceKey = item.occurrenceKey,
                                    ruleId = item.rule.ruleId,
                                    status = OccurrenceResolutionStatus.SKIPPED,
                                )
                                CalendarCashflowNotification.cancel(context, item.occurrenceKey)
                                CalendarCashflowNotification.requestRefresh(context)
                            },
                            shapes = AppButtonDefaults.shapes(),
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                        CompletePressButton(
                            onClick = {
                                VibeHaptics.selection(view)
                                confirmingItem = item
                            },
                            shapes = AppButtonDefaults.shapes(),
                        ) {
                            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.cal_action_confirm_log))
                        }
                    }
                }
            }
        }
    }

    val itemToConfirm = confirmingItem
    if (itemToConfirm != null) {
        var amountInput by remember(itemToConfirm) {
            mutableStateOf(String.format(Locale.US, "%.2f", itemToConfirm.rule.expectedAmount))
        }
        val fallbackAccId = paymentAccounts.firstOrNull { it.id == itemToConfirm.rule.accountId }?.id
            ?: paymentAccounts.firstOrNull()?.id
        var chosenAccId by remember(itemToConfirm) { mutableStateOf(fallbackAccId) }
        val amt = amountInput.toDoubleOrNull()
        val isIncome = itemToConfirm.rule.type == CalendarCashflowType.INCOME

        AlertDialog(
            onDismissRequest = { confirmingItem = null },
            shape = RoundedCornerShape(28.dp),
            title = { Text(stringResource(R.string.cal_confirm_dialog_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = itemToConfirm.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { input ->
                            if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                                amountInput = input
                            }
                        },
                        label = { Text(stringResource(R.string.cal_actual_amount)) },
                        prefix = { Text("HK$ ") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (paymentAccounts.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            paymentAccounts.take(5).forEach { acc ->
                                FilterChip(
                                    selected = chosenAccId == acc.id,
                                    onClick = { chosenAccId = acc.id },
                                    label = { Text(acc.nickname?.ifBlank { acc.name } ?: acc.name, maxLines = 1) }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                CompletePressButton(
                    enabled = amt != null && amt.isFinite() && amt > 0.0 && chosenAccId != null,
                    shapes = AppButtonDefaults.shapes(),
                    onClick = {
                        val finalAmt = amt ?: return@CompletePressButton
                        val accId = chosenAccId ?: return@CompletePressButton
                        VibeHaptics.selection(view)
                        onIntent(
                            FinanceIntent.AddTransaction(
                                amount = if (isIncome) -finalAmt else finalAmt,
                                category = itemToConfirm.rule.category.ifBlank { if (isIncome) "Income" else "Other" },
                                accountId = accId,
                                description = itemToConfirm.title,
                                userEnteredIncome = isIncome,
                            )
                        )
                        CalendarLinkStore.markOccurrenceResolved(
                            occurrenceKey = itemToConfirm.occurrenceKey,
                            ruleId = itemToConfirm.rule.ruleId,
                            status = OccurrenceResolutionStatus.CONFIRMED,
                        )
                        CalendarCashflowNotification.cancel(context, itemToConfirm.occurrenceKey)
                        CalendarCashflowNotification.requestRefresh(context)
                        confirmingItem = null
                    }
                ) { Text(stringResource(R.string.cal_action_confirm_log)) }
            },
            dismissButton = {
                CompletePressTextButton(onClick = { confirmingItem = null }, shapes = AppButtonDefaults.shapes()) {
                    Text(stringResource(R.string.btn_cancel))
                }
            }
        )
    }
}

/**
 * Shown on the Daily screen whenever linked calendar events have finished and await user confirmation.
 * Never auto-deducts or alters balances until the user explicitly taps Confirm.
 */
@Composable
internal fun PendingCalendarCashflowCard(
    dueItems: List<PendingCalendarCashflowItem>,
    accounts: List<AccountEntity>,
    onIntent: (FinanceIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val view = LocalView.current
    var confirmingKey by remember { mutableStateOf<String?>(null) }
    if (dueItems.isEmpty()) return


    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("PendingCalendarCashflowCard"),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val bellMotion = LocalExperience.current.motion
            val bellSwing = remember { Animatable(0f) }
            LaunchedEffect(dueItems.size, bellMotion) {
                if (bellMotion == MotionLevel.FULL) {
                    delay(180L)
                    bellSwing.animateTo(15f, tween(95, easing = FastOutSlowInEasing))
                    bellSwing.animateTo(-11f, tween(115, easing = FastOutSlowInEasing))
                    bellSwing.animateTo(6f, tween(95, easing = FastOutSlowInEasing))
                    bellSwing.animateTo(0f, VibeMotion.fastSpatial())
                } else {
                    bellSwing.snapTo(0f)
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.NotificationsActive,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier
                        .size(20.dp)
                        .graphicsLayer {
                            transformOrigin = TransformOrigin(0.5f, 0.15f)
                            rotationZ = bellSwing.value
                        }
                )
                Text(
                    text = stringResource(R.string.cal_pending_card_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            dueItems.take(3).forEach { item ->
                val isIncome = item.rule.type == CalendarCashflowType.INCOME
                val sign = if (isIncome) "+" else "-"
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$sign${item.rule.currencyCode} ${String.format(Locale.US, "%,.2f", item.rule.expectedAmount)}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isIncome) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                            )
                        }
                        CompletePressOutlinedButton(
                            onClick = {
                                VibeHaptics.lightTick(view)
                                CalendarLinkStore.markOccurrenceResolved(
                                    occurrenceKey = item.occurrenceKey,
                                    ruleId = item.rule.ruleId,
                                    status = OccurrenceResolutionStatus.SKIPPED,
                                )
                                CalendarCashflowNotification.cancel(context, item.occurrenceKey)
                                CalendarCashflowNotification.requestRefresh(context)
                            },
                            shapes = AppButtonDefaults.shapes(),
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                        CompletePressButton(
                            onClick = {
                                VibeHaptics.selection(view)
                                confirmingKey = item.occurrenceKey
                            },
                            shapes = AppButtonDefaults.shapes(),
                        ) {
                            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.cal_action_confirm_log))
                        }
                    }
                }
            }
        }
    }

    dueItems.firstOrNull { it.occurrenceKey == confirmingKey }?.let { item ->
        CalendarConfirmationDialog(item, accounts, onIntent) { confirmingKey = null }
    }
}

@Composable
internal fun CalendarConfirmationDialog(
    itemToConfirm: PendingCalendarCashflowItem,
    accounts: List<AccountEntity>,
    onIntent: (FinanceIntent) -> Unit,
    onDismiss: () -> Unit
) {
    val view = LocalView.current
    val context = LocalContext.current
    val paymentAccounts = remember(accounts) { accounts.filter { it.type != AccountType.INVESTMENT } }
    androidx.compose.runtime.key(itemToConfirm.occurrenceKey) {
        var amountInput by remember(itemToConfirm.occurrenceKey) {
            mutableStateOf(String.format(Locale.US, "%.2f", itemToConfirm.rule.expectedAmount))
        }
        val fallbackAccId = paymentAccounts.firstOrNull { it.id == itemToConfirm.rule.accountId }?.id
            ?: paymentAccounts.firstOrNull()?.id
        var chosenAccId by remember(itemToConfirm.occurrenceKey) { mutableStateOf(fallbackAccId) }
        val amt = amountInput.toDoubleOrNull()
        val isIncome = itemToConfirm.rule.type == CalendarCashflowType.INCOME

        AlertDialog(
            onDismissRequest = { onDismiss() },
            shape = RoundedCornerShape(28.dp),
            title = { Text(stringResource(R.string.cal_confirm_dialog_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = itemToConfirm.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { input ->
                            if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                                amountInput = input
                            }
                        },
                        label = { Text(stringResource(R.string.cal_actual_amount)) },
                        prefix = { Text("HK$ ") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (paymentAccounts.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            paymentAccounts.sortedByDescending { it.id == fallbackAccId }.take(5).forEach { acc ->
                                FilterChip(
                                    selected = chosenAccId == acc.id,
                                    onClick = { chosenAccId = acc.id },
                                    label = { Text(acc.nickname?.ifBlank { acc.name } ?: acc.name, maxLines = 1) }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                CompletePressButton(
                    enabled = amt != null && amt.isFinite() && amt > 0.0 && chosenAccId != null,
                    shapes = AppButtonDefaults.shapes(),
                    onClick = {
                        val finalAmt = amt ?: return@CompletePressButton
                        val accId = chosenAccId ?: return@CompletePressButton
                        VibeHaptics.selection(view)
                        val current = CalendarLinkStore.snapshot.value
                        if (!current.enabled || current.resolutions.any { it.occurrenceKey == itemToConfirm.occurrenceKey } ||
                            itemToConfirm.rule !in current.rules || itemToConfirm.rule.calendarId !in current.selectedCalendarIds) {
                            onDismiss()
                            return@CompletePressButton
                        }
                        onIntent(
                            FinanceIntent.AddTransaction(
                                amount = if (isIncome) -finalAmt else finalAmt,
                                category = itemToConfirm.rule.category.ifBlank { if (isIncome) "Income" else "Other" },
                                accountId = accId,
                                description = itemToConfirm.title,
                                userEnteredIncome = isIncome,
                            )
                        )
                        CalendarLinkStore.markOccurrenceResolved(
                            occurrenceKey = itemToConfirm.occurrenceKey,
                            ruleId = itemToConfirm.rule.ruleId,
                            status = OccurrenceResolutionStatus.CONFIRMED,
                        )
                        CalendarCashflowNotification.cancel(context, itemToConfirm.occurrenceKey)
                        CalendarCashflowNotification.requestRefresh(context)
                        onDismiss()
                    }
                ) { Text(stringResource(R.string.cal_action_confirm_log)) }
            },
            dismissButton = {
                CompletePressTextButton(onClick = { onDismiss() }, shapes = AppButtonDefaults.shapes()) {
                    Text(stringResource(R.string.btn_cancel))
                }
            }
        )
    }
}
