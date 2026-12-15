package com.example.vibefinance.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationKeywordMatcherTest {

    @Test
    fun matchesChineseCardNotificationAndExtractsFillerChunks() {
        val event = NotificationOverlayEvent(
            id = "zh-1",
            packageName = "hk.com.hsbc.hsbchk",
            appLabel = "HSBC HK",
            rawTitle = "匯豐銀行信用卡消費提示",
            rawText = "您已透過 Visa 尾號 1234 於 Starbucks 消費 HK$128.50，感謝您的使用。",
            receivedAt = 1_700_000_000_000L,
            amount = 128.50,
            merchant = "Starbucks",
            assetHint = "HSBC Visa",
            cardLast4 = "1234",
            resolvedAccountName = "HSBC Visa",
            resolvedCategory = "Dining"
        )

        val plan = NotificationKeywordMatcher.buildPlan(event)

        val roles = plan.steps.map { it.role }
        assertTrue(ExtractedKeywordRole.TYPE in roles)
        assertTrue(ExtractedKeywordRole.AMOUNT in roles)
        assertTrue(ExtractedKeywordRole.ACCOUNT in roles)
        assertTrue(ExtractedKeywordRole.MERCHANT in roles)

        val amountStep = plan.steps.first { it.role == ExtractedKeywordRole.AMOUNT }
        assertTrue(amountStep.extractedText.contains("128.50"))
        assertEquals("HK$128.50", amountStep.resolvedMeaning)
        assertTrue(amountStep.subWordRanges.isNotEmpty())

        val accountStep = plan.steps.first { it.role == ExtractedKeywordRole.ACCOUNT }
        assertTrue(accountStep.extractedText.contains("1234"))
        assertEquals("HSBC Visa", accountStep.resolvedMeaning)

        val merchantStep = plan.steps.first { it.role == ExtractedKeywordRole.MERCHANT }
        assertEquals("Starbucks", merchantStep.extractedText)
        assertEquals("Dining", merchantStep.resolvedMeaning)

        // Ensure no two RAW_BODY spans overlap
        val bodyRanges = plan.steps.filter { it.sourceZone == KeywordSourceZone.RAW_BODY }.map { it.range }
            .sortedBy { it.first }
        for (i in 1 until bodyRanges.size) {
            assertTrue(bodyRanges[i].first > bodyRanges[i - 1].last)
        }

        // Remaining filler words must be non-empty and never overlap matched keyword spans
        assertTrue(plan.fillerChunks.isNotEmpty())
        assertTrue(plan.fillerChunks.any { it.text.contains("感謝") || it.text.contains("您已") })
        for (filler in plan.fillerChunks) {
            assertFalse(
                bodyRanges.any { used ->
                    filler.range.first <= used.last && used.first <= filler.range.last
                }
            )
        }
    }

    @Test
    fun fallsBackToAppHeaderWhenAccountNotInRawBody() {
        val event = NotificationOverlayEvent(
            id = "hdr-1",
            packageName = "com.hsbc.payme",
            appLabel = "PayMe",
            rawTitle = "Payment complete",
            rawText = "You paid HK$42.00 to 7-Eleven.",
            receivedAt = 1_700_000_000_000L,
            amount = 42.0,
            merchant = "7-Eleven",
            assetHint = "PayMe Wallet",
            resolvedAccountName = "PayMe",
            resolvedCategory = "Shopping"
        )

        val plan = NotificationKeywordMatcher.buildPlan(event)
        val accountStep = plan.steps.firstOrNull { it.role == ExtractedKeywordRole.ACCOUNT }
        assertNotNull(accountStep)
        assertEquals(KeywordSourceZone.APP_HEADER, accountStep!!.sourceZone)
        assertEquals("PayMe", accountStep.extractedText)
    }

    @Test
    fun includesRemainingBalanceWhenPresent() {
        val event = NotificationOverlayEvent(
            id = "oct-1",
            packageName = "com.octopuscards.nfc_reader",
            appLabel = "Octopus",
            rawTitle = "八達通付款",
            rawText = "於港鐵消費 HK$14.80，餘額 HK$205.20。",
            receivedAt = 1_700_000_000_000L,
            amount = 14.80,
            merchant = "港鐵",
            assetHint = "Smart Octopus",
            balanceRemaining = 205.20,
            resolvedAccountName = "Smart Octopus",
            resolvedCategory = "Transport"
        )

        val plan = NotificationKeywordMatcher.buildPlan(event)
        val balanceStep = plan.steps.firstOrNull { it.role == ExtractedKeywordRole.BALANCE }
        assertNotNull(balanceStep)
        assertTrue(balanceStep!!.extractedText.contains("205.20"))
        assertEquals("HK$205.20", balanceStep.resolvedMeaning)
    }
}
