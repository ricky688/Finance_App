package com.example.vibefinance.data

import android.content.Context
import android.util.AtomicFile
import java.io.File
import java.io.FileNotFoundException
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZonedDateTime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

internal data class IncomeEntrySample(
    val day: LocalDate,
    val quarterHour: Int,
    val categoryKey: String?
) {
    init { require(quarterHour in 0..95) }
}

internal sealed interface IncomeReminderKey {
    data class Weekly(val weekday: DayOfWeek) : IncomeReminderKey
    data class Monthly(val category: String) : IncomeReminderKey
}

internal data class IncomeReminderRule(
    val key: IncomeReminderKey,
    val time: LocalTime,
    val decision: Decision,
    val monthDay: Int? = null // null means month end on monthly rules
) {
    enum class Decision { SUGGESTED, CONFIRMED, HIDDEN }

    init {
        require(monthDay == null || (key is IncomeReminderKey.Monthly && monthDay in 1..31))
    }

    fun occursOn(day: LocalDate): Boolean = when (key) {
        is IncomeReminderKey.Weekly -> day.dayOfWeek == key.weekday
        is IncomeReminderKey.Monthly -> day.dayOfMonth == minOf(monthDay ?: 31, YearMonth.from(day).lengthOfMonth())
    }
}

internal data class IncomeReminderState(
    val enabled: Boolean = false,
    val samples: List<IncomeEntrySample> = emptyList(),
    val rules: List<IncomeReminderRule> = emptyList(),
    val lastDeliveredDay: LocalDate? = null,
    val notificationToken: String? = null
)

internal class IncomeReminderStore(file: File) {
    private val atomic = AtomicFile(file)
    private val snapshot = MutableStateFlow(read())
    val state = snapshot.asStateFlow()

    @Synchronized
    fun update(change: (IncomeReminderState) -> IncomeReminderState) {
        val current = state.value
        val next = change(current)
        if (current == next) return
        val bytes = next.encode().toString().toByteArray(Charsets.UTF_8)
        val stream = atomic.startWrite()
        try {
            stream.write(bytes)
            atomic.finishWrite(stream)
            snapshot.value = next
        } catch (failure: Exception) {
            atomic.failWrite(stream)
            throw failure
        }
    }

    fun record(now: ZonedDateTime, category: String?) = update { current ->
        if (!current.enabled) return@update current
        val day = now.toLocalDate()
        val sample = IncomeEntrySample(day, now.hour * 4 + now.minute / 15, category)
        val recent = (current.samples + sample)
            .filter { it.day >= day.minusDays(179) }
            .sortedWith(compareBy(IncomeEntrySample::day, IncomeEntrySample::quarterHour))
            .distinctBy { it.day to it.categoryKey }
            .takeLast(MAX_SAMPLES)
        current.copy(samples = recent)
    }

    fun consumeNotification(token: String): Boolean = synchronized(this) {
        if (!state.value.enabled || token != state.value.notificationToken) return false
        update { it.copy(notificationToken = null) }
        true
    }

    private fun read(): IncomeReminderState = try {
        val json = JSONObject(String(atomic.readFully(), Charsets.UTF_8))
        if (!json.getBoolean("enabled")) {
            IncomeReminderState()
        } else {
            val samples = json.getJSONArray("samples")
            val rules = json.getJSONArray("rules")
            IncomeReminderState(
                enabled = true,
                samples = (maxOf(0, samples.length() - MAX_SAMPLES) until samples.length()).map { i ->
                    val row = samples.getJSONObject(i)
                    IncomeEntrySample(LocalDate.parse(row.getString("day")), row.getInt("slot"),
                        row.optString("category").takeIf { !row.isNull("category") && it.isNotBlank() })
                },
                rules = (0 until rules.length()).map { i ->
                    val row = rules.getJSONObject(i)
                    val key = if (row.has("weekday")) IncomeReminderKey.Weekly(DayOfWeek.of(row.getInt("weekday")))
                    else IncomeReminderKey.Monthly(row.getString("category"))
                    val decision = IncomeReminderRule.Decision.valueOf(row.getString("decision"))
                    require(decision != IncomeReminderRule.Decision.SUGGESTED)
                    IncomeReminderRule(key, LocalTime.parse(row.getString("time")), decision,
                        row.optInt("monthDay").takeUnless { it == 0 })
                }.distinctBy(IncomeReminderRule::key),
                lastDeliveredDay = json.optString("delivered").takeUnless { it.isBlank() }?.let(LocalDate::parse),
                notificationToken = json.optString("token").takeUnless { it.isBlank() }
            )
        }
    } catch (_: FileNotFoundException) {
        IncomeReminderState()
    } catch (_: Exception) {
        android.util.Log.w("IncomeReminder", "Unable to read reminder state")
        IncomeReminderState()
    }

    private fun IncomeReminderState.encode(): JSONObject = JSONObject()
        .put("enabled", enabled)
        .put("delivered", lastDeliveredDay?.toString())
        .put("token", notificationToken)
        .put("samples", JSONArray().also { rows ->
            samples.forEach { sample ->
                rows.put(JSONObject().put("day", sample.day.toString()).put("slot", sample.quarterHour)
                    .put("category", sample.categoryKey))
            }
        })
        .put("rules", JSONArray().also { rows ->
            rules.forEach { rule ->
                val row = JSONObject().put("time", rule.time.toString())
                    .put("decision", rule.decision.name).put("monthDay", rule.monthDay)
                when (val key = rule.key) {
                    is IncomeReminderKey.Weekly -> row.put("weekday", key.weekday.value)
                    is IncomeReminderKey.Monthly -> row.put("category", key.category)
                }
                rows.put(row)
            }
        })

    companion object {
        private const val MAX_SAMPLES = 512
        private var instance: IncomeReminderStore? = null

        @Synchronized
        fun get(context: Context): IncomeReminderStore = instance
            ?: IncomeReminderStore(File(context.noBackupFilesDir, "income_reminders.json")).also { instance = it }
    }
}
