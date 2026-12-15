package com.example.vibefinance.service

import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NotificationOverlayQueueTest {
    private val context: Context
        get() = RuntimeEnvironment.getApplication()

    @Before
    fun setUp() {
        NotificationOverlayQueue.resetForTest(context)
    }

    @Test
    fun enqueuePendingAndUpgradeToLoggedDeduplicates() {
        val payment = PendingPayment(
            id = "pay-100",
            fingerprint = "fp-100",
            sourcePackage = "com.bank.app",
            assetHint = "Visa 1234",
            merchant = "Starbucks",
            amount = 55.0,
            detectedAt = System.currentTimeMillis(),
            cardLast4 = "1234",
            rawTitle = "Transaction Alert",
            rawText = "Spent HK$55.00 at Starbucks with 1234"
        )

        NotificationOverlayQueue.enqueuePending(context, payment, "Bank App")
        assertEquals(1, NotificationOverlayQueue.queue.value.size)
        assertTrue(NotificationOverlayQueue.queue.value.first().isPending)

        // Upgrade while still unpresented
        NotificationOverlayQueue.enqueueOrUpgradeLogged(
            context = context,
            payment = payment,
            appLabel = "Bank App",
            transactionId = 99L,
            resolvedAccountName = "Visa Platinum",
            resolvedCategory = "Dining"
        )
        assertEquals(1, NotificationOverlayQueue.queue.value.size)
        val upgraded = NotificationOverlayQueue.queue.value.first()
        assertFalse(upgraded.isPending)
        assertEquals(99L, upgraded.transactionId)
        assertEquals("Visa Platinum", upgraded.resolvedAccountName)

        // Mark presented: removed and won't re-queue same ID
        NotificationOverlayQueue.markPresentedAndPop(context, payment.id)
        assertTrue(NotificationOverlayQueue.queue.value.isEmpty())

        NotificationOverlayQueue.enqueuePending(context, payment, "Bank App")
        assertTrue(NotificationOverlayQueue.queue.value.isEmpty())
    }

    @Test
    fun disablingOverlayClearsAndBlocksAutomaticEnqueues() {
        val payment = PendingPayment(
            id = "pay-200",
            fingerprint = "fp-200",
            sourcePackage = "com.bank.app",
            assetHint = "Visa",
            merchant = "MUJI",
            amount = 88.0,
            detectedAt = System.currentTimeMillis(),
            rawTitle = "Spent HK$88",
            rawText = "Spent HK$88 at MUJI"
        )

        NotificationOverlayQueue.setEnabled(context, false)
        assertFalse(NotificationOverlayQueue.enabled.value)

        NotificationOverlayQueue.enqueuePending(context, payment, "Bank App")
        assertTrue(NotificationOverlayQueue.queue.value.isEmpty())

        NotificationOverlayQueue.setEnabled(context, true)
        NotificationOverlayQueue.enqueuePending(context, payment, "Bank App")
        assertEquals(1, NotificationOverlayQueue.queue.value.size)
    }
}
