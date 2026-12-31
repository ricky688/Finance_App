package com.example.vibefinance.data.entity

import com.example.vibefinance.util.BackupStateCodec
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SubscriptionIdentityTest {

    @Test
    fun billingChannelFromNameIsCaseInsensitiveAndSafe() {
        assertEquals(SubscriptionBillingChannel.GOOGLE_PLAY, SubscriptionBillingChannel.fromName("GOOGLE_PLAY"))
        assertEquals(SubscriptionBillingChannel.IN_APP, SubscriptionBillingChannel.fromName("in_app"))
        assertEquals(SubscriptionBillingChannel.OTHER, SubscriptionBillingChannel.fromName(" other "))
        assertNull(SubscriptionBillingChannel.fromName(null))
        assertNull(SubscriptionBillingChannel.fromName(""))
        assertNull(SubscriptionBillingChannel.fromName("UNKNOWN_STORE"))
    }

    @Test
    fun googlePlaySubscriptionsUriIncludesOptionalPackage() {
        assertEquals(
            "https://play.google.com/store/account/subscriptions",
            SubscriptionQuickLaunch.googlePlaySubscriptionsUri(null)
        )
        assertEquals(
            "https://play.google.com/store/account/subscriptions",
            SubscriptionQuickLaunch.googlePlaySubscriptionsUri("  ")
        )
        assertEquals(
            "https://play.google.com/store/account/subscriptions?package=com.netflix.mediaclient",
            SubscriptionQuickLaunch.googlePlaySubscriptionsUri("com.netflix.mediaclient")
        )
    }

    @Test
    fun subscriptionDefaultsKeepLegacyRecordsCompatible() {
        val legacy = SubscriptionEntity(
            id = 1L,
            name = "Legacy Sub",
            amount = 50.0,
            category = "Entertainment",
            frequency = "Monthly",
            nextPaymentDate = 1_700_000_000_000L,
            accountId = 1L
        )
        assertNull(legacy.iconPackageName)
        assertNull(legacy.billingChannel)
        assertNull(legacy.billingChannelCustom)
        assertNull(legacy.resolvedBillingChannel())
    }

    @Test
    fun backupCodecAcceptsOptionalIconAndChannelAndRejectsInvalidChannel() {
        fun sampleBackup(subscription: JSONObject): JSONObject = JSONObject().apply {
            put("accounts", JSONArray().put(JSONObject().apply {
                put("id", 1L); put("name", "Card"); put("type", "CC"); put("balance", 0.0)
                put("icon", "card"); put("isExcludedFromNetWorth", false)
            }))
            put("transactions", JSONArray())
            put("budgets", JSONArray())
            put("subscriptions", JSONArray().put(subscription))
            put("discountShops", JSONArray())
            put("categoryLimits", JSONObject())
            put("categoryMergeRules", JSONObject().put("expense", JSONObject()).put("income", JSONObject()))
            put("savedAspects", JSONArray())
            put("nextAccountId", 2L); put("nextTransactionId", 1L); put("nextSubscriptionId", 2L); put("nextDiscountShopId", 1L)
            put("creditCardSourceTransfersReconciled", true)
        }

        val valid = JSONObject().apply {
            put("id", 1L); put("name", "YouTube Premium"); put("amount", 78.0); put("category", "Entertainment")
            put("frequency", "Monthly"); put("nextPaymentDate", 1_700_000_000_000L); put("accountId", 1L)
            put("iconPackageName", "com.google.android.youtube")
            put("billingChannel", "GOOGLE_PLAY")
        }
        val legacy = JSONObject().apply {
            put("id", 1L); put("name", "Legacy"); put("amount", 20.0); put("category", "Utilities")
            put("frequency", "Monthly"); put("nextPaymentDate", 1_700_000_000_000L); put("accountId", 1L)
        }
        val prefs = BackupStateCodec.preferences(RuntimeEnvironment.getApplication())

        BackupStateCodec.validateData(sampleBackup(valid), prefs, emptySet())
        BackupStateCodec.validateData(sampleBackup(legacy), prefs, emptySet())

        val invalid = JSONObject(valid.toString()).put("billingChannel", "INVALID")
        val failed = runCatching { BackupStateCodec.validateData(sampleBackup(invalid), prefs, emptySet()) }.isFailure
        assertEquals(true, failed)
    }

    @Test
    fun subscriptionChargeMatcherLinksAutoManualRenewalAndSeededCharges() {
        val netflix = SubscriptionEntity(
            id = 7L,
            name = "Netflix",
            amount = 93.0,
            category = "Entertainment",
            frequency = "Monthly",
            nextPaymentDate = 1_700_000_000_000L,
            accountId = 1L,
            iconPackageName = "com.netflix.mediaclient"
        )
        val chatgpt = SubscriptionEntity(
            id = 9L,
            name = "ChatGPT Plus",
            amount = 160.0,
            category = "Software / AI",
            frequency = "Monthly",
            nextPaymentDate = 1_700_000_000_000L,
            accountId = 1L,
            iconPackageName = "com.openai.chatgpt"
        )
        val subs = listOf(netflix, chatgpt)

        val autoCharge = TransactionEntity(
            id = 1L, amount = 93.0, category = "Entertainment", timestamp = 1L, accountId = 1L,
            description = "Auto-charge: Netflix", groupId = "subscription:7:1700000000000"
        )
        val renewalCharge = TransactionEntity(
            id = 2L, amount = 93.0, category = "Entertainment", timestamp = 2L, accountId = 1L,
            description = "Subscription: Netflix", groupId = "subscription_renewal:7:2"
        )
        val manualCharge = TransactionEntity(
            id = 3L, amount = 93.0, category = "Entertainment", timestamp = 3L, accountId = 1L,
            description = "Subscription: Netflix", groupId = "subscription_manual:7:1700000000000"
        )
        val seededLegacy = TransactionEntity(
            id = 4L, amount = 160.0, category = "Software / AI", timestamp = 4L, accountId = 1L,
            description = "Auto-charge: ChatGPT Plus", groupId = null
        )
        val unrelated = TransactionEntity(
            id = 5L, amount = 45.0, category = "Food", timestamp = 5L, accountId = 1L,
            description = "Starbucks", groupId = null
        )

        assertEquals(7L, SubscriptionChargeMatcher.extractSubscriptionId(autoCharge.groupId))
        assertEquals(7L, SubscriptionChargeMatcher.extractSubscriptionId(renewalCharge.groupId))
        assertEquals(7L, SubscriptionChargeMatcher.extractSubscriptionId(manualCharge.groupId))
        assertNull(SubscriptionChargeMatcher.extractSubscriptionId("installment:7:1"))

        assertEquals(netflix, SubscriptionChargeMatcher.findLinkedSubscription(autoCharge, subs))
        assertEquals(netflix, SubscriptionChargeMatcher.findLinkedSubscription(renewalCharge, subs))
        assertEquals(netflix, SubscriptionChargeMatcher.findLinkedSubscription(manualCharge, subs))
        assertEquals(chatgpt, SubscriptionChargeMatcher.findLinkedSubscription(seededLegacy, subs))
        assertNull(SubscriptionChargeMatcher.findLinkedSubscription(unrelated, subs))
    }
}
