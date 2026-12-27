package com.example.vibefinance.ui.components

import com.example.vibefinance.R
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.luminance
import com.example.vibefinance.theme.ChartColors
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import com.example.vibefinance.ui.common.EntranceEffect
import com.example.vibefinance.ui.common.LocalTabContentEntranceState
import com.example.vibefinance.ui.preferences.PrivacyText as Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import com.example.vibefinance.util.rememberVibeHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.vibefinance.data.entity.AccountEntity
import com.example.vibefinance.data.entity.AccountType
import com.example.vibefinance.ui.common.bouncyClickable
import com.example.vibefinance.util.CurrencyEngine
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.sqrt

data class MoneySegment(
    val id: String,
    val name: String,
    val amount: Double,
    val percentage: Float,
    val color: Color
)

@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MoneySeparationChart(
    accounts: List<AccountEntity>,
    modifier: Modifier = Modifier
) {
    val totalAssets = accounts.filter { it.type != AccountType.CC && it.type != AccountType.INVESTMENT }.sumOf { it.balance }
    val cashTotal = accounts.filter { it.type == AccountType.CASH }.sumOf { it.balance }
    val bankTotal = accounts.filter { it.type == AccountType.BANK }.sumOf { it.balance }
    val debitTotal = accounts.filter { it.type == AccountType.DEBIT }.sumOf { it.balance }
    val debtTotal = accounts.filter { it.type == AccountType.CC }.sumOf { it.balance }
    val hasInvestments = accounts.any { it.type == AccountType.INVESTMENT }
    val investmentTotal = accounts.filter { it.type == AccountType.INVESTMENT }.sumOf { it.balance }
    val investmentLabel = stringResource(R.string.assets_type_investment)
    val debitLabel = stringResource(com.example.vibefinance.R.string.assets_type_debit)

    val cashLabel = stringResource(R.string.loc_cash_wallet)
    val bankLabel = stringResource(R.string.loc_bank_accounts)
    val debtLabel = stringResource(R.string.loc_credit_debt)

    val validTotal = if (totalAssets > 0) totalAssets else 1.0

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val primaryColor = MaterialTheme.colorScheme.primary

    val segments = remember(accounts, totalAssets, isDark, primaryColor, debitLabel, cashLabel, bankLabel, debtLabel, investmentLabel) {
        val list = mutableListOf<MoneySegment>()
        if (cashTotal > 0) {
            list.add(
                MoneySegment(
                    id = "cash",
                    name = cashLabel,
                    amount = cashTotal,
                    percentage = (cashTotal / validTotal).toFloat(),
                    color = ChartColors.getAssetSegmentColor("cash", isDark, primaryColor)
                )
            )
        }
        if (bankTotal > 0) {
            list.add(
                MoneySegment(
                    id = "bank",
                    name = bankLabel,
                    amount = bankTotal,
                    percentage = (bankTotal / validTotal).toFloat(),
                    color = ChartColors.getAssetSegmentColor("bank", isDark, primaryColor)
                )
            )
        }
        if (debitTotal > 0) {
            list.add(
                MoneySegment(
                    id = "debit",
                    name = debitLabel,
                    amount = debitTotal,
                    percentage = (debitTotal / validTotal).toFloat(),
                    color = ChartColors.getAssetSegmentColor("debit", isDark, primaryColor)
                )
            )
        }
        if (debtTotal > 0) {
            list.add(
                MoneySegment(
                    id = "debt",
                    name = debtLabel,
                    amount = debtTotal,
                    percentage = 0f, // Special non-positive asset segment
                    color = ChartColors.getAssetSegmentColor("debt", isDark, primaryColor)
                )
            )
        }
        if (hasInvestments) {
            list.add(MoneySegment("investment", investmentLabel, investmentTotal, 0f,
                ChartColors.getAssetSegmentColor("investment", isDark, primaryColor)))
        }
        list
    }

    var selectedSegmentId by remember { mutableStateOf<String?>(null) }
    val selectedSegment = segments.find { it.id == selectedSegmentId }

    // Haptic Feedback for scrubbing focus (Identical to History chart & Daily chart)
    val haptic = rememberVibeHapticFeedback()
    var prevSelectedId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(selectedSegmentId) {
        if (selectedSegmentId != prevSelectedId && selectedSegmentId != null) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        prevSelectedId = selectedSegmentId
    }

    val assetSegments = segments.filter { it.percentage > 0f }
    val motion = com.example.vibefinance.ui.preferences.LocalExperience.current.motion
    val tabEntrance = LocalTabContentEntranceState.current
    val allocationKey = "assets-money-separation"
    val alreadyRevealed = tabEntrance?.revealed?.get(allocationKey) == true
    val segEntered = remember(assetSegments.size) {
        MutableList(assetSegments.size) {
            motion == com.example.vibefinance.ui.preferences.MotionLevel.MINIMAL || alreadyRevealed
        }.toMutableStateList()
    }
    var debtEntered by remember {
        mutableStateOf(motion == com.example.vibefinance.ui.preferences.MotionLevel.MINIMAL || alreadyRevealed)
    }
    var investmentEntered by remember {
        mutableStateOf(motion == com.example.vibefinance.ui.preferences.MotionLevel.MINIMAL || alreadyRevealed)
    }
    EntranceEffect(motion, assetSegments.size) {
        if (motion == com.example.vibefinance.ui.preferences.MotionLevel.MINIMAL ||
            tabEntrance?.revealed?.get(allocationKey) == true
        ) {
            for (i in segEntered.indices) segEntered[i] = true
            debtEntered = true
            investmentEntered = true
            tabEntrance?.revealed?.set(allocationKey, true)
        } else if (motion == com.example.vibefinance.ui.preferences.MotionLevel.REDUCED) {
            for (i in segEntered.indices) segEntered[i] = true
            debtEntered = true
            investmentEntered = true
            tabEntrance?.revealed?.set(allocationKey, true)
        } else {
            for (i in segEntered.indices) {
                if (!segEntered[i]) {
                    kotlinx.coroutines.delay(if (i == 0) 90L else 110L)
                    segEntered[i] = true
                }
            }
            if (!debtEntered) {
                kotlinx.coroutines.delay(110L)
                debtEntered = true
            }
            if (!investmentEntered) {
                kotlinx.coroutines.delay(100L)
                investmentEntered = true
            }
            tabEntrance?.revealed?.set(allocationKey, true)
        }
    }
    val entranceSpec = when (motion) {
        com.example.vibefinance.ui.preferences.MotionLevel.FULL -> com.example.vibefinance.theme.VibeMotion.slowSpatial<Float>()
        com.example.vibefinance.ui.preferences.MotionLevel.REDUCED -> tween<Float>(480, easing = FastOutSlowInEasing)
        com.example.vibefinance.ui.preferences.MotionLevel.MINIMAL -> snap<Float>()
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = com.example.vibefinance.theme.VibeMotion.defaultSpatial()
            ),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        ),
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            SemanticMsIcon(
                                kind = SemanticIconKind.BANK,
                                tint = MaterialTheme.colorScheme.primary,
                                playOnEnter = true,
                                enterDelayMs = 140L,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f, fill = false)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = stringResource(R.string.loc_money_allocation),
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (selectedSegment != null) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    shape = CircleShape,
                                    color = selectedSegment.color.copy(alpha = 0.18f),
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable { selectedSegmentId = null }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.category_analytics_focused),
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = selectedSegment.color,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = stringResource(R.string.reset_filter),
                                            tint = selectedSegment.color,
                                            modifier = Modifier.size(10.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            text = if (selectedSegment != null) stringResource(R.string.category_analytics_filtering, selectedSegment.name) else stringResource(R.string.loc_allocation_filter_hint),
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            color = if (selectedSegment != null) selectedSegment.color else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Top Section: Positive Assets Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(com.example.vibefinance.R.string.assets_total_assets),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = CurrencyEngine.formatSignedAmount(totalAssets, prefix = "$"),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(24.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                assetSegments.forEachIndexed { index, seg ->
                    val isSegmentSelected = selectedSegmentId == seg.id
                    val isSegmentDimmed = selectedSegmentId != null && !isSegmentSelected

                    val animatedFraction by animateFloatAsState(
                        targetValue = seg.percentage.coerceIn(0.01f, 1f),
                        animationSpec = com.example.vibefinance.theme.VibeMotion.defaultSpatial(),
                        label = "segment_spring"
                    )

                    val segmentHeight by animateDpAsState(
                        targetValue = when {
                            isSegmentSelected -> 20.dp
                            isSegmentDimmed -> 8.dp
                            else -> 12.dp
                        },
                        animationSpec = com.example.vibefinance.theme.VibeMotion.defaultSpatial(),
                        label = "segment_height_spring"
                    )

                    val segmentAlpha by animateFloatAsState(
                        targetValue = if (isSegmentDimmed) 0.35f else 1.0f,
                        animationSpec = com.example.vibefinance.theme.VibeMotion.defaultSpatial(),
                        label = "segment_alpha_spring"
                    )

                    val segmentScale by animateFloatAsState(
                        targetValue = if (isSegmentSelected) 1.05f else 1.0f,
                        animationSpec = com.example.vibefinance.theme.VibeMotion.slowSpatial(),
                        label = "segment_scale_spring"
                    )
                    val segmentEntrance by animateFloatAsState(
                        targetValue = if (segEntered.getOrElse(index) { true }) 1f else 0f,
                        animationSpec = entranceSpec,
                        label = "segment_entrance_$index"
                    )

                    Box(
                        modifier = Modifier
                            .weight(animatedFraction)
                            .height(segmentHeight)
                            .graphicsLayer {
                                val e = segmentEntrance
                                val eScale = if (motion == com.example.vibefinance.ui.preferences.MotionLevel.FULL) {
                                    0.85f + 0.15f * e
                                } else {
                                    1f
                                }
                                alpha = e.coerceIn(0f, 1f)
                                scaleX = segmentScale * eScale
                                scaleY = segmentScale * eScale
                                if (motion == com.example.vibefinance.ui.preferences.MotionLevel.FULL) {
                                    translationY = (1f - e) * 10.dp.toPx()
                                }
                            }
                            .clip(CircleShape)
                            .background(seg.color.copy(alpha = segmentAlpha))
                            .clickable {
                                selectedSegmentId = if (isSegmentSelected) null else seg.id
                            }
                    )
                }
            }

            // Bottom Section: Credit Debt Bar (Appears right under the Cash/Bank bar!)
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.loc_credit_debt),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error
                )
                Text(
                    text = CurrencyEngine.formatSignedAmount(debtTotal, prefix = "$"),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error
                )
            }
            Spacer(modifier = Modifier.height(4.dp))

            val debtFraction = if (totalAssets > 0) (debtTotal / totalAssets).toFloat().coerceIn(0.02f, 1f) else if (debtTotal > 0) 1f else 0f
            val debtAnimatedFraction by animateFloatAsState(
                targetValue = if (debtTotal > 0 && debtEntered) debtFraction else 0f,
                animationSpec = entranceSpec,
                label = "debt_bar_fraction"
            )
            val isDebtSelected = selectedSegmentId == "debt"
            val isDebtDimmed = selectedSegmentId != null && !isDebtSelected

            val debtBarHeight by animateDpAsState(
                targetValue = when {
                    isDebtSelected -> 18.dp
                    isDebtDimmed -> 6.dp
                    else -> 10.dp
                },
                animationSpec = com.example.vibefinance.theme.VibeMotion.defaultSpatial(),
                label = "debt_height"
            )

            val debtAlpha by animateFloatAsState(
                targetValue = if (isDebtDimmed) 0.35f else 1.0f,
                label = "debt_alpha"
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                    .clickable {
                        selectedSegmentId = if (isDebtSelected) null else "debt"
                    }
            ) {
                if (debtTotal > 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(debtAnimatedFraction)
                            .height(debtBarHeight)
                            .align(Alignment.CenterStart)
                            .clip(CircleShape)
                            .background(Color(0xFFE91E63).copy(alpha = debtAlpha))
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (hasInvestments) {
                val investmentColor = ChartColors.getAssetSegmentColor("investment", isDark, primaryColor)
                Column(
                    modifier = Modifier.fillMaxWidth().testTag("InvestmentDistribution"),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically) {
                        Text(investmentLabel, style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(CurrencyEngine.formatSignedAmount(investmentTotal, prefix = "$"),
                            style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag("InvestmentDistributionAmount"))
                    }
                    val fraction by animateFloatAsState(
                        targetValue = if (investmentEntered) {
                            (investmentTotal.coerceAtLeast(0.0) /
                                maxOf(totalAssets, investmentTotal, 1.0)).toFloat().coerceIn(0f, 1f)
                        } else 0f,
                        animationSpec = entranceSpec,
                        label = "investmentBarFraction",
                    )
                    Box(Modifier.fillMaxWidth().height(14.dp).clip(CircleShape)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                        .clickable { selectedSegmentId = if (selectedSegmentId == "investment") null else "investment" }
                        .testTag("InvestmentDistributionBar")) {
                        if (fraction > 0f) {
                            Box(Modifier.fillMaxWidth(fraction).height(10.dp).align(Alignment.CenterStart)
                                .clip(CircleShape).background(investmentColor))
                        }
                    }
                    Text(stringResource(R.string.assets_investment_notice),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(16.dp))
            }

            // Detailed Interactive Legend Grid with Spring Highlight Physics (EXACT History Page Style)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                segments.forEach { seg ->
                    val isSelected = selectedSegmentId == seg.id
                    val isDimmed = selectedSegmentId != null && !isSelected

                    val rowBgColor by animateColorAsState(
                        targetValue = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        else Color.Transparent,
                        animationSpec = com.example.vibefinance.theme.VibeMotion.defaultSpatial(),
                        label = "row_bg_spring"
                    )

                    val rowAlpha by animateFloatAsState(
                        targetValue = if (isDimmed) 0.35f else 1.0f,
                        animationSpec = com.example.vibefinance.theme.VibeMotion.defaultSpatial(),
                        label = "row_alpha_spring"
                    )

                    val dotSize by animateDpAsState(
                        targetValue = if (isSelected) 14.dp else 10.dp,
                        animationSpec = com.example.vibefinance.theme.VibeMotion.slowSpatial(),
                        label = "dot_size_spring"
                    )

                    val horizontalPadding by animateDpAsState(
                        targetValue = if (isSelected) 12.dp else 8.dp,
                        animationSpec = com.example.vibefinance.theme.VibeMotion.defaultSpatial(),
                        label = "row_h_padding_spring"
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(rowBgColor)
                            .clickable {
                                selectedSegmentId = if (isSelected) null else seg.id
                            }
                            .padding(horizontal = horizontalPadding, vertical = 6.dp)
                            .alpha(rowAlpha),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(dotSize)
                                    .clip(CircleShape)
                                    .background(seg.color)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = seg.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (seg.percentage > 0f) {
                                Text(
                                    text = String.format(Locale.US, "%.1f%%", seg.percentage * 100),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                            }
                            RollingNumberText(
                                text = CurrencyEngine.formatSignedAmount(seg.amount, prefix = "$"),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (seg.id == "debt") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun InteractiveDonutChart(
    accounts: List<AccountEntity>,
    modifier: Modifier = Modifier,
    size: Float = 110f
) {
    val totalAssets = accounts.filter { it.type != AccountType.CC && it.type != AccountType.INVESTMENT }.sumOf { it.balance }
    val cashTotal = accounts.filter { it.type == AccountType.CASH }.sumOf { it.balance }
    val bankTotal = accounts.filter { it.type == AccountType.BANK }.sumOf { it.balance }
    val debitTotal = accounts.filter { it.type == AccountType.DEBIT }.sumOf { it.balance }
    val debitLabel = stringResource(com.example.vibefinance.R.string.assets_type_debit)

    val cashLabel = stringResource(R.string.loc_cash_wallet)
    val bankLabel = stringResource(R.string.loc_bank_accounts)
    val debtLabel = stringResource(R.string.loc_credit_debt)

    val validTotal = if (totalAssets > 0) totalAssets else 1.0

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val primaryColor = MaterialTheme.colorScheme.primary

    val segments = remember(accounts, totalAssets, isDark, primaryColor, debitLabel, cashLabel, bankLabel, debtLabel) {
        val list = mutableListOf<MoneySegment>()
        if (cashTotal > 0) {
            list.add(
                MoneySegment(
                    id = "cash",
                    name = "Cash",
                    amount = cashTotal,
                    percentage = (cashTotal / validTotal).toFloat(),
                    color = ChartColors.getAssetSegmentColor("cash", isDark, primaryColor)
                )
            )
        }
        if (bankTotal > 0) {
            list.add(
                MoneySegment(
                    id = "bank",
                    name = bankLabel,
                    amount = bankTotal,
                    percentage = (bankTotal / validTotal).toFloat(),
                    color = ChartColors.getAssetSegmentColor("bank", isDark, primaryColor)
                )
            )
        }
        if (debitTotal > 0) {
            list.add(
                MoneySegment(
                    id = "debit",
                    name = debitLabel,
                    amount = debitTotal,
                    percentage = (debitTotal / validTotal).toFloat(),
                    color = ChartColors.getAssetSegmentColor("debit", isDark, primaryColor)
                )
            )
        }
        list
    }

    val motion = com.example.vibefinance.ui.preferences.LocalExperience.current.motion
    val tabEntrance = LocalTabContentEntranceState.current
    val donutKey = "assets-portfolio-donut"
    val alreadyRevealed = tabEntrance?.revealed?.get(donutKey) == true
    val animProgress = remember {
        Animatable(if (motion == com.example.vibefinance.ui.preferences.MotionLevel.MINIMAL || alreadyRevealed) 1f else 0f)
    }
    EntranceEffect(motion) {
        if (motion == com.example.vibefinance.ui.preferences.MotionLevel.MINIMAL ||
            tabEntrance?.revealed?.get(donutKey) == true
        ) {
            animProgress.snapTo(1f)
            tabEntrance?.revealed?.set(donutKey, true)
        } else if (motion == com.example.vibefinance.ui.preferences.MotionLevel.REDUCED) {
            animProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
            )
            tabEntrance?.revealed?.set(donutKey, true)
        } else {
            kotlinx.coroutines.delay(90L)
            animProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 900,
                    easing = com.example.vibefinance.theme.MotionTokens.EmphasizedDecelerate
                )
            )
            tabEntrance?.revealed?.set(donutKey, true)
        }
    }

    var selectedIndex by remember { mutableStateOf<Int?>(null) }

    val haptic = rememberVibeHapticFeedback()
    var prevIndex by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(selectedIndex) {
        if (selectedIndex != prevIndex && selectedIndex != null) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        prevIndex = selectedIndex
    }

    val density = LocalDensity.current

    Box(
        modifier = modifier.size(size.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(segments) {
                    detectTapGestures { offset ->
                        val sizePx = with(density) { size.dp.toPx() }
                        val marginPx = with(density) { 24.dp.toPx() }
                        val center = Offset(sizePx / 2f, sizePx / 2f)
                        val dx = offset.x - center.x
                        val dy = offset.y - center.y
                        val dist = sqrt(dx * dx + dy * dy)
                        val innerRadius = (sizePx / 2f) - marginPx
                        val outerRadius = sizePx / 2f

                        if (dist in innerRadius..outerRadius) {
                            var angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                            if (angle < 0) angle += 360f
                            val adjustedAngle = (angle + 90f) % 360f

                            var currentAngle = 0f
                            var tappedIdx: Int? = null
                            segments.forEachIndexed { idx, seg ->
                                val sweep = seg.percentage * 360f
                                if (adjustedAngle in currentAngle..(currentAngle + sweep)) {
                                    tappedIdx = idx
                                }
                                currentAngle += sweep
                            }
                            selectedIndex = if (selectedIndex == tappedIdx) null else tappedIdx
                        }
                    }
                }
                .pointerInput(segments) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            val sizePx = with(density) { size.dp.toPx() }
                            val center = Offset(sizePx / 2f, sizePx / 2f)
                            val dx = offset.x - center.x
                            val dy = offset.y - center.y
                            var angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                            if (angle < 0) angle += 360f
                            val adjustedAngle = (angle + 90f) % 360f

                            var currentAngle = 0f
                            segments.forEachIndexed { idx, seg ->
                                val sweep = seg.percentage * 360f
                                if (adjustedAngle in currentAngle..(currentAngle + sweep)) {
                                    selectedIndex = idx
                                }
                                currentAngle += sweep
                            }
                        },
                        onDrag = { change, _ ->
                            val sizePx = with(density) { size.dp.toPx() }
                            val center = Offset(sizePx / 2f, sizePx / 2f)
                            val dx = change.position.x - center.x
                            val dy = change.position.y - center.y
                            var angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                            if (angle < 0) angle += 360f
                            val adjustedAngle = (angle + 90f) % 360f

                            var currentAngle = 0f
                            segments.forEachIndexed { idx, seg ->
                                val sweep = seg.percentage * 360f
                                if (adjustedAngle in currentAngle..(currentAngle + sweep)) {
                                    selectedIndex = idx
                                }
                                currentAngle += sweep
                            }
                        }
                    )
                }
        ) {
            val baseStrokeWidth = 14.dp.toPx()
            val canvasSize = Size(size.dp.toPx() - baseStrokeWidth - 8.dp.toPx(), size.dp.toPx() - baseStrokeWidth - 8.dp.toPx())
            val topLeft = Offset((baseStrokeWidth + 8.dp.toPx()) / 2f, (baseStrokeWidth + 8.dp.toPx()) / 2f)

            var startAngle = -90f

            if (segments.isEmpty()) {
                drawArc(
                    color = Color.Gray.copy(alpha = 0.2f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = canvasSize,
                    style = Stroke(width = baseStrokeWidth)
                )
            } else {
                segments.forEachIndexed { idx, seg ->
                    val sweepAngle = seg.percentage * 360f * animProgress.value
                    val isSelected = selectedIndex == idx

                    val strokeWidth = if (isSelected) baseStrokeWidth + 4.dp.toPx() else baseStrokeWidth
                    val currentAlpha = if (selectedIndex == null || isSelected) 1f else 0.35f

                    if (isSelected) {
                        drawArc(
                            color = seg.color.copy(alpha = 0.3f),
                            startAngle = startAngle - 2f,
                            sweepAngle = sweepAngle + 4f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = canvasSize,
                            style = Stroke(width = strokeWidth + 8.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    drawArc(
                        color = seg.color.copy(alpha = currentAlpha),
                        startAngle = startAngle,
                        sweepAngle = sweepAngle,
                        useCenter = false,
                        topLeft = topLeft,
                        size = canvasSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                    startAngle += sweepAngle
                }
            }
        }

        val activeSeg = selectedIndex?.let { segments.getOrNull(it) }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = activeSeg?.name ?: stringResource(com.example.vibefinance.R.string.assets_total_assets),
                style = MaterialTheme.typography.labelSmall,
                fontSize = 9.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                fontWeight = FontWeight.Bold
            )
            RollingNumberText(
                text = CurrencyEngine.formatSignedCompact(activeSeg?.amount ?: totalAssets, prefix = "$"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black,
                color = activeSeg?.color ?: MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
