package com.example.vibefinance.wear

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.*
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import androidx.wear.compose.material3.onehandedgesture.OneHandedGestureAction
import androidx.wear.compose.material3.onehandedgesture.OneHandedGesturePriority
import androidx.wear.compose.material3.onehandedgesture.oneHandedGesture
import androidx.wear.compose.material3.onehandedgesture.rememberOneHandedGestureConfiguration
import com.example.vibefinance.wear.contract.*
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

private enum class QuickAddStep { CATEGORY, AMOUNT, CONFIRM }

private sealed interface QuickAddDialogState {
    data object None : QuickAddDialogState
    data class Success(val text: String) : QuickAddDialogState
    data class Failure(val text: String) : QuickAddDialogState
}

@Composable
internal fun WearQuickAddScreen(
    categories: List<String>,
    accounts: List<WearAccountOption>,
    fullMotion: Boolean = true,
    onSendCommand: suspend (WearCommand) -> WearCommandResult?,
    onEnqueueOffline: (WearCommand) -> Unit,
    onClose: () -> Unit
) {
    val safeCategories = categories.ifEmpty {
        listOf("Food & Drink", "Transport", "Groceries", "Shopping", "Entertainment", "Utilities", "Other")
    }
    var step by remember { mutableStateOf(QuickAddStep.CATEGORY) }
    var selectedCategory by remember { mutableStateOf(safeCategories.first()) }
    var amountInput by remember { mutableStateOf("") }
    var selectedAccountIndex by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var dialogState by remember { mutableStateOf<QuickAddDialogState>(QuickAddDialogState.None) }

    val scope = rememberCoroutineScope()
    val doneStr = stringResource(R.string.pending_done)
    val queuedStr = stringResource(R.string.quick_add_queued)
    val failedStr = stringResource(R.string.pending_failed)
    val saveLabel = stringResource(R.string.quick_add_save)
    val waitingStr = stringResource(R.string.pending_waiting_phone)

    val parsedAmount = amountInput.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 }
    val selectedAccount = accounts.getOrNull(selectedAccountIndex.coerceIn(0, (accounts.size - 1).coerceAtLeast(0)))

    val saveExpense: () -> Unit = {
        val amt = parsedAmount
        val acc = selectedAccount
        if (amt != null && acc != null && !busy) {
            val cmd = WearCommand(
                requestId = UUID.randomUUID().toString(),
                issuedAt = System.currentTimeMillis(),
                action = WearCommandAction.QUICK_ADD_EXPENSE,
                accountId = acc.id,
                category = selectedCategory,
                amount = amt,
                note = selectedCategory
            )
            scope.launch {
                busy = true
                val res = onSendCommand(cmd)
                busy = false
                dialogState = when (res?.status) {
                    WearCommandStatus.SUCCESS, WearCommandStatus.ALREADY_HANDLED -> QuickAddDialogState.Success(doneStr)
                    null -> {
                        onEnqueueOffline(cmd)
                        QuickAddDialogState.Failure(queuedStr)
                    }
                    else -> QuickAddDialogState.Failure(res.message.ifBlank { failedStr })
                }
            }
        }
    }

    val spatialInt = MaterialTheme.motionScheme.defaultSpatialSpec<androidx.compose.ui.unit.IntOffset>()
    val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    AnimatedContent(
        targetState = step,
        transitionSpec = {
            val forward = targetState.ordinal >= initialState.ordinal
            if (fullMotion) {
                (slideInHorizontally(spatialInt) { if (forward) it / 3 else -it / 3 } + fadeIn(effects))
                    .togetherWith(slideOutHorizontally(spatialInt) { if (forward) -it / 3 else it / 3 } + fadeOut(effects))
            } else {
                fadeIn(snap()).togetherWith(fadeOut(snap()))
            }
        },
        label = "quick add step"
    ) { current ->
        when (current) {
            QuickAddStep.CATEGORY -> QuickAddCategoryStep(
                categories = safeCategories,
                fullMotion = fullMotion,
                onSelect = { cat ->
                    selectedCategory = cat
                    step = QuickAddStep.AMOUNT
                }
            )
            QuickAddStep.AMOUNT -> QuickAddAmountStep(
                category = selectedCategory,
                amountInput = amountInput,
                parsedAmount = parsedAmount,
                onAmountChange = { amountInput = it },
                onPresetSelected = { preset ->
                    amountInput = preset
                    step = QuickAddStep.CONFIRM
                },
                onNext = { step = QuickAddStep.CONFIRM }
            )
            QuickAddStep.CONFIRM -> QuickAddConfirmStep(
                category = selectedCategory,
                parsedAmount = parsedAmount,
                accounts = accounts,
                selectedAccount = selectedAccount,
                busy = busy,
                fullMotion = fullMotion,
                saveLabel = saveLabel,
                waitingStr = waitingStr,
                onCycleAccount = {
                    if (accounts.size > 1) {
                        selectedAccountIndex = (selectedAccountIndex + 1) % accounts.size
                    }
                },
                onSave = saveExpense
            )
        }
    }

    val curvedStyle = ConfirmationDialogDefaults.curvedTextStyle
    when (val dlg = dialogState) {
        is QuickAddDialogState.Success -> SuccessConfirmationDialog(
            visible = true,
            onDismissRequest = {
                dialogState = QuickAddDialogState.None
                onClose()
            },
            curvedText = { confirmationDialogCurvedText(dlg.text, curvedStyle) }
        )
        is QuickAddDialogState.Failure -> FailureConfirmationDialog(
            visible = true,
            onDismissRequest = { dialogState = QuickAddDialogState.None },
            curvedText = { confirmationDialogCurvedText(dlg.text, curvedStyle) }
        )
        QuickAddDialogState.None -> Unit
    }
}

@Composable
private fun QuickAddCategoryStep(
    categories: List<String>,
    fullMotion: Boolean,
    onSelect: (String) -> Unit
) {
    val listState = rememberTransformingLazyColumnState()
    val transformation = rememberTransformationSpec()
    val haptic = LocalHapticFeedback.current
    ScreenScaffold(
        scrollState = listState,
        scrollIndicator = { ScrollIndicator(listState) }
    ) { padding ->
        TransformingLazyColumn(
            state = listState,
            contentPadding = padding,
            modifier = Modifier.fillMaxSize().testTag("QuickCategoryList")
        ) {
            item {
                ListHeader(
                    modifier = Modifier.then(if (fullMotion) Modifier.transformedHeight(this, transformation) else Modifier),
                    transformation = if (fullMotion) SurfaceTransformation(transformation) else null
                ) {
                    Text(stringResource(R.string.quick_add_category_title))
                }
            }
            items(categories.size) { i ->
                val cat = categories[i]
                FilledTonalButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(cat)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("QuickCat_$i")
                        .then(if (fullMotion) Modifier.transformedHeight(this, transformation) else Modifier),
                    transformation = if (fullMotion) SurfaceTransformation(transformation) else null
                ) {
                    Text(
                        cat,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickAddAmountStep(
    category: String,
    amountInput: String,
    parsedAmount: Double?,
    onAmountChange: (String) -> Unit,
    onPresetSelected: (String) -> Unit,
    onNext: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val displayText = if (amountInput.isBlank()) "HK$ 0" else "HK$ $amountInput"

    fun appendChar(c: Char) {
        if (c == '.' && (amountInput.contains('.') || amountInput.isEmpty())) return
        val parts = amountInput.split('.')
        if (parts.size == 2 && parts[1].length >= 2) return
        if (amountInput.length >= 9) return
        onAmountChange(amountInput + c)
    }

    ScreenScaffold { padding ->
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp)
                    .padding(top = padding.calculateTopPadding().coerceAtLeast(10.dp), bottom = 38.dp)
                    .testTag("QuickAmountPad"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = category,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                FullAmount(
                    amount = displayText,
                    tag = "QuickAmountDisplay",
                    baseStyle = MaterialTheme.typography.numeralMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                ButtonGroup(modifier = Modifier.fillMaxWidth().height(28.dp)) {
                    listOf("20", "50", "100").forEach { preset ->
                        val interaction = remember { MutableInteractionSource() }
                        FilledTonalButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onPresetSelected(preset)
                            },
                            interactionSource = interaction,
                            contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .minWidth(32.dp)
                                .animateWidth(interaction)
                                .testTag("Preset_$preset")
                        ) {
                            Text("$$preset", style = MaterialTheme.typography.labelSmall, maxLines = 1, textAlign = TextAlign.Center)
                        }
                    }
                }
                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf(".", "0", "⌫")
                )
                Column(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    rows.forEach { rowKeys ->
                        Row(
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            rowKeys.forEach { key ->
                                CompactButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (key == "⌫") {
                                            if (amountInput.isNotEmpty()) onAmountChange(amountInput.dropLast(1))
                                        } else {
                                            appendChar(key[0])
                                        }
                                    },
                                    contentPadding = PaddingValues(0.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .testTag("Key_$key")
                                ) {
                                    Text(key, style = MaterialTheme.typography.labelMedium, maxLines = 1, textAlign = TextAlign.Center)
                                }
                            }
                        }
                    }
                }
            }
            EdgeButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onNext()
                },
                enabled = parsedAmount != null,
                modifier = Modifier.align(Alignment.BottomCenter).testTag("QuickAmountNext")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(stringResource(R.string.quick_add_next), maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun QuickAddConfirmStep(
    category: String,
    parsedAmount: Double?,
    accounts: List<WearAccountOption>,
    selectedAccount: WearAccountOption?,
    busy: Boolean,
    fullMotion: Boolean,
    saveLabel: String,
    waitingStr: String,
    onCycleAccount: () -> Unit,
    onSave: () -> Unit
) {
    val listState = rememberTransformingLazyColumnState()
    val transformation = rememberTransformationSpec()
    val haptic = LocalHapticFeedback.current
    val formattedAmount = String.format(Locale.US, "HK$ %,.2f", parsedAmount ?: 0.0)
    val pinchConfig = rememberOneHandedGestureConfiguration(
        action = OneHandedGestureAction.Primary,
        priority = OneHandedGesturePriority.Clickable
    )
    ScreenScaffold(
        scrollState = listState,
        scrollIndicator = { ScrollIndicator(listState) },
        edgeButton = {
            EdgeButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    onSave()
                },
                enabled = !busy && parsedAmount != null && selectedAccount != null,
                modifier = Modifier
                    .testTag("QuickSaveBtn")
                    .then(
                        if (!busy && parsedAmount != null && selectedAccount != null) {
                            Modifier.oneHandedGesture(
                                gestureConfiguration = pinchConfig,
                                onGestureLabel = saveLabel,
                                onGesture = onSave
                            )
                        } else Modifier
                    )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(if (busy) waitingStr else saveLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    ) { padding ->
        TransformingLazyColumn(
            state = listState,
            contentPadding = padding,
            modifier = Modifier.fillMaxSize().testTag("QuickConfirmList")
        ) {
            item { ListHeader { Text(stringResource(R.string.quick_add_confirm_title)) } }
            item {
                TitleCard(
                    onClick = {},
                    enabled = false,
                    title = { Text(category, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (fullMotion) Modifier.transformedHeight(this, transformation) else Modifier),
                    transformation = if (fullMotion) SurfaceTransformation(transformation) else null
                ) {
                    Spacer(Modifier.height(4.dp))
                    FullAmount(
                        amount = formattedAmount,
                        tag = "QuickConfirmAmount",
                        baseStyle = MaterialTheme.typography.numeralMedium
                    )
                }
            }
            if (selectedAccount != null) {
                item {
                    FilledTonalButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCycleAccount()
                        },
                        enabled = !busy && accounts.size > 1,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("QuickAccountCycle")
                            .then(if (fullMotion) Modifier.transformedHeight(this, transformation) else Modifier),
                        transformation = if (fullMotion) SurfaceTransformation(transformation) else null
                    ) {
                        Text(
                            text = stringResource(R.string.pending_account_label, selectedAccount.name),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}
