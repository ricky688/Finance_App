# 資料模型 — 投資資產與免費報價 API 連動（007-investment-quote-api）

## 1. 報價與供應商模型（快取於 `cacheDir/investment_quotes/`，`AtomicFile`）

```kotlin
enum class InvestmentAssetClass {
    HK_EQUITY,   // 例：0700.HK, 2800.HK
    US_EQUITY,   // 例：AAPL, VOO, QQQ
    CRYPTO,      // 例：BTC, ETH
    MANUAL,      // 基金、債券或自訂手動估值
}

enum class QuoteProviderId {
    STOOQ_EOD,                    // 免金鑰每日收盤價（港股 / 美股 / ETF）
    TWELVE_DATA,                  // BYOK 免費 Key（港股 / 美股 / ETF）
    FINNHUB,                      // BYOK 免費 Key（美股 / ETF）
    COINGECKO,                    // 免金鑰或 Demo Key（加密貨幣）
    GOOGLE_FINANCE_NOTIFICATION,  // 選配：攔截 Google App 的 Google Finance 股價通知
    MANUAL,                       // 使用者手動輸入單價
}

data class InvestmentQuote(
    val canonicalSymbol: String,        // 規範化代碼，如 "0700.HK", "AAPL", "BTC"
    val assetClass: InvestmentAssetClass,
    val unitPrice: Double,              // 有限正數 (> 0.0)
    val quoteCurrency: String,          // "HKD", "USD", 等 ISO-4217 代碼
    val quoteDate: String,              // ISO "yyyy-MM-dd"
    val fetchedAtMillis: Long,
    val provider: QuoteProviderId,
    val isDelayedOrEod: Boolean = true,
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
```

## 2. 投資持股模型（綁定至 `AccountEntity` 且 `type == AccountType.INVESTMENT`）

```kotlin
data class InvestmentHolding(
    val id: Long = 0L,
    val accountId: Long,                // 外鍵指向 AccountEntity.id (type == INVESTMENT)
    val canonicalSymbol: String,        // "0700.HK", "AAPL", "BTC"
    val displayName: String,            // 例：「騰訊控股」、「Apple」
    val assetClass: InvestmentAssetClass,
    val quantity: Double,               // 持有股數 / 單位數（>= 0, finite）
    val averageCost: Double? = null,    // 選填：原幣別平均買入成本
    val manualUnitPrice: Double? = null,// 選填：手動單價覆寫或 MANUAL 資產使用
    val manualCurrency: String = "HKD",
    val updatedAtMillis: Long,
)
```

## 3. 估值計算結果模型（純計算、不持久化）

```kotlin
data class HoldingValuation(
    val holding: InvestmentHolding,
    val quote: InvestmentQuote?,
    val unitPriceInQuoteCurrency: Double,
    val marketValueInQuoteCurrency: Double,
    val marketValueInHkd: Double,
    val fxRateToHkd: Double,            // 1.0 when quoteCurrency == "HKD"
    val unrealizedPnlInHkd: Double?,    // null when averageCost == null
    val unrealizedPnlPercent: Double?,
    val isStaleOrOffline: Boolean,
)
```

## 4. 驗證與不變量（Invariants）

1. 所有金額與股數乘法採用 `BigDecimal` 四捨五入至小數第 2 位（`RoundingMode.HALF_UP`），避免浮點誤差。
2. 一個 `InvestmentHolding` 僅能關聯至 `AccountType.INVESTMENT` 類型的帳戶；刪除該投資帳戶時一併清理其下持股。
3. API 單次回應解析失敗、回傳 `N/D`、負數或 `NaN` 時，視為無效回應並回退使用既有本機有效快取（絕不將有效快取覆寫為 0）。
4. BYOK 金鑰單獨存於加密偏好設定，**不屬於** `InvestmentHolding` 或任何雲端同步 JSON 結構。
