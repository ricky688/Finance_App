# 資料模型 — 系統行事曆收支連動（006-calendar-income-expense）

## 1. 系統行事曆唯讀投影模型（不落盤）

```kotlin
data class SystemCalendarInfo(
    val calendarId: Long,
    val displayName: String,
    val accountName: String,
    val colorInt: Int,
    val isPrimary: Boolean,
)

data class CalendarEventInstance(
    val calendarId: Long,
    val eventId: Long,
    val title: String,
    val beginMillis: Long,
    val endMillis: Long,
    val allDay: Boolean,
    val isRecurring: Boolean,
) {
    val occurrenceKey: String get() = "$calendarId:$eventId:$beginMillis"
}
```

## 2. 本機持久化模型（`noBackupFilesDir/calendar_links.json`，`AtomicFile`）

```kotlin
enum class CalendarCashflowType { INCOME, EXPENSE }

enum class CalendarLinkScope { SINGLE_OCCURRENCE, RECURRING_SERIES }

enum class OccurrenceResolutionStatus { CONFIRMED, SKIPPED }

data class CalendarCashflowRule(
    val ruleId: String,                 // UUID
    val calendarId: Long,
    val eventId: Long,
    val scope: CalendarLinkScope,
    val anchorBeginMillis: Long?,       // SINGLE_OCCURRENCE 紀錄原始開始時間；改期時可自動更新
    val cachedTitle: String,            // 僅供系統事件刪除或權限撤銷時顯示
    val type: CalendarCashflowType,
    val expectedAmount: Double,         // > 0, finite
    val currencyCode: String = "HKD",
    val category: String,
    val accountId: Long?,               // null 表示確認時由使用者挑選；不得指向 INVESTMENT
    val note: String = "",
    val createdAtMillis: Long,
)

data class CalendarOccurrenceResolution(
    val occurrenceKey: String,          // "$calendarId:$eventId:$beginMillis"
    val ruleId: String,
    val status: OccurrenceResolutionStatus,
    val transactionId: Long? = null,    // status == CONFIRMED 時記錄對應的帳本 ID
    val resolvedAtMillis: Long,
)

data class CalendarLinkSnapshot(
    val schemaVersion: Int = 1,
    val enabled: Boolean = false,
    val remindersEnabled: Boolean = false,
    val selectedCalendarIds: Set<Long> = emptySet(),
    val rules: List<CalendarCashflowRule> = emptyList(),
    val resolutions: List<CalendarOccurrenceResolution> = emptyList(), // 上限保留最近 200 筆
)
```

## 3. 驗證與不變量（Invariants）

1. `expectedAmount` 必須為有限正數（`> 0.0 && isFinite()`）。
2. `occurrenceKey` 在 `resolutions` 中唯一；同一 `occurrenceKey` 一旦成為 `CONFIRMED` 或 `SKIPPED`，不得再次進入「待確認清單」。
3. 若 `rule.accountId` 指向的帳戶已被刪除或為 `AccountType.INVESTMENT`，在確認面板中自動回退為使用者預設日常帳戶並提示選擇，不崩潰、不寫入非法外鍵。
4. `resolutions` 超過 200 筆時依 `resolvedAtMillis` 由舊到新裁切，確保本機檔案大小有界（`< 128 KB`）。
