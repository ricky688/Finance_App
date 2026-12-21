package com.example.vibefinance.ui.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.vibefinance.R
import com.example.vibefinance.data.entity.TransactionEntity
import com.example.vibefinance.data.entity.historyAmountFor
import com.example.vibefinance.ui.components.AppButtonDefaults
import com.example.vibefinance.ui.components.CompletePressFilledTonalButton
import com.example.vibefinance.ui.common.ScrollBlurContainer
import com.example.vibefinance.ui.preferences.LocalExperience
import com.example.vibefinance.ui.motion.StaggeredPane
import com.example.vibefinance.ui.motion.paneEntrance
import com.example.vibefinance.util.CurrencyEngine

@Composable
internal fun HistoryOverview(
    records: List<TransactionEntity>,
    accountId: Long?,
    onAdd: (() -> Unit)?,
    modifier: Modifier = Modifier,
    periodCard: (@Composable () -> Unit)? = null,
    analyticsCard: (@Composable () -> Unit)? = null,
) {
    val (income, expense) = remember(records, accountId) {
        var income = 0.0
        var expense = 0.0
        for (record in records) {
            if (record.toAccountId != null || record.isBalanceAdjustment) continue
            val delta = record.historyAmountFor(accountId)
            if (delta > 0) income += delta else expense -= delta
        }
        income to expense
    }
    StaggeredPane(modifier.fillMaxSize().testTag("HistoryOverview")) {
        val scroll = rememberScrollState()
        ScrollBlurContainer(scroll, vertical = true) { edges ->
            Column(
                edges.fillMaxSize().verticalScroll(scroll).padding(bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth().testTag("HistoryOverviewTotals").paneEntrance(0),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                ) {
                    Column(
                        Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                stringResource(R.string.history_results_count, records.size),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            if (onAdd != null) {
                                CompletePressFilledTonalButton(
                                    onClick = onAdd,
                                    shapes = AppButtonDefaults.shapes(),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Default.Add, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        stringResource(R.string.analytics_add_transaction),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OverviewAmount(
                                label = R.string.total_income_label,
                                amount = income,
                                amountColor = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.weight(1f)
                            )
                            OverviewAmount(
                                label = R.string.total_expense_label,
                                amount = expense,
                                amountColor = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                if (periodCard != null) {
                    Box(Modifier.fillMaxWidth().paneEntrance(1)) { periodCard() }
                }
                if (analyticsCard != null) {
                    Box(Modifier.fillMaxWidth().paneEntrance(2)) { analyticsCard() }
                }
            }
        }
    }
}

@Composable
private fun OverviewAmount(
    label: Int,
    amount: Double,
    amountColor: Color,
    modifier: Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                stringResource(label),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                if (LocalExperience.current.hideAmounts) "••••" else CurrencyEngine.formatHkd(amount),
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
                color = amountColor,
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = 22.sp)
            )
        }
    }
}
