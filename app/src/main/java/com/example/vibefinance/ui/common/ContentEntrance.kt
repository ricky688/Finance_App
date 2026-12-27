package com.example.vibefinance.ui.common

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.vibefinance.theme.MotionTokens
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.flow.first

private const val ENTRANCE_VISIBLE_FRACTION = 0.75f
private const val ENTRANCE_DURATION_MS = 600
private const val ENTRANCE_STAGGER_STEP_MS = 55
private const val ENTRANCE_MAX_EXPLICIT_DELAY_MS = 220
private const val ENTRANCE_BATCH_RESET_WINDOW_MS = 180L

/** Wait for the launch overlay or a parent shared element before playing visible entrances. */
internal val LocalEntranceGate = staticCompositionLocalOf<State<Boolean>?> { null }

@Composable
internal fun EntranceEffect(vararg keys: Any?, block: suspend kotlinx.coroutines.CoroutineScope.() -> Unit) {
    if (LocalEntranceGate.current?.value != false) LaunchedEffect(*keys, block = block)
}

/** True where a parent already runs the staggered entrance (a large-screen add pane). */
internal val LocalContentEntranceDisabled = staticCompositionLocalOf { false }

/**
 * Optional tab-scoped entrance state provided by [com.example.vibefinance.ui.main.MainScreen]
 * for the lifetime of one visit, including lazy item disposal and data changes.
 */
internal val LocalTabContentEntranceState = staticCompositionLocalOf<ContentEntranceState?> { null }

/** Kept by the page so lazy disposal and financial-data updates cannot replay an arrival. */
internal class ContentEntranceState {
    val revealed = mutableStateMapOf<String, Boolean>()
    private var batchOrder = 0
    private var lastBatchFrameMs = Long.MIN_VALUE

    fun resolveDelayMillis(explicitDelayMillis: Int, frameTimeMillis: Long = Long.MIN_VALUE): Int {
        if (explicitDelayMillis > 0) {
            return explicitDelayMillis.coerceIn(0, ENTRANCE_MAX_EXPLICIT_DELAY_MS)
        }
        if (frameTimeMillis != Long.MIN_VALUE &&
            lastBatchFrameMs != Long.MIN_VALUE &&
            frameTimeMillis - lastBatchFrameMs > ENTRANCE_BATCH_RESET_WINDOW_MS
        ) {
            batchOrder = 0
        }
        if (frameTimeMillis != Long.MIN_VALUE) {
            lastBatchFrameMs = frameTimeMillis
        }
        val step = (batchOrder % 5) * ENTRANCE_STAGGER_STEP_MS
        batchOrder++
        return step
    }
}

private fun isModuleSufficientlyVisible(bounds: Rect, window: Rect): Boolean {
    if (bounds.width <= 0f || bounds.height <= 0f || window.width <= 0f || window.height <= 0f) {
        return false
    }
    val overlap = bounds.intersect(window)
    if (overlap.width <= 0f) return false
    val requiredHeight = minOf(
        bounds.height * ENTRANCE_VISIBLE_FRACTION,
        window.height * ENTRANCE_VISIBLE_FRACTION,
    )
    return overlap.height >= requiredHeight
}

private suspend fun awaitFrameDelay(delayMillis: Long) {
    if (delayMillis <= 0L) return
    val startMs = withFrameMillis { it }
    while (withFrameMillis { it } - startMs < delayMillis) {
        // Align stagger delay with Compose's MonotonicFrameClock (vsync and test mainClock).
    }
}

/** Keep the layout and its children mounted when the temporary paint layer goes away. */
@Composable
private fun entranceLayer(
    id: String,
    state: ContentEntranceState,
    viewport: () -> Rect,
    delayMillis: Int,
    spatial: Boolean,
    started: androidx.compose.runtime.MutableState<Boolean>,
): Modifier {
    val progress = remember(id, state) { Animatable(0f) }
    var bounds by remember(id) { mutableStateOf(Rect.Zero) }
    val currentViewport by rememberUpdatedState(viewport)
    val travel = with(LocalDensity.current) { 28.dp.toPx() }
    val lifecycleOwner = LocalLifecycleOwner.current
    val gate = LocalEntranceGate.current

    LaunchedEffect(id, state, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            if (state.revealed[id] == true) {
                started.value = true
                progress.snapTo(1f)
                return@repeatOnLifecycle
            }
            gate?.let { open -> snapshotFlow { open.value }.first { it } }
            // Prefetch composes content before it is visible. Wait until at least 3/4 of the
            // module (or 3/4 of the viewport for tall modules) is unobscured before starting.
            snapshotFlow {
                isModuleSufficientlyVisible(bounds, currentViewport())
            }.first { it }
            val durationScale = coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f
            if (durationScale <= 0f) {
                started.value = true
                progress.snapTo(1f)
                state.revealed[id] = true
            } else {
                val triggerFrameMs = withFrameMillis { it }
                val effectiveDelay = state.resolveDelayMillis(delayMillis, triggerFrameMs)
                awaitFrameDelay((effectiveDelay * durationScale).toLong())
                started.value = true
                progress.animateTo(
                    1f,
                    tween(
                        durationMillis = ENTRANCE_DURATION_MS,
                        easing = MotionTokens.FancyTransitionEasing,
                    ),
                )
                state.revealed[id] = true
            }
        }
    }

    return Modifier.onGloballyPositioned {
        bounds = it.boundsInWindow(clipBounds = false)
    }.graphicsLayer {
        alpha = progress.value.coerceIn(0f, 1f)
        if (spatial) {
            translationY = travel * (1f - progress.value)
            scaleX = 0.965f + 0.035f * progress.value
            scaleY = scaleX
        }
    }
}

/** The measured, unobscured part of the page. Nested scroll panes intersect this viewport. */
private data class ContentEntranceScope(
    val state: ContentEntranceState,
    val viewport: State<Rect>,
    val tagPrefix: String,
)

private val LocalContentEntranceScope = staticCompositionLocalOf<ContentEntranceScope?> { null }

@Composable
internal fun ContentEntranceViewport(
    modifier: Modifier = Modifier,
    topVisibilityInset: Dp = 0.dp,
    bottomVisibilityInset: Dp = 0.dp,
    tagPrefix: String? = null,
    bottomVisibilityInsetProvider: () -> Dp = { bottomVisibilityInset },
    content: @Composable () -> Unit,
) {
    val parent = LocalContentEntranceScope.current
    val tabState = LocalTabContentEntranceState.current
    val ownState = remember { ContentEntranceState() }
    val resolvedState = parent?.state ?: tabState ?: ownState
    val bounds = remember { mutableStateOf(Rect.Zero) }
    val density = LocalDensity.current
    val topInset = rememberUpdatedState(topVisibilityInset)
    val bottomInset = rememberUpdatedState(bottomVisibilityInsetProvider)
    // Visibility is observed by entrance effects, never by the financial content's composition.
    val viewport = remember(parent, density) { derivedStateOf {
        with(density) {
            val rect = bounds.value
            val top = rect.top + topInset.value.toPx()
            Rect(rect.left, top, rect.right, maxOf(top, rect.bottom - bottomInset.value().toPx()))
        }.let { if (parent == null) it else it.intersect(parent.viewport.value) }
    } }
    val scope = remember(parent, resolvedState, viewport, tagPrefix) { ContentEntranceScope(
            resolvedState, viewport, tagPrefix ?: parent?.tagPrefix ?: "ContentArrival"
    ) }
    Box(modifier.onGloballyPositioned { bounds.value = it.boundsInWindow() }) {
        CompositionLocalProvider(LocalContentEntranceScope provides scope) {
            content()
        }
    }
}

/** Page-scoped IDs keep already seen content settled through filtering, updates and lazy disposal. */
@Composable
internal fun PageContentEntrance(
    id: String,
    modifier: Modifier = Modifier,
    delayMillis: Int = 0,
    spatial: Boolean = true,
    content: @Composable () -> Unit,
) {
    val scope = checkNotNull(LocalContentEntranceScope.current) { "An entrance needs its page viewport" }
    // Lazy prefetch may compose a card long before its icon is visible.
    val enabled = !LocalContentEntranceDisabled.current &&
        com.example.vibefinance.ui.preferences.LocalExperience.current.motion ==
        com.example.vibefinance.ui.preferences.MotionLevel.FULL
    val revealed = scope.state.revealed[id] == true
    val started = remember(id, scope.state) { mutableStateOf(revealed) }
    val layer = if (enabled && !revealed) {
        entranceLayer(id, scope.state, { scope.viewport.value }, delayMillis, spatial, started)
    } else Modifier
    val gate = if (enabled) started else LocalEntranceGate.current
    Box(modifier.fillMaxWidth().testTag("${scope.tagPrefix}:$id")) {
        // A lazy item can emit several siblings, such as a card and its bottom spacer.
        CompositionLocalProvider(LocalEntranceGate provides gate) {
            Column(Modifier.fillMaxWidth().then(layer)) { content() }
        }
    }
}
