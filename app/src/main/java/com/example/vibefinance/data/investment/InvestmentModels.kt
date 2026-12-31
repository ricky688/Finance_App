package com.example.vibefinance.data.investment

import java.util.Locale
import java.util.UUID

enum class InvestmentAssetClass {
    HK_EQUITY,
    US_EQUITY,
    ETF,
    CRYPTO,
    MANUAL,
}

enum class QuoteProviderId {
    YAHOO_FINANCE,
    STOOQ_EOD,
    COINGECKO,
    BINANCE_PUBLIC,
    TWELVE_DATA,
    FINNHUB,
    GOOGLE_FINANCE_NOTIFICATION,
    MANUAL,
}

data class InvestmentQuote(
    val canonicalSymbol: String,
    val assetClass: InvestmentAssetClass,
    val unitPrice: Double,
    val quoteCurrency: String,
    val quoteDate: String,
    val fetchedAtMillis: Long,
    val provider: QuoteProviderId,
    val isDelayedOrEod: Boolean = true,
    val changePercent: Double? = null,
) {
    init {
        require(canonicalSymbol.isNotBlank() && canonicalSymbol.length <= 24)
        require(unitPrice.isFinite() && unitPrice > 0.0 && unitPrice <= 100_000_000.0)
        require(quoteCurrency.length == 3)
        require(fetchedAtMillis >= 0L)
    }
}

data class InvestmentQuoteResult(
    val quote: InvestmentQuote?,
    val offline: Boolean = false,
    val rateLimited: Boolean = false,
    val requiresApiKey: Boolean = false,
)

data class InvestmentHolding(
    val id: String = UUID.randomUUID().toString(),
    val accountId: Long,
    val canonicalSymbol: String,
    val displayName: String,
    val assetClass: InvestmentAssetClass,
    val quantity: Double,
    val averageCost: Double? = null,
    val manualUnitPrice: Double? = null,
    val manualCurrency: String = "HKD",
    val updatedAtMillis: Long = System.currentTimeMillis(),
) : java.io.Serializable {
    init {
        require(canonicalSymbol.isNotBlank())
        require(quantity.isFinite() && quantity >= 0.0)
    }
}

data class InvestmentSymbolSuggestion(
    val canonicalSymbol: String,
    val displayName: String,
    val assetClass: InvestmentAssetClass,
    val quoteCurrency: String,
    val isRemote: Boolean = false,
)

data class InvestmentSettingsState(
    val quoteSyncEnabled: Boolean = false,
    val disclaimerAccepted: Boolean = false,
    val preferredEquityProvider: QuoteProviderId = QuoteProviderId.YAHOO_FINANCE,
    val googleFinanceInterceptionEnabled: Boolean = false,
    val hasTwelveDataKey: Boolean = false,
    val hasFinnhubKey: Boolean = false,
)

data class HoldingValuation(
    val holding: InvestmentHolding,
    val quote: InvestmentQuote?,
    val unitPriceInQuoteCurrency: Double,
    val quoteCurrency: String,
    val marketValueInQuoteCurrency: Double,
    val marketValueInHkd: Double,
    val fxRateToHkd: Double,
    val unrealizedPnlInHkd: Double?,
    val unrealizedPnlPercent: Double?,
    val isStaleOrOffline: Boolean,
)

object SymbolNormalizer {
    private val cryptoIdMap = mapOf(
        "BTC" to "bitcoin",
        "ETH" to "ethereum",
        "SOL" to "solana",
        "USDT" to "tether",
        "USDC" to "usd-coin",
        "BNB" to "binancecoin",
        "XRP" to "ripple",
        "ADA" to "cardano",
        "DOGE" to "dogecoin",
        "AVAX" to "avalanche-2",
        "DOT" to "polkadot",
        "LINK" to "chainlink",
        "TON" to "the-open-network",
    )

    val curatedCatalog: List<InvestmentSymbolSuggestion> = listOf(
        // HKEX Stocks & ETFs
        InvestmentSymbolSuggestion("0700.HK", "騰訊控股 Tencent", InvestmentAssetClass.HK_EQUITY, "HKD"),
        InvestmentSymbolSuggestion("9988.HK", "阿里巴巴 Alibaba", InvestmentAssetClass.HK_EQUITY, "HKD"),
        InvestmentSymbolSuggestion("0005.HK", "匯豐控股 HSBC", InvestmentAssetClass.HK_EQUITY, "HKD"),
        InvestmentSymbolSuggestion("2800.HK", "盈富基金 Tracker Fund", InvestmentAssetClass.ETF, "HKD"),
        InvestmentSymbolSuggestion("3067.HK", "安碩恒生科技 ETF", InvestmentAssetClass.ETF, "HKD"),
        InvestmentSymbolSuggestion("0941.HK", "中國移動 China Mobile", InvestmentAssetClass.HK_EQUITY, "HKD"),
        InvestmentSymbolSuggestion("1299.HK", "友邦保險 AIA", InvestmentAssetClass.HK_EQUITY, "HKD"),
        InvestmentSymbolSuggestion("3690.HK", "美團 Meituan", InvestmentAssetClass.HK_EQUITY, "HKD"),
        InvestmentSymbolSuggestion("0388.HK", "香港交易所 HKEX", InvestmentAssetClass.HK_EQUITY, "HKD"),
        InvestmentSymbolSuggestion("1810.HK", "小米集團 Xiaomi", InvestmentAssetClass.HK_EQUITY, "HKD"),
        InvestmentSymbolSuggestion("0001.HK", "長和 CK Hutchison", InvestmentAssetClass.HK_EQUITY, "HKD"),
        InvestmentSymbolSuggestion("0011.HK", "恒生銀行 Hang Seng Bank", InvestmentAssetClass.HK_EQUITY, "HKD"),
        InvestmentSymbolSuggestion("0939.HK", "建設銀行 CCB", InvestmentAssetClass.HK_EQUITY, "HKD"),
        InvestmentSymbolSuggestion("2318.HK", "中國平安 Ping An", InvestmentAssetClass.HK_EQUITY, "HKD"),
        InvestmentSymbolSuggestion("1211.HK", "比亞迪 BYD", InvestmentAssetClass.HK_EQUITY, "HKD"),
        // US Stocks & ETFs
        InvestmentSymbolSuggestion("AAPL", "Apple Inc.", InvestmentAssetClass.US_EQUITY, "USD"),
        InvestmentSymbolSuggestion("MSFT", "Microsoft Corp", InvestmentAssetClass.US_EQUITY, "USD"),
        InvestmentSymbolSuggestion("NVDA", "NVIDIA Corp", InvestmentAssetClass.US_EQUITY, "USD"),
        InvestmentSymbolSuggestion("GOOGL", "Alphabet Inc.", InvestmentAssetClass.US_EQUITY, "USD"),
        InvestmentSymbolSuggestion("AMZN", "Amazon.com Inc.", InvestmentAssetClass.US_EQUITY, "USD"),
        InvestmentSymbolSuggestion("META", "Meta Platforms", InvestmentAssetClass.US_EQUITY, "USD"),
        InvestmentSymbolSuggestion("TSLA", "Tesla Inc.", InvestmentAssetClass.US_EQUITY, "USD"),
        InvestmentSymbolSuggestion("TSM", "TSMC 台積電 ADR", InvestmentAssetClass.US_EQUITY, "USD"),
        InvestmentSymbolSuggestion("AMD", "AMD", InvestmentAssetClass.US_EQUITY, "USD"),
        InvestmentSymbolSuggestion("BRK.B", "Berkshire Hathaway B", InvestmentAssetClass.US_EQUITY, "USD"),
        InvestmentSymbolSuggestion("VOO", "Vanguard S&P 500 ETF", InvestmentAssetClass.ETF, "USD"),
        InvestmentSymbolSuggestion("QQQ", "Invesco QQQ Trust", InvestmentAssetClass.ETF, "USD"),
        InvestmentSymbolSuggestion("SPY", "SPDR S&P 500 ETF", InvestmentAssetClass.ETF, "USD"),
        InvestmentSymbolSuggestion("VT", "Vanguard Total World ETF", InvestmentAssetClass.ETF, "USD"),
        InvestmentSymbolSuggestion("SCHD", "Schwab US Dividend ETF", InvestmentAssetClass.ETF, "USD"),
        InvestmentSymbolSuggestion("VTI", "Vanguard Total Stock ETF", InvestmentAssetClass.ETF, "USD"),
        // Crypto
        InvestmentSymbolSuggestion("BTC", "Bitcoin 比特幣", InvestmentAssetClass.CRYPTO, "USD"),
        InvestmentSymbolSuggestion("ETH", "Ethereum 以太幣", InvestmentAssetClass.CRYPTO, "USD"),
        InvestmentSymbolSuggestion("SOL", "Solana", InvestmentAssetClass.CRYPTO, "USD"),
        InvestmentSymbolSuggestion("USDT", "Tether USD", InvestmentAssetClass.CRYPTO, "USD"),
        InvestmentSymbolSuggestion("BNB", "BNB", InvestmentAssetClass.CRYPTO, "USD"),
        InvestmentSymbolSuggestion("XRP", "XRP", InvestmentAssetClass.CRYPTO, "USD"),
        InvestmentSymbolSuggestion("DOGE", "Dogecoin", InvestmentAssetClass.CRYPTO, "USD"),
    )

    fun normalize(raw: String, assetClassHint: InvestmentAssetClass? = null): Pair<String, InvestmentAssetClass> {
        val cleaned = raw.trim().uppercase(Locale.ROOT)
        if (cleaned.isEmpty()) return "" to (assetClassHint ?: InvestmentAssetClass.US_EQUITY)
        if (cleaned.endsWith(".HK")) {
            val digits = cleaned.removeSuffix(".HK").trimStart('0').ifEmpty { "0" }
            val padded = digits.padStart(4, '0')
            val resolvedClass = if (assetClassHint == InvestmentAssetClass.ETF) InvestmentAssetClass.ETF else InvestmentAssetClass.HK_EQUITY
            return "$padded.HK" to resolvedClass
        }
        if (cleaned.all { it.isDigit() } && cleaned.length in 1..5) {
            val digits = cleaned.trimStart('0').ifEmpty { "0" }
            val padded = digits.padStart(4, '0')
            val resolvedClass = if (assetClassHint == InvestmentAssetClass.ETF) InvestmentAssetClass.ETF else InvestmentAssetClass.HK_EQUITY
            return "$padded.HK" to resolvedClass
        }
        val withoutUs = cleaned.removeSuffix(".US")
        if (assetClassHint == InvestmentAssetClass.CRYPTO || withoutUs in cryptoIdMap) {
            return withoutUs to InvestmentAssetClass.CRYPTO
        }
        val known = curatedCatalog.firstOrNull { it.canonicalSymbol == withoutUs }
        if (known != null) return known.canonicalSymbol to (assetClassHint ?: known.assetClass)
        return withoutUs to (assetClassHint ?: InvestmentAssetClass.US_EQUITY)
    }

    fun defaultCurrencyFor(symbol: String, assetClass: InvestmentAssetClass): String = when {
        symbol.endsWith(".HK", ignoreCase = true) || assetClass == InvestmentAssetClass.HK_EQUITY -> "HKD"
        else -> "USD"
    }

    fun toYahooSymbol(canonicalSymbol: String, assetClass: InvestmentAssetClass): String? {
        if (assetClass == InvestmentAssetClass.MANUAL) return null
        val upper = canonicalSymbol.trim().uppercase(Locale.ROOT)
        if (upper.isEmpty()) return null
        return when {
            assetClass == InvestmentAssetClass.CRYPTO ->
                if (upper.endsWith("-USD")) upper else "$upper-USD"
            upper.endsWith(".HK") -> {
                val digits = upper.removeSuffix(".HK").trimStart('0').ifEmpty { "0" }.padStart(4, '0')
                "$digits.HK"
            }
            else -> upper.replace('.', '-')
        }
    }

    fun toStooqSymbol(canonicalSymbol: String, assetClass: InvestmentAssetClass): String? {
        if (assetClass == InvestmentAssetClass.CRYPTO || assetClass == InvestmentAssetClass.MANUAL) return null
        val upper = canonicalSymbol.uppercase(Locale.ROOT)
        return if (upper.endsWith(".HK")) {
            val num = upper.removeSuffix(".HK").trimStart('0').ifEmpty { "0" }
            "$num.hk"
        } else {
            "${upper.replace('.', '-').lowercase(Locale.ROOT)}.us"
        }
    }

    fun toTwelveDataQuery(canonicalSymbol: String, assetClass: InvestmentAssetClass): String {
        val upper = canonicalSymbol.uppercase(Locale.ROOT)
        return when {
            assetClass == InvestmentAssetClass.CRYPTO -> "$upper/USD"
            upper.endsWith(".HK") -> "${upper.removeSuffix(".HK")}:HKEX"
            else -> upper
        }
    }

    fun toCoinGeckoId(canonicalSymbol: String): String {
        val upper = canonicalSymbol.uppercase(Locale.ROOT)
        return cryptoIdMap[upper] ?: upper.lowercase(Locale.ROOT)
    }

    fun toBinancePair(canonicalSymbol: String): String {
        val upper = canonicalSymbol.uppercase(Locale.ROOT)
        return if (upper.endsWith("USDT")) upper else "${upper}USDT"
    }

    fun filterLocalSuggestions(query: String): List<InvestmentSymbolSuggestion> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return curatedCatalog.take(8)
        val lower = trimmed.lowercase(Locale.ROOT)
        val matches = curatedCatalog.filter {
            it.canonicalSymbol.lowercase(Locale.ROOT).contains(lower) ||
                it.displayName.lowercase(Locale.ROOT).contains(lower)
        }
        if (matches.any { it.canonicalSymbol.equals(trimmed, ignoreCase = true) }) {
            return matches.take(8)
        }
        val (normSym, normClass) = normalize(trimmed)
        val custom = if (normSym.isNotBlank() && matches.none { it.canonicalSymbol == normSym }) {
            listOf(
                InvestmentSymbolSuggestion(
                    canonicalSymbol = normSym,
                    displayName = normSym,
                    assetClass = normClass,
                    quoteCurrency = defaultCurrencyFor(normSym, normClass),
                    isRemote = false,
                )
            )
        } else {
            emptyList()
        }
        return (matches + custom).take(8)
    }
}
