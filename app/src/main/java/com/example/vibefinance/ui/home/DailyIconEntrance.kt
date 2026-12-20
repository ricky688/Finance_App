package com.example.vibefinance.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.draw.DrawResult
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import com.example.vibefinance.ui.common.LocalEntranceGate
import com.example.vibefinance.ui.common.LocalTabContentEntranceState
import com.example.vibefinance.ui.preferences.LocalExperience
import com.example.vibefinance.ui.preferences.MotionLevel
import kotlinx.coroutines.flow.first

/** Only the icon draws animation frames. Preserve the native vector at rest and in reduced motion. */
@Composable
internal fun Modifier.dailyIconEntrance(
    key: String,
    draw: CacheDrawScope.(State<Float>) -> DrawResult
): Modifier {
    val tab = LocalTabContentEntranceState.current
    val gate = LocalEntranceGate.current
    val reduced = LocalExperience.current.motion != MotionLevel.FULL
    var finished by rememberSaveable(key) { mutableStateOf(tab?.revealed?.get(key) == true) }
    if (finished) return this

    var visible by remember { mutableStateOf(false) }
    val progress = remember(key) { Animatable(0f) }
    LaunchedEffect(reduced, gate, key) {
        if (!reduced) {
            snapshotFlow { visible && gate?.value != false }.first { it }
            // Each icon applies its own easing to the stages of this shared timeline.
            progress.animateTo(1f, tween(1200, easing = LinearEasing))
        }
        tab?.revealed?.set(key, true)
        finished = true
    }
    if (reduced) return this
    return onGloballyPositioned {
        val bounds = it.boundsInWindow()
        visible = bounds.width > 0f && bounds.height >= it.size.height / 2f
    }.drawWithCache { draw(progress.asState()) }
}
