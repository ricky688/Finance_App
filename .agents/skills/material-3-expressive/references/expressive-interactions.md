# Expressive Tactile & Motion Patterns (`ExpressiveLab` & `Compose-Settings`)

Recipes distilled from `ermohdamaan/expressivelab` and `alorma/Compose-Settings` (`ui-tiles-expressive`), adapted to VibeFinance's `VibeMotion`, `VibeHaptics`, and `LocalExperience` reduced-motion guardrails.

---

## 1. Elastic Neighbor-Push Button Row (`ExpressivePushButtonRow` Pattern)

When a button in a horizontal action row is pressed or selected, it expands smoothly in weight (e.g., `1.35f`) while its neighbors compress (`0.55f`), creating a tactile "neighbor push" effect.

```kotlin
@Composable
fun <T> ExpressivePushActionRow(
    items: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: (T) -> String,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val spatialSpec = VibeMotion.fastSpatial<Float>()

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { item ->
            val isSelected = item == selected
            val weight by animateFloatAsState(
                targetValue = if (isSelected) 1.35f else 0.75f,
                animationSpec = spatialSpec,
                label = "pushWeight"
            )
            Surface(
                onClick = {
                    VibeHaptics.selection(view)
                    onSelect(item)
                },
                shape = CircleShape,
                color = if (isSelected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                modifier = Modifier
                    .weight(weight)
                    .heightIn(min = 48.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                    Text(
                        text = label(item),
                        maxLines = 1,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
```

---

## 2. Standalone Morphing Icon Button (`MorphingIconButton` Pattern)

Morphs corner radius between Circle (`50%`) and Squircle/Rounded Square (`28%` / `16.dp`) on press or toggle, paired with `graphicsLayer` scale-down and `VibeHaptics`.

```kotlin
@Composable
fun MorphingIconButton(
    checked: Boolean,
    onToggle: () -> Unit,
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val cornerPercent by animateIntAsState(
        targetValue = when {
            isPressed -> 24
            checked -> 28
            else -> 50
        },
        animationSpec = VibeMotion.fastSpatial(),
        label = "morphCorner"
    )
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = VibeMotion.fastSpatial(),
        label = "morphScale"
    )

    Surface(
        onClick = {
            VibeHaptics.toggle(view)
            onToggle()
        },
        interactionSource = interactionSource,
        shape = RoundedCornerShape(percent = cornerPercent),
        color = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = if (checked) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(imageVector = icon, contentDescription = contentDescription)
        }
    }
}
```

---

## 3. Expressive Segmented Settings Tile (`ui-tiles-expressive` Pattern)

For Settings/Preferences lists, combine `ShapeDefaults.byIndex` grouped corners with `VibeHaptics.lightTick(view)` and a minimum `48.dp` accessible touch target. Keep `outlineVariant` hairline borders when pure black AMOLED mode is active.

- **First item:** `topStart = 20.dp, topEnd = 20.dp, bottomStart = 4.dp, bottomEnd = 4.dp`
- **Middle items:** `4.dp` all corners
- **Last item:** `topStart = 4.dp, topEnd = 4.dp, bottomStart = 20.dp, bottomEnd = 20.dp`
- **Single item:** `20.dp` all corners
- Animate corner changes on list insert/remove with `VibeMotion.defaultSpatial()`, and respect `LocalExperience.current.motion`.

---

## 4. Expressive Wavy Slider Invariants (`ExpressiveWavySlider` Pattern)

When implementing a wavy active track on sliders or progress indicators:
- Keep a clean gap around the thumb so the wave never collides with the thumb indicator.
- Only run continuous phase shifting while the slider is visible/active (zero idle CPU when off-screen or `reducedMotion` is enabled).
- Emit `VibeHaptics.lightTick(view)` on stepped notch transitions.

---

## 5. Staggered Pill-Capsule Bar Chart Entrance (`DailySpendingLineChart` Pattern)

Use this recipe for bar or pill-capsule charts so bars cascade upward smoothly on entry, stay anchored to the baseline on `graphicsLayer`, honor `LocalExperience.current.motion`, and keep top badges unclipped without vertical stretching.

### Key Invariants
- **Initial state:** Initialize `barEntered` to `motion != MotionLevel.FULL` so reduced/minimal motion renders settled on frame 1.
- **Stagger timing:** Delay `60L` before bar `0`, then `45L` between consecutive bars inside `LaunchedEffect(motion)`.
- **Motion tokens:** `FULL` → `VibeMotion.defaultSpatial()`, `REDUCED` → `VibeMotion.fastEffects()`, `MINIMAL` → `snap()`.
- **Goal/reference line:** Fade in with `VibeMotion.slowEffects()` once `barEntered.any { it }`.
- **Headroom:** Reserve `barTopHeadroom = 8.dp` (`maxBarHeight = chartHeight - barTopHeadroom`) so spatial overshoot and selection pop never clip at the top.
- **Unclipped top badge:** Render nested badges/seals in a sibling `Box` **outside** `.clip(RoundedCornerShape(percent = 50))` and translate `Y` instead of scaling the badge vertically.

### Minimal Skeleton
```kotlin
val motion = LocalExperience.current.motion
val barEntered = remember(barCount) {
	MutableList(barCount) { motion != MotionLevel.FULL }.toMutableStateList()
}
LaunchedEffect(motion, barCount) {
	if (motion != MotionLevel.FULL) {
		for (i in barEntered.indices) barEntered[i] = true
	} else {
		for (i in barEntered.indices) {
			if (!barEntered[i]) {
				delay(if (i == 0) 60L else 45L)
				barEntered[i] = true
			}
		}
	}
}
val goalLineAlpha by animateFloatAsState(
	targetValue = if (barEntered.any { it }) 1f else 0f,
	animationSpec = if (motion == MotionLevel.MINIMAL) snap() else VibeMotion.slowEffects(),
	label = "goalLineEntranceAlpha"
)
// Per bar i:
val entranceScaleY by animateFloatAsState(
	targetValue = if (barEntered[i]) 1f else 0f,
	animationSpec = when (motion) {
		MotionLevel.FULL -> VibeMotion.defaultSpatial()
		MotionLevel.REDUCED -> VibeMotion.fastEffects()
		MotionLevel.MINIMAL -> snap()
	},
	label = "barEntranceY_$i"
)
// Clipped capsule fill (bottom-anchored GPU transform):
Box(
	Modifier.width(capsuleWidth).height(targetCapsuleHeight)
		.graphicsLayer {
			alpha = barAlpha * entranceScaleY.coerceIn(0f, 1f)
			scaleX = selectionScaleX
			scaleY = (entranceScaleY * selectionScaleY).coerceAtLeast(0.01f)
			transformOrigin = TransformOrigin(0.5f, 1f)
		}
		.clip(RoundedCornerShape(percent = 50)).background(animatedBarColor)
)
// Sibling unclipped top badge tracking the rising capsule top:
Box(
	Modifier.width(capsuleWidth).height(targetCapsuleHeight)
		.graphicsLayer {
			val rawOffset = (1f - entranceScaleY * selectionScaleY) * size.height
			translationY = rawOffset.coerceAtMost(
				(size.height - sealSize.toPx() - 8.dp.toPx()).coerceAtLeast(0f)
			)
		},
	contentAlignment = Alignment.TopCenter
) { /* badge content scaled by sealScale * sealVisibility */ }
```

Reference implementation: `app/src/main/java/com/example/vibefinance/ui/home/DailySpendingLineChart.kt`.
