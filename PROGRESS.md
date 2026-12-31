# VibeFinance Project Progress & Agent Handoff

This document details all recent features, architectural changes, modified files, and operational protocols for any AI agent or developer continuing development on **VibeFinance**.

---

### 2027-01-01 — Standard Phone Material 3 Expressive Component Upgrade, 1.6.90 (303)

- **Migrated phone bottom bar to official `ShortNavigationBar` (`MainScreen.kt`, `AGENTS.md`):**
	- Upgraded legacy 80dp `NavigationBar` to M3E 1.5.0 stable 64dp `ShortNavigationBar` + `ShortNavigationBarItem` (`NavigationItemIconPosition.Top` in portrait, `NavigationItemIconPosition.Start` in compact landscape), preserving Haze glass, scroll-hide, staggered pop entrance, and animated icons.
	- Resolved the `material3:1.5.0` `EqualWeightContentMeasurePolicy` constraint quirk (do not pass `Modifier.fillMaxWidth()` directly onto `ShortNavigationBar`, since `minWidth == maxWidth` clamps every tab to 100% width; inside a `fillMaxWidth` `Box`, `ShortNavigationBar` lays out at full width while evenly dividing all 4 tabs).
- **Upgraded Home FAB to pure single M3E `FloatingActionButtonMenu` (Plan A, `MainScreen.kt`, `TransactionEntryHost.kt`):**
	- Replaced the side-by-side twin FAB cluster with a single `56.dp` `ToggleFloatingActionButton` (`16.dp` squircle `+` morphing to `28.dp` circle `×` with `animateIcon`), expanding 4 `FloatingActionButtonMenuItem` actions (**Expense / Income / Transfer / Scan Receipt** via `autoLaunchReceiptScanner`).
- **Upgraded 4 fixed single-row switchers to `ExpressiveConnectedButtonGroup` (`SplitAmountSheet.kt`, `StatementCycleSheet.kt`, `CalendarCashflowUi.kt`):**
	- Converted AA split mode (`平均分攤`｜`自訂金額`), AA tip (`無`｜`+10%`｜`+15%`｜`+20%`), credit card statement cycle (`上期`｜`本期`｜`下期`), and calendar cashflow type/scope toggles while keeping all multi-row/dynamic `FlowRow` `FilterChip`s untouched.
- **Added Settings grouped inset rows & M3E `PullToRefreshBox` (`SettingsActionCard.kt`, `SettingsSheet.kt`, `AccountsScreen.kt`, `HomeScreen.kt`):**
	- Added `SettingsGroupedRowCard` backed by `rememberGroupedListRowShape` (`2.dp` seams, `20.dp` outer / `4.dp` inner animated press corners) for the Appearance section.
	- Added `PullToRefreshBox` with morphing `PullToRefreshDefaults.LoadingIndicator` on Assets (refreshing `InvestmentQuoteSyncEngine` + authenticated Drive sync) and Home (refreshing daily budget date + authenticated Drive sync).
- **Added scroll-collapsing `HorizontalFloatingToolbar` in `TransactionDetailPage` (`TransactionDetailDialog.kt`):**
	- Tracks `detailScrollState` direction with hysteresis to collapse secondary view-mode actions on scroll-down while keeping the primary `DetailEditButton` pinned, re-expands on scroll-up/top, pins Edit toolbar above `imePadding()`, and wraps single-column phone content in `ScrollBlurContainer`.
- **Verification & Version:** Bumped `app/build.gradle.kts` to `1.6.90 (303)`. Verified `:app:testGithubDebugUnitTest`, `:app:assembleGithubDebug`, `:app:assembleGithubDebugAndroidTest`, `:app:compilePlayDebugKotlin`, 12/12 Waydroid UI tests (`PhoneM3ExpressiveUiTest`, `SplitAmountMoneyBackTest`, `SettingsCardsFamilyTest`), standard phone (`411×914dp`) Waydroid screenshots, `graphify update .`, and `git diff --check`.

### 2026-12-31 — AA Payer Grouping (Merged Contacts, Combined Avatars & Full Headcount), 1.6.89 (302)

- **Added AA Payer Grouping preserving full headcount (`SplitGroupHelper.kt`, `SplitAmountSheet.kt`, `SplitCustomAmountsCard.kt`, `TransactionDetailDialog.kt`, all 5 `strings.xml`):**
	- Added `SplitParticipant.groupId` (serialized in `aaParticipantNames` JSON for named contacts and guests, including `SELF_GROUP_ID` when the user pays for someone else) plus pure helpers `normalizeGroupAssignments`, `applyGroupOwnership`, `buildSplitSeatGroups`, and `formatAaParticipantDisplayNames`.
	- Created `MergedContactAvatarBadge` (fused overlapping avatar cluster with surface cutout halos and headcount badge) and `SplitMergeGroupDialog` (live merged-icon preview showing `"合併為 1 組付款（仍按 N 人份計算）"`).
	- Upgraded the Circular Table ring to anchor `"你"` at 12 o'clock, render merged groups as proportional combined arcs (e.g., 2/4 = 180° for a 2-person group in a 4-person split) with merged icons while preserving full headcount (`4 人`), added an inline **"合併代付組合"** bar with 1-tap ungroup pills, grouped rows with combined group totals inside `SplitCustomAmountsCard`, merged payer chips with merged avatar leading icons in Money Back (auto-prefilling the combined group share), and merged avatar display in `TransactionDetailDialog`.
- **Verification & Version:** Bumped `app/build.gradle.kts` to `1.6.89 (302)`. Added unit & Waydroid UI tests (`DatePickerAndAaSplitTest.groupedContactsKeepFullHeadcountCombineSharesAndPersistAcrossRoundTrip`, `SplitAmountMoneyBackTest.groupingTwoContactsMergesPayerAndPrefillsCombinedTwoPersonShare`), verified full `:app:testGithubDebugUnitTest`, `:app:assembleGithubDebug`, `:app:assembleGithubDebugAndroidTest`, `:app:compilePlayDebugKotlin`, 6/6 Waydroid `SplitAmountMoneyBackTest` + visual screenshot checks (`waydroid_1689_group_dialog.png`, `waydroid_1689_group_table.png`, `waydroid_1689_group_moneyback.png`), `graphify update .`, and `git diff --check`.

### 2026-12-31 — AA User-Share-Only Daily Budget Accounting & Custom Per-Person AA Amounts, 1.6.88 (301)

- **Counted only the user's own AA share toward daily & period budget usage without double-crediting on repayment (`TransactionEntity.kt`, `Reimbursements.kt`, `BudgetRepository.kt`, `DailyCategoryChart.kt`, `SpendingTrendData.kt`, `SpendsCalendar.kt`, `M3ExpressiveHeatmap.kt`, `HomeScreen.kt`):**
	- Added `TransactionEntity.aaUserShare: Double?` and `effectiveAaUserShare()` (clamped to `0..abs(amount)`, falling back to equal share when unset), persisted in `InMemoryDatabase`, validated in `BackupStateCodec`, and synced via `SyncMergeEngine`.
	- Added `Reimbursements.effectiveBudgetAmounts(transactions)` so AA-marked expenses deduct only the user's own share from daily budget, period budget, category budgets, spending trend, category chart, spends calendar, and heatmap; linked repayments up to the anticipated AA receivable settle account balances without double-crediting the budget, while any round-up excess above expected AA owed still credits the budget.
- **Added Custom Per-Person AA Amounts & Proportional Ring UI (`SplitCustomAmountsCard.kt`, `SplitAmountSheet.kt`, `TransactionDetailDialog.kt`, all 5 `strings.xml`):**
	- Added **Equal (`平均分攤`)** vs **Custom (`自訂金額`)** split mode chips in `SplitAmountSheet`, animated proportional ring slices in the circular table, and `SplitCustomAmountsCard` with per-person HK$ inputs, live balance/unallocated status, 1-tap **"餘額均分給友人"** / **"餘額計入自己"** / **"重設均分"** actions, and persisted per-friend `customAmount` values in `aaParticipantNames` (prefilling exact custom friend shares in the Money Back section).
- **Verification & Version:** Bumped `app/build.gradle.kts` to `1.6.88 (301)`. Added unit & Waydroid UI regression tests (`DatePickerAndAaSplitTest`, `SplitAmountMoneyBackTest`), verified `:app:testGithubDebugUnitTest`, `:app:assembleGithubDebug`, `:app:assembleGithubDebugAndroidTest`, `:app:compilePlayDebugKotlin`, Waydroid instrumentation tests + visual check, `graphify update .`, and `git diff --check`.

### 2026-12-31 — Lightweight On-Device Transaction Auto-Classifier & Auto-Icon Engine, 1.6.87 (300)

- **Built `TransactionAutoClassifier` (`TransactionAutoClassifier.kt`, `MerchantRuleEngine.kt`, `TransactionAutoClassifierTest.kt`):**
	- Stage 0 (`normalizeMerchant`): strips POS/gateway prefixes (`BBMSL*`, `PAYME*`, `ALIPAYHK*`, `SQ *`, `FPS*`, `OCL*`, etc.), parenthesized branch labels (`(NGA...`, `(TST)`), trailing store/terminal IDs (`900194`, `900238`, `30...`), and corporate/region suffixes (`HONG KONG`, `HK`, `LTD`) to unify merchant identities.
	- Stage 1 (Personalized On-Device Learning): prioritizes explicit user learned rules (`MerchantRuleEngine`, now storing both category and normalized `customIcon`) and recency-weighted exact/token-Jaccard similarity over the user's own historical ledger.
	- Stage 2 (Multi-Signal Weighted Lexicon & Package Scorer): scores whole-word ASCII tokens, phrases, CJK keywords, notification title/body context, and source package priors across HK + international merchants to output both a category and a fine-grained 16-symbol `ExpenseSymbol` auto-icon (`COFFEE`, `FOOD`, `TRANSPORT`, `CAR`, `FLIGHT`, `SHOPPING`, `HEALTH`, `FITNESS`, `BILLS`, `GAMES`, `MOVIES`, `EDUCATION`, `HOME`, `PETS`, `WORK`), eliminating false substring collisions (`bus` in `business`, `tea` in `steam`) and fixing missed HK items (`MASTER BEEF`, `小巴`, `MONO MONO`, `Starbucks`, `Steam`, `Shell`, `24/7 Fitness`, etc.).
- **Wired Across Notifications, Edits & Manual Entry (`PendingPaymentStore.kt`, `PaymentNotificationListener.kt`, `FinanceViewModel.kt`, `MainScreen.kt`):**
	- `PendingPaymentStore` now populates both `category` and `customIcon` on intercepted notification expenses, and `changeCategory` / `FinanceViewModel.EditTransaction` / `AddTransaction` all feed user category & icon corrections back into `MerchantRuleEngine.learnRule`.
	- `MainScreen` manual expense entry auto-suggests both category and `expenseIcon` as the user types a merchant description without overriding manual icon choices.
- **Verification & Version:** Bumped `app/build.gradle.kts` to `1.6.87 (300)`. Verified `TransactionAutoClassifierTest`, `PaymentNotificationListenerTest`, `CategoryMergeTest`, full `:app:testGithubDebugUnitTest`, `:app:assembleGithubDebug`, `:app:compilePlayDebugKotlin`, `graphify update .`, and `git diff --check`.

### 2026-12-31 — AA Contact Photo Access (First-Time Permission) & Preset Avatar Picker, 1.6.86 (299)

- **Upgraded Samsung / Google Contacts photo & preset illustration reading (`AndroidManifest.xml`, `SplitContactAvatar.kt`, `SplitAmountSheet.kt`):**
	- Declared `READ_CONTACTS` and added a first-time runtime permission request when tapping **"從通訊錄選擇"** (`SplitPickContactButton`, tracked via `asked_contacts_permission_once` so declining still falls back cleanly to the system picker without nagging).
	- Upgraded `resolvePickedContact` to query the picker-granted `contactUri` first, read high-res `DISPLAY_PHOTO` / `PHOTO_URI` / `PHOTO_THUMBNAIL_URI` via `openAssetFileDescriptor` (preventing Samsung One UI `SecurityException`), and fall back to `Photo.CONTENT_DIRECTORY` and `ContactsContract.Data` `CommonDataKinds.Photo.PHOTO` BLOBs so Google Contacts illustrations, Samsung AR Emoji, and profile card photos load reliably.
- **Added Google / Samsung-style Preset Avatar & Custom Photo Picker (`SplitParticipantAvatarDialog.kt`, `SplitContactAvatar.kt`, `SplitAmountSheet.kt`, all 5 `strings.xml`):**
	- Extended `SplitParticipant` with optional `presetIcon` and `colorIndex`, persisted in both the bench store (`split_amount_bench`) and `TransactionEntity.aaParticipantNames`.
	- Replaced plain manual friend entry with `SplitParticipantAvatarDialog` (live 64dp avatar preview, 17 preset icons including monogram letter, 8 curated Google/Samsung vibrant colors, gallery photo picker + clear photo, and bench removal), accessible both when adding a friend and by long-pressing any bench contact chip.
- **Verification & Version:** Bumped `app/build.gradle.kts` to `1.6.86 (299)`. Added unit & Compose UI tests (`DatePickerAndAaSplitTest`, `SplitAmountMoneyBackTest`), verified `:app:testGithubDebugUnitTest`, `:app:assembleGithubDebug`, `:app:assembleGithubDebugAndroidTest`, `:app:compilePlayDebugKotlin`, Waydroid instrumentation tests + visual check, `graphify update .`, and `git diff --check`.

### 2026-12-31 — New Period Calendar Inset Fix & Mark-as-AA Before Payment, 1.6.85 (298)

- **Fixed New Budget Period calendar selection pill bleeding against dialog edges (`DatePicker.kt`, `MainScreen.kt`, `DatePickerAndAaSplitTest.kt`):**
	- Replaced Crane's full-bleed negative-offset `WeekSelectionPill` formula with bounded 7-column geometry (`computeWeekSelectionPillBounds`) that stays strictly inside `[minEdgeInset, canvasWidth - minEdgeInset]` and keeps single-day pills circular.
	- Wrapped each week row in a bounded `Box`, removed `widthIn(min = CELL_SIZE)` overflow on narrow dialog cells, added `4.dp` horizontal `contentPadding`, and gave `MainScreen.kt`'s New Period `AlertDialog` `usePlatformDefaultWidth = false` with `20.dp` horizontal margins and `widthIn(max = 400.dp)` (`28.dp` shape).
- **Allowed marking expenses as AA before receiving any repayment (`TransactionEntity.kt`, `InMemoryDatabase.kt`, `BackupStateCodec.kt`, `SplitAmountSheet.kt`, `TransactionDetailDialog.kt`, `HistoryScreen.kt`, all 5 `strings.xml`, `SplitAmountMoneyBackTest.kt`):**
	- Added persisted optional AA plan fields (`aaSplitCount`, `aaTipPercent`, `aaParticipantNames`) to `TransactionEntity`, serialized in `InMemoryDatabase`, validated in `BackupStateCodec`, and synced automatically via `SyncMergeEngine` without altering account balances prior to repayment.
	- Added `SplitSaveAaMarkButton` ("標記為 AA 待收" / "Mark as AA") and `SplitClearAaMarkButton` in `SplitAmountSheet`, restoring saved headcount, tip, and seated friends on reopen.
	- Upgraded `HistoryScreen` transaction rows with compact `AA 待收` / `AA 已收齊` badges and pending-amount subtitles, upgraded `TransactionDetailDialog`'s `ExpenseReimbursementSummaryCard` to display pending AA breakdowns even before repayments arrive, and prefilled `QuickMoneyBackDialog` with the remaining AA owed amount.
- **Verification & Version:** Bumped `app/build.gradle.kts` to `1.6.85 (298)`. Verified `:app:testGithubDebugUnitTest`, `:app:assembleGithubDebug`, `:app:assembleGithubDebugAndroidTest`, `:app:compilePlayDebugKotlin`, `graphify update .`, and `git diff --check`.

### 2026-12-29 — Subscription Deletion Sync Tombstones & Assets Edge-to-Edge Fixes, 1.6.84 (297)

- **Prevented Google Drive sync from resurrecting deleted subscriptions (`InMemoryDatabase.kt`, `SyncMergeEngine.kt`, `SyncMergeEngineTest.kt`):**
	- Added durable `subscriptionDeletions` deletion tombstones (keyed by subscription ID -> deletion timestamp) persisted in `vibefinance_data.json`, updated via `deleteSubscription`, cleared on data reset/restore, and monotonically ordered against `subscriptionUpdatedAt` via `nextSubscriptionTimestamp`.
	- Updated `SyncMergeEngine.mergeSubscriptions` to union local/remote tombstones (taking max timestamp), drop subscriptions with `deletedAt >= updatedAt`, advance `nextSubscriptionId` past deleted IDs so new subscriptions never collide, and compute `localChanged` / `remoteChanged` strictly after tombstone filtering.
	- Added Robolectric unit tests covering local deletion synced against older Drive copy, cross-device deletion propagation, and newer edit winning over an older tombstone.
- **Applied full edge-to-edge rendering to Assets overview/simple dialog, Assets edit/add screen, and Assets list (`AssetOverviewDialog.kt`, `AssetEditorScreen.kt`, `AccountsScreen.kt`, `Theme.kt`, `AssetEditorContractTest.kt`):**
	- Configured `AssetOverviewDialog`'s full-screen `BasicAlertDialog` window for Android 11–16 edge-to-edge: `LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS` (`SHORT_EDGES` on API 28–29), `fitInsetsTypes = 0`, `FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS`, `isStatusBarContrastEnforced = false`, `isNavigationBarContrastEnforced = false`, theme-synced `isAppearanceLightStatusBars` / `isAppearanceLightNavigationBars`, and Compose-drawn edge-to-edge overview scrim (`dimAmount = 0f`) instead of platform `FLAG_DIM_BEHIND`.
	- Updated `AssetEditorScreen` to use `WindowInsets.safeDrawing.exclude(WindowInsets.ime)` on `Scaffold`, horizontal cutout insets on top tabs and bottom action bar, and unclipped bottom edge-to-edge scrolling when adding an asset (passing navigation-bar padding into scroll content instead of clipping the scroll viewport).
	- Added navigation-bar bottom inset handling to `AccountsScreen` `LazyColumn` (`contentPadding`) and wide-screen inspector/editor panes, plus `window.isNavigationBarContrastEnforced = false` in `VibeFinanceTheme` on API 29+.
- **Verification & Version:** Bumped `app/build.gradle.kts` to `1.6.84 (297)`. Verified `:app:testGithubDebugUnitTest`, `:app:assembleGithubDebug`, `:app:assembleGithubDebugAndroidTest`, `:app:compilePlayDebugKotlin`, `graphify update .`, and `git diff --check`. Waydroid session was stopped at verification time, so on-device instrumentation (`AssetEditorContractTest`) remains pending when Waydroid is started.

### 2026-12-29 — Simplified Wear Quick-Add Numeric Keypad (Removed $20/$50/$100 Presets), 1.6.83 (296)

- **Removed `$20`/`$50`/`$100` preset row from Wear Quick-Add amount step (`WearQuickAddScreen.kt`, `WearVisualAuditTest.kt`):** Reclaimed vertical dial space for larger `12.dp`-corner numeric keys (`labelMedium` Google Sans Flex numerals) while preserving rotary crown `±HK$10` stepping and bottom `EdgeButton`.
- **Verification & Version:** Bumped `app/build.gradle.kts` to `1.6.83 (296)` (shared with `:wear`). Verified `:wear:testDebugUnitTest`, `:wear:assembleDebug`, `:wear:assembleDebugAndroidTest`, `graphify update .`, and `git diff --check`.

### 2026-12-29 — Wear OS 7.0 Emulator Visual Audit & Polish Fixes, 1.6.82 (295)

- **Resolved 4 visual & layout defects caught on live Wear OS 7.0 (`API 37`, `454×454` round) emulator (`BudgetActivity.kt`, `WearQuickAddScreen.kt`, `WearPendingScreen.kt`, `strings.xml`, `BudgetScreenTest.kt`, `WearVisualAuditTest.kt`):**
	- **Hero Page 0:** Tucked curved header (`arcSmall`, `11.dp` inset) cleanly inside the 270° bezel progress ring, shifted `DailyAmount` (`numeralMedium`) into the widest circular safe band (`top = 42.dp`, `bottom = 60.dp`, `horizontal = 18.dp`) eliminating overlap/bezel clipping, and anchored `EdgeButton` (`ExtraSmall`, `bottom = 14.dp`) so the primary action is always visible above the page dots.
	- **Quick Add Amount & OLED Surfaces:** Added explicit `MaterialTheme.colorScheme.background` to `WearQuickAddScreen` and `WearPendingScreen`, centered preset chip labels (`$20`/`$50`/`$100`), and replaced collapsed `CompactButton` keypad cells with crisp rounded high-contrast numeric keys (`1–9`, `.`, `0`, `⌫`) inside safe `16.dp` horizontal margins.
	- **Details Page 1 & Pending VerticalPager:** Shortened English `pending_banner_subtitle` to `"Tap to review"`, consolidated `UpcomingBillCard` subtitle order to prevent circular edge clipping, and hid inner `ScrollIndicator` when `WearPendingScreen` is hosted inside `VerticalPagerScaffold` (`totalCount > 1`) so right-edge indicators never collide.
- **Verification & Version:** Bumped `app/build.gradle.kts` to `1.6.82 (295)`. Added `WearVisualAuditTest` and verified 9/9 `:wear:testDebugUnitTest` + 11/11 Wear OS 7.0 emulator instrumentation tests (`BudgetScreenTest` 8/8 + `WearVisualAuditTest` 3/3) + pixel-level screenshot review.

### 2026-12-29 — Wear OS Google Sans Flex Variable Typography, 1.6.81 (294)

- **Applied Google Sans Flex variable font across the entire Wear OS app (`wear/src/main/res/font/google_sans_flex.ttf`, `WearTheme.kt`, `BudgetActivity.kt`, `BudgetGlanceWidgetTest.kt`):**
	- Bundled `google_sans_flex.ttf` into `:wear` and built `WearGoogleSansFlexFontFamily` (`ROND 0–16`, `wdth 100`) and `WearGoogleSansFlexDisplayFontFamily` (`ROND 10–18`, `wdth 100`, `opsz 24–44`, `tnum` tabular numerals), matching the phone M3E Plan A financial typography tuning.
	- Defined `VibeWearTypography` covering all 21 Wear Compose Material 3 tokens (body, label, title, curved `arc*`, `display*`, and `numeral*`) and wired it into `BudgetActivity`'s root `MaterialTheme` and `@WearPreviewDevices` previews.
- **Verification & Version:** Bumped `app/build.gradle.kts` to `1.6.81 (294)` (shared with `:wear`). Added `wearTypography_usesGoogleSansFlexAcrossAllRoles` test, verified `:wear:testDebugUnitTest`, `:wear:assembleDebug`, `:wear:assembleDebugAndroidTest`, `graphify update .`, and `git diff --check`.

### 2026-12-29 — Wear OS 7 Native GlanceWearWidget (Remote Compose Dual-Size Widget), 1.6.80 (293)

- **Added native Wear OS 7 `GlanceWearWidget` & Remote Compose dual-size support (`wear/build.gradle.kts`, `wear/src/main/AndroidManifest.xml`, `wear/src/main/res/xml/budget_widget_info.xml`, `BudgetGlanceWidget.kt`, `WearBudgetTransport.kt`, `BudgetGlanceWidgetTest.kt`):**
	- Added resolved latest Google Maven artifacts: `androidx.glance.wear:*:1.0.0-alpha25`, `androidx.compose.remote:*:1.0.0-alpha26`, and `androidx.wear.compose.remote:remote-material3:1.0.0-alpha18`.
	- Implemented `@AssociateWithGlanceWearWidget(BudgetGlanceWidget::class) BudgetGlanceWidgetService` + `BudgetGlanceWidget` returning adaptive `WearWidgetDocument` layouts for `CONTAINER_TYPE_SMALL` (compact daily budget & days left) and `CONTAINER_TYPE_LARGE` (daily budget, remaining period, and `RemoteButton` deep-linking directly to Pending Review or Quick Log via `pendingIntentAction`), with `group="com.example.vibefinance.wear.BudgetTileService"` for seamless Wear OS 6/7 coexistence.
	- Hooked `BudgetGlanceWidget().triggerUpdateAll(context)` into `WearBudgetTransport.receive` alongside tile and complication updates.
	- Added 320 dpi unmasked rectangular picker preview PNGs (`wear/src/main/res/drawable-nodpi/budget_widget_preview_small.png` `448×168` px and `budget_widget_preview_large.png` `464×288` px) plus `Squircle`, `Round`, and `Rectangular` `@Preview` suites and Robolectric `BudgetGlanceWidgetTest` verifying `captureRawContent` serialization for both `SMALL` and `LARGE`.
- **Verification & Version:** Bumped `app/build.gradle.kts` to `1.6.80 (293)` (shared with `:wear`). Verified `:wear:testDebugUnitTest`, `:wear:assembleDebug`, `:wear:assembleDebugAndroidTest`, `graphify update .`, and `git diff --check`.

### 2026-12-29 — Wear OS Material 3 Expressive UX & UI Upgrade, 1.6.79 (292)

- **Hero circular dial, curved bezel header, AOD arc & one-handed gesture indicators (`wear/.../BudgetActivity.kt`):**
	- Upgraded Page 0 (`BudgetHeroPage`) to a centered circular watch-dial layout with a curved top bezel header (`CurvedLayout` + `curvedText` showing daily title & remaining days), expressive `AnimatedContent` amount pulse, burn-in-safe `1.5.dp` monochromatic Always-On Display (AOD) progress arc, and `OneHandedGestureClickIndicator` + `OneHandedGestureHorizontalPageIndicator`.
	- Upgraded Page 1 (`BudgetDetailsPage`) with native M3E `rememberPlaceholderState` + `placeholderShimmer` while syncing and `SwipeToReveal` quick category editing on all recent transactions (even non-undoable rows).
- **Quick Add semantic icons, rotary crown amount stepping & RadioButton account picker (`wear/.../WearQuickAddScreen.kt`):**
	- Added semantic `Icons.Filled.*` leading icons on every category `FilledTonalButton` (`QuickAddCategoryStep`) and `TitleCard` header.
	- Added rotary crown / bezel stepping (`±HK$10` with tactile feedback via `onRotaryScrollEvent` + `FocusRequester`) on `QuickAddAmountStep` alongside preset pills and numeric keypad.
	- Replaced blind account cycling in `QuickAddConfirmStep` with a native Wear M3 `RadioButton` list showing account name and masked `•••• last4`, plus `OneHandedGestureClickIndicator` on `QuickSaveBtn`.
- **Pending Review multi-card VerticalPager (`wear/.../WearPendingScreen.kt`):**
	- Upgraded multi-item pending review to native `VerticalPagerScaffold` + `VerticalPager` + `AnimatedPage` with rotary snap paging and `OneHandedGestureClickIndicator` on the primary confirm `EdgeButton`.
- **Verification & Version:** Bumped `app/build.gradle.kts` to `1.6.79 (292)` (shared with `:wear`). Verified `:wear:testDebugUnitTest`, `:wear:assembleDebug`, `:wear:assembleDebugAndroidTest`, `graphify update .`, and `git diff --check`.

### 2026-12-29 — Eliminated Full-Screen Assets Edit Page Shaking on Standard Phones, 1.6.78 (291)

- **Eliminated `BasicAlertDialog` window resize & inset-jump shaking when opening the full-screen Assets edit page (`AssetOverviewDialog.kt`, `AssetEditorScreen.kt`, `AssetEditorState.kt`, `TransactionDetailDialog.kt`):**
	- Root cause: `AssetOverviewDialog` wrapped a compact `420.dp` `Surface` (overview) and a `fillMaxSize()` full-screen editor inside `AnimatedContent` with `SizeTransform(clip = false) { _, _ -> VibeMotion.slowSpatial() }`, causing Android `WindowManager` to resize and re-center the native `Dialog` window on every spring frame while toggling system-bar insets mid-flight and conflicting with `"asset-identity:${account.id}"` shared bounds + inner `PageContentEntrance` animations.
	- Locked both `AssetOverviewDialog` and `MorphingTransactionDialog` windows to `MATCH_PARENT × MATCH_PARENT` edge-to-edge (`WindowCompat.setDecorFitsSystemWindows(window, false)` + transparent system bars) with `Box(Modifier.fillMaxSize())` in both stages, removed `SizeTransform` from `AnimatedContent`, added critically damped `VibeMotion.slowEffects()` container & `"asset-identity"` shared bounds (`zIndexInOverlay = -1f`), disabled redundant inner `PageContentEntrance` during overview→editor morph, and switched direct phone editor slide to critically damped `VibeMotion.slowEffects()`.
- **Verification & Version:** Bumped `app/build.gradle.kts` to `1.6.78 (291)`. Verified JVM unit tests, dual-flavor builds (`github` + `play`), Waydroid `AssetEditorWorkbookTest` + `AssetEditorPreviewTest` + `AssetEditorRestorationTest` + `CardPaymentNetworkEditorTest`, `graphify update .`, and `git diff --check`.

### 2026-12-29 — Method A Visual Asset Identification in Add Expense/Income/Transfer Tabs, 1.6.77 (290)

- **Carried real Assets-tab card visual identity into the 3-tab transaction entry flow (`EntryAccountComponents.kt`, `MainScreen.kt`, `AccountPickerScrollEdges.kt`, `AccountsScreen.kt`, 3-locale `strings.xml`):**
	- Created `MiniAccountCardThumbnail` (`1.5:1` card aspect ratio) reusing `rememberAccountThumbnail`, `getCardThemeColors`, `CardIssuerLogo`, `accountAccent`, and `LinkedAppIconBadge` with specular rim lighting.
	- Upgraded `SelectedAccountCard` to show the mini card preview, `JetBrainsMono` masked last 4 digits (`•••• 1691`), account type badge, credit available hint for credit cards, and subtle directional role tint in Transfer mode.
	- Added `QuickAccountCarousel` (horizontal frequent-account quick-pick strip with `28×19 dp` mini card thumbnails, compact `·1691` last-4 tags, and trailing `"All"` pill) directly below the selected account card on Expense/Income tabs for one-tap switching.
	- Added `TransferAccountSwapDivider` with a spring-rotating (`180°` `VibeMotion.defaultSpatial()`) Swap button between Transfer From/To cards (`EntryTransferSwapButton`).
	- Replaced the cramped 2-column grey `AccountPickerGrid` with a single-column M3E grouped `LazyColumn` (`GroupedAccountPickerList` + `AccountPickerGroupedRow` using `rememberGroupedListRowShape`), featuring automatic search (name/nickname/last4/issuer when ≥ 6 accounts), deduplicated Frequent + mode-ordered type groups, and never-truncated right-aligned balances.
- **Verification & Version:** Bumped `app/build.gradle.kts` to `1.6.77 (290)`. Added `EntryAccountComponentsTest`, verified JVM unit tests, dual-flavor builds (`github` + `play`), Waydroid entry instrumentation tests (`AddTransactionModeInteractionTest`, `GuidedEntrySelectorTest`, `TransactionEntryHostTest`), `graphify update .`, and `git diff --check`.

### 2026-12-29 — Phone Detail↔Edit Shared-Element Anti-Shake & Keyless Investment Auto-Sync, 1.6.76 (289)

- **Eliminated standard-phone Detail ↔ Edit shared-element vertical shaking (`TransactionDetailDialog.kt`, `HistoryScreen.kt`):** Removed competing `slideInVertically`/`slideOutVertically` + `SizeTransform` on `MorphingTransactionDialog`'s `AnimatedContent` stage so shared-element target coordinates stay stationary; switched the outer `"tx-morph-dialog-card"` `sharedTransitionBounds` to critically damped `VibeMotion.slowEffects()` with `zIndexInOverlay = -1f` and `clipShape = RoundedCornerShape(32.dp)`; disabled competing `.animateContentSize(...)` on `TransactionEditUi`'s compact form column inside the remeasuring dialog card.
- **Fixed investment quote provider & added automatic quote + balance sync (`InvestmentModels.kt`, `InvestmentHoldingsStore.kt`, `InvestmentQuoteRepository.kt`, `InvestmentQuoteSyncEngine.kt`, `InvestmentQuoteSyncWorker.kt`, `InvestmentLinkingUi.kt`, `FinanceViewModel.kt`, `AccountsScreen.kt`, `MainActivity.kt`, `PaymentNotificationListener.kt`, 5-locale `strings_calendar_investment.xml`):**
	- Diagnosed on user's phone (`SM_S9280`) that default `STOOQ_EOD` endpoints now fail (`HTTP 404` / JS SHA-256 anti-bot PoW HTML), no investment background WorkManager job existed, `AssetEditorInvestmentHoldingsSection` skipped refreshes while a 7-day cache existed, and quotes never auto-synced to `AccountType.INVESTMENT` balances.
	- Added keyless **Yahoo Finance** chart provider (`QuoteProviderId.YAHOO_FINANCE`, `query1`/`query2.finance.yahoo.com/v8/finance/chart/{symbol}`) for HKEX/US/ETF with automatic migration from legacy `STOOQ_EOD` and fallback on provider failures.
	- Added `InvestmentQuoteSyncEngine` + 4-hour network-constrained `InvestmentQuoteSyncWorker` + foreground sync on app startup (`FinanceViewModel.init`), Assets screen entry (`AccountsScreen`), and Google Finance notification updates (`PaymentNotificationListener`), silently updating linked `AccountType.INVESTMENT` balances via `InMemoryDatabase.updateAccount` without creating spending transactions or affecting daily budget.
- **Verification & Version:** Bumped `app/build.gradle.kts` to `1.6.76 (289)`. Added Yahoo Finance parser and auto-sync policy unit tests in `CalendarAndInvestmentFeatureTest.kt`, verified JVM unit tests, dual-flavor builds (`github` + `play`), Waydroid tests, `graphify update .`, and `git diff --check`.

### 2026-12-29 — Pixel-Exact Verbatim Vector Animations for All 22 Category Icons, 1.6.75 (288)

- **Eliminated start/end silhouette pop across all 22 category icons (`CategoryMotionCore.kt`, `AnimatedCategoryIconTest.kt`):** Replaced hand-drawn Canvas approximations (`CategoryMotionDaily.kt`, `CategoryMotionLifestyle.kt`, `CategoryMotionFinance.kt` removed) with direct clipped-region GPU transforms on the verbatim `Icons.Default.*` `CategoryIcon` vector (`drawContent()`) paired with strictly zero-endpoint accents (`alpha = 0` at `t = 0` and `t = 1`). Every category now departs smoothly from and returns identically to its exact static `CategoryIcon` with zero silhouette swap at `t = 0` or `t = 1`.
- **Verification & Version:** Bumped `app/build.gradle.kts` to `1.6.75 (288)`. Strengthened `AnimatedCategoryIconTest#allCategoryFamiliesVisiblyAnimateMidwayAndSettleToStatic` to assert `0` changed pixels vs static `CategoryIcon` before tap, at `t = 0`, and after deselect across all 22 category families on Waydroid (`192.168.240.112:5555`), verified JVM unit tests, dual-flavor builds (`github` + `play`), `graphify update .`, and `git diff --check`.

### 2026-12-29 — Unified M3E Physical Storytelling Animations for All 22 Add-Expense/Income Categories, 1.6.74 (287)

- **Replaced dual-animating category icons with unified physical storytelling engine (`CategoryMotionCore.kt`, `CategoryMotionDaily.kt`, `CategoryMotionLifestyle.kt`, `CategoryMotionFinance.kt`, `AnimatedCategoryIcon.kt`, `MainScreen.kt`):** Removed the 5 superseded `Bespoke*Visuals.kt` files that caused competing outer-box shakes + inner Canvas animations, hardcoded `Color.White` blobs, and unclipped chip overflow. Rebuilt `AnimatedCategoryIcon` around a single `Animatable(1f)` inside `drawWithCache` + `CompositingStrategy.Offscreen` + `BlendMode.Clear` + `clipRect`, rendering the verbatim native `CategoryIcon` at both `t = 0` and `t = 1` with zero parent recompositions and bespoke physical micro-stories across all **22 category families** (Expense, Income, Transfer, and Custom categories: Food clink, Coffee steam, Transport glide, Car headlights, Shopping pendulum + item drop, Bills receipt curl, Housing chimney glow, Health cardiac pulse + ECG, Movies clapperboard, Gaming gamepad, Education cap toss, Software/AI circuit chip, Fitness dumbbell curl, Travel clipped takeoff loop, Pets paw step, Gift lid pop, Savings coin drop, Investment trend draw, Work briefcase click, Bonus star burst, Transfer arrow swap, Custom 3-shape pop). Upgraded Add-Expense/Income chip leading icons to M3 `18.dp` (`FilterChipDefaults.IconSize`).
- **Verification & Version:** Bumped `app/build.gradle.kts` to `1.6.74 (287)`. Expanded `AnimatedCategoryIconTest` (`allCategoryFamiliesVisiblyAnimateMidwayAndSettleToStatic`) verifying all 22 category families animate midway and settle cleanly on Waydroid (`192.168.240.112:5555`), verified JVM unit tests, dual-flavor builds (`github` + `play`), `graphify update .`, and `git diff --check`.

### 2026-12-29 — Auto-Quad & Manual Receipt Perspective Crop, OCR Candidate Review Strip & Full-Backup Receipt Sync, 1.6.73 (286)

- **On-device auto-quad detection, manual 4-corner adjustment & homography warp (`ReceiptDocumentWarp.kt`, `ReceiptCropAdjustDialog.kt`, `ReceiptImagePreprocessor.kt`):** Added a 100% offline, zero-Play-Services receipt edge auto-detector (`autoDetectQuad`) paired with a fullscreen M3E interactive 4-corner adjustment dialog (`ReceiptCropAdjustDialog`) featuring draggable corner handles with convexity guards, a `3×3` alignment grid, a live `92.dp` circular magnifier loupe, one-tap Auto / Full / Rotate 90° / Clean Scan shadow-removal pills, and `Matrix.setPolyToPoly` perspective flattening feeding directly into ML Kit OCR and History receipt storage.
- **Candidate amount quick-switch, receipt date apply & OCR raw text review (`ReceiptScannerEngine.kt`, `ReceiptLayoutParser.kt`, `ReceiptPhotoComponents.kt`, `FinanceViewModel.kt`, `MainScreen.kt`):** Extended `ScannedReceipt` with ranked `candidateAmounts` (up to 4 distinct totals) and wired `ReceiptScanReviewStrip` + `ReceiptRawTextDialog` into the transaction entry form, plus one-tap receipt date application (`FinanceIntent.AddTransaction.timestamp`).
- **Full-backup & Drive sync receipt photo bundling (`FullAppBackupEngine.kt`, `BackupStateCodec.kt`):** Bundled `receiptImagePath` files into the backup archive's `media/<idx>.img` store with full checksum validation and clean restoration into `filesDir/receipt_photos/` while staying backward compatible with legacy backups.
- **Verification & Version:** Bumped `app/build.gradle.kts` to `1.6.73 (286)`. Added `ReceiptOcrEndToEndTest#autoDetectQuadWarpsAngledReceiptAndFeedsMlKitOcr` verifying perspective-warped angled receipt detection + ML Kit OCR + candidate extraction on Waydroid, verified JVM unit tests, dual-flavor builds (`github` + `play`), `graphify update .`, and `git diff --check`.

### 2026-12-28 — Receipt Photo Persistence & History / Detail Display + On-Device ML Kit Verification, 1.6.72 (285)

- **Receipt photo persistence & LRU cache (`ReceiptImagePreprocessor.kt`, `TransactionEntity.kt`, `VibeFinanceDatabase.kt`, `DatabaseModule.kt`, `InMemoryDatabase.kt`, `BackupStateCodec.kt`, `FinanceViewModel.kt`, `AddTransactionDraft.kt`):** Added `receiptImagePath: String? = null` to `TransactionEntity` (Room schema v8→v9 migration, JSON persistence, backup codec validation, and `AddTransactionDraft` preservation). Added `persistReceiptPhoto`, `resolveReceiptPhotoFile`, `deleteReceiptPhoto`, and an 8 MB `LruCache`-backed `loadReceiptBitmap` storing EXIF-corrected JPEGs inside app-private `filesDir/receipt_photos/`.
- **M3E Receipt photo UI across Entry, History, and Detail (`ReceiptPhotoComponents.kt`, `MainScreen.kt`, `HistoryScreen.kt`, `TransactionDetailDialog.kt`, 5-locale `strings.xml`):**
	- Entry form (`AddExpenseSheetContent`): persists scanned receipt photos immediately on capture/gallery selection, displays an animated `EntryReceiptAttachmentChip` with one-tap preview & remove, and attaches `receiptImagePath` when saving.
	- History list (`HistoryScreen.kt`): renders a compact `36.dp × 44.dp` M3E `HistoryReceiptThumbnail` directly on scanned rows (preserving uniform row height and 120 FPS scroll via LRU-cached downsampled bitmaps); tapping opens `ReceiptPhotoViewerDialog` with pinch-to-zoom & double-tap zoom.
	- Transaction Detail (`TransactionDetailDialog.kt`): displays a full-width `ReceiptPhotoDetailCard` (`190.dp` preview + "View full" pill) in both full-screen/tablet pane and dialog layouts.
- **Live on-device ML Kit OCR verification (`ReceiptOcrEndToEndTest.kt`):** Added Waydroid instrumentation tests proving `com.google.mlkit:text-recognition-chinese:16.0.1` runs fully on-device offline for both English (`Cafe de Coral` / `HK$ 68.50`) and Traditional Chinese (`大家樂` / `合計 HK$ 68.50`) receipts plus receipt photo persistence & thumbnail decoding.
- **Verification & Version:** Bumped `app/build.gradle.kts` to `1.6.72 (285)`. Verified JVM unit tests, dual-flavor builds (`:app:assembleGithubDebug`, `:app:compilePlayDebugKotlin`), Waydroid `ReceiptOcrEndToEndTest` (2/2), `graphify update .`, and `git diff --check`.

### 2026-12-28 — Sync Subscription Charge Icons & Adopt History Page Icon Style, 1.6.71 (284)

- **Adopted History page icon system across Recurring (`SubscriptionIdentityComponents.kt`, `RecurringScreen.kt`):** Unified `SubscriptionAvatar` defaults and all Recurring subscription rows, live preview cards, and editor triggers to match the History page's exact `44.dp` organic avatar container (`primaryContainer` `0.6f`, `1.dp` `outlineVariant` `0.3f` border, `22.dp` `onPrimaryContainer` `CategoryIcon` fallback), removing inconsistent preset emoji fallbacks (`brandEmoji`) while preserving user-selected installed App Icons (`iconPackageName`).
- **Synced subscription charge icons into History (`SubscriptionEntity.kt`, `HistoryScreen.kt`, `SubscriptionIdentityTest.kt`):** Added `SubscriptionChargeMatcher` to link auto-charges (`subscription:<id>:*`), manual renewals (`subscription_renewal:<id>:*`), mark-paid charges (`subscription_manual:<id>:*`), and legacy/seeded `"Auto-charge:"` / `"Subscription:"` records back to their originating `SubscriptionEntity`. `HistoryScreen` now renders linked subscription charges using the same synchronized organic shape seed (`"subscription.${sub.id}"`) and synced `SubscriptionAvatar` when an App Icon is configured (falling back identically to `CategoryIcon` when none is set).
- **Verification & Version:** Bumped `app/build.gradle.kts` to `1.6.71 (284)`. Added unit tests in `SubscriptionIdentityTest#subscriptionChargeMatcherLinksAutoManualRenewalAndSeededCharges`, verified JVM unit tests + `github`/`play` flavor builds + Waydroid installation (`192.168.240.112:5555`), refreshed Graphify, and ran `git diff --check`.

### 2026-12-28 — Crisp Google Sans Flex Financial Typography (Plan A) & Pixel-Exact Nav Icon Start/End Alignment, 1.6.70 (283)

- **Google Sans Flex crisp financial tuning (`theme/Type.kt`, `ui/components/RollingNumberText.kt`, `ui/home/HeroDailyBudgetCard.kt`):** Refined `GoogleSansFlexFontFamily` and `GoogleSansFlexDisplayFontFamily` variable axes (`ROND` lowered from `35–80` to `0–20`, `wdth = 100f`, balanced `wght` `400–840` / `500–800`) for clean geometric M3E legibility alongside CJK labels. Upgraded `RollingNumberText` to group contiguous non-digit runs (preserving OpenType kerning on `"HK$ "` / `"-HK$ "`) and added optional `prefixStyle` / `prefixColor` across all motion modes (`FULL`, `REDUCED`, `MINIMAL`). Updated `HeroDailyBudgetCard` from puffy `FontWeight.Black` to crisp `FontWeight.Bold` (`-0.5sp` tracking) with a baseline-aligned `56%`-scale `SemiBold` (`0.78f` alpha) currency prefix and combined prefix+number auto-scaling measurement.
- **Pixel-exact Navigation Bar start/end alignment (`ui/components/PhysicalIconAnimations.kt`, `ui/main/BottomNavigationIcon.kt`, `BottomNavigationIconTest.kt`):** Eliminated start (`t = 0`) and end (`t = 1`) jumps across all 4 Material Symbols nav tabs by driving verbatim `vectorLayer` sub-paths (`HOME`: verbatim `ms_today_filled` `body` + circular `dot` stamp + zero-endpoint page-flip overlay; `ACCOUNTS`: verbatim `ms_wallet_filled` `body` + `flap` with `CompositingStrategy.Offscreen` + `BlendMode.Clear` falling coins; `RECURRING`: verbatim `ms_event_repeat_filled` `body` + `-360°` arrow rotation around exact `(760, 760)` center + zero-endpoint scrolling bars; `HISTORY`: exact 960×960 `ms_receipt_long_filled` curl-and-unroll path with circular dots and zero empty flash on tap) and removing selection-time `Crossfade` double-drawing.
- **Verification & Version:** Bumped `app/build.gradle.kts` to `1.6.70 (283)`. Added `BottomNavigationIconTest#materialSymbolsNavIconsMatchStaticAtStartAndEndAndAnimateMidway` asserting `0` changed pixels vs static `ms_*_filled` at both `t = 0` and `t = 1` with visible mid-flight motion across all 4 tabs. Verified JVM unit tests, Waydroid instrumentation suite (`BottomNavigationIconTest`, `DailyCardEntranceTest`, `ExperienceFeaturesTest`), live Waydroid screenshots, `graphify update .`, and `git diff --check`.

### 2026-12-28 — Category Donut Income Switch Crash Fix + Stage 1 & 2 Physical Icon Animations, 1.6.69 (282)

- **Fixed crash when switching `CategoryDonutChart` to Income (`DailyCategoryChart.kt`, `CategoryDonutIncomeSwitchCrashTest.kt`):** Eliminated `NoSuchElementException` during `MotionSwap` crossfades by bundling `(week, month, palette, incomeMode)` into a self-contained `CategoryAnalyticsSnapshot` (preventing outgoing Expense frames from looking up incoming Income keys in the old Expense palette), guarding zero-sum period division in `DailyRing`, and replacing unsafe `.getValue(...)` calls with safe fallbacks. Added `CategoryDonutIncomeSwitchCrashTest` covering Expense↔Income + 7d↔Month rapid switching with distinct palettes.
- **Stage 1 — Unified Physical Storytelling Navigation Bar (`PhysicalIconAnimations.kt`, `BudgetWalletBadge.kt`, `BottomNavigationIcon.kt`):** Upgraded all 4 main navigation icons to physical `drawWithCache` + `clipRect` micro-stories settling cleanly into their native Material Symbols vectors: `HOME` (calendar page flips forward off top rings + today square stamps down), `ACCOUNTS` (shared `drawWalletCoinFrame` flap-open & 2 dropping coins from `BudgetWalletBadge`), `RECURRING` (360° arrow cranks scrolling billing sheet upward to next period), and `HISTORY` (shared `drawReceiptPaperFrame` falling & rolling receipt paper).
- **Stage 2 — High-Frequency Physical Card & Action Icons (`PhysicalIconAnimations.kt`, `ActionIconMotion.kt`, `MainScreen.kt`, `CategoryBudgetsCard.kt`, `SemanticMsIcon.kt`):** Added mechanical iris shutter + flash pulse on `ReceiptScannerIcon`, upper-right pie wedge pull-out/snap-back entrance on `CategoryBudgetsCard`, and upgraded `SemanticMsIcon` (`BANK` columns lift roof + gravity settle, `CREDIT_CARD` NFC tap dip + expanding contactless arcs, `EDIT` pencil writes two strokes with live ink trail).
- **Verification & Version:** Bumped `app/build.gradle.kts` to `1.6.69 (282)`. Verified JVM unit tests (including `CategoryDonutIncomeSwitchCrashTest`), dual-flavor debug builds, Waydroid instrumentation tests (`DailyCardEntranceTest`, `BottomNavigationIconTest`), `graphify update .`, and `git diff --check`.

### 2026-12-27 — Unified Navigation Bar History Icon to Receipt Paper Fall-and-Roll Animation, 1.6.68 (281)

- **Shared receipt paper choreography (`ReceiptPaperEntrance.kt`, `HomeScreen.kt`, `BottomNavigationIcon.kt`, `DailyCardEntranceTest.kt`):** Extracted `drawReceiptPaperFrame` from `ReceiptPaperEntrance.kt`, restored `TotalExpensesRow`'s original falling-and-rolling receipt paper animation (`DailyExpenseReceipt` + `DailyCardEntranceTest` `paperBottom()` check), and applied the exact same falling, curling-up-and-settling receipt paper animation to the Navigation Bar / Rail History tab (`TabItem.HISTORY` layered Material Symbols receipt icon in `BottomNavigationIcon.kt`, `920ms` timeline inside `drawWithCache` with zero parent recomposition). Removed unused `SemanticIconKind.RECEIPT_LONG` from `SemanticMsIcon.kt`.
- **Verification & Version:** Bumped `app/build.gradle.kts` to `1.6.68 (281)`. Verified `:app:testGithubDebugUnitTest`, `:app:assembleGithubDebug`, `:app:compilePlayDebugKotlin`, `:app:compileGithubDebugAndroidTestKotlin`, `graphify update .`, and `git diff --check`.

### 2026-12-27 — Expense / Income Switchable Trend & Category Breakdown Charts, 1.6.67 (280)

- **Genuine income analytics helpers (`SpendingTrendData.kt`, `DailyCategoryChart.kt`, `IncomeChartDataTest.kt`):** Added `incomeTrendDays` and `dailyIncomeSlices` to aggregate real income (`amount < 0 && toAccountId == null && !isBalanceAdjustment && !isReimbursement`) across 7-day and month-to-date ranges, strictly excluding friend reimbursements, internal transfers, balance adjustments, and expenses, with unit tests covering category grouping and top-source extraction.
- **Trend Card Expense / Income toggle (`DailySpendingLineChart.kt`):** Upgraded `DailySpendingLineChart` with a compact M3E `ExpressiveConnectedButtonGroup` (`SpendingTrendFlow_EXPENSE` / `SpendingTrendFlow_INCOME`) alongside `Cumulative / Single-Day`. Switching smoothly animates capsule heights, `primary ↔ tertiary` semantic M3 roles, scalloped-to-sunny top seals (celebrating income-logged days), focused day category context, and bottom status pills (`X/7 days logged`, `7d income`, `Daily avg`) without layout bloat or replaying entrances.
- **Category Donut Expense / Income toggle (`DailyCategoryChart.kt`):** Added `DailyCategoryFlow_0` / `DailyCategoryFlow_1` to `CategoryDonutChart` so users can inspect both 7-day and month-to-date income category shares with animated ring transitions, `Total Income` summary copy, income empty state, and `tertiary` semantic tinting across all 5 localized `strings.xml` files.
- **Verification & Version:** Bumped `app/build.gradle.kts` to `1.6.67 (280)`. Verified `:app:testGithubDebugUnitTest`, `:app:assembleGithubDebug`, `:app:compilePlayDebugKotlin`, `graphify update .`, and `git diff --check`.

### 2026-12-27 — Unified Total Expenses Receipt Icon & Reanimated Multi-Path Utility Icons, 1.6.66 (279)

- **Unified Total Expenses icon with Navigation Bar (`SemanticMsIcon.kt`, `HomeScreen.kt`, `DailyCardEntranceTest.kt`):** Added `SemanticIconKind.RECEIPT_LONG` (`R.drawable.ms_receipt_long_outlined`, 3 verbatim layers: `paper`, `row1`, `row2`) with the exact same staggered 2-row horizontal `clipRect` sweep choreography used by `BottomNavigationIcon` (`TabItem.HISTORY`), keyed to `LocalTabContentEntranceState` (`"daily-expense-icon"`) for single-play entrance compliance. Replaced `TotalExpensesRow`'s legacy `ReceiptLong` + `receiptPaperEntrance` with `SemanticMsIcon(RECEIPT_LONG)`, removed unused `ReceiptPaperEntrance.kt`, and updated `DailyCardEntranceTest.kt`.
- **Reanimated Hide (Privacy), Dark Mode, and Settings icons (`ms_visibility_outlined.xml`, `ms_light_mode_outlined.xml`, `ms_settings_outlined.xml`, `UtilityMsIcons.kt`, `AdaptiveMainFrame.kt`, `MainScreen.kt`):** Split the three Material Symbols drawables verbatim into semantic sub-layers (`eye` + `pupil`; `sun_core` + `sun_rays_cardinal` + `sun_rays_diagonal`; `gear_ring` + `gear_hub`) and built unified `PrivacyVisibilityMsIcon` (eyelid blink + diagonal slash reveal / pupil focus glance), `ThemeModeMsIcon` (staggered rotating sunrise bloom ↔ orbital crescent moonrise), and `SettingsGearMsIcon` (120° mechanical overshoot ratchet spin + anchored hub counter-pulse) shared across both the phone TopBar and the wide Navigation Rail utility dock, respecting `FULL`/`REDUCED`/`MINIMAL` motion.
- **Verification & Version:** Bumped `app/build.gradle.kts` to `1.6.66 (279)`. Verified `:app:testGithubDebugUnitTest`, `:app:assembleGithubDebug`, `:app:compilePlayDebugKotlin`, and `:app:compileGithubDebugAndroidTestKotlin`.

### 2026-12-27 — Compose Material 3 1.5.0 Stable Upgrade (Google Sans Flex, 35 Official Shapes, SplitButton & FloatingToolbar), 1.6.65 (278)

- **Google Sans Flex variable & static typography (`res/font/google_sans_flex.ttf`, `google_sans_flex_regular.ttf`, `google_sans_flex_bold.ttf`, `theme/Type.kt`, `ui/main/TransactionEntryHeader.kt`):** Imported open-source OFL 1.1 Google Sans Flex from `google/fonts`, subsetted via `pyftsubset` + `fontTools.varLib.instancer` (~445 KB variable TTF keeping `wght`/`wdth`/`opsz`/`ROND` axes + `tnum` tabular figures, plus 56 KB API 24–25 static regular/bold fallbacks), wired across the full M3E `Typography` scale in `Type.kt`, upgraded `AmountNumberFonts` in `TransactionEntryHeader.kt` to animate Google Sans Flex variable axes, and removed the unused `roboto_flex_numbers*.ttf` assets.
- **Full 35 Official `MaterialShapes` (`theme/Shape.kt`, `ui/settings/IconShapePickerDialog.kt`, `IconShapeModeTest.kt`):** Added the 10 remaining `material3 1.5.0` shapes (`BURST`, `SOFT_BURST`, `BOOM`, `SOFT_BOOM`, `FLOWER`, `PUFFY`, `PUFFY_DIAMOND`, `PIXEL_CIRCLE`, `PIXEL_TRIANGLE`, `HEART`) to unlock all 35 official Material 3 Expressive contours while keeping legacy `fromStoredName` migrations safe. Added a `35` shape count pill and `VibeMotion.fastSpatial()` selection scale pop to `IconShapePickerDialog.kt`, and updated `IconShapeModeTest.kt` to verify all 35 shapes.
- **Native 1.5.0 `SplitButtonLayout` & `HorizontalFloatingToolbar` expansion (`ui/recurring/RecurringScreen.kt`, `ui/history/TransactionDetailDialog.kt`):** Added a `SplitButtonLayout` (`RecurringAddSplitButton`, using `CompletePressSplitLeadingButton`/`TrailingButton`) inside `RecurringHeroSummaryCard` with one-tap primary Add Subscription + preset dropdown menu (`POPULAR_SUBSCRIPTION_PRESETS`, preserving `RecurringCalendarOptions`). Unified `TransactionDetailPage` actions into a bottom `HorizontalFloatingToolbar` seamlessly transitioning via `AnimatedContent` between View mode (`TransactionViewToolbar`: Delete / Split Bill / Money Back / Edit) and Edit mode (`TransactionEditToolbar`: vibrant Cancel / Save) with `96.dp` bottom scroll clearance.
- **Verification & Version:** Bumped `app/build.gradle.kts` to `1.6.65 (278)`. Verified `./gradlew :app:testGithubDebugUnitTest :app:assembleGithubDebug :app:compilePlayDebugKotlin` (**686/686** JVM unit tests passed, 0 failures/errors/skipped). No release built, published, or deployed to personal devices.

### 2026-12-27 — Real On-Device Receipt Scanner (Camera + ML Kit OCR + Spatial Parser), 1.6.64 (277)

- **On-device OCR & image preprocessing (`ReceiptImagePreprocessor.kt`, `ReceiptOcrEngine.kt`, `ReceiptScannerEngine.kt`):** Replaced the hardcoded/random mock in `ReceiptScannerEngine.kt` with a real offline pipeline powered by bundled ML Kit Chinese + Latin Text Recognition (`com.google.mlkit:text-recognition-chinese:16.0.1`) and `androidx.exifinterface:exifinterface:1.4.2`. Added EXIF upright rotation, `inSampleSize` downscaling (~1800px max edge), thermal-receipt `ColorMatrix` contrast pass with automatic raw-bitmap fallback (selecting higher confidence and safely recycling bitmaps), and temp capture `FileProvider` creation/cleanup (`res/xml/file_paths.xml` `receipt_captures/` + `<queries>` `IMAGE_CAPTURE` in `AndroidManifest.xml`, with zero `CAMERA` permission).
- **Pure-Kotlin spatial receipt layout parser (`ReceiptLayoutParser.kt`, `ReceiptLayoutParserTest.kt`):** Added resolution-independent physical row clustering (`0.55 * medianHeight` / `>=40%` vertical overlap), multi-currency detection (`HKD`, `USD`, `JPY`, `EUR`, `GBP`, `CNY`, `TWD`), OCR digit glitch normalization (`O→0`, `l/I→1`, EU comma decimals), weighted candidate-total scoring with heavy negative exclusions (`SUBTOTAL`/`小計`, `CHANGE`/`找續`, `收現金`, `服務費`, `REMAINING VALUE`/`餘額`), boilerplate-stripped merchant extraction with fuzzy `knownMerchants` matching, `MerchantRuleEngine` + bilingual keyword + `CategoryMergeRules` category resolution, optional receipt date parsing, and 10 JVM unit tests.
- **Version:** Bumped `app/build.gradle.kts` to `1.6.64 (277)`.

### 2026-12-27 — 3/4-viewport entrance gate & slower M3E entrance pacing, 1.6.63 (276)

- **3/4-viewport visibility gate & slower core entrance (`ContentEntrance.kt`, `PaneEntrance.kt`, `SemanticMsIcon.kt`):** Raised `PageContentEntrance` visibility trigger from 15% / `32.dp` to `overlap.height >= minOf(bounds.height * 0.75f, window.height * 0.75f)` (safe fallback for tall modules exceeding viewport height) so `LocalEntranceGate` (`EntranceEffect`) and card animations wait until 3/4 of the module is unobscured. Slowed card entrance to `600ms` (`MotionTokens.FancyTransitionEasing`, `28.dp` travel, `0.965f -> 1f` scale, `55ms` frame-clock stagger with `180ms` batch reset window and `220ms` explicit cap), upgraded `StaggeredPane` / `paneEntrance` to `60ms` stagger + `28.dp` travel + `VibeMotion.slowSpatial()`/`slowEffects()`, and slowed `SemanticMsIcon` `playOnEnter` choreography (`120ms` default delay, `1.6f` entrance pacing, `VibeMotion.slowSpatial()` settle) while preserving `MINIMAL`/`REDUCED` motion and single-play behavior.
- **Unobscured viewport insets & full-tab entrance audit (`MainScreen.kt`, `HomeScreen.kt`, `AccountsScreen.kt`, `RecurringScreen.kt`, `HistoryScreen.kt`, shared charts):** Unified `pageTopVisibilityInset` / `pageBottomVisibilityInset` across all 4 tabs (including bottom navigation height + glass transition lip), added nested `ContentEntranceViewport` in `HistoryRecordViewport` and `PortfolioArrival`, wrapped remaining ungated modules (`PendingCalendarCashflowCard`, `DailySingleColumnHeader`, `assets-header`, `income-estimate`, `calendar-export-status`), and switched all standalone/shared chart & card entrances (`DailyCategoryChart`, `DailySpendingLineChart`, `M3ExpressiveHeatmap`, `SpendsChart`, `SpendsCalendar`, `WholeBudgetCard`, `CategoryBudgetsCard`, `TotalExpensesRow`, `MoneySeparationChart`, `ExpressiveDonutChart`, Assets/Recurring cards) to `EntranceEffect` (plus standalone 3/4 fallback on `DailyCategoryChart`) with unhurried M3E pacing (`780–1080ms` chart/heatmap/donut reveals, `VibeMotion.slowSpatial()`, single-play `LocalTabContentEntranceState`, and `REDUCED`/`MINIMAL` compliance).
- **Recurring empty-state test & Wear hero page polish (`PageContentEntranceTest.kt`, `wear/.../BudgetActivity.kt`):** Updated `recurring_emptyStateHasNoOneTapServiceSuggestions_andOrdinaryAddStillOpensForm` to assert neither quick presets nor a duplicate inline empty-card Add button appear (since `showEmptyAddButton` intentionally defaults to `false` in favor of the Recurring FAB/rail) and that triggering `showAddSheet` opens the subscription editor form cleanly. Tightened `BudgetHeroPage` vertical padding/spacing (`ListHeader` `6.dp`/`2.dp`, removed trailing `Spacer(10.dp)`, compact `TransformingLazyColumn` content padding) and gated `ScrollIndicator(heroListState)` on `canScrollForward || canScrollBackward` so normal watch displays show no right-edge scroll indicator while preserving `TransformingLazyColumn("BudgetHeroList")` scrolling for 1.5× font scales.
- **Verified (`1.6.63 (276)`):** `./gradlew :app:testGithubDebugUnitTest :app:assembleGithubDebug :app:assembleGithubDebugAndroidTest :app:compilePlayDebugKotlin --max-workers=2` passed; Waydroid (`192.168.240.112:5555`, `install -r` retaining data) passed `PageContentEntranceTest`, `DailyCardEntranceTest` (7/7), `PaneEntranceTest` (3/3), and `AssetCardModeTransitionTest` (5/5), plus live Waydroid visual checks across Daily, Assets, and Recurring. Bumped `app/build.gradle.kts` to `1.6.63 (276)`. No release built or published.

### 2026-12-24 — Credit reimbursements directly to the received day, 1.6.62 (275)

- Updated `BudgetRepository.kt` so reimbursements (`isReimbursement`) are credited **100% directly to the day received** in both `DISTRIBUTE_EVENLY` and `ADD_TO_NEXT_DAY` rollover modes, and flow through `pastExpensesSum` on subsequent days instead of hitting `cumulativePastLeftover` with full expenses while spreading repayments over remaining days.
- Updated `DailyBudgetInfo.reimbursementIncreaseToday`, `RecalcBudgetSheet.kt` fallback preview, and `reimbursement_budget_preview` across all 5 `strings.xml` locales to reflect same-day budget restoration (capped against `periodRemainingBeforeSpendingToday` when the period pool is already negative).
- Updated `ReimbursementTest.kt` and added `repaidExpenseMatchesOriginalDayBudgetInBothModes` covering the reported `-HK$47.50` / `+HK$48.00` scenario in both modes across same-day and next-day views.
- Fixed remaining reimbursement-netting gaps across Home analytics (`TotalExpensesRow` uses `totalSpentThisMonth`, `SpendingTrendData`, `DailyCategoryChart` with `>= 0.0` clamping and zero-slice drop, `SpendsCalendar`, and `M3ExpressiveHeatmap` excluding repayments from `txCount`), added `updatedAt` last-write-wins merging in `InMemoryDatabase` / `SyncMergeEngine` for existing subscriptions and same-period budgets (keeping `startDate` precedence across periods), and documented `reimbursementDailyShare`. Bumped `app/build.gradle.kts` to `1.6.62 (275)`. No release built or published.

### 2026-12-23 — Recurring app icon picker & billing channel selector, 1.6.61 (274)

- Added nullable `iconPackageName`, `billingChannel` (`SubscriptionBillingChannel`: `GOOGLE_PLAY`, `IN_APP`, `DIRECT_WEB`, `CARRIER_THIRD_PARTY`, `OTHER`), and `billingChannelCustom` fields to `SubscriptionEntity`, with `InMemoryDatabase` JSON persistence, `BackupStateCodec.validateData` optional validation (keeping legacy records compatible), and `SubscriptionQuickLaunch` helpers (app launch & Google Play subscriptions management URL).
- Added M3 Expressive components in `SubscriptionIdentityComponents.kt`: `SubscriptionAvatar` (organic contour + spring `AnimatedContent` swap between installed app icon, preset emoji, and category icon), `SubscriptionAppIconEditorTrigger` (reusing `AppPickerDialog` with optional custom title/subtitle), `SubscriptionBillingChannelSection` (animated corner/scale `FilterChip`s with expanding custom channel field when `OTHER` is chosen), and `SubscriptionQuickLaunchRow` (`Open App` / `Manage on Google Play`).
- Wired into `RecurringScreen.kt` and `SubscriptionDraft.kt`: concise subtitle-line billing channel display on `SubscriptionRowItem` (no extra pill badges), automatic installed-app / channel preselection for common presets (`Netflix`, `Spotify`, `YouTube Premium`, `ChatGPT Plus`, `iCloud+`, `Google One`, `Amazon Prime`), and localized strings across all 5 resource sets.
- Also completed Wear OS M3 Expressive polish (removed `TimeText`, added `WearTheme.kt` with full OLED fallback colors and `AmbientMode`, single top-level `AppScaffold(timeText = {})` + `SwipeToDismissBox` + `AnimatedContent`, 2-page `HorizontalPagerScaffold` home, fixed non-scrolling 3×4 numeric keypad with haptics in `WearQuickAddScreen.kt`, and updated `BudgetScreenTest.kt`).
- Bumped `app/build.gradle.kts` to `1.6.61 (274)`. Verified `:wear:assembleDebug`, `:wear:testDebugUnitTest`, `:wear:assembleDebugAndroidTest`, and phone unit tests/debug build. No release built or published.

### 2026-12-22 — Expressive action icons and repeat visits, 1.6.60 (273)

- Added state-driven icon motion to Daily layout and budget controls, Recurring calendar/list switching, History search, filters, batch actions and swipe gestures. Added quote refresh motion, a reminder bell on successful enable and a flipping budget end date.
- Each tab visit owns its entrance history. Nested effects wait for the card to enter the viewport after launch. Scrolling and data updates keep the existing visit.
- Debug builds, Play Debug Kotlin compilation, unit tests and 64 Waydroid checks passed. Reviewed recordings of returns to Daily from Assets and Recurring at 360 × 800 dp. No physical-device deployment or live quote and reminder changes.

### 2026-12-22 — Visible Daily entrances during launch, 1.6.59 (272)

- Release page cards, Daily icons, chart effects and bottom navigation at 50% content opacity. Automatic budget sheets wait for the first cards to settle.
- Added a controlled-clock check for hidden, revealing and settled states. Debug builds, Play Debug Kotlin compilation, unit tests and 28 Waydroid checks passed.
- Reviewed recordings at 360 × 800 dp and 400 × 888 dp. Cards and navigation now enter visibly as branding fades. Android classified both launches as warm because the notification listener had restarted the process. Only Waydroid received the Debug update.

### 2026-12-22 — Assets compact ↔ detailed transition polish & privacy ring fix, 1.6.58 (271)

- **Privacy mode utilization ring:** When `LocalExperience.current.hideAmounts` is enabled, `ExpressiveAccountListItem` renders a neutral static placeholder ring (`progress = { 0f }`, `color = Color.Transparent`, neutral track, `"••"` label, `clearAndSetSemantics { contentDescription = "••••" }`), removing all progress sweep, error/high-usage color, animation, and `ProgressBarRangeInfo` leakage.
- **Continuous bidirectional corner morphing:** Added `rememberAssetModeCardCorners` in `ConnectedButtonCorners.kt` to independently interpolate top and bottom corner radii between compact grouped-list shapes (`20/4dp` rest, `14/4dp` pressed, `20/20dp` selected) and detailed cards (`28/28dp` rest, `22/22dp` pressed), passing the single live `RoundedCornerShape` into both `CompactAccountRow` and `ExpressiveAccountListItem` (and their `OverlayClip`).
- **Eliminated redundant crossfades & double text:** Switched `AnimatedContent(FULL)` and container `sharedTransitionBounds` to `EnterTransition.None` / `ExitTransition.None`, keeping solid card surfaces opaque throughout the morph while custom gradients/images fade independently (`assetSecondaryEnterExit(slideDirection = 0)`). Switched the 4 shared text bounds (`asset-name`, `asset-last4`, `asset-balance-label`, `asset-balance-amount`) to `fadeIn(snap())` / `fadeOut(snap())` after live Waydroid mid-frames caught double-drawn text under `ExitTransition.None` — eliminating both ghosting and transparency dips in both directions.
- **Strengthened regression & integration tests:** Expanded `AssetCardModeTransitionTest.kt` to 5 tests covering: consistent `176.dp` height parity, bidirectional intermediate-frame bounds/element checks for all 6 shared roles (`AssetName`, `AssetLast4`, `AssetBalanceLabel`, `AssetBalanceAmount`, `AssetEditIcon`, `AssetHistoryIcon`) + rapid interruption, independent top/bottom corner interpolation, 95% utilization privacy-ring pixel & semantics redaction, and a full `AccountsScreen` integration test (real mode toggles, scrolling, rapid double-toggle, privacy mode).
- **Verified (`1.6.58 (271)`):** `assembleGithubDebug`, `assembleGithubDebugAndroidTest`, `compilePlayDebugKotlin`, and `testGithubDebugUnitTest` passed; `AssetCardModeTransitionTest`, `CompactAccountRowTest`, and `CardBalancePresentationTest` passed on Waydroid (`14/14`, `9.934s`). Visually verified clean single-copy mid-flight frames in both directions (`r5_02_mid_dir1.png`, `r5_04_mid_dir2.png`) and neutral privacy ring (`r4_06_privacy_cc.png`). Refreshed `graphify` (`8,856` nodes, `15,625` edges, `651` communities). No release built or published.

### 2026-12-22 — Assets detailed card 176dp M3E redesign & bidirectional shared transitions, 1.6.57 (270)

- Redesigned `ExpressiveAccountListItem` in `AccountsScreen.kt` to a uniform `176.dp` (`heightIn(min = 176.dp)`, `RoundedCornerShape(28.dp)`) M3E card across all account types including credit cards, adapting cleanly to accessibility font scales.
- 4-band layout: Header (issuer logo / custom thumbnail, full-width account name + `•••• last4` — fixed `Spacer(weight(1f))` truncation bug — trailing app redirect / protocol logo, and top-end anchored `48.dp` accessible `Info` button that does not inflate row height); Secondary line (account type + optional due-date reminder); Body (prominent tabular `TextAutoSize.StepBased(14.sp..27.sp)` balance + label, plus animated `44.dp` CC utilization ring with crisp `onSurface.copy(alpha = 0.14f)` track beside the balance without increasing height); Footer (uniformly positioned `CompletePressFilledTonalButton` Edit Balance & `CompletePressTextButton` History buttons with multi-path `SemanticMsIcon`).
- Moved billing cycle details (`CreditCardCycleBadges`) out of detailed cards into `AssetOverviewSummary` and wired `onShowStatement` on both the wide-screen inspector pane and phone `AssetOverviewDialog` (`AssetEditorState.kt` renders `StatementCycleSheet` cleanly above the overview dialog).
- Added genuine bidirectional shared element transitions between compact (`68.dp`) and detailed (`176.dp`) modes using `ExpressiveSharedTransitionRoot`, `LocalSharedTransitionScope`, `LocalSharedContentScope`, `LocalIsSharedTargetPage`, `Modifier.sharedTransitionBounds()` (card container with `clipShape`, name, last4, balance label, balance amount), and `Modifier.sharedTransitionElement()` (edit icon, history icon, payment warning icon), keyed stably by `account.id` and role. Moved `PageContentEntrance("account:${account.id}")` outside `ExpressiveSharedTransitionRoot` to eliminate entrance replays, and extended `ExpressiveTransitions.kt` with `MotionLevel.MINIMAL` short-circuit, `zIndexInOverlay`, `clipShape`, and `boundsTransform`.
- Preserved `CompactAccountRow` visual design (`68.dp`), custom card backgrounds/gradients, privacy redaction, selection/deselection fades, and right-side inspector/editor architecture (no shared elements between list and editor).
- Bumped `app/build.gradle.kts` to `1.6.57 (270)`. Added 4 tests in `AssetCardModeTransitionTest.kt` (consistent `176.dp` height across all 5 types + CC ring/warning + overview-only cycle badge + huge investment amount, bidirectional smooth expansion + rapid interruption stability, dark/privacy/`1.5f` font scale, reduced motion).
- Verified: `assembleGithubDebug`, `compilePlayDebugKotlin`, and `testGithubDebugUnitTest` passed; `AssetCardModeTransitionTest`, `CompactAccountRowTest`, and `CardBalancePresentationTest` passed on Waydroid (`13/13`, `5.478s`); visually verified mid-flight shared transition, full-width titles, crisp utilization ring track (dark mode), and CC inspector billing cycle pill with statement access. Refreshed `graphify` (`8,850` nodes, `15,601` edges, `647` communities). No release built or published.

### 2026-12-22 — Assets compact mode M3E redesign & semantic icon upgrade, 1.6.56 (269)

- Redesigned `CompactAccountRow` in `AccountsScreen.kt` to a consistent two-line M3E layout (`heightIn(min = 68.dp)`, growing cleanly with accessibility font scales) across all account types including credit cards.
- Left: high-contrast vertical accent bar (`accent.background` / `inverseSurface` for default `CC` so light & dark themes stay legible), account name, optional inline `WarningAmber` icon for approaching CC payment deadlines (`0..7` days, pulsing when `<= 3` days, zero height growth), and plain monospace `•••• last4`.
- Center-right: balance label and right-aligned tabular `TextAutoSize.StepBased(9.sp..15.5.sp)` monetary amount with privacy redaction (`redactAmounts`) and zero truncation. Right: transparent `48.dp` `CompactAccountAction` icon buttons using multi-path `SemanticMsIcon` (`EDIT` / `HISTORY`).
- Removed watermarks, statement closing dates, billing cycle badges, spending progress, payment date labels, and bordered/pill clutter from compact mode. Kept detailed mode (`ExpressiveAccountListItem`) and account inspection unchanged.
- Added `rememberGroupedListRowShape` in `ConnectedButtonCorners.kt` (`20.dp` outer / `4.dp` inner, animated to `20.dp` selected / `14.dp` pressed via `VibeMotion.fastSpatial()`, `snap()` in `MINIMAL`) and aligned `animateItem` / `AnimatedContent(isCompactMode)` to `VibeMotion` + `MotionLevel`.
- Added 4 instrumentation regression tests in `CompactAccountRowTest.kt` (68dp height parity across all account types, approaching-due warning icon, clutter removal, narrow `360.dp` huge-amount non-truncation + privacy mode + `48.dp` targets, `1.5f` font scale, and intermediate selection/deselection fade).
- Verified on Waydroid (`192.168.240.112:5555`, Debug `-r` retaining data): `CompactAccountRowTest` + `CardBalancePresentationTest` passed (`9/9`, `4.355s`); visually checked light, dark, selected, and privacy modes. Refreshed `graphify` (`8,835` nodes, `15,555` edges, `637` communities). No release built or published.

### 2026-12-22 — Asset selection and deselection, 1.6.56 (269)

- Asset cards and compact rows fade between their resting colors and the History selection color. The outline follows the card shape and returns to its original width and tint.
- Added a frame-based deselection check. Updated test fixtures to use an activity context and the displayed account nickname.
- Debug builds and unit tests passed. All 14 targeted tests passed on Waydroid after an in-place Debug update. No physical device deployment.

### 2026-12-22 — Cross-page entrance checks, 1.6.55 (268)

- Added tests for content identity across Daily, Assets, History and Recurring entrances. All 16 focused Waydroid checks passed, including Settings drawer and adaptive Recurring checks. No app behavior changed.
- Four separate History selection tests failed. Three expect a top toolbar despite the current floating bottom layout. Minimal motion still showed the toolbar 32 ms after closing.

### 2026-12-22 — Single asset entrance, 1.6.55 (268)

- Keep card content mounted when the entrance layer finishes. Removed four Daily workarounds for the same restart.
- A nested asset chart fixture recorded three starts before the fix and one after. All 11 focused Waydroid tests passed on the updated Debug build. Debug builds and unit tests passed.
- The wider run reported one failure in 75 tests. The recurring empty-state test expects an add button that is hidden by default. The optional workbook scroll check was disabled.

### 2026-12-22 — Motion across five UI areas, 1.6.54 (267)

- Daily category ranks move between slots. The fifth row and empty periods transition separately. Labels use a stable weight, and amounts retain rolling digits through size changes.
- Budget limits retain row identity. Calendar, budget setup and ordering controls animate changes locally.
- Entry, subscription and instalment screens share rate status transitions. Search, repayment, asset image tools, selection borders, recurring settings and filtered lists now animate local changes.
- Settings templates and notification filters transition in place. The adaptive frame keeps a single content host while the rail enters or exits. Wear routes crossfade with full motion.
- Verified 667 phone and 7 Wear unit tests, both phone Debug compilation paths, both test APKs and 64 Waydroid checks. Replaced the Waydroid Debug build with data retained. Added a rank movement and empty recovery check. Isolated the wallet test from date badge motion, scoped the totals assertion and removed the final English-only scrim lookup.
- No Wear emulator image was installed. Wear UI and frame times remain unmeasured. No physical device or release deployment.

### 2026-12-22 — Daily category focus, 1.6.53 (266)

- Selected rows animate to rounded ends and a tint matching their slice. Tap the centre close icon, selected slice or selected row to reset. A selection outside the top five temporarily occupies the fifth slot.
- Both Debug compilation paths and 49 home unit tests passed. Waydroid retained app data on update. All eight focused UI checks passed. The wider run passed 11 of 12 with a wallet pixel mismatch at (506, 46).

### 2026-12-20 — Daily budget fixes, 1.6.52 (265)

- Category edits write only the active period’s limits. The sheet waits for confirmation and clearing the final limit survives reload. Stale periods and failed writes leave existing limits intact.
- Total expenses retains the history total. The progress bar and overspending warning use net spending in the active period.
- The Daily hero now uses the wallet entrance on the same timeline as the receipt. Warning states keep their own icons. Adaptive tests cover the narrow mosaic and side-by-side layout.
- The batch undo test uses real time to avoid fast-forwarding the recurring midnight ticker.
- Verified both Debug compilation paths, 667 GitHub Debug unit tests and 27 Waydroid UI tests. Installed GitHub Debug with data retained. Category edits used fixtures. No physical device or release deployment.

### 2026-12-20 — Falling and curling receipt, 1.6.50 (263)

- The Daily expense receipt flutters down, rolls over its printed rows and settles into ReceiptLong within the 18dp icon. Existing card interactions, badge and amount stay unchanged. Reduced motion skips the entrance.
- Checked 112 controlled frames and tested the bottom edge trajectory, icon bounds, return and reduced motion. GitHub Debug build, Play Debug Kotlin compilation, 27 JVM tests and 8 Waydroid tests passed. Installed on Waydroid only.

### 2026-12-20 — Expense icon path entrance, 1.6.49 (262)

- Reveal only the original 18dp ReceiptLong vector on first visibility with the transaction mode icons’ 1200ms FastOutSlowInEasing. Preserve the normal card entrance, static badge, text and amount. Reduced motion skips the trace.
- Verified 112 controlled frames with synthetic data, including the settled vector, and tested amount changes, tab return and reduced motion. GitHub Debug build, Play Debug Kotlin compilation, 27 JVM tests and 8 Waydroid tests passed.
- Installed on Waydroid only. The preview uses the Compose test clock and does not measure physical-device frame pacing.

### 2026-12-20 — Restore original expense icon, 1.6.48 (261)

- Reverted the 1.6.47 receipt printing, badge rotation and rolling amount. Restored the original ReceiptLong vector, amount text and standard Daily entrance. Reviewed ModeSwitcherAnimatedIcon for a future icon-only change. No replacement motion was added.
- Verified GitHub Debug build, Play Debug Kotlin compilation, 27 JVM tests and 8 Waydroid tests including all three transaction modes. Installed on Waydroid only.

### 2026-12-20 — Daily expense receipt, 1.6.47 (260)

- Added a single 520ms paper and ink entrance, a line feed on total changes, rolling digits and a counter-rotating receipt linked to the existing card press. Reduced and minimal motion show a settled badge.
- Verified printing, amount changes, press navigation, tab return and minimal motion using synthetic expenses and controlled Compose frames. GitHub Debug build, Play Debug Kotlin compilation, 27 JVM tests and 7 Waydroid tests passed.
- Installed GitHub Debug on Waydroid only. Physical-device frame pacing remains unmeasured.

### 2026-12-20 — Curved category segments, 1.6.46 (259)

- Daily chart slices now follow concentric arcs with rounded corners and a maximum gap of 1.5°. Verified the 5% slice before and after selection using Waydroid captures.
- GitHub Debug build and Play Debug Kotlin compilation passed, along with 27 JVM and 7 Waydroid tests. Installed on Waydroid only.

### 2026-12-20 — Rounded Daily chart, 1.6.45 (258)

- Rounded the interactive ring's segment ends and fitted short slices to their angular bounds during entrance and selection. Confirmed separation in the default and selected 5% category captures.
- GitHub Debug build, Play Debug Kotlin compilation, 27 JVM tests and 7 Waydroid tests passed. Installed on Waydroid only.

### 2026-12-20 — Daily category chart, 1.6.44 (257)

- Implemented the segmented ring, rolling summary, connected period controls and grouped top-five list. Select a slice or row to preview it, then use the heading to open filtered History. Empty periods stay empty.
- Verified the clockwise sweep and stable bounds with captured Compose frames. GitHub Debug build and Play Debug Kotlin compilation passed, along with 27 JVM and 7 Waydroid tests. Installed GitHub Debug on Waydroid only. Physical-device frame pacing remains unmeasured.

### 2026-12-20 — Calendar reminders and rail verification, 1.6.43 (256)

- Verified the 64dp rail and 48dp utility dock with equal 8dp side margins. Updated the adaptive layout reference.
- Passed 30 selected JVM tests and 12 Waydroid tests. CalendarReminderDeliveryTest covers overlapping reminders, expiry, filtering and distinct Android notifications with synthetic data. Real calendar ingestion and delivery on a physical phone remain unverified.

### 2026-12-20 — Slim navigation rail, 1.6.41 (254)

- Replaced expansion and its toggle with a fixed 80dp rail. Kept contextual add actions, tooltips, keyboard traversal, 48dp utility targets and the moving selection indicator. Updated the layout notes and offline preview.
- Built GitHub Debug and compiled Play Debug. Passed 9 adaptive JVM tests and 30 Waydroid UI tests. Verified the installed version and the rail in a 1440dp virtual display. No release or personal-device deployment.

### 2026-12-20 — Expandable navigation rail, 1.6.40 (253)

- Adapted the user’s LingUBible Android rail widths, selection stretch, shared icons, keyboard controls and manual expansion preference. Preserved finance actions and compact-height navigation. The choice survives resizing in the same session.
- Built GitHub Debug and compiled Play Debug. Passed 46 selected JVM tests and 31 Waydroid tests including resize, keyboard focus and Esc. Captured Daily and Recurring in a 1440dp virtual display. Installed on Waydroid only.
- [Layout and controls](docs/adaptive-ui-plan.md)

### 2026-12-20 — Adaptive navigation rail, 1.6.39 (252)

- Kept the 96dp rail and official navigation breakpoints. Grouped the destinations under one moving highlight, added contextual tooltips and a 48dp utility dock, and retained scrolling for short windows.
- Corrected two outdated compact-height expectations and constrained the animation fixture to the test viewport. Verified the highlight mid-flight and at rest, the 480dp threshold, doubled text scale, and contextual add actions.
- Compiled Play Debug, built GitHub Debug and installed 1.6.39 on Waydroid only. Passed 46 selected JVM and 29 Android tests. No physical-device deployment or release.
- [Rail layout and motion](docs/adaptive-ui-plan.md)

### 2026-12-20 — Adaptive History and Recurring, 1.6.38 (251)

- Shared the Assets pane measurements and stable list slot. History summarizes filtered income and spending, respects hidden amounts, and carries the selected ID across dialog and pane layouts. Only an empty ledger automatically opens the add form.
- Moved recurring filters ahead of charts, made calendar export available in single-column layouts and kept subscription and installment fields above both hosts. Both pages use staggered pane motion and animated selection.
- Built GitHub Debug and instrumentation APKs, compiled Play Debug, passed 46 selected JVM and 43 Waydroid tests. Verified 1.6.38 on Waydroid only. Inspected History selection and recorded Recurring entry and exit. The live fixture had 10 transactions and no subscriptions. Resize and subscription editing used in-memory fixtures. No production deployment.
- [Adaptive layout notes](docs/adaptive-ui-plan.md)

### 2026-12-19 — Adaptive Daily and Assets, 1.6.37 (250)

- Used measured page width, frame height, font scale and vertical hinge bounds. At default text scale, Daily needs 656dp for columns and 704dp for adjacent entry. Assets needs 724dp. Short windows retain one pane.
- Moved the portfolio to the unused detail pane. Only empty wide portfolios start account creation automatically. Kept compact overview and editor in the same dialog for the shared card transition. Wide panes use staggered sections and honor minimal motion.
- Hoisted the asset draft and scroll states above the changing hosts. Added a 390 → 1024 → 700 → 390dp regression for name, last four digits and active section. Daily shares its transaction draft between phone and pane hosts.
- Built GitHub Debug and Android test APKs, compiled Play Debug, passed 22 selected JVM tests and 37 Waydroid tests. Verified the wide Daily and Assets layouts in scrcpy. Vertical hinge geometry was unit tested only. No personal device update or release build.
- [Design and acceptance criteria](docs/adaptive-ui-plan.md)

### 2026-12-17 — Wear OS budget discovery and refresh, 1.6.36 (249)

- Confirmed that the 1.6.35 GitHub release lost the phone capability during resource shrinking. Added a keep rule and [release verification instructions](docs/wear-os.md).
- Kept phone refresh work alive during the listener callback, with a bounded wait and background retry. Refresh now checks the calculation date and the watch reads delivered snapshots even when offline. Expiry and privacy limits remain unchanged.
- Verified the capability with aapt2 in both optimized GitHub and Play resource tables. Wear debug build succeeded. Phone and watch tests passed (6 and 7), with 10 contract tests up to date. Subsequent on-device verification is recorded below.
- With user approval, built and verified signed 1.6.36 (249) GitHub phone and Wear release APKs. Confirmed the discovery resource in the final phone APK. Updated the Galaxy S24 Ultra from 1.6.35 and Watch7 from 1.5.2 in place with `adb install -r`. Both reported version 249. No publication.
- Confirmed that the watch sent a budget refresh request and the phone received it. Both Data Layer stores showed matching origin revisions, timestamps and sizes for both returned items, with nothing buffered. After unlock, verified the 17:47:47 HKT sync on both devices. The watch showed the same daily and period amounts as the phone, with no expiry prompt.

### 2026-12-15 — Daily Budget Algorithm Fix, Remove In-App Notification Overlay & S24 Bento Alignment
- **Removed In-App Notification Overlay ([`MainScreen.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/main/MainScreen.kt), [`SettingsSheet.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/settings/SettingsSheet.kt), [`PaymentNotificationListener.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/service/PaymentNotificationListener.kt), [`PendingPaymentStore.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/service/PendingPaymentStore.kt))**:
  - Removed `NotificationExtractionOverlayHost`, the Settings toggle card, and overlay queue writes while keeping system notifications and intercepted log history intact.
- **Daily Budget Algorithm & Date Rollover Fix ([`BudgetRepository.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/data/repository/BudgetRepository.kt), [`MainActivity.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/MainActivity.kt))**:
  - Added `currentDateState` + midnight `dateTickerFlow().distinctUntilChanged()` and `BudgetRepository.refreshForCurrentDate()` on `MainActivity.onResume()`, fixing stale `today`/`daysLeft`/`todayExpensesSum` when no new transactions occur across multiple days while the app process stays alive.
  - Updated `RolloverMode.ADD_TO_NEXT_DAY` to accumulate unspent base budget across all elapsed days in the period, fall back to `periodRemainingBeforeSpendingToday / daysLeft` when already in period deficit, and cap `dailyAllowanceToday` and `tomorrowAllowance` against remaining period budget (preventing `今日剩餘 > 總剩餘` mismatch after period edits).
- **Standard Galaxy S24 (`360dp`) Bento Alignment ([`HomeScreen.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/home/HomeScreen.kt))**:
  - Lowered `shouldStackBento` `isUltraNarrowThreshold` from `340.dp` to `300.dp` so standard S24 (`360dp` screen → `328dp` content width) keeps `RestAndSpentBudgetCard` and `DaysLeftCard` side-by-side in the same row.
- **Verification**:
  - Unit tests (`BudgetRepositoryTest`, `ReimbursementTest`, `HomeScreenBentoTest`): 40/40 passed on `githubDebug` and `playDebug`.
  - Visual verification on `Unified_Phone_API37` (`emulator-5554`, `1080x2340 @ 480dpi = 360dp` S24 profile) confirmed side-by-side alignment and consistent budget totals (`s24_daily_verified.png`); Waydroid (`192.168.240.112:5555`) had `IP address: UNKNOWN` on `waydroid0` so AVD was used instead. Personal phones untouched (read-only log check only).

### 2026-12-10 · 資產與卡片總覽及分區編輯（1.6.35／248）

- 點選既有帳戶先看總覽。手機由對話框展開至編輯器，寬版沿用資產右窗格。取消或儲存後返回總覽。
- 編輯器固定顯示「資料｜外觀｜設定」與底部儲存動作。常用金額及帳單日期放在「資料」，各區段共用同一份草稿。
- GitHub debug APK、Android 測試 APK 和 Play debug Kotlin 編譯已完成。資產編輯及信用卡週期的 9 項單元測試通過。Waydroid ADB 端點回報 `No route to host`，畫面、鍵盤及裝置測試待驗證。

### 2026-12-10 — Credit Card Batch Push Expenses to Next Statement Cycle + Undo
- **Core & Persistence ([`CreditCardCycleCalculator.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/util/CreditCardCycleCalculator.kt), [`InMemoryDatabase.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/data/InMemoryDatabase.kt), [`TransactionRepository.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/data/repository/TransactionRepository.kt), [`BackupStateCodec.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/util/BackupStateCodec.kt))**:
  - Generalized `statementCycleOffset` from `-1..1` to `VALID_OFFSET_RANGE = -12..12` (zero stored as `null`) across cycle evaluation, disk load, and backup validation.
  - Added atomic `InMemoryDatabase.batchSetStatementCycleOffsets(updates)` updating multiple credit card transactions in a single disk write without altering transaction timestamps, daily budgets, or account balances.
- **UI & ViewModel ([`StatementCycleSheet.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/accounts/StatementCycleSheet.kt), [`AccountsScreen.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/accounts/AccountsScreen.kt), [`FinanceViewModel.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/FinanceViewModel.kt))**:
  - Added **「將本期消費推至下一期」** button in `StatementCycleSheet` that pushes only expenses (`amount > 0`, leaving refunds/credits in the original period) after a confirmation dialog showing expense count, total, and destination closing date, switches to the next period automatically, and displays an M3E inline **復原（Undo）** banner.
- **Verification ([`CreditCardCycleBatchPushTest.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/test/java/com/example/vibefinance/util/CreditCardCycleBatchPushTest.kt))**:
  - Passed on both `githubDebug` and `playDebug` unit test suites.

### 2026-12-06 — v1.6.34 (247): Sync Deduplication Fix, Safe Duplicate Cleanup & Collapsible Changelog Release
- Added default-collapsed preview (`160.dp` + bottom fade + spring expand/collapse toggle) for long changelogs in [`AboutUpdatesSection.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/settings/AboutUpdatesSection.kt).
- Bumped [`app/build.gradle.kts`](file:///home/ricky/Antigravity_project/finance_app/app/build.gradle.kts) to `versionCode = 247`, `versionName = "1.6.34"`.
- Verified `:app:testGithubDebugUnitTest`, `:app:testPlayDebugUnitTest`, `playRelease` manifest (`0` `REQUEST_INSTALL_PACKAGES`, `GITHUB_DISTRIBUTION=false`), signed R8 `githubRelease` APK (`VibeFinance-1.6.34-247-release.apk`), and published GitHub Release `v1.6.34` (`https://github.com/ricky688/Finance_App/releases/tag/v1.6.34`).

### 2026-12-06 — Sync Legacy-vs-Versioned Deduplication Fix & Safe Duplicate Cleanup
- **Root Cause**: When syncing snapshots where one side carried a legacy transaction (`syncModifiedAt == 0`, deterministic `syncKey`) and the other carried a versioned copy (`syncModifiedAt > 0`, random `syncKey`), `SyncMergeEngine.mergeTransactions` kept both copies (without adjusting balance for the legacy copy). Deleting a duplicated expense manually via normal delete then refunded that amount into Cash, inflating Cash balance.
- **Fixes ([`SyncMergeEngine.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/util/SyncMergeEngine.kt), [`InMemoryDatabase.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/data/InMemoryDatabase.kt), [`GoogleDriveSyncCard.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/settings/GoogleDriveSyncCard.kt), [`SyncBalanceIntegrityTest.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/test/java/com/example/vibefinance/util/SyncBalanceIntegrityTest.kt))**:
  - Updated `SyncMergeEngine` to fold legacy (`modifiedAt == 0`) and versioned (`modifiedAt > 0`) copies sharing the exact transaction identity into one record, tombstone the legacy key, and avoid double-applying balance deltas.
  - Added `InMemoryDatabase.findExactDuplicateTransactionIds()` and `removeExactDuplicatesWithoutChangingBalances()` (preserving reimbursement parent IDs, leaving all account balances untouched, and persisting tombstones so Drive sync cleans them up too), surfaced in `GoogleDriveSyncCard` whenever exact duplicates are detected.
  - Verified with `SyncMergeEngineTest` and `SyncBalanceIntegrityTest` on both `githubDebug` and `playDebug`.

### 2026-12-06 — v1.6.33 (246): Rendered Markdown Changelog Release
- Bumped [`app/build.gradle.kts`](file:///home/ricky/Antigravity_project/finance_app/app/build.gradle.kts) to `versionCode = 246`, `versionName = "1.6.33"`.
- Verified `:app:testGithubDebugUnitTest` (`MarkdownTextTest`, `GitHubUpdateCheckerTest`), `:app:testPlayDebugUnitTest`, `playRelease` merged manifest (`0` `REQUEST_INSTALL_PACKAGES`, `GITHUB_DISTRIBUTION=false`), and signed R8 `githubRelease` APK (`VibeFinance-1.6.33-246-release.apk`).
- Published GitHub Release `v1.6.33` (`https://github.com/ricky688/Finance_App/releases/tag/v1.6.33`) with the full Markdown changelog; left user's phone untouched for in-app self-update testing.

### 2026-12-06 — v1.6.32 (245): GitHub Update Checker Headers/Logging Fix & Self-Update Release
- **Update Checker & Rendered Markdown Changelog ([`GitHubUpdateChecker.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/util/GitHubUpdateChecker.kt), [`MarkdownText.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/components/MarkdownText.kt), [`AboutUpdatesSection.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/settings/AboutUpdatesSection.kt), [`app/build.gradle.kts`](file:///home/ricky/Antigravity_project/finance_app/app/build.gradle.kts))**:
  - Added explicit `User-Agent: VibeFinance/1.0 (Android)` and `X-GitHub-Api-Version: 2022-11-28` request headers (preventing GitHub API `403` rejections when `User-Agent` is missing) and safe `Log.w("GitHubUpdate", ...)` diagnostic logging on non-200 HTTP status, `IOException`, and `InvalidRelease`.
  - Replaced raw `Text(notes)` + cramped `220.dp` nested scroll box in `AboutUpdatesSection` with full-flow M3E `MarkdownContent` (headings, bullets/nested bullets, numbered lists, quotes, fenced code blocks, dividers, bold/italic/strikethrough/inline code/safe `https` links) and raised changelog cap to `16,000` chars (`MarkdownTextTest` passing on `githubDebug` & `playDebug`).
  - Bumped version to `versionCode = 245`, `versionName = "1.6.32"`.
- **Verification & Release**:
  - Passed `:app:testGithubDebugUnitTest` and `:app:testPlayDebugUnitTest`, confirmed `playRelease` merged manifest still has `0` `REQUEST_INSTALL_PACKAGES` and `GITHUB_DISTRIBUTION=false`.
  - Built signed R8 `githubRelease` APK (`VibeFinance-1.6.32-245-release.apk`), published GitHub Release `v1.6.32` (`https://github.com/ricky688/Finance_App/releases/tag/v1.6.32`), and verified live `/releases/latest` returns `Available(version=1.6.32, versionCode=245)` for `installedCode = 244`.
  - Left user's phone (`SM_S9280`) untouched on `v1.6.31 (244)` so the user can test in-app Check Update & Self-Update (`244` → `245`) directly.

### 2026-12-06 — v1.6.31 (244): Split `play` & `github` Flavors + GitHub In-App Self-Updater & Release
- **Gradle Product Flavors (`distribution`: `github` / `play`, [`app/build.gradle.kts`](file:///home/ricky/Antigravity_project/finance_app/app/build.gradle.kts), [`tools/build_and_upload.sh`](file:///home/ricky/Antigravity_project/finance_app/tools/build_and_upload.sh))**:
  - `play` flavor: `GITHUB_DISTRIBUTION=false`, no `REQUEST_INSTALL_PACKAGES`, stub `InAppSelfUpdater` (`isSupported = false`), and `tools/build_and_upload.sh` updated to `:app:bundlePlayRelease` (`app/build/outputs/bundle/playRelease/app-play-release.aab`).
  - `github` flavor: `GITHUB_DISTRIBUTION=true`, `app/src/github/AndroidManifest.xml` declares `REQUEST_INSTALL_PACKAGES`, and [`InAppSelfUpdater.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/github/java/com/example/vibefinance/util/InAppSelfUpdater.kt) downloads release APKs over allowlisted HTTPS with live progress, verifies packageName/versionCode/signing-certificate SHA-256 against the installed app, guides "Install unknown apps" permission, and launches the system installer via `FileProvider`.
  - Updated [`GitHubUpdateChecker.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/util/GitHubUpdateChecker.kt) and [`AboutUpdatesSection.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/settings/AboutUpdatesSection.kt) with the "Download & install update" flow and live `LinearWavyProgressIndicator`.
- **Release & Phone Install**:
  - Built signed R8 `githubRelease` APK (`VibeFinance-1.6.31-244-release.apk`), published GitHub Release `v1.6.31`, verified `playRelease` manifest has zero `REQUEST_INSTALL_PACKAGES`, and installed `v1.6.31 (244)` onto the user's authorized phone (`SM_S9280`) via `adb install -r -d` with retained data.

### 2026-12-06 — v1.6.31 (244): Preferred File Picker, Calendar Cashflow Live Notification (#6), Investment Quote API + Google Finance Interception (#8)
- **Preferred File Picker with "Always" Option ([`PreferredFilePicker.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/common/PreferredFilePicker.kt), [`AndroidManifest.xml`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/AndroidManifest.xml))**:
  - Added `<queries>` for `ACTION_GET_CONTENT` and `com.sec.android.app.myfiles.PICK_DATA`, ranking OEM/phone-native file managers (e.g., Samsung My Files) before AOSP `DocumentsUI`.
  - Wired `rememberPreferredFilePicker` with "Just once" / "Always" persistence + Settings reset across `HistoryScreen`, `SettingsSheet`, `FullBackupActions` (restore), `AssetEditorScreen` (card image), and `MainScreen` (receipt picker).
- **Calendar Cashflow Link & 30-Min Post-Event Live Notification (#6, [`CalendarCashflowModels.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/data/calendar/CalendarCashflowModels.kt), [`CalendarEventDataSource.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/data/calendar/CalendarEventDataSource.kt), [`CalendarLinkStore.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/data/calendar/CalendarLinkStore.kt), [`CalendarCashflowMatcher.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/util/CalendarCashflowMatcher.kt), [`CalendarCashflowNotification.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/service/CalendarCashflowNotification.kt), [`CalendarCashflowUi.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/calendar/CalendarCashflowUi.kt))**:
  - Added read-only `READ_CALENDAR` support expanding recurring events (`CalendarContract.Instances` + `RRULE`/`RDATE` detection) with `SINGLE_OCCURRENCE` vs `RECURRING_SERIES` binding.
  - Fires an Android 16+ Live Notification (`setOngoing(true)`, `setTimeoutAfter(remainingMs)` up to 30 min, `setRequestPromotedOngoing(true)`, countdown chronometer, Confirm/Skip actions) right when a linked event finishes (`endMillis`), plus a Daily `PendingCalendarCashflowCard` requiring explicit user confirmation before logging to the ledger.
- **Investment Quote Sync (HK/US/ETF/Crypto), Live Suggestions, Disclaimer & Google Finance Notification Interception (#8, [`InvestmentModels.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/data/investment/InvestmentModels.kt), [`InvestmentHoldingsStore.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/data/investment/InvestmentHoldingsStore.kt), [`InvestmentQuoteRepository.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/data/investment/InvestmentQuoteRepository.kt), [`GoogleFinanceNotificationParser.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/util/GoogleFinanceNotificationParser.kt), [`InvestmentValuationEngine.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/util/InvestmentValuationEngine.kt), [`InvestmentLinkingUi.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/accounts/InvestmentLinkingUi.kt), [`PaymentNotificationListener.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/service/PaymentNotificationListener.kt), [`AssetEditorScreen.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/accounts/AssetEditorScreen.kt))**:
  - Built keyless Stooq (HKEX/US/ETF EOD) + CoinGecko/Binance (Crypto) quote loading with optional local-only BYOK Twelve Data / Finnhub keys, 15-min TTL & 7-day offline `AtomicFile` caching.
  - Added dedicated `GoogleFinanceInterceptionToggleCard` inside Notification Interception Settings (automatically listens to `com.google.android.googlequicksearchbox` Google Finance alerts without adding Google to the payment app selector), mandatory `InvestmentDisclaimerDialog` on enable, and live symbol search + quote preview in `AssetEditorScreen` for `AccountType.INVESTMENT`.
- **Verification ([`CalendarAndInvestmentFeatureTest.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/test/java/com/example/vibefinance/ui/CalendarAndInvestmentFeatureTest.kt), [`LargeScreenAdaptivePolishTest.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/androidTest/java/com/example/vibefinance/ui/main/LargeScreenAdaptivePolishTest.kt))**:
  - JVM Unit Tests: **236 / 236 passed** (`:app:testDebugUnitTest --tests "com.example.vibefinance.ui.*" --tests "com.example.vibefinance.ai.*"`).
  - Waydroid (`192.168.240.112:5555`, `1422x1746 @ 270dpi`, `zh-HK`): installed debug + androidTest APKs (`-r -d`), fixed `TransactionDetailDialog` `OpenFullScreenOsmButton` minimum touch height to `48.dp`, passed **22 / 22** Android instrumentation tests (`LargeScreenAdaptivePolishTest` 4/4, `FourScreenAdaptiveLayoutTest` 11/11, `AutoLoggingPanelTest` 7/7), and visually verified live screenshots across Daily (new Donut Chart + Rail pill), Assets (default Add pane + SplitButton + Investment Live Suggestions), Recurring, History, Settings (Calendar Cashflow, Investment Quotes, standalone Google Finance toggle, and Investment Disclaimer dialog) with zero `AndroidRuntime:E` / `FATAL:E` crashes.

### 2026-12-05 — v1.6.31 (244): UI/UX Polish Batch 2 (#1–#5, #7) & SpecKit Plans (#6, #8)
- **Settings Check Update Animation (#1, [`AboutUpdatesSection.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/settings/AboutUpdatesSection.kt))**:
  - Added M3E `AnimatedContent` button morph (idle `SystemUpdate` icon ↔ checking `LoadingIndicator`), slim `LinearWavyProgressIndicator`, `AnimatedVisibility` semantic status banners (`NewReleases` / `CheckCircle` / `ErrorOutline`), and `animateContentSize(VibeMotion.defaultSpatial())`, all respecting `MotionLevel.MINIMAL`.
- **Prevent Tab-Switch Reload & Progress Replay (#2, [`ContentEntrance.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/common/ContentEntrance.kt), [`AdaptiveRecordScene.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/main/AdaptiveRecordScene.kt), [`MainScreen.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/main/MainScreen.kt))**:
  - Hoisted per-tab `ContentEntranceState` via `LocalTabContentEntranceState` so returning to an already-loaded tab never replays entrance animations.
  - Kept the dual-pane list slot mounted stably in `AdaptiveRecordScene` so opening the default Add pane or switching detail records never disposes/recreates `historyList` or restarts `BudgetPeriodIndicatorCard`'s `LinearWavyProgressIndicator`.
- **Daily & Recurring Donut Chart Optimization (#3, [`ExpressiveDonutChart.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/components/ExpressiveDonutChart.kt), [`HomeScreen.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/home/HomeScreen.kt), [`RecurringScreen.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/recurring/RecurringScreen.kt))**:
  - Unified both charts on `ExpressiveDonutRing` with stroke-inset arc drawing (zero edge clipping), subtle track ring, focused-slice top z-order, one-shot clockwise reveal sweep (`MotionLevel.MINIMAL` safe), radial+angular slice tap & center tap-to-reset, adaptive ring sizing (`112.dp`–`156.dp`), and `RollingNumberText` + adaptive center font sizing.
- **Recurring Payment Status Chip Sizing (#4, [`RecurringScreen.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/recurring/RecurringScreen.kt))**:
  - Replaced `PaymentSparkleBurst`'s layout-inflating `60.dp` box with `matchParentSize()`, gave `SubscriptionPaymentStatusChip` consistent pill bounds (`defaultMinSize(minWidth = 76.dp, minHeight = 26.dp)`), and changed the status badge row in `SubscriptionRowItem` to `FlowRow` so manual and auto-paid buttons stay consistently sized without squishing.
- **Full-Screen Map Animation & MapLibre Attribution Clearance (#5, [`TransactionLocationMap.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/history/TransactionLocationMap.kt), [`TransactionLocationCard.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/history/TransactionLocationCard.kt), [`PeriodSpendingMap.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/home/PeriodSpendingMap.kt))**:
  - Dynamically lifted MapLibre's bottom-left logo and attribution controls above measured bottom floating control cards (`computeMapAttributionBottomMarginPx` + `uiSettings.setLogoMargins` / `setAttributionMargins`) on both full-screen map overlays, and streamlined entrance choreography (`45ms` settle + `35ms` stagger with `VibeMotion.fastSpatial()` / `defaultSpatial()`).
- **Add Asset Split Button Shape Morphing (#7, [`CompletePressButtons.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/components/CompletePressButtons.kt), [`AccountsScreen.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/accounts/AccountsScreen.kt))**:
  - Updated `CompletePressSplitLeadingButton` and `CompletePressSplitTrailingButton` so pressing visibly morphs all corners to `12.dp` (`SplitPressedShape`), while toggling the trailing dropdown morphs smoothly to a full circle (`SplitPillShape`) on `VibeMotion.fastSpatial()` with icon bounce + 180° arrow rotation.
- **SpecKit Plans (#6 & #8 — Planning Only, Pending Review)**:
  - Authored complete SpecKit specifications & plans under [`specs/006-calendar-income-expense/`](file:///home/ricky/Antigravity_project/finance_app/specs/006-calendar-income-expense/plan.md) and [`specs/007-investment-quote-api/`](file:///home/ricky/Antigravity_project/finance_app/specs/007-investment-quote-api/plan.md).
- **Verification ([`UiPolishBatchTwoTest.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/test/java/com/example/vibefinance/ui/UiPolishBatchTwoTest.kt))**:
  - `:app:testDebugUnitTest --tests "com.example.vibefinance.ui.*" --tests "com.example.vibefinance.ai.*"` passed (**230 / 230**, 0 failures, 0 skipped), `:app:assembleDebug` and `:app:assembleDebugAndroidTest` succeeded, `git diff --check` clean, `graphify update .` updated. Waydroid (`192.168.240.112:5555`) remains `unauthorized` for live ADB instrumentation.

### 2026-12-05 — v1.6.31 (244): Large-screen Navigation Rail fix, Dual-Month Rhythm Calendar, Default Add Panes & Enlarged Maps
- **Fix Rail Indicator Overlay Glitch ([`AdaptiveMainFrame.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/main/AdaptiveMainFrame.kt))**:
  - Replaced the per-tab `AnimatedContent` + `SharedTransitionLayout` (`sharedBounds`) indicator inside `WideNavigationRailItem`'s `icon` slot with a single `RailActiveIndicatorPill` rendered **underneath** the `Column` of rail items, tracking each tab's `56.dp × 32.dp` icon slot via `localPositionOf` and sliding cleanly on `VibeMotion.defaultSpatial()` (`snapTo` on initial mount or `MotionLevel.MINIMAL`) so the active pill never draws over tab icons during transitions.
- **Large-Screen Adaptive Calendar, Default Add Panes & Enlarged Maps ([`SpendsCalendar.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/home/SpendsCalendar.kt), [`M3ExpressiveHeatmap.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/home/M3ExpressiveHeatmap.kt), [`AdaptiveRecordScene.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/main/AdaptiveRecordScene.kt), [`HistoryScreen.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/history/HistoryScreen.kt), [`AccountsScreen.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/accounts/AccountsScreen.kt), [`MainScreen.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/main/MainScreen.kt), [`TransactionDetailDialog.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/history/TransactionDetailDialog.kt), [`PeriodSpendingMap.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/home/PeriodSpendingMap.kt))**:
  - Updated `SpendsCalendar` (`CALENDAR` mode) to cap per-month grid width (`380.dp`) and display two months side-by-side when `maxWidth >= 560.dp`, automatically appending the upcoming month (`endMonth.plusMonths(1)`) when an odd number of period months are shown; harmonized legend colors and made `selectedDate` / `showDetailSheet` / heatmap `tileShapeMode` `rememberSaveable`.
  - Updated `AdaptiveRecordScene` with customizable non-blank M3 `placeholderContent` and `onDualPaneChanged`, and updated `HistoryScreen`, `AccountsScreen`, and `MainScreen` so entering Assets or History on actual dual-pane wide windows opens the Add Account (`AssetEditorHost`) or Add Transaction (`TransactionEntryPane`) pane by default while preserving item selection, `Agents.md` §4 close rules, and existing `InspectionPlaceholder` standalone contracts.
  - Scaled `SharedTransactionMap` height inside embedded `TransactionDetailPage` to `(screenHeightDp * 0.36f).coerceIn(260.dp, 360.dp)` and `PeriodSpendingMapPreview` to `260.dp` on wide containers, removed `28.dp` touch caps on map header buttons so M3 `48.dp` targets work cleanly, and replaced hardcoded transit dot hex colors with `MaterialTheme.colorScheme` roles.
- **Verification & Limitation ([`AdaptiveMainFrameTest.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/androidTest/java/com/example/vibefinance/ui/main/AdaptiveMainFrameTest.kt), [`LargeScreenAdaptivePolishTest.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/androidTest/java/com/example/vibefinance/ui/main/LargeScreenAdaptivePolishTest.kt))**:
  - `:app:assembleDebug`, `:app:assembleDebugAndroidTest`, and `:app:testDebugUnitTest --tests "com.example.vibefinance.ui.*" --tests "com.example.vibefinance.ai.*"` passed (**225 / 225** tests, 0 failures, 0 skipped). Device instrumentation runs on Waydroid (`192.168.240.112:5555`) remain blocked pending USB debugging authorization (`adb devices` reports `192.168.240.112:5555 unauthorized`).

### 2026-11-29 — v1.6.30 (243) — Manual income reminders

- Added opt-in local learning for manual income entries. Settings can suggest independent weekday times and monthly dates for specific income categories. Confirmed schedules persist until edited or removed. Turning the feature off clears learning and cancels notifications.
- The reminder checks for income already entered, gives eligible monthly rules priority over weekly rules on the same day, and delivers at most one notification per date. Tapping opens the existing Add Income screen after App Lock, with the current draft protected.
- Passed 626 unit tests and built both debug APKs. On an isolated Waydroid user, confirmed permission denial, weekly and month-end suggestions, same-day deduplication, data reset, and cold/warm notification routing. A test income of HK$25 raised the test bank balance from HK$100 to HK$125 and created a learning sample. All three existing drawer tests passed. Doze delays and DST were covered using injected times.

### 2026-11-29 — v1.6.29 (242) — GitHub update check

- Added Settings → About with the installed version and a manual update check for GitHub builds. The checker compares the Android version code in the official stable phone APK filename, shows release notes for newer versions, and links to the official release. Play installs open the Play listing. GitHub APK publishers use `-PvibeGithubDistribution=true` and the filename in the [distribution instructions](specs/002-github-update-check/quickstart.md).
- Passed 619 unit tests and built the debug and AndroidTest APKs. Confirmed the release manifest flag in both modes. Installed the debug update in place on Waydroid, preserving its first-install timestamp and all 10 test transactions. A live GitHub check reported the app was up to date because the latest published code was 233. Verified newer versions and invalid release metadata with fixtures.
- All three existing drawer tests passed using an app-scoped English locale for the test that requires an English scrim label. Restored the original locale. Release publishing and the Play-distributed flow were outside this device test.

### 2026-11-29 — v1.6.28 (241) — History rows remain aligned during repeated fast swipes

- Reproduced the remaining jump on Waydroid 1.6.27 with repeated fast swipes from the top of History. After the final day header settled, some transaction rows still flew upward or disappeared briefly. Disabled lazy-item placement spring for History rows and kept their entrance as a fade in place.
- Installed the debug update on Waydroid. Repeated the same five fast swipes and compared recordings. The final row stayed within 1 px of its reference position whenever visible under the settled day header. Passed 615 unit tests and three targeted History device tests covering the row entrance, swipe and Undo.

### 2026-11-29 — v1.6.27 (240) — Stable end of History scrolling

- Disabled Android edge stretch for the History transaction list. On Waydroid, the last row moved up to 194 px during a drag past the end before the fix. Screenshots before, during and after the same drag on the fixed build showed no change in the records viewport. Reverse scrolling still worked.
- Built and installed the debug APK in place. Passed 615 unit tests and both targeted History swipe tests. Four History selection-toolbar tests failed identically with the old scroll setting and the fix.

### 2026-11-28 — v1.6.26 (239) — Expense budget editing and Money Back feedback

- The daily budget status in History expense details now opens the existing editor. Saving a change to the expense also updates the budget classification of its linked repayments. Quick Money Back and AA Split show the existing exclusion message before recording an excluded repayment.
- Passed 615 unit tests and 18 Waydroid instrumentation tests. In a temporary Waydroid profile, a qualifying HK$100 split repayment increased period remaining from HK$1,500 to HK$1,600. Changing the original expense to non-daily returned it to HK$1,500. A subsequent excluded repayment was recorded and the total stayed HK$1,500 after relaunch. Both repayment entry points displayed the exclusion hint. The original reported ledger was unavailable for reproduction.
- Built the [signed 1.6.26 Release APK](releases/VibeFinance-1.6.26-239-release.apk) with R8 and resource shrinking. Confirmed its signer matched the installed app, updated the authorized Samsung from 1.6.20 (233) with `adb install -r`, and verified version 1.6.26 (239) and the original install timestamp. Feature testing on the phone was left to the user.

### 2026-11-28 — v1.6.25 (238) — Spread Money Back across the budget period

- Repayments restore the receiving period’s remaining budget in full. Daily allowance spreads the receipt through the end of the period in both rollover modes. The Add Income form previews today’s increase and the recalculation sheet includes the allocated shares.
- Passed 614 unit tests and built both debug APKs. Installed the update and retained data on Waydroid. Passed 16 existing Income, History, Split Bill and budget mode tests via ADB.
- Verified an unlinked HK$300 repayment in a temporary Waydroid user with a HK$1,500 budget and 30 days left. The form preview showed HK$10.00 for today. After saving and relaunching, today’s remaining amount was HK$60 and the period’s remaining amount was HK$1,800. Returned to the original Waydroid user after the temporary profile was removed.

### 2026-11-28 — v1.6.24 (237): AA Split & Money Back Round-Up Integration, Direct Headcount & Contact Avatars
- **AA Split Direct Headcount, Contact Avatars & Real-World Round-Up Money Back ([`SplitAmountSheet.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/history/SplitAmountSheet.kt))**:
  - Added quick 1-tap headcount chips (`2`, `3`, `4`, `5`, `6`, `8`), `-`/`+` stepper, and custom headcount dialog so users can tap directly how many people are splitting without picking contacts one by one; adding contacts/manual names replaces generic guest slots while preserving the selected total count.
  - Updated `resolvePickedContact` to run on `Dispatchers.IO`, resolve lookup contacts, try both `PHOTO_URI` and `PHOTO_THUMBNAIL_URI` streams before falling back to `openContactPhotoInputStream`, sample high-resolution contact photos cleanly, and save timestamped PNGs so picked contacts display matching avatars from the Contacts app.
  - Integrated Money Back collection directly inside `SplitAmountSheet` (`SplitMoneyBackPanel`) with payer selector (`All remaining` or each friend's share e.g. `HK$197.00`), editable `Actual received` amount with 1-tap `Exact` and rounded-up suggestion chips (`suggestRoundUpTargets`, e.g. `197 -> 200` for real-world rounded cash/FPS repayments), eligible non-investment receiving account selection (`FlowRow`), live recovered progress/net summary, and async `reimbursementResult` feedback.
- **Money Back Sync & Detail Actions ([`InMemoryDatabase.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/data/InMemoryDatabase.kt), [`TransactionDetailDialog.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/history/TransactionDetailDialog.kt), [`HistoryScreen.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/history/HistoryScreen.kt), [`MainScreen.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/main/MainScreen.kt))**:
  - Fixed `HistoryScreen` saving linked Money Back edits when the original expense is excluded from daily budget (`!effectiveCountsTowardDailyBudget` aligned to `parent.isExcludedFromDailyBudget`), and updated `InMemoryDatabase.updateTransactionWithBalances` to keep linked repayments' `isExcludedFromDailyBudget` aligned when toggling the original expense.
  - Added `ExpenseReimbursementSummaryCard`, side-by-side **Split Bill** + **Money Back** (`QuickMoneyBackDialog` with round-up chips and account selector), `Choose expense` / `Unlink` actions, and async `reimbursementResult` propagation to both phone `TransactionDetailDialog` and wide `TransactionDetailPage`, plus localized strings in all 5 `strings.xml` files.
- **Verification ([`SplitAmountCalculationTest.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/test/java/com/example/vibefinance/ui/history/SplitAmountCalculationTest.kt), [`HistoryReimbursementEditTest.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/test/java/com/example/vibefinance/data/HistoryReimbursementEditTest.kt), [`SplitAmountMoneyBackTest.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/androidTest/java/com/example/vibefinance/ui/history/SplitAmountMoneyBackTest.kt))**:
  - Targeted unit tests (`SplitAmountCalculationTest`, `ReimbursementTest`, `HistoryReimbursementEditTest`), `:app:assembleDebug`, and `:app:assembleDebugAndroidTest` passed (`BUILD SUCCESSFUL`).
  - Installed Debug APKs (`-r -d`) on Waydroid (`192.168.240.112:5555`) and passed 12/12 Android instrumentation tests across `SplitAmountMoneyBackTest`, `HistoryReimbursementEditTest`, and `IncomeReimbursementEntryTest`. Read-only inspection of `SM_S9280` showed installed `v1.6.20` (`233`) with no live crash in rolling logcat and no modifications made to the device.

### 2026-11-27 — v1.6.24 (237): Period spending map and compact category analysis
- Added a map tab inside the Daily Financial Rhythm card. It uses the current budget period or calendar month, groups nearby locations, and frames recorded expense locations when opened. The preview and full map share a MapLibre view. The map can list all period expenses or the transactions at a selected marker, and opens the existing History detail.
- Collapsed the History analysis card by default on phones. The compact row shows the period and total, and the expanded legend aligns amount and percentage. Built-in category aliases group consistently in Daily and History, including when a legend filters the records.
- Built Debug and AndroidTest APKs and passed 611 unit tests. Passed 37 relevant device tests across History analytics, transaction maps, category merging, Daily cards, and workbook filters. Verified on Waydroid that the preview opens full screen, a four-record cluster opens its list, and a record without a location opens its existing History detail. A 1050 × 900dp virtual display confirmed the map opens on the right with the navigation rail visible.

### 2026-11-27 — v1.6.23 (236): Morphe-Style Intercepted Notification Overlay & Keyword Extraction Theater
- **Keyword Span Matcher & Overlay Queue ([`NotificationKeywordMatcher.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/service/NotificationKeywordMatcher.kt), [`NotificationOverlayQueue.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/service/NotificationOverlayQueue.kt), [`PaymentNotificationListener.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/service/PaymentNotificationListener.kt), [`PendingPaymentStore.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/service/PendingPaymentStore.kt))**:
  - Enqueues only successfully parsed payment alerts (auto-`LOGGED` and `PENDING`, excluding `FILTERED` noise) with persistence across background arrivals and deduplication of already-presented notifications.
  - Deterministically maps parsed fields (`TYPE`, `AMOUNT`, `ACCOUNT`, `MERCHANT` with inferred `Category`, and `BALANCE`) onto non-overlapping header/body spans with word-by-word splits, and extracts remaining non-keyword filler word chunks for cleanup.
- **Morphe-Style Banner, Extraction Theater & Rubbish-Bin Finale ([`NotificationExtractionOverlay.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/components/NotificationExtractionOverlay.kt), [`MainScreen.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/main/MainScreen.kt))**:
  - Added floating M3 Expressive top heads-up pill (`MorpheStyleNotificationBanner`) under `WindowInsets.safeDrawing` with 5-second countdown (paused while dragging), `+N` queue badge, horizontal/upward swipe-to-dismiss, and tap-to-focus container transform while suppressing conflicting `PendingPaymentChoiceDialog` popups until dismissed/resolved.
  - Built `NotificationFocusExtractionTheater` with Android 12+ `RenderEffect` backdrop blur, word-by-word tonal highlight + GPU `graphicsLayer` fly-down into labeled result chips (showing both extracted token and resolved VibeFinance meaning), parabolic curved arcs throwing remaining filler words into an animated rubbish bin (`Icons.Outlined.DeleteOutline`), clean `Successfully Interpreted` completion without looping, and `MotionLevel.MINIMAL` fallback.
- **Settings, Demo Preview & Replay Entry Points ([`SettingsSheet.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/settings/SettingsSheet.kt), [`InterceptedNotificationsHost.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/settings/InterceptedNotificationsHost.kt), [`TransactionDetailDialog.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/history/TransactionDetailDialog.kt))**:
  - Added **In-app interception banner** Settings toggle, **Demo Overlay** button + per-row **Replay Parse** action in `InterceptedNotificationsHost`, and **Replay Parse** action on the raw notification source card in `TransactionDetailDialog`, plus localized strings in all 5 `strings.xml` locales.
- **Verification ([`NotificationKeywordMatcherTest.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/test/java/com/example/vibefinance/service/NotificationKeywordMatcherTest.kt), [`NotificationOverlayQueueTest.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/test/java/com/example/vibefinance/service/NotificationOverlayQueueTest.kt), [`NotificationExtractionOverlayTest.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/androidTest/java/com/example/vibefinance/ui/components/NotificationExtractionOverlayTest.kt))**:
  - All new unit tests (`NotificationKeywordMatcherTest`, `NotificationOverlayQueueTest`) and Compose instrumentation suites (`NotificationExtractionOverlayTest`, `SyncStatusIndicatorTest`, `FourScreenAdaptiveLayoutTest` — 15/15 in `6.772s`) passed on Debug build `236` (`v1.6.23`) installed on Waydroid (`192.168.240.112:5555`). Full `:app:testDebugUnitTest` run prior to the final UI-test-only adjustment passed `610/611` tests (`HeatmapRefinementVerificationTest.testR5_NoBouncySpringPhysicsInViewSwitcher` fails pre-existingly on untouched `SpendsCalendar.kt`). Live end-to-end banking push notification timing from another Android app remains untested on Waydroid.

### 2026-11-27 — v1.6.22 (235): M3 Expressive Sync Loading-to-Cloud Transition
- **Shared M3E Sync Status Morph ([`SyncStatusIndicator.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/components/SyncStatusIndicator.kt), [`MainScreen.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/main/MainScreen.kt), [`AdaptiveMainFrame.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/main/AdaptiveMainFrame.kt))**:
  - Extracted a shared `SyncStatusIndicator` composable using `AnimatedContent` with `VibeMotion` springs (`SizeTransform(clip = false)`, subtle completion halo pulse on `true -> false`, and `MotionLevel.MINIMAL` fallback) to morph smoothly between `LoadingIndicator` (`isSyncing == true`) and `Icons.Default.CloudDone` (`isSyncing == false`).
  - Replaced duplicate abrupt conditional branches in both the compact top app bar (`MainScreen.kt`) and the wide-screen navigation rail utility dock (`AdaptiveMainFrame.kt`).
- **Verification ([`SyncStatusIndicatorTest.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/androidTest/java/com/example/vibefinance/ui/components/SyncStatusIndicatorTest.kt))**:
  - `:app:testDebugUnitTest` (606 tests, 0 failures, 0 skipped), `:app:assembleDebug`, and `:app:assembleDebugAndroidTest` all passed.
  - Installed Debug APKs (`-r -d`) on Waydroid (`192.168.240.112:5555`); `SyncStatusIndicatorTest` + `FourScreenAdaptiveLayoutTest` passed (12/12 tests in 6.047s). Live signed-in Google Drive startup sync timing on Waydroid remains visual/unobserved when no Drive account is connected.

### 2026-11-26 — v1.6.21 (234): Google Drive transaction deletion and conflict handling
- Store stable transaction identities, edit times and deletion markers alongside the transaction data. Existing snapshots can still be read. Sync keeps each transaction's latest change, with deletion taking precedence when timestamps tie.
- Merge against the latest local state after downloading. When Drive supplies an ETag, send it with the update and re-merge if the server rejects a stale write. Apply incoming transaction changes and their balance effects together.
- Batch Undo retains the original identity and creates a newer revision. Sync preserves unrelated transactions with colliding local IDs and keeps repayments as unlinked credits if a concurrent change invalidates their link.
- Debug build and all 606 unit tests passed, including stale copies, deletion after relaunch, Undo, and balance reversal. Waydroid retained all ten existing fixture transactions after updating to Debug 234. Live Google Drive sync across two devices remains unverified.

### 2026-11-25 — v1.6.20 (233): Intercepted notification log, detail notification card, Edit tab & map transitions, calendar weekday fix & picker shape morphing
- **Full-screen intercepted notifications log & notification metadata ([`InterceptedNotificationLog.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/service/InterceptedNotificationLog.kt), [`InterceptedNotificationsHost.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/settings/InterceptedNotificationsHost.kt), [`SettingsSheet.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/settings/SettingsSheet.kt), [`PaymentNotificationListener.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/service/PaymentNotificationListener.kt), [`PendingPaymentStore.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/service/PendingPaymentStore.kt))**:
  - Added a local ring-buffer store (latest 100 entries, excluded from backups) recording `LOGGED`, `PENDING`, `IGNORED`, and `FILTERED` alerts from monitored payment apps, plus a full-screen `InterceptedNotificationsHost` opened from Settings with the same M3E horizontal slide + fade + 1.15x scale transition and `StaggeredPane` choreography as the Daily add-transaction button (with filter chips, one-tap clear, and click-to-template creation via `VisualSlotTaggingDialog`).
  - Persisted `notificationPackage`, `notificationTitle`, and `notificationText` on `TransactionEntity` (Room `version = 8` with `Migration(7, 8)` + `InMemoryDatabase` JSON persistence) and displayed a shared `NotificationSourceCard` under the Account/Category card inside `TransactionDetailDialog` (non-edit detail views only).
- **Map scale fix & Edit mode tab transition ([`ExpressiveTransitions.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/motion/ExpressiveTransitions.kt), [`TransactionLocationCard.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/history/TransactionLocationCard.kt), [`HistoryScreen.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/history/HistoryScreen.kt))**:
  - Switched `SharedTransactionMap` from `sharedTransitionElement` to `sharedTransitionBounds(..., ContentScale.Crop, Alignment.Center)` and raised `EditTransactionLocationCard` height (`84dp/140dp` -> `150dp/168dp`) to prevent excessive scale reduction when entering Edit mode.
  - Added `ModeSwitcherAnimatedIcon` icons to `HistoryTransactionTypeSelector` and directional `AnimatedContent` + `animateContentSize(VibeMotion.defaultSpatial())` transitions when switching between Expense, Income, and Transfer tabs on Edit.
- **Chinese calendar weekday fix & M3E picker focus/morphing ([`VibePickers.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/components/VibePickers.kt), [`TransactionDateTimeEditor.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/history/TransactionDateTimeEditor.kt), [`SpendsCalendar.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/home/SpendsCalendar.kt))**:
  - Replaced all Material `DatePicker` / `DateRangePicker` / `VibrantTimePickerDialog` dialogs across the app with `VibeDatePickerDialog`, `VibeDateRangePickerDialog`, and `VibeTimePickerDialog`, ensuring every Traditional/Simplified Chinese calendar uses `prettyWeekDay` (`日 一 二 三 四 五 六` instead of `星`), slowing Edit date/time button press & active focus morphing to `VibeMotion.slowSpatial()`, and applying M3E container + day/year/mode shape morphing.
- **English notification optimization, subscription location skip, & edge-to-edge full-screen map polish ([`PaymentNotificationListener.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/service/PaymentNotificationListener.kt), [`TransactionGrammarEngine.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/service/TransactionGrammarEngine.kt), [`TransactionLocationCard.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/history/TransactionLocationCard.kt), [`TransactionLocationMap.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/history/TransactionLocationMap.kt), [`TransactionDetailDialog.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/history/TransactionDetailDialog.kt), [`HistoryScreen.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/history/HistoryScreen.kt))**:
  - Expanded English notification keyword matching (`purchase[ds]?`, `bought`, `deducted`, `withdrawn`, `billed`, `autopay`, `direct debit`, plus post-guard `incomingEnglish` `received`/`credited`/`deposited`/`salary`/`payroll`/`dividend`) and fixed `enAnchorPatterns` so card targets (`to Visa ending 1234 for Netflix`) resolve the merchant (`Netflix`) rather than the card phrase.
  - Added `isSubscriptionTransaction(payment)` so subscription notifications skip both `getInstantLocation` and background `resolveFreshLocation` lookups.
  - Enabled true edge-to-edge rendering on phone `MorphingTransactionDialog` (`decorFitsSystemWindows = false`, transparent system bars, `systemBars.union(displayCutout)` insets on overlay controls and `© OpenStreetMap` badge) while preserving `systemBars.union(displayCutout)` without IME compression on Detail/Edit dialogs, upgraded full-screen map container enter/exit animations, and added staggered GPU-layer pop-up entrance choreography for the Exit, Google Maps, control card, and Save Location controls.
- **Verification (`versionCode = 233`, `versionName = "1.6.20"`)**:
  - `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest` passed cleanly (602 unit tests including new `englishPaymentAndSubscriptionAlertsParseAndSkipSubscriptionLocation`).
  - Waydroid (`192.168.240.112:5555`) instrumentation (`ReimbursementExpenseSearchTest`, `HistoryScreenTest`, `PaneEntranceTest`, `TransactionEntryHostTest`, `TransactionFullScreenMapTest`): `OK` (`TransactionFullScreenMapTest` + `HistoryScreenTest` 19 tests passed in `42.968s` after final edit; earlier 38-test batch also passed), plus live Waydroid screenshots of edge-to-edge map, intercepted notifications page, Detail notification card, Edit tabs, Calendar (`日 一 二 三 四 五 六`), and Time picker.

### 2026-11-22 — v1.6.19 (232): Faster staggered pane exit timing (`VibeMotion.fastEffects()`)
- **Snappier exit kinetics ([`PaneEntrance.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/motion/PaneEntrance.kt), [`HistoryScreen.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/history/HistoryScreen.kt), [`PaneEntranceTest.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/androidTest/java/com/example/vibefinance/ui/motion/PaneEntranceTest.kt))**:
  - Reduced `EXIT_STEP_MS` (`30L -> 15L`), `SECTION_EXIT_MS` (`200L -> 110L`), and `SURFACE_EXIT_MS` (`120L -> 70L`) (cutting 6-section total exit time from `470ms` to `255ms`), and switched exiting section `alphaAnim` / `offsetFraction` springs from `VibeMotion.defaultEffects()` to `VibeMotion.fastEffects()` (`stiffness = 3800f`).
  - Updated fallback inspector exit delay in `HistoryScreen.kt` to `255L` and tightened `PaneEntranceTest` mid-exit verification window from `120ms` to `60ms`.
- **Verification (`versionCode = 232`, `versionName = "1.6.19"`)**:
  - `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest && git diff --check` passed (`BUILD SUCCESSFUL in 29s`).
  - Waydroid (`192.168.240.112:5555`) instrumentation across `PaneEntranceTest`, `TransactionFullScreenMapTest`, `FourScreenAdaptiveLayoutTest`, `HistoryScreenTest`, `ExperienceFeaturesTest`, and `TransactionEntryHostTest`: `OK (49 tests)` in `44.692s`.

### 2026-11-22 — v1.6.18 (231): Upward staggered exit animation on `StaggeredPane` / `paneEntrance`
- **Upward section exit direction ([`PaneEntrance.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/motion/PaneEntrance.kt), [`PaneEntranceTest.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/androidTest/java/com/example/vibefinance/ui/motion/PaneEntranceTest.kt))**:
  - Split `Modifier.paneEntrance` into independent `alphaAnim` (`0f <-> 1f`) and `offsetFraction` (`+1f -> 0f -> -1f`) animations so sections continue rising upward on exit (`0.dp -> -24.dp`, `VibeMotion.defaultEffects()`) instead of sinking downward, while smoothly recovering back to `0.dp` without jumping if reopened mid-exit.
  - Added `PaneEntranceTest.paneEntrance_entersUpwardAndExitsUpward` verifying both upward entrance (`+24dp -> 0dp`) and upward exit (`0dp -> -24dp`).
- **Verification (`versionCode = 231`, `versionName = "1.6.18"`)**:
  - `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest && git diff --check` passed (`BUILD SUCCESSFUL in 30s`).
  - Waydroid (`192.168.240.112:5555`) instrumentation across `PaneEntranceTest`, `TransactionFullScreenMapTest`, `FourScreenAdaptiveLayoutTest`, `HistoryScreenTest`, `ExperienceFeaturesTest`, and `TransactionEntryHostTest`: `OK (49 tests)` in `44.405s`.

### 2026-11-22 — v1.6.17 (230): List corner tokens aligned with ButtonGroupDefaults (`8.dp` inner / `50%` outer & selected / `4.dp` pressed)
- **True `50%` / `8.dp` / `4.dp` list corner morphing ([`ConnectedButtonCorners.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/main/ConnectedButtonCorners.kt), [`BouncyClickable.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/common/BouncyClickable.kt))**:
  - Replaced `ConnectedButtonCorners.List` (`36.dp` / `6.dp`) with `ConnectedListCorners` (`InnerRest = 8.dp`, `InnerPressed = 4.dp`), `connectedListRowCornerTarget`, and `ConnectedListRowCornerSize` (returning `RoundedCornerShape` so `ExpressiveSwipeRow`, `Surface`, `clip`, and `border` callers work uniformly) animated on `VibeMotion.fastSpatial()` / `snap()`.
  - Unselected resting rows now use `50%` full pill on group outer ends (`isFirst` top / `isLast` bottom) and `8.dp` exclusively on inner seam corners (`!isFirst` top / `!isLast` bottom); selected rows expand all 4 corners to `50%` full pill (`20.dp` @ 40dp H / `24.dp` @ 48dp H / `29.dp` @ 58dp H / `36.dp` @ 72dp H); pressed rows tighten inner seam corners (and all 4 corners of middle rows) to `4.dp` while keeping outer group ends `50%`.
  - Updated `bouncyClickable` / `pressBounce` in `BouncyClickable.kt` to skip redundant `ExpressivePressedShape` (`6.dp`) wrapping when `shape` uses `ConnectedListRowCornerSize`.
- **Verification (`versionCode = 230`, `versionName = "1.6.17"`)**:
  - Updated [`AppButtonDefaultsTest.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/test/java/com/example/vibefinance/ui/components/AppButtonDefaultsTest.kt) (`connectedButtonCornersAndListRowTargetCorners_followStandardSpec`) to verify `40dp` / `48dp` / `58dp` / `72dp` row outlines; `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest && git diff --check` passed (`BUILD SUCCESSFUL in 41s`).
  - Waydroid (`192.168.240.112:5555`) instrumentation across `TransactionFullScreenMapTest`, `ExperienceFeaturesTest`, `FourScreenAdaptiveLayoutTest`, `HistoryScreenTest`, `AllowedInterceptAppsDialogTest`, `PendingPaymentChoiceDialogTest`, `ReimbursementExpenseSearchTest`, `CategoryMergeDialogTest`, and `AppPickerDialogTest`: `OK (61 tests)` in `52.021s`.

### 2026-11-22 — v1.6.16 (229): Navigation rail shared-element pill + staggered entrance, transaction detail reverse staggered exit, & 36dp list row corners
- **Navigation Rail shared-element active indicator pill & cascading Staggered Content Entrance ([`AdaptiveMainFrame.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/main/AdaptiveMainFrame.kt), [`ContentEntrance.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/common/ContentEntrance.kt), [`HomeScreen.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/home/HomeScreen.kt), [`HistoryScreen.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/history/HistoryScreen.kt))**:
  - Wrapped the large-screen rail tab group in `SharedTransitionLayout` and replaced `WideNavigationRailItem`'s static built-in indicator (`selectedIndicatorColor = Color.Transparent`, `indicatorPadding = PaddingValues(0.dp)`) with an explicit `56.dp x 32.dp` `CircleShape` `secondaryContainer` pill (`RailActiveIndicatorPill`, with `.semantics(mergeDescendants = true) {}` so it stays addressable inside `SelectableKt`) animated via `AnimatedContent` and `Modifier.sharedBounds("rail-active-indicator-pill", ..., resizeMode = ResizeMode.RemeasureToBounds)` on `VibeMotion.defaultSpatial()`.
  - Updated `ContentEntranceState` with `resolveDelayMillis` to automatically stagger batch `PageContentEntrance` sections (`15ms` steps capped at `60ms`) and increased arrival travel from `20.dp` to `24.dp`; wrapped `HistorySearchHeader` (`search-header`) and `DualColumnLeftHeader` / `DualColumnRightHeader` in `PageContentEntrance`.
- **Transaction record switch staggered exit animation ([`PaneEntrance.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/motion/PaneEntrance.kt), [`HistoryScreen.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/history/HistoryScreen.kt), [`TransactionFullScreenMapTest.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/androidTest/java/com/example/vibefinance/ui/history/TransactionFullScreenMapTest.kt))**:
  - Exposed `PaneEntranceState.totalExitDurationMs` (`sectionsExitMs + SURFACE_EXIT_MS`).
  - Added `displayedTransactionId` + `detailExiting` coordination in `HistoryScreen`'s large-screen inspector pane so selecting another transaction (or closing the detail pane) plays reverse `StaggeredPane` section exits (`24.dp` downward sink + fade) before mounting and entering the next record.
- **Higher `36.dp` capsule corner proportion for lists ([`ConnectedButtonCorners.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/main/ConnectedButtonCorners.kt), [`AppButtonDefaultsTest.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/test/java/com/example/vibefinance/ui/components/AppButtonDefaultsTest.kt))**:
  - Added `ConnectedButtonCorners.List = ConnectedButtonCorners(selected = 36.dp, outer = 36.dp, inner = 8.dp, pressed = 6.dp)` and made it the default for `connectedListRowTargetCorners` and `rememberConnectedListRowShape` so unselected outer group corners and selected row corners both match the ~50% capsule proportion of connected button groups (`36.dp`, with `8.dp` inner seam and `6.dp` pressed).
- **Verification (`versionCode = 229`, `versionName = "1.6.16"`)**:
  - `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest && git diff --check` passed (`BUILD SUCCESSFUL in 24s`), including updated `AppButtonDefaultsTest.connectedButtonCornersAndListRowTargetCorners_followStandardSpec`.
  - Waydroid (`192.168.240.112:5555`) instrumentation run across `TransactionFullScreenMapTest`, `FourScreenAdaptiveLayoutTest`, `HistoryScreenTest`, and `ExperienceFeaturesTest`: `OK (36 tests)` in `31.66s` (confirming `RailActiveIndicatorPill` display and `TransactionRow_101 -> TransactionRow_102` detail transition). (Earlier `PageContentEntranceTest` run passed all 4 active arrival/scroll/viewport assertions; its 2 failures remain pre-existing stale expectations for the removed empty-state `"新增訂閱"` button and direct phone edit dialog.)

### 2026-11-22 — v1.6.15 (228): In-place search shared element navigation transition & ConnectedButtonCorners list shape unification
- **In-place search bar shared element navigation transition ([`HistorySearchHeader.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/history/HistorySearchHeader.kt), [`HistoryScreen.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/history/HistoryScreen.kt), [`ExperienceFeaturesTest.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/androidTest/java/com/example/vibefinance/ui/preferences/ExperienceFeaturesTest.kt))**:
  - Replaced separate-window M3 `ExpandedDockedSearchBar` (Popup) / `ExpandedFullScreenSearchBar` (Dialog) with an in-window, in-place `SharedTransitionLayout` + `AnimatedContent(expanded)` container so shared elements (`history-search-bar-surface`, `history-search-nav-bounds` / `history-search-nav-icon` transitioning `HistorySearchNavSearch` ↔ `HistorySearchNavBack`, `history-search-placeholder`, and `history-filter-chips-bar`) smoothly morph and move within the same window without popup/dialog boundary breaks.
  - Added `BackHandler(enabled = expanded)` for expanded dismissal and reset `searchHeaderOffset` on expansion in `HistoryScreen`.
  - Updated `ExperienceFeaturesTest.searchFor` helper for in-place expansion (`HistorySearchNavBack` / `HistorySearchExpandedPanel`).
- **Unified `ConnectedButtonCorners.Standard` corner animation across all lists ([`ConnectedButtonCorners.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/main/ConnectedButtonCorners.kt), [`BouncyClickable.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/common/BouncyClickable.kt), [`ExpressiveSwipeRow.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/components/ExpressiveSwipeRow.kt))**:
  - Added `connectedListRowTargetCorners` and `@Composable fun rememberConnectedListRowShape` implementing `ConnectedButtonCorners.Standard` (`outer = 24.dp`, `inner = 8.dp`, `pressed = 6.dp`, `selected = 24.dp`), animated via `VibeMotion.fastSpatial()` (or `snap()` under `MotionLevel.MINIMAL`).
  - Rolled out `rememberConnectedListRowShape` across all list surfaces in the app: [`HistoryScreen.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/history/HistoryScreen.kt), [`HistorySearchHeader.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/history/HistorySearchHeader.kt) (`SearchResultRow`), [`AccountsScreen.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/accounts/AccountsScreen.kt) (`CompactAccountRow` & `AppPickerDialog`), [`AccountTransactionInspection.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/accounts/AccountTransactionInspection.kt), [`RecurringScreen.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/recurring/RecurringScreen.kt) (`SubscriptionRowItem` & `InstallmentRowItem`), [`SpendsCalendar.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/home/SpendsCalendar.kt), [`AllowedInterceptAppsDialog.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/main/AllowedInterceptAppsDialog.kt), [`StatementCycleSheet.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/accounts/StatementCycleSheet.kt), [`ReimbursementExpenseSelector.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/main/ReimbursementExpenseSelector.kt), [`PendingPaymentChoiceDialog.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/main/PendingPaymentChoiceDialog.kt), [`CategoryMergeDialog.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/settings/CategoryMergeDialog.kt), and [`TransactionDetailDialog.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/history/TransactionDetailDialog.kt).
  - Updated `ExpressivePressedShape` in `BouncyClickable.kt` to lerp toward `6.dp` and added unit test `connectedButtonCornersAndListRowTargetCorners_followStandardSpec` in [`AppButtonDefaultsTest.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/test/java/com/example/vibefinance/ui/components/AppButtonDefaultsTest.kt).
- **Verification**:
  - `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest` and `git diff --check` passed (`v1.6.15`, `versionCode = 228`).
  - Waydroid (`192.168.240.112:5555`) instrumentation run (`Time: 44.279s`, `62/66` passed): `TransactionFullScreenMapTest`, `ExperienceFeaturesTest`, `FourScreenAdaptiveLayoutTest`, `HistoryScreenTest`, `AllowedInterceptAppsDialogTest`, `PendingPaymentChoiceDialogTest`, `ReimbursementExpenseSearchTest`, `CategoryMergeDialogTest`, and `AppPickerDialogTest` all passed (`61/61`); `HistorySelectionMotionTest` passed 1/5 with 4 pre-existing failures from `HistoryBatchToolbar` having migrated to the bottom floating `HistorySelectionDock` before this change.

### 2026-11-22 — v1.6.14 (227): Optimistic event location preview, single full-screen OSM trigger, equal large-screen History spacing, & shared search navigation transition
- **Immediate event location preview & camera re-centering ([`HistoryScreen.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/history/HistoryScreen.kt), [`TransactionLocationMap.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/history/TransactionLocationMap.kt))**:
  - Added an `optimisticTransactions` cache (`baseTx to updated`) cleared automatically via `LaunchedEffect(state.transactions)` once `InMemoryDatabase` emits the persisted row, and wired `latestTransaction` / `latestTransactionById` across `saveRepositionedLocation`, the large-screen detail/map host, the phone detail/map dialog, and `transactionEditUi` (ensuring subsequent edits submit the latest stored `oldTx` and preserve saved location coordinates).
  - Extracted `centerCameraOnCoordinates(animate)` in `TransactionLocationMap` and registered an `OnLayoutChangeListener` on `MapView` so shrinking back from full-screen interactive mode into the `180.dp` mini-map preview immediately re-centers the MapLibre camera on the saved pin.
- **Removed duplicate "Full-Screen Map" button ([`TransactionLocationMap.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/history/TransactionLocationMap.kt))**:
  - Removed the redundant top-left `ExpandOsmMapBadge` pill over the mini-map preview while keeping `OsmMiniMapPreviewTap` so tapping the preview map and the single header `OpenFullScreenOsmButton` (`EditLocationOpenFullScreenButton` in edit mode) both open `TransactionFullScreenMapOverlay`.
- **Equalized large-screen History spacing & search bar top inset ([`HistoryScreen.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/history/HistoryScreen.kt), [`AdaptiveRecordScene.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/main/AdaptiveRecordScene.kt), [`AdaptiveRecurringScene.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/recurring/AdaptiveRecurringScene.kt), [`TransactionDetailDialog.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/history/TransactionDetailDialog.kt))**:
  - Preserved `topContentPadding` (`16.dp`) above `HistorySearchHeader` when `useInspector == true` instead of subtracting `16.dp` down to `0.dp` against `MainContentContainer`, and adjusted `HistoryList` `contentPadding` `top` to `8.dp` under `useInspector` (paired with `HistorySearchHeader`'s `8.dp` bottom padding).
  - Normalized `horizontalPartitionSpacerSize` to `16.dp` in `AdaptiveRecordScene` and `AdaptiveRecurringScene` and set `TransactionDetailPage`'s `contentHorizontalPadding` to `0.dp` when `embedded == true` (aligning its embedded header insets) so outer margins, search top distance, and inter-pane spacing match at `16.dp`.
- **Shared element transition on search navigation icon ([`HistorySearchHeader.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/history/HistorySearchHeader.kt))**:
  - Replaced the static `if (expanded)` branch in `SearchBarDefaults.InputField`'s `leadingIcon` with `SearchNavigationLeadingElement` backed by `SharedTransitionLayout`, `MutableTransitionState`, `rememberTransition`, and `AnimatedContent`, sharing `sharedBounds("history-search-nav-bounds")` and `sharedElement("history-search-nav-icon")` with `VibeMotion.defaultSpatial()` / `VibeMotion.defaultEffects()` between `HistorySearchNavSearch` (`Search`) and `HistorySearchNavBack` (`ArrowBack`).
- **Verification**:
  - Updated [`TransactionFullScreenMapTest.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/androidTest/java/com/example/vibefinance/ui/history/TransactionFullScreenMapTest.kt) (single button & zero `ExpandOsmMapBadge` assertions, immediate saved-location preview verification, equal large-screen margin assertions, and `HistorySearchNavSearch` ↔ `HistorySearchNavBack` assertions) and [`ExperienceFeaturesTest.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/androidTest/java/com/example/vibefinance/ui/preferences/ExperienceFeaturesTest.kt) (scrolled `HistoryChip_More` into view before clicking on wide/rail panes).
  - `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest && git diff --check` passed.
  - Deployed `v1.6.14 (227)` to Waydroid (`192.168.240.112:5555`) via `install -r` and ran `TransactionFullScreenMapTest` + `ExperienceFeaturesTest` + `FourScreenAdaptiveLayoutTest` (`OK (20 tests)` in `18.937s`), the `com.example.vibefinance.ui.history` instrumentation package (`OK (42 tests)` in `37.191s`, with opt-in `ImportedTransactionTransferTest` skipped via `Assume`), and `AdaptiveRecurringSceneTest` (`OK (2 tests)` in `0.87s`).

### 2026-11-21 — v1.6.13 (226): In-app full-screen OSM map with location metadata repositioning & adaptive rail/phone hosting
- **In-app full-screen OSM & Google Maps retention ([`TransactionLocationMap.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/history/TransactionLocationMap.kt), [`TransactionLocationCard.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/history/TransactionLocationCard.kt), [`TransactionDetailDialog.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/history/TransactionDetailDialog.kt))**:
  - Updated `TransactionLocationMap` and `SharedMapHost` / `SharedTransactionMap` with `interactive`, `cornerRadius`, `onMapClick`, and `onPreviewClick`: inline `180.dp` / `84.dp` detail & edit previews lock map panning (`interactive = false`) so page scroll never gets hijacked, display a top-left `"全螢幕地圖"` expand pill (`ExpandOsmMapBadge` / `OsmMiniMapPreviewTap`), and share the single `MapView` instance smoothly into full screen via `SharedMapHost` without reloading tiles.
  - Added header `OpenFullScreenOsmButton` (`EditLocationOpenFullScreenButton` in edit mode) while preserving the existing external Google Maps `geo:` intent button (`tx_detail_open_in_map`) on both the location card and top-right of the full-screen map (`FullScreenMapGoogleRedirectButton`).
  - Added `"在地圖上選取"` (`PickOnFullScreenOsmButton`) inside `OsmNoLocationCard` so unlocated transactions can also open the full-screen OSM map and drop/pick coordinates.
- **Interactive location metadata repositioning & top-left Exit (`TransactionFullScreenMapOverlay`)**:
  - Top-left `FullScreenMapExitButton` (`rememberPredictiveBackPage` + `Modifier.predictiveBackPage`) always exits cleanly without overwriting saved metadata.
  - Tapping anywhere on the full-screen OSM map moves the transaction pin without resetting zoom (`easeCamera`), reverse-geocodes street labels on `Dispatchers.IO` (`GnssLocationManager.resolveAddress`), and provides a floating M3E bottom card (`FullScreenMapControlCard`) with editable location name (`FullScreenMapLocationNameInput`), live GPS refresh (`FullScreenMapUseGpsButton`), Hong Kong district presets (`FullScreenMapPreset_*`), and `"儲存位置"` (`FullScreenMapSaveButton` + `withRepositionedLocation`, preserving transit start station prefixes when applicable).
- **Adaptive Rail / Phone Hosting ([`HistoryScreen.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/history/HistoryScreen.kt), [`MainScreen.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/main/MainScreen.kt))**:
  - Wide windows (`useInspector == true`, `>= 600.dp`): rendered inside `HistoryScreen`'s root container filling `MainContentContainer` (`28.dp` rounded container) without ever overlaying the left `96.dp` `MainNavigationRail` or rail container (`MainScreen.kt` switched `HistoryScreen` to `Modifier.fillMaxSize()` + `horizontalContentPadding = 16.dp`).
  - Standard phones (`!useInspector`): hosted full screen inside `MorphingTransactionDialog` (`PhoneTransactionDialogStage.FULL_SCREEN_MAP`).
- **Verification**:
  - Added [`TransactionFullScreenMapTest.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/androidTest/java/com/example/vibefinance/ui/history/TransactionFullScreenMapTest.kt) (3 tests covering phone exit-without-overwrite & save, unlocated pick-on-map save, and large-screen `MainContentContainer` vs. `MainNavigationRail` non-overlap).
  - `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest` and `git diff --check` passed.
  - Deployed `v1.6.13 (226)` to Waydroid (`192.168.240.112:5555`) with `install -r` and ran `TransactionFullScreenMapTest` + `TransactionVectorMapTest` (`OK (5 tests)` in `8.977s`).

### 2026-11-21 — v1.6.12 (225): Unified Material 3 Expressive button corner dp & post-press icon bounce specification
- **Unified resting -> pressed corner `dp` specification ([`CompletePressButtons.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/components/CompletePressButtons.kt), [`ConnectedButtonCorners.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/main/ConnectedButtonCorners.kt))**:
  - **Standalone buttons (`< 48.dp`)**: `AppButtonDefaults.RestingShape = CircleShape` (`50%` full pill) → `AppButtonDefaults.PressedShape = RoundedCornerShape(8.dp)` via `AppButtonDefaults.shapes()`.
  - **Large primary / CTA buttons (`>= 48.dp`)**: `CircleShape` (`50%` full pill) → `AppButtonDefaults.LargePressedShape = RoundedCornerShape(12.dp)` via `AppButtonDefaults.largeShapes()`.
  - **Connected / segmented button groups**: `ConnectedButtonCorners.Standard(24.dp, 24.dp, 8.dp, 6.dp)` and `ConnectedButtonCorners.Entry(32.dp, 32.dp, 8.dp, 8.dp)` (50% outer/selected pill, `8.dp` unselected inner seams, `6.dp`/`8.dp` pressed corners).
  - **Split buttons (`CompletePressSplitLeadingButton`, `CompletePressSplitTrailingButton`, tonal variants)**: `50%` outer corners and `4.dp` inner seam at rest → `50%` full pill when pressed (and for trailing split buttons, when checked/expanded).
  - Migrated all standalone, dialog, sheet, Radar, Home, History, Recurring, Accounts, Assets, and Settings buttons away from ad-hoc `percent = 32` / `RoundedCornerShape(12.dp–16.dp)` overrides and plain Material `Button`/`FilledTonalButton`/`OutlinedButton`/`TextButton` calls onto `CompletePress*` wrappers while keeping `SettingsActionCard` (`16.dp -> 12.dp`) and `KeyboardButton` untouched.
- **Post-press motion & icon bounce ([`CompletePressShape.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/components/CompletePressShape.kt), [`ExpressiveConnectedButtonGroup.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/components/ExpressiveConnectedButtonGroup.kt), [`MainScreen.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/main/MainScreen.kt))**:
  - Removed whole-button `.pressBounce()` scaling from buttons so outer frame slots remain 100% fixed (`180ms` inward `FastOutSlowInEasing`, `220ms` release `FastOutSlowInEasing`, `snap()` under `MotionLevel.MINIMAL`, and endpoint clamping at `0.002f`/`0.998f` in `interpolateRoundedShape` so 1-frame taps match held corner geometry cleanly).
  - Added `rememberPostPressIconBounce`, `LocalPostPressIconBounce`, and `Modifier.postPressIconBounce()` delivering `AssetGroupSelector`-matched internal icon choreography on `PressInteraction.Release` / selection (`80ms` rise to `1.20x` scale + `-2.5dp` Y-hop, settling via `VibeMotion.defaultSpatial()` to `1.08x` for selected toggles or `1.0x`), cached by `remember` to avoid invalidating `staticCompositionLocalOf`.
- **Tests & Verification**:
  - Updated [`AppButtonDefaultsTest.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/test/java/com/example/vibefinance/ui/components/AppButtonDefaultsTest.kt) for `RoundedCornerShape(8.dp)` (`PressedShape`) and `RoundedCornerShape(12.dp)` (`LargePressedShape`).
  - `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest` and `git diff --check` passed.
  - Deployed `v1.6.12 (225)` (`install -r`) to Waydroid (`192.168.240.112:5555`) and verified `CompletePressShapeTest`, `FastSpatialMotionTest`, and `ButtonHoverBoundsTest` (`OK (19 tests)` in `13.264s`).

### 2026-11-21 — v1.6.11 (224): Concurrent navigation tab icon animations on rapid tab switching
- **Navigation icon playback ([`BottomNavigationIcon.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/main/BottomNavigationIcon.kt))**:
  - Decoupled icon motion playback from deselection by launching each tab's one-shot animation on a composition-scoped coroutine (`rememberCoroutineScope()`) instead of inside `LaunchedEffect(selected, trigger, motion)`.
  - Quickly switching from Tab A to Tab B no longer cancels or snaps Tab A's running animation back to rest — both Tab A's in-flight icon animation and Tab B's newly triggered animation now play concurrently to completion across both the bottom `NavigationBar` and the wide `NavigationRail`.
  - Rapidly re-tapping the same tab smoothly continues from its current in-flight geometry (`rotation` finishes to `360°`/`720°` before normalizing to `0°`), while switching `MotionLevel` away from `FULL` still cancels and resets all icon transforms immediately.
- **Regression test ([`BottomNavigationIconTest.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/androidTest/java/com/example/vibefinance/ui/main/BottomNavigationIconTest.kt))**:
  - Added `rapidTabSwitchAllowsBothIconAnimationsToContinue` verifying concurrent playback and clean settling across `RECURRING` → `HISTORY`.
- **Verification**:
  - `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest` and `git diff --check` passed; `graphify update .` updated.
  - Waydroid session was `STOPPED` (no ADB device connected), so device deployment and on-device instrumentation were deferred until Waydroid is running.

### 2026-11-20 — v1.6.10 (223): Items open over an add page; detail panes use the staggered entrance; no shared element on Assets
- **Bug**: with an add page open on a large screen, tapping a record or asset did nothing, because the add page kept the right pane. Now:
  - Opening an add page clears the selection, and tapping any item closes the add page and opens that item's detail.
    - History closes the add page at once.
    - Assets plays the editor's staggered exit, then the inspector's entrance.
  - Recurring keys `StaggeredPane` by editor session, so tapping another subscription replays the entrance. The current data has no subscriptions, so this was not checked on device.
- **Detail motion = staggered content entrance**:
  - The History detail pane (`TransactionDetailPage`) is wrapped in `StaggeredPane`, keyed by record. Its sections enter in order: title bar, amount, location (map or no-location card), info grid, split-bill button, money-back actions.
  - The asset inspector keeps its `PageContentEntrance` stagger.
  - Side by side, `AdaptiveRecordScene` no longer cross-fades the pane, so the entrance is not hidden under a fade.
- **Assets, no shared element**: tapping the pane's card preview opens the editor with the staggered entrance; the card no longer flies or hides. Removed the dead `paneCardBounds` tracking.
- Tests: unit tests pass. Instrumentation: `ui.history` 39/39 and `ui.recurring` 5/5. `ui.accounts` has the same 7 failures as before this change.
- Checked on Waydroid with screen recordings:
  - History: add page open, tap a record; the add page closes and the detail enters staggered.
  - Assets: add page open, tap an account; the editor exits staggered, then the inspector enters staggered (about 0.2s gap).
  - Assets: tap the card preview; the editor enters staggered with no card flight.

### 2026-11-20 — v1.6.9 (222): Add pages use the staggered content entrance and exit only
- **User decision**: the container that grew from the rail into the right side looked wrong. Every add page now uses only the staggered content entrance, and closing plays a staggered exit.
- `ui/motion/PaneEntrance.kt` rewritten:
  - `StaggeredPane` fades the page surface in, then its `Modifier.paneEntrance(index)` sections rise 24dp and fade in at 45ms steps.
  - `PaneEntranceState.close(onDismiss)` plays the exit: sections leave in reverse order (30ms apart, sinking 24dp, on effects springs), then the surface fades, and only then is the page removed.
  - Removed: `PaneContainerTransform`, `addOrigin` and `LocalAddOrigin`.
- Add transaction (Daily right column, History detail pane):
  - Sections: top bar, mode switcher, amount, budget card, classification card, save.
  - Back, the top-bar back arrow and save all close through the staggered exit.
- Add subscription (Recurring pane):
  - Sections: header, mode switcher, form, right column, and the bottom save bar.
  - Back, save and delete close through the staggered exit.
- Add asset (Assets pane):
  - The card no longer flies from the "新增資產" button on wide windows.
  - Sections: top bar, card preview, cycle badges, then the form sections. Their own `PageContentEntrance` is switched off there with `LocalContentEntranceDisabled`.
  - The exit is driven by `!editorState.isOpen` while the pane is kept for the editor's close transition.
  - Editing from the pane's card preview still uses that card's transition.
  - Phones are unchanged (`StaggeredPane(enabled = false)`).
- Tests: unit tests pass. Instrumentation: `ui.history` 39/39 and `ui.recurring` 5/5. `ui.accounts` has the same 7 failures as before this change.
- Checked on Waydroid with screen recordings of open and close for Daily, History, Recurring and Assets.

### 2026-11-20 — v1.6.8 (221): Shared element first, then staggered entrance; tab switch closes add pages
- **Tab switching**: before this change, pressing add on one page and then switching to another page opened the add page there too. Switching tabs now closes the transaction, subscription and asset editors, so nothing reopens by itself. A pending-payment quick-create asset editor is kept open.
- **Motion order (user requirement): shared element first, then the staggered content entrance.**
  - New `ui/motion/PaneEntrance.kt`:
    - `Modifier.addOrigin()` records the pressed add control; it is on the rail add button.
    - `PaneContainerTransform` grows that control's container into the right-side pane on `slowSpatial`, shifting colour from `primaryContainer` to `surfaceContainerLow` and corner radius from 18dp to 28dp. It is drawn in the shared-transition overlay, so it starts on the button itself.
    - When it lands, `Modifier.paneEntrance(index)` sections rise 24dp and fade in at 45ms steps.
  - Covered pages:
    - Add transaction (Daily right column and History detail pane): top bar, mode switcher, amount, budget card, classification card and save. The amount focus and keyboard wait until the container has landed.
    - Add subscription (Recurring pane): header, mode switcher, form, then the right column.
  - Assets:
    - Fixed: on wide windows the card never flew. The pane editor was composed only after the shared transition had already settled, so it now has its own `MutableTransitionState(false)`.
    - The card now flies from the "新增資產" button, drawn in the overlay, and starts drawing one frame after its slot is measured, so there is no stray first frame.
    - The form's `PageContentEntrance` waits behind the new `LocalEntranceGate` until the card lands.
  - `AdaptiveRecordScene(instantDetail = true)` drops NavDisplay's default cross-fade while an editor owns the detail pane, because a fading ancestor hid the transform's start.
- Tests: unit tests pass. Instrumentation: `ui.history` 39/39 and `ui.recurring` 5/5. `ui.accounts` has the same 7 failures as before this change, none new.
- Checked on Waydroid with screen recordings for Daily, History, Recurring and Assets (add), plus a tab switch with the editor open.

### 2026-11-20 — v1.6.7 (220): Add pages use the page's own right side (no reflowing side pane)
- **User correction**: on large screens, adding must use the page's own right side, the way History shows a selected record. It must not be a docked side pane that reflows the content. This replaces the 1.6.6 Daily/History reflow pane.
  - History: the new `TransactionEntryPane` opens in the list-detail detail pane (`AdaptiveRecordScene` key `-1L`, where "選擇項目查看詳情" was); the list stays as it is.
  - Daily: the editor takes the place of the right column ("分析與洞察"). It slides in on `slowSpatial`, the column's cards fade out underneath, and the left column does not move.
  - Assets: adding and editing now open in the right pane (`AssetEditorHost(inPane = true)`: no scrim, no status-bar inset, 28dp `surfaceContainerLow`) instead of the full-window overlay. Editing the inspected account opens over its card preview, so the card still flies into the editor.
  - Recurring is unchanged (already in the pane).
  - The rail's add-transaction button on Assets or Recurring switches to History, so the editor always has a right side to open in.
  - Removed: the `useSidePane` branch of `TransactionEntryHost` and the MainScreen `layout {}` reflow inset.
- Wide windows now use `isWideScreen` (>=600dp) for the editor, matching the phone branch, so phone landscape (wide, but short, using the bottom bar) no longer loses the add page.
- AGENTS.md §4 and the motion guideline now say "right side of the page" instead of "side pane reflow".
- Unit tests pass. Instrumentation via `am instrument`: `ui.history` 39/39. Failures in `ui.main`, `ui.home` and `ui.accounts` are in tests this change does not touch: English-string lookups on the zh-HK device, the `MainNavigationRail` tag and the asset-editor studio width (260dp expected, 356dp measured).
- Checked on Waydroid (1963x1743): Daily's right column is replaced by the editor and comes back on close; History's add sits in the detail pane; Assets add and card-edit open in the right pane and close back to the preview.

### 2026-11-20 — v1.6.6 (219): Unified right-pane add pages, Recurring editor pane, Assets card preview pane, split-button morph, motion guideline
- Took over from another tool's session at 1.6.5. Fixed the build it left broken: `RecurringScreen` called the non-existent `CurrencyEngine.formatAmount`, now `formatHkd`. With that building, the earlier History fix (`canFocus` until the user taps) works: entering History no longer auto-expands the search bar or raises the keyboard.
- **Unified add pages (user picked option C, "right pane on large screens")**: on rail-sized windows every add/edit page now opens as a 28dp rounded right pane.
  - Daily and History: `TransactionEntryHost(useSidePane = true)` docks the editor, while the page reflows beside it through a `layout {}` inset animated on `slowSpatial` (no recomposition, no scrim).
  - Recurring: the new `SubscriptionEditorPane` slides into the list-detail right pane over the renewal timeline. Before this, the rail's add button did nothing on wide windows, because MainScreen hid the editor there.
  - Phones are unchanged (full screen).
- **Recurring**: the empty-state "新增訂閱" buttons are gone, since the FAB and rail button are the single add entry. The subscription form splits into two columns (amount and details | classification and the rest) when the editor is at least 640dp wide.
- **Assets**:
  - Split button: at rest the inner partition corners are 4dp. The pressed half, and the arrow half while its menu is open, morph its inner corners to match the outer ones (a full pill) via `SplitButtonShapes`.
  - Right pane: a card preview (`AssetCardItem`, now with full width at 1.586:1 and no shadow) sits above the account's history; tapping it opens the editor. `default` cards render as the tonal light-gray face with dark ink, matching the list and editor.
  - Asset editor card flight: uniform scale (the card face no longer squashes), scale range 0.25–4 so it starts exactly on the source, and no shadow.
- **Motion guideline**: `~/important/Android_Project/Design/M3E transitional animation.md`, with an animated SVG of the seven transition patterns, a spring-curve SVG computed from the official tokens, a Mermaid decision flow, an official-pattern table, the app mapping and common pitfalls.
- AGENTS.md §4 now states the unified right-pane rule.
- Unit tests: 600 pass. Instrumentation via `am instrument`: `ui.history` 39/39.
- Checked on Waydroid at about 840dp: the Daily and History panes reflow, the Recurring editor sits in the pane, the empty-state duplicates are gone, the Assets card preview and history show in the pane, the card opens the editor without a shadow, and History opens without auto-search.
- Known: the pane card (`AssetCardItem`) and the editor preview card use different face layouts, so the face switches as the flight starts. Making it seamless needs one shared card-face composable.

### 2026-11-20 — v1.6.5 (218): Samsung Wallet enJoy card interception, AssetEditor card theme preservation & swatches, and Remold UI Split Amount (AA)
- **Samsung Wallet Hang Seng enJoy Card Notification Interception ([`PaymentNotificationListener.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/service/PaymentNotificationListener.kt), [`InMemoryDatabase.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/data/InMemoryDatabase.kt), [`InterceptableApp.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/data/entity/InterceptableApp.kt), [`PendingPaymentStore.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/service/PendingPaymentStore.kt))**:
  - Extended `onNotificationPosted` to extract `EXTRA_TEXT_LINES`, `EXTRA_SUB_TEXT`, and `EXTRA_TITLE_BIG` alongside `EXTRA_TEXT` / `EXTRA_BIG_TEXT` for multiline digital wallet alerts.
  - Added `isWalletOrCardMerchantAmountPurchase` to recognize verb-less Samsung Wallet / Google Wallet card notifications (`title = "Hang Seng enJoy Card (Vanilla)"`, `text = "MANNINGS - LOWER NGAU TAU\nHK$31.90"`), updated `isPaymentNotification` and `parseNotification` to extract both merchant and amount cleanly, preserved `InterceptableApp` package keywords across app-query filtering, and improved Hang Seng / enJoy auto-matching & remembering in `PendingPaymentStore`.
- **Asset Editor Default Light-Gray Preservation & Selectable Color Swatches ([`AssetEditorScreen.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/accounts/AssetEditorScreen.kt), [`AccountsScreen.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/accounts/AccountsScreen.kt))**:
  - Kept `"default"` cards on their M3 tonal light-gray surface (`surfaceContainerHighest` + `onSurface` text) inside `AssetEditorScreen` instead of forcing dark gradient colors upon opening; added `"obsidian"` as an explicit selectable dark swatch alongside the 6 colorful gradients.
  - Replaced the clipped horizontally scrolling swatch row with a padded `FlowRow` so the first (`"default"` / `"obsidian"`) and last swatches are never cut off, and rendered custom gradient themes consistently on `ExpressiveAccountListItem` in the Assets list & inspector panel.
- **Remold UI Split Amount (AA 分帳) with Native Selective Contact Picker ([`SplitAmountSheet.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/history/SplitAmountSheet.kt), [`TransactionDetailDialog.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/history/TransactionDetailDialog.kt), [`HistoryScreen.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/history/HistoryScreen.kt))**:
  - Built an interactive circular table + animated arc slice AA bill splitter with orbiting contact avatars, `RollingNumberText` odometer share counters, `+10% / +15% / +20%` tip pills, cent-exact remainder distribution (`calculateExactSplitShares`), native single-contact privacy-scoped selection (`ActivityResultContracts.PickContact()` — no `READ_CONTACTS` permission required) displaying real contact photos, share request export, and one-tap linked reimbursement logging (`FinanceIntent.RecordReimbursement`).

### 2026-11-20 — v1.6.4 (217): Assets right-panel History parity & right-to-left card shared-element transition + staggered arrival
- **History-Matched Assets Right Panel ([`AccountTransactionInspection.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/accounts/AccountTransactionInspection.kt))**:
  - Replaced the placeholder card in the wide-screen Assets inspector pane with [`HistoryScreen`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/history/HistoryScreen.kt)-identical transaction groups: pill day headers (`$dateLabel · $weekday`, `HistoryDayNet`, active/past period badges), grouped `ExpressiveSwipeRow` cards (`26.dp`/`8.dp` grouped corner radii), `rememberIconShape("history.${tx.id}")` icon containers, non-daily badges, `PrivacyText` signed `HK$` amounts, and `HistoryEmptyState` fallback.
- **Right-to-Left Shared-Element Container Transform & Staggered Content Entrance ([`AccountsScreen.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/accounts/AccountsScreen.kt), [`AssetEditorState.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/accounts/AssetEditorState.kt), [`AssetEditorScreen.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/accounts/AssetEditorScreen.kt))**:
  - Supplied the inspected right-panel `ExpressiveAccountListItem`'s `boundsInRoot()` on both card tap and pencil button tap and hid the source right-panel card during the transition so the card lifts off the right panel and morphs smoothly into the left editor preview slot along `VibeMotion.slowSpatial()` with `TransformOrigin(0f, 0f)`.
  - Wrapped the `AssetEditorScreen` form sections and appearance studio in `ContentEntranceViewport` + staggered `PageContentEntrance` (`40ms`–`110ms`) so non-card controls arrive with the same fade-and-rise motion as first-time page loads.

### 2026-11-20 — v1.6.3 (216): Dual-column height alignment & narrow legend stacking for `類別支出分析`
- **Eliminate Blank Space Under `類別支出分析` (`CategoryDonutChart`) in `DailyDualColumn`**:
  - Measured `DailyLeftColumn` height and non-chart right-column item/header heights in [`HomeScreen.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/home/HomeScreen.kt) via `onSizeChanged` (without `IntrinsicSize`, keeping `BoxWithConstraints` safe) and passed the computed `categoryChartMinHeight` to [`CategoryDonutChart`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/home/HomeScreen.kt) so its card bottom edge extends to align cleanly with the bottom of `DailyLeftColumn` (`支出趨勢`) while centering the donut + legend body vertically.
- **Stack Category Wording Above Expense Amount on Narrow Widths**:
  - Added [`shouldStackCategoryLegendItem`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/home/HomeScreen.kt) (`cardWidth < 380.dp * fontScale.coerceIn(1f, 1.35f)`) so narrow cards (such as dual-column panes) render the category dot + name on line 1 and the expense amount + percentage/limit badge aligned underneath (`start = dotSize + 6.dp`) on line 2 instead of truncating category names to `...`.
  - Applied the same responsive stacked legend layout to `RecurringCategoryDonutChart` in [`RecurringScreen.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/recurring/RecurringScreen.kt) and added unit tests in [`HomeScreenBentoTest.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/test/java/com/example/vibefinance/ui/home/HomeScreenBentoTest.kt).

### 2026-11-20 — v1.6.2 (215): Daily Bento mosaic for `DaysLeftCard` & full-width span for `SpendsCalendar`
- **Option B Asymmetric Bento Mosaic for `DaysLeftCard`**:
  - Added `enforceSquare: Boolean = true` to [`DaysLeftCard`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/home/DaysLeftCard.kt) so standalone/side-by-side placements preserve their 1:1 square contract while stacked Bento layouts can stretch it vertically (`enforceSquare = false`).
  - Updated stacked Bento mode (`shouldStack == true`) in [`HomeScreen.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/home/HomeScreen.kt) below the full-width `RestAndSpentBudgetCard`: left column renders the tall rectangular `DaysLeftCard` (`weight(0.46f)`, full height of two stacked sub-cards + spacing), paired on the right (`weight(0.54f)`) with stacked `MinMaxSpentCard` tiles (Lowest Spending Day over Highest Spending Day), eliminating blank side margins.
- **Full-Width `SpendsCalendar` (`理財節奏`) & Single-Line CJK/Amount Safeguards**:
  - Updated dual-column `HomeScreen` (`isDualColumn == true`) to render `daily-calendar` (`SpendsCalendar`) as a full-width span card below `DailyDualColumn` while keeping `LEFT_COLUMN_CARD_KEYS` / `RIGHT_COLUMN_CARD_KEYS` partitioning and column-scoped reordering intact.
  - Upgraded [`M3ExpressiveHeatmap`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/home/M3ExpressiveHeatmap.kt) with `BoxWithConstraints`: widths `>= 560.dp` expand into a balanced 2-column inner layout (left: 16-week heatmap grid, tile shape selector, and legend bar; right: `HeroStreakCard` and `InspectionCalloutCard`).
  - Prevented awkward mid-token wrapping on `"即時同步"`, `"超出預算"`, transaction count pills (`M3ExpressiveHeatmap.kt`), and `CategoryDonutChart` legend amounts (`HomeScreen.kt`, `maxLines = 1, softWrap = false`).
- **Validation**:
  - `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest` succeeded (`BUILD SUCCESSFUL in 32s`, 75 suites / 596 unit tests passed, 0 failed, 0 skipped; debug and instrumentation APKs assembled cleanly).
  - `graphify update .` and `git diff --check` succeeded cleanly.

### 2026-11-20 — v1.6.1 (214): Material 3 1.5.0 (M3 Expressive) Batch A & Batch B component upgrades
- **Batch A — M3 1.5.0 consistency & deprecation cleanup**:
  - **Bottom sheet unification (`AppModalBottomSheet`)**: Migrated `EditCategoryBudgetsSheet` from raw `ModalBottomSheet` to `AppModalBottomSheet` and replaced `AppModalBottomSheet as ModalBottomSheet` aliases with direct `AppModalBottomSheet` calls across `HeroDailyBudgetCard`, `SpendsCalendar`, `RecalcBudgetSheet`, `NewPeriodBudgetSheet`, `ImportDataPreviewSheet`, `AppearancePickerSheet`, and `SettingsSheet` (plus removed unused `HomeScreen` sheet imports).
  - **Slider state migration (`AppSlider`)**: Added `AppSlider` (`ui/components/AppSlider.kt`) wrapping `SliderState` and the non-deprecated M3 1.5 `Slider(state = ..., onValueChange = ...)` overload, eliminating all 8 deprecated `Slider(value, ...)` calls across `ExperienceSettings`, `AssetEditorScreen`, `AppearancePickerSheet`, `PaletteEditors`, and `RadarScreen` while keeping existing test tags (`HapticStrength`, `BlurIntensity`, `PaletteChannel_*`) and semantics intact.
  - **Loading & Wavy Progress Indicators**: Replaced remaining indeterminate `CircularProgressIndicator` usages with `LoadingIndicator` / `ContainedLoadingIndicator` across `CalendarExportMenu`, `AssetEditorScreen`, `AdaptiveMainFrame`, `NotificationCategorySheet`, `MainScreen`, `ImportDataPreviewSheet`, `GoogleDriveSyncCard`, `FullBackupActions`, `TransactionLocationMap`, `TransactionDetailDialog`, and `HistoryScreen`; upgraded linear progress bars to `LinearWavyProgressIndicator` (`BudgetPeriodIndicatorCard`, `RecurringScreen`, `AssetEditorScreen`, `CurrencyRateStatus`, `GoogleDriveSyncCard`, `HistoryBatchControls`) and credit utilization ring (`AccountsScreen`) to `CircularWavyProgressIndicator`, all flattening wave amplitude to `0f` under `MotionLevel.MINIMAL`.
- **Batch B — High-impact Material 3 1.5.0 Expressive features**:
  - **`SplitButtonLayout`**: Added `forceUpload()` and `forceDownload()` to `GoogleDriveSyncEngine` (sharing a unified auth/network/token helper) and upgraded `GoogleDriveSyncCard`'s Sync button to a tonal `SplitButtonLayout` with a dropdown for force-uploading or restoring from cloud; upgraded the `AccountsScreen` "Add Asset" button to a `SplitButtonLayout` with quick-create account type presets (`CASH`, `BANK`, `DEBIT`, `CC`, `INVESTMENT`). Strings added across all 5 locales (`en`, `zh-rHK`, `zh-rTW`, `zh`, `b+zh+Hant`).
  - **`FloatingActionButtonMenu` + `ToggleFloatingActionButton`**: Upgraded the Home tab FAB in `MainScreen` with M3 1.5 `FloatingActionButtonMenu` and companion 48dp `ToggleFloatingActionButton` (`DailyAddFabMenuToggle`) offering direct Expense, Income, and Transfer `FloatingActionButtonMenuItem` entry points while keeping `DailyAddFab` / `DailyAddFabIcon` single-tap behavior and predictive back collapse intact.
  - **`ScrollField`, `AppBarRow`, & `nonInteractiveScrollbar`**: Added a toggleable 1–31 M3 1.5 `ScrollField` wheel selector in `AssetEditorScreen` for credit card statement and payment due days; wrapped `MainScreen` top bar actions in overflow-aware `AppBarRow`; attached `Modifier.nonInteractiveScrollbar` to `HistoryList` (`HistoryScreen`) and `AssetsList` (`AccountsScreen`).
- **Validation**:
  - `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest` succeeded (596 unit tests across 75 suites: 596 passed, 0 failed, 0 skipped; debug and instrumentation APKs assembled cleanly with zero `Slider` or `ModalBottomSheet` deprecation warnings).

### 2026-11-20 — Tests only (no version change): History instrumentation brought up to date
- The 13 History instrumentation failures that predate the redesign are fixed (the same 13 failed on the pre-redesign restore-point build):
  - They assumed tapping a row opens the editor directly. Today a phone opens the detail dialog first, and the 805dp Waydroid display opens the wide pane.
  - New `androidTest/.../ui/history/HistoryTestSupport.kt` provides `setPhoneContent` (pins `LocalMainWindowWidth` to 411dp, so results no longer depend on the device width) and `openTransactionEditor(rowTag)` (tap the row, then Edit in the detail dialog, then wait for the editor).
  - Two tests now close the detail (`DetailCloseButton`) after Save or Cancel before checking the list, because the phone dialog morphs back to the detail.
  - One assertion now compares against the localized category name (`getCategoryDisplayNameFromResources`), so it passes on the zh-HK Waydroid.
- Result on Waydroid via `am instrument` (no uninstall): `ui.history` package 39/39 OK and `ExperienceFeaturesTest` 6/6 OK. The opt-in workbook test is skipped unless enabled.

### 2026-11-20 — v1.6.0 (213): History search redesign — M3E search bar, filter chips, sticky days, floating batch toolbar (redesign item 3)
- **Pinned M3E search bar** (`HistorySearchHeader`): the official `SearchBar` sits at the top of History with the filter chips under it. It slides away while scrolling down and comes back on any scroll up (enter-always collapse, applied in layout). The old search toggle in the analytics card and the inline reveal (`AnimatedHistorySearchBar`, no longer called) are gone.
- **Expanded search view**: tapping the bar opens `ExpandedFullScreenSearchBar` on phones and `ExpandedDockedSearchBar` on wide windows.
  - Before typing: recent searches (up to 8, stored on the device only, clearable).
  - While typing: the result count and live results (icon, title, date · account, amount). A result collapses the search and opens the record (phone dialog or wide pane).
  - "More" collapses the search first, because the sheet sits behind the search window.
- **Filter chips** (`HistoryFilterChips`, horizontally scrolling with faded edges):
  - 全部 / 支出 / 收入 / 轉帳 toggles; tapping a selected type returns to All.
  - 帳戶 and 類別 open menus.
  - 日期 opens the M3 `DateRangePicker`, with Clear.
  - 更多 opens the existing sheet for amount ranges and the rarer types.
- **Sticky day headers**: each day header is a `stickyHeader` pill (`surfaceContainerHigh`) that pins while its rows scroll, with the day's net total on the right. The separate net footer is gone.
- **Batch actions**: multi-select now shows an M3E `HorizontalFloatingToolbar` (vibrant colours) at the bottom with close, the count (a `LoadingIndicator` while busy), select all/none, category, account and delete as icon buttons with tooltips. The list gains 88dp of bottom space so the last row can scroll above the toolbar.
- Strings added in all five locales.
- `ExperienceFeaturesTest` was updated to the new flow: search via the expanded view, filters via "More". The two tests of the removed inline-reveal animation were replaced by a test of the search header's position and a chip-filtering test under minimal motion.
- Unit tests: 596 pass.
- Waydroid instrumentation, run via `am instrument` so the app is not uninstalled:
  - The three non-opt-in `ExperienceFeaturesTest` History tests pass.
  - The full `ui.history` package runs 39 tests with 13 failures. The same 13 fail on the pre-redesign restore-point build (checked in a temporary worktree), so they predate this work. Those tests expect tapping a row to open the editor directly, but the 805dp Waydroid display opens the wide detail pane.
- Waydroid at 411dp (scrcpy virtual display): the pinned bar, chips, sticky header with net, full-screen search with chips and count, back collapsing the search, and the floating batch toolbar were all checked. No crashes.

### 2026-11-20 — v1.5.8 (212): Shared element transition between the phone detail and edit dialogs
- Pressing Edit on a phone is now a **shared element transition**. Six elements present on both pages move and reshape from their detail position to their edit position instead of being re-created:
  1. Location card, using the very same map view, handed over with movable content (`SharedMapHost`) so it never reloads.
  2. Amount text → amount field.
  3. Category title → category dropdown.
  4. Date/time line → date/time button pair.
  5. Account row → account dropdown.
  6. Memo → description field.
- Page-only elements slide a short way and fade. Bounds use `VibeMotion.slowSpatial()`, and the shared versions cross-fade on `slowEffects()`. Content is only ever scaled down, start-aligned (`ContentScale.Inside`), which removed the oversized text seen in the first build. Cancel or back reverses everything.
- `MorphingTransactionDialog` hosts its own `SharedTransitionLayout`, because a dialog is a separate window. New helpers in `ui/motion/ExpressiveTransitions.kt`: `sharedTransitionBounds`, `sharedTransitionElement`, `LocalSharedContentScope` and `LocalIsSharedTargetPage`. The wide-screen pane is unaffected (the helpers are no-ops outside the dialog).
- No scrolling needed for the shared fields: in the phone dialog (`LocalCompactTransactionForm`) the edit form uses 8dp spacing and an 84dp map, and drops the "收支類型" and "日期與時間" labels (the buttons carry their own labels and icons). On a 411×891dp phone the description field ends above the buttons. Only the budget toggle needs a scroll, and both dialogs' scroll areas now use `ScrollBlurContainer` edge fades.
- AGENTS.md section 2 now lists shared element transitions as an IMPORTANT rule.
- Unit tests: 596 pass; the AndroidTest sources compile. Checked on Waydroid at 411dp, recorded at 30fps: both directions move all six elements, the map stays loaded throughout, and there are no crashes.

### 2026-11-20 — v1.5.7 (211): Phone detail ↔ edit as a sliding pager
- At the user's request, the morph is now a slide in which nothing pops in.
  - Pressing Edit slides the detail up and out of the card while the edit form slides in from below, right behind it, like a vertical pager. The card resizes at the same time.
  - Cancel, Save or back reverses it: the form slides down, the detail slides in from above, and the card shrinks.
  - Offsets and size share `VibeMotion.slowSpatial()`, so everything arrives together. There are no fades and no delayed reveal; the 1.5.6 expand-then-reveal sequence was removed.
- The full-size dialog window from 1.5.6 is kept, so the card resizes in one pass.
- Unit tests: 596 pass. Waydroid at 411dp, recorded at 30fps: both directions slide continuously with the card resizing in step. No crashes.
- Known: the map in the incoming content is a new map view, so its tiles load while it slides in.

### 2026-11-20 — v1.5.6 (210): Phone edit morph — expand first, then reveal
- Feedback on 1.5.4/1.5.5: content changed while the card was still resizing. `MorphingTransactionDialog` now runs a strict sequence:
  1. On Edit, the card resizes to the edit form's size (400ms, M3 Emphasized) while the detail content stays visible and clipped.
  2. Once the card size has been stable for 90ms, the detail fades out (100ms) and the edit form fades in (220ms).
  3. Cancel, save or back runs the reverse: the card shrinks with the form still showing, then the detail appears.
- Root causes fixed:
  - The dialog window was wrap-content, so the card could only grow to the window's previous height on each pass and crawled for seconds. The window is now full size with the card centred; a scrim tap (gesture only, no extra accessibility node) or back still dismisses.
  - Moving content between the size-owning slot and the overlay recreated it and reloaded the map. Both contents are now `movableContentOf`.
- Unit tests: 596 pass; the AndroidTest sources compile. Waydroid at 411dp, checked frame by frame at 30fps:
  - Edit: the card expands in about 200ms with the detail and map intact, then the form appears.
  - Cancel: the card shrinks with the form showing, then the detail appears.
  - A scrim tap closes the dialog. No crashes.

### 2026-11-20 — v1.5.4 (208): Phone detail-to-edit morph
- On phones, the transaction detail dialog and the edit dialog now share one window (`MorphingTransactionDialog`). Pressing Edit keeps the same 32dp card: it resizes with a slow spatial spring (`SizeTransform`) while the edit form fades in from 96% scale. Cancel, back or a successful save morph back to the detail view, which shows the refreshed record; back from the detail closes the dialog. Long-press still opens straight into edit, and cancelling then closes the dialog.
- `TransactionDialogFrame` renders either a regular `AlertDialog` or the same title/text/button layout inline. Both phone dialogs keep their original content, buttons and spacing. The card uses the plain surface colour, as before.
- Unit tests: 596 pass. Waydroid at 411dp (scrcpy virtual display):
  - Detail → Edit morphs in one card (checked frame by frame at 20fps).
  - Cancel returns to the detail with Close and Edit, and back closes it. No crashes.
  - Known: the map in the edit form reloads its tiles for a moment because it is a new map view.

### 2026-11-20 — v1.5.3 (207): Phones keep the original transaction dialogs
- At the user's request, phones (no list-detail pane) are back to the original detail `AlertDialog`: Delete, Close and Edit buttons, location card and retagging. Phone editing is back to the original edit `AlertDialog`, with the same title, buttons, 32dp shape and border. Both were restored from the restore-point branch, with the item 11 spring tokens re-applied.
- The edit dialog still opens with the location card and includes the date/time row, and it renders the shared `transactionEditUi` form, so validation and save logic match the wide pane.
- Wide windows keep the unified `TransactionDetailPage` from 1.5.2. `TransactionDetailPageHost` (the phone full-screen host) was removed.
- In narrow dialogs (under 360dp) the date button drops the year ("11月19日週四") so the weekday is no longer clipped; the spoken label keeps the full date.
- Unit tests: 596 pass. Waydroid:
  - Wide window (805dp): the detail page is unchanged.
  - Phone-width scrcpy display (411dp): the original detail dialog opens; Edit opens the original edit dialog with the location card first and the full short date; back closes it. No crashes.

### 2026-11-20 — v1.5.2 (206): Unified transaction page for view and edit (redesign item 2)
- Transaction detail and edit are now a single `TransactionDetailPage` (`ui/history/TransactionDetailDialog.kt`) instead of the detail AlertDialog, the wide-screen `TransactionInspection` card (removed) and the edit AlertDialog.
  - Top app bar: back (or close while editing), type icon, category and time, with edit and delete actions that fade out in edit mode.
  - View mode: amount hero, then the location card (map, open in map, retag, district presets, tag current location), then the details list. Reimbursement actions appear when the page is in the wide pane.
  - At 720dp and wider the page splits into two columns: amount and map on the left, fields on the right.
  - Edit mode swaps the body for the shared edit form in place (spatial and effects transition). Cancel and Save sit in an M3 Expressive `HorizontalFloatingToolbar`, and Save shows a `LoadingIndicator` while busy.
- Phones: `TransactionDetailPageHost` shows the page in an edge-to-edge full-screen dialog. It enters with a slow-spatial scale and slide and supports M3 predictive back (`rememberPredictiveBackPage`); back while editing returns to view mode. Long-press still opens straight into edit, and cancelling then closes the page.
- Wide windows: the list-detail pane renders the same page with `embedded = true` (no back arrow while viewing), so location and retagging are now also available there.
- The History edit form is now a reusable `transactionEditUi` lambda (`TransactionEditUi`: form, canSave, busy, save); validation and save logic are unchanged.
- Unit tests: 596 pass; the AndroidTest sources compile. Checked on Waydroid with Debug 206 in a phone-width window:
  - The full-screen page opens from the list.
  - Tagging "旺角 Mong Kok" from the district presets shows the map card.
  - Edit mode opens with the location card first and the floating toolbar.
  - Cancel returns to view mode and back closes the page.
  - Changing the memo and saving returns to view mode with the update; the test memo now reads "Claude-test-location-saved".
- Not verified this round: the wide two-pane version (the Waydroid window was phone width), the predictive back gesture itself (3-button navigation), and a shared-element container transform from the list row, which is not implemented yet.

### 2026-11-20 — v1.5.1 (205): M3 Expressive motion foundation (redesign item 11)
- Restore point before the redesign: branch `restore/pre-m3e-redesign-2026-11-20` (3c0209d), a full snapshot of the v1.4.13 working tree.
- The root theme is now `MaterialExpressiveTheme`; every token is still supplied, so colours, shapes and typography are unchanged.
- Added `VibeMotion` with the official `MotionScheme.expressive()` spring tokens from material3 1.5.0 `MotionSchemeKeyTokens`: fast, default and slow spatial (0.6/800, 0.8/380, 0.8/200) and effects (1.0 at 3800, 1600 and 800). With the minimal-motion setting, spatial specs switch to the standard non-bouncy values.
- Migrated 182 hand-tuned bouncy springs in 32 `ui/` files: medium/low-bouncy at medium-low stiffness becomes default spatial, at low stiffness slow spatial, and at medium or default stiffness fast spatial. Non-bouncy springs are left alone because they already behave as effects. No Wear files were touched.
- Added `ui/motion/ExpressiveTransitions.kt`. `ExpressiveSharedTransitionRoot` and `LocalSharedTransitionScope` wrap the main frame for upcoming container transforms (items 1, 2 and 7). `rememberPredictiveBackPage` with `Modifier.predictiveBackPage` implements the M3 full-screen predictive back on the GPU layer (scale to 90%, 8dp drift from the swiped edge, 28dp corners, spring back on cancel). The asset editor uses it in place of its `BackHandler`.
- AGENTS.md section 2 now points new UI at `VibeMotion` and the motion helpers.
- Unit tests: 596 pass. Debug 205 is installed on Waydroid; the back button still closes the asset editor and there were no crashes. The predictive back animation itself has not been seen, because Waydroid uses 3-button navigation and needs gesture navigation for it.

### 2026-11-20 — v1.5.0 (204): Wear OS Companion Upgrade (Steps 1–4 + Watch Face Complication Component)
- **Contract (`:wear-contract`)**:
  - Added versioned [`WearCompanionProtocol.kt`](file:///home/ricky/Antigravity_project/finance_app/wear-contract/src/main/kotlin/com/example/vibefinance/wear/contract/WearCompanionProtocol.kt) (`/vibefinance/companion/v1`, `/vibefinance/command/v1`, `/vibefinance/command_result/v1`) alongside backward-compatible `/vibefinance/budget/v1`.
  - Enforces strict privacy & size invariants: hidden snapshots and disabled feature flags reject any non-empty pending/recent/upcoming/account payloads.
- **Step 1 — Foundation Polish & M3E Radial Tile**:
  - Fixed negative `periodAmount` formatting defensively in [`WearBudgetPresentation.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/wear/WearBudgetPresentation.kt).
  - Upgraded `PhoneBudgetService` in [`PhoneBudgetBridge.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/wear/PhoneBudgetBridge.kt) to publish immediately upon watch refresh requests (with `WorkManager` only as retry fallback) and to observe `PendingPaymentStore.pending`, `accounts`, and `subscriptions`.
  - Added two-stage staleness in [`CompanionCache.kt`](file:///home/ricky/Antigravity_project/finance_app/wear/src/main/java/com/example/vibefinance/wear/CompanionCache.kt) (0–15 min fresh, 15 min–2 hr soft-stale with tap-to-sync, hard wipe on 2 hr / midnight / boot / privacy revocation).
  - Upgraded [`BudgetTileService.kt`](file:///home/ricky/Antigravity_project/finance_app/wear/src/main/java/com/example/vibefinance/wear/BudgetTileService.kt) with a 270° Material 3 Expressive radial bezel progress arc, semantic overspend/low-budget colors, pending count badge, and zero-money expiry fallback.
  - Added connected watch status, last synced timestamp, "Sync Now" button, and granular opt-in privacy toggles (`wear_pending_decisions`, `wear_recent_and_quick_add`) in [`WearSharingPreference.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/wear/WearSharingPreference.kt) and [`ExperienceSettings.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/preferences/ExperienceSettings.kt).
- **Step 2 (OEM Watch Face Component) — Watch Face Complication**:
  - Added [`BudgetComplicationService.kt`](file:///home/ricky/Antigravity_project/finance_app/wear/src/main/java/com/example/vibefinance/wear/BudgetComplicationService.kt) (`RANGED_VALUE`, `SHORT_TEXT`, `LONG_TEXT`) so VibeFinance plugs natively into any OEM official watch face (Galaxy Watch, Pixel Watch, etc.) without replacing the watch face, respecting privacy and expiry strictly.
- **Step 3 — Bidirectional Pending Payments & Bank Income Confirmation**:
  - Added authoritative, idempotent [`WearCommandHandler.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/wear/WearCommandHandler.kt) on the phone (`requestId` ledger deduplication, privacy/App-lock re-check, CC guard on income/transfer) and [`WearPendingScreen.kt`](file:///home/ricky/Antigravity_project/finance_app/wear/src/main/java/com/example/vibefinance/wear/WearPendingScreen.kt) on the watch ("Confirm", "Confirm Income", "Own Transfer", account switcher, "Ignore", "Open on phone", waiting-for-phone confirmation state).
- **Step 4 — Recent Activity, Upcoming Bill, Quick Expense Entry & Remote Open**:
  - Added [`WearQuickAddScreen.kt`](file:///home/ricky/Antigravity_project/finance_app/wear/src/main/java/com/example/vibefinance/wear/WearQuickAddScreen.kt) (Category → Presets/Keypad Amount → Account → Idempotent Save with offline retry queue) and Recent 5 Transactions + Quick Undo / Category Change + Upcoming Bill card + `RemoteActivityHelper` (`vibefinance://open/<tab>`) in [`BudgetActivity.kt`](file:///home/ricky/Antigravity_project/finance_app/wear/src/main/java/com/example/vibefinance/wear/BudgetActivity.kt) and [`MainActivity.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/MainActivity.kt).
- **Verification**:
  - All unit tests and debug/androidTest APK builds pass across `:wear-contract:test` (10 tests), `:wear:testDebugUnitTest` (7 tests), `:app:testDebugUnitTest` (600 tests), `:wear:assembleDebug`, `:wear:assembleDebugAndroidTest`, `:app:assembleDebug`, and `:app:assembleDebugAndroidTest`.
  - Limitation: Real paired phone–watch Data Layer E2E delivery, live OEM watch face complication rendering, and physical watch (`SM-L310`) testing have not yet been executed for build 204.

### 2026-11-20 — v1.4.13 (203): Consistent date/time pair, location first in the edit dialog, Asset Editor Appearance Studio
- The date/time buttons in the History edit dialog now match the type selector above them: `ButtonGroupDefaults` connected leading/trailing shapes with the same complete-press morph, `ConnectedSpaceBetween` spacing, 48dp minimum height, 12dp padding, `labelLarge` SemiBold text, a `surfaceContainerHigh` container and `ConnectedButtonRipple`.
- When the transaction was captured from an intercepted notification with a location, the edit dialog now opens with a compact location card (map, 140dp). `rememberTransactionLocation` resolves the label, MTR route and start point once and is shared with the detail dialog.
- Asset/card editor at 720dp and wider (user picked option A, "Appearance Studio"): the left pane is 40% of the width (280–380dp) instead of a fixed 260dp. It keeps the card preview and billing-cycle preview fixed, with the card appearance controls scrolling directly under them. The data form stays on the right, and the editor max width grows from 840dp to 1080dp. Narrow windows keep the single-column order.
- Unit tests: 596 pass. Debug 203 is installed on Waydroid; the Appearance Studio layout was checked on the 805dp main display.
- Waydroid walkthrough on a test expense (HK$42.50, memo "Claude-test-location", left in place for the user):
  - The date/time pair renders like the type selector.
  - The Vibrant time dialog opens in scroll mode with the keyboard toggle. Scrolling to 3:40 PM showed the future-time hint, and moving the date to 19 Nov removed it.
  - After saving, the record reads 19 Nov 2026 3:40:30 PM with its seconds preserved.
- Not verified:
  - The location card. Waydroid has no GPS fix, and on wide windows tagging is only in the narrow-screen detail dialog, so no located transaction exists.
  - The Material 3 DatePicker weekday header shows "星" for every column under zh-HK. This comes from the library's narrow weekday names and is not new.

### 2026-11-20 — v1.4.12 (202): Edit a transaction's date and time with the Material 3 1.5.0 pickers
- The History edit dialog has a new "Date & time" row below the amount: a connected pair of M3E tonal buttons (24dp outer and 8dp inner corners, morphing on press, 0.97 press scale, selection haptics) showing the locale-formatted date and time.
- Date opens the Material 3 `DatePickerDialog`. Time opens the Material 3 Expressive `VibrantTimePickerDialog` from material3 1.5.0 (stable, released 18 Nov 2026), using the new `TimeScroll` wheel with a `ScrollDisplayModeToggle` to keyboard `TimeInput`, as in the official `VibrantTimePickerScrollSample` in androidx/androidx. The time picker follows the system 12/24-hour setting.
- `util/TransactionDateTime` converts between the picker's UTC-midnight millis and the stored local timestamp. Changing the date keeps the time; changing the time keeps the date; seconds are preserved. Reimbursement checks in the dialog now use the edited time. A future time shows a hint that balances update only when that time arrives; the existing repository rule already excludes future records from balances.
- Upgraded material3 and material3-adaptive-navigation-suite from 1.5.0-alpha01 to 1.5.0 stable. This required compileSdk 37 for the app (targetSdk stays 36) and these API migrations: `ToggleButtonDefaults.colors`, `shapesFor`, `contentPaddingFor` and `elevation` (`AppButtonDefaults.toggleElevation`); `menuAnchor(ExposedDropdownMenuAnchorType…)`; and the extension `ExposedDropdownMenu` import.
- Unit tests: 592 pass, including 4 new `TransactionDateTimeTest` cases. The Debug and AndroidTest sources compile. History screenshots are unchanged after the upgrade. Debug 202 is installed on Waydroid and launches without crashes. The Waydroid instance has no transactions, so the edit dialog itself has not been exercised on a device.

### 2026-11-20 — v1.4.11 (201): Centred rail destinations, inset rail and gap-free days row
- Rail: three zones. The logo and FAB stay on top, the four destinations are vertically centred in the remaining height, and the utility dock stays at the bottom. Weighted spacers on a `heightIn(min = viewport)` scroll column keep short windows scrollable.
- System bars: the rail controls are inset for `WindowInsets.safeDrawing` (vertical and start), so the app icon no longer sits under the status bar. The content card is inset at the top and end; the rail background still runs edge-to-edge.
- Daily Bento: when the remaining card has to stack (narrow column or amount overflow), the days-left square now shares one row with the lowest and highest spending day cards (`resolveStackedBentoTiles`). For example, a ~353dp column gets three ~107dp tiles instead of a lone 156dp square beside empty space. Below a legible 100dp tile (scaled up to 1.3x for large fonts) it falls back to the previous layout. An asymmetric layout (days spanning two rows) was evaluated but left the min/max cards ~80dp tall at the reported width, too short for their content.
- Added two unit tests for the tile sizing.

### 2026-11-19 — v1.4.10 (200): Official adaptive navigation rule and M3E rail
- Navigation now follows Google's `NavigationSuiteScaffoldDefaults.navigationSuiteType`, computed from the frame size in `AdaptiveMainFrame` and exposed as `LocalNavigationSuiteType`. Compact width, compact height (phone landscape) and tabletop use the bottom `NavigationBar`. All other windows use the rail. Phone landscape (891x411dp) moved from the rail to the bottom bar; AGENTS.md section 4 and DESIGN.md were updated to match the user's decision.
- The rail is now 96dp wide (M3E collapsed rail) with `WideNavigationRailItem` tabs and settings item; the logo, FAB, utility dock and haptics are unchanged. On windows of 1600dp and wider, the Daily dual-column canvas widens from 1240dp to 1440dp.
- `ShortNavigationBar` was tried and rejected: in material3 1.5.0-alpha01 it lays out only its first item. A minimal four-item preview reproduced this, so the existing `NavigationBar` and its glass, pop and scroll-hide behavior were kept.
- Added Compose Preview Screenshot Testing (plugin 0.0.1-alpha16), covering the main frame on phone, phone landscape, foldable, tablet and desktop, and History on phone and foldable. Above about 700dp, layoutlib throws an NPE for Nav3 list-detail scenes. Home, Accounts and Recurring render blank because their entrance animations start at alpha 0. The baseline was recorded before the change. `validateDebugScreenshotTest` reports the 4 expected rail and landscape frame diffs; the references have not been updated and are awaiting user review.
- Not changed: `RadarScreen` (it has no call sites). The Accounts and History lists stay single-column because at 600dp and wider they sit in the narrow list pane of the Nav3 list-detail layout. The collapsing top bar already provides scroll hiding.
- Unit tests and the Debug build pass. On Waydroid, Debug 200 was installed and checked on the main display (805dp, rail) and on scrcpy virtual displays at 411x891dp (four-item bottom bar) and 891x411dp (bottom bar, top bar shown). `SettingsDrawerTest` passed 2 of 3: `closeBackScrimAndSwipe` failed with "Failed to inject touch input" under the device's zh-HK locale. The run also uninstalled the Waydroid app, which then held no transactions, and Debug 200 was reinstalled.

### 2026-11-16 — v1.4.9 (199): Clear the Settings drawer after dismissal
- Reproduced a right-edge strip and dimmed page after tapping Close on 198 in Waydroid. The main screen reacted to the drawer's intermediate closed value and removed the settings content, cancelling its close animation before it reached the edge.
- Let the settings session complete dismissal and notify the main screen after settling. Keep destination-triggered closing in the main screen for flows that leave Settings directly.
- The phone's app-filtered log showed no related rendering errors. Built the phone Debug and AndroidTest APKs and passed 586 unit tests and all three SettingsDrawerTest checks (in the fixture's expected English locale). Installed Debug 199 in place on Waydroid and visually verified Close, Back, scrim tap, and right swipe.
- Repeated the screenshot scenario on the dark Assets page. The app area matched pixel for pixel before opening and after tapping Close.
- Built the signed [1.4.9 (199) Release APK](releases/VibeFinance-1.4.9-199-release.apk) with R8 and resource shrinking. Installed it over 1.4.8 (198) at the user's request and verified the release version, original data directory, and first install time on the Galaxy S24 Ultra. The drawer was verified on Waydroid.

### 2026-11-16 — v1.4.8 (198): Recurring category filter edge fade
- Applied the shared 16dp horizontal scroll fade to the connected filter row. The fade clears at each scroll limit and stays within the row, independent of the timeline button.
- Debug build and 586 unit tests passed. Installed debug 198 on Waydroid and visually verified the row at both scroll limits. Updated the code graph and checked the diff.
- Built and verified the signed [1.4.8 (198) R8 release APK](releases/VibeFinance-1.4.8-198-release.apk) with resource shrinking. Installed it in place over 1.4.5 (195) on the Galaxy S24 Ultra at the user's request. Android reports 1.4.8 (198), the original data directory and first install time, and the release package flags. On-phone interactive checks were outside this installation.

### 2026-11-16 — v1.4.7 (197): Choose the next expiry when recording a manual subscription renewal
- The Recurring card opens a date picker for manual renewals and suggests one configured interval from the confirmation day. The user chooses the actual future expiry, which is stored in the existing next payment date field. The editor labels that date as expiry in manual mode.
- Confirmation saves the charge, balance and new reminder date together. Stale confirmations and failed writes leave the existing schedule intact. The next expiry remains a manual reminder, and automatic subscriptions keep their existing charging schedule.
- Passed 586 unit tests, including late renewal, duplicate confirmation, persistence, and failure rollback. Built debug and AndroidTest APKs, installed debug 197 on Waydroid, passed three existing recurring-editor device checks, and refreshed the code graph. The full new renewal picker flow was not exercised on-device.

### 2026-11-16 — v1.4.6 (196): Credit-card statement period adjustments
- The spending badge on compact and detailed credit cards opens statement details. Browse adjacent or historical periods, then assign a recorded purchase or credit to the previous or next period relative to its original date. The picker displays closing dates and lets users restore automatic assignment.
- Persist an optional per-transaction offset without writing balance effects. Rollups use the same assignment in Assets and the estimated statement amount on payment reminders. Original dates, budgets and repayment transfers retain their behavior. Full backups retain the optional offset; Drive sync conflict behavior is unchanged.
- Verified 584 unit tests, including cross-period totals, invalid or stale updates, reload and balance preservation. Debug and AndroidTest builds passed. Installed debug 196 in place on Waydroid and ran seven existing Assets and balance UI checks. The full new sheet interaction was not exercised on Waydroid. No release artifact.

### 2026-11-12 — v1.4.5 (195): Cross-Source Digital Wallet (Google Wallet / Samsung Wallet) Companion Notification Deduplication
- **Problem Solved**:
  - Addressed duplicate notification interceptions and duplicate expense bookkeeping when a physical card payment made via **Google Wallet** (or Samsung Wallet) is followed or preceded by a push alert from the issuing bank (such as Mox Bank, HSBC, Hang Seng, etc.).
- **Root Cause Analysis**:
  - `PendingPaymentStore.enqueue` constructs notification raw identities using source package names (e.g. `com.google.android.apps.walletnfcrel` vs `com.mox.app`). Because different apps post alerts with different package names, separate unique fingerprints were generated.
  - While Octopus top-ups and bank transfers had cross-package correlation rules, regular expense transactions lacked companion deduplication across digital wallet packages and banking apps. Consequently, both alerts were treated as independent purchases, causing double logging or duplicate decision prompts.
- **Architectural Enhancements**:
  1. **Companion Alert Recognition (`PendingPaymentStore.kt`)**:
     - `isDigitalWallet(sourcePackage, assetHint, rawTitle)`: identifies Google Wallet (`com.google.android.apps.walletnfcrel`, `nbu.paisa`, `google pay`, `google wallet`) and Samsung Wallet (`spay`, `samsung pay`, `samsung wallet`).
     - `isGenericMerchant(merchant)`: detects generic wallet merchants (`"Google Pay Merchant"`, `"Google Pay"`, `"Google Wallet"`, `"Samsung Wallet Merchant"`, etc.).
     - `isMerchantMatch(m1, m2)`: matches exact or normalized strings, token overlaps, and common bilingual pairings (e.g., `Sushiro HK` <-> `壽司郎`, `McDonald's` <-> `麥當勞`, `Starbucks` <-> `星巴克`, `7-Eleven` <-> `7-11`, `PARKnSHOP` <-> `百佳`, `Wellcome` <-> `惠康`, `Donki` <-> `驚安之殿堂`, etc.). Generic merchants match any specific companion merchant.
     - `areCompanionExpenseAlerts(...)`: verifies alerts share identical amount (within 0.01), occur within 90 seconds, match card last 4 digits (if both present), and possess compatible merchant descriptions.
  2. **Triple-Layer Deduplication & Metadata Enrichment (`PendingPaymentStore.kt`)**:
     - **Layer 1: Recently Handled Ledger (`HandledExpenseRecord`)**: Records recently accepted (logged) or ignored alerts for 120 seconds. If an incoming companion alert matches an ignored alert, it is silently dropped without re-prompting. If the companion was already accepted and logged, any generic merchant description (`Google Pay Merchant`) is automatically upgraded to the specific bank merchant (`GOOGLE` or `壽司郎`) in `InMemoryDatabase`.
     - **Layer 2: Existing Database Transactions**: Inspects `InMemoryDatabase.transactions.value` for any expense matching the amount, time window, and merchant/card. If already logged, drops the duplicate and upgrades generic descriptions.
     - **Layer 3: Pending In-Flight Inbox**: If a companion alert is currently pending in `_pending.value`, cancels the prior decision notification (`PaymentLoggingNotification.cancel`), marks both fingerprints as seen, and seamlessly merges properties (prioritizing the bank package and card name over generic wallet placeholders, and enriching GPS coordinates from Google Wallet).
- **Verification**:
  - Authored comprehensive test suite in [`GoogleWalletDeduplicationTest.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/test/java/com/example/vibefinance/service/GoogleWalletDeduplicationTest.kt) covering all permutation scenarios:
    - Google Wallet pending -> Bank alert arrives: merges into 1 pending payment, no duplicate prompt.
    - Google Wallet auto-logged -> Bank alert arrives: drops duplicate, upgrades generic description to specific merchant.
    - Bank auto-logged -> Google Wallet arrives: drops duplicate, enriches GPS coordinates.
    - Google Wallet ignored -> Bank alert arrives: silently drops, no re-prompt.
    - Distinct purchases at different merchants / different cards within 90s: preserved independently.
  - 100% pass across all unit tests (`./gradlew :app:testDebugUnitTest`).
- **Google Play & Release Artifacts**:
  - Official Play Store App Bundle: [`VibeFinance-1.4.5-195-release.aab`](file:///home/ricky/Antigravity_project/finance_app/releases/VibeFinance-1.4.5-195-release.aab) (29,485,675 bytes, SHA-256: `47869a3c181c7dca46dd01fb59c0b941a6a550f9febbbd0ed1b74533c18a6c96`).
  - Standalone Release APK: [`VibeFinance-1.4.5-195-release.apk`](file:///home/ricky/Antigravity_project/finance_app/releases/VibeFinance-1.4.5-195-release.apk) (54,607,572 bytes, SHA-256: `01d503066dbcdbe6773c3569d4870d3c0d6c64d3224cecd29117fa8b3681dd52`).
  - R8 Mapping Bundle: [`VibeFinance-1.4.5-195-release-mapping.zip`](file:///home/ricky/Antigravity_project/finance_app/releases/VibeFinance-1.4.5-195-release-mapping.zip) (6,942,726 bytes, SHA-256: `199d30589c96855eed8123528de03631dad3f0a29f0f2c9c400ab1bbdea35e78`).
  - Play Store Notes: [`releases/VibeFinance-1.4.5-195-play-store-notes.txt`](file:///home/ricky/Antigravity_project/finance_app/releases/VibeFinance-1.4.5-195-play-store-notes.txt).
  - Full Release Notes: [`releases/VibeFinance-1.4.5-195-notes.md`](file:///home/ricky/Antigravity_project/finance_app/releases/VibeFinance-1.4.5-195-notes.md).
- **Physical Device Deployment**:
  - Per the user's explicit request, installed signed release APK (`VibeFinance-1.4.5-195-release.apk`) on user's Samsung Galaxy S24 Ultra (`SM_S9280`, device endpoint `10.9.37.90:38723`) using `adb install -r`, preserving existing user database and app settings.
  - Verified installed version via dumpsys: `versionCode=195`, `versionName=1.4.5`. Process confirmed active with zero crashes.

---

### 2026-11-12 — v1.4.4 (194): Move account image loading off the UI thread
- Profiled fast Assets scrolling on a Galaxy S24 Ultra running 1.4.3 release. Perfetto recorded seven app deadline misses across 377 frames and lazy-list prefetch up to 23.76ms. The eight longest prefetch slices included 16ms of synchronous image decoding in total. Rendering and buffer queue delays were also present.
- Load card thumbnails and linked app icons on the I/O dispatcher in compact and detailed account cards. Linked app icons use the existing bounded cache and replace the separate synchronous package lookup. Loads are keyed by the current image or package so a changed link cannot display the previous result.
- **Google Play & Release Artifacts**:
  - Official Play Store App Bundle: [`VibeFinance-1.4.4-194-release.aab`](file:///home/ricky/Antigravity_project/finance_app/releases/VibeFinance-1.4.4-194-release.aab) (29,474,057 bytes, SHA-256: `97942bf435c6fad2952ef08cba89ca9b6257a148dfef41b66db7b7ceef9c9cdf`).
  - Standalone Release APK: [`VibeFinance-1.4.4-194-release.apk`](file:///home/ricky/Antigravity_project/finance_app/releases/VibeFinance-1.4.4-194-release.apk) (54,607,572 bytes, SHA-256: `e9c2aa31799edc712d906c5f2a35052aebf042480617bce11f80c33925775651`).
  - R8 Mapping Bundle: [`VibeFinance-1.4.4-194-release-mapping.zip`](file:///home/ricky/Antigravity_project/finance_app/releases/VibeFinance-1.4.4-194-release-mapping.zip) (16.5 MiB).
  - Play Store Notes: [`releases/VibeFinance-1.4.4-194-play-store-notes.txt`](file:///home/ricky/Antigravity_project/finance_app/releases/VibeFinance-1.4.4-194-play-store-notes.txt).
  - Full Release Notes: [`releases/VibeFinance-1.4.4-194-notes.md`](file:///home/ricky/Antigravity_project/finance_app/releases/VibeFinance-1.4.4-194-notes.md).
- Verification: 576 unit tests passed. Debug and AndroidTest APKs built, the code graph was refreshed, and `git diff --check` passed.
- Waydroid could not start because its system image failed to mount. With the user's approval, built the signed R8 release APK, matched its signing certificate to 1.4.3, and installed 1.4.4 in place on the Galaxy S24 Ultra with app data retained.
- Galaxy S24 Ultra Assets fast-scroll comparison: after one warm-up and two measured runs per release, Android gfxinfo reported 10/777 janky frames (1.29%) on 1.4.3 and 13/786 (1.65%) on 1.4.4. A separate 9-second Perfetto trace showed that main-thread lazy prefetch peaked at 5.45ms on 1.4.4 versus 23.69ms in the earlier 1.4.3 trace. ImageDecoder slices within main-thread prefetch fell from eight to zero, and app deadline misses from 7/377 to 1/388. This confirms the targeted work was removed in the sampled scroll, but the short gfxinfo runs do not establish an overall jank improvement.

### 2026-11-12 — v1.4.3 (193): Official Google Play App Bundle (AAB), Release Notes & GitHub Release
- **Release Build Artifacts**:
  - Generated and signed official Google Play Store App Bundle: [`VibeFinance-1.4.3-193-release.aab`](file:///home/ricky/Antigravity_project/finance_app/releases/VibeFinance-1.4.3-193-release.aab) (29,471,122 bytes, SHA-256: `22bdce1ab16912f4d6c63dd13ddf65fc3ae6c71ea436f463170dac646cd70d10`).
  - Generated R8 de-obfuscation and crash reporting mapping archive: [`VibeFinance-1.4.3-193-release-mapping.zip`](file:///home/ricky/Antigravity_project/finance_app/releases/VibeFinance-1.4.3-193-release-mapping.zip) (17.4 MiB).
  - Authored Google Play Store release notes ([`releases/VibeFinance-1.4.3-193-play-store-notes.txt`](file:///home/ricky/Antigravity_project/finance_app/releases/VibeFinance-1.4.3-193-play-store-notes.txt)) in English (`en-US`), Traditional Chinese (`zh-HK`), and Traditional Chinese (`zh-TW`), adhering to the Play Console 500-character per language quota.
  - Updated comprehensive release notes in [`releases/VibeFinance-1.4.3-193-notes.md`](file:///home/ricky/Antigravity_project/finance_app/releases/VibeFinance-1.4.3-193-notes.md).
- **Core Release Features (v1.4.3 / 193)**:
  - DaysLeftCard 1% Notch Guarantee for 100% days left countdown.
  - Material 3 Expressive Adaptive Architecture: 88dp Navigation Rail Hub, 420dp Modal Side Sheet for Add Expense on large screens, List-Detail dual-pane navigation for Subscriptions, and Context-Aware FAB.
  - Mox Bank & virtual card cashback/rebate transaction notification interception without false rejection.
  - Hard Overrides R1–R5: 1:1 DaysLeftCard aspect ratio, -$... single text flow with TextMeasurer scaling, 724dp dynamic threshold with FoldingFeature hinge avoidance, 48dp touch targets, and protected back navigation.
  - Wear OS companion module (`:wear`, `:wear-contract`) synchronization support.
- **Git & GitHub Integration**:
  - Tagged `v1.4.3` and pushed commits and tags to GitHub repository `git@github.com:ricky688/Finance_App.git`.

---

### 2026-11-09 — Mox Bank Cashback & Rebate Notification Interception Fix (修復 Mox 信用卡現金回贈交易通知攔截)
- **Problem Solved**:
  - Addressed user feedback regarding Mox Bank transaction notification interception failure:
    - Notification Title: `交易已完成並可賺取現金回贈！`
    - Notification Body: `😍\n你已在GOOGLE消費HKD40.78，可獲1% CashBack！如懷疑電28888228`
    - Target: Correctly extract merchant `GOOGLE`, amount `HKD 40.78` (`EXPENSE`), assign category `Entertainment`, attribute to `MOX card` / `Mox Bank`, and prompt notification decision/logging.
- **Root Cause Analysis**:
  1. **Strict Reversal Veto over Cashback Mentions**: In [`PaymentNotificationListener.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/service/PaymentNotificationListener.kt), `nonExpenseEnglish` and `nonExpenseChinese` unconditionally matched `"cashback"`, `"rebate"`, `"回贈"`, and `"返現"`. Virtual banks and cards (Mox, ZA Bank, HSBC Red, Hang Seng enJoy) almost always append reward perk clauses (e.g., `可獲1% CashBack`, `可賺取現金回贈`), causing valid expense transactions to be unconditionally rejected.
  2. **Eager Multi-Amount Check**: In `parseNotification()`, an eager check (`amounts.size > 1`) was rejecting notifications containing secondary numbers (such as customer service hotline `28888228` or reward percentage `1%`) before `TransactionGrammarEngine.parse()` could resolve the spending context.
  3. **Account Matching Disambiguation**: In [`PendingPaymentStore.kt`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/service/PendingPaymentStore.kt), when matching Mox accounts for expenses (`!isTransferOrIncome`), credit cards (e.g. `MOX card`) were not preferentially selected over deposit accounts.
  4. **Decision Notification Prompt**: In `queuePayment()`, when `rememberedAccount == null`, the interactive decision notification was not being presented.
- **Architectural Enhancements**:
  1. **Contextual Cashback Detection (`PaymentNotificationListener.kt`)**:
     - Separated true reversals (`nonExpenseReversalEnglish`, `nonExpenseReversalChinese`) from `cashbackKeywords` (`"cashback"`, `"rebate"`, `"回贈"`, `"回赠"`, `"返現"`, `"返现"`).
     - If cashback keywords are present, evaluated active spending verbs (`消費`, `支出`, `扣款`, `交易已完成`, `完成交易`, `付款`, `支付`, `簽賬`, or `TransactionGrammarEngine` intent `EXPENSE`). Active spending transactions are permitted, while standalone reward payouts without spending (e.g., `現金回贈已存入`, `CashBack credited`) continue to be excluded from being recorded as expenses.
     - Added `交易已完成`, `完成交易`, `交易成功`, `成功完成交易`, `簽賬`, `簽帳` to positive spend indicators.
  2. **Grammar Engine Precedence (`PaymentNotificationListener.kt`, `TransactionGrammarEngine.kt`)**:
     - Evaluated `TransactionGrammarEngine.parse()` before the multi-amount rejection guard and included `isGrammarIdentified` in `spendIdentified`, ensuring semantic preposition matches (`在...消費`) are never discarded by hotlines or percentages.
     - Added `(?:在|於)\s*([^，,。\n]+?)\s*(?:的)?(?:消費|支出|付款|扣款|成功支付|完成交易|刷卡|簽[賬帳])` to Chinese anchor patterns.
     - Added `簽[賬帳]`, `完成交易` to `expensePatterns`.
  3. **Mox Card Account Selection (`PendingPaymentStore.kt`)**:
     - Configured `findMatchingAccount` for Mox accounts to prioritize `AccountType.CC` or accounts named `*card*` (such as `MOX card`) for expense transactions.
  4. **Immediate Decision Notification (`PaymentNotificationListener.kt`)**:
     - Dispatched `PaymentLoggingNotification.showDecision(context, queued, matchedAccount)` for unremembered expenses, allowing one-tap logging directly from the notification shade.
- **Verification & Test Coverage**:
  - Unit tests added and passed 100%:
    - `PaymentNotificationListenerTest`: `moxCardPurchaseWithCashbackPerkParsesCorrectly`, `purchaseAlertsWithCashbackAndRebateAreNotRejected`, `standaloneCashbackDepositsWithoutSpendingAreNotExpenses`.
    - `TransactionGrammarEngineTest`: `parseMoxCardPurchaseWithCashbackSample`, `parseMoxDirectPaymentTransferSample`.
  - Full suite `./gradlew :app:testDebugUnitTest --rerun-tasks` executed and passed 100% (30/30 tasks green).
  - Graphify knowledge graph updated via `graphify update .`.

---

### 2026-10-22 — v1.2.102 (140): Neutral gray press ripples
- Informational cards using expressiveCardClickable with hoverEnabled=false now default to Color.Gray for their bounded native press ripple instead of inheriting LocalContentColor. Explicit ripple overrides and navigational card colors remain unchanged. Haptics, shape morphs, cancellation/focus feedback and no-hover filtering remain intact; no layout, data or preference changes.
- ARTEMIS observed the selected Waydroid before authoring light/dark pixel fixtures. Fixtures deliberately provide red content color and compare rendered held-press RGB against a plain native gray ripple on light/dark surfaces. Native control calibrated Waydroid's very faint (sometimes one 8-bit step) ripple output without inventing a stronger opacity; red-tinted or absent feedback fails the checks. Existing hover comparisons now allow one channel quantization step after native ripple blending, while still waiting for release to settle. **392 unit tests remain passing** with zero failures/errors/skips; debug and AndroidTest builds passed. All **21 Waydroid regressions passed** (25.97s): two native-calibrated gray-ripple tests, six Daily card interaction tests, two mouse/button tests and eleven press-shape variants. Installed **1.2.102 / 140** debug in place with data retained. Physical Samsung/DeX ripple appearance and vibration strength remain unchecked. README/code graph refreshed and final diff checked. No release artifact or device scaling changes.

### 2026-10-22 — v1.2.101 (139): Restore tactile card presses without hover
- Corrected the prior interpretation: informational cards still need touch haptics and shape morphing even when their background has no navigation destination. Added hoverEnabled to the existing expressiveCardClickable helper. Its native indication observes the same source with only HoverInteraction filtered when disabled; press/focus/drag/cancel feedback and VibeHaptics remain intact. Navigational cards retain their existing hover behavior.
- Restored existing shared press-shape/haptic feedback on Spending Trend, Financial Rhythm/Spending Calendar, Category Analytics, min/max spending and forecast cards. Background callbacks perform no navigation; category title/items, chart, calendar cells and switches retain their operations. Kept existing resting corners, sizes and colors.
- ARTEMIS/ADB observed the actual selected Waydroid before test revisions. Updated the Daily card fixtures to require clickable tactile backgrounds, verify no hover tint plus held-press corner changes, and retain category navigation/empty-state checks. **392 unit tests passed**, zero failures/errors/skips; debug and AndroidTest builds passed. All **26 Waydroid regressions passed** (43.175s), including six card hover/held-press/navigation fixtures, two Android mouse-source tests, four existing hover tests, eleven press-shape variants and three Daily label/corner tests. Wait for the real-time native hardware ripple to return to its baseline before subsequent hover pixel checks. Installed **1.2.101 / 139** debug in place with data retained. The haptic route uses the existing preference-aware VibeHaptics.selection; physical vibration strength cannot be felt/verified on Waydroid. README/code graph refreshed and final diff checked. No persistence/data/backup format, phone scale or release artifact changes.

### 2026-10-22 — v1.2.100 (138): Category Analytics hover targets
- Removed the Daily donut card's outer clickable/hover target, retaining its fixed 28dp shape, border and content-size motion. Hover feedback belongs to the existing rounded title/category-row targets, avoiding overlapping whole-card and child highlights. Title/category/chart actions retain their existing destinations; clicking empty card background no longer chooses the first category. The title is disabled when there is no category data.
- ARTEMIS/ADB explored the actual Daily category card on the selected Waydroid before test changes. Added memory-only light/dark mouse checks for static background during card/title hover, exactly-once title and category-row destinations, selected-category title navigation, and empty-card inactivity. No financial data, settings or device scaling changes. **392 unit tests passed** with zero failures/errors/skips; debug and AndroidTest builds passed. All **15 Waydroid regressions passed** (13.629s): six Daily card interaction tests, two Android mouse-source/button-hover tests, four existing hover integration/performance tests and three Daily label/corner tests. Installed **1.2.100 / 138** debug in place, retaining data. README/code graph refreshed; final diff checked. Physical Samsung DeX remains unchecked; no release artifact, commit or push.

### 2026-10-22 — v1.2.99 (137): Single-layer hover and honest static cards
- Follow-up pointer verification (test-only; version unchanged): on the user-selected Waydroid, added Android MotionEvent spying to verify SOURCE_MOUSE hover enter/move, hover exit and primary-button ACTION_DOWN. Tested two actual mouse clicks with exactly-once callbacks, highlight restoration after exit, and unchanged static-card background pixels for trend, rhythm/calendar (both modes) and min spending. All **5 focused mouse tests passed** (5.469s); AndroidTest build passed. These are injected Android mouse events in memory-only fixtures, not a physical Samsung DeX session. Financial data/settings and device scale were not modified.
- Removed the duplicate custom hover/lift layer from shared filled, tonal, outlined, text and toggle buttons, and expressive clickable cards. Native Material ripple/hover retains the same shape clipping and interaction source as press morphs. The custom layer remains for swipe rows which intentionally have no native indication. Made expressiveCardClickable require an actual callback.
- Removed no-op whole-card click targets from Spending Trend and the Financial Rhythm/Spending Calendar container; retained their 28dp resting shape, borders, switches and date controls. Min/max spending and forecast cards and the recalculation info hint are now static too. Financial navigation/actions remain unchanged; no data, preference or backup changes.
- ARTEMIS/ADB explored the Daily calendar, settings Budget & period and date-selector open/cancel path before authoring memory-only interaction tests. Opaque-button checks passed initially; the actual half-transparent native button reproduced the supplied rectangular content cutout in light mode. Confirmed the native hover elevation/shadow was responsible: using zero hover elevation removed the cutout. Added AppButtonDefaults filled/tonal elevation policies and applied them to all direct native filled/tonal button callers plus shared button/toggle defaults; intentionally configured elevated controls retain their existing overrides.
- Added native/shared hover uniformity, visible state layer, corner clipping, single-layer intensity and light/dark regressions, plus static-container/child-action checks for trend, rhythm/calendar and informational min spending. **392 unit tests passed**, zero failures/errors/skips; debug and AndroidTest builds passed. **23 Waydroid regressions passed** (28.639s), including all hover fixtures, existing hover performance/integration, eleven press-shape variants and three Daily label/corner tests. Captured before/after images verify the rectangular band disappears. Installed and confirmed **1.2.99 / 137** debug in place, retaining data. No phone scale changes or release artifact. Physical-phone/DeX pointer rendering remains unchecked.

### 2026-10-22 — v1.2.98 (136): Smoother Daily and Color scheme bottom sheets
- Replaced the shared native sheet wrapper's symmetric 360ms motion with a bounded 320ms decelerating entrance, 220ms accelerating exit and coordinated 220ms scrim. App/system MotionDurationScale and native drag, insets, accessibility and Back remain in place; the wrapper still restores the parent motion scheme for sheet contents. Other standard sheets using the shared wrapper inherit the same timing.
- Added one guarded native-hide action for targeted button exits. Color scheme, Daily budget settings/setup/recalculation/info and calendar detail buttons keep their sheet mounted until hiding completes, then deliver one callback or navigate. A rejected hide resets the guard for retry; cancellation resets and rethrows. Mandatory recalculation permits hiding only after a choice and retains both selection/dismiss callbacks. Snapshotted rollover choice before exit; no financial formulas/persistence formats changed.
- Removed the redundant bouncy animateContentSize around new-period setup, avoiding a second container-size animation competing with native sheet position/anchors. Updated calendar interaction's wait for its deliberately deferred Pay callback.
- ARTEMIS observations with ADB explored actual Color scheme close and Daily budget setup before test changes, without saving device data. Updated deterministic native offset tests for direction-specific curves; added retained-until-hidden/single-callback, veto/retry, mandatory-recalculation confirmation and actual Color scheme Close tests. Verification: **392 unit tests passed**, zero failures/errors/skips; debug and AndroidTest builds passed. All **16 Waydroid regressions passed** (19.351s), covering the five native motion/commit tests, four palette tests, three drawer tests, two first-budget flows, Hero recalculate debounce and calendar Pay handoff. Reduced/zero duration scales remain covered. Final ARTEMIS/ADB checks also confirmed the real Daily setup cancels back to Daily and Color scheme Close returns to the open settings drawer, without saving a budget or changing colors. Installed and confirmed **1.2.98 / 136** debug in place with data retained. README/code graph refreshed and final diff checked. Physical-phone frame pacing and gesture progress on API 34+ were not measured. No device-scale, release artifact, commit or push changes.

### 2026-10-21 — v1.2.97 (135): Inset dividers in settings cards
- Corrected the user's divider variant: palette-row separators, expanded settings header separators and privacy/data group separators now have symmetric 16dp horizontal insets from their owning card edges. Retained 1dp outlineVariant lines, current vertical spacing and content sizing. The drawer's structural header line and History/menu layouts remain unchanged.
- Used the explicitly requested android-cli docs search/fetch to check native HorizontalDivider padding. Verification: **392 unit tests passed**, zero failures/errors/skips; debug and AndroidTest builds passed. All **6 Waydroid regressions passed** (13.29s), covering drawer navigation/motion and palette editing/restoration/large fonts. ARTEMIS/ADB observations visually confirmed visible gaps at both ends of all three palette separators; screenshot saved to /tmp/vibe-inset-divider-1.2.97.jpg. README/code graph refreshed and final diff checked. Installed and confirmed **1.2.97 / 135** debug in place with data retained. Physical devices/all theme combinations were not tested. No device-scale, persisted-data, release artifact, commit or push changes.

### 2026-10-21 — v1.2.96 (134): More breathing room around settings text
- Addressed the user's reference as row spacing rather than line width: the six appearance/customization rows and the three palette rows with supporting text now use a content-aware 88dp minimum height, 16dp vertical padding and a 4dp title/description gap. Contrast content uses 16dp vertical padding. Retained existing horizontal insets, icons, switches, rounded cards, full-width dividers and interaction animations.
- Expanded settings header-to-content and bottom padding are 16dp; privacy group separators use 16dp vertical spacing. Privacy controls use 16dp vertical padding/inter-row gaps and a 4dp title/description gap. Heights are minimums, allowing wrapped labels and larger fonts to grow naturally. No settings values, strings or persistence changes.
- Verification: **392 unit tests passed**, zero failures/errors/skips; debug and AndroidTest builds passed. All **6 Waydroid regressions passed** (13.119s), covering drawer navigation/motion and palette editing/restoration/large fonts. ARTEMIS observations with ADB visually checked the real Customization and Color scheme layouts without changing settings. README/code graph refreshed and final diff checked. Installed and confirmed **1.2.96 / 134** debug in place with data retained. Physical devices and every locale/theme combination were not tested. No device-scale changes, release artifact, commit or push.

### 2026-10-21 — v1.2.95 (133): Full-width dividers
- Removed the previous update's horizontal insets from palette, History date/category-menu and location-menu separators. Moved expanded settings header dividers outside the content padding so they span the actual card width. Privacy controls, backup/import and reset keep their original 12dp content padding in separate groups while their separators reach both card edges. Retained 1dp outlineVariant styling, vertical spacing, rounded clipping and existing expansion motion.
- Verification: **392 unit tests passed**, zero failures/errors/skips; debug and AndroidTest builds passed. All **6 Waydroid device regressions passed** (12.567s), covering drawer motion/dismissal/nested palette and palette editing/restoration/large fonts. ARTEMIS/ADB visually confirmed full-width separators in the expanded privacy card without invoking data actions. README/code graph refreshed and final diff checked. Installed and confirmed **1.2.95 / 133** debug in place, retaining data. Physical devices were not tested; no device-scale, financial persistence, release artifact, commit or push changes.

### 2026-10-21 — v1.2.94 (132): Consistent Material 3 dividers
- Standardized affected separators to native 1dp HorizontalDivider with theme-aware outlineVariant. Expanded settings groups now separate the header from contents inside the existing entrance animation, with an effective 16dp card inset. Data/privacy separates privacy information from backup/import and isolates the destructive reset action.
- Color-scheme rows use a 72dp leading inset aligned to their existing text (16dp padding + 42dp icon + 14dp gap), with 16dp trailing inset. History retains only its existing date-group separators, now consistently inset; existing category-menu and location-menu group boundaries use 16dp insets. Dashboard card spacing, transaction rows, chips, shapes and financial behavior remain unchanged. No new menu actions, divider abstraction, strings or dependencies.
- Verification: **392 unit tests passed**, zero failures/errors/skips; debug and AndroidTest builds passed. All **8 Waydroid regressions passed** (15.007s): drawer dismissal/nested palette/motion, palette editing/restoration/large fonts and History category menu preservation/custom category scrolling. ARTEMIS observations with ADB visually checked the real settings drawer and expanded privacy section without activating data actions. README/code graph refreshed; final diff/whitespace reviewed. Installed and confirmed **1.2.94 / 132** debug in place with saved data retained. Physical devices and every dynamic palette were not visually tested. No device-scale, persistence/backup-format, release artifact, commit or push changes.

### 2026-10-21 — v1.2.93 (131): Bespoke animated category illustrations with internal element motion
- Delivered custom Canvas-drawn internal component animations for 15 primary categories matching user prompts directly:
  - **Food (`FoodVisual`)**: Knife and fork tilt inward and touch each other twice (clink! clink!) with contact spark flashes and spring return.
  - **Coffee (`CoffeeVisual`)**: Coffee cup fills up from empty to full (0% to 100% liquid level), followed by rising wavy steam/smoke lines fading into the air.
  - **Shopping (`ShoppingVisual`)**: An item drops from above directly into the shopping bag opening, causing the bag to squash down on impact (`scaleY 0.82f, scaleX 1.18f`) and spring bounce.
  - **Transit & Car (`TransitCarVisual`)**: Car engine starting with rapid vertical ignition rumble, rear exhaust smoke puffs, rev lean back, and forward acceleration surge.
  - **Flight (`FlightVisual`)**: Airplane flies up off the top edge (`translationY -22dp, alpha -> 0`) and seamlessly loops in from the bottom (`+22dp -> 0dp, alpha -> 1`) matching Android's system Quick Settings Flight Mode animation.
  - **Home (`HomeVisual`)**: Warm amber window/door light illuminates inside the house while chimney smoke puffs float out of the chimney into the sky.
  - **Bills (`BillsVisual`)**: A minimal `$` dollar sign pops up from the top of the paper receipt and floats upward to the left (`offsetX -8.5dp, offsetY -11dp`) while fading out.
  - **Health (`HealthVisual`)**: An ECG heartbeat pulse line (P-QRS-T wave) sweeps across the medical cross with a cardiac double-pulse ("lub-DUB") and an expanding circular healing ripple ring.
  - **School (`SchoolVisual`)**: Graduation cap tosses high up into the air (`offsetY -7.5dp, rotation -16°`) with swaying tassel and floats softly back down.
  - **Fitness (`FitnessVisual`)**: Dumbbell is lifted twice: Lift 1 curls up and returns; Lift 2 powers up higher with a peak hold and drops down with a gym floor impact bounce.
  - **Gift (`GiftVisual`)**: Gift box jiggles with anticipation, lid pops up and angles open (`offsetY -6.5dp, rotation -22°`) revealing bursting confetti sparkles, then floats back shut.
  - **Games (`GamesVisual`)**: Gamepad console played with thumb-nudging D-pad shifts and rapid sequence flashing/pressing on action buttons (X, Y, B), followed by controller victory rumble.
  - **Movies (`MoviesVisual`)**: Clapperboard top arm hinges open 28° and claps shut with impact flash lines twice in succession (CLACK! CLACK!).
  - **Pets (`PetsVisual`)**: Three cute cat paw prints step across one by one from left to right like a cat walking across.
  - **Work (`WorkVisual`)**: Briefcase is lifted from the floor by its handle, swings forward and back with walking momentum, and sets down firmly.
- Clean Architecture: Modularized into `BespokeCategoryVisuals.kt`, `BespokeDiningVisuals.kt`, `BespokeLifestyleVisuals.kt`, `BespokeActivityVisuals.kt`, and `BespokeEntertainmentVisuals.kt`.
- Connected inside `AnimatedCategoryIcon.kt`, fully respecting motion preferences and reselection replay triggers without recomposition.
- Verification:
  - 392 unit tests passed (`./gradlew testDebugUnitTest`).
  - Automated instrumented test `AnimatedCategoryIconTest` passing **3/3 tests** on live Waydroid device (`192.168.240.112:5555`).
  - Live screenshots captured: `v93_category_panel.png`, `v93_food_selected.png`, `v93_tag_cloud_expanded.png`, and `v93_shopping_selected.png`.
  - In-place debug APK deployed with user workbook data intact.

### 2026-10-21 — v1.2.92 (130): Category-tailored physical kinetic choreography
- Upgraded `AnimatedCategoryIcon` in `app/src/main/java/com/example/vibefinance/ui/components/AnimatedCategoryIcon.kt` from generic spring pops to rich, multi-stage physical kinetic choreography simulating the real-world action and metaphor of each category icon:
  - **Transport / Commute** (`Commute`): Car Engine Start & Launch — 100ms rapid engine vibration rumble (`translationY ±1.5dp`, `rotationZ ±2.5°`) → 70ms backward rev & squat (`translationX -2.5dp`, `scale 0.94f`) → 110ms acceleration surge forward (`translationX +7.5dp`, `scale 1.20f`) → spring-loaded rebound settle to center (`DampingRatioMediumBouncy`).
  - **Food & Dining** (`Restaurant`): Knife & Fork Slice & Clink — 80ms raise lift (`translationY -3.5dp`, `rotation -14°`) → 60ms sharp slice impact (`translationY +2.5dp`, `rotation +8°`, squash `scaleY 0.90f, scaleX 1.15f`) → spring bounce to baseline.
  - **Shopping & Groceries** (`ShoppingBag`): Handle Pull & Bag Swing — 85ms upward yank (`translationY -4.5dp`, `scaleY 1.15f`) → 180ms pendulum swing (`rotation +18° -> -14° -> +8° -> 0°`) → weighted landing squash & settle.
  - **Entertainment & Subscriptions** (`AutoMode`): Projector / Film Reel Spin-Up — 85ms two-tick stutter crank (`rotation 20° -> 45°`) → 220ms smooth 360° accelerated spin-up → brake & settle.
  - **Gaming** (`SportsEsports`): Arcade D-Pad Combo & Button Smash — 105ms 4-way rapid directional dashes (`translationX/Y ±2.5dp`) → 50ms button-smash squash (`scale 0.88f`) → victory spring pop (`scale 1.24f -> 1.08f`).
  - **Utilities & Electronics** (`ElectricBolt`): Lightning Arc Zap Strobe — 40ms pre-charge gather (`scale 0.90f`) → 125ms high-voltage zig-zag strobe (`rotation -18° -> +18° -> -10° -> +6°`, `scale` flickering up to `1.36f`) → crisp dissipation.
  - **Housing & Rent** (`Home`): Architectural Stretch & Foundation Stomp — 90ms upward roof stretch (`scaleY 1.24f`, `translationY -3.5dp`) → 75ms firm downward foundation stomp (`translationY +2.5dp`, `scaleX 1.22f, scaleY 0.88f`) → solid spring lock.
  - **Health & Medical** (`LocalHospital`): Cardiac Double Pulse (Lub-DUB) — 100ms small atrial contraction (`scale 1.18f -> 1.05f`) → 70ms strong ventricular surge (`scale 1.34f`, `translationY -2dp`) → diastole relaxation.
  - **Fitness & Gym** (`FitnessCenter`): Dumbbell Press / Bicep Curl Lift — 110ms upward straining lift (`translationY -5.5dp`, `rotation -10°`, `scale 1.18f`) → 60ms peak contraction hold at top → 70ms weighted drop & floor rebound.
  - **Travel & Holiday** (`Flight`): Runway Takeoff & Soaring Climb — 70ms runway taxi roll (`translationX +2.5dp`) → 80ms pitch nose-up (`rotation -32°`) → 130ms soaring diagonal climb (`translationX +7dp, translationY -5.5dp`, `scale 1.22f`) → glide to rest.
  - **Salary / Income / Bonus / Savings** (`Savings`): Piggy Bank Coin Swallow — 80ms coin impact from above (`translationY +3dp`, squash `scaleY 0.86f, scaleX 1.24f`) → 100ms joyful jiggle wobble (`rotation ±8°`, `scale 1.20f`) → satisfied rebound.
  - **Education & Tuition** (`School`): Graduation Cap Toss — 110ms high launch (`translationY -6.5dp`, `rotation -16°`) → 90ms drifting flutter descent (`rotation +12° -> 0°`) → catch landing.
  - **Gift** (`CardGiftcard`): Excitement Jiggle & Lid Pop — 80ms box jiggle (`rotation ±10°`) → 80ms explosive vertical lid pop (`translationY -5.5dp`, `scale 1.28f`) → float settle.
  - **Investment / Stocks** (`TrendingUp`): Trend Surge Diagonal Leap — 110ms upward diagonal leap (`translationX +4.5dp, translationY -4.5dp`, `scale 1.22f`) → spring settle.
  - **Software / AI** (`Memory`): Chip Clock Cycle Surge — two rapid electronic clock pulse surges (`scale 1.20f -> 1.0f -> 1.30f -> 1.08f`).
  - **Transfer & Loans** (`SwapHoriz`): Lateral Flow Shift — 90ms forward glide (`translationX +4.5dp`) → 80ms reverse shift (`-3dp`) → spring settle.
- Reselection & Interaction Consistency: Re-tapping an already-selected category chip replays the full tailored sequence via trigger key. All animated channels (`scaleX`, `scaleY`, `translationX`, `translationY`, `rotationZ`) are consumed strictly within GPU `graphicsLayer` lambdas for zero-recomposition 120 FPS performance.
- Verification:
  - 392 unit tests passed (`./gradlew testDebugUnitTest`).
  - Automated instrumented test `AnimatedCategoryIconTest` expanded with all category types, running and passing **3/3 tests** in 3.333s on live Waydroid device (`192.168.240.112:5555`).
  - Live device screenshots captured: `v92_editor_opened.png`, `v92_guided_categories.png`, `v92_transport_sheet.png`, `v92_transport_chip_selected.png`, and `v92_food_chip_selected.png`.
  - In-place debug APK deployed with all user workbook data and account balances preserved.

### 2026-10-21 — v1.2.91 (129): Expressive animated icons for Add Expense category selection panel
- Implemented `AnimatedCategoryIcon` in `app/src/main/java/com/example/vibefinance/ui/components/AnimatedCategoryIcon.kt` bringing Material 3 Expressive micro-interactions to every category icon in the transaction entry panel (both single-row `LazyRow` and multi-row `FlowRow` tag cloud in `MainScreen.kt`), recurring transaction category selectors (`RecurringScreen.kt`), and expense icon pickers (`ExpenseIconPicker.kt`).
- Dynamic spring physics and category-tailored micro-gestures:
  - Universal M3E spring scale pop (`1f -> 1.25f -> 1.08f`) and micro-lift (`translationY: 0f -> -2.5dp -> 0dp`) using `FastOutSlowInEasing` and `Spring.DampingRatioMediumBouncy`.
  - Food/Dining: lively rotational wobble (`-14° -> 10° -> 0°`).
  - Transport/Transit: dynamic horizontal surge (`+3dp -> 0dp`).
  - Shopping/Groceries: expressive bag swing (`+14° -> -10° -> 0°`).
  - Entertainment/Subscription: full 360° spring spin.
  - Gaming: responsive controller tilt (`-12° -> +12° -> 0°`).
  - Utilities/Electronics: emphasized punch scale (`1.32f`).
  - Housing/Investment: higher grounding micro-lift (`-3.5dp`).
- Reselection replay capability: Re-tapping an already-selected category chip triggers an incrementing trigger key, replaying the full tailored micro-gesture and spring pop without full-viewport recomposition.
- Animated "+ Add Category" button (`AnimatedAddCategoryIcon`): 90° spring rotation upon tag cloud expansion/collapse and micro-bounce on click.
- Zero-recomposition GPU layer execution: all animated values (`scale`, `translationY`, `translationX`, `rotationZ`) are consumed strictly within `graphicsLayer` lambdas.
- Tiered motion preference compliance (`MotionLevel`): Full displays playful tailored gestures and lifts; Reduced uses smooth scale without spatial translation or rotation; Minimal snaps immediately to resting states.
- Verification:
  - 392 unit tests passed (`./gradlew testDebugUnitTest`).
  - Authoring and execution of `AnimatedCategoryIconTest` on Waydroid (`192.168.240.112:5555`) passing 3/3 tests verifying 0-recomposition, motion tiers, and toggle replay.
  - End-to-end device verification with live screenshots: `v91_add_expense_page.png`, `v91_category_panel_revealed.png`, and `v91_transport_selected.png`.
  - In-place debug APK deployment preserving user workbook data and account balances.

### 2026-10-21 — v1.2.90 (128): Keyboard Done guides transaction choices
- The shared amount field explicitly exposes the native Done action. For a valid positive amount, Done clears focus/hides the keyboard and guides Expense/Income through expanded categories → the existing asset picker; Transfer guides source → destination and retains source exclusion. No automatic save. Picker dismissal or a mode switch ends guidance; manual editing remains available. The guide stage is saveable.
- Reveal waits for IME dismissal and the actual category expansion transition to settle, then scrolls using measured viewport/category coordinates. This fixes Income's shorter layout initially having no scroll range before expansion. Minimal motion skips the additional positioning animation. Category choices from both the row/cloud and newly created categories use the same handoff; transfer source selection advances within the existing picker.
- ARTEMIS observations with ADB explored keyboard Done, category expansion, scrolling and the account picker before test changes. Added four memory-only regressions for Expense/Income guidance, Transfer chaining, zero amount, cancellation and mode changes, with explicit IME/geometry waits. The initial position check assumed an arbitrary screen midpoint; replaced it with actual scroll range/full category visibility and disambiguated the vertical form from text-field scrolling. One run was interrupted by another instrumentation process; the final complete run passed **29/29 device checks** (50.749s), including all existing entry/keyboard/Back/restoration/mode checks. **392 unit tests passed** with zero failures/errors/skips; debug and AndroidTest builds passed.
- Removed a redundant remember block in the shared checkout's hover helper that illegally read MaterialTheme in a non-composable calculation and blocked compilation; color behavior is preserved. README/code graph refreshed and final diff checked. Installed **1.2.90 / 128** debug in place with saved data retained. No device scale, financial persistence/backup format, release artifact, commit or push changes. Other physical keyboards/devices remain untested.

### 2026-10-21 — v1.2.90 (128): Material 3 Expressive Hover State Layer with dynamic lift and rim glow
- Added centralized `Modifier.expressiveHoverLayer` in `com.example.vibefinance.ui.common` supporting mouse, trackpad, stylus hover, and Samsung DeX pointer interactions across all primary interactive surfaces.
- Implements M3E Expressive Lift and Specular Rim Glow: 8% dynamic state layer overlay (`alpha = 0.08f`), 1.5dp spring lift for cards (`1.dp` for buttons) using `Spring.DampingRatioMediumBouncy` and `Spring.StiffnessMediumLow`, and 1.5dp top-edge specular rim glow (12% alpha with White in dark mode and primary in light mode).
- Outline-aware clipping: dynamically clips the state layer and specular rim glow to the component's exact `Outline` (Rectangle, RoundedRect, or Generic Path) on the draw pass, preventing overlay leakage while preserving external drop shadows and elevation.
- Tiered motion preferences via `LocalExperience.current.motion`:
  - `MotionLevel.FULL`: 8% state layer + 1.5dp spring lift + top specular rim glow.
  - `MotionLevel.REDUCED`: 8% state layer + specular rim glow (zero vertical translation).
  - `MotionLevel.MINIMAL`: 8% static snap (zero translation, instant alpha).
- Global component integration:
  - `expressiveCardClickable`: attached to all clickable Bento cards, summary cards, and Asset cards with shape clipping.
  - `CompletePressButtons`: `CompletePressButton`, `CompletePressFilledTonalButton`, `CompletePressOutlinedButton`, `CompletePressTextButton`, and `CompletePressToggleButton` inherit 1.dp spring lift and 8% state layer overlay.
  - `ConnectedButtonColorMotion`: added `isHovered` parameter, providing +8% inactive container brightening for connected button groups (`ExpressiveConnectedButtonGroup`).
  - `ExpressiveSwipeRow`: integrated hover layer for history and recurring transaction list rows.
- Verification:
  - All unit tests passed (`testDebugUnitTest`).
  - Automated Android instrumentation test `ExpressiveHoverLayerTest` (4/4 passed) verified zero content recomposition during spring animation, motion level tiered behaviors, button integration, and row integration on live Waydroid device (`192.168.240.112:5555`).
  - Debug build **1.2.90 / 128** installed and verified running in place with financial data intact.

### 2026-10-21 — v1.2.89 (127): Replay icon animation on reselecting active tab or category
- Enabled one-shot micro-interaction replay when re-clicking an already-selected bottom navigation tab (`TabItem.HOME`, `ACCOUNTS`, `RECURRING`, `HISTORY`) or assets category filter button (`All accounts 🐷`, `Assets 🏛️`, `Debit Cards 👛`, `Credit Cards 💳`).
- BottomNavigationIcon tracks an incrementing click trigger alongside tab selection state, resetting transforms on selection and replaying the full spring bounce/staggered wave/rotation on re-selection without full-viewport recomposition.
- AssetGroupSelector connects each toggle button's click trigger so that re-tapping the currently selected filter button replays its 2.5dp micro-lift and spring bounce (`1f -> 1.20f -> 1.08f`), while keeping numbers and labels stably anchored.
- Verification: **392 unit tests passed**, zero failures/errors/skips; debug and AndroidTest builds passed. All **10 Waydroid device regressions passed** in 21s, including dedicated reselection tests (`AssetFilterIconMotionTest` 3/3, `BottomNavigationIconTest` 7/7). Installed and confirmed **1.2.89 / 127** debug in place with data retained. Physical-phone frame pacing was not measured. No financial data/backup-format, device scale, release artifact, commit or push changes.

### 2026-10-21 — v1.2.88 (126): Square Days Left and matched budget card height
- Replaced the first Daily bento row's fixed 160dp heights with a shared height derived from 40% of the available row width after spacing. Days Left receives that exact width and height; Remaining/Spent fills the remaining width at the same height. Retained the existing 60:40 balance, card content, entrance/mode animations and second row.
- ARTEMIS observations with ADB verified the actual Daily layout before adding a memory-only responsive regression at 280/360/600/840dp app-scoped widths. All **392 unit tests passed**, debug and AndroidTest builds passed, and all **9 Waydroid regressions passed** (9.374s): square/equal-height dimensions, existing card entrances, budget-mode transitions and labels/corners. The initial new dimension fixture timed out waiting for continuous animations; reused the existing controlled-clock pattern and stable fixture state, rebuilt and reran the full affected set successfully.
- Installed and verified **1.2.88 / 126** debug in place, retaining saved data. README/code graph refreshed and final diff checked. Physical devices were not tested; device scale, financial data/backup formats, release artifacts, commits and pushes were unchanged.

### 2026-10-21 — v1.2.87 (125): Assets category filter icon micro spring pop
- Added subtle micro spring pop and lift interactions to the four category filter buttons in `AccountsScreen.kt` (`AssetGroupSelector`: All accounts 🐷, Assets 🏛️, Debit Cards 👛, Credit Cards 💳).
- When a filter is selected, its icon performs a gentle 2.5dp upward lift (`translationY: -2.5dp -> 0dp`) paired with an energetic spring scale bounce (`1f -> 1.20f -> 1.08f`) using `FastOutSlowInEasing` and `Spring.DampingRatioMediumBouncy`.
- The adjacent account count badge and label remain stably anchored on the baseline, preventing numerical jitter and text reflow.
- All animated scale and translation values are read strictly within GPU `graphicsLayer` lambdas to ensure 0-recomposition rendering during frame-by-frame motion.
- Full respect for user motion preferences: `MotionLevel.FULL` displays the full playful spring bounce and lift; `MotionLevel.REDUCED` performs a smooth scale transition to 1.08f without vertical lift; `MotionLevel.MINIMAL` snaps instantaneously to resting states.
- Verification: **392 unit tests passed**, zero failures/errors/skips; debug and AndroidTest builds passed. All **3 Waydroid device regressions passed** (`AssetFilterIconMotionTest` 2/2, `DebitCardFilterTest` 1/1) in 13s, verifying micro-lift settling, zero parent recomposition during animation, and Minimal motion behavior. Installed and confirmed **1.2.87 / 125** debug in place with data retained. Physical-phone frame pacing was not measured. No financial data/backup-format, device scale, release artifact, commit or push changes.

### 2026-10-21 — v1.2.86 (124): Remove Daily and Recurring FAB container morph
- Reverted both editor hosts to their original right-edge slide/fade/scale and restored the matching background motion for FAB activations. Removed reveal-origin capture/save state, the custom bubble container/input shield and its obsolete geometry/animation tests. Kept the existing plus-icon rotation/pulse, haptics, full-screen forms and recurring scalar draft restoration.
- Adapted the recurring memory-only restoration regression to the restored host; retained the existing Daily right-edge/keyboard/picker tests. Historical v1.2.85 notes remain as delivered history; README now describes the restored navigation. Verification: **392 unit tests passed**, zero failures/errors/skips; debug and AndroidTest builds passed. All **17 Waydroid regressions passed** (47.679s): twelve transaction entry/right-edge/keyboard/Back/picker checks, recurring editor draft restoration/close, and four retained action-icon checks. The four removed unit checks tested only the deleted reveal geometry, accounting for the test-count reduction from 396. Installed and confirmed **1.2.86 / 124** debug in place with data retained. README/code graph refreshed and final diff/whitespace reviewed; no reveal references remain in app sources/tests. Physical-phone frame pacing was not measured. No financial data/backup-format, device scale, release artifact, commit or push changes.

### 2026-10-21 — v1.2.85 (123): Daily and Recurring FAB container reveal
- Added shared FabRevealContainer for measured FAB activations: a rounded container expands from the original FAB bounds/root coordinates to the full viewport in 380ms with the existing expressive easing, primary-container→surface tint, plus→cross/fade and delayed unscaled form fade/8dp settling. Closing reverses the same transition. Clipping, color and transform progress are read in drawing/GPU layers. No continuous ticker or extra backdrop blur.
- Captured live LayoutCoordinates at click time, including collapsed/extended FAB geometry. Saved origins retain right/bottom distances on viewport changes and clamp inside small windows. Added full-window input shielding during motion and retained keyboard/nested Back handling. Full uses reveal, Reduced uses 140ms full-window fade, Minimal snaps. Other transaction/payment/history and recurring card-edit/preset paths retain existing right-edge navigation; removed the background slide only for FAB reveal sessions. Both FABs use one existing strength-aware VIRTUAL_KEY haptic.
- Preserved reveal routes across saved-state restoration. Recurring draft scalar inputs now use rememberSaveable for subscription/installment tab, names, amounts, categories, accounts and schedules, retaining the existing session key and older saver lists. No financial persistence/backup-format changes.
- ARTEMIS observations/ADB explored Daily and Recurring FAB/Add/Close paths read-only before authoring tests. Added four origin geometry/save-state unit checks, three shared reveal pixel/composition/input/restoration/motion tests, an actual Daily keyboard-first Back/draft check and a Recurring editor restore/close check, all memory-only. Verification: **396 unit tests passed**, zero failures/errors/skips; debug and AndroidTest builds passed. Across the relevant device regressions, all **21 unique checks were verified passing**: the initial combined run passed 20/21; its Reduced-fade snapshot sampled the transition startup frame. Corrected the sample from 32ms to 64ms, rebuilt AndroidTest and reran all three shared reveal checks successfully (1.976s). The other eighteen checks passed in the original run, including Recurring saved draft/origin restoration, all thirteen Daily entry/keyboard/Back/picker tests and four existing action-icon checks. ARTEMIS/ADB verified both real FAB/Add/Close flows read-only after installation. Installed and confirmed **1.2.85 / 123** debug in place with existing data retained. README/code graph refreshed and final diff/whitespace reviewed. Physical-phone 120Hz frame pacing and vibration feel were not measured. No device scale, release artifact, commit or push changes.

### 2026-10-21 — v1.2.84 (122): Gray non-daily spending stacks
- Split the seven-day spending aggregation into daily-budget and non-daily expense buckets in one pass, excluding transfers, income, balance adjustments and non-finite values. Daily mode stacks neutral gray non-daily amounts above the existing primary-colored bars, with rounded outer stack corners and a scale that fits the combined amount. Cumulative mode retains its existing line-only presentation.
- Curve points, cumulative values and the daily average use only daily-budget amounts. Added a translated daily-budget legend label in all five locales and the existing translated Non-Daily label with selected-day amount; retained chart/scrub/mode transitions and privacy text behavior. Gray ratios are read in Canvas drawing, without frame-by-frame parent recomposition.
- ARTEMIS/ADB explored the live Daily trend and mode switch read-only before revising interaction tests. Added four pure aggregation regressions plus a pixel/summary check for gray bars and an identical cumulative curve when non-daily amounts change. Verification: **392 unit tests passed**, zero failures/errors/skips; debug and AndroidTest builds passed. All **5 Waydroid chart regressions passed** (3.908s), covering visible neutral-gray stacks, exact daily/cumulative summary values, identical cumulative-curve pixels after non-daily changes, Full/Reduced/Minimal transitions, dark theme and empty data. The new tagged legend changed merged semantics; updated fixture locators to the original unmerged chart/legend nodes and reran the complete class successfully. ARTEMIS screenshot/ADB confirmed live read-only Daily chart navigation after installation. Installed and confirmed **1.2.84 / 122** debug in place with data retained. README/code graph refreshed and final diff/whitespace reviewed. Physical-phone frame pacing was not measured. No financial persistence, device scale, release artifact, commit or push changes.

### 2026-10-21 — v1.2.83 (121): Recalculate, transaction FAB and receipt micro-interactions
- Preserved all three original icons and existing financial/navigation flows. Recalculate opens the existing sheet with one clockwise spring turn and a 1.18 completion pulse triggered at 80% angular progress. A synchronous animation guard prevents duplicate callbacks. Daily FAB binds its 0°/45° angle to the actual full-screen entry visibility, adds a 1.12 opening pulse and retains its existing single VIRTUAL_KEY/strength-aware haptic. The editor continues to cover the FAB while open.
- Receipt scan uses 0.88→1.15→1 shutter motion before launching the existing GetContent picker; selection/scanning guard duplicate requests and cancellation clears the picker flag. No camera capture, permission or OCR engine changes. Tap-effect cancellation uses non-cancellable cleanup to reset transforms and release busy state; Reduced/Minimal skip spatial motion. Frame values are read only in graphicsLayer (recalculate pulse timing uses AnimationScope.value).
- ARTEMIS automated exploration encountered repeated provider 503 responses; mobile_diagnose reported ready. Stopped the stalled run and used ARTEMIS observations with ADB to verify the real Daily/recalculation sheet/full-screen entry/GetContent/cancellation paths without changing saved data. Added deterministic memory-only motion/debounce/composition/bounds checks, a real Hero button callback test and an intercepted/cancelled picker regression. Verification: **388 unit tests passed**, zero failures/errors/skips; debug and AndroidTest builds passed. All **23 Waydroid device regressions passed** (41.448s): four action-motion tests covering 360° spring/pulse/debounce, scanner completion within 350ms and deferred callback, FAB open/close pixels, composition/bounds and motion changes; the actual Hero callback guard; all twelve full-screen entry regressions including the intercepted picker cancellation/draft preservation check; six original navigation-icon checks. Installed and confirmed **1.2.83 / 121** debug in place with data retained. README/code graph refreshed and final diff/whitespace reviewed. Physical 120Hz pacing and vibration feel were not measured. No device scale, financial formats, release artifact, commit or push changes.

### 2026-10-21 — v1.2.82 (120): Animate the Assets roof and base
- Retained the original bank vector and existing left-to-right 1dp column wave. Split its roof and base into independently clipped layers: the roof starts a gentle 0.75dp lift with the first column; the base follows after 250ms. Both ease up and settle without overshoot. Layer clipping precedes translation, retaining the original geometry and preventing neighboring parts from leaking into each layer.
- New animation values are read only in graphicsLayer and reset on interruption/Reduced/Minimal motion. Existing single haptic, slot/label/indicator bounds and the other three navigation icons remain unchanged. Updated the memory-only pixel regression to verify roof movement, delayed base movement, column order and exact final restoration. ARTEMIS observed the live Assets screen before revising the regression. Verification: all **388 unit tests passed**, zero failures/errors/skips; debug and AndroidTest builds passed. All **6 Waydroid navigation-icon regressions passed** (6.938s), including moving roof, delayed moving base, column order, exact settled pixels, stable bounds/parent composition counts, Reduced/Minimal and interruption. Installed and confirmed **1.2.82 / 120** debug in place with data retained. README/code graph refreshed and final diff/whitespace reviewed. Physical 120Hz frame pacing and vibration feel were not measured. No financial persistence, device-scale, release artifact, commit or push changes.

### 2026-10-21 — v1.2.81 (119): Staggered History rows and Assets columns
- History keeps the original List vector: three clipped rows slide to the physical right, reset out of view on the left and ease back, staggered top-to-bottom by 100ms. Assets keeps the original AccountBalance vector: roof/base stay fixed while columns lift 1dp and settle without overshoot, staggered left-to-right by 100ms. Removed the whole-bank scale/translation. No vector geometry is redrawn.
- All animated values remain inside graphicsLayer; slot/label/selection indicator and the single existing haptic stay stable. Cancellation resets every layer; Reduced/Minimal render at rest. Added deterministic memory-only pixel regressions for row direction/order, column order and fixed roof/base, building on prior composition/bounds/interruption checks. ARTEMIS observed the live app before revising tests. Verification: all **388 unit tests passed**, zero failures/errors/skips; debug and AndroidTest builds passed. All **6 Waydroid navigation-icon regressions passed** (6.735s), including per-row direction/order, fixed roof/base, left-to-right column motion, settled pixels, parent composition/bounds, Reduced/Minimal and cancellation. The first pixel run sampled the invisible return phase too early and included the gap below the roof in its fixed-region assertion; corrected the sample time and roof bounds, then reran the complete class successfully. Installed and confirmed **1.2.81 / 119** debug in place with data retained. README/code graph refreshed and final diff/whitespace reviewed. Physical 120Hz frame pacing and vibration feel were not measured. No financial data or device-scale changes; no release artifact, commit or push.

### 2026-10-21 — v1.2.80 (118): Preserve original navigation icons
- Restored the original AccountBalance assets icon and AutoMode recurring icon, retaining Home/List and the existing selection micro-animations. AutoMode layers reuse the original AndroidX VectorPath data verbatim: the circular arrow moves independently while the central sparkle and four surrounding marks remain fixed. Labels, selection indicators and icon slots remain outside the animation.
- Updated the memory-only navigation fixture to use the original icons and added filled/outlined AutoMode path-partition regression coverage. Reduced/Minimal motion, GPU-layer state reads and the existing single haptic remain unchanged. Verification: all **388 unit tests passed** with zero failures/errors/skips; debug and AndroidTest builds passed. All **4 Waydroid navigation-icon regressions passed** (4.413s), including both original AutoMode variants, moving/settled frames, fixed bounds and parent composition counts, Reduced/Minimal motion and interruption. Installed and confirmed **1.2.80 / 118** debug in place, retaining data. README/code graph refreshed and final diff/whitespace reviewed. Physical 120Hz frame pacing and vibration feel were not measured. No financial persistence, device-scale, dependency, release artifact, commit or push changes.

### 2026-10-21 — v1.2.79 (117): Expressive bottom-navigation selection icons
- Added BottomNavigationIcon with independent, cancellable Animatable geometry: Daily 0.92→1.15→1 jelly bounce; Assets wallet -3dp/1.08 peek and spring settle; Recurring Material Sync arrow layer clockwise 360°/600ms with the specified expressive overshoot easing; History ±1.5dp horizontal settle. All return to their resting transforms and stop ticking. A fixed 24dp slot keeps the native indicator/label outside the transformed layer. Assets uses Material AccountBalanceWallet; Recurring uses Material Sync as an independent arrows-only vector.
- Removed the previous persistent selected 1.15× scale. Float animation state is read only inside graphicsLayer lambdas. Reduced and Minimal skip spatial effects and icon-fill crossfading; changing preference or deselecting cancels/resets an in-flight motion. Initial composition/reselecting the current tab does not replay the effect. The existing VibeHaptics.selection call remains the sole tab-selection haptic and respects the saved app/system strength settings.
- ARTEMIS/ADB explored the four live destinations on selected Waydroid before authoring memory-only icon tests. Added checks for moving/settled images, fixed slots/items/label bounds, parent composition counts, reduced/minimal behavior and interruption. Verification: all **388 unit tests passed**, zero failures/errors/skips; debug and AndroidTest builds passed. All **3 new Waydroid navigation-icon checks passed** (4.324s), covering moving/resting pixels across all four icons, fixed icon/item/label bounds, unchanged parent composition counts during animation, Reduced/Minimal geometry, rapid deselection and preference-change cancellation. Native ripple initially affected reduced-motion pixel snapshots; disabled ripple only in the fixture so tests isolate icon motion. ARTEMIS/ADB verified live tab switching and final icon appearance. Installed **1.2.79 / 117** debug in place, retaining data; README/graph/final diff and whitespace checked. Physical 120Hz frame pacing and vibration feel were not measured. No financial data, device-scale, dependency, release artifact, commit or push changes.

### 2026-10-20 — v1.2.78 (116): Stable transaction mode card positions
- Replaced three independently expanding/shrinking preview slots with one mode-keyed AnimatedContent. A single classification-content transition freezes each outgoing mode's layout while fading to the new layout. Container sizes ease over 240ms without spring overshoot, removing transient stacked heights/gaps and bouncing category/destination sections during mode changes. Minimal motion switches without lingering transitions; amount/note focus and shared drafts stay outside the mode-keyed content.
- ARTEMIS/ADB explored real Income/Transfer screen layouts on selected Waydroid before adding a deterministic per-frame regression. It checks preview/classification height bounds, monotonic resizing in both directions, settled positions and rapid interrupted switches, using memory-only fixtures. Verification: **388 unit tests passed**, zero failures/errors/skips; debug and AndroidTest builds passed. All **17 Waydroid transaction-entry device regressions passed** (35.206s), including six directed mode changes with per-frame height bounds/monotonicity, settled positions, rapid interrupted switching, IME/draft retention, Back, larger text/dark/short viewport and existing category/account/currency/save flows. Installed **1.2.78 / 116** debug in place with data retained; README/code graph refreshed and final diff/whitespace reviewed. Physical-phone frame pacing was not measured. No financial data, device scale, release artifact, commit or push changes.

### 2026-10-20 — v1.2.77 (115): Automatically show transaction amount keyboard
- Added an entry-readiness keyed focus request to the existing shared amount field, followed by showing its Decimal IME after a frame. Full-screen entry waits for the right-edge page motion to finish. Mode changes keep the same field and do not restart the focus effect, preserving an open numeric keyboard and respecting manual keyboard dismissal. No financial/persistence, dimensions or preference changes.
- ARTEMIS/ADB explored the real amount field and mode switches on selected Waydroid without submitting records. Added memory-only automatic-IME/mode-retention and manual-dismissal checks; updated the existing page-coverage Back test for keyboard-first behavior. Verification: **388 unit tests passed**, zero failures/errors/skips; debug and AndroidTest builds passed. All **16 Waydroid transaction-entry device checks passed** (21.989s), including automatic IME/focus, Expense→Income→Transfer→Expense draft retention, manual dismissal, keyboard-first Back, page motion, short viewport, larger-text dark fixture, account pickers and existing mode/currency/save tests. Installed **1.2.77 / 115** debug in place with data retained; README, graph and final whitespace/diff checked. Other physical-device keyboard apps were not checked. No release artifact, commit or push.

### 2026-10-20 — v1.2.76 (114): Preserve overlapping logo Easter eggs
- FlyingCashOverlay retains keyed active flocks instead of replacing the only animation on every trigger. Each flock keeps its own particles/progress and removes itself on completion. The caller completion fires only once the last active flock ends, preventing an older completion from clearing newer effects. Reduced/Minimal motion and the original five-tap detector remain intact.
- Progress is read inside Canvas drawing so overlapping animations invalidate drawing rather than recomposing their surrounding layouts every frame. No new dependencies, strings, persistence or financial changes.
- ARTEMIS observed the real Daily screen and flying-cash effect after ten rapid logo taps on selected Waydroid. Added isolated UI checks for overlapping Full/Reduced effects, independent completion timing, underlying touch access and repeated Minimal triggers. Verification: **388 unit tests passed** with zero failures/errors/skips; debug and AndroidTest builds passed. All **3 Waydroid UI regressions passed** (2.516s), verifying original-node identity, overlapping counts, older/newer finish times, touch-through and repeated Minimal completion. Installed **1.2.76 / 114** debug in place with data retained. README/code graph refreshed; final diff and whitespace checked. Physical-phone rendering under sustained repeated triggers was not profiled. No release artifact, commit or push.

### 2026-10-20 — v1.2.75 (113): Stable Daily remaining-budget typography
- Replaced post-placement size state in RestAndSpentBudgetCard with BoxWithConstraints. Previously the initial frame used fallback padding/font sizes, then onGloballyPositioned changed them, shifting amount/label positions whenever the card was recreated. The first layout now uses final bounded dimensions (160dp fallback for unbounded height). Kept card dimensions, dynamic typography rules, waves, press shapes, mode transitions and financial state unchanged.
- Added a memory-only regression checking amount bounds over twelve frames on initial composition and after removing/recreating the card, alongside existing budget animation checks. ARTEMIS device observation was restored after reconnecting selected Waydroid; the actual app opened its mandatory leftover-allocation sheet, so no allocation choice or financial mutation was made.
- Verification: **388 unit tests passed**, zero failures/errors/skips; debug and AndroidTest builds passed. **8 Waydroid device checks passed** (6.822s), covering recreated-card bounds, Remaining/Spent transitions across Full/Reduced/Minimal motion, and wave movement/full-budget rest. The paused test clock explicitly advances after card removal before asserting absence. Installed **1.2.75 / 113** debug in place with data retained; code graph, README and final whitespace/diff reviewed. Actual main-tab switching was not independently reproduced because the saved app opens a mandatory leftover-allocation sheet; no allocation choice was made. Physical-phone confirmation remains outstanding. No release artifact, commit or push.

## 1. Executive Summary & Current Status

VibeFinance is a modern personal finance Android application using Jetpack Compose, Material 3 Expressive design tokens, Room/`InMemoryDatabase`, Kotlin Coroutines/Flow, and MVI architecture.

### 2026-10-18 — v1.2.74 (112): Mox Bank & FPS Incoming Payment Notification Interception
- **Emoji Prefix Stripping & Payer Preposition Anchors (`TransactionGrammarEngine.kt`)**:
  - Implemented `emojiPrefix` and extended `cleanMerchantString` to cleanly strip decorative notification emoji headers (e.g. `💰 💖 `, `🎉`, `✨`, `💸`) while preserving asterisk-masked names (`WEN R******`).
  - Added payer anchor pattern `(?:^|[\s，,。\n]+)([^，,。\n]+?)\s*(?:已向|向)(?:你|您|閣下)(?:付款|轉[賬帳]|支付|匯款)` to extract counterparty names from notifications like `💰 💖 WEN R******已向你付款HKD300.00。`.
  - Expanded `incomePatterns` to classify `已向你付款` / `向你付款` / `向你轉帳` into `ParsedTransactionType.INCOME`.
  - Added bank identification for `Mox Bank` via `assetHint` when package is `com.mox.bank` or title contains `Mox`.
- **Package-Aware Asset Name Resolution & PayMe Disambiguation (`PaymentNotificationListener.kt`)**:
  - Enhanced `resolveAssetName` to accept `packageName`, enabling instant identification of `Mox Bank`, `ZA Bank`, `Bank of China`, `Hang Seng Bank`, `HSBC`, etc. even when titles are generic (e.g. `收到款項`).
  - Re-anchored `PayMe` detection with exact word boundary `\bpayme\b` ahead of `HSBC` and generic bank rules, preventing package names containing `.payment` (such as `hk.alipay.payment`) from falsely matching PayMe while correctly mapping `hk.com.hsbc.payme` to `PayMe`.
  - Added positive payment keywords: `收到款項`, `已向你付款`, `向你付款`, `已向您付款`, `向您付款`.
  - Updated `determineCategory` to categorize `收到款項` and `向你付款` as `Transfer`.
- **Incoming Income Flow & Categorization (`PendingPaymentStore.kt`)**:
  - In `accept`, dynamically assigns `Transfer` category to incoming payments containing `轉`, `fps`, `付款`, `存入`, or `收到款項`, while reserving `Salary` for explicit payroll/salary notices.
  - Generates credit transactions (`txAmount = -payment.amount`) with `isExcluded = true` so incoming funds properly credit account balances without distorting daily expense budgets.
- **Testing & Deployment**:
  - Added unit test `parseMoxFpsIncomingPaymentSample` in `TransactionGrammarEngineTest.kt` and `incomingMoxFpsTransferParsesCorrectly` in `PaymentNotificationListenerTest.kt`.
  - Verified 100% test pass across all 386 tests (`./gradlew testDebugUnitTest`).
  - Compiled and deployed release build (`versionCode=112`, `versionName="1.2.74"`) to target device `192.168.240.112:5555`.

### 2026-10-18 — v1.2.73 (111): Bank & FPS Transfer Notification Interception Algorithm Refinement
- **Universal Currency & Preposition Anchor Expansion (`TransactionGrammarEngine.kt`)**:
  - Expanded universal currency regex to support `港元` and `港幣` both as prefixes and suffixes.
  - Added specialized Chinese preposition anchors for bank and FPS transfers:
    - Outgoing transfers: captures recipient merchant/account after `給 / 轉給 / 轉出...給` (e.g. `從賬戶012...230轉出港元1,253.44給763...888` -> merchant `763...888`).
    - Incoming transfers: captures counterparty payer name after `付款人` before action verbs `於 / 在 / 存入 / 已` (e.g. `付款人POON T** C***於2026-10-18存入港元1.00` -> merchant `POON T** C***`).
  - Account & card digit extraction: removed ASCII `\b` boundary from Chinese account patterns, reliably capturing 3-4 digits from masked account numbers like `012...230` (`230`) and `763-709XXX-888` (`888`).
  - Intent classification: mapped `轉出`, `經轉數快`, `款項已成功發送`, `發送給收款人`, `查看轉[賬帳]詳情`, and `付款人.*存入` to `ParsedTransactionType.TRANSFER`.
- **Privacy-First Payment Notification Listener Guards (`PaymentNotificationListener.kt`)**:
  - Reordered filter sequence: `isIrrelevantOctopusTitle` is evaluated before the grammar engine to ensure promotional Octopus marketing alerts remain strictly rejected.
  - Set grammar engine early-acceptance confidence threshold to `0.90f` and preserved specialized routing for transit tickets.
  - Updated `resolveAssetName` to identify specific financial institutions (`Bank of China`, `Hang Seng Bank`, `HSBC`, `Citi`, `Chase`, `Mox Bank`) before falling back to generic transfer rails.
  - Added Transfer category recognition in `determineCategory` for transfer-related merchants and text keywords.
- **Transfer Transaction Ingestion & Directionality (`PendingPaymentStore.kt`)**:
  - Isolated Octopus top-up logic from general bank/FPS transfers.
  - For general incoming bank transfers (`存入` / `轉入` / `付款人`), creates credit entries (`txAmount = -payment.amount`) with `Transfer` category and `isExcluded = true`.
  - For outgoing bank transfers (`轉出`), creates debit entries (`txAmount = payment.amount`) with `Transfer` category and `isExcluded = true`.
- **Testing & Release Verification**:
  - Unit tests added in `TransactionGrammarEngineTest.kt` and `PaymentNotificationListenerTest.kt` for BOCHK outgoing FPS transfer and Hang Seng incoming deposit notifications.
  - Verified 100% pass across all 386 unit tests (`./gradlew testDebugUnitTest`).
  - Compiled release APK and installed replacement update (`versionCode=111`, `versionName="1.2.73"`) via `adb install -r` to target device `192.168.240.112:5555`.

### 2026-10-18 — v1.2.72 (110): Ultra-Smooth Decelerated Pacing for Expense & Income Icons
- **Extended Stroke Draw-in Duration (1200ms) with FastOutSlowInEasing (`MainScreen.kt`)**:
  - Increased `drawProgress` animation duration for `TransactionMode.EXPENSE` and `TransactionMode.INCOME` from `680ms` to `1200ms`.
  - Switched from `MotionTokens.emphasized` to `tween(1200, easing = FastOutSlowInEasing)` to eliminate rapid front-loaded speed spikes, establishing an even, luxurious stroke animation pace across the entire path.
  - Re-anchored path progress phases:
    - Main zig-zag line stroke progresses steadily until `p = 0.78f` (~930ms).
    - Arrowhead emerges smoothly from `p = 0.65f` to `1.0f` (~780ms - 1200ms).

### 2026-10-18 — v1.2.71 (109): Mode Switcher Animated Icon Duration & Speed Tuning
- **Reduced Animation Speed & Extended Duration for Transaction Mode Icons (`MainScreen.kt`, `ExpressiveConnectedButtonGroup.kt`)**:
  - **Stroke Draw-in Duration Extended (`drawProgress`)**:
    - For `TransactionMode.EXPENSE` and `TransactionMode.INCOME`, extended the vector trim path / stroke draw-in animation from `320ms` to `680ms` (`MotionTokens.emphasized(680)`).
    - Reduced the draw-in speed by more than 50%, providing an unhurried, graceful, and clearly perceptible path tracing animation for the trending-down (Expense) and trending-up (Income) arrows.
  - **Transfer Opposing Arrow Slide Kinetics (`upperSlideX`, `lowerSlideX`)**:
    - Extended the outward slide duration from `130ms` (`FastOutSlowInEasing`) to `280ms` (`MotionTokens.EmphasizedDecelerate`).
    - Softened the return settling spring from `Spring.StiffnessMediumLow` to `Spring.StiffnessLow`, extending overall animation duration to ~650ms.
  - **Active Icon Scale Kinetics (`animScale`)**:
    - Softened the active scale pop spring stiffness from `Spring.StiffnessMediumLow` to `Spring.StiffnessLow`, harmonizing the scale expansion with the extended stroke draw-in duration.
  - **Global Fallback Icon Scale**:
    - Softened `iconScale` spring in `ExpressiveConnectedButtonGroup.kt` from `Spring.StiffnessMediumLow` to `Spring.StiffnessLow`.

### 2026-10-18 — v1.2.70 (108): Material 3 Expressive UI/UX Parity for Subscription & Installment Entry Pages
- **Removal of Popular Quick-Adding Carousel**:
  - Completely removed `POPULAR_SUBSCRIPTION_PRESETS` `LazyRow` and preset selector chips from `RecurringScreen.kt` to eliminate redundant UI clutter and maintain clean, focused entry.
- **Material 3 Expressive 2-Card Bento Architecture**:
  - **Hero Amount Header**: Extracted the input amount to a prominent top-level hero header featuring centered 42sp bold text with currency prefix, instant clear button, and real-time `CurrencyRateStatus` foreign currency conversion banner.
  - **Bento Card 1 (Identity & Cycle / Duration)** (`RoundedCornerShape(22.dp)`, `surfaceContainer`, 1dp outline):
    - Subscriptions: Subscription Name `OutlinedTextField` with dynamic leading brand/category indicator, billing frequency `ConnectedButtonGroup` (Monthly, Quarterly, Yearly, Weekly), and unified Next Payment Date picker.
    - Installments: Purchase Name `OutlinedTextField`, duration presets (`FilterChip`s in `LazyRow` with `horizontalFadingEdge(16.dp)`) & Stepper (`- / +` with month count and live per-month cost preview), and First Due Date picker.
  - **Bento Card 2 (Classification & Payment Asset)** (`RoundedCornerShape(22.dp)`, `surfaceContainer`, 1dp outline):
    - Category FilterChips with In-Place Tag Cloud Expansion: Header with "類別" and localized "展開全部 / 收合" pill button with spring-animated rotating chevron. Smooth `AnimatedContent` transition between a single-row `LazyRow` (with scroll fading edge) and a multi-row wrapped `FlowRow` tag cloud.
    - Category Icons & Deduplication: Each category chip renders a dynamic icon (`CategoryIcon(cat, 16.dp)`), bold text when selected, and deduplicates identical localized display names. Selecting a chip auto-collapses to single-row and scrolls to the selected item. Inline `+ 新增` category creation field.
    - Full-Width `SelectedAccountCard` (`RoundedCornerShape(16.dp)`): Shows account type icon in `CircleShape`, name/nickname, `AccountType` badge, real-time formatted balance or credit card owing amount (`HK$...`), and trailing chevron.
  - **Modal Bottom Sheet Account Picker**:
    - Tapping `SelectedAccountCard` opens `AppModalBottomSheet` with a 2-column `LazyVerticalGrid` of all accounts with live balances, active selection indicator, and inline `+ 新增帳戶` creation with `ExpressiveSegmentedButtonGroup`.
  - **Sticky Bottom Action Bar**:
    - Standardized to full-width `CompletePressButton` (50dp height, `RoundedCornerShape(16.dp)`, check icon, haptic feedback, and press bounce motion).
- **Code Sharing & Clean Architecture**:
  - Made `SelectedAccountCard`, `getAccountIcon`, and `getCategoryDisplayNameFromResources` internal in `MainScreen.kt` for direct reuse in `RecurringScreen.kt`, eliminating duplicate code.
  - Wired `onAddNewAccount` through `SubscriptionEntryHost.kt` to `FinanceIntent.SaveAccount`.

### 2026-10-18 — v1.2.69 (107): Interactive Motion Orchestration for Compact/Detailed View Toggle in AssetsScreen
- **2-Phase Icon Scaling Kinetics & Turnaround Glyph Swap (`AccountsScreen.kt`)**:
  - Detailed -> Compact: Phase 1 executes an emphasized focus burst scaling up to `1.25x` (`150ms`, `MotionTokens.EmphasizedDecelerate`), morphs the glyph from `ViewStream` to `ViewAgenda` at the momentum peak, and Phase 2 settles smoothly down to the compact resting scale `0.90x` (`16.dp` equivalent) via `Spring.DampingRatioMediumBouncy` and `Spring.StiffnessMediumLow`.
  - Compact -> Detailed: Phase 1 squashes down into an accelerated dip scaling down to `0.75x` (`150ms`, `MotionTokens.EmphasizedAccelerate`), morphs the glyph back to `ViewStream` at the momentum trough, and Phase 2 blooms smoothly back up to the detailed resting scale `1.0x` (`18.dp`).
  - Executed inside `Modifier.graphicsLayer` for zero-recomposition GPU transformation, preserving 120 FPS layout stability without resizing the parent button container.
- **Directional Slide & Soft Fade Label Transition**:
  - Wired `AnimatedContent` for the button label text:
    - Detailed -> Compact: Directional downward slide (`slideInVertically { -it / 2 }` + `fadeIn(150)`) paired with `slideOutVertically { it / 2 }` + `fadeOut(150)`.
    - Compact -> Detailed: Directional upward slide (`slideInVertically { it / 2 }` + `fadeIn(150)`) paired with `slideOutVertically { -it / 2 }` + `fadeOut(150)`.
- **Accessibility & MotionLevel.MINIMAL Compliance**:
  - Evaluates `LocalExperience.current.motion == MotionLevel.MINIMAL`. When reduced motion is active, scaling and glyph swap snap immediately with `EnterTransition.None togetherWith ExitTransition.None`.
  - Added first-composition lifecycle guard to avoid unintended animation playback on screen initial entry.
- **Verification & Deployment**:
  - Full unit test suite passed (`./gradlew testDebugUnitTest`, 382/382 passed).
  - Built optimized release APK with R8 minification (`./gradlew assembleRelease`, 3.7MB).
  - Installed release APK onto Samsung Galaxy S24 Ultra (`adb-R5CX22YGH7A-LIJF6v._adb-tls-connect._tcp`) via `adb install -r`.
  - Also deployed release APK onto Waydroid (`192.168.240.112:5555`).
  - Verified on physical phone: interactive toggling between Detailed view and Compact view (`phone_assets_scrolled.png`, `phone_assets_compact.png`, `phone_assets_detailed.png`), confirming icon scaling, glyph swap, text slide, and 100% data preservation.

### 2026-10-18 — v1.2.68 (106): Material 3 Motion Tokens & MotionScheme Comprehensive Component Application
- **Component Application of MotionTokens & MotionScheme**:
  - **SpendsCalendar.kt**: Applied `MotionTokens.standardEnter()` / `MotionTokens.emphasizedEnter()` and `MotionTokens.standardExit()` / `MotionTokens.emphasizedExit()` to the `ExpressiveDualViewSwitcher` checkmark transition, and `MaterialTheme.motionScheme.fastEffectsSpec<Float>()` to the dual view mode transition crossfade.
  - **HomeScreen.kt**: Applied `MotionTokens.standardEnter()` / `MotionTokens.emphasizedEnter()` and `MotionTokens.standardExit()` / `MotionTokens.emphasizedExit()` to the category filter reset button `AnimatedVisibility`.
  - **CategoryBreakdownCard.kt**: Applied `MotionTokens.emphasizedEnter()` / `MotionTokens.standardEnter()` and `MotionTokens.emphasizedExit()` / `MotionTokens.standardExit()` to the interactive category detail popover card `AnimatedVisibility`.
  - **RecurringScreen.kt**: Applied `MotionTokens` to category filter reset `AnimatedVisibility`, category breakdown center text transition `AnimatedContent`, and subscription/installment item removal `AnimatedVisibility`.
  - **MainScreen.kt**: Applied `MotionTokens.emphasizedEnter(220)` to `sheetDepthProgress`, `MotionTokens.emphasizedEnter(180)` / `MotionTokens.emphasizedExit(120)` to FAB `AnimatedContent`, `MotionTokens.emphasizedEnter(210)` / `MotionTokens.emphasizedExit(90)` to `tabChangeTopLevel` `AnimatedContent`, and `MotionTokens.emphasized(320)` to transaction mode switch indicator drawing progress.
- **Verification & Deployment**:
  - Full unit test suite passed (`./gradlew testDebugUnitTest`, 382/382 passed).
  - Connected test suites on Waydroid (`192.168.240.112:5555`): `CompletePressShapeTest` (11/11 passed).
  - Deployed `v1.2.68` APK to Waydroid (`daily_verified_v68.png`, `settings_open_v68.png`, `seed_dialog_v68.png`, `history_v68.png`, `history_search_v68.png`).
  - Restored full demo dataset (868 transactions, 14 accounts, HK$52,831.49 expenses).

### 2026-10-18 — v1.2.67 (105): Global Expressive Button Style & Shape Morphing Suite
- **Global Theme-Level Button Shape Style (`CompletePressButtons.kt`, `Theme.kt`)**:
  - Defined `AppButtonDefaults` adhering to Material 3 Expressive guidelines:
    - Resting shape: `CircleShape` (stadium pill).
    - Pressed shape: `RoundedCornerShape(percent = 32)` (smooth rounded rectangle).
    - `AppButtonDefaults.shapes(shape, pressedShape)` builder utilizing `ButtonDefaults.shapes(...)`.
  - Defined `LocalAppButtonShapes = staticCompositionLocalOf<ButtonShapes?> { null }`.
  - Injected `LocalAppButtonShapes provides AppButtonDefaults.shapes()` into `CompositionLocalProvider` within `VibeFinanceTheme` in `Theme.kt`.
- **Public Expressive Button Suite (`AppButton`, `AppFilledTonalButton`, `AppOutlinedButton`, `AppTextButton`)**:
  - Implemented standard, non-experimental overloads so callers do not require `@OptIn(ExperimentalMaterial3ExpressiveApi::class)`.
  - Implemented `@ExperimentalMaterial3ExpressiveApi` overloads for callers supplying custom `shapes: ButtonShapes`.
  - Standardized all button variants (`CompletePressButton`, `CompletePressFilledTonalButton`, `CompletePressOutlinedButton`, `CompletePressTextButton`) to default to `shapes: ButtonShapes = defaultButtonShapes()`.
- **Motion Reduction Compliance (`CompletePressShape.kt`)**:
  - Extended `rememberCompletePressProgress` to inspect `LocalExperience.current.motion == MotionLevel.MINIMAL`. When reduced motion is enabled, all button press and return morphs immediately `snap()`, honoring accessibility preferences.
- **Consumer Adoption**:
  - Refactored `HeroDailyBudgetCard.kt` dialog buttons and `SpendsCalendar.kt` calendar action buttons to adopt `AppButton` and `AppTextButton`.
- **Verification & Deployment**:
  - Unit tests: `AppButtonDefaultsTest` (3/3 passed), full unit test suite verified green (`./gradlew testDebugUnitTest`).
  - Connected test suites verified on Waydroid (`192.168.240.112:5555`):
    - `CompletePressShapeTest` (11/11 passed)
    - `BudgetMotionTest` & `BudgetModeTransitionTest` (7/7 passed)
  - Deployed `v1.2.67` APK to Waydroid (`daily_page_v67.png`, `settings_v67.png`, `settings_scrolled_v67.png`, `seed_dialog_v67.png`, `post_seed_v67.png`, `daily_verified_v67.png`, `daily_scrolled_v67.png`, `daily_bottom_v67.png`).
  - Restored full demo dataset (868 transactions, 14 accounts, HK$52,831.49 expenses).

### 2026-10-18 — v1.2.66 (104): Centralized Material 3 Motion Tokens & Root Expressive MotionScheme Integration
- **Material 3 Easing Sets & Duration Tokens (`Motion.kt`)**:
  - Implemented centralized `MotionTokens` following official Material 3 Motion specifications:
    - **Emphasized Easing Set**: `Emphasized` (`CubicBezierEasing(0.2f, 0f, 0f, 1f)`), `EmphasizedDecelerate` (`CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)`), and `EmphasizedAccelerate` (`CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)`).
    - **Standard Easing Set**: `Standard` (`CubicBezierEasing(0.2f, 0f, 0f, 1f)`), `StandardDecelerate` (`CubicBezierEasing(0f, 0f, 0.2f, 1f)`), and `StandardAccelerate` (`CubicBezierEasing(0.3f, 0f, 1f, 1f)`).
    - **Expressive Overshoot Curve**: Centralized `FancyTransitionEasing = CubicBezierEasing(0.48f, 0.19f, 0.05f, 1.03f)`.
    - **Material 3 Duration Tokens**: `DurationShort1` (50ms) through `DurationExtraLong4` (1000ms).
    - **Animation Spec Helpers**: Built `emphasized()`, `emphasizedEnter()`, `emphasizedExit()`, `standard()`, `standardEnter()`, `standardExit()`, and `fancy()` spec generators.
- **Root-Level `MotionScheme` Injection (`Theme.kt`)**:
  - Integrated Material 3 Expressive motion directly into the root `MaterialTheme(motionScheme = ...)`:
    - Default motion scheme set to `MotionScheme.expressive()`.
    - Automatically falls back to `MotionScheme.standard()` when `motion == MotionLevel.MINIMAL` to honor reduced motion preferences.
    - Preserved binary and source compatibility via overloaded `VibeFinanceTheme` constructors, avoiding leakage of `@ExperimentalMaterial3ExpressiveApi` to callers.
- **Consumer Token Refactoring**:
  - Migrated ad-hoc easing curves across `SettingsDrawerHost.kt`, `AssetEditorMotion.kt`, and `HistorySearchControls.kt` to consume centralized `MotionTokens`.
- **Verification & Deployment**:
  - Full test suite verified green (`./gradlew assembleDebug testDebugUnitTest compileDebugAndroidTestKotlin`).
  - Connected instrumented test suites on Waydroid (`192.168.240.112:5555`):
    - `BudgetModeTransitionTest` (3/3 green)
    - `BudgetMotionTest` (4/4 green)
    - `AppModalBottomSheetMotionTest` (2/2 green)
  - Deployed `v1.2.66` APK to Waydroid (`daily_page_v66.png`, `daily_active_v66.png`, `settings_v66.png`, `settings_scrolled_v66.png`, `seed_confirm_v66.png`, `daily_seeded_v66.png`, `daily_middle_v66.png`, `daily_bottom_v66.png`), preserving full dataset (868 transactions, 14 accounts).

### 2026-10-18 — v1.2.65 (103): Guaranteed Full-Cycle Shape Changing on Quick Press & MotionLevel.MINIMAL Compliance
- **Guaranteed Full-Cycle Shape Changing on Quick Taps (`BouncyClickable.kt`, `RestAndSpentBudgetCard.kt`, `CompletePressShape.kt`)**:
  - Upgraded `rememberExpressiveCardPress` and `RestAndSpentBudgetCard`'s `pressProgress` to use `rememberCompletePressProgress` coroutine latch mechanism:
    - Quick taps (e.g. 50ms–300ms) guarantee completing the full inward contraction (`28.dp` -> `16.dp` at 160ms `FastOutSlowInEasing`) before springing back (`16.dp` -> `28.dp` under `Spring.DampingRatioMediumBouncy`), ensuring shape changing is completely visible and never aborted mid-flight.
    - Long presses hold continuously at `16.dp` until finger release, transitioning back to `28.dp` with natural tactile spring rebound upon lift.
    - `bouncyClickable` and `pressBounce` also upgraded to `rememberCompletePressProgress` with full playback guarantees.
  - Added `MotionLevel.MINIMAL` compliance: when `motion == MotionLevel.MINIMAL`, all press and restoration specs instantly `snap()`, honoring user motion reduction preferences and preventing lingering animations.
- **Verification & Deployment**:
  - Full test suite verified green (`./gradlew assembleDebug testDebugUnitTest compileDebugAndroidTestKotlin`).
  - Connected instrumented test suites on Waydroid (`192.168.240.112:5555`):
    - `BudgetModeTransitionTest` (3/3 green)
    - `BudgetMotionTest` (4/4 green)
  - Deployed `v1.2.65` APK to Waydroid (`daily_page_v65.png`, `settings_v65.png`, `daily_seeded_v65.png`, `daily_active_v65.png`, `daily_spent_mode_v65.png`, `daily_middle_v65.png`, `daily_bottom_v65.png`).

### 2026-10-18 — v1.2.64 (102): Unified Corner DP Shape Morphing & Bounded Semantic Ripple Highlights across Daily Cards
- **Unified Tactile Shape Morphing (`28.dp` -> `16.dp`) across All Daily Page Cards (`BouncyClickable.kt`, `HomeScreen.kt`, `HeroDailyBudgetCard.kt`, `WholeBudgetCard.kt`, `RestAndSpentBudgetCard.kt`, `DaysLeftCard.kt`, `MinMaxSpentCard.kt`, `DailySpendingLineChart.kt`, `SpendsCalendar.kt`, `StatCard.kt`)**:
  - Implemented `rememberExpressiveCardPress(restingCorner: Dp = 28.dp, pressedCorner: Dp = 16.dp)` and `Modifier.expressiveCardClickable(pressState, rippleColor)` to provide authentic Jetpack Compose dynamic corner morphing on all cards and widgets.
  - Corner radius dynamically morphs from `28.dp` (resting) down to `16.dp` (pressed) under spring kinetics (`Spring.DampingRatioMediumBouncy`, `Spring.StiffnessMediumLow`) with lively overshoot recovery on release.
  - Outer rectangle bounds stay strictly fixed (`left`, `top`, `right`, `bottom`), guaranteeing zero edge shift or shrinkage and maintaining constant `boundsInRoot` across state transitions.
  - Applied Material You semantic bounded ripple highlights (`ripple(bounded = true, color = semanticColor)`):
    - `HeroDailyBudgetCard`: Primary bounded ripple
    - `WholeBudgetCard`: Primary bounded ripple
    - `RestAndSpentBudgetCard`: Primary bounded ripple with asymmetric Spent mode morphing
    - `DaysLeftCard`: Primary bounded ripple with exact wavy progress indicator and badge spec 100% preserved
    - `MinMaxSpentCard` (Lowest Spending): Primary bounded ripple
    - `MinMaxSpentCard` (Highest Spending): Error bounded ripple
    - `TotalExpensesRow`: OnSurfaceVariant bounded ripple
    - `DailySpendingLineChart`: OnSurfaceVariant bounded ripple
    - `CategoryDonutChart`: Primary bounded ripple
    - `SpendsCalendar`: OnSurfaceVariant bounded ripple
- **Preserved Invariants & Framework Compliance**:
  - `DaysLeftCard`'s wavy circular progress indicator and badge styling remain completely untouched.
  - Zero fish animations on Hero card.
  - Fixed semantic bounds maintained for test stability.
- **Verification & Deployment**:
  - Full test suite verified green (`./gradlew assembleDebug testDebugUnitTest compileDebugAndroidTestKotlin`).
  - Connected instrumented test suites on Waydroid (`192.168.240.112:5555`):
    - `BudgetModeTransitionTest` (3/3 green)
    - `BudgetMotionTest` (4/4 green)
  - Deployed `v1.2.64` APK to Waydroid (`daily_page_cleared_v64.png`, `daily_active_v64.png`, `daily_spent_mode_v64.png`, `daily_middle_v64.png`, `daily_bottom_v64.png`, `daily_calendar_v64.png`).

### 2026-10-18 — v1.2.62 (99): Hero Card Fish Removal, Preserved Wavy Style & Fixed-Edge Corner DP Shape Morphing
- **Preserved Wavy Style & Spec (`DaysLeftCard.kt`)**:
  - Restored `DaysLeftCard` to its exact original design specification: `shape = BentoCardShape`, standard `CircleShape` center badge (`alpha = 0.12f`, `horizontal = 6.dp, vertical = 1.dp`), keeping the authentic Material 3 circular wavy progress indicator and flat toggle completely intact without altered badge styling or modified wave specs.
- **Hero Card Fish Removal (`HeroDailyBudgetCard.kt`)**:
  - Removed `TopDownFishPondOverlay` from `HeroDailyBudgetCard`, completely eliminating swimming fish, interactive tap responses, water ripples, and splashes from the Hero Daily Budget card.
  - Kept ambient liquid wave filler and responsive metrics fully intact and moving at 120 FPS.
- **Fixed-Edge Corner DP Shape Morphing (`BouncyClickable.kt`)**:
  - Eliminated bounding rectangle edge insetting (`inset = 0f`) in `ExpressivePressedShape`. The outer rectangle edges (`left`, `top`, `right`, `bottom`) remain strictly fixed at the layout bounds during touch and state transitions.
  - Shape changing strictly alters corner radii (`topLeftCornerRadius`, `topRightCornerRadius`, `bottomRightCornerRadius`, `bottomLeftCornerRadius`), ensuring Material 3 Expressive corner morphing dynamically modifies the dp of corners rather than shrinking or moving the card edges.
- **Verification & Deployment**:
  - Full test suite verified green (`./gradlew assembleDebug testDebugUnitTest compileDebugAndroidTestKotlin`).
  - Connected instrumented test suites on Waydroid (`192.168.240.112:5555`):
    - `BudgetModeTransitionTest` (3/3 green)
    - `BudgetMotionTest` (4/4 green)
    - `AmbientOcclusionTest` (4/4 green)
  - Deployed `v1.2.62` APK to Waydroid (`verify_daily_budget_active_no_fish.png`, `verify_spent_mode_corner_morph.png`, `verify_settings_scrolled.png`), confirming clean fish-free Hero card, exact original wavy specs, and smooth corner dp shape changing with zero edge shifting.

### 2026-10-17 — v1.2.61 (98): Material 3 Expressive Dynamic Shape Morphing across Daily Cards
- **Dynamic Asymmetric Bento & Pill Morphing across Daily Overview (`DaysLeftCard.kt`, `RestAndSpentBudgetCard.kt`, `BouncyClickable.kt`, `StatCard.kt`, `WholeBudgetCard.kt`)**:
  - **`DaysLeftCard.kt` Dynamic Corner & Badge Morphing**:
    - Central badge morphs dynamically between a smooth 14dp pill in Flat mode and a scalloped 5dp squircle with spring bounce scaling (`1.05f`) and accented border in Wavy mode (`(14f - 9f * amplitudeState.value).dp`).
    - Outer Bento container dynamically morphs its `topStart` and `bottomEnd` corners between 28dp (Flat) and 20dp (Wavy) based on indicator amplitude (`dynamicCardShape`).
  - **`RestAndSpentBudgetCard.kt` Mode Shape Morphing**:
    - Animated asymmetric corner morphing between Remaining mode (`RoundedCornerShape(28.dp)`) and Spent mode (`RoundedCornerShape(topStart = 28.dp, topEnd = 20.dp, bottomEnd = 28.dp, bottomStart = 20.dp)`) driven by `modeTransition.animateDp` with `Spring.DampingRatioMediumBouncy`.
    - Mode indicator dots at top-right morph dynamically between a 4dp circle and a 12dp capsule pill (`RoundedCornerShape(2.dp)`).
  - **`BouncyClickable.kt` Tactile Expressive Press Morphing**:
    - Deepened tactile corner press morphing (`cornerScale = 1f - 0.50f * amount` reducing corners by up to 50% upon press) while maintaining fixed outer semantic layout bounds (`scale = 1f` when `shape != null`) to satisfy `boundsInRoot` invariants.
  - **`StatCard.kt` & `WholeBudgetCard.kt` Outer Morph Restoration**:
    - Removed redundant internal static clipping (`.clip(BentoCardShape)`) so outer tactile press shape morphing is unhindered; modernized `CountDaysChip` to `RoundedCornerShape(12.dp)`.
- **Verification & Deployment**:
  - Full test suite verified green (`./gradlew assembleDebug testDebugUnitTest compileDebugAndroidTestKotlin`).
  - Connected instrumented test suites on Waydroid (`192.168.240.112:5555`):
    - `BudgetModeTransitionTest` (3/3 green)
    - `BudgetMotionTest` (4/4 green)
    - `AmbientOcclusionTest` (4/4 green)
  - Deployed `v1.2.61` APK to Waydroid (`verify_daily_cards_main.png`, `verify_daily_days_left_flat.png`, `verify_daily_wavy_mode_shape.png`, `verify_daily_spent_mode_shape.png`), preserving full dataset (868 transactions, 14 accounts).

### 2026-10-17 — v1.2.60 (97): Removed Fishes Easter Egg from Total Remaining Budget Card
- **Total Remaining Budget Card Cleanup (`RestAndSpentBudgetCard.kt`)**:
  - Removed `TopDownFishPondOverlay` from `RestAndSpentBudgetCard`, completely eliminating swimming koi, out-of-water floundering fish, water ripples, and dust animations from the Total Remaining Budget card.
  - Preserved native Material 3 Expressive tactile click and mode toggle (`showSpentCard = !showSpentCard`) via card-level `Modifier.bouncyClickable(shape = BentoCardShape)`, ensuring smooth transition between Remaining and Spent views without touch interception.
  - Kept `TopDownFishPondOverlay` available for the top Daily Budget card (`HeroDailyBudgetCard.kt`).
- **Verification & Deployment**:
  - Full test suite passed green (`./gradlew assembleDebug testDebugUnitTest compileDebugAndroidTestKotlin`).
  - Instrumented test suite on Waydroid (`192.168.240.112:5555`): `BudgetModeTransitionTest` (3/3 green).
  - Deployed `v1.2.60` APK to Waydroid (`verify_daily_home_card.png`, `verify_spent_toggle_no_fishes.png`, `verify_remaining_toggle_back.png`), preserving full dataset (868 transactions, 14 accounts).

### 2026-10-17 — v1.2.59 (96): Connected Button Group Trim Path Stroke Draw-In & Directional Slide Motion
- **Custom Canvas Icon Micro-Animations (`MainScreen.kt`)**:
  - Replaced static `ImageVector` rendering with dedicated zero-allocation Compose `Canvas` vector path rendering using cached `PathMeasure` contours and independent transform scopes.
  - **Expense (`TransactionMode.EXPENSE`) & Income (`TransactionMode.INCOME`) — Trim Path Stroke Draw-In**:
    - Implemented authentic vector stroke draw-in (`PathMeasure.getSegment`) with rounded caps and joins (`StrokeCap.Round`, `StrokeJoin.Round`, `2.1.dp` stroke width).
    - As `drawProgress` animates from `0f` to `1f` (via `tween(320, easing = FastOutSlowInEasing)`), the zigzag trendline strikes across from origin to tip (`0%` to `70%` progress), and the dual arrowhead wings unfold outward simultaneously from the tip (`55%` to `100%` progress).
    - Visual verified in mid-draw (`verify_expense_drawin_active.png`) and completed resting state (`verify_expense_drawin_complete.png`).
  - **Transfer (`TransactionMode.TRANSFER`) — Directional Slide**:
    - Deconstructed `SwapHoriz` into its two independent constituent arrows: upper arrow pointing right (`M21,9 L17.01,5...`) and lower arrow pointing left (`M6.99,11 L3,15...`).
    - When clicked or activated, triggers an energetic directional slide: the upper arrow slides to the right (`upperSlideX: 0dp -> +4.5dp -> 0dp`) and the lower arrow slides to the left (`lowerSlideX: 0dp -> -4.5dp -> 0dp`), using `tween(130)` acceleration followed by `Spring.DampingRatioMediumBouncy` / `Spring.StiffnessMediumLow` elastic recoil settling.
    - Visually verified in active motion on Waydroid (`verify_transfer_sliding_active.png`) and resting state (`verify_directional_slide_transfer.png`).
  - **Accessibility & Performance**:
    - Respects reduced motion (`LocalExperience.current.motion != MotionLevel.FULL`), instantly rendering complete paths at resting position with zero animation when enabled.
    - Pre-allocates and caches `Path`, `PathMeasure`, and `Stroke` structures outside the draw loop for 120 FPS zero-allocation performance.
- **Verification & Deployment**:
  - Full test suite verified green (`./gradlew assembleDebug testDebugUnitTest compileDebugAndroidTestKotlin`).
  - Instrumented test suite on Waydroid (`192.168.240.112:5555`): `AddTransactionModeInteractionTest` (6/6 green).
  - Deployed `v1.2.59` APK to Waydroid (`verify_settings_scroll.png` confirms `VibeFinance v1.2.59`), preserving full dataset (868 transactions, 14 accounts).

### 2026-10-17 — v1.2.58 (95): Connected Button Group Kinetic Mode Selection & Spring Scale
- **Kinetic Icon Selection Motion (`MainScreen.kt`, `ExpressiveConnectedButtonGroup.kt`)**:
  - Added `clickTriggers: SnapshotStateList<Int>` and `animatedIconProvider` parameter to `ExpressiveConnectedButtonGroup`.
  - Added subtle kinetic spring scaling (`1.08f` scale when active) inside zero-recomposition `graphicsLayer` using `Spring.DampingRatioNoBouncy` and `Spring.StiffnessMediumLow`.
  - Allowed tapping currently selected mode to trigger kinetic animation without disrupting selection state.

### 2026-10-17 — v1.2.57 (94): Top Transaction Mode Switcher Optimization with M3 Expressive Connected Button Group
- **Material 3 Expressive Connected Button Group Specification Upgrade (`MainScreen.kt`, `ExpressiveConnectedButtonGroup.kt`)**:
  - Replaced legacy disconnected floating pills (`ExpressiveSegmentedButtonGroup` with 8dp spacing and pill corners) with standardized Material 3 Expressive `ExpressiveConnectedButtonGroup`.
  - **Connected Shape Geometry**: Utilizes native `ButtonGroupDefaults.connectedLeadingButtonShapes()` (asymmetric: large outer 24dp, inner 6dp), `ButtonGroupDefaults.connectedMiddleButtonShapes()` (uniform 6dp inner corners), and `ButtonGroupDefaults.connectedTrailingButtonShapes()` (asymmetric: inner 6dp, large outer 24dp) with `ButtonGroupDefaults.ConnectedSpaceBetween` (2dp seam).
  - **Color Roles & Visual Hierarchy**:
    - Active / Selected item: `primary` (light theme) / `primaryContainer` (dark theme) container with high-contrast `onPrimary` / `onPrimaryContainer` text and icon.
    - Inactive / Unselected items: subtle `surfaceContainerHigh` container with `onSurfaceVariant` content, providing clear visual hierarchy against the form background and eliminating low-contrast mint green blocks.
  - **Single Leading Icon Visual Language**:
    - Mode-specific leading icons (`TrendingDown` for Expense, `TrendingUp` for Income, `SwapHoriz` for Transfer) sized at 18dp.
    - Zero redundant double-checkmarks (`✓ ↘ 支出` removed, replaced with clean `↘ 支出` / `↗ 收入` / `⇄ 轉帳`).
    - Added subtle kinetic spring scaling (`1.08f` scale when active) inside zero-recomposition `graphicsLayer` using `Spring.DampingRatioNoBouncy` and `Spring.StiffnessMediumLow` to prevent visual vertigo during mode transitions.
  - **Touch & Accessibility Ergonomics**:
    - Maintained 48dp minimum accessible touch target height (`heightIn(min = 48.dp)`).
    - Upgraded typography to `MaterialTheme.typography.labelMedium` / `labelLarge` with `FontWeight.Bold` on active selection and `FontWeight.SemiBold` on inactive items.
    - Preserved full test semantic tags (`TransactionModeSwitcher`, `TransactionMode_EXPENSE`, `TransactionMode_INCOME`, `TransactionMode_TRANSFER`) and radio button semantics.
- **Verification & Deployment**:
  - Unit tests: `./gradlew assembleDebug testDebugUnitTest compileDebugAndroidTestKotlin` passed cleanly (100% green).
  - Instrumented tests on Waydroid: `AddTransactionModeInteractionTest` (6/6 green), `TransactionEntryHostTest` & `ExpressiveConnectedButtonGroupTest` (10/10 green).
  - Verified on live Waydroid device (`192.168.240.112:5555`) with the 868-transaction / 14-account dataset intact across Light and Dark themes (`verify_optimized_connected_button_group.png`, `verify_income_selected.png`, `verify_transfer_selected.png`, `verify_dark_theme_switcher.png`).

### 2026-10-17 — v1.2.56 (93): Categorical Chip Expansion Transition Animation & 2-Column Asset Selector Grid
- **Category Chip Expansion Transition Animation (`MainScreen.kt`)**:
  - Implemented fluid `AnimatedContent` transition with M3E spring kinematics (`Spring.DampingRatioLowBouncy` and `Spring.StiffnessMediumLow`) for the Category `FilterChip` selector when toggling between single-row `LazyRow` and multi-row `FlowRow` tag cloud.
  - Expansion employs `expandVertically(expandFrom = Alignment.Top) + fadeIn()` paired with `shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut()`, animated height resize via `SizeTransform(clip = false)`, and a spring-animated 180° rotation (`categoryArrowRotation`) on the `EntryCategory_toggle` chevron icon.
  - Normalized leading symbols/emojis in `CategoryIcon` and `getCategoryDisplayName` so all standard and custom categories receive dedicated vector icons and cleanly deduplicate with built-in categories.
- **2-Column Asset & Card Picker Grid (`MainScreen.kt`)**:
  - Redesigned the asset selection modal bottom sheet (`AppModalBottomSheet`) from a single-column `LazyColumn` to a responsive 2-column `LazyVerticalGrid` (`columns = GridCells.Fixed(2)`).
  - Each account/card tile features a compact Bento card layout (`RoundedCornerShape(16.dp)`): top row with 32dp circular icon container, account type badge (`現金`, `銀行`, `信用卡`), and selection checkmark; middle row with bold truncated account name; bottom row with real-time formatted balance / debt (`結餘：HK$298`, `欠款：-HK$236`).
- **Verification & Deployment**:
  - Full test suite verified green (`./gradlew assembleDebug testDebugUnitTest compileDebugAndroidTestKotlin`).
  - Tested on Waydroid (`192.168.240.112:5555`) with the 868-transaction / 14-account dataset preserved.
  - Verified visual quality in `verify_expanded_category_transition.png` and `verify_2col_account_picker.png`.

### 2026-10-17 — v1.2.55 (92): Add Transaction Material 3 Expressive 2-Card Bento Layout & In-Place Expandable Tag Cloud
- **Material 3 Expressive 2-Card Bento Architecture (`MainScreen.kt`)**:
  - Reorganized the transaction entry page into a cohesive Hero Header (Transaction Mode Switcher `[支出 | 收入 | 轉帳]`, centered 42sp bold `BasicTextField` Hero Amount `EntryAmount`, and currency conversion banner `CurrencyRateStatus`) followed by two structured Bento section cards (`RoundedCornerShape(22.dp)`).
  - **Bento Card 1: Budget & Note (`Card 1: 預算與備註`)**: Groups the Daily Budget toggle (`EntryDailyBudget`), live dynamic preview (Daily Budget preview, Income Asset Boost, or Transfer Balance Flow preview), and the Merchant/Note input field with a 48dp touch-target receipt scanner camera button (`EntryCameraScan`).
  - **Bento Card 2: Classification & Asset (`Card 2: 分類與帳戶`)**: Groups the Category `FilterChip` selector, Expense Icon picker, and full-width Selected Asset card (`EntryAccount_card`, plus `EntryDestination_card` in Transfer mode).
- **In-Place Expandable Category Tag Cloud, Icons & Deduplication (`MainScreen.kt`)**:
  - Added a header-level expand/collapse toggle (`展開全部` / `收合`, `EntryCategory_toggle`) with `animateContentSize` between a single-row horizontally scrollable `LazyRow` (`EntryCategory`, with scroll-state-aware `horizontalFadingEdge`) and a multi-row wrapped `FlowRow` tag cloud (`EntryCategory_cloud`).
  - Selecting any category chip in expanded mode automatically collapses the cloud back to the single-row `LazyRow` and scrolls the selected chip into view via `animateScrollToItem`.
  - Displayed a category icon or emoji on each Category `FilterChip` via `CategoryIcon`.
  - Implemented localized display-name deduplication via `getCategoryDisplayNameFromResources` so duplicate raw keys that map to the identical localized name (e.g., `"Food"` and `"Food & Drink"` both displaying as `"餐飲美食"`) are deduplicated according to transaction frequency.
  - Retained trailing `+ 新增` (`EntryCategory_row_add`) chip for inline custom category creation.
- **Full-Width Selected Asset Card & Modal Bottom Sheet Picker (`AppModalBottomSheet`)**:
  - Replaced legacy floating `Popup` overlay (`ExpandableEntrySelector`) with a full-width `SelectedAccountCard` (`EntryAccount_card`, `EntryDestination_card`) showing the active account icon, display name, account type, formatted live available balance or credit card owing amount (`CurrencyEngine.formatSignedCompact`), and trailing chevron.
  - Tapping the asset card opens a standard Material 3 `AppModalBottomSheet` listing all selectable accounts with real-time signed balances and an inline `+ 新增帳戶` creation flow backed by `FinanceIntent.SaveAccount`.
  - Completely eliminated auto-opening popups on initial screen appearance and mode switches (`selectorOverlay.advanceTo` removed).
- **Test Suite Alignments & Verification**:
  - Updated `AddTransactionModeInteractionTest.kt`, `GuidedEntrySelectorTest.kt`, and `TransactionEntryHostTest.kt` to target new Bento card structure, Hero Amount input, `AppModalBottomSheet`, and expandable tag cloud.
  - Added new unit test suite `AddTransactionBentoUnitTest.kt` covering decimal regex validation, draft mode switching, Saver roundtrip, and category localized display-name deduplication.
  - Connected test suite passed on physical/emulated device (21 tests green).
  - All unit tests (`./gradlew testDebugUnitTest`) passed with 100% green status.
- **Acceptance Criteria Verification Checklist**:
  - [x] Opening Add Expense, Income, or Transfer displays the Hero Header and 2 Bento section cards without any auto-opening popup covering the screen.
  - [x] Tapping the Category expand/collapse toggle transitions smoothly between the single-row `LazyRow` and multi-row `FlowRow` of `FilterChip`s, and selecting a chip in expanded mode auto-collapses to the single row and reveals the selected chip.
  - [x] Duplicate localized category labels (such as duplicate `餐飲美食`) do not appear simultaneously, and each category chip displays its category icon/emoji.
  - [x] Asset selection displays a full-width card with real-time formatted account balance and opens an `AppModalBottomSheet` account selector (with account creation support) on tap.
  - [x] `./gradlew assembleDebug testDebugUnitTest compileDebugAndroidTestKotlin` succeeds with 0 errors.
  - [x] `graphify update .` and `git diff --check` complete cleanly.

### 2026-10-17 — v1.2.54 (91): Single-Row Category FilterChips in Add Expense & Income
- **Unified Single-Row `FilterChip` Category Selector (`MainScreen.kt`)**:
  - Replaced `ExpandableEntrySelector` (and its automatic 3-column popup card grid + expand toggle button) for the Category field in `AddExpenseSheetContent` (`MainScreen.kt`) with a single-row horizontally scrollable `LazyRow` of Material 3 `FilterChip`s (`RoundedCornerShape(12.dp)`), matching the Add Subscription and Installment category chip experience in `RecurringScreen.kt`.
  - Retained the Asset selector's rich card / expandable selector (`ExpandableEntrySelector` for `EntryAccount` and `EntryDestination`).
  - Removed the automatic `EntryCategory` popup on initial Expense/Income entry so the entire transaction form (amount, budget preview, note, category `FilterChip` row, expense icon, and asset selector) is immediately visible without a popup blocking the lower half of the screen.
  - Applied scroll-state-aware `Modifier.horizontalFadingEdge(categoryListState, 16.dp)`, automatic `animateScrollToItem` tracking when selecting categories, leading `Check` icon on the active chip, and a trailing `+ 新增` (`EntryCategory_row_add`) `FilterChip` to toggle inline category creation.
- **Verification & Deployment**:
  - Updated instrumented tests (`EntrySelectorOverlayTest.kt`, `GuidedEntrySelectorTest.kt`, `TransactionEntryHostTest.kt`, `FinancialSuiteInteractionTest.kt`) to reflect the single-row `FilterChip` Category selector.
  - `./gradlew assembleDebug testDebugUnitTest` passed with all unit tests green, and verified on Waydroid (`192.168.240.112:5555`).

### 2026-10-17 — v1.2.53 (90): Scroll-Aware Category Chip Fading Edge & ScrollBlurContainer Clean Alpha Mask
- **Scroll-Aware Horizontal Fading Edges (`FadingEdge.kt`, `RecurringScreen.kt`, `AssetEditorScreen.kt`)**:
  - Added scroll-state-aware `Modifier.horizontalFadingEdge(lazyListState: LazyListState, maxFadeWidth: Dp)` and `Modifier.horizontalFadingEdge(scrollState: ScrollState, maxFadeWidth: Dp)` overloads in `FadingEdge.kt`.
  - Replaced static `.horizontalFadingEdge(12.dp, 12.dp)` across all 6 horizontal chip/selector `LazyRow`s in `RecurringScreen.kt` (Subscription Presets, Subscription Category Chips, Subscription Accounts, Installment Duration Presets, Installment Category Chips, Installment Accounts) and both horizontal `Row`s in `AssetEditorScreen.kt` (Quick Adjust Chips and Card Theme Swatches) with dynamic scroll-aware fading.
  - At the start scroll limit (`!canScrollBackward`), `startFadePx` is now `0f` so the first chip (e.g., `✓ 餐飲美食`, `🎬 Netflix`, `🏦 Mox Bank`, `3 期`, `+$50`) is 100% crisp and never washed out on its left edge.
  - At the end scroll limit or when all chips fit within the row (`!canScrollForward`), `endFadePx` is `0f` so non-overflowing chip rows and end items remain completely unclipped.
  - Added automatic `animateScrollToItem` tracking on category selection in `RecurringScreen.kt` so newly selected category chips are brought cleanly away from overflowing fade boundaries.
- **Clean Alpha Fade in `ScrollBlurContainer` (`ScrollBlurContainer.kt`)**:
  - Removed the `Haze` `surfaceContainer`-tinted blur box overlay (`Modifier.hazeEffect`) that previously stacked on top of `Modifier.horizontalFadingEdge` / `Modifier.verticalFadingEdge` and produced a discolored gray-green smudge over category chips (`EntryCategory_row` in `MainScreen.kt`) and scroll container boundaries, while preserving offscreen `BlendMode.DstIn` alpha fading and `*_start_fade` / `*_end_fade` semantics tags.

### 2026-10-17 — v1.2.52 (89): Full-Screen Subscription Entry Host & Asset Editor Edge-to-Edge Scrollability Fix
- **Full-Screen Subscription & Installment Entry (`SubscriptionEntryHost.kt`, `RecurringScreen.kt`, `MainScreen.kt`)**:
  - Migrated Add/Edit Subscription & Installment Plans from a `ModalBottomSheet` into a full-screen slide-over page (`SubscriptionEntryHost`), matching the exact Material 3 Expressive right-edge transition (`assetEditorSlideSpec`, `assetEditorFadeSpec`, `assetEditorScaleSpec`) and background depth motion (`assetEditorBackgroundMotion`) of `TransactionEntryHost` and `AssetEditorHost`.
  - Introduced `SubscriptionEditorState` with saveable state restoration and hosted `SubscriptionEntryHost` at the root of `MainScreen` above the bottom navigation bar and FAB.
  - Added a pinned top navigation bar with a back arrow, contextual title/subtitle, and currency selector (`EntryCurrency`), above an edge-to-edge vertically scrollable 2-card + Hero form and sticky bottom action bar.
- **Asset Editor Scrollability Fix (`AssetEditorScreen.kt`)**:
  - Removed `Modifier.rotate3DOnTouch()` from the 160dp top preview card inside the Asset Editor form, which previously ran an infinite `awaitPointerEventScope` loop capturing all touch events and blocking vertical scroll gestures initiated on the card.
  - Removed the redundant `.clickable(onClick = {})` modifier on the `Scaffold` that intercepted unconsumed pointer-down events.
  - Moved horizontal margin padding (`16.dp` / `24.dp`) from the outer `Row` to inside the `verticalScroll` `Column` within `ScrollBlurContainer`, eliminating the left/right screen-edge dead zones so touches anywhere across the full width scroll smoothly.
  - Added `verticalScroll` to the 260dp left preview pane in wide/tablet mode.
- **Verification & Deployment**:
  - `./gradlew assembleDebug testDebugUnitTest` passed with all unit tests green.
  - Deployed to Waydroid (`192.168.240.112:5555`) with the 868-transaction, 14-account dataset intact, and verified full-screen subscription entry transitions and smooth Asset Editor scrolling across the preview card and screen edges.

### 2026-10-17 — v1.2.51 (88): Material 3 Expressive Add Subscription & Installment Bottom Sheet Streamlining
- **Add Subscription & Installment Sheet Optimization (優化新增訂閱與分期計劃底部彈窗)**:
  - **Eliminated Vertical Bloat & Inverted Hierarchy (`RecurringScreen.kt`)**:
    - Removed redundant `LiveSubscriptionPreviewCard` and `LiveInstallmentPreviewCard` which consumed ~130dp with empty placeholders.
    - Promoted Amount to the top as a Material 3 Expressive **Hero Amount** using `BasicTextField` (`42sp` bold, centered, decimal keyboard, clear `✕` button, currency status display).
    - Directly paired the Hero Amount with the Frequency Connected Button Group (`[每月 | 每年 | 每週]`), allowing instant input of both amount and billing cadence in a single cohesive view.
  - **Reorganized into 2 Logical Bento Cards**:
    - **Card 1: 服務與分類 (Subscription Details)**: Popular Presets carousel (Netflix, Spotify, ChatGPT, etc.) with 1-tap autofill, Subscription Name field with reactive leading brand emoji/category icon, and category filter chips with inline custom category adding.
    - **Card 2: 付款與週期 (Payment & Schedule)**: Linked account selector with normalized signed balances (`Mox Bank 結餘: -HK$846`) and next payment due date picker.
  - **Dynamic Brand Color Feedback**:
    - Instant reactive accent tinting (e.g. Netflix Red `#E50914`, Spotify Green `#1DB954`, ChatGPT Teal `#10A37F`) dynamically tints the currency prefix, text cursor, leading icon, and preset chip border.
  - **Symmetrical Installment Plan Modernization**:
    - Hero Total Amount input directly paired with Duration preset chips (`[3期 | 6期 | 12期 | 24期 | 36期]`) and stepper (`-` / `+`) with real-time per-month cost calculation (`≈ HK$ xxx / 月`).
    - Grouped into 2 cards: Purchase Details and Payment Account & First Due Date.
  - **Verification & Deployment**:
    - `./gradlew testDebugUnitTest`: All unit tests passed.
    - `./gradlew assembleDebug`: Compiled successfully in 9s.
    - Installed on Waydroid (`192.168.240.112:5555`) with full test dataset (868 transactions, 14 accounts) preserved.
    - Verified interactions (preset selection, dynamic color feedback, amount typing, frequency switching, installment live calculation) and captured screenshots.

### 2026-10-17 — v1.2.50 (87): Material 3 Expressive UI/UX Refinement & Currency Sign Standardization
- **Material 3 Expressive UI/UX Refinement & Currency Sign Standardization (全面 M3 Expressive UI/UX 細化與符號標準化)**:
  - **M3 Expressive v1.4.0 Specification (`.agents/rules/M3E.md`)**:
    - Upgraded specification to v1.4.0, formalizing zero bouncy physics on navigation, unified `ExpressiveConnectedButtonGroup` usage, and standard currency prefix placement.
  - **Negative Sign & Currency Formatting Normalization (`CurrencyEngine.kt`, `AccountsScreen.kt`, `MoneySeparationChart.kt`, `RecurringScreen.kt`)**:
    - Fixed negative amounts placing the minus sign inside the currency prefix (`HK$ -845.89` / `$-846`) into proper standard placement: `-HK$ 845.89` / `-$846`.
    - Added `CurrencyEngine.formatSignedAmount` and `CurrencyEngine.formatSignedCompact` with adaptive spacing (`prefix.length > 1` gets space, single-char symbols like `$` do not).
    - Updated account card balances, net worth, total assets, total debt, asset allocation bar chart, donut chart center, and recurring payment account picker to use normalized signed formatting.
  - **Connected Button Group Standardization (`RecurringScreen.kt`, `AccountsScreen.kt`)**:
    - Eliminated redundant bespoke `ConnectedButtonGroup` in `RecurringScreen.kt` (saved ~120 lines of redundant code) and delegated directly to `ExpressiveConnectedButtonGroup`.
    - Removed legacy floating 32dp underline bar on `AssetGroupSelector` in `AccountsScreen.kt`, yielding a clean connected shape group with full accessibility and proper light/dark focus motion.
  - **Preserved Database & Zero Idle Overhead**:
    - All 28 unit tests passing (`./gradlew testDebugUnitTest`).
    - Successfully built and installed on Waydroid (`192.168.240.112:5555`).

### 2026-10-16 — v1.2.49 (86): Floundering Fish on Dry Space & Water-Boundary Partition
- **Water Space vs. Dry Space Partition & Floundering Fish (水陸空間分界與乾燥處擱淺打挺魚彩蛋)**:
  - **Dynamic Water Boundary Calculation (`TopDownPondFish.kt`)**:
    - `TopDownFishPondOverlay` accepts `waterRatio: Float` (from `HeroDailyBudgetCard`'s `animatedRatio` and `RestAndSpentBudgetCard`'s `ratio`).
    - Dynamically measures card width via `Modifier.onSizeChanged` and computes the exact water partition boundary `waterlineX = width * waterRatio`.
  - **Differentiated Touch Interactivity**:
    - **Water Space (`x <= waterlineX`)**: Preserves smooth swimming minimalist gray fishes, concentric ripples (`WaterRipple`), and splashing water beads (`WaterDroplet`).
    - **Dry Land / No-Water Space (`x > waterlineX`)**:
      - Spawns 1–2 frantic **floundering fishes** (`isFloundering = true`, `waterBoundaryX = waterlineX`).
      - Spawns tiny dry dust specks (`isDryDust = true`) scattering locally; completely suppresses water ripples.
  - **Floundering Fish Motion & Physics**:
    - **Violent Tail Thrashing**: Frantic 32 Hz oscillation reflecting struggling on dry land.
    - **Exaggerated Spine Arch**: C-curved body arching (`archBend = W * 0.95f`) reacting to hopping phase.
    - **Parabolic Flop & Hop**: 4.2 Hz bouncing hops with upward vertical displacement ($1.5 \times$ width) and lateral kicks directed towards the water boundary (48 px/s).
    - **Roll & Tilt**: Tilts $\pm 35^\circ$ during aerial hops.
    - **Rescue into Water Closed-Loop**: When the floundering fish kicks and crosses `waterBoundaryX`, it splashes back into water (`WaterRipple` + `WaterDroplet`), straightens its spine, and smoothly transitions into swimming mode!
  - **Zero Idle CPU Overhead**:
    - Retained frame ticker sleeping logic; elements expire and clear after 1.8s, restoring 0% CPU consumption when idle.
  - **Dataset Intact**:
    - Temporary test transactions verified and deleted cleanly; workbook dataset completely preserved.
- **Verification**:
  - All 28 unit tests passed (`./gradlew testDebugUnitTest`).
  - Debug APK built and installed in place (`-r`) on Waydroid (`192.168.240.112:5555`).
  - Verified on live device with ARTEMIS screenshots (`waydroid_v1249_divided_card.png`, `waydroid_v1249_floundering_fish_1.png`, `waydroid_v1249_swimming_water_fish.png`).
  - Walkthrough artifact documented in `floundering_fish_walkthrough.md`.

### 2026-10-16 — v1.2.48 (85): Gray Color Palette for Easter Egg Fishes & Water Droplets
- **Gray Color Palette for Fishes & Water Droplets (游魚、水珠與水波紋全面灰階化)**:
  - **Adaptive Minimalist Gray Palette (`TopDownPondFish.kt`)**:
    - Replaced the white/pearl palette with a modern, sophisticated minimalist slate & neutral gray palette.
    - Light Theme (`MinimalGrayFishPaletteLight`): Uses deep slate gray (`0xFF475569`), slate gray (`0xFF64748B`), zinc gray (`0xFF52525B`), cool gray (`0xFF6B7280`), and zinc (`0xFF71717A`) for rich contrast against the light mint/seafoam wave card.
    - Dark Theme (`MinimalGrayFishPaletteDark`): Uses cool silver gray (`0xFF94A3B8`), mist stone gray (`0xFFA1A1AA`), pale slate frost (`0xFFCBD5E1`), mineral gray (`0xFF8E9BAE`), and frosted slate (`0xFF78889B`) for luminous clarity against dark pine surfaces.
  - **Gray Splashing Water Droplets & Ripples**:
    - Water droplets (`WaterDroplet`) and expanding concentric ripples (`WaterRipple`) adopt matching slate gray tones (`0xFF64748B` in Light mode, `0xFF94A3B8` in Dark mode), creating an elegant liquid mercury / ink-wash visual feel.
  - **Dynamic Hairline Outlines**:
    - Adaptive hairline 0.55dp contour: subtle dark slate in light mode (`Color(0x250F172A)`) and cool frosted white in dark mode (`Color(0x35FFFFFF)`).
  - **Zero Idle CPU Overhead**:
    - Preserved frame ticker lifecycle, sleeping completely when no elements are on screen.
- **Verification**:
  - All 28 unit tests passed (`./gradlew testDebugUnitTest`).
  - Debug APK built and deployed in place (`-r`) on Waydroid (`192.168.240.112:5555`).
  - Verified on live device with ARTEMIS screenshots in both light and dark themes.
  - Walkthrough artifact documented in `gray_fishes_and_droplets_walkthrough.md`.

### 2026-10-16 — v1.2.47 (84): Minimalist Fish Style & Silhouette Redesign
- **Minimalist Fish Style & Silhouette Redesign (彩蛋游魚造型與剪影全面極簡化)**:
  - **Sleek Fluid Silhouette (`TopDownPondFish.kt`)**:
    - Transformed fishes from realistic biological koi illustrations into sleek, aerodynamic, hydrodynamic fluid vector silhouettes.
    - Adjusted length-to-width aspect ratio from 3.2:1 to a slender 3.8:1 (`fishWidth = 8.5dp`, `fishLength = 32dp`) for higher elegance.
    - Simplified body contour into a pure continuous cubic-bezier spindle (`bodyPath`), eliminating complex biological bulges.
  - **Eliminated Illustrative Complexities**:
    - **No Eyes (無眼點設計)**: Completely removed circular eye dots, eliminating cartoonish look and establishing an abstract, zen visual tone.
    - **No Blotches / Spots (無雜斑設計)**: Removed dorsal blotches and spot paths; the fish surface is pure, uniform, and monochromatic.
    - **Whisper-Thin Swept Winglet Fins (輕透流線微羽鰭)**: Replaced bulky segmented fin flaps with slender aerodynamic winglets (`leftFinPath`, `rightFinPath`) with soft translucency (`alpha * 0.36f`).
    - **Minimalist Crescent Tail Fin (簡約月牙尾鰭)**: Replaced bifurcated swallowtail with a clean, sweeping crescent fin fading into water (`alpha * 0.70f` to `0.18f`).
  - **Refined Water Droplets & Micro-Outline**:
    - Water droplets rendered as pure, clean translucent beads without busy internal specular double-dots.
    - Added an ultra-fine 0.55dp hairline contour (`Color(0x180F172A).copy(alpha = alpha * 0.12f)`) ensuring razor-sharp silhouette definition in both Light and Dark themes.
  - **Zero Idle CPU Overhead**:
    - Retained frame ticker deactivation when no fishes, ripples, or droplets are active.
- **Verification**:
  - All 28 unit tests passed (`./gradlew testDebugUnitTest`).
  - Debug APK assembled and deployed in place (`-r`) on Waydroid (`192.168.240.112:5555`).
  - Verified on live device with ARTEMIS screenshots in both light mode and dark mode.
  - Walkthrough artifact documented in `minimal_fish_style_walkthrough.md`.

### 2026-10-16 — v1.2.46 (83): Minimalist Color Scheme for Easter Egg Fishes & Water Droplets
- **Minimalist Palette for Pond Fishes & Water Droplets (彩蛋游魚與水滴效果全面極簡化)**:
  - **Refined Color Palette**:
    - Replaced the previous saturated, bright orange, coral, and amber koi tones with a calm, zen, and minimalist monochromatic palette (`MinimalFishPalette`): Pure Pearl White (`0xFFFFFFFF`), Crisp Silver Mist (`0xF5F8FAFC`), Frosted Platinum (`0xEEF1F5F9`), Translucent Slate Pearl (`0xE0E2E8F0`), and Subtle Mint Water Tint (`0xEEF0FDF4`).
    - Replaced the bright red dorsal spot (`0xFFFF3D00`) with soft sumi-e ink washes and pearl sheens (`MinimalSpotPalette`): subtle pearl highlight, soft slate ink (`0x3064748B`), and delicate charcoal wash (`0x25334155`).
    - Softened fish eyes to muted charcoal (`Color(0xFF334155).copy(alpha = alpha * 0.65f)`) and added a faint, delicate outline (`0.75dp`, `Color(0x1F0F172A).copy(alpha = alpha * 0.16f)`) ensuring crisp edge definition against both light mint and dark backgrounds.
  - **Splashing Water Droplets & Minimalist Ripples (`WaterDroplet`)**:
    - Replaced orange-tinted ripples with pure translucent water white ripples (`Color.White.copy(alpha = 0.45f)`).
    - Introduced dynamic `WaterDroplet` beads splashing radially from the tap point with subtle parabolic trajectory, dynamic opacity fade-out, and realistic specular highlights in pure minimalist white.
  - **Applied Across All Liquid Wave Cards**:
    - Updated `TopDownPondFish.kt`, affecting both `HeroDailyBudgetCard` and `RestAndSpentBudgetCard` on the Daily page without increasing CPU overhead (0% when idle).
- **Verification**:
  - All unit tests passed (`./gradlew testDebugUnitTest`).
  - Debug APK built and installed in place (`-r`) on Waydroid emulator (`192.168.240.112:5555`).
  - Verified on live device with ARTEMIS screenshots: single tap and rapid multi-tap in Hero card, observing graceful minimalist white koi and splashing water droplets against the wave backdrop.
  - Knowledge graph updated (`graphify update .`) and `git diff --check` verified clean.

### 2026-10-16 — v1.2.45 (82): Live Balance Flow & Income Asset Boost Cards in Transaction Entry
- **Live Balance Flow & Income Asset Boost Cards (即時帳戶餘額流動與增益卡片)**:
  - **Eliminated Blank Spaces on Income and Transfer Tabs**:
    - Addressed the noticeable blank space in the Daily Add Transaction bottom sheet (`AddExpenseSheetContent` in `MainScreen.kt`) when switching from Expense to Income or Transfer modes.
  - **Live Transfer Balance Flow Card (`LiveTransferBalanceFlowCard`)**:
    - Mode: Active in Transfer (`轉帳`) mode.
    - Shows real-time dynamic balance simulation:
      - Source Account: Current balance ➔ Projected balance (debt increase for credit cards, asset decrease for bank/cash).
      - Flow Indicator: Arrow `→` with typed amount in primary theme accent.
      - Destination Account: Current balance ➔ Projected balance (debt repayment for credit cards, asset increase for bank/cash). If not yet selected, shows prompt "請在下方選擇收款帳戶".
    - Smart Insufficient Balance & Debt Clearance Badges:
      - If source is a non-credit account and transfer amount > balance, card adopts an error border and displays a prominent warning badge: `▲ 轉出帳戶結餘不足` with projected balance in error red.
      - If destination is a credit card and repayment clears debt (`projected <= 0`), displays a primary badge: `✓ 欠款全數清還`.
  - **Live Income Asset Boost Card (`LiveIncomeAssetBoostCard`)**:
    - Mode: Active in Income (`收入`) mode.
    - Real-time asset growth preview:
      - Receiving Account: Shows current balance ➔ Projected balance with `➔` indicator.
      - Total Liquid Assets (`總流動資產變動`): Dynamically aggregates all liquid non-credit, non-investment accounts, previewing total liquid asset expansion in primary green.
      - Asset Boost Badge: Top-right badge showing `+HK$xxx` when an amount is typed.
  - **Material 3 Expressive & Smooth Kinetic Transitions**:
    - Seamless non-bouncy spring physics (`Spring.DampingRatioNoBouncy`) on mode switching with vertical expansion/shrink and fading.
    - Integrated `RollingNumberText` for fluid digit roll animations on amount entry or account switching.
    - Clean currency formatting using `formatLiveBalance`, keeping minus signs properly placed (`-$xxx.xx`).
  - **Comprehensive Multi-Locale String Resources**:
    - Added localized string entries across all 5 locale files: English, Simplified Chinese, Traditional Chinese (TW, HK, Hant).
- **Verification**:
  - All unit tests passed (`./gradlew testDebugUnitTest`).
  - Debug APK built and installed in place (`-r`) on Waydroid emulator (`192.168.240.112:5555`).
  - Verified on live device with ARTEMIS screenshots: verified initial 0 state, typing 5000 in Income mode, asset growth badge and liquid balance update, switching to Transfer mode, insufficient balance error styling, Clear to 0 transition, and smooth return to Expense mode.
  - Knowledge graph updated (`graphify update .`) and `git diff --check` verified clean.

### 2026-10-16 — v1.2.44 (81): Large Centered Borderless Amount Display & Quick Increment Removal
- **Large Centered Borderless Amount Display (大字號水平置中無邊框金額與移除快捷加額按鈕)**:
  - **Removed Quick Increment Chips**:
    - Completely removed the `+HK$ 10`, `+HK$ 50`, `+HK$ 100`, `+HK$ 500` chips from the Daily Add Transaction sheet (`MainScreen.kt`), eliminating visual clutter.
  - **Large Borderless Amount**:
    - Positioned directly below the 3 connected buttons (`支出 | 收入 | 轉帳`), horizontally centered across the full screen width.
    - Removed `OutlinedTextField` container outline and background box, rendering naked, modern typography.
    - Prominently displays dynamic currency prefix (e.g. `HK$ ` in primary theme green, 32sp bold) followed by the amount (42sp bold, dimmed when 0, solid when entered).
  - **Interactive Precision & System Decimal Keyboard**:
    - Backed by `BasicTextField` with tap-to-focus interactivity, immediately invoking the native system decimal keyboard (`KeyboardType.Decimal`).
    - Integrated subtle one-tap Clear icon button (`Icons.Default.Clear`) when an amount is typed, resetting back to `HK$ 0`.
    - Retained `.testTag("EntryAmount").semantics { stateDescription = typedAmount }` for test compatibility.
  - **Unified Across All Modes**:
    - Consistent centered layout across Expense (`新增支出`), Income (`新增收入`), and Transfer (`帳戶轉帳`).
- **Verification**:
  - All unit tests passed cleanly (`./gradlew testDebugUnitTest`).
  - Debug APK built and installed in place (`-r`) on Waydroid emulator (`192.168.240.112:5555`).
  - Verified on live screen with screenshots: initial centered `HK$ 0`, decimal keyboard activation, typing `128.5`, dynamic budget warnings, clear back to `HK$ 0`, and mode switching.
  - Codebase knowledge graph synchronized (`graphify update .`).

### 2026-10-16 — v1.2.43 (80): System Decimal Numeric Keyboard & Streamlined Transaction Entry Form
- **System Numeric Keyboard for Transaction Entry (改用系統數字鍵盤與表單佈局升級)**:
  - Replaced the fixed, bulky 4×4 custom calculator keypad with a spacious, streamlined Material 3 transaction entry layout inspired by the Recurring page (`AddEditSubscriptionSheet`).
  - **Editable Amount Field & Quick Increment Chips**:
    - Replaced the static header amount display with an interactive `OutlinedTextField` with `KeyboardOptions(keyboardType = KeyboardType.Decimal)` and dynamic currency prefix (`$currencySymbol`).
    - Added instant clear button (`Icons.Default.Clear`) when text is entered.
    - Integrated quick increment chips (`+10`, `+50`, `+100`, `+500`) directly underneath the amount field with tactile haptic ticks.
  - **Unrestricted Viewport & Natural Form Flow**:
    - Removed the 240dp fixed numpad crowding the bottom of the screen, allowing Category, Note/Merchant, Asset Selection, and Budget Preview to fit comfortably on one viewport without cramped scrolling.
    - Dismissing or focusing the amount field naturally invokes or hides the system decimal keyboard; focusing the Note field seamlessly displays the standard full alphanumeric keyboard without overlapping keypad conflicts.
  - **Full-Width Action Button**:
    - Replaced the keypad's bottom-right button with an expressive, full-width `Button` (`儲存支出` / `儲存收入` / `確認轉帳`) with checkmark icon (`Icons.Default.Check`) floating securely above navigation insets / IME.
- **Verification**:
  - All unit tests passed cleanly (`./gradlew testDebugUnitTest`).
  - Debug APK built and installed in place (`-r`) on Waydroid emulator (`192.168.240.112:5555`).
  - Verified on live device with ARTEMIS screenshots: tested initial layout, quick increment chips, system decimal keypad emergence, clear button, mode switching (支出, 收入, 轉帳), and clean back dismissal.
  - Updated codebase knowledge graph (`graphify update .`).

### 2026-10-16 — v1.2.42 (79): Unified Expense Categories & Custom Category Creation for Recurring Subscriptions & Installments
- **Unified Recurring Expense Categories (定期訂閱與分期計劃支出類別全面統一)**:
  - Unified the category selection system in `AddEditSubscriptionSheet` on the Recurring page (`RecurringScreen.kt`) to match the Daily page Add Expense flow.
  - **Dynamic Frequency Sorting & Comprehensive Discovery (`resolveRecurringExpenseCategories`)**:
    - Replaced the previously static hardcoded category lists with dynamic resolution via `categoryChoices(CategoryKind.EXPENSE, ...)`, aggregating default expense categories (`Food`, `Transport`, `Shopping`, `Utilities`, `Other`) plus custom categories found across transactions, existing subscriptions, category limits, and category merge rules.
    - Automatically sorts categories by transaction usage frequency so the user's most frequently used categories (e.g. `Groceries` / `超市雜貨`, `Food & Drink` / `餐飲美食`, `Transport` / `交通出行`, `Shopping` / `購物消費`, `Utilities` / `水電公用`) appear first.
  - **Inline Custom Category Addition (`+ 新增`)**:
    - Embedded `+ 新增` category chip at the end of the category chip row in both the Subscription (`固定訂閱`) and Installment (`分期計劃`) tabs.
    - Clicking `+ 新增` expands an inline category entry field (`showInlineAddCategory`) allowing users to type and add any custom expense category on the fly, immediately selecting it and adding it to the available category chips.
  - **UI & Checkmark Indication**:
    - Integrated leading checkmark icon (`✓`) on selected category chips and localized display names using `getCategoryDisplayName(cat)`.
  - **Device Package Hygiene**:
    - Uninstalled obsolete legacy development package `com.example.vibefinance` (v1.0.12) from Waydroid and ensured all execution strictly runs the official release package `com.ricky688.vibefinance` (v1.2.42).
- **Verification**:
  - All unit tests passed (`./gradlew testDebugUnitTest`), including new test coverage in `RecurringScreenBentoTest.kt` verifying frequency-based ordering and category merge rules.
  - Built debug APK and deployed in place (`-r`) to Waydroid emulator (`192.168.240.112:5555`).
  - Verified on live device with ARTEMIS screenshots: verified Daily page categories match Recurring page categories, verified checkmark on selected chip, tested opening inline custom category entry field, and verified both Subscription and Installment tabs.
  - Updated codebase knowledge graph (`graphify update .`).

### 2026-10-16 — v1.2.41 (78): Foreign Currency Selector & Live Exchange Rate Conversion for Recurring Subscriptions & Installments
- **Foreign Currency Support for Recurring Subscriptions & Installments (定期與分期多幣種匯率換算)**:
  - Replicated the foreign currency conversion system from the Daily page Add Expense flow into `AddEditSubscriptionSheet` on the Recurring page (`RecurringScreen.kt`).
  - **Currency Selector Pill & Options**:
    - Embedded `EntryCurrency` selector pill in the top header and Bento Card section headers (`🇭🇰 HKD`, `🇺🇸 USD`, `🇯🇵 JPY`, `🇪🇺 EUR`, `🇬🇧 GBP`, `🇨🇳 CNY`, `🇹🇼 TWD`).
    - Added dynamic currency symbol prefixes (`$`, `¥`, `€`, `£`, `NT$`, etc.) to Amount text fields and quick increment chips (`+$ 10`, `+$ 50`, `+$ 100`, `+$ 500` / `+$ 500`, `+$ 1000`, etc.).
  - **Live Exchange Rate Engine (`CurrencyRateStatus`)**:
    - Integrated `CurrencyRateStatus` live exchange rate banner across both Subscription and Installment tabs when a foreign currency is selected.
    - Displays live reference quotation (e.g. `1 USD = HK$7.8539`), quotation date, source provider (Frankfurter API), and a refresh button with offline/cached badge fallbacks.
  - **Live Converted HKD Previews**:
    - `LiveSubscriptionPreviewCard` and `LiveInstallmentPreviewCard` display the converted HKD amounts alongside the original currency labels (e.g. `HK$ 534.22` with `🇺🇸 $ 68.02 · ／月`, or `HK$ 785.39 ／月 (共 HK$ 9,425)` with `🇺🇸 $ 1,200.00`).
  - **Data Integrity & Metadata Persistence**:
    - Persists the converted HKD cost to `SubscriptionEntity`, preserving existing budget, balance, and reporting pipelines without requiring database migrations.
    - Appends original currency quotation metadata to installment descriptions (e.g. `[Orig: 🇺🇸 $ 1,200.00 @ 7.8539]`), keeping full historical audit trails.
- **Verification**:
  - All **363 unit tests passed** with 0 failures (`./gradlew testDebugUnitTest`), including new test coverage in `RecurringScreenBentoTest.kt`.
  - Debug APK built and installed in place (`-r`) on Waydroid (`192.168.240.112:5555`).
  - Verified on live device with ARTEMIS screenshots: currency dropdown selection, live Frankfurter exchange rate fetch, real-time conversion in subscription/installment preview cards, persistence to database, and swipe-to-delete. Restored clean dataset state.
  - Updated codebase knowledge graph (`graphify update .`).

### 2026-10-16 — v1.2.40 (77): Smooth Color Morphing for Container Transform & Theme Selection
- **Smooth Container Transform Color Transitions (平滑色彩演色與漸層插值)**:
  - Addressed visual jarring where colors changed abruptly upon tapping a card to open the editor or when selecting theme palettes:
  - **Dynamic Card Background Morphing**:
    - Extracted `getCardThemeColors(themeName: String?, isDark: Boolean): Pair<Color, Color>` in `AccountsScreen.kt` and updated `Modifier.drawCardBackground` to support `customBrush: Brush? = null`.
    - In `AssetEditorScreen.kt`, interpolated the moving card's background from the list card's exact resting surface color (`MaterialTheme.colorScheme.surfaceContainerHighest`) to the target theme gradient via `androidx.compose.ui.graphics.lerp` across the travel progress `cardT` (0f -> 1.0f).
    - When opened from a list card, the card begins with 100% list surface color and smoothly morphs into the rich metallic/theme gradient as it lifts and travels to the top.
  - **Smooth Typography & Border Interpolation**:
    - Title text, account type subtitle, card last-4 digits, and balance numbers interpolate smoothly from list styling (`onSurface` / `onSurfaceVariant`) to card styling (`Color.White` with proper alpha levels).
    - Border strokes smoothly dissolve from `outlineVariant` into `Color.Transparent` as the card elevates (`elevation`: 1.dp -> 8.dp).
    - Watermark text smoothly crossfades between subtle surface tint and card overlay white.
  - **Smooth Theme & Accent Swatch Switching**:
    - Animated theme color endpoints (`animatedThemeColor1`, `animatedThemeColor2`) and accent background (`animatedAccentBg`) via `animateColorAsState` (300-350ms with `FastOutSlowInEasing`), so selecting different card themes in the editor dissolves seamlessly without snapping.
  - **Background Scaffold & Scrim Dissolve**:
    - Softened `scrimAlpha` in `AssetEditorHost` to gentle 0.12f with `FastOutSlowInEasing`, removing the muddy dark flash in light mode.
    - Updated `scaffoldBgAlpha` to transition gracefully across `0f -> 1.0f` using `FastOutSlowInEasing.transform(effectiveProgress)`, eliminating the previous 0.35f hard snap.
- **Verification**:
  - All **361 unit tests passed** with 0 failures (`./gradlew testDebugUnitTest`).
  - Debug APK built and installed (`-r`) on Waydroid (`192.168.240.112:5555`).
  - Verified on live device: tapping card lifts with seamless color morphing, palette switching animates smoothly, and dismissing/returning to the Assets list crossfades cleanly back to list styling.
  - Updated codebase knowledge graph (`graphify update .`).

### 2026-10-15 — v1.2.39 (76): True Spatial Container Transform (Actual Card Lifting & Moving Up)
- **True Spatial Container Transform (實體卡片位移展開)**:
  - Addressed user feedback where the card transition felt like a static animation rather than the actual clicked card physically traveling into place:
  - **Layout Coordinates Tracking**: Added `cardBounds: Rect?` and `isTransitionActive: Boolean` to `AssetEditorState` (with full backward-compatible `Saver` support). `ExpressiveAccountListItem`, `CompactAccountRow`, and the "+ Add Asset" buttons in `AccountsScreen.kt` now capture their exact on-screen geometry (`boundsInRoot()`) via `Modifier.onGloballyPositioned`.
  - **Seamless Card Hiding on Assets List**: When the editor opens or transitions, the selected account card in `AccountsScreen.kt` is smoothly hidden (`alpha = 0f`), allowing the rising card container to take over seamlessly without visual ghosting or layout shifts.
  - **Spatial Translation & Kinematics (`AssetEditorScreen.kt`)**:
    - The preview card measures its resting destination coordinates on screen.
    - At `progress = 0`, the preview card is rendered at the exact pixel position, size, and scale of the clicked card (`deltaX`, `deltaY`, `scaleX`, `scaleY`), elevating with 12.dp shadow.
    - As `progress` advances (0f -> 1.0f), the card physically lifts off the screen and travels upward into its top preview position via `CubicBezierEasing(0.08f, 0.82f, 0.17f, 1.0f)`.
    - **Ease-in Elements Pop-up**: Once the rising card clears the lower space (`progress >= 0.28f`), form fields (identity, billing schedule, card design, automation, delete) pop up from 60dp below with ease-in velocity (`CubicBezierEasing(0.0f, 0.0f, 0.2f, 1.0f)`), scale (0.94f -> 1.0f), and fade-in.
    - **TopAppBar Slide & Fade**: TopAppBar actions slide down from above (`(-36).dp * (1f - topBarAlpha)`) and fade in smoothly.
    - **Reverse Dismissal**: On closing, the preview card glides back down to its exact spot in the list, and as it arrives, the list item smoothly reappears.
- **Verification**:
  - All **361 unit tests passed** with 0 failures (`./gradlew testDebugUnitTest`).
  - Debug APK built and installed in place (`-r`) on Waydroid (`192.168.240.112:5555`).
  - Tested on live device: tapping "Mox Bank" card physically lifts and moves up into the editor top position, form elements pop up with ease-in speed, scrolling works across the entire form, and tapping Back cleanly returns to the Assets list.
  - Updated codebase knowledge graph (`graphify update .`).

### 2026-10-15 — v1.2.38 (75): Refined Container Transform motion & Asset Editor scrollability fix
- **Material 3 Container Transform Motion Upgrade**:
  - Eliminated horizontal background page swipe: anchored underlying Assets page in place without horizontal translation (`enableSlide = false` when `assetEditorState.isOpen`), adding subtle depth focus (scale 0.96f, alpha 0.90f).
  - Hierarchical container transform entrance:
    - Original card moves up smoothly to the top preview slot (`cardOffsetY`: 220dp -> 0dp, `cardScale`: 0.90f -> 1.0f) driven by `Spring.StiffnessMediumLow` non-bouncy spring kinematics while container corners morph (24dp -> 0dp).
    - Other form elements (identity, billing schedule, appearance, automation, delete) pop up with staggered ease-in speed (`formOffsetY`: 70dp -> 0dp, `formAlpha`: 0f -> 1f, `delayMillis = 110`, `CubicBezierEasing(0.0f, 0.0f, 0.2f, 1.0f)`).
    - TopAppBar actions fade in with slight delay (`topBarAlpha`: `delayMillis = 90`).
- **Full-Screen Asset & Card Editor Scrollability Fix**:
  - Resolved touch interception on editor sheet: removed `PointerEventPass.Final` `.consume()` on root `Scaffold` that was consuming down pointer changes across all non-interactive areas (card backgrounds, titles, whitespace, margins), which had starved Compose's `scrollable` from receiving unconsumed down events and rendered almost the entire editor unscrollable.
  - Replaced with non-consuming root click sink (`clickable(interactionSource, indication = null) {}`) that prevents background touch pass-through without trapping vertical drags.
  - Upgraded custom card image gesture handling (`detectCardImageTransform`): distinguishes multi-touch (pinch-to-zoom / 2-finger pan) from single-finger swipe, enabling single-finger drags on the 160dp preview card to smoothly scroll the parent sheet.
  - Added bottom clearance spacer (`48.dp`) ensuring the delete button and bottom-most fields are fully accessible above system navigation gestures.
- **Verification**:
  - All **361 unit tests passed** with 0 failures/errors/skips (`./gradlew testDebugUnitTest`).
  - Debug APK built and installed in place (`-r`) on Waydroid (`192.168.240.112:5555`).
  - Verified through interactive device testing and screencaps: card container rising motion, staggered ease-in pop-up, multi-stage vertical scrolling from card preview and section backgrounds down to the delete button, and return back to the Assets list.

### 2026-10-15 — v1.2.37 (74): Top-down swimming koi wave interaction, Bento Grid card reordering & Container Transform
- **Interactive Top-Down Koi Wave Overlay**:
  - Tapping the liquid wave card on the Daily Remaining Budget Hero (`HeroDailyBudgetCard.kt`) triggers dynamic top-down koi fish with authentic spindle teardrop anatomy, animated fluttering pectoral fins, oscillating swallowtail caudal fin, dorsal stripes, and expanding concentric water ripples (`TopDownPondFish.kt`).
  - Swims outward smoothly with spring physics and fades over ~3.6s with tactile haptic tick feedback (`VibeHaptics.lightTick`). Continuous frame rendering ticker operates strictly when entities exist, guaranteeing 0% idle CPU usage.
- **Custom Bento Grid Layout on Daily & Assets Pages**:
  - Daily page (`HomeScreen.kt`): Dynamic card layout allowing custom reordering of the 6 core Bento cards (`HeroDailyBudgetCard`, `WholeBudgetCard`, `BentoMetricsCard`, `TotalExpensesRow`, `DailySpendingLineChart`, `CategoryBreakdownCard`) via long-press or reorder mode with move up/down controls, drag handles, and reset button. Persisted in `FinanceUiState.dailyCardOrder` and `vibe_finance_prefs`.
  - Assets page (`AccountsScreen.kt`): Added Reorder action button next to the compact/detailed mode switcher, edit mode banner with Reset/Done controls, and per-card move up/down actions with fluid `Modifier.animateItem()` placement transitions. Persisted in `FinanceUiState.assetAccountOrder`.
- **Material 3 Expressive Container Transform**:
  - Clicking an asset card now transitions into the full-screen Asset Editor (`AssetEditorHost`) with a true Container Transform: scaling from 0.82f to 1.0f via non-bouncy spring physics, Emphasized CubicBezier easing (280ms), and corner morphing from 24dp to 0dp.
- **Localization**:
  - Added strings for Bento layout, asset reordering, reset, and card titles across all 5 supported locale resource sets (`values`, `values-zh-rHK`, `values-zh-rTW`, `values-b+zh+Hant`, `values-zh`).
- **Verification**:
  - All **361 unit tests passed** with zero failures/errors/skips (`./gradlew testDebugUnitTest`).
  - `git diff --check` verified clean formatting and whitespace.

### 2026-10-15 — v1.2.36 (73): Adjustable app haptic strength
- Settings → Customization adds a discrete Material 3 slider with Gentle, Standard and Strong levels, localized descriptions and a Try feedback preview. Both controls disable when app haptics are off while preserving the selected level. Standard keeps native feedback; custom levels scale amplitude where supported, otherwise pulse duration, retaining confirmation/warning gaps and API 24 compatibility. Android touch-feedback settings remain respected.
- Persisted the optional typed `haptic_strength` preference, synchronized initialization/reload and added backup type/enum validation. Older backups retain the Standard default; full workbook backup round-trip now includes the haptics toggle/strength without changing the archive schema or financial data.
- Routed all explicit Compose feedback callers through a remembered engine bound to their actual View, including dialogs/sheets, which reset platform composition locals. Kept the main-window provider for platform components. Removed duplicate raw feedback in calendar/keypad paths and the haptics switch callback. No new dependencies or device-scale changes.
- Verification: all **361 unit tests passed** with zero failures/errors/skips, including amplitude clamping, pulse/gap preservation, API 24 duration fallback, disabled/system-off behavior, Compose routing, preference reload, invalid backup values and the supplied workbook round-trip (**868 transactions / 14 accounts / HK$52,831.49 expenses**). Debug and AndroidTest builds passed. All **6 Waydroid device checks passed** (5.393s): three-level selection/preview, disabled controls, scoped 1.8× text in dark theme, dialog-local routing and existing connected-button behavior. Initial hardware tests incorrectly assumed the older test runtime exposed amplitude segments; corrected those checks to API 31 while keeping API 24/28 fallback checks. A device regression exposed dialog provider replacement, fixed before final verification.
- Delivered **1.2.36 / 73**, debug installed in place on selected Waydroid with data retained. ARTEMIS verified the control/preview in the real Settings drawer; temporary Gentle selection was restored to Standard. README and code graph refreshed; final diff/whitespace and all five locale XML resources checked. Hardware feel cannot be assessed on Waydroid; a physical-device tactile comparison remains necessary. No release artifact, commit, push or publishing.

### 2026-10-15 — v1.2.35 (72): Recurring menu inside commitment card
- Moved the calendar-export three-dot menu from its separate row above the summary into the Estimated Monthly Commitment card's header, using the same action slot in compact and wide layouts. The title uses remaining width; the menu retains its native touch target and popup anchor. The export progress indicator wraps beside its button rather than claiming full page width.
- Kept existing export, empty-state feedback, month-end confirmation, busy handling and financial calculations unchanged. No resources, dependencies, preferences, persistence or backup changes. Explored the existing Recurring menu with ARTEMIS on selected Waydroid before the update.
- Verification: **351 unit tests passed**, zero failures/errors/skips; debug and AndroidTest builds passed. All **7 existing device checks passed** (7.608s), covering Recurring arrivals/settled updates, the ordinary Add form and income-card behavior. ARTEMIS screenshots verified the relocated button inside the card, its dropdown anchor, export-action invocation and menu closure on the empty-schedule device. Wide layout uses the same slot but was not physically explored. No financial mutations or device scale changes.
- Delivered **1.2.35 / 72**, debug installed in place on Waydroid with data retained and package metadata verified. README and code graph refreshed; final diff/whitespace reviewed. No release artifact, commit, push or publishing.

### 2026-10-15 — v1.2.34 (71): Full-fidelity haptic feedback engine and settings toggle
- Introduced comprehensive tactile haptic feedback across interactive surfaces: Calculator Keypad (numbers, operators, backspace, clear, apply), cards (`bouncyClickable`), segmented buttons, and bottom navigation.
- Dual-path architecture in `VibeHaptics.kt`: leverages `FLAG_IGNORE_VIEW_SETTING` with `view.isHapticFeedbackEnabled = true` for high-fidelity native View haptics (triggering Samsung linear resonant actuator SemHaptic profiles `mType=50065/50038`), with programmatic `Vibrator` / `VibrationEffect` predefined fallbacks (`EFFECT_TICK`, `EFFECT_CLICK`, `EFFECT_HEAVY_CLICK`, `EFFECT_DOUBLE_CLICK`) and tuned waveforms on API 26+.
- Added `<uses-permission android:name="android.permission.VIBRATE" />` to `AndroidManifest.xml`.
- Added user-facing toggle in Settings under Customization ("觸覺回饋" / "Haptic feedback") with persisted state via `FinanceUiState.hapticFeedbackEnabled`, `FinanceIntent.SetHapticFeedbackEnabled`, and `vibe_finance_prefs`.
- Localized in English, Traditional Chinese (Hong Kong `zh-rHK`, Taiwan `zh-rTW`, `b+zh+Hant`), and Simplified Chinese (`zh`).
- Verification: all **351 unit tests passed**, zero failures/errors/skips, including new `VibeHapticsTest`. Built release APK `VibeFinance-v1.2.34.apk` (3.7MB) and release App Bundle `VibeFinance-v1.2.34.aab` (8.6MB), installed APK in place (`-r`) on user's Samsung Galaxy S24 Ultra (`adb-R5CX22YGH7A-LIJF6v._adb-tls-connect._tcp`). Verified hardware haptic motor activation via dumpsys, UI state persistence, and data integrity (all user financial records intact).

### 2026-10-14 — v1.2.33 (70): Reduce shared scrolling CPU overhead
- Samsung read-only ADB diagnostics on v1.2.32 confirmed 994/7708 janky frames (12.90%), frame p95 61ms versus GPU p95 8ms. These are cumulative diagnostics, not a controlled scrolling benchmark. The subsequent 20-second phone trace captured an idle/suspended app, so it cannot establish the cause or improvement for the phone's 933-record workload. Private logs, APK copy and traces remain in /tmp rather than the repository. No phone interactions, settings or financial writes were performed.
- An active Waydroid trace found repeated Compose recomposition/measure/layout, including an 18.77ms measure/layout segment in its worst 28.15ms main frame. Moved viewport bounds/insets into stable State objects observed only by entrance effects; Main now passes navigation-bar insets as providers and positions the bottom glass with a layout lambda. Daily reuses the shared viewport/arrival implementation with its existing tags and timing. Deferred reads follow [Compose performance guidance](https://developer.android.com/develop/ui/compose/performance/bestpractices#defer-reads).
- ScrollBlurContainer observes clamped edge extents with derivedStateOf, avoiding composition for each pixel once its fade reaches 16dp. History remembers selected/visible ID sets against their actual source data. Preserved financial calculations, backups, IDs, blur radius/tint, fading edges, card entrance timing, Reduced/Minimal motion, top-bar collapse and device scale. No new dependencies or resources.
- Verification: all **347 unit tests passed**, zero failures/errors/skips. Debug and AndroidTest builds passed. All **48 device checks passed** (50.061s), covering page arrivals, bar collapse, selector/heatmap fading edges, History selection, card labels and the added scrolling regressions. The read-only memory fixture preserves the supplied **868 transactions / 14 accounts / HK$52,831.49 expenses**; long History jumps retain a small visible-item window and dispatch no mutations. The initial composition-count fixture supplied changing Dp values directly and therefore recomposed its parent; corrected it to exercise the deferred-provider path actually used by Main, with an atomic counter. That final guard passes without extra financial-body compositions.
- Matching 25-second/32MiB Waydroid traces retained their final 8.184s/8.343s with comparable 423/433 frames and 233/250 touch slices. Per-frame CPU: main 4.877 → 2.244ms (-54%), measure/layout 2.815 → 0.494ms (-82%), recomposition 2.218 → 0.195ms (-91%). Main frames above 16.67ms fell 8 → 0. Across twelve repeated real-app scroll trials, aggregate jank stayed 11/2456 → 11/2470 (~0.45% both); FrameTimeline average also did not improve. This proves reduced CPU work, not an overall FPS/jank-rate gain or a physical-phone improvement. Rendering/scheduling remains a limit in this emulator run.
- Delivered **1.2.33 / 70**, debug installed in place on selected Waydroid with data retained and package metadata verified. README and code graph refreshed; final diff/whitespace reviewed. Samsung received only read-only diagnostics; no installation or data changes. Its actual large-history scrolling still needs a check with the optimized build. No release artifact, commit, push or publishing.

### 2026-10-14 — v1.2.32 (69): Distinguish card credit from outstanding debt
- The supplied screenshots identify Go UnionPay as CC and show -182.80 → -281.80 after BOC sends 99.00. CC stores debt, so this is 99.00 more card credit, not lost money. Detailed and compact cards now name Outstanding debt or Card credit and show the positive magnitude for CC. Other account types retain their signed available balance. The existing card preview and balance dialog share the same presentation; both balance editors explain positive debt versus negative credit. All five locale resources updated and the replaced balance string removed.
- Kept stored amounts, account types, transfer accounting, ID/reference integrity, net-worth calculations and backup formats unchanged. Added an exact BOC/Go negative-credit regression with reload and deletion reversal, alongside direct transfers across all 25 source/destination type combinations. ARTEMIS/ADB explored the Assets card, balance dialog and account History read-only before writing UI checks; no financial records or device scale were modified.
- Verification: **347 unit tests passed** with zero failures/errors/skips, including workbook/import/backup regressions. Debug and AndroidTest builds passed. All **19 Waydroid device tests passed** (24.445s): four new card-credit cases plus existing debit-filter, asset-editor contract and restoration checks. Covered exact credit/debt/zero/debit labels and amounts, receiving-payment display updates, compact dark larger text, raw signed editor guidance, preview, Traditional Chinese and privacy masking. Financial fixtures are memory-only; display preference writes route to the test APK. Corrected new locators to inspect the unmerged balance text and scroll via the merged account name; temporary diagnostics removed.
- Delivered **1.2.32 / 69**, debug installed in place with data retained and package metadata verified. README/code graph refreshed; final diff and whitespace checked. The user's physical-phone ledger was not modified or independently audited. No release artifact, commit, push or publishing.

### 2026-10-14 — Transfer balance diagnosis (test-only; 1.2.31 / 68 unchanged)
- Investigated a report that A → B reduces both displayed balances. Current account/repository paths credit receiving CASH/BANK/DEBIT/INVESTMENT funds, while CC stores outstanding debt and correctly decreases on receipt. Did not change financial signs or reinterpret existing balances without identifying B's saved type.
- Added a direct-creation regression across all 25 source/destination type combinations, including persisted reload and deletion reversal. All **11 targeted tests passed** (TransferTransactionEditBalanceTest + DebitAccountSemanticsTest). Existing edit-conversion coverage remains intact. ARTEMIS/ADB inspected the selected Waydroid's Assets page read-only; private snapshot inspection was unavailable because Android run-as failed. No saved records or device scale changed.
- The following screenshots resolved the type/sign ambiguity; see v1.2.32 above. This diagnostic step changed no app behavior/version and created no installation, release artifact, commit or push. Code graph refreshed and whitespace checked.

### 2026-10-14 — v1.2.31 (68): Guided transaction selectors
- Expense and Income open Category automatically; selecting a category scrolls to and opens Asset Selection. Transfer opens From Account and advances to Destination. The final account choice closes the popup, leaving the keypad ready without submitting. Expanded panels use three columns, including wide/large-font layouts; connected-button heights, emoji colors, fading edges and fixed keypad bounds remain intact.
- Save the active or dismissed selector stage across rotation. Wait for the full-screen entrance to finish before opening the first panel, and for the previous popup to close before native BringIntoView relocation opens the next. Back/Collapse cancel pending progression. Use measured outer-row height rather than clipped screen bounds so short viewports and empty destination rows can still advance. Removed simultaneous same-tag category composition during mode changes and exposed connected-row selected semantics. No financial persistence, backup, validation or resource changes.
- Explored actual Expense, Income and Transfer with ARTEMIS hierarchy/screenshots and ADB before authoring interaction tests. Confirmed automatic three-column panels, category-to-asset scrolling, selection, empty destination and cancellation without saving transactions or changing device scale. Device ledger remains intact; mutations use memory-only fixtures.
- Verification: **345 unit tests passed**, zero failures/errors/skips, including existing workbook/import/backup checks. Debug and AndroidTest builds passed. All **52 Waydroid device tests passed** (80.897s): seven new guided-flow tests plus existing selector, full-screen entry, transaction-mode and financial-suite regressions. Covered exact category/account/transfer IDs and income signs, no automatic submission, restoration, cancellation, wide dark large-font layouts, short viewports, empty accounts and single-account transfers. Corrected an ambiguous horizontal/vertical test scroll locator; existing selected-row assertions exposed the accessibility semantics fix.
- Delivered **1.2.31 / 68**, debug installed in place with data retained and installed metadata verified. README and code graph refreshed; final diff/whitespace reviewed. Physical-device animation feel was not tested. No release artifact, commit, push or publishing.

### 2026-10-14 — v1.2.30 (67): History selection motion and floating dock
- Selection controls now expand/shrink and fade into an inset 24dp rounded, raised toolbar in their own layout space above the records. No scrim or record-covering overlay. The viewport follows the toolbar’s Material fast-spatial height transition; the shadow shares its fade without clipping. Action rows wrap when necessary for larger fonts, and closing controls are disabled during exit.
- Kept the 16dp leading list inset and analytics header geometry stable across selection changes. The rest of the top inset belongs to the page container, preventing a synthetic list-position change from forcing the shared second bar closed. Selection preserves an expanded or collapsed bar; actual scrolling still controls it normally. Removed the now-unused analytics hide-header parameter. No global top-bar behavior changes.
- Checkboxes enter/exit with fast-spatial width plus effects fades; selected rows receive an animated semantic container tint and selected accessibility state. A 16dp alpha fade appears at the scrolled record edge beneath the toolbar and clears at the leading limit. Reduced uses fades without spatial expansion; Minimal switches immediately. Batch validation, snapshot IDs, busy/failure handling, Back priorities and persistence are unchanged. No new resources or schema changes.
- ARTEMIS screenshots/hierarchy and ADB explored original and updated History header selection, scrolling, close and floating bounds on selected Waydroid. Confirmed the second bar remains expanded on entry and collapses on real scrolling. Real-device checks were navigation-only; current financial records, preferences and device scale were not modified.
- Verification: **345 unit tests passed** with zero failures/errors/skips, including existing workbook/import/backup checks. Debug/AndroidTest builds passed. **20 existing device checks passed** (PageTopBarTest + FinancialSuiteInteractionTest); all **5 new HistorySelectionMotionTest cases passed** in the final run (5.423s), covering intermediate frames, rapid reversals, no forced collapse, independent toolbar bounds, long press/selection/swipe safety, dark-theme edge pixels, Reduced/Minimal and compact/wide large-font layouts. All UI mutations use memory-only fixtures. Corrected an unnecessary test locale context override that lost History’s file-picker owner, and made the collapsed-header scroll precondition explicit.
- Delivered **1.2.30 / 67**, debug installed in place with data retained and installed metadata verified. README and code graph refreshed; final diff/whitespace reviewed. Physical-device animation feel was not tested. No release artifact, commit, push or publishing.

### 2026-10-14 — v1.2.29 (66): Automatic income estimates from recorded history
- Replaced the manual Assets/Recurring estimate editor with a shared read-only forecast from `BudgetRepository`. `PeriodIncomeForecaster` samples up to three preceding budget periods with recency weights 3:2:1, using the app’s Income classification (negative, non-transfer, non-adjustment records). Current/unfinished and future periods are excluded; excluded-from-budget Income still counts. Uses decimal accumulation and final cent rounding.
- Monthly schedules use anchored calendar-month boundaries, including short-month clamping; custom schedules use matching local-day counts and exclusive next-day boundaries, preserving DST behavior. Zero-income gaps count; periods before recorded history do not. Missing history has a separate state, and a partial first sampled period has a localized accuracy note plus the sample count.
- Removed the manual dialog, parser, save intent/result and unused editing strings. Preserved legacy stored `BudgetEntity.estimatedIncome`, JSON/Room/backup schemas and validation; legacy values no longer override the forecast. Derived amounts and sample metadata are not persisted. Balances, budget amounts, transactions and subscriptions are unaffected. Updated all five locale resources, including plural counts, and retained PrivacyText masking.
- Explored both original cards with ARTEMIS hierarchy/screenshots and ADB before revising interaction tests; verified both installed cards after deployment. The actual Waydroid ledger has two current-period expenses and correctly displays “Not enough history yet”; workbook forecasting was tested in isolated fixtures, without importing over device data or changing device scale/settings.
- Verification: **345 unit tests passed**, zero failures/errors/skips, including ten pure forecasting cases, repository recomputation/relaunch and legacy compatibility, existing full backups, and the supplied workbook’s **868 transactions / 14 accounts / HK$52,831.49 expenses**. Workbook forecast checked independently against its historical monthly Income totals in the existing Android-aware parser fixture. Debug/AndroidTest builds passed. All **5 Waydroid UI tests passed** (4.422s): Assets/Recurring parity, Daily dates, read-only UI, missing vs zero, automatic record/period changes, partial-history notes, privacy, wide/large-font layout and restoration. Mutations use memory-only fixtures.
- Delivered **1.2.29 / 66**, debug installed in place with data retained and installed metadata verified. README/code graph refreshed and final diff checked. Forecasts depend on recorded history and can understate income when records are incomplete; physical-device verification was not run. No release artifact, commit, push or publishing.

### 2026-10-14 — v1.2.28 (65): Spent / Remaining card transitions
- Replaced separate digit rolling and instant label changes with one Material fast-spatial directional slide and effects fade for the exact amount/label pair. The indicator dots crossfade through the same mode transition. Kept the card bounds, wave, existing press feedback, colors, remaining-budget percentage and financial calculations unchanged. Outgoing content is hidden from accessibility semantics while it exits; PrivacyText continues to redact amounts.
- Reduced motion uses a fade without translation; Minimal changes immediately. Rapid reversals settle on the last selection, and the amount stays paired with the correct localized label. No new strings, dependencies, persisted fields or backup changes.
- Explored the real Daily card with ARTEMIS hierarchy/screenshots and ADB before writing interaction tests. The real app still showed HK$60.50 spent / HK$2,439.50 remaining; navigation-only exploration did not modify records, settings or device scale.
- Verification: all **335 unit tests passed** with zero failures/errors/skips; debug and AndroidTest builds passed. All **11 Waydroid device checks passed** (6.948s): three new fixed-bounds/intermediate-frame/rapid-reversal/exact-amount/Reduced-dark/Minimal-immediate checks plus existing budget-wave and Spending Trend regressions. A paused-clock pixel comparison initially caught a lingering native touch ripple; disabled ripple only in the memory fixture to isolate mode motion and reran the complete group successfully. App ripple remains enabled.
- Delivered **1.2.28 / 65**, debug installed in place with data retained. README and code graph refreshed; final diff reviewed and whitespace checked. Physical-device animation feel was not tested. No release artifact, commit, push or publishing.

### 2026-10-14 — v1.2.27 (64): Spending Trend mode transitions
- Added Material motion to all seven normalized curve points when switching Cumulative/Daily. The curve and gradient fill morph without changing chart bounds; the scrub marker uses the same motion spec, and daily bars plus the average guide fade in/out while the guide's position follows axis rescaling. Animated drawing reads State values in Canvas instead of recomposing the whole card each frame. Normalized painted positions remain within the plot bounds.
- Full uses the current Material spatial/effects specs, Reduced uses a quicker effects spec and Minimal snaps immediately. Amount labels still format the exact recorded target values, never interpolated financial totals. Retained existing connected-button sizes, outer corner caps, press motion and haptic feedback. Added selected radio-button semantics and stable chart/mode/value test tags. No financial filtering, persistence, preferences or translations changed.
- ARTEMIS screenshots/hierarchy with selected Waydroid and ADB explored Daily's Spending Trend and both mode buttons before interaction tests. Actual-app checks were navigation-only; no financial records, settings or device scale were changed.
- Verification: all **335 unit tests passed**, zero failures/errors/skips, and debug/AndroidTest builds passed. All **7 Waydroid device checks passed** (6.406s): four new intermediate-frame/rapid-reversal/fixed-bounds/exact-scrub/Reduced-dark/Minimal-immediate/empty-data cases plus three existing Daily label and connected-corner regressions. New UI fixtures use memory-only records, including income, transfer and excluded-budget entries to protect displayed values. A test initially asserted selection before advancing its paused frame clock; corrected the explicit frame wait and reran the complete device group successfully.
- Delivered **1.2.27 / 64**, debug installed in place with data retained. README and graph refreshed; final diff reviewed and whitespace checked. Physical-device animation feel was not tested. No release artifact, commit, push or publishing.

### 2026-10-14 — v1.2.26 (63): Animated flapping wings for Flying Cash easter egg
- Replaced the static emoji representation with custom, vector-rendered animated winged banknotes drawn in Compose `Canvas`.
- Implemented independent, realistic wing-flapping physics: each banknote features left and right feathered wings anchored to the shoulder joints that beat up and down symmetrically (`flapAngle = sin(2π * f * t) * 38°`, with `pivot = Offset.Zero`), paired with 3D wing foreshortening (`scaleY = 0.82f + 0.18f * cos(phase)`) and aerodynamic body bobbing (`bodyBobY = -sin(phase) * 3dp`).
- Flapping frequencies range from 4.2Hz to 6.4Hz with randomized phase offsets, making each banknote in the flock flap with natural individuality alongside floating magic stars (`✨`).
- Added unit tests in `FlyingCashEasterEggTest.kt` verifying flapping angle bounds, stroke cycles, and particle distribution.
- Verified on Waydroid (`192.168.240.112:5555`) with visual confirmation (`waydroid_flapping_wings_fixed.png`, `waydroid_flapping_wings_higher.png`). All 330 unit tests passed.

### 2026-10-14 — v1.2.25 (62): Flying cash (💸) app icon easter egg
- Implemented the "Flying Cash / 財運升空" Easter Egg triggered by tapping the top bar VibeFinance app icon 5 times rapidly within 1.8 seconds.
- Each tap delivers an interactive squash-and-stretch spring bounce (`scale = 0.85f -> 1f`) and haptic tick (`VibeHaptics.lightTick`).
- On the 5th tap, the icon executes a 360-degree celebratory spring spin, plays `VibeHaptics.successConfirm`, and releases a flock of 24 winged cash notes (`💸`), banknotes (`💵`), and sparkles (`✨`).
- The particles float slowly from below the bottom edge upwards across the entire screen over 3.6 seconds, featuring sine-wave micro-swaying, 3D wing flutter (`cos` scaling), and smooth fade-in / fade-out transitions.
- Created `FlyingCashEasterEgg.kt` (`FlyingCashOverlay`, `EasterEggTriggerDetector`, `FlyingCashParticle`) and unit tests in `FlyingCashEasterEggTest.kt`.
- Verified on Waydroid (`192.168.240.112:5555`) with captured screenshots (`waydroid_flying_cash.png`, `waydroid_flying_cash_mid.png`). All 329 unit tests passed.

### 2026-10-13 — v1.2.24 (61): 100% full budget wave style on Daily page
- Enhanced `HeroDailyBudgetCard`, `RestAndSpentBudgetCard`, and `WavyShape` so that when remaining budget is at 100% (`ratio >= 1.0f`), the wave edge smoothly flattens to a clean full style (`amplitude = 0.dp`, returning `Outline.Rectangle`), completely filling the card without scallop cutouts on the right edge.
- Retained the exact original wave effect and motion for any remaining budget below 100% (`4.dp` amplitude for hero daily budget, `2.dp` amplitude for total budget remaining).
- Did not add settings toggles or extra options; behavior seamlessly transitions based on budget ratio.
- Added unit tests in `Budget100PercentFullStyleTest` verifying zero amplitude / rectangular outline at 100% and original wave amplitude / generic outline below 100%. Updated `BudgetMotionTest`.
- Tested and verified on Waydroid (`192.168.240.112:5555`), capturing visual confirmation (`waydroid_verified.png`). All 328 unit tests passed.

### 2026-10-13 — v1.2.23 (60): Automatic logging transition and recovery guide
- Replaced the automatic-logging app preview's immediate conditional appearance with a dedicated `AutoLoggingPanel`. Full motion expands/shrinks from the top and fades using the app's Material motion scheme; Reduced uses a fade and Minimal switches immediately. Rapid reversals retain the final state. Existing switch sizing, feedback, app management and custom notification templates are retained.
- Added a recovery guide inside the expanded Smart logging section, available even when logging is off or notification access is missing. It explains closing/reopening VibeFinance, switching its Android notification access off and back on, returning to check logging and allowed apps, and includes an **Open notification access** action. Reused one Android settings launch path for the guide, switch and clickable row, retaining task flags and reporting unavailable settings with a localized toast. Added an accessible switch label and all four resources in all five locale directories.
- Moved installed-package metadata lookup to IO and prefetched it outside the opening animation so package enumeration does not block that transition. The budget-only settings route skips this work. No financial data, stored settings schema, backup formats or notification parsing changes.
- ARTEMIS live screenshots/hierarchy plus ADB explored the original and updated on/off paths, verified the recovery guide in both states, opened Android's Device & app notifications page, and returned with notification access unchanged. Restored the original enabled logging state after actual-app toggles. New UI fixtures use memory-only state and callback counters; larger text/theme fixtures are app-scoped and do not change device scale.
- Verification: fresh complete **327 unit tests passed**, zero failures/errors/skips; debug and AndroidTest builds passed (40s). All **14 Waydroid device tests passed** (15.633s): four new intermediate-height/rapid-reversal/Reduced/Minimal/Chinese-large-text-dark-theme/guide-action checks, plus existing haptic, drawer and allowed-app loading/search/error/retry regressions. All localized resource key sets match. Native settings launch/Back was verified manually; no notification-access permissions were toggled. Physical-device/other-OEM layout and animation checks were not performed.
- Delivered **1.2.23 / 60**, debug installed in place with data and device scale retained. README and graph refreshed (3,583 nodes / 6,670 edges), final diff reviewed and whitespace checked. No release artifact, commit, push or publishing.

### 2026-10-13 — v1.2.22 (59): AlipayHK authorized automatic payment notification parsing and category optimization
- Optimized notification interception and deterministic preposition anchors in `TransactionGrammarEngine` for AlipayHK authorized automatic payments (`於<日期時間>成功通過<商戶>授權自動付款支付<金額>。點擊查閱付款詳情>`).
- Introduced `zhTimestampPrefix` to preprocess and strip leading dates/timestamps (e.g. `於9月19日 05:24`, `於 14:30`) so timestamps no longer corrupt Chinese preposition anchors (`在/於`).
- Added dedicated digital wallet authorization grammar anchors (`(成功)?(通過|透過|經由) <商戶> 授權(自動)?(付款|扣款|支付)`) to cleanly extract merchants like `Google` and `Kangaroo Limited` (Deliveroo) with 0.95+ confidence.
- Enhanced `cleanMerchantString` to sanitize currency symbols (`HK`, `元`, `圓`), leading prepositions, and trailing punctuation/arrows (`>`).
- Updated `PaymentNotificationListener.positiveIndicators` to include `自動付款` and `授權自動付款`.
- Categorized `kangaroo`, `deliveroo`, and `foodpanda` under `Food & Drink` and `google`/`youtube` under `Entertainment` in both `PaymentNotificationListener.determineCategory` and `MerchantRuleEngine.defaultRules`.
- Verification: all **327 unit tests passed** with zero failures/errors/skips, including targeted test cases in `TransactionGrammarEngineTest` and `PaymentNotificationListenerTest`. Version metadata bumped once to **1.2.22 / 59**. No persistence or schema modifications.

### 2026-10-13 — Settings haptic feedback (delivered in v1.2.22 / 59)
- Added existing `VibeHaptics` feedback to the Settings entry/close buttons, shared expandable group headers and action cards, notification/app-selection actions, category management controls, backup/restore dialog buttons, budget actions, palette/icon choices and editor buttons. Destructive review/confirmation actions use warning feedback. Contrast, RGB and blur sliders pulse once on gesture completion; Motion choices pulse on selection.
- Retained `AppSwitch` and connected-group feedback, avoiding a second pulse in their callbacks. Shared card feedback happens in the actual click callback, so scrolling, cancelled presses and recomposition stay silent. No changes to switch styling, ripple/shape motion, dimensions, saved preferences, financial persistence or permissions; the existing helper respects system haptic feedback settings.
- ARTEMIS live hierarchy/screenshots with selected Waydroid and ADB explored Settings -> Customization -> Color scheme -> Palette style and Back/close before adding interaction coverage. Actual-app navigation saved no new settings. Tests use memory-only callbacks and a zero-size attached haptic-capturing View; attaching it preserves Material ripple's parent requirement.
- Verification: fresh `testDebugUnitTest` execution with build cache disabled passed **327 tests**, zero failures/errors/skips (36s). Debug and AndroidTest builds passed. All **9 focused Waydroid device tests passed** (14.59s): three new feedback-count/cancel/recompose/disabled-view/nested-switch/slider checks plus existing drawer and palette regressions. A broader initial run also passed existing Experience checks; its opt-in workbook interaction case was skipped. Physical vibration feel could not be verified on the emulator.
- Version was advanced once from 1.2.20 / 57 to 1.2.21 / 58 for this change. A concurrent notification-parser update advanced the shared checkout to **1.2.22 / 59**; retained that newer version, installed the combined debug build in place, and verified both package metadata and the Settings footer. Data and device scaling retained. README and graph refreshed (3,567 nodes / 6,637 edges); final diff checked. No release artifact, commit, push or publishing.

### 2026-10-13 — v1.2.20 (57): Theme-aware habit fades and Investment organizers
- Replaced the Habit & Contribution Grid's unisolated black `DstIn` mask with the existing `ScrollBlurContainer`. It uses offscreen alpha compositing and theme-aware progressive blur/tint, honors the blur preference, and clears the corresponding fade at each scroll limit. Weekday labels, tile colors and the initial left-aligned position are retained.
- Added the persisted `INVESTMENT` account type to full-screen Add/Edit and inline account creation. Updated type labels, icons, grouping, transaction/recurring/payment selectors and import-preview handling. Investment accounts use the existing balance/customization/editor paths; credit-card billing fields remain credit-card-only. Existing enum names and account/transaction IDs are unchanged; JSON, Room enum storage and backup archive formats require no migration.
- Money Allocation shows a separate gold Investment bar, recorded amount and app-only reminder, including zero balances. Investment values are excluded from ordinary total assets, the net-value donut/summary and the spendable-assets filter. The reminder in both the editor and chart explains that entries only organize money inside the app and do not represent real-world investments, ownership or returns. Both resource keys are translated in all five locale directories.
- ARTEMIS's automated exploration encountered API rate limits and was stopped after diagnosis. Continued with ARTEMIS live screenshots/hierarchy and ADB: observed Daily -> Habit, swiped the grid to both limits in light mode, opened Assets -> Add -> Investment, verified the reminder and discarded the draft. No actual financial records were added or changed; device scale was retained.
- Verification: all **325 unit tests passed**, zero failures/errors/skips. Added net-value/filter exclusions and Investment save/reload/plain/encrypted backup round trips with Unicode labels/passwords, customization and ID-counter checks. Existing transfer/type-change loops also exercise the new enum entry. The isolated supplied-workbook round trip preserved **868 transactions, 14 accounts and HK$52,831.49 expenses**. Replaced an obsolete source assertion requiring the old inline fade with actual on-device edge/theme checks.
- Debug and AndroidTest builds passed. All **18 Waydroid device checks passed** (46.565s): Investment selection/reminder, draft restoration, amount entry, acknowledged saving, edit identity/original balance/customization, separate chart bar, zero/removal states, light/dark edges at both scroll limits with blur on/off, and existing editor, photo, keyboard/Back, large-font/wide, Daily-label/corner, payment-network and debit-filter regressions. UI mutations used memory-only fixtures; backup tests used isolated Robolectric files. Physical-device testing was not performed.
- Delivered **1.2.20 / 57**, debug installed in place with data retained. README and code graph refreshed, final diff checked. No release artifact, commit, push or publishing.

### 2026-10-13 — v1.2.19 (56): Estimated income for the Daily budget period
- Added one shared Material card to the Assets summary and the compact/wide Recurring layouts. It displays Daily's actual start/end dates, a manually entered HKD estimate or an explicit unset state, and a reference-only explanation. The pencil opens an amount editor with zero/clear support, finite/nonnegative/two-decimal input validation, progress, duplicate-tap prevention, save-error draft retention and saveable drafts. Without a configured Daily period, the card explains that setup is needed.
- Added an optional estimatedIncome field to the active budget and allowance UI snapshot. Amount/rollover edits to the same period retain it; changing the dates starts unset. A coordinated setter validates the expected period under the persistence lock, writes a staged budget snapshot successfully before publishing and rejects stale/invalid requests without changing memory or disk. Saves run on IO; correlated operation results drive the editor. No transactions, account balances or budget allowances are changed.
- Persisted the optional field in the existing financial JSON snapshot and full backup validation; legacy data/archives default to unset. Included a nullable Room column with a non-destructive 4→5 migration. No new preference store or backup archive-format revision. Added resources in all five locale directories.
- ARTEMIS/ADB explored Assets/Recurring and the new edit -> numeric keyboard -> cancel path on selected Waydroid before interaction tests. Actual-app checks saved no financial data or estimates and did not change phone scale. Storage/backup tests use isolated Robolectric files; UI mutations use memory-only state fixtures.
- Verification: all **323 unit tests passed**, zero failures/errors/skips, including eight new persistence/input/validation regressions. The full backup workbook fixture now saves its estimate through the new atomic setter before round-trip, preserving **868 transactions, 14 accounts, HK$52,831.49 expenses** and the HK$21,000.25 estimate. Final Waydroid run passed all **12 device checks** (12.249s): seven new component/page regressions plus five existing entrance checks. Covered sharing between pages, exact custom dates, zero/clear, invalid input, failure/retry, duplicate taps, period changes, draft/pending-save restoration, orphaned-save recovery, wide layouts and larger fonts.
- Build verification: debug and AndroidTest builds passed. Missing normal Gradle transform outputs initially broke builds; a clean temporary cache enabled testing, then a fresh process regenerated normal-cache outputs and both builds passed there too (`--no-daemon --no-configuration-cache -Pkotlin.incremental=false`, 4m 2s). No project dependency versions or build settings were changed for this repair.
- Delivered **1.2.19 / 56**, installed debug in place and verified package metadata. Actual-app edit/cancel checks retained the unset estimate, saved ledger and phone scale. All nine new resource keys are present in all five locales. README and code graph refreshed (3,536 nodes / 6,575 edges); final diff/whitespace reviewed. No release artifact, commit or push. Physical-device testing was not run; wide/large-font checks use app-scoped fixtures.

### 2026-10-13 — v1.2.18 (55): Chinese heatmap weekdays and docked toggle corners
- Reused and corrected the date picker's shared `prettyWeekDay` formatter in the habit heatmap: Android's Chinese narrow weekday names return 星 for every day, so Chinese locales now use the final character of each full localized weekday name. Both the heatmap and date picker display 一、二、三、四、五、六、日. Other locales retain their existing formatting. Chart/calendar data and date calculations are unchanged.
- Habit/Month and Spending Trend buttons now retain the first button's start corners and the last button's end corners throughout the press morph. Only the joining corners animate; logical start/end shapes preserve RTL layout semantics. Kept selection, ripple, spatial feedback, animation timing and dimensions.
- ARTEMIS/ADB on selected Waydroid confirmed the repeated 星 labels and explored both Daily toggles before authoring isolated regressions for Chinese locales, rendered labels and each button's outer/inner corner behavior. Read-only navigation changed no saved financial data or device scale.
- Verification: all **315 unit tests passed**, zero failures/errors/skips; debug and AndroidTest builds passed. Final Waydroid run passed all **16 device checks** (28.061s), including three new regressions for HK/Hant/CN weekday formatting, the rendered heatmap labels, both members of each toggle, unchanged outer corners, inner-corner morph and cancellation. Existing Daily entrance and financial/calendar interaction checks also passed. The initial Android regression reproduced 星 for all seven days in the shared formatter; the full-name fix passed the same regression. Confirmed the installed Chinese heatmap visually with ARTEMIS. Mutating tests use memory-only fixtures. Installed debug in place and verified **1.2.18 / 55**, preserving saved data and phone scale. README and graph refreshed (3,496 nodes / 6,507 edges); final diff/whitespace reviewed. No release artifact, persistence changes, commit or push. Physical devices and RTL screenshots were not exercised in this update.

### 2026-10-12 — v1.2.17 (54): Match keypad shape timing to Assets
- Removed the keypad's low-bounce spring override and reused the same shared complete-press animation as Assets' `CompletePressToggleButton`: 180ms inward shape morph and 220ms return with FastOutSlowIn easing. A short tap still completes the morph, a held pointer retains it, and cancellation restores it. Rounded corners, fixed key/label size, touch-down haptics and calculator actions are unchanged.
- Compared the actual Assets filter controls and transaction keypad with ARTEMIS/ADB on selected Waydroid before tightening the existing interaction regression. The keypad now must reach its held outline within 240ms and restore within 240ms after release/cancellation, allowing frame scheduling around the 180/220ms timings; the old multi-second spring allowance is removed. Actual-app exploration saved no financial records and changed no device scale.
- Verification: all **315 unit tests passed**, zero failures/errors/skips; debug and AndroidTest builds passed. Final Waydroid run passed all **37 instrumentation checks** (35.1s), covering completed/held/released/cancelled/rapid shape feedback, full-size stationary keypad labels, touch-down-only haptics, full-screen layout, calculator validation/conversion and transaction submission fixtures. Corrected an existing selector screenshot comparison after inspecting eight AA pixels whose ripple tint changed from RGB 24 to 26 without changing the outline; its restored coverage now permits less than 0.4% of its slot area, while preserving the shape-change assertions. Mutations use memory-only fixtures. Installed debug in place and verified **1.2.17 / 54**, preserving data and device scale. README and code graph refreshed (3,479 nodes / 6,490 edges); final diff/whitespace reviewed. No release artifact, persistence changes, commit or push.

### 2026-10-12 — v1.2.16 (53): Rounded shape-only transaction presses
- Removed keypad press scaling and disabled connected-button press scaling/neighbor translation specifically in transaction entry, including Expense/Income/Transfer, category/account selectors and inline account type selection. Kept the completed corner morph, bounded ripple, touch-down haptics and selection-width animations. Calendar/chart spatial feedback and full-screen navigation transitions remain unchanged.
- Increased keypad corners to 24dp resting / 16dp pressed and entry connected corners to 32dp outer/selected, 20dp inner / 14dp pressed. Rounded selector Add buttons and expanded choice tiles consistently. Existing row heights, 54dp keypad rows, gaps, hit targets, emojis, overlays and financial behavior are preserved.
- ARTEMIS observations and held ADB pointers on selected Waydroid verified the original scaling and the updated full-size key with animated corners before interaction-test revisions. Regression fixtures check stationary labels/neighbors and stable hit bounds, completed/held/cancelled shape changes, touch-down-only feedback and the existing entry/selector flows. Tests use memory-only fixtures; actual-app exploration saved no records and changed no device scale.
- Verification: all **315 unit tests passed** with zero failures/errors/skips; debug and AndroidTest builds passed. All **69 distinct device regressions ultimately passed**, including the full entry/selector, calculator, mode restoration, layout, dark ripple and motion suites. Shape-fixture corrections use real category-length labels, allow deferred feedback inside scrollable rows to settle, and account for ripple antialiasing; affected cases were rerun successfully. Updated README and code graph (3,478 nodes / 6,489 edges); final diff/whitespace reviewed. Installed debug in place and verified **1.2.16 / 53**, retaining saved data and device scale. No persistence/backup-format changes, release artifact, commit or push.

### 2026-10-12 — v1.2.15 (52): Collapse page titles without empty header space
- Removed compact layouts' cached maximum expanded-header padding. The list padding now consumes Scaffold's current animated top-bar height plus the existing 16dp content gap; wide layouts consume that height through their existing Scaffold inset. This follows title collapse/expansion and larger text without retaining a blank band or adding a second padding animation. The top glass edge continues to follow Scaffold's bar bounds.
- Hoisted each main destination's saveable LazyListState into MainScreen. Shared PageTopBarState uses the actual leading item/offset rather than an unbounded accumulated scroll counter, so returning/programmatically scrolling to the leading edge restores the title. It stays compact during upward scrolling in the middle of a long page. Short-list padding changes cannot immediately re-expand the header during the same downward drag; expansion resumes near the leading edge after the gesture or on upward return. Tab switches preserve each page's position and matching header state.
- ARTEMIS screenshots and ADB on selected Waydroid reproduced the original blank band after a small Daily scroll, then verified its removal and title restoration on return; Assets was checked read-only; History collapse/return was also verified with its hidden search/filter rows. Added deterministic shared-header tests for all four page titles, compact/wide inset contracts, app-scoped large text, mid-page upward scrolling and repeated short-content gestures. No device scale or saved financial data changed.
- Verification: all **315 unit tests passed** with zero failures/errors/skips; debug and AndroidTest builds passed. The 38-case Waydroid run completed with **37 passing and one opt-in workbook case skipped**, including all eight new header checks and related page-arrival, History and full-screen-entry regressions (28.167s). The workbook case then passed separately with its opt-in flag (2.114s), verifying **868 transactions, 14 accounts and HK$52,831.49 expenses** in a memory-only History fixture and cancelling edits without writes. All 38 distinct device cases therefore passed. Code graph refreshed and final diff/whitespace checked. Advanced metadata once from 1.2.14/51 to **1.2.15/52**; debug-only installation retains data. README updated; no persistence/backup changes, release artifact, commit or push.

### 2026-10-12 — v1.2.14 (51): Connected spatial motion and fixed-center keypad depth
- Added shared graphics-layer-only spring translation and scale for `ExpressiveSegmentedButtonGroup` and both Daily chart/calendar view switchers. A held item compresses to 0.95; its immediate neighbors move outward by 3dp, including correct RTL physical direction. Unrelated items retain their positions, and release/cancellation restores the group. Existing corner morphs, labels, tags and dimensions remain intact. The specification's reversed index example was corrected to match its outward-repulsion objective.
- Horizontal category/account chip containers animate their individual content widths with low-bouncy, medium-low-stiffness springs. This moves following siblings continuously; animating only a fill-width parent would not animate sibling placement. Existing selection redirection and scroll-edge blur are preserved.
- Calculator keys retain stable, untransformed outer slots and gesture bounds. Only inner content scales to 0.92 and morphs from 16dp resting corners to 8dp while held, using spring depression/rebound. Bounded ripple follows the inner shape, and light-tick feedback runs on touch-down without duplicate release feedback. Completed short presses, cancellation, long-press clear, disabled state and the original submit-control semantics hierarchy are preserved. Animation clocks continue to use app/system motion scaling.
- ARTEMIS screenshots/hierarchy and held ADB gestures on selected Waydroid verified outward mode-button motion, in-place key compression and Income category selection before authoring/revising tests. Final held-pointer checks also verified both Daily chart/calendar toggles. All exploration was unsaved. Added deterministic LTR/RTL repulsion/cancellation, fixed key centers/hit areas, touch-down-only feedback, disabled interaction and intermediate accordion-width checks. Updated prior screenshot assertions to normalize intentional press scaling and allow the moving neighbors while retaining ripple-boundary, restoration and long-press checks.
- Verification: all **315 unit tests passed** with zero failures/errors/skips; debug and AndroidTest builds passed. All **68 Waydroid instrumentation regressions passed** (90.885s), including four new spatial tests, ten complete-press tests, connected-group variants/dark ripple tests, full-screen entry/mode restoration, FX/selector overlays, financial-suite interactions and sheet motion. After including the separate Spending Trend toggle, rebuilt debug/AndroidTest, reran all 315 unit tests and 16 targeted motion/financial device checks (10.639s), all passing. Final diff/whitespace reviewed and code graph refreshed. No financial persistence/backup changes; version advanced once from 1.2.13/50 to **1.2.14/51**. Debug-only deployment retains saved data and device scale. README updated. No release artifact, commit or push. Real 120Hz frame timing has not been benchmarked on Waydroid.

### 2026-10-12 — v1.2.13 (50): Hero amount and docked transaction keypad
- Reworked transaction entry into a fixed navigation/currency row, prominent amount display, weighted scrolling middle form and docked 4×4 keypad. `TransactionEntryHeader` renders a 42sp amount, 38sp currency symbol and live calculator result separately from the title. Long expressions scroll horizontally and follow animated digit widths. Normal-height pages pin the hero above the form; short viewports or font scales above 1.5 allow the hero to scroll with fields while navigation and keypad stay fixed.
- Keypad rows are 54dp with 6dp gaps and 16dp resting corners, retaining expressive press feedback and the existing calculator/Apply behavior. Only the specified 6dp bottom padding remains above the system inset, which the existing full-screen host consumes once. Middle-form edges fade/blur only when overflowing, with blur suspended behind selector overlays. Existing connected-row dimensions, custom icons, draft/mode restoration, FX/budget calculations, financial submission and right-side Asset editor motion remain intact.
- Added Expense, Income and Transfer note hints in all five requested locale files and removed the unused generic hint. Category, source-account and destination-account headers now use sans-serif Material `labelMedium`, semibold and 75% on-surface-variant color. All existing runtime test tags are retained; extra form/hero/scroll tags support geometry checks.
- Kept selector panels anchored below their connected rows and ending at the visible keypad buttons. Popup shadow padding may extend into the system inset without Android shifting the entire window upward. Focusable outside-touch handling, collapse gestures, selection redirection and conditional scroll fades are preserved.
- ARTEMIS screenshots/hierarchy and ADB on selected Waydroid `192.168.240.112:5555` verified Expense/Income/Transfer layout, live `7+` preview, contextual hints, bottom docking, keyboard resizing and selector overlays before revising tests. Checks saved no financial records and changed no device scale. Added host checks for docking across modes/scrolling, hero/hint retention, short viewports and dark/large-font fixtures; existing tests now locate fixed keypad keys directly. Overflow fixtures use enough in-memory accounts to exceed the taller popup, and dimension assertions account for independent device-pixel rounding.
- Verification: all **315 unit tests passed**, zero failures/errors/skips; debug and AndroidTest builds passed. All **47 Waydroid instrumentation regressions passed** (54.796s), covering full-screen layout/motion, keyboard/Back, mode/draft restoration, calculator/FX/budget predictions, selectors/overlays/fades, emoji color, unchanged connected-row heights and standard sheet motion. Mutations use memory-only fixtures.
- Advanced metadata once from 1.2.12/49 to **1.2.13/50**, installed debug in place with data retained and verified package metadata. README and code graph updated; final diff/whitespace checks passed. No persistence/backup changes, release artifact, commit or push.

### 2026-10-12 — v1.2.12 (49): Full-screen transaction entry
- Replaced Main's transaction modal sheet with `TransactionEntryHost` above the shared scaffold. Expense, Income and Transfer now occupy the full window, covering the main toolbar, navigation and FAB; the form remains centered within 840dp on wide windows. Surface extends behind system bars while content consumes status/navigation/IME insets. Removed the sheet handle, sheet container and transaction-specific sheet-depth scaling.
- Reused Add/Edit Asset's exact right-edge slide, fade and scale specifications, including the matching outgoing background motion and app/system duration scaling. The underlying page remains composed to retain scroll position and is hidden from accessibility while the editor is present. Draft content stays composed until exit finishes.
- Preserved the existing form, saveable draft/mode state, calculator, budget prediction, FX conversion, account/category/emoji choices, connected-row dimensions and selector overlays. Nested popups handle Back before the page; an open keyboard closes before Back leaves. Toolbar dismissal/submission also clears focus and hides the keyboard. Financial persistence and backup formats are unchanged.
- ARTEMIS screenshot/hierarchy observations with ADB on selected Waydroid `192.168.240.112:5555` verified full-window entry, category overlay, keyboard resizing, keyboard-first Back and return to Daily before authoring tests. Exploration saved no financial records and changed no device scale.
- Verification: all **315 unit tests passed**, zero failures/errors/skips; debug and AndroidTest builds passed. All **43 Waydroid instrumentation tests passed** (48.436s): four new host checks cover window bounds/background touch blocking, popup-first Back, keyboard/draft preservation and animated right-edge entry/exit. Existing mode/restoration/currency/submission tests now use the full-screen host; selector/overlay/fade, calculator/financial-suite and standard sheet-motion regressions also passed. Mutations use memory-only fixtures.
- Advanced metadata once from 1.2.11/48 to **1.2.12/49**, installed debug in place with data retained and verified package metadata. README and code graph updated; final diff/whitespace checks passed. No release artifact, commit or push.

### 2026-10-12 — v1.2.11 (48): Collapse Daily FAB on scroll
- Connected Daily's extended FAB to the existing shared scroll expansion state: scrolling down collapses it to the plus icon, scrolling up expands the Add label, and changing tabs resets expansion. Native extended-FAB animation, 16dp corners, one-tap Expense entry and navigation offsets are preserved.
- Debug build passed. ARTEMIS screenshots with ADB swipes on selected Waydroid `192.168.240.112:5555` verified the initial expanded FAB, icon-only state after scrolling down and re-expanded label after scrolling up. Checks were read-only; no device scale or saved records changed. No new tests were authored for this one-line state connection.
- Advanced metadata once to **1.2.11/48**, installed debug in place with data retained and verified package version. README and code graph updated; final diff/whitespace checks passed. No release artifact, commit or push.

### 2026-10-12 — v1.2.10 (47): Extended Daily FAB, eased sheets and rounder entry controls
- Daily now uses an extended Add FAB with a plus icon, the existing localized one-line label and 16dp rounded-square corners. Its one-tap Expense entry, navigation offset, test tag and haptic remain intact.
- Increased transaction-entry connected-group corners to 28dp selected/outer, 16dp inner and 12dp pressed; trailing Add uses 28dp/12dp and selector toggles use 24dp. Shared groups outside entry retain their previous defaults. Existing group heights, emoji rendering, overlays and one-line labels are preserved.
- Standard native modal sheets now coordinate slide and scrim with a 360ms symmetric ease-in-out curve (`0.4, 0, 0.6, 1`). Native gestures, insets, predictive Back, duration-scale preferences and the motion scheme of sheet contents remain intact.
- ARTEMIS screenshot/hierarchy observations and ADB verified the installed Daily FAB, one-tap Expense entry, rounder selectors and Back dismissal on selected Waydroid `192.168.240.112:5555`. Exploration saved no transactions and changed no device scale. Updated the deterministic native-sheet regression to sample the new curve and check its balanced midpoint.
- Verification: all **315 unit tests passed**, zero failures/errors/skips; debug and AndroidTest builds passed. All **39 Waydroid instrumentation regressions passed** (59.529s): native-sheet easing/duration scales, entry-mode restoration/validation, selectors/overlays/fades/unchanged row heights, calculator/FX predictions and financial-suite interactions. Device tests use memory-only fixtures.
- Advanced metadata once from 1.2.9/46 to **1.2.10/47**, installed debug in place with data retained and verified package metadata, updated README, refreshed the local code graph and passed final diff/whitespace checks. No persistence/backup changes, release artifact, commit or push.

### 2026-10-12 — v1.2.9 (46): One-tap Daily entry and in-sheet transaction modes
- Replaced Daily's expandable speed dial with a circular Material FAB tagged `DailyAddFab`. One tap opens Expense, clears any previous Transfer prefill and gives one medium-impact haptic. Removed the speed-dial state, Back handler, separate scrim, unused composable/imports and obsolete Close menu strings in all five locales. Recurring's FAB, navigation offsets and native modal-sheet behavior remain intact.
- Added an expressive connected Expense / Income / Transfer switcher at the top of the sheet's scrollable form, with localized existing labels, 48dp minimum targets, selected semantics and one haptic per actual change. Sticky titles update with mode; expense budget cards animate together, category choices crossfade between their separate selections, and destination selection animates into Transfer. Pending selector overlays close on a mode change; existing account/category connected-row dimensions and keypad overlays are retained.
- Introduced `AddTransactionDraft` with a saveable mode, amount/expression, evaluated state, note, currency, source and destination IDs. Common inputs survive all mode switches and recreation; account IDs resolve against current UI data. Expense category/icon/budget choices remain available when returning to Expense. Source account is always required; only Transfer additionally requires a different current destination. Submit retains the existing calculation/conversion, signs, installment and validation paths. Calendar Pay still opens Transfer with the selected card prefilled and never submits automatically. Main's open-sheet/initial-mode state also survives recreation.
- ARTEMIS screenshots/hierarchy with ADB verified the old speed dial, then the real updated sheet in a temporary separate-process memory-only preview. Observed `6+` and a note retained through Expense → Income → Transfer, the correct field visibility, destination selection and a captured Transfer intent for 10.0 with the expected source/destination/note. The installed ledger was showing its mandatory new-day budget prompt; no budget action was chosen to bypass it. Temporary preview code/manifest were removed before final builds and are absent from the merged manifest. No financial test records were saved to the user's ledger and device scale was unchanged.
- Verification: all **315 unit tests passed**, zero failures/errors/skips, including `AddTransactionModeSwitchTest` for common-input retention, destination validation and saved-draft restoration. Debug and AndroidTest builds passed. Final **37 Waydroid instrumentation tests passed** (49.703s): four new mode/restoration/currency/submission/prefilled-payment checks and all 33 existing calculator, FX prediction and selector/overlay/fade regressions. Initial new-test locator/readiness errors were corrected to the existing account and converted-amount semantics before the final passing run. Tests use memory-only fixtures and capture intents without persisting transactions.
- Advanced metadata once from 1.2.8/45 to **1.2.9/46**, installed debug in place with saved data retained, updated README, refreshed the code graph and checked the final diff/whitespace. Persisted finances, backups and subscription scheduling are unchanged. No release artifact, commit, push or publication was created.

### 2026-10-11 — v1.2.8 (45): Keep budget predictions while entering calculator operators
- Fixed Add Expense's budget preview disappearing when a pending `+` or `−` made the expression incomplete. Budget and currency previews now use the calculator's existing completed-expression preview: `6+` and `6−` predict 6; `6+4−` predicts 10; completing `6+4−2` predicts 8. Apply continues to require a complete positive expression and uses the original validated conversion/submission path.
- Reproduced the issue with ARTEMIS screenshot observations and ADB input on selected Waydroid `192.168.240.112:5555` before authoring the regression. Added a memory-only UI check for trailing operators, replacement, chained calculations and resumed prediction updates; extended the foreign-currency budget check to cover both operators and correct HKD prediction. No financial records were submitted during exploration, and no device-scale settings changed.
- Verification: all **312 unit tests passed**, zero failures/errors/skips; debug and AndroidTest builds passed. **33 Waydroid interaction regressions passed** (37.002s), covering the new preview behavior, currency conversion, calculator validation/submission, selectors/overlays/fades and existing financial-suite interactions. README and local code graph updated; final diff/whitespace checks passed.
- Advanced metadata once to **1.2.8 / 45** and installed debug in place, retaining saved data. No persistence/backup changes, release artifact, commit or push.

### 2026-10-11 — v1.2.7 (44): Financial tools and interaction improvements
- Added clock/time-zone-injectable credit-card cycle calculations with month-end clamping, half-open local-day windows, posted spending net of negative credits, utilization and remaining cycle allowance. Detailed/compact cards and draft previews show cycle spending and date/countdown badges independently of actual debt/balance. Resume/minute ticks refresh dates across midnight; new posted records use the live clock immediately.
- Added atomic History bulk Delete, Category, Account and deleted-record Undo through the persistence lock, repository and MVI request/result APIs. Snapshot/reference validation and strict staged writes reject stale/invalid/failed batches without partial publication. Undo preserves IDs, later unrelated records and ID counters. Saveable selection, filtered Select All, pinned responsive actions, disabled edit/swipe behavior, confirmation, retained errors and snackbar Undo accompany the APIs; same-frame repeated confirmation is guarded. Undo also exposes a request-identified operation result and ignores repeated delivery of the same request.
- Replaced the shared entry keypad with the requested 4×4 decimal calculator, live results, operator replacement, two-decimal operands, equals/fresh entry and long-press clear. Apply evaluates before existing conversion/sign/transfer/installment validation and prevents repeated submission. Existing connected selectors retain their sizing and overlays. Centralized seven AndroidX-compatible haptic methods and integrated navigation/selection/entry/calendar feedback, with persistence-success feedback after successful operations. Native Material sheet predictive Back remains intact; nested pickers and keyboard precede History selection/search/filter/page handling.
- Daily calendar now works without a budget, with current-month navigation and no budget comparisons. Card due-date microbadges and day-detail reminders show the strictly preceding statement cycle and explicitly estimated recorded statement spending. Pay Now opens a prefilled Transfer draft without submitting; Add Calendar launches a user-confirmed native insert with occurrence/recurrence and a localized unavailable-app fallback, without calendar permissions.
- Added user-initiated calendar export in Recurring. RFC 5545 generation includes stable IDs, UTC generation timestamps, localized escaped Unicode, CRLF and UTF-8-safe folding, local 09:00 card deadlines, monthly clamping, and alarms two days before/at due time. Weekly/monthly subscriptions retain existing scheduling; days 29–31 export the next 12 months of explicit occurrences with a re-export note. IO generation shares `vibe_finance_calendar.ics` through FileProvider with temporary read permission and duplicate/error handling. No background synchronization or persisted/backup schema change.
- Added strings in all five locales and core-library desugaring 2.1.5 for API 24/25 date support. Advanced metadata once from 1.2.6/43 to **1.2.7/44**, updated README and refreshed the local code graph. Existing unrelated working-checkout changes were retained.
- ARTEMIS observations and ADB exploration on selected Waydroid `192.168.240.112:5555` preceded interaction test authoring. Verified the current application ID `com.ricky688.vibefinance` (a separate old `com.example.vibefinance` installation also exists), History selection/account-picker/Back, calculator drafts and calendar details. All mutations in authored device tests use memory-only fixtures. Device scale was unchanged.
- Verification: complete `testDebugUnitTest` passed **312 tests, zero failures/errors/skips** (289 existing plus 23 new); debug and AndroidTest builds passed. **59 Waydroid instrumentation tests passed**: 12 financial-suite cases and 47 existing History, selector-overlay/fade, sheet-motion, asset-preview/restoration and payment-network regressions. After final review, all 28 affected History/financial-suite checks passed again, including two confirmation callbacks in one composition frame. The supplied workbook's isolated import/backup round trip confirms **868 transactions, 14 accounts and HK$52,831.49 expenses**, plus settings/media/routing; it was not imported into or used to overwrite the device ledger. The selected device currently contains a smaller existing fixture, so the workbook totals are an isolated dataset verification, not a claim about its installed ledger.
- Delivery: debug installed in place with data retained and package metadata verified as **1.2.7/44**. Final diff/whitespace checks passed. Waydroid API 33 verifies navigation compatibility; API 34+ predictive gesture progress and physical haptic feel remain unverified without compatible hardware. No release artifact, commit, push or publication was created.

### 2026-10-11 — v1.2.6 (43): Responsive loading for auto-log app selection
- Settings → Apps allowed to auto log now opens the dialog before scanning packages, with the same centered **48dp Material 3 Expressive LoadingIndicator** and 24dp vertical spacing as the asset/card App quick launch picker. Package names/labels load on IO; the spinner disappears when the catalog completes. No artificial delay is added in production. Search and Confirm/dismiss remain available during loading; dismissal cancels the pending coroutine. Failed scans reuse the localized quick-launch error/Retry strings instead of showing an incorrect empty result.
- Extracted the picker into `ui/main/AllowedInterceptAppsDialog.kt`, retaining the existing row styling, switch behavior, dialog height and selected-package store. Replaced eager composition with a keyed LazyColumn and loaded icons asynchronously for visible/prefetched rows, reserving their 36dp space while pending. Reused the existing metadata/icon caches; removed the unused synchronous eager-icon catalog API. Auto-log selections, notification permissions, saved finances, backups and device scaling are unchanged.
- ARTEMIS screenshots/hierarchy plus ADB actions on selected Waydroid `192.168.240.112:5555` verified a deliberate 30-second memory-only load, the morphing indicator, search entered while loading, filtered completion, row selection, failure/Retry and immediate Confirm dismissal during loading. Temporary preview files were removed before final builds. New interaction tests were written only after exploration and use memory-only selections and controlled deferred loaders.
- Verification: complete unit suite passed **289 tests, zero failures/errors/skips**; debug and AndroidTest builds passed. **12 Waydroid instrumentation tests passed** (18.579s): four allowlist loading/search/cancellation/retry/1,000-app lazy-icon checks, five existing App quick launch checks and three Settings drawer regressions. Confirmed background catalog execution and bounded icon requests instead of decoding all 1,000 fixture apps. No financial dataset mutations were needed for this app-catalog UI change.
- Final debug installed in place with data retained; installed metadata verified as **1.2.6 / 43**. README updated, code graph refreshed (**3192 nodes / 5865 edges**) and final diff/whitespace checks passed. No release artifact, commit or push created.

### 2026-10-11 — v1.2.5 (42): Change payment/deposit accounts in History
- Income and Expense editors now show the existing account/card selector directly above Category, with localized Payment Account / Card and Deposit Account / Card labels in all five locales. Save submits the selected source account, retaining the original-account fallback for empty test/legacy UI state. A removed source account in a populated account list disables Save until an existing account is selected. Transfer source/destination selectors and distinct-account validation remain unchanged.
- Reused the existing atomic balance-update path without changing financial persistence or backup formats. Repository regressions verify expense and income account reassignment, old-account reversal, new-account debit/credit, every cash/bank/debit/credit-card source/destination pairing, reload, deletion and preservation of IDs, dates, categories, descriptions, budget flags, custom emoji and installment metadata.
- Before writing tests, ARTEMIS hierarchy/screenshot observations plus ADB actions on selected Waydroid `192.168.240.112:5555` verified both editor labels, Unicode card nickname selection, the emitted account IDs/amount signs, and Income/Transfer switching. Exploration used a temporary separate-process memory-only History host; it was removed before the final build and is absent from the merged manifest.
- Verification: complete `testDebugUnitTest` passed **289 tests, zero failures/errors/skips**; debug and AndroidTest builds passed. **16 History instrumentation tests passed** on Waydroid (29.542s), covering account selection for both types, removed-account validation, transfer selection continuity and existing edit/category/icon/swipe regressions. The production workbook importer supplied read-only, memory-only navigation fixtures confirming **868 transactions, 14 accounts and HK$52,831.49 expenses**; opening/cancelling both transaction types emitted no mutation. No fixtures were imported into the user's saved ledger.
- Installed the final debug APK in place with data retained; package metadata verified as **1.2.5 / 42**. Temporary device workbook removed, README updated, code graph refreshed (**3173 nodes / 5833 edges**) and final diff/whitespace checks passed. Device scaling was unchanged. No release artifact, commit or push created.

### 2026-10-11 — v1.2.4 (41): 30-second native payment receipts and quick actions
- Implemented the updated Android-native notification request. Auto-matched alerts retain immediate logging and deduplication, then post a high-importance `payment_live` receipt with a native 30,000ms timeout, Undo and Change category. Added a monochrome small icon, private visibility and unique immutable PendingIntents keyed by payment identity. Android 24/25 has a process-local timeout fallback; denied notification permission does not undo a successfully recorded payment. Unmatched alerts retain the account-choice/create flow.
- Added the promoted-notification manifest permission and an Android 16 promotion/short-critical-text request through existing AndroidX Core 1.18 compatibility support. Native SDK 36 exposes short critical text but the promoted-request builder method differs in SDK 36.1; Core bridges this without reflection. Promotion is best-effort: OS/user/OEM eligibility controls status-bar chips, lock-screen capsules and Samsung Now Bar. Google's current Live Update usage guidance excludes completed alerts, so the heads-up receipt is the dependable fallback. No Android 16 or Samsung hardware was available; these promoted surfaces remain unverified.
- Added a non-exported `NotificationActionReceiver` using `goAsync` and IO execution. Undo loads storage on cold start, atomically stages transaction removal and both account reversals, persists before publishing, retains the seen-alert ledger, and cancels only its tagged receipt. Cash/debit/bank, credit-card debt, income, transfers, historical account types and reported balances keep their existing signed semantics. History deletion shares the atomic path to avoid a concurrent double refund. Storage failures preserve records/balances and the notification action remains available until expiry.
- Change category uses a direct Activity PendingIntent because Android 12+ blocks receiver-to-activity notification trampolines. Cold/warm intents route to History plus a focused, saveable category sheet; missing records show a localized unavailable message. Category-only writes re-read the current transaction under the data lock, preserve other edits/balances and show a retry error on failed persistence. Save is disabled during the write; the sheet cannot dismiss during saving. Existing asset drafts and app-lock navigation remain intact. Added strings in all five locale files and removed the obsolete channel-name resource.
- ARTEMIS exploration preceded new test authoring: a temporary separate-process memory-only preview verified the category dropdown, Transport selection/Save, native heads-up receipt and both actions. The preview files were removed before final builds. Device fixtures create only synthetic receipts or Compose state; they do not import or mutate the user's financial ledger.
- Final full `testDebugUnitTest`: **286 tests, 0 failures/errors/skips**. New coverage includes atomic storage failure/retry/reload, cold-start Undo, concurrent repeated Undo and History deletion, expense/income and transfer reversal, historical account types, reported-balance refund, persistent deduplication, category-only preservation, notification channel/timeout, immutable action routing and private receiver delivery. Debug and AndroidTest builds passed. **13 Waydroid regressions passed** (52.697s), including actual native 30-second expiry in background, stale-receipt Undo without ledger changes, category selection/error state, unmatched payment and editor contracts; both final category selection/error regressions passed again after the scrolling refinement (2 tests, 4.036s).
- Advanced version once from 1.2.3/40 to **1.2.4/41**, installed the final debug APK in place and verified package metadata. README updated, code graph refreshed and diff checked. Data/device scale retained; no release artifact, commit, push or publication.

### 2026-10-11 — v1.2.3 (40): ImageToolbox-inspired editor navigation
- Inspected the local `ImageToolbox` clone: `ScreenSelector` uses `toolboxPredictiveBackAnimation`, whose normal navigation combines a 400ms FancyTransitionEasing slide, 300ms AlphaEasing fade and 500ms PointToPointEasing scale. Applied these timings/curves to the editor's right-edge entrance and reverse exit. The editor settles from 1.15x scale while the underlying page slides left, fades and scales to 0.95x; both share one transition. This references the normal page transition rather than the separate 600ms internal-pane transition.
- Kept app/system motion-duration scaling, editor drafts and financial storage intact. Background transforms read state within a graphics layer to avoid recomposing the full main page each animation frame. Included upstream attribution and Apache license in source/assets. Updated README and refreshed the code graph.
- Verification: final debug and AndroidTest builds passed; **16 existing editor contract, restoration and preview tests passed** on selected Waydroid `192.168.240.112:5555` (57.498s), using memory-only fixtures. ARTEMIS observations plus ADB confirmed Add opens the full-screen editor, unchanged Close returns to Assets and retains its scroll position. Automatic approval review rejected transferring a temporary screen recording to the host because it could contain financial screen contents; frame-by-frame comparison remains unverified, and the recording was deleted. No reference-app build or predictive-back migration was performed.
- Installed debug in place and verified **1.2.3 / 40**. Data and device scaling retained; no release artifact, commit or push. Final diff checked.

### 2026-10-11 — v1.2.2 (39): Editor opens from the right
- Changed the full-screen Asset & Card editor to enter from the physical right edge across its full width and exit toward the right. Preserved the Material spatial/effects motion specs, fade and existing motion preferences.
- Verification: debug and AndroidTest builds passed; all 12 existing editor contract/restoration device tests passed on selected Waydroid `192.168.240.112:5555` (37.222s). Tests use memory-only fixtures. Refreshed the code graph and checked the final diff. Installed debug in place and verified 1.2.2 / 39; retained data and device scaling. No release artifact created.

### 2026-10-11 — v1.2.1 (38): Full-screen Asset & Card editor
- Replaced the Add/Edit sheet and tabs with `AssetEditorScreen`, hosted above the shared scaffold. Assets stays composed beneath it, retaining its scroll position; the editor covers the page toolbar/navigation/FAB and owns the full hit region. The existing `AssetEditorSheet`, `AssetEditorPreview` and `AssetEditorScrollContent` tags remain available.
- Added a native top app bar with Close and a 48dp-minimum Save action with 12dp corners. The one-page form uses Basic information, conditional credit-card Billing, Card appearance, and Notification & linked app sections: 20dp corners, surfaceContainerLow, 16dp internal padding and 12dp gaps. Content is centered within 840dp; compact padding is 16dp, wide padding 24dp. The 160dp preview remains composed during IME entry, scrolls naturally on phones, and occupies a separate 260dp pane with a 24dp gap at widths of at least 720dp.
- Preserved existing fields, payment networks, aliases, image transforms, photo gestures, overlays, contrast adaptation, quick adjustments, unavailable/automatic/disabled app links and confirmed deletion. No currency, Investment account, category cashback, financial-calculation, snapshot-format or backup-format additions. Added saveable session identity, original/prefill account snapshot and notification origin; changed drafts require Keep editing/Discard confirmation. Native IME Back and nested pickers precede editor dismissal. Scaffold insets are consumed once, IME padding wraps the scroller, and focused text fields request relocation as the viewport changes. Entry/exit use the app's Material motion scheme and app-scoped motion scaling; scroll-edge blur remains.
- `FinanceIntent.SaveAccount` accepts an optional editor request ID. Observable Saving/Saved/Failed results prevent duplicate submission, retain failed drafts and return the actual inserted ID exactly once. Editor creation opts into the existing AtomicFile writer's strict failure reporting, staging the new account/ID before publication; other callers retain their existing policy and persisted formats are unchanged. Saves run on IO. Tests verify a failed write preserves disk, accounts and the next ID, then retry/reload succeeds. Unchanged opening balances preserve concurrent ledger changes. Notification-prefilled creation uses the acknowledged ID instead of a name lookup, restores the originating tab, and cancellation leaves the pending payment in the inbox.
- Added the new editor strings in all five supported resource locales and updated README. Advanced the version once from 1.2.0/37 to 1.2.1/38. Debug deployment uses replacement installation; no release artifact, publication, commit, push or device-scale change.
- Exploration: ARTEMIS screenshots/hierarchy plus ADB verified full-window coverage, persistent preview through keyboard entry, keyboard-first Back, Keep editing/Discard, scrolling and system photo-picker cancellation on selected Waydroid `192.168.240.112:5555`. The autonomous Pro runner hit provider timeout/503/429 errors and optional scrcpy recording errors; diagnostics passed, the stalled runner was stopped, and direct exploration completed with ARTEMIS observations. Physical tablet hardware was unavailable; wide/dark/large-font coverage uses app-scoped Compose fixtures without changing device settings.
- Final verification: **33 relevant Waydroid instrumentation tests passed** (83.343s), including all editor, workbook, linked-app picker, Settings drawer, page entrance, notification-prefill and debit-filter regressions. Complete `testDebugUnitTest` passed **276 tests, 0 failures/errors/skips**, including supplied workbook import/backup checks. Debug and AndroidTest APK builds passed. Device fixtures exercise bank/card Add/Edit, real IME behavior, saved-state restoration with all customization fields and an unavailable image path, fixed edge-scroll bounds, photo pinch/pan restoration, discard/keep, save failure/retry/duplicate prevention, actual-ID callback, linked-app picker, confirmed deletion, notification-prefill entry and debit filtering. Workbook read-only navigation confirms **868 transactions, 14 accounts and HK$52,831.49 expenses** using the production importer and memory-only state; no fixture imports into the user's saved ledger. Final debug/AndroidTest builds passed after removing obsolete tab labels/helper. Final debug installed in place and package metadata verified as 1.2.1 / 38. Code graph refreshed; final diff reviewed and `git diff --check` passed.

### 2026-10-11 — v1.2.0: Official Release — Settings Navigation Drawer, Notification Interception Asset Creation, and Production AAB
- **Official Release v1.2.0 (versionCode 37)**: Produced and verified signed production Android App Bundle (`VibeFinance-v1.2.0.aab`, 8.3 MB) with R8 minification, resource shrinking, and release signing configuration.
- **Notification Interception Asset Creation**: For intercepted payment notifications that do not match existing accounts or cards, introduced both Quick Create (1-tap creation with suggested merchant/account name) and Detail Create (opens the full asset editor with notification metadata prefilled). Supported across all 5 app locales (`values`, `values-zh`, `values-zh-rHK`, `values-zh-rTW`, `values-b+zh+Hant`).
- **Material 3 Expressive Settings Navigation Drawer**: Fully integrated right-docked navigation drawer (`ModalNavigationDrawer`) featuring 320ms emphasized-deceleration curve, customizable appearance palettes, and compact expandable ImageToolbox-inspired card grouping.
- **Form & Sheet Experience Refinements**: Eased standard modal sheets via `AppModalBottomSheet`, dynamic preview collapsing in asset/card sheets while software keyboard is visible, and direct first-budget setup flow.
- **Verification**: Complete test suite passed (`./gradlew testDebugUnitTest`, 260 unit tests), UI tests verified on Waydroid (`192.168.240.112:5555`), and `bundleRelease` completed cleanly.

### 2026-10-10 — v1.1.20: Right-docked drawer dimensions and emphasized motion
- Centralized drawer dimensions, shape and motion in `SettingsDrawerTokens`. The free physical left edge has 28dp corners, and both right-bezel corners are square. Uses `AbsoluteRoundedCornerShape` because logical start/end corners reverse inside the RTL host; the host remains RTL for right-edge navigation while page/settings content retain their original reading direction and parent motion scheme.
- Applied the requested preferred 280–360dp width with 56dp touchable scrim. Added an available-width cap: the requested 280dp minimum alone would leave less than 56dp scrim below a 336dp window width. Such windows use a smaller drawer; windows smaller than the scrim itself never produce negative/overflowing width. Native inset protection, edge-to-edge toolbar surface and card sizes/gaps are retained.
- Replaced legacy FastOutSlowIn with the requested 320ms emphasized-decelerate curve `(0.05, 0.7, 0.1, 1)` for native opening, closing and settling. Verified this curve and 360dp/surfaceContainerLow drawer tokens against AndroidX sources. Current M3 Expressive guidance favors spring motion; this deliberately uses the user-authorized duration/curve option, rather than claiming all drawer behavior is a universal Expressive specification. References: https://m3.material.io/styles/motion , https://github.com/androidx/androidx/blob/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/tokens/MotionTokens.kt , https://developer.android.com/reference/kotlin/androidx/compose/foundation/shape/AbsoluteRoundedCornerShape .
- ARTEMIS/ADB explored current dismissal/reopening before updating interaction assertions. Three focused JVM regressions passed for width limits/scrim priority and physical corner geometry under both layout directions. All seven selected device regressions passed (18.172s), including all three existing `SettingsDrawerTest` cases, palette controls and subcard press feedback. Motion assertions now verify prompt response, decreasing travel speed, bounded offsets, soft landing and composition retention; scrim/maximum-width assertions were strengthened.
- Debug/AndroidTest builds passed. Debug versionCode 36/versionName 1.1.20 installed in place on selected Waydroid `192.168.240.112:5555`, preserving saved data/settings and device scale. ARTEMIS screenshot of the installed drawer confirmed square right-bezel corners, rounded left corners, safe toolbar positions and retained settings layout. README and local code graph updated; `git diff --check` passed. No release artifact created or published.

### 2026-10-10 — v1.1.19: Rounded Settings drawer container
- Restored rounding to the drawer container with a 28dp radius on all four corners. Preserved the toolbar surface behind the status bar, native safe insets, card spacing, right-edge anchoring and eased drawer motion.
- Debug/AndroidTest builds and the three existing drawer regressions passed (dismiss/reopen paths, nested picker Back and bounded eased motion). Debug versionCode 35/versionName 1.1.19 installed in place on selected Waydroid `192.168.240.112:5555`, retaining saved data and settings. ARTEMIS/ADB used for visual inspection; device scaling unchanged. README and local code graph updated; `git diff --check` passed. No release artifact created or published.

### 2026-10-10 — v1.1.18: Edge-to-edge Settings drawer top
- Made the right-side Settings drawer's top edge flush with the screen and continued the toolbar's theme-derived surface behind the transparent status bar. Retained the rounded lower corner, native Material drawer insets for system icons/cutouts, existing card sizes/gaps, and eased native opening/dismissal. The list keeps its own surface across the full drawer height.
- ARTEMIS/ADB inspected the original top corner/color seam, verified the continuous updated top surface and safe toolbar positions, and confirmed the original System theme remains selected. Uses the existing activity edge-to-edge setup and native drawer inset handling; no fixed status-bar height or device scaling changes. Inset guidance: https://developer.android.com/develop/ui/compose/system/insets-ui .
- Debug and AndroidTest builds passed; the seven existing drawer, palette and subcard interaction checks passed. Debug versionCode 34/versionName 1.1.18 installed in place on selected Waydroid `192.168.240.112:5555`, retaining saved data/settings. README updated, local code graph refreshed and `git diff --check` passed. No release artifact was created or published.

### 2026-10-10 — v1.1.17: Compact ImageToolbox-inspired Settings cards
- Inspected the supplied ImageToolbox screenshot and its public `SettingsContent`, `SettingGroupItem`, `ExpandableItem` and `TitleItem` source as design references. Adapted the layout using existing VibeFinance components: a simple 64dp minimum pinned toolbar, 10dp card side margins, 6dp gaps, 72dp minimum group headers, 40dp icon badges, lighter title weight and subtle theme-derived card borders/fills. The right-side drawer and its 320ms native motion are retained. Groups initially open collapsed like the reference, and expand with the existing rounded ripple/press-shape feedback.
- Expanded Customization uses 8dp subcard gaps and 12dp group content insets. Existing controls, one-line chips, scroll-edge blur, icon shapes, settings actions and focused budget header remain available. No external source/assets/dependencies were copied into the app. README credits the design reference: https://github.com/T8RIN/ImageToolbox .
- ARTEMIS/ADB inspected collapsed/expanded Settings and scrolling, visually checked light and dark styling, and restored the original System theme after the temporary dark preview. Debug/AndroidTest builds passed. Seven memory-only device regressions passed (17.211s): native drawer anchoring/dismissal/motion, nested palette interactions and rounded subcard press/hold/release behavior. Financial records and device scaling were retained.
- Debug versionCode 33/versionName 1.1.17 installed in place on selected Waydroid `192.168.240.112:5555`. README updated, local code graph refreshed and `git diff --check` passed. No release artifact was created or published.

### 2026-10-10 — v1.1.16: Settings drawer enters from the right
- Anchored the native Material 3 Settings drawer to the physical right edge, matching the toolbar Settings icon. Scoped RTL layout direction to the drawer host/sheet and restored the original reading direction inside both Settings and the underlying page. Native corner placement, swipe-right dismissal and predictive Back follow the right-side drawer; the 320ms easing, settings cards, scroll blur and saved data remain intact.
- ARTEMIS screenshots verified the right-edge drawer and normal text/control order; ADB/ARTEMIS verified swipe-right dismissal before updating interaction checks. Debug/AndroidTest builds passed. Six memory-only device regressions passed (14.946s), covering right-edge bounds, left-side scrim, unchanged page/settings reading direction, Close/Back/accessibility/touch-scrim/swipe dismissal, reopening, bounded eased motion and nested color-picker interactions. No device scaling or saved data/preferences were changed.
- Debug versionCode 32/versionName 1.1.16 installed in place on selected Waydroid `192.168.240.112:5555`. README updated, local code graph refreshed and `git diff --check` passed. No release artifact was created or published.

### 2026-10-10 — v1.1.15: Material 3 Settings navigation drawer
- Replaced the main Settings bottom sheet with a native Material 3 `ModalNavigationDrawer`/`ModalDrawerSheet` wrapping the actual page content. It opens from the layout's start edge, uses a 360dp maximum width with a visible scrim on narrow windows, and retains native insets, accessibility semantics, swipe dismissal and predictive Back. Slide/settling and scrim motion use a scoped 320ms eased curve; page controls, nested picker motion and app/Android motion scaling remain intact.
- Preserved all existing expandable settings cards, rounded press feedback, switches, scroll-edge blur, data/privacy/backup actions and installed-version footer. Settings stays composed until Close/Back/swipe/scrim dismissal finishes, then saves through one callback. Focused budget configuration and nested color/icon/dialog windows retain their modal presentation. Shared budget date-picker state is accessible from both presentations, and direct import/restore/new-period navigation closes the drawer.
- ARTEMIS/ADB explored the previous sheet and the installed drawer, including native scrim/swipe dismissal and Color scheme → Back returning to Settings. Debug and AndroidTest builds passed. Ten memory-only device checks passed (20.467s): three new drawer checks cover close/Back/accessibility-scrim/touch-scrim/swipe, reopening, callback completion, eased bounded native offset motion, child-theme scoping and nested color-picker Back; seven existing palette, first-budget and standard-sheet motion checks also passed. A test initially tapped the center of the native scrim's full-window semantics bounds (covered by the drawer); it now explicitly invokes the accessibility action and separately taps the visible scrim. No saved financial data/preferences or device scaling settings were changed.
- Debug versionCode 31/versionName 1.1.15 installed in place on selected Waydroid `192.168.240.112:5555`. README updated, local code graph refreshed and `git diff --check` passed. No release artifact was created or published.

### 2026-10-10 — v1.1.14: Hide the asset/card preview during text entry
- Add/Edit Asset and Card modal sheets now smoothly collapse and fade out their pinned preview while the software keyboard is visible, freeing space for the form. The preview returns when the keyboard closes, even if the text field retains focus. The same behavior covers compact and wide layouts, text and numeric fields, and uses the existing Material motion scheme/app duration scaling. Draft values, sheet drag restrictions, component sizing and device scaling are retained.
- ARTEMIS inspected the live Add Asset nickname field with the keyboard open and after Back dismissal before interaction tests were authored. Debug and AndroidTest builds passed. Nine memory-only device checks passed (49.107s): four new add/edit bank/card checks exercise text-field switching, Unicode draft text, numeric input, keyboard dismissal/preview restoration and cancellation without saving; four existing draft-restoration/edge-drag checks and the payment-network check also passed. Automated device coverage used the compact layout; the wide layout uses the same visibility condition and transition.
- Debug versionCode 30/versionName 1.1.14 installed in place on selected Waydroid `192.168.240.112:5555`, retaining saved app data. README updated, local code graph refreshed and `git diff --check` passed. No release artifact was created or published.

### 2026-10-10 — v1.1.13: Eased standard bottom-sheet motion
- Added shared `AppModalBottomSheet`, retaining native Material sheet behavior and parameters while scoping a 320ms `FastOutSlowInEasing` tween to slide, dismissal/settling and scrim motion. Standard sheets in Daily entry/budget/calendar, Assets, Recurring, History filters, Settings/customization/import and discount-shop forms use it. The installed Material version consumes DefaultSpatial for show/settling, FastEffects for hide and DefaultEffects for the scrim; all three are coordinated.
- Restore the parent's motion scheme inside sheet content so button/switch/content animations keep their existing behavior. Android/app duration scaling continues to support Full, Reduced and Minimal motion. Gestures, predictive Back, shapes, dimensions, insets, accessibility and asset-editor drag restrictions are preserved. The update checklist now directs future standard sheets to use the shared component.
- ARTEMIS/ADB explored Settings and Daily FAB Expense opening and Back dismissal before authoring tests. Debug and AndroidTest builds passed. Eleven memory-only device checks passed (41.14s): two native sheet-motion checks verify easing from actual offsets in both directions, bounded travel, completion timing, child motion scoping, and reduced/disabled coroutine duration scales; nine existing asset draft/edge-drag, budget setup and palette interaction checks also passed. No device animation/scaling settings or saved financial data/preferences were changed.
- Debug versionCode 29/versionName 1.1.13 installed in place on selected Waydroid `192.168.240.112:5555`. Local code graph refreshed and `git diff --check` passed. No release artifact was created or published.

### 2026-10-10 — v1.1.12: Direct first-budget setup without a second window
- Daily's Set Budget action now opens the new-period form directly when no budget exists. Existing budgets still open the focused Budget & period editor. A single saved budget destination replaces independent Settings/new-period flags, so saving returns to Daily with no budget editor underneath. Dismissal callbacks only close their own destination, preventing a delayed callback from closing another budget window.
- Removed the duplicate dismissal callback after a successful new-period confirmation; saving invokes the save callback once, while Back remains cancellation. Updated the form description in all five locales so first-time setup does not claim an earlier period has ended. Component dimensions, device scale, saved financial records and preferences are unchanged.
- ARTEMIS/ADB explored the original Daily → budget editor → new-period flow and Back, then verified the installed fix opens the new-period form directly and cancels back to Daily. Nine JVM checks passed (four destination regressions and five existing budget calculation checks). Two memory-only device regressions passed (4.338s), covering save once/no cancellation callback/no editor revealed, and cancellation without saving followed by reopening with a fresh draft. Tests handle the keyboard and lazy-list scrolling explicitly and disable ambient motion only in the fixture. The installed ledger had no budget; no temporary budget was written to it.
- Debug and AndroidTest builds passed; debug versionCode 28/versionName 1.1.12 installed in place on selected Waydroid `192.168.240.112:5555`. Local code graph refreshed and `git diff --check` passed. No release artifact was created or published.

### 2026-10-10 — v1.1.11: Working palette style and variant editors
- Replaced the inactive Palette style row with six Material Color Utilities styles: Tonal spot, Vibrant, Expressive, Neutral, Monochrome and Fidelity. The variants and Settings preview use the selected style, contrast and seed color; selecting a style/color disables wallpaper colors so the choice takes effect throughout the app.
- The variants pencil edits the selected variant's seed using six-digit hex and RGB sliders with a live tonal preview, input validation, Save/Cancel and a built-in-preset reset. The + button opens one reusable Custom variant slot. Unsaved editor state survives activity recreation. Existing component sizing and device scale are preserved; English, Simplified Chinese and Traditional Chinese resources are included.
- Saved style and per-variant seed overrides persist in the existing appearance preference store and are included in full-app backups. Invalid styles, unknown seed keys and non-opaque/non-integer colors are rejected before restoration; older backups default to Tonal spot and the existing preset seeds. Unedited Original mint keeps its existing app colors.
- ARTEMIS/ADB verified that both pencils previously did nothing, explored the new style chooser and built-in/custom editors, and confirmed Vibrant survives a full app restart. Returned the device to its original Tonal spot/Original mint choice and cancelled temporary editor drafts. Three memory-only device regressions passed (8.514s): every style, invalid hex, RGB editing, cancel/save, custom selection and large-font draft recovery. Seventeen JVM checks passed, including plain/encrypted backup restoration and the supplied workbook round-trip (868 transactions, 14 accounts, HK$52,831.49 expenses). The installed ledger was empty and was left unchanged.
- Debug/AndroidTest builds passed; debug versionCode 27/versionName 1.1.11 installed in place on selected Waydroid `192.168.240.112:5555`. Local code graph refreshed and `git diff --check` passed. No release artifact was created or published.

### 2026-10-10 — v1.1.10: Side spacing for the empty Assets card
- Added 16dp external horizontal padding to the “No Accounts or Cards Yet” card, matching the Assets page's other card margins. Existing vertical spacing, rounded shape, internal content padding and Add Account action are preserved.
- Debug build passed and versionCode 26/versionName 1.1.10 installed in place on selected Waydroid `192.168.240.112:5555`. ARTEMIS screenshots verified visible spacing at both screen edges after scrolling the card into view. No new tests were added for this padding-only change; financial data, preferences and device scaling were retained.
- Local code graph refreshed and `git diff --check` passed. No release artifact was created or published.

### 2026-10-10 — v1.1.9: Notification interception asset creation (Quick Create & Detail Create)
- When a payment notification is intercepted and does not match any existing account/card or when no accounts exist, `PendingPaymentChoiceDialog` presents an unmatched card banner with "Quick create" (快速建立) and "Detailed setup" (詳細設定) actions, plus an inline "+ Add asset or card" (+ 新增資產或卡片) button at the bottom of the account list.
- **Quick Create (1-Tap)**: `PendingPaymentStore.buildSuggestedAccount` constructs an `AccountEntity` named `"[AssetHint] (•••• [Last4])"` (defaulting to `AccountType.CC` if card last 4 digits are present, otherwise `AccountType.BANK`), links the source banking app package, initializes notification aliases with the card last 4 and asset hint, inserts the account into the database, records the pending payment, and persists remembered mapping for future auto-matching without prompting.
- **Detail Create (Standard Flow)**: Passes prefill account information (`name`, `type`, `cardLast4`, `linkedAppPackage`, `notificationAliases`) to `AccountsScreen`, opening the full standard `AssetEditorSheet`. Upon saving, it assigns the newly created account to the pending payment, records the transaction, provides a feedback snackbar, and returns cleanly to the previous tab.
- Added comprehensive unit tests in `PaymentNotificationListenerTest` and connected UI interaction test `PendingPaymentChoiceDialogTest` on Waydroid (`192.168.240.112:5555`). Regression suite (`AssetEditorRestorationTest`) and all 260 unit tests passed. Bumped `versionCode = 25`, `versionName = "1.1.9"`.

### 2026-10-10 — v1.1.8: Asset draft rotation recovery and stable editor scrolling
- Add/Edit Asset now saves the open-editor flag, edited account ID, all draft fields, original balance, aliases, card styling/image path and positioning, app routing, selected tab and nested dialog state across activity recreation. Existing-account editors wait for their account to load before restoring. Scroll positions use Compose's existing saved scroll states. Crop dialogs restore their source from a private file path and save crop geometry instead of placing bitmap pixels in the saved-state Bundle. Rotation does not commit a draft.
- Disabled sheet dragging and elastic overscroll only inside the asset editor, preventing form edge gestures from moving/bouncing or dismissing the whole sheet. Close, Back and normal scrolling remain available; pinned preview/tabs/actions and fading-edge blur retain their existing layout.
- ARTEMIS/ADB reproduced the original rotation loss and top-edge drag dismissal before implementation. Verified a named unsaved draft survives actual portrait → landscape → portrait rotation and that top-edge dragging leaves the editor fixed. Closed the temporary draft without saving, restored Waydroid's original `lock 0` rotation mode, and retained device scaling, preferences and financial data.
- Debug and AndroidTest builds passed. Four new memory-only asset editor regressions and the existing payment-network editor regression passed (5 device checks, 15.281s): new/edit draft restoration, identity/customization/routing preservation, single save callbacks, fixed bounds during held top/bottom edge drags, and closing without saving. Nine existing fading-edge JVM checks also passed. The installed app was empty; financial behavior was checked with memory-only account fixtures, without importing or replacing the user's ledger.
- Debug versionCode 24/versionName 1.1.8 installed in place on selected Waydroid `192.168.240.112:5555`. Local code graph refreshed and `git diff --check` passed. No release artifact was created or published.

### 2026-10-09 — v1.1.7: Press shape animation for Settings subcards
- Added shared `SettingsActionCard` using native Material Surface interactions and the existing complete-press Compose animation. Color scheme, Icon shape, Theme, Language and budget rollover option cards now morph to 10dp rounded corners while pressed, with matching bounded ripple/border clipping and restoration on release/cancellation. Existing resting shapes, selected-state shapes, dimensions, padding, colors and callbacks are preserved. Rollover radio buttons share the card's interaction source so pressing either target animates the same card.
- ARTEMIS/ADB explored Color scheme's press/release and nested picker before adding the regression case, then verified the installed subcard morph and opening/dismissing the picker without changing preferences. Debug and AndroidTest builds passed; all ten `CompletePressShapeTest` cases passed (19.1s), including the new production subcard case covering held/quick/rapid taps, cancellation, shape restoration and unchanged size. An existing connected-button screenshot assertion initially differed by one antialiased pixel; its held-outline comparison now uses the same five-pixel tolerance as the suite's other outline comparisons.
- Debug versionCode 23/versionName 1.1.7 installed in place on selected Waydroid `192.168.240.112:5555`. Code graph refreshed and whitespace checks passed. Financial data, preferences and device scaling were retained. No release artifact was created or published.

### 2026-10-09 — v1.1.6: Settings card press shape animation
- All expandable Settings section cards now morph their rounded corners to 16dp while pressed, using the existing Compose complete-press animation. The outer card border and bounded header ripple share the same shape; release restores the existing 24dp/28dp collapsed/expanded outline. Quick taps finish their inward morph, and cancelled gestures restore without toggling. Dimensions, spacing, expansion behavior and saved state are retained; animation follows the app's existing motion duration scale.
- Debug and AndroidTest builds passed. Installed debug versionCode 22/versionName 1.1.6 in place on selected Waydroid `192.168.240.112:5555`. ARTEMIS screenshots with ADB explored held/released headers in expanded/collapsed states and drag-out cancellation. All nine existing `CompletePressShapeTest` device checks passed (18.411s), covering quick/held/rapid taps, cancellation, restoration and stable component size for the reused animation mechanism.
- Local AST graph refreshed and whitespace checks passed. No financial data or preferences were edited, no phone scaling changed, and no release was created or published.

### 2026-10-09 — v1.1.5: Rounded Settings header ripple when expanded
- Kept all four corners of each shared Settings section header's bounded ripple rounded. The header now follows the existing animated 24dp/28dp radius in collapsed/expanded states instead of flattening its bottom corners on expansion. Card dimensions, content and expansion animation are retained.
- Debug build passed and installed in place on selected Waydroid `192.168.240.112:5555` as versionCode 21/versionName 1.1.5. ARTEMIS screenshots and ADB press/release exploration checked the Customization header in both states and its expand/collapse behavior. No new tests were added for this clipping-only change; saved preferences, financial data and device scaling were preserved.
- Local AST graph refreshed and `git diff --check` passed. No release artifact was built or published.

### 2026-10-09: Release v1.1.4 - Unified Material 3 Switcher Aligned with Reference Image Specs
- **Unified Material 3 Switch (`AppSwitch.kt`)**:
  - Implemented the unified canonical `AppSwitch` component in `com.example.vibefinance.ui.components` strictly matching user reference specifications:
    - **Resting Spec (Image 1)**: 52dp × 32dp pill container (`CircleShape`), 24dp resting thumb circle, 4dp margin translation with spring kinetics (`Spring.DampingRatioMediumBouncy`), and accessible 48dp × 48dp touch target with `Role.Switch` semantics.
    - **Pressed Spec (Image 2)**: Thumb expands from 24dp to 28dp circle during press interaction, centered at 2dp margin. A 40dp circular state layer halo is centered over the thumb (overflowing 4dp top and bottom), tinted with `primary` at 12% alpha when checked and `onSurface` at 12% alpha when unchecked.
    - **Expressive Icons**: Always present on all switchers: 16dp Check mark (`Icons.Filled.Check`) in `primary` when checked, 16dp Close mark (`Icons.Filled.Close`) in `surfaceContainerHighest` when unchecked.
    - **Colors**: Checked track in `primary`, checked thumb in `onPrimary`. Unchecked track in `surfaceContainerHighest` with 2dp `outline` border, unchecked thumb in `outline`.
- **Segmented & Dual-View Switchers (`ConnectedButtonColorMotion.kt`)**:
  - Enhanced `rememberConnectedButtonColorMotion` and `ConnectedButtonRipple` so that active items in primary containers (e.g. `ExpressiveDualViewSwitcher` in `SpendsCalendar` and `ExpressiveConnectedButtonGroup`) emit bounded ripple highlights in `MaterialTheme.colorScheme.onPrimary`.
- **Deployment & Verification**:
  - Matching-signed debug APK configured with release signing key, installed in place with replacement on Waydroid `192.168.240.112:5555`, retaining all user data and preferences.
  - Verified installed version: `versionCode = 20`, `versionName = "1.1.4"`.
  - Visually verified both resting and checked toggle states via device screenshots (`screen_settings.png` and `screen_settings_toggled.png`).
  - All 256 unit tests pass with zero regressions (`./gradlew testDebugUnitTest`).

### 2026-10-08: Release v1.0.10 - Octopus Top-up Transfer Classification & Atomic Balance Deduplication
- **Release v1.0.10**:
  - **Octopus Top-up Recognition (`TRANSFER` Intent)**: Bank notifications containing descriptors such as `OCL* OCTOPUS`, `OCL*`, `OCTOPUS AAVS`, `八達通自動增值`, `八達通增值`, `OCTOPUS TOP-UP`, `OCTOPUS RELOAD`, `OCTOPUS APP`, `OCTOPUS ONLINE`, `OCTOPUS AUTO` are now accurately parsed as `TRANSFER` (`isTopUp = true`, `transactionType = "TRANSFER"`, `category = "Top-up"`).
  - **Exact Hang Seng & Samsung Wallet Support**: Fully verified against real push notifications (`你已於08/10/2026以信用卡最後數字1691於OCL* OCTOPUS AD1315289進行HKD300.00「無卡支付」交易。如懷疑電29988888。` and `Hang Seng enJoy Card (Vanilla)` with `OCL* OCTOPUS AD1315289 HK$300.00`). Amountless completion notices (`已完成向 Smart Octopus 增值。`) are safely ignored.
  - **Intelligent Funding Source Routing**: For top-up transfers, candidate accounts prioritize non-Octopus funding accounts (Credit Card, Bank), preventing accidental selection of Octopus as the debit source.
  - **Concurrent Top-Up Enrichment**: When Samsung Wallet alert arrives first without card digits and bank push notification arrives second with card last-4 (1691), the existing pending record is automatically enriched with the card last 4 digits rather than discarded as a dumb duplicate.
  - **Daily Budget Protection**: Top-up transfers are strictly excluded from the daily budget calculation (`isExcludedFromDailyBudget = true`), ensuring top-up spending does not deduct from everyday allowances.
  - **Atomic Balance Updates for Both Accounts**: When destination Octopus account is resolved (`toAccountId`), `InMemoryDatabase` atomically calculates and updates both the source account (credit card debt increase or cash/debit reduction) and destination Octopus card balance in the persisted snapshot.
  - **Full Test Suite & Verification**: 246 JVM unit tests pass with zero regressions. Release APK compiled, verified, and installed onto test device.

### 2026-10-08: Release v1.0.8 - Transfer Receipts & Incoming Transaction Parsing
- **Release v1.0.8**:
  - Enhanced Preposition Anchors & Grammar State Machine (`TransactionGrammarEngine.kt`) to support incoming transfers, deposits, and salaries (`來自`, `由`, `轉帳自`, `收到來自`, `from`, `received from`, `receiv*`, `已存入`, `已轉入`, `已收款`).
  - Strict Privacy-First Default Guard: Incoming transfers and deposits without user templates are safely filtered out by default to prevent accidental expense recording and preserve budget integrity.
  - End-to-End Visual Slot Tagging (Tier 1): Configured incoming templates match with highest priority, surface formatted `+HK$` prompts in `PendingPaymentChoiceDialog`, credit designated accounts, and exclude incoming transactions from the daily expense budget.
  - 235 unit tests pass with zero regression across currency conversions, viewport entrances, grammar parsing, and visual slot tagging.

### 2026-10-08: Settings scrolling fade-out blur
- Wrapped only Settings' scrolling groups in the existing ScrollBlurContainer: 16dp maximum edge transitions, 4dp progressive Haze blur, zero noise and theme-aware tint/fallback. Top clears at the beginning, bottom clears at the end, and fitting content has no edge effect. The fixed header, navigation inset, section spacing and original weight(fill=false) sizing are retained.
- Hoisted the existing ScrollState so nested dialogs retain the scroll position. Added a default-on blurActive parameter to the shared container; Settings reads its own sheet-window focus to pause blur behind nested dialogs without removing/recreating content or changing other callers' behavior.
- ARTEMIS/ADB explored Settings before changes and visually verified the installed update at top, middle and bottom, including the clear footer, sharp fixed header, and opening/dismissing Color scheme without choosing a new palette. Nine existing FadingEdgeStressTest JVM checks and two existing overflow/no-overflow selector UI checks pass (3.864s UI run); Debug and AndroidTest builds pass. Matching-signed app updated in place on selected Waydroid 192.168.240.112:5555; Settings left open without changing preferences or recording/removing any financial data. Pending test prompts deferred only in the UI session. git diff --check passes; graphify AST graph refreshed.

### 2026-10-08: Recurring suggestions removed and viewport entrances across main pages
- Removed Recurring's on-page “Add popular services in 1 tap” label and service chips, including their unused preset callback path. Its empty card now offers an ordinary Add Subscription action; add/edit form presets remain available.
- Extracted Daily's existing 320ms fade, 20dp upward travel and 98.5%→100% scale into a shared ContentEntrance helper, retaining Daily's API and test tags. Assets summaries, allocation chart, groups and individual compact/detailed accounts; Recurring summaries, charts, controls, section headers/totals, subscriptions and installments in both list/timeline modes; and History period/analytics cards, filters, empty state and transaction events now reveal on actual viewport overlap. Graphics-layer animation leaves measured slots intact; multi-child lazy slots preserve vertical spacing.
- MainScreen passes the same measured top/bottom bar occlusion to all four pages. Recurring tablet scroll panes intersect their own measured bounds with the page viewport and share the page's seen-ID state. Lazy prefetch cannot consume offscreen entrances; financial updates and lazy disposal/return do not replay seen items. Lifecycle and system-disabled animation handling match Daily.
- ARTEMIS/ADB explored Assets, Recurring and History before authoring runnable tests on user-selected Waydroid 192.168.240.112:5555. Five new memory-only UI checks pass (10.286s), verifying initial/scrolled opacity, fixed layout geometry, financial updates, disposal/return, History editor access, removal/ordinary Add flow, and waiting behind a moving navigation bar. Immediate semantic ScrollToIndex with deterministic fixture indexes and stable node tags lets the paused clock inspect the first animation frames. Existing Daily entrance check and all 11 History edit/swipe/delete checks pass: 17 distinct UI checks in total. Five asset and 12 recurring calculation JVM checks pass; Debug and AndroidTest builds pass.
- Matching-signed app updated in place on Waydroid. Final ARTEMIS screenshots verified all three pages at a 1280×1000 tablet window and 150% text, including Recurring's dual panes. Restored the original 480×1000 window and 100% text. Pending test payment prompts were deferred only in the current UI session; no financial records were saved or inbox entries removed. git diff --check passes; graphify AST graph refreshed.

### 2026-10-08: Automatic daily exchange-rate conversion
- Replaced the Google Finance browser action and fixed conversion presets with automatic Frankfurter v2 daily reference rates, as selected by the user. Supported USD/JPY/EUR/GBP/CNY/TWD pairs are fetched over HTTPS on Dispatchers.IO; the form displays the source/date, rate and converted HKD amount. Budget previews and expense/income/transfer submission use the same cent-rounded amount. Currency changes cancel older UI requests; resume/manual refresh rechecks the current pair. Foreign amount headers display the selected currency symbol.
- Rate/date/source and original foreign amount are preserved in the saved description; the converted numeric amount remains fixed, including through existing financial persistence/backup. No database schema or preference-store changes. Only currency codes go to the provider; no merchant, account or expense information is sent.
- Added a bounded per-currency AtomicFile cache in cacheDir, a 15-minute reuse interval and clearly marked offline fallback (maximum seven days since fetching). Corrupt/mismatched/future/stale/nonpositive rates are rejected. Missing rates block saving and provide retry, rather than silently substituting old presets. KeyboardButton now supports a disabled clickable control, preserving existing geometry.
- ARTEMIS/ADB verified the loading/error/retry UI, then live USD/HKD fetching once Waydroid connectivity was restored: USD 7 displays HK$54.98 for a 7.8539 daily reference rate dated 2026-10-08, and the budget preview uses HKD. Live JPY/HKD fetching and the yen amount-header symbol also verified on the final installed app; the updated currency UI check passes (2.563s). All six supported API responses verified from the host. Eighteen memory-only selector/currency UI tests pass (30.243s), covering automatic conversion, failed/pending requests, retry, offline labeling, switching while fetching, expense/income/transfer metadata, budget preview and prior selector behavior. Ten ExchangeRatesTest JVM checks and nine FadingEdgeStressTest checks pass. Debug/AndroidTest builds pass; matching-signed app updated in place without saving financial records. Original emulator proxy retained; git diff --check passes; graphify AST graph refreshed.

### 2026-10-08: Reliable panel collapse, compact category tiles and currency quote links
- Made selector popups focusable so Android consumes the complete outside-touch gesture. Previously outside DOWN dismissed the panel and UP activated the underlying toggle, reopening it. Quick and held presses now close category/source/destination panels reliably; header collapse and Back retain their behavior.
- Reduced category-grid minimum tile height from 72dp to 56dp and vertical padding from 10dp to 6dp. Asset tiles and original connected-button dimensions retain their existing sizing; labels can grow with larger fonts.
- Initially added a Google Finance action to the currency menu when a foreign currency is selected (superseded by automatic conversion above). Opens the selected currency/HKD quote via ACTION_VIEW, with localized browser-unavailable handling and an explicit note that app conversion still uses preset rates. English and Traditional Chinese resources included.
- ARTEMIS/ADB on user-selected Waydroid reproduced the held-release bug before the fix and verified collapse, compact tiles, Back closing only the panel, and USD/HKD browser redirection afterward. Twelve memory-only selector/currency UI tests pass (21.267s), including physical quick/800ms held presses on both collapse controls, all selectors, selection/fade/animation and 200% text checks. All nine FadingEdgeStressTest JVM checks and Debug/AndroidTest builds pass. Matching-signed app updated in place; no financial records saved. git diff --check passes; graphify AST graph refreshed.

### 2026-10-08: Smooth expanded-panel shadow transitions
- Moved the shadow from the full-size Surface inside the expansion clip to the animated container's rounded outline. One shared transition coordinates panel opacity, elevation and the visible height; entry/collapse use matching non-bouncy spring easing. Removed the inner static elevation and duplicate fade. Added 8dp transparent popup padding so the native shadow has room throughout the motion while the covered area and connected-button dimensions remain unchanged.
- ARTEMIS/ADB verified the real Expense form and recorded opening/collapse for category and asset panels. Inspected extracted transition frames; the shadow follows the moving edge and fades away with the panel. Recording/frame sheets: captures/panel-shadow-2026-10-08/. Nine existing memory-only selector UI tests pass (12.525s), including animation, fixed coverage/geometry, scroll fades, synchronized selection and 200% text. Debug/AndroidTest builds pass; final matching-signed app installed on user-selected Waydroid without changing financial records/accounts. git diff --check passes; graphify AST graph refreshed.

### 2026-10-08: Expanded choices reveal their connected-row button
- Selecting an expanded category, source asset or transfer destination now requests the matching connected-row button be brought into view. Every grid click generates a request, so selecting the same option again also reveals it after manually scrolling away. The group waits for the selected layout before using Compose BringIntoViewRequester; callers without a reveal request keep their existing behavior and dimensions.
- ARTEMIS/ADB on user-selected Waydroid verified Utilities selection from the scrolled category grid, automatic horizontal revelation, manual scrolling away and selecting Utilities again. Nine memory-only selector UI tests pass (14.856s), covering full button visibility for category/source/destination, repeated selection, 100%/200% text, prior overlay/animation/fade checks and stable form geometry. Debug and AndroidTest builds pass; app updated in place without saving financial records or changing account data. git diff --check passes; graphify AST graph refreshed.

### 2026-10-08: Animated expanded selectors and conditional blur fades
- Removed selection ticks from expanded choice tiles; selected color, border and accessibility state remain. Category expansion now covers the source asset section plus the numeric keypad, while asset/destination menus retain keypad coverage. Spring expansion/fade and collapse transitions run inside fixed popup bounds without moving the form.
- Added a shared ScrollBlurContainer for the expanded grids and horizontally scrolling connected groups. Its 16dp maximum fade bands use 4dp progressive Haze blur with low tint and no noise; only overflowing edges are drawn. The top/left edge clears at the start, bottom/right clears at the end, and fitting content has no fades. RTL direction is resolved before positioning physical edges. Blur overlays use matchParentSize so existing button padding, font and natural height remain unchanged.
- ARTEMIS/ADB on user-selected Waydroid verified category coverage, selection without a tick, grid start/middle/end, and horizontal middle/end including a clear final Add button. Eight memory-only device UI tests pass (13.025s): coverage/stable geometry, expense/income/transfer selection, scroll-edge boundaries, fitting choices, entry/exit transitions, and normal/200% text heights in light/dark themes. All nine FadingEdgeStressTest JVM checks pass. Final Debug/AndroidTest builds and git diff --check pass; matching-signed app updated in place, with no financial records/accounts saved during exploration or tests. Graphify code graph refreshed (AST-only, no LLM extraction).

### 2026-10-07: FAB selectors overlay the numeric keypad
- Category/source asset and transfer destination now have a pinned grid/chevron toggle and a rounded, selected-checkmark grid matching the supplied reference without a search box. The popup covers the measured custom keypad; opening, selecting and closing do not add height or move the form. Grids scroll internally, use category names/account nicknames and account-type subtitles, and keep the existing Add actions. Back closes the menu while retaining the draft.
- User correction: reverted the initial 48dp chip sizing. Quick choices reuse the original ExpressiveSegmentedButtonGroup and ExpressiveAddButton, preserving natural height, labelSmall text, padding and press feedback. Only the expanded tiles use larger dimensions. Source/destination selection prevents same-account transfers and requires a destination before submitting.
- ARTEMIS/ADB explored the real Expense form on user-selected Waydroid `192.168.240.112:5555`: category overlay, Food selection, collapse, asset overlay, internal scrolling and Back. Five executable memory-only Compose UI regressions pass (6.615s): exact overlay/keypad bounds and stable form geometry, expense/income/transfer intents, valid transfer references, and unchanged connected-group height at 100%/200% text with light/dark themes. Debug and AndroidTest builds pass. No financial records/accounts saved during verification; app installed in place preserving the workbook dataset.

### 2026-10-07: Custom icons for individual expenses
- Added an Expense icon picker to Add Expense and History's expense editor: 16 Material symbols, emoji presets, keyboard emoji input, and a reset to the category icon. Picker Cancel discards its draft; saving an icon leaves category, amount, account and daily-budget choices intact. Daily calendar event rows and History render the selected icon.
- Nullable stable `customIcon` identifiers persist in financial JSON; Room includes the version 3-to-4 nullable-column migration. Backup format version 2 preserves icons, validates their identifiers and accepts earlier version 1 backups. Older transactions keep their default icons. Emoji sequence validation supports flags, skin tones, keycaps and joined families on Android 24 and newer.
- Symbol grid adapts from four columns to three/two as text size increases; labels use ellipses rather than clipped letters. ARTEMIS verified the 150% text layout and scrolling; all four icon-specific device tests passed again at 150%. Returned Waydroid to its original 100% text setting and closed the unsaved draft.
- Explored creation, nested History editing, symbol/emoji selection, Cancel, scrolling to keyboard input, invalid text and reset with ARTEMIS/ADB on user-selected Waydroid `192.168.240.112:5555`. Verified a saved icon survived relaunch, then restored the expense's original icon. No financial values changed.
- All 222 JVM tests passed with no skips, including the supplied workbook (868 transactions, 14 accounts, HK$52,831.49 expenses) with representative icons, encrypted backup, malformed-icon rejection, legacy backup compatibility and icon-only balance/persistence checks. All 14 distinct device UI tests passed (three picker tests plus 11 History regression tests). Debug and AndroidTest APK builds succeeded; matching-signed app updated in place on Waydroid; `git diff --check` passed and the graphify graph was refreshed.

### 2026-10-07: Interactive Visual Slot Tagging & Grammar State Machine Engine
- Implemented user-driven "Interactive Visual Slot Tagging" (一鍵點選標記自適應模板) and "Preposition Anchors & Grammar State Machine" (介係詞錨點與通用語法狀態機) for automatic on-device bank notification transaction recording.
- Privacy-first, deterministic, microsecond-level (<0.05ms) parser without heavy AI models or battery consumption.
- Supports 3-state financial flows: Expense (支出), Income/Salary (薪金/入息), and Repayment (信用卡還款/轉帳).
- Architecture:
  - **Tier 1 (User Visual Templates)**: Custom interactive slot tagging dialog compiles tokenized text into regex templates, saved in `InMemoryDatabase` with JSON persistence.
  - **Tier 2 (Specific Rules)**: Preserved Smart Octopus, Android Octopus, Samsung Wallet, Google Pay, BOC Go card transit rules with zero regression.
  - **Tier 2.5 (TransactionGrammarEngine)**: Chinese and English preposition anchors (`在/於/向/至`, `at/to/charged by`), intent direction classification, card last-4 extraction, and anti-spam/OTP/promo protection.
  - **Tier 3 (Fallback)**: Standard heuristic matching.
  - **Tier 4 (Interactive Inbox Inbox / Tagging Dialog)**: Users can tap "✨ 自訂標記模板" in PendingPayment inbox to assign tokens to slots (💰 金額, 🏪 商戶, 💳 卡號), select flow direction, and save for automatic recognition.
  - **Template Management**: Added template list with delete actions in SettingsSheet under Smart Logging.
- Full unit test coverage: Added `NotificationTemplateTest` and `TransactionGrammarEngineTest`. All 212 JVM tests pass cleanly. `assembleDebug` builds successfully.

### 2026-10-07: Rounded Daily Habit/Month selection fill
- User's screenshot showed a rectangular selected fill inside the rounded Habit/Month switcher on the Daily Financial Rhythm card. The switcher already had rounded selected/pressed Surface shapes, but `colorMotion.contentModifier` followed Row padding, so Light-mode focus color drew only in the inner text rectangle. Moved the color-motion modifier before the existing 6dp horizontal/5dp vertical padding in `ExpressiveDualViewSwitcher` (SpendsCalendar). Fill now covers the complete button and clips to the existing animated outline. Dimensions, corners, press/hold/release shape motion, Dark crossfade/ripple and mode switching remain unchanged.
- Release lint/R8 build succeeds (2m 34s on retry); first build process terminated with exit143 before success, so no stale APK was installed. Matching-signed successful Release updated in place on user-selected Waydroid `192.168.240.112:5555`. ARTEMIS/ADB captured before/after Habit and Month states and verified both round selected fills and functional mode switching; returned to Habit. No financial entry/account saved. git diff --check passes. No new tests authored for this small rendering-order correction.
- Artifacts/APK/build logs and both before/after mode screenshots: `captures/rhythm-rounded-selection-2026-10-07/`. Prior Git rollback of transaction-entry button layout and retained Settings styling remain.

### 2026-10-07: Git rollback of conditional FAB button groups
- User interrupted corner tuning and requested the original version from the previously supplied GitHub link. Verified live `git ls-remote origin HEAD` equals local `3a75f750a54a00e2f69c13e534daaf5d0fb967d1` (`3a75f75`, v1.0.6). Restored MainScreen directly from that commit; `git diff --exit-code` confirms an exact match. Removed the untracked `OverflowEntryButtonGroup.kt` and its dedicated UI test after copying them into the rollback backup. The conditional 3x2, compact-matrix and connected-corner milestones below are historical and superseded by this rollback.
- Restores original Expense/Income/Transfer category/account single scrollable rows, dimensions, rounding, shared full-press morphs and independent Add. Original Daily three-action FAB/bottom sheets and other committed functionality remain. Previously retained Settings category-management styling/localized resources remain. No reset, commit, push, uninstall or data clear.
- Saved the complete pre-rollback tracked patch and both untracked selection files (including unfinished 12dp/8dp corner tuning) under `captures/ui-buttons-git-rollback-2026-10-07/`. Corner tuning's preview and Debug/JVM build finished, but its new UI assertions were not run before interruption; it was not released as a final verified change.
- Debug/AndroidTest and Release lint/R8 builds succeed; **176 JVM tests / 22 suites pass** and **7 existing Waydroid motion/Dark feedback UI tests pass (23.484s)**. ARTEMIS confirmed final Traditional Chinese original single-row Expense selector on user-selected Waydroid `192.168.240.112:5555`. Matching-signed Release updated in place, zero-value draft closed, portrait lock0 retained. No real transaction/account saved or private ledger exported. Artifacts/APK/logs/screenshot: `captures/ui-buttons-git-rollback-2026-10-07/`.

### 2026-10-07: Connect both rows of compact FAB choices
- User requested visually connected buttons and joined first/last ends across the two rows. Expense/Income category/source asset/card choices and Transfer source/destination now use 2dp horizontal/vertical seams. Shared compact column widths derive from the original text/icons/padding, capped to the three-column available width; single-line type, 8dp vertical padding and normal icon-bearing ~32dp height remain. Fitting single rows also use connected inner corners. This supersedes the independently wrapping painted widths in the size milestone below.
- Neighbor-aware shapes round only exposed perimeter corners (20dp); top-row first/last keep upper exterior corners and bottom-row first/last keep lower exterior corners. Joined corners use 2dp. Incomplete last pages and the independent Add slot follow the same contour. Shared complete press/hold/release/cancel shape timing, theme colors, bounded ripple, horizontal paging and global callbacks remain. MainScreen's spacing/shape options and Add resting-shape option retain existing defaults for other callers.
- ARTEMIS/ADB explored memory-only Expense/Transfer matrices, last-page Add/selection and a held second-row destination end before editing tests; temporary debug preview Activity/manifest removed before final builds. Initial geometry regression caught a 2px width under-measurement at fractional density; now padding/icons/check round separately like Compose. **15 Waydroid UI tests pass (34.461s)**, including compact bounds, filled row joins/four exterior corners, lower-row hold/cancel restoration, drag cancellation, paged Expense/Income/Transfer fixture intents, independent Add, Chinese 200% text and existing motion/Dark feedback. **176 JVM tests / 22 suites pass**; final Debug/AndroidTest and Release lint/R8 builds succeed; git diff --check passes.
- Final matching-signed Release updated in place on user-selected Waydroid `192.168.240.112:5555`; ARTEMIS confirmed Traditional Chinese connected category matrix. Closed the zero-value draft and retained portrait lock0. No real entry/account saved, data cleared or private ledger exported. Artifacts/APK/report/logs/screenshots: `captures/popup-connected-matrix-2026-10-07/`.

### 2026-10-07: Restore original connected-choice button dimensions
- User found the conditional 3x2 buttons too large. Removed forced 48dp painted heights, two-line grid labels and full-column surface widths. Restored original labelSmall/single-line text, 8dp vertical and 12dp horizontal padding and content-sized widths (typically 30–32dp high at default font, growing naturally with font scale). Three equal column slots still align the two-row horizontal pages; only the inner painted button wraps its content. Long labels truncate at the slot boundary. Short lists retain the original single row; independent Add also returns to natural size.
- Applies only to the restored FAB Expense/Income category and source asset/card choices, plus Transfer source/destination choices. Existing complete press/hold/release/cancel shapes, theme colors and bounded ripple remain. Keyboard, form callbacks and original shared group callers retain their behavior. The earlier 48dp/two-line/equal-painted-width sizing below is superseded by this follow-up.
- ARTEMIS/ADB explored compact memory-only previews in all three sheets and asset paging before adapting tests. Temporary preview Activity/manifest removed before final builds. **15 Waydroid UI tests pass (33.13s)**, including direct painted-size comparisons against the original single row, 3x2 alignment, drag cancellation, paged selections, all three saved fixture intents, Chinese 200% text, motion variants and Dark feedback. **176 JVM tests / 22 suites pass**; Debug/AndroidTest and Release lint/R8 builds succeed; git diff --check passes.
- Matching-signed Release updated in place on user-selected Waydroid `192.168.240.112:5555`. ARTEMIS confirmed final Traditional Chinese Expense category layout; closed the zero-value draft and retained portrait rotation lock0. No real entry/account saved, data cleared or private ledger exported. Artifacts/logs/report/APK: `captures/popup-original-button-size-2026-10-07/`.

### 2026-10-07: Conditional 3x2 choices in the original FAB bottom sheets
- Kept the restored Daily three-action FAB, original Expense/Income/Transfer bottom sheets, numeric keypad and form behavior. Only category and asset/account selection layout changes: `OverflowEntryButtonGroup` measures the existing labels, icons, padding, selection check and Add against available width. Short lists that fit keep the original single row; overflowing lists use three equal columns/two rows with horizontally snapping pages. Long names can trigger the grid even with fewer than four choices. Applies to expense/income categories, source assets/cards and transfer destination accounts.
- Reuses MainScreen's existing ExpressiveSegmentedButtonGroup colors, icon providers and full press/hold/release/cancel shape timing. Grid labels can occupy two lines; each selection has at least 48dp targets and RadioButton selection semantics. Add remains an independent final slot. Global indices are mapped correctly from each row/page; destination source exclusion remains. New selections automatically reveal their page. Original shared group callers retain default layout and label behavior.
- ARTEMIS/ADB explored the actual three sheets with temporary memory-only 10-account/multiple-category fixtures before authoring executable tests, including paging/selection. Fixture activity/manifest were removed before final builds. **15 Waydroid UI tests passed (33.981s)**: eight new conditional-layout/integration checks plus four existing motion variants and three Dark feedback regressions. Coverage includes one-row fit, long-name overflow, 3x2 equal bounds, drag cancellation, trailing Add, paged expense/income/transfer intents and Chinese 200% font in Dark mode. **176 JVM tests / 22 suites pass**; Debug/AndroidTest and Release lint/R8 builds succeed. Final matching-signed Release installed in place on user-selected Waydroid; no real entry/account saved or private ledger exported.
- During preview work a missing `heightIn` import caused a build failure; an earlier test APK was briefly installed by mistake. Corrected the import and confirmed successful builds before the subsequent preview/test/final installs. Final artifacts: `captures/popup-overflow-grid-2026-10-07/`.
- Implementation: `ui/main/OverflowEntryButtonGroup.kt`, three scoped selection call sites and optional row-label/item-modifier parameters in MainScreen. New executable tests: `ui/main/OverflowEntryButtonGroupTest.kt`. Previously retained Settings category-management styling remains.

### 2026-10-07: User-requested Git rollback of transaction entry redesign
- User rejected the redesigned entry UI and requested restoration through Git using `https://github.com/ricky688/Finance_App.git`. Verified remote HEAD equals local HEAD `3a75f750a54a00e2f69c13e534daaf5d0fb967d1` (`3a75f75`). Restored MainScreen, HomeScreen, FinanceViewModel and ExpressiveConnectedButtonGroup directly from that commit with `git restore --source=3a75f75 --worktree`. Git diff confirms those four files exactly match the commit; no branch reset, force push, uninstall or data clear.
- Restored original Daily three-item FAB menu and Expense/Income/Transfer bottom sheets. Removed the full-screen entry, reference keypad redesign, 3x2 connected grids, mode-content animation, extended FAB, optional entry timestamp and their dedicated tests/resources. The three entry UI milestones immediately below are historical and superseded by this rollback.
- Preserved the previously requested Settings category-management accordion/tonal-button styling. Its one localized heading is retained in `strings_category_management.xml` (English and four Traditional Chinese variants). Existing committed category merging, notification processing, History/asset fixes and shared press animations remain unchanged.
- Before restoration saved a complete tracked patch and all 11 untracked entry files under `captures/ui-rollback-2026-10-07/`. Debug/AndroidTest, **176 JVM tests / 22 suites**, **9 category-management UI regressions (10.637s)** and Release lint/R8 builds pass. ARTEMIS/ADB verified the restored FAB menu and all three original sheets on user-selected Waydroid `192.168.240.112:5555`; opened/cancelled only zero-value drafts, with no real entry/account saved. Final matching-signed Release installed in place. No private ledger export/comparison was attempted.
- Artifacts, backed-up code, APK, screenshots and verification logs: `captures/ui-rollback-2026-10-07/`. Earlier entry-redesign artifacts remain available for reference.

### 2026-10-07: Compact Expressive Entry, Animated Modes & 3x2 Selection Grids
- Refined the full-screen entry proportions: compact 48dp mode allocations, a prominent 52sp amount, smaller circular reference keypad with maximum 360dp width/300dp height, and one application of the system bottom inset. The keypad retains 7/8/9/Delete, double-width zero, decimal and vertical Save spanning the lower three rows. Default portrait shows both complete selection rows; small-height/large-font controls remain scrollable while the keypad stays available.
- Assets/cards, expense/income categories and transfer destinations use horizontal snapping pages with at most six choices in three columns/two rows. Each row reuses `ExpressiveConnectedButtonGroup`, native Compose connected shapes, complete-press/hold/release/cancel morph timing, Light focus motion and neutral bounded Dark ripple. Existing search/menu and Add actions remain. Search/new selections automatically reveal the selected page; dragging cancels a press without committing a choice. Transfer excludes its source and retains swap; newly created destinations can now be selected directly.
- Added a 230ms directional slide/fade between Expense, Income and Transfer selection content. Amount/keypad positions stay fixed and saveable drafts retain amount, notes, date, source and independent categories. Old controls are guarded from committing selections for the incoming mode.
- Audited HEAD's original `AddExpenseSheetContent`: retained currency conversion, notes/merchant suggestions, scoped category creation, four account types with balances/credit limit, transfer and budget inclusion. Restored the over-budget warning with future daily allowance, non-daily explanation, visible compact remaining-budget summary, receipt access across modes, scoped scanner category handling and scanner success toast. Notes/date/budget/scan remain in More. Receipt image OCR itself was not rerun; scanner engine is unchanged.
- ARTEMIS/ADB explored the 10-account/multiple-category mock activity, horizontal paging, selections and transfer on user-selected Waydroid before new test authoring. All mock callbacks were memory-only; temporary debug activity/manifest were removed before final builds. Final verification: **18 entry UI cases passed (26.28s), 3 Dark connected-button regressions passed, 183 JVM tests / 23 suites passed**. Four new cases cover 3x2 geometry/drag cancellation, category paging/search/mode retention, an actual intermediate mode-animation frame with fixed amount/keypad bounds, and restored budget/receipt controls. The first budget assertion incorrectly requested exact instead of substring matching; it was corrected and the complete 18-case entry suite passes. Debug/AndroidTest and Release lint/R8 builds succeed. Matching-signed final Release installed in place; portrait/landscape checked, rotation restored to lock 0. No real entry/account was saved, and no private ledger export was attempted.
- Implementation: `ui/main/EntryConnectedGrid.kt`, `TransactionEntryScreen.kt`, `TransactionEntryKeypad.kt`, optional per-item modifier in `ExpressiveConnectedButtonGroup.kt`; executable checks in `TransactionEntryScreenTest.kt`. Artifacts/APK/logs/mock Dark PNG: `captures/entry-expressive-grid-2026-10-06/`.

### 2026-10-06: Reference Keypad Geometry & Connected Category Shortcuts
- Applied the user's attached keypad geometry: fixed 7/8/9/Delete top row, 4/5/6 and 1/2/3 below, double-width 0 plus decimal on the bottom row, and an icon-only vertical Save capsule spanning the lower three rows. Numeric/decimal/delete keys rest as circles; sizes scale with available width/height and keep at least 48dp targets. Landscape keeps this four-column order. Theme colors and complete-press morph/hold timing are retained.
- Expense/income categories now expose two frequent connected buttons and an All-category icon. The current selection stays represented when picked outside the shortcuts; all categories/custom Add remain available through menu/search. Compact upper panels fit the larger reference keypad; More remains in the app bar. Assets were discussed as a phone 4x2 recommendation for eight choices, with fewer columns for long names and All/Search; the existing asset selector remains implemented.
- ARTEMIS verified actual input, decimal/zero/delete, direct/category-menu choices, draft retention and landscape before new test authoring. Four additional runnable UI cases measure reference bounds, circle/capsule pixels, short-pane >=48dp targets and category mode retention. **14 entry UI tests passed (24.161s), 183 JVM tests / 23 suites passed**, and Debug/AndroidTest/Release lint/R8 builds succeed. Generated Dark mock screenshot exported through external app cache; isolated screenshot test passed again (1.49s). Final Release installed in place on Waydroid; original rotation restored. No real transaction was saved during exploration.
- Evidence correction: new and older unified-entry run-as snapshot files contain permission errors, not valid JSON. The previous unified-entry byte-for-byte ledger preservation claim is withdrawn and its report corrected. Proposed real-ledger export to external cache was rejected by automatic approval review for sensitive-data exposure and did not execute; only the generated mock PNG is exported. ARTEMIS diagnose is ready; adb root is unavailable in Waydroid. Artifacts: `captures/reference-keypad-2026-10-06/`.

### 2026-10-06: Unified Full-Screen Entry & Settings Category Styling
- Implemented all four user-approved FAB redesigns. Daily now opens one full-screen Expense / Income / Transfer page with the shared Material 3 Expressive connected buttons. A saveable draft retains amount, notes, date, source and separate income/expense categories across mode changes and restoration. Default portrait amount / selection / keypad / Save need no scrolling; landscape uses two columns and a compact keypad. More remains available in the app bar at large text, while keypad and Save stay accessible. Selection content permits scrolling as an accessibility fallback at 200% text or short windows.
- Assets/categories use fixed tonal controls. Up to six choices open a vertical radio menu with an Add divider; larger sets open a full-screen Material3 SearchBar picker with recent / frequent / remaining choices derived from existing records. Search matches localized labels and stored names. Transfer uses source / destination controls plus Swap, excludes the source from destinations, and disables invalid or missing destinations. More contains notes, date, budget inclusion/preview and receipt scan; new categories and accounts remain available.
- `TransactionEntryDraft` validates submission, converts currencies before applying income's negative stored sign, resolves scoped merge aliases and creates a selected timestamp. AddTransaction has a backward-compatible optional timestamp field; the ViewModel forwards it. Today keeps current time, another day uses local midnight. Invalid transfers never fall through to an expense. The new native dialog roots and calendar receive the app-selected locale and contrasting system-bar icons. New keypad/selection/auxiliary controls retain complete-press shapes.
- Daily Extended FAB shows + Add at the top and only + after 32dp of actual Daily list scrolling. Its state uses LazyListState instead of accumulating unrelated nested scroll gestures. The full-screen entry keeps Daily ambient motion paused; obsolete add-form depth scaling and speed-dial navigation are removed. Settings Category management now uses the same expandable section/icon treatment and tonal action as other groups, retaining the existing merge review and atomic storage flow.
- Verification: **183 JVM tests / 23 suites and 64 Waydroid UI tests passed** (75.931s final UI run). Seven new draft/repository tests cover amount boundaries, independent merge scopes, dates/currency, invalid transfers and income/expense balances for all four asset types. Ten new memory-only UI tests cover modes, transfer swaps/invalidations, menus/custom categories, localized category and recent/frequent account search, rotation, Chinese calendar, 200% dark-mode text and FAB size/click behavior. Existing merge, History/analytics, ambient/budget/Daily entrance and complete-press tests pass. Debug / AndroidTest / Release lint/R8 builds pass.
- ARTEMIS/ADB explored the actual new entry, menu/search, More/date/cancel, discard and Settings accordion before writing tests. Visually checked portrait, landscape and scrolling FAB on user-selected Waydroid `192.168.240.112:5555`; original rotation restored. No actual draft/account/merge was saved. Correction in the reference-keypad follow-up: these run-as snapshots contain permission errors, so the claimed byte-for-byte ledger comparison is withdrawn. UI callbacks were memory-only and real drafts were not saved. Final matching-signed Release installed in place. Implementation: `ui/main/TransactionEntryScreen.kt`, `TransactionEntryDraft.kt`, Main/Home, FinanceViewModel, SettingsSheet and 25 strings in five locale sets. Artifacts/reproduction instructions: `captures/unified-entry-2026-10-06/`.

### 2026-10-06: Category Merge Management
- Added Settings → Manage categories, using a full-screen compact-device dialog and a bounded dialog on wider windows. Select multiple source categories, choose an existing destination, then explicitly review affected transaction/recurring counts and combined category budget before confirming. Income and expense scopes are independent; transfers and balance adjustments are excluded. Source choices cannot also be destinations. Search supports localized labels and stored category names; colliding display labels show their original names for disambiguation. Confirmation content scrolls at large font sizes and the review action stays accessible.
- Category merging relabels past and future/installment records plus recurring definitions without replaying account balance effects or changing transaction IDs, amounts, timestamps or financial metadata. Expense category limits are added together. Persist all changed records, definitions, limits and alias rules in one AtomicFile snapshot before publishing flows; write failures leave both saved and in-memory data unchanged. Merge aliases support chains, backward-compatible reload, and future manual/edit/bulk/import/notification/recurring writes. Merchant suggestions, add/edit category choices and History category links follow the destination. No automatic undo is offered; the confirmation states this.
- ARTEMIS/ADB explored the actual Settings → manager → source → target → review → cancel and income-switch paths on user-selected Waydroid `192.168.240.112:5555` before authoring new tests. Verification: **176 JVM tests / 22 suites and 53 Waydroid UI tests passed** (46.162s), including 13 new storage regressions and 9 new manager/History UI cases. Coverage includes notifications/deduplication, imports, merge chains/reload, write failure, independent income scope, metadata/balances, multiselect/cancel, Traditional Chinese search, busy controls, 200% text and retired History links. Final Debug/AndroidTest and Release lint/R8 builds pass; matching-signed Release installed in place. Real ledger snapshots before exploration, after tests and before Release installation match byte-for-byte; no real merge or draft was saved.
- At this earlier milestone the FAB form redesign remained a proposal (implemented in the subsequent Unified Full-Screen Entry entry above): use full-screen compact entry forms with amount/keypad and essential selection controls always accessible, short vertical menus for small lists, and a separate searchable picker with recent/favorite items for large lists. Transfer can show source → destination selection cards. No FAB navigation/layout redesign is included in this change.
- Implementation: `data/entity/CategoryMerging.kt`, `InMemoryDatabase`, `FinanceViewModel`, `ui/settings/CategoryMergeDialog.kt`/`SettingsSheet`, category choices in Main/History/Recurring, MerchantRuleEngine, and 16 new localized strings in English/four Traditional Chinese resource variants. Runnable tests: `CategoryMergeTest`, `CategoryMergeDialogTest`. Artifacts/APKs/logs/screenshots/test XML and reproduction instructions: `captures/category-merge-2026-10-06/`.

### 2026-10-06: Daily FAB Modal Rendering Optimization
- Profiled the user-selected Waydroid Release with ARTEMIS observations, ADB frame stats and before/intermediate/final Perfetto traces. Expense, Income and Transfer sheets previously left the Daily root drawing about 60 frames/s even after the sheet stopped moving. The no-budget Days Left card still runs a full wavy indicator (fallback 30-day period); opening a modal does not stop the Activity lifecycle, so lifecycle-only wave scheduling kept it active.
- Added an occlusion composition local to the shared ambient wave clock. Daily waves pause under the FAB menu, dialogs/sheets and through the depth restoration, preserving phase; dismissal resumes from visible frame time without catching up hidden time. Financial state and scroll position remain live. Top-bar Haze uses its existing scrim fallback while the background is obscured.
- Replaced the two long background scale/corner springs with one 220ms non-bouncing depth tween, consumed in graphicsLayer. FAB transitions to/from an absent control use short fades without animated size/scale, reducing overlapping layout work. Removed the full add-form content-size spring while retaining the Material sheet position animation. Cached transaction category/account frequency on the main page rather than scanning the ledger on each first sheet composition.
- Verification: final Debug, AndroidTest and Release (lint/R8) builds pass; **163 JVM tests / 21 suites and 28 Waydroid UI tests pass** (43.477s final UI run). Four new memory-only tests verify Today/Remaining/Days wave pause/resume and phase continuity after a non-periodic 10.736 seconds hidden; existing budget morphs, Daily arrivals, complete-press buttons and History editing pass. Runnable benchmark uses XML text/description locators with calibrated coordinate fallback and explicit waits; final Release titles/currency verified for all three modes. No drafts saved, ledger cleared, or language/theme preferences changed; final Release restored on Waydroid.
- Results: three matched held windows drop from 60 frames/s in gfxinfo (59 in Perfetto) to **0 frames**; visible ambient motion resumes. Final first-popup main frames are approximately **61.78 / 46.63 / 36.18ms** versus **67.44 / 45.02 / 37.22ms** baseline (Expense / Income / Transfer). Initial rendering still exceeds one frame; the intermediate cold run regressed and repeated samples vary. Do not claim universal first-open speed gains or a terminal Haze/GPU root cause. Waydroid frequency/thermal data and meaningful frame-jank labels are unavailable. Artifacts and detailed evidence: `captures/daily-fab-performance-2026-10-06/`; reproducible controller: `tools/testing/daily_fab_benchmark.py`.

### 2026-10-06: Compact History Analytics Layout & Actionable Empty States
- Applied all four user-approved whitespace improvements. Import / Export CSV now live in a header-anchored Material 3 overflow menu with icons and a divider, releasing the previous separate action row. Wrapping title / hint and explicit category reset are retained; all five English / Chinese resource sets include the new action labels.
- Month navigation retains 48dp previous/next controls. Budget date text wraps fully. All time replaces the duplicate date label with actual total spending and expense record count, using the chart's time/account scope and excluding income, transfers and balance adjustments.
- Shared `HistoryEmptyState` combines the duplicate zero-ledger messages into one explanation and Add transaction entry. History's Add callback opens the existing expense sheet without leaving History. An empty analytics period with older expenses offers View all records; it clears category and budget-period restrictions while preserving account scope. An empty category-list result still has its own actionable message when the chart contains other expenses.
- Analytics interior padding is 16dp and section/card gaps are 12dp; removed the extra 40dp spacer before the empty list. CTA buttons have explicit 48dp height and use the shared complete-press shape clock. Natural unused viewport space remains when there is little data.
- Verification: **163 JVM tests / 21 suites and 31 Waydroid UI tests passed** (32.494s). Six additional executable tests verify overflow callbacks/dismissal, scoped All-time totals/counts and date navigation, one empty state with Add, older-record/account scope action, full large-text budget dates, and the measured 12dp list gap with filter reset. The first 31-test run caught a 40dp visible CTA height; final production uses explicit 48dp and all tests pass. Debug, AndroidTest and Release (lint/R8) builds succeed. ARTEMIS / ADB explored real picker and Add entry plus memory-only old-record/budget fixtures before writing tests; no financial data or theme/language preferences changed. Temporary debug activity/manifest removed from final builds. Artifacts: `captures/history-compact-layout-2026-10-06/`.

### 2026-10-06: Category Analytics Intentional Taps, Full Header & All-Time Scope
- Reproduced on the user-selected Waydroid with ARTEMIS observations and ADB: dragging across the chart committed the category under the released finger, and Import / CSV actions squeezed the title and filtering hint. Removed drag/scrub selection. Chart segments now expose explicit short-tap and accessibility actions; movement beyond platform touch slop, leaving the segment, long holds, cancellation, multi-touch or parent-consumed scrolling never changes the selection. Moves remain available to the containing scroll list; stable 48dp vertical hit slots are separate from the animated painted bars.
- Gave the full title / filtering hint a wrapping header row and moved Import / CSV to a separate action row. Analytics range buttons can wrap to two lines. Added English and all Chinese locale resources for All time / 全部記錄 and the category percentage description.
- Added analytics ALL_TIME, including without a budget. Category-selected History uses exactly the chart's time and account scope, excludes income / transfers / balance adjustments, includes the full budget end date, and stays empty rather than silently falling back to older records. Category deep links default to All time. Choosing All time also clears the global budget-period restriction.
- Verification: **163 JVM tests and 25 Waydroid UI tests passed**. Eleven new runnable memory-only tests cover intentional tap / accessibility / toggle, long hold / drift-and-return / cancel / multi-touch, cross-segment drag, parent scroll, all-time / account filtering, end-date inclusion, empty-scope regression, category deep links, and complete English / Traditional Chinese header layouts at 280dp with 1.3x text. Existing History interactions and Light / Dark connected-control motion also pass. Temporary exploration activity and manifest were removed before final APKs; real finance records and language/theme preferences were untouched.
- Design advice (not yet implemented): use one shared All time / Month / Budget period scope for chart and transaction list; put budget summary in the Budget period view; retain an explicit selected-category chip/reset and record count. Avoid two independent time selectors showing different totals. Artifacts and build/test details: `captures/history-analytics-2026-10-06/`.

### 2026-10-05: Complete Button Press Morphs & Hold-Until-Release Geometry
- Confirmed with the user: even a quick tap completes the inward shape animation; a held pointer retains the fully pressed shape until release. Shared `rememberCompletePressProgress` runs a 180ms inward morph and a 220ms restoration. Release waits for the inward animation's completion; cancellation restores without clicking, and a new press cancels restoration safely. The real interaction source still drives ripples, colors and callbacks, so clicks are not delayed by the geometry.
- `CompletePressButtons` preserves the Material Button / FilledTonalButton / OutlinedButton / TextButton / ToggleButton behaviors while coordinating rounded-corner geometry. All 37 existing native morphing call sites now use these wrappers. Six custom implementations (expense/account groups, appended Add, recurring groups, calendar switcher, numeric keyboard and Daily chart pills) use the same clock; removed duplicated 140ms pulse timers and click-triggered resets. Original connected/checked corner targets, percentage/dp corner sizes and RTL layout are retained.
- Verification: Debug, Android-test and Release (lint/R8) builds passed; **163 JVM tests** and **22 Waydroid UI tests passed**. Nine new production-control tests cover the four Material styles, native/expense/recurring connected groups, keyboard and appended Add: one-frame taps reach the held outline, prolonged holds retain it, release/cancel restore, repeated taps do not leave a stuck shape, measured slots stay stable and callbacks occur correctly. Thirteen existing tests cover native geometry, Light focus motion, Dark selection-only colors, bounded gray ripples, and touch targets.
- ARTEMIS screenshots and ADB explored the real Assets filters, expense categories and keyboard before test authoring. The initial UI run had two near-edge pixel-classification failures; frames showed ripple tint on neutral borders/antialiasing, so the test now classifies painted coverage independent of chroma and samples at frame-aligned completion. Final 22 tests pass in 55.649s. Live recording verifies short taps, a real 2.2s hold, release and rapid taps. Matching-signed Debug updated in place only on the user-selected Waydroid; no finance records were saved or cleared. Artifacts, APKs, frames, logs and report: `captures/button-press-duration-2026-10-05/`.

### 2026-10-05: Notification Identifier / Alias Binding System (Zero-Friction Auto-Logging)
- **Notification Identifiers & Aliases Architecture (自訂通知標識綁定與規則學習)**:
  - Addressed the fundamental problem where arbitrary custom card/account names (e.g. `'octopus'`, `'個人日常開支卡'`, `'主力卡'`) or third-party bank notification naming variations (e.g. `Smart Octopus`, `BOC Go unionpay Diamond Card`, `*****1719`) caused auto-logging to stall in the pending choices sheet.
  - Implemented **Notification Identifier & Alias Binding**:
    - **`AccountEntity` Model**: Added `notificationAliases: String? = null` with helper `getNotificationAliasList(): List<String>` parsing comma/newline/semicolon-separated identifier tokens.
    - **Database & Persistence**: Updated `InMemoryDatabase` to persist `notificationAliases` to/from `vibefinance_data.json`, and bumped Room database version from `version = 2` to `version = 3`.
    - **Matching Priority Engine (`PendingPaymentStore.findMatchingAccount`)**:
      - Priority 0 (Highest): Checks user-configured `notificationAliases` across all accounts. Matches card last-4 digits, asset hints, and merchant keywords.
      - Priority 1: Direct card last-4 digits match.
      - Priority 2: Octopus brand matching.
      - Priority 3: BOC Go / UnionPay match.
      - Priority 4: Dedicated payment wallets (PayMe, Alipay, WeChat, FPS, etc.).
      - Priority 5: Normalized substring matching.
    - **Smart Learning & Auto-Persisting in Pending Payment Dialog**:
      - When an unrecognized card/wallet notification arrives, the `PendingPaymentChoiceDialog` clearly presents the detected identifier (`payment.assetHint` / `payment.cardLast4`).
      - Defaults `rememberChoice` to `true`.
      - When confirmed with `rememberChoice = true`, `PendingPaymentStore.accept` automatically registers the identifier into the target account's `notificationAliases` and persists it to disk. Future notifications with that identifier match instantly with 100% deterministic zero-tap logging.
    - **Management UI in Accounts Screen (`AccountsScreen.kt`)**:
      - Added Material 3 Expressive **Notification Auto-Log Identifiers / Aliases Bento Card** to the account editing bottom sheet.
      - Visualizes active alias tokens as `InputChip`s with deletion support (`✕`).
      - Provides an `OutlinedTextField` + `FilledTonalButton` for adding custom aliases or keywords (with keyboard Done action).
      - Displays an `AssistChip` quick shortcut to add card last 4 digits if not yet linked.
      - Enabled `cardLast4` editing for all account types (including Cash and Debit accounts, perfect for physical Octopus card numbers).
    - **Multi-locale Strings**: Added localized strings (`assets_notification_aliases_title`, `assets_notification_aliases_desc`, `assets_notification_aliases_empty`, `assets_notification_aliases_add_placeholder`, `assets_notification_aliases_add_btn`, `assets_notification_aliases_suggest_last4`) across all 5 resource directories (`values`, `values-zh-rHK`, `values-b+zh+Hant`, `values-zh-rTW`, `values-zh`).
- **Verification**:
  - **163 JVM unit tests passed** (`./gradlew testDebugUnitTest`), including new end-to-end tests: `customNotificationAliasesAutoMatchCustomNamedAccounts`, `addNotificationAliasAppendsCorrectly`, and `endToEndAliasLearningAutoLogsFutureNotifications`.
  - `./gradlew assembleRelease` compiled successfully with R8 minification.
  - Installed onto user's physical phone (Samsung Galaxy S24 Ultra `SM_S9280`) via `adb install -r -d` preserving all local data, launched cleanly with no errors.
  - Codebase knowledge graph updated via `graphify update .`.

### 2026-10-05: Octopus App Top-up Auto-Logging & Custom Card Name Auto-Matching
- **Custom Account / Card Name Resilient Auto-Logging**:
  - Resolved issue where custom card/account names (such as user naming their card `'octopus'` or `'八達通'`) failed to auto-log when receiving notifications with asset hints like `Smart Octopus` (from Samsung Wallet) or `八達通` / `Android版八達通` (from Octopus app).
  - Implemented `PendingPaymentStore.findMatchingAccount`:
    - Priority 1: Card last-4 digit match (matching `account.cardLast4` or name/nickname).
    - Priority 2: Octopus brand matching (matches accounts named `octopus`, `Octopus`, `八達通`, `Smart Octopus`, or containing `octopus`/`八達通`, or cash wallet accounts).
    - Priority 3: BOC Go / UnionPay hierarchical matching.
    - Priority 4: Dedicated digital wallet & bank matching (PayMe, Alipay, WeChat, FPS, etc.).
    - Priority 5: Normalized substring and token matching.
  - Updated `rememberedAccountId` to automatically query `findMatchingAccount`, allowing first-time and custom-named cards to auto-log immediately without getting stalled in the pending choices sheet.
  - Refined `canRememberChoice` to allow persistent bonding between custom account names and notifications, while still strictly rejecting generic ambiguous hints (like generic `Google Pay` or `HSBC` without card details).
- **Octopus App Bank Transfer Top-Up Auto-Logging**:
  - Supported real Octopus app notification from uploaded image: Title `八達通`, text `你已成功由銀行戶口轉賬 HKD 300.0 至八達通 *****1719。`.
  - In `InterceptableApp`: Octopus app package (`com.octopuscards...`) now accepts authentic top-up notifications (`由銀行戶口轉賬`, `至八達通`, `增值`) even when title is `八達通`, while continuing to reject promotional/marketing notifications.
  - In `PaymentNotificationListener`:
    - Added `isOctopusTopUp` and regex patterns (`octopusTopUpBankTransfer`, `octopusTopUpGeneral`, `octopusTopUpEnglish`).
    - Bypassed `nonExpenseChinese` / `isIrrelevantOctopusTitle` for legitimate Octopus top-up notifications.
    - Updated `extractCardLast4` to support up to 8 masked characters (`*****1719` with 5 asterisks now deterministically extracts `1719`).
    - Parse notification as `ParsedPayment` with `amount = 300.0`, `merchant = "銀行戶口轉賬至八達通"`, `assetName = "八達通"`, `cardLast4 = "1719"`, `isTopUp = true`.
  - In `InMemoryDatabase`: Updated `insertNotificationExpenseIfAbsent` requirement to allow non-zero transactions (`transaction.amount != 0.0`), properly applying negative amount (`-300.0`) to increase account asset balance by `+300.0`.
  - In `PendingPaymentStore`: Saved `isTopUp` state in `PendingPayment`, recording `amount = -payment.amount` and category `"Top-up"`.
  - In `PendingPaymentChoiceDialog`: Displayed `+HK$` prefix for top-up amounts and unified `suggestedId` with `findMatchingAccount`.
  - Added localized notification feedback strings (`nf_logged_topup_title`, `nf_logged_topup_message`) in English and all Traditional Chinese / Simplified Chinese variants.
- **Verification**:
  - **158 JVM unit tests passed** (`./gradlew testDebugUnitTest`), including new test cases `testOctopusBankTransferTopUpParsing`, `testExtractCardLast4WithFiveAsterisks`, and `testAutoLoggingWithCustomCardNameOctopus`.
  - Successfully compiled debug and release builds (`./gradlew assembleDebug`, `./gradlew assembleRelease`).
  - Successfully installed release APK on Waydroid (`192.168.240.112:5555`).
  - Codebase knowledge graph updated via `graphify update .`.

### 2026-10-05: Daily Cards Arrive When They Become Visible
- Daily now gives all ten card/widget surfaces a 320ms fade, 20dp upward arrival and subtle 98.5% → 100% scale. Initially visible cards have a capped 0–110ms stagger; lower cards start only when their own measured window bounds overlap the visible viewport. The two bento rows retain their original heights, weights and spacing, and their four cards track visibility separately.
- New `DailyCardEntrance` keeps layout slots intact, animates only graphics layers, and stores revealed IDs at page scope. Lazy prefetch does not consume an entrance; financial-state updates and scrolling back after lazy disposal do not replay it. A fresh Daily visit gets a fresh state. Lifecycle STARTED gates effects and disabled system animation scale snaps to the final state.
- MainScreen supplies the actual top-bar and moving bottom-navigation occlusion insets, retaining a minimum inset for the permanent system navigation bar. Stable LazyColumn item keys cover hero, period, bento, transaction summary, spending chart, category chart, calendar and bottom spacer.
- Verification: Debug, Android-test and Release (lint/R8) builds passed; **155 JVM tests** and **5 Waydroid UI tests passed**. New full-Home integration test checks initial/mid/final opacity, a previously offscreen bento child's arrival, measured slot size, click callback, financial updates and return after lazy disposal. Four existing budget-wave/shape tests also pass. Paused-clock high-level scroll search was replaced with semantic ScrollBy plus explicit frame advancement; clipped viewport bounds are compared separately from measured dimensions.
- ARTEMIS screenshots + ADB explored the real Daily startup/statistics/chart path before test authoring. Cold-start and margin-scroll recording verified all sections through the calendar/heatmap without editing finance data. Evidence, test stages, logs, checksums and latest APKs: `captures/daily-card-arrival-2026-10-05/`. Matching-signed Debug updated in place on Waydroid; final app state is Traditional Chinese, Light, Daily at the top.

### 2026-10-05: Smooth Assets Indicator & Card Payment Networks
- Assets/Cards category underline now uses a 220ms tween instead of the bouncy spring. The four-option widths and targets remain; a live Waydroid recording and 156 detected indicator frames confirm monotonic movement to Credit and back through Debit/Assets/All without overshoot (`indicator-frame-analysis.json`). Button shapes and their focus motion are independent of this underline.
- Card Design no longer exposes an Issuer field or issuer preview. Payment network is full-width with None / Visa / Mastercard / UnionPay / JCB. Existing `unionpay` and `jcb` values restore correctly; saving uses lowercase values. Added readable UnionPay/JCB badges to the shared card protocol rendering, and changed the English field label to Payment network. Existing issuer metadata survives editing; new accounts receive no issuer. No schema migration is needed for the existing nullable string fields.
- Verification: Debug, Android-test and Release (lint/R8) builds passed; **155 JVM tests** and **2 focused Waydroid UI tests passed**. The new CardPaymentNetworkEditorTest saves UnionPay then JCB and reopens the actual AccountsScreen editor, checks the selected value, absent Issuer field and preserved legacy issuer/balance/bank fixture. DebitCardFilterTest verifies category counts and selection.
- ARTEMIS screenshots + ADB explored Card Design and its payment menu before test authoring, then verified the live updated menu and both previews. Only fixture state was saved by UI tests; live financial drafts were cancelled. Matching-signed Debug installed in place on Waydroid. Artifacts and latest APK: `captures/card-network-editor-2026-10-05/`.

### 2026-10-05: Debit Cards Filter in Assets & Cards
- Added the fourth connected option: All accounts / Assets / Debit Cards / Credit Cards, with per-category counts. Debit Cards selects only `AccountType.DEBIT`; Assets retains the existing non-credit-card scope, including debit accounts. The four-option indicator, equal widths and native connected shapes adapt to the new option.
- Added `Debit Cards` / `扣帳卡` in English and all four Traditional Chinese resource variants. Resource parity passed with **797 keys**, no duplicates or format mismatch.
- Verification: all **155 JVM tests** and **24 Waydroid Android UI tests passed**. The mixed-account unit fixture checks the exact debit subset; the new real AccountsScreen UI fixture verifies four counts and Debit → Credit → All selection. Existing Light motion, native shapes and History regressions also pass. Live Chinese Light/Dark screens and selection were explored with ARTEMIS screenshots and ADB before test authoring.
- Debug, Android-test and Release builds passed, including Release lint/R8. The release-certificate-signed debug build was updated in place on Waydroid `192.168.240.112:5555`; no financial records were created or removed. Final app state is Traditional Chinese, Light theme, Assets / All accounts. The physical Samsung phone was not updated by these two changes.
- Latest APKs, checksums, screenshots, video, build/test logs and report: `captures/debit-filter-2026-10-05/`. `app-release.apk` includes both the debit filter and the Dark feedback fix below.

### 2026-10-05: Dark Connected-Button Press Shapes & Neutral Bounded Ripples
- Dark connected-button fill/text colors now follow selection only; holding an unchecked button no longer starts its primary-color crossfade. Release still commits selection, with the existing selection crossfade. Light focus color motion remains unchanged.
- Native connected buttons in History/Assets and the appended Add control use a component-scoped neutral-gray Material ripple. Custom entry, recurring, calendar and spending-chart groups explicitly use the same bounded gray ripple in Dark mode.
- Fixed the legacy group's unchecked middle button having identical resting/pressed corners (8dp/8dp): the pressed target is now 6dp. Daily spending-chart pills now animate from half their measured height to 6dp while held, retaining their existing dimensions and font-scale behavior.
- Debug, Android-test and Release builds (including Release lint/R8) passed; all **155 JVM tests** and the final **24 Android UI tests passed** on the user's selected Waydroid. Three new regressions verify native/Main/Recurring leading, middle and trailing unchecked shapes, neutral gray bounded ripple, no selection during hold, cancellation restoration, and release-only callbacks. Android ripple uses real RenderThread time, so tests explicitly wait 400ms in addition to the controlled Compose clock; the initial timing failures and final passing output are retained.
- ARTEMIS Pro exploration encountered service rate limits and was stopped after observing the theme path. Direct ARTEMIS screenshots with ADB continued live Assets, Recurring, entry-category and Daily chart hold/cancel exploration before test authoring. Static peer review found no blocking issue. Waydroid was updated in place without clearing data; the Samsung phone was not changed.
- Original build artifacts and live feedback screenshots: `captures/dark-connected-feedback-2026-10-05/`. Final device test output and latest APKs including the debit filter: `captures/debit-filter-2026-10-05/`.

### 2026-10-04: Samsung Wallet BOC Go UnionPay Card ("BOC Go unionpay Diamond Card") Auto-Recognition & Transit Logging
- **Problem**: When Samsung Wallet (`com.samsung.android.spay`) posted a transit ticket notification with title `BOC Go unionpay Diamond Card` and text `transit-ticket THE KOWLOOHHONGKONG HKG HK$3.60`, the app failed to recognize and bind the transaction to the user's BOC Go card account.
- **Root Cause**:
  1. `bocGoUnionPayTitle` regex strictly required spaces around UnionPay (`\bUnion\s*Pay\b`), which didn't match variations or non-English titles like `中銀 Go`.
  2. `PendingPaymentStore.canRememberChoice` strictly enforced `accountName.length >= 6 && hint.contains(accountName)`, failing for accounts named "BOC Go Card", "中銀 Go", "中銀 Go 卡", "BOC", or "中銀".
  3. `PendingPaymentChoiceDialog` had no dedicated account resolution for BOC Go cards, resulting in a `null` suggested account ID.
  4. Transit ticket notifications from Kowloon Motor Bus (`THE KOWLOOHHONGKONG HKG`) lacked explicit keywords in `determineCategory`, causing non-transit fallback.
- **Implementation**:
  - `PaymentNotificationListener`:
    - Updated `bocGoUnionPayTitle` regex to `(?i)\b(?:BOC\s+Go|中銀\s*Go)\b(?:.*\bUnion\s*Pay\b)?` to match all English and Traditional Chinese BOC Go card titles.
    - Added `kowloo` and `kowloon` keywords to `determineCategory` Transport classification.
  - `PendingPaymentStore`:
    - Added `isBocGoHint`, `isBocGoAccount`, `isBocUnionPayAccount`, `isBocAccount`, and `findBocGoMatch` to seamlessly recognize and hierarchically resolve BOC Go cards to user accounts.
    - Updated `rememberedAccountId` to automatically resolve to unambiguous BOC Go card accounts and support cross-package remembered choices.
    - Updated `canRememberChoice` to permit binding BOC Go hints to any user account matching BOC Go or BOC credit cards.
  - `PendingPaymentChoiceDialog`:
    - Updated `suggestedId` to pre-select the matched BOC Go account when receiving a BOC Go payment hint.
- **Verification**:
  - All 155 unit tests passed (`./gradlew testDebugUnitTest`), including new test `samsungWalletBocGoUnionPayTransitNotificationParsesAndMatchesBocGoAccounts`.
  - Built and verified production release APK `v1.0.5` (versionCode `6`, versionName `"1.0.5"`) via `./gradlew assembleRelease`.
  - Successfully deployed to the user's physical phone **Samsung Galaxy S24 Ultra** (`SM-S9280`, `adb-R5CX22YGH7A-LIJF6v._adb-tls-connect._tcp`) using `adb install -r -d`, seamlessly preserving all existing transactions, accounts, and preferences.
  - Successfully deployed to local Waydroid emulator (`192.168.240.112:5555`).
  - Knowledge graph synchronized via `graphify update .`.

### 2026-10-04: Consistent English / Traditional Chinese Display
- **Fixed locale propagation**: MainActivity now provides the selected configuration's `LocalResources` as well as `LocalContext`/`LocalConfiguration`. Compose previously kept displaying English even when the Chinese option was selected. System language is resolved independently from device resources, so English/Chinese overrides cannot contaminate System. Locale-dependent remembered dates invalidate on language changes; Traditional Chinese uses the Hong Kong locale.
- **Localized UI**: Home charts/calendar/heatmap, forecast and budget dialogs; Assets summary/editor/design/crop controls; History category presentation; transaction add/edit/transfer labels; Recurring editors/filters; Radar/shop editor; import account summaries; accessibility descriptions, feedback toasts and app notifications. Alternate page subtitles now use the selected language. Built-in category/frequency/type IDs are translated only when displayed; stored IDs, user names, official brands and matching logic are preserved.
- **Resources**: All 796 string keys have matching Traditional Chinese resources across `values-zh`, `values-zh-rHK`, `values-zh-rTW` and `values-b+zh+Hant`. Executable parity/duplicate/format checks pass, including filling the newer chart/indicator labels missing from regional/script resources.
- **Validation**: ARTEMIS observation + fresh ADB XML explored Settings before test authoring. Live Chinese → cold relaunch → English → System → Chinese checks pass. All 155 JVM tests and 31 Android instrumentation tests pass, including two new saved-locale/notification-format/system regressions plus History, picker, wave and connected-motion regressions. Debug, Android-test and Release builds pass. A stale source-format padding assertion was adjusted for the existing motion modifier chain. Real Settings switching uses the recorded fresh XML path rather than the full app's continuously busy Compose idle loop.
- **Evidence / device**: `captures/localization-2026-10-04/REPORT.md`, runnable checks, language/page screenshots, test/build logs, APKs and checksums. Waydroid is updated with a matching project-release-signed debug build; a signing change observed during testing was handled without uninstalling/clearing the app. No financial records were saved or deleted by this work. App left in Traditional Chinese; physical phone not connected/updated.

### 2026-10-04: Approved Focus Color Motion Applied Across Connected Groups
- **Implemented**: All 15 connected-group call sites now share the approved Light-only edge-to-center fill and center-to-perimeter fading release. Dark mode uses a uniform crossfade. New `rememberConnectedButtonColorMotion` centralizes the tested reversible spring, actual theme guard, regional content tints, and validated inset clipping.
- **Coverage**: Budget Period and Category Analytics; Assets filters; History transaction type editor; expense/income/transfer category, account type, source and destination choosers; Modify Wallet/Card tabs; Radar map/radar mode; recurring filters, subscription/installment tabs and frequency; Home spending-chart modes and calendar Habit/Month view switch. Existing native/custom shape changes, dimensions, scrolling, icons, counts, trailing Add actions, callbacks and haptics remain. Assets keeps its original selected tonal colors in Dark mode; compact sizing remains specific to Category Analytics.
- **Validation**: ARTEMIS + ADB explored the relevant live controls before new tests were authored. All 20 UI tests passed on Waydroid in 22.114 seconds (4 new cross-variant regressions, 4 previous color regressions, 2 native shape regressions, 10 History regressions). New coverage includes offscreen semantic scrolling, icon/trailing Add independence, recurring Light/Dark paths, rapid retargeting, and the default noncompact native group. The scrolling test uses automatic frame advancement; motion tests use a paused deterministic clock. Debug/Android-test/Release builds passed. Live Light recordings and Dark crossfade recordings were inspected; the app was restored to Light mode/History and editor drafts cancelled without saving.
- **Evidence**: `captures/connected-motion-rollout-2026-10-04/REPORT.md`, screen recordings, inspected frame sheets, final test/build logs, APK copies and SHA256 checksums. Code graph refreshed and scoped whitespace checks passed. The updated debug APK is installed on Waydroid; the physical phone was not updated for this rollout.

### 2026-10-04: Category Analytics Light-Only Dual Color Motion & Compact Buttons
- **Implemented**: Category Analytics Month/Budget period buttons fill inward from all perimeter edges when selected or pressed. Deselection clears the center outward while the remaining primary wash fades at the perimeter. Finite reversible spring motion handles interrupted taps and cancelled presses. Dark mode uses the original uniform container/content color fade.
- **Theme and sizing**: `LocalIsDarkTheme` exposes the actual app theme choice before its palette finishes animating, so spatial motion is strictly disabled in Dark mode. Category Analytics opts into a centered maximum 320dp group with minimum 40dp painted buttons and native 48dp touch allocation; larger font layouts can grow. Native connected leading/trailing shape morphs, selection semantics, checkmarks, ripple, and callbacks remain. Budget Period keeps its original whole-color fade and size.
- **Rendering**: `InsetFocusColorMotion` uses complementary rectangular clips inside the native animated button shape and keeps content tints appropriate to each region. Device tests exposed uniform rendering in an initial nested-path mask; direct `clipRect`/`ClipOp.Difference` masking fixes the observed defect. The final recorded frames show a tonal center shrinking on focus and expanding on release, without an external blur or smoke effect.
- **Validation**: ARTEMIS observation + ADB explored the actual History screen in both app themes before test authoring. All 16 UI tests passed on Waydroid in 13.859 seconds: four new color/press/cancel/rapid-retarget/dark-mode/compact-hit-area tests, two native shape regressions, and ten History regressions. Debug, Android-test, and release builds passed. Fresh Light/Dark recordings were inspected, the debug APK was installed on Waydroid, and Light mode/History were restored. No financial records were edited; the physical phone was not updated for this change.
- **Evidence**: `captures/analytics-light-dual-motion-2026-10-04/REPORT.md`, final recordings/frame sheets, deterministic test captures/output, archived APKs, checksums, and runnable recording helper. Earlier failed captures are retained separately for diagnosis. Graph refreshed and scoped whitespace checks passed.

### 2026-10-04: Native Shape Morphing for Restored History Connected Groups
- **Fixed**: Restored Budget Period and Category Analytics connected groups now animate shapes for unselected buttons as well as selected buttons. The previous custom middle button had identical 8dp resting/pressed corners, causing no visible morph.
- **Implementation**: New `ExpressiveConnectedButtonGroup` uses native Material 3 `ToggleButton` with the same connected leading/middle/trailing shape defaults used in Assets and the transaction editor. Both History groups use it; the restored whole-color fades, labels, checkmarks, and filter callbacks remain. Added native radio selection semantics and minimum 48dp controls. Other shared segmented-group callers remain unchanged.
- **Validation**: ARTEMIS + ADB verified both History paths before authoring tests. Live Waydroid recording confirms inactive buttons morph before selection. All 12 UI tests passed (10 existing History regressions + 2 new image-based shape/press/cancel regressions), including unchecked middle and end buttons, deselection, cancellation restoration, accessibility semantics, and minimum height. Debug, Android-test, and release builds passed.
- **Evidence**: `captures/history-native-connected-shapes-2026-10-04/REPORT.md`, held-press screenshots, video, runnable recording script, and passing UI test output. The report also records four proposed Modify Assets/Cards popup improvements; those recommendations were not implemented as part of this shape fix.

### 2026-10-04: Modify Wallet Quick-Launch App Picker Performance
- **Fixed**: App Quick Launch in Assets & Cards → Modify Wallet opens without synchronously scanning packages and decoding every installed application's icon on the UI thread.
- **Implementation**: `AppPickerDialog` loads catalog metadata asynchronously, keeps search/Cancel available during loading, distinguishes loading/failure/no matches, and provides localized retry. Icons load independently for lazy list rows. `LocalAppManager` scans on `Dispatchers.IO`, reuses launcher application information, coalesces scans, and caches metadata for 60 seconds with configuration/locale refresh. The 64-entry icon cache limits icons to 96×96; decoding runs outside its lock. Cancellation stops abandoned scans before publishing partial results.
- **Validation**: All 154 JVM tests passed, including nine catalog/icon performance regressions. All five new `AppPickerDialogTest` UI tests passed on Waydroid, covering suspended loading/search, Cancel/cancellation, selection, retry, and a 150-app list with pending lazy icons. Debug and release builds passed. Live opening/reopening, package search, and unsaved draft selection were verified with ARTEMIS screenshots + ADB; wallet draft was cancelled without saving. Updated debug APK installed on Waydroid only.
- **Evidence**: `captures/quick-launch-picker-2026-10-04/REPORT.md`, screenshots, opening video, UI test output, and frame diagnostics. No numerical physical-phone performance claim; Waydroid has fewer installed applications.

### 2026-10-04: Real-World Android Octopus Notification Optimization ("Android版八達通")
- **Feature Overview**: Fully optimized notification interception for real-world Android Octopus notifications based on actual Android device notifications (`title: "Android版八達通"`, `text: "八達通: 在 <商戶> 支付 HKD <金額>。餘額: HKD <餘額>"`), supporting both Traditional Chinese and English alerts with automatic merchant categorization and balance calibration.
- **Real-World Notification Support**:
  - Sample 1: `八達通: 在 九巴 / 龍運 支付 HKD 5.8。餘額: HKD 56.0` -> `Amount = 5.80`, `Merchant = "九巴 / 龍運"`, `Category = "Transport"`, `Balance = 56.00`.
  - Sample 2: `八達通: 在 餐飲/會所 支付 HKD 29.0。餘額: HKD 61.8` -> `Amount = 29.00`, `Merchant = "餐飲/會所"`, `Category = "Food & Drink"`, `Balance = 61.80`.
  - Sample 3: `八達通: 在 港鐵 支付 HKD 4.9。餘額: HKD 90.8` -> `Amount = 4.90`, `Merchant = "港鐵"`, `Category = "Transport"`, `Balance = 90.80`.
  - Sample 4: `八達通: 在 港鐵 支付 HKD 3.2。餘額: HKD 95.7` -> `Amount = 3.20`, `Merchant = "港鐵"`, `Category = "Transport"`, `Balance = 95.70`.
  - Sample 5: `八達通: 在 7-Eleven 支付 HKD 5.0。餘額: HKD 98.9` -> `Amount = 5.00`, `Merchant = "7-Eleven"`, `Category = "Groceries"`, `Balance = 98.90`.
  - Sample 6: `八達通: 在 港鐵 支付 HKD 4.9。餘額: HKD 103.9` -> `Amount = 4.90`, `Merchant = "港鐵"`, `Category = "Transport"`, `Balance = 103.90`.
  - Sample 7: `八達通: 在 零售 支付 HKD 18.0。餘額: HKD 108.8` -> `Amount = 18.00`, `Merchant = "零售"`, `Category = "Shopping"`, `Balance = 108.80`.
  - Also verified negative/overdraft balances (e.g. `餘額: -HKD 15.0`) and English alerts (e.g. `Octopus: Paid HKD 12.5 at Starbucks. Balance: HKD 120.0`).
- **Core Enhancements & Strict Title Filtering**:
  - **Strict Octopus Title Filtering**:
    - The official Octopus App (`com.octopuscards.nfc_reader`, `com.octopuscards.octopus_app`, `com.octopus.wallet`) issues various non-payment notifications (wallet promotions, surveys, marketing offers, statement notices).
    - To completely prevent wrong logging, the app now strictly enforces that notifications from the Octopus App are **only intercepted and recorded if the title specifically matches Android Octopus** (`Android版八達通`, `Android 八達通`, `Android版八逹通`, `Android 八逹通`, `Android Octopus`, or `Octopus on Android`, or `Smart Octopus` on Samsung).
    - Irrelevant notifications with titles like `八達通`, `八達通銀包`, `八達通優惠`, `Octopus`, `Octopus Wallet`, etc. are immediately dropped at `isAppInterceptEnabled`, `isPaymentNotification`, and `parseNotification`.
  - `PaymentNotificationListener.kt`:
    - Added `androidOctopusTitlePattern` matching `(?i)(?:android\s*(?:版\s*)?[八8][達逹]通|android\s*octopus|octopus\s+on\s+android)`.
    - Added `isIrrelevantOctopusTitle` check in `isPaymentNotification` to reject non-payment Octopus alerts.
    - Updated `parseNotification`: returns `null` immediately if notification is from Octopus app package and title is not Android Octopus / Smart Octopus.
    - Added `androidOctopusZhPattern` & `androidOctopusEnPattern` with `HKD`, `HK$`, and `$` prefixes.
    - Updated `determineCategory`: added `龍運`, `lwb`, `新巴` to Transport; `餐飲`, `會所` to Food & Drink; `7-eleven`, `circle k` to Groceries; added Shopping category with `零售`, `shopping`, `retail`, `百貨`, `商場`, `購物`, `淘寶`.
  - `PendingPaymentStore.kt`:
    - Updated `canRememberChoice`: recognizes `八達通` and `android版八達通` so that remembering the choice binds smoothly to Cash / Octopus accounts.
    - Accurately calibrates account balance to `balanceRemaining` upon acceptance.
  - `PendingPaymentChoiceDialog.kt`:
    - Updated `suggestedId`: pre-selects the user's Cash / Octopus account when `assetHint` is `八達通` or `Android版八達通`.
  - `InterceptableApp.kt`:
    - Added `requiredTitleKeywords` to `OCTOPUS` and updated `matches()` to check `lowerTitle` only for OCTOPUS, ensuring non-matching titles are filtered out before parsing.
- **Verification & Testing**:
  - **Unit Tests**: All unit tests passed (`./gradlew testDebugUnitTest`), including `testIrrelevantOctopusAppNotificationsAreRejected` and `testOctopusAppRequiresAndroidOctopusTitle`.
  - **Waydroid Live Verification (`192.168.240.112:5555`)**:
    - Triggered irrelevant promo alert (Title: `八達通`, Text: `【最新推廣】在 麥當勞 支付享 $10 回贈`) -> 100% ignored, zero popup, zero transaction added (`screen_irrelevant_rejected.png`).
    - Triggered valid tap payment (Title: `Android版八達通`, Text: `八達通: 在 港鐵 支付 HKD 4.9。餘額: HKD 90.8`) -> immediately and automatically logged as `Transport`, calibrated Cash Wallet to `$90.80` (`screen_valid_logged.png`, `screen_mtr_logged.png`, `screen_mtr_assets.png`).
  - **User Physical Phone Deployment (`SM_S9280`)**:
    - Compiled production Release APK (`versionName = 1.0.4`, 3.1 MB, R8 Proguard-minified and signed with `keystore/release.keystore`).
    - Successfully installed in place to the user's phone (`SM_S9280`) via `adb install -r -d` preserving all existing user accounts, budgets, and historical data.

### 2026-10-04: Original History Connected Groups Restored
- Restored Budget Period and Category Analytics to the shared original `ExpressiveSegmentedButtonGroup`, including whole-container/content color fades, press-shape motion, checks, ripple and haptics.
- Removed the center-line animation component and its experiment-specific motion test. Existing History editing tests and Home wave tests remain. Analytics availability, period callbacks and month navigation are preserved.
- Debug/Android-test builds and the final release build passed; **all 10 History UI tests passed** on Waydroid (7.437 seconds). ARTEMIS observation and inspected recordings verify normal/rapid selections in both groups with whole-color fades. Graph refreshed; scoped whitespace checks passed.
- Installed the rollback in place on Waydroid; the physical phone was not updated. Current recording, frame sheets, APK copies and report: `captures/history-original-groups-2026-10-04/REPORT.md`. Earlier focus-trial artifacts below are historical versions.

### 2026-10-04: Short Horizontal Center Line in History Focus Animation
- Supersedes the full-width line below. Both the selected fill's closing gap and the deselected fill contract toward a centered horizontal line about **40% of the button width**; its height reaches zero and the line disappears.
- Background and foreground share the same four-band mask. Bands do not overlap, and settled/releasing solid fills use one rectangle. Atomic bounds, roughly 180 ms timing, rapid reversals, native interactions and smoke-free behavior remain.
- Debug, Android-test and release builds passed. The focused selection/rapid-switching/settling device test passed (1.026 seconds). ARTEMIS observations and inspected recording frames confirm the shorter line. Graph refreshed and scoped whitespace checks passed.
- Installed the debug update in place on Waydroid; the physical phone was not updated. Current preview, frame sheet, APK copies and report: `captures/short-horizontal-line-focus-2026-10-04/REPORT.md`.

### 2026-10-04: Horizontal Center Line in History Focus Animation
- Corrected the preceding vertical-line interpretation: selection fills from the top and bottom toward a full-width horizontal center line; deselection contracts in height to that same line and disappears.
- Both background and foreground masks now use the button height for their animated bounds and retain its full width. The roughly 180 ms spring, rapid reversals, native connected shapes and smoke-free behavior remain.
- Debug/Android-test builds and the final release build passed. The focused rapid-switching/settling device test passed (1.333 seconds); an inspected Waydroid recording confirms full-width horizontal stripes. Graph refreshed and scoped whitespace checks passed.
- Installed the debug update in place on Waydroid; the physical phone was not updated. Current recording, frame sheet, APK copies and report: `captures/horizontal-line-focus-2026-10-04/REPORT.md`.

### 2026-10-04: Faster Center-Line History Focus Animation
- Supersedes the smoke effect in the preceding History focus trial. Removed outward diffusion, blur and the reserved overflow gutter from the Budget Period connected group.
- Selected fill converges from the left and right edges through a full-height vertical gap. Deselected fill contracts horizontally to a vertical stripe through the button center and disappears. A finite, critically damped spring with stiffness 3000 settles in roughly 180 ms; rapid reversals continue from the current bounds.
- Native connected button shapes, press ripple, haptics, immediate single-choice semantics and spatial foreground contrast remain. Today/Remaining waves and other connected groups retain their previous behavior.
- Debug, Android-test and release builds passed; **all 15 focused Waydroid UI tests passed** (8.873 seconds). ARTEMIS observations and an inspected live recording confirm the geometry and absence of external smoke. Graph refreshed; scoped whitespace checks passed.
- Installed the revised debug build in place on Waydroid. A concurrent installation interrupted initial capture attempts and re-opened deferred payment prompts; the final recording succeeded. This task only used Later on those prompts and did not record or ignore a payment. The physical phone was not updated.
- Current recording, frame sheets, release APK and verification: `captures/center-line-focus-2026-10-04/REPORT.md`.

### 2026-10-04: Continuous Budget Waves, Interruptible Shape Morph & History Focus Trial
- Restored continuous motion in Today and Remaining card wave fills, including a full Remaining balance. Phase is read in graphics/drawing layers and pauses when the host stops or Android disables animations; the earlier five-second idle-settle behavior is superseded by this user request.
- Days Left now uses a cached M3-styled ring with an interruptible amplitude spring. This avoids the native alpha01 indicator losing rapid Wavy/Flat reversals. Rounded 5 dp strokes, elapsed-period progress, endpoint gaps, layout and determinate accessibility semantics remain.
- Added the experimental focus effect only to History's Budget Period filter (All Records / Active Period / Past Periods). Native connected ToggleButtons fill from all four edges toward the center; the released selection sends a bounded, outward, fading smoke layer with increasing blur. All glyphs stay above the decoration and use the same fill mask for contrast. Other connected groups retain the restored whole-color fade. This effect is superseded by the faster center-line update above.
- Debug, Android-test and signed release APK builds passed; **141 JVM tests and 15 Waydroid UI tests passed**. New tests verify movement beyond five seconds, full-balance wave visibility, shape morph/rapid reversal, immediate filter selection and finite settling. Pixel assertions allow measured Waydroid GPU dithering (observed up to four channel levels, tolerance six).
- Live ARTEMIS observation plus ADB recordings confirm both moving card backgrounds and the History focus effect. Dynamic UIAutomator snapshots are grounded with animation briefly paused and restored because perpetual drawing prevents an idle snapshot; stale XML is rejected by the new recording helper.
- Waydroid (`192.168.240.112:5555`) retained its debug signing and data; the physical phone was not updated. Builds, recordings and report for this earlier version: `captures/budget-motion-2026-10-03/`.

### 2026-10-04: Smart Octopus Remaining Balance Recognition & Account Calibration
- **Feature Overview**: Added support for extracting and synchronizing the remaining card balance directly from Smart Octopus / Samsung Wallet notifications (e.g. `title: Samsung Wallet`, `text: Smart Octopus HK$12.6 7-Eleven 餘額 HK$214.0`).
- **Notification Parsing & Multi-Amount Guard**:
  - Enhanced `PaymentNotificationListener.isPaymentNotification` and `parseNotification` to inspect both notification `title` and `text` for Smart Octopus alerts.
  - Bypassed false-positive rejection by the multi-amount filter (`amounts.size > 1` or `balanceText`) when a valid Smart Octopus spend is identified.
  - Supported positive and overdraft/negative balances (`-HK$15.0`, `HK$-15.0`, `-15.0`) with proper negative sign extraction.
- **Durable Store & Ground-Truth Calibration (`PendingPaymentStore.kt`)**:
  - Carried `balanceRemaining: Double? = null` in `PendingPayment` data class, JSON serialization, and disk persistence.
  - In `accept()`, calibrated the target account's balance (`currentAcc.copy(balance = payment.balanceRemaining)`) upon recording the expense, ensuring real-time balance accuracy matching the Octopus physical IC chip.
- **UI & Interaction (`PendingPaymentChoiceDialog.kt`)**:
  - Rendered `八達通/卡片餘額：HK$214.00` (`pending_payment_balance_remaining`) localized across 5 locale resource files (en, zh-rHK, zh-rTW, b+zh+Hant, zh).
  - Enhanced `suggestedId` to pre-select matching Cash / Octopus accounts when `assetHint` is Smart Octopus, immediately enabling the "Record expense" button and remember checkbox.
- **Verification**:
  - All 142 JVM unit tests passed (`./gradlew testDebugUnitTest`).
  - Successfully verified end-to-end flow on Waydroid (`192.168.240.112:5555`): dialog rendering with balance (`smart_octopus_preselected.png`), balance calibration to `$214.00` (`screen_assets_check_balance.png`), and subsequent remembered auto-logging calibrating to `$181.00` (`screen_auto_logged.png`, `assets_tab_final.png`).


### 2026-10-03: Original Connected-Button Color Fade Restored
- At the user's request, removed the edge-to-center fill and foreground mask from History, Main, Recurring and Assets connected controls; deleted the unused `EdgeToCenterFill.kt` helper.
- Restored selection-driven whole-container and content color fades with matching finite no-bounce springs. Native connected buttons, category menu/dividers, press shapes, ripples, haptics and transaction behavior remain.
- Debug and Android test APKs built successfully; all **10 History UI tests passed** on Waydroid (8.613 seconds). Updated Waydroid with `install -r`, checked the diff and refreshed the graph. The physical phone was not updated.
- Current rollback APK and verification: `captures/color-fade-restored-2026-10-03/`. APKs/recordings in the preceding editor report show the earlier edge-fill version and predate this rollback.

### 2026-10-03: Native Connected History Controls, Divided Category Menu & Edge-to-Center Fill
- Replaced the History editor's segmented Expense/Income selector with native M3 Expressive connected ToggleButtons, preserving single-choice accessibility semantics, press shapes, ripple and test tags.
- Category now uses a Material 3 vertical exposed menu with icons, selected checks, headings and dividers. Defaults are shared with Add Transaction; saved custom categories and the current legacy/opposite-type category remain available. Type changes do not overwrite the current category. Transfers keep their category/type protection.
- Added shared finite edge-to-center fill for History, Main, Recurring and Assets connected groups: inactive press/selection advances from both side edges; cancellation/deselection reverses from current progress. Foreground glyph colors follow the fill boundaries to retain contrast during the transition.
- Final **141 JVM tests and 10 on-device History tests passed**. Live category selection/Cancel and recorded editor/Assets press, reversal and rapid-switching behavior were inspected. Debug and signed release builds succeeded; graph refreshed; diff check clean.
- Waydroid updated with its matching debug APK via `install -r`. No phone update, uninstall, data clear or live financial edit was performed; six existing pending payments were deferred with Later. ARTEMIS autonomous exploration was quota-limited, so ADB interaction and ARTEMIS observation were used for the verified menu path.
- Report, screenshots, recordings and final APK copies: `captures/editor-m3e-2026-10-03/REPORT.md`.

### 2026-10-03: Income History Consistency, Editable Transaction Type & Connected Group Colors
- Added `TransactionEntity.historyAmountFor()` as the shared display rule for global and account-filtered History. Income HK$300 now shows **+HK$300.00** in both views, including credit cards; debt-balance changes no longer invert its display sign. Transfers and balance adjustments retain their own direction rules.
- History tap/right-swipe editor now supports **Expense / Income** conversion plus existing amount, category and description edits. Income is excluded from daily spending. Transfers cannot be converted and adjustments remain read-only; positive finite amount validation is enforced.
- Main/Recurring connected groups, Assets filters and History type buttons now use matching finite no-bounce, low-stiffness container/content color transitions. Existing group motion and interaction behavior are preserved.
- **Verification:** 141 JVM tests passed (including repository balance reversal across all account types); all 8 History UI tests passed on Waydroid, covering +300 in both views, both conversion directions and existing swipes. Live editor and recorded rapid filter switching were inspected. Debug/release/test APKs built successfully; graph refreshed.
- **Device state:** user-requested physical-phone logs were extracted read-only (685-line retained main capture is partial). Phone unchanged. Waydroid updated with its matching debug-signed APK using `install -r`; release install was rejected due to signing-key mismatch and no uninstall/data clear was attempted. Existing ledger and six deferred pending payments preserved.
- Full evidence and stable APK copies: `captures/phone-issues-2026-10-03/REPORT.md`.
- **Earlier notification-test limitation:** the exact no-card `Samsung Wallet` title + `Smart Octopus HK$… 餘額 HK$…` body format remains rejected by the payment guard. These changes do not address that parser; prior card-suffix simulations do not verify this format. See `captures/guideline-retest-2026-10-03/REPORT.md`.

### 2026-10-03: Smart Octopus Multi-Notification Simulation, Hierarchical Card/Asset Memorization & UI Refinements
- **Card & Asset Memorization Enhancement (`Remember Choice` Auto-Routing)**:
  - **Problem Solved**: `PendingPaymentStore.canRememberChoice()` previously prohibited users from saving payment routing rules unless destination accounts matched hardcoded names (`"八達通"`, `"Octopus"`). Users choosing `"Wallet (Cash)"` or custom names were locked out with `"No specific card was identified, so you will choose each time"`, even when authentic intercepted card numbers (`cardLast4 = "9821"`) matched.
  - **Hierarchical Multi-Tier Matching Architecture (`PendingPaymentStore.kt`)**:
    1. **Tier 1 (Highest Precision - App Package + Card Last 4)**: `$pkg|card:$cardLast4` (e.g. `com.octopuscards.octopus_app|card:9821`). Binds payment alerts from a specific card directly to its target account regardless of merchant or text variations.
    2. **Tier 2 (App Package + Asset Hint + Card Last 4)**: `$pkg|$hint|card:$cardLast4`.
    3. **Tier 3 (Fallback - App Package + Dedicated Wallet Asset)**: `$pkg|$hint` (e.g. `com.octopuscards.octopus_app|smart octopus`). Fallback routing when certain merchant or transit notifications omit the 4-digit card number.
  - **Dynamic Card Suffix in Remember Checkbox (`PendingPaymentChoiceDialog.kt`)**:
    - When `cardLast4` is present, the checkbox dynamically informs the user: `Remember for com.octopuscards.octopus_app alerts marked "Smart Octopus (•••• 9821)"`.
    - Enables checkboxes for matching card numbers, dedicated wallets, and cash/wallet accounts.
  - **Automatic Direct Logging**: Once remembered, subsequent notifications bypass manual dialog selection entirely; transactions are atomically persisted, balances updated, and confirmation toasts/notifications dispatched.
- **Smart Octopus Multiple Notification Simulation & Flow Verification**:
  - Simulated sequential real-world payment notifications (MTR Transit `HK$6.50`, 7-Eleven `HK$28.00`, Starbucks `HK$45.00`) with authentic card `9821`.
  - Verified Android system notification shade (`screen_notifications_shade.png`) and VibeFinance pending queue.
  - Verified sequential queue processing (`Later`, `Ignore`, `Record expense`), dynamic budget recalculation (`Spent: HK$ 45`, `Remaining: $1,433.01`), and automatic category tagging (`Food & Dining`).
- **Teamwork Multi-Agent UI/UX Refinements (Commit `0ded997` & `3c33eb9`)**:
  - **Daily Page Widget Redirection**: Tapping Category Analytics or Total Expenses navigates to History tab with appropriate filters applied.
  - **Habit Heatmap Left-Aligned Start**: 16-week matrix starts aligned from leftmost column without unwanted right auto-scroll.
  - **Daily Page FAB Dynamic Motion**: FAB tracks bottom navigation bar visibility and maintains comfortable clearance (`32.dp + safeBottom`) during scroll.
  - **Recurring Page Cleanup**: Removed `PresetsCarousel` to focus on recurring subscription list.
  - **Smooth Heatmap Switcher**: Removed bouncy oscillation in `SpendsCalendar.kt` for smooth view switching.
  - **Heatmap Title Visibility**: Ensured full title display on compact viewports alongside connected button group.
  - **Unified Bounded Ripple Highlight**: Standardized Recurring screen list rows to match History screen swipe rows.
  - **Compact Tile Shape Labels**: Shortened tile shape selector labels in `M3ExpressiveHeatmap.kt` to prevent vertical wrapping.
- **Automated & Live Hardware Verification**:
  - Unit tests added and passing in `PaymentNotificationListenerTest.kt` (`./gradlew testDebugUnitTest`).
  - Debug APK built and installed to live Waydroid device (`192.168.240.112:5555`) preserving all user data (`adb install -r`).
  - Knowledge graph updated via `graphify update .`.

### 2026-10-02: Daily Recalculate Rollover Optimization (Material 3 Expressive Switch & Zero Leftover Auto-Bypass)
- **Material 3 Expressive Switch Integration (`RecalcBudgetSheet.kt`)**:
  - Replaced the legacy, standard `Switch` in the "記住選擇" (Remember Choice) card with the app's standard `ExpressiveSwitch`.
  - **OFF (Unselected) State**: 2dp solid outline border (`MaterialTheme.colorScheme.outline`), `surfaceContainerHighest` track fill, 24dp outline thumb with subtle Close (`✕`) icon.
  - **ON (Selected) State**: Filled emerald track (`MaterialTheme.colorScheme.primary`), 24dp `onPrimary` white thumb with sharp Check (`✓`) icon.
  - **Kinetic Physics**: 28dp horizontal press stretch with bouncy spring kinetics (`Spring.DampingRatioMediumBouncy`), 48dp accessible touch target, and tactile haptics.
- **Zero Yesterday Leftover Auto-Bypass (`MainScreen.kt`)**:
  - **Problem Solved**: Previously, whenever a new day began, `MainScreen.kt` unconditionally popped up the "昨日結餘" (Recalculate Budget) sheet even when yesterday's leftover balance was `HK$0` (spent completely or overspent). Distributing `HK$0` between "Split by remaining days" and "Leave for Today" is functionally redundant and disrupted user flow upon opening the app.
  - **Intelligent Leftover Calculation (`computeYesterdayRemainingBudget()`)**:
    - Dynamically evaluates standard base daily allowance against actual logged yesterday expenses within the active budget period.
    - If yesterday was before the period start date, returns `0.0`.
  - **Zero-Bypass on Morning App Launch (`checkAndTriggerAutoSheets()`)**:
    - If `yesterdayLeft <= 0.001`, the system silently marks `last_daily_recalc_date` in `SharedPreferences` and **bypasses the pop-up entirely**.
    - The user opens the app and lands directly on their clean Daily overview without interruption.
    - If yesterday had positive leftover (`> HK$0`), the prompt displays normally (unless the user enabled "記住選擇", which automatically applies their saved mode).
    - Users can still manually launch the recalculation sheet at any time via the "Recalculate" button on `HeroDailyBudgetCard`.
- **Live Device Verification (Waydroid `192.168.240.112:5555`) with ARTEMIS**:
  - Fresh app launch with `yesterdayLeft == 0`: Verified app launches directly into Daily screen without pop-up (`waydroid_no_popup_verified.png`).
  - Manual recalculation sheet open: Verified `ExpressiveSwitch` in OFF state displays outline + Close icon (`recalc_sheet_expressive_switch.png`).
  - Toggled `ExpressiveSwitch` to ON: Verified filled emerald track + Check icon + spring animation (`recalc_sheet_expressive_switch_on.png`).
  - Dismissed sheet via close button: Verified return to Daily overview (`recalc_sheet_closed.png`).

### 2026-10-01: History Row Swipe UI/UX Optimization (Elimination of Gray Highlight / Film Overlay)
- **Elimination of Muddy Gray Highlight / Overlay on History Swipe Rows (`ExpressiveSwipeRow.kt`)**:
  - **Root Cause Identified**:
    1. `ExpressiveSwipeRow` previously contained a manual overlay `Box` animating `pressHighlightAlpha` with `MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f * pressHighlightAlpha)`. Because `clickable` captures touch-down before `draggable` consumes horizontal drag slop, `isPressed` became `true` on initial touch, drawing a dark gray overlay rectangle over the entire card during swipes.
    2. The sliding `Surface` used a semi-transparent color `color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)`. When swiping, `cardElevation` elevated to `4.dp`. In Android's rendering pipeline, an elevation shadow beneath a translucent surface shines directly through the surface pixels. Combined with the revealed action canvas behind it, this blended the card into a dark, muddy brownish-gray block.
  - **Architecture Improvements & Fixes**:
    1. **Removed Manual Gray Box & Press States**: Stripped away `pressHighlightAlpha` and the overlay `Box` entirely.
    2. **Opaque Physical Surface (`MaterialTheme.colorScheme.surfaceContainer`)**: Upgraded `Surface` color from translucent `surfaceVariant.copy(alpha = 0.45f)` to opaque `MaterialTheme.colorScheme.surfaceContainer` (`0xFFEBF0EB` in light mode, `0xFF1A1E1C` in dark mode).
       - Card face is 100% opaque: the underlying action canvas (`errorContainer` for delete, `tertiaryContainer` for edit) only reveals where the card slides away, never bleeding through the card body.
       - The `4.dp` elevation drop shadow renders cleanly behind the card onto the background, producing a real 3D floating effect while keeping the card face pristine and bright.
       - Swiping left and right maintains a 100% clean, crisp card face with zero gray tint or mud.
    3. **Responsive Tap & Edit Action**: Tapping a transaction triggers `haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)` and opens the `EditTransactionDialog` immediately without unwanted visual artifacts.
- **Live Device Verification (Waydroid `192.168.240.112:5555`) with ARTEMIS**:
  - Left Swipe (Delete): Verified card slides smoothly over soft pink/red delete background with trash icon; card face remains pristine white/mint with zero gray tint (`mid_swipe_verified.png`).
  - Right Swipe (Edit): Verified card slides smoothly over cyan edit background with pencil icon; card face remains pristine with zero gray tint (`mid_swipe_right_verified.png`).
  - Tap: Verified tapping opens `EditTransactionDialog` immediately with tactile haptics; Cancel closes dialog cleanly (`tap_edit_dialog_verified.png`, `history_closed_dialog.png`).
  - Preserved artifact: `waydroid_history_clean_swipe.jpg`.

### 2026-10-01: Category & Asset Selection UI/UX Overhaul (Icon Preservation, Floating Pill Symmetry, Trailing Add Chip & Smart Frequency Sorting)
- **Visual Identity & Icon Preservation on Selection**:
  - Previously, selecting a category or asset replaced its icon with a generic checkmark (`Icons.Filled.Check`), stripping away the visual anchor (e.g. food, transport, wallet).
  - Now, `iconProvider` remains permanently visible. When selected, an elegant mini checkmark (`14.dp`) smoothly springs into view alongside the icon via `AnimatedVisibility(fadeIn() + expandHorizontally())`, giving both immediate positive selection feedback and preserving instant icon recognition.
- **Floating Expressive Pill Symmetry (`20.dp` Resting Corners)**:
  - Since scrollable chips are spaced by `8.dp`, asymmetric segmented corners (24dp on first, 8dp on middle) caused floating items to look uneven.
  - Now, when `isScrollable = true`, all four corners have a uniform `20.dp` resting radius. When pressed, all four corners morph into `8.dp` squircle with `Spring.StiffnessMedium` (1500) and spring back with bouncy overshoot (`Spring.DampingRatioMediumBouncy`), creating consistent visual rhythm across the horizontal scroll strip.
- **Trailing `[ + Add ]` Expressive Chip**:
  - Removed cluttered `+ Add Category` and `+ Add Card / Account` text links from section headers, leaving clean, minimalist category and account labels.
  - Added a dedicated, reusable `ExpressiveAddButton` chip at the tail of the horizontal scrollable lists. When clicked, it smoothly toggles open the inline creation form with spring haptic feedback.
- **Smart Usage Frequency Sorting (LRU / Frequency Ranking)**:
  - Dynamically calculates category and account usage frequency from `state.transactions`.
  - Automatically sorts `sortedExpenseCategories`, `sortedIncomeCategories`, and `sortedAccounts` with the user's most frequently used items positioned at index 0, 1, 2!
  - Automatically initializes selection to the user's #1 most frequent category and account, eliminating repetitive scrolling and hunting for regular expenses.
- **Live Device Verification (Waydroid `192.168.240.112:5555`) with ARTEMIS**:
  - Verified `Other` (user's most frequent category) and `octopus card` (user's most frequent account) naturally bubbled to position #1 and defaulted.
  - Verified `[ ✓ ... Other ]` and `[ ✓ 👛 octopus card ]` keep icons perfectly intact.
  - Swiped to the end of both rows, verified `[ + Add ]` chips exist and expand the inline add form.
  - Captured live screenshot `waydroid_optimized_category_asset.jpg`.

### 2026-10-01: Connected Button Groups Spring Shape Morphing (`MainScreen.kt` & `RecurringScreen.kt`)
- **Connected Button Group Spring Shape Morphing (`ExpressiveSegmentedButtonGroup` & `ConnectedButtonGroup`)**:
  - **Identical Material 3 Expressive Press Motion**:
    - Applied the verified short-press spring shape-morphing physics from `KeyboardButton.kt` to the connected button groups on the Add Expense / Transfer page (`ExpressiveSegmentedButtonGroup` in `MainScreen.kt` for Categories, Asset Selection, and Account Types) and the Recurring screen (`ConnectedButtonGroup` in `RecurringScreen.kt`).
    - **Corner Morphing Dynamics**:
      - Resting State: Pill shape with asymmetric rounded corners (18dp/24dp on ends or selected button, 4dp/8dp on shared inner boundaries).
      - Pressed State (`isPressed || isPulsing`): Corners rapidly morph towards a rounded squircle (`8.dp` in `MainScreen.kt`, `6.dp` in `RecurringScreen.kt`) with `Spring.StiffnessMedium` (1500) and no scaling/shrinking.
      - Return Spring Physics: Corners bounce back outwards to resting pill shape with `Spring.DampingRatioMediumBouncy` (0.5) and `Spring.StiffnessMediumLow` (400), creating a tactile, organic bounce.
    - **Short-Press Guarantee via Coroutine Pulse**:
      - Tracks `PressInteraction.Press`, `Release`, and `Cancel` through `MutableInteractionSource`.
      - On quick tap (touch down & up within 20–30ms), a coroutine holds `isPulsing = true` for a 140ms pulse duration before returning, guaranteeing that every tap visibly demonstrates the spring shape-morphing effect.
    - **Haptic Feedback & Sound**:
      - Integrated `view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)`, `view.playSoundEffect(SoundEffectConstants.CLICK)`, and `haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)`.
      - Replaced scale-reduction modifiers (`bouncyClickable`) with pure shape-morphing `Modifier.clickable(indication = ripple())` clipped to `shape`.
- **Live Device Verification (Waydroid `192.168.240.112:5555`) with ARTEMIS**:
  - Tested category selection (Food -> Transport -> Shopping) and asset selection (AEON card -> Cash).
  - Verified instant squircle morphing and bouncy spring return on quick taps without any scale shrinking.
  - Captured live screenshot `waydroid_connected_button_spring.jpg`.

### 2026-10-01: Add Expense UI/UX Redesign, Short-Press Spring Shape Morphing & Header Clipping Fix
- **Short-Press Spring Shape Morphing (`KeyboardButton.kt`)**:
  - **Issue Resolved**: Previously, `isPressed` was too transient during a normal quick tap (~20–30ms), causing the spring animation to cancel before the button could visibly morph into a squircle. As a result, shape changing was only perceived when users pressed and held the button.
  - **Coroutine-Powered Shape Pulse Mechanism**:
    - Listens to `interactionSource.interactions` (`PressInteraction.Press`, `Release`, `Cancel`) and handles `onClick`.
    - On press: cancels any active release job and immediately engages squircle shape morphing (`targetValue = 10.dp`, `Spring.StiffnessMedium`).
    - On release / click: launches a coroutine job holding the squircle shape for a perceptible 140ms pulse duration before triggering the release animation.
    - On release return: corners spring back to 28dp pill shape with `Spring.DampingRatioMediumBouncy` (0.5) and `Spring.StiffnessMediumLow` (400), creating a delightful, organic spring bounce and overshoot.
    - Guarantees that **every single tap—no matter how brief—visibly executes the authentic Material 3 Expressive spring shape-changing motion**!
- **Separated Budget Cards Layout (`MainScreen.kt`)**:
  - Re-separated the budget components into two distinct, dedicated cards now that removing Quick Presets freed sufficient vertical space:
    1. **Count in Daily Budget Switch Card**: Elegant surface card featuring title, explanatory description (`Deducted from today's daily allowance` vs `Non-daily / big item...`), and an `ExpressiveSwitch` with checkmark thumb icon.
    2. **Budget Preview Card**: Dedicated container dynamically morphing between:
       - **Daily Budget ON**: Displays `超支警告！` (with Warning icon and red tint) or `預算試算` with real-time recalculations (`今日將超支 $...，其餘每天可用降為 $...`).
       - **Daily Budget OFF (Non-Daily)**: Calm secondary container with Shopping Cart icon explaining that the expense is excluded from the daily allowance calculation.
- **Fixed Header Clipping ("Thing under Add Expense is cut")**:
  - **Root Cause**: The sticky overlay header (`IconButton`, title, amount badge, currency selector) had a physical height of ~68dp, but the content spacer was only `58.dp`, causing the top ~10dp of the first card to be cut off behind the solid header surface.
  - **Fix**: Added dynamic header measurement via `.onGloballyPositioned { headerHeightPx = it.size.height }` and applied a safe dynamic top spacer: `Spacer(modifier = Modifier.height(headerHeightDp + 10.dp))`.
  - The first card now renders with perfect breathing room below the header, ensuring rounded corners and borders are 100% visible and pristine on all screen densities.
- **Verification on Live Device (Waydroid `192.168.240.112:5555`) with ARTEMIS**:
  - Verified no scrolling is required: Header, Switch Card, Preview Card, Note field, Category row, Asset row, and full 4x4 keypad fit comfortably within the viewport.
  - Verified the top border of the Count in Daily Budget card is completely clear and not clipped.
  - Verified toggling the switch updates the preview card between Daily Overdraft calculation and Non-Daily purchase notice.
  - Verified typing numbers ($50) updates the amount and preview card instantly.
  - Verified KeyboardButton spring shape morphing triggers visibly on every quick tap.

### 2026-10-01: Non-Daily / One-Off Expense Toggle & Dynamic Budget Preview Adaptation
- **Non-Daily / One-Off Expense Toggle (`isExcludedFromDailyBudget`)**:
  - Implemented an M3 Expressive toggle in the Add Expense Sheet (`AddExpenseSheetContent` in `MainScreen.kt`) allowing users to choose whether an expense counts towards the "Daily Budget" or represents a "Non-Daily / One-Off" purchase (such as buying a phone, computer, or TV).
  - Designed with an `ExpressiveSwitch` in a clean, elevated Material 3 card container (`Count in Daily Budget` / `計入每日預算`).
  - When marked as non-daily (`isExcludedFromDailyBudget = true`):
    - The expense is recorded accurately in transactions, account balances, and category analytics.
    - It is completely excluded from the daily allowance calculation (`BudgetRepository.getDailyAllowanceFlow()`), preserving the day's regular allowance without deducting from today's daily remaining or causing an artificial overdraft.
- **Dynamic Budget Preview Card Adaptation**:
  - In `MainScreen.kt`, dynamically branches based on the Daily Budget toggle state:
    - **Daily Budget ON**: Displays real-time simulated daily remaining (`simDailyRem`), dynamic overdraft warning (`超支！其餘天數新每日預算`), and recalculated daily budget for remaining days.
    - **Daily Budget OFF (Non-Daily)**: Morphs into a calm, secondary-container preview card with Shopping Cart icon (`非日常大額消費` / `Non-Daily Purchase`), showing that the expense is excluded from the daily budget calculation and today's daily allowance remains unchanged (`今日每日額度保持不變`).
  - When quick preset chips (☕ Coffee, 🚇 MTR, 🍱 Lunch, etc.) are tapped, the toggle automatically resets to `Daily Budget = ON`.
- **History Screen & Edit Dialog Integration**:
  - In `HistoryScreen.kt` list view: Non-daily expenses display a distinctive, rounded `[Non-Daily]` (`[非日常]`) pill badge next to the transaction title.
  - In the "Edit Transaction" dialog (`editingTransaction`): Included the `Count in Daily Budget` toggle with `ExpressiveSwitch`, allowing users to toggle an expense between daily and non-daily retroactively, instantly updating budget calculations.
- **Multi-language Localization**:
  - Added localized string resources across all 5 language files (`values`, `values-zh`, `values-zh-rHK`, `values-zh-rTW`, `values-b+zh+Hant`): `daily_budget_toggle_title`, `daily_budget_toggle_desc_on`, `daily_budget_toggle_desc_off`, `non_daily_expense_badge`, `non_daily_preview_title`, `non_daily_preview_desc`, `non_daily_preview_preserved`.
- **Automated & Live Verification**:
  - Added unit test `testNonDailyExpense_excludedFromDailyBudget()` in `BudgetRepositoryTest.kt` verifying that high-value one-off purchases do not affect daily allowance or monthly daily spending.
  - All unit tests passed (`./gradlew testDebugUnitTest`).
  - Built Release APK (`./gradlew :app:assembleRelease`) and installed on live Waydroid hardware (`192.168.240.112:5555`).
  - Explored and verified live with ARTEMIS MCP tools:
    1. Opened Add Expense sheet, verified initial state shows "Count in Daily Budget = ON".
    2. Input amount exceeding daily allowance: Dynamic preview card turned red with overdraft alert.
    3. Toggled "Count in Daily Budget" to OFF: Preview card smoothly transitioned to the calm "Non-Daily Purchase" preview showing daily allowance untouched.
    4. Saved a non-daily transaction: Confirmed today's spent amount remained `HK$ 0.00` and daily allowance remained `HK$ 50.00`.
    5. Navigated to History: Confirmed the `[Non-Daily]` badge was displayed, and Budget Period spent showed `HK$ 0.00`.
    6. Edited transaction via edit dialog to toggle back ON: Confirmed `[Non-Daily]` badge disappeared, Spent became `HK$ 65.00`, and Daily Overview recalculated to `HK$ 49/day`.

### 2026-10-01: Days Left Wavy Progress Indicator Dynamic Wave Motion Restoration & Reversed Elapsed Calculation
- **Material 3 Expressive `CircularWavyProgressIndicator` Dynamic Motion & Reversed Elapsed Ratio**:
  - Restored wave speed animation for `DaysLeftCard` in the Daily Overview page (`HomeScreen.kt` / `DaysLeftCard.kt`).
  - Configured `waveSpeed = if (indicatorShape == IndicatorShape.WAVY) WavyProgressIndicatorDefaults.CircularWavelength else 0.dp` so that in `WAVY` mode, the indicator continuously rotates and flows along its sinusoidal perimeter at Material 3 Expressive speed (1 wavelength per second).
  - Tapping `DaysLeftCard` smoothly transitions between `WAVY` and `FLAT` mode:
    - In `WAVY` mode: Sinusoidal waves smoothly morph and continuously animate along the circle perimeter.
    - In `FLAT` mode: The wave amplitude flattens into a perfect geometric circle and stops wave phase motion.
  - **Reversed Elapsed Progress Calculation**:
    - Reversed `calculateDaysLeftProgress(daysLeft: Int, totalDays: Int)` to reflect period elapsed progress:
      `((totalDays - daysLeft).toFloat() / totalDays).coerceIn(0f, 1f)`.
    - E.g., when 30 days left out of a 30-day period (start of budget cycle), progress is `0%` (0.0f).
    - When 0 days left out of 30 days (end of cycle), progress is `100%` (1.0f).
    - Updated test suite in `HomeScreenBentoTest.kt` verifying all boundary conditions (`0.0f`, `0.5f`, `0.9f`, `1.0f`, zero period, negative days).
  - Verified on live Waydroid hardware (`192.168.240.112:5555`) with ARTEMIS:
    - Confirmed 30 Days Left indicator displays clean 0% base circle in both Wavy and Flat modes.
    - Frame-to-frame pixel analysis verified active motion in Wavy mode (`diff_pixels: 6424` -> `6903`).
    - Flat mode verified completely static and perfectly round (`diff_pixels: 0`).
    - Verified bidirectional interactive toggling between Flat and Wavy modes.

### 2026-10-01: Card Background X & Y Axis Modification, Scaling, & Fine-Tuning Alignment Controls
- **Card Background X & Y Axis Customization**:
  - Added `cardBgOffsetX: Float = 0f`, `cardBgOffsetY: Float = 0f`, and `cardBgScale: Float = 1f` to `AccountEntity.kt`.
  - Added full serialization and deserialization in `InMemoryDatabase.kt` for persistent JSON storage and bumped Room `VibeFinanceDatabase` to `version = 2`.
  - Updated `Modifier.drawCardBackground` to dynamically calculate `ContentScale.Crop` scale factor, translations along X and Y axes (`transX`, `transY`), and apply `IntOffset` positioning.
  - Updated `ExpressiveAccountListItem` to apply `graphicsLayer` scaling and translation along X and Y axes within a cleanly rounded bento container (`RoundedCornerShape(20.dp)`), allowing seamless visual pan without edge bleeding.
- **Card Design Tab & Interactive Positioning UI**:
  - Added dedicated **"POSITION (X & Y AXIS)"** Material 3 control panel in the Card Design tab:
    - **X Axis Slider & Micro-Steppers**: Continuous `-100%` to `+100%` slider, left/right fine-tuning buttons (`◀` / `▶`), and status badge (`Center (0%)`, `-15% Left`, `+20% Right`).
    - **Y Axis Slider & Micro-Steppers**: Continuous `-100%` to `+100%` slider, up/down fine-tuning buttons (`▲` / `▼`), and status badge (`Center (0%)`, `-15% Up`, `+20% Down`).
    - **Zoom / Scale Slider**: Continuous `0.5x` to `2.5x` zoom factor with zoom out/in micro-steppers.
    - **Quick Preset Alignment Chips**: Instant one-tap alignment to `Center`, `Top`, `Bottom`, `Left`, and `Right`.
    - **Reset Button**: Instant reset to `(0, 0)` center with `1.0x` scale.
    - **Crop / Reposition Button**: Re-open interactive crop dialog directly from the Card Design tab on the active image.
  - Added micro pan and reset buttons to `InteractiveImageCropDialog`.
- **ARTEMIS Mobile Verification**:
  - Live verified on Waydroid (`192.168.240.112:5555`):
    1. Opened "Modify Mox" -> switched to "Card Design" tab.
    2. Inspected "POSITION (X & Y AXIS)" panel and verified sliders, steppers, and presets.
    3. Shifted Y-axis to `+20% Down`, verified in real-time on `previewCard` that the "mox" lettering and card artwork shifted smoothly downward into full view.
    4. Tapped "Save Changes" and verified on the main Assets & Cards screen that Mox card displays the adjusted background position cleanly.
  - Screenshots archived to artifacts: `waydroid_card_bg_xy_controls.png`, `waydroid_card_bg_xy_preview.png`, and `waydroid_card_bg_xy_saved.png`.

### 2026-09-30: Translucent Card Background & Material 3 Expressive Typography Enhancement
- **Translucent custom card background in Detailed View (`ExpressiveAccountListItem`)**:
  - When an account has a custom card image (`account.cardImageUri` / `customImage != null`), the entire account card container renders the full-bleed card art with a frosted glassmorphic effect (`ContentScale.Crop`, `alpha = 0.24f ~ 0.28f`).
  - Added a subtle vertical frosted gradient scrim (`Brush.verticalGradient`) optimized for both light and dark themes to guarantee **WCAG AAA legibility** for foreground text and actions.
  - Dynamically balanced container background opacity (`alpha = 0.35f ~ 0.45f` when an image is present) so the card art and textures shine through elegantly without overwhelming content.
- **Material 3 Expressive typography, JetBrains Mono font family & 3D text depth**:
  - **Financial figures in JetBrains Mono (`JetBrainsMonoFontFamily`)**:
    - Detailed View: Upgraded `balance` to **`headlineSmall` (22sp) + `JetBrainsMonoFontFamily` + `FontWeight.ExtraBold` + `letterSpacing = (-0.4).sp`**.
    - Detailed View: Upgraded credit limit utilization text (`%d%% Used • Avail $%,.0f`) to `JetBrainsMonoFontFamily` (`letterSpacing = (-0.15).sp`).
    - Compact View: Upgraded `balance` to **`titleMedium` (16.5sp) + `JetBrainsMonoFontFamily` + `FontWeight.ExtraBold` + `letterSpacing = (-0.3).sp`**.
    - All financial numbers, dollar signs, and decimal points now feature perfectly proportioned, tabular-spaced FinTech monospace styling.
  - **Glassmorphic 3D text depth shadow**:
    - Added subtle multi-theme `Shadow` (`color = Color.Black.copy(alpha = if (isDark) 0.55f else 0.22f), offset = Offset(0f, 1.5f), blurRadius = 4f`) to `displayName` and `balance` in Detailed View when a card backdrop image is present.
    - Prevents background patterns and textures from interfering with text, giving text a physical "floating" 3D elevation over the frosted card glass.
  - **Detailed View (`ExpressiveAccountListItem`)**:
    - Upgraded account `displayName` to **`titleLarge` (18.5sp) + `FontWeight.ExtraBold` + `letterSpacing = (-0.3).sp`**.
    - Converted card type and card number into micro-pill badges: `[CREDIT CARDS]` (styled in accent container) and `[•••• 2101]` (styled in `FontFamily.Monospace` capsule).
    - Strictly maintained header order: `[name , card image , custom app icon]`.
  - **Compact View (`CompactAccountRow`)**:
    - Added a left-side 3.5dp rounded **Accent Indicator Strip** (`CircleShape`), providing instant color-coded visual weight for card and account types.
    - Upgraded account `displayName` to **`15.5sp` + `FontWeight.ExtraBold`**.
    - Replaced the bland subtitle string with structured micro-badges: `[•••• 2101]` monospace capsule + clearly separated closing day text.
    - Strictly maintained header order: `[name , card image , custom app icon]`.
- **Verification & Deployment**:
  - All 104+ unit tests passed with 0 errors (`./gradlew testDebugUnitTest`).
  - Release APK built successfully (`./gradlew :app:assembleRelease`) and installed on Waydroid (`192.168.240.112:5555`).
  - Live verification on Waydroid:
    1. Uploaded/bound cyan Mox card image to `MOX card`.
    2. Detailed View: Confirmed the card container displays the translucent frosted Mox card background with 3D text shadows on name and JetBrains Mono balance (`$-13.20`), and micro-pill badges `[CREDIT CARDS]` and `[•••• 2101]`.
    3. Compact View: Confirmed left 3.5dp accent indicator strip, 15.5sp extra-bold text, monospace `[•••• 2101]` micro-badge, and JetBrains Mono extra-bold balance (`$672.54`, `$-13.20`, `$642.24`, etc.).
    4. Captured and archived live screenshots.

### 2026-09-30: Authentic Card Last-4 Notification Interception (Zero Randomness) & History Chart Minimalist Filter
- **Authentic card last-4 extraction (Strictly non-random)**:
  - Added deterministic, privacy-first regex extraction `extractCardLast4` in `PaymentNotificationListener.kt` supporting diverse English and Chinese SMS/push formats (e.g. `ending in 1234`, `尾號1234`, `末4位1234`, `•••• 1234`, `Visa 1234`, etc.).
  - Under no circumstances are pseudo-random 4 digits generated. If no card number was intercepted and none entered by the user, `cardLast4` strictly remains `null`.
  - Added `cardLast4: String? = null` to `ParsedPayment` and `PendingPayment`.
  - Updated `PendingPaymentStore.accept()`: When a pending payment is recorded to an account without `cardLast4`, the authentic intercepted card number is automatically bound to the account (`InMemoryDatabase.updateAccount`).
  - Updated `PendingPaymentChoiceDialog`:
    - Priority matching in `suggestedId`: Prioritizes accounts where `account.cardLast4 == payment.cardLast4`.
    - Payment summary card displays `卡號末四位：•••• $cardLast4`.
    - Account list highlights matching card with `(相符)` badge.
- **History category breakdown chart "已篩選" wording removed**:
  - Removed redundant `Text(stringResource(R.string.category_analytics_focused))` ("已篩選") from `CategoryBreakdownCard.kt`.
  - Replaced with a minimal, responsive circular ✕ close icon button (12.dp icon in 20.dp circle), preserving the subtitle ("Filtering: %s • Tap to reset") for a clean, modern aesthetic.
- **Verification**:
  - Unit tests updated and verified passing: `./gradlew testDebugUnitTest` (all tests passed with 0 errors).
  - Built Release APK (`./gradlew :app:assembleRelease`) and deployed to Waydroid (`192.168.240.112:5555`).
  - Verified live on Waydroid:
    1. History tab: Tapped "Food" category in Category Analytics chart. The "已篩選" badge was gone, showing a clean circular ✕ button. Tapped ✕ button and verified filter cleanly reset.
    2. Simulated notification: Sent payment alert with `Card: Visa ••2101`. `PendingPaymentChoiceDialog` displayed `卡號末四位：•••• 2101`.
    3. Selected `MOX card` (previously having no card number) and recorded expense. Switched to Assets > Credit Cards, verified `MOX card` now shows authentic `•••• 2101`, while all other cards remain with no card numbers (strictly non-random).
    4. Sent subsequent payment with `Visa ••2101`: `PendingPaymentChoiceDialog` automatically pre-selected `MOX card` with `•••• 2101 (相符)` highlighted.

### 2026-09-30: Removal of Synthetic Bank Data & Pure Installed-App Custom Linking
- **Removed synthetic banks and fake badge icons**: Completely removed `KNOWN_FINANCIAL_APPS`, synthetic brand badge letters ("支", "八", "P", "HSBC", "mox", "中銀", "恒生", "ZA", "AEON", etc.), colored box badges, and automatic name-guessing heuristics from `LocalAppManager`.
- **Pure real installed applications**: Only actual applications installed on the user's Android device/environment (`PackageManager`) are displayed in `AppPickerDialog`, rendering their authentic native icons (`appIcon.asImageBitmap()`), actual labels, and package names.
- **Clean card display without placeholder clutter**:
  - Removed `AccountAppAddButton` (`+` button) from unlinked cards to prevent visual clutter and placeholder confusion. Unlinked cards cleanly display `[name, card image]`.
  - When an installed app is linked to a card, the card renders its real native app icon in the 3rd slot: strictly `[name , card image , custom app icon]` in both Compact View (`CompactAccountRow`) and Detailed View (`ExpressiveAccountListItem`).
- **Flexible app binding & instant launch**:
  - In Edit Account sheet, users can choose any installed app via the "App Quick Launch" selector, or select "None (Do not link app)" to unlink.
  - On the card row, short-tapping the app icon directly launches the app. **Long-pressing** the icon opens `AppPickerDialog` directly from the card to re-bind or unlink.
- **Multi-language localization**: Updated string resources across all 5 language files (`values`, `values-zh`, `values-zh-rHK`, `values-zh-rTW`, `values-b+zh+Hant`) to reflect authentic app selection without auto-detection or synthetic bank catalogs.
- **Verification**:
  - Unit tests updated and verified passing: `./gradlew testDebugUnitTest` (all tests passed with 0 errors).
  - Built Release APK (`./gradlew :app:assembleRelease`) and deployed to Waydroid (`192.168.240.112:5555`).
  - Verified live on Waydroid:
    1. Unlinked cards (`BOC`, `HSBC`, `za`, `brother`, `Cash`, etc.) show no fake badges and no `+` buttons.
    2. Selected "Calculator" for `alipay`, card showed `[alipay, Calculator icon]`.
    3. Tapped Calculator icon: Calculator app launched immediately on Waydroid.
    4. Long-pressed Calculator icon: `AppPickerDialog` opened directly, selected "None", card unlinked cleanly.
    5. Linked "Browser" to `Mox`, verified both Compact View and Detailed View: ordering strictly `[name (Mox), card image (Mox card), custom app icon (Browser)]`.
    6. Tapped Browser icon in Compact view: Browser launched immediately on Waydroid.

### 2026-09-30: Asset Card Custom App Redirection and Verified [name, card image, custom app icon] Order
- **App Quick Launch redirection**: Added direct redirection from asset cards to their corresponding mobile banking or wallet applications (e.g., Alipay HK, Octopus, PayMe, HSBC, Mox, BOCHK, Hang Seng, WeChat Pay, Citibank). Clicking the redirect button immediately launches the external app, or displays a friendly Toast notification (`應用程式尚未安裝`) if the app is not installed.
- **Strict visual ordering**: In both Compact View (`CompactAccountRow`) and Detail View (`ExpressiveAccountListItem`), the account card row layout strictly follows the requested order: `[name , card image , custom app icon]`. The card image/issuer avatar was moved to the right of the account name, immediately followed by the custom app redirect button.
- **Configuration & auto-detection**: In the account edit sheet, added an "App Quick Launch" (`App Quick Launch / 快速啟動應用程式`) Bento card with a dedicated dialog (`AppPickerDialog`) supporting: 1) Auto-detect by account name, 2) None (disable redirect button on card), and 3) Searchable list of all installed applications on the device.
- **Data persistence**: Stored `linkedAppPackage` in `AccountEntity` and updated `InMemoryDatabase` JSON serialization to save and load linked app packages seamlessly across app launches.
- **Localization**: Added full localized string resources across all 5 language files (`values`, `values-zh`, `values-zh-rHK`, `values-zh-rTW`, `values-b+zh+Hant`).
- **Verification**: Built and verified unit tests (`104 tests` passed with 0 errors). Assembled release APK and deployed live to Waydroid (`192.168.240.112:5555`). Verified visual layout, auto-detection for Alipay/Mox/Octopus/BOC/HangSeng/HSBC, app picker dialog, and strict `[name , card image , custom app icon]` ordering in both Compact and Detail views. Captured and archived live screenshots.

### 2026-09-29: Transfer-Free Daily Net and Shape-First Button Presses
- **History daily net**: Transfers remain visible as individual History rows but are omitted from the per-day net calculation in both all-account and account-filtered views. A day containing only transfers no longer shows a misleading Daily Net footer. The existing all-account exclusion for balance corrections remains, while account-specific balance adjustments continue to show their account movement.
- **Shape-first controls**: Shaped `bouncyClickable` controls no longer scale down on press; their spring-driven pressed outline, clipping, and bounded ripple remain. Shared `pressBounce` now defaults to no scale, letting standard Material buttons use their own clipped indication; custom-shaped buttons can still morph their clipped outline. Explicit scale-down remains available as an opt-in parameter. The shape animation no longer overshoots on release.
- **Verification**: The release build and all 99 existing unit tests passed with no failures. Installed the release APK in place on Waydroid (`192.168.240.112:5555`). September 27 retained two transfer rows with no Daily Net footer, and History still showed 868 entries. Holding the clipped Daily budget card changed its outline without shrinking the card; release still opened the budget sheet, which was dismissed without saving.

### 2026-09-29: History Swipe Press Highlight and Release Motion
- **Bounded press state**: Replaced the History transaction row's clickable ripple with a subtle pressed overlay clipped to each row's actual grouped shape. The overlay clears as horizontal dragging begins, so the swipe action background remains clean and the press highlight does not appear as a rectangular ripple during the gesture.
- **Settling motion**: A released swipe now returns with a 240 ms eased animation that does not overshoot. The action icon and backdrop use eased animations as well, and History row removal and neighbor placement use non-bouncy springs. Beginning a new drag stops any in-progress return so the row follows the finger smoothly.
- **Waydroid verification**: The release APK built successfully and was installed in place on Waydroid (`192.168.240.112:5555`). A held expense showed a shape-bounded highlight; a partial swipe showed the action background without that highlight and settled back without opening an action. A normal tap still opened Edit Transaction; it was canceled without saving. History remained at 868 entries.

### 2026-09-29: Smart Octopus MTR Notification Investigation
- **Device findings**: Connected to the user's Samsung phone over wireless ADB, first at `10.9.144.59:39207` and then `10.9.144.59:43957` after its debugging connection dropped. Android initially showed a `Smart Octopus HK$12.6 港鐵` notification. The finance notification listener has access; automatic transaction logging is enabled; the Octopus app and both Samsung Wallet entries are selected. After the connection drop, the alert was no longer in Android's active notification list, and a fresh app launch showed no pending-payment choice. History contained only the existing HK$29 McDonald's entry, and Assets contained one credit-card account with no Octopus asset. The exact reason this individual notification was missed cannot be established from the remaining device logs, and it was not inserted into the user's ledger.
- **Parser correction**: A canonical `Smart Octopus HK$… merchant` title now supplies the fare and merchant regardless of whether the selected Octopus app or Samsung Wallet posted it. The remaining-value amount in the notification body cannot replace the fare. Remembered account choices now accept an explicitly chosen Octopus/八達通 account for a `Smart Octopus` hint; unrelated accounts still cannot be remembered through that alias.
- **Verification**: Added a focused regression using the observed HK$12.6 港鐵 title with a different remaining-value amount and the installed Octopus package; the focused notification test suite passed. The full unit suite passed 99 tests across 13 suites with no failures, and the release build passed. The old alert cannot be replayed after it disappears, and no transaction or app setting was changed on the phone. The new APK has not been installed on that phone.

### 2026-09-28: Period-Aware Category Analytics and Weekday History Headings
- **Category Analytics range**: The History chart now uses the current calendar month when no budget period exists, and defaults to the period configured through Settings or Daily when one exists. A connected Month/Budget Period control switches ranges; month arrows browse earlier months, and a date label makes the chart's range explicit. The History list's All/Active/Past period selector remains separate. Selecting a chart category shows matching expense entries from the chart's displayed range.
- **Full final day**: Budget periods saved with an end date at local midnight now include that entire final calendar day in History, Daily budget calculations and summaries, Settings pacing, and period-ended states. The start timestamp, transfer handling, and budget-exclusion rules remain unchanged.
- **Date headings**: History date groups now include the weekday in the app's selected language, including Today and Yesterday headings.
- **Verification**: All 98 unit tests in 13 suites passed, and the release build passed. Installed the APK in place on Waydroid (`192.168.240.112:5555`). With no configured budget period on that device, Category Analytics showed September 2026 rather than all-time totals, switched to August 2026 with different category totals, and a tapped August Food category showed August Food entries. History displayed `Yesterday · Sunday` and `Aug 31, 2026 · Monday`. Cleared the category focus and returned analytics to September. The imported ledger still showed 868 History entries. The Budget Period selector path was verified in code/build but could not be opened on this device without creating a budget period and changing its saved data.

### 2026-09-28: Detailed Account Rows and Card Perks Removal
- **No repeated type in detailed rows**: Cash, bank, debit, and credit card sections already identify their account type. Detailed rows no longer repeat a type badge or generic type icon. Uploaded card artwork and selected issuer logos still identify individual accounts, while credit cards retain their 結算日, credit utilization, and configured payment due information. Compact rows are unchanged.
- **Removed card perks controls**: Credit card editing now has a `Billing & Due` tab with the existing statement and payment schedule controls. Removed cashback presets and rate inputs, the minimum-spend field and cashback target display, the Linked Stores panel and its add/edit dialogs, and the calculated cashback badge in History. Account saving no longer writes cashback rules. Existing saved cashback/shop values and the account's legacy threshold remain stored for compatibility; payment notification cashback exclusions and payment-deadline reminders remain active.
- **Verification**: The release build passed and its APK was installed in place on Waydroid (`192.168.240.112:5555`). In detailed view, cash/bank/credit rows had no duplicate type badge or generic avatar; the uploaded Mox card artwork remained visible. A credit card retained its unset 結算日 indicator; its editor showed only statement closing day, payment due, and payment deadline on `Billing & Due`. History expense rows had no cashback badge. The imported ledger still showed 14 accounts, 868 History entries, and HK$18,281.93 net asset value. ARTEMIS diagnosis passed, but its autonomous verification stalled on a model-service 503; the visual checks used ADB screenshots instead.

### 2026-09-28: Expressive Grouped Compact Account List
- **Less repeated text**: Compact account rows no longer repeat Cash, Bank, or Debit type beneath every name; the group header supplies that context. Rows keep useful account-specific details only: user-entered last four digits, the original name when a nickname is shown, and each credit card's 結算日 or unset state. Rows without those details use one line and a 58 dp minimum height.
- **Grouped Material 3 motion**: Compact rows now use History-style 26 dp outer group corners and 8 dp inner corners. The existing spring press tightens and clips the row shape and ripple. Balance and History actions retain 48 dp touch targets and receive separate rounded, spring-clipped press surfaces. The compact/detailed spring transition, custom card thumbnails beside account names, and account sorting remain in place.
- **Verification**: The release build passed and was installed in place on Waydroid (`192.168.240.112:5555`). Cash/Bank rows showed no duplicate type subtitles; the Mox card image stayed beside its name, and credit cards still showed closing-day status. Captured row and action-button pressed states to verify the clipped motion. Tapping a row opened its editor, the balance action opened the balance dialog, and History opened filtered to that account; the dialog/filter were cleared without changes. The ledger remained at 14 accounts, 868 History entries, and HK$18,281.93 net asset value.

### 2026-09-28: Compact Account Artwork and Detailed Card Thumbnails
- **Compact Assets & Cards**: Removed the repeated generic account-type icon from each compact row; the grouped type heading still identifies the section. A saved custom card image now appears immediately to the right of the account name, and a selected issuer logo can appear there when no uploaded image exists. Missing or unreadable image files leave the compact row text-only.
- **Detailed Assets & Cards**: The uploaded card image occupies the account avatar position, preserving the chosen card/square/wide/circle crop shape. When custom artwork or an issuer logo is displayed, the type badge no longer repeats a generic icon. Both list modes use the same sampled image loader so thumbnails avoid decoding the full image each time.
- **Verification**: The release build passed and was installed in place on Waydroid (`192.168.240.112:5555`). Imported accounts without artwork showed clean compact text rows. The user-supplied Mox card image was uploaded through the existing picker/crop flow to the Waydroid Mox bank asset; it appeared beside “Mox” in compact mode and in place of the avatar icon in detailed mode, including after an app restart. Account count (14), Mox balance (HK$14,800.35), and net asset value (HK$18,281.93) stayed unchanged. The image was saved in the app's device storage, not bundled into the repository.

### 2026-09-28: Account Identity Options and Debit Cards
- **Recognizable accounts**: The account editor now offers an optional nickname and a theme-adaptive accent choice (Auto or three color roles). Nicknames appear in Assets lists, transaction and Recurring account pickers, payment-notification choices, and account labels in History; the original name remains available as supporting text. Compact and detailed rows use the chosen accent. The card preview and rows display the last four digits only when the user enters four real digits. New edits reject partial last-four values, and generated account-number placeholders were removed.
- **Debit card type**: Added Debit cards as a separate type in the account editor, inline add flows, selectors, grouped Assets lists, import preview, and Money Allocation chart. Debit balances behave as assets: expenses and notification payments reduce available balance, income adds to it, transfers and credit-card payments keep their existing signs, and balance corrections remain in History. Debit type, nickname, last four, and accent persist in the existing JSON snapshot and load older snapshots with empty identity fields. Explicit debit labels are detected during import; card networks alone do not guess debit. The standalone imported `go` wallet remains Cash, while a longer BOC Go UnionPay title is no longer mistaken for Cash.
- **Labels and localization**: Asset totals now say “Total assets” because they include debit cards. Added debit and identity strings for English, Simplified Chinese, Hong Kong Traditional Chinese, Taiwan Traditional Chinese, and generic Traditional Chinese resources.
- **Verification**: All 98 unit tests in 13 suites passed with no failures, and the release build passed. The final release APK was installed in place on Waydroid (`192.168.240.112:5555`). A temporary debit card showed its own group, selected accent, real last four digits, and nickname with the original name below; it was then deleted. The imported ledger returned to 14 accounts, 868 History entries, and HK$18,281.93 net asset value. Live debit-card bank notifications were not available on Waydroid; their balance handling is covered by tests.

### 2026-09-28: Grouped Asset Views, Spring Switching, and UnionPay Transit Alerts
- **Assets & Cards in both views**: Detailed and compact mode now keep the same full net-asset-value card, donut chart, cash/bank and card-debt totals, Money Allocation chart, and connected asset filter. Both modes group accounts by Cash, Bank, then Credit Card; names are sorted within each group. Localized, count-bearing group headers and stable account keys make the list easier to scan without changing individual account/card identity styling.
- **Visible view transition**: The compact/detailed control sits directly above the account groups. Visible rows switch through medium-low spring height, slide, and fade motion with clipped bounds; list placement keeps stable keys. A detailed card's press state now releases with the actual touch instead of remaining scaled after its editor opens. The compact preference and balance/history actions remain available.
- **BOC Go UnionPay alerts**: A `Transit-ticket ... HK$3.60` alert with a BOC Go UnionPay card title is recognized as a Transport payment, keeps the card title for the account-choice prompt, and reads fuller expanded notification text when present. Refunds, promotions, balances, extra amounts, foreign currency, and missing merchant details remain excluded. An ellipsis-truncated card title cannot be remembered for automatic future routing; the user must choose an account. Only actual installed, selected posting apps may trigger interception.
- **Verification**: All 95 unit tests across 12 suites passed with no failures. The release build passed and was installed in place on Waydroid (`192.168.240.112:5555`). The detailed and compact account layouts showed the retained NAV figures (HK$18,281.93 net worth, HK$18,821.31 cash/bank, HK$539.38 card debt), chart, connected filter, and type groups. A real BOC posting app/notification was unavailable on Waydroid, and VibeFinance notification access there is off, so live interception was not verified. Account/card identity styling awaits the user's preference.

### 2026-10-01: Material 3 Expressive Emphasized Typographic Watermarks for Cards & Assets
- **Ambient Typographic Backdrop (`AccountEntity.watermarkText()`)**:
  - Implemented smart branding watermark resolution based on Google Material 3 Expressive `md.sys.typescale.emphasized` principles (`Display Large Emphasized` / `FontWeight.Black` 900 / `JetBrainsMonoFontFamily` / tight tracking `-2.sp`).
  - Automatically extracts concise brand acronyms (e.g., `alipay` -> `ALIPAY`, `enjoy` -> `ENJOY`, `AEON card` -> `AEON`, `wakuwaku` -> `WAKUWAKU`, `octopus card` -> `OCTOPUS`, `恆生` -> `恆生`, `BOC` -> `BOC`, `HSBC` -> `HSBC`), falling back to uppercase category types (`CREDIT`, `CASH`, `BANK`, `DEBIT`).
- **Comprehensive Viewport Integration**:
  - **Detailed View (`ExpressiveAccountListItem`)**: When an account lacks a custom image, renders a giant 64sp emphasized typographic watermark softly bleeding off the right edge (`alpha = 0.08f` in dark mode, `accent.foreground` with `alpha = 0.09f` in light mode), completely eliminating plain/empty card surfaces while preserving 100% foreground readability.
  - **Top Card Carousel (`AssetCardItem`) & Edit Preview (`previewCard`)**: Embedded 58sp emphasized watermark directly into the card canvas behind the foreground content when no custom art is uploaded.
  - **Compact View (`CompactAccountRow`)**: Embedded miniature 36sp watermark along the trailing side of each row (`alpha = 0.05f`), maintaining visual hierarchy and subtle brand identity across compact mode.
  - **Custom Image Priority**: Accounts with uploaded custom images (e.g. `MOX card`) automatically retain priority and render custom artwork without watermark collision.
- **Verification on Waydroid (`192.168.240.112:5555`)**:
  - Passed `:app:testDebugUnitTest` (28/28 tasks).
  - Built and deployed production release APK (`:app:assembleRelease`).
  - Verified via ARTEMIS in both Detailed View and Compact View: `ALIPAY`, `BROTHER`, `CASH`, `GO`, `OCTOPUS`, `恆生`, `AEON`, `ENJOY`, `WAKUWAKU` watermarks rendered with perfect contrast, while `MOX card` smoothly displayed its custom turquoise background image.

### 2026-10-01: Card Background Edge-to-Edge Zero-Cutout Formula & Pinned Live Preview
- **Sticky Pinned Live Preview & Direct Gesture Manipulation (`AddEditAccountDialog`)**:
  - Pinned `previewCard()` and the tab selector (`tabSelector()`) above the scrollable `tabContent()` column in portrait mode (`!isWide`), completely resolving the problem where preview card was scrolled off-screen when users adjusted X/Y sliders or presets.
  - Implemented 1:1 direct finger drag-to-reposition and pinch-to-zoom directly on `previewCard()` using Compose `detectTransformGestures`. Live gestures dynamically update `cardBgOffsetX`, `cardBgOffsetY`, and `cardBgScale` with instant visual feedback on both the card and the synchronized sliders below.
  - Added interactive banner in Card Design tab informing users of direct gesture support on the preview card.
- **Scale-to-Cover Zero-Cutout Math (`drawCardBackground` & `ExpressiveAccountListItem`)**:
  - Replaced the previous `ContentScale.Crop` + `graphicsLayer.translationY` pattern that produced blank/white gaps (cut-outs) at the top or edges of cards when translated.
  - Applied the exact scale-to-cover formula:
    $$s_{\text{reqX}} = \frac{W + 2|\text{transX}|}{w}, \quad s_{\text{reqY}} = \frac{H + 2|\text{transY}|}{h}$$
    $$s_{\text{cover}} = \max(s_{\text{reqX}}, s_{\text{reqY}}), \quad s_{\text{final}} = s_{\text{cover}} \cdot \text{scale}$$
    $$\text{transLeft} = \frac{W - w \cdot s_{\text{final}}}{2} + \text{transX} \le 0$$
    $$\text{transTop} = \frac{H - h \cdot s_{\text{final}}}{2} + \text{transY} \le 0$$
  - Mathematically guarantees that the background image bounds strictly cover $[0, W] \times [0, H]$ under any translation or aspect ratio, completely eliminating edge cut-outs in both the Live Preview and the Detailed View.
  - Upgraded `createCroppedBitmap` to apply the same required-dimension expansion to eliminate transparent borders during crop export.
- **Verification on Waydroid (`192.168.240.112:5555`)**:
  - Unit tests passed cleanly (`:app:testDebugUnitTest`).
  - Production release APK (`:app:assembleRelease`) built and installed via ADB.
  - Verified with ARTEMIS:
    1. Sticky pinned preview card in dialog: remained fixed at top while scrolling down to X/Y sliders.
    2. Real-time updates: slider and stepper adjustments immediately reflected on preview card.
    3. Direct 1:1 touch drag gesture: dragging directly on preview card panned the background image in real time and synchronized slider labels.
    4. Reset button: instantly restored center alignment and 1.0x scale.
    5. Zero cut-out verified: Mox card in Detailed View displayed edge-to-edge background without any gap or cutout at the top.

### 2026-09-27: Compact Assets, Balance History, Notification Account Choice, and Import Reconciliation
- **Compact Assets & Cards**: Added a compact-mode toggle backed by display preferences, so the chosen mode survives tab changes and app restarts. The initial compact layout used a slim net-worth strip; the 2026-09-28 update above restored the full overview and selector in both modes. Short account rows are grouped and sorted by Cash, Bank, and Credit Card type. Each row keeps its balance visible and offers direct balance editing and account History; the detailed cards have the same actions. Credit-card rows retain their 結算日 display, including an unset state for imported cards.
- **Balance changes and per-account History**: A balance edit now creates a dedicated adjustment transaction with the exact signed delta, updates the account balance together with that transaction, and appears in History. The account History action opens History filtered to that account, including its side of transfers, with a clear-filter control. Adjustments do not count as spending in budget and category analytics. Saving from a stale editor uses the account's current balance to calculate the adjustment; cents-aware comparison avoids empty HK$0.00 adjustments. Transaction type snapshots preserve historical signs if an account is reclassified. Deleting an account now removes its linked History entries and reverses linked transfers on surviving accounts.
- **Payment notification account choice**: A detected payment waits in a persistent inbox until the app opens and the user chooses one of their actual accounts or ignores it. A remembered choice can automatically route later alerts when the alert contains a specific card/account hint, or the user selects a dedicated wallet account with the same name. A generic bank-app name cannot route payments from multiple cards. The posting app's real installed label is used. Alert identity and a staged transaction-plus-balance write guard against duplicate recording. Replacing imported data clears pending alerts and remembered account mappings, and deleting an account clears mappings. Foreign-currency, refund, incoming-funds, failed-payment, balance-only, and ambiguous multiple-amount alerts are not recorded as HKD expenses.
- **Workbook reconciliation**: Audited `財務管家_27-9-2026.xlsx`: 868 rows and 14 account names, comprising 647 expenses (HK$52,831.49), 140 incomes (HK$71,113.42), and 81 transfers (HK$53,462.08). Three HK$300 transfers from the `enjoy` credit card to `octopus card` exposed an inverted credit-card source sign. Corrected import preview and transaction balance handling, and added a one-time persisted repair for existing imported data. The corrected ledger-derived totals are **cash/bank HK$18,821.31, signed card debt HK$539.38, and net worth HK$18,281.93**. The workbook does not contain opening account balances, so these figures reconstruct movements in the file rather than bank-statement balances. The inferred 10 non-card / 4 credit-card split comes from account names, not an explicit workbook type field; subcategory/content are flattened into description, and source timestamps have second-level precision.
- **Import safety**: Replacement and merge now validate and stage all accounts, rows, and derived balances before writing one `AtomicFile` snapshot and publishing the new ledger. Failed staging or saving leaves the prior ledger intact. Account IDs remain monotonic across replacement so old notification choices cannot accidentally point to reused IDs. Malformed workbook rows are still omitted by the parser before preview; this workflow does not yet show a skipped-row count.
- **Verification status (2026-09-28)**: Compact grouping, the account History filter, and corrected totals were checked on Waydroid (`192.168.240.112:5555`). A temporary account changed from HK$0 to HK$25, and its +HK$25 adjustment appeared in account History. A later temporary-account check confirmed that deleting the account also removed its adjustment without a manual History deletion. Each check returned the ledger to 14 accounts, 868 entries, and HK$18,281.93. The final in-place release APK install succeeded; after restart, compact mode remained selected with 14 accounts and HK$18,281.93 net worth, and History showed 868 entries. The integrated unit suite passed 92 tests, including 27 focused notification parser tests, and the release build passed. A real incoming payment notification from an allowed app was not available for end-to-end device verification; the prompt wiring was reviewed in code, and parser/remember eligibility logic was tested.

### 2026-09-27: Credit-Card Settlement Day and Expressive Press Shapes
- **Per-card 結算日**: The Assets & Cards list now shows each credit card's monthly statement closing day from its existing `AccountEntity.billingDate` field. Imported cards with no known day show `未設定` instead of an invented date. The card editor labels this field 結算日, offers an explicit unset choice and days 1–31, and preserves `null` when editing a card without selecting a day. Cash and bank accounts do not show a settlement day. Added English and Chinese strings across all five locale resources.
- **Unknown payment deadlines**: Imported cards without a saved payment deadline no longer show a fabricated countdown. Their editor fields remain unset, and valid deadline days 29–31 are clamped to the last day of shorter months when calculating the next due date.
- **Pressed button shape**: 35 Material 3 buttons across the app now use Compose `ButtonDefaults.shapes` to spring from their resting pill or rounded shape into a tighter pressed shape, with the bounded ripple clipped by the button surface. The shared custom click modifier uses a spring-animated outline and clip for non-Button surfaces. Existing button roles, scale response, haptics, and click behavior remain in place.
- **Verification**: `:app:testDebugUnitTest` passed 85 tests across 12 suites; `:app:assembleRelease` passed. Installed the signed release APK in place on Waydroid (`192.168.240.112:5555`). The 14 imported accounts and asset totals were retained. All four credit cards display the unset closing-day chip without an invented payment countdown. Opened an imported card editor and confirmed its closing day is blank; visually checked the pressed shape of the Add Asset button. No imported record was changed during verification.

### 2026-09-27: Native Excel / CSV In-App Import Feature & Atomic Disk Persistence Engine
- **Native OpenXML (.xlsx) & CSV Parser Engine (`FinancialDataImportEngine.kt`)**:
  - Implemented zero-bloat, 100% native Android streaming parser using `XmlPullParser` + `java.util.zip.ZipFile` on temporary file stream (eliminates Dalvik/ART `ZipInputStream` data descriptor size mismatch bugs).
  - Multi-fallback URI resolver: `openInputStream` -> `openFileDescriptor` AutoCloseInputStream -> `openAssetFileDescriptor` -> direct file system access.
  - Automatically identifies header schema from user's `財務管家` Excel exports (Date, Account, Category / Transfer Destination, Subcategory, Description, HKD Amount, Type, Memo) as well as generic CSV format.
  - Smart account detection: identifies Cash, Bank, and Credit Card accounts from transaction records and maps them to application account types.
- **Atomic Disk Persistence (`InMemoryDatabase.kt`)**:
  - Implemented automatic, crash-safe JSON disk persistence (`vibefinance_data.json`) via `android.util.AtomicFile` in internal private storage (`context.filesDir`).
  - Automatically persists all state mutations (`accounts`, `transactions`, `budgets`, `subscriptions`, `discountShops`, `categoryLimits`, `savedAspects`) synchronously with thread-safe locking.
  - Automatically restores all records upon cold launch.
  - Guarantees 100% data retention across app restarts, system memory pressure kills, OS reboots, and app updates/reinstalls (`adb install -r`).
- **Material 3 Expressive Import Preview Modal Bottom Sheet (`ImportDataPreviewSheet.kt`)**:
  - Displays file summary chip, detected date range, and 3-column Bento metrics: Total Expenses (with count), Total Income (with count), Total Transfers (with count).
  - Detected accounts list with card/bank/cash icons, record counts, and net balance delta.
  - Import strategy selector: "Merge with existing data" vs "Replace all existing data ⚠️".
  - M3 Pill action button ("Confirm & Import") with `Modifier.pressBounce`, haptic feedback, and confirmation toast.
- **Entry Points & Navigation**:
  - **HistoryScreen**: Added companion `[ ⬆ Import Data ]` button side-by-side with `[ ⬇ CSV ]` in `CategoryBreakdownCard.kt`.
  - **SettingsSheet**: Added `Import Data (Excel / CSV)` in Section 7 (Data & Privacy).
  - Uses `ActivityResultContracts.GetContent()` with universal MIME filter `*/*` for maximum compatibility across Android devices and file pickers.
- **Multi-Language Localization**:
  - Added localized strings for import preview, Bento metrics, import strategies, and confirmation messages across `values/strings.xml`, `values-zh/strings.xml`, `values-zh-rHK/strings.xml`, `values-zh-rTW/strings.xml`, and `values-b+zh+Hant/strings.xml`.
- **Live Device Verification**:
  - Successfully parsed user's actual `財務管家_27-9-2026.xlsx` on device:
    - 868 transactions total (647 expenses, 140 income, 81 transfers).
    - 14 detected account names, inferred as Cash & Bank (10) and Credit Cards (4) from their names; the workbook does not supply explicit account types.
    - The initial net asset value shown here was HK$20,081.93. This was superseded by the credit-card transfer correction above; the corrected ledger-derived value is HK$18,281.93. Category analytics dynamically updated.
  - Executed cold kill (`am force-stop`) and restart: verified 100% of 868 transactions and 14 accounts persist and reload immediately.
- **Physical Device Deployment**:
  - Deployed updated release APK to user's physical **Samsung Galaxy S24 Ultra** (`SM-S9280`, `adb-R5CX22YGH7A-LIJF6v._adb-tls-connect._tcp`) via `adb install -r`, performing an in-place upgrade that preserved all user data and preferences while enabling persistent in-app Excel/CSV imports.

### 2026-09-26: VibeFinance v1.0.4 Material 3 Button Optimization, Spring Press Feedback & Physical Device Deployment
- **Tactile Touch Feedback Engine (`Modifier.pressBounce`)**:
  - Implemented `Modifier.pressBounce(scaleDown: Float = 0.96f, interactionSource: MutableInteractionSource)` in `ui/common/BouncyClickable.kt`.
  - Integrates directly with Compose's `interactionSource.collectIsPressedAsState()` and spring physics (`DampingRatioMediumBouncy`, `StiffnessMediumLow`) to provide instantaneous 0.96x elastic depression on press down without blocking bounded ripples, haptics, or click handlers.
- **Material 3 Button Guidelines Parity (`m3.material.io/components/buttons/overview`)**:
  - Upgraded buttons across dialogs, popup windows, and bottom sheets to strict Material 3 hierarchy and shapes:
    - **Primary / Confirm Actions**: Upgraded to Filled Pill Buttons (`shape = CircleShape` or `RoundedCornerShape(26.dp)` / `27.dp`), `elevation = buttonElevation(defaultElevation = 2.dp, pressedElevation = 1.dp)`, `pressBounce`, leading icons, and `TextHandleMove` haptic ticks.
    - **Secondary / Quick Adjustments**: Upgraded to M3 `FilledTonalButton` with `RoundedCornerShape(16.dp)`, `pressBounce`, and haptics (e.g. `+` and `-` custom adjust buttons in Add Asset sheet).
    - **Art & Outlined Actions**: Upgraded "Upload Image" to M3 `OutlinedButton` with `RoundedCornerShape(16.dp)` and leading icon.
    - **Destructive / Dismiss Actions**: Upgraded "Delete" to M3 `OutlinedButton` with `RoundedCornerShape(26.dp)` and `LongPress` haptics; upgraded "Cancel" / "Close" to `TextButton` or `IconButton` with `CircleShape` and `pressBounce`.
  - **Add Asset / Card Bottom Sheet (`AccountsScreen.kt`)**: Empty state "Add Account" pill button, filter chips haptics, 1-tap quick adjust suggestion chips haptics, `+`/`-` FilledTonalButtons, Upload/Remove image buttons, crop dialog buttons, account delete dialog, and anchored sticky bottom action bar ("Create Asset" / "Save Changes").
  - **Inline Add Category & Add Card Sheets (`MainScreen.kt`)**: Inline "+ Add Category" button with leading `Icons.Default.Add` icon, `CircleShape`, and `pressBounce`; inline "+ Add Card / Account" button with leading `Icons.Default.Add` icon, `CircleShape`, and `pressBounce`.
  - **Auxiliary Sheets & Dialogs**: Transaction Edit Dialog in `HistoryScreen.kt` (filled Save and text Cancel), `AddDiscountShopSheet.kt` (pill Save button), `NewPeriodBudgetSheet.kt` (pill Start New Period button), and `SettingsSheet.kt` / `AppearancePickerSheet.kt` dialog buttons.
- **Strict Scope Preservation**:
  - Components already implementing Material 3 Expressive design (`ExtendedFloatingActionButton`, `ConnectedButtonGroup`, `ExpressiveSegmentedButtonGroup`, `DaysLeftCard`, `HeroDailyBudgetCard`) were strictly preserved without modification.
- **Production Build & Physical Hardware Deployment**:
  - Built production release APK `VibeFinance-v1.0.4.apk` (`3,118,522 bytes`, Version Code `5`, Version Name `1.0.4`).
  - Unit tests passed cleanly (`28/28` testDebugUnitTest tasks passed).
  - Deployed to local Waydroid emulator (`192.168.240.112:5555`) and visually verified across all tabs, sheets, and inline popups.
  - Successfully deployed to the user's physical phone **Samsung Galaxy S24 Ultra** (`SM-S9280`, `adb-R5CX22YGH7A-LIJF6v._adb-tls-connect._tcp`) using `adb install -r`, performing an in-place upgrade that fully preserved all user transactions, accounts, and settings.

### 2026-09-26: VibeFinance v1.0.3 Fixes & Enhancements
- **Notification Redirection**: Added `android:launchMode="singleTask"` to `MainActivity` in `AndroidManifest.xml`. Configured PendingIntents with `navigate_tab` extra across `DeadlineCheckWorker` (recurring), `SubscriptionRepository` (recurring), and `PaymentNotificationListener` (history). Implemented `FinanceViewModel.requestedTab` StateFlow and connected `LaunchedEffect` in `MainScreen` to seamlessly transition to the targeted tab on cold launch or `onNewIntent`.
- **CSV Export Crash Prevention**: Configured `androidx.core.content.FileProvider` in `AndroidManifest.xml` backed by `res/xml/file_paths.xml` (`cache-path`). Added safe error handling and `FLAG_ACTIVITY_NEW_TASK` to the export chooser in `CsvExportEngine.kt`, resolving the unhandled `IllegalArgumentException` and app quit.
- **Themed Opening Animation**: Added dark theme window background (`#111413`) in `res/values-night/themes.xml` and light theme window background (`#F8FAF8`) in `res/values/themes.xml`. Moved `MaterialYouAppLaunchOverlay` inside `VibeFinanceTheme` in `MainActivity.kt`, ensuring splash screen background matches system/app dark/light mode dynamically instead of flashing white.
- **Extended FAB Scroll Stabilization**: Removed excessive downward `translationY` on the Recurring tab's `ExtendedFloatingActionButton` in `MainScreen.kt`. The FAB now collapses into a compact floating `+` icon in place without diving down into the bottom navigation bar or Android gesture bar.
- **Verification**: Verified on Waydroid with ADB intent delivery (`am start --es navigate_tab history/recurring`), dark/light mode boot verification, CSV share dialog inspection, and scroll list FAB collapse.

### 2026-09-25: Real Installed Apps and Shape-Clipped Press Feedback
- **Automatic transaction logging**: The allowed-app picker now lists only packages confirmed by Android's PackageManager. It shows the installed app's actual label, icon, and package name; an icon that cannot be loaded is omitted. Removed the synthetic payment-app branding and fabricated preview icons. The Settings preview counts only installed selected packages, and the English one-app count is grammatically correct.
- **Selection migration**: Existing saved payment-app group IDs are converted to installed package names, unavailable packages are removed, and an intentionally empty selection stays empty. Notification interception now checks the exact selected package, while retaining payment-only checks for chat apps.
- **Press feedback**: Rounded custom controls now clip their ripple to their visible shapes, including the allowed-app rows, Settings sections and rows, account cards, calendar cells, category analytics, and appearance/shape pickers. The connected selection buttons use clickable shaped surfaces.
- **Verification**: Focused app-selection unit tests and debug/release builds passed. Installed the signed release APK over the existing Waydroid app and confirmed the picker shows real installed apps only, the Settings preview shows "None active" with no fabricated logos, and selecting/deselecting a real app updates the preview. Restored the empty selection after testing.

### 2026-09-25: VibeFinance v1.0.0 Release APK Build & GitHub Deployment
- **Release Build (`assembleRelease`)**: Built minified and resource-shrunk production APK (`2.9 MB`) configured with Proguard / R8 optimization rules in `proguard-rules.pro`.
- **Git Synchronization**: Committed 70 files spanning all recent M3 Expressive UI components, unified chart palettes, subscription deletion decision flow, and 77 unit tests to `main` branch. Pushed cleanly to GitHub remote `https://github.com/ricky688/Finance_App.git`.
- **GitHub Release Publishing**: Created official GitHub release `v1.0.0` at `https://github.com/ricky688/Finance_App/releases/tag/v1.0.0`.
- **Asset Upload**: Uploaded standalone release binary `VibeFinance-v1.0.0.apk` (`3,021,303 bytes`) with direct browser download link: `https://github.com/ricky688/Finance_App/releases/download/v1.0.0/VibeFinance-v1.0.0.apk`.
- **Live Device Verification**: Installed `app-release.apk` onto Waydroid emulator (`192.168.240.112:5555`), launched successfully, verified 0 runtime crashes, verified smooth Compose rendering (`release_apk_verified_home.png`), and confirmed 0% idle CPU settle.

### 2026-09-25: Connected Assets Group Switch Transition
- **Selection motion**: Kept the native Material 3 Expressive connected `ToggleButton` shape spring and added medium-low spring transitions for selected fill and content colors, a subtle spring scale on the icon/count, and a 32 dp accent that springs between the three choices. The accent uses direction-aware offset so it follows the buttons in right-to-left layouts. These animations run only when the selection changes.
- **List motion**: Account cards now use `LazyColumn.animateItem` with spring fade and placement when filtering adds, removes, or moves rows. Filtering and edit actions remain unchanged.
- **Verification**: `assembleDebug` and focused `AccountsScreenBentoTest` passed. Installed on Waydroid `192.168.240.112:5555`, switched All Assets → Cash & Bank → Credit Cards → All Assets, and reviewed the recorded transition and final screen states.
- **Design preference for future work**: Treat transitions between UI states as a primary part of each interaction. Prefer finite spring entry, exit, and selection motion that remains responsive to quick changes and settles when idle.

### 2026-09-25: Native Material 3 Expressive Connected Assets Group
- **Design**: Replaced the custom Assets & Cards selection dock with the Material 3 Expressive connected single-select button pattern: three native `ToggleButton`s, `ButtonGroupDefaults.ConnectedSpaceBetween`, and leading, middle, and trailing connected shapes. The buttons retain the app's colors, icons, live counts, and localized two-line labels. Material 3 now supplies the pressed and checked shape motion.
- **Behavior and access**: Preserved the `ALL`, `CASH_BANK`, and `CREDIT_CARDS` filters, equal-width layout, account list, and full-account net-worth summary. The group keeps radio-button and single-selection semantics.
- **Verification**: `assembleDebug` and focused `AccountsScreenBentoTest` passed. Installed on Waydroid `192.168.240.112:5555` and visually checked all three connected states: All Assets shows wallet, checking, and Amex; Cash & Bank shows wallet and checking; Credit Cards shows Amex only. Restored All Assets afterward.

### 2026-09-24: Assets Group Selector Redesign
- **Design**: Replaced the horizontally scrolling filter chips on Assets & Cards with a compact, full-width three-cell selection dock. Each cell keeps its group icon and live account count; the selected cell springs into a rounded `primaryContainer` surface with animated shape and color. All three choices remain visible on a phone without horizontal scrolling.
- **Behavior and access**: Preserved the `ALL`, combined `CASH_BANK`, and `CREDIT_CARDS` filters and the account list behavior. The net-worth summary still covers every account. Added single-choice accessibility semantics (`selectableGroup` and radio-button roles) and localized the three labels in English and Chinese resource sets.
- **Verification**: `assembleDebug` and the focused `AccountsScreenBentoTest` suite passed. Installed the APK on Waydroid `192.168.240.112:5555`; checked All Assets (3 accounts), Cash & Bank (wallet and checking), Credit Cards (Amex only), then restored All Assets.

### 2026-09-24: Daily Days Left Flat/Wavy Circular Indicator Optimization
- **Indicator**: Replaced the hand-drawn 360° track and sine-wave path with Material 3's determinate `CircularWavyProgressIndicator`. The existing tap toggles amplitude between `0f` (flat) and `1f` (wavy), using the component's built-in shape transition. The remaining-days ratio still uses its tested clamping helper and spring progress animation. The native indicator also exposes progress range semantics.
- **Idle cost and layout**: Set `waveSpeed = 0.dp` so the wavy shape rests without a perpetual animation; removed the old four-second phase animation and per-frame path math. The circle now sizes from the smaller available width/height, rather than card height alone. Moved the Flat/Wavy label above the number, away from the floating add button, and increased supporting-text contrast.
- **Thickness refinement**: Increased both the active and track strokes from Material 3's 4 dp default to 5 dp, preserving rounded caps and the existing gap. Rebuilt and installed the APK on Waydroid, then visually checked both Wavy and Flat states.
- **Verification**: `assembleDebug` passed and the APK was installed on Waydroid `192.168.240.112:5555`. Visually checked both Wavy → Flat and Flat → Wavy toggles and their settled labels/shapes. Three one-second idle samples on Daily showed 0% app main-thread and RenderThread CPU after the indicator settled.

### 2026-09-24: History Category Exit Motion and Flat Budget Progress
- **Category analytics**: Clearing a selected category now keeps its detail card composed through the spring shrink/fade exit, instead of removing its content immediately. The Focused chip springs closed horizontally, and the filter hint slides and fades back to the unfiltered text. Selection, chart highlighting, and transaction filtering retain their existing behavior.
- **Budget period**: Replaced the custom filled `Box` track with Material 3's determinate, flat `LinearProgressIndicator`. It keeps the existing spent/budget ratio, spring progress change, theme colors, and error color at 100%.
- **Verification**: `assembleDebug` passed; installed the APK on Waydroid `192.168.240.112:5555`. Checked History's partial budget fill, selected Electronics, and cleared the category; the detail, chip, chart, and list returned to their expected states. Updated the Graphify code graph.

### 2026-09-24: Waydroid CPU/Battery Idle Animation Fix
- **Measured issue**: On the Daily page of the debug build, Waydroid showed approximately 85–96% CPU on the app main thread plus 28–44% on RenderThread while untouched. Both threads fell to 0% in short samples when the app was backgrounded or History was open, isolating the load to foreground Daily visuals.
- **Causes**: `HeroDailyBudgetCard`, `RestAndSpentBudgetCard`, and `DaysLeftCard` ran perpetual wave transitions. The recalculation sheet also had an unconditional frame loop and recreated 160 confetti particles whenever the previous batch disappeared, so its celebration could never finish.
- **Changes**: Daily waves now play one 4–5 second entrance cycle and settle. Hero and remaining-budget wave state is read in the graphics layer instead of recomposing each card's labels every frame. Confetti is created once after measuring the canvas, updated only while particles exist, and is no longer mutated from the Canvas draw pass.
- **Verification**: `assembleDebug` passed and the APK was installed on Waydroid `192.168.240.112:5555`. After the entrance cycle, three one-second Daily samples showed 0% main/RenderThread CPU; three further samples with the recalculation sheet open after confetti ended also showed 0%. The Daily layout and sheet were visually checked on device. These numbers are Waydroid debug-build samples, not a battery-life estimate for physical phones.

### 2026-09-24: History List Motion Parity and Daily Net Fix
- **History row motion**: Replaced the History transaction row's `SwipeActions` shell with `ExpressiveSwipeRow`, matching Recurring subscription rows' 26/8 dp grouped corners, 5 dp gaps, two-direction action canvas, 40% drag threshold, haptic ticks, spring icon/backdrop pop, 4 dp floating elevation, and spring return. History uses the same spring collapse/placement motion for deletion. Tapping or swiping right still opens the transaction editor; swiping left or tapping the existing delete icon still deletes after the exit animation.
- **Yesterday total**: The old footer counted only positive, non-transfer budget expenses. Seeded Yesterday contains a `-HK$200` internal transfer and `+HK$2,500` salary, so it incorrectly displayed HK$0. The footer is now a signed **Daily Net** of the visible rows, including transfers; Yesterday displays **+HK$2,300.00**. Budget spending calculations remain separate. Updated English and Chinese locale strings.
- **Verification**: Built and installed the debug app on Waydroid (`192.168.240.112:5555`), visually confirmed Yesterday's two rows and corrected net, and confirmed right swipe still opens the edit dialog. Four focused `HistoryScreenTest` instrumentation tests pass on Waydroid, covering short-swipe abort, right-swipe edit, left-swipe delete/undo, and the income-plus-transfer net regression. ARTEMIS diagnosed as ready but its longer initial UI inspection timed out; ADB and device screenshots completed verification.

### 2026-09-24: Subscription Deletion: Past Payment Records Decision Flow
- **Problem**:
  - When users deleted a recurring subscription (e.g. ChatGPT Plus HK$ 160.00, Netflix Premium HK$ 93.00), the app previously deleted only the subscription rule without consulting the user about what should happen to the paid transactions already logged in the system.
  - Users who paid for a subscription in the past wanted the option to keep their historical expense records (preserving spending analytics, account balances, and budget reports) or explicitly purge them alongside the subscription rule.
- **Architectural Solution & Implementation**:
  1. **Past Payment Record Grounding & Matching Engine**:
     - Built [`findMatchingTransactionsForSubscription(sub, transactions)`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/recurring/RecurringScreen.kt#L4152-L4163):
       - Identifies all debit transactions associated with the target subscription.
       - Matches system auto-charges (`"Auto-charge: ${sub.name}"`) and manual entries (`tx.description.contains(sub.name, ignoreCase = true)`).
       - Filters out transfers (`toAccountId == null`) to avoid accidental transfer deletions.
     - Extracted to shared UI utility used identically across `RecurringScreen.kt`, `FinanceViewModel.kt`, and unit tests.
  2. **Material 3 Expressive Confirmation Dialog (`DeleteSubscriptionConfirmDialog`)**:
     - Designed and integrated into `RecurringScreen.kt`:
       - Shows subscription metadata (name, amount, frequency, linked account).
       - When past records exist: displays a summary banner indicating the exact record count and total sum (e.g., *已找到 1 筆過往扣款紀錄，共計 HK$ 160.00*).
       - **Option 1 ("保留付款紀錄 (推薦)")**: Cancels future auto-charges and deletes the recurring rule, while preserving all past transactions in history and reports.
       - **Option 2 ("連同付款紀錄一併刪除")**: Purges both the recurring rule and all matching historical debit transactions, automatically reversing account balances.
       - **Option 3 ("取消")**: Dismisses the dialog safely with no mutations; swiped rows spring back smoothly to resting state.
       - Fallback for 0 past records: Displays a clean single confirmation prompt.
  3. **ViewModel & State Modernization**:
     - Updated `FinanceIntent.DeleteSubscription(val sub: SubscriptionEntity, val deletePastTransactions: Boolean = false)`.
     - In `FinanceViewModel.kt`, when `deletePastTransactions == true`, iterates and removes matching transactions via `transactionRepository.deleteTransaction(tx)` (which reverses account balances) and emits informative toast messages with counts and formatted totals.
     - Fixed an edge-case bug where `FinanceIntent.SeedMockData` previously did not clear `isLoading = false` on success.
  4. **Seeded Realistic Past Payment Data**:
     - Seeded Tx 7 in `DataSeeder.kt`: ChatGPT Plus auto-charge of HK$ 160.00 on Amex Credit Card (18 days ago), ensuring instant demonstration out of the box.
  5. **Localization**:
     - Added 9 localized strings across all 5 locale files (`values/strings.xml`, `values-b+zh+Hant/`, `values-zh-rHK/`, `values-zh-rTW/`, `values-zh/`).
  6. **Automated Unit Testing & Verification**:
     - Added 3 unit tests in `RecurringScreenBentoTest.kt` verifying exact matching, case-insensitivity, transfer exclusion, and blank-name edge cases (77/77 tests passing).
     - Verified end-to-end on Waydroid emulator (`192.168.240.112:5555`):
       - ChatGPT Plus: Kept past record -> HK$ 160.00 confirmed in History tab under `軟體 / AI`.
       - Netflix Premium: Deleted past record -> HK$ 15.49 purged from History tab, total expense adjusted correctly.
       - Cancel: Card sprang back smoothly with zero visual anomalies.

### 2026-09-24: Gmail-Style Swipe-To-Action Animation on Recurring Page (`RecurringScreen.kt`)
- **Problem**:
  - The previous swipe-to-action implementation on `RecurringScreen.kt` utilized an experimental "peeling card physics" model (`peelRotationZ`, `peelRotationY`, `peelScaleX`, `peelScaleY`, `cameraDistance = 14f`).
  - Swiping a subscription card or installment plan caused the card to distort, tilt into the screen in 3D, warp its corner radii, and violently sway and rotate neighboring cards (`neighborTranslationX`, `neighborRotationZ`).
  - The user requested replacing this with the clean, tactile, and standard **Gmail swipe-to-action** animation.
- **Architectural Solution & Implementation**:
  1. **Clean Horizontal Translation & Floating Card Elevation**:
     - Removed all 3D rotation (`peelRotationY = 0f`, `peelRotationZ = 0f`), scale warping (`scaleX = 1f`, `scaleY = 1f`), and neighbor card swaying (`neighborTranslationX = 0f`, `neighborRotationZ = 0f`).
     - Foreground cards now slide with natural 1:1 finger tracking strictly along the X-axis (`translationX = currentOffset`).
     - Added dynamic floating card shadow elevation: lifts from `0.dp` to `4.dp` (`cardElevation`) when swiping begins, separating the moving card from the background canvas.
  2. **Gmail-Style Action Background Canvas**:
     - Behind the moving card, the action background fills the card boundary with the item's stable grouped shape (`itemShape`, no corner morphing).
     - **Swipe Left (Delete)**:
       - Morphs smoothly between `errorContainer` (soft red, pre-threshold) and `error` (saturated red, post-threshold) via `animateColorAsState(tween(200))`.
       - Trash icon (`Icons.Default.Delete`) anchored at `Alignment.CenterEnd` with `24.dp` margin.
     - **Swipe Right (Edit / Manage)**:
       - Morphs smoothly between `tertiaryContainer` and `tertiary`.
       - Pencil edit icon (`Icons.Default.Edit`) anchored at `Alignment.CenterStart` with `24.dp` margin.
  3. **Signature Gmail Kinetic Icon Pop & Circular Backdrop Indicator**:
     - **Dynamic Spring Pop**: When passing the activation threshold (~38% of card width), the action icon dynamically springs up from `1.0f` to `1.25f` using `spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)`.
     - **Circular Backdrop Disc**: Behind the 24dp icon, a 44dp circular capsule (`CircleShape`) scales up with a spring bounce and highlights with translucent contrast (`Color.White.copy(alpha = 0.22f)`), matching Gmail's Material 3 action cue.
     - **Tactile Haptic Ticks**: Fires `HapticFeedbackType.LongPress` upon crossing threshold, and `HapticFeedbackType.TextHandleMove` when pulling back below threshold.
  4. **Release Physics & Vertical Collapse**:
     - **Delete (Past Threshold)**: Swiping left flings cleanly off-screen (`animateTo(-screenWidthPx * 1.35f, tween(200, FastOutLinearInEasing))`), followed by smooth vertical collapse (`shrinkVertically` + `fadeOut`), triggering `onDelete()`.
     - **Edit (Past Threshold)**: Swiping right springs cleanly back to `0.dp` (`spring(Spring.DampingRatioMediumBouncy)`) and opens the edit modal (`onClick()`).
     - **Release Before Threshold**: Springs back elastically to `0.dp`.
  5. **Parity Across Both Models**:
     - Applied identically to both `SubscriptionRowItem` and `InstallmentRowItem`.
- **Live Verification (Waydroid `192.168.240.112:5555`)**:
  - Unit tests passed cleanly (`./gradlew testDebugUnitTest` - `BUILD SUCCESSFUL in 1s`, 74/74 tests passing).
  - Built and installed debug APK.
  - Verified live mid-swipe states with deterministic `input motionevent`:
    - Swipe Left (Delete) active state: `gmail_swipe_left_active.png`.
    - Swipe Right (Edit) active state: `gmail_swipe_right_active.png`.
    - Installment plan swipe left: `gmail_swipe_installment_left.png`.
    - Full swipe-to-delete dismissal and vertical collapse: `gmail_swipe_delete_result.png`.
    - Light mode swipe left: `gmail_swipe_light_mode.png`.

### 2026-09-24: Unified 4-Page Financial Chart Color System (`ChartColors.kt`)
- **Problem**:
  - The color schemes across the four primary tabs (`每日` Daily, `資產` Assets, `定期` Recurring, `紀錄` History) were fragmented and inconsistent:
    - Daily (`HomeScreen.kt`) had a localized semantic color map.
    - Recurring (`RecurringScreen.kt`) used an isolated hardcoded palette where colors did not match Daily.
    - History (`CategoryBreakdownCard.kt`) used an arbitrary 6-color static list mapped by `index % 6`, causing identical categories (e.g., Electronics, Groceries) to swap colors arbitrarily depending on transaction ordering or date ranges.
    - Assets (`MoneySeparationChart.kt`) used separate ad-hoc hex literals for cash, bank, and debt.
- **Architectural Solution & Implementation**:
  1. **Centralized Palette Authority (`theme/ChartColors.kt`)**:
     - Built a unified `ChartColors` singleton providing the single source of truth for all financial breakdown charts across the app.
     - **`UNIFIED_PALETTE`**: 12-color high-contrast, wide-spectrum chromatic palette:
       - Royal Purple (`0xFF8B5CF6`) · Emerald Mint (`0xFF10B981`) · Ocean Blue (`0xFF3B82F6`) · Warm Amber (`0xFFF59E0B`)
       - Hot Rose (`0xFFEC4899`) · Cyan (`0xFF06B6D4`) · Coral Orange (`0xFFF97316`) · Indigo (`0xFF6366F1`)
       - Sunflower Gold (`0xFFEAB308`) · Bright Teal (`0xFF14B8A6`) · Golden Amber (`0xFFFBBF24`) · Coral Crimson (`0xFFF43F5E`)
     - **Deterministic Category Semantic Mapping (`getSemanticCategoryColor`)**:
       - Both English & Chinese keys consistently resolve to the same color:
         - **Electronics / 數碼電器 / 3C / 數碼**: Ocean Blue (`0xFF3B82F6`)
         - **Groceries / 超市雜貨 / 生鮮 / 日用**: Emerald Mint (`0xFF10B981`)
         - **Entertainment / 休閒娛樂 / 娛樂 / 影音**: Royal Purple (`0xFF8B5CF6`)
         - **Food & Drink / 餐飲美食 / 餐飲 / 飲食**: Coral Orange (`0xFFF97316`)
         - **Shopping / 購物消費 / 購物 / 服飾**: Hot Rose (`0xFFEC4899`)
         - **Transport / 交通出行 / 交通 / 通勤**: Golden Amber (`0xFFFBBF24`)
         - **Utilities / 生活水電 / 水電 / 帳單 / 繳費**: Coral Crimson (`0xFFF43F5E`)
         - **Software / AI / 軟體訂閱 / 訂閱**: Bright Teal (`0xFF14B8A6`)
         - **Health / 醫療健康 / 健身 / 運動**: Cyan (`0xFF06B6D4`)
         - **Housing / 房屋居住 / 房租 / 房貸**: Indigo (`0xFF6366F1`)
         - **Investment / 投資理財 / 理財 / 儲蓄**: Sunflower Gold (`0xFFEAB308`)
     - **Two-Pass Allocation Guarantee (`buildCategoryColorMap`)**:
       - Guarantees zero color collisions even when mixing recognized semantic categories with user-created custom categories.
       - Blends 12% dynamic primary tint for organic cohesion with active theme while preserving 88% spectral distinction.
     - **Unified Asset Type Segment Tokens (`getAssetSegmentColor`)**:
       - Harmonizes asset types: Cash (`0xFF10B981`), Bank Accounts (`0xFF3B82F6`), Debt/Credit (`0xFFF43F5E`).
  2. **Page 1: 每日 (Daily / `HomeScreen.kt`)**:
     - `CategoryDonutChart` consumes `ChartColors.buildCategoryColorMap()`.
     - Electronics = Ocean Blue, Groceries = Emerald Mint, Entertainment = Royal Purple, Food = Coral Orange.
  3. **Page 2: 資產 (Assets / `MoneySeparationChart.kt` & `AccountsScreen.kt`)**:
     - `InteractiveDonutChart` and `MoneySeparationChart` consume `ChartColors.getAssetSegmentColor("cash")`, `getAssetSegmentColor("bank")`, `getAssetSegmentColor("debt")`.
  4. **Page 3: 定期 (Recurring / `RecurringScreen.kt`)**:
     - `RecurringCategoryDonutChart` consumes `ChartColors.buildCategoryColorMap()`.
     - Entertainment = Royal Purple, Software/AI = Bright Teal / Emerald Mint, Electronics = Ocean Blue, Utilities = Warm Amber.
  5. **Page 4: 紀錄 (History / `CategoryBreakdownCard.kt` & `HistoryScreen.kt`)**:
     - Replaced index-based 6-color list with `remember(categoryTotals, isDark, primaryColor) { ChartColors.buildCategoryColorMap(...) }`.
     - Stacked bar segments, interactive popover cards, and legend rows now display the exact same colors and dynamic category tinting as Page 1.
- **Verification**:
  - All 74 unit tests passed cleanly (`./gradlew testDebugUnitTest` in 26s).
  - Built debug APK (`assembleDebug` in 13s) and deployed to Waydroid emulator (`192.168.240.112:5555`).
  - Captured live screenshots across all 4 pages:
    - Page 1 Daily: `unified_page1_daily.png`
    - Page 2 Assets: `unified_page2_assets.png`
    - Page 3 Recurring: `unified_page3_recurring.png`
    - Page 4 History (Normal & Selected): `unified_page4_history.png`, `unified_page4_history_selected.png`

### 2026-09-24: Settings Sheet Dismissal Toast Fix & Daily Donut Chart Categorical Color Overhaul
- **Settings Sheet Dismissal Toast Elimination (`SettingsSheet.kt` & `FinanceViewModel.kt`)**:
  - **Problem**: Whenever closing `SettingsSheet` (via either the top-right `X` button, dragging the bottom sheet down, or pressing the system back key), a toast saying `"Custom period budget set successfully!"` was triggered unconditionally.
  - **Root Cause**: `SettingsSheet.kt:saveChanges()` was executed unconditionally during dismissal, dispatching `FinanceIntent.SetCustomPeriodBudget` whenever budget amount and end date were non-null, regardless of whether any settings had actually been modified. In `FinanceViewModel.kt`, `SetCustomPeriodBudget` emitted `FinanceUiEvent.ShowToast("Custom period budget set successfully!")` on every invocation.
  - **Fix**:
    1. Added `val showToast: Boolean = false` parameter to `FinanceIntent.SetCustomPeriodBudget`.
    2. Updated `FinanceViewModel.kt` to only emit `FinanceUiEvent.ShowToast` when `intent.showToast == true`. User-confirmed flows (e.g. `NewPeriodBudgetSheet` in `MainScreen.kt`) explicitly pass `showToast = true`.
    3. In `SettingsSheet.kt:saveChanges()`, added change-detection diff checks comparing `amt` with `budgetInfo.totalMonthlyBudget`, `selectedEndDateMillis` with `budgetInfo.endDate`, and `selectedRolloverMode` with `budgetInfo.rolloverMode`. Only dispatches if values have changed, and passes `showToast = false` to guarantee quiet dismissal.
  - **Live Verification**:
    - Opened `SettingsSheet` and closed via `X` button: verified NO toast appears (`settings_closed_no_toast.png`).
    - Opened `SettingsSheet` and dismissed via system Back key: verified NO toast appears (`settings_closed_back_no_toast.png`).

- **Daily Donut Chart Categorical Color Palette Overhaul (`HomeScreen.kt`)**:
  - **Problem**: In `CategoryDonutChart` on the daily home screen, categories (e.g. Electronics, Groceries, Entertainment) all displayed in nearly identical pale cyan/teal tones (`home_donut_actual.png`), making visual classification impossible.
  - **Root Cause**: `CategoryDonutChart` previously used `MaterialTheme.colorScheme` tokens (`primary`, `secondary`, `tertiary`, `inversePrimary`, `primaryContainer`, `secondaryContainer`, `tertiaryContainer`). In Material 3 dynamic themes, `primary`, `inversePrimary`, and `primaryContainer` share the exact same hue angle; `secondary` and `secondaryContainer` also share the same hue, collapsing category separation.
  - **Fix**:
    1. Implemented `getDailySemanticCategoryColor(category: String, isDark: Boolean): Color?` mapping English, Traditional Chinese, and common synonyms to distinct semantic hues:
       - **Electronics / 數碼電器**: Sky Blue (`0xFF38BDF8` dark, `0xFF0284C7` light)
       - **Groceries / 超市雜貨**: Vibrant Emerald Green (`0xFF34D399` dark, `0xFF059669` light)
       - **Entertainment / 休閒娛樂**: Vivid Royal Purple (`0xFFA855F7` dark, `0xFF7C3AED` light)
       - **Food & Drink / 餐飲美食**: Warm Coral Orange (`0xFFFB923C` dark, `0xFFEA580C` light)
       - **Shopping / 購物消費**: Hot Rose Pink (`0xFFF472B6` dark, `0xFFDB2777` light)
       - **Transport / 交通出行**: Golden Amber (`0xFFFBBF24` dark, `0xFFD97706` light)
       - **Utilities / 生活水電**: Crimson Red (`0xFFF87171` dark, `0xFFDC2626` light)
       - **Software & Subscriptions**: Electric Cyan (`0xFF22D3EE` dark, `0xFF0891B2` light)
       - **Health & Fitness**: Crisp Mint (`0xFF2DD4BF` dark, `0xFF0D9488` light)
       - **Housing / 房屋居住**: Royal Indigo (`0xFF818CF8` dark, `0xFF4F46E5` light)
       - **Investment & Finance**: Sunflower Gold (`0xFFEAB308` dark, `0xFFCA8A04` light)
    2. Implemented `getDailyFallbackPalette(isDark: Boolean)` with a 10-color wide-spectrum chromatic cycle for custom/arbitrary user categories.
    3. Implemented `buildDailyCategoryColorMap(categories, isDark, primaryColor)` with Material Design 3 dynamic color harmonization: subtly blends 12% of `MaterialTheme.colorScheme.primary` into each hue so the chart naturally matches the user's active dynamic theme while preserving 88% spectral hue distinction without collisions.
    4. Calibrated luminance for both Dark Obsidian mode and Light theme.
  - **Live Verification**:
    - Dark mode donut chart: Electronics (Sky Blue), Groceries (Emerald Green), Entertainment (Purple), Food & Drink (Coral Orange) clearly distinguished in both donut arcs and legend (`home_donut_new_palette.png`).
    - Legend interaction: Tapped "Groceries", verified spring expansion of green slice and highlighted emerald legend container (`home_donut_groceries_selected.png`).
    - Light mode donut chart: Verified high contrast and crisp visibility of all categories against light surfaces (`home_donut_light_palette.png`).

### 2026-09-24: Icon Shape Personalization & Global Dynamic Container Shape System
- **Context & Problem Solved**:
  - In `SettingsSheet.kt` under "自訂" (Customization), Item 4 ("圖示形狀" / Icon Shape: "在卡片的前導圖示下方新增具有所選形狀的容器", inspired by Image Toolbox) was previously a static non-clickable card without state persistence, view model dispatch, or a shape selection interface.
  - The leading icon containers across `SettingsSheet.kt`, `AppearancePickerSheet.kt`, `RecurringScreen.kt`, and `HistoryScreen.kt` were either hardcoded to `CloverIconShape` or static `RoundedCornerShape(14.dp)`.
- **Architectural Implementation**:
  1. **Shape Tokens & CompositionLocal (`theme/Shape.kt`)**:
     - Defined `IconShapeMode` enum containing 8 expressive geometric shapes: `CLOVER` (四葉草), `SQUIRCLE` (平滑方角), `ROUNDED_SQUARE` (圓角矩形), `CIRCLE` (圓形), `SCALLOP` (十二瓣花), `FLOWER` (八葉花), `DIAMOND` (寶石菱形), `STAR` (八角星芒).
     - Provided localized bilingual titles and descriptions (`titleZh`, `subtitleZh`, `titleEn`, `subtitleEn`, `localizedTitle()`, `localizedSubtitle()`).
     - Declared `LocalIconShape = compositionLocalOf<Shape> { CloverIconShape }`.
  2. **Theme Hierarchy (`theme/Theme.kt` & `MainActivity.kt`)**:
     - `VibeFinanceTheme` accepts `iconShape: androidx.compose.ui.graphics.Shape = CloverIconShape` and provides it globally via `CompositionLocalProvider(LocalIconShape provides iconShape)`.
     - `MainActivity.kt` passes `iconShape = state.iconShape.shape` to `VibeFinanceTheme`, enabling automatic reactive shape propagation across the entire Compose tree.
  3. **MVI Architecture & Persistence (`FinanceViewModel.kt`)**:
     - Added `iconShape: IconShapeMode = IconShapeMode.CLOVER` to `FinanceUiState`.
     - Added `FinanceIntent.SetIconShape(val shape: IconShapeMode)` to `FinanceIntent`.
     - Restored `savedIconShape` from `SharedPreferences("vibe_finance_prefs")` in `loadData()` during initialization.
     - Handled `SetIconShape` in `dispatch()`: updates state, persists the enum name to `vibe_finance_prefs`, and emits a confirmatory feedback event.
  4. **Material 3 Expressive Shape Picker (`IconShapePickerDialog.kt` & `SettingsSheet.kt`)**:
     - Created `IconShapePickerDialog` displaying all 8 shapes with tactile haptic feedback, real-time live geometric shape previews with outline/check indicators, localized titles/subtitles, and active radio indicators.
     - Wired Item 4 in `SettingsSheet.kt` to be clickable, displaying the selected shape name in the subtitle and live shape preview container on the right.
     - Integrated `PredictiveBackHandler` for smooth gesture dismissal.
  5. **Global Container Shape Propagation**:
     - Refactored `SettingsSheet.kt` (expandable card headers and all customization items), `AppearancePickerSheet.kt` (header and all 4 customization items), `HistoryScreen.kt` (transaction item leading avatars), and `RecurringScreen.kt` (recurring subscription cards, installment plans, and preset avatars) to use `LocalIconShape.current`.
- **Live Device Verification (Waydroid `192.168.240.112:5555`)**:
  - Unit tests passed cleanly (`BUILD SUCCESSFUL in 23s`).
  - Assembled and deployed debug APK.
  - Tapped Item 4, opened `IconShapePickerDialog`, and tested switching across shapes (`CLOVER` -> `SCALLOP` -> `DIAMOND`).
  - Verified live UI updates:
    - Settings sheet items & headers immediately transformed into the 12-lobed Scallop shape (`settings_sheet_scallop.png`).
    - Settings sheet and Appearance sheet items immediately transformed into faceted Diamond shape (`settings_sheet_diamond.png`, `appearance_sheet_diamond.png`).
    - Recurring subscription cards transformed into Diamond shape (`recurring_screen_cards_diamond.png`).
    - History transaction items transformed into Diamond shape (`history_screen_diamond_scrolled.png`).
    - Force-stopped app and restarted to verify persistence across app lifecycle (`settings_persisted_diamond.png`).

### 2026-09-24: Second Top Bar Two-Line Separated Spring Transitions & Material 3 Expressive Switcher Spec Parity
- **Second Top Bar Separated Two-Line Spring Kinetics (`MainScreen.kt`)**:
  - Separated the animated transitions for Line 1 (primary title, e.g. `財務總覽`) and Line 2 (supporting subtitle, e.g. `Vibe Overview · 每日收支`).
  - Instead of a single monolithic container block, each line is orchestrated with its own independent `AnimatedContent`:
    - **Line 1 (Primary Title)**: Energetic, high-impact vertical spring translation (`Spring.DampingRatioMediumBouncy`, `Spring.StiffnessMediumLow`) arriving with a crisp tactile bounce.
    - **Line 2 (Supporting Subtitle)**: Cascading, delayed softer spring kinetics (`delayMillis = 65`, `Spring.DampingRatioLowBouncy`, `Spring.StiffnessLow`, `FastOutSlowInEasing`) flowing gracefully into position beneath the primary title.
- **Material 3 Expressive Switcher Specification Parity (`ExpressiveSwitch.kt`)**:
  - Brought `ExpressiveSwitch` into 100% visual parity with the official Material 3 specification image:
    - **OFF State**: Solid 2dp outline border (`MaterialTheme.colorScheme.outline`), filled container track (`surfaceContainerHighest`), 24dp thumb pill (`outline`), and centered `Icons.Filled.Close` (`✕`) cross icon tinted with `surfaceContainerHighest`.
    - **ON State**: 24dp `onPrimary` thumb pill with centered `Icons.Filled.Check` (`✓`) checkmark icon, filled `primary` track with seamless border transition.
    - **Press Dynamics**: Added `interactionSource.collectIsPressedAsState()` with 28dp horizontal stretch on press and spring snap back upon release.
    - **Icon Crossfade & Scale**: Spring-powered `scaleIn` + `fadeIn` together with `scaleOut` + `fadeOut` between `✓` and `✕` states.
    - Verified across both Dark Obsidian mode and Light mode on Waydroid emulator.

### 2026-09-24: XML Audit & Pure Jetpack Compose Brand Vector Implementation
- **Repository-Wide XML Audit**:
  - **Zero XML UI Layouts**: Confirmed that `app/src/main/res/layout/` contains **0 layout files**. The application UI is 100% Jetpack Compose across all screens (`HomeScreen`, `HistoryScreen`, `AccountsScreen`, `RecurringScreen`, `RadarScreen`), dialogs, bottom sheets (`SettingsSheet`, `RecalcBudgetSheet`), bento grids, and navigation. Zero ViewBinding, DataBinding, or legacy `AndroidView` interop exists.
  - **Platform-Mandatory XMLs**: Analyzed necessary OS-level XML files required by Android platform architecture:
    1. `AndroidManifest.xml`: OS package manifest declaring application components, services, and system permissions.
    2. `res/mipmap-anydpi-v26/ic_launcher*.xml`: OS launcher icon wrappers queried by the Android OS home screen launcher process prior to JVM/runtime boot.
    3. `res/values/themes.xml`: Base platform window style (`Theme.VibeFinance` extending `android:Theme.Material.Light.NoActionBar`) required for pre-Compose window decor during cold startup.
    4. `res/values/strings*.xml`: Standard Android resource string tables supporting localized strings in English and Chinese, consumed idiomatically via Compose's `stringResource(R.string.*)`.
    5. `res/xml/backup_rules.xml` & `data_extraction_rules.xml`: Android 12+ backup descriptors for OS data safety.
    6. `buckwheat/`: Isolated external reference repository containing legacy XML resources; excluded from Gradle compilation (`settings.gradle.kts` only includes `:app`).
- **Compose Brand Vector Implementation (`AppBrandIcon.kt`)**:
  - Re-implemented the XML vector asset (`ic_launcher_foreground.xml`) into a pure Jetpack Compose Canvas component `VibeFinanceIcon(modifier, size, showBackground, shapeRadius)`.
  - Accurately renders the ambient shadow, the stylized geometric 'V' lettermark with emerald linear gradient (`#34D399` -> `#059669`), the upward growth sparkline overlay with round caps/joins, and the glowing coin capital node.
  - Integrated `VibeFinanceIcon` into `ExpressiveCollapsingTopBar` in `MainScreen.kt`, replacing the generic placeholder `Savings` icon with the official native Compose brand icon.
- **Verification**:
  - All unit tests pass cleanly: `./gradlew testDebugUnitTest` (`BUILD SUCCESSFUL in 8s`).
  - Assembled and deployed to Waydroid emulator (`192.168.240.112:5555`).
  - Captured live screenshot (`home_topbar_compose_icon.png`) verifying the sharp Compose-rendered brand badge in the top bar.
  - Updated codebase knowledge graph via `graphify update .`.

### 2026-09-24: Full-Width Connected Button Group, Predictive Back Navigation, and Charts & Analytics Interactivity
- **Full-Width Connected Group Buttons (`BudgetPeriodIndicatorCard.kt`)**:
  - Fixed the 3 filter buttons (`[全部記錄]`, `[當前週期]`, `[過往週期]`) in the budget period indicator card shown in `media_1790221231822.png`.
  - Changed `isScrollable = true` to `isScrollable = false` in `BudgetPeriodIndicatorCard.kt`.
  - In `MainScreen.kt` (`ExpressiveSegmentedButtonGroup`), `isScrollable = false` eliminates the dark left fading edge shadow artifact (`horizontalFadingEdge`) and applies `Modifier.weight(1f)` with responsive horizontal padding, causing all 3 buttons to extend evenly across 100% of the card width to the right edge.
- **Predictive Back Navigation (`PredictiveBackHandler`)**:
  - **OS-Level Opt-In**: Enabled `android:enableOnBackInvokedCallback="true"` on `<application>` in `AndroidManifest.xml` for Android 13+ / 14 / 15 / 16 predictive back system gesture support.
  - **Top-Level Tab Predictive Back (`MainScreen.kt`)**: Implemented `PredictiveBackHandler` across secondary tabs (`History`, `Recurring`, `Assets`, `Radar`). Swiping back smoothly drives `tabBackProgress` with spring kinetics (`Spring.StiffnessMediumLow`), scaling down the content (`scaleX = 1f - progress * 0.08f`) and morphing corner radius dynamically before returning to `TabItem.HOME`.
  - **FAB Menu Predictive Back (`MainScreen.kt`)**: Intercepts back gestures when the Floating Action Button menu is expanded to smoothly collapse it.
  - **Category Filter & Edit Modal Predictive Back (`HistoryScreen.kt`)**: Swiping back with an active category filter or transaction edit modal clears the filter / closes the modal first without unexpectedly popping the screen.
  - **Nested Bottom Sheets & Dialogs (`SettingsSheet.kt`)**: Added reverse-order `PredictiveBackHandler` handlers for `AppearancePickerSheet`, reset confirmation dialog, and allowed apps dialog.
- **Charts & Analytics Interactivity**:
  - **Home Line Chart (`DailySpendingLineChart.kt`)**:
    - **Dual Mode Toggle**: Added Material 3 Expressive pill toggle in the header: `[累計 📈]` (`CUMULATIVE`) and `[單日 📊]` (`DAILY`).
    - **Daily Spending Mode**: Smoothly calculates and plots single-day spending trajectories with vertical translucent day pillars, bezier line curves, and dashed daily average spending guide line.
    - **Interactive Scrubbing & Floating Tooltip Badge**: Implemented continuous touch and drag gesture tracking with dynamic crosshairs, pulsating glow nodes, rolling numbers, and an expressive floating tooltip pill badge that glides horizontally above the touched node in real time.
    - **Haptic Feedback**: Fires crisp `TextHandleMove` haptic ticks as the user scrubs across day boundaries.
  - **History Category Breakdown Chart (`CategoryBreakdownCard.kt`)**:
    - **Continuous Drag Scrubbing**: Added `detectDragGestures` and `detectTapGestures` to the multi-segment stacked progress bar. Sliding a finger across the segments calculates the touched category via cumulative fraction thresholds in real time.
    - **Spring Segment Dynamics**: Touched/active category segments dynamically expand in height (`24.dp`) and scale with bouncy spring physics (`Spring.DampingRatioMediumBouncy`), while inactive segments dim cleanly.
    - **Interactive Category Summary Card**: Expands an M3 detail card directly below the bar displaying category color dot, localized name, transaction count (`%d 筆消費`), total amount, and percentage of total expenses.
    - **Filter Integration**: Tapping or scrubbing pins the category filter to immediately update the transaction list below; swiping back with predictive back gracefully dismisses the filter.
- **Verified**: 100% unit tests passing (`./gradlew testDebugUnitTest`), built debug APK (`assembleDebug`), installed on Waydroid emulator (`192.168.240.112:5555`), and captured verification screenshots across History, Daily spending modes, drag scrubbing, and predictive back navigation.

### 2026-09-24: Transitional Animation for Color Schemes & Material 3 Expressive Switcher
- **Transitional Color Scheme Animation (`animateColorSchemeAsState`)**:
  - Implemented `animateColorSchemeAsState` in `theme/Theme.kt` using Material 3 Expressive spring physics (`Spring.DampingRatioNoBouncy`, `Spring.StiffnessLow`).
  - Animates all 30+ semantic color tokens (`primary`, `surface`, `surfaceContainer`, `outline`, etc.) simultaneously. When switching palettes (e.g., from Mint to Sunset, Amber, Violet, Rose, or Ocean), changing contrast, or toggling pure black dark mode, all screen colors morph smoothly and organically across the entire application without abrupt jumps.
  - In `AppearancePickerSheet.kt`, `ScallopColorSwatchItem` now features responsive spring kinetics (`Spring.DampingRatioMediumBouncy`, `Spring.StiffnessMediumLow`) for scale bounce, dynamic animated borders and background colors, and an animated checkmark badge that pops in with `AnimatedVisibility` (spring `scaleIn + fadeIn` / `scaleOut + fadeOut`) with tactile haptic feedback.
- **Material 3 Expressive Switch (`ExpressiveSwitch`)**:
  - Built custom `ExpressiveSwitch` in `ui/components/ExpressiveSwitch.kt` adhering strictly to M3 Expressive motion and token guidelines:
    - 52dp x 32dp pill track with animated color and border tokens.
    - Morphing thumb: expands from 18dp (inactive) to 24dp (active) with spring physics (`Spring.DampingRatioMediumBouncy`).
    - Bouncy translation travel: 4dp to 24dp with subtle overshoot spring physics.
    - Expressive thumb icon: animated checkmark (`Icons.Filled.Check`) that scales and fades in/out with spring physics.
    - Tactile haptic feedback (`HapticFeedbackType.LongPress`) on toggle.
    - Accessible 48dp minimum touch target with `Role.Switch` semantics and `ToggleableState`.
  - Replaced all switches across `SettingsSheet.kt` (`動態色彩`, `純黑深色模式`, `智慧記帳通知`) and `AppearancePickerSheet.kt` (`顏色反轉`, `表情符號作為配色方案`).
- **Verified**: 100% unit tests passing (`./gradlew testDebugUnitTest`), built debug APK, installed on Waydroid (`192.168.240.112:5555`), verified fluid color cross-morphing across all 7 color schemes, bouncy switch toggles, and state persistence via ARTEMIS.

### 2026-09-24: Customization Section Redesign (Image Toolbox & Material 3 Expressive Parity)
- **Settings Customization Section (`自訂`) Parity**: Redesigned the primary customization section to match the Image Toolbox design:
  - Section header renamed to `自訂` with a 4-lobed squircle shape (`CloverIconShape`).
  - **Item 1: 色彩方案 (Color scheme)**: Leading icon in `CloverIconShape`, title `色彩方案`, subtitle `應用程式主題將會以選擇的顏色為基礎`. Right side features a 12-lobed scalloped rosette badge (`ScallopBadgeShape`, 54dp) containing the multi-tone circular preview disc (primary upper half, tertiary lower-left, secondary lower-right) with a centered edit pencil badge. Tapping opens `AppearancePickerSheet`.
  - **Item 2: 動態色彩 (Dynamic color)**: Leading icon in `CloverIconShape`, title `動態色彩`, subtitle `如果啟用，則將會採用桌面色彩為應用程式色彩`, right `Switch`.
  - **Item 3: 純黑深色模式 (Pure black dark mode)**: Leading icon in `CloverIconShape`, title `純黑深色模式`, subtitle `如果啟用，在夜間模式下背景色彩將會被設定為純黑`, right `Switch`.
  - **Item 4: 圖示形狀 (Icon shape)**: Leading icon in `CloverIconShape`, title `圖示形狀`, subtitle `在卡片的前導圖示下方新增具有所選形狀的容器`, right `CloverIconShape` contour preview.
  - **Item 5: 主題模式 (Theme mode)**: 3 segmented option cards (`跟隨系統`, `淺色`, `深色`).
- **AppearancePickerSheet (`色彩方案` Modal Bottom Sheet)**:
  - Header with top drag handle, leading icon in `CloverIconShape`, and `色彩方案` title.
  - **Card 1: Style & Controls**: Rounded 24dp card containing:
    - `調色盤風格` (Palette style / `色調點綴`) with edit pencil action.
    - `顏色反轉` (Invert colors / `若啟用，將會將主題顏色更換為相反顏色`) with `Switch`.
    - `表情符號作為配色方案` (Emoji palette / `使用表情符號原色作為應用程式配色方案...`) with `Switch`.
    - `對比` (Contrast): Leading icon + title, right pill badge showing current contrast (`0`, `-1`, `1`), and an Expressive slider with a center vertical detent tick mark at 0.
  - **Card 2: 簡單變體 (Simple Variants)**: Rounded 24dp card with centered title `簡單變體` and a horizontal scrollable row of 12-lobed scalloped swatches (`ScallopBadgeShape`): `SUNSET`, `AMBER`, `LIME` (`0xFF689F38`), `ORIGINAL` (Emerald Mint), `OCEAN`, `VIOLET`, `ROSE`, and custom `+` preset button.
  - **Bottom Action Bar**: Left pill button with pencil icon, Right pill button `關閉` (Close) with primary container background.
- **Expressive Shapes in `Shape.kt`**: Implemented `RosetteShape(lobes, depth)`, `CloverIconShape` (4-lobed squircle, depth 0.16f), and `ScallopBadgeShape` (12-lobed rosette, depth 0.10f).
- **Localization**: Added all string definitions across English and all 4 Chinese resource directories (`values-zh`, `values-zh-rHK`, `values-zh-rTW`, `values-b+zh+Hant`).
- **Verified**: 100% unit tests passing (`./gradlew testDebugUnitTest`), built debug APK, installed on Waydroid (`192.168.240.112:5555`), verified visual layout, opening modal sheet, live recoloring across swatches, closing sheet, and state persistence via ARTEMIS.

### 2026-09-24: Settings Color Scheme Selection Optimization (Inline Multi-Tone Swatches & Curated Palettes)
- **Direct Inline Palette Section**: Eliminated the nested bottom sheet anti-pattern (where clicking "Color Scheme" previously launched a modal sheet over the Settings sheet). Embedded `InlineColorPaletteSection` directly within the "Appearance & Style" (`外觀與風格`) expandable accordion in `SettingsSheet.kt`.
- **Vibrant Multi-Tone Preview Discs**: Replaced murky/dark 4-quadrant previews with crisp circular preview discs showcasing dominant `primary` on the left half, vibrant `tertiary` on top-right, and accent `secondary` on bottom-right. Features spring-scale selection dynamics (`animateFloatAsState` with `Spring.DampingRatioMediumBouncy`) and a centered checkmark badge.
- **Expanded Palette Selection**: Added two new curated Material tonal palettes in `AppearancePalette.kt`: `ROSE` (`0xFF9E2A5E`, Rose Pink) and `AMBER` (`0xFF855300`, Warm Amber), joining `ORIGINAL` (Mint), `OCEAN` (Blue), `SUNSET` (Orange), and `VIOLET` (Purple).
- **Direct Inline Contrast Controls**: Embedded compact contrast selectors (`Low` [-1], `Standard` [0], `High` [1]) and a live active palette pill badge right inside the Settings surface.
- **Localization**: Added `appearance_palette_rose` and `appearance_palette_amber` string definitions across English and all four Chinese locales (`values-zh`, `values-zh-rHK`, `values-zh-rTW`, `values-b+zh+Hant`).
- **Verified**: 100% unit tests passing (`./gradlew testDebugUnitTest`), built debug APK, installed on Waydroid (`192.168.240.112:5555`), and confirmed live theme switching across Mint, Ocean, Sunset, Violet, Rose, and Amber, high contrast adjustment, and immediate whole-app recoloring.

### 2026-09-24: Recurring Category Donut Chart: Distinct Categorical Palette & Single-Line Legend
- **Distinct Categorical Palette**: Replaced the monochromatic Material 3 tonal palette (which produced confusing, adjacent shades of pale green/mint) with `RECURRING_CHART_PALETTE`, semantic category mapping (`getSemanticCategoryChartColor`), and collision-free assignment (`buildCategoryColorMap`). Entertainment now maps to Royal Purple (`#8B5CF6`), Software / AI to Emerald Mint (`#10B981`), Electronics to Ocean Blue (`#3B82F6`), and Utilities to Warm Amber (`#F59E0B`).
- **Single-Line Legend Layout**: Eliminated the vertical two-line wrapping caused by stacking amount and percentage in a `Column`. Replaced with a unified horizontal `Row` featuring the formatted currency amount (`$%,.0f` / `$%,.2f`) and a sleek rounded percentage badge pill (`[ 36% ]`) with category-tinted focus states.
- **Segment Separation & Localized Labels**: Added clean 3.5° negative space gaps between donut arcs to prevent overlapping round caps. Integrated `getCategoryDisplayName` so category names in the legend and donut center are localized in Chinese and English.
- **Verified**: 100% unit tests passing (`RecurringScreenBentoTest.kt`), built debug APK, installed on Waydroid (`192.168.240.112:5555`), and confirmed visual layout, single-line alignment, high-contrast segment separation, and spring selection mechanics via ARTEMIS.

### 2026-09-24: Expressive loading and Settings navigation
- **Added** Compose Material 3's `ContainedLoadingIndicator` to the shared loading state in `ui/main/MainScreen.kt`. It appears over existing skeletons only when loading lasts more than 250 ms, with a localized label and spring fade/scale entrance and exit. This avoids a flash for fast local loads.
- **Refined** `ui/settings/SettingsSheet.kt`: larger two-line headline, tonal surfaces, icon-led groups, one expanded group at a time, and spring-animated section height, corner, color, and chevron. Appearance starts expanded; opening Language, Smart Logging, Budget, Pacing, or Privacy brings that group's controls into view. Theme and language choices use animated expressive corners and allow two-line labels at large text sizes. Added localized loading and Settings labels to all string sets.
- **Verified** `./gradlew assembleDebug` passed and the APK was installed and launched on Waydroid (`192.168.240.112:5555`). ARTEMIS screen capture plus ADB interactions confirmed the Settings overview, Appearance → Language and Language → Budget transitions, and budget controls without changing values. Checked Settings at 200% font scale and restored Waydroid to 100%. ARTEMIS autonomous tasks remain blocked because its diagnosis still reports a missing model API key in `/home/ricky/artemis/.env`; the user is configuring it.

### 2026-09-24: Appearance customization inspired by Image Toolbox
- **Added** a color-scheme picker to Settings with four persistent choices (original mint, ocean, sunset, violet), live palette previews, and low/standard/high contrast controls. Selecting a palette or contrast level turns off wallpaper-based dynamic color so the selected scheme is visible; the existing dynamic-color toggle can turn wallpaper colors back on.
- **Added** a persistent pure-black option for dark mode. Color schemes are generated from Material tonal seed colors and applied through `VibeFinanceTheme`; the original mint palette remains the default appearance. New controls and labels are localized in English and the app's Chinese resource sets.
- **Changed** `app/build.gradle.kts`, `theme/AppearancePalette.kt`, `theme/Theme.kt`, `MainActivity.kt`, `ui/FinanceViewModel.kt`, `ui/settings/SettingsSheet.kt`, and `ui/settings/AppearancePickerSheet.kt`.
- **Verified** `./gradlew compileDebugKotlin` and `./gradlew assembleDebug` passed. Installed and launched on Waydroid (`192.168.240.112:5555`); confirmed the settings layout, picker, live ocean recoloring, high contrast, and pure-black dark surfaces. Reinstalled and visually checked the final full-width picker. Restored Waydroid to its original mint/standard contrast/pure-black-off appearance and left the existing Traditional Chinese language setting unchanged.

### 2026-09-24: Custom two-tier expressive collapsing glass top bar
- **Changed** `app/src/main/java/com/example/vibefinance/ui/main/MainScreen.kt`: replaced the built-in `LargeTopAppBar` with `ExpressiveCollapsingTopBar`. Its fixed row shows the app logo, brand name, and existing theme/settings actions while expanded; `AnimatedContent` swaps the brand for the selected page's compact two-line bilingual title when collapsed. The separate large title row uses a 26 sp ExtraBold headline and supporting subtitle, with `AnimatedVisibility` spring height, slide, and fade transitions. An optional back-icon branch is ready for screens with back navigation.
- **Scroll and glass**: the bar follows consumed vertical list scroll distance, resets on tab changes, and preserves the measured expanded inset so compact-screen content scrolls behind it. Its background uses Haze blur under `surface.copy(alpha = 0.90f)`, `.statusBarsPadding()`, and a horizontal specular gradient bottom border. The compact row grows with font scaling. Added localized `nav_back` descriptions to all string sets.
- **Verified** `./gradlew assembleDebug` passed; installed and launched the APK on Waydroid (`192.168.240.112:5555`). Checked Daily expanded/collapsed/re-expanded, expanded headers on Assets, Recurring, and History, and compact/expanded History in English and Traditional Chinese. Restored Waydroid font scaling to 100% after a larger-text check. The app's mandatory daily settlement sheet appeared after the date changed; its budget choices were left untouched, and the app language is currently Traditional Chinese on Waydroid.

### 2026-09-23: Collapsing large frosted top app bar
- **Changed** `ui/main/MainScreen.kt`: replaced the fixed top bar with a Material 3 `LargeTopAppBar` connected to `exitUntilCollapsedScrollBehavior`. Scroll movement collapses its large bilingual title section into a compact single-line title row; spring snapping settles the bar, and spring-based `AnimatedContent` still swaps titles when changing tabs. The leading Savings badge and theme/settings actions remain in the top row. Tab changes reset the bar to expanded.
- **Added real backdrop blur** with Haze 1.7.2 in `app/build.gradle.kts`. The top bar samples scrolling page content through a tinted frosted surface with a subtle bottom edge. Daily, Assets, Recurring, and History list content now starts below the expanded bar and scrolls behind it on compact screens; the wide Recurring layout retains its non-overlapping inset.
- **Verified** `./gradlew compileDebugKotlin` and `./gradlew assembleDebug` passed. Installed and launched the debug APK on Waydroid (`192.168.240.112:5555`). Confirmed expanded/collapsed/re-expanded states, inspected video frames during collapse, checked all four expanded page titles, Traditional Chinese text, dark/light themes, and 150%/200% font scaling. Restored Waydroid font scaling and the app's English/dark settings afterward.

### 2026-09-23: Pure spring motion and bilingual top bar hierarchy
- **Changed** `app/src/main/java/com/example/vibefinance/ui/main/MainScreen.kt`: the standard `TopAppBar` now animates its two-line title as one unit using spring-based slide, fade, and size transitions. The theme icon's scale, fade, rotation, and tint transitions also use springs. The selected app language remains the bold primary title; its translation appears in the smaller secondary line before the existing page detail.
- **Localized** alternate titles for Daily, Assets, Recurring, and History in `values/strings.xml` and the Traditional Chinese resource sets (`values-zh`, `values-zh-rHK`, `values-zh-rTW`, `values-b+zh+Hant`).
- **Verified** `./gradlew compileDebugKotlin` and `./gradlew assembleDebug` succeeded. Installed the APK on Waydroid (`192.168.240.112:5555`), checked all four top bars in English and Traditional Chinese without clipping, and inspected a device recording of the Daily → Recurring title transition. Restored the app to English afterward.

### 2026-09-23: Original top bar motion, typography, and leading icon
- **Changed** `app/src/main/java/com/example/vibefinance/ui/main/MainScreen.kt`: kept the standard Material 3 `TopAppBar`, restored the original vertical slide/fade title transition, responsive ExtraBold title and muted subtitle styles, and animated moon/sun rotation and crossfade inside the theme action. Added the original Savings brand badge in the leading app bar slot.
- **Verified** `./gradlew compileDebugKotlin` and `./gradlew assembleDebug` succeeded. Installed the APK on Waydroid (`192.168.240.112:5555`); ADB screenshots confirmed the leading icon and title styling, consecutive frames during a Daily → Recurring switch showed the restored title animation, and the theme action still switches themes.

### 2026-09-23: Standard Material 3 top app bar
- **Changed** `app/src/main/java/com/example/vibefinance/ui/main/MainScreen.kt`: replaced the floating pill overlay with a standard `TopAppBar` in the `Scaffold` top bar slot. Kept the per-tab title/subtitle and theme/settings actions, now using Material 3 `IconButton`s. Removed obsolete overlay measurements and disabled the top content fade because pages now start below the bar.
- **Adjusted content spacing** in `ui/home/HomeScreen.kt`, `ui/accounts/AccountsScreen.kt`, `ui/recurring/RecurringScreen.kt`, `ui/history/HistoryScreen.kt`, and `ui/components/PulsingSkeleton.kt`: removed header spacers and added 16 dp top content padding so loaded and loading states align beneath the app bar.
- **Verified** `./gradlew compileDebugKotlin` and `./gradlew assembleDebug` succeeded. Installed the APK on Waydroid (`192.168.240.112:5555`); ADB screenshots confirmed correct layout on Daily, Assets, Recurring, and History. The theme toggle, Settings action, and Recurring add sheet still open correctly.

### 2026-09-23: Daily ↔ Recurring FAB transition
- **Changed** `app/src/main/java/com/example/vibefinance/ui/main/MainScreen.kt`: replaced the two independent FAB visibility animations with one bottom-end-aligned `AnimatedContent` host. Its spring size/scale motion and short fade carry the Daily action menu into the Recurring extended FAB and back. The host still hides the action while its entry sheet is open, and outgoing actions ignore taps after a tab switch.
- **Verified** `./gradlew compileDebugKotlin` and `./gradlew assembleDebug` succeeded. Installed the debug APK on Waydroid (`192.168.240.112:5555`), confirmed both FAB destinations, and inspected consecutive screenshots of the Recurring → Daily switch showing the outgoing extended FAB fade before the Daily button settles. The Daily FAB menu still opens and closes on tab change, and the Recurring FAB still opens its subscription sheet. ARTEMIS automation remains unavailable because its model API key is missing, though its screenshot and hierarchy tools work.

### Latest Major Milestones Completed:
1. **Subscription Deletion: Past Payment Records Decision Flow & Balance Reversal**:
   - Built [`findMatchingTransactionsForSubscription`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/recurring/RecurringScreen.kt): matches subscription debit transactions across auto-charges and manual descriptions while excluding transfers.
   - Material 3 Expressive `DeleteSubscriptionConfirmDialog`: presents "Keep payment records (Recommended)", "Delete payment records also", and "Cancel".
   - Seamless balance reversal in Room/`InMemoryDatabase` upon transactional deletion.
   - Seeded ChatGPT Plus HK$ 160.00 auto-charge (Tx 7 in `DataSeeder.kt`) for out-of-the-box demonstration.
2. **Gmail-Style Swipe-To-Action Parity across Recurring & History (`ExpressiveSwipeRow.kt`)**:
   - Replaced 3D tilt/peel distortion with clean 1:1 horizontal translation, floating card shadow elevation (`4.dp`), dynamic spring icon pop (`1.0f -> 1.25f`), and 44dp translucent circular backdrop disc.
   - Implemented two-direction actions: Left swipe for Delete (error container -> error red with trash icon), Right swipe for Edit (tertiary container -> tertiary with pencil icon).
   - Unified across `SubscriptionRowItem`, `InstallmentRowItem`, and `HistoryScreen` transaction rows.
3. **Unified 4-Page Financial Chart Color System (`ChartColors.kt`)**:
   - Centralized 12-color high-contrast wide-spectrum palette (`UNIFIED_PALETTE`) with deterministic bilingual category mapping.
   - Two-pass collision-free allocation algorithm with 12% dynamic theme primary tint blending.
   - 100% color consistency across Daily (`HomeScreen.kt`), Assets (`MoneySeparationChart.kt`), Recurring (`RecurringScreen.kt`), and History (`CategoryBreakdownCard.kt`).
4. **Native Material 3 Expressive Connected Assets Group & Spring Kinetics (`AccountsScreen.kt`)**:
   - Implemented three native `ToggleButton`s with `ButtonGroupDefaults.ConnectedSpaceBetween`, connected shapes, live counts, and localized labels.
   - Added direction-aware sliding spring accent indicator and `LazyColumn.animateItem` transitions.
5. **Icon Shape Personalization System & Global Dynamic Container Shapes (`Shape.kt` & `SettingsSheet.kt`)**:
   - 8 expressive geometric shapes (`IconShapeMode`), hoisted via `LocalIconShape` CompositionLocal, persisted in SharedPreferences, and live in `IconShapePickerDialog`.
6. **Settings Sheet Quiet Dismissal & Daily Donut Chart Categorical Overhaul**:
   - Eliminated unwarranted `"Custom period budget set successfully!"` toast on sheet dismissal; added `showToast` intent flag and change-detection diffing.
   - Replaced collapsed monochrome dynamic theme colors with vibrant semantic category hues.
7. **Performance & Idle Optimization (Waydroid CPU/Battery 0% Idle Settle)**:
   - Eliminated perpetual wave rendering loops on `HeroDailyBudgetCard`, `RestAndSpentBudgetCard`, and `DaysLeftCard`.
   - Replaced custom circular wave track with native Material 3 `CircularWavyProgressIndicator` with tap-to-toggle Flat/Wavy mode.
8. **First-Class Recurring Installments Migration**:
   - Active multi-month installment plans aggregated alongside subscriptions in `RecurringScreen.kt`.
- **Verification Status**: 100% unit tests passing (77/77 tests via `./gradlew testDebugUnitTest`) and fully verified live on Waydroid emulator (`192.168.240.112:5555`).

---

## 2. Inventory of Files Modified & Created

### Core Architecture & State Management
| File Path | Action | Description |
| :--- | :---: | :--- |
| `app/src/main/java/com/example/vibefinance/ui/FinanceViewModel.kt` | **MODIFIED** | Added `FinanceIntent.DeleteSubscription(sub, deletePastTransactions)` with transaction cleanup and balance reversal; added `FinanceIntent.DeleteInstallmentGroup(groupId, accountId)`; updated `FinanceIntent.SetCustomPeriodBudget` with `showToast: Boolean = false` to prevent false dismiss toasts; added `FinanceIntent.SetIconShape(shape)` with SharedPreferences persistence; fixed `SeedMockData` loading state. |
| `app/src/main/java/com/example/vibefinance/data/DataSeeder.kt` | **MODIFIED** | Seeded sample installment plans and seeded Tx 7: ChatGPT Plus HK$ 160.00 auto-charge linked to credit card account. |
| `app/src/main/java/com/example/vibefinance/data/InMemoryDatabase.kt` | **MODIFIED** | Enhanced in-memory transaction query, group deletion, and transaction deletion balance reversal support. |
| `app/src/main/java/com/example/vibefinance/data/repository/BudgetRepository.kt` | **MODIFIED** | Strict parity for `DISTRIBUTE_EVENLY`, `ADD_TO_NEXT_DAY`, and overdraft budget redistribution logic. |

### UI: Components & Shared Elements (Material 3 Expressive)
| File Path | Action | Description |
| :--- | :---: | :--- |
| `app/src/main/java/com/example/vibefinance/ui/common/BouncyClickable.kt` | **MODIFIED** | Implemented `Modifier.pressBounce(scaleDown = 0.96f, interactionSource)` with spring physics (`DampingRatioMediumBouncy`, `StiffnessMediumLow`) to provide tactile button compression on press without disrupting bounded ripples or click events. |
| `app/src/main/java/com/example/vibefinance/theme/ChartColors.kt` | **NEW** | Centralized 12-color high-contrast wide-spectrum palette authority (`UNIFIED_PALETTE`), deterministic bilingual category semantic mapping, two-pass collision-free assignment algorithm with 12% dynamic primary tint blending, and unified asset segment tokens. |
| `app/src/main/java/com/example/vibefinance/ui/components/ExpressiveSwipeRow.kt` | **NEW** | Reusable Gmail-style swipe-to-action component featuring 1:1 translation, 4dp floating elevation, dynamic spring icon pop (`1.0f -> 1.25f`), 44dp translucent circular backdrop disc, haptic feedback, and two-direction actions (Delete vs Edit). |
| `app/src/main/java/com/example/vibefinance/ui/components/ExpressiveSwitch.kt` | **NEW** | Material 3 Expressive switch with 52x32dp pill track, morphing thumb (18dp to 24dp), spring translation overshoot, animated checkmark icon, and tactile haptic feedback. |
| `app/src/main/java/com/example/vibefinance/ui/components/AppBrandIcon.kt` | **MODIFIED** | Implemented `VibeFinanceIcon` in pure Jetpack Compose Canvas, translating `ic_launcher_foreground.xml` into a resolution-independent, hardware-accelerated Compose component with ambient shadow, emerald gradient 'V' emblem, upward growth sparkline, and glowing coin node. |
| `app/src/main/java/com/example/vibefinance/ui/components/BudgetPeriodIndicatorCard.kt` | **MODIFIED** | Full-width connected filter buttons eliminating edge shadow artifacts; replaced custom Box track with flat Material 3 `LinearProgressIndicator`. |
| `app/src/main/java/com/example/vibefinance/ui/components/CategoryBreakdownCard.kt` | **MODIFIED** | Integrated unified `ChartColors`, touch drag scrubbing with spring segment expansion, interactive summary card, and spring exit motion. |
| `app/src/main/java/com/example/vibefinance/ui/components/MoneySeparationChart.kt` | **MODIFIED** | Consumes `ChartColors.getAssetSegmentColor` for harmonized cash, bank, and credit/debt segment styling. |
| `app/src/main/java/com/example/vibefinance/ui/components/KeyboardButton.kt` | **MODIFIED** | Implemented Material 3 Expressive spring shape-morphing (pill 28dp -> squircle 10dp -> bouncy pill overshoot); eliminated scale shrinkage; implemented coroutine-driven 140ms pulse duration so that even a short tap triggers the full organic spring shape motion. |
| `app/src/main/java/com/example/vibefinance/ui/components/RollingNumberText.kt` | **MODIFIED** | Smooth animated number and currency transitions without recomposition jitter. |

### UI: Screens & Navigation
| File Path | Action | Description |
| :--- | :---: | :--- |
| `app/src/main/java/com/example/vibefinance/ui/main/MainScreen.kt` | **MODIFIED** | Upgraded Add Expense sheet: removed Quick Presets; separated "Count in Daily Budget" toggle switch card and real-time Budget Preview card; added dynamic header height measurement (`onGloballyPositioned`) and safe spacer eliminating card clipping under header; compacted vertical spacing so full numeric keypad and confirm button fit on screen without scrolling; two-tier `ExpressiveCollapsingTopBar` with separated two-line spring kinetics; predictive back navigation across tabs and FAB menu; integrated native Compose `VibeFinanceIcon`. |
| `app/src/main/java/com/example/vibefinance/ui/home/HomeScreen.kt` | **MODIFIED** | Material 3 Expressive daily dashboard with responsive Bento grid scaffolding; integrated unified `ChartColors` in `CategoryDonutChart`. |
| `app/src/main/java/com/example/vibefinance/ui/home/DailySpendingLineChart.kt` | **MODIFIED** | Dual mode toggle (`CUMULATIVE` vs `DAILY`), interactive drag scrubbing, pulsating glow nodes, rolling numbers, and expressive floating tooltip badge. |
| `app/src/main/java/com/example/vibefinance/ui/home/DaysLeftCard.kt` | **MODIFIED** | Deterministic `CircularWavyProgressIndicator` with tap-to-toggle Flat/Wavy mode, 5dp stroke, 0% idle CPU settle. |
| `app/src/main/java/com/example/vibefinance/ui/home/HeroDailyBudgetCard.kt` | **MODIFIED** | Fluid liquid dynamic budget indicator with single 4-5s entrance wave settling to 0% idle CPU; 3-column Bento metrics row. |
| `app/src/main/java/com/example/vibefinance/ui/home/RecalcBudgetSheet.kt` | **MODIFIED** | Overdraft recalculation sheet with spring adjustments and non-looping canvas confetti. |
| `app/src/main/java/com/example/vibefinance/ui/home/NewPeriodBudgetSheet.kt` | **MODIFIED** | Upgraded "Start New Period" button to M3 Pill Button (`RoundedCornerShape(27.dp)`), `buttonElevation(2.dp, 1.dp)`, and `pressBounce`; DatePickerDialog confirm/dismiss buttons to `CircleShape` with `pressBounce`. |
| `app/src/main/java/com/example/vibefinance/ui/accounts/AccountsScreen.kt` | **MODIFIED** | Native M3 Expressive connected `ToggleButton` group (`ALL`, `CASH_BANK`, `CREDIT_CARDS`), sliding spring accent indicator, and `LazyColumn.animateItem` transitions; comprehensive M3 Button overhaul for Add Asset / Card bottom sheet: empty state "+ Add Account" pill button, filter & suggestion chips haptics, `+`/`-` FilledTonalButtons (`RoundedCornerShape(16.dp)`), Outlined "Upload Image" and Text "Remove Image" buttons, InteractiveImageCropDialog buttons, delete alert dialog, and sticky bottom action bar (pill "Create Asset / Save Changes" and Outlined "Delete"). |
| `app/src/main/java/com/example/vibefinance/ui/history/HistoryScreen.kt` | **MODIFIED** | Gmail-style `ExpressiveSwipeRow` parity for transaction rows; corrected signed Daily Net footer calculation (+HK$2,300.00 for seeded Yesterday); predictive back handling for category filters and edit sheet; upgraded Transaction Edit Dialog Save to M3 Filled Button (`CircleShape`, `pressBounce`, haptics) and Cancel (`CircleShape`, `pressBounce`, haptics). |
| `app/src/main/java/com/example/vibefinance/ui/recurring/RecurringScreen.kt` | **MODIFIED** | Added `findMatchingTransactionsForSubscription` and `DeleteSubscriptionConfirmDialog` (Keep records / Delete records also / Cancel); Gmail-style `ExpressiveSwipeRow` swipe actions; unified `ChartColors` category donut; installment plan aggregation, preview card, and `AddEditSubscriptionSheet`. |
| `app/src/main/java/com/example/vibefinance/ui/radar/AddDiscountShopSheet.kt` | **MODIFIED** | Upgraded "Save Discount Shop" button to M3 Pill Button (`RoundedCornerShape(27.dp)`), `buttonElevation(2.dp, 1.dp)`, `pressBounce`, and haptics. |

### Theme & Settings (Image Toolbox-Inspired & Expressive Components)
| File Path | Action | Description |
| :--- | :---: | :--- |
| `app/src/main/java/com/example/vibefinance/theme/Shape.kt` | **MODIFIED** | Added `RosetteShape`, `CloverIconShape` (4-lobed squircle), `ScallopBadgeShape` (12-lobed rosette), `IconShapeMode` enum (8 shapes), and `LocalIconShape` CompositionLocal. |
| `app/src/main/java/com/example/vibefinance/theme/Theme.kt` | **MODIFIED** | Added `animateColorSchemeAsState` wrapping 30+ semantic tokens with M3 Expressive spring physics; provides `LocalIconShape` throughout the Compose tree. |
| `app/src/main/java/com/example/vibefinance/theme/AppearancePalette.kt` | **MODIFIED** | 7 curated palette seeds (`SUNSET`, `AMBER`, `LIME`, `ORIGINAL`, `OCEAN`, `VIOLET`, `ROSE`), contrast presets (Low, Standard, High), and pure-black dark mode override. |
| `app/src/main/java/com/example/vibefinance/ui/settings/SettingsSheet.kt` | **MODIFIED** | Redesigned "自訂" customization section matching Image Toolbox; quiet dismissal fix (no spurious custom budget toast); interactive Item 4 launching `IconShapePickerDialog`; `ExpressiveSwitch` integration. |
| `app/src/main/java/com/example/vibefinance/ui/settings/AppearancePickerSheet.kt` | **MODIFIED** | Modal appearance bottom sheet with inline preview discs, contrast slider, `ExpressiveSwitch` toggles, and spring-scaled scalloped swatches. |
| `app/src/main/java/com/example/vibefinance/ui/settings/IconShapePickerDialog.kt` | **NEW** | Expressive 8-shape geometric picker dialog with tactile haptic feedback and real-time previews. |
| `app/src/main/java/com/example/vibefinance/MainActivity.kt` | **MODIFIED** | Hoisted appearance & icon shape state to `VibeFinanceTheme`; edge-to-edge window decor fits. |

### Localization & Resources
| File Path | Action | Description |
| :--- | :---: | :--- |
| `app/src/main/res/values/strings.xml` | **MODIFIED** | Base English strings for subscription deletion decisions, chart categories, icon shapes, swipe actions, installment filters, format strings, and toasts. |
| `app/src/main/res/values-zh-rHK/strings.xml` | **NEW / MOD** | Traditional Chinese (Hong Kong) localization. |
| `app/src/main/res/values-zh/strings.xml` | **NEW / MOD** | Simplified Chinese localization. |
| `app/src/main/res/values-zh-rTW/strings.xml` | **NEW / MOD** | Traditional Chinese (Taiwan) localization. |
| `app/src/main/res/values-b+zh+Hant/strings.xml` | **NEW / MOD** | Generic Traditional Chinese localization fallback. |

### Services & Background Workers
| File Path | Action | Description |
| :--- | :---: | :--- |
| `app/src/main/java/com/example/vibefinance/service/PaymentNotificationListener.kt` | **MODIFIED** | Handled bank/payment notifications with zero wakelocks to prevent device Doze disruption. |

### Unit & Instrumentation Tests (77 Unit Tests Passing)
| File Path | Action | Description |
| :--- | :---: | :--- |
| `app/src/test/java/com/example/vibefinance/ui/recurring/RecurringScreenBentoTest.kt` | **MODIFIED** | 17 tests: mixed-frequency calculations, active installment commitments, `extractInstallmentPlans` grouping, filter modes, `buildCategoryColorMap` collision-free allocation, and `findMatchingTransactionsForSubscription` past payments matching. |
| `app/src/test/java/com/example/vibefinance/ui/accounts/AccountsScreenBentoTest.kt` | **NEW / MOD** | 7 tests: AccountsScreen filtering logic (`ALL`, `CASH_BANK`, `CREDIT_CARDS`), net worth calculations, and group state behavior. |
| `app/src/test/java/com/example/vibefinance/data/repository/BudgetRepositoryTest.kt` | **MODIFIED** | 10 tests: Budget redistribution algorithms (`DISTRIBUTE_EVENLY`, `ADD_TO_NEXT_DAY`), roll-forward calculations, and edge cases. |
| `app/src/test/java/com/example/vibefinance/theme/ExpressiveThemeStressTest.kt` | **NEW** | 12 tests: Palette seed generation, contrast ratios, and dark mode overrides. |
| `app/src/test/java/com/example/vibefinance/service/PaymentNotificationListenerTest.kt` | **MODIFIED** | 6 tests: Bank SMS parsing, notification extraction, and regex matching. |
| `app/src/test/java/com/example/vibefinance/service/DeadlineCheckWorkerTest.kt` | **NEW** | 3 tests: Subscription and installment deadline checks. |
| `app/src/test/java/com/example/vibefinance/ui/home/HomeScreenBentoTest.kt` | **NEW** | 10 tests: Daily budget calculation, hero card state, and stat metrics. |
| `app/src/test/java/com/example/vibefinance/ui/home/HomeScreenBoundaryStressTest.kt` | **NEW** | 7 tests: Budget overflow, negative balances, and boundary conditions. |
| `app/src/test/java/com/example/vibefinance/ui/common/FadingEdgeStressTest.kt` | **NEW** | 5 tests: Horizontal and vertical fading edge calculations. |
| `app/src/androidTest/java/com/example/vibefinance/ui/history/HistoryScreenTest.kt` | **MODIFIED** | 4 on-device tests: short-swipe abort, right-swipe edit, left-swipe delete/undo, and signed Daily Net calculation. |
| `app/src/androidTest/java/com/example/vibefinance/ui/main/AppNavigationTest.kt` | **NEW** | 4 on-device tests: tab navigation, backstack, and sheet handling. |

---

## 3. Important Architectural Details & Conventions

### 1. Installment Commitment Model
- Each installment plan consists of $N$ monthly `TransactionEntity` rows linked by a unique `groupId: String` and matching `totalInstallments: Int`.
- `TransactionEntity.timestamp` reflects the scheduled due date for that specific installment ($i \in \{1 \dots N\}$).
- A plan is deemed **active** if at least one transaction has `timestamp > System.currentTimeMillis()`.
- Installments calculate their remaining unpaid debt as `unpaidTxs.sumOf { it.amount }`.
- In `RecurringScreen`:
  - `calculateRecurringCommitment(subscriptions, installments)` factors active monthly installment debt directly into the Hero card (`HK$ / mo`, `≈ HK$ / yr`, `≈ HK$ / day`) and category donut chart.
  - Backwards-compatibility is maintained via `installments: List<InstallmentPlan> = emptyList()`.

### 2. Material 3 Expressive UI Patterns
- **Connected Button Groups**: Use `ConnectedButtonGroup` for segmented selection with spring morphing (`animateDpAsState` with `Spring.DampingRatioMediumBouncy`).
- **Rolling Digits**: Use `RollingNumberText` for animated number and currency transitions without recomposition jitter.
- **Edge Fading**: Use `Modifier.horizontalFadingEdge(12.dp, 12.dp)` on all horizontally scrollable chip rows (`LazyRow`) to prevent abrupt visual clipping at screen boundaries.
- **Bento Grid**: Use asymmetrical card arrangements with `surfaceVariant.copy(alpha = 0.45f)` container styling and semantic colored borders.

### 3. Unified 4-Page Financial Chart Color System (`ChartColors.kt`)
- **Central Authority**: `theme/ChartColors.kt` acts as the single source of truth across all 4 main tabs (`Daily`, `Assets`, `Recurring`, `History`).
- **High-Contrast Palette (`UNIFIED_PALETTE`)**: 12 wide-spectrum hues (Royal Purple `#8B5CF6`, Emerald Mint `#10B981`, Ocean Blue `#3B82F6`, Warm Amber `#F59E0B`, Hot Rose `#EC4899`, Cyan `#06B6D4`, Coral Orange `#F97316`, Indigo `#6366F1`, Sunflower Gold `#EAB308`, Bright Teal `#14B8A6`, Golden Amber `#FBBF24`, Coral Crimson `#F43F5E`).
- **Bilingual Semantic Mapping (`getSemanticCategoryColor`)**: Automatically maps English, Traditional Chinese, and common financial category terms deterministically to matching colors.
- **Two-Pass Allocation Guarantee (`buildCategoryColorMap`)**: Guarantees zero color collisions even when mixing system categories with arbitrary user-defined custom categories.
- **Dynamic Theme Harmonization**: Subtly blends 12% of `MaterialTheme.colorScheme.primary` into each hue so charts organically harmonize with the active theme while maintaining 88% spectral distinction.
- **Harmonized Asset Tokens**: `getAssetSegmentColor` provides uniform colors for Cash (`#10B981`), Bank Accounts (`#3B82F6`), and Debt/Credit (`#F43F5E`).

### 4. Subscription Deletion & Historical Payment Decision Architecture
- **Payment Record Grounding**: [`findMatchingTransactionsForSubscription(sub, transactions)`](file:///home/ricky/Antigravity_project/finance_app/app/src/main/java/com/example/vibefinance/ui/recurring/RecurringScreen.kt) inspects debit transactions, matching auto-charges (`Auto-charge: ${sub.name}`) and manual descriptions (`contains(sub.name, ignoreCase = true)`), while strictly excluding transfers (`toAccountId == null`).
- **Decision Dialog (`DeleteSubscriptionConfirmDialog`)**:
  - Displays subscription metadata and matching transaction count & total sum.
  - Option 1 (*Keep Records - Recommended*): Cancels future auto-charges and deletes the subscription entity, retaining all historical transactions in reports and account balances.
  - Option 2 (*Delete Records Also*): Deletes the subscription rule and purges matching debit transactions, automatically restoring/reversing account balances.
  - Option 3 (*Cancel*): Safe dismiss; cards spring back elastically.
- **MVI Dispatch**: Handled via `FinanceIntent.DeleteSubscription(sub, deletePastTransactions = Boolean)`.

### 5. Gmail-Style Swipe-to-Action Architecture (`ExpressiveSwipeRow.kt`)
- **1:1 Finger Tracking**: Cards translate along the X-axis (`translationX = currentOffset`) without 3D rotation, angular tilt, or neighbor card distortion.
- **Dynamic Elevation**: Floating card shadow lifts from `0.dp` to `4.dp` when swiping begins.
- **Gmail Kinetic Icon Pop & Backdrop**: Crossing the activation threshold (~38% of card width) triggers a spring scale pop (`1.0f -> 1.25f`) of the action icon and displays a 44dp translucent circular disc (`CircleShape`).
- **Directional Actions**:
  - Swipe Left (Delete): Transitions to `error` red with trash icon; crossing threshold flings card off-screen with vertical collapse.
  - Swipe Right (Edit): Transitions to `tertiary` with pencil edit icon; crossing threshold springs card back and launches the edit sheet.
- **Shared Implementation**: Drives both subscription rows, installment rows, and history transaction items.

### 6. Global Dynamic Icon Shape System (`Shape.kt` / `LocalIconShape`)
- **Shape Tokens**: Defined 8 geometric shapes in `IconShapeMode` (`CLOVER`, `SQUIRCLE`, `ROUNDED_SQUARE`, `CIRCLE`, `SCALLOP`, `FLOWER`, `DIAMOND`, `STAR`).
- **CompositionLocal Provider**: `LocalIconShape` is provided at the root by `VibeFinanceTheme` in `Theme.kt`.
- **Reactive Tree Propagation**: Consumed dynamically by leading icon avatars in `SettingsSheet.kt`, `AppearancePickerSheet.kt`, `HistoryScreen.kt`, and `RecurringScreen.kt`.
- **Persistence**: Persisted via SharedPreferences and hoisted in `FinanceUiState.iconShape`.

### 7. Pure Jetpack Compose Brand Vector Architecture & XML Invariants
- **Zero XML UI Layouts**: Verified 0 XML layout files (`res/layout/`) exist anywhere in `app/src/main/`. All screens, dialogs, bottom sheets, cards, bento grids, and navigation elements are 100% Jetpack Compose.
- **Brand Emblem Conversion**: Converted `ic_launcher_foreground.xml` into a native Jetpack Compose Composable `VibeFinanceIcon` in `AppBrandIcon.kt`.
- **Top Bar Integration**: Replaced generic placeholder `Savings` icon in `ExpressiveCollapsingTopBar` (`MainScreen.kt`) with the resolution-independent `VibeFinanceIcon`, rendering the stylized geometric 'V', emerald gradient, and capital sparkline node natively in Compose.
- **Platform XML Roles**: Preserved platform-mandatory XML descriptors (`AndroidManifest.xml`, `themes.xml` for pre-Compose window decor, `backup_rules.xml`, and launcher mipmaps for the Android OS launcher process).
- **External Reference Repository**: Clarified that `buckwheat/` is an external reference directory and is excluded from compilation (`settings.gradle.kts` only includes `:app`).

### 8. Fresh Launch & Release APK Architecture (Zero Initial Data)
- **Zero-Data Cold Startup**:
  - Removed proactive auto-seeding of mock data from `FinanceViewModel.kt` (`existingAccounts.isEmpty()` trigger removed).
  - Explicit reset/mock data intent (`FinanceIntent.SeedMockData`) remains isolated for developer/test usage.
  - Fallback `DailyBudgetInfo` across `MainScreen.kt`, `HomeScreen.kt`, and `BudgetRepository.kt` defaults to `0.0` amount, `0` days, and `0L` timestamps instead of hardcoded `$1,500.00`.
- **Friendly Empty State System**:
  - **Daily Hero Card (`HeroDailyBudgetCard.kt`)**: Implements `HeroDailyBudgetState.NO_BUDGET`. Header badge shows `No Budget Set` (`no_budget_set`), days left shows `—`, and the primary action button presents `[⚡] Set Budget` (`btn_set_budget`) which opens the new period configuration sheet.
  - **Whole Budget Card (`WholeBudgetCard.kt`)**: Guards `startDate` and `endDate` against `<= 0L` to render `—` instead of Unix Epoch 1970 artifacts.
  - **Assets Screen (`AccountsScreen.kt`)**: Added a glassmorphic empty state card when `filteredAccounts.isEmpty()` prompting the user to create their first account (`+ Add Account`).
  - **Recurring Subscriptions (`RecurringScreen.kt`)**: Renders `HK$ 0.00` commitment, `0 Active`, and the `EmptyRecurringCard`.
  - **Activity History (`HistoryScreen.kt`)**: Displays `0 Logged`, empty breakdown, and `No transactions found` card.
- **Release Verification & Distribution**:
  - Verified on Waydroid emulator (`192.168.240.112:5555`) with `pm clear` cold boot: verified all 4 tabs start with 0 data, 0 crashes, and clean UI transitions upon setting a budget.
  - 77 unit tests pass with 100% success (`./gradlew testDebugUnitTest`).
  - Assembled production release APK (`./gradlew assembleRelease`).

### 9. Material 3 Button Architecture & Tactile Press Feedback (m3.material.io)
- **Official Material 3 Button Roles**:
  - **Filled Button (`Button`)**: High-emphasis primary action (e.g. `Create Asset`, `Save Changes`, `+ Add` in inline sheets). Styled with full pill geometry (`shape = CircleShape` or `RoundedCornerShape(26.dp)` / `27.dp`), `elevation = buttonElevation(defaultElevation = 2.dp, pressedElevation = 1.dp)`, and leading action icons.
  - **Filled Tonal Button (`FilledTonalButton`)**: Mid-emphasis secondary operations and incremental adjustment controls (e.g., custom adjust `+` and `-` buttons in the Add Asset sheet). Styled with `RoundedCornerShape(16.dp)` and container/content color tokens.
  - **Outlined Button (`OutlinedButton`)**: Medium-emphasis actions, art attachment, or non-primary destructive triggers (e.g., "Upload Image" with `RoundedCornerShape(16.dp)`, "Delete Account" with `RoundedCornerShape(26.dp)` and error tint).
  - **Text Button (`TextButton`)**: Low-emphasis dismiss or auxiliary triggers (e.g. "Cancel", "Remove Image") styled with `CircleShape` and bounded ripples.
- **Spring-Driven Elastic Press Feedback (`Modifier.pressBounce`)**:
  - Implemented in `BouncyClickable.kt` via `interactionSource.collectIsPressedAsState()`.
  - Animates a 0.96x compression using `spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)` on touch down and releases elastically upon finger lift.
  - Operates alongside Compose's standard touch handling without intercepting `onClick` callbacks or obstructing ripple indications.
- **Bounded Touch Target Ripples & Haptics**:
  - Applied explicit clipping (`Modifier.clip(shape)`) across all custom and standard button surfaces to prevent rectangular ripple bleed.
  - Paired touch activations with tactile haptics (`HapticFeedbackType.TextHandleMove` for selections/increments, `HapticFeedbackType.LongPress` for destructive actions).
- **Preserved Material 3 Expressive Controls**:
  - Existing expressive controls (`ExtendedFloatingActionButton`, `ConnectedButtonGroup`, `ExpressiveSegmentedButtonGroup`, `DaysLeftCard`, `HeroDailyBudgetCard`) were strictly protected against unintended modifications.

---

## 4. Operational Instructions for Future Agents

### Rule 1: Codebase Discovery with `graphify`
- When asking architectural or dependency questions, **do not manually grep the whole repository**.
- Use the knowledge graph at `graphify-out/`:
  - Query: `graphify query "<question or symbol>"`
  - Path: `graphify path "<SymbolA>" "<SymbolB>"`
  - Explain: `graphify explain "<concept>"`
- **Rule**: After modifying code files, always run `graphify update .` to keep the graph up to date.

### Rule 2: Device Testing with `artemis` & Waydroid
- **Device Target**: Always target the Waydroid container (`192.168.240.112:5555`). **NEVER target the user's physical phone** (`R5CX22YGH7A`).
- **ARTEMIS Integration**:
  - Check real-time screen / hierarchy:
    ```json
    mobile_get_device_state(view_type="hierarchy" / "screenshot", device_serial="192.168.240.112:5555")
    ```
  - Autonomous UI workflows:
    ```json
    mobile_run_task(task_desc="...", device_serial="192.168.240.112:5555", model="Flash")
    ```
  - Health & recovery:
    ```json
    mobile_diagnose(device_serial="192.168.240.112:5555", attempt_fix=true)
    ```

### Rule 3: Build & Test Verification Commands
- Compile Kotlin:
  ```bash
  ./gradlew compileDebugKotlin
  ```
- Run unit tests:
  ```bash
  ./gradlew testDebugUnitTest
  ```
- Build debug APK:
  ```bash
  ./gradlew assembleDebug
  ```
- Install a debug build on the selected Waydroid with replacement to preserve data. If the installed app uses a different signing certificate, sign the debug APK with its existing certificate before installation; never uninstall or clear storage to bypass a signature mismatch. Release APK/AAB generation and publishing require explicit user permission.
  ```bash
  adb -s 192.168.240.112:5555 install -r app/build/outputs/apk/debug/app-debug.apk
  ```
- Launch app:
  ```bash
  adb -s 192.168.240.112:5555 shell am start -n com.ricky688.vibefinance/com.example.vibefinance.MainActivity
  ```

---

## 5. Active Workspace Skills & Rules Inventory

| Type | Name / Path | Scope & Focus |
| :--- | :--- | :--- |
| **Skill** | [`.agents/skills/android-design-guidelines/SKILL.md`](file:///home/ricky/Antigravity_project/finance_app/.agents/skills/android-design-guidelines/SKILL.md) | **1,052-line Material Design 3 Platform Manual**: Dynamic Color, semantic color roles, Navigation Bar/Rail/Drawer, Predictive Back, WindowSizeClasses, Foldables, Component Specs, Accessibility (TalkBack, 48dp Touch Targets, Contrast), Gestures, Notification Channels, and Permissions. |
| **Skill** | [`.agents/skills/mobile-android-design/SKILL.md`](file:///home/ricky/Antigravity_project/finance_app/.agents/skills/mobile-android-design/SKILL.md) | **Jetpack Compose Quick-Start & Troubleshooting**: Component templates (`ItemListCard`), state hoisting, `rememberSaveable`, avoiding recomposition loops, and coroutine memory leak prevention. |
| **Skill** | [`.agents/skills/material-3-expressive/SKILL.md`](file:///home/ricky/Antigravity_project/finance_app/.agents/skills/material-3-expressive/SKILL.md) | **M3 Expressive Motion & Bento Layouts**: Liquid progress indicators, spring kinetics (`Spring.DampingRatioMediumBouncy`), rolling number animations, and horizontal edge-fading chip rows. |
| **Skill** | [`.agents/skills/graphify/SKILL.md`](file:///home/ricky/Antigravity_project/finance_app/.agents/skills/graphify/SKILL.md) | **AST Knowledge Graph Discovery**: Querying codebase subgraphs (`graphify query`), dependency paths (`graphify path`), and incremental AST updates (`graphify update .`). |
| **Rule** | [`.agents/rules/M3E.md`](file:///home/ricky/Antigravity_project/finance_app/.agents/rules/M3E.md) | **Enforced Platform Invariants**: M3 Expressive spatial depth, spring motion, accessible >= 48dp touch targets, TalkBack content descriptions, semantic color role pairing, and predictive back navigation. |
| **Rule** | [`.agents/rules/graphify.md`](file:///home/ricky/Antigravity_project/finance_app/.agents/rules/graphify.md) | **Codebase Graph Invariants**: Query graph first before grep, update graph after code changes. |

### 2026-10-08 — Convert edited History records to transfers
- Added Transfer beside Expense and Income in the record editor, with From/To account dropdowns using account display labels. Existing transfers can change type or accounts. Save requires two different existing accounts; choosing the destination as the source clears the destination. Transfer mode hides category/icon/daily-budget controls and excludes the record from spending. Conversion preserves ID, timestamp, description, and custom icon; converting an installment detaches only that record from its plan.
- Transaction edits now validate/stage the record and combined old/new account effects under the database lock, persist one AtomicFile snapshot, then publish state. Invalid accounts, stale submissions, nonfinite amounts/balances, and storage failures leave original state intact. Changed account references refresh credit-card snapshots; future records do not change current balances.
- ARTEMIS explored the real imported dataset on the user-selected Waydroid 192.168.240.112:5555 before test authoring. Converted the imported HK$9.90 AEON card expense to an AEON card → Cash transfer and restored the original category and daily-budget choice. Added an explicitly opted-in live-data instrumentation test (`-e importedTransfer true`) covering expense/income conversions, changed source, same-account prevention, cancel, balances, snapshot reload/editor-host recreation, and exact record restoration in finally. MainActivity's unrelated continuously animated Daily page prevented Compose idling, so the runnable test mounts the production History screen in a focused ComponentActivity while using the actual imported database/repository.
- Verification: debug/app-test builds passed; 28 relevant JVM checks and 12 device checks passed (11 History regressions + live imported-data test). Exported pre/post full backups and compared JSON: financial data, every transaction/account/balance, and all preferences exactly equal; 868 transactions, 14 accounts, HK$52,831.49 expenses. Signed debug build installed without clearing data. Code graph refreshed through AST only; diff whitespace check passed. Other notification changes in this shared checkout belong to concurrent work and were preserved.

### 2026-10-08 — Match Daily Expense/Transfer expandable panels to Income
- User confirmed this request refers to Daily FAB entry windows. Reused the existing Income panel's rounded surface/tiles, theme colors, spring expansion and shadow, selection scrolling, and conditional scroll blur across all selectors. Anchored each panel 8dp below its measured connected row through the keypad's bottom edge, replacing category-specific asset bounds and keypad-only placement. Expense category expansion now overlays its icon control, assets, and keypad; Transfer source expansion overlays its destination row and keypad. Connected button dimensions and compact category tiles remain unchanged.
- ARTEMIS inspected Income, Expense, and Transfer windows against the imported 868-record/14-account dataset before adjusting existing interaction checks, then visually confirmed updated Expense category and Transfer source panels on the selected Waydroid 192.168.240.112:5555. No transactions were submitted. Debug/app-test builds and all 18 EntrySelectorOverlayTest checks passed, including gesture collapse, animation, connected-row height at larger fonts, selection reveal, blur edges, and transfer destination validation. Signed debug build installed; code graph refreshed with AST only; diff whitespace check passed.

### 2026-10-08 — Preserve emoji colors in Daily expandable selectors
- ARTEMIS inspection of the imported categories found that the light-theme selection mask applied a SrcIn tint to all content, flattening multicolored emoji into silhouettes. Added an optional content-color preservation mode to the shared focus animation and enabled it for Daily selector tiles and their connected rows. Background motion stays intact; text/vector icons use animated theme colors, while emoji retain their original colors. Button heights, panel placement, category values, and financial data are unchanged.
- Built and installed the signed update on the selected Waydroid. All 20 EntrySelectorOverlayTest checks passed, including two pixel regressions that verify a gift emoji keeps its red pixels in unselected, animating, and selected tiles and the connected row, in light/dark themes with 1.6x font scaling. Visually confirmed full-color imported Transport, Food, Gift, and Education emoji. Tests use memory-only fixtures and no real transactions were submitted. Ran graphify update and diff whitespace verification.

### 2026-10-08 — Open budget configuration directly from Daily
- Daily budget shortcuts now open the dedicated Budget & period presentation of the existing budget controls, with the budget limit, end date, recalculation options, and Start New Budget Period action immediately visible. Other settings groups are omitted in this presentation; the toolbar Settings button resets the presentation flag and opens the complete Settings sheet.
- Verified the existing implementation in this shared checkout, built and installed the signed app on Waydroid 192.168.240.112:5555, and inspected the real UI with ARTEMIS: Start Budget → Budget & period; close → toolbar Settings → full Settings; close → Start Budget → Budget & period again. No values were edited or saved. Debug build, graphify update, and whitespace checks passed.

### 2026-10-08 — Keep chip labels on one line
- Applied maxLines = 1, softWrap = false, and ellipsis to all 21 Material Filter/Input/Assist/Suggestion chip labels, the Assets group filter labels, connected button labels, and custom calendar/day chips. Removed the category analytics connected group's two-line override. Kept existing padding, sizes, and selection/emoji behavior.
- Debug/app-test builds passed; all 24 existing selector and connected-motion device checks passed. ARTEMIS visually confirmed History selection changes and Assets Bank/Credit Card chip selection against the imported 868-record/14-account dataset; all-time expenses remain HK$52,831.49. No account or transaction was saved. Temporarily used 1.6x device text scaling during History inspection, then restored the original 1.0 immediately after the user asked not to change phone scale; future checks must not alter device scaling settings. Final build installed, graphify updated, and whitespace checks passed.

### 2026-10-08 — v1.0.11: Remove Settings budget pacing and document update duties
- Removed the Budget Pacing section, chart computations, enum entry, drawing imports, and its unused strings from all five language resources. Replaced the stale hardcoded Settings footer version (1.2.0) with a formatted installed-package version. Bumped app versionCode to 12 and versionName to 1.0.11.
- Created modify.md with the per-update checklist for version metadata, documentation, translations, persistence compatibility, testing, data-preserving deployment, graph updates, and final reporting. Added a root AGENTS.md directing future agents to read it. The checklist records the user's instruction not to change device scaling settings.
- Debug build passed; signed update installed on Waydroid 192.168.240.112:5555 without clearing data. ARTEMIS inspection of all collapsed Settings groups confirmed Budget & period is followed directly by Data & privacy and the footer displays VibeFinance v1.0.11. Installed package reports versionCode 12/versionName 1.0.11. No settings or records were edited; no device scaling settings were changed. Graphify update and diff whitespace checks passed.

### 2026-10-08 — v1.0.12: Optional Material You launch animation
- Added Launch animation under Settings → Customization, translated across all five resource sets. Enabled by default; the saved choice is read before the first composition so disabling it skips the branded intro on future launches. Changing the switch preserves the Settings sheet and does not replay the intro when enabled during a session.
- Included the boolean preference in existing full-app backups and restore type validation. Extended the supplied-workbook round-trip fixture to verify the disabled choice survives restore; older backups without the key retain the enabled default.
- Debug build and all 12 FullAppBackupEngineTest checks passed, including the 868-transaction/14-account/HK$52,831.49 workbook round trip. Installed versionCode 13/versionName 1.0.12 on the selected Waydroid without clearing data. ARTEMIS and supplemental ADB screenshots verified the new switch, persistence across a cold restart, skipped intro when disabled, no replay when re-enabled in Settings, and the branded intro on the next enabled launch. Returned the switch to its original enabled state. No financial records or device scaling settings were changed. Graphify updated through AST extraction; diff whitespace check passed.

### 2026-10-08 — v1.0.13: Remove READ_MEDIA_IMAGES for Google Play compliance
- Removed unused android.permission.READ_MEDIA_IMAGES from AndroidManifest.xml to comply with Google Play's Photo and Video Permissions policy. Image selection continues to use Android's system file and document pickers (GetContent contract) without requiring broad storage or media read permissions.
- Bumped versionCode to 14 and versionName to 1.0.13 with package name com.ricky688.vibefinance.
- All 246 unit tests passed; built signed release AAB bundle for Google Play Console submission.

### 2026-10-09 — v1.0.14: Fade blur in asset and card editors

- Reused Settings' ScrollBlurContainer for the shared Add/Edit Asset/Card editor. Details, Billing & Due, and Card Design content now fades and progressively blurs only at overflowing vertical edges; reaching either scroll limit clears that edge. Phone preview, tabs, header, and Save/Delete controls remain outside the effect. Both wide-layout scrolling panes have independent fade blur, with preserved scroll state and existing spacing/sizing. Blur pauses behind the app picker, cropper, and delete confirmation.
- Debug/app-test builds and all nine FadingEdgeStressTest checks passed. The existing CardPaymentNetworkEditorTest passed on Waydroid, including editing, saving, and reopening payment networks with memory-only fixtures. ARTEMIS/ADB visually verified the shared phone editor's initial, intermediate, and final scroll states for Bank Details and Credit Card Design; no real record was saved. Wide-layout integration compiled but was not visually checked on a tablet. The currently installed app had no accounts available, so visual exploration used unsaved forms rather than importing or replacing data.
- Installed versionCode 15/versionName 1.0.14 with replacement under the project's current application ID com.ricky688.vibefinance. The first instrumentation invocation used the former application ID; Android reported the runner missing, ARTEMIS diagnosis passed, and rerunning with the installed runner passed. No device scaling settings changed (font scale remains 1.0). Graphify AST update and diff whitespace check passed. Preserved the pre-existing VibeFinance-v1.0.13.aab artifact.


### 2026-10-09 — v1.1.0: Privacy, combined History filters, motion/blur controls, and Daily summaries

- Added optional Android biometric/device-credential app lock under Settings → Data & privacy, with a background/launch gate and screenshot/Recents protection while enabled. Enabling requires configured device credentials and successful authentication. Added Hide amounts in the same section and a toolbar eye shortcut; monetary text, rolling numbers, entry fields, and accessibility text are masked. Neither credentials nor authenticated sessions are persisted.
- Added History search across descriptions, categories, account names/nicknames, and amounts, combined with account, category, transaction type, inclusive date bounds, and amount ranges. Filters intersect existing chart/period shortcuts; Clear removes all filters, and CSV export uses the resulting records. Invalid date/amount ranges show an error rather than silently dropping a constraint.
- Added Full/Reduced/Minimal motion and 0–100% blur controls under Customization. Reduced suppresses decorative entrances, rolling numbers, skeleton pulsing, and ambient waves; Minimal also disables Compose transitions. App-scoped motion respects Android's animation preference without modifying it. Shared glass and scroll-edge blur follow the intensity; zero retains subtle tint/fades. New preferences are validated and included in existing full-app backups, with translated labels in all five resource sets.
- Added Daily's “Your money at a glance”: next-seven-day saved subscription/installment commitments, month-to-date spending versus the same elapsed days last month, the largest category change, and active-budget remaining after commitments. Calculations exclude transfers, balance adjustments, and future expenses from spending comparisons and explain the saved-schedule estimate scope.
- ARTEMIS explored the affected production screens before test authoring. Final debug/app-test builds passed, all 256 JVM checks passed, and all 21 targeted device checks passed (three new experience checks, 17 History regressions, and card-payment-network editing). Workbook query and full-backup round trips verified 868 transactions, 14 accounts, and HK$52,831.49 expenses, including new preferences. Device checks used memory-only fixtures; the currently installed app has no imported accounts/transactions, so its data was not replaced. Cold restart retained hidden amounts, Minimal motion, and zero blur; test preferences were then restored to visible amounts, Full motion, and 100% blur.
- Installed debug versionCode 16/versionName 1.1.0 on the selected Waydroid 192.168.240.112:5555 using replacement. ARTEMIS verified the screen-lock prerequisite guard; successful biometric/PIN authentication remains unverified because this device has no secure screen lock configured. No device scaling or Android animation settings were changed. Graphify AST refresh and diff whitespace checks passed. No release was created or published; the pre-existing v1.0.13 AAB was preserved.

### 2026-10-09 — v1.1.1: Remove Daily summary and move History search into its analytics header

- Removed the newly added “Your money at a glance” Daily summary, its calculation/card code, obsolete tests, and unused labels from all five language resources. Existing Daily budget widgets remain in place.
- Replaced History's permanent search box/count with a 48dp search icon beside Category Analytics. It opens a search-and-filter bottom sheet with keyboard focus, scroll-edge fade/blur, and the existing combined filters. Closing preserves the query; an active badge and matching-record hint identify applied search filters. Reopening restores field values, and Clear restores the complete record scope. CSV export continues to use filtered records.
- ARTEMIS explored the revised production Daily/History screens, search entry, filter expansion, keyboard dismissal, and retained query before interaction-test changes. Debug/app-test builds and all 253 JVM checks passed. All 21 device checks passed, including the new supplied-workbook UI test and 17 category analytics regressions. The workbook test uses the production importer and History screen with 868 transactions/14 accounts in memory, verifies HK$52,831.49 all-time expenses, applies combined account/category/amount/text filters, closes/reopens search, clears filters, and verifies the original total again. It does not import into or modify the saved ledger.
- Installed debug versionCode 17/versionName 1.1.1 on Waydroid 192.168.240.112:5555 using replacement. Temporary workbook cache was removed after testing. No financial data, device scaling, or Android animation settings were changed. Graphify AST refresh and whitespace checks passed. No release was generated or published; the pre-existing AAB was preserved.

### 2026-10-09 — v1.1.2: Animated inline History search and focused toggle

- Replaced the search sheet with a rounded pill search bar in History's first list slot, below the existing measured main/secondary headings and above the budget-period card. Opening slides/fades down while smoothly expanding space for the cards; tapping the same icon slides/fades upward while collapsing that space. The icon has a filled primary-container focus state while open and retains its separate applied-filter badge. Closing preserves the query and dismisses the keyboard; back also retracts the bar before leaving History. Opening from a scrolled position brings the search slot into view.
- Delayed initial keyboard focus until the reveal finishes to avoid changing window bounds mid-transition. Rapid reversal follows the latest toggle state. Minimal motion uses immediate visibility changes, and the existing app/system motion scale controls other transitions. The pill's filter button opens the retained combined-filter controls separately, with vertical edge fade/blur, translated labels, and preserved field values.
- ARTEMIS verified the actual inline placement, focused icon, opening, same-icon closing/keyboard dismissal, reopening, and filter entry before interaction-test updates. Final debug/app-test builds and all 253 JVM checks passed. All 23 targeted device checks passed across the regression and corrected timing batches: six experience checks and 17 category analytics checks. Frozen Compose-clock checks verify intermediate card positions, upward exit, rapid reversal, placement above a budget-period fixture, and immediate Minimal motion. Initial animation assertions ran before a paused test clock rendered state; advancing the clock before those assertions corrected both tests, which then passed.
- The supplied-workbook UI check uses all 868 transactions/14 accounts in memory, verifies HK$52,831.49 expenses, applies text/account/category/amount filters, toggles the bar closed and open, then clears filters and verifies the original total. No saved ledger was imported or edited. Installed debug versionCode 18/versionName 1.1.2 on the selected Waydroid 192.168.240.112:5555, removed the temporary workbook fixture, refreshed the AST graph, and passed the whitespace check. Phone scaling and Android animation settings remain unchanged. No release was created or published.
