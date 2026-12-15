# Data Model — 還錢後更新本期總剩餘

沿用現有交易與預算模型。

| 欄位 | 定義 |
|---|---|
| `TransactionEntity.amount` | 已儲存的還款以負數表示，由預算計算抵減支出一次。 |
| `TransactionEntity.timestamp` | 收款時間用來判定是否符合本期的起訖邊界。 |
| `TransactionEntity.isExcludedFromDailyBudget` | 連結還款沿用原支出的標記。排除的記錄不改變預算。 |
| `DailyBudgetInfo.monthlyRemaining` | 本期預算扣除淨支出後的非負金額，作為「總剩餘」的來源。 |
| `DailyBudgetInfo.dailyRemaining` | 今日可用餘額，按既有結轉模式分攤合資格還款。 |
