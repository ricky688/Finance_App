package com.example.vibefinance.ui.history

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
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
    StaggeredPane(modifier.widthIn(max = 520.dp).testTag("HistoryOverview")) {
        Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainerLow) {
            val scroll = rememberScrollState()
            ScrollBlurContainer(scroll, vertical = true) { edges ->
                Column(
                    edges.verticalScroll(scroll).padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(stringResource(R.string.history_results_count, records.size),
                        Modifier.paneEntrance(0), style = MaterialTheme.typography.titleLarge)
                    OverviewAmount(R.string.total_income_label, income, Modifier.paneEntrance(1))
                    OverviewAmount(R.string.total_expense_label, expense, Modifier.paneEntrance(2))
                    Text(stringResource(R.string.adaptive_choose_record),
                        Modifier.paneEntrance(3), style = MaterialTheme.typography.bodyMedium)
                    if (onAdd != null) {
                        CompletePressFilledTonalButton(
                            onClick = onAdd, modifier = Modifier.paneEntrance(4),
                            shapes = AppButtonDefaults.shapes()
                        ) {
                            Icon(Icons.Default.Add, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.analytics_add_transaction))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OverviewAmount(label: Int, amount: Double, modifier: Modifier) {
    Surface(modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
            Text(stringResource(label), style = MaterialTheme.typography.labelLarge)
            Text(if (LocalExperience.current.hideAmounts) "••••" else CurrencyEngine.formatHkd(amount), style = MaterialTheme.typography.headlineMedium,
                maxLines = 1, autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = 28.sp))
        }
    }
}
