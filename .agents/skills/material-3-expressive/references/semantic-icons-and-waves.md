# Semantic Multi-Path Icon Animations & Diagonal Wave Grids

Verified patterns for Stitch-aligned **Material Symbols Outlined** (`FILL 0` / `FILL 1`) navigation icons and high-density grid entrances in Jetpack Compose.

---

## 1. Material Symbols Outlined Import Standard
- **Source:** Official Google `google/material-design-icons` (`symbols/web/<name>/materialsymbolsoutlined/<name>[_fill1]_24px.svg`), `viewBox="0 -960 960 960"`.
- **Android VectorDrawable format:** Wrap verbatim Google paths in `<group android:translateY="960">` with `viewportWidth="960"`, `viewportHeight="960"`, `android:fillColor="@android:color/white"`, `android:tint="?attr/colorControlNormal"`.
- **Current navigation mapping:**
	- Daily (`HOME`): `ms_today_outlined` / `ms_today_filled`
	- Assets (`ACCOUNTS`): `ms_wallet_outlined` / `ms_wallet_filled`
	- Recurring (`RECURRING`): `ms_event_repeat_outlined` / `ms_event_repeat_filled`
	- History (`HISTORY`): `ms_receipt_long_outlined` / `ms_receipt_long_filled`
	- Rail FAB & utilities: `ms_add_outlined`, `ms_visibility_outlined`, `ms_visibility_off_outlined`, `ms_dark_mode_outlined`, `ms_light_mode_outlined`, `ms_settings_outlined`

---

## 2. Semantic Multi-Path Animation Rules (`BottomNavigationIcon.kt`)
Never reuse another icon's hardcoded `clipRect` slicing coordinates (e.g., slicing a wallet vertically like bank columns or slicing a serrated receipt frame). Always split each icon's own `Z`-delimited SVG contours into real physical `<path>` layers and extract them verbatim with `vectorLayer(vector, index)` / `autoModeLayer(vector, arrows)` (preserving `VectorGroup` `translationY`).

| Icon | XML Layers | Pivot (`960×960`) | Motion Choreography |
| :--- | :--- | :--- | :--- |
| `today` | `body`, `dot` | Dot: `(360/960, 560/960)` | Body bounces (`0.94f → 1.05f → 1f`); dot pops (`0.6f → 1.38f → 1f`, `+40ms`). |
| `wallet` (outlined) | `body`, `flap`, `snap` | Snap: `(640/960, 480/960)` | Body dips (`+0.75f → 0f`); clasp slides (`+2.4f → -0.5f → 0f`); snap pops (`+100ms`). |
| `wallet` (filled) | `body`, `flap` (`evenOdd` incl. hole) | — | Same body + clasp motion; hole stays punched cleanly. |
| `event_repeat` | `body`, `arrow` | Arrow: `(760/960, 760/960)` | Body fixed; circular arrow spins `360°` (`600ms`, `CubicBezierEasing(0.48f, 0.19f, 0.05f, 1.03f)`). |
| `receipt_long` | `paper`, `row1`, `row2` | — | Serrated paper & bottom curl stay fixed; `row1`/`row2` slide horizontally (`100ms` stagger, `±12f`) clipped to interior `320..740`. |

### Critical Guardrails
- **Filled cutout rule (`android:fillType="evenOdd"`):** When a filled subpath punches a hole inside a solid shape (such as the snap button inside `ms_wallet_filled`), keep both contours in the **same** `<path>` with `android:fillType="evenOdd"`. Use `vectorLayerCount(vector)` to support 2-layer filled and 3-layer outlined variants seamlessly.
- **Exact absolute conversion:** When splitting `Z`-delimited contours starting with relative `m dx dy`, convert leading `m` to absolute `M` from the previous contour's start point (no path-command distortion).
- **Motion tiers:** Only run transforms when `LocalExperience.current.motion == MotionLevel.FULL`; snap all animated values to rest on `REDUCED` / `MINIMAL`.

---

## 3. Single-Clock Diagonal Wave Grid (`M3ExpressiveHeatmap.kt`)
For dense grids (e.g., `16 × 7 = 112` tiles), avoid spawning one `animateFloatAsState` per cell:
- Drive the entire grid with **one** `Animatable(0f)` (`tween(760, easing = LinearEasing)` on `FULL`; `tween(280)` unified fade on `REDUCED`; `snapTo(1f)` on `MINIMAL`).
- Compute `diagRatio = (weekIdx + dayIdx) / maxDiag`, `start = diagRatio * (1f - span)` (`span = 0.34f`), `localT = ((clock.value - start) / span).coerceIn(0f, 1f)`, and transform with `CubicBezierEasing(0.34f, 1.32f, 0.64f, 1f)` inside `Modifier.graphicsLayer` (`scale = 0.45f + 0.55f * eased`, `-3.dp` top-left drift).
- **Edge-clipping guard:** Inside `ScrollBlurContainer` (`clipToBounds()`), give scrollable grids `vertical = 4.dp` (matching label column padding) + `zIndex(if (isSelected) 1f else 0f)` while keeping `horizontal = 4.dp` so the grid does not spill into an unintended right-edge fade.

---

## 4. Delight in Unexpected Places — Two-Phase Curve-Riding Sparklines (`SpendsChart.kt`)
Material 3 Expressive shines when **quiet, secondary, or traditionally static elements** also feel alive (card backdrop sparklines, utility dock icons, heatmap tiles, mini progress pills). Always run these transforms inside `Canvas` / `graphicsLayer` with zero recomposition and honor `LocalExperience.current.motion` (`FULL` = full choreography, `REDUCED` = fade only, `MINIMAL` = snap).

### Two-Phase Backdrop Sparkline Recipe
1. **Stagger sibling cards:** e.g., `MinMaxSpentCard` passes `entranceDelayMs = 0L` (min) and `70L` (max).
2. **Phase 1 — Baseline hill pop:** Scale **only** the filled area path inside `withTransform` (`scale(1f, hillP.coerceAtLeast(0.001f), pivot = Offset(width * 0.5f, height))`) using `VibeMotion.defaultSpatial()` so circular markers stay perfectly round.
3. **Phase 2 — Curve-riding marker:** After `delay(180L)`, ride `currentX = targetX * rideP` (`tween(620, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f))`), solve the exact cubic Bezier `y` via 12-step binary search (`evalRidgeY(points, x)`), sync `currentY = height - (height - ridgeY) * hillP`, and finish with a halo pulse (`1.38f → 1f`).

### Other High-Impact "Unexpected" Spots
- Utility dock icons (`RailUtilities`): privacy eye blink (`scaleY: 1f → 0.25f → 1f`), theme sun/moon `180°` rotate, settings gear `+45°` tap nudge.
- Empty/resting data tracks & badges: fade/scale inline percentage pills in sync with `LinearProgressIndicator` entrance.

### Chart Color Role Guardrail
Use **discrete official Material 3 color role pairs** (no ad-hoc `lerp()` mid-tones or `isDark` branches):
- Resting on-target bar: `primaryContainer` (with `primary` seal + `onPrimary` glyph)
- Emphasized/today/selected bar: `primary` (with `onPrimary` seal + `primary` glyph)
- Complementary/non-daily segment: `tertiaryContainer`
- Over-budget bar: `errorContainer` (resting) → `error` (selected)
- Track / goal line / de-emphasis: `surfaceContainerHighest` / `outlineVariant` / `alpha = 0.38f`
