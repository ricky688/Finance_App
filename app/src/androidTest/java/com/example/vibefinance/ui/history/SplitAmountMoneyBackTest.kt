package com.example.vibefinance.ui.history

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.getOrNull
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

    @Test
    fun markExpenseAsAaFirstWithoutRecordingPaymentAndShowPendingSummaryCard() {
        var savedCount: Int? = null
        var savedTip = -1
        var recordedPayment = false
        var dismissed = false

        rule.setContent {
            CompositionLocalProvider(LocalExperience provides ExperiencePreferences(motion = MotionLevel.REDUCED)) {
                MaterialTheme {
                    SplitAmountSheet(
                        transaction = expense788,
                        onDismiss = { dismissed = true },
                        accounts = accounts,
                        linkedReimbursements = emptyList(),
                        onRecordReimbursement = { _, _, _, _ -> recordedPayment = true },
                        onSaveAaPlan = { count, tip, _, _ ->
                            savedCount = count
                            savedTip = tip
                        }
                    )
                }
            }
        }

        rule.onNodeWithTag("SplitPeopleCount_3").performScrollTo().performClick()
        rule.onNodeWithTag("SplitSaveAaMarkButton").performScrollTo().assertIsEnabled().performClick()

        rule.runOnIdle {
            assertEquals(3, savedCount)
            assertEquals(0, savedTip)
            assertEquals(false, recordedPayment)
            assertTrue(dismissed)
        }
    }

    @Test
    fun addManualFriendWithPresetAvatarIconAndColor() {
        var savedJson: String? = null
        rule.setContent {
            CompositionLocalProvider(LocalExperience provides ExperiencePreferences(motion = MotionLevel.REDUCED)) {
                MaterialTheme {
                    SplitAmountSheet(
                        transaction = expense788,
                        onDismiss = {},
                        accounts = accounts,
                        linkedReimbursements = emptyList(),
                        onSaveAaPlan = { _, _, json, _ -> savedJson = json }
                    )
                }
            }
        }

        rule.onNodeWithTag("SplitAddPersonButton").performScrollTo().performClick()
        rule.onNodeWithTag("SplitAvatarNameField").performTextReplacement("Momo")
        rule.onNodeWithTag("SplitPresetIcon_🦊").performClick()
        rule.onNodeWithTag("SplitAvatarColor_3").performClick()
        rule.onNodeWithTag("SplitAvatarSaveButton").performClick()

        rule.onNodeWithTag("SplitSaveAaMarkButton").performScrollTo().performClick()
        rule.runOnIdle {
            val decoded = decodeAaParticipants(savedJson)
            assertEquals(1, decoded.size)
            assertEquals("Momo", decoded.single().name)
            assertEquals("🦊", decoded.single().presetIcon)
            assertEquals(3, decoded.single().colorIndex)
        }
    }

    @Test
    fun customAmountSplitSavesCustomUserShareAndPerFriendShares() {
        var savedUserShare: Double? = null
        var savedJson: String? = null

        rule.setContent {
            CompositionLocalProvider(LocalExperience provides ExperiencePreferences(motion = MotionLevel.REDUCED)) {
                MaterialTheme {
                    SplitAmountSheet(
                        transaction = expense788,
                        onDismiss = {},
                        accounts = accounts,
                        linkedReimbursements = emptyList(),
                        onSaveAaPlan = { _, _, json, userShare ->
                            savedJson = json
                            savedUserShare = userShare
                        }
                    )
                }
            }
        }

        rule.onNodeWithTag("SplitPeopleCount_3").performScrollTo().performClick()
        rule.onNodeWithTag("SplitModeCustomChip").performScrollTo().performClick()
        rule.onNodeWithTag("SplitCustomAmount_self").performScrollTo().performTextReplacement("188.00")
        rule.onNodeWithTag("SplitCustomAmount_guest:1").performScrollTo().performTextReplacement("350.00")
        rule.onNodeWithTag("SplitCustomAmount_guest:2").performScrollTo().performTextReplacement("250.00")
        rule.onNodeWithTag("SplitSaveAaMarkButton").performScrollTo().performClick()

        rule.runOnIdle {
            assertEquals(188.0, savedUserShare!!, 0.001)
            val decoded = decodeAaParticipants(savedJson)
            assertEquals(2, decoded.size)
            assertEquals(350.0, decoded.first { it.id == "guest:1" }.customAmount!!, 0.001)
            assertEquals(250.0, decoded.first { it.id == "guest:2" }.customAmount!!, 0.001)
        }
    }

    @Test
    fun groupingTwoContactsMergesPayerAndPrefillsCombinedTwoPersonShare() {
        var savedCount: Int? = null
        var savedJson: String? = null
        var recordedAmount: Double? = null
        val dinner400 = expense788.copy(id = 400L, amount = 400.0, description = "Group Dinner")

        rule.setContent {
            CompositionLocalProvider(LocalExperience provides ExperiencePreferences(motion = MotionLevel.REDUCED)) {
                MaterialTheme {
                    SplitAmountSheet(
                        transaction = dinner400,
                        onDismiss = {},
                        accounts = accounts,
                        linkedReimbursements = emptyList(),
                        onRecordReimbursement = { _, amount, _, _ -> recordedAmount = amount },
                        onSaveAaPlan = { count, _, json, _ ->
                            savedCount = count
                            savedJson = json
                        }
                    )
                }
            }
        }

        // 4 people ($100 each): merge guest:1 + guest:2 -> still 4 people total, merged payer owes $200
        rule.onNodeWithTag("SplitPeopleCount_4").performScrollTo().performClick()
        rule.onNodeWithTag("SplitMergeGroupButton").performScrollTo().performClick()
        rule.onNodeWithTag("SplitGroupPick_guest:1").performClick()
        rule.onNodeWithTag("SplitGroupPick_guest:2").performClick()
        rule.onNodeWithTag("SplitGroupConfirmButton").performClick()

        // Selecting the merged group chip in Money Back must prefill $200.00 (2 shares out of 4)
        rule.onNode(
            androidx.compose.ui.test.SemanticsMatcher("merged payer chip") { node ->
                val tag = node.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.TestTag)
                tag != null && tag.startsWith("SplitPayerChip_group:")
            }
        ).performScrollTo().performClick()

        rule.onNodeWithTag("SplitRecordReimbursementButton").performScrollTo().performClick()
        rule.onNodeWithTag("SplitSaveAaMarkButton").performScrollTo().performClick()

        rule.runOnIdle {
            assertEquals(200.0, recordedAmount!!, 0.001)
            assertEquals(4, savedCount)
            val decoded = decodeAaParticipants(savedJson)
            val g1 = decoded.first { it.id == "guest:1" }.groupId
            val g2 = decoded.first { it.id == "guest:2" }.groupId
            assertEquals(g1, g2)
            assert(g1 != null && g1.isNotBlank())
        }
    }
}
