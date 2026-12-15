# 功能規格 — 投資資產與免費報價 API 連動（007-investment-quote-api，TBC）

**狀態**：TBC 規劃完成（待使用者確認供應商方案與產品邊界後進入 `/speckit-tasks`）  
**語言與範圍**：繁體中文（zhtc）；Android 應用程式（VibeFinance）

## 1. 背景與目標

VibeFinance 目前已支援 `AccountType.INVESTMENT` 資產類型，以及透過免金鑰的 Frankfurter API 自動取得外幣匯率（`ExchangeRates.kt`）。使用者希望為投資帳戶加入類似的免費報價 API 連動功能，自動查詢持股 / ETF / 加密貨幣的參考市價，免除手動逐筆更新投資淨值的麻煩。

由於全球股市（特別是港股 HKEX + 美股 + ETF）的免費公開 API 與匯率 API 生態不同（多數即時報價皆需 API Key 或有每日配額限制），本規格採用「**免金鑰開箱即用 + 選配自備免費 API Key（BYOK）+ 本機快取與離線降級**」的可插拔架構，並將關鍵決策列為 TBC 供使用者拍板。

## 2. 使用者故事與優先級

### US1（P1）— 為投資帳戶新增持股代碼並自動取得免費參考報價
- **情境**：使用者在「資產」頁的 `INVESTMENT` 類型帳戶中，新增或編輯投資標的（例如港股 `0700.HK`、美股 `AAPL`、ETF `VOO` / `2800.HK`、或加密貨幣 `BTC`），填寫持有股數／單位數（可選填平均成本）。
- **驗收準則**：
  1. 沿用 `ExchangeRates.kt` 的網路設計原則：**僅傳送公開標的代碼（Ticker）與市場別**，絕不上傳持股數量、帳戶名稱、成本或總金額。
  2. 點擊「更新報價」或開啟資產頁（超過快取冷卻時間如 15 分鐘）時，自動抓取參考單價、報價幣別、報價日期與資料來源標籤（例如 `Stooq EOD` / `Twelve Data` / `CoinGecko`）。
  3. 外幣計價標的（例如 USD）自動透過既有 `ExchangeRateRepository` 換算成港幣（HKD）呈現估值。
  4. 無網路或 API 限流（HTTP 429）時，優雅降級顯示最近一次本機快取報價與「離線／快取時間」提示，絕不閃退或覆蓋為 0。

### US2（P1）— 投資估值與日常帳本嚴格隔離
- **情境**：市場報價波動導致投資帳戶市值每日上下變動。
- **核心財務安全規則**：
  - 報價更新所產生的市值變動**屬於未實現損益（Unrealized P&L）**，**絕不**自動產生日常支出／收入 `TransactionEntity`，也**絕不**影響每日預算或歷史收支統計。
  - 若使用者未連結報價或無網路，仍可手動輸入單價或維持原本的手動投資帳戶餘額模式（100% 向後相容）。

### US3（P2）— 報價來源切換與自備免費 API Key（BYOK）
- **情境**：預設免金鑰來源（如 Stooq 每日收盤價）無法滿足盤中更新需求時，進階使用者可在設定頁選擇其他免費供應商（如 Twelve Data 免費方案支援港股+美股+ETF，或 Finnhub 支援美股+ETF）並輸入自己的免費 API Key。
- **驗收準則**：
  1. APK 內**絕不硬編碼**任何開發者私人 API Key。
  2. 使用者輸入的 API Key 以本機加密儲存（Android Keystore / `EncryptedSharedPreferences`），**絕不寫入明文 JSON 備份或 Google Drive 同步檔**，亦不輸出至 Logcat。
  3. 提供「測試連線」按鈕，即時回饋驗證結果與剩餘額度／錯誤提示。

### US4（P2，選配）— Google Finance 股價通知攔截加速更新
- **情境**：使用者本身有在 Google App 追蹤特定股票並開啟 Google Finance 價格提醒通知；在 VibeFinance 設定中手動開啟「Google Finance 通知報價更新」後，系統透過既有的 `PaymentNotificationListener` 本機解析來自 Google App（`com.google.android.googlequicksearchbox`）且符合使用者已追蹤持股代碼的股價通知。
- **驗收準則**：
  1. 僅作為**選配即時加速器（Opportunistic Booster）**，不取代主要報價 API（Stooq／CoinGecko／BYOK）。
  2. 當通知包含明確單價（例如 `NVDA $142.50`、`0700.HK HK$412.60`）且通過合理數值與幣別檢查時，即時寫入本機報價快取（標示來源為 `Google Finance 通知`）；若通知僅含漲跌幅無明確單價，則不覆寫現有快取（可選觸發一次節流後的報價刷新）。
  3. 全程 100% 本機執行、不新增權限、絕不建立日常交易或更動每日預算。

## 3. 非功能與合規需求

- **流量與快取保護**：比照 `ExchangeRates.kt` 實作 `Mutex` 併發去重、15 分鐘內不重複請求同一標的、單次回應大小上限（`MAX_RESPONSE_BYTES`）、7 天離線快取保留與合理數值邊界檢查（`price.isFinite() && price > 0`）。
- **來源與免責標示**：在投資卡片清楚標示資料來源、報價時間（延遲／收盤價）與「僅供個人記帳參考，非投資建議」。
- **UI/UX**：遵循 Material 3 Expressive 設計，資產金額使用自適應字級不截斷，支援 `MotionLevel.MINIMAL`。

## 4. 已確認決策與待確認事項

1. **首期支援資產類別（已確認）**：完整涵蓋 **港股（HKEX）+ 美股 + ETF + 加密貨幣**（另保留手動單價覆寫作為保底）。
2. **預設免費報價策略（已確認）**：採用**混合方案** — 預設免金鑰 **Stooq（港股／美股／ETF 每日收盤價）+ CoinGecko（加密貨幣，Binance 公開端點作為備援）**，另於設定頁提供進階選配 **BYOK（Twelve Data／Finnhub）**，絕不在 APK 內硬編碼共用預設 Key。
3. **Google Finance 通知攔截（選配補強）**：列為選配功能（預設關閉），複用既有 `NotificationListenerService` 作為本機即時報價加速器。
4. **單一帳戶多標的與餘額連動（待最後確認，預設採納）**：一個 `INVESTMENT` 帳戶內支援管理多檔持股；卡片顯示持股總參考市值與未實現損益，並提供開關讓使用者決定是否以持股總市值同步該投資帳戶餘額（絕不寫入日常收支或影響每日預算）。
