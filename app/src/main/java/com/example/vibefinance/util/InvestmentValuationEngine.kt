package com.example.vibefinance.util

import com.example.vibefinance.data.investment.HoldingValuation
import com.example.vibefinance.data.investment.InvestmentAssetClass
import com.example.vibefinance.data.investment.InvestmentHolding
import com.example.vibefinance.data.investment.InvestmentQuote
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Pure BigDecimal valuation calculator for investment holdings.
 * Strictly isolated from daily budget and transaction ledger calculations.
 */
object InvestmentValuationEngine {

    fun evaluate(
        holding: InvestmentHolding,
        quote: InvestmentQuote?,
        fxRateToHkd: Double = 1.0,
        isOffline: Boolean = false,
    ): HoldingValuation {
        val useManual = holding.assetClass == InvestmentAssetClass.MANUAL ||
            (holding.manualUnitPrice != null && holding.manualUnitPrice > 0.0 && quote == null)
        val unitPrice = when {
            useManual -> holding.manualUnitPrice ?: 0.0
            quote != null -> quote.unitPrice
            holding.manualUnitPrice != null && holding.manualUnitPrice > 0.0 -> holding.manualUnitPrice
            else -> 0.0
        }
        val quoteCurrency = when {
            useManual -> holding.manualCurrency
            quote != null -> quote.quoteCurrency
            else -> holding.manualCurrency
        }
        val effectiveFx = if (quoteCurrency.equals("HKD", ignoreCase = true)) {
            1.0
        } else {
            fxRateToHkd.takeIf { it.isFinite() && it > 0.0 } ?: 7.8
        }

        val qtyBd = BigDecimal.valueOf(holding.quantity)
        val priceBd = BigDecimal.valueOf(unitPrice)
        val fxBd = BigDecimal.valueOf(effectiveFx)

        val marketQuoteBd = qtyBd.multiply(priceBd).setScale(2, RoundingMode.HALF_UP)
        val marketHkdBd = marketQuoteBd.multiply(fxBd).setScale(2, RoundingMode.HALF_UP)

        val avgCost = holding.averageCost?.takeIf { it.isFinite() && it > 0.0 }
        val (pnlHkd, pnlPct) = if (avgCost != null && holding.quantity > 0.0 && unitPrice > 0.0) {
            val costQuoteBd = qtyBd.multiply(BigDecimal.valueOf(avgCost))
            val costHkdBd = costQuoteBd.multiply(fxBd).setScale(2, RoundingMode.HALF_UP)
            val diffHkd = marketHkdBd.subtract(costHkdBd).setScale(2, RoundingMode.HALF_UP).toDouble()
            val pct = if (costQuoteBd > BigDecimal.ZERO) {
                marketQuoteBd.subtract(costQuoteBd)
                    .divide(costQuoteBd, 6, RoundingMode.HALF_UP)
                    .multiply(BigDecimal.valueOf(100))
                    .setScale(2, RoundingMode.HALF_UP)
                    .toDouble()
            } else {
                0.0
            }
            diffHkd to pct
        } else {
            null to null
        }

        return HoldingValuation(
            holding = holding,
            quote = quote,
            unitPriceInQuoteCurrency = unitPrice,
            quoteCurrency = quoteCurrency,
            marketValueInQuoteCurrency = marketQuoteBd.toDouble(),
            marketValueInHkd = marketHkdBd.toDouble(),
            fxRateToHkd = effectiveFx,
            unrealizedPnlInHkd = pnlHkd,
            unrealizedPnlPercent = pnlPct,
            isStaleOrOffline = isOffline || (quote == null && !useManual),
        )
    }

    fun sumMarketValueHkd(valuations: List<HoldingValuation>): Double {
        return valuations.fold(BigDecimal.ZERO) { acc, v ->
            acc.add(BigDecimal.valueOf(v.marketValueInHkd))
        }.setScale(2, RoundingMode.HALF_UP).toDouble()
    }
}
