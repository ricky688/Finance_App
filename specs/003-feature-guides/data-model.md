# Data Model — 功能指南

首版的文章是編譯時資源，畫面狀態隨設定面板還原。

| 欄位 | 定義 |
|---|---|
| `GuideArticle.sections` | 隨 App 安裝的本地化文字，依用途、設定、確認結果、疑難排查排列。 |
| `GuideArticle.videoUrl` | 選配。只有來源與字幕經確認的 HTTPS 連結才提供播放操作。 |
| `GuideNavigation.isOpen` | 可還原的布林畫面狀態。任一入口開啟同一篇，關閉後回原本的設定位置。 |
