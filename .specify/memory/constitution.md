<!--
Sync Impact Report
Version change: unratified template → 1.0.0
Modified principles: none
Added principles: Data Integrity; Material 3 Expressive and Accessibility;
  Spec-Driven Changes; Verification on Authorized Devices; Authorized Delivery
Added sections: Additional Constraints; Development Workflow
Removed sections: none
Follow-up TODOs: none
-->

# VibeFinance Constitution

## Core Principles

### I. 財務資料完整性

變更必須保留既有帳目、使用者設定、卡片圖片及交易識別碼和關聯，
除非已核准的需求明確要求變更。只有持久化格式確實改變時才可新增遷移或
調整備份格式。受影響的舊資料及正常操作路徑必須納入驗證。
安裝更新須保留現有資料，禁止以解除安裝或清除儲存空間代替升級。

### II. Material 3 Expressive 與無障礙

介面變更須遵循 [DESIGN.md](../../DESIGN.md) 及
[M3E 實作規則](../../.agents/rules/M3E.md)，沿用現有 Compose 元件、設計
標記與動效。金額及關鍵指標須完整顯示，介面須尊重減少動態偏好及既有
自適應導覽規則。大字體和版面測試使用應用程式內的測試配置。

### III. 以規格界定變更

新功能及重大變更須在實作前記錄使用情境、範圍及可驗收條件。
實作須追溯至需求，沿用能維持正確行為的現有元件及資料流程，並保留
共用工作區內其他人的修改。待辦構想及草案須清楚標示狀態。

### IV. 在獲授權的裝置驗證

每次應用程式變更須執行相應的建置及回歸檢查。新增互動測試前須透過
ARTEMIS 探索實際畫面，測試應使用已驗證的互動步驟和明確等待條件。
裝置驗證須遵循 [AGENTS.md](../../AGENTS.md) 的 Waydroid 及 Wear OS
規則。個人裝置操作須有該次任務的明確授權。測試須維持現有資料集，
並還原測試中刻意變更的記錄。

### V. 經授權交付與發佈

每次交付改變 App 行為、介面、持久化資料或隨附資源的更新，須依
[modify.md](../../modify.md) 在 `app/build.gradle.kts` 更新版本一次，
並記錄驗證結果及限制。建立正式 APK／AAB、發佈、上傳、提交或推送
須符合現有專案規則及使用者明確授權。憑證禁止進入版本庫或指令輸出。

## Additional Constraints

- 以 [AGENTS.md](../../AGENTS.md) 為裝置操作、原生導覽、動效及 Google
  Play 發佈的具體執行依據。
- 調整介面或文案時須更新受影響的翻譯及無障礙語意，並保留既有支援語系。
- 裝置測試須保留系統文字比例、密度、解像度及其他縮放設定。

## Development Workflow

1. 開始變更前先讀 [modify.md](../../modify.md)，確認需求、既有行為及範圍。
2. 逐項核對實作與驗收條件。完成相關建置、測試及差異檢查後，才可宣告完成。
3. 依更新清單更新文件及程式碼圖譜，並報告實際完成的驗證和剩餘限制。

## Governance

本文件是 VibeFinance 在 Spec Kit 的治理基準。規格、實作計畫與交付
審查須核對上述原則。詳細執行規則沿用所連結的專案文件。
修訂須記錄原因、受影響的原則及必要的過渡措施，並經專案維護者確認。
不相容的治理變更升主版本，新增原則或實質擴展升次版本，單純釐清或
文字修訂升修訂版本。治理文件與 App 版本各自管理。

**Version**: 1.0.0 | **Ratified**: 2026-11-28 | **Last Amended**: 2026-11-28
