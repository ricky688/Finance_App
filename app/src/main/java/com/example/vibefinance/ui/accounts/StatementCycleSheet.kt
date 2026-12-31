package com.example.vibefinance.ui.accounts

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.vibefinance.R
import com.example.vibefinance.data.entity.AccountEntity
import com.example.vibefinance.data.entity.TransactionEntity
import com.example.vibefinance.theme.VibeMotion
import com.example.vibefinance.ui.components.AppButtonDefaults
import com.example.vibefinance.ui.components.AppModalBottomSheet
import com.example.vibefinance.ui.components.CompletePressButton
import com.example.vibefinance.ui.components.CompletePressFilledTonalButton
import com.example.vibefinance.ui.components.CompletePressTextButton
import com.example.vibefinance.ui.components.postPressIconBounce
import com.example.vibefinance.ui.components.rememberSheetDismissAction
import com.example.vibefinance.ui.preferences.LocalExperience
import com.example.vibefinance.ui.preferences.MotionLevel
import com.example.vibefinance.util.CreditCardCycleCalculator
import com.example.vibefinance.util.CurrencyEngine
import com.example.vibefinance.util.VibeHaptics
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private data class StatementPushUndoState(
    val originalPeriod: Int,
    val previousOffsets: Map<Long, Int?>,
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun StatementCycleSheet(
    account: AccountEntity,
    transactions: List<TransactionEntity>,
    hideAmounts: Boolean,
    onDismiss: () -> Unit,
    onSetOffset: (TransactionEntity, Int?) -> Unit,
    onBatchSetOffsets: (Map<TransactionEntity, Int?>) -> Unit = { updates ->
        updates.forEach { (tx, offset) -> onSetOffset(tx, offset) }
    }
) {
    var period by rememberSaveable(account.id) { mutableIntStateOf(0) }
    var editingId by rememberSaveable(account.id) { mutableStateOf<Long?>(null) }
    var pendingPushSnapshot by remember(account.id) { mutableStateOf<List<TransactionEntity>?>(null) }
    var pushUndoState by remember(account.id) { mutableStateOf<StatementPushUndoState?>(null) }
    val minimalMotion = LocalExperience.current.motion == MotionLevel.MINIMAL
    val now = rememberFinancialNow()
    val zone = ZoneId.systemDefault()
    val calculator = remember(now, zone) { CreditCardCycleCalculator(java.time.Clock.fixed(Instant.ofEpochMilli(now), zone)) }
    val cycle = remember(account, calculator, period) {
        calculator.shiftCycle(account, calculator.currentCycle(account), period)
    }
    val nextCycle = remember(account, calculator, cycle) {
        calculator.shiftCycle(account, cycle, 1)
    }
    val records = remember(account, transactions, cycle, calculator) {
        calculator.transactionsInCycle(account, transactions, cycle).sortedByDescending { it.timestamp }.toList()
    }
    val pushableExpenses = remember(records) {
        records.filter { it.amount > 0.0 && (it.statementCycleOffset ?: 0) < CreditCardCycleCalculator.VALID_OFFSET_RANGE.last }
    }
    val total = remember(records) { records.sumOf { it.amount } }
    val locale = LocalConfiguration.current.locales[0]
    val date = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale) }
    val view = LocalView.current
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val dismiss = rememberSheetDismissAction(sheet)
    val periods = listOf(R.string.statement_cycle_previous, R.string.statement_cycle_current, R.string.statement_cycle_next)

    AppModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.statement_cycle_title), style = MaterialTheme.typography.titleLarge)
            Text(account.nickname?.takeIf { it.isNotBlank() } ?: account.name, style = MaterialTheme.typography.titleMedium)
            com.example.vibefinance.ui.components.ExpressiveConnectedButtonGroup(
                items = periods,
                selectedIndex = (period + 1).coerceIn(0, periods.lastIndex),
                onItemSelected = { index ->
                    val nextPeriod = index - 1
                    if (period != nextPeriod) {
                        VibeHaptics.selection(view)
                        period = nextPeriod
                    }
                },
                compact = true,
                labelProvider = { labelRes -> stringResource(labelRes) },
                modifier = Modifier.fillMaxWidth().testTag("StatementCyclePeriodGroup")
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { VibeHaptics.selection(view); period-- }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.statement_cycle_previous))
                }
                Text(stringResource(R.string.statement_cycle_range, date.format(cycle.start), date.format(cycle.closing)),
                    modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                IconButton(onClick = { VibeHaptics.selection(view); period++ }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.statement_cycle_next))
                }
            }
            Text(if (hideAmounts) "••••" else stringResource(R.string.cycle_spent, total),
                style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.statement_cycle_hint), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            AnimatedVisibility(
                visible = pushUndoState != null,
                enter = if (minimalMotion) EnterTransition.None else fadeIn(VibeMotion.fastEffects()) + expandVertically(VibeMotion.defaultSpatial()),
                exit = if (minimalMotion) ExitTransition.None else fadeOut(VibeMotion.fastEffects()) + shrinkVertically(VibeMotion.fastSpatial()),
            ) {
                val undo = pushUndoState
                if (undo != null) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth().testTag("StatementCyclePushUndoBanner")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.statement_cycle_push_done, undo.previousOffsets.size),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            CompletePressTextButton(
                                onClick = {
                                    VibeHaptics.selection(view)
                                    val liveById = transactions.associateBy { it.id }
                                    val restoreUpdates = buildMap<TransactionEntity, Int?> {
                                        undo.previousOffsets.forEach { (id, prevOffset) ->
                                            liveById[id]?.let { put(it, prevOffset) }
                                        }
                                    }
                                    if (restoreUpdates.isNotEmpty()) {
                                        onBatchSetOffsets(restoreUpdates)
                                    }
                                    period = undo.originalPeriod
                                    pushUndoState = null
                                },
                                shapes = AppButtonDefaults.shapes(),
                                modifier = Modifier.testTag("StatementCyclePushUndoButton")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Undo,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.statement_cycle_push_undo))
                            }
                        }
                    }
                }
            }
            if (pushableExpenses.isNotEmpty()) {
                CompletePressFilledTonalButton(
                    onClick = {
                        VibeHaptics.selection(view)
                        pendingPushSnapshot = pushableExpenses
                    },
                    shapes = AppButtonDefaults.shapes(),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp).testTag("StatementCyclePushAllNextButton")
                ) {
                    Icon(
                        imageVector = Icons.Filled.FastForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp).postPressIconBounce()
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.statement_cycle_push_all_next))
                }
            }
        }
        key(period) {
            LazyColumn(
                Modifier.weight(1f, fill = false).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (records.isEmpty()) item {
                    Text(stringResource(R.string.statement_cycle_empty), Modifier.padding(20.dp))
                }
                itemsIndexed(records, key = { _, tx -> tx.id }) { index, transaction ->
                    val transactionDate = Instant.ofEpochMilli(transaction.timestamp).atZone(zone).toLocalDate()
                    val isSelected = editingId == transaction.id
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()
                    val rowShape = com.example.vibefinance.ui.main.rememberConnectedListRowShape(
                        isFirst = index == 0,
                        isLast = index == records.lastIndex,
                        isSelected = isSelected,
                        isPressed = isPressed
                    )
                    Surface(
                        onClick = {
                            VibeHaptics.selection(view)
                            editingId = transaction.id
                        },
                        interactionSource = interactionSource,
                        shape = rowShape,
                        color = if (isSelected) MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ListItem(
                            colors = ListItemDefaults.colors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
                            headlineContent = { Text(transaction.description.ifBlank { transaction.category }) },
                            supportingContent = {
                                Column {
                                    Text(date.format(transactionDate))
                                    if (transaction.statementCycleOffset != null) {
                                        Text(stringResource(R.string.statement_cycle_adjusted))
                                    }
                                }
                            },
                            trailingContent = {
                                Text(if (hideAmounts) "••••" else CurrencyEngine.formatSignedAmount(transaction.amount),
                                    maxLines = 1, softWrap = false)
                            }
                        )
                    }
                }
            }
        }
        com.example.vibefinance.ui.components.CompletePressTextButton(
            onClick = { dismiss(onDismiss) },
            shapes = com.example.vibefinance.ui.components.AppButtonDefaults.shapes(),
            modifier = Modifier.align(Alignment.End).padding(end = 16.dp)
        ) {
            Text(stringResource(R.string.btn_close))
        }
    }

    pendingPushSnapshot?.let { snapshot ->
        val snapshotTotal = remember(snapshot) { snapshot.sumOf { it.amount } }
        val amountDisplay = if (hideAmounts) "••••" else CurrencyEngine.formatHkd(snapshotTotal)
        AlertDialog(
            onDismissRequest = { pendingPushSnapshot = null },
            title = { Text(stringResource(R.string.statement_cycle_push_confirm_title, snapshot.size)) },
            text = {
                Text(
                    stringResource(
                        R.string.statement_cycle_push_confirm_body,
                        snapshot.size,
                        amountDisplay,
                        date.format(nextCycle.closing)
                    )
                )
            },
            confirmButton = {
                CompletePressButton(
                    onClick = {
                        VibeHaptics.selection(view)
                        val updates = snapshot.associateWith { tx ->
                            ((tx.statementCycleOffset ?: 0) + 1).takeUnless { it == 0 }
                        }
                        pushUndoState = StatementPushUndoState(
                            originalPeriod = period,
                            previousOffsets = snapshot.associate { it.id to it.statementCycleOffset }
                        )
                        pendingPushSnapshot = null
                        onBatchSetOffsets(updates)
                        period += 1
                    },
                    shapes = AppButtonDefaults.shapes(),
                    modifier = Modifier.testTag("StatementCyclePushConfirmButton")
                ) {
                    Text(stringResource(R.string.statement_cycle_push_confirm_action))
                }
            },
            dismissButton = {
                CompletePressTextButton(
                    onClick = { pendingPushSnapshot = null },
                    shapes = AppButtonDefaults.shapes(),
                ) { Text(stringResource(R.string.btn_cancel)) }
            }
        )
    }

    // Freeze the selected record while editing so the storage layer can detect concurrent changes.
    records.firstOrNull { it.id == editingId }?.let { transaction ->
        val expected = remember(transaction.id) { transaction }
        var selected by rememberSaveable(transaction.id) { mutableIntStateOf(expected.statementCycleOffset ?: 0) }
        val naturalCycle = remember(account, calculator, expected) { calculator.cycleForTransaction(account, expected) }
        val offsetOptions = remember(expected.statementCycleOffset) {
            (listOf(-1, 0, 1) + (expected.statementCycleOffset ?: 0)).distinct().sorted()
        }
        AlertDialog(
            onDismissRequest = { editingId = null },
            title = { Text(stringResource(R.string.statement_cycle_adjust)) },
            text = {
                Column(Modifier.selectableGroup()) {
                    for (offset in offsetOptions) {
                        val destination = calculator.shiftCycle(account, naturalCycle, offset)
                        val labelText = when (offset) {
                            0 -> stringResource(R.string.statement_cycle_auto)
                            -1, 1 -> stringResource(periods[offset + 1])
                            else -> if (offset > 0) stringResource(R.string.statement_cycle_offset_plus, offset)
                            else stringResource(R.string.statement_cycle_offset_minus, offset)
                        }
                        Row(
                            Modifier.fillMaxWidth()
                                .selectable(selected == offset, role = Role.RadioButton, onClick = {
                                    VibeHaptics.selection(view)
                                    selected = offset
                                })
                                .heightIn(min = 48.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            RadioButton(selected == offset, onClick = null)
                            Column(Modifier.padding(vertical = 8.dp)) {
                                Text(labelText)
                                Text(stringResource(R.string.statement_cycle_closing, date.format(destination.closing)),
                                    style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                com.example.vibefinance.ui.components.CompletePressTextButton(
                    onClick = {
                        editingId = null
                        onSetOffset(expected, selected.takeUnless { it == 0 })
                    },
                    enabled = selected != (expected.statementCycleOffset ?: 0),
                    shapes = com.example.vibefinance.ui.components.AppButtonDefaults.shapes(),
                ) {
                    Text(stringResource(R.string.btn_save))
                }
            },
            dismissButton = {
                com.example.vibefinance.ui.components.CompletePressTextButton(
                    onClick = { editingId = null },
                    shapes = com.example.vibefinance.ui.components.AppButtonDefaults.shapes(),
                ) { Text(stringResource(R.string.btn_cancel)) }
            }
        )
    }
}
