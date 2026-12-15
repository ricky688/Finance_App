# 既有資料與排程

- `FinanceIntent.AddTransaction` 在 `ui/FinanceViewModel.kt` 建立交易時使用 `System.currentTimeMillis()`。交易實體的 `timestamp` 也用於記帳日期，且舊資料沒有完整的手動來源及首次儲存時間。通知來源只有部分記錄有額外欄位。新樣本由明確的 UI 提交路徑提供。
- 經授權在手機上篩選 VibeFinance 專屬 logcat。可讀範圍是一天，283 行中沒有可辨識為手動收入儲存的訊號。週末下午用作合成驗收範例，未視為手機已驗證的模式。
- 既有 WorkManager、通知權限及通知通道做法可沿用。提醒採近似時間，發送前檢查權限與通道，使用獨立工作和通道。 [Android 通知權限](https://developer.android.com/develop/ui/compose/notifications/notification-permission)
