# Quickstart — 功能指南驗收

1. 執行 `./gradlew :app:assembleDebug :app:testDebugUnitTest :app:assembleDebugAndroidTest`。
   在獲授權 Waydroid 裝上除錯版，用 ARTEMIS 確認目前權限與自動記帳畫面。
2. **US1**　從設定主頁和停用自動記帳時的復原卡各進一次指南，核對標題與文案相同，
   返回後仍在原設定位置。離線檢查步驟，在測試設定中撤回再授權通知存取。
   以測試通知核對成功記帳、規則未匹配及未見記錄的說明。
3. **US2（有短片時）**　打開指南，確認無自動播放。點擊播放核對字幕和示例資料。
   離線或播放頁無法開啟時，返回指南及照常讀完所有步驟。
4. 用應用程式內測試配置檢查大字體及減少動態。執行既有
   `SettingsDrawerTest` 與 `AutoLoggingPanelTest`，按更新清單記錄結果。
