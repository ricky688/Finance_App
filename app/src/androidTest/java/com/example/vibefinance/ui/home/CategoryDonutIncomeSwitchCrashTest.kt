package com.example.vibefinance.ui.home

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.vibefinance.data.entity.TransactionEntity
import com.example.vibefinance.ui.FinanceUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.ZoneId

@RunWith(AndroidJUnit4::class)
class CategoryDonutIncomeSwitchCrashTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun switchingExpenseToIncomeWithDistinctCategoriesAndMonthOnlyIncomeDoesNotCrash() {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        fun ts(day: LocalDate) = day.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()

        val txs = listOf(
            // Expenses in last 7 days
            TransactionEntity(id = 1, accountId = 1, category = "Dining", amount = 180.0, timestamp = ts(today)),
            TransactionEntity(id = 2, accountId = 1, category = "Transport", amount = 45.0, timestamp = ts(today.minusDays(1))),
            // Income in last 7 days + month-only Salary (different keys from Expense palette!)
            TransactionEntity(id = 3, accountId = 1, category = "Investment", amount = -1200.0, timestamp = ts(today)),
            TransactionEntity(id = 4, accountId = 1, category = "Salary", amount = -28000.0, timestamp = ts(today.withDayOfMonth(1))),
        )
        val state = FinanceUiState(isLoading = false, transactions = txs)

        rule.setContent {
            MaterialTheme {
                CategoryDonutChart(state = state)
            }
        }
        rule.waitForIdle()

        // Switch to Income (7d) -> must not crash when Expense & Income palettes crossfade
        rule.onNodeWithTag("DailyCategoryFlow_1").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("DailyCategoryAnalyticsItem_Investment").assertIsDisplayed()

        // Switch to Month scope in Income -> Salary appears cleanly
        rule.onNodeWithTag("DailyCategoryScope_1").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("DailyCategoryAnalyticsItem_Salary").assertIsDisplayed()

        // Rapidly switch back to Expense and back to Income
        rule.onNodeWithTag("DailyCategoryFlow_0").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("DailyCategoryFlow_1").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("DailyCategoryAnalyticsCard").assertIsDisplayed()
    }
}
