# 快速驗證指南 — 系統行事曆收支連動（006-calendar-income-expense）

> 本文件供未來實作完成後進行自動化與人工驗收。

## 1. JVM 單元測試驗收情境

1. **權限拒絕安全降級**：`FakeCalendarEventDataSource(hasPermission = false)` 下呼叫刷新不丟出例外，UI 進入未授權引導態。
2. **單次活動收支綁定與到期確認**：
   - 建立一筆設定為「預期收入 HK$ 1,500」的家教活動，推進測試時鐘至活動開始時間後，驗證該筆出現在 `isDueNow == true` 清單。
   - 確認入帳並將實際金額微調為 `1,600`，驗證寫入金額為 `1,600` 且 `occurrenceKey` 標記為 `CONFIRMED`，再次刷新不再出現。
3. **重複活動展開與單次略過**：
   - 建立每週重複活動並綁定 `RECURRING_SERIES`，展開 3 個場次；將第 1 場標記 `SKIPPED`，驗證第 2、3 場次仍維持待確認/未來排程。
4. **系統活動改期與刪除**：
   - 將單次活動 `beginMillis` 延後 2 天，驗證規則跟隨新時間；將活動自 `instances` 移除，驗證標記為 `sourceMissing = true` 且不影響既有已入帳交易。
5. **帳戶失效保護**：刪除規則關聯的帳戶後開啟確認面板，驗證自動回退至可用日常帳戶而非崩潰。

## 2. 裝置端（Waydroid）手動驗收

1. 僅檢查 `adb shell dumpsys package com.ricky688.vibefinance | grep CALENDAR`，確認僅宣告 `READ_CALENDAR`、無 `WRITE_CALENDAR`。
2. 在 Waydroid 系統行事曆新增一筆測試活動，於 VibeFinance 授權並綁定為預期支出，驗證每日頁待確認卡片顯示、確認入帳後餘額正確更新且不重複入帳。
3. 於大螢幕模式開啟行事曆綁定面板，驗證右側 `StaggeredPane` 進場流暢且左側版面無位移。
