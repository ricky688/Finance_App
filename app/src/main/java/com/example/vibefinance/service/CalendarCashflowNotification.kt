package com.example.vibefinance.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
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
    private const val WORK_NAME = "calendar_cashflow_live_reminder"
    private const val WINDOW_PAST_MS = 14L * 86_400_000L
    private const val WINDOW_FUTURE_MS = 60L * 86_400_000L

    fun notificationId(occurrenceKey: String): Int =
        31_000 + (occurrenceKey.hashCode() and 0x7FFF)

    fun showLiveReminder(
        context: Context,
        item: PendingCalendarCashflowItem,
        nowMillis: Long = System.currentTimeMillis(),
    ) {
        val remainingMs = CalendarCashflowMatcher.remainingLiveWindowMs(item.endMillis, nowMillis)
        if (remainingMs <= 0L) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    context.appString(R.string.cal_live_channel_name),
                    NotificationManager.IMPORTANCE_HIGH,
                )
            )
        }
        val notification = buildLiveNotification(context, item, remainingMs, nowMillis)
        runCatching { manager.notify(notificationId(item.occurrenceKey), notification) }
    }

    fun cancel(context: Context, occurrenceKey: String) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.cancel(notificationId(occurrenceKey))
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
            .setTimeoutAfter(remainingMs)
            .setWhen(nowMillis + remainingMs)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setAutoCancel(true)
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

    suspend fun syncAndScheduleNext(
        context: Context,
        nowMillis: Long = System.currentTimeMillis(),
    ) {
        val appContext = context.applicationContext
        CalendarLinkStore.initialize(appContext)
        val snap = CalendarLinkStore.snapshot.value
        val wm = runCatching { WorkManager.getInstance(appContext) }.getOrNull()
        if (!snap.enabled || !snap.liveReminderEnabled || snap.rules.isEmpty()) {
            wm?.cancelUniqueWork(WORK_NAME)
            return
        }
        val source = AndroidCalendarEventDataSource(appContext)
        if (!source.hasReadPermission()) {
            wm?.cancelUniqueWork(WORK_NAME)
            return
        }
        val instances = source.queryInstances(
            calendarIds = snap.selectedCalendarIds,
            windowStartMillis = nowMillis - WINDOW_PAST_MS,
            windowEndMillis = nowMillis + WINDOW_FUTURE_MS,
        )
        val items = CalendarCashflowMatcher.buildItems(snap.rules, instances, snap.resolutions, nowMillis)
        val activeNow = items.firstOrNull { it.isInLiveNotificationWindow }
        if (activeNow != null) {
            showLiveReminder(appContext, activeNow, nowMillis)
        }
        val upcoming = items.filter { it.endMillis > nowMillis }.minByOrNull { it.endMillis }
        if (upcoming != null && wm != null) {
            val delayMs = (upcoming.endMillis - nowMillis).coerceAtLeast(1_000L)
            val request = OneTimeWorkRequestBuilder<CalendarCashflowWorker>()
                .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
                .build()
            wm.enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.REPLACE, request)
        } else {
            wm?.cancelUniqueWork(WORK_NAME)
        }
    }
}

class CalendarCashflowWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        CalendarCashflowNotification.syncAndScheduleNext(applicationContext)
        return Result.success()
    }
}
