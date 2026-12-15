# 實作計畫 — GitHub 版本更新檢查

沿用設定抽屜底部的版本區域，加入「關於」及渠道對應的操作。使用現有 Compose Material 3 元件、協程、Android 套件 API、HTTPS 及 JSON。功能只在前景手動檢查，無需帳戶資料、額外權限或依賴。

以已安裝的 Android 版本碼比對官方穩定版手機 APK 檔名內的版本碼。Google Play 安裝優先走商店，專供 GitHub 的 APK 以建置標記識別，其他來源顯示目前版本與來源提示。發佈說明只顯示純文字，外部瀏覽器開啟官方版本頁。

實作集中在 `ui/settings/AboutUpdatesCard.kt`、`util/GitHubUpdateChecker.kt`、分發標記及五份語言資源。用離線測試驗證回應及渠道判斷，以 Waydroid 原地更新確認設定流程。
