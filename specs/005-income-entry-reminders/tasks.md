# Tasks — 手動收入記帳提醒

**設計資料**　[規格](spec.md)、[計畫](plan.md)、[資料模型](data-model.md)、[查證](research.md)、[驗收](quickstart.md)

## 第一階段 — 準備

- [X] T001 核對 `app/build.gradle.kts` 的 WorkManager 與日期 desugaring，以及 `app/src/main/AndroidManifest.xml` 的通知權限。沿用現有依賴，為新功能指定獨立通道和工作名稱。

## 第二階段 — 共用基礎

- [X] T002 建立 `app/src/main/java/com/example/vibefinance/data/IncomeReminderStore.kt` 的有界、本機原子儲存和測試注入點。依 [data-model.md](data-model.md) 實作 `IncomeEntrySample.day`、`IncomeEntrySample.quarterHour`、`IncomeEntrySample.categoryKey`、`IncomeReminderRule.key`、`IncomeReminderRule.schedule`、`IncomeReminderRule.decision`、`IncomeReminderState.enabled`、`IncomeReminderState.lastDeliveredDay`、`IncomeReminderState.notificationToken` 的驗證與預設值。
- [X] T003 [P] 在 `app/src/main/java/com/example/vibefinance/ui/main/MainScreen.kt` 明確標記普通新增收入的來源。在 `app/src/main/java/com/example/vibefinance/ui/FinanceViewModel.kt` 於確認成功儲存後且開關啟用時寫入樣本。依 [data-model.md](data-model.md) 取得 `IncomeEntrySample.day`、`IncomeEntrySample.quarterHour`、`IncomeEntrySample.categoryKey`。學習資料寫入失敗不可改變交易儲存結果。
- [X] T004 [P] 在 `app/src/main/java/com/example/vibefinance/data/InMemoryDatabase.kt` 的完整重設和替換式匯入，以及 `app/src/main/java/com/example/vibefinance/util/FullAppBackupEngine.kt` 的完整還原成功後清除本機學習資料和排程。依 [data-model.md](data-model.md) 保留 `IncomeReminderState.enabled`，並維持一般合併同步與現有備份格式。

## 第三階段 — US1 常用星期與時段（P1，MVP）

**目標**　讓使用者確認獨立的週六、週日或其他星期提醒。

**獨立驗收**　以六週樣本產生兩個週末建議。確認前保持靜默。有資格且尚未記收入的一天只通知一次，點擊開啟空白收入表單。

- [X] T005 [P] [US1] 在 `app/src/test/java/com/example/vibefinance/util/IncomeReminderPatternsTest.kt` 加入可注入時鐘的週模式樣本，涵蓋兩個週末日、當日重複、樣本不足、離群時段和近期窗。
- [X] T006 [P] [US1] 在 `app/src/test/java/com/example/vibefinance/service/IncomeReminderDeliveryTest.kt` 定義發送驗收案例，涵蓋已記收入、已發送、關閉提醒、無權限、跨日延遲、夏令時間及時區變更。
- [X] T007 [US1] 依計畫在 `app/src/main/java/com/example/vibefinance/util/IncomeReminderPatterns.kt` 實作每週候選計算。按 [data-model.md](data-model.md) 產生每週 `IncomeReminderRule.key`、`IncomeReminderRule.schedule`，並依 `IncomeReminderRule.decision` 隱藏已略過的建議或保留已確認的時段。
- [X] T008 [US1] 在 `app/src/main/java/com/example/vibefinance/service/IncomeReminderWorker.kt` 實作單次工作、通知通道、下一次排程及同日抑制。依 [data-model.md](data-model.md) 檢查 `IncomeReminderState.enabled`、`IncomeReminderState.lastDeliveredDay`、`IncomeReminderRule.decision` 和 `IncomeReminderRule.schedule`。在 `app/src/main/AndroidManifest.xml` 與 `app/src/main/java/com/example/vibefinance/MainActivity.kt` 接入時鐘／時區重算及前景重核。
- [X] T009 [US1] 在 `app/src/main/java/com/example/vibefinance/ui/settings/IncomeReminderSettings.kt` 提供開關、學習進度、確認／略過、調整時間、移除及清除學習。在 `app/src/main/java/com/example/vibefinance/ui/settings/SettingsSheet.kt` 接入既有分組樣式。遵守 [data-model.md](data-model.md) 的 `IncomeReminderState.enabled` 和 `IncomeReminderRule.decision`，並使用五套 `app/src/main/res/values*/strings_income_reminders.xml` 語系資源。
- [X] T010 [US1] 在 `app/src/main/java/com/example/vibefinance/MainActivity.kt` 驗證並消費一次性提醒入口，在 `app/src/main/java/com/example/vibefinance/ui/main/MainScreen.kt` 透過現有 App 鎖及收入頁路由保護編輯中草稿。用 `specs/005-income-entry-reminders/quickstart.md` 的裝置流程驗收。
- [X] T011 [US1] 在 `specs/005-income-entry-reminders/quickstart.md` 記錄週末建議、未授權、抑制、去重與通知點擊的 Waydroid 結果，遵循 `AGENTS.md` 的 ARTEMIS 探索規則。

## 第四階段 — US2 每月薪金及其他固定收入（P2）

**目標**　以收入分類推斷每月固定日期或月底，照顧短月和已記帳情況。

**獨立驗收**　用月底薪金與每月 15 日資料分別產生建議，比對閏月及短月，並確認週月碰撞、同類已記收入和不相關收入的差異。

- [X] T012 [P] [US2] 在 `app/src/test/java/com/example/vibefinance/util/IncomeReminderPatternsTest.kt` 加入固定日、月底、閏年、混雜月份和未分類樣本。在 `app/src/test/java/com/example/vibefinance/service/IncomeReminderDeliveryTest.kt` 覆蓋同分類與不同分類抑制、同日週月碰撞。
- [X] T013 [US2] 在 `app/src/main/java/com/example/vibefinance/util/IncomeReminderPatterns.kt` 實作按 [data-model.md](data-model.md) 的 `IncomeEntrySample.categoryKey` 分組、月模式擬合與日期夾限。擴充 `app/src/main/java/com/example/vibefinance/service/IncomeReminderWorker.kt`，採 `IncomeReminderRule.key`、`IncomeReminderRule.schedule` 計算月提醒及同月抑制，與週規則共用 `IncomeReminderState.lastDeliveredDay`。
- [X] T014 [P] [US2] 在 `app/src/main/java/com/example/vibefinance/ui/settings/IncomeReminderSettings.kt` 顯示分類和日期，支援調整固定日／月底與時間，驗證 [data-model.md](data-model.md) 的 `IncomeReminderRule.schedule`。補齊五套 `app/src/main/res/values*/strings_income_reminders.xml`。
- [X] T015 [US2] 依 `specs/005-income-entry-reminders/quickstart.md` 以合成資料驗收月規則，記錄同日週月衝突及既有週規則行為。

## 第五階段 — 驗證與交付

- [X] T016 按 `modify.md` 執行完整單元測試、debug 及 AndroidTest 建置與 Waydroid 回歸。用 `specs/005-income-entry-reminders/quickstart.md` 核對交易、結餘、預算、備份與同步在省電、無權限及清除學習時的驗收結果。
- [X] T017 依 `modify.md` 在 `app/build.gradle.kts` 更新版本一次，補 `README.md` 與 `PROGRESS.md`，執行 `graphify update .` 及 `git diff --check`。

## 依賴與並行

- T001 → T002 → T003／T004。基礎完備後進入 US1，US1 可獨立交付，US2 沿用其排程與介面。
- US1 的 T005 和 T006 可並行設計案例。T008 與 T010 依共同路由和工作契約依序整合，T009 使用其排程操作。T011 等候路由和介面完成。
- US2 的 T012 可先定義驗收，T013 與 T014 在確認月規則形狀後可並行。T015 等候兩者完成。
- 先完成 US1 的開關、週建議、排程與通知入口，再加 US2 的分類與月提醒。整合回歸後才進入版本交付。
