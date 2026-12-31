package com.example.vibefinance.service

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.vibefinance.data.InMemoryDatabase
import com.example.vibefinance.data.investment.InvestmentQuoteSyncEngine

class InvestmentQuoteSyncWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            InMemoryDatabase.ensureInitialized(applicationContext)
            InvestmentQuoteSyncEngine.syncAllLinkedAccounts(applicationContext, forceRefresh = false)
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}
