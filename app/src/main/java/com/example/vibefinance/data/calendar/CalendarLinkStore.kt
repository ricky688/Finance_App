package com.example.vibefinance.data.calendar

import android.content.Context
import android.util.AtomicFile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Local-only atomic store for Calendar Cashflow links & occurrence resolutions.
 * Stored in noBackupFilesDir because system calendarId/eventId are device-local.
 */
object CalendarLinkStore {
    private const val FILE_NAME = "calendar_cashflow_links.json"
    private const val MAX_RESOLUTIONS = 200
    private val lock = Any()

    @Volatile
    private var storeFile: File? = null

    private val _snapshot = MutableStateFlow(CalendarLinkSnapshot())
    val snapshot: StateFlow<CalendarLinkSnapshot> = _snapshot.asStateFlow()

    fun initialize(context: Context) {
        synchronized(lock) {
            if (storeFile != null) return
            val dir = context.applicationContext.noBackupFilesDir
            val file = File(dir, FILE_NAME)
            storeFile = file
            _snapshot.value = readFromDisk(file)
        }
    }

    internal fun initializeForTest(file: File) {
        synchronized(lock) {
            storeFile = file
            _snapshot.value = readFromDisk(file)
        }
    }

    fun update(transform: (CalendarLinkSnapshot) -> CalendarLinkSnapshot): CalendarLinkSnapshot {
        synchronized(lock) {
            val nextRaw = transform(_snapshot.value)
            val trimmedResolutions = nextRaw.resolutions
                .distinctBy { it.occurrenceKey }
                .sortedByDescending { it.resolvedAtMillis }
                .take(MAX_RESOLUTIONS)
            val next = nextRaw.copy(resolutions = trimmedResolutions)
            _snapshot.value = next
            storeFile?.let { writeToDisk(it, next) }
            return next
        }
    }

    fun setEnabled(enabled: Boolean): CalendarLinkSnapshot = update { it.copy(enabled = enabled) }

    fun setLiveReminderEnabled(enabled: Boolean): CalendarLinkSnapshot =
        update { it.copy(liveReminderEnabled = enabled) }

    fun setSelectedCalendarIds(ids: Set<Long>): CalendarLinkSnapshot =
        update { it.copy(selectedCalendarIds = ids) }

    fun upsertRule(rule: CalendarCashflowRule): CalendarLinkSnapshot = update { current ->
        val filtered = current.rules.filterNot { existing ->
            existing.ruleId == rule.ruleId ||
                (existing.calendarId == rule.calendarId &&
                    existing.eventId == rule.eventId &&
                    existing.scope == rule.scope &&
                    (existing.scope == CalendarLinkScope.RECURRING_SERIES ||
                        existing.anchorBeginMillis == rule.anchorBeginMillis))
        }
        current.copy(
            selectedCalendarIds = current.selectedCalendarIds + rule.calendarId,
            rules = filtered + rule,
        )
    }

    fun removeRule(ruleId: String): CalendarLinkSnapshot = update { current ->
        current.copy(rules = current.rules.filterNot { it.ruleId == ruleId })
    }

    fun markOccurrenceResolved(
        occurrenceKey: String,
        ruleId: String,
        status: OccurrenceResolutionStatus,
        transactionId: Long? = null,
        resolvedAtMillis: Long = System.currentTimeMillis(),
    ): CalendarLinkSnapshot = update { current ->
        val entry = CalendarOccurrenceResolution(
            occurrenceKey = occurrenceKey,
            ruleId = ruleId,
            status = status,
            transactionId = transactionId,
            resolvedAtMillis = resolvedAtMillis,
        )
        current.copy(resolutions = listOf(entry) + current.resolutions.filterNot { it.occurrenceKey == occurrenceKey })
    }

    fun clear() {
        synchronized(lock) {
            _snapshot.value = CalendarLinkSnapshot()
            storeFile?.let { file -> runCatching { file.delete() } }
        }
    }

    internal fun serialize(snapshot: CalendarLinkSnapshot): String {
        val root = JSONObject()
        root.put("schemaVersion", snapshot.schemaVersion)
        root.put("enabled", snapshot.enabled)
        root.put("liveReminderEnabled", snapshot.liveReminderEnabled)
        root.put("selectedCalendarIds", JSONArray(snapshot.selectedCalendarIds.toList()))
        val rulesArray = JSONArray()
        snapshot.rules.forEach { rule ->
            rulesArray.put(
                JSONObject()
                    .put("ruleId", rule.ruleId)
                    .put("calendarId", rule.calendarId)
                    .put("eventId", rule.eventId)
                    .put("scope", rule.scope.name)
                    .put("anchorBeginMillis", rule.anchorBeginMillis ?: JSONObject.NULL)
                    .put("anchorEndMillis", rule.anchorEndMillis ?: JSONObject.NULL)
                    .put("cachedTitle", rule.cachedTitle)
                    .put("type", rule.type.name)
                    .put("expectedAmount", rule.expectedAmount)
                    .put("currencyCode", rule.currencyCode)
                    .put("category", rule.category)
                    .put("accountId", rule.accountId ?: JSONObject.NULL)
                    .put("note", rule.note)
                    .put("createdAtMillis", rule.createdAtMillis)
            )
        }
        root.put("rules", rulesArray)
        val resArray = JSONArray()
        snapshot.resolutions.forEach { res ->
            resArray.put(
                JSONObject()
                    .put("occurrenceKey", res.occurrenceKey)
                    .put("ruleId", res.ruleId)
                    .put("status", res.status.name)
                    .put("transactionId", res.transactionId ?: JSONObject.NULL)
                    .put("resolvedAtMillis", res.resolvedAtMillis)
            )
        }
        root.put("resolutions", resArray)
        return root.toString()
    }

    internal fun deserialize(raw: String): CalendarLinkSnapshot {
        val root = JSONObject(raw)
        val ids = mutableSetOf<Long>()
        val idsArr = root.optJSONArray("selectedCalendarIds")
        if (idsArr != null) {
            for (i in 0 until idsArr.length()) {
                ids.add(idsArr.getLong(i))
            }
        }
        val rules = mutableListOf<CalendarCashflowRule>()
        val rulesArr = root.optJSONArray("rules")
        if (rulesArr != null) {
            for (i in 0 until rulesArr.length()) {
                val obj = rulesArr.optJSONObject(i) ?: continue
                runCatching {
                    val amount = obj.getDouble("expectedAmount")
                    if (!amount.isFinite() || amount <= 0.0) return@runCatching
                    rules.add(
                        CalendarCashflowRule(
                            ruleId = obj.getString("ruleId"),
                            calendarId = obj.getLong("calendarId"),
                            eventId = obj.getLong("eventId"),
                            scope = CalendarLinkScope.valueOf(obj.getString("scope")),
                            anchorBeginMillis = if (obj.isNull("anchorBeginMillis")) null else obj.getLong("anchorBeginMillis"),
                            anchorEndMillis = if (obj.isNull("anchorEndMillis")) null else obj.getLong("anchorEndMillis"),
                            cachedTitle = obj.optString("cachedTitle", ""),
                            type = CalendarCashflowType.valueOf(obj.getString("type")),
                            expectedAmount = amount,
                            currencyCode = obj.optString("currencyCode", "HKD"),
                            category = obj.optString("category", ""),
                            accountId = if (obj.isNull("accountId")) null else obj.getLong("accountId"),
                            note = obj.optString("note", ""),
                            createdAtMillis = obj.optLong("createdAtMillis", 0L),
                        )
                    )
                }
            }
        }
        val resolutions = mutableListOf<CalendarOccurrenceResolution>()
        val resArr = root.optJSONArray("resolutions")
        if (resArr != null) {
            for (i in 0 until resArr.length()) {
                val obj = resArr.optJSONObject(i) ?: continue
                runCatching {
                    resolutions.add(
                        CalendarOccurrenceResolution(
                            occurrenceKey = obj.getString("occurrenceKey"),
                            ruleId = obj.getString("ruleId"),
                            status = OccurrenceResolutionStatus.valueOf(obj.getString("status")),
                            transactionId = if (obj.isNull("transactionId")) null else obj.getLong("transactionId"),
                            resolvedAtMillis = obj.optLong("resolvedAtMillis", 0L),
                        )
                    )
                }
            }
        }
        return CalendarLinkSnapshot(
            schemaVersion = root.optInt("schemaVersion", 1),
            enabled = root.optBoolean("enabled", false),
            liveReminderEnabled = root.optBoolean("liveReminderEnabled", true),
            selectedCalendarIds = ids,
            rules = rules,
            resolutions = resolutions,
        )
    }

    private fun readFromDisk(file: File): CalendarLinkSnapshot = runCatching {
        if (!file.exists()) return CalendarLinkSnapshot()
        val bytes = AtomicFile(file).readFully()
        deserialize(String(bytes, Charsets.UTF_8))
    }.getOrDefault(CalendarLinkSnapshot())

    private fun writeToDisk(file: File, snapshot: CalendarLinkSnapshot) {
        runCatching {
            file.parentFile?.mkdirs()
            val atomic = AtomicFile(file)
            val stream = atomic.startWrite()
            try {
                stream.write(serialize(snapshot).toByteArray(Charsets.UTF_8))
                atomic.finishWrite(stream)
            } catch (e: Exception) {
                atomic.failWrite(stream)
                throw e
            }
        }
    }
}
