package com.example.vibefinance.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.vibefinance.R
import com.example.vibefinance.theme.VibeMotion
import com.example.vibefinance.ui.FinanceUiState
import com.example.vibefinance.ui.preferences.LocalExperience
import com.example.vibefinance.ui.preferences.MotionLevel
import com.example.vibefinance.ui.preferences.PrivacyText as Text
import com.example.vibefinance.util.CurrencyEngine
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun PeriodIncomeEstimateCard(state: FinanceUiState, modifier: Modifier = Modifier) {
    val period = state.budgetInfo?.takeIf { it.daysLeft > 0 && it.endDate >= it.startDate }
    val locale = LocalConfiguration.current.locales[0]
    val formatter = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale) }
    val dateRange = period?.let {
        val zone = ZoneId.systemDefault()
        "${formatter.format(Instant.ofEpochMilli(it.startDate).atZone(zone))} – ${formatter.format(Instant.ofEpochMilli(it.endDate).atZone(zone))}"
    }
    val motion = LocalExperience.current.motion
    val arrowGlide = remember { Animatable(if (motion == MotionLevel.MINIMAL) 1f else 0f) }
    LaunchedEffect(motion) {
        when (motion) {
            MotionLevel.MINIMAL -> arrowGlide.snapTo(1f)
            MotionLevel.REDUCED -> arrowGlide.animateTo(1f, tween(260, easing = FastOutSlowInEasing))
            MotionLevel.FULL -> {
                delay(120L)
                arrowGlide.animateTo(1f, VibeMotion.defaultSpatial())
            }
        }
    }
    val amountLabel = period?.estimatedIncome?.let(CurrencyEngine::formatHkd)
        ?: stringResource(R.string.period_income_not_set)
    Card(modifier.fillMaxWidth().testTag("PeriodIncomeEstimateCard"), shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.AutoMirrored.Filled.TrendingUp,
                    null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.graphicsLayer {
                        val p = arrowGlide.value
                        alpha = p.coerceIn(0f, 1f)
                        if (motion == MotionLevel.FULL) {
                            val d = (1f - p) * 10.dp.toPx()
                            translationX = -d
                            translationY = d
                        }
                    }
                )
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.period_income_title), style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f))
            }
            if (dateRange != null) Text(dateRange, style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.testTag("IncomeEstimatePeriod"))
            AnimatedContent(
                targetState = amountLabel,
                transitionSpec = {
                    if (motion == MotionLevel.MINIMAL) {
                        androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None
                    } else {
                        (slideInVertically(VibeMotion.fastSpatial()) { it / 3 } + fadeIn(VibeMotion.fastEffects())) togetherWith fadeOut(VibeMotion.fastEffects())
                    }
                },
                label = "periodIncomeAmountTransition"
            ) { label ->
                Text(
                    label,
                    style = MaterialTheme.typography.headlineSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("PeriodIncomeEstimateAmount")
                )
            }
            if (period != null && period.incomeEstimatePeriods > 0) {
                Text(pluralStringResource(R.plurals.period_income_learned, period.incomeEstimatePeriods, period.incomeEstimatePeriods),
                    style = MaterialTheme.typography.bodySmall, modifier = Modifier.testTag("IncomeEstimateBasis"))
                if (period.incomeEstimatePartialHistory) Text(stringResource(R.string.period_income_partial),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(stringResource(if (period == null) R.string.period_income_requires_budget else R.string.period_income_reference),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
