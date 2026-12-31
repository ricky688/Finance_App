package com.example.vibefinance.ui.main

import com.example.vibefinance.data.entity.AccountEntity
import com.example.vibefinance.data.entity.AccountType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EntryAccountComponentsTest {

    private val accounts = listOf(
        AccountEntity(id = 1L, name = "HSBC Red", type = AccountType.CC, balance = 1200.0, icon = "cc", cardLast4 = "1691", cardIssuer = "hsbc", creditLimit = 30000.0),
        AccountEntity(id = 2L, name = "Hang Seng enJoy", nickname = "Daily Card", type = AccountType.CC, balance = 800.0, icon = "cc", cardLast4 = "8821"),
        AccountEntity(id = 3L, name = "Mox Bank", type = AccountType.DEBIT, balance = 12450.0, icon = "debit", cardLast4 = "4102"),
        AccountEntity(id = 4L, name = "Smart Octopus", type = AccountType.CASH, balance = 328.6, icon = "cash", cardLast4 = "1719"),
        AccountEntity(id = 5L, name = "HSBC Premier", type = AccountType.BANK, balance = 48500.0, icon = "bank"),
        AccountEntity(id = 6L, name = "Interactive Brokers", type = AccountType.INVESTMENT, balance = 95000.0, icon = "investment"),
    )

    @Test
    fun last4Formatting_handlesDigitsAndBlank() {
        assertEquals("•••• 1691", accountMaskedLast4(accounts[0]))
        assertEquals("·1691", accountCompactLast4(accounts[0]))
        assertNull(accountMaskedLast4(accounts[4]))
        assertNull(accountCompactLast4(accounts[4]))
        assertEquals("Daily Card", accountDisplayTitle(accounts[1]))
        assertEquals("HSBC Red", accountDisplayTitle(accounts[0]))
    }

    @Test
    fun buildGroupedAccountSections_deduplicatesFrequentAndRespectsModeOrder() {
        val freq = mapOf(1L to 12, 4L to 7)
        val sections = buildGroupedAccountSections(
            accounts = accounts,
            accountFrequency = freq,
            selectedFilterType = null,
            searchQuery = "",
            mode = TransactionMode.EXPENSE,
        )

        // First section is Frequent with exact frequency order
        assertEquals("frequent", sections.first().key)
        assertEquals(listOf(1L, 4L), sections.first().accounts.map { it.id })

        // Every account appears strictly once across all sections
        val allIds = sections.flatMap { it.accounts }.map { it.id }
        assertEquals(accounts.size, allIds.size)
        assertEquals(accounts.map { it.id }.toSet(), allIds.toSet())

        // Remaining groups follow EXPENSE order: CC -> DEBIT -> BANK -> INVESTMENT
        val remainingTypes = sections.drop(1).map { it.type }
        assertEquals(
            listOf(AccountType.CC, AccountType.DEBIT, AccountType.BANK, AccountType.INVESTMENT),
            remainingTypes
        )
    }

    @Test
    fun buildGroupedAccountSections_filtersBySearchLast4NicknameAndType() {
        val byLast4 = buildGroupedAccountSections(accounts, emptyMap(), null, "4102", TransactionMode.EXPENSE)
        assertEquals(listOf(3L), byLast4.flatMap { it.accounts }.map { it.id })

        val byNickname = buildGroupedAccountSections(accounts, emptyMap(), null, "daily", TransactionMode.EXPENSE)
        assertEquals(listOf(2L), byNickname.flatMap { it.accounts }.map { it.id })

        val byType = buildGroupedAccountSections(accounts, mapOf(1L to 5), AccountType.CC, "", TransactionMode.EXPENSE)
        assertEquals(1, byType.size)
        assertEquals(listOf(1L, 2L), byType.first().accounts.map { it.id })

        val noMatch = buildGroupedAccountSections(accounts, emptyMap(), null, "zzzz", TransactionMode.INCOME)
        assertTrue(noMatch.isEmpty())
    }
}
