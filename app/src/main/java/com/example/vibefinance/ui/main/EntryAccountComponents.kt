package com.example.vibefinance.ui.main

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.vibefinance.R
import com.example.vibefinance.data.entity.AccountEntity
import com.example.vibefinance.data.entity.AccountType
import com.example.vibefinance.theme.JetBrainsMonoFontFamily
import com.example.vibefinance.theme.VibeMotion
import com.example.vibefinance.ui.accounts.CardIssuerLogo
import com.example.vibefinance.ui.accounts.accountAccent
import com.example.vibefinance.ui.accounts.getCardThemeColors
import com.example.vibefinance.ui.accounts.isCustomGradientCardTheme
import com.example.vibefinance.ui.accounts.rememberAccountThumbnail
import com.example.vibefinance.ui.common.bouncyClickable
import com.example.vibefinance.ui.common.horizontalFadingEdge
import com.example.vibefinance.ui.preferences.LocalExperience
import com.example.vibefinance.ui.preferences.MotionLevel
import com.example.vibefinance.ui.preferences.PrivacyText as Text
import com.example.vibefinance.util.CurrencyEngine
import com.example.vibefinance.util.VibeHaptics
import java.util.Locale

internal fun accountDisplayTitle(account: AccountEntity): String =
    account.nickname?.takeIf { it.isNotBlank() } ?: account.name

internal fun accountMaskedLast4(account: AccountEntity): String? =
    account.cardLast4?.trim()?.filter { it.isDigit() }?.takeIf { it.isNotEmpty() }?.let { "•••• ${it.takeLast(4)}" }

internal fun accountCompactLast4(account: AccountEntity): String? =
    account.cardLast4?.trim()?.filter { it.isDigit() }?.takeIf { it.isNotEmpty() }?.let { "·${it.takeLast(4)}" }

/**
 * 1.5:1 mini card preview that carries each account's real visual identity
 * (custom card photo, custom theme gradient, issuer logo, semantic accent, or linked app badge)
 * from the Assets tab directly into the Add Expense/Income/Transfer flow.
 */
@Composable
internal fun MiniAccountCardThumbnail(
    account: AccountEntity?,
    modifier: Modifier = Modifier,
    width: Dp = 48.dp,
    height: Dp = 32.dp,
    cornerRadius: Dp = 9.dp,
    showOverlayBadge: Boolean = true,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val customBitmap = rememberAccountThumbnail(account?.cardImageUri)
    val hasCustomTheme = account != null && customBitmap == null && isCustomGradientCardTheme(account.cardTheme)
    val themeColors = remember(account?.cardTheme, isDark) {
        if (hasCustomTheme && account != null) getCardThemeColors(account.cardTheme, isDark) else null
    }
    val accent = account?.let { accountAccent(it.type, it.accentColorKey) }
    val shape = RoundedCornerShape(cornerRadius)
    val rimBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = if (customBitmap != null || hasCustomTheme) 0.45f else 0.18f),
            Color.White.copy(alpha = 0.08f),
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
            Color.White.copy(alpha = if (customBitmap != null || hasCustomTheme) 0.25f else 0.12f),
        )
    )

    Box(modifier = modifier.size(width = width, height = height)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
                .then(
                    when {
                        customBitmap != null -> Modifier.background(MaterialTheme.colorScheme.surface)
                        themeColors != null -> Modifier.background(
                            Brush.linearGradient(listOf(themeColors.first, themeColors.second))
                        )
                        accent != null -> Modifier.background(accent.background)
                        else -> Modifier.background(MaterialTheme.colorScheme.surfaceVariant)
                    }
                )
                .border(BorderStroke(1.dp, rimBrush), shape),
            contentAlignment = Alignment.Center
        ) {
            when {
                customBitmap != null -> {
                    Image(
                        bitmap = customBitmap,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                account != null && !account.cardIssuer.isNullOrBlank() && width >= 40.dp -> {
                    CardIssuerLogo(
                        issuer = account.cardIssuer,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
                else -> {
                    val iconTint = when {
                        themeColors != null -> Color.White.copy(alpha = 0.94f)
                        accent != null -> accent.foreground
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Icon(
                        imageVector = getAccountIcon(account?.type),
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(if (width >= 40.dp) 17.dp else 13.dp)
                    )
                }
            }
        }

        val linkedPkg = account?.linkedAppPackage?.takeIf { it.isNotBlank() && !it.equals("none", ignoreCase = true) }
        if (showOverlayBadge && linkedPkg != null && width >= 40.dp) {
            LinkedAppIconBadge(
                packageName = linkedPkg,
                size = 15.dp,
                shapeRadius = 4.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 3.dp, y = 3.dp)
                    .shadow(2.dp, RoundedCornerShape(4.dp))
            )
        }
    }
}

/**
 * Horizontal quick-pick strip shown directly beneath the selected account card on Expense/Income
 * tabs so users can switch among their top frequent accounts in one tap without opening the sheet.
 */
@Composable
internal fun QuickAccountCarousel(
    accounts: List<AccountEntity>,
    selectedAccountId: Long?,
    isDestination: Boolean = false,
    onSelect: (AccountEntity) -> Unit,
    onOpenAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (accounts.size <= 1) return
    val quickAccounts = remember(accounts) { accounts.take(5) }
    val rowState = rememberLazyListState()
    val hapticView = LocalView.current
    val minimalMotion = LocalExperience.current.motion == MotionLevel.MINIMAL
    val colorSpec = if (minimalMotion) snap<Color>() else VibeMotion.fastEffects()

    LazyRow(
        state = rowState,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .horizontalFadingEdge(rowState, 16.dp)
            .testTag(if (isDestination) "EntryQuickDestinationCarousel" else "EntryQuickAccountCarousel")
    ) {
        items(quickAccounts, key = { "quick_${it.id}" }) { acc ->
            val isSelected = acc.id == selectedAccountId
            val containerColor by animateColorAsState(
                targetValue = if (isSelected) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f)
                },
                animationSpec = colorSpec,
                label = "QuickAccountFill"
            )
            val borderColor by animateColorAsState(
                targetValue = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                },
                animationSpec = colorSpec,
                label = "QuickAccountBorder"
            )
            val shape = RoundedCornerShape(14.dp)
            Surface(
                shape = shape,
                color = containerColor,
                border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(shape)
                    .bouncyClickable(shape = shape) {
                        VibeHaptics.selection(hapticView)
                        onSelect(acc)
                    }
                    .testTag(if (isDestination) "EntryQuickDestination_${acc.id}" else "EntryQuickAccount_${acc.id}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MiniAccountCardThumbnail(
                        account = acc,
                        width = 28.dp,
                        height = 19.dp,
                        cornerRadius = 5.dp,
                        showOverlayBadge = false,
                    )
                    Text(
                        text = accountDisplayTitle(acc),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 112.dp)
                    )
                    accountCompactLast4(acc)?.let { last4 ->
                        Text(
                            text = last4,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1
                        )
                    }
                }
            }
        }
        if (accounts.size > quickAccounts.size) {
            item(key = "quick_all_btn") {
                val shape = RoundedCornerShape(14.dp)
                Surface(
                    shape = shape,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(shape)
                        .bouncyClickable(shape = shape) {
                            VibeHaptics.lightTick(hapticView)
                            onOpenAll()
                        }
                        .testTag(if (isDestination) "EntryQuickDestinationAll" else "EntryQuickAccountAll")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ViewList,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.entry_account_quick_all, accounts.size),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * Connected directional divider + spring-rotating Swap button between Transfer source and destination cards.
 */
@Composable
internal fun TransferAccountSwapDivider(
    canSwap: Boolean,
    swapCount: Int,
    onSwap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hapticView = LocalView.current
    val minimalMotion = LocalExperience.current.motion == MotionLevel.MINIMAL
    val rotation by animateFloatAsState(
        targetValue = swapCount * 180f,
        animationSpec = if (minimalMotion) snap() else VibeMotion.defaultSpatial(),
        label = "TransferSwapRotation"
    )
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        )
        Surface(
            shape = CircleShape,
            color = if (canSwap) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            },
            border = BorderStroke(
                1.dp,
                if (canSwap) MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            ),
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .bouncyClickable(enabled = canSwap, shape = CircleShape) {
                    VibeHaptics.selection(hapticView)
                    onSwap()
                }
                .testTag("EntryTransferSwapButton")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.SwapVert,
                    contentDescription = stringResource(R.string.transfer_swap_accounts),
                    tint = if (canSwap) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                    },
                    modifier = Modifier
                        .size(20.dp)
                        .graphicsLayer { rotationZ = rotation }
                )
            }
        }
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        )
    }
}

internal data class AccountPickerGroup(
    val key: String,
    val type: AccountType?, // null denotes Frequent section
    val accounts: List<AccountEntity>,
)

/**
 * Partitions accounts into a top Frequent group (only when unfiltered and multiple groups exist)
 * followed by type-grouped sections ordered for the active transaction mode.
 * Every account appears strictly once so test tags and keys remain unique.
 */
internal fun buildGroupedAccountSections(
    accounts: List<AccountEntity>,
    accountFrequency: Map<Long, Int>,
    selectedFilterType: AccountType?,
    searchQuery: String,
    mode: TransactionMode,
): List<AccountPickerGroup> {
    val trimmed = searchQuery.trim().lowercase(Locale.ROOT)
    val filtered = accounts.filter { acc ->
        val matchesType = selectedFilterType == null || acc.type == selectedFilterType
        if (!matchesType) return@filter false
        if (trimmed.isEmpty()) return@filter true
        acc.name.lowercase(Locale.ROOT).contains(trimmed) ||
            (acc.nickname?.lowercase(Locale.ROOT)?.contains(trimmed) == true) ||
            (acc.cardLast4?.contains(trimmed) == true) ||
            (acc.cardIssuer?.lowercase(Locale.ROOT)?.contains(trimmed) == true)
    }
    if (filtered.isEmpty()) return emptyList()

    val typeOrder = when (mode) {
        TransactionMode.EXPENSE -> listOf(AccountType.CC, AccountType.DEBIT, AccountType.CASH, AccountType.BANK, AccountType.INVESTMENT)
        TransactionMode.INCOME, TransactionMode.TRANSFER -> listOf(AccountType.BANK, AccountType.CASH, AccountType.DEBIT, AccountType.CC, AccountType.INVESTMENT)
    }

    if (selectedFilterType != null || trimmed.isNotEmpty()) {
        return typeOrder.mapNotNull { t ->
            val items = filtered.filter { it.type == t }
            if (items.isEmpty()) null else AccountPickerGroup("type_${t.name}", t, items)
        }
    }

    val frequent = filtered
        .filter { (accountFrequency[it.id] ?: 0) > 0 }
        .sortedByDescending { accountFrequency[it.id] ?: 0 }
        .take(3)
    val useFrequentGroup = frequent.isNotEmpty() && frequent.size < filtered.size
    val frequentIds = if (useFrequentGroup) frequent.map { it.id }.toSet() else emptySet()

    return buildList {
        if (useFrequentGroup) {
            add(AccountPickerGroup("frequent", null, frequent))
        }
        typeOrder.forEach { t ->
            val items = filtered.filter { it.type == t && it.id !in frequentIds }
            if (items.isNotEmpty()) {
                add(AccountPickerGroup("type_${t.name}", t, items))
            }
        }
    }
}

@Composable
internal fun AccountPickerGroupedRow(
    account: AccountEntity,
    isSelected: Boolean,
    isFirst: Boolean,
    isLast: Boolean,
    isPickingDestination: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val shape = rememberGroupedListRowShape(
        isFirst = isFirst,
        isLast = isLast,
        isSelected = isSelected,
        isPressed = isPressed,
    )
    val minimalMotion = LocalExperience.current.motion == MotionLevel.MINIMAL
    val colorSpec = if (minimalMotion) snap<Color>() else VibeMotion.fastEffects()
    val containerColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = colorSpec,
        label = "PickerRowContainer"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
        },
        animationSpec = colorSpec,
        label = "PickerRowBorder"
    )
    val displayTitle = accountDisplayTitle(account)
    val last4 = accountMaskedLast4(account)
    val formattedBal = CurrencyEngine.formatSignedCompact(account.balance, prefix = "HK$")
    val balanceColor = when {
        account.type == AccountType.CC && account.balance > 0.0 -> MaterialTheme.colorScheme.error
        isSelected -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurface
    }
    val secondaryMeta = buildString {
        if (last4 != null) {
            append(last4)
            append(" · ")
        }
        append(accountTypeLabel(account.type))
        val nick = account.nickname?.takeIf { it.isNotBlank() }
        if (nick != null && !nick.equals(account.name, ignoreCase = true)) {
            append(" · ")
            append(account.name)
        }
    }

    Surface(
        shape = shape,
        color = containerColor,
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = onClick
            )
            .testTag(if (isPickingDestination) "EntryDestination_row_${account.id}" else "EntryAccount_row_${account.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MiniAccountCardThumbnail(account = account, width = 44.dp, height = 30.dp, cornerRadius = 8.dp)

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = secondaryMeta,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = if (last4 != null) JetBrainsMonoFontFamily else MaterialTheme.typography.labelSmall.fontFamily
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = formattedBal,
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                        fontWeight = FontWeight.Bold,
                        color = balanceColor,
                        maxLines = 1,
                        softWrap = false
                    )
                    if (isSelected) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                }
                val creditAvail = if (account.type == AccountType.CC && account.creditLimit != null && account.creditLimit > 0.0) {
                    (account.creditLimit - account.balance).coerceAtLeast(0.0)
                } else null
                Text(
                    text = if (creditAvail != null) {
                        stringResource(R.string.entry_account_credit_left, CurrencyEngine.formatSignedCompact(creditAvail, prefix = "HK$"))
                    } else if (account.type == AccountType.CC) {
                        stringResource(R.string.ui_recurring_account_owing, "").trim()
                    } else {
                        stringResource(R.string.ui_recurring_account_balance, "").trim()
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
internal fun GroupedAccountPickerList(
    selectableAccounts: List<AccountEntity>,
    accountFrequency: Map<Long, Int>,
    selectedAccountId: Long?,
    selectedFilterType: AccountType?,
    isPickingDestination: Boolean,
    transactionMode: TransactionMode,
    onSelect: (AccountEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    var searchQuery by remember { mutableStateOf("") }
    val showSearch = selectableAccounts.size >= 6
    val sections = remember(selectableAccounts, accountFrequency, selectedFilterType, searchQuery, transactionMode) {
        buildGroupedAccountSections(
            accounts = selectableAccounts,
            accountFrequency = accountFrequency,
            selectedFilterType = selectedFilterType,
            searchQuery = searchQuery,
            mode = transactionMode,
        )
    }

    Column(modifier = modifier.fillMaxWidth()) {
        if (showSearch) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .heightIn(min = 42.dp)
                    .testTag("AccountPickerSearchField")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = stringResource(R.string.entry_account_search_placeholder),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .clickable { searchQuery = "" }
                        )
                    }
                }
            }
        }

        if (sections.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.entry_account_no_match),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            return@Column
        }

        val showSectionHeaders = sections.size > 1
        val listState = rememberLazyListState()
        AccountPickerScrollEdges(listState, Modifier.fillMaxWidth().heightIn(max = 440.dp)) { source ->
            LazyColumn(
                state = listState,
                modifier = source.fillMaxWidth().testTag("AccountPickerGrid"),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                sections.forEachIndexed { sectionIndex, group ->
                    if (showSectionHeaders) {
                        item(key = "hdr_${group.key}") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        top = if (sectionIndex == 0) 2.dp else 10.dp,
                                        bottom = 4.dp,
                                        start = 4.dp,
                                        end = 4.dp
                                    ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (group.type != null) {
                                    Icon(
                                        imageVector = getAccountIcon(group.type),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Text(
                                    text = if (group.type == null) {
                                        stringResource(R.string.entry_account_frequent_group)
                                    } else {
                                        accountTypeLabel(group.type)
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${group.accounts.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                )
                            }
                        }
                    }
                    itemsIndexed(
                        items = group.accounts,
                        key = { _, acc -> "acc_${acc.id}" }
                    ) { idx, acc ->
                        AccountPickerGroupedRow(
                            account = acc,
                            isSelected = acc.id == selectedAccountId,
                            isFirst = idx == 0,
                            isLast = idx == group.accounts.lastIndex,
                            isPickingDestination = isPickingDestination,
                            onClick = { onSelect(acc) }
                        )
                    }
                }
            }
        }
    }
}
