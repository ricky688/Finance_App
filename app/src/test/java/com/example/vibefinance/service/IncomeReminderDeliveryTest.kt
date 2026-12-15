package com.example.vibefinance.service

import com.example.vibefinance.data.IncomeEntrySample
import com.example.vibefinance.data.IncomeReminderKey
import com.example.vibefinance.data.IncomeReminderRule
import com.example.vibefinance.data.IncomeReminderState
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.*
import org.junit.Test

class IncomeReminderDeliveryTest {
    private val now = ZonedDateTime.parse("2026-11-29T16:00:00+08:00[Asia/Hong_Kong]")
    private val day = now.toLocalDate()
    private val weekly = IncomeReminderRule(IncomeReminderKey.Weekly(DayOfWeek.SUNDAY),
        LocalTime.of(15, 30), IncomeReminderRule.Decision.CONFIRMED)
    private val monthly = IncomeReminderRule(IncomeReminderKey.Monthly("Salary"),
        LocalTime.of(17, 0), IncomeReminderRule.Decision.CONFIRMED, 29)
    private val state = IncomeReminderState(enabled = true, rules = listOf(weekly))

    @Test fun requiresPermissionAndActiveSlotAndSuppressesRepeatedOrAlreadyRecordedIncome() {
        assertTrue(IncomeReminderDelivery.shouldPost(state, weekly, day, now, true))
        assertFalse(IncomeReminderDelivery.shouldPost(state, weekly, day, now, false))
        assertFalse(IncomeReminderDelivery.shouldPost(state.copy(enabled = false), weekly, day, now, true))
        assertFalse(IncomeReminderDelivery.shouldPost(state.copy(lastDeliveredDay = day), weekly, day, now, true))
        assertFalse(IncomeReminderDelivery.shouldPost(state.copy(lastDeliveredDay = day.plusDays(1)), weekly, day, now, true))
        assertFalse(IncomeReminderDelivery.shouldPost(state.copy(samples = listOf(IncomeEntrySample(day, 44, null))),
            weekly, day, now, true))
        assertFalse(IncomeReminderDelivery.shouldPost(state, weekly, day, now.plusHours(2), true))
        assertFalse(IncomeReminderDelivery.shouldPost(state, weekly, day, now.plusDays(1), true))
        assertFalse(IncomeReminderDelivery.shouldPost(state, weekly, day, now.minusHours(1), true))
    }

    @Test fun monthlyTakesPriorityOnlyWhenThatCategoryIsStillDue() {
        val withMonthly = state.copy(rules = listOf(weekly, monthly))
        assertFalse(IncomeReminderDelivery.shouldPost(withMonthly, weekly, day, now, true))
        val earlierSalary = listOf(IncomeEntrySample(day.minusDays(2), 32, "Salary"))
        assertTrue(IncomeReminderDelivery.shouldPost(withMonthly.copy(samples = earlierSalary), weekly, day, now, true))
        assertFalse(IncomeReminderDelivery.shouldPost(withMonthly.copy(samples = earlierSalary), monthly, day, now.plusHours(1), true))
        val earlierBonus = listOf(IncomeEntrySample(day.minusDays(2), 32, "Bonus"))
        assertTrue(IncomeReminderDelivery.shouldPost(withMonthly.copy(samples = earlierBonus), monthly, day, now.plusHours(1), true))
    }

    @Test fun springForwardAndTimeZoneUseLocalTimeAndSkipTheProcessedOccurrence() {
        val spring = LocalDate.parse("2026-03-08")
        val newYork = ZoneId.of("America/New_York")
        val rule = weekly.copy(time = LocalTime.of(2, 30))
        assertEquals(Instant.parse("2026-03-08T07:30:00Z"), IncomeReminderDelivery.at(rule, spring, newYork))
        assertEquals(Instant.parse("2026-03-07T18:30:00Z"), IncomeReminderDelivery.at(rule, spring, now.zone))
        val secondOccurrence = IncomeReminderDelivery.nextDay(rule, spring.atTime(4, 0).atZone(newYork), spring)
        assertEquals(spring.plusWeeks(1), secondOccurrence)
    }
}
