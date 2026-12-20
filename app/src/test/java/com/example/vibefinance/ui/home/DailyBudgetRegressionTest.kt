package com.example.vibefinance.ui.home

import com.example.vibefinance.data.entity.RolloverMode
import com.example.vibefinance.data.repository.DailyBudgetInfo
import org.junit.Assert.assertEquals
import org.junit.Test

class DailyBudgetRegressionTest {
    private val period = DailyBudgetInfo(
        totalMonthlyBudget = 9000.0, totalSpentThisMonth = 2000.0, monthlyRemaining = 7000.0,
        dailyAllowance = 100.0, dailyRemaining = 90.0, daysLeft = 7,
        startDate = 1000L, endDate = 900000000L, rolloverMode = RolloverMode.ADD_TO_NEXT_DAY
    )

    @Test fun periodUsageIncludesOverspendAndClampsNetRefunds() {
        assertEquals(2.0 / 9, period.periodUsageRatio(), 0.00001)
        assertEquals(1.25, period.copy(totalSpentThisMonth = 11250.0).periodUsageRatio(), 0.0)
        assertEquals(0.0, period.copy(totalSpentThisMonth = -10.0).periodUsageRatio(), 0.0)
        assertEquals(0.0, period.copy(totalMonthlyBudget = 0.0).periodUsageRatio(), 0.0)
    }
}
