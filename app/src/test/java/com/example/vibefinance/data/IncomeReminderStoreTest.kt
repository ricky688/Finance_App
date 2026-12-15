package com.example.vibefinance.data

import java.time.ZonedDateTime
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class IncomeReminderStoreTest {
    @get:Rule val temporary = TemporaryFolder()
    private val now = ZonedDateTime.parse("2026-11-29T16:00:00+08:00[Asia/Hong_Kong]")

    @Test fun optInDeduplicatesAndReloadsOnlyRecentSamples() {
        val file = temporary.root.resolve("reminders.json")
        val store = IncomeReminderStore(file)
        store.record(now, "Salary")
        assertFalse(file.exists())
        store.update { it.copy(enabled = true) }
        store.record(now.minusDays(180), "Salary")
        store.record(now, "Salary")
        store.record(now.minusHours(1), "Salary")
        store.record(now.plusMinutes(1), null)

        val reloaded = IncomeReminderStore(file)
        assertEquals(listOf(IncomeEntrySample(now.toLocalDate(), 60, "Salary"),
            IncomeEntrySample(now.toLocalDate(), 64, null)), reloaded.state.value.samples)
        reloaded.update { IncomeReminderState() }
        assertEquals(IncomeReminderState(), IncomeReminderStore(file).state.value)
    }

    @Test fun notificationTokenCanBeConsumedOnlyOnceAcrossReloads() {
        val file = temporary.root.resolve("reminders.json")
        val store = IncomeReminderStore(file)
        store.update { IncomeReminderState(enabled = true, notificationToken = "some-token") }

        assertFalse(store.consumeNotification("wrong-token"))
        assertTrue(store.consumeNotification("some-token"))
        assertFalse(IncomeReminderStore(file).consumeNotification("some-token"))
    }
}
