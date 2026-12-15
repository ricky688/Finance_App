package com.example.vibefinance.data.calendar

import java.util.UUID

enum class CalendarCashflowType { INCOME, EXPENSE }

enum class CalendarLinkScope { SINGLE_OCCURRENCE, RECURRING_SERIES }

enum class OccurrenceResolutionStatus { CONFIRMED, SKIPPED }

data class SystemCalendarInfo(
    val calendarId: Long,
    val displayName: String,
    val accountName: String,
    val colorInt: Int,
    val isPrimary: Boolean,
)

data class CalendarEventInstance(
    val calendarId: Long,
    val eventId: Long,
    val title: String,
    val beginMillis: Long,
    val endMillis: Long,
    val allDay: Boolean,
    val isRecurring: Boolean,
    val rrule: String? = null,
) {
    val occurrenceKey: String get() = "$calendarId:$eventId:$beginMillis"
}

data class CalendarCashflowRule(
    val ruleId: String = UUID.randomUUID().toString(),
    val calendarId: Long,
    val eventId: Long,
    val scope: CalendarLinkScope,
    val anchorBeginMillis: Long? = null,
    val anchorEndMillis: Long? = null,
    val cachedTitle: String,
    val type: CalendarCashflowType,
    val expectedAmount: Double,
    val currencyCode: String = "HKD",
    val category: String,
    val accountId: Long? = null,
    val note: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
) {
    init {
        require(expectedAmount.isFinite() && expectedAmount > 0.0) { "Expected amount must be positive" }
        require(currencyCode.length == 3) { "Currency code must be 3 letters" }
    }
}

data class CalendarOccurrenceResolution(
    val occurrenceKey: String,
    val ruleId: String,
    val status: OccurrenceResolutionStatus,
    val transactionId: Long? = null,
    val resolvedAtMillis: Long,
)

data class CalendarLinkSnapshot(
    val schemaVersion: Int = 1,
    val enabled: Boolean = false,
    val liveReminderEnabled: Boolean = true,
    val selectedCalendarIds: Set<Long> = emptySet(),
    val rules: List<CalendarCashflowRule> = emptyList(),
    val resolutions: List<CalendarOccurrenceResolution> = emptyList(),
)

data class PendingCalendarCashflowItem(
    val occurrenceKey: String,
    val rule: CalendarCashflowRule,
    val title: String,
    val beginMillis: Long,
    val endMillis: Long,
    val isRecurring: Boolean,
    val isDueNow: Boolean,
    val isInLiveNotificationWindow: Boolean,
    val liveNotificationRemainingMs: Long,
    val sourceMissing: Boolean,
)
