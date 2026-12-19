package com.example.vibefinance.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.vibefinance.MainActivity
import com.example.vibefinance.R
import com.example.vibefinance.data.IncomeReminderKey
import com.example.vibefinance.data.IncomeReminderRule
import com.example.vibefinance.data.IncomeReminderState
import com.example.vibefinance.data.IncomeReminderStore
import com.example.vibefinance.util.appString
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal object IncomeReminderDelivery {
    private val window = Duration.ofHours(2)

    fun at(rule: IncomeReminderRule, day: LocalDate, zone: ZoneId): Instant =
        day.atTime(rule.time).atZone(zone).toInstant()

    fun nextDay(rule: IncomeReminderRule, now: ZonedDateTime, afterDay: LocalDate? = null): LocalDate {
        var day = maxOf(now.toLocalDate(), afterDay?.plusDays(1) ?: now.toLocalDate())
        while (!rule.occursOn(day) || now.toInstant() > at(rule, day, now.zone).plus(window)) {
            day = day.plusDays(1)
        }
        return day
    }

    fun shouldPost(state: IncomeReminderState, rule: IncomeReminderRule, day: LocalDate,
                   now: ZonedDateTime, permission: Boolean): Boolean {
        if (!permission || !state.enabled || day != now.toLocalDate() ||
            state.lastDeliveredDay?.let { day <= it } == true || rule !in state.rules
        ) return false
        val time = now.toInstant()
        val due = at(rule, day, now.zone)
        if (time < due || time > due.plus(window)) return false

        val priority = state.rules.asSequence().filter {
            it.decision == IncomeReminderRule.Decision.CONFIRMED && it.occursOn(day) &&
                time <= at(it, day, now.zone).plus(window) && !satisfied(state, it, day)
        }.minWithOrNull(compareBy<IncomeReminderRule> { it.key is IncomeReminderKey.Weekly }
            .thenBy(IncomeReminderRule::time).thenBy { it.key.toString() })
        return priority == rule
    }

    private fun satisfied(state: IncomeReminderState, rule: IncomeReminderRule, day: LocalDate): Boolean =
        when (val key = rule.key) {
            is IncomeReminderKey.Weekly -> state.samples.any { it.day == day }
            is IncomeReminderKey.Monthly -> state.samples.any {
                it.categoryKey == key.category && it.day <= day && YearMonth.from(it.day) == YearMonth.from(day)
            }
        }
}

internal object IncomeReminders {
    const val OPEN_ACTION = "com.ricky688.vibefinance.OPEN_INCOME_REMINDER"
    const val TOKEN = "income_reminder_token"
    const val CHANNEL = "income_entry_reminders"
    const val NOTIFICATION_ID = 41781
    private const val WORK_TAG = "income_entry_reminder"

    fun notificationsAllowed(context: Context): Boolean {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false
        val manager = context.getSystemService(NotificationManager::class.java)
        return Build.VERSION.SDK_INT < 26 ||
            manager.getNotificationChannel(CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE
    }

    fun refresh(context: Context, replace: Boolean = false) {
        val store = IncomeReminderStore.get(context)
        synchronized(store) {
            val state = store.state.value
            if (replace) WorkManager.getInstance(context).cancelAllWorkByTag(WORK_TAG)
            if (!state.enabled) return
            if (!notificationsAllowed(context)) return
            val now = ZonedDateTime.now()
            state.rules.filter { it.decision == IncomeReminderRule.Decision.CONFIRMED }.forEach { rule ->
                enqueue(context, rule, now, state.lastDeliveredDay?.takeIf { it == now.toLocalDate() })
            }
        }
    }

    fun saveSettings(context: Context, change: (IncomeReminderState) -> IncomeReminderState) {
        val store = IncomeReminderStore.get(context)
        synchronized(store) {
            store.update(change)
            if (!store.state.value.enabled || store.state.value.notificationToken == null) {
                NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
            }
            refresh(context, replace = true)
        }
    }

    fun clearForDataReplacement(context: Context) {
        try {
            saveSettings(context) { IncomeReminderState(enabled = it.enabled) }
        } catch (failure: Exception) {
            android.util.Log.w("IncomeReminder", "Unable to clear reminder state", failure)
        }
    }

    fun id(rule: IncomeReminderRule): String =
        UUID.nameUUIDFromBytes("${rule.key}|${rule.monthDay}|${rule.time}".toByteArray(Charsets.UTF_8)).toString()

    fun enqueue(context: Context, rule: IncomeReminderRule, now: ZonedDateTime, afterDay: LocalDate? = null) {
        val day = IncomeReminderDelivery.nextDay(rule, now, afterDay)
        val time = IncomeReminderDelivery.at(rule, day, now.zone)
        val ruleId = id(rule)
        val work = OneTimeWorkRequestBuilder<IncomeReminderWorker>()
            .setInputData(workDataOf("rule" to ruleId, "day" to day.toEpochDay(), "time" to time.toEpochMilli()))
            .setInitialDelay(Duration.between(now.toInstant(), time).toMillis().coerceAtLeast(0), TimeUnit.MILLISECONDS)
            .addTag(WORK_TAG)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork("$WORK_TAG:$ruleId:${time.toEpochMilli()}",
            ExistingWorkPolicy.KEEP, work)
    }

    fun post(context: Context, token: String) {
        val manager = context.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(NotificationChannel(CHANNEL,
                context.appString(R.string.income_reminder_channel), NotificationManager.IMPORTANCE_DEFAULT))
        }
        val intent = Intent(context, MainActivity::class.java).setAction(OPEN_ACTION)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra(TOKEN, token)
        val pending = PendingIntent.getActivity(context, NOTIFICATION_ID, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        manager.notify(NOTIFICATION_ID, NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_payment_notification)
            .setContentTitle(context.appString(R.string.income_reminder_channel))
            .setContentText(context.appString(R.string.income_reminder_notification))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build())
    }
}

class IncomeReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val context = applicationContext
        val store = IncomeReminderStore.get(context)
        try {
            synchronized(store) {
                val state = store.state.value
                val ruleId = inputData.getString("rule")
                val rule = state.rules.firstOrNull { it.decision == IncomeReminderRule.Decision.CONFIRMED &&
                    IncomeReminders.id(it) == ruleId }
                if (!state.enabled || rule == null) return@synchronized Result.success()
                val day = LocalDate.ofEpochDay(inputData.getLong("day", 0))
                val now = ZonedDateTime.now()
                val due = IncomeReminderDelivery.at(rule, day, now.zone)
                if (due.toEpochMilli() != inputData.getLong("time", 0)) {
                    IncomeReminders.enqueue(context, rule, now)
                    return@synchronized Result.success()
                }
                if (now.toInstant() < due) return@synchronized Result.retry()
                val allowed = IncomeReminders.notificationsAllowed(context)
                if (allowed) {
                    IncomeReminders.enqueue(context, rule, now, day)
                    if (IncomeReminderDelivery.shouldPost(state, rule, day, now, permission = true)) {
                        val token = UUID.randomUUID().toString()
                        store.update { it.copy(lastDeliveredDay = day, notificationToken = token) }
                        IncomeReminders.post(context, token)
                    }
                }
                Result.success()
            }
        } catch (_: SecurityException) {
            Result.success()
        } catch (_: java.io.IOException) {
            Result.retry()
        }
    }
}

class IncomeReminderClockReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action != Intent.ACTION_TIME_CHANGED &&
            action != Intent.ACTION_TIMEZONE_CHANGED &&
            action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) return
        val result = goAsync()
        Thread {
            try {
                CalendarCashflowNotification.requestRefresh(context)
                IncomeReminders.refresh(context, replace = true)
            } finally {
                result.finish()
            }
        }.start()
    }
}
