package com.example.vibefinance.ui.home

import com.example.vibefinance.data.entity.TransactionEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class IncomeChartDataTest {

    private val zone = ZoneId.of("Asia/Hong_Kong")
    private val today = LocalDate.of(2026, 12, 27)
    private fun ts(day: LocalDate): Long = day.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun incomeTrendDays_sumsGenuineIncomeAndExcludesReimbursementsAndTransfers() {
        val days = (0..6).map { today.minusDays(it.toLong()) }.reversed()
        val yesterday = today.minusDays(1)
        val txs = listOf(
            // Genuine income on today (2 categories; Salary dominates)
            TransactionEntity(id = 1, accountId = 1, category = "Salary", amount = -25000.0, timestamp = ts(today)),
            TransactionEntity(id = 2, accountId = 1, category = "Investment", amount = -1200.0, timestamp = ts(today)),
            // Reimbursement (money back from friend) MUST be excluded
            TransactionEntity(id = 3, accountId = 1, category = "Food", amount = -48.0, timestamp = ts(today), reimbursementOf = 6L),
            // Transfer MUST be excluded
            TransactionEntity(id = 4, accountId = 1, toAccountId = 2, category = "Transfer", amount = -500.0, timestamp = ts(today)),
            // Balance adjustment MUST be excluded
            TransactionEntity(id = 5, accountId = 1, category = "Balance Adjustment", amount = -999.0, timestamp = ts(today), isBalanceAdjustment = true),
            // Regular expense MUST be excluded
            TransactionEntity(id = 6, accountId = 1, category = "Food", amount = 85.0, timestamp = ts(today)),
            // Genuine income yesterday
            TransactionEntity(id = 7, accountId = 1, category = "Part-Time", amount = -800.0, timestamp = ts(yesterday)),
        )

        val result = incomeTrendDays(txs, days, zone)
        assertEquals(7, result.size)

        val todayEntry = result.last()
        assertEquals(26200.0, todayEntry.total, 0.001)
        assertEquals(2, todayEntry.count)
        assertEquals("Salary", todayEntry.topCategory)

        val yesterdayEntry = result[5]
        assertEquals(800.0, yesterdayEntry.total, 0.001)
        assertEquals(1, yesterdayEntry.count)
        assertEquals("Part-Time", yesterdayEntry.topCategory)

        assertEquals(0.0, result[0].total, 0.001)
        assertEquals(0, result[0].count)
        assertNull(result[0].topCategory)
    }

    @Test
    fun dailyIncomeSlices_aggregatesByCategoryAndExcludesNonIncomeRows() {
        val earlierThisMonth = today.withDayOfMonth(2)
        val txs = listOf(
            TransactionEntity(id = 1, accountId = 1, category = "Salary", amount = -25000.0, timestamp = ts(earlierThisMonth)),
            TransactionEntity(id = 2, accountId = 1, category = "Investment", amount = -600.0, timestamp = ts(today)),
            TransactionEntity(id = 3, accountId = 1, category = "Investment", amount = -400.0, timestamp = ts(today.minusDays(2))),
            TransactionEntity(id = 4, accountId = 1, category = "Food", amount = -150.0, timestamp = ts(today), reimbursementOf = 6L),
            TransactionEntity(id = 5, accountId = 1, toAccountId = 2, category = "Transfer", amount = -300.0, timestamp = ts(today)),
            TransactionEntity(id = 6, accountId = 1, category = "Dining", amount = 120.0, timestamp = ts(today)),
        )

        val weekSlices = dailyIncomeSlices(txs, today, zone, month = false)
        assertEquals(1, weekSlices.size)
        assertEquals("Investment", weekSlices[0].name)
        assertEquals(1000.0, weekSlices[0].amount, 0.001)
        assertEquals(2, weekSlices[0].count)

        val monthSlices = dailyIncomeSlices(txs, today, zone, month = true)
        assertEquals(2, monthSlices.size)
        assertEquals("Salary", monthSlices[0].name)
        assertEquals(25000.0, monthSlices[0].amount, 0.001)
        assertEquals("Investment", monthSlices[1].name)
        assertEquals(1000.0, monthSlices[1].amount, 0.001)
    }
}
