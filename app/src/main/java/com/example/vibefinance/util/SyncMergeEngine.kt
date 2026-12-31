package com.example.vibefinance.util

import org.json.JSONArray
import org.json.JSONObject

data class MergeResult(
    val mergedJson: JSONObject,
    val localChanged: Boolean,
    val remoteChanged: Boolean
)

object SyncMergeEngine {
    private const val SUBSCRIPTION_DELETIONS = "subscriptionDeletions"

    /**
     * Merges local and remote database snapshots.
     * Resolves transaction revisions and unions the other supported collections.
     */
    fun merge(local: JSONObject, remote: JSONObject): MergeResult {
        // Preserve local migration markers and fields not participating in the union below.
        val merged = JSONObject(local.toString())

        val localAcc = local.optJSONArray("accounts") ?: JSONArray()
        val remoteAcc = remote.optJSONArray("accounts") ?: JSONArray()
        val (mergedAcc, accLocalChanged, accRemoteChanged) = mergeAccounts(localAcc, remoteAcc)
        val (mergedTx, txLocalChanged, txRemoteChanged) = mergeTransactions(local, remote, merged, mergedAcc)
        merged.put("transactions", mergedTx)
        merged.put("accounts", mergedAcc)

        val localBudgets = local.optJSONArray("budgets") ?: JSONArray()
        val remoteBudgets = remote.optJSONArray("budgets") ?: JSONArray()
        val (mergedBudgets, budLocalChanged, budRemoteChanged) = mergeBudgets(localBudgets, remoteBudgets)
        merged.put("budgets", mergedBudgets)

        val (mergedSubs, subsLocalChanged, subsRemoteChanged) = mergeSubscriptions(local, remote, merged)
        merged.put("subscriptions", mergedSubs)

        val localLimits = local.optJSONObject("categoryLimits") ?: JSONObject()
        val remoteLimits = remote.optJSONObject("categoryLimits") ?: JSONObject()
        val (mergedLimits, limLocalChanged, limRemoteChanged) = mergeLimits(localLimits, remoteLimits)
        merged.put("categoryLimits", mergedLimits)

        // Merge category rules (prefer non-empty)
        if (remote.has("categoryMergeRules") && !local.has("categoryMergeRules")) {
            merged.put("categoryMergeRules", remote.getJSONObject("categoryMergeRules"))
        } else if (local.has("categoryMergeRules")) {
            merged.put("categoryMergeRules", local.getJSONObject("categoryMergeRules"))
        }

        // Keep highest generator IDs
        val maxTxId = findMaxId(mergedTx)
        val maxAccId = findMaxId(mergedAcc)
        val maxSubId = maxOf(findMaxId(mergedSubs), readSubscriptionDeletions(merged).keys.maxOrNull() ?: 0L)
        merged.put("nextTransactionId", maxOf(maxTxId + 1, local.optLong("nextTransactionId"), remote.optLong("nextTransactionId")))
        merged.put("nextAccountId", maxOf(maxAccId + 1, local.optLong("nextAccountId"), remote.optLong("nextAccountId")))
        merged.put("nextSubscriptionId", maxOf(maxSubId + 1, local.optLong("nextSubscriptionId"), remote.optLong("nextSubscriptionId")))

        val localChanged = txLocalChanged || accLocalChanged || budLocalChanged || subsLocalChanged || limLocalChanged
        val remoteChanged = txRemoteChanged || accRemoteChanged || budRemoteChanged || subsRemoteChanged || limRemoteChanged

        return MergeResult(
            mergedJson = merged,
            localChanged = localChanged,
            remoteChanged = remoteChanged
        )
    }

    private fun findMaxId(arr: JSONArray): Long {
        var max = 0L
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val id = obj.optLong("id", 0L)
            if (id > max) max = id
        }
        return max
    }

    private data class SyncTransaction(
        val row: JSONObject,
        val revision: TransactionRevision,
        val expenseKey: String?
    ) {
        val id get() = row.getLong("id")

        // Device-local numeric IDs can differ, including reimbursement references.
        fun content(): String = JSONArray().put(expenseKey).apply {
            row.keys().asSequence().filterNot {
                it in setOf("id", "reimbursementOf", TransactionSyncMetadata.KEY, TransactionSyncMetadata.MODIFIED_AT)
            }.sorted().forEach { put(it).put(row.get(it)) }
        }.toString()
    }

    private fun transactionRecords(root: JSONObject): Map<String, SyncTransaction> {
        val rows = TransactionSyncMetadata.rows(root.optJSONArray("transactions") ?: JSONArray())
        val revisions = TransactionSyncMetadata.revisions(rows)
        return rows.associate { row ->
            val revision = revisions.getValue(row.getLong("id"))
            val expenseKey = revisions[row.optLong("reimbursementOf")]?.key
            revision.key to SyncTransaction(row, revision, expenseKey)
        }
    }

    private fun mergeTransactions(
        local: JSONObject, remote: JSONObject, merged: JSONObject, accounts: JSONArray
    ): Triple<JSONArray, Boolean, Boolean> {
        val localRecords = transactionRecords(local)
        val remoteRecords = transactionRecords(remote)
        val localDeletions = TransactionSyncMetadata.deletions(local)
        val remoteDeletions = TransactionSyncMetadata.deletions(remote)
        val deletions = localDeletions.toMutableMap()
        remoteDeletions.forEach { (key, at) ->
            deletions[key] = maxOf(at, deletions.getOrDefault(key, 0L))
        }
        merged.put(TransactionSyncMetadata.DELETIONS, JSONObject(deletions))

        val winners = localRecords.toMutableMap()
        val foldedLegacyToWinner = mutableMapOf<String, String>() // legacyKey -> winnerKey
        val winnerFromFoldedLegacy = mutableMapOf<String, String>() // winnerKey -> legacyKey
        val matchedWinnerKeys = mutableSetOf<String>()

        fun legacyIdentity(row: JSONObject): String = JSONArray()
            .put(row.optLong("timestamp"))
            .put(row.optDouble("amount").toString())
            .put(row.optLong("accountId"))
            .put(if (row.isNull("toAccountId")) JSONObject.NULL else row.optLong("toAccountId"))
            .put(row.optString("category"))
            .put(row.optString("description"))
            .put(row.optBoolean("isBalanceAdjustment", false))
            .toString()

        remoteRecords.forEach { (key, incoming) ->
            val current = winners[key]
            if (current == null) {
                val incomingSig = legacyIdentity(incoming.row)
                if (incoming.revision.modifiedAt == 0L) {
                    // Legacy remote copy matches an already-versioned local record: fold & tombstone legacy key.
                    val versionedMatch = winners.entries.firstOrNull { (wKey, wTx) ->
                        wKey !in matchedWinnerKeys &&
                            wTx.revision.modifiedAt > 0L &&
                            legacyIdentity(wTx.row) == incomingSig
                    }
                    if (versionedMatch != null) {
                        matchedWinnerKeys += versionedMatch.key
                        deletions[key] = maxOf(versionedMatch.value.revision.modifiedAt, deletions.getOrDefault(key, 0L))
                        return@forEach
                    }
                } else {
                    // Versioned remote copy matches a legacy local record: upgrade in place without double-counting balance.
                    val legacyMatch = winners.entries.firstOrNull { (wKey, wTx) ->
                        wKey !in matchedWinnerKeys &&
                            wTx.revision.modifiedAt == 0L &&
                            legacyIdentity(wTx.row) == incomingSig
                    }
                    if (legacyMatch != null) {
                        winners.remove(legacyMatch.key)
                        winners[key] = incoming
                        matchedWinnerKeys += key
                        foldedLegacyToWinner[legacyMatch.key] = key
                        winnerFromFoldedLegacy[key] = legacyMatch.key
                        deletions[legacyMatch.key] = maxOf(incoming.revision.modifiedAt, deletions.getOrDefault(legacyMatch.key, 0L))
                        return@forEach
                    }
                }
            }
            // Equal versioned edits converge regardless of which device starts sync.
            if (current == null || incoming.revision.modifiedAt > current.revision.modifiedAt ||
                (incoming.revision.modifiedAt > 0L && incoming.revision == current.revision &&
                    incoming.content() > current.content())
            ) winners[key] = incoming
        }
        winners.entries.removeAll { (key, tx) -> deletions[key]?.let { it >= tx.revision.modifiedAt } == true }
        merged.put(TransactionSyncMetadata.DELETIONS, JSONObject(deletions))

        val localNextId = local.optLong("nextTransactionId", 1L)
        val occupied = localRecords.values.mapTo(mutableSetOf()) { it.id }
        var nextId = maxOf(localNextId, remote.optLong("nextTransactionId"),
            (localRecords.values + remoteRecords.values).maxOfOrNull { it.id }?.plus(1) ?: 1L)
        val ids = winners.mapValues { (key, tx) ->
            localRecords[key]?.id ?: if (tx.id >= localNextId && occupied.add(tx.id)) tx.id else nextId++
        }
        var localChanged = localDeletions != deletions || localRecords.keys != winners.keys
        var remoteChanged = remoteDeletions != deletions || remoteRecords.keys != winners.keys
        val result = JSONArray()
        winners.values.sortedByDescending { it.row.optLong("timestamp") }.forEach { tx ->
            val key = tx.revision.key
            val row = JSONObject(tx.row.toString())
                .put("id", ids.getValue(key))
                .put(TransactionSyncMetadata.KEY, key)
                .put(TransactionSyncMetadata.MODIFIED_AT, tx.revision.modifiedAt)
            var expenseKey = tx.expenseKey
            if (!row.isNull("reimbursementOf")) {
                val expense = winners[expenseKey]?.row
                if (expense != null && canLinkRepayment(expense, row)) {
                    row.put("reimbursementOf", ids.getValue(requireNotNull(expenseKey)))
                } else {
                    row.remove("reimbursementOf")
                    row.put("isUnlinkedReimbursement", true)
                    expenseKey = null
                }
            }
            val resolved = SyncTransaction(row, tx.revision, expenseKey)
            localChanged = localChanged || differs(localRecords[key], resolved)
            remoteChanged = remoteChanged || differs(remoteRecords[key], resolved)
            result.put(row)
        }
        updateTransactionBalances(local, localRecords, remoteRecords, winners, accounts, foldedLegacyToWinner, winnerFromFoldedLegacy)
        return Triple(result, localChanged, remoteChanged)
    }

    private fun differs(previous: SyncTransaction?, resolved: SyncTransaction): Boolean =
        previous == null || previous.revision != resolved.revision || previous.content() != resolved.content()

    private fun canLinkRepayment(expense: JSONObject, repayment: JSONObject): Boolean =
        expense.optDouble("amount") > 0 && expense.isNull("toAccountId") &&
            !expense.optBoolean("isBalanceAdjustment") && expense.isNull("reimbursementOf") &&
            !expense.optBoolean("isUnlinkedReimbursement") &&
            expense.optBoolean("isExcludedFromDailyBudget") == repayment.optBoolean("isExcludedFromDailyBudget") &&
            Reimbursements.expenseOnOrBeforeDay(expense.getLong("timestamp"), repayment.getLong("timestamp"))

    private fun updateTransactionBalances(
        local: JSONObject, localRecords: Map<String, SyncTransaction>,
        remoteRecords: Map<String, SyncTransaction>, winners: Map<String, SyncTransaction>, accounts: JSONArray,
        foldedLegacyToWinner: Map<String, String> = emptyMap(),
        winnerFromFoldedLegacy: Map<String, String> = emptyMap(),
    ) {
        val existingAccounts = TransactionSyncMetadata.rows(local.optJSONArray("accounts") ?: JSONArray())
            .mapTo(mutableSetOf()) { it.getLong("id") }
        val byAccount = TransactionSyncMetadata.rows(accounts).associateBy { it.getLong("id") }
        val deltas = mutableMapOf<Long, Double>()
        val now = System.currentTimeMillis()

        fun apply(tx: SyncTransaction, direction: Int, fromLocal: Boolean) {
            val row = tx.row
            if (row.getLong("timestamp") > now) return
            fun add(id: Long, effect: Double) {
                if ((id in existingAccounts) == fromLocal && id in byAccount) {
                    deltas[id] = deltas.getOrDefault(id, 0.0) + direction * effect
                }
            }
            val source = row.getLong("accountId")
            if (row.optBoolean("isBalanceAdjustment")) {
                add(source, row.getDouble("balanceAdjustmentDelta"))
            } else {
                val amount = row.getDouble("amount")
                val sourceCredit = row.optBoolean("sourceWasCreditCard", byAccount[source]?.optString("type") == "CC")
                add(source, if (sourceCredit) amount else -amount)
                if (!row.isNull("toAccountId")) {
                    val destination = row.getLong("toAccountId")
                    val destinationCredit = row.optBoolean("destinationWasCreditCard", byAccount[destination]?.optString("type") == "CC")
                    add(destination, if (destinationCredit) -amount else amount)
                }
            }
        }

        fun reconcile(previous: Map<String, SyncTransaction>, fromLocal: Boolean) {
            (previous.keys + winners.keys).forEach { key ->
                if (fromLocal && key in foldedLegacyToWinner) return@forEach
                val old = previous[key] ?: if (fromLocal) winnerFromFoldedLegacy[key]?.let { previous[it] } else null
                val winner = winners[key]
                // Legacy additions had no balance revision. Only apply known changes or removals.
                if (winner != null && winner.revision.modifiedAt == 0L) return@forEach
                if (winner != null && !differs(old, winner)) return@forEach
                old?.let { apply(it, -1, fromLocal) }
                winner?.let { apply(it, 1, fromLocal) }
            }
        }

        reconcile(localRecords, fromLocal = true)
        if (byAccount.keys.any { it !in existingAccounts }) reconcile(remoteRecords, fromLocal = false)
        deltas.forEach { (id, delta) ->
            if (delta != 0.0) {
                val account = byAccount.getValue(id)
                account.put("balance", account.getDouble("balance") + delta)
            }
        }
    }

    private fun mergeAccounts(local: JSONArray, remote: JSONArray): Triple<JSONArray, Boolean, Boolean> {
        val mergedMap = mutableMapOf<Long, JSONObject>()
        var localChanged = false
        var remoteChanged = false

        for (i in 0 until local.length()) {
            val item = local.getJSONObject(i)
            val id = item.optLong("id")
            mergedMap[id] = item
        }

        for (i in 0 until remote.length()) {
            val item = remote.getJSONObject(i)
            val id = item.optLong("id")
            if (!mergedMap.containsKey(id)) {
                mergedMap[id] = item
                localChanged = true
            }
        }

        val remoteIds = (0 until remote.length()).map { remote.getJSONObject(it).optLong("id") }.toSet()
        if (mergedMap.keys.any { it !in remoteIds }) {
            remoteChanged = true
        }

        val res = JSONArray()
        mergedMap.values.forEach { res.put(JSONObject(it.toString())) }
        return Triple(res, localChanged, remoteChanged)
    }

    private fun mergeBudgets(local: JSONArray, remote: JSONArray): Triple<JSONArray, Boolean, Boolean> {
        val mergedMap = mutableMapOf<String, JSONObject>()
        var localChanged = false
        var remoteChanged = false

        for (i in 0 until local.length()) {
            val b = local.getJSONObject(i)
            mergedMap[b.optString("id")] = b
        }

        for (i in 0 until remote.length()) {
            val b = remote.getJSONObject(i)
            val id = b.optString("id")
            val existing = mergedMap[id]
            if (existing == null) {
                mergedMap[id] = b
                localChanged = true
            } else {
                val localStart = existing.optLong("startDate")
                val remoteStart = b.optLong("startDate")
                val localUpdated = existing.optLong("updatedAt", 0L)
                val remoteUpdated = b.optLong("updatedAt", 0L)
                when {
                    remoteStart > localStart -> {
                        mergedMap[id] = b
                        localChanged = true
                    }
                    localStart > remoteStart -> {
                        remoteChanged = true
                    }
                    remoteUpdated > localUpdated -> {
                        mergedMap[id] = b
                        localChanged = true
                    }
                    localUpdated > remoteUpdated -> {
                        remoteChanged = true
                    }
                }
            }
        }

        val remoteIds = (0 until remote.length()).map { remote.getJSONObject(it).optString("id") }.toSet()
        if (mergedMap.keys.any { it !in remoteIds }) {
            remoteChanged = true
        }

        val res = JSONArray()
        mergedMap.values.forEach { res.put(it) }
        return Triple(res, localChanged, remoteChanged)
    }

    private fun readSubscriptionDeletions(root: JSONObject): Map<Long, Long> {
        val obj = root.optJSONObject(SUBSCRIPTION_DELETIONS) ?: return emptyMap()
        val result = mutableMapOf<Long, Long>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val id = k.toLongOrNull() ?: continue
            val at = obj.optLong(k, 0L)
            if (id > 0L && at > 0L) {
                result[id] = at
            }
        }
        return result
    }

    private fun mergeSubscriptions(
        localRoot: JSONObject,
        remoteRoot: JSONObject,
        mergedRoot: JSONObject
    ): Triple<JSONArray, Boolean, Boolean> {
        val local = localRoot.optJSONArray("subscriptions") ?: JSONArray()
        val remote = remoteRoot.optJSONArray("subscriptions") ?: JSONArray()
        val localDeletions = readSubscriptionDeletions(localRoot)
        val remoteDeletions = readSubscriptionDeletions(remoteRoot)
        val mergedDeletions = localDeletions.toMutableMap()
        remoteDeletions.forEach { (id, at) ->
            mergedDeletions[id] = maxOf(at, mergedDeletions.getOrDefault(id, 0L))
        }

        val localMap = mutableMapOf<Long, JSONObject>()
        val remoteMap = mutableMapOf<Long, JSONObject>()
        val mergedMap = mutableMapOf<Long, JSONObject>()
        val chosenFromRemote = mutableSetOf<Long>()
        val chosenFromLocal = mutableSetOf<Long>()

        for (i in 0 until local.length()) {
            val s = local.getJSONObject(i)
            val id = s.optLong("id")
            localMap[id] = s
            mergedMap[id] = s
        }

        for (i in 0 until remote.length()) {
            val s = remote.getJSONObject(i)
            val id = s.optLong("id")
            remoteMap[id] = s
            val existing = mergedMap[id]
            if (existing == null) {
                mergedMap[id] = s
                chosenFromRemote += id
            } else {
                val localUpdated = existing.optLong("updatedAt", 0L)
                val remoteUpdated = s.optLong("updatedAt", 0L)
                if (remoteUpdated > localUpdated) {
                    mergedMap[id] = s
                    chosenFromRemote += id
                } else if (localUpdated > remoteUpdated) {
                    chosenFromLocal += id
                }
            }
        }

        mergedMap.entries.removeAll { (id, sub) ->
            val deletedAt = mergedDeletions[id] ?: return@removeAll false
            deletedAt >= sub.optLong("updatedAt", 0L)
        }

        val deletionsJson = JSONObject()
        mergedDeletions.forEach { (id, at) -> deletionsJson.put(id.toString(), at) }
        mergedRoot.put(SUBSCRIPTION_DELETIONS, deletionsJson)

        val localChanged = localDeletions != mergedDeletions ||
            localMap.keys != mergedMap.keys ||
            mergedMap.keys.any { it in chosenFromRemote }
        val remoteChanged = remoteDeletions != mergedDeletions ||
            remoteMap.keys != mergedMap.keys ||
            mergedMap.keys.any { it in chosenFromLocal }

        val res = JSONArray()
        mergedMap.values.forEach { res.put(JSONObject(it.toString())) }
        return Triple(res, localChanged, remoteChanged)
    }

    private fun mergeLimits(local: JSONObject, remote: JSONObject): Triple<JSONObject, Boolean, Boolean> {
        val merged = JSONObject()
        var localChanged = false
        var remoteChanged = false

        val localKeys = local.keys() ?: java.util.Collections.emptyIterator()
        while (localKeys.hasNext()) {
            val k = localKeys.next()
            merged.put(k, local.getDouble(k))
        }

        val remoteKeys = remote.keys() ?: java.util.Collections.emptyIterator()
        while (remoteKeys.hasNext()) {
            val k = remoteKeys.next()
            if (!merged.has(k)) {
                merged.put(k, remote.getDouble(k))
                localChanged = true
            }
        }

        val checkKeys = local.keys() ?: java.util.Collections.emptyIterator()
        while (checkKeys.hasNext()) {
            val k = checkKeys.next()
            if (!remote.has(k)) {
                remoteChanged = true
            }
        }

        return Triple(merged, localChanged, remoteChanged)
    }
}
