# Quickstart — 本期總剩餘驗收

1. 執行 `./gradlew :app:assembleDebug :app:testDebugUnitTest :app:assembleDebugAndroidTest`。
   在獲授權 Waydroid 的獨立測試設定使用 ARTEMIS 探索操作，記下版本及入口。
2. 設定 30 日、HK$1,500 的新預算，採用「平均分配」。在各自隔離的初始資料中儲存 HK$300
   未連結還款及連結至上期合資格支出的還款。各自核對「總剩餘」HK$1,800、
   「今日剩餘」HK$60。測試新增收入和交易詳情／分帳入口。用歷史編輯把
   當期同額的普通收入轉成還錢，確認預算只回補一次及帳戶金額不重複增加。
3. 用「加至翌日」重複驗證，確認總剩餘同樣增加 HK$300、今日剩餘增加 HK$10。
   測試「已花費」切回「總剩餘」及重開 App。
   核對已排除預算的原支出、期外收款及仍超支的零下限。
4. 執行既有 `IncomeReimbursementEntryTest`、`SplitAmountMoneyBackTest`、
   `HistoryReimbursementEditTest` 和 `BudgetModeTransitionTest`。記錄未重現的情境，
   驗證後移除本次建立的測試資料。
