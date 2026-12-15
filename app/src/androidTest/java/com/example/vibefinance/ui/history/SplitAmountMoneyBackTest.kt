package com.example.vibefinance.ui.history

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import com.example.vibefinance.data.entity.AccountEntity
import com.example.vibefinance.data.entity.AccountType
import com.example.vibefinance.data.entity.TransactionEntity
import com.example.vibefinance.ui.BatchTransactionResult
import com.example.vibefinance.ui.preferences.ExperiencePreferences
import com.example.vibefinance.ui.preferences.LocalExperience
import com.example.vibefinance.ui.preferences.MotionLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SplitAmountMoneyBackTest {

    @get:Rule
    val rule = createComposeRule()

    private val accounts = listOf(
        AccountEntity(id = 1L, name = "Savings Bank", type = AccountType.BANK, balance = 5000.0, icon = "bank"),
        AccountEntity(id = 2L, name = "Visa Card", type = AccountType.CC, balance = 1200.0, icon = "card"),
        AccountEntity(id = 3L, name = "Stocks", type = AccountType.INVESTMENT, balance = 9000.0, icon = "chart"),
    )

    private val expense788 = TransactionEntity(
        id = 788L,
        amount = 788.0,
        category = "Dining",
        accountId = 2L,
        timestamp = System.currentTimeMillis() - 60_000L,
        description = "Hotpot Dinner"
    )

    @Test
    fun split788DirectlySelectFourPeopleAndRecordRounded200MoneyBackToBank() {
        val recorded = mutableListOf<Triple<String, Double, Long>>()
        var resultState by mutableStateOf<BatchTransactionResult?>(null)
        var dismissed = false

        rule.setContent {
            CompositionLocalProvider(LocalExperience provides ExperiencePreferences(motion = MotionLevel.REDUCED)) {
                MaterialTheme {
                    SplitAmountSheet(
                        transaction = expense788,
                        onDismiss = { dismissed = true },
                        accounts = accounts,
                        linkedReimbursements = emptyList(),
                        reimbursementResult = resultState,
                        onRecordReimbursement = { reqId, amount, accountId, _ ->
                            recorded += Triple(reqId, amount, accountId)
                            resultState = BatchTransactionResult(reqId, processing = true)
                        }
                    )
                }
            }
        }

        // Investment account must never appear as a Money Back destination
        rule.onNodeWithTag("SplitAccountChip_3").assertDoesNotExist()

        // Directly tap 4 people -> 788 / 4 = 197.00 per share (default "All remaining" = 591.00)
        rule.onNodeWithTag("SplitPeopleCount_4").performScrollTo().performClick()
        rule.onNodeWithTag("SplitCollectedAmountInput").performScrollTo().assertTextContains("591.00", substring = true)

        // Tap Friend 1 chip -> switches expected share to 197.00 and offers Round Up 200 chip
        rule.onNodeWithTag("SplitPayerChip_guest:1").performScrollTo().performClick()
        rule.onNodeWithTag("SplitCollectedAmountInput").performScrollTo().assertTextContains("197.00", substring = true)

        // Tap 200 round-up chip and pick Savings Bank (id = 1)
        rule.onNodeWithTag("SplitRoundUpChip_200").performScrollTo().performClick()
        rule.onNodeWithTag("SplitCollectedAmountInput").assertTextContains("200.00", substring = true)
        rule.onNodeWithTag("SplitAccountChip_1").performScrollTo().performClick()
        rule.onNodeWithTag("SplitRecordReimbursementButton").performScrollTo().assertIsEnabled().performClick()

        rule.runOnIdle {
            assertEquals(1, recorded.size)
            assertEquals(200.0, recorded.single().second, 0.001)
            assertEquals(1L, recorded.single().third)
            assertTrue(recorded.single().first.isNotBlank())
            resultState = BatchTransactionResult(recorded.single().first, processing = false, error = "Storage error")
        }

        rule.onNodeWithTag("SplitReimbursementError").performScrollTo().assertTextContains("Storage error")
        assertEquals(false, dismissed)
    }

    @Test
    fun transactionDetailDialogShowsExpenseRecoverySummaryAndQuickMoneyBack() {
        val recorded = mutableListOf<Pair<Double, Long>>()
        val linked200 = TransactionEntity(
            id = 789L,
            amount = -200.0,
            category = "Reimbursement",
            accountId = 1L,
            timestamp = expense788.timestamp + 10_000L,
            description = "Friend 1",
            reimbursementOf = 788L
        )

        rule.setContent {
            CompositionLocalProvider(LocalExperience provides ExperiencePreferences(motion = MotionLevel.REDUCED)) {
                MaterialTheme {
                    TransactionDetailDialog(
                        transaction = expense788,
                        accounts = accounts,
                        onDismissRequest = {},
                        onEdit = {},
                        onDelete = {},
                        allTransactions = listOf(expense788, linked200),
                        onRecordReimbursement = { _, amount, accountId, _ ->
                            recorded += amount to accountId
                        }
                    )
                }
            }
        }

        rule.onNodeWithTag("ExpenseReimbursementSummaryCard").performScrollTo().assertExists()
        rule.onNodeWithTag("TransactionMoneyBackButton").performScrollTo().performClick()
        rule.onNodeWithTag("QuickMoneyBackAmountField").performTextReplacement("200")
        rule.onNodeWithTag("QuickMoneyBackSaveBtn").performClick()

        rule.runOnIdle {
            assertEquals(1, recorded.size)
            assertEquals(200.0, recorded.single().first, 0.001)
            assertEquals(1L, recorded.single().second)
        }
    }
}
