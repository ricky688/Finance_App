# 實作計畫 — 系統行事曆收支連動（006-calendar-income-expense）

## 技術脈絡與憲章檢查

- **技術棧**：Kotlin、Jetpack Compose Material 3 Expressive、Android `CalendarContract`（SDK 24+）、AndroidX WorkManager、既有 `FinanceViewModel` / `FinanceIntent` 與 `VibeMotion`。
- **資料庫與同步影響**：**零 Room schema 變更**（維持 `VibeFinanceDatabase` v8）；所有行事曆規則為裝置本機綁定，以 `AtomicFile` 存於 `noBackupFilesDir`，不影響既有雲端備份格式與跨裝置同步。
- **憲章合規檢查**：
  - [x] **財務正確性優先**：不自動寫入交易、不自動加減帳戶餘額；所有入帳皆經使用者確認後呼叫既有的原子交易寫入路徑。
  - [x] **隱私與權限最小化**：僅申請 `READ_CALENDAR`，不讀取聯絡人/簡訊/非選定行事曆，不將活動內容上傳任何伺服器。
  - [x] **單一介面與大螢幕適配**：手機使用全螢幕 / BottomSheet；寬螢幕（`>=600dp`）使用右側 28dp 圓角 `StaggeredPane`，絕不推擠左側內容。
  - [x] **可測試性**：所有 `CalendarContract` 存取透過 `CalendarEventDataSource` 介面抽象，核心匹配/去重/排程邏輯以純 Kotlin 實作，支援完整 JVM 單元測試。

## 專案檔案結構規劃

```text
app/src/main/java/com/example/vibefinance/
├── data/calendar/
│   ├── CalendarModels.kt              # 行事曆帳號、展開場次、收支綁定規則與場次狀態模型
│   ├── CalendarEventDataSource.kt     # 介面 + AndroidCalendarEventDataSource (CalendarContract)
│   └── CalendarLinkStore.kt           # AtomicFile 本機儲存（noBackupFilesDir）
├── util/
│   └── CalendarCashflowMatcher.kt     # 純邏輯：展開合併、改期偵測、待確認清單與現金流彙總
├── service/
│   └── CalendarCashflowWorker.kt      # 選用：WorkManager 單次提醒排程（不洩漏帳目細節）
└── ui/calendar/
    ├── CalendarLinkViewModelHelper.kt # 整合至 FinanceViewModel 或獨立狀態協調器
    ├── CalendarLinkPane.kt            # 行事曆選擇、活動瀏覽、收支綁定表單（支援 StaggeredPane）
    └── PendingCalendarCashflowCard.kt # 每日頁「待確認行事曆收支」M3E 卡片與一鍵確認
```

## 分階段實作策略

### Phase 1 — 資料層與純邏輯核心（US1 / US2 / US3 基礎）
1. 在 `AndroidManifest.xml` 加入 `READ_CALENDAR` 權限宣告。
2. 建立 `CalendarModels.kt`、`CalendarEventDataSource.kt`（查詢 `Calendars` 與 `Instances`，嚴格限縮於 `selectedCalendarIds` 與時間視窗 `[now - 14d, now + 60d]`）。
3. 建立 `CalendarLinkStore.kt`，以 `AtomicFile` 原子讀寫 `calendar_links.json`（含 schemaVersion、enabled、selectedCalendarIds、rules、occurrenceStates），並在完整資料還原/清除時呼叫 `clear()`。
4. 建立 `CalendarCashflowMatcher.kt`，處理：
   - 單次事件與重複系列規則展開
   - 事件改期自動跟隨（同 `eventId` 的未確認單次規則）
   - 刪除/失聯事件標記 `SOURCE_MISSING`
   - 依 `occurrenceKey` 去重，產出「待確認清單」與「未來預計現金流清單」

### Phase 2 — UI/UX 與互動流程（US1 / US2）
1. **設定入口（`SettingsSheet.kt`）**：新增「行事曆收支連動」設定區（開關、權限狀態、選擇連結的行事曆清單、通知提醒開關）。
2. **行事曆活動與綁定介面（`CalendarLinkPane.kt`）**：
   - 依日期分組呈現系統行事曆活動，已綁定者顯示收支膠囊標籤（收入 / 支出 + 金額）。
   - 點擊活動開啟收支綁定表單：切換 `收入 / 支出`、金額輸入、幣別、分類、預設帳戶（排除 `INVESTMENT`）、套用範圍（僅此次 / 整個重複系列）。
   - 使用 `VibeMotion` 彈簧動效與 `MotionLevel.MINIMAL` 降級。
3. **每日頁待確認卡片（`PendingCalendarCashflowCard.kt`）**：
   - 當有到期未處理的活動時，於每日頁顯示精簡 M3E 卡片。
   - 使用者可點「確認入帳」（可先編輯實際金額與帳戶，確認後觸發既有 `FinanceIntent.AddTransaction` 並標記 `CONFIRMED`）或「略過」（標記 `SKIPPED`）。

### Phase 3 — Live Notification（30 分鐘）與大螢幕適配（US2 / US3）
1. 建立 `CalendarCashflowNotification.kt` 與 `CalendarCashflowWorker.kt`：
   - 沿用 `PaymentLoggingNotification.kt` 的 Live Notification 架構：`setOngoing(true)`、`setTimeoutAfter(30 * 60_000L)`、API 36+ `setRequestPromotedOngoing(true)`、`setShortCriticalText(...)`、`setUsesChronometer(true)` + `setChronometerCountDown(true)` 倒數至 `endMillis + 30 分鐘`。
   - 於活動結束當下（`event.endMillis`）觸發；若 WorkManager 略為延遲但仍在 30 分鐘視窗內，動態將 `timeoutAfter` 設為剩餘毫秒數；若已超過 30 分鐘視窗則不補發 Live Notification，改由每日頁待確認卡片承接。
   - 通知提供「確認入帳」（進入 App 解鎖並開啟該場次確認面板）與「略過此次」（廣播立即寫入 `SKIPPED` 並取消通知）。
2. 於大螢幕（`>=600dp`）將 `CalendarLinkPane` 整合進右側 `StaggeredPane`；於每日頁「理財節奏」顯示未來預計收支標記（不影響既有已發生交易熱度計算）。

## 驗證策略

- 詳見 [quickstart.md](quickstart.md)：以假資料源 (`FakeCalendarEventDataSource`) 與可注入時鐘完成 JVM 單元測試（權限拒絕、重複事件展開、改期跟隨、防重複入帳、帳戶刪除降級），再於授權的 Waydroid 驗證權限流程與 UI 互動。
