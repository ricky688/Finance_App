package com.example.vibefinance.util

import com.example.vibefinance.data.investment.InvestmentAssetClass
import com.example.vibefinance.data.investment.InvestmentHolding
import com.example.vibefinance.data.investment.InvestmentQuote
import com.example.vibefinance.data.investment.InvestmentQuoteRepository
import com.example.vibefinance.data.investment.QuoteProviderId
import com.example.vibefinance.data.investment.SymbolNormalizer
import java.util.Locale

/**
 * Parses Google Finance price alert notifications pushed by the Google App
 * (`com.google.android.googlequicksearchbox`).
 *
 * Verified real-world formats:
 * - Title: "MSFT is down 4.0%" / "NVDA is up 3.2%" / "0700.HK 上漲 2.1%"
 * - Text:  "📉 Microsoft Corp fell to $448.27 today"
 *          "📈 NVIDIA Corp rose to $142.50 today"
 *          "騰訊控股今日升至 HK$412.60"
 */
object GoogleFinanceNotificationParser {
    const val GOOGLE_APP_PACKAGE = "com.google.android.googlequicksearchbox"

    private val titleTickerRegex = Regex(
        """^\s*(?:[📈📉]\s*)?([A-Z0-9]{1,6}(?:\.[A-Z]{1,3})?)\s+(?:is\s+(?:up|down)|rose|fell|gained|dropped|上漲|下跌|上升|下降|升|跌)\s+([0-9]+(?:\.[0-9]+)?)%""",
        RegexOption.IGNORE_CASE
    )

    private val directionDownRegex = Regex(
        """\b(?:down|fell|dropped)\b|下跌|下降|跌""",
        RegexOption.IGNORE_CASE
    )

    private val explicitPriceRegex = Regex(
        """(?:to|at|reached|hit|至|報|為)\s*(HK\$|US\$|NT\$|CN¥|RMB|HKD|USD|EUR|GBP|JPY|\$|€|£|¥)\s*([0-9][0-9,]*(?:\.[0-9]{1,4})?)""",
        RegexOption.IGNORE_CASE
    )

    private val fallbackCurrencyPriceRegex = Regex(
        """(HK\$|US\$|NT\$|HKD|USD|\$|€|£|¥)\s*([0-9][0-9,]*(?:\.[0-9]{1,4})?)"""
    )

    fun isGoogleFinancePackage(packageName: String): Boolean =
        packageName.equals(GOOGLE_APP_PACKAGE, ignoreCase = true)

    fun parse(
        packageName: String,
        title: String,
        text: String,
        trackedHoldings: List<InvestmentHolding>,
        timestampMillis: Long = System.currentTimeMillis(),
    ): InvestmentQuote? {
        if (!isGoogleFinancePackage(packageName)) return null
        val combined = "$title\n$text"
        val titleMatch = titleTickerRegex.find(title)
        val priceMatch = (explicitPriceRegex.find(text)
            ?: explicitPriceRegex.find(combined)
            ?: if (titleMatch != null) fallbackCurrencyPriceRegex.find(text) else null)
            ?: return null

        val rawCurrencyToken = priceMatch.groupValues[1].uppercase(Locale.ROOT)
        val rawPrice = priceMatch.groupValues[2].replace(",", "").toDoubleOrNull() ?: return null
        if (!rawPrice.isFinite() || rawPrice <= 0.0 || rawPrice > 100_000_000.0) return null

        val rawChangePct = titleMatch?.groupValues?.getOrNull(2)?.toDoubleOrNull()?.let { pct ->
            if (directionDownRegex.containsMatchIn(title)) -pct else pct
        }

        // Match against tracked holdings first (by ticker in title or display name in text).
        val titleSymbolCandidate = titleMatch?.groupValues?.getOrNull(1)?.uppercase(Locale.ROOT)
        val matchedHolding = matchTrackedHolding(
            titleSymbol = titleSymbolCandidate,
            combinedText = combined,
            trackedHoldings = trackedHoldings,
        )

        val (canonicalSymbol, assetClass) = when {
            matchedHolding != null -> matchedHolding.canonicalSymbol to matchedHolding.assetClass
            titleSymbolCandidate != null -> SymbolNormalizer.normalize(titleSymbolCandidate)
            else -> return null
        }

        val currency = resolveCurrency(rawCurrencyToken, canonicalSymbol, assetClass)
        return InvestmentQuote(
            canonicalSymbol = canonicalSymbol,
            assetClass = assetClass,
            unitPrice = rawPrice,
            quoteCurrency = currency,
            quoteDate = InvestmentQuoteRepository.isoDate(timestampMillis),
            fetchedAtMillis = timestampMillis,
            provider = QuoteProviderId.GOOGLE_FINANCE_NOTIFICATION,
            isDelayedOrEod = false,
            changePercent = rawChangePct,
        )
    }

    private fun matchTrackedHolding(
        titleSymbol: String?,
        combinedText: String,
        trackedHoldings: List<InvestmentHolding>,
    ): InvestmentHolding? {
        if (trackedHoldings.isEmpty()) return null
        if (titleSymbol != null) {
            val (normalizedTitle, _) = SymbolNormalizer.normalize(titleSymbol)
            trackedHoldings.firstOrNull {
                it.canonicalSymbol.equals(titleSymbol, ignoreCase = true) ||
                    it.canonicalSymbol.equals(normalizedTitle, ignoreCase = true) ||
                    it.canonicalSymbol.removeSuffix(".HK").trimStart('0') == titleSymbol.removeSuffix(".HK").trimStart('0')
            }?.let { return it }
        }
        val lowerCombined = combinedText.lowercase(Locale.ROOT)
        return trackedHoldings.firstOrNull { holding ->
            val symLower = holding.canonicalSymbol.lowercase(Locale.ROOT)
            val nameLower = holding.displayName.lowercase(Locale.ROOT)
            Regex("""\b${Regex.escape(symLower)}\b""").containsMatchIn(lowerCombined) ||
                (nameLower.length >= 3 && lowerCombined.contains(nameLower))
        }
    }

    private fun resolveCurrency(
        token: String,
        canonicalSymbol: String,
        assetClass: InvestmentAssetClass,
    ): String = when (token) {
        "HK$", "HKD" -> "HKD"
        "US$", "USD" -> "USD"
        "NT$" -> "TWD"
        "CN¥", "RMB" -> "CNY"
        "€" -> "EUR"
        "£" -> "GBP"
        "¥" -> "JPY"
        "$" -> SymbolNormalizer.defaultCurrencyFor(canonicalSymbol, assetClass)
        else -> SymbolNormalizer.defaultCurrencyFor(canonicalSymbol, assetClass)
    }
}
