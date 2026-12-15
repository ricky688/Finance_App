# 介面契約 — 系統行事曆收支連動（006-calendar-income-expense）

## 1. `CalendarEventDataSource` 契約

```kotlin
interface CalendarEventDataSource {
    fun hasReadPermission(): Boolean
    suspend fun listCalendars(): List<SystemCalendarInfo>
    suspend fun queryInstances(
        calendarIds: Set<Long>,
        windowStartMillis: Long,
        windowEndMillis: Long,
    ): List<CalendarEventInstance>
}
```

- **行為保證**：
  - `hasReadPermission() == false` 時，`listCalendars()` 與 `queryInstances()` 必須回傳空清單且**絕不拋出 `SecurityException`**。
  - `calendarIds.isEmpty()` 時直接回傳空清單，不發起 `ContentResolver` 查詢。
  - 所有查詢強制執行於 `Dispatchers.IO` 並正確關閉 `Cursor`。

## 2. `CalendarCashflowMatcher` 契約

```kotlin
data class PendingCalendarCashflowItem(
    val occurrenceKey: String,
    val rule: CalendarCashflowRule,
    val title: String,
    val scheduledAtMillis: Long,
    val isDueNow: Boolean,
    val sourceMissing: Boolean,
)

object CalendarCashflowMatcher {
    fun buildItems(
        rules: List<CalendarCashflowRule>,
        instances: List<CalendarEventInstance>,
        resolutions: List<CalendarOccurrenceResolution>,
        nowMillis: Long,
    ): List<PendingCalendarCashflowItem>
}
```

- **去重與排序保證**：
  - 已存在於 `resolutions` 的 `occurrenceKey` 必被排除。
  - 活動結束當下（`nowMillis >= eventEndMillis`）即進入待確認狀態並於 `[eventEndMillis, eventEndMillis + 30 * 60_000L]` 視窗內顯示 Live Notification（剩餘時間動態計算為 `(eventEndMillis + 30 * 60_000L - nowMillis).coerceAtLeast(0L)`）；若超過 30 分鐘仍未處理，通知自動逾時收回，但項目保留於每日頁待確認卡片。
  - `isDueNow == true` 排於最前，其次依 `scheduledAtMillis` 由近至遠排序。

## 3. UI 確認寫入帳本契約

- 使用者點擊「確認入帳」→ 開啟/提交確認資料 `(rule, actualAmount, accountId, category, timestamp, note)` → 觸發既有 `FinanceIntent.AddTransaction(...)` → 僅於交易成功回調後寫入 `CalendarOccurrenceResolution(status = CONFIRMED, transactionId = newId)`。
- 若交易寫入失敗，**不得**標記為 `CONFIRMED`，保留在待確認清單供使用者重試。
