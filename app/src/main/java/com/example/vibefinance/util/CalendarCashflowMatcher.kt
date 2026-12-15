package com.example.vibefinance.util

import com.example.vibefinance.data.calendar.CalendarCashflowRule
import com.example.vibefinance.data.calendar.CalendarEventInstance
import com.example.vibefinance.data.calendar.CalendarLinkScope
import com.example.vibefinance.data.calendar.CalendarOccurrenceResolution
import com.example.vibefinance.data.calendar.PendingCalendarCashflowItem

/**
 * Pure matching & scheduling engine for Calendar Cashflow links.
 * - Recognizes both single occurrences and recurring series (CalendarContract.Instances expansion).
 * - Automatically follows rescheduled single events by matching eventId when anchorBeginMillis shifts.
 * - Live Notification activates immediately at event finish (endMillis) and stays active for 30 minutes.
 */
object CalendarCashflowMatcher {
    const val LIVE_NOTIFICATION_DURATION_MS: Long = 30 * 60_000L

    fun buildItems(
        rules: List<CalendarCashflowRule>,
        instances: List<CalendarEventInstance>,
        resolutions: List<CalendarOccurrenceResolution>,
        nowMillis: Long,
    ): List<PendingCalendarCashflowItem> {
        if (rules.isEmpty()) return emptyList()
        val resolvedKeys = resolutions.mapTo(hashSetOf()) { it.occurrenceKey }
        val results = mutableListOf<PendingCalendarCashflowItem>()
        val emittedKeys = hashSetOf<String>()

        for (rule in rules) {
            val matchingInstances = when (rule.scope) {
                CalendarLinkScope.RECURRING_SERIES -> instances.filter {
                    it.calendarId == rule.calendarId && it.eventId == rule.eventId
                }
                CalendarLinkScope.SINGLE_OCCURRENCE -> {
                    val exact = instances.filter {
                        it.calendarId == rule.calendarId &&
                            it.eventId == rule.eventId &&
                            (rule.anchorBeginMillis == null || it.beginMillis == rule.anchorBeginMillis)
                    }
                    if (exact.isNotEmpty()) {
                        exact
                    } else {
                        // Follow single-event reschedules where eventId stayed the same.
                        instances.filter {
                            it.calendarId == rule.calendarId &&
                                it.eventId == rule.eventId &&
                                it.occurrenceKey !in resolvedKeys
                        }.take(1)
                    }
                }
            }

            if (matchingInstances.isEmpty()) {
                val fallbackBegin = rule.anchorBeginMillis ?: rule.createdAtMillis
                val fallbackEnd = rule.anchorEndMillis ?: fallbackBegin
                val fallbackKey = "${rule.calendarId}:${rule.eventId}:$fallbackBegin"
                if (fallbackKey !in resolvedKeys && emittedKeys.add(fallbackKey) && rule.scope == CalendarLinkScope.SINGLE_OCCURRENCE) {
                    val remaining = remainingLiveWindowMs(fallbackEnd, nowMillis)
                    results.add(
                        PendingCalendarCashflowItem(
                            occurrenceKey = fallbackKey,
                            rule = rule,
                            title = rule.cachedTitle,
                            beginMillis = fallbackBegin,
                            endMillis = fallbackEnd,
                            isRecurring = false,
                            isDueNow = nowMillis >= fallbackEnd,
                            isInLiveNotificationWindow = remaining > 0L,
                            liveNotificationRemainingMs = remaining,
                            sourceMissing = true,
                        )
                    )
                }
                continue
            }

            for (instance in matchingInstances) {
                if (instance.occurrenceKey in resolvedKeys) continue
                if (!emittedKeys.add(instance.occurrenceKey)) continue
                val remaining = remainingLiveWindowMs(instance.endMillis, nowMillis)
                results.add(
                    PendingCalendarCashflowItem(
                        occurrenceKey = instance.occurrenceKey,
                        rule = rule,
                        title = instance.title.ifBlank { rule.cachedTitle },
                        beginMillis = instance.beginMillis,
                        endMillis = instance.endMillis,
                        isRecurring = instance.isRecurring || rule.scope == CalendarLinkScope.RECURRING_SERIES,
                        isDueNow = nowMillis >= instance.endMillis,
                        isInLiveNotificationWindow = remaining > 0L,
                        liveNotificationRemainingMs = remaining,
                        sourceMissing = false,
                    )
                )
            }
        }

        return results.sortedWith(
            compareByDescending<PendingCalendarCashflowItem> { it.isInLiveNotificationWindow }
                .thenByDescending { it.isDueNow }
                .thenBy { it.endMillis }
        )
    }

    /**
     * Live Notification is active immediately upon event end [endMillis, endMillis + 30 min).
     * Returns remaining milliseconds (> 0 when active, 0 otherwise).
     */
    fun remainingLiveWindowMs(endMillis: Long, nowMillis: Long): Long {
        if (nowMillis < endMillis) return 0L
        val elapsed = nowMillis - endMillis
        return (LIVE_NOTIFICATION_DURATION_MS - elapsed).coerceAtLeast(0L)
    }

    /**
     * Finds the next item whose Live Notification should be triggered right now (within its 30-min
     * post-finish window) or scheduled for when its event ends.
     */
    fun nextNotificationCandidate(
        items: List<PendingCalendarCashflowItem>,
        nowMillis: Long,
    ): PendingCalendarCashflowItem? {
        val activeNow = items.firstOrNull { it.isInLiveNotificationWindow }
        if (activeNow != null) return activeNow
        return items.filter { it.endMillis > nowMillis }.minByOrNull { it.endMillis }
    }

    /** Formats a human-readable RRULE badge hint (Daily / Weekly / Monthly / Yearly). */
    fun recurringFrequencyTag(rrule: String?): String? {
        if (rrule.isNullOrBlank()) return null
        val upper = rrule.uppercase()
        return when {
            "FREQ=DAILY" in upper -> "DAILY"
            "FREQ=WEEKLY" in upper -> "WEEKLY"
            "FREQ=MONTHLY" in upper -> "MONTHLY"
            "FREQ=YEARLY" in upper -> "YEARLY"
            else -> "RECURRING"
        }
    }
}
