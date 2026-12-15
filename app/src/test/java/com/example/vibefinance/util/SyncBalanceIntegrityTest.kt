package com.example.vibefinance.util

import com.example.vibefinance.data.BatchTransactionOperation
import com.example.vibefinance.data.InMemoryDatabase
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28, 34])
class SyncBalanceIntegrityTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private fun fixture() = JSONObject("""{
      "creditCardSourceTransfersReconciled":true,
      "nextAccountId":40,"nextTransactionId":100,"nextSubscriptionId":20,"nextDiscountShopId":30,
      "accounts":[{"id":1,"name":"Card","type":"CC","balance":37.25},
                  {"id":2,"name":"Wallet","type":"DEBIT","balance":123.45}],
      "transactions":[{"id":1,"amount":300,"category":"Transfer","timestamp":1000,
                       "accountId":1,"toAccountId":2,"description":"Top up"}],
      "subscriptions":[],"budgets":[],"categoryLimits":{},
      "savedAspects":["Custom"],"discountShops":[],"notificationTemplates":[],
      "futureMetadata":{"preserve":true}
    }""")

    @Test fun mergePreservesLocalMetadataAndHighWaterCountersWithoutMutatingInputs() {
        val local = fixture()
        val remote = JSONObject(local.toString()).put("creditCardSourceTransfersReconciled", false)
            .put("nextTransactionId", 500).put("savedAspects", JSONArray().put("Remote"))
        val before = local.toString()
        val merged = SyncMergeEngine.merge(local, remote).mergedJson
        assertTrue(merged.getBoolean("creditCardSourceTransfersReconciled"))
        assertEquals("Custom", merged.getJSONArray("savedAspects").getString(0))
        assertTrue(merged.has("discountShops")); assertTrue(merged.has("notificationTemplates"))
        assertTrue(merged.getJSONObject("futureMetadata").getBoolean("preserve"))
        assertEquals(40L, merged.getLong("nextAccountId"))
        assertEquals(500L, merged.getLong("nextTransactionId"))
        assertEquals(20L, merged.getLong("nextSubscriptionId"))
        assertEquals(30L, merged.getLong("nextDiscountShopId"))
        merged.getJSONObject("futureMetadata").put("preserve", false)
        assertEquals(before, local.toString())
    }

    @Test fun repeatedChangedMergesAndRelaunchNeverReplayHistoricalTransferCorrection() {
        var local = fixture()
        repeat(3) { round ->
            val remote = JSONObject(local.toString())
            remote.getJSONArray("transactions").put(JSONObject().put("id", 10 + round)
                .put("amount", 0).put("timestamp", 2000 + round).put("accountId", 2)
                .put("category", "Other").put("description", "Remote fixture $round"))
            val result = SyncMergeEngine.merge(local, remote)
            assertTrue(result.localChanged)
            InMemoryDatabase.applySyncedData(context, result.mergedJson)
            InMemoryDatabase.reloadAfterFullRestore(context)
            assertEquals(37.25, InMemoryDatabase.accounts.value.first { it.id == 1L }.balance, 0.001)
            assertEquals(123.45, InMemoryDatabase.accounts.value.first { it.id == 2L }.balance, 0.001)
            local = InMemoryDatabase.snapshotForBackup()
            assertEquals(2 + round, InMemoryDatabase.transactions.value.size)
            assertTrue(local.getBoolean("creditCardSourceTransfersReconciled"))
        }
    }

    @Test fun missingOrFalseMigrationMarkerRejectsBeforeAnyDiskOrStateChange() {
        InMemoryDatabase.applySyncedData(context, fixture())
        val file = File(context.filesDir, "vibefinance_data.json")
        val bytes = file.readBytes()
        for (missing in listOf(true, false)) {
            val unsafe = fixture()
            if (missing) unsafe.remove("creditCardSourceTransfersReconciled")
            else unsafe.put("creditCardSourceTransfersReconciled", false)
            try {
                InMemoryDatabase.applySyncedData(context, unsafe)
                fail("Unsafe sync snapshot must be rejected")
            } catch (_: IllegalArgumentException) { }
            assertArrayEquals(bytes, file.readBytes())
            assertEquals(37.25, InMemoryDatabase.accounts.value.first { it.id == 1L }.balance, 0.001)
        }
    }

    @Test fun deletionPersistsAndOlderDriveCopyCannotRestoreTheTransfer() {
        val olderDriveCopy = fixture()
        InMemoryDatabase.applySyncedData(context, olderDriveCopy)
        val tx = InMemoryDatabase.transactions.value.single()
        val undo = requireNotNull(InMemoryDatabase.batchTransactions(listOf(tx), BatchTransactionOperation.Delete))
        InMemoryDatabase.reloadAfterFullRestore(context)

        val deleted = InMemoryDatabase.snapshotForBackup()
        val outgoing = SyncMergeEngine.merge(deleted, olderDriveCopy)
        assertFalse(outgoing.localChanged)
        assertTrue(outgoing.remoteChanged)
        assertEquals(0, outgoing.mergedJson.getJSONArray("transactions").length())

        val incoming = SyncMergeEngine.merge(olderDriveCopy, outgoing.mergedJson)
        assertTrue(incoming.localChanged)
        val accounts = incoming.mergedJson.getJSONArray("accounts")
        assertEquals(-262.75, accounts.getJSONObject(0).getDouble("balance"), 0.001)
        assertEquals(-176.55, accounts.getJSONObject(1).getDouble("balance"), 0.001)
        assertFalse(SyncMergeEngine.merge(incoming.mergedJson, olderDriveCopy).localChanged)

        InMemoryDatabase.restoreTransactionBatch(undo)
        val restored = SyncMergeEngine.merge(deleted, InMemoryDatabase.snapshotForBackup())
        assertEquals(1, restored.mergedJson.getJSONArray("transactions").length())
        assertEquals(37.25, restored.mergedJson.getJSONArray("accounts").getJSONObject(0).getDouble("balance"), 0.001)
    }

    @Test fun newerEditWinsOverOlderDeleteAndUnrelatedRecordsKeepTheirOwnIds() {
        val base = fixture()
        val row = base.getJSONArray("transactions").getJSONObject(0)
        val key = TransactionSyncMetadata.revisions(listOf(row)).getValue(1L).key
        val deletion = JSONObject(base.toString()).put("transactions", JSONArray())
            .put(TransactionSyncMetadata.DELETIONS, JSONObject().put(key, 2000L))
        val edit = JSONObject(base.toString())
        val rows = edit.getJSONArray("transactions")
        rows.getJSONObject(0).put(TransactionSyncMetadata.KEY, key)
            .put(TransactionSyncMetadata.MODIFIED_AT, 3000L).put("description", "New description")

        val concurrent = JSONObject(base.toString())
        concurrent.getJSONArray("transactions").getJSONObject(0)
            .put("description", "Independent record").put("amount", 50.0)
        val local = SyncMergeEngine.merge(deletion, concurrent).mergedJson
        val merged = SyncMergeEngine.merge(local, edit)
        val records = TransactionSyncMetadata.rows(merged.mergedJson.getJSONArray("transactions"))
        assertEquals(setOf("New description", "Independent record"), records.map { it.getString("description") }.toSet())
        assertEquals(2, records.map { it.getLong("id") }.distinct().size)
        assertTrue(merged.mergedJson.getLong("nextTransactionId") > records.maxOf { it.getLong("id") })
    }

    @Test fun legacyAndVersionedCopiesFoldIntoOneWithoutDoubleCountingBalance() {
        val cashFixture = JSONObject("""{
          "creditCardSourceTransfersReconciled":true,
          "nextAccountId":10,"nextTransactionId":100,"nextSubscriptionId":10,"nextDiscountShopId":10,
          "accounts":[{"id":1,"name":"Cash","type":"CASH","balance":1000.0}],
          "transactions":[
            {"id":1,"amount":500.0,"category":"家用","timestamp":1796236200000,"accountId":1,"description":"Purchase","isExcludedFromDailyBudget":true},
            {"id":2,"amount":-280.0,"category":"薪資收入","timestamp":1795858680000,"accountId":1,"description":"Purchase","isExcludedFromDailyBudget":false}
          ],
          "subscriptions":[],"budgets":[],"categoryLimits":{},
          "savedAspects":[],"discountShops":[],"notificationTemplates":[]
        }""")
        val versionedCopy = JSONObject(cashFixture.toString()).apply {
            val txs = getJSONArray("transactions")
            txs.getJSONObject(0)
                .put(TransactionSyncMetadata.KEY, "11111111-1111-4111-8111-111111111111")
                .put(TransactionSyncMetadata.MODIFIED_AT, 5000L)
            txs.getJSONObject(1)
                .put(TransactionSyncMetadata.KEY, "22222222-2222-4222-8222-222222222222")
                .put(TransactionSyncMetadata.MODIFIED_AT, 6000L)
        }

        // Direction 1: versioned local + legacy remote
        val merged1 = SyncMergeEngine.merge(versionedCopy, cashFixture)
        assertEquals(2, merged1.mergedJson.getJSONArray("transactions").length())
        assertEquals(1000.0, merged1.mergedJson.getJSONArray("accounts").getJSONObject(0).getDouble("balance"), 0.001)

        // Direction 2: legacy local + versioned remote
        val merged2 = SyncMergeEngine.merge(cashFixture, versionedCopy)
        assertEquals(2, merged2.mergedJson.getJSONArray("transactions").length())
        assertEquals(1000.0, merged2.mergedJson.getJSONArray("accounts").getJSONObject(0).getDouble("balance"), 0.001)
    }

    @Test fun safeDuplicateCleanupRemovesExactDuplicatesWithoutChangingBalances() {
        val duplicated = JSONObject("""{
          "creditCardSourceTransfersReconciled":true,
          "nextAccountId":10,"nextTransactionId":100,"nextSubscriptionId":10,"nextDiscountShopId":10,
          "accounts":[{"id":1,"name":"Cash","type":"CASH","balance":1500.0}],
          "transactions":[
            {"id":1,"amount":500.0,"category":"家用","timestamp":1796236200000,"accountId":1,"description":"Purchase","isExcludedFromDailyBudget":true,"syncKey":"11111111-1111-4111-8111-111111111111","syncModifiedAt":5000},
            {"id":2,"amount":500.0,"category":"家用","timestamp":1796236200000,"accountId":1,"description":"Purchase","isExcludedFromDailyBudget":true,"syncKey":"33333333-3333-4333-8333-333333333333","syncModifiedAt":0},
            {"id":3,"amount":-280.0,"category":"薪資收入","timestamp":1795858680000,"accountId":1,"description":"Purchase","isExcludedFromDailyBudget":false,"syncKey":"22222222-2222-4222-8222-222222222222","syncModifiedAt":6000},
            {"id":4,"amount":-280.0,"category":"薪資收入","timestamp":1795858680000,"accountId":1,"description":"Purchase","isExcludedFromDailyBudget":false,"syncKey":"44444444-4444-4444-8444-444444444444","syncModifiedAt":0}
          ],
          "subscriptions":[],"budgets":[],"categoryLimits":{},
          "savedAspects":[],"discountShops":[],"notificationTemplates":[]
        }""")
        InMemoryDatabase.applySyncedData(context, duplicated)
        assertEquals(2, InMemoryDatabase.findExactDuplicateTransactionIds().size)

        val removed = InMemoryDatabase.removeExactDuplicatesWithoutChangingBalances()
        assertEquals(2, removed)
        assertEquals(2, InMemoryDatabase.transactions.value.size)
        assertEquals(1500.0, InMemoryDatabase.accounts.value.first { it.id == 1L }.balance, 0.001)
        assertEquals(0, InMemoryDatabase.findExactDuplicateTransactionIds().size)

        // Syncing against the old duplicated Drive copy must not bring duplicates back or drift balance
        val afterSync = SyncMergeEngine.merge(InMemoryDatabase.snapshotForBackup(), duplicated)
        assertEquals(2, afterSync.mergedJson.getJSONArray("transactions").length())
        assertEquals(1500.0, afterSync.mergedJson.getJSONArray("accounts").getJSONObject(0).getDouble("balance"), 0.001)
    }
}
