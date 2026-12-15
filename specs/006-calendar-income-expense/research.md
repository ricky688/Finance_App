# 技術調研 — 系統行事曆收支連動（006-calendar-income-expense）

## 1. Android Calendar Provider 查詢策略

- **核心 API**：`android.provider.CalendarContract`（`Calendars`、`Events`、`Instances`），支援 Android API 24+，無需新增任何第三方依賴。
- **為何優先查詢 `CalendarContract.Instances` 而非 `Events`**：
  - 系統行事曆中的重複事件（`RRULE` / `EXDATE`）在 `Events` 表僅有一筆主紀錄；若自行解析 `RRULE` 極易出錯且無法處理單次例外改期（`ORIGINAL_ID`）。
  - 使用 `CalendarContract.Instances.query(contentResolver, projection, beginMillis, endMillis)` 可由 Android 系統 Calendar Provider 原生展開所有重複場次與單次改期，直接回傳穩定的 `(EVENT_ID, BEGIN, END)` 組合。
- **唯讀原則**：
  - 僅在 `AndroidManifest.xml` 宣告 `<uses-permission android:name="android.permission.READ_CALENDAR" />`。
  - 不使用 `WRITE_CALENDAR`，確保絕不誤刪或污染使用者原本的行事曆。

## 2. 事件識別與重複場次去重設計

- **單次規則 vs 系列規則**：
  - `Scope.SINGLE_OCCURRENCE`：以 `occurrenceKey = "${calendarId}:${eventId}:${instanceBeginMillis}"` 精確綁定單一場次。
  - `Scope.RECURRING_SERIES`：以 `seriesKey = "${calendarId}:${eventId}"` 綁定整個重複系列，展開每個場次時各自產生獨立的 `occurrenceKey = "${calendarId}:${eventId}:${instanceBeginMillis}"` 供確認/略過狀態追蹤。
- **系統活動改期處理**：
  - 當單次活動被使用者改期時，`eventId` 不變但 `instanceBeginMillis` 會改變。透過比對 `eventId` 對應的唯一尚未確認規則，可自動更新排程時間，避免規則遺失。

## 3. 本機儲存方案比較

| 方案 | 優點 | 缺點 | 結論 |
| :--- | :--- | :--- | :--- |
| **A. 獨立 `AtomicFile` JSON（比照 `IncomeReminderStore.kt`）** | 不需升級 Room schema（維持 v8）、零遷移風險、可放入 `noBackupFilesDir` 避免跨裝置無效 `calendarId`/`eventId` 衝突 | 大量歷史紀錄查詢效率不如 SQL | **採用（主要推薦）** |
| **B. 新增 Room Entity（v8 -> v9 Migration）** | 支援複雜 SQL 聯表 | 系統 `calendarId`/`eventId` 為單機限定，備份到另一台手機後 ID 會失效，放入帳本 DB 反而增加同步負擔 | 不採用 |

**結論**：採用方案 A（`CalendarLinkStore.kt` + `AtomicFile` 於 `noBackupFilesDir`，比照既有 `specs/005-income-entry-reminders` 的 `IncomeReminderStore.kt`），並保留清晰的 schema 版本欄位與上限裁切（保留最近 200 筆確認/略過狀態，避免檔案膨脹）。

## 4. 背景提醒與前景刷新

- **前景同步**：開啟 App 或切換至每日頁 / 行事曆連動頁時，於 `Dispatchers.IO` 非同步刷新視窗內（前 14 天至後 60 天）的行事曆場次。
- **背景提醒（選用）**：沿用既有 AndroidX `WorkManager`（比照 `IncomeReminderWorker.kt`），僅排程下一筆最近到期的已綁定收支活動；通知文字預設去敏感化（「有一筆行事曆收支待確認」），點擊後進入 App 解鎖並呈現確認面板。

## 5. 與既有程式碼架構整合點

- `AndroidManifest.xml`：新增 `READ_CALENDAR`。
- `data/calendar/CalendarProviderReader.kt`：封裝 `ContentResolver` 查詢與介面抽象（方便單元測試注入假資料）。
- `data/calendar/CalendarLinkStore.kt`：`AtomicFile` 原子讀寫行事曆開關、已選行事曆 ID、收支綁定規則與場次確認紀錄。
- `util/CalendarCashflowMatcher.kt`：純 Kotlin 邏輯，負責合併系統場次與綁定規則、計算待確認清單與未來現金流預覽（完全可於 JVM Unit Test 驗證）。
- `ui/calendar/CalendarLinkSheet.kt`（或右側面板 `CalendarLinkPane`）：Material 3 Expressive 介面，含權限引導、行事曆挑選、活動列表與收支設定表單。
- `ui/home/HomeScreen.kt` & `ui/settings/SettingsSheet.kt`：每日頁待確認卡片入口與設定頁開關入口。
