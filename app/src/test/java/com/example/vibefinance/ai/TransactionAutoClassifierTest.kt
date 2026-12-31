package com.example.vibefinance.ai

import com.example.vibefinance.data.InMemoryDatabase
import com.example.vibefinance.data.entity.ExpenseIcon
import com.example.vibefinance.data.entity.ExpenseSymbol
import com.example.vibefinance.data.entity.TransactionEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TransactionAutoClassifierTest {

    @Test
    fun normalizesRealBankAndPosMerchantNoise() {
        assertEquals("mcdonalds", TransactionAutoClassifier.normalizeMerchant("McDonalds 900194").canonical)
        assertEquals("mcdonalds", TransactionAutoClassifier.normalizeMerchant("McDonalds 900238").canonical)
        assertEquals("master beef", TransactionAutoClassifier.normalizeMerchant("MASTER BEEF 30...").canonical)
        assertEquals("mono mono", TransactionAutoClassifier.normalizeMerchant("MONO MONO (NGA...").canonical)
        assertEquals("sushiro k", TransactionAutoClassifier.normalizeMerchant("BBMSL*Sushiro K...").canonical)
        assertEquals("zoek", TransactionAutoClassifier.normalizeMerchant("ZOEK HONG KONG LTD").canonical)
    }

    @Test
    fun classifiesRealHongKongNotificationSamplesWithFineGrainedIcons() {
        val masterBeef = TransactionAutoClassifier.classify(merchant = "MASTER BEEF 30...", history = emptyList())
        assertEquals("Food & Drink", masterBeef.category)
        assertEquals(ExpenseIcon.symbol(ExpenseSymbol.FOOD), masterBeef.customIcon)

        val minibus = TransactionAutoClassifier.classify(merchant = "小巴", history = emptyList())
        assertEquals("Transport", minibus.category)
        assertEquals(ExpenseIcon.symbol(ExpenseSymbol.TRANSPORT), minibus.customIcon)

        val monoMono = TransactionAutoClassifier.classify(merchant = "MONO MONO (NGA...", history = emptyList())
        assertEquals("Shopping", monoMono.category)
        assertEquals(ExpenseIcon.symbol(ExpenseSymbol.SHOPPING), monoMono.customIcon)

        val sushiro = TransactionAutoClassifier.classify(merchant = "BBMSL*Sushiro K...", history = emptyList())
        assertEquals("Food & Drink", sushiro.category)
        assertEquals(ExpenseIcon.symbol(ExpenseSymbol.FOOD), sushiro.customIcon)

        val starbucks = TransactionAutoClassifier.classify(merchant = "PAYME*STARBUCKS #412", history = emptyList())
        assertEquals("Food & Drink", starbucks.category)
        assertEquals(ExpenseIcon.symbol(ExpenseSymbol.COFFEE), starbucks.customIcon)

        val steam = TransactionAutoClassifier.classify(merchant = "STEAM GAMES HK", history = emptyList())
        assertEquals("Entertainment", steam.category)
        assertEquals(ExpenseIcon.symbol(ExpenseSymbol.GAMES), steam.customIcon)

        val shell = TransactionAutoClassifier.classify(merchant = "SHELL HK-KOWLOON", history = emptyList())
        assertEquals("Transport", shell.category)
        assertEquals(ExpenseIcon.symbol(ExpenseSymbol.CAR), shell.customIcon)

        val gym = TransactionAutoClassifier.classify(merchant = "24/7 FITNESS CAUSEWAY BAY", history = emptyList())
        assertEquals("Health", gym.category)
        assertEquals(ExpenseIcon.symbol(ExpenseSymbol.FITNESS), gym.customIcon)

        val flight = TransactionAutoClassifier.classify(merchant = "HK EXPRESS AIRWAYS", history = emptyList())
        assertEquals("Travel", flight.category)
        assertEquals(ExpenseIcon.symbol(ExpenseSymbol.FLIGHT), flight.customIcon)
    }

    @Test
    fun avoidsFalseSubstringCollisions() {
        val business = TransactionAutoClassifier.classify(merchant = "ACME BUSINESS SOLUTIONS", history = emptyList())
        assertNotEquals("Transport", business.category)

        val steam = TransactionAutoClassifier.classify(merchant = "STEAMGAMES.COM", history = emptyList())
        assertNotEquals("Food & Drink", steam.category)
    }

    @Test
    fun learnsCategoryAndCustomIconFromUserHistoryAndExplicitRules() {
        val context = RuntimeEnvironment.getApplication()
        val now = System.currentTimeMillis()
        val history = listOf(
            TransactionEntity(
                id = 1L,
                amount = 190.0,
                category = "Shopping",
                timestamp = now - 86_400_000L,
                accountId = 1L,
                description = "ZOEK HONG KONG",
                customIcon = ExpenseIcon.symbol(ExpenseSymbol.GIFT)
            )
        )

        val predicted = TransactionAutoClassifier.classify(
            context = context,
            merchant = "ZOEK HONG KONG (TST)",
            history = history
        )
        assertEquals("Shopping", predicted.category)
        assertEquals(ExpenseIcon.symbol(ExpenseSymbol.GIFT), predicted.customIcon)
        assertEquals("history", predicted.source)

        // Explicit user rule overrides lexicon and persists custom icon
        MerchantRuleEngine.learnRule(
            context,
            "八達通App",
            "Transport",
            ExpenseIcon.symbol(ExpenseSymbol.TRANSPORT)
        )
        val learned = TransactionAutoClassifier.classify(
            context = context,
            merchant = "八達通App",
            history = emptyList()
        )
        assertEquals("Transport", learned.category)
        assertEquals(ExpenseIcon.symbol(ExpenseSymbol.TRANSPORT), learned.customIcon)
        assertEquals("user_rule", learned.source)

        // Unknown merchant with no history returns Other + null icon
        val unknown = TransactionAutoClassifier.classify(
            context = null,
            merchant = "XYZQ RANDOM 1234",
            history = emptyList()
        )
        assertEquals("Other", unknown.category)
        assertNull(unknown.customIcon)
    }
}
