package com.example.vibefinance.ui.accounts

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.vibefinance.R
import com.example.vibefinance.data.entity.AccountEntity
import com.example.vibefinance.data.entity.TransactionEntity
import com.example.vibefinance.theme.VibeMotion
import com.example.vibefinance.ui.preferences.LocalExperience
import com.example.vibefinance.ui.preferences.MotionLevel
import com.example.vibefinance.ui.preferences.PrivacyText as Text
import com.example.vibefinance.util.CreditCardCycleCalculator
import kotlinx.coroutines.delay
import java.time.temporal.ChronoUnit

@Composable
internal fun rememberFinancialNow(): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { now = System.currentTimeMillis() }
    LaunchedEffect(Unit) { while (true) { delay(60_000 - System.currentTimeMillis() % 60_000); now = System.currentTimeMillis() } }
    return now
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CreditCardCycleBadges(
    account: AccountEntity,
    transactions: List<TransactionEntity>,
    modifier: Modifier = Modifier,
    onShowStatement: (() -> Unit)? = null,
    showAmounts: Boolean = true,
) {
    val now = rememberFinancialNow()
    val calculator = remember(now) { CreditCardCycleCalculator() }
    val metrics = remember(account, transactions, now) { calculator.metrics(account, transactions) }
    val today = calculator.today
    val motion = LocalExperience.current.motion
    val targetRatio = metrics.utilization?.coerceIn(0f, 1f) ?: 0f
    val ringProgress = remember { Animatable(if (motion == MotionLevel.MINIMAL) targetRatio else 0f) }
    LaunchedEffect(targetRatio, motion) {
        when (motion) {
            MotionLevel.MINIMAL -> ringProgress.snapTo(targetRatio)
            MotionLevel.REDUCED -> ringProgress.animateTo(targetRatio, tween(280, easing = FastOutSlowInEasing))
            MotionLevel.FULL -> {
                delay(90L)
                ringProgress.animateTo(targetRatio, VibeMotion.defaultSpatial())
            }
        }
    }
    val spendingInteraction = remember { MutableInteractionSource() }
    val spendingPressed by spendingInteraction.collectIsPressedAsState()
    val chevronNudgePx = with(LocalDensity.current) { 3.dp.toPx() }
    val chevronOffset by animateFloatAsState(
        targetValue = if (spendingPressed && motion != MotionLevel.MINIMAL) chevronNudgePx else 0f,
        animationSpec = if (motion == MotionLevel.FULL) VibeMotion.fastSpatial() else tween(120),
        label = "ccBadgeChevronNudge"
    )
    FlowRow(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        itemVerticalAlignment = androidx.compose.ui.Alignment.CenterVertically
    ) {
        if (showAmounts) {
            val spending: @Composable () -> Unit = {
                Row(
                    Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    metrics.utilization?.let {
                        CircularProgressIndicator(
                            progress = { ringProgress.value.coerceIn(0f, 1f) },
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp
                        )
                    }
                    Text(
                        stringResource(R.string.cycle_spent, metrics.spent),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        softWrap = false
                    )
                    if (onShowStatement != null) {
                        Icon(
                            androidx.compose.material.icons.Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.statement_cycle_title),
                            modifier = Modifier
                                .size(15.dp)
                                .graphicsLayer { translationX = chevronOffset }
                        )
                    }
                }
            }
            if (onShowStatement == null) {
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer, content = spending)
            } else {
                Surface(
                    onClick = onShowStatement,
                    interactionSource = spendingInteraction,
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    content = spending
                )
            }
        }
        val urgentDue = calculator.nextDue(account)?.let { due ->
            val days = ChronoUnit.DAYS.between(today, due).toInt()
            val label = if (days == 0) stringResource(R.string.ah_due_today)
            else stringResource(R.string.cycle_due_in, due.dayOfMonth, days)
            days to label
        }
        val secondaryLine = urgentDue ?: account.billingDate?.takeIf { it in 1..31 }?.let {
            val days = ChronoUnit.DAYS.between(today, metrics.cycle.closing).toInt()
            val label = if (days == 0) stringResource(R.string.cycle_closes_today)
            else stringResource(R.string.cycle_closes_in, metrics.cycle.closing.dayOfMonth, days)
            days to label
        }
        if (secondaryLine != null) {
            val (days, label) = secondaryLine
            val isDue = urgentDue != null
            val color = when {
                isDue && days <= 3 -> MaterialTheme.colorScheme.error
                isDue && days <= 7 -> Color(0xFFF57C00)
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            val duePulse = remember { Animatable(1f) }
            LaunchedEffect(days, isDue, motion) {
                if (isDue && days <= 3 && motion == MotionLevel.FULL) {
                    delay(240L)
                    repeat(2) {
                        duePulse.animateTo(1.07f, tween(170, easing = FastOutSlowInEasing))
                        duePulse.animateTo(1f, VibeMotion.fastSpatial())
                    }
                } else {
                    duePulse.snapTo(1f)
                }
            }
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (isDue && days <= 7) androidx.compose.ui.text.font.FontWeight.SemiBold else androidx.compose.ui.text.font.FontWeight.Normal,
                color = color,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.graphicsLayer {
                    val s = duePulse.value
                    scaleX = s
                    scaleY = s
                }
            )
        }
    }
}
