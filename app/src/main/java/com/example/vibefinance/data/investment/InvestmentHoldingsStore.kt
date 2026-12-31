package com.example.vibefinance.data.investment

import android.content.Context
import android.util.AtomicFile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Local-only atomic store for investment holdings (linked to AccountType.INVESTMENT accounts)
 * and user preferences (preferred provider, Google Finance notification toggle, disclaimer acceptance).
 * BYOK API keys are kept strictly in private device preferences and excluded from JSON backups/logs.
 */
object InvestmentHoldingsStore {
    private const val HOLDINGS_FILE = "investment_holdings.json"
    private const val PREFS_NAME = "investment_quote_settings_v1"
    private const val KEY_SYNC_ENABLED = "quote_sync_enabled"
    private const val KEY_DISCLAIMER_ACCEPTED = "disclaimer_accepted"
    private const val KEY_EQUITY_PROVIDER = "preferred_equity_provider"
    private const val KEY_GF_INTERCEPT = "google_finance_intercept_enabled"
    private const val KEY_TWELVE_DATA = "byok_twelve_data_key"
    private const val KEY_FINNHUB = "byok_finnhub_key"

    private val lock = Any()

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var storeFile: File? = null

    private val _holdings = MutableStateFlow<List<InvestmentHolding>>(emptyList())
    val holdings: StateFlow<List<InvestmentHolding>> = _holdings.asStateFlow()

    private val _settings = MutableStateFlow(InvestmentSettingsState())
    val settings: StateFlow<InvestmentSettingsState> = _settings.asStateFlow()

    fun initialize(context: Context) {
        synchronized(lock) {
            if (storeFile != null) return
            val ctx = context.applicationContext
            appContext = ctx
            val file = File(ctx.noBackupFilesDir, HOLDINGS_FILE)
            storeFile = file
            _holdings.value = readHoldings(file)
            _settings.value = readSettings(ctx)
        }
    }

    internal fun initializeForTest(file: File, initialSettings: InvestmentSettingsState = InvestmentSettingsState()) {
        synchronized(lock) {
            storeFile = file
            appContext = null
            _holdings.value = readHoldings(file)
            _settings.value = initialSettings
        }
    }

    fun holdingsForAccount(accountId: Long): List<InvestmentHolding> =
        _holdings.value.filter { it.accountId == accountId }

    fun replaceHoldingsForAccount(accountId: Long, newHoldings: List<InvestmentHolding>) {
        synchronized(lock) {
            val others = _holdings.value.filterNot { it.accountId == accountId }
            val normalized = newHoldings.map { it.copy(accountId = accountId) }
            val next = others + normalized
            _holdings.value = next
            storeFile?.let { writeHoldings(it, next) }
        }
    }

    fun upsertHolding(holding: InvestmentHolding) {
        synchronized(lock) {
            val filtered = _holdings.value.filterNot {
                it.id == holding.id ||
                    (it.accountId == holding.accountId &&
                        it.canonicalSymbol.equals(holding.canonicalSymbol, ignoreCase = true))
            }
            val next = filtered + holding
            _holdings.value = next
            storeFile?.let { writeHoldings(it, next) }
        }
    }

    fun removeHolding(holdingId: String) {
        synchronized(lock) {
            val next = _holdings.value.filterNot { it.id == holdingId }
            _holdings.value = next
            storeFile?.let { writeHoldings(it, next) }
        }
    }

    fun removeHoldingsForAccount(accountId: Long) {
        synchronized(lock) {
            val next = _holdings.value.filterNot { it.accountId == accountId }
            _holdings.value = next
            storeFile?.let { writeHoldings(it, next) }
        }
    }

    fun acceptDisclaimer() {
        synchronized(lock) {
            appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                ?.edit()?.putBoolean(KEY_DISCLAIMER_ACCEPTED, true)?.apply()
            _settings.value = _settings.value.copy(disclaimerAccepted = true)
        }
    }

    fun setQuoteSyncEnabled(enabled: Boolean) {
        synchronized(lock) {
            appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                ?.edit()?.putBoolean(KEY_SYNC_ENABLED, enabled)?.apply()
            _settings.value = _settings.value.copy(quoteSyncEnabled = enabled)
        }
    }

    fun setPreferredEquityProvider(provider: QuoteProviderId) {
        synchronized(lock) {
            appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                ?.edit()?.putString(KEY_EQUITY_PROVIDER, provider.name)?.apply()
            _settings.value = _settings.value.copy(preferredEquityProvider = provider)
        }
    }

    fun setGoogleFinanceInterceptionEnabled(enabled: Boolean) {
        synchronized(lock) {
            appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                ?.edit()?.putBoolean(KEY_GF_INTERCEPT, enabled)?.apply()
            _settings.value = _settings.value.copy(googleFinanceInterceptionEnabled = enabled)
        }
    }

    fun saveApiKey(provider: QuoteProviderId, rawKey: String) {
        synchronized(lock) {
            val trimmed = rawKey.trim()
            val prefKey = when (provider) {
                QuoteProviderId.TWELVE_DATA -> KEY_TWELVE_DATA
                QuoteProviderId.FINNHUB -> KEY_FINNHUB
                else -> return
            }
            appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                ?.edit()?.apply {
                    if (trimmed.isEmpty()) remove(prefKey) else putString(prefKey, trimmed)
                }?.apply()
            _settings.value = _settings.value.copy(
                hasTwelveDataKey = if (provider == QuoteProviderId.TWELVE_DATA) trimmed.isNotEmpty() else _settings.value.hasTwelveDataKey,
                hasFinnhubKey = if (provider == QuoteProviderId.FINNHUB) trimmed.isNotEmpty() else _settings.value.hasFinnhubKey,
            )
        }
    }

    fun getApiKey(provider: QuoteProviderId): String? {
        val prefKey = when (provider) {
            QuoteProviderId.TWELVE_DATA -> KEY_TWELVE_DATA
            QuoteProviderId.FINNHUB -> KEY_FINNHUB
            else -> return null
        }
        return appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            ?.getString(prefKey, null)
            ?.takeIf { it.isNotBlank() }
    }

    fun clearAll() {
        synchronized(lock) {
            _holdings.value = emptyList()
            storeFile?.let { runCatching { it.delete() } }
            appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)?.edit()?.clear()?.apply()
            _settings.value = InvestmentSettingsState()
        }
    }

    private fun readSettings(context: Context): InvestmentSettingsState {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val rawProvider = runCatching {
            QuoteProviderId.valueOf(prefs.getString(KEY_EQUITY_PROVIDER, null) ?: QuoteProviderId.YAHOO_FINANCE.name)
        }.getOrDefault(QuoteProviderId.YAHOO_FINANCE)
        // Stooq EOD endpoints now return HTTP 404 / JS PoW anti-bot pages; upgrade legacy defaults automatically.
        val provider = if (rawProvider == QuoteProviderId.STOOQ_EOD) QuoteProviderId.YAHOO_FINANCE else rawProvider
        return InvestmentSettingsState(
            quoteSyncEnabled = prefs.getBoolean(KEY_SYNC_ENABLED, false),
            disclaimerAccepted = prefs.getBoolean(KEY_DISCLAIMER_ACCEPTED, false),
            preferredEquityProvider = provider,
            googleFinanceInterceptionEnabled = prefs.getBoolean(KEY_GF_INTERCEPT, false),
            hasTwelveDataKey = !prefs.getString(KEY_TWELVE_DATA, null).isNullOrBlank(),
            hasFinnhubKey = !prefs.getString(KEY_FINNHUB, null).isNullOrBlank(),
        )
    }

    private fun readHoldings(file: File): List<InvestmentHolding> = runCatching {
        if (!file.exists()) return emptyList()
        val raw = String(AtomicFile(file).readFully(), Charsets.UTF_8)
        val arr = JSONArray(raw)
        buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                runCatching {
                    val qty = obj.getDouble("quantity")
                    if (!qty.isFinite() || qty < 0.0) return@runCatching
                    add(
                        InvestmentHolding(
                            id = obj.getString("id"),
                            accountId = obj.getLong("accountId"),
                            canonicalSymbol = obj.getString("canonicalSymbol"),
                            displayName = obj.optString("displayName", obj.getString("canonicalSymbol")),
                            assetClass = InvestmentAssetClass.valueOf(obj.getString("assetClass")),
                            quantity = qty,
                            averageCost = if (obj.isNull("averageCost")) null else obj.getDouble("averageCost"),
                            manualUnitPrice = if (obj.isNull("manualUnitPrice")) null else obj.getDouble("manualUnitPrice"),
                            manualCurrency = obj.optString("manualCurrency", "HKD"),
                            updatedAtMillis = obj.optLong("updatedAtMillis", 0L),
                        )
                    )
                }
            }
        }
    }.getOrDefault(emptyList())

    private fun writeHoldings(file: File, holdings: List<InvestmentHolding>) {
        runCatching {
            file.parentFile?.mkdirs()
            val arr = JSONArray()
            holdings.forEach { h ->
                arr.put(
                    JSONObject()
                        .put("id", h.id)
                        .put("accountId", h.accountId)
                        .put("canonicalSymbol", h.canonicalSymbol)
                        .put("displayName", h.displayName)
                        .put("assetClass", h.assetClass.name)
                        .put("quantity", h.quantity)
                        .put("averageCost", h.averageCost ?: JSONObject.NULL)
                        .put("manualUnitPrice", h.manualUnitPrice ?: JSONObject.NULL)
                        .put("manualCurrency", h.manualCurrency)
                        .put("updatedAtMillis", h.updatedAtMillis)
                )
            }
            val atomic = AtomicFile(file)
            val stream = atomic.startWrite()
            try {
                stream.write(arr.toString().toByteArray(Charsets.UTF_8))
                atomic.finishWrite(stream)
            } catch (e: Exception) {
                atomic.failWrite(stream)
                throw e
            }
        }
    }
}
