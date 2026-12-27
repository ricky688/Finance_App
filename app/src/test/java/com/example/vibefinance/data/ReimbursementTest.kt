package com.example.vibefinance.data

import com.example.vibefinance.data.entity.*
import com.example.vibefinance.data.repository.*
import com.example.vibefinance.ui.history.HistoryKind
import com.example.vibefinance.ui.history.HistoryQuery
import com.example.vibefinance.util.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.produceIn
import kotlinx.coroutines.test.runTest
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.Executors

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ReimbursementTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private val repo = TransactionRepository()
    private var bank = 0L
    private var card = 0L
    @Before fun setup() {
        InMemoryDatabase.initialize(context); InMemoryDatabase.clearAllTables()
        bank = InMemoryDatabase.insertAccount(AccountEntity(name = "Bank", type = AccountType.BANK, balance = 1000.0, icon = "bank"))
        card = InMemoryDatabase.insertAccount(AccountEntity(name = "Card", type = AccountType.CC, balance = 200.0, icon = "card"))
    }
    @After fun cleanup() { File(context.filesDir, "vibefinance_data.json.new").deleteRecursively(); InMemoryDatabase.clearAllTables() }
    private fun balance(id: Long) = InMemoryDatabase.accounts.value.single { it.id == id }.balance
    private suspend fun expense(amount: Double = 100.0, excluded: Boolean = false, timestamp: Long = System.currentTimeMillis() - 1000): TransactionEntity {
        val id = repo.insertTransaction(TransactionEntity(amount = amount, category = "Food", timestamp = timestamp, accountId = bank,
            isExcludedFromDailyBudget = excluded))
        return InMemoryDatabase.transactions.value.single { it.id == id }
    }
    private fun fails(block: () -> Unit) { try { block(); fail("Expected rejection") } catch (_: IllegalArgumentException) {} }
    @Test fun excessAndStandaloneRestoreBudgetWithoutIncomeAndSurviveReload() = runTest {
        val parent = expense(200.0)
        val today = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        InMemoryDatabase.insertBudget(BudgetEntity("ACTIVE_PERIOD", 1000.0, today, today + 86400000L))
        InMemoryDatabase.recordReimbursement(parent, 230.0, bank, "extra", "excess")
        val standaloneId = InMemoryDatabase.recordReimbursement(null, 40.0, bank, "unlinked", "standalone")
        assertEquals(1070.0, balance(bank), 0.0)
        assertEquals(1070.0, BudgetRepository().getDailyAllowanceFlow().first().monthlyRemaining, 0.0)
        assertTrue(HistoryQuery(kind = HistoryKind.INCOME).apply(InMemoryDatabase.transactions.value, InMemoryDatabase.accounts.value).isEmpty())
        assertEquals(2, HistoryQuery(kind = HistoryKind.REIMBURSEMENT).apply(InMemoryDatabase.transactions.value, InMemoryDatabase.accounts.value).size)
        val snapshot = InMemoryDatabase.snapshotForBackup()
        BackupStateCodec.validateData(snapshot, BackupStateCodec.preferences(context), emptySet())
        InMemoryDatabase.initialize(context)
        val stored = InMemoryDatabase.transactions.value.single { it.id == standaloneId }
        assertTrue(stored.isUnlinkedReimbursement)
        assertNull(stored.reimbursementOf)
        assertEquals(CategoryKind.EXPENSE, stored.categoryKind)
        InMemoryDatabase.deleteTransactionWithBalances(standaloneId)
        assertEquals(1030.0, balance(bank), 0.0)
    }

    @Test fun partialRepeatedAndFullRepaymentsAreDurableAndIdempotent() = runTest {
        val original = expense()
        val id = InMemoryDatabase.recordReimbursement(original, 30.0, bank, "午餐", "first")
        assertEquals(930.0, balance(bank), 0.0)
        assertEquals(id, InMemoryDatabase.recordReimbursement(original, 30.0, bank, "午餐", "first"))
        assertEquals(930.0, balance(bank), 0.0)
        InMemoryDatabase.recordReimbursement(original, 70.0, bank, "remaining", "second")
        assertEquals(1000.0, balance(bank), 0.0)
        assertEquals(0, Reimbursements.outstanding(original, InMemoryDatabase.transactions.value).compareTo(java.math.BigDecimal.ZERO))
        InMemoryDatabase.initialize(context)
        assertEquals(2, InMemoryDatabase.transactions.value.count { it.reimbursementOf == original.id })
        assertEquals(1000.0, balance(bank), 0.0)
        val next = repo.insertTransaction(original.copy(id = 0, amount = 1.0))
        assertTrue(next > InMemoryDatabase.transactions.value.filter { it.reimbursementOf != null }.maxOf { it.id })
    }
    @Test fun excessStaleInvalidPrecisionAndInvalidAccountsDoNotChangeState() = runTest {
        val original = expense()
        InMemoryDatabase.recordReimbursement(original, 80.0, bank, "", "first")
        val before = InMemoryDatabase.transactions.value; val accounts = InMemoryDatabase.accounts.value
        listOf(0.0, -1.0, Double.NaN, Double.POSITIVE_INFINITY, 0.001).forEach { amount ->
            fails { InMemoryDatabase.recordReimbursement(original, amount, bank, "", "bad-$amount") }
        }
        fails { InMemoryDatabase.recordReimbursement(original.copy(amount = 90.0), 1.0, bank, "", "stale") }
        fails { InMemoryDatabase.recordReimbursement(original, 1.0, Long.MAX_VALUE, "", "account") }
        assertEquals(before, InMemoryDatabase.transactions.value); assertEquals(accounts, InMemoryDatabase.accounts.value)
    }
    @Test fun moneyReceivedTodayRestoresCurrentBudgetAndIsNotIncome() = runTest {
        val zone = ZoneId.systemDefault(); val today = LocalDate.now()
        fun millis(day: LocalDate) = day.atStartOfDay(zone).toInstant().toEpochMilli()
        val original = expense(timestamp = millis(today.minusDays(40)))
        InMemoryDatabase.insertBudget(BudgetEntity("ACTIVE_PERIOD", 1000.0, millis(today), millis(today.plusDays(9))))
        val repository = BudgetRepository()
        val before = repository.getDailyAllowanceFlow().first()
        InMemoryDatabase.recordReimbursement(original, 30.0, bank, "return", "today")
        val budget = repository.getDailyAllowanceFlow().first()
        assertEquals(1030.0, budget.monthlyRemaining, 0.0)
        assertEquals(130.0, budget.dailyRemaining, 0.0)
        assertEquals(103.0, budget.tomorrowAllowance, 0.0)
        assertEquals(budget.dailyRemaining - before.dailyRemaining, before.reimbursementIncreaseToday(30.0, 10), 0.0)
        val records = InMemoryDatabase.transactions.value
        assertTrue(HistoryQuery(kind = HistoryKind.INCOME).apply(records, InMemoryDatabase.accounts.value).isEmpty())
        assertEquals(1, HistoryQuery(kind = HistoryKind.REIMBURSEMENT).apply(records, InMemoryDatabase.accounts.value).size)
        assertEquals(CategoryKind.EXPENSE, records.last().categoryKind)
        val oldCredit = records.last().copy(timestamp = millis(today.minusDays(10)))
        assertEquals(0.0, requireNotNull(PeriodIncomeForecaster.estimate(millis(today), millis(today.plusDays(29)), listOf(original, oldCredit), today)).amount, 0.0)
    }

    @Test fun nextDayRolloverCreditsRepaymentsToReceivedDayAndRollsForward() = runTest {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        fun millis(day: LocalDate) = day.atStartOfDay(zone).toInstant().toEpochMilli()
        val start = millis(today.minusDays(1))
        val budget = BudgetEntity(totalBudgetAmount = 600.0, startDate = start, endDate = millis(today.plusDays(4)),
            rolloverMode = RolloverMode.ADD_TO_NEXT_DAY)
        InMemoryDatabase.insertBudget(budget)
        expense(60.0, timestamp = start)
        repo.insertTransaction(TransactionEntity(amount = -60.0, timestamp = start, accountId = bank,
            category = "Food", isUnlinkedReimbursement = true))
        val excluded = expense(80.0, excluded = true, timestamp = start)
        InMemoryDatabase.recordReimbursement(excluded, 80.0, bank, "", "excluded")

        val repository = BudgetRepository()
        val before = repository.getDailyAllowanceFlow().first()
        assertEquals(200.0, before.dailyRemaining, 0.01)
        InMemoryDatabase.recordReimbursement(null, 230.0, bank, "", "current")
        val after = repository.getDailyAllowanceFlow().first()
        assertEquals(830.0, after.monthlyRemaining, 0.01)
        assertEquals(430.0, after.dailyRemaining, 0.01)
        assertEquals(100.0, after.tomorrowAllowance, 0.01)

        InMemoryDatabase.insertBudget(budget.copy(endDate = millis(today)))
        val lastDay = repository.getDailyAllowanceFlow().first()
        assertEquals(230.0, lastDay.reimbursementDailyShare, 0.01)
    }

    @Test fun repaidExpenseMatchesOriginalDayBudgetInBothModes() = runTest {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        fun millis(day: LocalDate) = day.atStartOfDay(zone).toInstant().toEpochMilli()
        val yesterday = millis(today.minusDays(1))
        val end = millis(today.plusDays(8)) // 10-day period, base $100/day
        val paidForFriend = expense(47.50, timestamp = yesterday + 1000)
        InMemoryDatabase.recordReimbursement(paidForFriend, 48.00, bank, "MISS T** K* W**", "mcdonalds-payback", receivedAt = yesterday + 2000)
        val repository = BudgetRepository()

        // ADD_TO_NEXT_DAY: yesterday's -47.50 + 48.00 nets to +0.50 rolled forward into today (100 + 100.50 = 200.50)
        InMemoryDatabase.insertBudget(BudgetEntity("ACTIVE_PERIOD", 1000.0, yesterday, end, RolloverMode.ADD_TO_NEXT_DAY))
        val nextDay = repository.getDailyAllowanceFlow().first()
        assertEquals(200.50, nextDay.dailyRemaining, 0.01)
        assertEquals(1000.50, nextDay.monthlyRemaining, 0.01)

        // DISTRIBUTE_EVENLY: same-day expense + repayment immediately restores that day's budget (+0.50 net)
        val todayPaid = expense(47.50, timestamp = millis(today) + 1000)
        InMemoryDatabase.recordReimbursement(todayPaid, 48.00, bank, "same-day payback", "same-day", receivedAt = millis(today) + 2000)
        InMemoryDatabase.insertBudget(BudgetEntity("ACTIVE_PERIOD", 1000.0, millis(today), millis(today.plusDays(9)), RolloverMode.DISTRIBUTE_EVENLY))
        val sameDay = repository.getDailyAllowanceFlow().first()
        assertEquals(100.50, sameDay.dailyRemaining, 0.01)
    }

    @Test fun ongoingBudgetFlowUpdatesForLinkedReceiptAndItsBudgetClassification() = runTest {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val start = today.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = today.plusDays(29).atStartOfDay(zone).toInstant().toEpochMilli()
        val parent = expense(200.0, timestamp = start - 1000)
        InMemoryDatabase.insertBudget(BudgetEntity(totalBudgetAmount = 1500.0, startDate = start, endDate = end))
        InMemoryDatabase.recordReimbursement(parent, 50.0, bank, "", "previous-period", receivedAt = start - 1)

        val updates = BudgetRepository().getDailyAllowanceFlow().produceIn(backgroundScope)
        assertEquals(1500.0, updates.receive().monthlyRemaining, 0.01)

        val receiptId = InMemoryDatabase.recordReimbursement(parent, 300.0, bank, "", "current-period")
        val restored = updates.receive()
        assertEquals(1800.0, restored.monthlyRemaining, 0.01)
        assertEquals(350.0, restored.dailyRemaining, 0.01)
        val bankBalance = balance(bank)

        repo.updateTransaction(parent.copy(isExcludedFromDailyBudget = true), parent)
        assertEquals(1500.0, updates.receive().monthlyRemaining, 0.01)
        assertTrue(InMemoryDatabase.transactions.value.single { it.id == receiptId }.isExcludedFromDailyBudget)
        assertEquals(bankBalance, balance(bank), 0.0)
    }
    @Test fun exclusionAndCreditCardBalanceDirectionArePreserved() = runTest {
        val original = expense(excluded = true)
        val id = InMemoryDatabase.recordReimbursement(original, 30.0, card, "", "credit")
        assertEquals(170.0, balance(card), 0.0)
        val receipt = InMemoryDatabase.transactions.value.single { it.id == id }
        assertTrue(receipt.isExcludedFromDailyBudget)
        assertTrue(receipt.sourceWasCreditCard == true)
        InMemoryDatabase.deleteTransactionWithBalances(id)
        assertEquals(200.0, balance(card), 0.0)
    }
    @Test fun linkedOriginalCannotBeRemovedOrReducedAndUndoKeepsLinks() = runTest {
        val original = expense()
        InMemoryDatabase.recordReimbursement(original, 60.0, bank, "", "part")
        fails { InMemoryDatabase.deleteTransactionWithBalances(original.id) }
        InMemoryDatabase.updateTransactionWithBalances(original.copy(amount = 50.0), original)
        val records = InMemoryDatabase.transactions.value
        val deleted = requireNotNull(InMemoryDatabase.batchTransactions(records, BatchTransactionOperation.Delete))
        assertEquals(1000.0, balance(bank), 0.0)
        InMemoryDatabase.restoreTransactionBatch(deleted)
        assertEquals(records, InMemoryDatabase.transactions.value)
        assertEquals(1010.0, balance(bank), 0.0)
    }
    @Test fun writeFailurePreservesBalancesRecordsAndRetryIdentity() = runTest {
        val original = expense()
        val blocked = File(context.filesDir, "vibefinance_data.json.new").apply { mkdirs() }
        File(blocked, "block").writeText("x")
        val before = InMemoryDatabase.transactions.value
        try { InMemoryDatabase.recordReimbursement(original, 20.0, bank, "", "retry"); fail("Expected storage failure") } catch (_: java.io.IOException) {}
        assertEquals(before, InMemoryDatabase.transactions.value); assertEquals(900.0, balance(bank), 0.0)
        blocked.deleteRecursively()
        InMemoryDatabase.recordReimbursement(original, 20.0, bank, "", "retry")
        assertEquals(920.0, balance(bank), 0.0)
    }
    @Test fun fractionalLegacyInstallmentsUseDisplayedCentPrecision() = runTest {
        val original = expense(amount = 10.0 / 3.0)
        InMemoryDatabase.recordReimbursement(original, 3.34, bank, "", "extra")
        InMemoryDatabase.recordReimbursement(original, 3.33, bank, "", "rounded")
        assertEquals(0, Reimbursements.outstanding(original, InMemoryDatabase.transactions.value).compareTo(java.math.BigDecimal.ZERO))
    }
    @Test fun backupValidatesRepaymentLinksAndAmounts() = runTest {
        val original = expense()
        InMemoryDatabase.recordReimbursement(original, 30.0, bank, "", "backup")
        val snapshot = InMemoryDatabase.snapshotForBackup()
        val prefs = BackupStateCodec.preferences(context)
        BackupStateCodec.validateData(snapshot, prefs, emptySet())
        val receipt = snapshot.getJSONArray("transactions").getJSONObject(1)
        receipt.put("reimbursementOf", Long.MAX_VALUE)
        fails { BackupStateCodec.validateData(snapshot, prefs, emptySet()) }
        receipt.put("reimbursementOf", original.id).put("amount", -100.01)
        BackupStateCodec.validateData(snapshot, prefs, emptySet())
        receipt.put("amount", -0.001)
        fails { BackupStateCodec.validateData(snapshot, prefs, emptySet()) }
    }
    @Test fun concurrentPartialRepaymentsCannotOverpay() = runTest {
        val original = expense()
        val pool = Executors.newFixedThreadPool(2)
        try {
            val attempts = (1..2).map { index -> pool.submit<Boolean> {
                runCatching { InMemoryDatabase.recordReimbursement(original, 60.0, bank, "", "race-$index") }.isSuccess
            } }
            assertEquals(2, attempts.count { it.get() })
            assertEquals(1020.0, balance(bank), 0.0)
        } finally { pool.shutdownNow() }
    }
}
