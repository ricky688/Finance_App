package com.example.vibefinance.util

import com.example.vibefinance.data.InMemoryDatabase
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SyncMergeEngineTest {

    @Test
    fun testMergeDisjointTransactionsPreservesBoth() {
        val local = JSONObject().apply {
            put("transactions", JSONArray().apply {
                put(JSONObject().apply {
                    put("id", 1L)
                    put("amount", 50.0)
                    put("category", "FOOD")
                    put("timestamp", 1000L)
                    put("accountId", 10L)
                    put("description", "Lunch")
                })
            })
        }

        val remote = JSONObject().apply {
            put("transactions", JSONArray().apply {
                put(JSONObject().apply {
                    put("id", 2L)
                    put("amount", 20.0)
                    put("category", "TRANSPORT")
                    put("timestamp", 2000L)
                    put("accountId", 10L)
                    put("description", "Bus")
                })
            })
        }

        val result = SyncMergeEngine.merge(local, remote)
        assertTrue(result.localChanged)
        assertTrue(result.remoteChanged)

        val txArr = result.mergedJson.getJSONArray("transactions")
        assertEquals(2, txArr.length())
        // Should be sorted by timestamp descending
        assertEquals("Bus", txArr.getJSONObject(0).getString("description"))
        assertEquals("Lunch", txArr.getJSONObject(1).getString("description"))
    }

    @Test
    fun testMergeDuplicateTransactionsDeduplicates() {
        val txJson = JSONObject().apply {
            put("id", 1L)
            put("amount", 50.0)
            put("category", "FOOD")
            put("timestamp", 1000L)
            put("accountId", 10L)
            put("description", "Lunch")
        }

        val local = JSONObject().apply {
            put("transactions", JSONArray().apply { put(txJson) })
        }
        val remote = JSONObject().apply {
            put("transactions", JSONArray().apply { put(JSONObject(txJson.toString())) })
        }

        val result = SyncMergeEngine.merge(local, remote)
        val txArr = result.mergedJson.getJSONArray("transactions")
        assertEquals(1, txArr.length())
        assertEquals("Lunch", txArr.getJSONObject(0).getString("description"))
    }

    @Test
    fun testMergeAccountsUnion() {
        val local = JSONObject().apply {
            put("accounts", JSONArray().apply {
                put(JSONObject().apply {
                    put("id", 1L)
                    put("name", "Cash")
                    put("balance", 100.0)
                })
            })
        }

        val remote = JSONObject().apply {
            put("accounts", JSONArray().apply {
                put(JSONObject().apply {
                    put("id", 2L)
                    put("name", "Bank")
                    put("balance", 500.0)
                })
            })
        }

        val result = SyncMergeEngine.merge(local, remote)
        val accArr = result.mergedJson.getJSONArray("accounts")
        assertEquals(2, accArr.length())
    }

    @Test
    fun testDeletedSubscriptionStaysDeletedAfterSyncWithOlderRemote() {
        val context = RuntimeEnvironment.getApplication()
        val initialRemote = JSONObject("""{
            "creditCardSourceTransfersReconciled": true,
            "nextAccountId": 2,
            "nextTransactionId": 1,
            "nextSubscriptionId": 6,
            "nextDiscountShopId": 1,
            "accounts": [{"id": 1, "name": "Card", "type": "CC", "balance": 0.0}],
            "transactions": [],
            "budgets": [],
            "subscriptions": [{
                "id": 5,
                "name": "Netflix",
                "amount": 78.0,
                "category": "Entertainment",
                "frequency": "Monthly",
                "interval": 1,
                "nextPaymentDate": 1700000000000,
                "accountId": 1,
                "isPaid": false,
                "isAutoPaid": true,
                "updatedAt": 1000
            }],
            "categoryLimits": {},
            "savedAspects": [],
            "discountShops": [],
            "notificationTemplates": []
        }""")
        InMemoryDatabase.applySyncedData(context, initialRemote)
        val sub = InMemoryDatabase.subscriptions.value.single()
        InMemoryDatabase.deleteSubscription(sub)
        InMemoryDatabase.reloadAfterFullRestore(context)

        assertTrue(InMemoryDatabase.subscriptions.value.isEmpty())
        val localAfterDelete = InMemoryDatabase.snapshotForBackup()
        val mergeWithOlderDrive = SyncMergeEngine.merge(localAfterDelete, initialRemote)

        assertFalse(mergeWithOlderDrive.localChanged)
        assertTrue(mergeWithOlderDrive.remoteChanged)
        assertEquals(0, mergeWithOlderDrive.mergedJson.getJSONArray("subscriptions").length())
        assertTrue(mergeWithOlderDrive.mergedJson.getJSONObject("subscriptionDeletions").optLong("5", 0L) > 1000L)
        assertTrue(mergeWithOlderDrive.mergedJson.getLong("nextSubscriptionId") >= 6L)

        // Another device holding the older copy should delete it when syncing with the updated Drive copy.
        val otherDeviceMerge = SyncMergeEngine.merge(initialRemote, mergeWithOlderDrive.mergedJson)
        assertTrue(otherDeviceMerge.localChanged)
        assertFalse(otherDeviceMerge.remoteChanged)
        assertEquals(0, otherDeviceMerge.mergedJson.getJSONArray("subscriptions").length())
    }

    @Test
    fun testNewerSubscriptionEditWinsOverOlderDeletion() {
        val localDeleted = JSONObject().apply {
            put("subscriptions", JSONArray())
            put("subscriptionDeletions", JSONObject().put("7", 2000L))
            put("nextSubscriptionId", 8L)
        }
        val remoteEdited = JSONObject().apply {
            put("subscriptions", JSONArray().put(JSONObject().apply {
                put("id", 7L)
                put("name", "Spotify")
                put("amount", 68.0)
                put("category", "Entertainment")
                put("frequency", "Monthly")
                put("interval", 1)
                put("nextPaymentDate", 1700000000000L)
                put("accountId", 1L)
                put("updatedAt", 3000L)
            }))
            put("nextSubscriptionId", 8L)
        }

        val result = SyncMergeEngine.merge(localDeleted, remoteEdited)
        assertTrue(result.localChanged)
        assertTrue(result.remoteChanged)
        val mergedSubs = result.mergedJson.getJSONArray("subscriptions")
        assertEquals(1, mergedSubs.length())
        assertEquals("Spotify", mergedSubs.getJSONObject(0).getString("name"))
    }
}
