# 驗收與 GitHub APK 分發

1. 前往「設定 → 關於」，確認顯示已安裝的版本。
2. GitHub 渠道點「檢查更新」，確認只發出一次請求。已安裝版本碼較高時顯示已是最新版。以測試資料驗證較新版本、測試版、無版本碼和查詢失敗。
3. 用 Play 安裝渠道確認入口開啟 Play 商店。其他來源顯示版本及來源提示。
4. 發佈者建立 GitHub APK 時，向 `assembleRelease` 傳入 `-PvibeGithubDistribution=true`。用原有手機簽署金鑰，附件名稱使用 `VibeFinance-<versionName>-<versionCode>-release.apk`。Play AAB 使用平常的建置指令。
