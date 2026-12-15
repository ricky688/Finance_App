package com.example.vibefinance.service

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * Coordinates the Morphe-style top-of-screen in-app notification overlay queue and explicit
 * extraction-theater replay requests.
 *
 * Only successfully parsed notifications (auto-LOGGED and PENDING) enter the queue; FILTERED alerts
 * are never queued. Background-captured notifications persist briefly so they display once when
 * the user next opens VibeFinance.
 */
object NotificationOverlayQueue {
    private const val PREFS_NAME = "notification_overlay_prefs"
    private const val ENABLED_KEY = "in_app_overlay_enabled"
    private const val QUEUE_KEY = "pending_overlay_queue"
    private const val SEEN_IDS_KEY = "presented_overlay_ids"
    private const val MAX_QUEUE_SIZE = 10
    private const val MAX_SEEN_IDS = 120
    private const val MAX_AGE_MS = 24L * 60L * 60L * 1000L

    @Volatile
    private var initialized = false

    private val _enabled = MutableStateFlow(true)
    val enabled: StateFlow<Boolean> = _enabled.asStateFlow()

    private val _queue = MutableStateFlow<List<NotificationOverlayEvent>>(emptyList())
    val queue: StateFlow<List<NotificationOverlayEvent>> = _queue.asStateFlow()

    private val _replayRequest = MutableStateFlow<NotificationOverlayEvent?>(null)
    val replayRequest: StateFlow<NotificationOverlayEvent?> = _replayRequest.asStateFlow()

    private var seenIds = mutableListOf<String>()

    @Synchronized
    fun initialize(context: Context) {
        if (initialized) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        _enabled.value = prefs.getBoolean(ENABLED_KEY, true)
        seenIds = decodeSeenIds(prefs.getString(SEEN_IDS_KEY, null))
        val cutoff = System.currentTimeMillis() - MAX_AGE_MS
        val loaded = decodeQueue(prefs.getString(QUEUE_KEY, null))
            .filter { it.receivedAt >= cutoff && it.id !in seenIds }
            .takeLast(MAX_QUEUE_SIZE)
        _queue.value = loaded
        initialized = true
    }

    @Synchronized
    fun setEnabled(context: Context, enabled: Boolean) {
        initialize(context)
        _enabled.value = enabled
        val appCtx = context.applicationContext
        appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(ENABLED_KEY, enabled)
            .apply()
        if (!enabled) {
            _queue.value = emptyList()
            persistState(appCtx)
        }
    }

    @Synchronized
    fun enqueuePending(context: Context, payment: PendingPayment, appLabel: String) {
        initialize(context)
        if (!_enabled.value) return
        if (payment.rawTitle.isBlank() && payment.rawText.isBlank()) return
        if (payment.id in seenIds) return

        val event = NotificationOverlayEvent(
            id = payment.id,
            packageName = payment.sourcePackage,
            appLabel = appLabel.ifBlank { payment.assetHint.ifBlank { "Notification" } },
            rawTitle = payment.rawTitle,
            rawText = payment.rawText,
            receivedAt = payment.detectedAt,
            amount = payment.amount,
            merchant = payment.merchant,
            assetHint = payment.assetHint,
            cardLast4 = payment.cardLast4,
            balanceRemaining = payment.balanceRemaining,
            transactionType = payment.transactionType,
            isTopUp = payment.isTopUp,
            isPending = true,
            paymentId = payment.id
        )
        upsertQueued(context.applicationContext, event)
    }

    @Synchronized
    fun enqueueOrUpgradeLogged(
        context: Context,
        payment: PendingPayment,
        appLabel: String,
        transactionId: Long?,
        resolvedAccountName: String?,
        resolvedCategory: String?
    ) {
        initialize(context)
        if (!_enabled.value) return
        if (payment.rawTitle.isBlank() && payment.rawText.isBlank()) return
        // If already seen as a standalone popup, do not re-popup when user accepts from dialog;
        // if still in queue or never seen yet (auto-logged immediately), push/upgrade it now.
        val currentlyQueued = _queue.value.any { it.id == payment.id }
        if (!currentlyQueued && payment.id in seenIds) return

        val event = NotificationOverlayEvent(
            id = payment.id,
            packageName = payment.sourcePackage,
            appLabel = appLabel.ifBlank { payment.assetHint.ifBlank { "Notification" } },
            rawTitle = payment.rawTitle,
            rawText = payment.rawText,
            receivedAt = payment.detectedAt,
            amount = payment.amount,
            merchant = payment.merchant,
            assetHint = payment.assetHint,
            cardLast4 = payment.cardLast4,
            balanceRemaining = payment.balanceRemaining,
            transactionType = payment.transactionType,
            isTopUp = payment.isTopUp,
            isPending = false,
            paymentId = payment.id,
            transactionId = transactionId,
            resolvedAccountName = resolvedAccountName,
            resolvedCategory = resolvedCategory
        )
        upsertQueued(context.applicationContext, event)
    }

    @Synchronized
    fun markPresentedAndPop(context: Context, eventId: String) {
        initialize(context)
        if (eventId !in seenIds) {
            seenIds.add(eventId)
            while (seenIds.size > MAX_SEEN_IDS) seenIds.removeAt(0)
        }
        _queue.value = _queue.value.filterNot { it.id == eventId }
        persistState(context.applicationContext)
    }

    @Synchronized
    fun removeByPaymentId(context: Context, paymentId: String) {
        initialize(context)
        if (paymentId !in seenIds) {
            seenIds.add(paymentId)
            while (seenIds.size > MAX_SEEN_IDS) seenIds.removeAt(0)
        }
        _queue.value = _queue.value.filterNot { it.id == paymentId || it.paymentId == paymentId }
        persistState(context.applicationContext)
    }

    fun requestReplay(event: NotificationOverlayEvent) {
        _replayRequest.value = event.copy(isReplay = true)
    }

    @Synchronized
    fun enqueueDemo(context: Context, demoEvent: NotificationOverlayEvent) {
        initialize(context)
        val normalized = demoEvent.copy(isDemo = true)
        _queue.value = listOf(normalized) + _queue.value.filterNot { it.id == normalized.id }
    }

    fun clearReplayRequest() {
        _replayRequest.value = null
    }

    fun resolveAppDisplayName(context: Context, packageName: String, fallback: String = ""): String {
        if (packageName.isBlank()) return fallback.ifBlank { "Notification" }
        return runCatching {
            val pm = context.packageManager
            val ai = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(ai).toString().takeIf { it.isNotBlank() }
        }.getOrNull() ?: fallback.ifBlank { packageName }
    }

    @Synchronized
    internal fun resetForTest(context: Context) {
        initialized = false
        _enabled.value = true
        _queue.value = emptyList()
        _replayRequest.value = null
        seenIds.clear()
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().clear().apply()
    }

    private fun upsertQueued(appCtx: Context, event: NotificationOverlayEvent) {
        val updated = _queue.value.toMutableList()
        val idx = updated.indexOfFirst { it.id == event.id }
        if (idx >= 0) {
            updated[idx] = event
        } else {
            updated.add(event)
            while (updated.size > MAX_QUEUE_SIZE) updated.removeAt(0)
        }
        _queue.value = updated
        persistState(appCtx)
    }

    private fun persistState(appCtx: Context) {
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(QUEUE_KEY, encodeQueue(_queue.value))
            .putString(SEEN_IDS_KEY, JSONArray(seenIds).toString())
            .apply()
    }

    private fun decodeSeenIds(raw: String?): MutableList<String> {
        if (raw.isNullOrBlank()) return mutableListOf()
        return runCatching {
            val arr = JSONArray(raw)
            MutableList(arr.length()) { i -> arr.optString(i) }.filter { it.isNotBlank() }.toMutableList()
        }.getOrElse { mutableListOf() }
    }

    private fun encodeQueue(items: List<NotificationOverlayEvent>): String {
        val arr = JSONArray()
        for (item in items) {
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("packageName", item.packageName)
                    put("appLabel", item.appLabel)
                    put("rawTitle", item.rawTitle)
                    put("rawText", item.rawText)
                    put("receivedAt", item.receivedAt)
                    put("amount", item.amount)
                    put("merchant", item.merchant)
                    put("assetHint", item.assetHint)
                    put("cardLast4", item.cardLast4 ?: JSONObject.NULL)
                    put("balanceRemaining", item.balanceRemaining ?: JSONObject.NULL)
                    put("transactionType", item.transactionType)
                    put("isTopUp", item.isTopUp)
                    put("isPending", item.isPending)
                    put("paymentId", item.paymentId ?: JSONObject.NULL)
                    put("transactionId", item.transactionId ?: JSONObject.NULL)
                    put("resolvedAccountName", item.resolvedAccountName ?: JSONObject.NULL)
                    put("resolvedCategory", item.resolvedCategory ?: JSONObject.NULL)
                }
            )
        }
        return arr.toString()
    }

    private fun decodeQueue(raw: String?): List<NotificationOverlayEvent> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id")
                    if (id.isBlank()) continue
                    add(
                        NotificationOverlayEvent(
                            id = id,
                            packageName = obj.optString("packageName"),
                            appLabel = obj.optString("appLabel"),
                            rawTitle = obj.optString("rawTitle"),
                            rawText = obj.optString("rawText"),
                            receivedAt = obj.optLong("receivedAt", 0L),
                            amount = obj.optDouble("amount", 0.0),
                            merchant = obj.optString("merchant"),
                            assetHint = obj.optString("assetHint"),
                            cardLast4 = obj.optString("cardLast4").takeIf { it.isNotBlank() && !obj.isNull("cardLast4") },
                            balanceRemaining = if (obj.isNull("balanceRemaining")) null else obj.optDouble("balanceRemaining"),
                            transactionType = obj.optString("transactionType", "EXPENSE"),
                            isTopUp = obj.optBoolean("isTopUp", false),
                            isPending = obj.optBoolean("isPending", false),
                            paymentId = obj.optString("paymentId").takeIf { it.isNotBlank() && !obj.isNull("paymentId") },
                            transactionId = if (obj.isNull("transactionId")) null else obj.optLong("transactionId"),
                            resolvedAccountName = obj.optString("resolvedAccountName").takeIf { it.isNotBlank() && !obj.isNull("resolvedAccountName") },
                            resolvedCategory = obj.optString("resolvedCategory").takeIf { it.isNotBlank() && !obj.isNull("resolvedCategory") }
                        )
                    )
                }
            }
        }.getOrElse { emptyList() }
    }
}
