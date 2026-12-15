# 介面契約 — 投資資產與免費報價 API 連動（007-investment-quote-api）

## 1. `InvestmentQuoteLoader`（比照 `ExchangeRateLoader`）

```kotlin
fun interface InvestmentQuoteLoader {
    suspend fun load(
        canonicalSymbol: String,
        assetClass: InvestmentAssetClass,
        forceRefresh: Boolean,
    ): InvestmentQuoteResult
}
```

- **行為保證**：
  - 呼叫端可安全重複觸發；同一 `canonicalSymbol` 在 15 分鐘 TTL 內且 `forceRefresh == false` 時直接回傳快取，零網路開銷。
  - 若發生網路例外或 HTTP 429，回傳 `InvestmentQuoteResult(quote = cachedOrNull, offline = !rateLimited, rateLimited = rateLimited)`，絕不向 UI 拋出未捕獲例外。
  - 網路請求嚴格僅傳遞公開標的代碼（加上選配 BYOK 金鑰於 Header 或查詢參數），絕不外洩任何帳本資訊。

## 2. `InvestmentQuoteProvider` 策略介面

```kotlin
interface InvestmentQuoteProvider {
    val id: QuoteProviderId
    fun supports(assetClass: InvestmentAssetClass): Boolean
    suspend fun fetchQuote(
        canonicalSymbol: String,
        assetClass: InvestmentAssetClass,
        apiKey: String?,
        nowMillis: Long,
    ): InvestmentQuote
}
```

### 標的代碼轉換契約（`SymbolNormalizer`）

| 使用者輸入範例 | `canonicalSymbol` | Stooq 代碼 | Twelve Data 參數 | Finnhub 代碼 | CoinGecko ID |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `700` / `0700.hk` | `0700.HK` | `700.hk` | `symbol=0700&exchange=HKEX` | 不支援（免費） | — |
| `aapl` / `AAPL.US` | `AAPL` | `aapl.us` | `symbol=AAPL` | `AAPL` | — |
| `2800.HK` | `2800.HK` | `2800.hk` | `symbol=2800&exchange=HKEX` | 不支援（免費） | — |
| `btc` / `BTC` | `BTC` | — | `BTC/USD` | — | `bitcoin` |

## 3. `InvestmentValuationEngine` 契約

```kotlin
object InvestmentValuationEngine {
    fun evaluate(
        holding: InvestmentHolding,
        quote: InvestmentQuote?,
        fxRateToHkd: Double,
        isOffline: Boolean,
    ): HoldingValuation
}
```

- 優先順序：`holding.manualUnitPrice`（若資產類別為 `MANUAL` 或使用者手動覆寫）→ `quote.unitPrice` → `0.0`（標記 `isStaleOrOffline = true`）。
- 若 `quoteCurrency == "HKD"`，強制 `fxRateToHkd = 1.0`。
