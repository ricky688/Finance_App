package com.example.vibefinance.util

import com.example.vibefinance.data.IncomeEntrySample
import com.example.vibefinance.data.IncomeReminderKey
import com.example.vibefinance.data.IncomeReminderRule
import com.example.vibefinance.data.IncomeReminderState
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters.previousOrSame

internal object IncomeReminderPatterns {
    fun suggestions(state: IncomeReminderState, today: LocalDate): List<IncomeReminderRule> {
        if (!state.enabled) return emptyList()
        val samples = state.samples.filter { it.day >= today.minusDays(179) && it.day <= today }
        val week = today.with(previousOrSame(DayOfWeek.MONDAY))
        val earliestByDay = samples.filter { it.day >= week.minusWeeks(6) && it.day < week }
            .groupBy(IncomeEntrySample::day).values.map { day -> day.minBy(IncomeEntrySample::quarterHour) }
        val weekly = earliestByDay.groupBy { it.day.dayOfWeek }.toSortedMap().mapNotNull { (weekday, entries) ->
            val window = entries.map { sample ->
                entries.filter { it.quarterHour in sample.quarterHour until sample.quarterHour + 8 }
            }.maxWithOrNull(compareBy<List<IncomeEntrySample>> { it.size }
                .thenBy { group -> group.maxOf { it.day } }.thenByDescending { group -> group.minOf { it.quarterHour } })
            window?.takeIf { it.size >= 3 }?.let {
                IncomeReminderRule(IncomeReminderKey.Weekly(weekday), medianTime(it), IncomeReminderRule.Decision.SUGGESTED)
            }
        }
        val month = YearMonth.from(today)
        val monthly = samples.filter {
            it.categoryKey != null && YearMonth.from(it.day) in month.minusMonths(5)..month.minusMonths(1)
        }.groupBy { requireNotNull(it.categoryKey) }.toSortedMap().mapNotNull { (category, entries) ->
            val groups = entries.groupBy { YearMonth.from(it.day) }
            if (groups.size < 3 || groups.values.any { it.size != 1 }) return@mapNotNull null
            val dates = entries.map(IncomeEntrySample::day)
            val monthEnd = dates.all { it.dayOfMonth == it.lengthOfMonth() } &&
                dates.map { it.lengthOfMonth() }.distinct().size >= 2
            val fixedDay = (1..31).firstOrNull { candidate ->
                dates.all { it.dayOfMonth == minOf(candidate, it.lengthOfMonth()) }
            }
            if (!monthEnd && fixedDay == null) return@mapNotNull null
            IncomeReminderRule(IncomeReminderKey.Monthly(category), medianTime(entries),
                IncomeReminderRule.Decision.SUGGESTED, if (monthEnd) null else fixedDay)
        }
        val decided = state.rules.mapTo(mutableSetOf(), IncomeReminderRule::key)
        return (weekly + monthly).filterNot { it.key in decided }
    }

    private fun medianTime(samples: List<IncomeEntrySample>): LocalTime {
        val slots = samples.map(IncomeEntrySample::quarterHour).sorted()
        val slot = (slots[(slots.size - 1) / 2] + slots[slots.size / 2]) / 2
        return LocalTime.of(slot / 4, slot % 4 * 15)
    }
}
