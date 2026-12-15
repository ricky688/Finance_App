---
description: "Implementation tasks for VibeFinance feature guides"
---

# Tasks — 功能指南與短片示範

**依據**　[規格](spec.md)、[計畫](plan.md)、[資料模型](data-model.md)、
[介面契約](contracts/guide-ui.md)、[驗收步驟](quickstart.md)

`[P]` 表示在列明的共同前置完成後可並行。路徑以專案根目錄為準。

## Phase 1 — Setup

- [ ] T001 對照 `app/src/main/java/com/example/vibefinance/ui/settings/SettingsSheet.kt` 及 `app/src/main/java/com/example/vibefinance/ui/settings/AutoLoggingPanel.kt`，核對權限入口、開關、允許的 App、通知記錄及復原流程，將實際操作步驟填入 `specs/003-feature-guides/quickstart.md`。

## Phase 2 — Foundational

- [ ] T002 在 `app/src/main/res/values/strings_feature_guides.xml` 與 `app/src/main/res/values-b+zh+Hant/strings_feature_guides.xml`、`app/src/main/res/values-zh/strings_feature_guides.xml`、`app/src/main/res/values-zh-rHK/strings_feature_guides.xml`、`app/src/main/res/values-zh-rTW/strings_feature_guides.xml` 定義共用入口和文章標題的本地化資源 `feature_guide_open`、`feature_guide_notification_title`。

## Phase 3 — User Story 1（P1，MVP）

**目標**　由兩個設定入口開啟同一篇離線指南，完成通知授權、記帳設定及問題排查。

**獨立驗收**　兩個入口顯示同一篇完整文章。自動記帳停用時可從復原卡
進入。在離線狀態仍能閱讀，沿用的系統設定按鈕可進行撤回與重新授權，
並可按文章核對已記帳、未匹配及未看到記錄的情況。

- [ ] T003 [P] [US1] 在 `app/src/main/res/values/strings_feature_guides.xml` 與 T002 所列的四個翻譯檔加入用途、設定、確認結果及疑難排查，實作 `data-model.md` 的 `GuideArticle.sections`。
- [ ] T004 [P] [US1] 在 `app/src/main/java/com/example/vibefinance/ui/settings/AutoLoggingPanel.kt` 將指南入口放在可於自動記帳停用時操作的復原卡上，提供 `onOpenFeatureGuide` 回呼並維持既有呼叫點相容。
- [ ] T005 [US1] 在 `app/src/main/java/com/example/vibefinance/ui/settings/FeatureGuideSheet.kt` 用 `AppModalBottomSheet` 呈現可捲動的文章、可存取的標題和明確的權限按鈕，把開啟通知存取設定的動作交給回呼。
- [ ] T006 [US1] 在 `app/src/main/java/com/example/vibefinance/ui/settings/SettingsSheet.kt` 新增完整設定的「功能指南」入口。將兩個入口接到同一個指南面板及既有權限回呼，實作 `data-model.md` 的 `GuideNavigation.isOpen`，驗證關閉及還原後的設定位置。

## Phase 4 — User Story 2（P2，選配短片）

**目標**　提供按需開啟的有字幕示範，文字內容繼續離線可用。

**獨立驗收**　開啟文章時無影片載入或播放。使用者點擊後可觀看有字幕的
示範。離線或播放頁不可用時，仍可返回並讀完所有設定步驟。

- [ ] T007 [P] [US2] 確認首篇短片的 HTTPS 來源、字幕語言與示例資料，並將確認結果記入 `specs/003-feature-guides/research.md`。有可公開播放的素材才交付本階段。
- [ ] T008 [US2] 在 `app/src/main/java/com/example/vibefinance/ui/settings/FeatureGuideSheet.kt` 依 `data-model.md` 的 `GuideArticle.videoUrl` 提供手動播放入口，於 T002 所列的 `app/src/main/res/values*/strings_feature_guides.xml` 加入播放及無法開啟的文案，核對短片中的步驟均有等效文字。

## Phase 5 — Polish & Cross-Cutting Concerns

- [ ] T009 按 `modify.md` 在 `app/build.gradle.kts` 為本次交付更新版本一次。
- [ ] T010 按 `specs/003-feature-guides/quickstart.md` 執行目前交付的情境、除錯建置和既有設定回歸檢查。以隔離的測試資料核對通知流程，並檢查大字體、減少動態、返回及離線情境。
- [ ] T011 在 `PROGRESS.md` 記錄版號、驗證結果及未交付的選配項目，視需要更新 `README.md`，執行 `graphify update .` 和 `git diff --check`。

## Dependencies & Execution Order

- T001 → T002 → T003、T004。T005 等 T003，T006 等 T004、T005。
- T007 可與 US1 的實作並行。T008 等 T006 和已確認的短片素材。
- T009 → T010 → T011。交付文字首版時，T009 只等 US1 完成。若同一版本也交付短片，則先完成 T008。

## Parallel Examples

- **US1**　共同字串就緒後，可同時撰寫五種語系的文章（T003）及新增復原卡入口回呼（T004）。
- **US2**　可在設定整合進行期間確認示範來源及字幕（T007），素材與指南面板就緒後才接上播放操作。

## Implementation Strategy

先完成 US1 和共通驗證，交付一篇完整可離線使用的通知自動記帳指南。
短片有合適素材時再接入。還錢、預算週期、Google Drive 同步與港鐵出行
的指南待首篇驗收後，按規格 FR-004 另排。
