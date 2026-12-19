package com.example.vibefinance.ui.main

import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Widths are local to the measured content, after rail, insets and page padding. */
internal data class AdaptiveContentPlan(
    val left: Dp = 0.dp,
    val gap: Dp = 16.dp,
    val editorBeside: Boolean = false,
    val insetLeft: Dp = 0.dp,
    val insetRight: Dp = 0.dp,
) {
    val split get() = left > 0.dp
}

internal fun contentPlan(
    width: Dp, height: Dp, fontScale: Float, daily: Boolean,
    hingeStart: Dp? = null, hingeEnd: Dp? = null,
): AdaptiveContentPlan {
    val extra = (64 * (fontScale - 1f).coerceIn(0f, 1f)).dp
    val listMin = (if (daily) 320.dp else 340.dp) + extra
    val detailMin = (if (daily) 320.dp else 368.dp) + extra
    val editorMin = 368.dp + extra
    if (hingeStart != null && hingeEnd != null && hingeStart > 0.dp && hingeEnd < width) {
        val right = width - hingeEnd
        if (height >= 480.dp && hingeStart >= listMin && right >= detailMin) {
            return AdaptiveContentPlan(hingeStart, hingeEnd - hingeStart, right >= editorMin)
        }
        return if (hingeStart >= right) AdaptiveContentPlan(insetRight = width - hingeStart)
        else AdaptiveContentPlan(insetLeft = hingeEnd)
    }
    val usable = width - 16.dp
    if (height < 480.dp || usable < listMin + detailMin) return AdaptiveContentPlan()
    // Reserve editor space before it opens, so the budget column never jumps on add.
    val beside = usable >= listMin + editorMin
    val left = if (daily) {
        maxOf(listMin, minOf(usable / 2, usable - editorMin))
    } else minOf(maxOf(400.dp, listMin), usable - detailMin)
    return AdaptiveContentPlan(left, editorBeside = beside)
}

@Composable
internal fun measuredContentPlan(width: Dp, height: Dp, daily: Boolean, windowX: Float): AdaptiveContentPlan {
    val density = LocalDensity.current
    val hinge = currentWindowAdaptiveInfo().windowPosture.hingeList
        .firstOrNull { it.isVertical && it.isSeparating }?.bounds
    return with(density) {
        contentPlan(width, LocalMainWindowHeight.current ?: height, fontScale, daily,
            hinge?.let { (it.left - windowX).toDp() }, hinge?.let { (it.right - windowX).toDp() })
    }
}
