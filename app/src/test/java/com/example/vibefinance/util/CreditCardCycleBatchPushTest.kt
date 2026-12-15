package com.example.vibefinance.util

import com.example.vibefinance.data.InMemoryDatabase
import com.example.vibefinance.data.entity.AccountEntity
import com.example.vibefinance.data.entity.AccountType
import com.example.vibefinance.data.entity.TransactionEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CreditCardCycleBatchPushTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private val zone = ZoneId.of("Asia/Hong_Kong")

    private fun epoch(date: LocalDate): Long =
        date.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun pushesOnlyCycleExpensesToNextPeriodSupportsMultiPeriodOffsetsAndUndo() {
        InMemoryDatabase.initialize(context)
        InMemoryDatabase.clearTransactionsAndAccounts()

        val ccId = InMemoryDatabase.insertAccount(
            AccountEntity(
                name = "Visa Signature",
                type = AccountType.CC,
                balance = 1250.0,
                icon = "credit_card",
                creditLimit = 20000.0,
                billingDate = 10,
                paymentDeadline = 28
            )
        )
        val bankId = InMemoryDatabase.insertAccount(
            AccountEntity(
                name = "Bank",
                type = AccountType.BANK,
                balance = 5000.0,
                icon = "account_balance"
            )
        )

        val today = LocalDate.of(2026, 12, 5)
        val clock = Clock.fixed(today.atTime(18, 0).atZone(zone).toInstant(), zone)
        val calculator = CreditCardCycleCalculator(clock, zone)

        // Current cycle (billingDate = 10): 2026-11-11 .. 2026-12-10
        val expNormalId = InMemoryDatabase.insertTransaction(
            TransactionEntity(
                amount = 600.0,
                category = "Dining",
                timestamp = epoch(LocalDate.of(2026, 11, 20)),
                accountId = ccId,
                description = "Dinner"
            )
        )
        // Already shifted +1 from previous cycle (2026-10-11..11-10) into current cycle
        val expAlreadyShiftedId = InMemoryDatabase.insertTransaction(
            TransactionEntity(
                amount = 400.0,
                category = "Shopping",
                timestamp = epoch(LocalDate.of(2026, 11, 8)),
                accountId = ccId,
                description = "Previous shifted item",
                statementCycleOffset = 1
            )
        )
        // Refund / credit in current cycle (amount < 0): must stay in current cycle!
        val refundId = InMemoryDatabase.insertTransaction(
            TransactionEntity(
                amount = -150.0,
                category = "Cashback",
                timestamp = epoch(LocalDate.of(2026, 11, 25)),
                accountId = ccId,
                description = "Rebate"
            )
        )
        // Transfer repayment: excluded from statement cycles
        InMemoryDatabase.insertTransaction(
            TransactionEntity(
                amount = 300.0,
                category = "Transfer",
                timestamp = epoch(LocalDate.of(2026, 11, 22)),
                accountId = bankId,
                toAccountId = ccId,
                description = "Card payment"
            )
        )

        val cc = InMemoryDatabase.accounts.value.first { it.id == ccId }
        val currentCycle = calculator.currentCycle(cc)
        val nextCycle = calculator.shiftCycle(cc, currentCycle, 1)

        val initialInCurrent = calculator.transactionsInCycle(cc, InMemoryDatabase.transactions.value, currentCycle).toList()
        assertEquals(setOf(expNormalId, expAlreadyShiftedId, refundId), initialInCurrent.map { it.id }.toSet())

        // Push only expenses (amount > 0) to next period
        val toPush = initialInCurrent.filter { it.amount > 0.0 }
        val previousOffsets = toPush.associate { it.id to it.statementCycleOffset }
        val updates = toPush.associateWith { tx -> ((tx.statementCycleOffset ?: 0) + 1).takeUnless { it == 0 } }
        val changed = InMemoryDatabase.batchSetStatementCycleOffsets(updates)
        assertEquals(2, changed)

        // Verify persistence across disk reload + BackupStateCodec validation
        val snapshot = InMemoryDatabase.snapshotForBackup()
        BackupStateCodec.validateData(snapshot, BackupStateCodec.preferences(context), emptySet())
        InMemoryDatabase.reloadAfterFullRestore(context)

        val reloadedCc = InMemoryDatabase.accounts.value.first { it.id == ccId }
        val reloadedTxs = InMemoryDatabase.transactions.value
        // Card total balance and transaction timestamps MUST NOT change
        assertEquals(1250.0, reloadedCc.balance, 0.001)
        assertEquals(epoch(LocalDate.of(2026, 11, 20)), reloadedTxs.first { it.id == expNormalId }.timestamp)
        assertEquals(1, reloadedTxs.first { it.id == expNormalId }.statementCycleOffset)
        assertEquals(2, reloadedTxs.first { it.id == expAlreadyShiftedId }.statementCycleOffset)
        assertEquals(null, reloadedTxs.first { it.id == refundId }.statementCycleOffset)

        // Current cycle now only has the refund; next cycle has both pushed expenses!
        val afterInCurrent = calculator.transactionsInCycle(reloadedCc, reloadedTxs, currentCycle).toList()
        val afterInNext = calculator.transactionsInCycle(reloadedCc, reloadedTxs, nextCycle).toList()
        assertEquals(listOf(refundId), afterInCurrent.map { it.id })
        assertEquals(setOf(expNormalId, expAlreadyShiftedId), afterInNext.map { it.id }.toSet())

        // Undo restores exact previous offsets
        val restoreUpdates = previousOffsets.mapNotNull { (id, prev) ->
            reloadedTxs.firstOrNull { it.id == id }?.let { it to prev }
        }.toMap()
        assertEquals(2, InMemoryDatabase.batchSetStatementCycleOffsets(restoreUpdates))
        val restoredInCurrent = calculator.transactionsInCycle(reloadedCc, InMemoryDatabase.transactions.value, currentCycle).toList()
        assertEquals(setOf(expNormalId, expAlreadyShiftedId, refundId), restoredInCurrent.map { it.id }.toSet())
        assertTrue(calculator.transactionsInCycle(reloadedCc, InMemoryDatabase.transactions.value, nextCycle).toList().isEmpty())
    }
}
