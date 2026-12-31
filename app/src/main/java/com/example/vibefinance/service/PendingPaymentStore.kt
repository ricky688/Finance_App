package com.example.vibefinance.service

import android.content.Context
import com.example.vibefinance.data.InMemoryDatabase
import com.example.vibefinance.data.entity.AccountEntity
import com.example.vibefinance.data.entity.AccountType
import com.example.vibefinance.data.entity.TransactionEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.util.Locale

/** A payment alert waiting for the user to choose one of their real accounts. */
data class PendingPayment(
    val id: String,
    val fingerprint: String,
    val sourcePackage: String,
    val assetHint: String,
    val merchant: String,
    val amount: Double,
    val detectedAt: Long,
    val cardLast4: String? = null,
    val balanceRemaining: Double? = null,
    val isTopUp: Boolean = false,
    val rawTitle: String = "",
    val rawText: String = "",
    val transactionType: String = "EXPENSE",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val locationName: String? = null,
    val startLatitude: Double? = null,
    val startLongitude: Double? = null,
    val startLocationName: String? = null
)

/** Recent handled (logged or ignored) expenses to deduplicate companion wallet/bank notifications. */
data class HandledExpenseRecord(
    val paymentId: String,
    val fingerprint: String,
    val sourcePackage: String,
    val assetHint: String,
    val merchant: String,
    val amount: Double,
    val timestamp: Long,
    val cardLast4: String? = null,
    val wasIgnored: Boolean = false
)

/**
 * A separate durable inbox keeps a notification from changing balances until its account is known.
 * Remembered choices are scoped to the posting app AND the card/wallet hint, so one bank app can
 * safely report payments from several cards.
 */
object PendingPaymentStore {
    private const val PREFS_NAME = "pending_payment_choices"
    private const val PENDING_KEY = "pending"
    private const val REMEMBERED_KEY = "remembered_accounts"
    private const val SEEN_KEY = "seen_alerts"
    private const val HANDLED_EXPENSES_KEY = "recent_handled_expenses"
    private const val SEEN_RETENTION_MS = 7L * 24 * 60 * 60 * 1000
    private const val SAME_ALERT_WINDOW_MS = 15L * 60 * 1000
    private const val MAX_SEEN = 500

    private val _pending = MutableStateFlow<List<PendingPayment>>(emptyList())
    val pending = _pending.asStateFlow()

    private var initialized = false
    private var remembered = mutableMapOf<String, Long>()
    private var seen = linkedMapOf<String, Long>()
    private var recentHandledExpenses = mutableListOf<HandledExpenseRecord>()

    @Synchronized
    fun initialize(context: Context) {
        if (initialized) return
        val prefs = com.example.vibefinance.util.CoordinatedPreferences.get(context.applicationContext, PREFS_NAME)
        _pending.value = runCatching {
            val array = JSONArray(prefs.getString(PENDING_KEY, "[]"))
            (0 until array.length()).mapNotNull { index ->
                val item = array.optJSONObject(index) ?: return@mapNotNull null
                val amount = item.optDouble("amount", 0.0)
                val id = item.optString("id")
                if (id.isBlank() || !amount.isFinite() || amount <= 0.0) return@mapNotNull null
                val rawTitle = item.optString("rawTitle", "")
                val rawText = item.optString("rawText", "")
                val rawMerchant = item.optString("merchant")
                val rawTxType = item.optString("transactionType", "EXPENSE")
                val isDirectDebitTransfer = rawTitle.contains("直接付款") || rawText.contains("直接付款") ||
                    rawTitle.contains("直接扣款") || rawText.contains("直接扣款")
                val repairedMerchant = if (isDirectDebitTransfer && rawMerchant.endsWith("直接")) {
                    rawMerchant.removeSuffix("直接").trim()
                } else rawMerchant
                val repairedTxType = if (isDirectDebitTransfer && rawTxType == "EXPENSE") {
                    "TRANSFER"
                } else rawTxType
                PendingPayment(
                    id = id,
                    fingerprint = item.optString("fingerprint", id),
                    sourcePackage = item.optString("sourcePackage"),
                    assetHint = item.optString("assetHint"),
                    merchant = repairedMerchant,
                    amount = amount,
                    detectedAt = item.optLong("detectedAt", System.currentTimeMillis()),
                    cardLast4 = if (item.has("cardLast4") && !item.isNull("cardLast4")) item.getString("cardLast4") else null,
                    balanceRemaining = if (item.has("balanceRemaining") && !item.isNull("balanceRemaining")) item.getDouble("balanceRemaining") else null,
                    isTopUp = item.optBoolean("isTopUp", false),
                    rawTitle = rawTitle,
                    rawText = rawText,
                    transactionType = repairedTxType,
                    latitude = if (item.has("latitude") && !item.isNull("latitude")) item.getDouble("latitude") else null,
                    longitude = if (item.has("longitude") && !item.isNull("longitude")) item.getDouble("longitude") else null,
                    locationName = if (item.has("locationName") && !item.isNull("locationName")) item.getString("locationName") else null,
                    startLatitude = if (item.has("startLatitude") && !item.isNull("startLatitude")) item.getDouble("startLatitude") else null,
                    startLongitude = if (item.has("startLongitude") && !item.isNull("startLongitude")) item.getDouble("startLongitude") else null,
                    startLocationName = if (item.has("startLocationName") && !item.isNull("startLocationName")) item.getString("startLocationName") else null
                )
            }
        }.getOrDefault(emptyList())
        remembered = runCatching {
            val json = JSONObject(prefs.getString(REMEMBERED_KEY, "{}") ?: "{}")
            json.keys().asSequence().mapNotNull { key ->
                json.optLong(key, 0L).takeIf { it > 0L }?.let { key to it }
            }.toMap().toMutableMap()
        }.getOrDefault(mutableMapOf())
        seen = runCatching {
            val json = JSONObject(prefs.getString(SEEN_KEY, "{}") ?: "{}")
            json.keys().asSequence().map { key -> key to json.optLong(key) }.toMap().toMap(linkedMapOf())
        }.getOrDefault(linkedMapOf())
        recentHandledExpenses = runCatching {
            val array = JSONArray(prefs.getString(HANDLED_EXPENSES_KEY, "[]"))
            (0 until array.length()).mapNotNull { index ->
                val obj = array.optJSONObject(index) ?: return@mapNotNull null
                val amount = obj.optDouble("amount", 0.0)
                val paymentId = obj.optString("paymentId", "")
                if (paymentId.isBlank() || !amount.isFinite() || amount <= 0.0) return@mapNotNull null
                HandledExpenseRecord(
                    paymentId = paymentId,
                    fingerprint = obj.optString("fingerprint", paymentId),
                    sourcePackage = obj.optString("sourcePackage", ""),
                    assetHint = obj.optString("assetHint", ""),
                    merchant = obj.optString("merchant", ""),
                    amount = amount,
                    timestamp = obj.optLong("timestamp", 0L),
                    cardLast4 = if (obj.has("cardLast4") && !obj.isNull("cardLast4")) obj.getString("cardLast4") else null,
                    wasIgnored = obj.optBoolean("wasIgnored", false)
                )
            }.toMutableList()
        }.getOrDefault(mutableListOf())
        val cutoff = System.currentTimeMillis() - 120_000L
        recentHandledExpenses.removeAll { it.timestamp < cutoff }
        trimSeen()
        initialized = true
    }

    @Synchronized
    fun enqueue(
        context: Context,
        sourcePackage: String,
        assetHint: String,
        merchant: String,
        amount: Double,
        detectedAt: Long,
        notificationKey: String = "",
        cardLast4: String? = null,
        balanceRemaining: Double? = null,
        isTopUp: Boolean = false,
        rawTitle: String = "",
        rawText: String = "",
        transactionType: String = "EXPENSE",
        latitude: Double? = null,
        longitude: Double? = null,
        locationName: String? = null,
        startLatitude: Double? = null,
        startLongitude: Double? = null,
        startLocationName: String? = null
    ): PendingPayment? {
        initialize(context)
        if (!amount.isFinite() || amount <= 0.0 || sourcePackage.isBlank()) return null
        // A notification update keeps its Android key; time bucketing that key can log it twice.
        // Without a key, use a short bucket so unrelated later purchases can still be recorded.
        val rawIdentity = if (notificationKey.isNotBlank()) {
            // Notification text can gain a merchant or card hint when the same Android alert updates.
            "$sourcePackage|$notificationKey|$amount"
        } else {
            "$sourcePackage|$assetHint|$merchant|$amount|${detectedAt / 120_000L}"
        }
        val fingerprint = MessageDigest.getInstance("SHA-256")
            .digest(rawIdentity.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        if (_pending.value.any {
                it.fingerprint == fingerprint &&
                    kotlin.math.abs(it.detectedAt - detectedAt) <= SAME_ALERT_WINDOW_MS
            }
        ) return null
        if (seen[fingerprint]?.let { System.currentTimeMillis() - it <= SAME_ALERT_WINDOW_MS } == true) {
            return null
        }

        val isOctopusTopUpTx = isTopUp ||
            ((isOctopusHint(assetHint) || isOctopusHint(merchant) || isOctopusHint(rawTitle) || isOctopusHint(rawText)) && transactionType == "TRANSFER") ||
            merchant.contains("OCL*", ignoreCase = true) || merchant.contains("OCTOPUS", ignoreCase = true)
        val isOutgoingBankTransferTx = !isOctopusTopUpTx && (
            transactionType == "TRANSFER" ||
                rawTitle.contains("直接付款") || rawText.contains("直接付款") ||
                rawTitle.contains("轉賬") || rawText.contains("轉賬") ||
                rawTitle.contains("轉帳") || rawText.contains("轉帳")
            )

        if (isOctopusTopUpTx) {
            // 1. Deduplicate concurrent top-up notifications (e.g. Bank app + Samsung Wallet) within 90s
            val duplicateIndex = _pending.value.indexOfFirst {
                (it.isTopUp || (it.transactionType == "TRANSFER" && (isOctopusHint(it.assetHint) || isOctopusHint(it.merchant))) || it.merchant.contains("OCL*", ignoreCase = true) || it.merchant.contains("OCTOPUS", ignoreCase = true)) &&
                    kotlin.math.abs(it.amount - amount) < 0.01 &&
                    kotlin.math.abs(it.detectedAt - detectedAt) <= 90_000L
            }
            if (duplicateIndex >= 0) {
                val existing = _pending.value[duplicateIndex]
                val shouldEnrichCard = existing.cardLast4.isNullOrBlank() && !cardLast4.isNullOrBlank()
                val shouldEnrichAsset = (existing.assetHint.isBlank() || existing.assetHint == "八達通" || isGenericHint(existing.assetHint)) &&
                    (assetHint.isNotBlank() && assetHint != "八達通")
                if (shouldEnrichCard || shouldEnrichAsset) {
                    val enriched = existing.copy(
                        cardLast4 = if (!cardLast4.isNullOrBlank()) cardLast4 else existing.cardLast4,
                        assetHint = if (shouldEnrichAsset) assetHint else existing.assetHint,
                        rawTitle = if (rawTitle.isNotBlank()) rawTitle else existing.rawTitle,
                        rawText = if (rawText.isNotBlank()) rawText else existing.rawText
                    )
                    val updatedList = _pending.value.toMutableList()
                    updatedList[duplicateIndex] = enriched
                    _pending.value = updatedList
                    persist(context)
                }
                return null
            }

            // 2. Correlate with a concurrent outgoing bank transfer (e.g. Mox FPS eDDA "直接付款成功") within 90s:
            // merge the bank's assetHint & sourcePackage into this Octopus top-up and replace the pending transfer!
            val bankTransferIndex = _pending.value.indexOfFirst {
                !it.isTopUp &&
                    (it.transactionType == "TRANSFER" || it.rawTitle.contains("直接付款") || it.rawText.contains("直接付款")) &&
                    !isOctopusHint(it.assetHint) &&
                    kotlin.math.abs(it.amount - amount) < 0.01 &&
                    kotlin.math.abs(it.detectedAt - detectedAt) <= 90_000L
            }
            if (bankTransferIndex >= 0) {
                val bankTransfer = _pending.value[bankTransferIndex]
                PaymentLoggingNotification.cancel(context, bankTransfer.id)
                markSeen(bankTransfer)
                val mergedAssetHint = if (assetHint.isBlank() || assetHint == "八達通" || isOctopusHint(assetHint)) {
                    bankTransfer.assetHint.ifBlank { assetHint }
                } else assetHint
                val mergedSourcePackage = if (sourcePackage.contains("octopus", ignoreCase = true) && bankTransfer.sourcePackage.isNotBlank()) {
                    bankTransfer.sourcePackage
                } else sourcePackage
                val id = MessageDigest.getInstance("SHA-256")
                    .digest("$fingerprint|$detectedAt".toByteArray(Charsets.UTF_8))
                    .joinToString("") { "%02x".format(it) }
                val mergedPayment = PendingPayment(
                    id = id,
                    fingerprint = fingerprint,
                    sourcePackage = mergedSourcePackage,
                    assetHint = mergedAssetHint,
                    merchant = merchant,
                    amount = amount,
                    detectedAt = detectedAt,
                    cardLast4 = bankTransfer.cardLast4 ?: cardLast4,
                    balanceRemaining = balanceRemaining,
                    isTopUp = true,
                    rawTitle = rawTitle,
                    rawText = rawText,
                    transactionType = "TRANSFER"
                )
                val updatedList = _pending.value.toMutableList()
                updatedList.removeAt(bankTransferIndex)
                updatedList.add(mergedPayment)
                _pending.value = updatedList
                persist(context)
                return mergedPayment
            }

            // 3. If the user already confirmed the bank transfer notification within 90s (logged as a 1-legged Transfer),
            // atomically upgrade that transaction into a 2-legged Top-up to the Octopus account instead of dropping or double-deducting.
            val recentUnlinkedTransfer = InMemoryDatabase.transactions.value.firstOrNull {
                it.groupId?.startsWith("notification:") == true &&
                    it.category == "Transfer" &&
                    it.toAccountId == null &&
                    it.amount > 0.0 &&
                    kotlin.math.abs(it.amount - amount) < 0.01 &&
                    kotlin.math.abs(it.timestamp - detectedAt) <= 90_000L
            }
            if (recentUnlinkedTransfer != null) {
                val destinationOctopus = InMemoryDatabase.accounts.value.firstOrNull {
                    it.id != recentUnlinkedTransfer.accountId && isOctopusAccount(it)
                }
                if (destinationOctopus != null) {
                    InMemoryDatabase.upgradeNotificationTransferToTopUp(
                        transactionId = recentUnlinkedTransfer.id,
                        destinationOctopusId = destinationOctopus.id,
                        description = merchant
                    )
                    seen[fingerprint] = System.currentTimeMillis()
                    trimSeen()
                    persist(context)
                    return null
                }
            }

            val duplicateInTransactions = InMemoryDatabase.transactions.value.any {
                (it.category == "Top-up" || it.toAccountId != null || it.description.contains("OCL*", ignoreCase = true) || it.description.contains("OCTOPUS", ignoreCase = true)) &&
                    kotlin.math.abs(kotlin.math.abs(it.amount) - amount) < 0.01 &&
                    kotlin.math.abs(it.timestamp - detectedAt) <= 90_000L
            }
            if (duplicateInTransactions) {
                return null
            }
        } else if (isOutgoingBankTransferTx) {
            // If an Octopus top-up of the same amount was already logged within 90s, drop the companion bank transfer alert
            val alreadyLoggedTopUp = InMemoryDatabase.transactions.value.any {
                (it.category == "Top-up" || (it.toAccountId != null && InMemoryDatabase.accounts.value.any { acc -> acc.id == it.toAccountId && isOctopusAccount(acc) })) &&
                    kotlin.math.abs(kotlin.math.abs(it.amount) - amount) < 0.01 &&
                    kotlin.math.abs(it.timestamp - detectedAt) <= 90_000L
            }
            if (alreadyLoggedTopUp) {
                seen[fingerprint] = System.currentTimeMillis()
                trimSeen()
                persist(context)
                return null
            }

            // If an Octopus top-up of the same amount is currently pending (waiting for bank hint), enrich it and return it for auto-logging!
            val pendingTopUpIndex = _pending.value.indexOfFirst {
                it.isTopUp &&
                    kotlin.math.abs(it.amount - amount) < 0.01 &&
                    kotlin.math.abs(it.detectedAt - detectedAt) <= 90_000L
            }
            if (pendingTopUpIndex >= 0) {
                val existingTopUp = _pending.value[pendingTopUpIndex]
                val enrichedTopUp = existingTopUp.copy(
                    sourcePackage = if (existingTopUp.sourcePackage.contains("octopus", ignoreCase = true)) sourcePackage else existingTopUp.sourcePackage,
                    assetHint = if (existingTopUp.assetHint.isBlank() || existingTopUp.assetHint == "八達通" || isOctopusHint(existingTopUp.assetHint)) assetHint else existingTopUp.assetHint,
                    cardLast4 = cardLast4 ?: existingTopUp.cardLast4
                )
                val updatedList = _pending.value.toMutableList()
                updatedList[pendingTopUpIndex] = enrichedTopUp
                _pending.value = updatedList
                seen[fingerprint] = System.currentTimeMillis()
                trimSeen()
                persist(context)
                return enrichedTopUp
            }
        } else {
            // Deduplicate concurrent digital wallet and bank card expense notifications
            val now = System.currentTimeMillis()
            val cutoff = now - 120_000L
            recentHandledExpenses.removeAll { it.timestamp < cutoff }

            // 1. Check recently handled (accepted or ignored) companion expenses
            val handledCompanion = recentHandledExpenses.firstOrNull {
                areCompanionExpenseAlerts(
                    pkg1 = it.sourcePackage, hint1 = it.assetHint, title1 = "", merchant1 = it.merchant,
                    amount1 = it.amount, time1 = it.timestamp, card1 = it.cardLast4,
                    pkg2 = sourcePackage, hint2 = assetHint, title2 = rawTitle, merchant2 = merchant,
                    amount2 = amount, time2 = detectedAt, card2 = cardLast4
                )
            }
            if (handledCompanion != null) {
                if (handledCompanion.wasIgnored) {
                    seen[fingerprint] = now
                    trimSeen()
                    persist(context)
                    return null
                }
                if (isGenericMerchant(handledCompanion.merchant) && !isGenericMerchant(merchant)) {
                    val loggedTx = InMemoryDatabase.transactions.value.firstOrNull {
                        it.groupId == "notification:${handledCompanion.paymentId}" ||
                            (it.category != "Top-up" && it.category != "Transfer" &&
                             kotlin.math.abs(kotlin.math.abs(it.amount) - amount) < 0.01 &&
                             kotlin.math.abs(it.timestamp - detectedAt) <= 90_000L)
                    }
                    if (loggedTx != null) {
                        InMemoryDatabase.updateTransaction(loggedTx.copy(description = merchant))
                    }
                }
                seen[fingerprint] = now
                trimSeen()
                persist(context)
                return null
            }

            // 2. Check if a companion transaction is already logged in InMemoryDatabase
            val loggedCompanion = InMemoryDatabase.transactions.value.firstOrNull { tx ->
                tx.category != "Top-up" && tx.category != "Transfer" &&
                    kotlin.math.abs(kotlin.math.abs(tx.amount) - amount) < 0.01 &&
                    kotlin.math.abs(tx.timestamp - detectedAt) <= 90_000L &&
                    areCompanionExpenseAlerts(
                        pkg1 = "", hint1 = "", title1 = "", merchant1 = tx.description,
                        amount1 = kotlin.math.abs(tx.amount), time1 = tx.timestamp, card1 = null,
                        pkg2 = sourcePackage, hint2 = assetHint, title2 = rawTitle, merchant2 = merchant,
                        amount2 = amount, time2 = detectedAt, card2 = cardLast4
                    )
            }
            if (loggedCompanion != null) {
                if (isGenericMerchant(loggedCompanion.description) && !isGenericMerchant(merchant)) {
                    InMemoryDatabase.updateTransaction(loggedCompanion.copy(description = merchant))
                }
                seen[fingerprint] = now
                trimSeen()
                persist(context)
                return null
            }

            // 3. Check if a companion alert is currently pending in _pending.value
            val pendingIndex = _pending.value.indexOfFirst {
                !it.isTopUp && it.transactionType != "TRANSFER" &&
                    areCompanionExpenseAlerts(
                        pkg1 = it.sourcePackage, hint1 = it.assetHint, title1 = it.rawTitle, merchant1 = it.merchant,
                        amount1 = it.amount, time1 = it.detectedAt, card1 = it.cardLast4,
                        pkg2 = sourcePackage, hint2 = assetHint, title2 = rawTitle, merchant2 = merchant,
                        amount2 = amount, time2 = detectedAt, card2 = cardLast4
                    )
            }
            if (pendingIndex >= 0) {
                val existing = _pending.value[pendingIndex]
                PaymentLoggingNotification.cancel(context, existing.id)
                markSeen(existing)
                seen[fingerprint] = now
                trimSeen()

                val existingIsWallet = isDigitalWallet(existing.sourcePackage, existing.assetHint, existing.rawTitle)
                val newIsWallet = isDigitalWallet(sourcePackage, assetHint, rawTitle)

                val mergedPkg = when {
                    !newIsWallet && existingIsWallet -> sourcePackage
                    !existingIsWallet && newIsWallet -> existing.sourcePackage
                    sourcePackage.isNotBlank() -> sourcePackage
                    else -> existing.sourcePackage
                }

                val mergedHint = when {
                    isGenericHint(existing.assetHint) && !isGenericHint(assetHint) -> assetHint
                    !isGenericHint(existing.assetHint) && isGenericHint(assetHint) -> existing.assetHint
                    assetHint.isNotBlank() -> assetHint
                    else -> existing.assetHint
                }

                val mergedMerchant = when {
                    isGenericMerchant(existing.merchant) && !isGenericMerchant(merchant) -> merchant
                    !isGenericMerchant(existing.merchant) && isGenericMerchant(merchant) -> existing.merchant
                    merchant.isNotBlank() -> merchant
                    else -> existing.merchant
                }

                val mergedCard = cardLast4 ?: existing.cardLast4

                val mergedPayment = existing.copy(
                    sourcePackage = mergedPkg,
                    assetHint = mergedHint,
                    merchant = mergedMerchant,
                    cardLast4 = mergedCard,
                    balanceRemaining = balanceRemaining ?: existing.balanceRemaining,
                    rawTitle = if (rawTitle.isNotBlank()) rawTitle else existing.rawTitle,
                    rawText = if (rawText.isNotBlank()) rawText else existing.rawText,
                    latitude = latitude ?: existing.latitude,
                    longitude = longitude ?: existing.longitude,
                    locationName = locationName ?: existing.locationName,
                    startLatitude = startLatitude ?: existing.startLatitude,
                    startLongitude = startLongitude ?: existing.startLongitude,
                    startLocationName = startLocationName ?: existing.startLocationName
                )

                val updatedList = _pending.value.toMutableList()
                updatedList[pendingIndex] = mergedPayment
                _pending.value = updatedList
                persist(context)
                return mergedPayment
            }
        }
        val id = MessageDigest.getInstance("SHA-256")
            .digest("$fingerprint|$detectedAt".toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        val payment = PendingPayment(
            id = id,
            fingerprint = fingerprint,
            sourcePackage = sourcePackage,
            assetHint = assetHint,
            merchant = merchant,
            amount = amount,
            detectedAt = detectedAt,
            cardLast4 = cardLast4,
            balanceRemaining = balanceRemaining,
            isTopUp = isTopUp,
            rawTitle = rawTitle,
            rawText = rawText,
            transactionType = transactionType,
            latitude = latitude,
            longitude = longitude,
            locationName = locationName,
            startLatitude = startLatitude,
            startLongitude = startLongitude,
            startLocationName = startLocationName
        )
        _pending.value = _pending.value + payment
        persist(context)
        return payment
    }

    @Synchronized
    fun isBocGoHint(hint: String): Boolean {
        val h = hint.lowercase(Locale.ROOT)
        if (h.contains('…') || h.contains("...")) return false
        val hasBoc = h.contains("boc") || h.contains("中銀") || h.contains("bank of china")
        val hasGo = h.contains("go") || h.contains("大灣區")
        val hasUnionPay = h.contains("unionpay") || h.contains("union pay") || h.contains("銀聯")
        return (hasBoc && (hasGo || hasUnionPay)) || (hasGo && hasUnionPay)
    }

    fun isBocGoAccount(accountName: String): Boolean {
        val a = accountName.lowercase(Locale.ROOT)
        val hasBoc = a.contains("boc") || a.contains("中銀") || a.contains("bank of china")
        val hasGo = a.contains("go") || a.contains("大灣區")
        return (hasBoc && hasGo) || a == "boc go" || a == "中銀 go" || a.startsWith("boc go ") || a.startsWith("中銀 go ")
    }

    fun isBocUnionPayAccount(accountName: String): Boolean {
        val a = accountName.lowercase(Locale.ROOT)
        val hasBoc = a.contains("boc") || a.contains("中銀") || a.contains("bank of china")
        val hasUnionPay = a.contains("unionpay") || a.contains("union pay") || a.contains("銀聯")
        return hasBoc && hasUnionPay
    }

    fun isBocAccount(accountName: String): Boolean {
        val a = accountName.lowercase(Locale.ROOT)
        return a.contains("boc") || a.contains("中銀") || a.contains("bank of china")
    }

    fun findBocGoMatch(accounts: List<AccountEntity>): AccountEntity? {
        // 1. Direct BOC Go account (e.g. "BOC Go", "BOC Go Card", "中銀 Go", "中銀 Go 卡")
        accounts.firstOrNull { isBocGoAccount(it.name) }?.let { return it }
        // 2. BOC UnionPay account (e.g. "BOC UnionPay", "中銀銀聯")
        accounts.firstOrNull { isBocUnionPayAccount(it.name) }?.let { return it }
        // 3. BOC Credit Card account (e.g. "BOC Credit Card", "中銀信用卡")
        accounts.firstOrNull { it.type == AccountType.CC && isBocAccount(it.name) }?.let { return it }
        // 4. Any BOC account
        accounts.firstOrNull { isBocAccount(it.name) }?.let { return it }
        return null
    }

    fun isOctopusHint(hint: String): Boolean {
        val h = hint.lowercase(Locale.ROOT)
        return h.contains("octopus") || h.contains("八達通") || h.contains("八逹通")
    }

    fun isBankTransferTopUp(payment: PendingPayment): Boolean {
        val combined = "${payment.rawTitle} ${payment.rawText} ${payment.merchant}".lowercase(Locale.ROOT)
        return payment.isTopUp && (
            combined.contains("由銀行戶口轉賬") || combined.contains("由銀行戶口轉帳") ||
            combined.contains("銀行戶口轉賬") || combined.contains("銀行戶口轉帳") ||
            combined.contains("銀行轉賬") || combined.contains("銀行轉帳") ||
            combined.contains("from bank account") || combined.contains("bank account transfer")
        )
    }

    fun isOctopusPayment(payment: PendingPayment): Boolean {
        val hint = payment.assetHint.lowercase(Locale.ROOT)
        val pkg = payment.sourcePackage.lowercase(Locale.ROOT)
        val merch = payment.merchant.lowercase(Locale.ROOT)
        return isOctopusHint(hint) ||
            pkg.contains("octopus") ||
            merch.contains("octopus") ||
            merch.contains("八達通") ||
            merch.contains("八逹通") ||
            merch.startsWith("ocl*")
    }

    fun isOctopusAccount(account: AccountEntity): Boolean {
        val name = account.name.lowercase(Locale.ROOT)
        val nick = account.nickname?.lowercase(Locale.ROOT).orEmpty()
        return isOctopusHint(name) || isOctopusHint(nick) ||
            name in setOf("octopus", "smart octopus", "android octopus", "android版八達通", "手機八達通", "八達通", "八逹通")
    }

    fun addNotificationAlias(account: AccountEntity, newAlias: String): AccountEntity {
        val existing = account.getNotificationAliasList().toMutableList()
        val trimmed = newAlias.trim()
        if (trimmed.isNotBlank() && existing.none { it.equals(trimmed, ignoreCase = true) }) {
            existing.add(trimmed)
            return account.copy(notificationAliases = existing.joinToString(", "))
        }
        return account
    }

    fun findMatchingAccount(payment: PendingPayment, accounts: List<AccountEntity>): AccountEntity? {
        if (accounts.isEmpty()) return null

        val isTopUp = payment.isTopUp || (payment.transactionType == "TRANSFER" && isOctopusPayment(payment))
        val nonOctopus = if (isTopUp) accounts.filter { !isOctopusAccount(it) } else emptyList()
        val hasNonOctopusFunding = isTopUp && nonOctopus.isNotEmpty()
        val searchPool = if (hasNonOctopusFunding) nonOctopus else accounts

        // 0. User's designated Octopus account (if payment is from Octopus)
        if (isOctopusPayment(payment) && !isTopUp) {
            try {
                val designatedId = com.example.vibefinance.transit.MtrTransitSettings.getOctopusAccountId(
                    com.example.vibefinance.VibeFinanceApplication.appContext
                )
                if (designatedId != null) {
                    val designatedAcc = accounts.firstOrNull { it.id.toString() == designatedId }
                    if (designatedAcc != null) return designatedAcc
                }
            } catch (e: Exception) {
                android.util.Log.w("PendingPaymentStore", "Failed to resolve designated account", e)
            }
        }

        // 0. User's explicit notification aliases / IDs (HIGHEST PRIORITY)
        for (acc in searchPool) {
            val aliases = acc.getNotificationAliasList()
            if (aliases.isEmpty()) continue
            for (alias in aliases) {
                val a = alias.lowercase(Locale.ROOT)
                // Match card last 4 digits
                if (!payment.cardLast4.isNullOrBlank() && (a == payment.cardLast4 || a == "•••• ${payment.cardLast4}")) {
                    return acc
                }
                // Match asset hint
                val hint = payment.assetHint.trim().lowercase(Locale.ROOT)
                if (hint.isNotBlank()) {
                    if (hint == a || (a.length >= 2 && hint.contains(a)) || (hint.length >= 3 && a.contains(hint))) {
                        return acc
                    }
                }
                // Match merchant if merchant contains alias
                val merch = payment.merchant.trim().lowercase(Locale.ROOT)
                if (merch.isNotBlank() && a.length >= 3 && (merch.contains(a) || a.contains(merch))) {
                    return acc
                }
            }
        }

        // 1. Direct card last 4 match
        if (!payment.cardLast4.isNullOrBlank()) {
            val last4 = payment.cardLast4
            searchPool.firstOrNull { it.cardLast4 == last4 }?.let { return it }
            searchPool.firstOrNull { it.name.contains(last4) || it.nickname?.contains(last4) == true }?.let { return it }
        }

        // 2. Octopus matching: for spending, or if user ONLY has Octopus accounts
        if ((!isTopUp || !hasNonOctopusFunding) && isOctopusPayment(payment)) {
            // First: if payment has cardLast4, check if any Octopus account matches that cardLast4
            if (!payment.cardLast4.isNullOrBlank()) {
                searchPool.firstOrNull { isOctopusAccount(it) && it.cardLast4 == payment.cardLast4 }?.let { return it }
            }
            // Second: exact name/nickname match (e.g. user set custom card name as "octopus", "八達通", "Smart Octopus")
            searchPool.firstOrNull {
                val n = it.name.trim().lowercase(Locale.ROOT)
                val nk = it.nickname?.trim()?.lowercase(Locale.ROOT).orEmpty()
                n == "octopus" || nk == "octopus" || n == "八達通" || nk == "八達通" || n == "smart octopus" || nk == "smart octopus"
            }?.let { return it }
            // Third: any account containing octopus or 八達通
            searchPool.firstOrNull { isOctopusAccount(it) }?.let { return it }
            // Fourth: fallback if user only has a single Cash / Wallet account
            searchPool.firstOrNull {
                it.name.trim().lowercase(Locale.ROOT) in setOf("wallet", "wallet (cash)", "現金", "錢包")
            }?.let { return it }
        }

        // 3. BOC Go / UnionPay match
        if (isBocGoHint(payment.assetHint) || payment.merchant.contains("BOC Go", ignoreCase = true) || payment.merchant.contains("中銀 Go")) {
            findBocGoMatch(searchPool)?.let { return it }
        }

        val hint = payment.assetHint.trim().lowercase(Locale.ROOT)
        val merch = payment.merchant.lowercase(Locale.ROOT)
        val isTransferOrIncome = payment.isTopUp || payment.transactionType == "TRANSFER" || payment.transactionType == "INCOME"

        // 4. Dedicated Wallets & Bank matchers
        when {
            hint.contains("payme") || merch.contains("payme") ->
                searchPool.firstOrNull { it.name.contains("payme", ignoreCase = true) }?.let { return it }
            hint.contains("alipay") || hint.contains("支付寶") || merch.contains("alipay") || merch.contains("支付寶") ->
                searchPool.firstOrNull { it.name.contains("alipay", ignoreCase = true) || it.name.contains("支付寶") || it.name.contains("支付宝") }?.let { return it }
            hint.contains("wechat") || hint.contains("微信") || merch.contains("wechat") || merch.contains("微信") ->
                searchPool.firstOrNull { it.name.contains("wechat", ignoreCase = true) || it.name.contains("微信") }?.let { return it }
            hint.contains("fps") || hint.contains("轉數快") || merch.contains("fps") || merch.contains("轉數快") ->
                searchPool.firstOrNull { it.name.contains("fps", ignoreCase = true) || it.name.contains("轉數快") || it.name.contains("转数快") }?.let { return it }
            hint.contains("hsbc") || hint.contains("匯豐") || merch.contains("hsbc") || merch.contains("匯豐") -> {
                if (isTransferOrIncome || hint.contains("bank")) {
                    searchPool.firstOrNull {
                        (it.name.contains("hsbc", ignoreCase = true) || it.name.contains("匯豐") || it.name.contains("汇丰")) &&
                            (it.type == AccountType.BANK || it.type == AccountType.DEBIT || !it.name.contains("card", ignoreCase = true))
                    }?.let { return it }
                }
                searchPool.firstOrNull { it.name.contains("hsbc", ignoreCase = true) || it.name.contains("匯豐") || it.name.contains("汇丰") }?.let { return it }
            }
            hint.contains("hang seng") || hint.contains("恒生") || merch.contains("hang seng") || merch.contains("恒生") || hint.contains("enjoy") -> {
                if (hint.contains("enjoy")) {
                    searchPool.firstOrNull {
                        it.name.contains("enjoy", ignoreCase = true) || it.nickname?.contains("enjoy", ignoreCase = true) == true
                    }?.let { return it }
                }
                if (isTransferOrIncome || hint.contains("bank")) {
                    searchPool.firstOrNull {
                        (it.name.contains("hang seng", ignoreCase = true) || it.name.contains("恒生") || it.name.contains("enjoy", ignoreCase = true) ||
                            it.nickname?.contains("hang seng", ignoreCase = true) == true || it.nickname?.contains("恒生") == true) &&
                            (it.type == AccountType.BANK || it.type == AccountType.DEBIT || !it.name.contains("card", ignoreCase = true))
                    }?.let { return it }
                } else {
                    searchPool.firstOrNull {
                        (it.name.contains("hang seng", ignoreCase = true) || it.name.contains("恒生") || it.name.contains("enjoy", ignoreCase = true) ||
                            it.nickname?.contains("hang seng", ignoreCase = true) == true || it.nickname?.contains("恒生") == true) &&
                            (it.type == AccountType.CC || it.name.contains("card", ignoreCase = true))
                    }?.let { return it }
                }
                searchPool.firstOrNull {
                    it.name.contains("hang seng", ignoreCase = true) || it.name.contains("恒生") || it.name.contains("enjoy", ignoreCase = true) ||
                        it.nickname?.contains("hang seng", ignoreCase = true) == true || it.nickname?.contains("恒生") == true
                }?.let { return it }
            }
            hint.contains("mox") || merch.contains("mox") || payment.sourcePackage.contains("mox") -> {
                // If it is a transfer, income, top-up, prefer BANK / DEBIT account (e.g. Mox, Mox Bank)
                if (isTransferOrIncome) {
                    searchPool.firstOrNull {
                        it.name.contains("mox", ignoreCase = true) &&
                            (it.type == AccountType.BANK || it.type == AccountType.DEBIT || !it.name.contains("card", ignoreCase = true))
                    }?.let { return it }
                }
                // For expenses or card spending, prefer Credit Card (e.g. MOX card)
                if (hint.contains("card") || hint.contains("credit") || !payment.cardLast4.isNullOrBlank() || !isTransferOrIncome) {
                    searchPool.firstOrNull {
                        it.name.contains("mox", ignoreCase = true) &&
                            (it.type == AccountType.CC || it.name.contains("card", ignoreCase = true))
                    }?.let { return it }
                }
                // If hint explicitly specifies bank
                if (hint.contains("bank")) {
                    searchPool.firstOrNull {
                        it.name.contains("mox", ignoreCase = true) &&
                            (it.type == AccountType.BANK || it.type == AccountType.DEBIT || !it.name.contains("card", ignoreCase = true))
                    }?.let { return it }
                }
                // Exact name match e.g. "Mox" or "Mox Bank"
                searchPool.firstOrNull { it.name.equals("mox", ignoreCase = true) || it.name.equals("mox bank", ignoreCase = true) }?.let { return it }
                // Fallback to any mox account
                searchPool.firstOrNull { it.name.contains("mox", ignoreCase = true) }?.let { return it }
            }
            hint.contains("citi") || hint.contains("花旗") || merch.contains("citi") || merch.contains("花旗") -> {
                if (isTransferOrIncome || hint.contains("bank")) {
                    searchPool.firstOrNull {
                        (it.name.contains("citi", ignoreCase = true) || it.name.contains("花旗")) &&
                            (it.type == AccountType.BANK || it.type == AccountType.DEBIT || !it.name.contains("card", ignoreCase = true))
                    }?.let { return it }
                }
                searchPool.firstOrNull { it.name.contains("citi", ignoreCase = true) || it.name.contains("花旗") }?.let { return it }
            }
        }

        // 5. Normalized string containment / matching
        fun norm(s: String) = s.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9\\u4e00-\\u9fa5]"), "")
        val normHint = norm(payment.assetHint)
        if (normHint.length >= 2) {
            if (isTransferOrIncome) {
                searchPool.firstOrNull {
                    (norm(it.name) == normHint || (it.nickname?.let { nk -> norm(nk) == normHint } == true)) &&
                        (it.type == AccountType.BANK || it.type == AccountType.DEBIT)
                }?.let { return it }
            }
            searchPool.firstOrNull { norm(it.name) == normHint || (it.nickname?.let { nk -> norm(nk) == normHint } == true) }?.let { return it }
            if (isTransferOrIncome) {
                searchPool.firstOrNull {
                    val n = norm(it.name)
                    val nk = it.nickname?.let(::norm).orEmpty()
                    ((n.length >= 2 && normHint.contains(n)) || (nk.length >= 2 && normHint.contains(nk)) ||
                        (n.length >= 2 && n.contains(normHint))) &&
                        (it.type == AccountType.BANK || it.type == AccountType.DEBIT)
                }?.let { return it }
            }
            searchPool.firstOrNull {
                val n = norm(it.name)
                val nk = it.nickname?.let(::norm).orEmpty()
                (n.length >= 2 && normHint.contains(n)) || (nk.length >= 2 && normHint.contains(nk)) ||
                    (n.length >= 2 && n.contains(normHint))
            }?.let { return it }
        }

        // 6. Top-up funding source fallback: choose primary credit card, bank, or debit
        if (isTopUp) {
            if (isBankTransferTopUp(payment)) {
                // If notification indicates bank transfer top-up, strictly match bank or debit account, NEVER credit card!
                remembered["octopus_topup_bank"]?.let { bankId ->
                    searchPool.firstOrNull { it.id == bankId && (it.type == AccountType.BANK || it.type == AccountType.DEBIT) }?.let { return it }
                }
                remembered.entries.firstOrNull { (k, v) ->
                    (k.endsWith("|八達通") || k.endsWith("|octopus") || k.endsWith("|smart octopus")) &&
                        searchPool.any { it.id == v && (it.type == AccountType.BANK || it.type == AccountType.DEBIT) }
                }?.let { entry ->
                    searchPool.firstOrNull { it.id == entry.value }?.let { return it }
                }
                searchPool.firstOrNull { it.type == AccountType.BANK || it.type == AccountType.DEBIT }?.let { return it }
            } else {
                searchPool.firstOrNull { it.type == AccountType.CC || it.type == AccountType.BANK || it.type == AccountType.DEBIT }?.let { return it }
            }
            if (!hasNonOctopusFunding) {
                searchPool.firstOrNull()?.let { return it }
            }
        }

        return null
    }

    @Synchronized
    fun rememberedAccountId(context: Context, payment: PendingPayment): Long? {
        initialize(context)
        val pkg = payment.sourcePackage.lowercase(Locale.ROOT)
        val hint = payment.assetHint.trim().lowercase(Locale.ROOT)
        val isTopUp = payment.isTopUp || (payment.transactionType == "TRANSFER" && isOctopusPayment(payment))
        val isTransferOrIncome = isTopUp || payment.transactionType == "TRANSFER" || payment.transactionType == "INCOME"
        val accounts = InMemoryDatabase.accounts.value
        val hasNonOctopusFunding = isTopUp && accounts.any { !isOctopusAccount(it) }

        val explicitId = if (isTopUp) {
            remembered[rememberKey(payment)]
                ?: remembered["topup|$pkg|$hint"]
                ?: if (isBankTransferTopUp(payment)) {
                    remembered["octopus_topup_bank"]
                } else null
        } else {
            remembered[rememberKey(payment)]
                ?: (!payment.cardLast4.isNullOrBlank()).let { if (it) remembered["$pkg|card:${payment.cardLast4}"] else null }
                ?: remembered["$pkg|$hint"]
                ?: (!payment.cardLast4.isNullOrBlank()).let { if (it) remembered["card:${payment.cardLast4}"] else null }
                ?: remembered[hint]
        }

        if (explicitId != null) {
            val account = accounts.firstOrNull { it.id == explicitId }
            if (account != null &&
                !(hasNonOctopusFunding && isOctopusAccount(account)) &&
                canRememberChoice(payment, account)
            ) {
                if (!isTransferOrIncome || account.type != AccountType.CC || (payment.isTopUp && !isBankTransferTopUp(payment))) {
                    return explicitId
                }
            }
        }

        // Auto-match against user accounts when there is a deterministic/clear match
        val matched = findMatchingAccount(payment, accounts)
        if (matched != null &&
            !(hasNonOctopusFunding && isOctopusAccount(matched)) &&
            canRememberChoice(payment, matched)
        ) {
            if (!isTransferOrIncome || matched.type != AccountType.CC || (payment.isTopUp && !isBankTransferTopUp(payment))) {
                return matched.id
            }
        }

        return null
    }

    fun isDigitalWallet(sourcePackage: String, assetHint: String = "", rawTitle: String = ""): Boolean {
        val pkg = sourcePackage.lowercase(Locale.ROOT)
        val hint = assetHint.lowercase(Locale.ROOT)
        val title = rawTitle.lowercase(Locale.ROOT)
        return pkg.contains("walletnfcrel") ||
            pkg.contains("nbu.paisa") ||
            (pkg.contains("google") && (pkg.contains("wallet") || pkg.contains("pay"))) ||
            pkg.contains("spay") ||
            (pkg.contains("samsung") && (pkg.contains("wallet") || pkg.contains("pay"))) ||
            hint.contains("google pay") || hint.contains("google wallet") ||
            hint.contains("samsung pay") || hint.contains("samsung wallet") ||
            title.contains("google pay") || title.contains("google wallet") ||
            title.contains("samsung pay") || title.contains("samsung wallet")
    }

    fun isGenericMerchant(merchant: String): Boolean {
        val m = merchant.trim().lowercase(Locale.ROOT)
        if (m.isBlank()) return true
        val genericSet = setOf(
            "google pay merchant", "google pay", "google wallet",
            "samsung wallet merchant", "samsung wallet", "samsung pay",
            "card payment", "payment", "auto payment", "purchase",
            "消費", "付款", "成功付款", "無卡支付", "網上付款", "線上付款", "交易", "支出",
            "credit card", "debit card", "visa", "mastercard"
        )
        return m in genericSet || m.startsWith("google pay") || m.startsWith("google wallet") ||
            m.startsWith("samsung pay") || m.startsWith("samsung wallet") ||
            m.endsWith(" merchant")
    }

    fun isMerchantMatch(m1: String, m2: String): Boolean {
        if (isGenericMerchant(m1) || isGenericMerchant(m2)) return true
        val s1 = m1.trim().lowercase(Locale.ROOT)
        val s2 = m2.trim().lowercase(Locale.ROOT)
        if (s1 == s2) return true

        fun clean(s: String) = s.replace(Regex("[^a-z0-9\\u4e00-\\u9fa5]"), "")
        val c1 = clean(s1)
        val c2 = clean(s2)
        if (c1.isNotEmpty() && c2.isNotEmpty()) {
            if (c1 == c2 || (c1.length >= 3 && c2.contains(c1)) || (c2.length >= 3 && c1.contains(c2))) {
                return true
            }
        }

        val tokens1 = s1.split(Regex("[\\s,._\\-]+")).filter { it.length >= 3 }
        val tokens2 = s2.split(Regex("[\\s,._\\-]+")).filter { it.length >= 3 }
        if (tokens1.any { it in tokens2 }) return true

        val pairs = listOf(
            setOf("sushiro", "壽司郎"),
            setOf("mcdonald", "mcdonalds", "麥當勞"),
            setOf("starbucks", "星巴克"),
            setOf("parknshop", "百佳"),
            setOf("wellcome", "惠康"),
            setOf("7-eleven", "7-11", "seven eleven"),
            setOf("circle k", "ok便利店", "ok"),
            setOf("donki", "驚安", "驚安之殿堂", "don don donki"),
            setOf("aeon", "永旺"),
            setOf("sogo", "崇光"),
            setOf("citybus", "城巴"),
            setOf("kmb", "九巴", "kowloon motor bus"),
            setOf("mtr", "港鐵"),
            setOf("deliveroo", "戶戶送"),
            setOf("foodpanda", "熊貓"),
            setOf("taobao", "淘寶", "淘宝"),
            setOf("netflix", "網飛", "网飞"),
            setOf("spotify", "聲田", "声田")
        )
        for (pair in pairs) {
            val m1Matches = pair.any { s1.contains(it) }
            val m2Matches = pair.any { s2.contains(it) }
            if (m1Matches && m2Matches) return true
        }

        return false
    }

    fun areCompanionExpenseAlerts(
        pkg1: String, hint1: String, title1: String, merchant1: String, amount1: Double, time1: Long, card1: String?,
        pkg2: String, hint2: String, title2: String, merchant2: String, amount2: Double, time2: Long, card2: String?
    ): Boolean {
        if (kotlin.math.abs(time1 - time2) > 90_000L) return false
        if (kotlin.math.abs(amount1 - amount2) >= 0.01) return false
        val oneIsWallet = isDigitalWallet(pkg1, hint1, title1) || isDigitalWallet(pkg2, hint2, title2)
        val differentPackages = !pkg1.equals(pkg2, ignoreCase = true)
        if (!oneIsWallet && !differentPackages) return false
        val bothHaveCard = !card1.isNullOrBlank() && !card2.isNullOrBlank()
        if (bothHaveCard && card1 != card2) return false
        return isMerchantMatch(merchant1, merchant2)
    }

    @Synchronized
    fun recordHandledExpense(
        paymentId: String,
        sourcePackage: String,
        assetHint: String,
        merchant: String,
        amount: Double,
        timestamp: Long,
        cardLast4: String? = null,
        fingerprint: String = paymentId,
        wasIgnored: Boolean = false
    ) {
        val cutoff = System.currentTimeMillis() - 120_000L
        recentHandledExpenses.removeAll { it.timestamp < cutoff }
        recentHandledExpenses.add(
            HandledExpenseRecord(
                paymentId = paymentId,
                fingerprint = fingerprint,
                sourcePackage = sourcePackage,
                assetHint = assetHint,
                merchant = merchant,
                amount = amount,
                timestamp = timestamp,
                cardLast4 = cardLast4,
                wasIgnored = wasIgnored
            )
        )
    }

    fun isGenericHint(hint: String): Boolean {
        val h = hint.lowercase(Locale.ROOT)
        val genericHints = setOf(
            "google pay", "google wallet", "samsung pay", "samsung wallet", "payme", "fps",
            "alipay", "wechat pay", "wallet (cash)", "hsbc", "citi", "chase",
            "bank of china", "hang seng bank", "mox bank"
        )
        return h in genericHints || h.endsWith(" merchant")
    }

    /**
     * Constructs a prefilled suggested AccountEntity based on notification fields.
     */
    fun buildSuggestedAccount(payment: PendingPayment): AccountEntity {
        val hint = payment.assetHint.trim()
        val suggestedName = when {
            !payment.cardLast4.isNullOrBlank() && hint.isNotBlank() ->
                "$hint (•••• ${payment.cardLast4})"
            hint.isNotBlank() ->
                hint
            !payment.cardLast4.isNullOrBlank() ->
                "Card (•••• ${payment.cardLast4})"
            payment.merchant.isNotBlank() ->
                payment.merchant
            else -> "New Asset"
        }
        val type = if (!payment.cardLast4.isNullOrBlank()) AccountType.CC else AccountType.BANK
        val icon = if (type == AccountType.CC) "credit_card" else "bank"
        val aliases = mutableListOf<String>()
        if (hint.isNotBlank()) {
            aliases.add(hint)
        }
        if (!payment.cardLast4.isNullOrBlank()) {
            aliases.add(payment.cardLast4)
        }
        return AccountEntity(
            name = suggestedName,
            type = type,
            balance = 0.0,
            icon = icon,
            cardLast4 = payment.cardLast4,
            linkedAppPackage = payment.sourcePackage.takeIf { it.isNotBlank() },
            notificationAliases = aliases.distinct().joinToString(", ").takeIf { it.isNotBlank() }
        )
    }

    /** Only a specific card/account hint may be used to route a future payment without asking. */
    fun canRememberChoice(payment: PendingPayment, account: AccountEntity): Boolean {
        val isTopUp = payment.isTopUp || (payment.transactionType == "TRANSFER" && isOctopusPayment(payment))
        val hasNonOctopusFunding = isTopUp && InMemoryDatabase.accounts.value.any { !isOctopusAccount(it) }
        // Never remember or auto-route an Octopus top-up onto the Octopus account itself when funding accounts exist;
        // doing so would record the top-up as a negative-amount inflow (Income) instead of a Transfer from the funding account.
        if (hasNonOctopusFunding && isOctopusAccount(account)) {
            return false
        }

        // If physical card last 4 digits match between payment and account, it is explicitly the same card
        if (!payment.cardLast4.isNullOrBlank() && !account.cardLast4.isNullOrBlank() && payment.cardLast4 == account.cardLast4) {
            return true
        }

        val hint = payment.assetHint.trim().lowercase(Locale.ROOT)
        if (hint.isBlank()) return false
        if (hint.contains('…') || hint.contains("...")) return false
        val accountName = account.name.trim().lowercase(Locale.ROOT)
        val accountNickname = account.nickname?.trim()?.lowercase(Locale.ROOT).orEmpty()

        // Check user's explicitly configured aliases on this account
        if (account.getNotificationAliasList().any {
            val a = it.lowercase(Locale.ROOT)
            a == hint || (a.length >= 3 && hint.contains(a)) || (hint.length >= 3 && a.contains(hint)) ||
                (!payment.cardLast4.isNullOrBlank() && a == payment.cardLast4)
        }) {
            return true
        }

        val isBankTopUp = isBankTransferTopUp(payment)
        val isNonTopUpTransferOrIncome = (!payment.isTopUp && payment.transactionType == "TRANSFER") || payment.transactionType == "INCOME"

        // Never auto-remember a credit card as the destination or funding source for a bank transfer, bank top-up, or income!
        if ((isNonTopUpTransferOrIncome || isBankTopUp) && account.type == AccountType.CC) {
            return false
        }
        if (hint.contains("bank") && (account.type == AccountType.CC || account.name.contains("card", ignoreCase = true))) {
            return false
        }

        // Dedicated Octopus matching: auto-logging without manual friction
        if (isOctopusPayment(payment)) {
            if (isOctopusAccount(account) || account.type == AccountType.CASH ||
                accountName in setOf("smart octopus", "octopus", "八達通", "android版八達通", "手機八達通", "wallet", "wallet (cash)", "現金", "錢包")
            ) {
                return true
            }
        }

        if (payment.isTopUp) {
            if (isBankTopUp) {
                if (account.type == AccountType.BANK || account.type == AccountType.DEBIT) {
                    if (hint.contains("mox") && accountName.contains("mox")) return true
                    if (hint.contains("hang seng") || hint.contains("恒生")) return true
                    if (hint.contains("hsbc") || hint.contains("匯豐")) return true
                    if (hint.contains("boc") || hint.contains("中銀")) return true
                    return true
                }
            }
            if (account.type == AccountType.CC || account.type == AccountType.BANK || account.type == AccountType.DEBIT) {
                if (hint.contains("enjoy") && (accountName.contains("enjoy") || accountName.contains("hang seng"))) return true
                if ((hint.contains("hang seng") || hint.contains("恒生")) && (accountName.contains("hang seng") || accountName.contains("恒生"))) return true
                if ((hint.contains("hsbc") || hint.contains("匯豐")) && (accountName.contains("hsbc") || accountName.contains("匯豐"))) return true
                if ((hint.contains("boc") || hint.contains("中銀")) && (accountName.contains("boc") || accountName.contains("中銀"))) return true
                if ((hint.contains("mox") || hint.contains("za") || hint.contains("citi")) && (accountName.contains("mox") || accountName.contains("za") || accountName.contains("citi"))) return true
                if (!isGenericHint(hint)) return true
            }
        }

        // BOC Go / BOC UnionPay cards can bind to any account matching BOC Go or BOC credit cards
        if (isBocGoHint(hint)) {
            return isBocGoAccount(accountName) || isBocUnionPayAccount(accountName) || (account.type == AccountType.CC && isBocAccount(accountName)) || isBocAccount(accountName)
        }

        // Dedicated payment wallets with matching explicit name
        if (hint in setOf("payme", "alipay", "wechat pay", "fps")) {
            return hint == accountName || (hint.contains("payme") && accountName.contains("payme")) || ((hint.contains("alipay") || hint.contains("支付寶")) && (accountName.contains("alipay") || accountName.contains("支付寶")))
        }

        // Hang Seng / enJoy cards match Hang Seng & enJoy accounts for regular purchases
        if (!isNonTopUpTransferOrIncome && !isBankTopUp && (account.type == AccountType.CC || account.type == AccountType.DEBIT || account.type == AccountType.BANK)) {
            if (hint.contains("enjoy") && (accountName.contains("enjoy") || accountNickname.contains("enjoy") ||
                accountName.contains("hang seng") || accountNickname.contains("hang seng") ||
                accountName.contains("恒生") || accountNickname.contains("恒生"))) {
                return true
            }
            if ((hint.contains("hang seng") || hint.contains("恒生")) &&
                (accountName.contains("hang seng") || accountNickname.contains("hang seng") ||
                    accountName.contains("恒生") || accountNickname.contains("恒生"))) {
                return true
            }
        }

        // Generic hints without a specific card cannot be safely remembered
        if (isGenericHint(hint)) return false
        if (Regex("(?:^|\\D)\\d{4}(?:\\D|$)").containsMatchIn(hint)) return true

        fun norm(s: String) = s.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9\\u4e00-\\u9fa5]"), "")
        val normHint = norm(hint)
        val normAcc = norm(accountName)
        val normNick = norm(accountNickname)
        if (normHint.isNotEmpty()) {
            if (normAcc.length >= 4 && (normHint == normAcc || normHint.contains(normAcc) || normAcc.contains(normHint))) {
                return true
            }
            if (normNick.length >= 4 && (normHint == normNick || normHint.contains(normNick) || normNick.contains(normHint))) {
                return true
            }
        }

        return false
    }

    /** Atomic balance and transaction persistence plus a stable event ID prevent double logging. */
    @Synchronized
    fun accept(context: Context, paymentId: String, accountId: Long, rememberChoice: Boolean): Boolean {
        initialize(context)
        val payment = _pending.value.firstOrNull { it.id == paymentId } ?: return false
        val account = InMemoryDatabase.accounts.value.firstOrNull { it.id == accountId } ?: return false
        val transactionKey = "notification:${payment.id}"
        val isOctopusTopUpTx = payment.isTopUp || (payment.transactionType == "TRANSFER" && isOctopusPayment(payment))
        val isGeneralTransfer = !isOctopusTopUpTx && payment.transactionType == "TRANSFER"
        val isIncome = !isOctopusTopUpTx && !isGeneralTransfer && payment.transactionType == "INCOME"
        val isRepayment = payment.transactionType == "REPAYMENT"

        val isDestinationOctopus = isOctopusAccount(account)
        val destinationOctopus = if (isOctopusTopUpTx && !isDestinationOctopus) {
            InMemoryDatabase.accounts.value.firstOrNull { it.id != account.id && isOctopusAccount(it) }
        } else null

        val toAccountId: Long?
        val txAmount: Double
        val txCategory: String
        val isExcluded: Boolean

        var txCustomIcon: String? = null
        when {
            isOctopusTopUpTx -> {
                txCategory = "Top-up"
                isExcluded = true
                if (destinationOctopus != null) {
                    toAccountId = destinationOctopus.id
                    txAmount = payment.amount
                } else if (!isDestinationOctopus) {
                    toAccountId = null
                    txAmount = payment.amount
                } else {
                    toAccountId = null
                    txAmount = -payment.amount
                }
            }
            isGeneralTransfer -> {
                txCategory = "Transfer"
                isExcluded = true
                val rawCombined = "${payment.rawTitle} ${payment.rawText}".lowercase(Locale.ROOT)
                val isIncoming = rawCombined.contains("存入") || rawCombined.contains("轉入") ||
                    rawCombined.contains("付款人") || rawCombined.contains("received") ||
                    rawCombined.contains("deposited") || rawCombined.contains("incoming") ||
                    rawCombined.contains("收到款項") || rawCombined.contains("向你付款") ||
                    rawCombined.contains("向您付款")
                if (isIncoming) {
                    toAccountId = null
                    txAmount = -payment.amount
                } else {
                    // Outgoing transfer: check if counterparty matches an existing user account
                    val destinationAccount = InMemoryDatabase.accounts.value.firstOrNull { acc ->
                        acc.id != account.id && (
                            (!payment.merchant.isBlank() && (acc.name.contains(payment.merchant) || (acc.cardLast4 != null && payment.merchant.contains(acc.cardLast4)))) ||
                            acc.getNotificationAliasList().any { alias -> alias.isNotBlank() && payment.merchant.contains(alias, ignoreCase = true) }
                        )
                    }
                    toAccountId = destinationAccount?.id
                    txAmount = payment.amount
                }
            }
            isIncome -> {
                toAccountId = null
                txAmount = -payment.amount
                val rawCombined = "${payment.rawTitle} ${payment.rawText}".lowercase(Locale.ROOT)
                txCategory = when {
                    rawCombined.contains("薪金") || rawCombined.contains("工資") || rawCombined.contains("出糧") ||
                    rawCombined.contains("salary") || rawCombined.contains("payroll") -> "Salary"
                    rawCombined.contains("股息") || rawCombined.contains("dividend") -> "Investment"
                    rawCombined.contains("轉") || rawCombined.contains("fps") || rawCombined.contains("付款") ||
                    rawCombined.contains("pay") || rawCombined.contains("存入") || rawCombined.contains("收到款項") -> "Transfer"
                    else -> "Income"
                }
                isExcluded = true
            }
            isRepayment -> {
                toAccountId = null
                txAmount = payment.amount
                txCategory = "Repayment"
                isExcluded = true
            }
            else -> {
                toAccountId = null
                txAmount = payment.amount
                val classified = com.example.vibefinance.ai.TransactionAutoClassifier.classify(
                    context = context,
                    merchant = payment.merchant,
                    rawTitle = payment.rawTitle,
                    rawText = payment.rawText,
                    sourcePackage = payment.sourcePackage
                )
                txCategory = classified.category
                txCustomIcon = classified.customIcon
                isExcluded = false
            }
        }

        val inserted = InMemoryDatabase.insertNotificationExpenseIfAbsent(
            TransactionEntity(
                amount = txAmount,
                category = txCategory,
                timestamp = payment.detectedAt.coerceAtMost(System.currentTimeMillis()),
                accountId = account.id,
                toAccountId = toAccountId,
                description = payment.merchant,
                customIcon = txCustomIcon,
                groupId = transactionKey,
                isExcludedFromDailyBudget = isExcluded,
                latitude = payment.latitude,
                longitude = payment.longitude,
                locationName = payment.locationName,
                startLatitude = payment.startLatitude,
                startLongitude = payment.startLongitude,
                startLocationName = payment.startLocationName,
                notificationPackage = payment.sourcePackage.takeIf { it.isNotBlank() },
                notificationTitle = payment.rawTitle.takeIf { it.isNotBlank() },
                notificationText = payment.rawText.takeIf { it.isNotBlank() }
            )
        )
        if (!inserted && InMemoryDatabase.transactions.value.none { it.groupId == transactionKey }) {
            return false
        }
        // Auto-bind authentic intercepted card last 4 digits to the account if not already set
        var currentAcc = InMemoryDatabase.accounts.value.firstOrNull { it.id == accountId } ?: account
        var accChanged = false
        val isFundingSourceInTopUp = isOctopusTopUpTx && !isDestinationOctopus
        if (!isFundingSourceInTopUp && currentAcc.cardLast4.isNullOrBlank() && !payment.cardLast4.isNullOrBlank()) {
            currentAcc = currentAcc.copy(cardLast4 = payment.cardLast4)
            accChanged = true
        }
        if (payment.balanceRemaining != null && payment.balanceRemaining.isFinite()) {
            currentAcc = currentAcc.copy(balance = payment.balanceRemaining)
            accChanged = true
        }
        if (destinationOctopus != null && !payment.cardLast4.isNullOrBlank()) {
            val freshDest = InMemoryDatabase.accounts.value.firstOrNull { it.id == destinationOctopus.id }
            if (freshDest != null && freshDest.cardLast4.isNullOrBlank()) {
                InMemoryDatabase.updateAccount(freshDest.copy(cardLast4 = payment.cardLast4))
            }
        }
        if (rememberChoice && canRememberChoice(payment, currentAcc)) {
            val key = rememberKey(payment)
            remembered[key] = currentAcc.id
            val pkg = payment.sourcePackage.lowercase(Locale.ROOT)
            val hint = payment.assetHint.trim()
            val hintLower = hint.lowercase(Locale.ROOT)
            if (isOctopusTopUpTx) {
                remembered["topup|$pkg|$hintLower"] = currentAcc.id
                if (isBankTransferTopUp(payment) && (currentAcc.type == AccountType.BANK || currentAcc.type == AccountType.DEBIT)) {
                    remembered["octopus_topup_bank"] = currentAcc.id
                }
            } else {
                remembered["$pkg|$hintLower"] = currentAcc.id
                if (isBocGoHint(hintLower)) {
                    remembered["boc_go"] = currentAcc.id
                    remembered[hintLower] = currentAcc.id
                }
                if (isOctopusPayment(payment)) {
                    remembered["$pkg|smart octopus"] = currentAcc.id
                    remembered["$pkg|octopus"] = currentAcc.id
                    remembered["$pkg|八達通"] = currentAcc.id
                }
            }
            if (!payment.cardLast4.isNullOrBlank() && !isFundingSourceInTopUp) {
                remembered["$pkg|card:${payment.cardLast4}"] = currentAcc.id
                remembered["card:${payment.cardLast4}"] = currentAcc.id
            }

            // Auto-persist alias into account's notificationAliases (never pollute funding account with Octopus hints/card)
            if (hint.isNotBlank() && !isGenericHint(hint) && !(isFundingSourceInTopUp && isOctopusHint(hint))) {
                val updatedWithAlias = addNotificationAlias(currentAcc, hint)
                if (updatedWithAlias != currentAcc) {
                    currentAcc = updatedWithAlias
                    accChanged = true
                }
            }
            if (!payment.cardLast4.isNullOrBlank() && !isFundingSourceInTopUp) {
                val updatedWithCard = addNotificationAlias(currentAcc, payment.cardLast4)
                if (updatedWithCard != currentAcc) {
                    currentAcc = updatedWithCard
                    accChanged = true
                }
            }
        }
        if (accChanged) {
            InMemoryDatabase.updateAccount(currentAcc)
        }
        markSeen(payment)
        recordHandledExpense(
            paymentId = payment.id,
            sourcePackage = payment.sourcePackage,
            assetHint = payment.assetHint,
            merchant = payment.merchant,
            amount = payment.amount,
            timestamp = payment.detectedAt,
            cardLast4 = payment.cardLast4,
            fingerprint = payment.fingerprint,
            wasIgnored = false
        )
        _pending.value = _pending.value.filterNot { it.id == paymentId }
        persist(context)
        InterceptedNotificationLog.updateStatusByPaymentId(
            context = context,
            paymentId = payment.id,
            status = InterceptedNotificationStatus.LOGGED,
            amount = payment.amount,
            merchant = payment.merchant
        )
        PaymentLoggingNotification.cancel(context, paymentId)
        return true
    }

    @Synchronized
    fun ignore(context: Context, paymentId: String) {
        initialize(context)
        val payment = _pending.value.firstOrNull { it.id == paymentId } ?: return
        recordHandledExpense(
            paymentId = payment.id,
            sourcePackage = payment.sourcePackage,
            assetHint = payment.assetHint,
            merchant = payment.merchant,
            amount = payment.amount,
            timestamp = payment.detectedAt,
            cardLast4 = payment.cardLast4,
            fingerprint = payment.fingerprint,
            wasIgnored = true
        )
        markSeen(payment)
        _pending.value = _pending.value.filterNot { it.id == paymentId }
        persist(context)
        InterceptedNotificationLog.updateStatusByPaymentId(
            context = context,
            paymentId = payment.id,
            status = InterceptedNotificationStatus.LOGGED,
            amount = payment.amount,
            merchant = payment.merchant
        )
        PaymentLoggingNotification.cancel(context, paymentId)
    }

    /** Keep the seen-alert ledger intact so notification updates cannot re-log an undone payment. */
    @Synchronized
    fun undoPayment(context: Context, paymentId: String): Boolean {
        if (!PaymentLoggingNotification.isValidPaymentId(paymentId)) return false
        InMemoryDatabase.ensureInitialized(context)
        initialize(context)
        return InMemoryDatabase.undoNotificationPayment("notification:$paymentId")
    }

    @Synchronized
    fun changeCategory(context: Context, paymentId: String, category: String): Boolean {
        if (!PaymentLoggingNotification.isValidPaymentId(paymentId)) return false
        InMemoryDatabase.ensureInitialized(context)
        val groupKey = "notification:$paymentId"
        val updated = InMemoryDatabase.changeNotificationCategory(groupKey, category)
        if (updated) {
            val tx = InMemoryDatabase.transactions.value.firstOrNull { it.groupId == groupKey }
            if (tx != null && tx.description.isNotBlank()) {
                com.example.vibefinance.ai.MerchantRuleEngine.learnRule(context, tx.description, category, tx.customIcon)
            }
        }
        return updated
    }

    @Synchronized
    fun updatePayment(paymentId: String, updated: PendingPayment) {
        _pending.value = _pending.value.map { if (it.id == paymentId) updated else it }
    }

    @Synchronized
    fun updateLocation(
        context: Context,
        paymentId: String,
        latitude: Double,
        longitude: Double,
        locationName: String?,
        startLatitude: Double? = null,
        startLongitude: Double? = null,
        startLocationName: String? = null
    ) {
        initialize(context)
        val item = _pending.value.firstOrNull { it.id == paymentId }
        if (item != null) {
            val updated = item.copy(
                latitude = latitude,
                longitude = longitude,
                locationName = locationName,
                startLatitude = startLatitude ?: item.startLatitude,
                startLongitude = startLongitude ?: item.startLongitude,
                startLocationName = startLocationName ?: item.startLocationName
            )
            _pending.value = _pending.value.map { if (it.id == paymentId) updated else it }
            persist(context)
        }
        InMemoryDatabase.ensureInitialized(context)
        InMemoryDatabase.updateTransactionLocationByGroupId(
            "notification:$paymentId",
            latitude, longitude, locationName,
            startLatitude, startLongitude, startLocationName
        )
    }

    private fun rememberKey(payment: PendingPayment): String {
        val pkg = payment.sourcePackage.lowercase(Locale.ROOT)
        val hint = payment.assetHint.trim().lowercase(Locale.ROOT)
        val prefix = if (payment.isTopUp || (payment.transactionType == "TRANSFER" && isOctopusPayment(payment))) {
            "topup|"
        } else {
            ""
        }
        return if (!payment.cardLast4.isNullOrBlank()) {
            "$prefix$pkg|$hint|card:${payment.cardLast4}"
        } else {
            "$prefix$pkg|$hint"
        }
    }

    private fun markSeen(payment: PendingPayment) {
        seen[payment.fingerprint] = System.currentTimeMillis()
        trimSeen()
    }

    @Synchronized
    fun clearRememberedChoices(context: Context) {
        initialize(context)
        remembered.clear()
        persist(context)
    }

    /** Existing pending alerts refer to the old account collection after a replacement import. */
    @Synchronized
    fun clearForDataReplacement(context: Context) {
        initialize(context)
        _pending.value.forEach(::markSeen)
        _pending.value = emptyList()
        remembered.clear()
        recentHandledExpenses.clear()
        persist(context)
    }

    @Synchronized
    internal fun reloadAfterFullRestore(context: Context) {
        initialized = false
        initialize(context)
    }

    private fun trimSeen() {
        val cutoff = System.currentTimeMillis() - SEEN_RETENTION_MS
        seen.entries.removeIf { it.value < cutoff }
        while (seen.size > MAX_SEEN) seen.remove(seen.keys.first())
    }

    private fun persist(context: Context) {
        val pendingJson = JSONArray().apply {
            _pending.value.forEach { payment ->
                put(JSONObject().apply {
                    put("id", payment.id)
                    put("fingerprint", payment.fingerprint)
                    put("sourcePackage", payment.sourcePackage)
                    put("assetHint", payment.assetHint)
                    put("merchant", payment.merchant)
                    put("amount", payment.amount)
                    put("detectedAt", payment.detectedAt)
                    payment.cardLast4?.let { put("cardLast4", it) }
                    payment.balanceRemaining?.let { put("balanceRemaining", it) }
                    put("isTopUp", payment.isTopUp)
                    put("rawTitle", payment.rawTitle)
                    put("rawText", payment.rawText)
                    put("transactionType", payment.transactionType)
                    payment.latitude?.let { put("latitude", it) }
                    payment.longitude?.let { put("longitude", it) }
                    payment.locationName?.let { put("locationName", it) }
                    payment.startLatitude?.let { put("startLatitude", it) }
                    payment.startLongitude?.let { put("startLongitude", it) }
                    payment.startLocationName?.let { put("startLocationName", it) }
                })
            }
        }
        val rememberedJson = JSONObject().apply {
            remembered.forEach { (key, accountId) -> put(key, accountId) }
        }
        val seenJson = JSONObject().apply {
            seen.forEach { (key, timestamp) -> put(key, timestamp) }
        }
        val handledJson = JSONArray().apply {
            val cutoff = System.currentTimeMillis() - 120_000L
            recentHandledExpenses.removeAll { it.timestamp < cutoff }
            recentHandledExpenses.takeLast(30).forEach { record ->
                put(JSONObject().apply {
                    put("paymentId", record.paymentId)
                    put("fingerprint", record.fingerprint)
                    put("sourcePackage", record.sourcePackage)
                    put("assetHint", record.assetHint)
                    put("merchant", record.merchant)
                    put("amount", record.amount)
                    put("timestamp", record.timestamp)
                    record.cardLast4?.let { put("cardLast4", it) }
                    put("wasIgnored", record.wasIgnored)
                })
            }
        }
        com.example.vibefinance.util.CoordinatedPreferences.get(context.applicationContext, PREFS_NAME)
            .edit()
            .putString(PENDING_KEY, pendingJson.toString())
            .putString(REMEMBERED_KEY, rememberedJson.toString())
            .putString(SEEN_KEY, seenJson.toString())
            .putString(HANDLED_EXPENSES_KEY, handledJson.toString())
            .commit()
    }
}
