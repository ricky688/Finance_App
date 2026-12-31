package com.example.vibefinance.util

import com.example.vibefinance.data.InMemoryDatabase
import com.example.vibefinance.data.entity.AccountEntity
import com.example.vibefinance.data.entity.AccountType
import com.example.vibefinance.data.entity.BudgetEntity
import com.example.vibefinance.data.entity.TransactionEntity
import com.example.vibefinance.data.repository.BudgetRepository
import com.example.vibefinance.ui.components.datepicker.CalendarSelectionMode
import com.example.vibefinance.ui.components.datepicker.CalendarUiState
import com.example.vibefinance.ui.components.datepicker.Week
import com.example.vibefinance.ui.components.datepicker.computeWeekSelectionPillBounds
import com.example.vibefinance.ui.history.SELF_GROUP_ID
import com.example.vibefinance.ui.history.SplitParticipant
import com.example.vibefinance.ui.history.applyGroupOwnership
import com.example.vibefinance.ui.history.buildSplitSeatGroups
import com.example.vibefinance.ui.history.calculateCustomSplitShares
import com.example.vibefinance.ui.history.calculateExactSplitShares
import com.example.vibefinance.ui.history.calculateSavedAaBreakdown
import com.example.vibefinance.ui.history.decodeAaParticipants
import com.example.vibefinance.ui.history.encodeAaParticipants
import com.example.vibefinance.ui.history.normalizeGroupAssignments
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DatePickerAndAaSplitTest {

    @Test
    fun weekSelectionPillStaysStrictlyInsideCalendarGridOnNarrowDialogs() {
        val state = CalendarUiState(
            selectionMode = CalendarSelectionMode.RANGE,
            selectedStartDate = LocalDate.of(2026, 12, 7),
            selectedEndDate = LocalDate.of(2027, 1, 7),
            disabledBefore = LocalDate.of(2026, 12, 7),
        )
        val week = Week(number = 2, yearMonth = YearMonth.of(2026, 12))
        val fullWeekStart = LocalDate.of(2026, 12, 13)
        val canvasWidth = 280f
        val canvasHeight = 44f
        val inset = 2f

        val (offset, size) = computeWeekSelectionPillBounds(
            canvasWidth = canvasWidth,
            canvasHeight = canvasHeight,
            state = state,
            currentWeekStart = fullWeekStart,
            week = week,
            minEdgeInsetPx = inset,
        )

        assertTrue("Left edge must respect inset: ${offset.x}", offset.x >= inset - 0.01f)
        assertTrue(
            "Right edge must not bleed past canvas width: ${offset.x + size.width}",
            offset.x + size.width <= canvasWidth - inset + 0.01f
        )
        assertTrue("Pill width must be positive", size.width > 0f)
        assertTrue("Pill height must fit within cell", size.height <= canvasHeight)
    }

    @Test
    fun singleDaySelectionPillIsCircularAndCenteredWithinBounds() {
        val day = LocalDate.of(2026, 12, 15)
        val state = CalendarUiState(
            selectionMode = CalendarSelectionMode.RANGE,
            selectedStartDate = day,
            selectedEndDate = day,
            disabledBefore = day,
        )
        val (offset, size) = computeWeekSelectionPillBounds(
            canvasWidth = 280f,
            canvasHeight = 44f,
            state = state,
            currentWeekStart = LocalDate.of(2026, 12, 13),
            week = Week(number = 2, yearMonth = YearMonth.of(2026, 12)),
            minEdgeInsetPx = 2f,
        )

        assertEquals(size.height, size.width, 0.5f)
        assertTrue(offset.x >= 2f)
        assertTrue(offset.x + size.width <= 278f)
    }

    @Test
    fun markingExpenseAsAaPersistsValidatesAndSyncsWithoutChangingBalance() {
        val context = RuntimeEnvironment.getApplication()
        InMemoryDatabase.initialize(context)
        InMemoryDatabase.clearAllTables()

        val accountId = InMemoryDatabase.insertAccount(
            AccountEntity(name = "Main Bank", type = AccountType.BANK, balance = 1000.0, icon = "bank")
        )
        val now = System.currentTimeMillis() - 60_000L
        val txId = InMemoryDatabase.insertTransaction(
            TransactionEntity(
                amount = 600.0,
                category = "Dining",
                timestamp = now,
                accountId = accountId,
                description = "Dinner with friends"
            )
        )
        val original = InMemoryDatabase.transactions.value.single { it.id == txId }
        val balanceBeforeMark = InMemoryDatabase.accounts.value.single { it.id == accountId }.balance
        val encoded = encodeAaParticipants(
            listOf(
                SplitParticipant("self", "You", isSelf = true),
                SplitParticipant("manual:1", "Alex", presetIcon = "🦊", colorIndex = 2),
                SplitParticipant("manual:2", "Sam", presetIcon = "☕", colorIndex = 5),
            )
        )
        val marked = original.copy(aaSplitCount = 3, aaTipPercent = 10, aaParticipantNames = encoded)
        InMemoryDatabase.updateTransactionWithBalances(marked, original)
        InMemoryDatabase.reloadAfterFullRestore(context)

        val restored = InMemoryDatabase.transactions.value.single { it.id == txId }
        assertTrue(restored.isAaSplit)
        assertEquals(3, restored.aaSplitCount)
        assertEquals(10, restored.aaTipPercent)
        val decodedParticipants = decodeAaParticipants(restored.aaParticipantNames)
        assertEquals(listOf("Alex", "Sam"), decodedParticipants.map { it.name })
        assertEquals(listOf("🦊", "☕"), decodedParticipants.map { it.presetIcon })
        assertEquals(listOf(2, 5), decodedParticipants.map { it.colorIndex })
        assertEquals(balanceBeforeMark, InMemoryDatabase.accounts.value.single { it.id == accountId }.balance, 0.001)

        val breakdown = requireNotNull(calculateSavedAaBreakdown(restored))
        assertEquals(660.0, breakdown.totalAmount, 0.001)
        assertEquals(220.0, breakdown.yourShare, 0.001)
        assertEquals(440.0, breakdown.owedToYou, 0.001)

        val snapshot = InMemoryDatabase.snapshotForBackup()
        BackupStateCodec.validateData(snapshot, BackupStateCodec.preferences(context), emptySet())

        // Unmarking removes AA state cleanly
        InMemoryDatabase.updateTransactionWithBalances(
            restored.copy(aaSplitCount = null, aaTipPercent = 0, aaParticipantNames = null),
            restored
        )
        InMemoryDatabase.reloadAfterFullRestore(context)
        val cleared = InMemoryDatabase.transactions.value.single { it.id == txId }
        assertFalse(cleared.isAaSplit)
        assertNull(cleared.aaSplitCount)
        assertEquals(0, cleared.aaTipPercent)
        assertNull(cleared.aaParticipantNames)
        assertNull(cleared.aaUserShare)
    }

    @Test
    fun aaMarkedExpenseCountsOnlyUserShareInDailyBudgetAndAvoidsDoubleCreditOnRepayment() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        InMemoryDatabase.initialize(context)
        InMemoryDatabase.clearAllTables()

        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        BudgetRepository.refreshForCurrentDate(today)
        val startMillis = today.atStartOfDay(zone).toInstant().toEpochMilli()
        val endMillis = today.plusDays(9).atStartOfDay(zone).toInstant().toEpochMilli()

        InMemoryDatabase.insertBudget(
            BudgetEntity(
                id = "ACTIVE_PERIOD",
                totalBudgetAmount = 3000.0,
                startDate = startMillis,
                endDate = endMillis
            )
        )
        val bankId = InMemoryDatabase.insertAccount(
            AccountEntity(name = "Main Bank", type = AccountType.BANK, balance = 5000.0, icon = "bank")
        )
        val now = System.currentTimeMillis() - 10_000L

        // User pays HK$600 dinner, marked as custom AA: own share HK$180, Alex $250, Sam $170
        val customParticipants = encodeAaParticipants(
            listOf(
                SplitParticipant("self", "You", isSelf = true),
                SplitParticipant("manual:alex", "Alex"),
                SplitParticipant("manual:sam", "Sam"),
            ),
            customAmounts = mapOf("self" to 180.0, "manual:alex" to 250.0, "manual:sam" to 170.0)
        )
        val txId = InMemoryDatabase.insertTransaction(
            TransactionEntity(
                amount = 600.0,
                category = "Food & Drink",
                timestamp = now,
                accountId = bankId,
                description = "Hotpot",
                aaSplitCount = 3,
                aaParticipantNames = customParticipants,
                aaUserShare = 180.0
            )
        )
        val repo = BudgetRepository()
        val pendingBudget = repo.getDailyAllowanceFlow().first()
        // Daily base is 3000 / 10 = 300; only user's HK$180 share counts -> remaining HK$120
        assertEquals(180.0, pendingBudget.totalSpentThisMonth, 0.001)
        assertEquals(120.0, pendingBudget.dailyRemaining, 0.001)

        // Verify custom breakdown & backup validation
        val stored = InMemoryDatabase.transactions.value.single { it.id == txId }
        val savedBreakdown = requireNotNull(calculateSavedAaBreakdown(stored))
        assertEquals(180.0, savedBreakdown.yourShare, 0.001)
        assertEquals(420.0, savedBreakdown.owedToYou, 0.001)
        assertEquals(250.0, savedBreakdown.sharesByParticipantId["manual:alex"]!!, 0.001)
        assertEquals(170.0, savedBreakdown.sharesByParticipantId["manual:sam"]!!, 0.001)
        BackupStateCodec.validateData(
            InMemoryDatabase.snapshotForBackup(),
            BackupStateCodec.preferences(context),
            emptySet()
        )

        // Alex pays back exact HK$250 -> must NOT double-credit daily budget
        InMemoryDatabase.recordReimbursement(stored, 250.0, bankId, "Alex", "req-alex")
        val afterAlex = repo.getDailyAllowanceFlow().first()
        assertEquals(180.0, afterAlex.totalSpentThisMonth, 0.001)
        assertEquals(120.0, afterAlex.dailyRemaining, 0.001)

        // Sam rounds up HK$180 instead of HK$170 (+HK$10 extra) -> only the +HK$10 surplus credits budget
        InMemoryDatabase.recordReimbursement(stored, 180.0, bankId, "Sam", "req-sam")
        val afterSam = repo.getDailyAllowanceFlow().first()
        assertEquals(170.0, afterSam.totalSpentThisMonth, 0.001)
        assertEquals(130.0, afterSam.dailyRemaining, 0.001)

        // Direct custom split helper sanity check
        val customCalc = calculateCustomSplitShares(600.0, 0, listOf("self", "a", "b"), mapOf("self" to 180.0, "a" to 250.0, "b" to 170.0))
        assertEquals(180.0, customCalc.yourShare, 0.001)
        assertEquals(420.0, customCalc.owedToYou, 0.001)
    }

    @Test
    fun groupedContactsKeepFullHeadcountCombineSharesAndPersistAcrossRoundTrip() {
        val participants = listOf(
            SplitParticipant("self", "You", isSelf = true),
            SplitParticipant("c1", "Alice", presetIcon = "🦊", groupId = "grp_couple"),
            SplitParticipant("c2", "Bob", presetIcon = "🐻", groupId = "grp_couple"),
            SplitParticipant("c3", "Charlie", presetIcon = "☕")
        )
        // HK$400 across 4 people: Alice + Bob grouped still counts as 2 of the 4 people -> $200 combined
        val equal = calculateExactSplitShares(400.0, 0, participants.map { it.id })
        val groups = buildSplitSeatGroups(participants, equal)
        assertEquals(3, groups.size)
        assertEquals(1, groups[0].headcount)
        assertEquals(100.0, groups[0].totalShare, 0.001)

        val couple = groups[1]
        assertTrue(couple.isMerged)
        assertEquals(2, couple.headcount)
        assertEquals("Alice + Bob", couple.displayName)
        assertEquals(200.0, couple.totalShare, 0.001)
        assertEquals(1, groups[2].headcount)
        assertEquals(100.0, groups[2].totalShare, 0.001)

        // Custom split with grouped couple sums individual custom shares cleanly
        val custom = calculateCustomSplitShares(
            400.0, 0, participants.map { it.id },
            mapOf("self" to 80.0, "c1" to 130.0, "c2" to 90.0, "c3" to 100.0)
        )
        val customGroups = buildSplitSeatGroups(participants, custom)
        assertEquals(220.0, customGroups[1].totalShare, 0.001)

        // Round-trip encode/decode preserves groupId (including guest entries)
        val encoded = encodeAaParticipants(participants)
        val decoded = decodeAaParticipants(encoded)
        assertEquals("grp_couple", decoded.first { it.id == "c1" }.groupId)
        assertEquals("grp_couple", decoded.first { it.id == "c2" }.groupId)
        assertNull(decoded.first { it.id == "c3" }.groupId)

        // Removing one member of a 2-person friend group automatically dissolves the leftover singleton
        val normalized = normalizeGroupAssignments(
            seatedIds = listOf("self", "c1", "c3"),
            rawGroups = mapOf("c1" to "grp_couple", "c2" to "grp_couple")
        )
        assertTrue(normalized.isEmpty())

        // Self-group (user pays for Partner in a 3-person HK$300 bill): user share is 2 shares = $200
        val selfGrouped = listOf(
            SplitParticipant("self", "You", isSelf = true, groupId = SELF_GROUP_ID),
            SplitParticipant("p1", "Partner", groupId = SELF_GROUP_ID),
            SplitParticipant("f1", "Charlie")
        )
        val selfEqual = applyGroupOwnership(
            calculateExactSplitShares(300.0, 0, selfGrouped.map { it.id }),
            selfGrouped
        )
        assertEquals(200.0, selfEqual.yourShare, 0.001)
        assertEquals(100.0, selfEqual.owedToYou, 0.001)

        val selfTx = TransactionEntity(
            amount = 300.0,
            category = "Food & Drink",
            timestamp = 1L,
            accountId = 1L,
            aaSplitCount = 3,
            aaParticipantNames = encodeAaParticipants(selfGrouped),
            aaUserShare = 200.0
        )
        val restoredSelfBreakdown = requireNotNull(calculateSavedAaBreakdown(selfTx))
        assertEquals(200.0, restoredSelfBreakdown.yourShare, 0.001)
        assertEquals(100.0, restoredSelfBreakdown.owedToYou, 0.001)
    }
}
