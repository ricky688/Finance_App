# Implementation Plan — 還錢後更新本期總剩餘

**Feature**　`004-money-back-period-total`  
**Date**　2026-11-28  
**Spec**　[spec.md](spec.md)

## Summary

重現合資格的還款儲存後，「每日」的「總剩餘」金額沒有更新的情況。
以交易、預算結果、畫面狀態、卡片金額四個檢查點定位問題，只修正第一個
出現偏差的環節。今日可用預算繼續按餘下日子分攤。

## Technical Context

- **平台**　Android App，Kotlin 2.3.20、Compose、Material 3 1.5.0、minSdk 24。
- **資料流**　`InMemoryDatabase` 儲存並發布交易，`BudgetRepository` 收集交易及
  本期設定，`FinanceViewModel` 發布 `budgetInfo`，`HomeScreen` 將
  `monthlyRemaining` 傳給 `RestAndSpentBudgetCard`。
- **範圍**　新增收入還錢、交易詳情的還錢、分帳還錢及歷史轉換均使用現有資料模型。
  若全部符合驗收條件，記錄差異和仍待重現的情境，以測試覆蓋保護行為。
- **驗證**　現有 JUnit／Robolectric 和 Compose 測試，經授權的 Waydroid 隔離測試資料。
  對照 [quickstart.md](quickstart.md)。

## Constitution Check

遵循[章程](../../.specify/memory/constitution.md)。維持真實帳目、備份格式、
既有 M3E 卡片外觀及動效。先用 ARTEMIS 探索實際流程，再新增或調整互動測試。
實際交付 App 修正時依 [modify.md](../../modify.md) 管理版號和回歸紀錄。

## Project Structure

- `app/src/main/java/com/example/vibefinance/data/{InMemoryDatabase.kt,repository/BudgetRepository.kt}`
  用於核對儲存、資格及金額計算。
- `app/src/main/java/com/example/vibefinance/ui/FinanceViewModel.kt`
  用於核對即時狀態發布。
- `app/src/main/java/com/example/vibefinance/ui/home/{HomeScreen.kt,RestAndSpentBudgetCard.kt}`
  用於核對「總剩餘」及「已花費」顯示。
- `app/src/main/java/com/example/vibefinance/ui/history/{TransactionDetailDialog.kt,SplitAmountSheet.kt}`
  共用既有支出編輯流程，並在快速還錢和分帳提示預算排除。
- `app/src/test/java/com/example/vibefinance/data/ReimbursementTest.kt` 和
  `app/src/androidTest/java/com/example/vibefinance/ui/home/BudgetModeTransitionTest.kt`
  分別覆蓋入帳計算及卡片更新回歸。
- 參考 [research.md](research.md)、[data-model.md](data-model.md) 和
  [畫面契約](contracts/period-budget-card.md)。

## Complexity Tracking

沿用既有資料流與元件。問題位置由重現結果決定。
