package com.example.vibefinance.data.investment

import android.content.Context
import com.example.vibefinance.data.InMemoryDatabase
import com.example.vibefinance.data.currency.ExchangeRateRepository
import com.example.vibefinance.data.entity.AccountType
import com.example.vibefinance.util.InvestmentValuationEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.math.abs

/**
 * Fetches live/cached investment quotes for all linked holdings and silently updates
 * AccountType.INVESTMENT account balances without creating spending transactions.
 */
object InvestmentQuoteSyncEngine {

    internal fun shouldAutoSync(settings: InvestmentSettingsState, holdings: List<InvestmentHolding>): Boolean {
        if (holdings.isEmpty()) return false
        // Respect explicit user opt-out in Settings after accepting disclaimer; otherwise sync linked holdings.
        if (settings.disclaimerAccepted && !settings.quoteSyncEnabled) return false
        return true
    }

    suspend fun syncAllLinkedAccounts(
        context: Context,
        forceRefresh: Boolean = false,
    ): Int = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        InvestmentHoldingsStore.initialize(appCtx)
        val holdings = InvestmentHoldingsStore.holdings.value
        val settings = InvestmentHoldingsStore.settings.value
        if (!forceRefresh && !shouldAutoSync(settings, holdings)) return@withContext 0

        val quoteRepo = InvestmentQuoteRepository.getInstance(appCtx)
        val uniqueTracked = holdings
            .filter { it.assetClass != InvestmentAssetClass.MANUAL && it.canonicalSymbol.isNotBlank() }
            .distinctBy { it.canonicalSymbol.trim().uppercase(Locale.ROOT) }
        uniqueTracked.forEach { holding ->
            runCatching {
                quoteRepo.loadQuote(holding.canonicalSymbol, holding.assetClass, forceRefresh = forceRefresh)
            }
        }
        recalculateAccountBalances(appCtx)
    }

    suspend fun recalculateAccountBalances(context: Context): Int = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        InvestmentHoldingsStore.initialize(appCtx)
        val holdings = InvestmentHoldingsStore.holdings.value
        if (holdings.isEmpty()) return@withContext 0

        val quoteRepo = InvestmentQuoteRepository.getInstance(appCtx)
        val fxRepo = ExchangeRateRepository(File(appCtx.cacheDir, "exchange_rates"))
        val usdToHkd = runCatching { fxRepo.load("USD", forceRefresh = false).quote?.rateToHkd }
            .getOrNull()?.takeIf { it.isFinite() && it > 0.0 } ?: 7.8

        var updatedCount = 0
        val holdingsByAccount = holdings.groupBy { it.accountId }
        val investmentAccounts = InMemoryDatabase.accounts.value.filter { it.type == AccountType.INVESTMENT }
        for (account in investmentAccounts) {
            val accountHoldings = holdingsByAccount[account.id].orEmpty()
            if (accountHoldings.isEmpty()) continue
            var hasResolvedPrice = false
            val valuations = accountHoldings.map { h ->
                val quote = quoteRepo.getCachedQuote(h.canonicalSymbol)
                if (quote != null || (h.manualUnitPrice != null && h.manualUnitPrice > 0.0)) {
                    hasResolvedPrice = true
                }
                val currency = quote?.quoteCurrency ?: h.manualCurrency
                val fx = if (currency.equals("HKD", ignoreCase = true)) 1.0 else usdToHkd
                InvestmentValuationEngine.evaluate(h, quote, fxRateToHkd = fx)
            }
            if (!hasResolvedPrice) continue
            val totalHkd = InvestmentValuationEngine.sumMarketValueHkd(valuations)
            if (totalHkd > 0.0 && abs(totalHkd - account.balance) >= 0.01) {
                InMemoryDatabase.updateAccount(account.copy(balance = totalHkd))
                updatedCount++
            }
        }
        updatedCount
    }
}
