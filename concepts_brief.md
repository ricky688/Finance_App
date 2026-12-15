# VibeFinance 資產與卡片編輯頁重設提案

2026-12-10 · 初步設計 · 依據現有 Compose 版面與測試合約

## 設計假設

以查看和編輯既有資產或卡片為第一階段。點選項目先顯示總覽，核對後再按「編輯」。目標是進入編輯後，改名稱、餘額或信用卡常用日期可在首屏完成。換卡面或調通知時，從固定在頂部的連接按鈕組直接切換。所有欄位共用同一份草稿和儲存動作。

## 現況

窄版把卡片和帳單週期預覽放在基本資料之前。帳戶識別、餘額調整、帳單日期、外觀和自動化依次在同一條捲動路徑中展開。帳單摘要與日期輸入相隔，強調色出現在帳戶識別區，付款網絡則放在外觀區。寬版已有固定預覽，但只有編輯器實際可用寬度達 720dp 才會分欄，進入資產頁的右窗格後仍可能使用窄版。參見 [表單與寬版分欄](app/src/main/java/com/example/vibefinance/ui/accounts/AssetEditorScreen.kt#L3480)及 [右窗格入口](app/src/main/java/com/example/vibefinance/ui/main/MainScreen.kt#L1870)。

## 先看總覽，再編輯

**資產清單 → 總覽 → 編輯 → 同一筆資產的總覽。** 交易對話框用同一個視窗在詳細資料和編輯之間過渡。資產採用這個兩段流程。手機點清單列或卡片時，先開啟緊湊的總覽對話框；按「編輯」後，總覽展開為全螢幕表單，卡片識別從預覽過渡到編輯標題。寬版把總覽放進現有的右窗格，按「編輯」後在原窗格切換，帳戶識別原位保留。參見 [交易詳細與編輯的過渡](app/src/main/java/com/example/vibefinance/ui/history/TransactionDetailDialog.kt#L173)及 [資產清單的現有入口](app/src/main/java/com/example/vibefinance/ui/accounts/AccountsScreen.kt#L1605)。

| 總覽區域 | 內容 |
| --- | --- |
| 卡片或帳戶預覽 | 已儲存的名稱和類型，適用時顯示只露出尾四碼的卡號標記。餘額、欠款或溢繳以一處完整金額顯示，遵守隱藏金額設定。 |
| 信用卡摘要 | 顯示已設定的信用額度和帳單週期摘要，沿用現有日期及欠款語義。 |
| 底部動作 | 「關閉」及主要按鈕「編輯」。需要看明細時可用「交易記錄」跳到該帳戶的現有篩選結果。 |

總覽讀取已儲存資料。儲存成功後回到同一筆總覽並顯示新值；儲存失敗則留在編輯並保留草稿。取消或返回時沿用未儲存變更確認，離開編輯後回到總覽，再關閉才回到原本的清單位置。新增資產及通知帶入的新帳戶直接進入表單。

## 沿用交易編輯的緊湊表單

目前的交易編輯對話框在手機用 8dp 欄距，省去選擇器已有的區塊標題，把日期和時間排成一列，並將「取消／儲存」固定在捲動內容下方。資產編輯可沿用這套表單編排，手機維持全螢幕，寬版維持資產頁現有的右窗格。參見 [交易編輯表單](app/src/main/java/com/example/vibefinance/ui/history/HistoryScreen.kt#L1253)、[日期與時間控制項](app/src/main/java/com/example/vibefinance/ui/history/TransactionDateTimeEditor.kt#L118)及 [新增與編輯的窗格規則](AGENTS.md#4-adaptive-navigation-architecture)。

| 編輯信用卡的手機首屏 | 操作 |
| --- | --- |
| 編輯信用卡 | 把小型卡片識別、名稱與尾四碼合併在標題區。長名稱可換行，金額欄位留在正文 |
| **資料**　│　外觀　│　設定 | 固定在標題下方的連接按鈕組。預設選「資料」，點一次即切換中段內容 |
| 名稱、目前欠款 | 兩個可直接編輯的欄位，銀行帳戶在同一位置顯示「目前餘額」 |
| 結單日 15 日　還款日 25 日 | 一對有文字標籤的連接按鈕，各自開啟現有的日期選擇；未設定時顯示「未設定」 |
| 取消　儲存 | 固定在內容下方。內容超出時只捲中段，鍵盤開啟時保留操作列與焦點欄位的可達性 |

頂部切換沿用 `ExpressiveConnectedButtonGroup` 的單選語義、選中勾號和觸覺回饋。三個區段都可從彼此直接到達，切換時保留草稿與各區段的捲動位置。日期按鈕負責開啟選擇器，與頂部的區段選取各有清楚的文字標籤。參見 [現有連接按鈕組](app/src/main/java/com/example/vibefinance/ui/components/ExpressiveConnectedButtonGroup.kt#L55)。

信用卡以外的資產省去帳單日期列，投資帳戶在該位置提供「持倉」入口。日期按鈕在可用寬度不足或大字模式下改為直排。寬螢幕沿用資產頁右側的 28dp `surfaceContainerLow` 窗格，按鈕組同樣放在窗格頂部。空間足夠時在編輯器內把預覽放到表單旁。參考 [Android 的自適應清單與詳細頁](https://developer.android.com/guide/navigation/navigation-3/recipes/material-listdetail)。

## 內容與元件

| 區域 | 顯示方式 |
| --- | --- |
| 資料 | 為名稱和金額保留持續可見的欄位標籤。金額旁提供「快速調整」，按下才顯示加減輸入，並在草稿內顯示調整後的金額。信用卡顯示結單日和還款日，日期選擇保留清除值與既有語義。 |
| 外觀 | 讓完整預覽與強調色、漸層、圖案和背景工具相鄰。換相片、裁切與精細定位沿用現有控制項。 |
| 設定 | 暱稱、類型、尾四碼、付款網絡按既有適用條件分組。信用卡的信用額度、繳款限期及週期摘要放在同一組。設定列直接顯示目前值，例如繳款限期和通知別名數量。連結 App 和通知別名保留具名入口。 |
| 持倉 | 投資帳戶從首屏直達持倉，沿用既有套用估值的操作。 |
| 儲存與刪除 | 從任何區段按「儲存」，會一併儲存整份草稿。刪除放在「設定」，沿用確認對話框。 |

Material 3 Expressive 的色彩及形狀集中在卡面、連接日期按鈕和儲存動作。表單用 `surface`／`surfaceContainerLow`、`onSurface` 和 `outlineVariant` 建立層次。金額展示沿用 `calcAdaptiveFont`。小型卡片識別和外觀畫面的大卡片沿用同一份預覽內容，切換時用既有 shared bounds 過渡。`VibeMotion` 控制頁面和按壓回饋，配合現有減少動態設定。手機保留預測式返回，資產右窗格依專案決策使用 `StaggeredPane` 逐段進出。參考 [Material 3 Expressive](https://m3.material.io/blog/building-with-m3-expressive)。

## Elephant & Goldfish Model 檢視重點

**Elephant 假設**　先以一屏總覽完成核對，需要改動時才進入表單。這會讓每次編輯多按一下，因此「編輯」需在總覽底部直接可見，進入後應能立即改最常用的欄位。外觀和設定可從固定頂部一次點擊到達。

**待獨立 Goldfish 審查的問題**

- 可發現性。測試使用者能否從總覽確認金額和帳單週期、找到「編輯」，以及進入編輯後能否直接找到「外觀」和「設定」。比較修改名稱、餘額及常用日期時的捲動次數。
- 草稿安全。切換區段、旋轉及寬窄切換應保留草稿。儲存發現錯誤時選中對應區段並將焦點導向欄位。儲存中停用重複提交，失敗留在原地且可重試。系統返回先處理鍵盤，退出編輯時沿用未儲存變更確認。
- 相容性。使用現有 `AssetEditorHost`、`AssetEditorState` 與儲存回執。核對 ID、原始餘額、信用卡日期、持倉、既有卡面及通知別名的往返結果。由於新增和通知帶入共用編輯器，應回歸檢查這兩條入口。

## 驗收情境

- 點選既有資產後，可在總覽直接核對已儲存資料及點擊「編輯」。驗證銀行帳戶餘額、信用卡欠款或溢繳與隱私遮罩是否一致。從編輯取消後總覽維持原值，儲存成功後顯示新值，關閉後回到原清單位置。寬版在同一右窗格完成這些操作。
- 以 app 內 360 × 800dp、一般字級且鍵盤收起為首輪驗收情境。改名、改餘額及進入結單日或還款日選擇器前，首屏捲動次數目標為零。用短視窗、大字模式及鍵盤開啟測試中段捲動備援。確認固定操作列可達、TalkBack 朗讀順序清楚，且觸控區至少 48dp。參考 [Compose 無障礙預設](https://developer.android.com/develop/ui/compose/accessibility/api-defaults)。
- 在「外觀」或「設定」捲到底後，仍可從固定頂部一點回到「資料」。驗證三個標籤在窄窗格及大字模式清楚可讀，TalkBack 能朗讀選中狀態，切換後由底列儲存會包含各區段的改動。
- 在 Waydroid 以測試資料走查銀行帳戶、信用卡、扣賬卡及投資帳戶，覆蓋窄窗格、寬窗格、鍵盤開啟和減少動態。以 [編輯器合約測試](app/src/androidTest/java/com/example/vibefinance/ui/accounts/AssetEditorContractTest.kt)、[預覽測試](app/src/androidTest/java/com/example/vibefinance/ui/accounts/AssetEditorPreviewTest.kt)及 [草稿還原測試](app/src/androidTest/java/com/example/vibefinance/ui/accounts/AssetEditorRestorationTest.kt)核對既有行為。

1.6.35（248）已實作總覽和分區編輯。GitHub debug APK、Android 測試 APK 和 Play debug Kotlin 編譯已完成，相關 9 項單元測試通過。360 × 800dp 首屏、過渡動畫、鍵盤及大字模式仍需在 Waydroid 驗證。
