# 發佈與安裝渠道

- 官方來源為 `ricky688/Finance_App` 的公開 GitHub Releases。2026-11-29 查到最新穩定版為 v1.6.20，資產為 `VibeFinance-1.6.20-233-release.apk` 及同名 AAB。版本碼來自手機 APK 檔名，AAB 與手錶 APK 不參與判斷。
- `/releases/latest` 只查最新正式發佈。404 表示沒有可查的穩定發佈，其餘 HTTP 錯誤及無效資料各自顯示重試提示。
- Play 安裝來源識別使用 Android 的 installer package。GitHub 分發使用 `-PvibeGithubDistribution=true` 標記，debug 為測試啟用。一般 release 預設不標記。
