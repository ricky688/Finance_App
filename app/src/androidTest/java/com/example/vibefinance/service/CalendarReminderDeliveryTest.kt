package com.example.vibefinance.service

import android.app.NotificationManager
import android.os.SystemClock
import androidx.test.platform.app.InstrumentationRegistry
import com.example.vibefinance.data.calendar.*
import com.example.vibefinance.util.CalendarCashflowMatcher
import org.junit.Assert.*
import org.junit.Test

/** Synthetic events only. Never request access to the user's Calendar Provider or ledger. */
class CalendarReminderDeliveryTest {
    private val now = System.currentTimeMillis()
    private val events = listOf(1L, 2L, 3L).map { id ->
        CalendarEventInstance(999999L, id, "Test event", now - 60_000L,
            if (id == 3L) now + 60_000L else now, false, false)
    }
    private val links = CalendarLinkSnapshot(enabled = true, selectedCalendarIds = setOf(999999L),
        rules = events.map {
            CalendarCashflowRule(calendarId = it.calendarId, eventId = it.eventId,
                scope = CalendarLinkScope.SINGLE_OCCURRENCE, anchorBeginMillis = it.beginMillis,
                anchorEndMillis = it.endMillis, cachedTitle = it.title, type = CalendarCashflowType.EXPENSE,
                expectedAmount = 1.0, category = "Test")
        })

    @Test fun simultaneousEventsAndExpiredWindow() {
        val plan = CalendarCashflowNotification.plan(links, events, now)
        assertEquals(2, plan.live.size)
        assertEquals(events.last().endMillis, plan.nextCheck)
        val later = CalendarCashflowNotification.plan(links, events,
            events.last().endMillis + CalendarCashflowMatcher.LIVE_NOTIFICATION_DURATION_MS)
        assertTrue(later.live.isEmpty())
        assertEquals(3, later.due.size)
        assertNull(later.nextCheck)
    }

    @Test fun respectsRemindersCalendarSelectionAndResolution() {
        val muted = CalendarCashflowNotification.plan(links.copy(liveReminderEnabled = false), events, now)
        assertTrue(muted.live.isEmpty())
        assertEquals(2, muted.due.size)
        val excluded = CalendarCashflowNotification.plan(links.copy(selectedCalendarIds = emptySet()), events, now)
        assertTrue(excluded.due.isEmpty())
        assertNull(excluded.nextCheck)
        val skipped = CalendarOccurrenceResolution(events.first().occurrenceKey, links.rules.first().ruleId,
            OccurrenceResolutionStatus.SKIPPED, resolvedAtMillis = now)
        val result = CalendarCashflowNotification.plan(links.copy(resolutions = listOf(skipped)), events, now)
        assertEquals(events[1].occurrenceKey, result.live.single().occurrenceKey)
    }

    @Test fun postsSeparateNotificationsWithConfirmationAndSkipActions() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        val manager = checkNotNull(app.getSystemService(NotificationManager::class.java))
        val live = CalendarCashflowNotification.plan(links, events, now).live
        val keys = live.map { it.occurrenceKey }
        fun posted() = manager.activeNotifications.filter { it.tag in keys }
        try {
            live.forEach { CalendarCashflowNotification.showLiveReminder(app, it) }
            val deadline = SystemClock.elapsedRealtime() + 4000L
            while (posted().size < 2 && SystemClock.elapsedRealtime() < deadline) SystemClock.sleep(50)
            val notifications = posted().map { it.notification }
            assertEquals(2, notifications.size)
            assertNotEquals(notifications[0].contentIntent, notifications[1].contentIntent)
            notifications.forEach {
                assertEquals(2, it.actions.size)
                assertEquals(it.contentIntent, it.actions[0].actionIntent)
                if (android.os.Build.VERSION.SDK_INT >= 26) {
                    assertEquals(CalendarCashflowNotification.CHANNEL_ID, it.channelId)
                    assertTrue(it.timeoutAfter in 1..CalendarCashflowMatcher.LIVE_NOTIFICATION_DURATION_MS)
                }
            }
        } finally {
            live.forEach { manager.cancel(it.occurrenceKey, CalendarCashflowNotification.notificationId(it.occurrenceKey)) }
        }
    }
}
