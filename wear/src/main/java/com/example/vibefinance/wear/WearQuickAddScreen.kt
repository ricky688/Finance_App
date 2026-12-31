package com.example.vibefinance.wear

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.rotary.onRotaryScrollEvent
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
import androidx.wear.compose.material3.onehandedgesture.OneHandedGestureClickIndicator
import androidx.wear.compose.material3.onehandedgesture.OneHandedGestureClickIndicatorState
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
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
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
                onNext = { step = QuickAddStep.CONFIRM }
            )
            QuickAddStep.CONFIRM -> QuickAddConfirmStep(
                category = selectedCategory,
                parsedAmount = parsedAmount,
                accounts = accounts,
                selectedAccountIndex = selectedAccountIndex,
                selectedAccount = selectedAccount,
                busy = busy,
                fullMotion = fullMotion,
                saveLabel = saveLabel,
                waitingStr = waitingStr,
                onSelectAccount = { idx ->
                    selectedAccountIndex = idx.coerceIn(0, (accounts.size - 1).coerceAtLeast(0))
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

private fun wearCategoryIcon(category: String): ImageVector {
    val norm = category.trim().lowercase(Locale.ROOT)
    return when {
        "food" in norm || "drink" in norm || "coffee" in norm || "餐飲" in norm || "美食" in norm -> Icons.Filled.Favorite
        "transport" in norm || "transit" in norm || "travel" in norm || "交通" in norm -> Icons.Filled.Place
        "grocer" in norm || "shop" in norm || "購物" in norm || "超市" in norm -> Icons.Filled.ShoppingCart
        "home" in norm || "hous" in norm || "rent" in norm || "住" in norm -> Icons.Filled.Home
        "utilit" in norm || "bill" in norm || "水電" in norm || "工具" in norm -> Icons.Filled.Build
        "entertain" in norm || "game" in norm || "movie" in norm || "娛樂" in norm -> Icons.Filled.Star
        "sub" in norm || "recurring" in norm || "訂閱" in norm -> Icons.Filled.DateRange
        else -> Icons.Filled.Info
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
                    icon = {
                        Icon(
                            imageVector = wearCategoryIcon(cat),
                            contentDescription = null,
                            modifier = Modifier.size(ButtonDefaults.IconSize)
                        )
                    },
                    label = {
                        Text(
                            cat,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("QuickCat_$i")
                        .then(if (fullMotion) Modifier.transformedHeight(this, transformation) else Modifier),
                    transformation = if (fullMotion) SurfaceTransformation(transformation) else null
                )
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
    onNext: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val focusRequester = remember { FocusRequester() }
    var rotaryAccum by remember { mutableFloatStateOf(0f) }
    val displayText = if (amountInput.isBlank()) "HK$ 0" else "HK$ $amountInput"

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    fun appendChar(c: Char) {
        if (c == '.' && (amountInput.contains('.') || amountInput.isEmpty())) return
        val parts = amountInput.split('.')
        if (parts.size == 2 && parts[1].length >= 2) return
        if (amountInput.length >= 9) return
        onAmountChange(amountInput + c)
    }

    fun stepByRotary(deltaSteps: Int) {
        if (deltaSteps == 0) return
        val current = amountInput.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0
        val next = (current + deltaSteps * 10.0).coerceIn(0.0, 999_999.0)
        val formatted = if (next <= 0.0) "" else if (next % 1.0 == 0.0) next.toLong().toString()
            else String.format(Locale.US, "%.2f", next)
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onAmountChange(formatted)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .onRotaryScrollEvent { event ->
                rotaryAccum += event.verticalScrollPixels
                val threshold = 48f
                val steps = (rotaryAccum / threshold).toInt()
                if (steps != 0) {
                    rotaryAccum -= steps * threshold
                    stepByRotary(steps)
                }
                true
            }
            .focusRequester(focusRequester)
            .focusable()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp)
                .padding(top = 12.dp, bottom = 46.dp)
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
                baseStyle = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary
            )
            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf(".", "0", "⌫")
            )
            Column(
                modifier = Modifier.fillMaxWidth().weight(1f).padding(top = 2.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                rows.forEach { rowKeys ->
                    Row(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        rowKeys.forEach { key ->
                            val isBackspace = key == "⌫"
                            val keyShape = RoundedCornerShape(12.dp)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(keyShape)
                                    .background(
                                        if (isBackspace) MaterialTheme.colorScheme.secondaryContainer
                                        else MaterialTheme.colorScheme.surfaceContainerHigh
                                    )
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (isBackspace) {
                                            if (amountInput.isNotEmpty()) onAmountChange(amountInput.dropLast(1))
                                        } else {
                                            appendChar(key[0])
                                        }
                                    }
                                    .testTag("Key_$key"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = key,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isBackspace) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    textAlign = TextAlign.Center
                                )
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
            buttonSize = EdgeButtonSize.ExtraSmall,
            enabled = parsedAmount != null,
            modifier = Modifier.align(Alignment.BottomCenter).testTag("QuickAmountNext")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                Text(stringResource(R.string.quick_add_next), style = MaterialTheme.typography.labelSmall, maxLines = 1)
            }
        }
    }
}

@Composable
private fun QuickAddConfirmStep(
    category: String,
    parsedAmount: Double?,
    accounts: List<WearAccountOption>,
    selectedAccountIndex: Int,
    selectedAccount: WearAccountOption?,
    busy: Boolean,
    fullMotion: Boolean,
    saveLabel: String,
    waitingStr: String,
    onSelectAccount: (Int) -> Unit,
    onSave: () -> Unit
) {
    val listState = rememberTransformingLazyColumnState()
    val transformation = rememberTransformationSpec()
    val haptic = LocalHapticFeedback.current
    val saveInteraction = remember { MutableInteractionSource() }
    val saveIndicatorState = remember { OneHandedGestureClickIndicatorState() }
    val saveScope = rememberCoroutineScope()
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
                interactionSource = saveInteraction,
                enabled = !busy && parsedAmount != null && selectedAccount != null,
                modifier = Modifier
                    .testTag("QuickSaveBtn")
                    .then(
                        if (!busy && parsedAmount != null && selectedAccount != null) {
                            Modifier.oneHandedGesture(
                                gestureConfiguration = pinchConfig,
                                interactionSource = saveInteraction,
                                onGestureLabel = saveLabel,
                                onGestureAvailable = {
                                    saveScope.launch { saveIndicatorState.showIndicator() }
                                },
                                onGesture = onSave
                            )
                        } else Modifier
                    )
            ) {
                OneHandedGestureClickIndicator(pinchConfig, saveIndicatorState) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(if (busy) waitingStr else saveLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    ) { padding ->
        TransformingLazyColumn(
            state = listState,
            contentPadding = padding,
            modifier = Modifier.fillMaxSize().selectableGroup().testTag("QuickConfirmList")
        ) {
            item { ListHeader { Text(stringResource(R.string.quick_add_confirm_title)) } }
            item {
                TitleCard(
                    onClick = {},
                    enabled = false,
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(wearCategoryIcon(category), contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(category, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    },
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
            if (accounts.isNotEmpty()) {
                items(accounts.size) { idx ->
                    val acc = accounts[idx]
                    val isSelected = idx == selectedAccountIndex.coerceIn(0, accounts.lastIndex)
                    val tag = if (idx == 0) "QuickAccountCycle" else "QuickAccount_$idx"
                    RadioButton(
                        selected = isSelected,
                        onSelect = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectAccount(idx)
                        },
                        enabled = !busy,
                        label = {
                            Text(
                                text = acc.name,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        secondaryLabel = acc.maskedLast4.takeIf { it.isNotBlank() }?.let { last4 ->
                            {
                                Text(
                                    text = "•••• $last4",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(tag)
                            .then(if (fullMotion) Modifier.transformedHeight(this, transformation) else Modifier),
                        transformation = if (fullMotion) SurfaceTransformation(transformation) else null
                    )
                }
            }
        }
    }
}
