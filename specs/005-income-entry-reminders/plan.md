# 實作計畫 — 手動收入記帳提醒

## 共用基礎

沿用 Kotlin、Jetpack Compose Material 3、現有 AndroidX WorkManager 及日期 desugaring。沿用設定抽屜、AppSwitch、Add Income、通知和 App 鎖入口。在完整資料替換時清除本機學習狀態。沒有交易 schema 或同步格式變更。

新建 `data/IncomeReminderStore.kt`，以 `AtomicFile` 在 `noBackupFilesDir` 原子儲存單份有上限的狀態。在 `FinanceViewModel.kt` 的新增交易成功分支讀取真實儲存時間，來源由 `ui/main/MainScreen.kt` 新增收入表單明確標記。背景工作讀取精簡狀態，工作流程按 [data-model.md](data-model.md) 保留字段，儲存學習失敗與金融交易成功分開處理。

## US1 — 每週手動記收入

在 `util/IncomeReminderPatterns.kt` 每個星期幾分開分析最近六個完整本地週（週一開始）。每週同一日只計最早的合格樣本。選擇最多樣本的連續兩小時時窗，至少三個不同週才形成建議，以該窗樣本的中位 15 分鐘時段排程。同分採較近期的視窗，再採較早時段。使用者可確認、略過、調整時間或移除。

`service/IncomeReminderWorker.kt` 以每個規則獨立的單次工作排程，下一次使用新的 occurrence key。工作晚到跨日本地日期或超過建議時間兩小時就略過，依下一有效日重排。同日本機已有合格收入即抑制。發送前重新檢查同一規則、全域開關、權限、時區和去重記錄，並使用不含帳目內容的通知。進入前景和系統時區或時鐘調整後重算下一次。WorkManager 執行時間受系統排程影響。 [Android WorkManager 文件](https://developer.android.com/develop/background-work/background-tasks/persistent/getting-started/define-work)

`ui/settings/IncomeReminderSettings.kt` 提供開關與建議卡。通知由 `MainActivity.kt` 處理一次性入口，`ui/main/MainScreen.kt` 在解鎖後沿用既有收入表單。若其他編輯流程已開啟，保留草稿並讓使用者自行進入新增收入。

## US2 — 每月某個收入分類

以現有普通收入分類的穩定識別分組。整數日與月底分開推斷，從最近五個完整月份中至少三個月各有且只有一個合格日期且匹配同一規則。每月日期不足則夾到月底。月底模式須觀察到至少兩個不同的月底日數，避免將剛好連續落於 30 日的分類誤判月底。固定日有多個等價結果時取最低可解釋日。互相矛盾的月份不形成建議。使用匹配樣本的中位 15 分鐘時段，可在確認時更改日期、月底模式與時間。通用未分類收入只供週規律。

同月已手動記入同一分類便略過。每本地日最多一則收入提醒。同日有符合發送條件的月規則時，週規則略過。若有多個符合條件的月規則，先以最早時段，再以固定規則鍵決定一則。月通知仍開啟標準收入表單，避免在分類被刪除後預填舊資料。

## 驗證

依 [quickstart.md](quickstart.md) 以合成樣本驗收兩個故事，注入時鐘模擬日期、時區、提前記錄及延誤。沿用已授權的 Waydroid 規則驗證設定、通知及路由。閱讀工作流程與建置由下一階段執行。
