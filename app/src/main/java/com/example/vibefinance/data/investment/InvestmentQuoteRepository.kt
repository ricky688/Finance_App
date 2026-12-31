package com.example.vibefinance.data.investment

import android.content.Context
import android.util.AtomicFile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import javax.net.ssl.HttpsURLConnection

private class RateLimitedException : IOException("Rate limited (HTTP 429)")

/**
 * Mirrors ExchangeRateRepository's privacy-first architecture:
 * - Only public ticker symbols go over HTTPS (zero account, balance, or holding quantities).
 * - Default keyless providers: Stooq EOD (HKEX/US/ETF) + CoinGecko / Binance Public (Crypto).
 * - Optional BYOK providers: Twelve Data (HKEX/US/ETF) and Finnhub (US/ETF).
 * - Local AtomicFile cache with 15-min refresh TTL and 7-day offline fallback.
 */
class InvestmentQuoteRepository(
    private val cacheDirectory: File,
    private val clock: () -> Long = System::currentTimeMillis,
    private val apiKeyLookup: (QuoteProviderId) -> String? = { InvestmentHoldingsStore.getApiKey(it) },
    private val preferredEquityProvider: () -> QuoteProviderId = {
        InvestmentHoldingsStore.settings.value.preferredEquityProvider
    },
    private val customFetch: (suspend (String, InvestmentAssetClass, QuoteProviderId) -> InvestmentQuote)? = null,
) {
    private val cacheLock = Mutex()
    private val _liveQuotes = MutableStateFlow<Map<String, InvestmentQuote>>(emptyMap())
    val liveQuotes: StateFlow<Map<String, InvestmentQuote>> = _liveQuotes.asStateFlow()

    suspend fun loadQuote(
        canonicalSymbol: String,
        assetClass: InvestmentAssetClass,
        forceRefresh: Boolean = false,
    ): InvestmentQuoteResult = withContext(Dispatchers.IO) {
        val sym = canonicalSymbol.trim().uppercase(Locale.ROOT)
        if (sym.isEmpty() || assetClass == InvestmentAssetClass.MANUAL) {
            return@withContext InvestmentQuoteResult(null)
        }
        val cached = cacheLock.withLock { readCache(sym) }
        if (cached != null) {
            updateInMemory(cached)
            if (!forceRefresh && clock() - cached.fetchedAtMillis in 0 until REFRESH_MILLIS) {
                return@withContext InvestmentQuoteResult(cached)
            }
        }
        val provider = resolveProvider(sym, assetClass)
        val requiresKey = provider == QuoteProviderId.TWELVE_DATA || provider == QuoteProviderId.FINNHUB
        val apiKey = if (requiresKey) apiKeyLookup(provider) else null
        if (requiresKey && apiKey.isNullOrBlank()) {
            // Fall back smoothly to keyless Yahoo Finance / CoinGecko if user picked BYOK without entering a key yet.
            val fallbackProvider = if (assetClass == InvestmentAssetClass.CRYPTO) {
                QuoteProviderId.COINGECKO
            } else {
                QuoteProviderId.YAHOO_FINANCE
            }
            return@withContext fetchAndCache(sym, assetClass, fallbackProvider, null, cached, requiresApiKey = true)
        }
        fetchAndCache(sym, assetClass, provider, apiKey, cached, requiresApiKey = false)
    }

    /**
     * Records an opportunistic live quote (for example intercepted locally from Google Finance
     * notification) directly into the atomic cache & reactive quote stream.
     */
    suspend fun recordExternalQuote(quote: InvestmentQuote) = withContext(Dispatchers.IO) {
        cacheLock.withLock {
            runCatching { writeCache(quote) }
        }
        updateInMemory(quote)
    }

    fun getCachedQuote(canonicalSymbol: String): InvestmentQuote? {
        val key = canonicalSymbol.trim().uppercase(Locale.ROOT)
        _liveQuotes.value[key]?.let { return it }
        return readCache(key)?.also { updateInMemory(it) }
    }

    /**
     * Live symbol autocomplete: combines instant curated HKEX/US/ETF/Crypto suggestions with
     * keyless CoinGecko search (and BYOK Twelve Data symbol_search when configured).
     */
    suspend fun searchLiveSuggestions(query: String): List<InvestmentSymbolSuggestion> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        val local = SymbolNormalizer.filterLocalSuggestions(trimmed)
        if (trimmed.length < 2) return@withContext local
        val remote = mutableListOf<InvestmentSymbolSuggestion>()
        val twelveKey = apiKeyLookup(QuoteProviderId.TWELVE_DATA)
        if (!twelveKey.isNullOrBlank()) {
            runCatching { remote.addAll(fetchTwelveDataSearch(trimmed, twelveKey)) }
        }
        runCatching { remote.addAll(fetchCoinGeckoSearch(trimmed)) }
        return@withContext (local + remote)
            .distinctBy { it.canonicalSymbol.uppercase(Locale.ROOT) }
            .take(10)
    }

    private suspend fun fetchAndCache(
        sym: String,
        assetClass: InvestmentAssetClass,
        provider: QuoteProviderId,
        apiKey: String?,
        cached: InvestmentQuote?,
        requiresApiKey: Boolean,
    ): InvestmentQuoteResult {
        return try {
            val quote = customFetch?.invoke(sym, assetClass, provider)
                ?: fetchFromNetwork(sym, assetClass, provider, apiKey, clock())
            currentCoroutineContext().ensureActive()
            cacheLock.withLock { runCatching { writeCache(quote) } }
            updateInMemory(quote)
            InvestmentQuoteResult(quote, requiresApiKey = requiresApiKey)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: RateLimitedException) {
            currentCoroutineContext().ensureActive()
            if (provider == QuoteProviderId.COINGECKO) {
                runCatching {
                    val binanceQuote = fetchBinanceCrypto(sym, clock())
                    cacheLock.withLock { runCatching { writeCache(binanceQuote) } }
                    updateInMemory(binanceQuote)
                    return InvestmentQuoteResult(binanceQuote)
                }
            }
            InvestmentQuoteResult(cached, rateLimited = true, requiresApiKey = requiresApiKey)
        } catch (_: Exception) {
            currentCoroutineContext().ensureActive()
            if (customFetch == null) {
                if (provider == QuoteProviderId.COINGECKO) {
                    runCatching {
                        val binanceQuote = fetchBinanceCrypto(sym, clock())
                        cacheLock.withLock { runCatching { writeCache(binanceQuote) } }
                        updateInMemory(binanceQuote)
                        return InvestmentQuoteResult(binanceQuote)
                    }
                } else if (provider != QuoteProviderId.YAHOO_FINANCE && assetClass != InvestmentAssetClass.CRYPTO) {
                    runCatching {
                        val yahooQuote = fetchYahooFinanceChart(sym, assetClass, clock())
                        cacheLock.withLock { runCatching { writeCache(yahooQuote) } }
                        updateInMemory(yahooQuote)
                        return InvestmentQuoteResult(yahooQuote, requiresApiKey = requiresApiKey)
                    }
                }
            }
            InvestmentQuoteResult(cached, offline = true, requiresApiKey = requiresApiKey)
        }
    }

    private fun resolveProvider(symbol: String, assetClass: InvestmentAssetClass): QuoteProviderId {
        if (assetClass == InvestmentAssetClass.CRYPTO) return QuoteProviderId.COINGECKO
        val preferred = preferredEquityProvider()
        if (preferred == QuoteProviderId.FINNHUB && symbol.endsWith(".HK", ignoreCase = true)) {
            // Finnhub free tier does not cover HKEX; fall back cleanly to keyless Yahoo Finance.
            return QuoteProviderId.YAHOO_FINANCE
        }
        return preferred
    }

    private fun updateInMemory(quote: InvestmentQuote) {
        val current = _liveQuotes.value
        val key = quote.canonicalSymbol.uppercase(Locale.ROOT)
        val existing = current[key]
        if (existing == null || quote.fetchedAtMillis >= existing.fetchedAtMillis) {
            _liveQuotes.value = current + (key to quote)
        }
    }

    private fun readCache(canonicalSymbol: String): InvestmentQuote? = runCatching {
        val safeName = canonicalSymbol.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val file = File(cacheDirectory, "$safeName.json")
        if (!file.exists()) return null
        val bytes = AtomicFile(file).readFully()
        require(bytes.size <= MAX_RESPONSE_BYTES)
        val json = JSONObject(String(bytes, Charsets.UTF_8))
        val quote = InvestmentQuote(
            canonicalSymbol = json.getString("symbol"),
            assetClass = InvestmentAssetClass.valueOf(json.getString("assetClass")),
            unitPrice = json.getDouble("price"),
            quoteCurrency = json.getString("currency"),
            quoteDate = json.getString("date"),
            fetchedAtMillis = json.getLong("fetchedAt"),
            provider = QuoteProviderId.valueOf(json.getString("provider")),
            isDelayedOrEod = json.optBoolean("delayed", true),
            changePercent = if (json.isNull("changePercent")) null else json.optDouble("changePercent"),
        )
        val age = clock() - quote.fetchedAtMillis
        quote.takeIf { age in 0..MAX_CACHE_AGE_MILLIS }
    }.getOrNull()

    private fun writeCache(quote: InvestmentQuote) {
        check(cacheDirectory.isDirectory || cacheDirectory.mkdirs())
        val safeName = quote.canonicalSymbol.uppercase(Locale.ROOT).replace(Regex("[^A-Za-z0-9._-]"), "_")
        val atomic = AtomicFile(File(cacheDirectory, "$safeName.json"))
        val stream = atomic.startWrite()
        try {
            val json = JSONObject()
                .put("symbol", quote.canonicalSymbol.uppercase(Locale.ROOT))
                .put("assetClass", quote.assetClass.name)
                .put("price", quote.unitPrice)
                .put("currency", quote.quoteCurrency)
                .put("date", quote.quoteDate)
                .put("fetchedAt", quote.fetchedAtMillis)
                .put("provider", quote.provider.name)
                .put("delayed", quote.isDelayedOrEod)
                .put("changePercent", quote.changePercent ?: JSONObject.NULL)
            stream.write(json.toString().toByteArray(Charsets.UTF_8))
            atomic.finishWrite(stream)
        } catch (e: Exception) {
            atomic.failWrite(stream)
            throw e
        }
    }

    companion object {
        private const val DAY_MILLIS = 86_400_000L
        private const val REFRESH_MILLIS = 15 * 60_000L
        private const val MAX_CACHE_AGE_MILLIS = 7 * DAY_MILLIS
        private const val MAX_RESPONSE_BYTES = 65_536

        @Volatile
        private var instance: InvestmentQuoteRepository? = null

        fun getInstance(context: Context): InvestmentQuoteRepository {
            return instance ?: synchronized(this) {
                instance ?: InvestmentQuoteRepository(
                    cacheDirectory = File(context.applicationContext.cacheDir, "investment_quotes")
                ).also { instance = it }
            }
        }

        internal fun isoDate(nowMillis: Long): String {
            return SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }.format(Date(nowMillis))
        }

        private fun httpGetText(urlString: String): String {
            val connection = URL(urlString).openConnection() as HttpsURLConnection
            try {
                connection.connectTimeout = 8_000
                connection.readTimeout = 8_000
                connection.instanceFollowRedirects = false
                connection.setRequestProperty("Accept", "application/json,text/csv,*/*")
                connection.setRequestProperty("User-Agent", "VibeFinance/1.0 (Android)")
                val code = connection.responseCode
                if (code == 429) throw RateLimitedException()
                if (code != 200) throw IOException("Quote unavailable ($code)")
                return connection.inputStream.use { stream ->
                    val output = ByteArrayOutputStream()
                    val buffer = ByteArray(1024)
                    while (true) {
                        val count = stream.read(buffer)
                        if (count < 0) break
                        if (output.size() + count > MAX_RESPONSE_BYTES) throw IOException("Response too large")
                        output.write(buffer, 0, count)
                    }
                    String(output.toByteArray(), Charsets.UTF_8)
                }
            } finally {
                connection.disconnect()
            }
        }

        private fun fetchFromNetwork(
            canonicalSymbol: String,
            assetClass: InvestmentAssetClass,
            provider: QuoteProviderId,
            apiKey: String?,
            nowMillis: Long,
        ): InvestmentQuote = when (provider) {
            QuoteProviderId.YAHOO_FINANCE -> fetchYahooFinanceChart(canonicalSymbol, assetClass, nowMillis)
            QuoteProviderId.STOOQ_EOD -> fetchStooqEod(canonicalSymbol, assetClass, nowMillis)
            QuoteProviderId.COINGECKO -> fetchCoinGeckoCrypto(canonicalSymbol, nowMillis)
            QuoteProviderId.BINANCE_PUBLIC -> fetchBinanceCrypto(canonicalSymbol, nowMillis)
            QuoteProviderId.TWELVE_DATA -> fetchTwelveData(canonicalSymbol, assetClass, requireNotNull(apiKey), nowMillis)
            QuoteProviderId.FINNHUB -> fetchFinnhub(canonicalSymbol, assetClass, requireNotNull(apiKey), nowMillis)
            else -> throw IOException("Unsupported network provider: $provider")
        }

        private fun fetchYahooFinanceChart(
            canonicalSymbol: String,
            assetClass: InvestmentAssetClass,
            nowMillis: Long,
        ): InvestmentQuote {
            val yahooSym = SymbolNormalizer.toYahooSymbol(canonicalSymbol, assetClass)
                ?: throw IOException("Symbol not supported on Yahoo Finance")
            val encoded = URLEncoder.encode(yahooSym, "UTF-8")
            val primaryUrl = "https://query1.finance.yahoo.com/v8/finance/chart/$encoded?interval=1d&range=5d"
            val fallbackUrl = "https://query2.finance.yahoo.com/v8/finance/chart/$encoded?interval=1d&range=5d"
            val text = try {
                httpGetText(primaryUrl)
            } catch (e: RateLimitedException) {
                throw e
            } catch (_: Exception) {
                httpGetText(fallbackUrl)
            }
            return parseYahooChartJson(canonicalSymbol, assetClass, text, nowMillis)
        }

        internal fun parseYahooChartJson(
            canonicalSymbol: String,
            assetClass: InvestmentAssetClass,
            text: String,
            nowMillis: Long,
        ): InvestmentQuote {
            val chart = JSONObject(text).optJSONObject("chart")
                ?: throw IOException("Yahoo chart missing root")
            val results = chart.optJSONArray("result")
            val first = results?.optJSONObject(0) ?: throw IOException("Yahoo chart empty result")
            val meta = first.optJSONObject("meta") ?: throw IOException("Yahoo chart missing meta")
            val price = meta.optDouble("regularMarketPrice", Double.NaN).takeIf { it.isFinite() && it > 0.0 }
                ?: meta.optDouble("chartPreviousClose", Double.NaN).takeIf { it.isFinite() && it > 0.0 }
                ?: throw IOException("Yahoo chart missing valid price")
            val prevClose = meta.optDouble("chartPreviousClose", Double.NaN).takeIf { it.isFinite() && it > 0.0 }
                ?: meta.optDouble("previousClose", Double.NaN).takeIf { it.isFinite() && it > 0.0 }
            val changePct = if (prevClose != null) ((price - prevClose) / prevClose) * 100.0 else null
            val rawCurrency = meta.optString("currency", "").trim().uppercase(Locale.ROOT)
            val currency = if (rawCurrency.length == 3) rawCurrency else SymbolNormalizer.defaultCurrencyFor(canonicalSymbol, assetClass)
            val marketTimeSec = meta.optLong("regularMarketTime", 0L)
            val quoteDate = if (marketTimeSec > 0L) isoDate(marketTimeSec * 1000L) else isoDate(nowMillis)
            return InvestmentQuote(
                canonicalSymbol = canonicalSymbol,
                assetClass = assetClass,
                unitPrice = price,
                quoteCurrency = currency,
                quoteDate = quoteDate,
                fetchedAtMillis = nowMillis,
                provider = QuoteProviderId.YAHOO_FINANCE,
                isDelayedOrEod = true,
                changePercent = changePct,
            )
        }

        private fun fetchStooqEod(
            canonicalSymbol: String,
            assetClass: InvestmentAssetClass,
            nowMillis: Long,
        ): InvestmentQuote {
            val stooqSym = SymbolNormalizer.toStooqSymbol(canonicalSymbol, assetClass)
                ?: throw IOException("Symbol not supported on Stooq")
            val encoded = URLEncoder.encode(stooqSym, "UTF-8")
            val csv = httpGetText("https://stooq.com/q/l/?s=$encoded&f=sd2t2ohlcv&h&e=csv")
            return parseStooqCsv(canonicalSymbol, assetClass, csv, nowMillis)
        }

        internal fun parseStooqCsv(
            canonicalSymbol: String,
            assetClass: InvestmentAssetClass,
            csv: String,
            nowMillis: Long,
        ): InvestmentQuote {
            val lines = csv.trim().lines().filter { it.isNotBlank() }
            require(lines.size >= 2) { "Incomplete Stooq CSV" }
            val cols = lines[1].split(',')
            require(cols.size >= 7) { "Invalid Stooq columns" }
            val date = cols[1].trim()
            val closeStr = cols[6].trim()
            require(closeStr != "N/D" && date != "N/D") { "Stooq returned N/D" }
            val price = closeStr.toDouble()
            val open = cols[3].trim().toDoubleOrNull()
            val changePct = if (open != null && open > 0.0) ((price - open) / open) * 100.0 else null
            return InvestmentQuote(
                canonicalSymbol = canonicalSymbol,
                assetClass = assetClass,
                unitPrice = price,
                quoteCurrency = SymbolNormalizer.defaultCurrencyFor(canonicalSymbol, assetClass),
                quoteDate = date.ifBlank { isoDate(nowMillis) },
                fetchedAtMillis = nowMillis,
                provider = QuoteProviderId.STOOQ_EOD,
                isDelayedOrEod = true,
                changePercent = changePct,
            )
        }

        private fun fetchCoinGeckoCrypto(canonicalSymbol: String, nowMillis: Long): InvestmentQuote {
            val coinId = SymbolNormalizer.toCoinGeckoId(canonicalSymbol)
            val encoded = URLEncoder.encode(coinId, "UTF-8")
            val json = httpGetText("https://api.coingecko.com/api/v3/simple/price?ids=$encoded&vs_currencies=hkd,usd&include_24hr_change=true")
            return parseCoinGeckoSimplePrice(canonicalSymbol, coinId, json, nowMillis)
        }

        internal fun parseCoinGeckoSimplePrice(
            canonicalSymbol: String,
            coinId: String,
            text: String,
            nowMillis: Long,
        ): InvestmentQuote {
            val root = JSONObject(text)
            val coinObj = root.optJSONObject(coinId) ?: throw IOException("CoinGecko missing $coinId")
            val hkd = coinObj.optDouble("hkd", Double.NaN)
            val usd = coinObj.optDouble("usd", Double.NaN)
            val (price, currency) = when {
                hkd.isFinite() && hkd > 0.0 -> hkd to "HKD"
                usd.isFinite() && usd > 0.0 -> usd to "USD"
                else -> throw IOException("CoinGecko invalid price")
            }
            val change = coinObj.optDouble(if (currency == "HKD") "hkd_24h_change" else "usd_24h_change", Double.NaN)
            return InvestmentQuote(
                canonicalSymbol = canonicalSymbol,
                assetClass = InvestmentAssetClass.CRYPTO,
                unitPrice = price,
                quoteCurrency = currency,
                quoteDate = isoDate(nowMillis),
                fetchedAtMillis = nowMillis,
                provider = QuoteProviderId.COINGECKO,
                isDelayedOrEod = false,
                changePercent = change.takeIf { it.isFinite() },
            )
        }

        private fun fetchBinanceCrypto(canonicalSymbol: String, nowMillis: Long): InvestmentQuote {
            val pair = SymbolNormalizer.toBinancePair(canonicalSymbol)
            val encoded = URLEncoder.encode(pair, "UTF-8")
            val text = httpGetText("https://api.binance.com/api/v3/ticker/price?symbol=$encoded")
            val json = JSONObject(text)
            val price = json.getString("price").toDouble()
            return InvestmentQuote(
                canonicalSymbol = canonicalSymbol,
                assetClass = InvestmentAssetClass.CRYPTO,
                unitPrice = price,
                quoteCurrency = "USD",
                quoteDate = isoDate(nowMillis),
                fetchedAtMillis = nowMillis,
                provider = QuoteProviderId.BINANCE_PUBLIC,
                isDelayedOrEod = false,
            )
        }

        private fun fetchTwelveData(
            canonicalSymbol: String,
            assetClass: InvestmentAssetClass,
            apiKey: String,
            nowMillis: Long,
        ): InvestmentQuote {
            val tdSymbol = URLEncoder.encode(SymbolNormalizer.toTwelveDataQuery(canonicalSymbol, assetClass), "UTF-8")
            val encodedKey = URLEncoder.encode(apiKey, "UTF-8")
            val text = httpGetText("https://api.twelvedata.com/price?symbol=$tdSymbol&apikey=$encodedKey")
            return parseTwelveDataPrice(canonicalSymbol, assetClass, text, nowMillis)
        }

        internal fun parseTwelveDataPrice(
            canonicalSymbol: String,
            assetClass: InvestmentAssetClass,
            text: String,
            nowMillis: Long,
        ): InvestmentQuote {
            val json = JSONObject(text)
            if (json.optString("status") == "error") {
                val code = json.optInt("code", 0)
                if (code == 429) throw RateLimitedException()
                throw IOException("Twelve Data error")
            }
            val price = json.getString("price").toDouble()
            return InvestmentQuote(
                canonicalSymbol = canonicalSymbol,
                assetClass = assetClass,
                unitPrice = price,
                quoteCurrency = SymbolNormalizer.defaultCurrencyFor(canonicalSymbol, assetClass),
                quoteDate = isoDate(nowMillis),
                fetchedAtMillis = nowMillis,
                provider = QuoteProviderId.TWELVE_DATA,
                isDelayedOrEod = false,
            )
        }

        private fun fetchFinnhub(
            canonicalSymbol: String,
            assetClass: InvestmentAssetClass,
            apiKey: String,
            nowMillis: Long,
        ): InvestmentQuote {
            val encodedSym = URLEncoder.encode(canonicalSymbol, "UTF-8")
            val encodedKey = URLEncoder.encode(apiKey, "UTF-8")
            val text = httpGetText("https://finnhub.io/api/v1/quote?symbol=$encodedSym&token=$encodedKey")
            return parseFinnhubQuote(canonicalSymbol, assetClass, text, nowMillis)
        }

        internal fun parseFinnhubQuote(
            canonicalSymbol: String,
            assetClass: InvestmentAssetClass,
            text: String,
            nowMillis: Long,
        ): InvestmentQuote {
            val json = JSONObject(text)
            val price = json.getDouble("c")
            require(price.isFinite() && price > 0.0) { "Finnhub zero/invalid price" }
            val dp = json.optDouble("dp", Double.NaN)
            return InvestmentQuote(
                canonicalSymbol = canonicalSymbol,
                assetClass = assetClass,
                unitPrice = price,
                quoteCurrency = SymbolNormalizer.defaultCurrencyFor(canonicalSymbol, assetClass),
                quoteDate = isoDate(nowMillis),
                fetchedAtMillis = nowMillis,
                provider = QuoteProviderId.FINNHUB,
                isDelayedOrEod = false,
                changePercent = dp.takeIf { it.isFinite() },
            )
        }

        private fun fetchCoinGeckoSearch(query: String): List<InvestmentSymbolSuggestion> {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val text = httpGetText("https://api.coingecko.com/api/v3/search?query=$encoded")
            val coins = JSONObject(text).optJSONArray("coins") ?: return emptyList()
            return buildList {
                for (i in 0 until minOf(coins.length(), 4)) {
                    val c = coins.optJSONObject(i) ?: continue
                    val sym = c.optString("symbol").trim().uppercase(Locale.ROOT)
                    val name = c.optString("name").trim()
                    if (sym.isNotBlank() && sym.length <= 10) {
                        add(
                            InvestmentSymbolSuggestion(
                                canonicalSymbol = sym,
                                displayName = if (name.isNotBlank()) "$name ($sym)" else sym,
                                assetClass = InvestmentAssetClass.CRYPTO,
                                quoteCurrency = "USD",
                                isRemote = true,
                            )
                        )
                    }
                }
            }
        }

        private fun fetchTwelveDataSearch(query: String, apiKey: String): List<InvestmentSymbolSuggestion> {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val encodedKey = URLEncoder.encode(apiKey, "UTF-8")
            val text = httpGetText("https://api.twelvedata.com/symbol_search?symbol=$encoded&outputsize=5&apikey=$encodedKey")
            val data = JSONObject(text).optJSONArray("data") ?: return emptyList()
            return buildList {
                for (i in 0 until minOf(data.length(), 5)) {
                    val item = data.optJSONObject(i) ?: continue
                    val rawSym = item.optString("symbol").trim().uppercase(Locale.ROOT)
                    val exchange = item.optString("exchange").trim().uppercase(Locale.ROOT)
                    val name = item.optString("instrument_name").trim()
                    val type = item.optString("instrument_type").trim().uppercase(Locale.ROOT)
                    if (rawSym.isBlank()) continue
                    val isHk = exchange == "HKEX" || exchange == "HKG"
                    val canonical = if (isHk) "${rawSym.trimStart('0').padStart(4, '0')}.HK" else rawSym
                    val assetClass = when {
                        "ETF" in type -> InvestmentAssetClass.ETF
                        isHk -> InvestmentAssetClass.HK_EQUITY
                        else -> InvestmentAssetClass.US_EQUITY
                    }
                    add(
                        InvestmentSymbolSuggestion(
                            canonicalSymbol = canonical,
                            displayName = name.ifBlank { canonical },
                            assetClass = assetClass,
                            quoteCurrency = if (isHk) "HKD" else item.optString("currency", "USD").take(3).ifBlank { "USD" },
                            isRemote = true,
                        )
                    )
                }
            }
        }
    }
}
