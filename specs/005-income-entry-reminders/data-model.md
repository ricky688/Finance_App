# 本機學習資料

| 實體及欄位 | 規則 |
| --- | --- |
| `IncomeEntrySample.day` | 手動提交成功時的本地日期。保留最近 180 日，未來日期不參與計算。 |
| `IncomeEntrySample.quarterHour` | 儲存時的本地 15 分鐘時段，整數 0–95。轉時區後保留當時觀察到的時段。 |
| `IncomeEntrySample.categoryKey` | 有明確分類時儲存目前的分類識別。未分類及通用「其他收入」用 null。每組日期和分類只保留最早的樣本，最多 512 筆，滿時刪最舊樣本。 |
| `IncomeReminderRule.key` | 每週規則以 ISO 星期幾識別。每月規則以收入分類識別。調整時間沿用原鍵。 |
| `IncomeReminderRule.schedule` | 週規則包含星期幾和本地時間。月規則包含 1–31 日或月底和本地時間。短月夾至月底。 |
| `IncomeReminderRule.decision` | 僅使用者明確確認的規則可排程。略過或移除的建議保持隱藏，直至清除學習。 |
| `IncomeReminderState.enabled` | 預設 false。關閉清空學習資料、規則及發送記錄，取消相關工作與通知。 |
| `IncomeReminderState.lastDeliveredDay` | 最近取得發送權的本地日期。當日等於或早於此日期時略過。工作重跑、時鐘回調及多條規則共用這一上限。 |
| `IncomeReminderState.notificationToken` | 每次發送時產生的本機一次性識別。點擊通知時核對並消費，關閉或清除學習時一併失效。 |

樣本屬於記帳操作的時間觀察，一般交易編輯、刪除或還原不建立新樣本。完整帳目替換清空衍生資料與排程，保留使用者是否開啟功能的選擇。狀態不參與備份、Drive 同步或原有交易 schema。通知不含分類、金額或帳戶資訊。
