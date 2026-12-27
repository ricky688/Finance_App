package com.example.vibefinance.ui.home

import com.example.vibefinance.data.entity.TransactionEntity
import com.example.vibefinance.util.SyncMergeEngine
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HomeAndSyncReimbursementFixTest {

    private val zone = ZoneId.systemDefault()
    private val today = LocalDate.of(2026, 12, 24)
    private fun at(day: LocalDate) = day.atStartOfDay(zone).toInstant().toEpochMilli() + 3_600_000L

    @Test
    fun spendingTrendAndCategorySlicesAndHeatmapNetReimbursements() {
        val expense = TransactionEntity(1, 47.50, "Food", at(today), accountId = 1L)
        val payback = TransactionEntity(2, -48.00, "Food", at(today), accountId = 2L, reimbursementOf = 1L)
        val transport = TransactionEntity(3, 20.00, "Transport", at(today), accountId = 1L)
        val list = listOf(expense, payback, transport)

        // Food nets to 0.0 (dropped from donut, never negative); Transport stays 20.0
        val slices = dailySlices(list, today, zone, month = false)
        assertEquals(1, slices.size)
        assertEquals("Transport", slices.single().name)
        assertEquals(20.0, slices.single().amount, 0.01)

        // Trend day clamps Food (47.50 - 48.00 = -0.50) + Transport (20.00) = 19.50
        val trend = spendingTrendDays(list, listOf(today), zone).single()
        assertEquals(19.50, trend.daily, 0.01)

        // Heatmap matches net spending (19.50) and counts only non-reimbursement expenses (2)
        val cell = HeatmapCalculator.calculate(list, dailyBudget = 100.0, today = today, weeksCount = 2)
            .weeks.flatten().first { it.date == today }
        assertEquals(19.50, cell.spent, 0.01)
        assertEquals(2, cell.transactionsCount)
    }

    @Test
    fun syncMergeUpdatesSamePeriodBudgetAndExistingSubscriptionByUpdatedAt() {
        val decStart = at(LocalDate.of(2026, 12, 1))
        val novStart = at(LocalDate.of(2026, 11, 1))
        val local = JSONObject().apply {
            put("accounts", JSONArray())
            put("transactions", JSONArray())
            put("budgets", JSONArray().put(JSONObject().apply {
                put("id", "ACTIVE_PERIOD"); put("totalBudgetAmount", 3000.0)
                put("startDate", decStart); put("endDate", decStart + 86_400_000L * 30); put("updatedAt", 100L)
            }))
            put("subscriptions", JSONArray().put(JSONObject().apply {
                put("id", 5L); put("name", "Spotify"); put("amount", 68.0); put("updatedAt", 100L)
            }))
        }
        val remoteNewerSamePeriod = JSONObject(local.toString()).apply {
            getJSONArray("budgets").getJSONObject(0).put("totalBudgetAmount", 4500.0).put("updatedAt", 200L)
            getJSONArray("subscriptions").getJSONObject(0)
                .put("iconPackageName", "com.spotify.music")
                .put("billingChannel", "GOOGLE_PLAY")
                .put("updatedAt", 200L)
        }
        val merged = SyncMergeEngine.merge(local, remoteNewerSamePeriod)
        assertTrue(merged.localChanged)
        assertEquals(4500.0, merged.mergedJson.getJSONArray("budgets").getJSONObject(0).getDouble("totalBudgetAmount"), 0.0)
        assertEquals("com.spotify.music", merged.mergedJson.getJSONArray("subscriptions").getJSONObject(0).getString("iconPackageName"))
        assertEquals("GOOGLE_PLAY", merged.mergedJson.getJSONArray("subscriptions").getJSONObject(0).getString("billingChannel"))

        // Older period with a higher updatedAt must not overwrite a newer period.
        val remoteOldPeriod = JSONObject(local.toString()).apply {
            getJSONArray("budgets").getJSONObject(0).put("startDate", novStart).put("updatedAt", 999L)
        }
        val keptNewerPeriod = SyncMergeEngine.merge(local, remoteOldPeriod)
        assertEquals(decStart, keptNewerPeriod.mergedJson.getJSONArray("budgets").getJSONObject(0).getLong("startDate"))
    }
}
