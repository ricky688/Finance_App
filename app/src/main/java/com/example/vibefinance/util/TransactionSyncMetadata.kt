package com.example.vibefinance.util

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

internal data class TransactionRevision(val key: String, val modifiedAt: Long)

internal object TransactionSyncMetadata {
    const val KEY = "syncKey"
    const val MODIFIED_AT = "syncModifiedAt"
    const val DELETIONS = "transactionDeletions"

    fun rows(array: JSONArray): List<JSONObject> =
        List(array.length()) { array.getJSONObject(it) }

    fun revisions(rows: List<JSONObject>): Map<Long, TransactionRevision> {
        val occurrences = mutableMapOf<String, Int>()
        val revisions = rows.sortedBy { it.getLong("id") }.associate { row ->
            // Older snapshots identified transactions by these fields, even if their local IDs differed.
            val signature = JSONArray().put(row.optLong("timestamp")).put(row.optDouble("amount").toString())
                .put(row.optLong("accountId")).put(row.optString("description")).toString()
            val occurrence = occurrences.getOrDefault(signature, 0)
            occurrences[signature] = occurrence + 1
            val key = row.optString(KEY).ifEmpty {
                UUID.nameUUIDFromBytes("$signature:$occurrence".toByteArray(Charsets.UTF_8)).toString()
            }
            require(UUID.fromString(key).toString() == key)
            val modifiedAt = if (row.has(MODIFIED_AT)) readTimestamp(row, MODIFIED_AT) else 0L
            row.getLong("id") to TransactionRevision(key, modifiedAt)
        }
        require(revisions.size == rows.size && revisions.values.distinctBy { it.key }.size == rows.size)
        return revisions
    }

    fun deletions(root: JSONObject): Map<String, Long> {
        if (!root.has(DELETIONS)) return emptyMap()
        val deleted = root.getJSONObject(DELETIONS)
        return deleted.keys().asSequence().associateWith {
            require(UUID.fromString(it).toString() == it)
            readTimestamp(deleted, it).also { timestamp -> require(timestamp > 0L) }
        }
    }

    private fun readTimestamp(json: JSONObject, key: String): Long =
        (json.get(key) as? Number)?.toString()?.toLongOrNull()
            ?.takeIf { it in 0L until Long.MAX_VALUE - 1 }
            ?: throw IllegalArgumentException("Invalid transaction revision timestamp")
}
