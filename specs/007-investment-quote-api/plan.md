# 實作計畫 — 投資資產與免費報價 API 連動（007-investment-quote-api，TBC）

## 技術脈絡與憲章檢查

- **技術棧**：Kotlin、Jetpack Compose Material 3 Expressive、標準 `HttpsURLConnection`（比照 `ExchangeRates.kt`，零新增重量級 HTTP 依賴）、`AtomicFile` 快取、Room（待 TBC 確認持股落盤方式，若需跨裝置同步則做安全可逆的 DB v8→v9 Migration）、既有 `ExchangeRateRepository`。
- **憲章合規檢查**：
  - [x] **財務與預算隔離**：投資報價更新僅影響投資估值／未實現損益，絕不自動建立日常交易或更動每日預算。
  - [x] **零金鑰外洩**：APK 內不嵌入任何私人 API Key；BYOK 金鑰僅以本機加密儲存，永不進入明文匯出檔、Google Drive 同步備份或 Logcat。
  - [x] **隱私最小化**：發往報價 API 的請求僅包含公開代碼（例如 `0700.HK`、`AAPL`、`bitcoin`），絕不夾帶股數、成本或帳戶資訊。
  - [x] **離線優先與優雅降級**：支援 15 分鐘冷卻快取與 7 天離線快取；限流（429）或斷網時保留最後已知有效報價並明確標示快取時間與手動編輯入口。

## 專案檔案結構規劃

```text
app/src/main/java/com/example/vibefinance/
├── data/investment/
│   ├── InvestmentQuoteModels.kt        # 標的識別、報價模型、估值快照與供應商枚舉
│   ├── InvestmentQuoteProvider.kt      # 介面 + StooqProvider / TwelveDataProvider / FinnhubProvider / CoinGeckoProvider
│   ├── InvestmentQuoteRepository.kt    # 仿 ExchangeRateRepository：Mutex、AtomicFile 快取、TTL、離線退回
│   ├── InvestmentApiKeyStore.kt        # BYOK API Key 本機加密儲存（絕不參與雲端同步）
│   └── InvestmentHoldingEntity.kt      # （視 TBC 決定）持股項目 Entity 與 DAO（綁定 AccountType.INVESTMENT）
├── util/
│   └── InvestmentValuationEngine.kt    # 純 Kotlin 估值引擎：多幣別換算、總市值、未實現損益（BigDecimal）
└── ui/accounts/
    ├── InvestmentHoldingsSection.kt    # 投資帳戶內持股列表、報價狀態膠囊、一鍵刷新與手動覆寫
    └── InvestmentQuoteSettingsCard.kt  # 設定頁報價來源選擇、BYOK 金鑰管理與連線測試
```

## 分階段實作策略（待 TBC 拍板後展開 `/speckit-tasks`）

### Phase 1 — 報價供應商與快取引擎（仿 `ExchangeRates.kt`）
1. 定義 `AssetClass`（`EQUITY_HK`, `EQUITY_US`, `ETF`, `CRYPTO`, `MANUAL`）、`NormalizedSymbol` 規格化工具（例如自動將 `0700` / `700.HK` 正規化為不同供應商所需的格式 `700.hk` / `0700:HKEX`）。
2. 建立 `InvestmentQuoteRepository`：
   - 沿用 `ExchangeRateRepository` 的 `AtomicFile` + `Mutex` 模式，於 `cacheDir/investment_quotes/` 快取各標的最新報價。
   - 15 分鐘內預設回傳快取（支援使用者手動強制刷新並附節流保護避免觸發 429）。
   - 內建回應位元組上限（`MAX_RESPONSE_BYTES = 32_768`）、禁止自動重導向、嚴格驗證 `price.isFinite() && price > 0`。
3. 實作首期供應商 Adapter：
   - `StooqEodProvider`（免金鑰，解析單行 CSV 並處理 `N/D` 無資料回應）
   - `TwelveDataProvider`（BYOK，支援 HKEX + US + ETF，單次批次請求節省每日 800 credits）
   - `FinnhubProvider`（BYOK，美股/ETF）
   - `CoinGeckoProvider`（選配免金鑰／Demo Key，支援原生 HKD/USD 報價）

### Phase 2 — 估值引擎與資料持久化
1. 建立純 Kotlin `InvestmentValuationEngine`，以 `BigDecimal` 計算單檔持股市值、原幣/港幣折合市值（串接 `ExchangeRateRepository`）與未實現損益（若有輸入成本）。
2. 依使用者對 TBC #3/#4 的決定落實持股持久化（若需跨裝置雲端備份同步，則擴充 Room v8→v9 Migration 與 `SyncBackupPayload` 向後相容欄位；若僅先做本機實驗版，可採 `AtomicFile`）。

### Phase 3 — UI/UX 與設定整合
1. 在 `AccountsScreen` / `AssetEditorScreen` 的 `AccountType.INVESTMENT` 區塊整合持股清單、報價來源與更新時間徽章（比照 `CurrencyRateStatus.kt` 的 `LinearWavyProgressIndicator` 與離線重試提示）。
2. 在 `SettingsSheet` 加入投資報價來源設定卡片（切換預設供應商、選填 BYOK API Key、測試連線、清除快取、Google Finance 通知報價攔截開關）。

### Phase 4 — Google Finance 通知攔截（選配即時報價加速器）
1. 新增純 Kotlin 解析器 `util/GoogleFinanceNotificationParser.kt`，僅處理來自 Google App（`com.google.android.googlequicksearchbox`）且標題／內文命中使用者現有 `InvestmentHolding` 代碼或名稱的通知。
2. 於 `PaymentNotificationListener.kt` 增設低耦合掛鉤：當使用者已開啟該選配開關且成功解析出合理單價與幣別時，將報價原子寫入 `InvestmentQuoteRepository` 快取（`provider = QuoteProviderId.GOOGLE_FINANCE_NOTIFICATION`），絕不觸發任何付款記帳流程。

## 驗證策略

- 詳見 [quickstart.md](quickstart.md)：以離線 fixture（CSV / JSON 模擬回應、HTTP 429 限流、斷網退回快取、多幣別 `BigDecimal` 精確度測試）進行完整 JVM 單元測試，不依賴真實網路即可穩定通過 CI；再於授權 Waydroid 驗證資產頁投資卡片與設定頁流程。
