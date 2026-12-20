package com.example.vibefinance.ui.home

import com.example.vibefinance.data.entity.TransactionEntity
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyCategoryChartTest {
    private val zone = ZoneId.of("Asia/Hong_Kong")
    private val today = LocalDate.of(2026, 12, 2)
    private fun expense(days: Long) = TransactionEntity(
        amount = 10.0, category = "Food", accountId = 1,
        timestamp = today.plusDays(days).atStartOfDay(zone).toInstant().toEpochMilli()
    )

    @Test fun weekCanCrossMonthBoundaryButNeverIncludesTomorrow() {
        val rows = listOf(expense(-7), expense(-6), expense(-1), expense(0), expense(1))
        assertEquals(CategorySlice("Food", 30.0, 3), dailySlices(rows, today, zone, false).single())
        assertEquals(CategorySlice("Food", 20.0, 2), dailySlices(rows, today, zone, true).single())
    }

    @Test fun emptyPeriodDoesNotFallBackToOldOrExcludedRecords() {
        val rows = listOf(expense(-60), expense(0).copy(amount = -10.0), expense(0).copy(toAccountId = 2),
            expense(0).copy(isBalanceAdjustment = true), expense(0).copy(isExcludedFromDailyBudget = true))
        assertTrue(dailySlices(rows, today, zone, false).isEmpty())
    }
}
