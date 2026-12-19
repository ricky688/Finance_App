# VibeFinance 📊✨

VibeFinance is a modern, high-fidelity personal finance and daily budgeting Android application. Built using Jetpack Compose and Kotlin, it delivers a state-of-the-art visual experience with interactive animations, custom card layouts, and local data persistence. The design is highly inspired by the daily budgeting philosophy of **[Buckwheat](https://github.com/danilkinkin/buckwheat)** and the refined Material 3 UI/UX architecture of **[ImageToolbox](https://github.com/T8RIN/ImageToolbox)**.

---

## Compact navigation rail (1.6.41)

The navigation rail stays 80dp wide on tablets and desktops. Use the arrow keys to move between destinations and long-press an action for its label. Compact-width, compact-height and tabletop windows keep bottom navigation.

## Adaptive History and Recurring (1.6.38)

History shows totals for the current results beside the list when there is room. Transfers and balance adjustments are excluded from income and spending. Select a transaction to inspect it, then close the detail to return to the summary. Recurring keeps filters near the top, shows renewals and charts in the second column, and keeps the subscription or installment draft when the window changes size. Single-column layouts offer calendar export from the summary. See the [adaptive layout notes](docs/adaptive-ui-plan.md).

## Adaptive Daily and Assets (1.6.37)

Daily and Assets choose columns from usable content width, window height, font scale and separating vertical folds. Daily reserves space for transaction entry when possible. Assets shows the portfolio beside the list when accounts exist. Editing keeps the same draft and selected section across compact and wide layouts. See the [layout plan](docs/adaptive-ui-plan.md) and [offline prototype](docs/adaptive-ui.html).

## Wear OS reading update (1.4.3)

The Wear companion emphasizes today's allowance, groups period details, simplifies its Tile, and retains valid cached amounts with a quiet offline notice. Its signed release now enables R8 and resource shrinking. API 36+ remains supported; see [Wear setup and validation](docs/wear-os.md).

## 🚀 Features

### Manual income reminders (1.6.30)
- Enable **Settings → Income reminders** to learn the local times when you manually record income. Review suggested weekday times or monthly dates for a specific category, change the schedule if needed, and confirm it before notifications begin.
- Reminders skip days or months where the relevant income has already been recorded. A notification opens Add Income for you to fill in. Learning stays on the device and can be cleared from Settings.

### Check for GitHub updates (1.6.29)
- Open **Settings → About → Check for updates** on GitHub builds to compare the installed Android version code with the latest stable release. When an update is available, About shows its version and release notes and links to the official GitHub release. Play installs link to Google Play.
- See the [GitHub APK distribution instructions](specs/002-github-update-check/quickstart.md) for the build flag and required asset name.

### Editing an expense's budget classification (1.6.26)
- In History, tap the daily budget status in an expense's details to open its editor. Turn off **Count toward daily budget** and save to mark it as non-daily. Quick Money Back and AA Split show when a linked repayment will be excluded from the budget.

### Money back budget allocation (1.6.25)
- Eligible repayments restore the receiving period's remaining budget immediately. Today's allowance gains a share based on the number of days left, including today. Add Income → Money back previews today's increase before saving.

### Wear OS API 36+ support (1.4.2)
- The watch companion now supports Android 16 / API 36 and newer while targeting Android 17 / API 37. Existing read-only budgets, opt-in sharing and privacy expiry remain unchanged. See [Wear OS setup and validation](docs/wear-os.md).

### Wear OS 7 budget companion (1.4.0)
- Optional read-only watch app and Budget Tile for Android 17 / Wear OS 7 (API 37+). Phone sharing is off by default; cached amounts have a maximum 15-minute validity period. No watch transaction entry or financial database changes.
- See [Wear OS setup, privacy and verification](docs/wear-os.md) for installation, test commands and runtime-validation limitations.

### Google Drive transaction conflicts (1.6.21)
- Google Drive sync uses the latest change to each transaction. A recorded deletion wins over an older copy, and a later edit or Undo can supersede the deletion. Transactions independently added on both devices are retained.
- Update all devices that sync to the same Drive account. If an older app already brought back a deleted transaction, delete it again on the updated app so the deletion can sync.

### Cloud-sync balance migration protection (1.3.44)
- Sync retains the local snapshot's migration marker, saved custom fields, notification templates and ID counters. Loading a sync snapshot without the completed balance-migration marker is rejected before writing, preventing historical credit-card transfers from increasing debt again.
- Existing balances, including manual corrections, are retained; this update does not automatically reverse past corruption or restore an old backup. Broader transaction-conflict, deletion and balance reconciliation behavior of cloud sync is unchanged.

### NFC-assisted transit origins (1.3.43)
- Optional, off by default: Settings → Smart logging & notifications → MTR transit → NFC-assisted origin estimate. Requires Android16+, compatible NFC hardware, connected notification access, automatic logging, precise location and background location. It observes the phone near a reader; a physical Octopus used while the phone stays in a pocket cannot be detected. No wallet-role/routing/Reader Mode changes or card-content access.
- First RF ON requests a location for up to five seconds, coalescing250ms RF gaps and sharing requests for10s. Positions must be fresh (15s) and accurate (100m) to become evidence. Recognized payment receipts exclude tap candidates within a30s association window; ambiguous associations stay unusable. This timing heuristic may exclude an unrelated near-simultaneous payment, and missing receipts do not prove entry.
- At MTR exit, fare-matching origins require clear position evidence when multiple stations share a fare. Ties/weak evidence show “Origin unconfirmed” instead of choosing the first station. Existing incorrect records are not rewritten. Origin candidates are bounded to32, private and excluded from backups; they are unusable after two hours and pruned on next access, or cleared when disabled. The opt-in setting itself uses the existing typed backup store.
- NFC callbacks depend on the notification-listener process remaining connected/alive; “Registered” is not a guarantee of reception. Underground fixes, delayed notifications and locked-screen behavior need real-device validation of the integrated feature. The separate diagnostic probe remains independent.

### Familiar street-map colors (1.3.42)
- OSM transaction maps use a Google Maps-inspired street palette: pale blue water, soft green parks, white local roads, pale yellow highways and restrained gray buildings. Dark mode uses charcoal land, navy water and muted green parks. Vector geometry, Chinese labels, attribution, map providers and payment-location permissions are unchanged; no Google tiles or API key are introduced.

### On-demand payment location permissions (1.3.41)
- Settings → Smart logging now shows system location/background-permission status and a shortcut to Android settings. Background payment locations require the user's optional **Allow all the time** permission on Android 10+, with precise location recommended for station matching. Declining keeps financial logging available without background locations.
- Payment notifications use cancellable parallel current-location requests with a shared five-second acquisition window, including API24 compatibility. They no longer start continuous tracking. Cached positions retain their original timestamps and expire after three minutes. Indoor fixes and Android background throttling can still prevent a location; no position is fabricated. Saved maps use the OSM vector renderer below.

### Sharp OSM vector maps in transaction details (1.3.40)
- Transaction locations now use MapLibre Native with OpenFreeMap's OSM-derived vector tiles, light/dark styles and local CJK glyph rendering. Existing start/end coordinates and straight route overlays remain; this is not a rail-track routing engine. Chinese name labels prefer available Chinese/local names. No Google tile endpoints, API key, billing account or location permission is needed to view a saved location. Existing Radar maps and GNSS/fare logic are unchanged.
- Native attribution links are retained. A loading indicator, retry action and 30-second loading timeout handle network failures. The public map service is donation-supported and has no SLA; current provider details: https://openfreemap.org/ and https://openfreemap.org/quick_start/.

### Expandable navigation and framed content (1.3.28)
- Rail layouts have a Menu toggle, native Expressive collapsed/expanded labels, and a 28dp rounded content surface with a subtle outline and 8dp spacing. Expansion overlays content below 1200dp; wider windows expand inline. Compact bottom navigation remains. Selection, Add and Settings dismiss the overlay before opening their destination. Rail state survives recreation and follows motion preferences.

### Four-screen adaptive workspace (1.3.27)
- Windows 600dp and wider use a scrollable navigation rail with transaction creation above destinations and Settings below. Daily rearranges existing cards into two columns; Accounts and History add native Navigation3 inspection scenes, switching panels when space is tight. Recurring keeps its overview/list beside renewals and calendar-export status. Content stays centered within 1200dp. Narrow columns adapt monetary text and card grouping for larger fonts. Original financial flows and compact-phone behavior remain.

### Keep browsing choices when the window changes (1.3.25)
- Asset filters, Recurring filters/timeline view and History analytics period/month use saveable state so Activity recreation during rotation or resizing retains these choices. Existing account/transaction editors, persistence and navigation behavior are otherwise unchanged.

### Multi-device layout & Bento optimization (1.3.23)
- Clamped daily Bento proportions (`[110.dp, 156.dp]`) so cards scale naturally across compact phones without blowing up on tablets and landscape screens. Compact edit headers protect control buttons with ellipsis truncation on narrow displays. Responsive category symbol picker adapts column count (3 or 4 cols) to modal width. Harmonized asset balances and balanced NAV asset/debt distributions across screen sizes.

### Adaptive navigation (1.3.22)
- Compact windows retain bottom navigation. Medium/expanded windows use a labeled scrollable navigation rail, and the four main feeds stay centered within840dp. Actual window constraints drive the layout, including split-screen resizing; editors continue to cover the full window.

### Flexible money back (1.3.21)
- Income → Money back supports optional original-expense links. The full received amount restores the receiving-period budget even when it exceeds the expense; standalone repayments are excluded from ordinary income too. History can link, unlink or convert these records. Backup format4 preserves standalone repayments and accepts older backups; older apps reject new backups.

### Asset scroll work off the UI thread (1.3.12)
- Account thumbnails and linked-app icons load on an IO dispatcher instead of blocking lazy-list composition. Linked-app availability uses the same asynchronous icon lookup. Real-device tracing identified expensive card precomposition; release performance improvement still needs a controlled before/after measurement.

### Same-day repayment links and floating close (1.3.11)
- Original expenses on the repayment’s local calendar day are selectable even when their recorded time is later. Picker, History editing and durable validation use the same day-based rule; unposted future expenses and excessive repayments remain blocked. Original receipt IDs/times are preserved. The expense-search dialog now has a floating Close action and safe list-bottom spacing instead of a dedicated footer.

### Repayment expense date/search filters (1.3.10)
- In Add Income or History repayment editing, search original expenses by description/category and select a calendar day (for example the 26th); clear the date to show all eligible days. Dates use local calendar days, independently of the record’s time. The bounded search-results viewport shares overflow-aware fade/blur with the account picker and respects the global blur preference. Results fade/reposition smoothly, with Reduced/Minimal motion support.

### Account-picker edge blur (1.3.9)
- The account-selection bottom sheet shared by Expense, Income and Transfer fades and progressively blurs overflowing list edges. Header/close/add controls stay sharp; reached edges clear automatically. The app blur preference is respected, with an alpha-fade fallback below Android 12. Expandable category/account panels retain their existing treatment.

### Readable auto-logging app summary (1.3.8)
- Settings → Smart logging gives the allowed-app title and enabled count their full width. App previews and the manage action sit on a separate horizontally scrollable row, keeping long labels readable in narrow drawers.

### Buckwheat-inspired amount hierarchy (1.3.7)
- Short transaction amounts use an expressive 80sp maximum with a smaller currency label. Long values adapt to the available width while a fixed input height keeps the following cards stable during focus changes. Native editing and Roboto Flex focus motion remain. See `docs/fonts/RobotoFlex.md` for the source reference and sizing details.

### Taller focused amounts (1.3.6)
- Focused transaction amounts use a slightly taller Roboto Flex figure-height endpoint (YTFI 788, previously 760). Resting figures, digit widths, field bounds and the currency label stay unchanged. Existing focus/blur motion and Reduced/Minimal preferences are preserved.

### Edit repayments in History (1.3.5)
- History → edit an Income record → Money back links that existing record to an original expense. Existing repayment rows now open the same editor for amount, receiving account, note or source changes. Turn Money back off to convert it to ordinary income. Saves update the same ID/date atomically, reverse old account effects and apply the replacement once; failed saves keep the draft open. The limit excludes the repayment being edited, and source expenses must be no later than the received date.

### Roboto Flex amount emphasis (1.3.4)
- Transaction entry uses bundled, offline Roboto Flex digits. Focusing the amount smoothly raises the figures and slightly strengthens their grade; Done/blur returns them to rest. Tabular advances and a fixed line box keep surrounding content stable, including the currency label. Reduced/Minimal motion is respected; Android 24/25 use a static Roboto Flex fallback. Font provenance and license are recorded in `docs/fonts/RobotoFlex.md`.

### Stable entry transitions (1.3.3)
- Money back is available through the Add Income switch; its separate Daily button and sheet were removed. Category visibility and repayment options now share bounded layout timing, with spacing included in the animated region. Category row/grid changes crossfade inside one clipped size transition, keeping the asset selector stable when animations finish.

### Inline repayment switch (1.3.2)
- In Add Income, turn on Money back in the amount/note panel. Linked expense selection and its remaining recoverable amount expand underneath with the app's motion settings. Use the same amount, receiving account, note and Save button; ordinary income categories are hidden while repayment is enabled. Turning it off keeps the draft and restores normal income entry. The separate Daily repayment shortcut remains available.

### Repayments from Add Income (1.3.1)
- Daily → Add → Income → Money back opens the linked repayment flow with the current amount (converted to HKD when available), receiving account and note. Cancel returns to the untouched income draft; successful repayment closes the entry page without creating ordinary income. The original Daily Money back shortcut remains available.

### Money back and flexible subscriptions (1.3.0)
- Daily → Money back links a partial/full repayment to its original expense, credits the receiving account/card and restores the budget on the received date. These records are distinct from income and retain their links in History and full backups. Expenses excluded from the daily budget remain excluded. Delete repayment records first before removing/changing the type of their original expense.
- Subscriptions repeat every 1–999 days, weeks, months or years. Monthly estimates and calendar exports use the same interval as automatic charging; legacy subscriptions keep interval 1. Month-end advances clamp naturally, and calendar snapshots retain the existing re-export notice for explicit month-end occurrences.
- For manual subscriptions, select **Record renewal** in Recurring and choose the next expiry date. Confirming records the payment and sets the next reminder using that date.

### Neutral press ripples (1.2.102)
- Informational card backgrounds use a neutral gray press ripple rather than inheriting a colored text/icon tint. Their tap haptics and corner morphs remain; pointer hover stays unhighlighted. Navigational controls retain their existing ripple colors.

### Tactile cards without hover highlighting (1.2.101)
- Informational Daily cards retain tap haptics, press ripple and corner morphing, while their backgrounds do not highlight on mouse hover. This applies to Spending Trend, Financial Rhythm/Spending Calendar, Category Analytics, min/max spending and forecast cards. Background taps do not navigate; child controls retain their actions.

### Category Analytics pointer targets (1.2.100)
- The Daily Category Analytics card background stays static. Its title and category rows retain their individual rounded hover feedback and navigation, without stacking a whole-card highlight underneath. The title is inactive when there is no category data.

### Consistent pointer feedback (1.2.99)
- Shared Material buttons and actionable cards use one native, shape-clipped hover/ripple layer instead of stacking a custom overlay. Flat buttons keep zero hover elevation so semi-transparent backgrounds do not reveal rectangular shadow cutouts. Existing press-shape animations remain.
- Spending Trend, Financial Rhythm/Spending Calendar, min/max spending and forecast card backgrounds no longer pretend to be clickable. Their actual mode switches, dates and action controls remain interactive; the informational recalculation hint is also static.

### Smoother Daily and color-scheme sheets (1.2.98)
- Native sheets open with a bounded 320ms deceleration and close with a faster 220ms acceleration, with a coordinated scrim. System/app motion duration settings still apply and inner controls retain their existing motion scheme.
- Daily budget setup/recalculation/info, calendar details and Color scheme wait for native exit before their button callbacks remove the sheet or open the next screen. Repeated close/confirm taps commit once; mandatory recalculation still requires a choice. Removed the extra bouncy size animation around new-period setup.

### Roomier settings rows (1.2.96)
- Appearance rows use at least 88dp height, 16dp vertical padding and 4dp title-to-description spacing, growing naturally for larger text. Expanded settings and privacy groups have more space beside dividers; privacy descriptions also have a 4dp gap below their titles. Existing horizontal content padding remains.

### Inset settings dividers (1.2.97)
- Settings and palette cards use 1dp `outlineVariant` separators inset 16dp from both card edges, including expanded headers and privacy/data groups. Text and buttons keep their spacing. History and menu group boundaries retain their existing layouts; dashboard cards retain their spacing.

### Bespoke Animated Category Illustrations (1.2.93)
- Custom Canvas-rendered internal component animations for 15 primary categories matching user physical specifications:
  - **Food**: Knife and fork tilt and touch each other twice (clink! clink!) with contact spark flashes.
  - **Coffee**: Coffee cup fills from bottom (0% to 100%), then wavy steam curls up to show it is hot.
  - **Shopping**: An item drops directly from above into the shopping bag with impact squash-and-stretch.
  - **Transit & Car**: Vehicle engine starting with vertical vibration rumble, rear exhaust smoke puffs, rev, and launch.
  - **Flight**: Airplane flies up off the top edge and loops in from the bottom like Android's flight mode animation.
  - **Home**: Warm amber window/door light illuminates inside while chimney smoke puffs float out.
  - **Bills**: Minimal `$` dollar sign pops up from the receipt paper and floats to the left.
  - **Health**: Heartbeat ECG pulse wave sweeps across the medical cross with cardiac pulse and radiating healing ripple ring.
  - **School**: Graduation cap tosses high up into the air with swaying tassel and floats softly back down.
  - **Fitness**: Dumbbell is lifted twice: Lift 1 curls up and returns; Lift 2 powers up higher with a peak hold and gym floor impact.
  - **Gift**: Gift box anticipation jiggle with lid popping open and bursting confetti sparkles.
  - **Games**: Gamepad played with D-pad thumb shifts and rapid action button combo flashing.
  - **Movies**: Clapperboard top arm opens and claps shut twice (CLACK! CLACK!).
  - **Pets**: Three cute cat paw prints step across one by one from left to right.
  - **Work**: Briefcase is lifted from the floor by its handle, swings with walking momentum, and sets down.
- Re-tapping any selected category chip replays its full custom animation.
- Zero parent recompositions via GPU layer rendering, with complete adherence to user motion preferences (Full, Reduced, Minimal).

### Category-Tailored Physical Kinetic Choreography (1.2.92)
- Multi-stage physical animations tailored to the real-world action and metaphor of each category icon across transaction entry (`LazyRow` & `FlowRow`) and recurring transaction selectors:
  - **Transport**: Car engine ignition vibration rumble -> rev lean back -> acceleration surge launch.
  - **Food & Dining**: Knife & fork raise -> sharp downward slice impact with squash -> spring clink.
  - **Shopping & Groceries**: Upward handle pull -> pendulum bag swing -> weighted landing settle.
  - **Entertainment & Subscriptions**: Projector film reel stutter crank -> high-speed 360° accelerated spin-up.
  - **Gaming**: Rapid 4-way D-Pad combo dashes -> button smash squash -> victory spring pop.
  - **Utilities & Electronics**: High-voltage lightning arc zap strobe with jagged angle flicker.
  - **Housing & Rent**: Upward roof stretch -> firm downward foundation stomp lock.
  - **Health & Medical**: Cardiac double pulse rhythm (Lub-DUB).
  - **Fitness & Gym**: Straining dumbbell bicep curl lift -> peak contraction hold -> weighted thump.
  - **Travel & Holiday**: Runway taxi roll -> nose pitch up -> soaring takeoff climb.
  - **Savings / Salary**: Piggy bank coin drop impact -> joyful jiggle wobble -> satisfied rebound.
  - **Education & Tuition**: Graduation cap toss launch -> drifting flutter descent.
  - **Gift**: Excitement box jiggle -> explosive lid pop.
  - **Investment**: Upward diagonal trend leap.
  - **Software / AI**: CPU memory clock cycle pulse surges.
- Re-tapping an already-selected category chip replays its full bespoke choreography.
- 100% GPU `graphicsLayer` execution (`scaleX`, `scaleY`, `translationX`, `translationY`, `rotationZ`) maintaining zero layout recomposition and full adherence to user motion preferences (Full, Reduced, Minimal).

### Expressive Category Icon Animations (1.2.91)
- Micro-interactions for category icons across the transaction entry panel (`LazyRow` & `FlowRow`), recurring transaction category selectors, and expense icon pickers.
- Category-tailored spring gestures: Food wobble, Transport forward surge, Shopping bag swing, Entertainment/Subscription 360° spin, Gaming controller tilt, and Utilities/Housing spring pops.
- Reselection replay: Tapping an already-selected category chip replays its full kinetic micro-gesture without layout recomposition.
- Animated "+ Add Category" button with 90° spring rotation upon tag cloud expansion and micro-scale bounce.
- 0-recomposition GPU layers (`graphicsLayer`) with full support for user motion preferences (Full, Reduced, Minimal).

### Material 3 Expressive Hover State Layer (1.2.90)
- Global pointer hover state layer (`Modifier.expressiveHoverLayer`) across Cards, Buttons, Connected Button Groups, and List Rows.
- Expressive Lift & Specular Rim Glow: 8% dynamic tint overlay, 1.5dp spring lift for cards (`1.dp` for buttons), and 1.5dp top-edge specular rim glow (12% alpha).
- Zero-recomposition GPU layers (`graphicsLayer`, `drawWithContent`) and outline-aware shape clipping.
- Tiered user motion preferences: Full (spring lift + tint + rim glow), Reduced (tint + rim glow without translation), and Minimal (static snap).

### Guided transaction entry (1.2.90)
- Tap Done on the amount keyboard to dismiss it and reveal the expanded Expense/Income categories. Choosing a category then opens the existing asset picker. Transfers guide you through source, then destination, excluding the source account.
- Zero amounts stay in the amount field. Dismissing a picker ends guidance; manual editing remains available and saving always requires confirmation.

### Reselection icon micro-interaction replay (1.2.89)
- Re-clicking an already-selected bottom navigation tab (Daily, Assets, Recurring, History) or Assets category filter (All accounts 🐷, Assets 🏛️, Debit Cards 👛, Credit Cards 💳) replays its expressive icon motion and haptic feedback.
- Animations run smoothly with zero parent recomposition in GPU layers and respect user motion settings.

### Responsive Daily budget cards (1.2.88)
- The Days Left card stays square; the adjacent Remaining/Spent card follows its height using the available row width, retaining the existing 60:40 width balance and entrance animations.

### Assets category filter icon micro spring pop (1.2.87)
- Category filter buttons on the Assets screen (All accounts 🐷, Assets 🏛️, Debit Cards 👛, Credit Cards 💳) perform an expressive 2.5dp micro-lift and spring bounce when selected (`scale: 1f -> 1.20f -> 1.08f`), while keeping the adjacent account count and label steady.
- Frame animations run entirely in GPU layers with zero parent recomposition, and dynamically respect Full, Reduced, and Minimal motion preferences.

### Restored editor navigation (1.2.86)
- Daily and Recurring FABs open and close their full-screen editors with the original right-edge slide, fade and scale. The bubble expansion/morph is removed; plus-icon micro-interactions and recurring draft restoration remain.

### Non-daily spending in the Daily trend (1.2.84)
- Daily mode stacks non-daily expenses in gray above the existing daily-budget bars, with a matching selected-day amount. The chart range includes the full stack.
- The curve, cumulative summary and daily average still use daily-budget spending only. Transfers, income and balance adjustments do not become expense bars.

### Expressive action icons (1.2.83)
- Recalculate uses the original refresh icon for a clockwise spring turn and a completion pulse, blocking repeat activation while animating. Its existing budget sheet remains unchanged.
- Daily’s original plus icon follows transaction entry state between 0° and 45°, with an opening pulse. The full-screen editor still covers the FAB while open; the existing strength-aware virtual-key haptic is retained once per opening.
- The original receipt camera icon performs a brief shutter pulse before opening the existing image picker. Duplicate launches are blocked through selection/scanning; cancellation restores availability and preserves the draft.
- Animated rotation/scale reads stay in GPU layers. Reduced/Minimal motion skips playful movement, and preference changes reset in-flight tap effects.

### Expressive bottom-navigation icons (1.2.82)
- Switching tabs plays a one-shot Daily jelly bounce, Assets column lift, Recurring clockwise loop-arrow rotation or History row swipe. Icons return to rest; their 24dp slots, labels and native selection indicators remain stable.
- History rows move right out of view and return from the left, staggered from top to bottom. Assets columns lift gently from left to right, joined by a subtle independent roof lift and a delayed base lift. Every layer returns to its original position; the whole bank does not scale.
- Retains the original Home, AccountBalance, AutoMode and List icons. Only AutoMode’s original circular-arrow path rotates; its center sparkle and surrounding marks stay fixed.
- Geometry is read only in GPU-layer lambdas. Reduced/Minimal motion skips these effects; existing strength-aware selection haptics are retained without an extra vibration.

### Stable transaction mode transitions (1.2.78)
- Expense, Income and Transfer preview/classification cards use coordinated crossfades and eased container resizing. Mode-specific cards no longer expand and collapse against each other or bounce their surrounding layout. Keyboard and draft retention remain intact.

### Ready-to-type transaction entry (1.2.77)
- Opening transaction entry focuses the amount and shows the numeric keyboard after page entrance. Expense, Income and Transfer retain the same amount field and open keyboard; manually hiding it remains respected during mode changes.

### Overlapping logo Easter egg (1.2.76)
- Repeated five-tap logo triggers add independent flying-cash flocks. Earlier flocks finish naturally without restarting or clearing newer ones. The overlay stays non-blocking and respects motion settings.

### Stable remaining-budget layout (1.2.75)
- Daily’s remaining-budget card resolves its typography and padding from the available size before its first placement, preventing the extra text-layout jump when returning from another tab. Existing entrance, wave and Remaining/Spent transitions are retained.

### Bank & FPS Incoming and Outgoing Notification Interception (1.2.74)
- **Mox Bank & Emoji Prefix Support**:
  - Automatically strips decorative notification emojis (`💰 💖 `, `🎉`, `✨`, `💸`) while preserving asterisk-masked names (`WEN R******`).
  - Added preposition anchor `(?:^|[\s，,。\n]+)([^，,。\n]+?)\s*(?:已向|向)(?:你|您|閣下)(?:付款|轉[賬帳]|支付|匯款)` to extract counterparties from incoming payment notifications.
  - Package-aware asset resolution maps `com.mox.bank` to `Mox Bank` and accurately disambiguates `\bpayme\b` from packages containing `.payment`.
- **Bank & FPS Transfer Interception (1.2.73)**:
  - Supports `港元` and `港幣` currency prefixes/suffixes and CJK-resilient card/account number extraction (e.g. `012...230` -> `230`, `763-709XXX-888` -> `888`).
  - Correctly intercepts outgoing FPS transfers (`BOCHK 中銀香港`) and incoming deposits (`恒生個人理財`), classifying them into `Transfer` category with `isExcluded = true`.

### Ultra-Smooth Decelerated Pacing for Expense & Income Icons (1.2.72)
- **Extended Stroke Draw-in Duration (1200ms) with FastOutSlowInEasing (`MainScreen.kt`)**:
  - Increased `drawProgress` animation duration for `TransactionMode.EXPENSE` and `TransactionMode.INCOME` from `680ms` to `1200ms`.
  - Switched from `MotionTokens.emphasized` to `tween(1200, easing = FastOutSlowInEasing)` to eliminate rapid front-loaded speed spikes, establishing an even, luxurious stroke animation pace across the entire path.
  - Re-anchored path progress phases:
    - Main zig-zag line stroke progresses steadily until `p = 0.78f` (~930ms).
    - Arrowhead emerges smoothly from `p = 0.65f` to `1.0f` (~780ms - 1200ms).

### Mode Switcher Animated Icon Duration & Speed Tuning (1.2.71)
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

### Material 3 Expressive UI/UX Parity for Subscription & Installment Entry Pages (1.2.70)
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

### Interactive Motion Orchestration for Compact/Detailed View Toggle in AssetsScreen (1.2.69)
- **2-Phase Icon Motion & Turnaround Glyph Swap (`AccountsScreen.kt`)**:
  - Detailed -> Compact: Phase 1 focuses with an emphasized burst scaling up to `1.25x` (`150ms`, `MotionTokens.EmphasizedDecelerate`), morphs the glyph from `ViewStream` to `ViewAgenda` at the momentum peak, and Phase 2 settles smoothly down to the compact resting scale `0.90x` (`16.dp` equivalent) via `Spring.DampingRatioMediumBouncy` and `Spring.StiffnessMediumLow`.
  - Compact -> Detailed: Phase 1 squashes down into an accelerated trough scaling down to `0.75x` (`150ms`, `MotionTokens.EmphasizedAccelerate`), morphs the glyph back to `ViewStream` at the momentum turnaround, and Phase 2 blooms smoothly back up to the standard resting scale `1.0x` (`18.dp`).
  - Zero-recomposition GPU layering: animated scaling runs strictly inside `Modifier.graphicsLayer` to prevent layout re-measuring or container stutter.
- **Directional Slide & Soft Fade Label Transition**:
  - Encapsulated button label text inside `AnimatedContent`:
    - Switching to compact: directional downward slide (`slideInVertically { -it / 2 }` + `fadeIn(150)`) paired with `slideOutVertically { it / 2 }` + `fadeOut(150)`.
    - Switching to detailed: directional upward slide (`slideInVertically { it / 2 }` + `fadeIn(150)`) paired with `slideOutVertically { -it / 2 }` + `fadeOut(150)`.
- **Accessibility & Reduced Motion (`MotionLevel.MINIMAL`)**:
  - Evaluates `LocalExperience.current.motion == MotionLevel.MINIMAL`. When reduced motion is preferred, icon scaling and glyph swaps snap instantly with `EnterTransition.None togetherWith ExitTransition.None`.
  - First-composition guard prevents accidental animations on initial screen entry.

### Material 3 Motion Tokens & MotionScheme Comprehensive Component Application (1.2.68)
- **Component Application of MotionTokens & MotionScheme**:
  - **SpendsCalendar.kt**: Applied `MotionTokens.standardEnter()` / `MotionTokens.emphasizedEnter()` and `MotionTokens.standardExit()` / `MotionTokens.emphasizedExit()` to the `ExpressiveDualViewSwitcher` checkmark transition, and `MaterialTheme.motionScheme.fastEffectsSpec<Float>()` to the dual view mode transition crossfade.
  - **HomeScreen.kt**: Applied `MotionTokens.standardEnter()` / `MotionTokens.emphasizedEnter()` and `MotionTokens.standardExit()` / `MotionTokens.emphasizedExit()` to the category filter reset button `AnimatedVisibility`.
  - **CategoryBreakdownCard.kt**: Applied `MotionTokens.emphasizedEnter()` / `MotionTokens.standardEnter()` and `MotionTokens.emphasizedExit()` / `MotionTokens.standardExit()` to the interactive category detail popover card `AnimatedVisibility`.
  - **RecurringScreen.kt**: Applied `MotionTokens` to category filter reset `AnimatedVisibility`, category breakdown center text transition `AnimatedContent`, and subscription/installment item removal `AnimatedVisibility`.
  - **MainScreen.kt**: Applied `MotionTokens.emphasizedEnter(220)` to `sheetDepthProgress`, `MotionTokens.emphasizedEnter(180)` / `MotionTokens.emphasizedExit(120)` to FAB `AnimatedContent`, `MotionTokens.emphasizedEnter(210)` / `MotionTokens.emphasizedExit(90)` to `tabChangeTopLevel` `AnimatedContent`, and `MotionTokens.emphasized(320)` to transaction mode switch indicator drawing progress.

### Global Expressive Button Style & Shape Morphing Suite (1.2.67)
- **Theme-Level Button Shape Style (`CompletePressButtons.kt`, `Theme.kt`)**:
  - Implemented `AppButtonDefaults` compliant with Material 3 Expressive guidelines:
    - Resting shape: `CircleShape` (stadium pill).
    - Pressed shape: `RoundedCornerShape(percent = 32)` (smooth rounded rectangle).
    - `AppButtonDefaults.shapes(shape, pressedShape)` builder utilizing `ButtonDefaults.shapes(...)`.
  - Exposed `LocalAppButtonShapes = staticCompositionLocalOf<ButtonShapes?> { null }`.
  - Integrated `LocalAppButtonShapes provides AppButtonDefaults.shapes()` into `CompositionLocalProvider` within `VibeFinanceTheme` in `Theme.kt`.
- **Public Expressive Button Suite (`AppButton`, `AppFilledTonalButton`, `AppOutlinedButton`, `AppTextButton`)**:
  - Encapsulated `@ExperimentalMaterial3ExpressiveApi` within internal button implementation, providing clean non-experimental public overloads for standard button callers.
  - Provided `@ExperimentalMaterial3ExpressiveApi` overloads for callers requiring custom `shapes: ButtonShapes`.
  - Upgraded `CompletePressButton`, `CompletePressFilledTonalButton`, `CompletePressOutlinedButton`, and `CompletePressTextButton` to default to `shapes: ButtonShapes = defaultButtonShapes()`.
- **Motion Reduction Compliance (`CompletePressShape.kt`)**:
  - Wired `LocalExperience.current.motion == MotionLevel.MINIMAL` support into `rememberCompletePressProgress`, automatically executing `snap()` when reduced motion is preferred.
- **Consumer Adoption**:
  - Migrated dialog action buttons in `HeroDailyBudgetCard.kt` and statement action buttons in `SpendsCalendar.kt` to `AppButton` and `AppTextButton`.

### Material 3 Motion Tokens & Root Expressive MotionScheme Integration (1.2.66)
- **Official Material 3 Easing Sets & Duration Tokens (`Motion.kt`)**:
  - Implemented centralized `MotionTokens` implementing the official Material 3 Motion specification:
    - **Emphasized Easing Set**: `Emphasized` (`CubicBezierEasing(0.2f, 0f, 0f, 1f)`), `EmphasizedDecelerate` (`CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)`), and `EmphasizedAccelerate` (`CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)`).
    - **Standard Easing Set**: `Standard` (`CubicBezierEasing(0.2f, 0f, 0f, 1f)`), `StandardDecelerate` (`CubicBezierEasing(0f, 0f, 0.2f, 1f)`), and `StandardAccelerate` (`CubicBezierEasing(0.3f, 0f, 1f, 1f)`).
    - **Expressive Overshoot Curve**: Standardized `FancyTransitionEasing = CubicBezierEasing(0.48f, 0.19f, 0.05f, 1.03f)`.
    - **Material 3 Duration Tokens**: `DurationShort1` (50ms) through `DurationExtraLong4` (1000ms).
    - **Convenience Animation Spec Builders**: `emphasized()`, `emphasizedEnter()`, `emphasizedExit()`, `standard()`, `standardEnter()`, `standardExit()`, and `fancy()` spec helpers.
- **Root-Level `MotionScheme` Injection (`Theme.kt`)**:
  - Wired `MotionScheme.expressive()` as the default motion scheme directly into `MaterialTheme(motionScheme = ...)` at the root theme level.
  - Automatically falls back to `MotionScheme.standard()` when `motion == MotionLevel.MINIMAL`, fully respecting reduced-motion accessibility settings.
  - Provided overloaded `VibeFinanceTheme` constructors to prevent caller pollution from `@ExperimentalMaterial3ExpressiveApi`.
- **Centralized Motion Token Adoption**:
  - Cleaned up ad-hoc curves across `SettingsDrawerHost.kt`, `AssetEditorMotion.kt`, and `HistorySearchControls.kt` to consume centralized `MotionTokens`.

### Guaranteed Full-Cycle Shape Changing on Quick Press & MotionLevel.MINIMAL Compliance (1.2.65)
- **Guaranteed Full-Cycle Shape Changing on Quick Taps (`BouncyClickable.kt`, `RestAndSpentBudgetCard.kt`, `CompletePressShape.kt`)**:
  - Upgraded `rememberExpressiveCardPress` and `RestAndSpentBudgetCard`'s `pressProgress` to use the coroutine-based `rememberCompletePressProgress` latch.
  - Even on brief taps (< 100ms), the animation guarantees completing the full inward contraction (`28.dp` -> `16.dp` at 160ms `FastOutSlowInEasing`) before springing back (`16.dp` -> `28.dp` under `Spring.DampingRatioMediumBouncy` and `Spring.StiffnessMediumLow`), ensuring the shape morph is never aborted or truncated mid-way.
  - Long presses continuously hold at `16.dp` for the full duration of touch, rebounding smoothly back to `28.dp` when released.
  - Upgraded `bouncyClickable` and `pressBounce` with the same full-cycle playback guarantee.
  - Added full `MotionLevel.MINIMAL` support: all press and release specs instantly `snap()`, fully honoring reduced motion preferences.

### Unified Corner DP Shape Morphing & Bounded Semantic Ripple Highlights across Daily Cards (1.2.64)
- **Unified Tactile Shape Morphing (`28.dp` -> `16.dp`) across All Daily Cards (`BouncyClickable.kt`, `HomeScreen.kt`, `HeroDailyBudgetCard.kt`, `WholeBudgetCard.kt`, `RestAndSpentBudgetCard.kt`, `DaysLeftCard.kt`, `MinMaxSpentCard.kt`, `DailySpendingLineChart.kt`, `SpendsCalendar.kt`, `StatCard.kt`)**:
  - Implemented `rememberExpressiveCardPress(restingCorner = 28.dp, pressedCorner = 16.dp)` and `Modifier.expressiveCardClickable(pressState, rippleColor)` to provide genuine Jetpack Compose dynamic corner morphing across every card on the Daily page.
  - Corner radius dynamically morphs from `28.dp` (resting) down to `16.dp` (pressed) under spring kinetics (`Spring.DampingRatioMediumBouncy`, `Spring.StiffnessMediumLow`) with playful overshoot recovery on release.
  - Card bounding edges remain strictly fixed (`left`, `top`, `right`, `bottom`), preventing edge displacement while fulfilling `boundsInRoot` invariants.
  - Applied Material You semantic bounded ripple highlights (`ripple(bounded = true, color = semanticColor)`): Primary for Hero, Whole Budget, Rest/Spent, Days Left, Category Donut, and Lowest Expense cards; Error for Highest Expense card; OnSurfaceVariant for Total Expenses, Spending Trend, and Financial Rhythm Heatmap cards.
- **Preserved Exact Specs**: Maintained 100% of the wavy circular progress indicator and badge styling in `DaysLeftCard.kt`, with zero fish overlay on Hero Daily Budget card.

### Hero Card Fish Removal, Preserved Wavy Style & Fixed-Edge Corner DP Shape Morphing (1.2.62)
- **Preserved Wavy Style & Spec (`DaysLeftCard.kt`)**: Kept `DaysLeftCard`'s original Material 3 wavy circular progress indicator and Bento card shape (`BentoCardShape`, `CircleShape` center badge) strictly unmodified according to original specifications.
- **Hero Card Fish Removal (`HeroDailyBudgetCard.kt`)**: Removed `TopDownFishPondOverlay` from `HeroDailyBudgetCard`, completely removing swimming fish, flop animations, and water ripples from the Hero Daily Budget card while preserving smooth 120 FPS liquid wave motion and responsive typography.
- **Fixed-Edge Corner DP Shape Morphing (`BouncyClickable.kt`)**: Set `inset = 0f` in `ExpressivePressedShape`. Card edges remain firmly anchored at their layout positions while only the corner radius (dp of corners) morphs smoothly under spring physics (`cornerScale = 1f - 0.50f * amount`), ensuring pure Material 3 Expressive corner shape morphing without shifting edges.

### Dynamic Shape Morphing across Daily Cards (1.2.61)
- **Asymmetric Bento & Pill Morphing (`DaysLeftCard.kt`, `RestAndSpentBudgetCard.kt`)**: Added organic Material 3 Expressive shape morphing across Daily cards:
  - `DaysLeftCard`: Central badge smoothly morphs between a 14dp pill in Flat mode and a 5dp squircle with subtle spring bounce scaling (`1.05f`) and accented border in Wavy mode; outer Bento card corners (`topStart` and `bottomEnd`) morph organically between 28dp and 20dp according to wave amplitude.
  - `RestAndSpentBudgetCard`: Asymmetric Bento shape morphing between Remaining mode (`RoundedCornerShape(28.dp)`) and Spent mode (`RoundedCornerShape(topStart = 28.dp, topEnd = 20.dp, bottomEnd = 28.dp, bottomStart = 20.dp)`) with `Spring.DampingRatioMediumBouncy`, while top-right indicator dots morph between a 4dp circle and a 12dp capsule pill (`RoundedCornerShape(2.dp)`).
- **Tactile Expressive Press Shape Morphing (`BouncyClickable.kt`)**: Deepened tactile corner press morphing (`cornerScale = 1f - 0.50f * amount` reducing corners by up to 50% upon press) while maintaining fixed outer semantic layout bounds (`scale = 1f` when `shape != null`) to satisfy `boundsInRoot` invariants. Removed clobbering inner `.clip(BentoCardShape)` in `StatCard.kt` and `WholeBudgetCard.kt`.

### Total Remaining Budget Card Cleanup (1.2.60)
- **Removed Fishes Easter Egg (`RestAndSpentBudgetCard.kt`)**: Removed `TopDownFishPondOverlay` from the Total Remaining Budget card on the Daily overview screen, eliminating interactive swimming fish, floundering out-of-water flop animations, ripples, and dust effects on this card.
- **Unobstructed Tactile Mode Switching**: Retained native card-level `Modifier.bouncyClickable(shape = BentoCardShape)` so tapping anywhere on the card toggles smoothly between Remaining and Spent budget views without gesture interception.

### Connected Button Group Trim Path Stroke Draw-In & Directional Slide Motion (1.2.59)
- **Trim Path Stroke Draw-In (`MainScreen.kt`)**: Replaced static vector icons with dedicated zero-allocation Compose `Canvas` drawing for Expense (`TransactionMode.EXPENSE`) and Income (`TransactionMode.INCOME`). As progress animates from `0f` to `1f` on tap, the zigzag trendline strikes across with round stroke caps (`2.1.dp`), and the dual arrowhead wings simultaneously branch out from the tip upon completion.
- **Directional Slide Motion for Transfer (`MainScreen.kt`)**: Deconstructed `SwapHoriz` into its independent upper arrow (pointing right) and lower arrow (pointing left). On tap, the upper arrow directionally slides to the right (`+4.5dp`) and the lower arrow directionally slides to the left (`-4.5dp`), both rebounding with tactile spring physics (`Spring.DampingRatioMediumBouncy`, `Spring.StiffnessMediumLow`).
- **Zero-Allocation 120 FPS Performance & A11y**: Vector paths and `PathMeasure` segments are pre-calculated and cached outside the draw loop; reduced motion preferences (`MotionLevel.FULL` check) are strictly respected.

### Top Transaction Mode Switcher Optimization (1.2.57)
- **Material 3 Expressive Connected Button Group**: Upgraded the top transaction mode switcher (`[支出 | 收入 | 轉帳]`) from disconnected floating pills to the standardized `ExpressiveConnectedButtonGroup`.
- **Connected Geometry & Visual Seams**: Employs native `ButtonGroupDefaults.connectedLeadingButtonShapes()`, `connectedMiddleButtonShapes()`, and `connectedTrailingButtonShapes()` with a 2dp connected seam (`ConnectedSpaceBetween`), morphing selected items smoothly while keeping unselected items connected.
- **Enhanced Color Hierarchy & Contrast**: Active selection uses `primary` / `primaryContainer` with `onPrimary` / `onPrimaryContainer` contrast; unselected items sit subtly on `surfaceContainerHigh` with `onSurfaceVariant`, eliminating conflicting mint green backgrounds.
- **Single Mode Icon Visual Language**: Single 18dp leading icon per mode (`TrendingDown`, `TrendingUp`, `SwapHoriz`) with subtle spring kinetic emphasis (`1.08f` scale) inside zero-recomposition `graphicsLayer`. Removed redundant double-checkmarks for a clean, uncluttered visual presentation.

### Category Chip Expansion Motion & 2-Column Asset Selector Grid (1.2.56)
- **Categorical Chip Expansion Transition Animation (`MainScreen.kt`)**: Added smooth `AnimatedContent` transition kinetics (`Spring.DampingRatioLowBouncy` and `Spring.StiffnessMediumLow`) between the single-row `LazyRow` and multi-row `FlowRow` tag cloud. Includes top-anchored vertical expansion/shrinking, fading, and a 180° spring-animated rotating chevron on the expand toggle. Normalized leading emojis/symbols across `CategoryIcon` and `getCategoryDisplayName` for clean category deduplication.
- **2-Column Asset & Card Picker (`AppModalBottomSheet`)**: Upgraded the account/card picker modal bottom sheet to a 2-column `LazyVerticalGrid` (`columns = GridCells.Fixed(2)`). Each tile is formatted as a compact Bento card (`RoundedCornerShape(16.dp)`) with icon, type badge, bold name, and live formatted balance/debt.

### Material 3 Expressive 2-Card Bento Transaction Entry & Expandable Tag Cloud (1.2.55)
- **Material 3 Expressive 2-Card Bento Architecture (`MainScreen.kt`)**: Reorganized the transaction entry page into a cohesive Hero Header (Transaction Mode Switcher, centered 42sp bold Hero Amount `BasicTextField`, and live currency conversion banner) and two structured Bento section cards (`RoundedCornerShape(22.dp)`): **Card 1 (Budget & Note)** with Daily Budget toggle, live dynamic preview, and Note field with a 48dp camera receipt scanner button; and **Card 2 (Classification & Asset)** grouping category, icon, and asset selectors.
- **In-Place Expandable Category Tag Cloud & Deduplication**: Added a header-level expand/collapse toggle (`展開全部` / `收合`) with `animateContentSize` between a single-row `LazyRow` (with scroll-state-aware `horizontalFadingEdge`) and a wrapped `FlowRow` tag cloud. Auto-collapses and scrolls to selected chip upon selection. Deduplicates categories sharing the same localized display name (e.g. duplicate `餐飲美食`), and displays category icons/emojis on each chip.
- **Full-Width Selected Asset Card & Modal Bottom Sheet Picker**: Replaced legacy floating `Popup` overlay with a full-width Selected Asset Card featuring live formatted balance / credit card owing amount, opening a Material 3 `AppModalBottomSheet` account picker with an inline `+ 新增帳戶` creation flow. Completely eliminated disruptive auto-opening popups.

### Single-Row Category FilterChips in Add Expense & Income (1.2.54)
- **Unified Single-Row Category `FilterChip`s (`MainScreen.kt`)**: Replaced the Category `ExpandableEntrySelector` (and its automatic 3-column popup grid and expand button) in `AddExpenseSheetContent` with a streamlined horizontally scrollable `LazyRow` of Material 3 `FilterChip`s (`RoundedCornerShape(12.dp)`), matching the Add Subscription & Installment experience while keeping Asset selection as rich cards.
- **Unobstructed Initial Form View**: Opening Add Expense or Add Income now displays the full form (amount, daily budget preview, note, category `FilterChip` row, expense icon, and asset selector) immediately without an auto-expanded category popup covering the lower half of the screen.

### Scroll-Aware Category Chip Fading Edge & Clean Alpha Mask (1.2.53)
- **Scroll-Aware Horizontal Fading Edges (`FadingEdge.kt`, `RecurringScreen.kt`, `AssetEditorScreen.kt`)**: Upgraded category chips, preset chips, duration chips, account selectors, and theme swatches from static both-sides fading to dynamic `LazyListState` and `ScrollState`-driven edge fading. Leading and trailing edges remain 100% crisp at scroll boundaries or when all items fit on screen, fading smoothly only in directions with overflowing content.
- **Eliminated Haze Smudge on Category Chips (`ScrollBlurContainer.kt`)**: Removed the overlapping `surfaceContainer`-tinted `Haze` blur box from `ScrollBlurContainer`, leaving a clean `BlendMode.DstIn` alpha gradient on overflowing edges without discoloring category chips or scroll headers.

### Full-Screen Subscription Entry Host & Asset Editor Edge-to-Edge Scrollability (1.2.52)
- **Full-Screen Subscription & Installment Page (`SubscriptionEntryHost`)**: Replaced the Add/Edit Subscription `ModalBottomSheet` with a full-screen slide-over page (`SubscriptionEntryHost`) hosted at the root of `MainScreen`, matching the exact Material 3 Expressive right-edge slide kinematics (`assetEditorSlideSpec`) and background depth parallax of the Add Expense and Asset Editor pages.
- **Asset Editor Edge-to-Edge Scrollability**: Removed touch-capturing `Modifier.rotate3DOnTouch()` from the 160dp preview card inside `AssetEditorScreen`, removed the `Scaffold` dead-click modifier, and moved horizontal padding inside the scrollable `Column` so vertical scroll gestures respond everywhere across the screen width, including on the preview card and 16dp side margins.

### Streamlined Material 3 Expressive Add Subscription & Installment Sheet (1.2.51)
- **Hero Amount & Frequency Architecture**: Redesigned `AddEditSubscriptionSheet` in `RecurringScreen.kt` to lead with a clean, borderless Hero Amount display (`42sp` bold `BasicTextField`, decimal keyboard, quick clear `✕`, and dynamic brand/accent tinting) immediately paired with the Frequency Connected Button Group (`[每月 | 每年 | 每週]`).
- **Eliminated Redundant Preview Card & Vertical Bloat**: Removed the placeholder-heavy top preview card and redundant increment chips, condensing the form from 4 nested Bento cards into 2 clear, unified cards: **服務與分類 (Subscription Details)** and **付款與週期 (Payment & Schedule)**.
- **Dynamic Brand Color Feedback**: Instant reactive color accents (e.g. Netflix Red, Spotify Green, ChatGPT Teal) dynamically tint currency symbols, cursors, leading icons, and preset chips upon selection or name matching.
- **Symmetrical Installment Plan Modernization**: Refactored the Installment tab with Hero Total Amount input, direct duration preset chips `[3期 | 6期 | 12期 | 24期 | 36期]`, a smooth stepper with live per-month cost preview (`≈ HK$ xxx / 月`), Purchase Details, and Payment Account & Due Date picker.

### Material 3 Expressive UI/UX Refinement & Currency Normalization (1.2.50)
- **Currency Sign Standardization**: Standardized negative currency amount presentation across all screens (`CurrencyEngine.kt`). Fixed misplaced minus signs (such as `HK$ -845.89` and `$-846`) into proper financial notation (`-HK$ 845.89` and `-$846`).
- **Standardized Connected Button Groups**: Replaced fragmented and bespoke button groups in `RecurringScreen.kt` and `AccountsScreen.kt` with the unified, highly accessible `ExpressiveConnectedButtonGroup`, featuring standard Material 3 connected shapes, light/dark focus color motion, and zero bouncy oscillation.
- **Enhanced Asset Allocation & Donut Chart**: Corrected center and breakdown amount labels in `MoneySeparationChart.kt` to prevent negative symbol overlap, ensuring polished and consistent financial typography.

### Floundering Fish on Dry Space & Water-Boundary Partition (1.2.49)
- **Dynamic Water Boundary Partition**: Liquid wave cards (`HeroDailyBudgetCard` and `RestAndSpentBudgetCard`) now dynamically partition touch space into "water" ($x \le \text{waterlineX}$) and "dry land" ($x > \text{waterlineX}$) based on real-time budget filling ratios.
- **Floundering Fish on Dry Space**: Tapping in the dry container area spawns frantic **floundering fishes** that violently thrash their tails (32 Hz), bend their spine into an exaggerated C-curve, and perform bouncing parabolic hops (4.2 Hz) while kicking leftward toward the water line.
- **Rescue into Water & Dry Dust**: Touching or hopping past the waterline triggers an instant rescue splash (`WaterRipple` + `WaterDroplet`), transitioning the fish smoothly into swimming mode. Tapping on dry land emits subtle dust specks while completely suppressing water ripples.
- **Water Space Swimming Fish**: Tapping in the water space continues to spawn smooth swimming minimalist gray fishes, concentric ripples, and splashing water beads.

### Gray Color Palette for Easter Egg Fishes & Water Droplets (1.2.48)
- **Adaptive Slate & Neutral Gray Palette**: Replaced white/pearl tones with sophisticated minimalist slate & neutral gray palettes (`MinimalGrayFishPaletteLight` and `MinimalGrayFishPaletteDark`), ensuring optimal contrast against both light mint waves and dark pine backgrounds.
- **Gray Water Droplets & Ripples**: Splashing water droplets and expanding ripples adopt matching slate gray tones, creating an elegant liquid mercury and ink-wash visual experience.
- **Adaptive Micro-Outlines**: Uses dynamic 0.55dp hairline contours tailored to theme luminance for razor-sharp edge contrast.

### Minimalist Fish Style & Silhouette Redesign (1.2.47)
- **Sleek Fluid Silhouette**: Redesigned pond fishes from biological koi into sleek, aerodynamic, hydrodynamic vector silhouettes with an elegant 3.8:1 aspect ratio (`32dp` length, `8.5dp` width).
- **Eliminated Illustrative Complexity**: Completely removed circular eye dots and dorsal blotches for a pure, abstract zen silhouette. Replaced heavy flapped fins with whisper-thin swept aerodynamic winglets and an elegant crescent tail fin fading into water.
- **Pure Minimalist Water Droplets**: Splashing water droplets rendered as clean, translucent water beads without busy internal specular double-dots, accompanied by razor-sharp 0.55dp hairline contour outlines.

### Minimalist Easter Egg Fishes & Splashing Water Droplets (1.2.46)
- **Minimalist Palette**: Replaced saturated orange and coral colors with an ethereal, zen pearl & silver monochrome palette (`MinimalFishPalette`) featuring translucent whites, silver mist, platinum, and subtle mint water tints.
- **Sumi-e Dorsal Washes & Soft Details**: Muted dorsal marks (`MinimalSpotPalette`) to delicate slate ink and translucent pearl sheens, paired with soft charcoal eyes and fine 0.75dp definition outlines.
- **Water Droplet Beads & Pure White Ripples**: Expanded water tap physics with splashing `WaterDroplet` beads that spray radially with subtle parabolic arcs and specular highlights, complemented by pure translucent white ripples.

### Live Balance Flow & Income Asset Boost Cards (1.2.45)
- **Eliminated Blank Spaces**: Addressed the large blank area in the transaction entry bottom sheet on the **Income** (`收入`) and **Transfer** (`轉帳`) tabs, replacing empty space with rich, real-time financial simulation cards.
- **Live Transfer Balance Flow Card**: Displays source account projected balance (`before ➔ after`), transfer arrow with entered amount, and destination account projected balance. Includes dynamic credit card cash advance / debt clearance calculations and an instant `▲ 轉出帳戶結餘不足` error badge when source balance is insufficient.
- **Live Income Asset Boost Card**: Previews receiving account projected balance (`before ➔ after`) and total liquid asset growth across all non-credit, non-investment accounts, complete with a `+HK$xxx` boost badge.
- **Material 3 Expressive Motion**: Features non-bouncy spring physics (`Spring.DampingRatioNoBouncy`) on tab switching and `RollingNumberText` digit animations during amount typing and account selection.

### Large Centered Borderless Amount Display & Quick Increment Removal (1.2.44)
- **Large Centered Borderless Typography**: Replaced the boxed `OutlinedTextField` with an open, borderless, and horizontally centered display directly under the 3 mode buttons (`支出 | 收入 | 轉帳`).
- **Dynamic Currency Formatting**: Shows prominent currency prefix (e.g. `HK$ ` in primary theme green, 32sp bold) alongside the amount in 42sp bold font (dimmed `0` when empty, crisp bold when typed).
- **Streamlined Visual Hierarchy**: Completely removed quick increment buttons (`+10`, `+50`, `+100`, `+500`), decluttering the transaction sheet interface.
- **System Decimal Keyboard & One-Tap Clear**: Backed by `BasicTextField` with tap-to-focus triggering the native decimal keyboard, and a discreet `✕` clear button when digits are entered.

### System Decimal Numeric Keyboard & Streamlined Form (1.2.43)
- **Unified Clean Layout**: Replaced the fixed 4×4 custom calculator keypad with a spacious, streamlined Material 3 transaction entry form matching the Recurring page style.
- **Interactive Amount Field & Increment Chips**: Uses native `OutlinedTextField` with `KeyboardType.Decimal`, dynamic currency symbols, one-tap clear button, and quick increment chips (`+10`, `+50`, `+100`, `+500`).
- **Unrestricted Viewport**: Liberates ~240dp of vertical space, letting Category, Note, Asset, and Budget Preview fit naturally on a single screen without cramped scrolling or keyboard conflicts.
- **Expressive Action Button**: Adds a full-width bottom `Button` (`儲存支出` / `儲存收入` / `確認轉帳`) with a checkmark icon that sits comfortably above system insets.

### Unified Expense Categories & Custom Addition for Recurring (1.2.42)
- **Synchronized Expense Categories**: Recurring subscriptions (`固定訂閱`) and installment plans (`分期計劃`) now share the exact same dynamic expense category list as the Daily page Add Expense flow (`categoryChoices(CategoryKind.EXPENSE, ...)`).
- **Transaction Frequency Ordering**: Categories dynamically sort by transaction frequency (`Groceries`, `Food & Drink`, `Transport`, `Shopping`, `Utilities`, etc.), surfacing the user's most used categories first.
- **Inline Custom Category Addition (`+ 新增`)**: Includes an expandable inline category creation field at the end of the category chip list, allowing custom categories to be added on the fly in both Subscription and Installment tabs.
- **Checkmark Visual Indicators**: Selected chips display clear leading checkmarks (`✓`) with localized naming.

### Foreign Currency Support for Recurring & Installments (1.2.41)
- **Live Multi-Currency Conversion**: Replicated the currency conversion engine from Daily Add Expense into Recurring and Installment sheets (`RecurringScreen.kt`).
- **Currency Selector Pill**: Allows selecting from 7 global currencies (`HKD`, `USD`, `JPY`, `EUR`, `GBP`, `CNY`, `TWD`) with dynamic currency symbols on input fields and increment chips.
- **Real-Time Exchange Rate Quotations**: Features `CurrencyRateStatus` banner fetching live rates via Frankfurter API with offline fallback and manual refresh.
- **Dual Amount Previews**: Live preview cards display both converted HKD amounts and original currency figures, persisting converted costs while retaining currency quotation audit trails.

### Smooth Color Morphing & Container Transform (1.2.40)
- **Fluid Color Interpolation**: Eliminates harsh color flashes during the Container Transform. When an asset card is tapped, its background color begins at 100% list surface color (`surfaceContainerHighest`) and smoothly morphs into the rich metallic/theme gradient across its travel path via `androidx.compose.ui.graphics.lerp`.
- **Interpolated Typography & Borders**: Title text, balance figures, and type badges smoothly interpolate between list onSurface tones and white card typography. Border strokes dissolve into transparency as elevation lifts (1dp -> 8dp).
- **Soft Scrim & Dissolving Backdrop**: Replaced abrupt 35% background snap and harsh black overlay with a gentle `FastOutSlowInEasing` dissolve and subtle 0.12f backdrop scrim. Theme swatches in the editor now transition smoothly over 350ms with `animateColorAsState`.

### True Spatial Container Transform & Card Trajectory (1.2.39)
- **True Spatial Element Motion**: Tapping an asset card now measures the clicked card's exact on-screen geometry (`boundsInRoot()`). The card physically lifts from its measured list position with 12dp elevation shadow and glides smoothly up into the top preview slot via an expressive easing curve (`CubicBezierEasing(0.08f, 0.82f, 0.17f, 1.0f)`).
- **Staggered Ease-in Pop-up**: Once the card clears the lower area, form fields smoothly pop up from below with ease-in speed (`CubicBezierEasing(0.0f, 0.0f, 0.2f, 1.0f)`), and the TopAppBar slides down into place. The clicked card in the list is hidden during the session and cleanly returns on close.

### Refined Container Transform & Smooth Asset Scrolling (1.2.38)
- **Hierarchical Container Transform**: Expanding asset cards into the Asset Editor moves the original card into the top preview position with non-bouncy spring kinetics, while the supporting form fields pop up with staggered ease-in speed (`CubicBezierEasing(0.0f, 0.0f, 0.2f, 1.0f)`). The underlying Assets page stays anchored in place without horizontal page-swapping slide.
- **Unrestricted Touch & Scrollability**: Fixed touch consumption on the editor root Scaffold and upgraded card image transform detection, allowing smooth vertical scrolling from anywhere on the editor sheet (including card preview, background cards, whitespace, and padding).

### Interactive Koi Wave & Custom Bento Layouts (1.2.37)
- **Top-Down Swimming Koi Fish**: Tapping the liquid wave card on Daily Remaining Budget spawns realistic top-down koi fish with fluttering fins, oscillating swallowtail caudal fin, and expanding ripples with tactile haptic tick feedback. Runs with 0% idle CPU overhead.
- **Bento Grid Custom Card Ordering**: Both Daily and Assets pages support custom card reordering (via long-press or reorder action buttons) with smooth `Modifier.animateItem()` transitions, reset buttons, and persistent state across app restarts.

### Adjustable haptic strength (1.2.36)
- Settings → Customization offers Gentle, Standard and Strong touch feedback with a Try feedback preview. The preference survives restarts and full-app backups; turning haptics off retains the chosen strength. Actual feel depends on the device and Android vibration settings.

### Recurring card menu (1.2.35)
- Calendar export is available from the three-dot menu inside the Estimated Monthly Commitment card, in both compact and wide layouts.

### Full-fidelity haptic feedback (1.2.34)
- Interactive tactile feedback across Calculator keypad digits, operators, backspace, and apply buttons.
- Cards, segmented buttons, and navigation bar tabs respond with crisp tactile feedback.
- Customizable "Haptic feedback" switch in Settings under Customization with dual-path execution (native View haptic constants and direct hardware Vibrator fallbacks).

### Less scrolling overhead (1.2.33)
- Daily, Assets, Recurring and History defer moving navigation-bar visibility bounds to entrance effects and positioning, avoiding page-wide recomposition on each animation frame. Existing card arrivals, glass/blur, bar collapse and motion preferences remain in place.
- Scroll-edge effects update only when their clamped fade widths change. History reuses record-ID sets while its data is unchanged. Financial records and saved settings are preserved.

### Clear credit-card balances (1.2.32)
- Credit cards distinguish **Outstanding debt** from **Card credit**. A stored negative debt balance is displayed as a positive card-credit amount, so receiving HK$99 changes HK$182.80 credit to HK$281.80 credit.
- Detailed/compact cards, previews and balance dialogs use consistent labels. Editors explain the stored sign convention. Transfer accounting, saved balances and backups are unchanged.

### Guided transaction selectors (1.2.31)
- **Expense / Income:** Category opens automatically, then choosing a category scrolls to and opens Asset Selection. **Transfer:** From Account opens first, then advances to Destination. The final choice closes the panel and leaves the keypad ready; saving still requires Apply.
- Every expanded panel uses **three columns**, including wide and larger-text layouts. Connected-button heights and keypad bounds are retained. Back/Collapse can stop the sequence, and the active or dismissed stage survives rotation.
- The first panel waits for the full-screen opening animation to finish. Each handoff closes the previous popup before native scrolling reveals the next selector, including short viewports.

### History selection motion (1.2.30)
- Selection controls expand/fade into an inset, raised toolbar above the record viewport. They occupy their own space and do not cover records with an overlay.
- Entering or leaving selection preserves the second bar’s scroll state and the analytics header layout. Checkboxes slide/fade into place, and selected records gently change color.
- Scrolled records fade at the edge below the toolbar; the leading edge stays clear at the top of the list. Reduced motion uses fades, Minimal switches immediately, and action buttons wrap as needed for larger text.

### Automatic period income estimate (1.2.29)
- Assets and Recurring learn an income estimate from recorded Income entries in up to three preceding periods matching Daily’s budget schedule. Recent periods have weights **3:2:1**; transfers, balance adjustments and the current unfinished period are excluded.
- Monthly schedules follow calendar-month boundaries; other schedules use the same number of local days. Zero-income periods count. The card shows how many periods were sampled, explains partial history, and distinguishes missing history from a recorded zero.
- The estimate updates with recorded history and budget-date changes. It is read-only and changes neither balances nor the budget; legacy manual values remain compatible with saved data and backups.

### Spent / Remaining card transitions (1.2.28)
- Tapping the budget card moves the exact amount and its label together with a short directional slide and fade. The indicator dots crossfade; the card bounds and budget calculations stay unchanged.
- Reduced motion uses a fade, and Minimal switches immediately. Rapid taps settle on the last selected view.

### Spending Trend mode transitions (1.2.27)
- Switching between **Cumulative** and **Daily** smoothly morphs the curve and fill while the scrub marker follows the same motion. Daily bars and the average guide fade in and out.
- Recorded amounts and chart bounds stay unchanged. Reduced motion uses a shorter transition; Minimal switches immediately. Existing connected-button corners and press behavior are retained.


### Automatic logging transitions and recovery (1.2.23)
- The allowed-app preview expands/collapses with Material height and fade motion when Automatic Transaction Logging changes. Reduced motion uses a fade; Minimal motion changes immediately.
- The Smart logging panel includes a recovery guide and an **Open notification access** button, available even when logging is off. It explains restarting VibeFinance and turning its Android notification access off and back on if capture stops.

### Settings haptic feedback (1.2.22)
- Settings section headers, option cards, action/dialog buttons, palette choices, category controls and completed slider gestures provide feedback through the existing haptic helper. Destructive actions use warning feedback.
- Switches retain their own feedback so a child switch tap does not also pulse its parent card. Cancelled presses and recomposition do not trigger feedback; Android's system haptic preference is respected.

### Investment organizers and theme-aware heatmaps (1.2.20)
- Add or edit an asset with the **Investment** type. Its recorded balance has a separate gold bar in Money Allocation, and is excluded from total assets and net value.
- Investment entries are only an app organization tool. They do not represent real-world investments, ownership, or returns. The reminder appears in the editor and distribution chart; entries and customization are included in full backups.
- The Habit & Contribution Grid uses the shared theme-aware progressive edge blur. Fades appear only on overflowing edges and respect the blur preference.

### Estimated income by budget period (1.2.19)
- Assets and Recurring show the same editable income estimate for the dates configured on Daily. Use the pencil to enter an amount in HKD; zero is valid and leaving the field blank clears it.
- This is a manual reference amount. It creates no transaction and changes neither balances nor spending allowances. Editing the budget amount keeps the estimate; changing its dates starts a new unset estimate. Estimates persist across relaunch and are included in full app backups; older saved data/backups remain compatible.

### Daily calendar and chart controls (1.2.18)
- Chinese habit heatmaps use compact weekday labels 一、二、三、四、五、六、日. Habit/Month and Spending Trend toggles keep their outer ends rounded while the inner-facing corners change shape on press.

### Adaptive page headers (1.2.15)
- The secondary title collapses without leaving its expanded space behind. It returns near the top of Daily, Assets, Recurring and History, using each page's actual scroll position. Header spacing follows the animated bar height, including system insets and larger text.

### One-tap transaction entry (updated in 1.2.17)
- Daily's extended Add FAB uses a rounded-square outline with 16dp corners and opens Expense directly. Switch Expense, Income or Transfer inside the full-screen form with the expressive connected control.
- Transaction entry uses the same right-side slide, fade and scale as Add/Edit Asset, covering the main toolbar, navigation and FAB. Back closes nested selectors and the keyboard before leaving the page.
- A dedicated top bar and large amount display sit above the scrolling form. The 4×4 calculator stays docked at the bottom in every mode, with 54dp keys and 24dp resting corners. Note hints match Expense, Income and Transfer. On short viewports or larger text, the amount can scroll with the form to keep fields reachable above the keypad.
- Scrolling down collapses the Daily FAB to its plus icon; scrolling back up expands the Add label again.
- Transaction buttons change shape on press without shrinking their contents or shifting neighboring buttons. Calculator corners morph from 24dp to 16dp with touch-down haptics, using the same 180ms press / 220ms return easing as the Assets connected buttons. Connected entry controls use 32dp outer/selected, 20dp inner and 14dp pressed corners. Category and account chips retain their animated selection widths and scroll fades.
- Entry connected groups have rounder corners without changing their height. Standard bottom sheets use a 320ms decelerating entrance and a 220ms accelerating exit, respecting motion settings.
- Amount/calculations, note, source account and currency stay in one saveable draft through mode changes and rotation. Each mode shows its applicable budget/category/destination controls; Transfer requires a different destination account.
- Calendar Pay actions still open Transfer with the destination card prefilled and require confirmation.

### Financial tools (1.2.7)
- Credit cards show current-cycle spending, remaining cycle allowance, closing countdowns and payment urgency. Cycle allowance is separate from outstanding debt and excludes future transactions, transfers and balance adjustments; recorded credits reduce spending. Dates clamp to the last day of shorter months.
- Tap the spending badge to browse statement periods. Choose a transaction to move it one period earlier or later than its automatic assignment, or restore automatic assignment. The transaction date, budget and account balance are unaffected.
- History supports long-press/header selection, Select All within the filtered results, atomic Delete with Undo, category changes for the same transaction type, and account moves for Income/Expense records. Transfers and adjustments support deletion.
- The shared transaction keypad calculates additions and subtractions with decimal precision. Apply evaluates the expression before currency conversion; incomplete and nonpositive amounts cannot be submitted. Budget predictions retain the completed part of an expression while an operator is pending (for example, `6+` previews 6), including foreign-currency conversion.
- Daily calendar shows card-payment reminders even without a budget. Statement amounts are estimates from recorded entries in the relevant closed cycle. Pay opens Transfer with the card selected and requires confirmation.
- Recurring → Calendar options exports payment/subscription reminders as an ICS file. Card alarms are at 09:00 two days before and on the due date. Month-end subscriptions export the next 12 months using the existing schedule; re-export to refresh. Calendar copies do not update automatically.
- Day reminders can open the phone calendar editor without calendar permissions. Haptics respect system settings, nested sheets handle Back first, and existing motion preferences remain effective.


### 📅 Daily Budgeting & Heatmap
- **Budget setup**: When no budget exists, Daily → Set Budget opens the new-period form directly and returns to Daily after saving. Existing budgets open the budget editor.
- **Whole Budget Card**: Visualizes starting budgets with an elegant range indicator chip showing exact dates and days elapsed.
- **Spent & Remaining Wavy Bento Cell**: A fluid wave progress cell representing your remaining budget, dynamically adjusting wave frequency and amplitude. Tapping the cell toggles between "Remaining" and "Spent".
- **Days Left Bento Cell**: Displays a clean, concentric circular progress ring representing elapsed days of the active budget period.
- **Minimum & Maximum Spent Cards**: Showcases lowest and highest expenses with embedded Bezier spends curve animations and node markers.
- **Period Spends Heatmap Calendar**: Color-codes daily expenditures based on budget utilization, featuring radial glow backdrops ("spread") and overflow layout sizing for overspent days.

### 💳 Assets & Cards Manager
- **Asset & Card overview and editor**: Tap an account to see its balance or debt and credit-card cycle details, then choose Edit. Phones expand the overview into a full-screen editor. Wide layouts use the Assets detail pane. The Details, Appearance, and Settings sections share one draft and a fixed Save action. Saving returns to the overview after persistence, while cancel asks before discarding changes.
- **Interactive Credit Utilization**: Live progress tracking of credit limits, outstanding balances, and available credit grids.
- **Transparent Default Style**: Renders cards with a clean, fully transparent glass-like backdrop by default, adapting text colors dynamically for optimal readability in both dark and light modes.
- **Custom Card Themes**: Enables customizing cards with vibrant gradients (e.g. Sunset Glow, Ocean Breeze, Emerald Forest) and background patterns (e.g. Cyber Grid).

### 💰 Persistent Cashback Rates
- **Account-level Custom Rates**: Allows setting custom cashback return rates (%) for specific categories (Food, Transport, Shopping, Utilities, Other) directly inside each account's edit dialog.
- **Automated Calculation & Triage**: Maps categories (such as "Food & Drink" or "Groceries") via keyword matching to calculate exact cashback amounts.
- **History Tracker**: Displays green indicators showing calculated cashback directly on individual transaction line items.
- **Summary Tracker**: Aggregates and displays total lifetime cashback earned under the asset card.
- **Persistent Storage**: Utilizes local `SharedPreferences` to persist configured rates across restarts and system upgrades.

### Privacy and History Search
- Optional local app lock uses Android biometrics or the device PIN/password. A secure device screen lock must be configured first. App-lock protection also hides screenshots and the Recents preview.
- The toolbar eye button and Settings → Data & privacy → Hide amounts mask displayed monetary values. These controls are optional and default off.
- Toggle the search icon beside Category Analytics to reveal a pill-shaped search bar below the page headings and above the budget-period card. It slides down to open and up to close; the filled icon indicates it is open. The bar’s filter button opens combined filters. History supports text search plus combined account, category, transaction type, inclusive date, and amount-range filters. CSV export follows the filtered records.
- Edit Income or Expense in History to switch its deposit/payment account or card above Category. Saving reverses the previous account effect and applies it to the chosen account; credit cards retain their debt semantics. Transfers keep separate source and destination selectors.
- Settings → Customization offers Full, Reduced, and Minimal motion and a blur-intensity slider. These are app settings and do not change device scaling or Android animation settings.
- Color scheme → Palette style selects Tonal spot, Vibrant, Expressive, Neutral, Monochrome or Fidelity. Select a variant and use the pencil to edit its seed color with hex/RGB controls and a live tonal preview. Scroll the variants to the + button to save a reusable Custom variant. Cancel discards edits; saved styles and colors survive restart and full-app backup/restore.
- New preferences are included in full-app backups. Successful app-lock authentication requires configured device credentials; passwords and unlocked sessions are never saved in backups.

### Payment notification actions
- Settings → Apps allowed to auto log opens immediately with the same Material loading indicator as App quick launch. App names load in the background, icons load for visible rows, and search/dismiss remain available during loading. Failed scans offer Retry.
- Auto-matched payment alerts are recorded immediately and show a native receipt for 30 seconds with **Undo** and **Change category** actions. Unmatched alerts retain the account-choice/create flow.
- Undo runs in the background and atomically removes the record and reverses its account effects, including credit-card debt and transfers. Repeated actions cannot refund twice; notification deduplication stays intact.
- Change category opens the app directly to a focused picker for that receipt. Saving changes only its category; deleted receipts show an unavailable message.
- Android 16 promotion is requested with AndroidX Core compatibility support and the manifest permission. Status-bar chips/lock-screen capsules/Now Bar are controlled by the OS, device maker and user settings. Google’s [Live Update guidance](https://developer.android.com/develop/ui/compose/notifications/live-update) excludes completed alerts, so these receipts may remain standard heads-up notifications. Android 8+ uses a native 30-second timeout; Android 7 has a process-local fallback. Notification permission and channel settings still apply.

### ⚡ Smooth Transitions
- Settings uses compact [ImageToolbox-inspired](https://github.com/T8RIN/ImageToolbox) cards: 10dp side margins, 6dp gaps, 72dp minimum headers and 40dp icon badges. Groups initially appear collapsed beneath a simple pinned toolbar; expanded controls retain rounded press feedback and scroll blur. Colors follow the selected light/dark theme.
- The Settings drawer has 28dp rounding on its free left edge and square corners flush against the right bezel, with its toolbar surface continuing behind the status bar. Native Material drawer insets keep controls clear of status icons and display cutouts. It prefers a 280–360dp width and reserves at least 56dp of touchable scrim; windows narrower than 336dp use a smaller drawer to preserve that margin.
- Settings opens from the right beside the toolbar Settings icon in a Material 3 navigation drawer with a 320 ms emphasized-decelerate slide (`0.05, 0.7, 0.1, 1`). Swipe right, tap outside, use Back, or press Close to dismiss it. Existing settings cards and scroll blur stay available; focused budget configuration and nested pickers retain their modal windows. Page and settings content keep their normal reading direction.
- Native bottom-sheet slides and scrims use a shared 320 ms ease-in/ease-out curve. Reduced/Minimal motion and Android animation preferences still apply, and animations inside each sheet keep their existing behavior.
- Replaced bouncy spring animations with high-performance ease-in-out page transitions (`tween(350)`), making tab switching feel stable, fluid, and robust.

---

## 🎨 Design & Inspiration

VibeFinance's interface and user experience are deeply influenced by two standout open-source projects:

- **[Buckwheat](https://github.com/danilkinkin/buckwheat)**: The core personal budgeting philosophy—tracking daily spending limits, the dynamic period spend heatmap calendar, days-left indicators, and fluid bento-grid budget metrics—is heavily inspired by Buckwheat's thoughtful, stress-free approach to daily finances.
- **[ImageToolbox](https://github.com/T8RIN/ImageToolbox)**: The expressive Material 3 styling—including compact grouped settings cards with 10dp margins and 6dp gaps, right-docked navigation drawer, dynamic tonal color scheme palettes, and tactile rounded ripple animations—draws direct inspiration from ImageToolbox's modern Android design patterns.

---

## 🏗️ Architecture

The app is built on a clean **Model-View-ViewModel (MVVM)** architecture with Unidirectional Data Flow (UDF):

```mermaid
graph TD
    UI[Jetpack Compose UI Screen] -->|Send Intent / UI Event| VM[FinanceViewModel]
    VM -->|Updates State| State[FinanceUiState]
    State -->|Triggers Recomposition| UI
    
    VM -->|CRUD Queries| Repo[Repositories]
    Repo -->|Local Cache| Room[Room SQLite Database]
    Repo -->|Memory States| InMemory[InMemoryDatabase]
    InMemory -->|Key Value Store| Prefs[SharedPreferences]
```

### Key Components:
- **`MainActivity.kt`**: App entry point, responsible for requesting runtime notifications and initializing the database connection.
- **`FinanceViewModel.kt`**: Coordinates state across all navigation tabs, executing operations via repository modules.
- **`InMemoryDatabase.kt`**: Handles state caching, category spending limits, and persistent cashback rule tables.
- **`AccountsScreen.kt`**: Layout rules and interactive card canvas drawings for the Assets & Cards section.
- **`HomeScreen.kt`**: Manages the main daily budget dashboard and calendar heatmap grid views.
- **`HistoryScreen.kt`**: Displays transactional breakdowns and dynamic cashback labels.

---

## 🛠️ Tech Stack

- **UI Framework**: [Jetpack Compose](https://developer.android.com/compose) (Declarative Kotlin UI)
- **Database**: [Room](https://developer.android.com/training/data-storage/room) (SQLite ORM)
- **Background Jobs**: [WorkManager](https://developer.android.com/topic/libraries/architecture/workmanager) (Daily credit card deadline checks)
- **Local Settings**: [SharedPreferences](https://developer.android.com/reference/android/content/SharedPreferences) (Cashback rules and rates)
- **Architecture**: Kotlin Coroutines, Kotlin Flows, Android Arch Components

---

## 📥 Getting Started

### 📋 Prerequisites
- Android Studio Ladybug (or newer)
- Android SDK 34+
- Java JDK 17

### 🛠️ Build & Installation
Build the debug APK using the Gradle wrapper:
```bash
./gradlew assembleDebug
```

Install it on a connected emulator or physical device:
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

### 🧪 Run Unit Tests
```bash
./gradlew testDebugUnitTest
```

---

## 🔍 Knowledge Graph (`graphify`)

We use **Graphify** to maintain a persistent knowledge graph of the codebase for navigation and dependency tracking.

### Update the Graph
If you modify code files, keep the graph current with AST-only extraction (free, no API cost):
```bash
graphify update .
```

### Outputs
All outputs are located under `graphify-out/`:
- `graph.html`: Interactive graph visualization.
- `GRAPH_REPORT.md`: Audit report highlighting God Nodes and Surprising Connections.
- `graph.json`: Raw node and edge data.
