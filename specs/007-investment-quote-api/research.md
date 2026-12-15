# 技術調研 — 免費投資報價 API 比較與架構選型（007-investment-quote-api）

> 調研基準：參照本專案既有的 [ExchangeRates.kt](../../app/src/main/java/com/example/vibefinance/data/currency/ExchangeRates.kt)（使用免金鑰 Frankfurter API + `AtomicFile` 原子快取 + 僅傳公開代碼的隱私設計），於 2026 年檢視目前主流免費股票、ETF 與加密貨幣行情 API。

## 1. 股票與 ETF 免費報價 API 比較表

| 供應商 | 港股（HKEX）支援 | 美股 / ETF 支援 | 是否需要 API Key | 免費額度 / 限制 | 資料型態 | 穩定性與合規風險 | 建議定位 |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **Stooq** (`stooq.com/q/l/`) | **支援**（如 `700.hk`, `2800.hk`） | **支援**（如 `aapl.us`, `voo.us`） | **免金鑰** | 溫和節流（無固定 Token 配額） | 每日收盤價（EOD CSV） | 無官方 JSON SLA；僅限低頻查詢 | **預設免金鑰 EOD 來源（最接近 Frankfurter 零門檻體驗）** |
| **Twelve Data** | **支援**（含 HKEX 與全球主要市場） | **支援** | **需免費註冊 Key（BYOK）** | 800 credits/日、約 8 次/分 | 結構化 JSON、支援即時/延遲報價與批次查詢 | 官方正式免費方案，穩定性高 | **首選進階 BYOK 來源（港股+美股+ETF 一站搞定）** |
| **Finnhub** | 免費版不含港股（限付費） | **支援**（美股/ETF 即時） | **需免費註冊 Key（BYOK）** | 60 次/分 | 結構化 JSON、美股即時報價 | 官方正式免費方案，高穩定度 | **次選 BYOK 來源（純美股使用者最寬鬆額度）** |
| **Alpha Vantage** | 缺港股 / 覆蓋受限 | 支援 | 需註冊 Key | **僅 25 次/日** | JSON | 免費額度過低，不敷多檔持股使用 | 不推薦 |
| **Yahoo Finance 非官方端點** | 支援（`0700.HK`） | 支援 | 免金鑰（但需 Cookie/Crumb 繞過） | 非官方，易觸發 HTTP 429 / 封鎖 | 非公開內部 JSON | **違反服務條款風險且經常無預警改版中斷** | **不建議納入正式上架 App 預設來源** |

## 2. 加密貨幣免費報價 API 比較表（選配）

| 供應商 | 是否需要 API Key | 免費額度 / 限制 | 原生支援 HKD 報價 | 注意事項 |
| :--- | :--- | :--- | :--- | :--- |
| **Binance Public REST** (`/api/v3/ticker/price`) | **免金鑰** | 6,000 weight/分（單次價格查詢 weight=1） | 否（主要以 USDT 計價，可搭配本機 USD→HKD 匯率） | 零金鑰額度最高；部分地區 ISP 可能限制主網域 |
| **CoinGecko Public / Demo** (`/api/v3/simple/price`) | 公開免金鑰（或免費 Demo Key） | 免金鑰約 10–30 次/分（共用 IP 易 429）；免費 Demo Key 達 100 次/分 | **是**（原生支援 `vs_currencies=hkd,usd`） | 幣種最全，建議搭配 15 分鐘本機快取避免 429 |
| **CoinCap v3** | 需 Bearer Token | 500 credits/月、5 次/分 | 否（USD） | 免費月配額偏少，不推薦作為主來源 |

## 3. 為何不能像匯率（Frankfurter）一樣找到「完全免金鑰又即時的全球股市 API」？

- 歐洲央行（ECB）公開發布無版權限制的參考匯率，因此 Frankfurter 得以完全免費、免金鑰營運。
- 相反地，港交所（HKEX）、NYSE、NASDAQ 對即時報價收取交易所授權費，因此**沒有任何合規且穩定的免費免金鑰即時股票 JSON API**。
- 面對這個現實限制，對個人記帳 App 最務實、最永續的設計是 **可插拔的 `InvestmentQuoteProvider` 策略模式**：
  1. **開箱即用（免金鑰）**：股票/ETF 採 **Stooq 每日收盤報價**（搭配 15 分鐘冷卻 + 7 天離線快取）；加密貨幣（若啟用）採 **CoinGecko 公開查詢**（失敗時可選退回 Binance USDT 報價）。
  2. **進階盤中（BYOK 免費 Key）**：允許使用者在設定填入自己的免費 **Twelve Data** 或 **Finnhub** API Key，即刻升級為結構化 JSON 盤中報價。
  3. **手動覆寫保底**：任何冷門基金、債券或 API 暫時失效時，使用者隨時可手動輸入最新單價，確保資產淨值永遠可用。

## 4. 既有機制複用點

- **網路與快取範本**：直接比照 `data/currency/ExchangeRates.kt`（`HttpsURLConnection`、關閉重導向、8 秒逾時、`MAX_RESPONSE_BYTES` 限制、`AtomicFile` 原子寫入、`Mutex` 防重複請求）。
- **外幣換算**：複用 `ExchangeRateRepository` 將 USD / EUR / JPY 等報價單價換算為 HKD。
- **資產模型**：既有的 `AccountEntity` 已有 `AccountType.INVESTMENT`；建議將持股清單（`InvestmentHoldingEntity` 或本機結構化資料）與 `AccountEntity` 透過 `accountId` 關聯，同時保留原有純手動 `AccountType.INVESTMENT` 帳戶完全相容。
