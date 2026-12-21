package com.example.vibefinance.service

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException
import com.example.vibefinance.data.calendar.CalendarLinkSnapshot
import com.example.vibefinance.data.calendar.CalendarEventInstance
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.vibefinance.MainActivity
import com.example.vibefinance.R
import com.example.vibefinance.data.calendar.AndroidCalendarEventDataSource
import com.example.vibefinance.data.calendar.CalendarCashflowType
import com.example.vibefinance.data.calendar.CalendarLinkStore
import com.example.vibefinance.data.calendar.PendingCalendarCashflowItem
import com.example.vibefinance.util.CalendarCashflowMatcher
import com.example.vibefinance.util.appString
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Live Notification (Android 16+ Promoted Ongoing + 30-minute countdown timeout) fired immediately
 * when a linked calendar event finishes so the user can confirm or skip logging it.
 */
object CalendarCashflowNotification {
    const val CHANNEL_ID = "calendar_cashflow_live"
    private const val TAG = "CalendarCashflow"
    private val syncLock = Mutex()
    private val pending = MutableStateFlow<List<PendingCalendarCashflowItem>>(emptyList())
    internal val dueItems = pending.asStateFlow()

    private const val WORK_NAME = "calendar_cashflow_live_reminder"
    private const val ALARM_REQUEST_CODE = 31_999
    private const val WINDOW_PAST_MS = 14L * 86_400_000L
    private const val WINDOW_FUTURE_MS = 60L * 86_400_000L

    fun notificationId(occurrenceKey: String): Int =
        31_000 + (occurrenceKey.hashCode() and 0x7FFF)

    internal fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                context.appString(R.string.cal_live_channel_name),
                NotificationManager.IMPORTANCE_HIGH,
            )
        )
    }

    private fun alarmPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_TRIGGER_CALENDAR_CASHFLOW
        }
        return PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun scheduleAlarm(context: Context, triggerAtMillis: Long) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val pendingIntent = alarmPendingIntent(context)
        val safeTriggerAt = triggerAtMillis.coerceAtLeast(System.currentTimeMillis() + 1000L)
        runCatching {
            val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, safeTriggerAt, pendingIntent)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, safeTriggerAt, pendingIntent)
            }
        }.onFailure { error ->
            Log.w(TAG, "Exact/idle alarm fallback failed: ${error.javaClass.simpleName}")
            runCatching {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, safeTriggerAt, pendingIntent)
            }
        }
    }

    private fun cancelAlarm(context: Context) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        runCatching { alarmManager.cancel(alarmPendingIntent(context)) }
    }

    fun showLiveReminder(
        context: Context,
        item: PendingCalendarCashflowItem,
        nowMillis: Long = System.currentTimeMillis(),
    ) {
        val remainingMs = CalendarCashflowMatcher.remainingLiveWindowMs(item.endMillis, nowMillis)
        if (remainingMs <= 0L) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        ensureChannel(context)
        if (!manager.areNotificationsEnabled() || (Build.VERSION.SDK_INT >= 26 &&
                manager.getNotificationChannel(CHANNEL_ID)?.importance == NotificationManager.IMPORTANCE_NONE)) {
            Log.w(TAG, "Calendar notifications disabled by system")
            return
        }
        try {
            manager.notify(item.occurrenceKey, notificationId(item.occurrenceKey),
                buildLiveNotification(context, item, remainingMs, nowMillis))
        } catch (error: RuntimeException) {
            Log.w(TAG, "Calendar notification failed: ${error.javaClass.simpleName}")
        }
    }

    fun cancel(context: Context, occurrenceKey: String) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.cancel(occurrenceKey, notificationId(occurrenceKey))
        manager.cancel(notificationId(occurrenceKey)) // Untagged reminders from previous versions.
    }

    internal fun buildLiveNotification(
        context: Context,
        item: PendingCalendarCashflowItem,
        remainingMs: Long,
        nowMillis: Long,
    ): Notification {
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val isIncome = item.rule.type == CalendarCashflowType.INCOME
        val sign = if (isIncome) "+" else "-"
        val formattedAmount = String.format(Locale.US, "%s%s %.2f", sign, item.rule.currencyCode, item.rule.expectedAmount)
        val shortChip = String.format(Locale.ROOT, "%s$%.0f", sign, item.rule.expectedAmount)

        val confirmIntent = PendingIntent.getActivity(
            context,
            notificationId(item.occurrenceKey),
            Intent(context, MainActivity::class.java).apply {
                this.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                action = NotificationActionReceiver.ACTION_OPEN_CALENDAR_CASHFLOW
                data = Uri.Builder()
                    .scheme("vibefinance")
                    .authority("calendar_cashflow")
                    .appendPath(item.occurrenceKey)
                    .build()
                putExtra(NotificationActionReceiver.EXTRA_CALENDAR_OCCURRENCE_KEY, item.occurrenceKey)
            },
            flags,
        )

        val skipIntent = PendingIntent.getBroadcast(
            context,
            notificationId(item.occurrenceKey) + 1,
            Intent(context, NotificationActionReceiver::class.java).apply {
                action = NotificationActionReceiver.ACTION_SKIP_CALENDAR_CASHFLOW
                data = Uri.Builder()
                    .scheme("vibefinance")
                    .authority("calendar_cashflow")
                    .appendPath("skip")
                    .appendPath(item.occurrenceKey)
                    .build()
                putExtra(NotificationActionReceiver.EXTRA_CALENDAR_OCCURRENCE_KEY, item.occurrenceKey)
                putExtra(NotificationActionReceiver.EXTRA_CALENDAR_RULE_ID, item.rule.ruleId)
            },
            flags,
        )

        val title = context.appString(
            if (isIncome) R.string.cal_live_title_income else R.string.cal_live_title_expense,
            item.title,
        )
        val content = context.appString(R.string.cal_live_body, formattedAmount)

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_payment_notification)
            .setContentTitle(title)
            .setContentText(content)
            .setStyle(NotificationCompat.BigTextStyle().bigText(content))
            .setContentIntent(confirmIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setTimeoutAfter(remainingMs)
            .setWhen(nowMillis + remainingMs)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setAutoCancel(false)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .addAction(
                android.R.drawable.ic_menu_save,
                context.appString(R.string.cal_action_confirm_log),
                confirmIntent,
            )
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                context.appString(R.string.cal_action_skip),
                skipIntent,
            )

        if (Build.VERSION.SDK_INT >= 36) {
            builder
                .setRequestPromotedOngoing(true)
                .setShortCriticalText(shortChip.takeIf { it.length <= 7 })
        }
        return builder.build()
    }

    // A settings dialog can disappear immediately after Save. Persist its refresh independently.
    fun requestRefresh(context: Context) {
        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
            "${WORK_NAME}_refresh", ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<CalendarCashflowWorker>().build()
        )
    }

    internal fun plan(
        snapshot: CalendarLinkSnapshot,
        instances: List<CalendarEventInstance>,
        now: Long
    ): CalendarReminderPlan {
        val rules = snapshot.rules.filter { snapshot.enabled && it.calendarId in snapshot.selectedCalendarIds }
        val items = CalendarCashflowMatcher.buildItems(rules, instances, snapshot.resolutions, now)
            .filterNot { it.sourceMissing }
        val due = items.filter { it.isDueNow }.sortedByDescending { it.endMillis }
        val live = due.filter { snapshot.liveReminderEnabled && it.isInLiveNotificationWindow }
        val next = items.filterNot { it.isDueNow }.minOfOrNull { it.endMillis }
        // A yearly series can be completely outside the current provider query window.
        val recheck = if (rules.any {
                it.scope == com.example.vibefinance.data.calendar.CalendarLinkScope.RECURRING_SERIES ||
                    (it.anchorEndMillis ?: 0L) > now
            }) now + TimeUnit.DAYS.toMillis(1) else null
        return CalendarReminderPlan(due, live, listOfNotNull(next, recheck).minOrNull())
    }

    internal suspend fun syncAndScheduleNext(context: Context, timer: Boolean = false): CalendarReminderPlan =
        withContext(Dispatchers.IO) {
            syncLock.withLock {
                val app = context.applicationContext
                CalendarLinkStore.initialize(app)
                val source = AndroidCalendarEventDataSource(app)
                val snapshot = CalendarLinkStore.snapshot.value
                val now = System.currentTimeMillis()
                val readable = snapshot.enabled && source.hasReadPermission()
                val calendars = snapshot.rules.map { it.calendarId }.intersect(snapshot.selectedCalendarIds)
                val instances = if (readable && calendars.isNotEmpty()) {
                    source.queryInstances(calendars, now - WINDOW_PAST_MS, now + WINDOW_FUTURE_MS)
                } else emptyList()
                if (CalendarLinkStore.snapshot.value != snapshot) {
                    requestRefresh(app)
                    return@withLock CalendarReminderPlan(emptyList(), emptyList(), null)
                }
                val result = plan(snapshot.copy(enabled = readable), instances, System.currentTimeMillis())
                pending.value = result.due
                val wm = WorkManager.getInstance(app)
                if (readable && snapshot.liveReminderEnabled) {
                    ensureChannel(app)
                }
                if (readable && snapshot.liveReminderEnabled && result.nextCheck != null) {
                    scheduleAlarm(app, result.nextCheck)
                    val request = OneTimeWorkRequestBuilder<CalendarCashflowWorker>()
                        .setInputData(androidx.work.workDataOf("timer" to true))
                        .setInitialDelay((result.nextCheck - System.currentTimeMillis()).coerceAtLeast(1000L),
                            TimeUnit.MILLISECONDS)
                        .build()
                    // A running timer must not cancel itself when scheduling its successor.
                    wm.enqueueUniqueWork(WORK_NAME,
                        if (timer) ExistingWorkPolicy.APPEND_OR_REPLACE else ExistingWorkPolicy.REPLACE, request)
                } else {
                    cancelAlarm(app)
                    if (!timer) {
                        wm.cancelUniqueWork(WORK_NAME)
                    }
                }
                val manager = app.getSystemService(NotificationManager::class.java)
                val active = manager?.activeNotifications.orEmpty().filter {
                    if (Build.VERSION.SDK_INT >= 26) it.notification.channelId == CHANNEL_ID
                    else it.tag?.let { tag -> it.id == notificationId(tag) } == true
                }
                val keys = result.live.mapTo(hashSetOf()) { it.occurrenceKey }
                active.filter { it.tag !in keys }.forEach { manager?.cancel(it.tag, it.id) }
                for (item in result.live) {
                    if (active.none { it.tag == item.occurrenceKey }) showLiveReminder(app, item)
                }
                if (snapshot.enabled && snapshot.rules.isNotEmpty()) {
                    Log.i(TAG, "readable=$readable rules=${snapshot.rules.size} live=${keys.size} scheduled=${snapshot.liveReminderEnabled && result.nextCheck != null}")
                }
                result
            }
        }
}

internal data class CalendarReminderPlan(
    val due: List<PendingCalendarCashflowItem>,
    val live: List<PendingCalendarCashflowItem>,
    val nextCheck: Long?
)

class CalendarCashflowWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result = try {
        CalendarCashflowNotification.syncAndScheduleNext(applicationContext, inputData.getBoolean("timer", false))
        Result.success()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Log.w("CalendarCashflow", "Refresh failed: ${error.javaClass.simpleName}")
        Result.retry()
    }
}
