package com.example.vibefinance.util

import com.example.vibefinance.data.entity.AccountEntity
import com.example.vibefinance.data.entity.AccountType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RecentBankAppDetectorTest {

    private fun account(
        id: Long,
        name: String,
        type: AccountType = AccountType.BANK,
        balance: Double = 1000.0,
        linkedAppPackage: String? = null,
    ) = AccountEntity(
        id = id,
        name = name,
        type = type,
        balance = balance,
        icon = "bank",
        linkedAppPackage = linkedAppPackage,
    )

    @Test
    fun ignoresAccountsWithoutExplicitLinkedAppShortcut() {
        val accounts = listOf(
            account(1L, "HSBC", linkedAppPackage = null),
            account(2L, "BOC", linkedAppPackage = ""),
            account(3L, "Hang Seng", linkedAppPackage = "   "),
            account(4L, "Citibank", linkedAppPackage = "none"),
            account(5L, "Mox", linkedAppPackage = "NONE"),
        )
        val result = RecentBankAppDetector.resolveTransferAccounts(
            recentPackages = listOf("hk.com.hsbc.hsbchongkong", "none", ""),
            accounts = accounts,
        )
        assertNull(result)
    }

    @Test
    fun singleMatchedRecentBankAppFillsSourceOnly() {
        val accounts = listOf(
            account(1L, "HSBC Savings", AccountType.BANK, linkedAppPackage = "hk.com.hsbc.hsbchongkong"),
            account(2L, "Cash", AccountType.CASH, linkedAppPackage = null),
        )
        val result = RecentBankAppDetector.resolveTransferAccounts(
            recentPackages = listOf("com.whatsapp", "hk.com.hsbc.hsbchongkong", "com.android.chrome"),
            accounts = accounts,
        )
        assertEquals(1L, result?.sourceAccountId)
        assertNull(result?.destinationAccountId)
        assertEquals(listOf("HSBC Savings"), result?.matchedAccountNames)
    }

    @Test
    fun twoDistinctRecentBankAppsMapEarlierToSourceAndLatestToDestination() {
        val accounts = listOf(
            account(1L, "HSBC", AccountType.BANK, linkedAppPackage = "hk.com.hsbc.hsbchongkong"),
            account(2L, "ZA Bank", AccountType.BANK, linkedAppPackage = "com.zatech.za"),
        )
        // Most recent first: ZA Bank opened last (destination), HSBC opened before it (source).
        val result = RecentBankAppDetector.resolveTransferAccounts(
            recentPackages = listOf("com.zatech.za", "com.android.launcher3", "hk.com.hsbc.hsbchongkong"),
            accounts = accounts,
        )
        assertEquals(1L, result?.sourceAccountId)
        assertEquals(2L, result?.destinationAccountId)
        assertEquals(listOf("HSBC", "ZA Bank"), result?.matchedAccountNames)
    }

    @Test
    fun multipleAccountsSharingSamePackagePreferBankOverCreditCardThenFrequency() {
        val accounts = listOf(
            account(10L, "HSBC Red Card", AccountType.CC, balance = 500.0, linkedAppPackage = "hk.com.hsbc.hsbchongkong"),
            account(11L, "HSBC Savings A", AccountType.BANK, balance = 2000.0, linkedAppPackage = "hk.com.hsbc.hsbchongkong"),
            account(12L, "HSBC Savings B", AccountType.BANK, balance = 500.0, linkedAppPackage = "hk.com.hsbc.hsbchongkong"),
        )
        val result = RecentBankAppDetector.resolveTransferAccounts(
            recentPackages = listOf("hk.com.hsbc.hsbchongkong"),
            accounts = accounts,
            accountFrequency = mapOf(10L to 50, 11L to 2, 12L to 10),
        )
        assertEquals(12L, result?.sourceAccountId)
    }

    @Test
    fun preservesPrefilledDestinationAndAvoidsSameSourceAndDestination() {
        val accounts = listOf(
            account(1L, "HSBC Savings", AccountType.BANK, linkedAppPackage = "hk.com.hsbc.hsbchongkong"),
            account(2L, "HSBC Visa", AccountType.CC, linkedAppPackage = "hk.com.hsbc.hsbchongkong"),
        )
        val result = RecentBankAppDetector.resolveTransferAccounts(
            recentPackages = listOf("hk.com.hsbc.hsbchongkong"),
            accounts = accounts,
            prefilledDestinationAccountId = 2L,
        )
        assertEquals(1L, result?.sourceAccountId)
        assertEquals(2L, result?.destinationAccountId)

        // If the only linked account IS the prefilled destination, do not auto-select it as source.
        val singleCardOnly = listOf(account(2L, "HSBC Visa", AccountType.CC, linkedAppPackage = "hk.com.hsbc.hsbchongkong"))
        assertNull(
            RecentBankAppDetector.resolveTransferAccounts(
                recentPackages = listOf("hk.com.hsbc.hsbchongkong"),
                accounts = singleCardOnly,
                prefilledDestinationAccountId = 2L,
            )
        )
    }
}
