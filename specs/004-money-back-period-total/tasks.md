---
description: "Implementation tasks for refreshing Daily period remaining after Money Back"
---

# Tasks — 還錢後更新本期總剩餘

**依據**　[規格](spec.md)、[計畫](plan.md)、[研究](research.md)、
[資料模型](data-model.md)、[畫面契約](contracts/period-budget-card.md)、
[驗收步驟](quickstart.md)

`[P]` 表示完成共同前置後可並行。路徑以專案根目錄為準。

## Phase 1 — Setup

- [X] T001 按 `specs/004-money-back-period-total/quickstart.md`，在獲授權的 Waydroid 用 ARTEMIS 探索新增收入還錢、交易詳情／分帳及歷史編輯，記錄版本、原支出是否計入預算、收款時間、卡片模式及前後金額。用隔離資料再現合資格和被排除的還款。

## Phase 2 — Foundational

- [X] T002 由 `app/src/main/java/com/example/vibefinance/data/InMemoryDatabase.kt` 的交易發布起，追查到 `app/src/main/java/com/example/vibefinance/data/repository/BudgetRepository.kt`、`app/src/main/java/com/example/vibefinance/ui/FinanceViewModel.kt` 及 `app/src/main/java/com/example/vibefinance/ui/home/HomeScreen.kt`。將最早的偏差、已排除的原因，或未重現的條件記入 `specs/004-money-back-period-total/research.md`。

## Phase 3 — US1（P1，MVP）

**獨立驗收**　平均分配、餘下 30 日的 HK$1,500 預算，儲存本期合資格的
HK$300 還款後，「總剩餘」立即顯示 HK$1,800，「今日剩餘」顯示 HK$60。
切換卡片模式或重開 App 後，結果一致。排除支出及期外還款仍沿用原規則。

- [X] T003 [P] [US1] 在 `app/src/test/java/com/example/vibefinance/data/ReimbursementTest.kt` 擴充原有預算回補測試，確認合資格連結還款、未連結還款、被排除還款及本期邊界。對照 `data-model.md` 的 `TransactionEntity.amount`、`TransactionEntity.timestamp`、`TransactionEntity.isExcludedFromDailyBudget`、`DailyBudgetInfo.monthlyRemaining` 及 `DailyBudgetInfo.dailyRemaining`，驗證兩個結轉模式。
- [X] T004 [P] [US1] 依 T001 已驗證的操作，在 `app/src/androidTest/java/com/example/vibefinance/ui/home/BudgetModeTransitionTest.kt` 擴充卡片回歸，確認輸入更新後可在「總剩餘」模式看到準確金額，切換「已花費」再返回亦一致。透過 `data-model.md` 的 `DailyBudgetInfo.monthlyRemaining` 核對卡片預期輸入。
- [X] T005 [US1] 修正 T002 找到的偏差點。在 `app/src/main/java/com/example/vibefinance/ui/history/TransactionDetailDialog.kt` 讓支出詳情直接開啟編輯，並和 `app/src/main/java/com/example/vibefinance/ui/history/SplitAmountSheet.kt` 一樣，顯示既有的還款排除提示。遵守 `data-model.md` 的 `TransactionEntity.amount`、`TransactionEntity.timestamp`、`TransactionEntity.isExcludedFromDailyBudget`、`DailyBudgetInfo.monthlyRemaining` 及 `DailyBudgetInfo.dailyRemaining`。在 `app/src/androidTest/java/com/example/vibefinance/ui/history/HistoryReimbursementEditTest.kt` 驗證詳情入口、關掉預算選項、儲存及重開編輯。

## Phase 4 — Polish & Cross-Cutting Concerns

- [X] T006 如本次交付含 App 行為修正，依 `modify.md` 在 `app/build.gradle.kts` 更新版號一次。
- [X] T007 執行 `specs/004-money-back-period-total/quickstart.md` 的除錯建置、現有回歸與 Waydroid 驗收，逐項核對即時更新、重開 App、不同入口及被排除的情境。
- [X] T008 在 `PROGRESS.md` 記錄根因或未重現的情境、修正範圍、版本與驗證結果。若修改過程式碼，依 `modify.md` 更新程式碼圖譜並執行 `git diff --check`。

## Dependencies & Execution Order

T001 → T002 → T003、T004 → T005 → T006（適用時）→ T007 → T008。

## Parallel Example — US1

完成實機探索和定位後，預算單元測試 T003 與卡片回歸 T004 可各自進行，
兩者使用不同測試檔案。

## Implementation Strategy

只交付 US1。先取得能解釋回報的重現結果，再從最小改動修正。若回報對應
已排除還款、期外記錄或零下限，保留既有規則並說明驗證結果。
