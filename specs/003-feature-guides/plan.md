# Implementation Plan — 功能指南與短片示範

**Feature**　`003-feature-guides`  
**Date**　2026-11-28  
**Spec**　[spec.md](spec.md)

## Summary

先交付可離線閱讀的通知攔截與自動記帳指南。設定主頁與自動記帳設定均打開由
`SettingsSheet` 管理的同一個指南面板。短片可在文字首版交付後加入。

## Technical Context

- **平台**　既有 Android 模組，Kotlin 2.3.20、Compose、Material 3 1.5.0、minSdk 24。
- **介面**　重用 `SettingsActionCard` 和 `AppModalBottomSheet`。指南可捲動，
  關閉後回到原設定位置。自動記帳面板的指南入口在功能關閉時仍可用。
- **內容與狀態**　使用 Android 字串資源隨 App 安裝，支援現有五個語系。
  使用可還原的畫面狀態標記指南是否開啟，權限按鈕沿用現有通知存取回呼。
- **驗證**　按 [quickstart.md](quickstart.md) 使用獲授權 Waydroid 和測試通知，
  另跑現有設定、自動記帳回歸及除錯建置。

## Constitution Check

按照[章程](../../.specify/memory/constitution.md)，沿用現有設計和動效元件，
驗證字體放大、減少動態及返回行為。指南只顯示本機內容及開啟既有權限介面，
毋須新增權限、外部依賴或修改資料格式。按 [modify.md](../../modify.md)
保留工作區改動，並在功能交付時處理版號及驗證紀錄。

## Project Structure

- `app/src/main/java/com/example/vibefinance/ui/settings/SettingsSheet.kt`
  管理兩個入口、同一指南狀態及現有權限回呼。
- `app/src/main/java/com/example/vibefinance/ui/settings/AutoLoggingPanel.kt`
  在目前可獨立使用的復原卡片中加入指南入口。
- `app/src/main/java/com/example/vibefinance/ui/settings/FeatureGuideSheet.kt`
  顯示首篇文章及手動操作。短片可在確認來源後加在同一面板。
- `app/src/main/res/values*/strings_feature_guides.xml` 提供首篇指南及無障礙文案。
- 規劃詳情見 [research.md](research.md)、[data-model.md](data-model.md) 及
  [介面契約](contracts/guide-ui.md)。

## Complexity Tracking

沿用既有 App 模組與 Compose 設定容器。單篇指南直接用字串資源呈現。
