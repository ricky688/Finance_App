package com.example.vibefinance.util

import com.example.vibefinance.data.IncomeEntrySample
import com.example.vibefinance.data.IncomeReminderKey
import com.example.vibefinance.data.IncomeReminderRule
import com.example.vibefinance.data.IncomeReminderState
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.*
import org.junit.Test

class IncomeReminderPatternsTest {
    @Test fun weekendDaysLearnIndependentlyAndIgnoreDuplicatesAndOutliers() {
        val monday = LocalDate.parse("2026-11-23")
        val weekend = (1L..3L).flatMap { week ->
            val saturday = monday.minusWeeks(week).plusDays(5)
            listOf(IncomeEntrySample(saturday, 60, "Salary"), IncomeEntrySample(saturday, 63, "Bonus"),
                IncomeEntrySample(saturday.plusDays(1), 65, null))
        }
        val noise = listOf(IncomeEntrySample(monday.minusDays(23), 15, null),
            IncomeEntrySample(monday.minusWeeks(8).plusDays(5), 70, null), IncomeEntrySample(monday.plusDays(5), 4, null))
        val state = IncomeReminderState(enabled = true, samples = weekend + noise)
        val suggestions = IncomeReminderPatterns.suggestions(state, monday).associate { it.key to it.time }
        assertEquals(mapOf(
            IncomeReminderKey.Weekly(DayOfWeek.SATURDAY) to LocalTime.of(15, 0),
            IncomeReminderKey.Weekly(DayOfWeek.SUNDAY) to LocalTime.of(16, 15)
        ), suggestions)

        val hidden = IncomeReminderRule(IncomeReminderKey.Weekly(DayOfWeek.SATURDAY), LocalTime.NOON,
            IncomeReminderRule.Decision.HIDDEN)
        assertEquals(setOf(IncomeReminderKey.Weekly(DayOfWeek.SUNDAY)),
            IncomeReminderPatterns.suggestions(state.copy(rules = listOf(hidden)), monday).map { it.key }.toSet())
        assertTrue(IncomeReminderPatterns.suggestions(state.copy(samples = weekend.take(3)), monday).isEmpty())
    }

    @Test fun learnsClampedMonthEndAndFixedDayWithoutGuessingFromMixedOrUnclassifiedIncome() {
        val today = LocalDate.parse("2027-04-10")
        val endOfMonth = listOf("2027-01-31", "2027-02-28", "2027-03-31").map {
            IncomeEntrySample(LocalDate.parse(it), 64, "Salary")
        }
        val fixed = (1..3).map { IncomeEntrySample(LocalDate.of(2027, it, 15), 40, "Bonus") }
        val mixed = fixed.map { it.copy(categoryKey = "Gift") } +
            IncomeEntrySample(LocalDate.parse("2027-02-21"), 62, "Gift")
        val samples = endOfMonth + fixed + mixed + fixed.map { it.copy(categoryKey = null) }
        val monthly = IncomeReminderPatterns.suggestions(IncomeReminderState(true, samples), today)
            .filter { it.key is IncomeReminderKey.Monthly }.associateBy { it.key }
        assertEquals(2, monthly.size)
        val salary = monthly.getValue(IncomeReminderKey.Monthly("Salary"))
        assertNull(salary.monthDay)
        assertTrue(salary.occursOn(LocalDate.parse("2027-04-30")))
        assertTrue(salary.occursOn(LocalDate.parse("2028-02-29")))
        assertEquals(15, monthly.getValue(IncomeReminderKey.Monthly("Bonus")).monthDay)
    }
}
