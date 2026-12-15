package com.example.vibefinance.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import com.example.vibefinance.service.NotificationOverlayEvent
import com.example.vibefinance.theme.VibeMotion
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class NotificationExtractionOverlayTest {
    @get:Rule
    val rule = createComposeRule()

    @After
    fun tearDown() {
        VibeMotion.reduced = false
    }

    private fun sampleEvent(isPending: Boolean = false) = NotificationOverlayEvent(
        id = "ui-test-1",
        packageName = "com.example.vibefinance",
        appLabel = "HSBC HK",
        rawTitle = "匯豐信用卡提示",
        rawText = "您已透過 Visa 尾號 1234 於 Starbucks 消費 HK$128.50，感謝使用。",
        receivedAt = System.currentTimeMillis(),
        amount = 128.50,
        merchant = "Starbucks",
        assetHint = "HSBC Visa",
        cardLast4 = "1234",
        transactionType = "EXPENSE",
        isPending = isPending,
        paymentId = "pay-ui-1",
        transactionId = if (isPending) null else 42L,
        resolvedAccountName = "HSBC Visa",
        resolvedCategory = "Dining"
    )

    @Test
    fun bannerTapExpandsToFocusExtractsKeywordsDiscardsFillersAndCompletesCleanly() {
        val sample = sampleEvent(isPending = false)
        var queued by mutableStateOf(listOf(sample))
        var focused by mutableStateOf<NotificationOverlayEvent?>(null)
        var viewedTxId: Long? = null

        rule.setContent {
            MaterialTheme {
                NotificationExtractionOverlayHost(
                    queuedEvents = queued,
                    focusedEvent = focused,
                    onDismissBanner = { queued = emptyList() },
                    onTapBanner = {
                        queued = emptyList()
                        focused = it
                    },
                    onDismissTheater = { focused = null },
                    onChooseAccountForPending = { focused = null },
                    onViewTransactionDetail = { txId ->
                        viewedTxId = txId
                        focused = null
                    }
                )
            }
        }

        // Top Morphe-style banner appears
        rule.onNodeWithTag("MorpheNotificationBanner").assertIsDisplayed()

        // Tap banner -> container focus theater opens
        rule.onNodeWithTag("MorpheNotificationBanner").performClick()
        rule.onNodeWithTag("NotificationFocusTheater").assertIsDisplayed()

        // Wait for keyword word-by-word cascade + rubbish-bin discard to finish cleanly
        rule.waitUntil(8_000) {
            rule.onAllNodesWithTag("NotificationTheaterCompletedBadge").fetchSemanticsNodes().isNotEmpty()
        }

        rule.onNodeWithTag("NotificationTheaterCompletedBadge").assertIsDisplayed()
        rule.onNodeWithTag("ExtractedChip_AMOUNT").assertIsDisplayed()
        rule.onNodeWithTag("ExtractedChip_ACCOUNT").assertIsDisplayed()
        rule.onNodeWithTag("ExtractedChip_MERCHANT").assertIsDisplayed()
        rule.onNodeWithTag("NotificationTheaterDoneBtn").assertIsDisplayed()
        rule.onNodeWithTag("NotificationTheaterViewBtn").performClick()

        assertEquals(42L, viewedTxId)
        assertTrue(rule.onAllNodesWithTag("NotificationFocusTheater").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun minimalMotionModeStillCompletesCleanly() {
        VibeMotion.reduced = true
        val sample = sampleEvent(isPending = true)
        var chooseClicked = false

        rule.setContent {
            MaterialTheme {
                NotificationFocusExtractionTheater(
                    event = sample,
                    onDismiss = {},
                    onChooseAccount = { chooseClicked = true }
                )
            }
        }

        rule.waitUntil(5_000) {
            rule.onAllNodesWithTag("NotificationTheaterCompletedBadge").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithTag("NotificationTheaterChooseBtn").performClick()
        assertTrue(chooseClicked)
    }

    @Test
    fun bannerSwipeLeftDismissesBannerCleanly() {
        val sample = sampleEvent(isPending = true)
        var queued by mutableStateOf(listOf(sample))
        var dismissed = false

        rule.setContent {
            MaterialTheme {
                NotificationExtractionOverlayHost(
                    queuedEvents = queued,
                    focusedEvent = null,
                    onDismissBanner = {
                        dismissed = true
                        queued = emptyList()
                    },
                    onTapBanner = {},
                    onDismissTheater = {},
                    onChooseAccountForPending = {},
                    onViewTransactionDetail = {}
                )
            }
        }

        rule.onNodeWithTag("MorpheNotificationBanner").assertIsDisplayed()
        rule.onNodeWithTag("MorpheNotificationBanner").performTouchInput { swipeLeft() }
        rule.waitUntil(3_000) { dismissed }
        assertTrue(dismissed)
        assertTrue(rule.onAllNodesWithTag("MorpheNotificationBanner").fetchSemanticsNodes().isEmpty())
    }
}
