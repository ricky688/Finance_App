@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.example.vibefinance.ui.accounts

import com.example.vibefinance.ui.common.motionItem
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.horizontalScroll
import com.example.vibefinance.ui.components.AppButtonDefaults

import com.example.vibefinance.ui.common.ContentEntranceViewport
import com.example.vibefinance.ui.common.EntranceEffect
import com.example.vibefinance.ui.common.LocalTabContentEntranceState
import com.example.vibefinance.ui.common.PageContentEntrance
import com.example.vibefinance.ui.common.horizontalFadingEdge

import com.example.vibefinance.ui.components.CompletePressButton
import com.example.vibefinance.ui.components.CompletePressFilledTonalButton
import com.example.vibefinance.ui.components.CompletePressTextButton
import com.example.vibefinance.ui.components.CompletePressToggleButton
import com.example.vibefinance.ui.components.LocalPostPressIconBounce
import com.example.vibefinance.ui.components.SemanticIconKind
import com.example.vibefinance.ui.components.SemanticMsIcon
import com.example.vibefinance.ui.motion.ExpressiveSharedTransitionRoot
import com.example.vibefinance.ui.motion.LocalIsSharedTargetPage
import com.example.vibefinance.ui.motion.LocalSharedContentScope
import com.example.vibefinance.ui.motion.sharedTransitionBounds
import com.example.vibefinance.ui.motion.sharedTransitionElement
import androidx.compose.animation.BoundsTransform
import androidx.compose.material3.CircularProgressIndicator

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.snap
import com.example.vibefinance.theme.MotionTokens
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import com.example.vibefinance.util.rememberVibeHapticFeedback
import androidx.compose.ui.platform.LocalConfiguration
import com.example.vibefinance.R
import com.example.vibefinance.ui.common.bouncyClickable
import com.example.vibefinance.ui.common.pressBounce
import android.widget.Toast
import android.content.Context
import android.graphics.Bitmap
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Search
import com.example.vibefinance.util.LocalAppManager
import com.example.vibefinance.theme.LocalIsDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.tween
import androidx.compose.material3.Surface
import androidx.compose.material3.minimumInteractiveComponentSize

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.WarningAmber
import com.example.vibefinance.ui.preferences.redactAmounts
import com.example.vibefinance.util.CreditCardCycleCalculator
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.ViewStream
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Crop
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.FilledTonalButton
import com.example.vibefinance.ui.home.DailyBentoCardWrapper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.OutlinedTextField
import com.example.vibefinance.ui.preferences.PrivacyText as Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.ui.semantics.role
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.WavyProgressIndicatorDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.material3.nonInteractiveScrollbar
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.TransformOrigin
import com.example.vibefinance.theme.VibeMotion
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import com.example.vibefinance.ui.preferences.LocalExperience
import com.example.vibefinance.ui.preferences.MotionLevel
import com.example.vibefinance.util.InstalledAppInfo
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.drawBehind
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import com.example.vibefinance.ui.components.RollingNumberText
import com.example.vibefinance.ui.components.rememberConnectedButtonColorMotion
import com.example.vibefinance.ui.components.ConnectedButtonRipple
import com.example.vibefinance.ui.components.GlassmorphicCard
import com.example.vibefinance.theme.JetBrainsMonoFontFamily
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.platform.LocalContext
import com.example.vibefinance.data.entity.AccountEntity
import com.example.vibefinance.data.entity.AccountType
import com.example.vibefinance.ui.FinanceIntent

import com.example.vibefinance.ui.FinanceUiState
import com.example.vibefinance.ui.components.MoneySeparationChart
import com.example.vibefinance.ui.components.InteractiveDonutChart
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale

fun isCustomGradientCardTheme(themeName: String?): Boolean =
    !themeName.isNullOrBlank() && !themeName.equals("default", ignoreCase = true)

fun getCardThemeColors(themeName: String?, isDark: Boolean): Pair<Color, Color> =
    when (themeName?.lowercase(Locale.US)) {
        "ocean", "ocean breeze" -> Color(0xFF0D47A1) to Color(0xFF1976D2)
        "emerald", "emerald forest" -> Color(0xFF1B5E20) to Color(0xFF388E3C)
        "sunset", "sunset glow" -> Color(0xFFE65100) to Color(0xFFF57C00)
        "purple", "purple neon" -> Color(0xFF4A148C) to Color(0xFF7B1FA2)
        "rose" -> Color(0xFF880E4F) to Color(0xFFC2185B)
        "crimson" -> Color(0xFFB71C1C) to Color(0xFFD32F2F)
        "obsidian", "dark", "dark stealth" -> Color(0xFF161B22) to Color(0xFF242C37)
        else -> Color(0xFF161B22) to Color(0xFF242C37)
    }

fun getCardGradient(themeName: String?, isDark: Boolean): Brush {
    val (c1, c2) = getCardThemeColors(themeName, isDark)
    return Brush.verticalGradient(listOf(c1, c2))
}

enum class AssetFilter {
    ALL,
    CASH_BANK,
    DEBIT_CARDS,
    CREDIT_CARDS
}

private fun AccountEntity.displayName(): String = nickname?.trim()?.takeIf { it.isNotEmpty() } ?: name

private fun AccountEntity.realLastFour(): String? =
    cardLast4?.takeIf { it.length == 4 && it.all { digit -> digit in '0'..'9' } }

fun AccountEntity.watermarkText(): String {
    val cleanName = nickname?.trim()?.takeIf { it.isNotEmpty() } ?: name.trim()
    val tokens = cleanName.split(Regex("[\\s_\\-/]+")).filter { it.isNotBlank() }
    val firstToken = tokens.firstOrNull().orEmpty()
    return if (firstToken.length in 2..10 && firstToken.any { it.isLetter() }) {
        firstToken.uppercase(Locale.US)
    } else if (cleanName.length in 2..6) {
        cleanName.uppercase(Locale.getDefault())
    } else {
        when (type) {
            AccountType.CC -> "CREDIT"
            AccountType.INVESTMENT -> "INVESTMENT"
            AccountType.CASH -> "CASH"
            AccountType.BANK -> "BANK"
            AccountType.DEBIT -> "DEBIT"
        }
    }
}


@Composable
internal fun accountTypeDisplayLabel(type: AccountType): String = stringResource(
    when (type) {
        AccountType.CASH -> R.string.acc_type_cash
        AccountType.BANK -> R.string.acc_type_bank
        AccountType.DEBIT -> R.string.ah_type_debit
        AccountType.CC -> R.string.acc_type_credit
        AccountType.INVESTMENT -> R.string.assets_type_investment
    }
)

@Composable
private fun accountBalanceLabel(account: AccountEntity): String = stringResource(
    if (account.type != AccountType.CC) R.string.ah_current_balance
    else if (account.balance < 0.0) R.string.ah_card_credit
    else R.string.ah_outstanding_debt
)

private fun accountBalanceText(account: AccountEntity): String {
    val balance = if (account.type == AccountType.CC) kotlin.math.abs(account.balance) else account.balance
    return "$" + String.format(Locale.US, "%,.2f", balance)
}

@Composable
internal fun cardDesignOptionLabel(key: String): String = when (key) {
    "None" -> stringResource(R.string.ah_none)
    "Cyber Grid" -> stringResource(R.string.ah_pattern_cyber_grid)
    "Neon Waves" -> stringResource(R.string.ah_pattern_neon_waves)
    "Geometric Mesh" -> stringResource(R.string.ah_pattern_geometric_mesh)
    else -> key // Payment-network brands keep their official names.
}

@Composable
internal fun accountCardThemeLabel(key: String): String = stringResource(
    when (key) {
        "obsidian", "dark", "dark stealth" -> R.string.ah_theme_obsidian
        "ocean" -> R.string.ah_theme_ocean
        "emerald" -> R.string.ah_theme_emerald
        "sunset" -> R.string.ah_theme_sunset
        "purple" -> R.string.ah_theme_purple
        "rose" -> R.string.ah_theme_rose
        "crimson" -> R.string.ah_theme_crimson
        else -> R.string.ah_theme_default
    }
)

@Composable
private fun AccountEntity.localizedWatermarkText(): String {
    val cleanName = nickname?.trim()?.takeIf { it.isNotEmpty() } ?: name.trim()
    val firstToken = cleanName.split(Regex("[\\s_\\-/]+")).firstOrNull { it.isNotBlank() }.orEmpty()
    return if ((firstToken.length in 2..10 && firstToken.any { it.isLetter() }) || cleanName.length in 2..6) {
        watermarkText()
    } else {
        accountTypeDisplayLabel(type).uppercase(LocalConfiguration.current.locales[0])
    }
}

private data class AccountThumbnailSpec(val width: Dp, val height: Dp, val shape: Shape)

private fun accountThumbnailSpec(ratio: String?, compact: Boolean): AccountThumbnailSpec =
    when (ratio) {
        "16:9", "WIDE" -> if (compact) AccountThumbnailSpec(47.dp, 27.dp, RoundedCornerShape(7.dp))
        else AccountThumbnailSpec(56.dp, 32.dp, RoundedCornerShape(7.dp))
        "4:3" -> if (compact) AccountThumbnailSpec(36.dp, 28.dp, RoundedCornerShape(8.dp))
        else AccountThumbnailSpec(44.dp, 33.dp, RoundedCornerShape(9.dp))
        "2.35:1" -> if (compact) AccountThumbnailSpec(48.dp, 22.dp, RoundedCornerShape(6.dp))
        else AccountThumbnailSpec(60.dp, 26.dp, RoundedCornerShape(6.dp))
        "1:1", "SQUARE" -> if (compact) AccountThumbnailSpec(29.dp, 29.dp, RoundedCornerShape(8.dp))
        else AccountThumbnailSpec(40.dp, 40.dp, RoundedCornerShape(10.dp))
        "CIRCLE" -> if (compact) AccountThumbnailSpec(29.dp, 29.dp, CircleShape)
        else AccountThumbnailSpec(40.dp, 40.dp, CircleShape)
        else -> if (compact) AccountThumbnailSpec(44.dp, 28.dp, RoundedCornerShape(7.dp))
        else AccountThumbnailSpec(50.dp, 32.dp, RoundedCornerShape(7.dp))
    }

@Composable
internal fun rememberAccountThumbnail(filePath: String?): ImageBitmap? {
    if (filePath.isNullOrBlank()) return null
    val context = LocalContext.current
    return key(context, filePath) {
        produceState<ImageBitmap?>(null) {
            value = withContext(Dispatchers.IO) {
                try {
                    val bitmap = if (filePath.equals("sample", ignoreCase = true)) {
                        createSampleCardBitmap(context)
                    } else {
                        val file = File(filePath)
                        if (!file.isFile) return@withContext null
                        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeFile(file.absolutePath, bounds)
                        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null
                        val sampleSize = (maxOf(bounds.outWidth, bounds.outHeight) / 256).coerceAtLeast(1)
                        BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply {
                            inSampleSize = sampleSize
                        })
                    }
                    bitmap?.asImageBitmap()
                } catch (_: Exception) {
                    null
                }
            }
        }.value
    }
}

@Composable
private fun AccountCardThumbnail(
    account: AccountEntity,
    bitmap: ImageBitmap,
    compact: Boolean
) {
    val spec = remember(account.customImageAspectRatio, compact) {
        accountThumbnailSpec(account.customImageAspectRatio, compact)
    }
    Surface(
        modifier = Modifier.size(width = spec.width, height = spec.height),
        shape = spec.shape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        shadowElevation = if (compact) 0.dp else 2.dp
    ) {
        Image(
            bitmap = bitmap,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

internal data class AccountAccent(val background: Color, val foreground: Color)

@Composable
internal fun accountAccent(type: AccountType, key: String?): AccountAccent {
    val colors = MaterialTheme.colorScheme
    return when (key) {
        "primary" -> AccountAccent(colors.primaryContainer, colors.onPrimaryContainer)
        "secondary" -> AccountAccent(colors.secondaryContainer, colors.onSecondaryContainer)
        "tertiary" -> AccountAccent(colors.tertiaryContainer, colors.onTertiaryContainer)
        else -> when (type) {
            AccountType.CASH -> AccountAccent(colors.secondaryContainer, colors.onSecondaryContainer)
            AccountType.BANK -> AccountAccent(colors.primaryContainer, colors.onPrimaryContainer)
            AccountType.DEBIT -> AccountAccent(colors.tertiaryContainer, colors.onTertiaryContainer)
            AccountType.CC -> AccountAccent(colors.inverseSurface, colors.inverseOnSurface)
            AccountType.INVESTMENT -> AccountAccent(colors.tertiaryContainer, colors.onTertiaryContainer)
        }
    }
}

@Composable
fun AssetCardItem(
    account: AccountEntity,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    /** Fill the available width at the standard card ratio (1.586:1) instead of 248 x 152dp. */
    fillWidth: Boolean = false,
    elevation: androidx.compose.ui.unit.Dp = 6.dp,
    hideAmounts: Boolean = false,
) {
    val context = LocalContext.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val customImageBitmap: ImageBitmap? = remember(account.cardImageUri) {
        account.cardImageUri?.let { uriStr ->
            try {
                if (uriStr.equals("sample", ignoreCase = true)) {
                    createSampleCardBitmap(context).asImageBitmap()
                } else {
                    val file = File(uriStr)
                    if (file.exists()) {
                        BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
                    } else null
                }
            } catch (e: Exception) {
                null
            }
        }
    }

    val hasCustomImage = customImageBitmap != null
    // "default" cards are the tonal light-gray surface (as in the list and the editor), so the
    // face uses dark ink; themed and image cards keep white ink on their dark artwork.
    val isDefaultLight = !hasCustomImage && (account.cardTheme.isNullOrBlank() || account.cardTheme.equals("default", ignoreCase = true))
    val cardInk = if (isDefaultLight) MaterialTheme.colorScheme.onSurface else Color.White
    val last4 = account.realLastFour()
    val displayName = account.displayName()

    val cardTypeName = when (account.type) {
        AccountType.CC -> stringResource(com.example.vibefinance.R.string.assets_type_credit)
        AccountType.INVESTMENT -> stringResource(com.example.vibefinance.R.string.assets_type_investment)
        AccountType.CASH -> stringResource(com.example.vibefinance.R.string.assets_type_cash)
        AccountType.BANK -> stringResource(com.example.vibefinance.R.string.assets_type_bank)
        AccountType.DEBIT -> stringResource(com.example.vibefinance.R.string.assets_type_debit)
    }.uppercase(LocalConfiguration.current.locales[0])

    Card(
        modifier = modifier
            .then(if (fillWidth) Modifier.fillMaxWidth().aspectRatio(1.586f) else Modifier.width(248.dp).height(152.dp))
            .clip(RoundedCornerShape(20.dp))
            .then(if (onClick != null) Modifier.bouncyClickable(shape = RoundedCornerShape(20.dp)) { onClick() } else Modifier),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isDefaultLight) MaterialTheme.colorScheme.surfaceContainerHighest else MaterialTheme.colorScheme.surfaceVariant
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = elevation)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(20.dp))
                .then(if (isDefaultLight) Modifier else Modifier.drawCardBackground(
                    bitmap = customImageBitmap,
                    themeName = if (hasCustomImage) null else (account.cardTheme ?: "default"),
                    patternName = account.cardPattern ?: "cyber grid",
                    isDark = isDark,
                    offsetX = account.cardBgOffsetX,
                    offsetY = account.cardBgOffsetY,
                    scale = account.cardBgScale
                ))
        ) {
            if (!hasCustomImage) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(RoundedCornerShape(20.dp)),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Text(
                        text = account.localizedWatermarkText(),
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 58.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = (-2).sp,
                            fontFamily = JetBrainsMonoFontFamily
                        ),
                        color = cardInk.copy(alpha = 0.12f),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Clip,
                        modifier = Modifier.graphicsLayer {
                            translationX = 14.dp.toPx()
                            translationY = 6.dp.toPx()
                        }
                    )
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Header Row: Card Type Word Badge & Protocol/Issuer logo
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (isDefaultLight) MaterialTheme.colorScheme.surfaceContainerHigh else Color.Black.copy(alpha = 0.32f),
                        border = BorderStroke(1.dp, cardInk.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = cardTypeName,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Black,
                            color = cardInk,
                            letterSpacing = 0.8.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    if (account.cardProtocol != null) {
                        CardProtocolLogo(protocol = account.cardProtocol)
                    } else {
                        val iconKind = when (account.type) {
                            AccountType.CC, AccountType.DEBIT -> SemanticIconKind.CREDIT_CARD
                            AccountType.INVESTMENT -> SemanticIconKind.TRENDING_UP
                            AccountType.CASH -> SemanticIconKind.SAVINGS
                            AccountType.BANK -> SemanticIconKind.BANK
                        }
                        SemanticMsIcon(
                            kind = iconKind,
                            tint = cardInk.copy(alpha = 0.85f),
                            playOnEnter = true,
                            enterDelayMs = 140L,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Middle Word Display: Account Name
                Column {
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = cardInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val supportingIdentity = listOfNotNull(
                        last4?.let { "•••• $it" },
                        account.name.takeIf { displayName != account.name }
                    ).joinToString(" · ")
                    if (supportingIdentity.isNotEmpty()) {
                        Text(
                            text = supportingIdentity,
                            style = MaterialTheme.typography.labelMedium,
                            color = cardInk.copy(alpha = 0.75f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Footer: Balance Amount Display & M3 Circular Progress Indicator for Credit Utilization
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = accountBalanceLabel(account),
                            style = MaterialTheme.typography.labelSmall,
                            color = cardInk.copy(alpha = 0.65f),
                            fontWeight = FontWeight.Bold
                        )
                        androidx.compose.foundation.text.BasicText(
                            text = if (hideAmounts) "••••" else accountBalanceText(account),
                            style = MaterialTheme.typography.titleLarge.copy(color = cardInk, fontWeight = FontWeight.Black),
                            autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = 22.sp),
                            maxLines = 1,
                        )
                    }

                    val limit = account.creditLimit
                    if (!hideAmounts && account.type == AccountType.CC && limit != null && limit > 0.0) {
                        val ratio = (account.balance / limit).coerceIn(0.0, 1.0).toFloat()
                        val percent = (ratio * 100).toInt()
                        val indicatorColor = when {
                            ratio > 0.70f -> Color(0xFFFF6B6B)
                            ratio > 0.30f -> Color(0xFFFFB74D)
                            else -> Color(0xFF81C784)
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(36.dp)
                        ) {
                            val minimalMotion = com.example.vibefinance.ui.preferences.LocalExperience.current.motion ==
                                com.example.vibefinance.ui.preferences.MotionLevel.MINIMAL
                            CircularWavyProgressIndicator(
                                progress = { ratio },
                                modifier = Modifier.fillMaxSize(),
                                color = indicatorColor,
                                trackColor = cardInk.copy(alpha = 0.25f),
                                amplitude = { if (minimalMotion) 0f else WavyProgressIndicatorDefaults.indicatorAmplitude(it) }
                            )
                            Text(
                                text = "$percent%",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                fontWeight = FontWeight.ExtraBold,
                                color = cardInk
                            )
                        }
                    }
                }
            }
        }
    }
}

data class NetWorthBreakdown(
    val totalAssets: Double,
    val totalDebt: Double,
    val netWorth: Double
)

fun calculateNetWorth(accounts: List<AccountEntity>): NetWorthBreakdown {
    val totalAssets = accounts.filter { it.type != AccountType.CC && it.type != AccountType.INVESTMENT }.sumOf { it.balance }
    val totalDebt = accounts.filter { it.type == AccountType.CC }.sumOf { it.balance }
    return NetWorthBreakdown(
        totalAssets = totalAssets,
        totalDebt = totalDebt,
        netWorth = totalAssets - totalDebt
    )
}

fun filterAccounts(accounts: List<AccountEntity>, filter: AssetFilter): List<AccountEntity> {
    return when (filter) {
        AssetFilter.ALL -> accounts
        AssetFilter.CASH_BANK -> accounts.filter { it.type != AccountType.CC && it.type != AccountType.INVESTMENT }
        AssetFilter.DEBIT_CARDS -> accounts.filter { it.type == AccountType.DEBIT }
        AssetFilter.CREDIT_CARDS -> accounts.filter { it.type == AccountType.CC }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun AssetGroupSelector(
    accounts: List<AccountEntity>,
    selectedFilter: AssetFilter,
    onSelectFilter: (AssetFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val isDarkTheme = LocalIsDarkTheme.current ?: (colors.background.luminance() < 0.5f)
    val spacing = ButtonGroupDefaults.ConnectedSpaceBetween

    Row(
        modifier = modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(spacing),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AssetFilter.entries.forEachIndexed { index, filter ->
            val selected = filter == selectedFilter
            val interactionSource = remember { MutableInteractionSource() }
            val isPressed by interactionSource.collectIsPressedAsState()
            val colorMotion = rememberConnectedButtonColorMotion(
                isSelected = selected,
                isPressed = isPressed,
                inactiveContainerColor = colors.surfaceContainerHigh,
                inactiveContentColor = colors.onSurfaceVariant,
                activeContainerColor = if (isDarkTheme) colors.primaryContainer else colors.primary,
                activeContentColor = if (isDarkTheme) colors.onPrimaryContainer else colors.onPrimary,
                backdropColor = colors.background
            )
            val label = when (filter) {
                AssetFilter.ALL -> stringResource(com.example.vibefinance.R.string.asset_filter_all)
                AssetFilter.CASH_BANK -> stringResource(com.example.vibefinance.R.string.asset_filter_cash_bank)
                AssetFilter.DEBIT_CARDS -> stringResource(com.example.vibefinance.R.string.asset_filter_debit_cards)
                AssetFilter.CREDIT_CARDS -> stringResource(com.example.vibefinance.R.string.asset_filter_credit_cards)
            }
            val count = when (filter) {
                AssetFilter.ALL -> accounts.size
                AssetFilter.CASH_BANK -> accounts.count { it.type != AccountType.CC && it.type != AccountType.INVESTMENT }
                AssetFilter.DEBIT_CARDS -> accounts.count { it.type == AccountType.DEBIT }
                AssetFilter.CREDIT_CARDS -> accounts.count { it.type == AccountType.CC }
            }
            val iconKind = when (filter) {
                AssetFilter.ALL -> SemanticIconKind.SAVINGS
                AssetFilter.CASH_BANK -> SemanticIconKind.BANK
                AssetFilter.DEBIT_CARDS -> SemanticIconKind.WALLET
                AssetFilter.CREDIT_CARDS -> SemanticIconKind.CREDIT_CARD
            }
            var clickTrigger by remember { mutableIntStateOf(0) }
            val iconBounceModifier = com.example.vibefinance.ui.components.rememberPostPressIconBounce(
                selected = selected,
                clickTrigger = clickTrigger,
                restingSelectedScale = 1.08f
            )

            ConnectedButtonRipple(isSelected = selected) {
                CompletePressToggleButton(
                    checked = selected,
                    onCheckedChange = {
                        clickTrigger++
                        onSelectFilter(filter)
                    },
                    interactionSource = interactionSource,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 58.dp)
                        .semantics { role = Role.RadioButton },
                    shapes = when (index) {
                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        AssetFilter.entries.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    },
                    colors = ToggleButtonDefaults.colors(
                        containerColor = colorMotion.containerColor,
                        contentColor = colorMotion.contentColor,
                        checkedContainerColor = colorMotion.containerColor,
                        checkedContentColor = colorMotion.contentColor
                    ),
                    elevation = null,
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 58.dp)
                            .then(colorMotion.contentModifier)
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            SemanticMsIcon(
                                kind = iconKind,
                                selected = selected,
                                pressed = isPressed,
                                trigger = clickTrigger,
                                modifier = Modifier
                                    .testTag("assetFilterIcon_${filter.name}")
                                    .then(iconBounceModifier)
                                    .size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            val countMotion = LocalExperience.current.motion
                            androidx.compose.animation.AnimatedContent(
                                targetState = count,
                                transitionSpec = {
                                    if (countMotion == MotionLevel.MINIMAL) {
                                        androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None
                                    } else {
                                        val dir = if (targetState > initialState) 1 else -1
                                        (androidx.compose.animation.slideInVertically(VibeMotion.fastSpatial()) { dir * it } +
                                            androidx.compose.animation.fadeIn(VibeMotion.fastEffects())) togetherWith
                                            (androidx.compose.animation.slideOutVertically(VibeMotion.fastSpatial()) { -dir * it } +
                                                androidx.compose.animation.fadeOut(VibeMotion.fastEffects()))
                                    }
                                },
                                label = "assetFilterCountRoll"
                            ) { c ->
                                Text(text = c.toString(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AccountsScreen(
    state: FinanceUiState,
    onIntent: (FinanceIntent) -> Unit,
    modifier: Modifier = Modifier,
    topContentPadding: Dp = 16.dp,
    topVisibilityInset: Dp = 0.dp,
    bottomVisibilityInset: Dp = 0.dp,
    onViewAccountHistory: (Long) -> Unit = {},
    initialPrefillAccount: AccountEntity? = null,
    onAccountCreated: ((AccountEntity) -> Unit)? = null,
    onDismissCreate: (() -> Unit)? = null,
    editorState: AssetEditorState = rememberAssetEditorState(),
    renderEditor: Boolean = true,
    /** Large screens: the asset editor, drawn inside the right pane while it is open. */
    editorPane: (@Composable () -> Unit)? = null,
    saveResult: com.example.vibefinance.ui.AccountSaveResult? = null,
    listState: androidx.compose.foundation.lazy.LazyListState = androidx.compose.foundation.lazy.rememberLazyListState(),
    bottomVisibilityInsetProvider: () -> Dp = { bottomVisibilityInset }
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val presentationLocale = LocalConfiguration.current.locales[0]
    var statementAccountId by rememberSaveable { mutableStateOf<Long?>(null) }
    val haptic = rememberVibeHapticFeedback()
    val hapticView = androidx.compose.ui.platform.LocalView.current
    androidx.compose.runtime.LaunchedEffect(initialPrefillAccount) {
        if (initialPrefillAccount != null && !editorState.isOpen) editorState.open(prefill = initialPrefillAccount)
    }
    var balanceAccount by remember { mutableStateOf<AccountEntity?>(null) }
    var accountForAppPicker by remember { mutableStateOf<AccountEntity?>(null) }
    var selectedAssetFilter by rememberSaveable { mutableStateOf(AssetFilter.ALL) }
    val context = LocalContext.current
    LaunchedEffect(context) {
        runCatching {
            com.example.vibefinance.data.investment.InvestmentQuoteSyncEngine.syncAllLinkedAccounts(context)
        }
    }
    val displayPreferences = remember(context) {
        com.example.vibefinance.util.CoordinatedPreferences.get(context, "assets_display")
    }
    var isCompactMode by remember(displayPreferences) {
        mutableStateOf(displayPreferences.getBoolean("compact_mode", false))
    }
    var isAccountReorderMode by rememberSaveable { mutableStateOf(false) }

    val moveAccount: (AccountEntity, AccountEntity) -> Unit = { fromAcc, toAcc ->
        val fullOrder = if (state.assetAccountOrder.isNotEmpty()) {
            state.assetAccountOrder.toMutableList()
        } else {
            state.accounts.sortedWith(
                compareBy<AccountEntity> { it.type.ordinal }
                    .thenBy { it.name.lowercase(Locale.getDefault()) }
            ).map { it.id }.toMutableList()
        }
        state.accounts.forEach { acc ->
            if (!fullOrder.contains(acc.id)) fullOrder.add(acc.id)
        }
        val idxFrom = fullOrder.indexOf(fromAcc.id)
        val idxTo = fullOrder.indexOf(toAcc.id)
        if (idxFrom != -1 && idxTo != -1) {
            fullOrder[idxFrom] = toAcc.id
            fullOrder[idxTo] = fromAcc.id
            com.example.vibefinance.util.VibeHaptics.lightTick(hapticView)
            onIntent(FinanceIntent.SetAssetAccountOrder(fullOrder))
        }
    }

    val filteredAccounts = remember(state.accounts, selectedAssetFilter, state.assetAccountOrder) {
        val base = filterAccounts(state.accounts, selectedAssetFilter)
        if (state.assetAccountOrder.isEmpty()) {
            base.sortedWith(
                compareBy<AccountEntity> { it.type.ordinal }
                    .thenBy { it.name.lowercase(Locale.getDefault()) }
            )
        } else {
            val orderMap = state.assetAccountOrder.withIndex().associate { it.value to it.index }
            base.sortedWith(
                compareBy<AccountEntity> { it.type.ordinal }
                    .thenBy { orderMap[it.id] ?: (Int.MAX_VALUE - 1000 + it.type.ordinal) }
                    .thenBy { it.name.lowercase(Locale.getDefault()) }
            )
        }
    }

    val useInspector = (com.example.vibefinance.ui.main.LocalMainWindowWidth.current
        ?: LocalConfiguration.current.screenWidthDp.dp) >= 600.dp
    val localDraft = if (renderEditor) rememberAssetEditorDraft(state, editorState) else null
    val inspectedAccountId = editorState.overviewAccountId
    LaunchedEffect(state.accounts, inspectedAccountId, state.isLoading) {
        if (!state.isLoading && inspectedAccountId != null && state.accounts.none { it.id == inspectedAccountId }) {
            editorState.closeOverview()
        }
    }
    val accountList: @Composable (Boolean) -> Unit = { dualPane ->
    ContentEntranceViewport(
        modifier = Modifier.fillMaxSize(),
        topVisibilityInset = topVisibilityInset,
        bottomVisibilityInset = bottomVisibilityInset,
        bottomVisibilityInsetProvider = bottomVisibilityInsetProvider,
        tagPrefix = "AssetsArrival"
    ) {
        AnimatedContent(
            targetState = state.isLoading,
            transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(300)) },
            label = "accountsSkeletonCrossfade"
        ) { isLoading ->
            if (isLoading) {
                com.example.vibefinance.ui.components.AccountsScreenSkeleton()
            } else {
                val navBarBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                val pullRefreshScope = rememberCoroutineScope()
                var isPullRefreshing by remember { mutableStateOf(false) }
                val pullRefreshState = rememberPullToRefreshState()
                PullToRefreshBox(
                    isRefreshing = isPullRefreshing,
                    onRefresh = {
                        if (isPullRefreshing) return@PullToRefreshBox
                        isPullRefreshing = true
                        com.example.vibefinance.util.VibeHaptics.selection(hapticView)
                        pullRefreshScope.launch {
                            val startMs = System.currentTimeMillis()
                            runCatching {
                                com.example.vibefinance.data.investment.InvestmentQuoteSyncEngine.syncAllLinkedAccounts(context)
                            }
                            if (com.example.vibefinance.util.GoogleDriveSyncEngine.authState.value.isAuthenticated) {
                                runCatching {
                                    com.example.vibefinance.util.GoogleDriveSyncEngine.sync(context, silent = false)
                                }
                            }
                            val elapsed = System.currentTimeMillis() - startMs
                            if (elapsed < 450L) kotlinx.coroutines.delay(450L - elapsed)
                            isPullRefreshing = false
                            com.example.vibefinance.util.VibeHaptics.successConfirm(hapticView)
                        }
                    },
                    state = pullRefreshState,
                    indicator = {
                        PullToRefreshDefaults.LoadingIndicator(
                            state = pullRefreshState,
                            isRefreshing = isPullRefreshing,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = topContentPadding)
                        )
                    },
                    modifier = Modifier.fillMaxSize().testTag("AssetsPullToRefresh")
                ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize()
                        .then(
                            listState.scrollIndicatorState?.let {
                                Modifier.nonInteractiveScrollbar(state = it, orientation = Orientation.Vertical)
                            } ?: Modifier
                        )
                        .testTag("AssetsList"),
                    contentPadding = PaddingValues(top = topContentPadding, bottom = navBarBottomPadding),
                    verticalArrangement = Arrangement.Top
                ) {
            if (!dualPane) {
                item(key = "assets-summary") {
                    PageContentEntrance("summary") {
                        PortfolioSummary(state)
                        Spacer(Modifier.height(20.dp))
                    }
                }
            }

            // 2.8. Single-choice expressive account group selector
            item(key = "assets-filter") {
                PageContentEntrance("filter") {
                    AssetGroupSelector(
                        accounts = state.accounts,
                        selectedFilter = selectedAssetFilter,
                        onSelectFilter = { selectedAssetFilter = it },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                }
            }

            // 3. Expressive Header & Add Asset Button
            item {
                PageContentEntrance("assets-header") {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.ah_assets_cards),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        var addAssetBounds by remember { mutableStateOf<Rect?>(null) }
                        var showAddAssetMenu by remember { mutableStateOf(false) }
                        val minimalMotion = com.example.vibefinance.ui.preferences.LocalExperience.current.motion ==
                            com.example.vibefinance.ui.preferences.MotionLevel.MINIMAL
                        val menuArrowRotation by androidx.compose.animation.core.animateFloatAsState(
                            targetValue = if (showAddAssetMenu) 180f else 0f,
                            animationSpec = if (minimalMotion) snap() else com.example.vibefinance.theme.VibeMotion.fastSpatial(),
                            label = "addAssetSplitArrow"
                        )
                        SplitButtonLayout(
                            modifier = Modifier.onGloballyPositioned { coords ->
                                if (coords.isAttached) {
                                    addAssetBounds = coords.boundsInRoot()
                                }
                            },
                            leadingButton = {
                                com.example.vibefinance.ui.components.CompletePressSplitLeadingButton(
                                    onClick = {
                                        com.example.vibefinance.util.VibeHaptics.selection(hapticView)
                                        editorState.open(sourceBounds = addAssetBounds.takeIf { editorPane == null || !useInspector })
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = stringResource(R.string.btn_add_account),
                                        modifier = Modifier
                                            .size(SplitButtonDefaults.LeadingIconSize)
                                            .then(com.example.vibefinance.ui.components.LocalPostPressIconBounce.current)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.ah_add_asset),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            },
                            trailingButton = {
                                Box {
                                    com.example.vibefinance.ui.components.CompletePressSplitTrailingButton(
                                        checked = showAddAssetMenu,
                                        onCheckedChange = {
                                            com.example.vibefinance.util.VibeHaptics.selection(hapticView)
                                            showAddAssetMenu = it
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.KeyboardArrowDown,
                                            contentDescription = stringResource(R.string.ah_add_asset),
                                            modifier = Modifier
                                                .size(SplitButtonDefaults.TrailingIconSize)
                                                .then(com.example.vibefinance.ui.components.LocalPostPressIconBounce.current)
                                                .graphicsLayer { rotationZ = menuArrowRotation }
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = showAddAssetMenu,
                                        onDismissRequest = { showAddAssetMenu = false }
                                    ) {
                                        AccountType.entries.forEach { type ->
                                            DropdownMenuItem(
                                                text = { Text(accountTypeDisplayLabel(type)) },
                                                onClick = {
                                                    showAddAssetMenu = false
                                                    com.example.vibefinance.util.VibeHaptics.selection(hapticView)
                                                    editorState.open(
                                                        prefill = AccountEntity(
                                                            id = 0,
                                                            name = "",
                                                            type = type,
                                                            balance = 0.0,
                                                            icon = "account_balance"
                                                        ),
                                                        sourceBounds = addAssetBounds.takeIf { editorPane == null || !useInspector }
                                                    )
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        )
                    }
                }
                }
            }

            // 4. Edge-to-Edge Full-Bleed Accounts List Items or Friendly Empty State
            item(key = "assets-display-mode") {
                PageContentEntrance("display-mode") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CompletePressFilledTonalButton(
                            onClick = {
                                com.example.vibefinance.util.VibeHaptics.selection(hapticView)
                                isAccountReorderMode = !isAccountReorderMode
                            },
                            shapes = AppButtonDefaults.shapes(),
                            colors = if (isAccountReorderMode) {
                                ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            } else {
                                ButtonDefaults.filledTonalButtonColors()
                            },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            val swapMotion = LocalExperience.current.motion
                            val swapAngle by animateFloatAsState(
                                targetValue = if (isAccountReorderMode && swapMotion != MotionLevel.MINIMAL) 180f else 0f,
                                animationSpec = if (swapMotion == MotionLevel.FULL) VibeMotion.defaultSpatial() else tween(180),
                                label = "reorderSwapFlip"
                            )
                            Icon(
                                imageVector = Icons.Default.SwapVert,
                                contentDescription = null,
                                modifier = Modifier
                                    .size(18.dp)
                                    .graphicsLayer { rotationZ = swapAngle }
                                    .then(LocalPostPressIconBounce.current)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isAccountReorderMode) stringResource(R.string.loc_done)
                                else stringResource(R.string.loc_reorder_assets)
                            )
                        }

                        val modeInteraction = remember { MutableInteractionSource() }
                        val experience = com.example.vibefinance.ui.preferences.LocalExperience.current
                        val isReducedMotion = experience.motion == com.example.vibefinance.ui.preferences.MotionLevel.MINIMAL

                        val iconScale = remember { Animatable(if (isCompactMode) 0.90f else 1.0f) }
                        var displayedCompactMode by remember { mutableStateOf(isCompactMode) }
                        var isFirstRun by remember { mutableStateOf(true) }

                        LaunchedEffect(isCompactMode) {
                            if (isFirstRun) {
                                isFirstRun = false
                                iconScale.snapTo(if (isCompactMode) 0.90f else 1.0f)
                                displayedCompactMode = isCompactMode
                                return@LaunchedEffect
                            }
                            if (isReducedMotion) {
                                iconScale.snapTo(if (isCompactMode) 0.90f else 1.0f)
                                displayedCompactMode = isCompactMode
                            } else {
                                if (isCompactMode) {
                                    // Detailed -> Compact:
                                    // Phase 1: Focus burst up to 1.25x
                                    iconScale.animateTo(
                                        targetValue = 1.25f,
                                        animationSpec = tween(
                                            durationMillis = MotionTokens.DurationShort3,
                                            easing = MotionTokens.EmphasizedDecelerate
                                        )
                                    )
                                    // Turnaround: swap glyph at peak
                                    displayedCompactMode = true
                                    // Phase 2: Settle down to 0.90x compact resting scale
                                    iconScale.animateTo(
                                        targetValue = 0.90f,
                                        animationSpec = com.example.vibefinance.theme.VibeMotion.defaultSpatial()
                                    )
                                } else {
                                    // Compact -> Detailed:
                                    // Phase 1: Squash dip down to 0.75x trough
                                    iconScale.animateTo(
                                        targetValue = 0.75f,
                                        animationSpec = tween(
                                            durationMillis = MotionTokens.DurationShort3,
                                            easing = MotionTokens.EmphasizedAccelerate
                                        )
                                    )
                                    // Turnaround: swap glyph at trough
                                    displayedCompactMode = false
                                    // Phase 2: Bloom up to 1.0f detailed resting scale
                                    iconScale.animateTo(
                                        targetValue = 1.0f,
                                        animationSpec = com.example.vibefinance.theme.VibeMotion.defaultSpatial()
                                    )
                                }
                            }
                        }

                        CompletePressFilledTonalButton(
                            onClick = {
                                com.example.vibefinance.util.VibeHaptics.selection(hapticView)
                                isCompactMode = !isCompactMode
                                displayPreferences.edit().putBoolean("compact_mode", isCompactMode).apply()
                            },
                            interactionSource = modeInteraction,
                            shapes = AppButtonDefaults.shapes(),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .graphicsLayer {
                                        scaleX = iconScale.value
                                        scaleY = iconScale.value
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                AnimatedContent(
                                    targetState = displayedCompactMode,
                                    transitionSpec = {
                                        if (isReducedMotion) {
                                            EnterTransition.None togetherWith ExitTransition.None
                                        } else {
                                            fadeIn(animationSpec = tween(100)) togetherWith fadeOut(animationSpec = tween(100))
                                        }
                                    },
                                    label = "compact_mode_icon_crossfade"
                                ) { compact ->
                                    Icon(
                                        imageVector = if (compact) Icons.Default.ViewAgenda else Icons.Default.ViewStream,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(7.dp))
                            AnimatedContent(
                                targetState = isCompactMode,
                                transitionSpec = {
                                    if (isReducedMotion) {
                                        EnterTransition.None togetherWith ExitTransition.None
                                    } else if (targetState) {
                                        // Detailed -> Compact: directional slide down
                                        (slideInVertically(animationSpec = tween(200, easing = MotionTokens.EmphasizedDecelerate)) { -it / 2 } +
                                            fadeIn(animationSpec = tween(150)))
                                            .togetherWith(
                                                slideOutVertically(animationSpec = tween(200, easing = MotionTokens.EmphasizedAccelerate)) { it / 2 } +
                                                    fadeOut(animationSpec = tween(150))
                                            )
                                    } else {
                                        // Compact -> Detailed: directional slide up
                                        (slideInVertically(animationSpec = tween(200, easing = MotionTokens.EmphasizedDecelerate)) { it / 2 } +
                                            fadeIn(animationSpec = tween(150)))
                                            .togetherWith(
                                                slideOutVertically(animationSpec = tween(200, easing = MotionTokens.EmphasizedAccelerate)) { -it / 2 } +
                                                    fadeOut(animationSpec = tween(150))
                                            )
                                    }
                                },
                                label = "compact_mode_label_transition"
                            ) { compact ->
                                Text(
                                    text = stringResource(
                                        if (compact) com.example.vibefinance.R.string.assets_detailed_mode
                                        else com.example.vibefinance.R.string.assets_compact_mode
                                    )
                                )
                            }
                        }
                    }
                }
            }

            if (isAccountReorderMode) {
                item(key = "assets-reorder-banner") {
                    Surface(
                        modifier = Modifier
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
                                    imageVector = Icons.Default.SwapVert,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = stringResource(R.string.loc_reorder_assets),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CompletePressTextButton(
                                    onClick = {
                                        com.example.vibefinance.util.VibeHaptics.selection(hapticView)
                                        onIntent(com.example.vibefinance.ui.FinanceIntent.ResetAssetAccountOrder)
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
                                CompletePressFilledTonalButton(
                                    onClick = {
                                        com.example.vibefinance.util.VibeHaptics.successConfirm(hapticView)
                                        isAccountReorderMode = false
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
            if (filteredAccounts.isEmpty()) {
                item(key = "filtered-empty") {
                    PageContentEntrance("empty", modifier = motionItem()) {
                        GlassmorphicCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            cornerRadius = 24.dp,
                            borderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    SemanticMsIcon(
                                        kind = SemanticIconKind.BANK,
                                        tint = MaterialTheme.colorScheme.primary,
                                        playOnEnter = true,
                                        enterDelayMs = 140L,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                Text(
                                    text = androidx.compose.ui.res.stringResource(com.example.vibefinance.R.string.no_assets_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                Text(
                                    text = androidx.compose.ui.res.stringResource(com.example.vibefinance.R.string.no_assets_description),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                    textAlign = TextAlign.Center
                                )

                                Spacer(modifier = Modifier.height(16.dp))

                                var emptyAddBounds by remember { mutableStateOf<Rect?>(null) }
                                CompletePressButton(
                                    onClick = {
                                        com.example.vibefinance.util.VibeHaptics.selection(hapticView)
                                        editorState.open(sourceBounds = emptyAddBounds.takeIf { editorPane == null || !useInspector })
                                    },
                                    shapes = AppButtonDefaults.shapes(),
                                    modifier = Modifier
                                        .onGloballyPositioned { coords ->
                                            if (coords.isAttached) {
                                                emptyAddBounds = coords.boundsInRoot()
                                            }
                                        }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp).then(LocalPostPressIconBounce.current)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = androidx.compose.ui.res.stringResource(com.example.vibefinance.R.string.btn_add_account),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                AccountType.entries.forEach { type ->
                    val groupAccounts = filteredAccounts.filter { it.type == type }
                    if (groupAccounts.isNotEmpty()) {
                        item(key = "asset-group-${type.name}") {
                            val groupIconKind = when (type) {
                                AccountType.CASH -> SemanticIconKind.SAVINGS
                                AccountType.BANK -> SemanticIconKind.BANK
                                AccountType.DEBIT, AccountType.CC -> SemanticIconKind.CREDIT_CARD
                                AccountType.INVESTMENT -> SemanticIconKind.TRENDING_UP
                            }
                            PageContentEntrance("group:${type.name}") {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 5.dp),
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                                    ) {
                                        SemanticMsIcon(
                                            kind = groupIconKind,
                                            tint = MaterialTheme.colorScheme.primary,
                                            playOnEnter = true,
                                            enterDelayMs = 120L,
                                            modifier = Modifier.size(19.dp)
                                        )
                                        Text(
                                            text = stringResource(
                                                when (type) {
                                                    AccountType.CASH -> com.example.vibefinance.R.string.assets_type_cash
                                                    AccountType.BANK -> com.example.vibefinance.R.string.assets_type_bank
                                                    AccountType.DEBIT -> com.example.vibefinance.R.string.assets_type_debit
                                                    AccountType.CC -> com.example.vibefinance.R.string.assets_type_credit
                                                    AccountType.INVESTMENT -> com.example.vibefinance.R.string.assets_type_investment
                                                }
                                            ),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.secondaryContainer
                                        ) {
                                            Text(
                                                text = groupAccounts.size.toString(),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        itemsIndexed(groupAccounts, key = { _, account -> "account-${account.id}" }) { index, account ->
                            val listMotion = LocalExperience.current.motion
                            DailyBentoCardWrapper(
                                title = account.displayName(),
                                index = index,
                                totalCount = groupAccounts.size,
                                isEditMode = isAccountReorderMode,
                                onLongPress = {
                                    isAccountReorderMode = true
                                },
                                onMoveUp = {
                                    if (index > 0) {
                                        moveAccount(account, groupAccounts[index - 1])
                                    }
                                },
                                onMoveDown = {
                                    if (index < groupAccounts.lastIndex) {
                                        moveAccount(account, groupAccounts[index + 1])
                                    }
                                },
                                modifier = Modifier.animateItem(
                                    fadeInSpec = if (listMotion == MotionLevel.MINIMAL) snap() else VibeMotion.defaultEffects(),
                                    placementSpec = if (listMotion == MotionLevel.FULL) VibeMotion.defaultSpatial() else snap(),
                                    fadeOutSpec = if (listMotion == MotionLevel.MINIMAL) snap() else VibeMotion.fastEffects()
                                )
                            ) {
                                PageContentEntrance("account:${account.id}") {
                                    val isRowSelected = (useInspector && inspectedAccountId == account.id) ||
                                        (editorState.isOpen && editorState.accountId == account.id)
                                    val isCardHidden = (!useInspector || inspectedAccountId != account.id) &&
                                        (editorState.isOpen || editorState.isTransitionActive) &&
                                        editorState.accountId == account.id
                                    val hiddenModifier = Modifier.graphicsLayer { alpha = if (isCardHidden) 0f else 1f }
                                    val sharedInteractionSource = remember { MutableInteractionSource() }
                                    val isCardPressed by sharedInteractionSource.collectIsPressedAsState()
                                    val (morphTopDp, morphBottomDp) = com.example.vibefinance.ui.main.rememberAssetModeCardCorners(
                                        isCompact = isCompactMode,
                                        isFirst = index == 0,
                                        isLast = index == groupAccounts.lastIndex,
                                        isSelected = isRowSelected,
                                        isPressed = isCardPressed,
                                    )
                                    val sharedCardShape = remember(morphTopDp, morphBottomDp) {
                                        RoundedCornerShape(
                                            topStart = morphTopDp,
                                            topEnd = morphTopDp,
                                            bottomEnd = morphBottomDp,
                                            bottomStart = morphBottomDp,
                                        )
                                    }
                                    ExpressiveSharedTransitionRoot {
                                        AnimatedContent(
                                            targetState = isCompactMode,
                                            transitionSpec = {
                                                when (listMotion) {
                                                    MotionLevel.MINIMAL -> (EnterTransition.None togetherWith ExitTransition.None).using(null)
                                                    MotionLevel.REDUCED -> (fadeIn(VibeMotion.defaultEffects()) togetherWith fadeOut(VibeMotion.fastEffects()))
                                                        .using(SizeTransform(clip = false) { _, _ -> VibeMotion.defaultEffects() })
                                                    MotionLevel.FULL -> (EnterTransition.None togetherWith ExitTransition.None)
                                                        .using(SizeTransform(clip = false) { _, _ -> VibeMotion.slowSpatial() })
                                                }
                                            },
                                            label = "accountViewMode"
                                        ) { compact ->
                                            CompositionLocalProvider(
                                                LocalSharedContentScope provides this,
                                                LocalIsSharedTargetPage provides (compact == isCompactMode),
                                            ) {
                                                if (compact) {
                                                    CompactAccountRow(
                                                        account = account,
                                                        transactions = state.transactions,
                                                        isFirstInGroup = index == 0,
                                                        isLastInGroup = index == groupAccounts.lastIndex,
                                                        isSelected = isRowSelected,
                                                        onEditClick = { editorState.showOverview(account.id) },
                                                        onBalanceClick = { balanceAccount = account },
                                                        onHistoryClick = { onViewAccountHistory(account.id) },
                                                        onShowStatement = { statementAccountId = account.id },
                                                        onPickApp = { accountForAppPicker = it },
                                                        modifier = hiddenModifier,
                                                        overrideShape = sharedCardShape,
                                                        interactionSource = sharedInteractionSource,
                                                    )
                                                } else {
                                                    ExpressiveAccountListItem(
                                                        account = account,
                                                        transactions = state.transactions,
                                                        onEditClick = { editorState.showOverview(account.id) },
                                                        onBalanceClick = { balanceAccount = account },
                                                        onHistoryClick = { onViewAccountHistory(account.id) },
                                                        onShowStatement = { statementAccountId = account.id },
                                                        onPickApp = { accountForAppPicker = it },
                                                        isSelected = isRowSelected,
                                                        modifier = hiddenModifier,
                                                        overrideShape = sharedCardShape,
                                                        interactionSource = sharedInteractionSource,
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

            // 5. Generous Bottom Spacer to allow scrolling further down
            item {
                Spacer(modifier = Modifier.height(140.dp))
            }
        }
        }
    }
    }


}
    }
    if (useInspector) {
        // Adding (or editing another account) takes the right pane; editing the inspected account
        // opens over its own preview. Both use the staggered content entrance (no card flight).
        // Adding clears the selection, so tapping any account (even the one shown before) closes
        // the editor and opens that account's detail.
        var assetsDualPane by remember { mutableStateOf(false) }
        var hasAutoOpenedAssetAdd by remember { mutableStateOf(false) }
        LaunchedEffect(assetsDualPane, editorPane != null, state.isLoading, state.accounts.isEmpty()) {
            if (!state.isLoading && state.accounts.isEmpty() && assetsDualPane && editorPane != null && !hasAutoOpenedAssetAdd &&
                inspectedAccountId == null && !editorState.isOpen && !editorState.isTransitionActive
            ) {
                hasAutoOpenedAssetAdd = true
                editorState.open()
            }
        }
        val editorShowing = (editorPane != null || renderEditor) && (editorState.isOpen || editorState.isTransitionActive)
        val paneId = if (editorShowing) editorState.accountId?.takeIf { it == inspectedAccountId } ?: ASSET_EDITOR_PANE_ID
            else inspectedAccountId
        com.example.vibefinance.ui.main.AdaptiveRecordScene(paneId,
            { if (!editorShowing) editorState.closeOverview() }, modifier, listContent = { accountList(false) },
            dualListContent = { accountList(true) },
            hasActiveDialog = editorShowing,
            instantDetail = editorShowing,
            onDualPaneChanged = { assetsDualPane = it },
            placeholderContent = {
                if (!state.isLoading) {
                    val paneBottomPadding = 96.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                    ContentEntranceViewport(
                        Modifier.fillMaxSize().testTag("AssetsPortfolioPane"),
                        topVisibilityInset = topVisibilityInset,
                        bottomVisibilityInset = bottomVisibilityInset,
                        bottomVisibilityInsetProvider = bottomVisibilityInsetProvider,
                        tagPrefix = "PortfolioArrival"
                    ) {
                        Column(
                            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                                .padding(top = topContentPadding, bottom = paneBottomPadding),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            PageContentEntrance("portfolio-actions") {
                                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                                    Text(
                                        stringResource(R.string.topbar_cards_assets_count, state.accounts.size),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        stringResource(R.string.adaptive_choose_record),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            PageContentEntrance("portfolio-summary", delayMillis = 90,
                                modifier = Modifier.widthIn(max = 680.dp)) {
                                PortfolioSummary(state)
                            }
                        }
                    }
                }
            }
        ) { id ->
          Box(Modifier.fillMaxSize()) {
            state.accounts.firstOrNull { it.id == id }?.let { account ->
                val inspectBottomPadding = 96.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                ContentEntranceViewport(
                    modifier = Modifier.fillMaxSize(),
                    topVisibilityInset = topVisibilityInset,
                    bottomVisibilityInset = bottomVisibilityInset,
                    bottomVisibilityInsetProvider = bottomVisibilityInsetProvider,
                    tagPrefix = "AccountInspectArrival"
                ) {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(top = topContentPadding, bottom = inspectBottomPadding),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        PageContentEntrance("inspect-card:${account.id}") {
                            Column(
                                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                AssetOverviewSummary(
                                    account = account,
                                    transactions = state.transactions,
                                    hideAmounts = state.hideAmounts,
                                    modifier = Modifier.widthIn(max = 440.dp).testTag("AccountPaneCardPreview"),
                                    onShowStatement = if (account.type == AccountType.CC) {
                                        { statementAccountId = account.id }
                                    } else null,
                                )
                                CompletePressButton(
                                    onClick = { if (!editorState.isOpen) editorState.open(accountId = id) },
                                    modifier = Modifier.align(Alignment.End).testTag("AssetOverviewEdit"),
                                    shapes = AppButtonDefaults.shapes(),
                                ) { Text(stringResource(R.string.btn_edit)) }
                            }
                        }
                        AccountTransactionInspection(
                            id = account.id,
                            transactions = state.transactions,
                            hideAmounts = state.hideAmounts,
                            accounts = state.accounts,
                            budgetInfo = state.budgetInfo,
                            onViewAccountHistory = { onViewAccountHistory(id) },
                            onDeleteTransaction = { tx -> onIntent(FinanceIntent.DeleteTransaction(tx)) }
                        )
                    }
                }
            }
            if (editorShowing) {
                val editorBottomInset = 16.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                Box(
                    Modifier.fillMaxSize().padding(top = topContentPadding, end = 16.dp, bottom = editorBottomInset)
                        .testTag("AssetEditorPane")
                ) {
                if (editorPane != null) editorPane()
                else if (renderEditor) AssetEditorHost(
                    state, editorState, onIntent, saveResult, onAccountCreated, onDismissCreate,
                    inPane = true, onViewAccountHistory = onViewAccountHistory, draft = localDraft
                )
                }
            }
          }
        }
    } else Box(modifier) { accountList(false) }
    state.accounts.firstOrNull { it.id == statementAccountId && it.type == AccountType.CC }?.let { account ->
        StatementCycleSheet(
            account = account,
            transactions = state.transactions,
            hideAmounts = state.hideAmounts,
            onDismiss = { statementAccountId = null },
            onSetOffset = { transaction, offset -> onIntent(FinanceIntent.SetStatementCycleOffset(transaction, offset)) },
            onBatchSetOffsets = { updates -> onIntent(FinanceIntent.BatchSetStatementCycleOffsets(updates, silentToast = true)) }
        )
    }
    accountForAppPicker?.let { targetAccount ->
        AppPickerDialog(
            currentPackage = targetAccount.linkedAppPackage,
            onAppSelected = { newPkg ->
                onIntent(FinanceIntent.SaveAccount(targetAccount.copy(linkedAppPackage = newPkg)))
                accountForAppPicker = null
            },
            onDismissRequest = { accountForAppPicker = null }
        )
    }

    balanceAccount?.let { selectedAccount ->
        val liveAccount = state.accounts.firstOrNull { it.id == selectedAccount.id } ?: selectedAccount
        var targetBalanceText by remember(selectedAccount.id) {
            mutableStateOf(String.format(Locale.US, "%.2f", selectedAccount.balance))
        }
        val targetBalance = targetBalanceText.replace(",", "").toDoubleOrNull()?.takeIf { it.isFinite() }
        val delta = targetBalance?.minus(liveAccount.balance)
        AlertDialog(
            onDismissRequest = { balanceAccount = null },
            icon = { SemanticMsIcon(kind = SemanticIconKind.EDIT, playOnEnter = true, modifier = Modifier.size(24.dp)) },
            title = { Text(stringResource(com.example.vibefinance.R.string.assets_edit_balance)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = liveAccount.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(
                            R.string.assets_labeled_balance,
                            accountBalanceLabel(liveAccount), accountBalanceText(liveAccount)
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        visualTransformation = if (com.example.vibefinance.ui.preferences.LocalExperience.current.hideAmounts)
                            androidx.compose.ui.text.input.PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,

                        value = targetBalanceText,
                        onValueChange = { targetBalanceText = it },
                        label = { Text(stringResource(com.example.vibefinance.R.string.assets_new_balance)) },
                        supportingText = if (liveAccount.type == AccountType.CC) {
                            { Text(stringResource(R.string.ah_credit_balance_help)) }
                        } else null,
                        prefix = { Text("$") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        isError = targetBalanceText.isNotBlank() && targetBalance == null,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (delta != null) {
                        Text(
                            text = stringResource(
                                com.example.vibefinance.R.string.assets_balance_change,
                                String.format(Locale.US, "%+,.2f", delta)
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = stringResource(com.example.vibefinance.R.string.assets_balance_history_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                val saveInteraction = remember { MutableInteractionSource() }
                CompletePressButton(
                    onClick = {
                        val value = targetBalance ?: return@CompletePressButton
                        onIntent(FinanceIntent.SaveAccount(
                            account = liveAccount.copy(balance = value),
                            originalBalance = selectedAccount.balance
                        ))
                        balanceAccount = null
                    },
                    enabled = targetBalance != null &&
                        kotlin.math.abs(targetBalance - selectedAccount.balance) >= 0.005,
                    shapes = AppButtonDefaults.shapes(),
                ) {
                    Text(stringResource(com.example.vibefinance.R.string.assets_save_balance))
                }
            },
            dismissButton = {
                CompletePressTextButton(
                    onClick = { balanceAccount = null },
                    shapes = AppButtonDefaults.shapes(),
                ) {
                    Text(stringResource(android.R.string.cancel))
                }
            }
        )
    }

    if (renderEditor && !useInspector) {
        AssetEditorHost(state, editorState, onIntent, saveResult, onAccountCreated, onDismissCreate,
            onViewAccountHistory = onViewAccountHistory, draft = localDraft)
    }


}

/** Detail-pane key of the large-screen asset editor when it is not editing the inspected account. */
private const val ASSET_EDITOR_PANE_ID = -1L

@Composable
fun CardProtocolLogo(protocol: String?, modifier: Modifier = Modifier) {
    if (protocol == null || protocol.lowercase(Locale.US) == "none") return
    val motion = LocalExperience.current.motion
    val logoAnim = remember(protocol) { Animatable(if (motion == MotionLevel.MINIMAL) 1f else 0f) }
    EntranceEffect(protocol, motion) {
        when (motion) {
            MotionLevel.MINIMAL -> logoAnim.snapTo(1f)
            MotionLevel.REDUCED -> logoAnim.animateTo(1f, tween(460, easing = FastOutSlowInEasing))
            MotionLevel.FULL -> {
                delay(160L)
                logoAnim.animateTo(1f, VibeMotion.slowSpatial())
            }
        }
    }

    Box(modifier = modifier.height(24.dp).width(38.dp), contentAlignment = Alignment.Center) {
        when (protocol.lowercase(Locale.US)) {
            "visa" -> {
                Text(
                    text = "VISA",
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                    fontSize = 13.sp,
                    letterSpacing = 0.5.sp,
                    modifier = Modifier.graphicsLayer {
                        val p = logoAnim.value
                        alpha = p.coerceIn(0f, 1f)
                        if (motion == MotionLevel.FULL) translationX = (1f - p) * -6.dp.toPx()
                    }
                )
            }
            "mastercard" -> {
                androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                    val radius = size.height * 0.45f
                    val centerY = size.height / 2f
                    val p = logoAnim.value
                    val spread = if (motion == MotionLevel.FULL) (1f - p) * 0.14f else 0f
                    drawCircle(
                        color = Color(0xFFEB001B).copy(alpha = p.coerceIn(0f, 1f)),
                        radius = radius,
                        center = Offset(size.width * (0.35f - spread), centerY)
                    )
                    drawCircle(
                        color = Color(0xFFF79E1B).copy(alpha = 0.8f * p.coerceIn(0f, 1f)),
                        radius = radius,
                        center = Offset(size.width * (0.65f + spread), centerY)
                    )
                }
            }
            "unionpay" -> {
                Box(
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(3.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        listOf(Color(0xFFE21836), Color(0xFF00447C), Color(0xFF007B84)).forEachIndexed { idx, color ->
                            Box(
                                Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .graphicsLayer {
                                        val span = 0.55f
                                        val start = (idx / 2f) * (1f - span)
                                        val local = ((logoAnim.value - start) / span).coerceIn(0f, 1f)
                                        transformOrigin = TransformOrigin(0f, 0.5f)
                                        scaleX = local
                                        alpha = local
                                    }
                                    .background(color)
                            )
                        }
                    }
                    Text(
                        text = "UnionPay",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                        fontSize = 8.sp,
                        letterSpacing = 0.sp,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.graphicsLayer { alpha = logoAnim.value.coerceIn(0f, 1f) }
                    )
                }
            }
            "jcb" -> {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    listOf("J" to Color(0xFF0062AE), "C" to Color(0xFFD71920), "B" to Color(0xFF009639)).forEachIndexed { idx, (letter, color) ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .graphicsLayer {
                                    val span = 0.55f
                                    val start = (idx / 2f) * (1f - span)
                                    val local = ((logoAnim.value - start) / span).coerceIn(0f, 1f)
                                    scaleY = 0.5f + 0.5f * local
                                    alpha = local
                                }
                                .clip(RoundedCornerShape(3.dp))
                                .background(color),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = letter,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CardIssuerLogo(issuer: String?, modifier: Modifier = Modifier) {
    if (issuer == null || issuer.lowercase(Locale.US) == "none") return

    Box(modifier = modifier.height(28.dp).width(45.dp), contentAlignment = Alignment.Center) {
        when (issuer.lowercase(Locale.US)) {
            "boc" -> {
                androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                    val radius = size.height * 0.4f
                    val center = Offset(size.width / 2f, size.height / 2f)
                    drawCircle(color = Color(0xFFB31F24), radius = radius, center = center)
                    val squareSize = radius * 0.4f
                    drawRect(
                        color = Color.White,
                        topLeft = Offset(center.x - squareSize/2, center.y - squareSize/2),
                        size = androidx.compose.ui.geometry.Size(squareSize, squareSize)
                    )
                    drawLine(
                        color = Color.White,
                        start = Offset(center.x, center.y - radius * 0.8f),
                        end = Offset(center.x, center.y + radius * 0.8f),
                        strokeWidth = 2.dp.toPx()
                    )
                }
            }
            "hsbc" -> {
                androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val w = size.width * 0.7f
                    val h = size.height * 0.6f

                    val path = androidx.compose.ui.graphics.Path().apply {
                        moveTo(cx - w/2, cy - h/2)
                        lineTo(cx - w/6, cy)
                        lineTo(cx - w/2, cy + h/2)
                        close()
                        moveTo(cx + w/2, cy - h/2)
                        lineTo(cx + w/6, cy)
                        lineTo(cx + w/2, cy + h/2)
                        close()
                    }
                    drawPath(path, color = Color(0xFFDB0011))

                    val centerPath = androidx.compose.ui.graphics.Path().apply {
                        moveTo(cx - w/6, cy)
                        lineTo(cx, cy - h/2)
                        lineTo(cx + w/6, cy)
                        lineTo(cx, cy + h/2)
                        close()
                    }
                    drawPath(centerPath, color = Color.White)
                }
            }
            "chase" -> {
                androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val r = size.height * 0.45f

                    for (i in 0..3) {
                        drawContext.canvas.save()
                        drawContext.transform.rotate(degrees = i * 90f, pivot = Offset(cx, cy))
                        val path = androidx.compose.ui.graphics.Path().apply {
                            moveTo(cx - r * 0.15f, cy - r * 0.85f)
                            lineTo(cx + r * 0.85f, cy - r * 0.85f)
                            lineTo(cx + r * 0.85f, cy - r * 0.15f)
                            lineTo(cx + r * 0.15f, cy - r * 0.15f)
                            close()
                        }
                        drawPath(path, color = Color(0xFF117ACA))
                        drawContext.canvas.restore()
                    }
                }
            }
            "citi" -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = size.width / 2f
                        val cy = size.height * 0.45f
                        val rx = size.width * 0.35f
                        val ry = size.height * 0.2f
                        drawArc(
                            color = Color(0xFFEB001B),
                            startAngle = 180f,
                            sweepAngle = 180f,
                            useCenter = false,
                            topLeft = Offset(cx - rx, cy - ry),
                            size = androidx.compose.ui.geometry.Size(rx * 2f, ry * 2f),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
                        )
                    }
                    Text(
                        text = "citi",
                        color = Color(0xFF002D62),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
    }
}

fun Modifier.rotate3DOnTouch(): Modifier = this.composed {
    var rotationX by remember { mutableStateOf(0f) }
    var rotationY by remember { mutableStateOf(0f) }
    var shineOffsetX by remember { mutableStateOf(0f) }

    val animatedRotationX by animateFloatAsState(
        targetValue = rotationX,
        animationSpec = com.example.vibefinance.theme.VibeMotion.defaultSpatial()
    )
    val animatedRotationY by animateFloatAsState(
        targetValue = rotationY,
        animationSpec = com.example.vibefinance.theme.VibeMotion.defaultSpatial()
    )
    val animatedShineOffsetX by animateFloatAsState(
        targetValue = shineOffsetX,
        animationSpec = com.example.vibefinance.theme.VibeMotion.defaultSpatial()
    )

    this
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent()
                    val changes = event.changes
                    val isAnyPressed = changes.any { it.pressed }
                    if (isAnyPressed) {
                        val change = changes.first()
                        val width = size.width
                        val height = size.height
                        if (width > 0 && height > 0) {
                            val touchX = change.position.x
                            val touchY = change.position.y
                            val maxRotation = 10f
                            val normX = ((touchX / width.toFloat()) - 0.5f).coerceIn(-0.5f, 0.5f) * 2f
                            val normY = ((touchY / height.toFloat()) - 0.5f).coerceIn(-0.5f, 0.5f) * 2f
                            rotationX = -normY * maxRotation
                            rotationY = normX * maxRotation
                            shineOffsetX = normX * width.toFloat()
                        }
                    } else {
                        rotationX = 0f
                        rotationY = 0f
                        shineOffsetX = 0f
                    }
                }
            }
        }
        .graphicsLayer {
            this.rotationX = animatedRotationX
            this.rotationY = animatedRotationY
            cameraDistance = 16f * density
        }
        .drawWithContent {
            drawContent()
            if (animatedRotationX != 0f || animatedRotationY != 0f) {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.0f),
                            Color.White.copy(alpha = 0.12f),
                            Color.White.copy(alpha = 0.0f)
                        ),
                        start = Offset(animatedShineOffsetX - size.width * 0.4f, 0f),
                        end = Offset(animatedShineOffsetX + size.width * 0.4f, size.height)
                    ),
                    blendMode = BlendMode.SrcOver
                )
            }
        }
}

@Composable
fun rememberCardImagePainter(filePath: String?): ImageBitmap? {
    if (filePath.isNullOrEmpty()) return null
    return remember(filePath) {
        try {
            val file = File(filePath)
            if (file.exists()) {
                BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
            } else {
                null
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}

/** Rebuild crop pixels from a private file after recreation; never save bitmaps in a Bundle. */
internal fun loadCropBitmap(path: String): android.graphics.Bitmap? = try {
    BitmapFactory.decodeFile(path) ?: if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
        android.graphics.ImageDecoder.decodeBitmap(android.graphics.ImageDecoder.createSource(File(path)))
    } else null
} catch (_: Exception) {
    null
}

fun saveAndResizeImage(inputStream: java.io.InputStream, targetFile: java.io.File): Boolean {
    return try {
        val bytes = inputStream.readBytes()
        if (bytes.isEmpty()) return false

        val options = android.graphics.BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)

        val maxW = 800
        val maxH = 500
        var inSampleSize = 1
        val srcWidth = options.outWidth
        val srcHeight = options.outHeight
        if (srcWidth > maxW || srcHeight > maxH) {
            val halfWidth = srcWidth / 2
            val halfHeight = srcHeight / 2
            while ((halfWidth / inSampleSize) >= maxW && (halfHeight / inSampleSize) >= maxH) {
                inSampleSize *= 2
            }
        }

        val decodeOptions = android.graphics.BitmapFactory.Options().apply {
            inSampleSize = this@apply.inSampleSize
        }
        val bitmap = android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOptions) ?: return false

        val finalBitmap = if (bitmap.width > maxW || bitmap.height > maxH) {
            val scaled = android.graphics.Bitmap.createScaledBitmap(bitmap, maxW, maxH, true)
            if (scaled != bitmap) {
                bitmap.recycle()
            }
            scaled
        } else {
            bitmap
        }

        java.io.FileOutputStream(targetFile).use { out ->
            finalBitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 85, out)
        }
        finalBitmap.recycle()
        true
    } catch (e: Throwable) {
        e.printStackTrace()
        false
    }
}

fun saveUriToInternalStorage(context: android.content.Context, uri: Uri, fileName: String): String? {
    android.util.Log.d("VIBE_DEBUG", "saveUriToInternalStorage started for URI: $uri")
    val targetDir = File(context.filesDir, "card_backgrounds").apply { mkdirs() }
    val targetFile = File(targetDir, fileName)
    try {
        context.contentResolver.openInputStream(uri)?.use { input ->
            if (saveAndResizeImage(input, targetFile)) {
                android.util.Log.d("VIBE_DEBUG", "Successfully copied and resized via contentResolver stream to ${targetFile.absolutePath}")
                return targetFile.absolutePath
            }
        }
    } catch (e: Exception) {
        android.util.Log.e("VIBE_DEBUG", "Failed to open resolver stream, trying fallbacks...", e)

        // Fallback 1: Query MediaStore _data column
        try {
            var targetUri = uri
            val pathStr = uri.toString()
            if (pathStr.contains("com.android.providers.media.documents/document/image")) {
                val id = pathStr.substringAfter("image%3A").substringAfter("image:")
                targetUri = Uri.parse("content://media/external/images/media/$id")
                android.util.Log.d("VIBE_DEBUG", "Fallback 1: Translated document URI to MediaStore URI: $targetUri")
            }
            val projection = arrayOf("_data")
            context.contentResolver.query(targetUri, projection, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val columnIndex = cursor.getColumnIndex("_data")
                    if (columnIndex != -1) {
                        val filePath = cursor.getString(columnIndex)
                        android.util.Log.d("VIBE_DEBUG", "Fallback 1: Resolved _data path: $filePath")
                        if (!filePath.isNullOrEmpty()) {
                            val possibleFile = File(filePath)
                            if (possibleFile.exists()) {
                                possibleFile.inputStream().use { input ->
                                    if (saveAndResizeImage(input, targetFile)) {
                                        android.util.Log.d("VIBE_DEBUG", "Fallback 1: Successfully copied and resized to ${targetFile.absolutePath}")
                                        return targetFile.absolutePath
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } catch (cursorEx: Exception) {
            android.util.Log.e("VIBE_DEBUG", "Fallback 1 failed", cursorEx)
        }

        // Fallback 2: Handle primary: / primary%3A emulator document URIs
        try {
            val pathStr = uri.toString()
            android.util.Log.d("VIBE_DEBUG", "Fallback 2: Checking pathStr: $pathStr")
            if (pathStr.contains("primary%3A") || pathStr.contains("primary:")) {
                val relativePath = Uri.decode(pathStr.substringAfter("primary%3A").substringAfter("primary:"))
                val possibleFile = File("/storage/emulated/0/$relativePath")
                android.util.Log.d("VIBE_DEBUG", "Fallback 2: Checking file: ${possibleFile.absolutePath} exists = ${possibleFile.exists()}")
                if (possibleFile.exists()) {
                    possibleFile.inputStream().use { input ->
                        if (saveAndResizeImage(input, targetFile)) {
                            android.util.Log.d("VIBE_DEBUG", "Fallback 2: Successfully copied and resized to ${targetFile.absolutePath}")
                            return targetFile.absolutePath
                        }
                    }
                }
            }
        } catch (fallbackEx: Exception) {
            android.util.Log.e("VIBE_DEBUG", "Fallback 2 failed", fallbackEx)
        }

        // Fallback 3: Query display name and check standard emulator folders
        try {
            val projection = arrayOf("_display_name")
            context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIndex = cursor.getColumnIndex("_display_name")
                    if (nameIndex != -1) {
                        val displayName = cursor.getString(nameIndex)
                        android.util.Log.d("VIBE_DEBUG", "Fallback 3: Resolved _display_name: $displayName")
                        if (!displayName.isNullOrEmpty()) {
                            // Try Fallback 4: Query MediaStore by display name for a valid content URI
                            try {
                                val mediaProjection = arrayOf("_id")
                                val selection = "_display_name = ?"
                                val selectionArgs = arrayOf(displayName)
                                context.contentResolver.query(
                                    android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                                    mediaProjection,
                                    selection,
                                    selectionArgs,
                                    null
                                )?.use { mediaCursor ->
                                    if (mediaCursor.moveToFirst()) {
                                        val idIndex = mediaCursor.getColumnIndex("_id")
                                        if (idIndex != -1) {
                                            val id = mediaCursor.getLong(idIndex)
                                            val mediaUri = Uri.parse("content://media/external/images/media/$id")
                                            android.util.Log.d("VIBE_DEBUG", "Fallback 4: Found MediaStore URI for name: $mediaUri")
                                            context.contentResolver.openInputStream(mediaUri)?.use { input ->
                                                if (saveAndResizeImage(input, targetFile)) {
                                                    android.util.Log.d("VIBE_DEBUG", "Fallback 4: Successfully copied and resized to ${targetFile.absolutePath}")
                                                    return targetFile.absolutePath
                                                }
                                            }
                                        }
                                    }
                                }
                            } catch (mediaEx: Exception) {
                                android.util.Log.e("VIBE_DEBUG", "Fallback 4 failed", mediaEx)
                            }

                            // Fallback 3 filesystem check (fails under scoped storage but kept as raw legacy)
                            val possiblePaths = arrayOf(
                                "/storage/emulated/0/Download/$displayName",
                                "/storage/emulated/0/Pictures/$displayName",
                                "/storage/emulated/0/DCIM/$displayName",
                                "/storage/emulated/0/$displayName"
                            )
                            for (p in possiblePaths) {
                                val possibleFile = File(p)
                                android.util.Log.d("VIBE_DEBUG", "Fallback 3: Checking path: $p exists = ${possibleFile.exists()}")
                                if (possibleFile.exists()) {
                                    possibleFile.inputStream().use { input ->
                                        if (saveAndResizeImage(input, targetFile)) {
                                            android.util.Log.d("VIBE_DEBUG", "Fallback 3: Successfully copied and resized to ${targetFile.absolutePath}")
                                            return targetFile.absolutePath
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } catch (nameEx: Exception) {
            android.util.Log.e("VIBE_DEBUG", "Fallback 3 failed", nameEx)
        }
    }
    return null
}

fun cropAndSaveCardBackground(
    sourceBitmap: android.graphics.Bitmap,
    rotation: Int,
    zoom: Float,
    offsetX: Float,
    offsetY: Float,
    targetFile: java.io.File
): Boolean {
    return try {
        val matrix = android.graphics.Matrix().apply {
            if (rotation != 0) {
                postRotate(rotation.toFloat())
            }
        }
        val rotated = android.graphics.Bitmap.createBitmap(
            sourceBitmap, 0, 0, sourceBitmap.width, sourceBitmap.height, matrix, true
        )

        val W = rotated.width.toFloat()
        val H = rotated.height.toFloat()
        val targetAspect = 1.6f

        val cropW: Float
        val cropH: Float
        if (W / H > targetAspect) {
            cropH = H / zoom
            cropW = cropH * targetAspect
        } else {
            cropW = W / zoom
            cropH = cropW / targetAspect
        }

        val maxShiftX = (W - cropW) / 2f
        val maxShiftY = (H - cropH) / 2f

        val centerX = W / 2f + offsetX * maxShiftX
        val centerY = H / 2f + offsetY * maxShiftY

        val startX = (centerX - cropW / 2f).coerceIn(0f, W - cropW)
        val startY = (centerY - cropH / 2f).coerceIn(0f, H - cropH)

        val cropped = android.graphics.Bitmap.createBitmap(
            rotated,
            startX.toInt(),
            startY.toInt(),
            cropW.toInt(),
            cropH.toInt()
        )

        val scaled = android.graphics.Bitmap.createScaledBitmap(cropped, 800, 500, true)

        java.io.FileOutputStream(targetFile).use { out ->
            scaled.compress(android.graphics.Bitmap.CompressFormat.JPEG, 85, out)
        }

        if (rotated != sourceBitmap) rotated.recycle()
        cropped.recycle()
        scaled.recycle()
        true
    } catch (e: Throwable) {
        e.printStackTrace()
        false
    }
}

fun Modifier.drawCardBackground(
    bitmap: ImageBitmap?,
    themeName: String?,
    patternName: String?,
    isDark: Boolean,
    offsetX: Float = 0f,
    offsetY: Float = 0f,
    scale: Float = 1f,
    customBrush: Brush? = null
): Modifier = this.drawBehind {
    // 1. Draw theme gradient
    val gradient = customBrush ?: getCardGradient(themeName, isDark)
    drawRect(brush = gradient)

    // 2. Draw custom background image with crop, scale, and offset
    if (bitmap != null) {
        val srcW = bitmap.width.toFloat()
        val srcH = bitmap.height.toFloat()
        val dstW = size.width
        val dstH = size.height

        if (srcW > 0f && srcH > 0f && dstW > 0f && dstH > 0f) {
            val shiftX = offsetX * (dstW * 0.4f)
            val shiftY = offsetY * (dstH * 0.4f)

            val reqW = dstW + 2f * kotlin.math.abs(shiftX)
            val reqH = dstH + 2f * kotlin.math.abs(shiftY)
            val coverScale = maxOf(reqW / srcW, reqH / srcH)
            val finalScale = coverScale * scale.coerceIn(0.5f, 3.0f)

            val scaledW = srcW * finalScale
            val scaledH = srcH * finalScale

            val transX = (dstW - scaledW) / 2f + shiftX
            val transY = (dstH - scaledH) / 2f + shiftY

            drawImage(
                image = bitmap,
                dstOffset = IntOffset(transX.roundToInt(), transY.roundToInt()),
                dstSize = IntSize(scaledW.roundToInt(), scaledH.roundToInt())
            )
        }
    }

    // 3. Draw pattern overlays
    if (patternName != null && patternName.lowercase(Locale.US) != "none") {
        when (patternName.lowercase(Locale.US)) {
            "cyber grid" -> {
                val step = 12.dp.toPx()
                val strokeWidth = 0.8f.dp.toPx()
                var y = 0f
                while (y < size.height) {
                    drawLine(
                        color = Color.White.copy(alpha = 0.08f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = strokeWidth
                    )
                    y += step
                }
                var x = 0f
                while (x < size.width) {
                    drawLine(
                        color = Color.White.copy(alpha = 0.08f),
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = strokeWidth
                    )
                    x += step
                }
            }
            "neon waves" -> {
                val wavePath1 = androidx.compose.ui.graphics.Path().apply {
                    moveTo(0f, size.height * 0.7f)
                    cubicTo(
                        size.width * 0.25f, size.height * 0.5f,
                        size.width * 0.75f, size.height * 0.9f,
                        size.width, size.height * 0.6f
                    )
                }
                drawPath(
                    path = wavePath1,
                    color = Color.White.copy(alpha = 0.12f),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
                )

                val wavePath2 = androidx.compose.ui.graphics.Path().apply {
                    moveTo(0f, size.height * 0.4f)
                    cubicTo(
                        size.width * 0.3f, size.height * 0.7f,
                        size.width * 0.7f, size.height * 0.3f,
                        size.width, size.height * 0.5f
                    )
                }
                drawPath(
                    path = wavePath2,
                    color = Color.White.copy(alpha = 0.1f),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5f.dp.toPx())
                )
            }
            "geometric mesh" -> {
                val w = size.width
                val h = size.height
                val poly1 = androidx.compose.ui.graphics.Path().apply {
                    moveTo(0f, 0f)
                    lineTo(w * 0.6f, 0f)
                    lineTo(w * 0.3f, h * 0.8f)
                    close()
                }
                drawPath(path = poly1, color = Color.White.copy(alpha = 0.05f))

                val poly2 = androidx.compose.ui.graphics.Path().apply {
                    moveTo(w, h)
                    lineTo(w * 0.4f, h)
                    lineTo(w * 0.7f, h * 0.2f)
                    close()
                }
                drawPath(path = poly2, color = Color.White.copy(alpha = 0.06f))

                val poly3 = androidx.compose.ui.graphics.Path().apply {
                    moveTo(w, 0f)
                    lineTo(w * 0.5f, h * 0.5f)
                    lineTo(w, h * 0.6f)
                    close()
                }
                drawPath(path = poly3, color = Color.White.copy(alpha = 0.04f))
            }
        }
    }
}

fun createTestBgIfNeeded(context: android.content.Context) {
    val testFile = File(context.filesDir, "card_backgrounds/test_bg.png")
    if (!testFile.exists()) {
        try {
            val targetDir = File(context.filesDir, "card_backgrounds").apply { mkdirs() }
            val bitmap = android.graphics.Bitmap.createBitmap(800, 500, android.graphics.Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(bitmap)
            val paint = android.graphics.Paint()
            val gradient = android.graphics.LinearGradient(
                0f, 0f, 800f, 500f,
                android.graphics.Color.parseColor("#FF0F7B"),
                android.graphics.Color.parseColor("#F89B29"),
                android.graphics.Shader.TileMode.CLAMP
            )
            paint.shader = gradient
            canvas.drawRect(0f, 0f, 800f, 500f, paint)
            java.io.FileOutputStream(testFile).use { out ->
                bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
            }
        } catch (e: java.lang.Exception) {
            e.printStackTrace()
        }
    }
}


fun createSampleCardBitmap(context: android.content.Context): android.graphics.Bitmap {
    val sampleFile = File(context.filesDir, "card_backgrounds/sample_card_bg.png")
    if (sampleFile.exists()) {
        val bmp = BitmapFactory.decodeFile(sampleFile.absolutePath)
        if (bmp != null) return bmp
    }
    createTestBgIfNeeded(context)
    val fallbackFile = File(context.filesDir, "card_backgrounds/sample_card_bg.png")
    if (fallbackFile.exists()) {
        val bmp = BitmapFactory.decodeFile(fallbackFile.absolutePath)
        if (bmp != null) return bmp
    }
    val bitmap = android.graphics.Bitmap.createBitmap(800, 500, android.graphics.Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    val paint = android.graphics.Paint().apply {
        shader = android.graphics.LinearGradient(
            0f, 0f, 800f, 500f,
            android.graphics.Color.parseColor("#1A2980"),
            android.graphics.Color.parseColor("#26D0CE"),
            android.graphics.Shader.TileMode.CLAMP
        )
    }
    canvas.drawRect(0f, 0f, 800f, 500f, paint)
    return bitmap
}

@Composable
fun AccountAppRedirectButton(
    packageName: String,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 26.dp,
    shapeRadius: Dp = 7.dp,
    onLongClick: (() -> Unit)? = null
) {
    if (packageName.isBlank() || packageName.equals("none", ignoreCase = true)) return
    val context = LocalContext.current
    val appIcon = key(context, packageName) {
        produceState<Bitmap?>(null) {
            value = loadAccountAppIcon(context, packageName)
        }.value
    } ?: return
    val hapticView = androidx.compose.ui.platform.LocalView.current
    val shape = RoundedCornerShape(shapeRadius)
    val notInstalledMsg = stringResource(com.example.vibefinance.R.string.assets_linked_app_not_installed)

    Surface(
        modifier = modifier
            .size(sizeDp)
            .bouncyClickable(
                shape = shape,
                onClick = {
                    com.example.vibefinance.util.VibeHaptics.selection(hapticView)
                    val launched = LocalAppManager.launchApp(context, packageName)
                    if (!launched) {
                        Toast.makeText(context, notInstalledMsg, Toast.LENGTH_SHORT).show()
                    }
                },
                onLongClick = onLongClick?.let { action ->
                    {
                        com.example.vibefinance.util.VibeHaptics.heavyLongPress(hapticView)
                        action()
                    }
                }
            ),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.85f),
        border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
    ) {
        Image(
            bitmap = appIcon.asImageBitmap(),
            contentDescription = null,
            modifier = Modifier.fillMaxSize().padding(1.5.dp),
            contentScale = ContentScale.Fit
        )
    }
}

@Composable
fun AppPickerDialog(
    currentPackage: String?,
    onAppSelected: (String?) -> Unit,
    onDismissRequest: () -> Unit,
    title: String? = null,
    subtitle: String? = null,
    loadApps: suspend (Context) -> List<InstalledAppInfo> = LocalAppManager::loadInstalledApps,
    loadIcon: suspend (Context, String) -> Bitmap? = ::loadAccountAppIcon
) {
    val context = LocalContext.current
    val appLocale = LocalConfiguration.current.locales[0]
    var retryGeneration by remember { mutableStateOf(0) }
    // Show the dialog first. PackageManager scanning and icon decoding must not block composition.
    val catalogResult by produceState<Result<List<InstalledAppInfo>>?>(
        initialValue = null, context, retryGeneration
    ) {
        value = null
        value = try {
            Result.success(loadApps(context))
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            Result.failure(failure)
        }
    }
    val installedApps = catalogResult?.getOrNull().orEmpty()
    var searchQuery by remember { mutableStateOf("") }

    val filteredApps = remember(searchQuery, installedApps, appLocale) {
        val q = searchQuery.trim().lowercase(appLocale)
        if (q.isBlank()) {
            installedApps
        } else {
            installedApps.filter {
                it.appName.lowercase(appLocale).contains(q) ||
                it.packageName.lowercase(Locale.US).contains(q)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        shape = RoundedCornerShape(26.dp),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title ?: stringResource(com.example.vibefinance.R.string.assets_linked_app_dialog_title),
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = subtitle ?: stringResource(com.example.vibefinance.R.string.assets_linked_app_long_press_tip),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(stringResource(com.example.vibefinance.R.string.assets_linked_app_search_placeholder)) },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = stringResource(R.string.ah_clear_search), modifier = Modifier.size(16.dp))
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("QuickLaunchAppSearch")
                )

                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f, fill = false)
                        .testTag("QuickLaunchAppList"),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (catalogResult?.isSuccess == true && !currentPackage.isNullOrBlank() &&
                        !currentPackage.equals("none", ignoreCase = true) && installedApps.none { it.packageName == currentPackage }) {
                        item(key = "unavailable-saved-app") {
                            Text(
                                text = stringResource(R.string.backup_saved_app_unavailable, currentPackage),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(8.dp).testTag("QuickLaunchUnavailableApp")
                            )
                        }
                    }
                    if (searchQuery.isBlank()) {
                        // Option: None / Disable ("none")
                        item {
                            val isNoneSelected = currentPackage == null || currentPackage.equals("none", ignoreCase = true)
                            val noneInteraction = remember { MutableInteractionSource() }
                            val isNonePressed by noneInteraction.collectIsPressedAsState()
                            val noneShape = com.example.vibefinance.ui.main.rememberConnectedListRowShape(
                                isFirst = true,
                                isLast = true,
                                isSelected = isNoneSelected,
                                isPressed = isNonePressed
                            )
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bouncyClickable(
                                        shape = noneShape,
                                        interactionSource = noneInteraction,
                                        onClick = {
                                            onAppSelected("none")
                                            onDismissRequest()
                                        }
                                    ),
                                shape = noneShape,
                                color = if (isNoneSelected) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f)
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.size(36.dp).clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.error.copy(alpha = 0.15f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.Block, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(com.example.vibefinance.R.string.assets_linked_app_none),
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        Text(
                                            text = stringResource(com.example.vibefinance.R.string.assets_linked_app_none_desc),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (isNoneSelected) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }

                        item {
                            Text(
                                text = stringResource(com.example.vibefinance.R.string.assets_linked_app_installed_list),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                            )
                        }
                    }

                    if (catalogResult == null) {
                        item {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                LoadingIndicator(
                                    modifier = Modifier.size(48.dp).testTag("QuickLaunchAppLoading")
                                )
                            }
                        }
                    } else if (catalogResult?.isFailure == true) {
                        item {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(stringResource(com.example.vibefinance.R.string.assets_linked_app_load_failed))
                                CompletePressTextButton(
                                    onClick = { retryGeneration++ },
                                    shapes = AppButtonDefaults.shapes(),
                                ) {
                                    Text(stringResource(com.example.vibefinance.R.string.assets_linked_app_retry))
                                }
                            }
                        }
                    } else if (filteredApps.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(com.example.vibefinance.R.string.assets_linked_app_empty),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        itemsIndexed(filteredApps, key = { _, app -> app.packageName }) { index, app ->
                            // LazyColumn requests only composed rows; icons arrive independently of labels.
                            val iconState = produceState<Bitmap?>(app.iconBitmap, context, app.packageName) {
                                value = loadIcon(context, app.packageName)
                            }
                            val iconBitmap = iconState.value
                            val isSelected = currentPackage == app.packageName
                            val itemInteraction = remember { MutableInteractionSource() }
                            val isItemPressed by itemInteraction.collectIsPressedAsState()
                            val appRowShape = com.example.vibefinance.ui.main.rememberConnectedListRowShape(
                                isFirst = index == 0,
                                isLast = index == filteredApps.lastIndex,
                                isSelected = isSelected,
                                isPressed = isItemPressed
                            )
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bouncyClickable(
                                        shape = appRowShape,
                                        interactionSource = itemInteraction,
                                        onClick = {
                                            onAppSelected(app.packageName)
                                            onDismissRequest()
                                        }
                                    ),
                                shape = appRowShape,
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    if (iconBitmap != null) {
                                        Image(
                                            bitmap = iconBitmap.asImageBitmap(),
                                            contentDescription = app.appName,
                                            modifier = Modifier.size(36.dp).clip(RoundedCornerShape(8.dp)),
                                            contentScale = ContentScale.Fit
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier.size(36.dp).clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.surfaceContainerHighest),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = app.appName,
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = app.packageName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (isSelected) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            CompletePressTextButton(
                onClick = onDismissRequest,
                shapes = AppButtonDefaults.shapes(),
            ) {
                Text(stringResource(android.R.string.cancel))
            }
        }
    )
}

private suspend fun loadAccountAppIcon(context: Context, packageName: String): Bitmap? =
    withContext(Dispatchers.IO) { LocalAppManager.getAppIcon(context, packageName) }

@Composable
private fun accountSelectionColor(selected: Boolean, resting: Color, active: Color): Color =
    animateColorAsState(
        if (selected) active else resting,
        animationSpec = if (LocalExperience.current.motion == MotionLevel.MINIMAL) snap() else VibeMotion.fastEffects(),
        label = "account selection"
    ).value

@Composable
private fun accountOutline(selected: Boolean, resting: Color) = BorderStroke(
    animateDpAsState(
        if (selected) 2.dp else 0.8.dp,
        animationSpec = if (LocalExperience.current.motion == MotionLevel.FULL) VibeMotion.fastSpatial() else snap(),
        label = "account outline"
    ).value,
    accountSelectionColor(selected, resting, MaterialTheme.colorScheme.primary)
)

@Composable
private fun rememberApproachingDue(
    account: AccountEntity,
    nowMillis: Long? = null,
): Pair<Int, Int>? {
    if (account.type != AccountType.CC) return null
    val now = nowMillis ?: rememberFinancialNow()
    val calc = remember(now) {
        CreditCardCycleCalculator(Clock.fixed(Instant.ofEpochMilli(now), ZoneId.systemDefault()))
    }
    return calc.nextDue(account)?.let { due ->
        ChronoUnit.DAYS.between(calc.today, due).toInt()
            .takeIf { it in 0..7 }
            ?.let { days -> days to due.dayOfMonth }
    }
}

private fun assetBoundsTransform(motion: MotionLevel): BoundsTransform =
    BoundsTransform { _, _ ->
        when (motion) {
            MotionLevel.FULL -> VibeMotion.slowSpatial()
            MotionLevel.REDUCED -> VibeMotion.defaultEffects()
            MotionLevel.MINIMAL -> snap()
        }
    }

@Composable
private fun Modifier.assetSecondaryEnterExit(
    slideDirection: Int = 1,
): Modifier {
    val scope = LocalSharedContentScope.current ?: return this
    val motion = LocalExperience.current.motion
    if (motion == MotionLevel.MINIMAL) return this
    return with(scope) {
        this@assetSecondaryEnterExit.animateEnterExit(
            enter = if (motion == MotionLevel.FULL && slideDirection != 0) {
                fadeIn(VibeMotion.defaultEffects()) + slideInVertically(VibeMotion.defaultSpatial()) { slideDirection * (it / 3) }
            } else {
                fadeIn(VibeMotion.defaultEffects())
            },
            exit = if (motion == MotionLevel.FULL && slideDirection != 0) {
                fadeOut(VibeMotion.fastEffects()) + slideOutVertically(VibeMotion.fastSpatial()) { slideDirection * (it / 4) }
            } else {
                fadeOut(VibeMotion.fastEffects())
            },
            label = "assetSecondaryEnterExit"
        )
    }
}

@Composable
internal fun CompactAccountRow(
    account: AccountEntity,
    transactions: List<com.example.vibefinance.data.entity.TransactionEntity> = emptyList(),
    isFirstInGroup: Boolean,
    isLastInGroup: Boolean,
    isSelected: Boolean = false,
    onEditClick: () -> Unit,
    onBalanceClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onShowStatement: () -> Unit = {},
    onPickApp: (AccountEntity) -> Unit = {},
    modifier: Modifier = Modifier,
    onEditWithBounds: ((Rect?) -> Unit)? = null,
    nowMillis: Long? = null,
    overrideShape: RoundedCornerShape? = null,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    var itemBounds by remember { mutableStateOf<Rect?>(null) }
    val isPressed by interactionSource.collectIsPressedAsState()
    val motion = LocalExperience.current.motion
    val boundsTransform = remember(motion) { assetBoundsTransform(motion) }
    val localRowShape = com.example.vibefinance.ui.main.rememberGroupedListRowShape(
        isFirst = isFirstInGroup,
        isLast = isLastInGroup,
        isSelected = isSelected,
        isPressed = isPressed
    )
    val rowShape = overrideShape ?: localRowShape
    val sharedContainerEnter = if (motion == MotionLevel.REDUCED) fadeIn(VibeMotion.defaultEffects()) else EnterTransition.None
    val sharedContainerExit = if (motion == MotionLevel.REDUCED) fadeOut(VibeMotion.fastEffects()) else ExitTransition.None
    val sharedTextEnter = fadeIn(snap())
    val sharedTextExit = fadeOut(snap())
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val displayName = account.displayName()
    val last4 = account.realLastFour()
    val accent = accountAccent(account.type, account.accentColorKey)
    val approachingDue = rememberApproachingDue(account, nowMillis)
    val rawAmount = accountBalanceText(account)
    val displayedAmount = if (LocalExperience.current.hideAmounts) redactAmounts(rawAmount) else rawAmount
    val amountColor = if (account.type == AccountType.CC && account.balance > 0) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val accentBarColor = if (account.type == AccountType.CC && account.accentColorKey == null) {
        accent.background
    } else {
        accent.foreground
    }
    val restingBorder = if (account.accentColorKey == null) {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.45f else 0.55f)
    } else {
        accent.foreground.copy(alpha = if (isDark) 0.36f else 0.42f)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 1.5.dp)
            .sharedTransitionBounds(
                key = "asset-card-container:${account.id}",
                remeasure = true,
                enter = sharedContainerEnter,
                exit = sharedContainerExit,
                boundsTransform = boundsTransform,
                zIndexInOverlay = 0f,
                clipShape = rowShape,
            )
            .testTag("CompactAccountRow_${account.id}")
            .onGloballyPositioned { coords ->
                if (coords.isAttached) itemBounds = coords.boundsInRoot()
            }
            .bouncyClickable(
                shape = rowShape,
                interactionSource = interactionSource,
                onClick = { onEditWithBounds?.invoke(itemBounds) ?: onEditClick() }
            ),
        shape = rowShape,
        color = accountSelectionColor(
            isSelected,
            MaterialTheme.colorScheme.surfaceContainer,
            MaterialTheme.colorScheme.secondaryContainer
        ),
        border = accountOutline(isSelected, restingBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 68.dp)
                .padding(start = 14.dp, end = 2.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .height(32.dp)
                    .assetSecondaryEnterExit(slideDirection = -1)
                    .clip(RoundedCornerShape(2.dp))
                    .background(accentBarColor.copy(alpha = if (isDark) 0.90f else 0.95f))
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = displayName,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .sharedTransitionBounds(
                                key = "asset-name:${account.id}",
                                enter = sharedTextEnter,
                                exit = sharedTextExit,
                                boundsTransform = boundsTransform,
                                zIndexInOverlay = 1f,
                            )
                            .testTag("AssetName_${account.id}"),
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (approachingDue != null) {
                        val (days, dueDay) = approachingDue
                        val dueDesc = if (days == 0) {
                            stringResource(R.string.ah_due_today)
                        } else {
                            stringResource(R.string.cycle_due_in, dueDay, days)
                        }
                        val tabEntrance = LocalTabContentEntranceState.current
                        val pulseKey = "asset-due-pulse:${account.id}"
                        val pulse = remember { Animatable(1f) }
                        EntranceEffect(days, motion) {
                            if (days <= 3 && motion == MotionLevel.FULL && tabEntrance?.revealed?.get(pulseKey) != true) {
                                delay(260L)
                                repeat(2) {
                                    pulse.animateTo(1.12f, tween(240, easing = FastOutSlowInEasing))
                                    pulse.animateTo(1f, VibeMotion.defaultSpatial())
                                }
                                tabEntrance?.revealed?.set(pulseKey, true)
                            } else {
                                pulse.snapTo(1f)
                            }
                        }
                        Icon(
                            imageVector = Icons.Default.WarningAmber,
                            contentDescription = dueDesc,
                            tint = if (days <= 3) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier
                                .sharedTransitionElement(
                                    key = "asset-due-warning:${account.id}",
                                    boundsTransform = boundsTransform,
                                    zIndexInOverlay = 1f,
                                )
                                .size(15.dp)
                                .testTag("CompactDueWarning_${account.id}")
                                .graphicsLayer {
                                    val s = pulse.value
                                    scaleX = s
                                    scaleY = s
                                }
                        )
                    }
                }
                if (last4 != null) {
                    Text(
                        text = "•••• $last4",
                        modifier = Modifier
                            .sharedTransitionBounds(
                                key = "asset-last4:${account.id}",
                                enter = sharedTextEnter,
                                exit = sharedTextExit,
                                boundsTransform = boundsTransform,
                                zIndexInOverlay = 1f,
                            )
                            .testTag("AssetLast4_${account.id}"),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .widthIn(min = 64.dp, max = 148.dp)
                    .testTag("AccountBalance_${account.id}")
            ) {
                Text(
                    text = accountBalanceLabel(account),
                    modifier = Modifier
                        .sharedTransitionBounds(
                            key = "asset-balance-label:${account.id}",
                            alignment = Alignment.CenterEnd,
                            enter = sharedTextEnter,
                            exit = sharedTextExit,
                            boundsTransform = boundsTransform,
                            zIndexInOverlay = 1f,
                        )
                        .testTag("AssetBalanceLabel_${account.id}"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                androidx.compose.material3.Text(
                    text = displayedAmount,
                    modifier = Modifier
                        .sharedTransitionBounds(
                            key = "asset-balance-amount:${account.id}",
                            alignment = Alignment.CenterEnd,
                            enter = sharedTextEnter,
                            exit = sharedTextExit,
                            boundsTransform = boundsTransform,
                            zIndexInOverlay = 1f,
                        )
                        .testTag("AssetBalanceAmount_${account.id}"),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 15.5.sp,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontFeatureSettings = "tnum",
                        letterSpacing = (-0.3).sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = amountColor,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip,
                    autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = 15.5.sp, stepSize = 0.5.sp)
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                CompactAccountAction(
                    kind = SemanticIconKind.EDIT,
                    sharedKey = "asset-edit-icon:${account.id}",
                    iconTag = "AssetEditIcon_${account.id}",
                    boundsTransform = boundsTransform,
                    contentDescription = stringResource(com.example.vibefinance.R.string.assets_edit_balance),
                    onClick = onBalanceClick
                )
                CompactAccountAction(
                    kind = SemanticIconKind.HISTORY,
                    sharedKey = "asset-history-icon:${account.id}",
                    iconTag = "AssetHistoryIcon_${account.id}",
                    boundsTransform = boundsTransform,
                    contentDescription = stringResource(com.example.vibefinance.R.string.assets_view_history),
                    onClick = onHistoryClick
                )
            }
        }
    }
}

@Composable
private fun CompactAccountAction(
    kind: SemanticIconKind,
    sharedKey: String,
    iconTag: String,
    boundsTransform: BoundsTransform,
    contentDescription: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    var tapCount by remember { mutableIntStateOf(0) }
    androidx.compose.material3.IconButton(
        onClick = {
            tapCount++
            onClick()
        },
        interactionSource = interactionSource,
        modifier = Modifier.size(48.dp)
    ) {
        SemanticMsIcon(
            kind = kind,
            pressed = isPressed,
            trigger = tapCount,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            contentDescription = contentDescription,
            modifier = Modifier
                .sharedTransitionElement(
                    key = sharedKey,
                    boundsTransform = boundsTransform,
                    zIndexInOverlay = 1f,
                )
                .testTag(iconTag)
                .size(20.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExpressiveAccountListItem(
    account: AccountEntity,
    transactions: List<com.example.vibefinance.data.entity.TransactionEntity> = emptyList(),
    onEditClick: () -> Unit,
    onBalanceClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onPickApp: (AccountEntity) -> Unit = {},
    modifier: Modifier = Modifier,
    onEditWithBounds: ((Rect?) -> Unit)? = null,
    onEditButtonWithBounds: ((Rect?) -> Unit)? = null,
    onShowStatement: (() -> Unit)? = null,
    isSelected: Boolean = false,
    nowMillis: Long? = null,
    overrideShape: RoundedCornerShape? = null,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    var itemBounds by remember { mutableStateOf<Rect?>(null) }
    val isCC = account.type == AccountType.CC
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val motion = LocalExperience.current.motion
    val boundsTransform = remember(motion) { assetBoundsTransform(motion) }
    val isPressed by interactionSource.collectIsPressedAsState()
    val localDetailedCorner by animateDpAsState(
        targetValue = if (isPressed) 22.dp else 28.dp,
        animationSpec = if (motion == MotionLevel.FULL) VibeMotion.fastSpatial() else snap(),
        label = "detailedCardCorner"
    )
    val cardShape = overrideShape ?: remember(localDetailedCorner) { RoundedCornerShape(localDetailedCorner) }
    val sharedContainerEnter = if (motion == MotionLevel.REDUCED) fadeIn(VibeMotion.defaultEffects()) else EnterTransition.None
    val sharedContainerExit = if (motion == MotionLevel.REDUCED) fadeOut(VibeMotion.fastEffects()) else ExitTransition.None
    val sharedTextEnter = fadeIn(snap())
    val sharedTextExit = fadeOut(snap())
    val isHidden = LocalExperience.current.hideAmounts

    val accent = accountAccent(account.type, account.accentColorKey)
    val displayName = account.displayName()
    val last4 = account.realLastFour()
    val customImage = rememberAccountThumbnail(account.cardImageUri)
    val hasCustomTheme = customImage == null && isCustomGradientCardTheme(account.cardTheme)
    val themeColors = remember(account.cardTheme, isDark) {
        getCardThemeColors(account.cardTheme, isDark)
    }
    val primaryContentColor = if (hasCustomTheme) Color.White else MaterialTheme.colorScheme.onSurface
    val secondaryContentColor = if (hasCustomTheme) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
    val textShadow = if (customImage != null || hasCustomTheme) {
        Shadow(
            color = Color.Black.copy(alpha = if (isDark || hasCustomTheme) 0.40f else 0.22f),
            offset = Offset(0f, 1.5f),
            blurRadius = 4f
        )
    } else null
    val cardTypeName = accountTypeDisplayLabel(account.type)
    val approachingDue = rememberApproachingDue(account, nowMillis)
    val utilizationRatio: Float? = if (isCC) {
        val now = nowMillis ?: rememberFinancialNow()
        val calc = remember(now) {
            CreditCardCycleCalculator(Clock.fixed(Instant.ofEpochMilli(now), ZoneId.systemDefault()))
        }
        remember(account, transactions, now) { calc.metrics(account, transactions).utilization }
    } else null
    val rawAmount = accountBalanceText(account)
    val displayedAmount = if (isHidden) redactAmounts(rawAmount) else rawAmount
    val amountColor = if (isCC && account.balance > 0) {
        if (isDark || hasCustomTheme) Color(0xFFFFB3AD) else MaterialTheme.colorScheme.error
    } else primaryContentColor

    val restingBorder = when {
        hasCustomTheme -> Color.White.copy(alpha = 0.16f)
        account.accentColorKey == null -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.35f else 0.45f)
        else -> accent.foreground.copy(alpha = 0.40f)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .sharedTransitionBounds(
                key = "asset-card-container:${account.id}",
                remeasure = true,
                enter = sharedContainerEnter,
                exit = sharedContainerExit,
                boundsTransform = boundsTransform,
                zIndexInOverlay = 0f,
                clipShape = cardShape,
            )
            .testTag("DetailedAccountCard_${account.id}")
            .onGloballyPositioned { coords ->
                if (coords.isAttached) itemBounds = coords.boundsInRoot()
            }
            .bouncyClickable(shape = cardShape, interactionSource = interactionSource, onClick = {
                onEditWithBounds?.invoke(itemBounds) ?: onEditClick()
            }),
        shape = cardShape,
        color = accountSelectionColor(
            isSelected,
            MaterialTheme.colorScheme.surfaceContainerHighest.copy(
                alpha = if (customImage != null) (if (isDark) 0.22f else 0.30f) else (if (isDark) 0.65f else 0.90f)
            ),
            MaterialTheme.colorScheme.secondaryContainer
        ),
        border = accountOutline(isSelected, restingBorder),
        shadowElevation = 0.dp
    ) {
        Box(modifier = Modifier.fillMaxWidth().heightIn(min = 176.dp)) {
            if (hasCustomTheme) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .assetSecondaryEnterExit(slideDirection = 0)
                        .clip(cardShape)
                        .background(Brush.verticalGradient(listOf(themeColors.first, themeColors.second)))
                )
            }
            if (customImage != null) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .assetSecondaryEnterExit(slideDirection = 0)
                        .clip(cardShape)
                        .drawBehind {
                            val srcW = customImage.width.toFloat()
                            val srcH = customImage.height.toFloat()
                            val dstW = size.width
                            val dstH = size.height
                            if (srcW > 0f && srcH > 0f && dstW > 0f && dstH > 0f) {
                                val shiftX = account.cardBgOffsetX * (dstW * 0.4f)
                                val shiftY = account.cardBgOffsetY * (dstH * 0.4f)
                                val reqW = dstW + 2f * kotlin.math.abs(shiftX)
                                val reqH = dstH + 2f * kotlin.math.abs(shiftY)
                                val coverScale = maxOf(reqW / srcW, reqH / srcH)
                                val finalScale = coverScale * account.cardBgScale.coerceIn(0.5f, 3.0f)
                                val scaledW = srcW * finalScale
                                val scaledH = srcH * finalScale
                                val transX = (dstW - scaledW) / 2f + shiftX
                                val transY = (dstH - scaledH) / 2f + shiftY
                                drawImage(
                                    image = customImage,
                                    dstOffset = IntOffset(transX.roundToInt(), transY.roundToInt()),
                                    dstSize = IntSize(scaledW.roundToInt(), scaledH.roundToInt()),
                                    alpha = if (isDark) 0.70f else 0.64f
                                )
                            }
                        }
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(cardShape)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.22f else 0.28f),
                                    MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = if (isDark) 0.45f else 0.52f)
                                )
                            )
                        )
                )
            } else {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(cardShape)
                        .assetSecondaryEnterExit(slideDirection = 1),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Text(
                        text = account.localizedWatermarkText(),
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 62.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = (-2).sp,
                            fontFamily = JetBrainsMonoFontFamily
                        ),
                        color = when {
                            hasCustomTheme -> Color.White.copy(alpha = 0.12f)
                            isDark -> Color.White.copy(alpha = 0.06f)
                            else -> accent.foreground.copy(alpha = 0.07f)
                        },
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Clip,
                        modifier = Modifier.graphicsLayer {
                            translationX = 16.dp.toPx()
                            translationY = 4.dp.toPx()
                        }
                    )
                }
            }
            val infoInteraction = remember { MutableInteractionSource() }
            val infoPressed by infoInteraction.collectIsPressedAsState()
            val infoTilt by animateFloatAsState(
                targetValue = if (infoPressed && motion == MotionLevel.FULL) 14f else 0f,
                animationSpec = if (motion == MotionLevel.FULL) VibeMotion.fastSpatial() else tween(80),
                label = "accountInfoTilt"
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 176.dp)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    // Header: issuer logo, account name, masked last four digits (+ trailing space for Info button)
                    Row(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 28.dp).padding(end = 40.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (customImage != null) {
                                Box(Modifier.assetSecondaryEnterExit(slideDirection = -1)) {
                                    AccountCardThumbnail(account = account, bitmap = customImage, compact = true)
                                }
                            } else if (account.cardIssuer != null && account.cardIssuer != "none") {
                                Surface(
                                    modifier = Modifier.size(26.dp).assetSecondaryEnterExit(slideDirection = -1),
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (hasCustomTheme) Color.White.copy(alpha = 0.16f) else accent.background,
                                    border = BorderStroke(0.8.dp, if (hasCustomTheme) Color.White.copy(alpha = 0.25f) else accent.foreground.copy(alpha = 0.22f))
                                ) {
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        CardIssuerLogo(issuer = account.cardIssuer, modifier = Modifier.size(17.dp))
                                    }
                                }
                            }
                            Text(
                                text = displayName,
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .sharedTransitionBounds(
                                        key = "asset-name:${account.id}",
                                        enter = sharedTextEnter,
                                        exit = sharedTextExit,
                                        boundsTransform = boundsTransform,
                                        zIndexInOverlay = 1f,
                                    )
                                    .testTag("AssetName_${account.id}"),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 17.sp,
                                    letterSpacing = (-0.2).sp,
                                    shadow = textShadow
                                ),
                                fontWeight = FontWeight.Bold,
                                color = primaryContentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (last4 != null) {
                                Text(
                                    text = "•••• $last4",
                                    modifier = Modifier
                                        .sharedTransitionBounds(
                                            key = "asset-last4:${account.id}",
                                            enter = sharedTextEnter,
                                            exit = sharedTextExit,
                                            boundsTransform = boundsTransform,
                                            zIndexInOverlay = 1f,
                                        )
                                        .testTag("AssetLast4_${account.id}"),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = secondaryContentColor,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                        account.linkedAppPackage?.let { packageName ->
                            Box(Modifier.assetSecondaryEnterExit(slideDirection = -1)) {
                                AccountAppRedirectButton(
                                    packageName = packageName,
                                    sizeDp = 24.dp,
                                    shapeRadius = 7.dp,
                                    onLongClick = { onPickApp(account) }
                                )
                            }
                        }
                        if (account.cardProtocol != null && account.cardProtocol != "none") {
                            Box(Modifier.assetSecondaryEnterExit(slideDirection = -1)) {
                                CardProtocolLogo(protocol = account.cardProtocol, modifier = Modifier.height(12.dp))
                            }
                        }
                    }

                    // Secondary line: account type + optional payment reminder
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (displayName != account.name) "$cardTypeName · ${account.name}" else cardTypeName,
                            modifier = Modifier.weight(1f, fill = false).assetSecondaryEnterExit(slideDirection = -1),
                            style = MaterialTheme.typography.labelMedium,
                            color = secondaryContentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (approachingDue != null) {
                            val (days, dueDay) = approachingDue
                            val dueLabel = if (days == 0) stringResource(R.string.ah_due_today)
                            else stringResource(R.string.cycle_due_in, dueDay, days)
                            val dueTint = if (days <= 3) {
                                if (isDark || hasCustomTheme) Color(0xFFFFB3AD) else MaterialTheme.colorScheme.error
                            } else {
                                if (hasCustomTheme) Color(0xFFFFE082) else MaterialTheme.colorScheme.tertiary
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.WarningAmber,
                                    contentDescription = dueLabel,
                                    tint = dueTint,
                                    modifier = Modifier
                                        .sharedTransitionElement(
                                            key = "asset-due-warning:${account.id}",
                                            boundsTransform = boundsTransform,
                                            zIndexInOverlay = 1f,
                                        )
                                        .size(15.dp)
                                        .testTag("DetailedDueWarning_${account.id}")
                                )
                                Text(
                                    text = dueLabel,
                                    modifier = Modifier.assetSecondaryEnterExit(slideDirection = -1),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = dueTint,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Body: prominent adaptive balance & label (+ animated CC utilization ring beside balance)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f).testTag("AccountBalance_${account.id}"),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = accountBalanceLabel(account),
                            modifier = Modifier
                                .sharedTransitionBounds(
                                    key = "asset-balance-label:${account.id}",
                                    alignment = Alignment.CenterStart,
                                    enter = sharedTextEnter,
                                    exit = sharedTextExit,
                                    boundsTransform = boundsTransform,
                                    zIndexInOverlay = 1f,
                                )
                                .testTag("AssetBalanceLabel_${account.id}"),
                            style = MaterialTheme.typography.labelMedium,
                            color = secondaryContentColor,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        androidx.compose.material3.Text(
                            text = displayedAmount,
                            modifier = Modifier
                                .sharedTransitionBounds(
                                    key = "asset-balance-amount:${account.id}",
                                    alignment = Alignment.CenterStart,
                                    enter = sharedTextEnter,
                                    exit = sharedTextExit,
                                    boundsTransform = boundsTransform,
                                    zIndexInOverlay = 1f,
                                )
                                .testTag("AssetBalanceAmount_${account.id}"),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontSize = 27.sp,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontFeatureSettings = "tnum",
                                letterSpacing = (-0.5).sp,
                                shadow = textShadow
                            ),
                            fontWeight = FontWeight.ExtraBold,
                            color = amountColor,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Clip,
                            autoSize = TextAutoSize.StepBased(minFontSize = 14.sp, maxFontSize = 27.sp, stepSize = 0.5.sp)
                        )
                    }
                    if (isCC && utilizationRatio != null) {
                        val trackColor = if (hasCustomTheme) Color.White.copy(alpha = 0.24f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
                        if (isHidden) {
                            // Neutral placeholder ring: zero progress arc, color, animation or range semantics leak.
                            Box(
                                modifier = Modifier
                                    .padding(start = 12.dp)
                                    .size(44.dp)
                                    .assetSecondaryEnterExit(slideDirection = 1)
                                    .testTag("AccountUtilizationRing_${account.id}")
                                    .clearAndSetSemantics { contentDescription = "••••" },
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    progress = { 0f },
                                    modifier = Modifier.fillMaxSize(),
                                    color = Color.Transparent,
                                    trackColor = trackColor,
                                    strokeWidth = 4.dp,
                                )
                                androidx.compose.material3.Text(
                                    text = "••",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = secondaryContentColor,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        } else {
                            val clamped = utilizationRatio.coerceIn(0f, 1f)
                            val tabEntrance = LocalTabContentEntranceState.current
                            val ringKey = "asset-ring:${account.id}"
                            val ringAlreadyRevealed = tabEntrance?.revealed?.get(ringKey) == true
                            val ringProgress = remember {
                                Animatable(if (motion == MotionLevel.MINIMAL || ringAlreadyRevealed) clamped else 0f)
                            }
                            EntranceEffect(clamped, motion) {
                                when (motion) {
                                    MotionLevel.MINIMAL -> ringProgress.snapTo(clamped)
                                    MotionLevel.REDUCED -> ringProgress.animateTo(clamped, tween(480, easing = FastOutSlowInEasing))
                                    MotionLevel.FULL -> {
                                        if (tabEntrance?.revealed?.get(ringKey) != true) delay(150L)
                                        ringProgress.animateTo(
                                            clamped,
                                            tween(780, easing = MotionTokens.EmphasizedDecelerate)
                                        )
                                    }
                                }
                                tabEntrance?.revealed?.set(ringKey, true)
                            }
                            val ringColor = when {
                                clamped >= 0.8f -> if (isDark || hasCustomTheme) Color(0xFFFFB3AD) else MaterialTheme.colorScheme.error
                                hasCustomTheme -> Color.White
                                else -> MaterialTheme.colorScheme.primary
                            }
                            Box(
                                modifier = Modifier
                                    .padding(start = 12.dp)
                                    .size(44.dp)
                                    .assetSecondaryEnterExit(slideDirection = 1)
                                    .testTag("AccountUtilizationRing_${account.id}"),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    progress = { ringProgress.value.coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxSize(),
                                    color = ringColor,
                                    trackColor = trackColor,
                                    strokeWidth = 4.dp,
                                )
                                androidx.compose.material3.Text(
                                    text = "${(clamped * 100f).roundToInt()}%",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = primaryContentColor,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }

                // Footer: consistently positioned Edit Balance & History buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val editInteraction = remember { MutableInteractionSource() }
                    val editPressed by editInteraction.collectIsPressedAsState()
                    var editTrigger by remember { mutableIntStateOf(0) }
                    val historyInteraction = remember { MutableInteractionSource() }
                    val historyPressed by historyInteraction.collectIsPressedAsState()
                    var historyTrigger by remember { mutableIntStateOf(0) }
                    CompletePressFilledTonalButton(
                        onClick = {
                            editTrigger++
                            onBalanceClick()
                        },
                        interactionSource = editInteraction,
                        shapes = AppButtonDefaults.shapes(),
                        modifier = Modifier.heightIn(min = 42.dp)
                    ) {
                        SemanticMsIcon(
                            kind = SemanticIconKind.EDIT,
                            pressed = editPressed,
                            trigger = editTrigger,
                            modifier = Modifier
                                .sharedTransitionElement(
                                    key = "asset-edit-icon:${account.id}",
                                    boundsTransform = boundsTransform,
                                    zIndexInOverlay = 1f,
                                )
                                .testTag("AssetEditIcon_${account.id}")
                                .size(18.dp)
                                .then(LocalPostPressIconBounce.current)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            stringResource(com.example.vibefinance.R.string.assets_edit_balance),
                            modifier = Modifier.assetSecondaryEnterExit(slideDirection = 1),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                    CompletePressTextButton(
                        onClick = {
                            historyTrigger++
                            onHistoryClick()
                        },
                        interactionSource = historyInteraction,
                        colors = if (hasCustomTheme) ButtonDefaults.textButtonColors(contentColor = Color.White) else ButtonDefaults.textButtonColors(),
                        shapes = AppButtonDefaults.shapes(),
                        modifier = Modifier.heightIn(min = 42.dp)
                    ) {
                        SemanticMsIcon(
                            kind = SemanticIconKind.HISTORY,
                            pressed = historyPressed,
                            trigger = historyTrigger,
                            modifier = Modifier
                                .sharedTransitionElement(
                                    key = "asset-history-icon:${account.id}",
                                    boundsTransform = boundsTransform,
                                    zIndexInOverlay = 1f,
                                )
                                .testTag("AssetHistoryIcon_${account.id}")
                                .size(18.dp)
                                .then(LocalPostPressIconBounce.current)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            stringResource(com.example.vibefinance.R.string.assets_view_history),
                            modifier = Modifier.assetSecondaryEnterExit(slideDirection = 1),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
            // Anchored 48dp accessible touch target for Account Overview without inflating header row height.
            IconButton(
                onClick = { onEditButtonWithBounds?.invoke(itemBounds) ?: onEditClick() },
                interactionSource = infoInteraction,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 4.dp, end = 6.dp)
                    .size(48.dp)
                    .assetSecondaryEnterExit(slideDirection = -1)
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(
                            if (hasCustomTheme) Color.White.copy(alpha = 0.16f)
                            else MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDark) 0.08f else 0.06f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = stringResource(R.string.asset_overview_title),
                        tint = if (hasCustomTheme) Color.White.copy(alpha = 0.90f) else secondaryContentColor,
                        modifier = Modifier.size(16.dp).graphicsLayer { rotationZ = infoTilt }
                    )
                }
            }
        }
    }
}

@Composable
fun InteractiveImageCropDialog(
    bitmap: android.graphics.Bitmap,
    initialAspectRatio: String,
    onDismiss: () -> Unit,
    onConfirm: (android.graphics.Bitmap, String) -> Unit
) {
    val haptic = rememberVibeHapticFeedback()
    val hapticView = androidx.compose.ui.platform.LocalView.current
    var selectedRatio by rememberSaveable { mutableStateOf(initialAspectRatio) }
    var scale by rememberSaveable { mutableStateOf(1.0f) }
    var offset by rememberSaveable(stateSaver = Saver<Offset, List<Float>>(
        save = { listOf(it.x, it.y) }, restore = { Offset(it[0], it[1]) }
    )) { mutableStateOf(Offset.Zero) }

    val ratioOptions = listOf(
        "1.586:1" to R.string.ah_ratio_card,
        "16:9"    to R.string.ah_ratio_wide,
        "4:3"     to R.string.ah_ratio_photo,
        "1:1"     to R.string.ah_ratio_square,
        "2.35:1"  to R.string.ah_ratio_banner
    )

    val aspectRatioFloat = remember(selectedRatio) {
        when (selectedRatio) {
            "1.586:1" -> 1.586f
            "16:9"    -> 16f / 9f
            "4:3"     -> 4f / 3f
            "2.35:1"  -> 2.35f
            "1:1"     -> 1.0f
            else      -> 1.586f
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.ah_image_position_scale),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = stringResource(R.string.ah_image_crop_tip),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Interactive Crop Viewport Box
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .background(Color.Black, RoundedCornerShape(12.dp))
                        .clipToBounds(),
                    contentAlignment = Alignment.Center
                ) {
                    // Frame Box with dynamic aspect ratio
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.9f)
                            .aspectRatio(aspectRatioFloat)
                            .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp))
                            .clip(RoundedCornerShape(8.dp))
                            .pointerInput(Unit) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    scale = (scale * zoom).coerceIn(0.5f, 5.0f)
                                    offset = Offset(offset.x + pan.x, offset.y + pan.y)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = stringResource(R.string.ah_preview),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer(
                                    scaleX = scale,
                                    scaleY = scale,
                                    translationX = offset.x,
                                    translationY = offset.y
                                )
                        )
                    }
                }

                // Micro Pan & Reset Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = {
                                com.example.vibefinance.util.VibeHaptics.selection(hapticView)
                                offset = Offset(offset.x - 20f, offset.y)
                            },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(Icons.Default.ChevronLeft, contentDescription = stringResource(R.string.ah_move_left), modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = {
                                com.example.vibefinance.util.VibeHaptics.selection(hapticView)
                                offset = Offset(offset.x + 20f, offset.y)
                            },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(Icons.Default.ChevronRight, contentDescription = stringResource(R.string.ah_move_right), modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = {
                                com.example.vibefinance.util.VibeHaptics.selection(hapticView)
                                offset = Offset(offset.x, offset.y - 20f)
                            },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(Icons.Default.KeyboardArrowUp, contentDescription = stringResource(R.string.ah_move_up), modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = {
                                com.example.vibefinance.util.VibeHaptics.selection(hapticView)
                                offset = Offset(offset.x, offset.y + 20f)
                            },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(Icons.Default.KeyboardArrowDown, contentDescription = stringResource(R.string.ah_move_down), modifier = Modifier.size(18.dp))
                        }
                    }
                    if (offset != Offset.Zero || scale != 1.0f) {
                        CompletePressTextButton(
                            onClick = {
                                com.example.vibefinance.util.VibeHaptics.heavyLongPress(hapticView)
                                offset = Offset.Zero
                                scale = 1.0f
                            },
                            shapes = AppButtonDefaults.shapes(),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                Icons.Default.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp).then(LocalPostPressIconBounce.current)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.ah_reset), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                // Ratio Selector Chips
                Text(
                    text = stringResource(R.string.ah_aspect_ratio),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val ratioListState = androidx.compose.foundation.lazy.rememberLazyListState()
                LazyRow(
                    state = ratioListState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalFadingEdge(ratioListState, 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(ratioOptions) { (key, label) ->
                        val isSelected = selectedRatio == key
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                com.example.vibefinance.util.VibeHaptics.selection(hapticView)
                                selectedRatio = key
                            },
                            label = {
                                Text(
                                    text = stringResource(label),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }
            }
        },
        confirmButton = {
            CompletePressButton(
                onClick = {
                    com.example.vibefinance.util.VibeHaptics.selection(hapticView)
                    val cropped = createCroppedBitmap(bitmap, scale, offset, aspectRatioFloat)
                    onConfirm(cropped, selectedRatio)
                },
                shapes = AppButtonDefaults.shapes(),
            ) {
                Text(stringResource(R.string.ah_confirm_use))
            }
        },
        dismissButton = {
            CompletePressTextButton(
                onClick = {
                    com.example.vibefinance.util.VibeHaptics.selection(hapticView)
                    onDismiss()
                },
                shapes = AppButtonDefaults.shapes(),
            ) {
                Text(stringResource(R.string.btn_cancel))
            }
        }
    )
}

fun createCroppedBitmap(
    source: android.graphics.Bitmap,
    scale: Float,
    offset: Offset,
    aspectRatio: Float
): android.graphics.Bitmap {
    val targetWidth = 600
    val targetHeight = (targetWidth / aspectRatio).toInt().coerceAtLeast(1)
    val result = android.graphics.Bitmap.createBitmap(targetWidth, targetHeight, android.graphics.Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(result)

    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.FILTER_BITMAP_FLAG)
    val matrix = android.graphics.Matrix()

    val reqW = targetWidth + 2f * kotlin.math.abs(offset.x)
    val reqH = targetHeight + 2f * kotlin.math.abs(offset.y)
    val scaleX = reqW / source.width.toFloat()
    val scaleY = reqH / source.height.toFloat()
    val baseScale = maxOf(scaleX, scaleY)

    val finalScale = baseScale * scale
    val dx = (targetWidth - source.width * finalScale) / 2f + offset.x
    val dy = (targetHeight - source.height * finalScale) / 2f + offset.y

    matrix.setScale(finalScale, finalScale)
    matrix.postTranslate(dx, dy)

    canvas.drawBitmap(source, matrix, paint)
    return result
}

@Composable
private fun PortfolioAmount(text: String, style: androidx.compose.ui.text.TextStyle, fontWeight: FontWeight, color: Color) {
    val display = if (LocalExperience.current.hideAmounts) "••••" else text
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val size = com.example.vibefinance.ui.home.calculateAdaptiveAmountFontSize(
            display, constraints.maxWidth.toFloat(), style.fontSize,
            measurer = measurer, style = style.copy(fontWeight = fontWeight)
        )
        val fitted = style.copy(fontSize = size, fontWeight = fontWeight)
        val overflow = measurer.measure(display, style = fitted, softWrap = false).size.width > constraints.maxWidth
        com.example.vibefinance.ui.components.RollingNumberText(
            display, fitted, fontWeight, color,
            if (overflow) Modifier.horizontalScroll(rememberScrollState()) else Modifier
        )
    }
}

@Composable
private fun PortfolioSummary(state: FinanceUiState) {
    val breakdown = remember(state.accounts) { calculateNetWorth(state.accounts) }
    val totalAssets = breakdown.totalAssets
    val totalDebt = breakdown.totalDebt
    val netWorth = breakdown.netWorth

    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                // Top Row: Net Asset Value text stats on left, Interactive Donut Chart on right
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.ah_net_asset_value),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        val netWorthFontSize = when {
                            netWorth >= 1000000.0 -> 24.sp
                            netWorth >= 100000.0 -> 26.sp
                            else -> 30.sp
                        }
                        PortfolioAmount(
                            text = if (state.hideAmounts) "••••" else com.example.vibefinance.util.CurrencyEngine.formatSignedAmount(netWorth, prefix = "HK$"),
                            style = MaterialTheme.typography.headlineMedium.copy(fontSize = netWorthFontSize),
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    if (!state.hideAmounts && !LocalExperience.current.hideAmounts) InteractiveDonutChart(
                        accounts = state.accounts,
                        size = 84f
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                val summaryMotion = LocalExperience.current.motion
                val tabEntrance = LocalTabContentEntranceState.current
                val tilesKey = "assets-portfolio-tiles"
                val tilesAlreadyRevealed = tabEntrance?.revealed?.get(tilesKey) == true
                val assetTileAnim = remember {
                    Animatable(if (summaryMotion == MotionLevel.MINIMAL || tilesAlreadyRevealed) 1f else 0f)
                }
                val debtTileAnim = remember {
                    Animatable(if (summaryMotion == MotionLevel.MINIMAL || tilesAlreadyRevealed) 1f else 0f)
                }
                val debtGlow = remember { Animatable(0f) }
                EntranceEffect(summaryMotion, totalDebt > 0) {
                    if (summaryMotion == MotionLevel.MINIMAL || tabEntrance?.revealed?.get(tilesKey) == true) {
                        assetTileAnim.snapTo(1f)
                        debtTileAnim.snapTo(1f)
                        debtGlow.snapTo(0f)
                        tabEntrance?.revealed?.set(tilesKey, true)
                        return@EntranceEffect
                    }
                    when (summaryMotion) {
                        MotionLevel.MINIMAL -> Unit
                        MotionLevel.REDUCED -> {
                            launch { assetTileAnim.animateTo(1f, tween(460, easing = FastOutSlowInEasing)) }
                            delay(90L)
                            debtTileAnim.animateTo(1f, tween(460, easing = FastOutSlowInEasing))
                            tabEntrance?.revealed?.set(tilesKey, true)
                        }
                        MotionLevel.FULL -> {
                            launch {
                                delay(120L)
                                assetTileAnim.animateTo(1f, VibeMotion.slowSpatial())
                            }
                            launch {
                                delay(220L)
                                debtTileAnim.animateTo(1f, VibeMotion.slowSpatial())
                                if (totalDebt > 0) {
                                    debtGlow.snapTo(1f)
                                    debtGlow.animateTo(0f, tween(840, easing = FastOutSlowInEasing))
                                }
                                tabEntrance?.revealed?.set(tilesKey, true)
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
                        modifier = Modifier
                            .weight(1f)
                            .graphicsLayer {
                                val p = assetTileAnim.value
                                alpha = p.coerceIn(0f, 1f)
                                if (summaryMotion == MotionLevel.FULL) translationY = (1f - p) * 10.dp.toPx()
                            }
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Text(
                                text = stringResource(com.example.vibefinance.R.string.assets_total_assets),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                           PortfolioAmount(
                                text = if (state.hideAmounts) "••••" else com.example.vibefinance.util.CurrencyEngine.formatSignedAmount(totalAssets, prefix = "HK$"),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    val debtBorderColor = if (totalDebt > 0 && debtGlow.value > 0.01f) {
                        MaterialTheme.colorScheme.error.copy(alpha = 0.3f + 0.5f * debtGlow.value)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, debtBorderColor),
                        modifier = Modifier
                            .weight(1f)
                            .graphicsLayer {
                                val p = debtTileAnim.value
                                alpha = p.coerceIn(0f, 1f)
                                if (summaryMotion == MotionLevel.FULL) translationY = (1f - p) * 10.dp.toPx()
                            }
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                text = stringResource(R.string.ah_total_card_debt),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                           PortfolioAmount(
                                text = if (state.hideAmounts) "••••" else com.example.vibefinance.util.CurrencyEngine.formatSignedAmount(totalDebt, prefix = "HK$"),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (totalDebt > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                if (state.hideAmounts || LocalExperience.current.hideAmounts) return@Column
                PageContentEntrance("income-estimate", delayMillis = 90) {
                    com.example.vibefinance.ui.components.PeriodIncomeEstimateCard(state)
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                    thickness = 1.dp
                )

                // Money Separation Chart & Proportional Allocation Bar
                PageContentEntrance("allocation-chart", delayMillis = 120) {
                    MoneySeparationChart(
                        accounts = state.accounts
                    )
                }
            }
        }
    }
}
