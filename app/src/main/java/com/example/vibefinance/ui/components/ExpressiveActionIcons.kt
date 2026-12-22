package com.example.vibefinance.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.vibefinance.theme.VibeMotion
import com.example.vibefinance.ui.preferences.LocalExperience
import com.example.vibefinance.ui.preferences.MotionLevel
import kotlin.math.PI
import kotlin.math.sin

@Composable
internal fun iconPhase(active: Boolean): State<Float> = animateFloatAsState(
    if (active) 1f else 0f,
    when (LocalExperience.current.motion) {
        MotionLevel.FULL -> VibeMotion.defaultSpatial()
        MotionLevel.REDUCED -> VibeMotion.fastEffects()
        MotionLevel.MINIMAL -> snap()
    }, label = "icon state"
)

// Start at rest. Only an actual action should trigger a one-shot gesture.
@Composable
internal fun rememberIconGesture(trigger: Any): State<Float> {
    val motion = LocalExperience.current.motion
    val phase = remember { Animatable(1f) }
    var last by remember { mutableStateOf(trigger) }
    LaunchedEffect(trigger, motion) {
        val changed = last != trigger
        last = trigger
        if (changed && motion == MotionLevel.FULL) {
            phase.snapTo(0f)
            phase.animateTo(1f, tween(440, easing = FastOutSlowInEasing))
        } else phase.snapTo(1f)
    }
    return phase.asState()
}

@Composable
internal fun Modifier.menuArrow(open: Boolean): Modifier {
    val phase = iconPhase(open)
    return graphicsLayer { rotationZ = 180f * phase.value }
}

@Composable
private fun Glyph(
    modifier: Modifier,
    description: String?,
    draw: DrawScope.() -> Unit
) {
    val label = if (description == null) Modifier else Modifier.semantics { contentDescription = description }
    Canvas(modifier.then(label).size(24.dp)) {
        scale(size.minDimension / 24f, pivot = Offset.Zero, block = draw)
    }
}

private fun DrawScope.line(c: Color, x: Float, y: Float, x2: Float, y2: Float, width: Float = 2f) {
    drawLine(c, Offset(x, y), Offset(x2, y2), width, StrokeCap.Round)
}

private fun DrawScope.tick(c: Color, p: Float) {
    val a = (p * 3f).coerceIn(0f, 1f)
    val b = ((p - 1f / 3f) * 1.5f).coerceIn(0f, 1f)
    if (a > 0f) line(c, 4f, 12f, 4f + 5f * a, 12f + 5f * a, 2.4f)
    if (b > 0f) line(c, 9f, 17f, 9f + 11f * b, 17f - 11f * b, 2.4f)
}

@Composable
internal fun DrawnCheck(phase: State<Float>, modifier: Modifier) {
    val color = LocalContentColor.current
    Glyph(modifier, null) { tick(color, phase.value) }
}

@Composable
internal fun LayoutIcon(editing: Boolean, description: String, modifier: Modifier) {
    val phase = iconPhase(editing)
    val color = LocalContentColor.current
    Glyph(modifier, description) {
        val p = phase.value.coerceIn(0f, 1f)
        val side = 8f * (1f - p * 1.7f).coerceAtLeast(0f)
        if (side > 0f) repeat(4) { i ->
            rotate(i * 90f + 90f * p, Offset(12f, 12f)) {
                val pos = 7f - side / 2f - 2f * sin(PI * p).toFloat()
                drawRoundRect(color, Offset(pos, pos), Size(side, side), CornerRadius(1.5f))
            }
        }
        tick(color, (p - 0.35f) / 0.65f)
    }
}

@Composable
internal fun CalendarListIcon(list: Boolean, description: String, tint: Color, modifier: Modifier) {
    val phase = iconPhase(list)
    Glyph(modifier, description) {
        val p = phase.value.coerceIn(0f, 1f)
        val frame = tint.copy(alpha = tint.alpha * (1f - p))
        drawRoundRect(frame, Offset(3f, 5f), Size(18f, 16f), CornerRadius(2f), Stroke(2f))
        for (x in listOf(7f, 17f)) line(frame, x, 3f, x, 7f)
        line(tint, 4f, 9f - 4f * p, 20f, 9f - 4f * p, 2f + p)
        repeat(2) { r ->
            val y = 13f + 4f * r + (3f * r - 1f) * p
            repeat(3) { col ->
                val x = 7f + col * 5f
                line(tint, x - 3f * p, y, x + 3f * p + 0.01f, y, 2.5f + p * 0.5f)
            }
        }
    }
}

@Composable
internal fun SearchBackIcon(phase: State<Float>, description: String?, modifier: Modifier) {
    val color = LocalContentColor.current
    Glyph(modifier, description) {
        val p = phase.value.coerceIn(0f, 1f)
        val sweep = 360f * (1f - p)
        scale(if (layoutDirection == LayoutDirection.Rtl) -1f else 1f, 1f, Offset(12f, 12f)) {
            if (sweep > 0f) drawArc(color, 45f, sweep, false, Offset(3f + p, 3f + 2f * p),
                Size(13f, 13f), style = Stroke(2f, cap = StrokeCap.Round))
            val x = 14f - 10f * p
            line(color, x, 14f - 2f * p, 20f, 20f - 8f * p)
            if (p > 0f) {
                line(color, x, 12f, x + 7f * p, 12f - 7f * p)
                line(color, x, 12f, x + 7f * p, 12f + 7f * p)
            }
        }
    }
}

@Composable
internal fun SelectAllIcon(selected: Boolean, label: String) {
    val color = LocalContentColor.current
    val phase = iconPhase(selected)
    Glyph(Modifier, label) {
        val p = phase.value.coerceIn(0f, 1f)
        val inset = 2f + 2f * p
        repeat(4) {
            rotate(90f * it, Offset(12f, 12f)) {
                line(color, inset, 7f, inset, inset)
                line(color, inset, inset, 7f, inset)
            }
        }
        scale(0.68f, Offset(12f, 12f)) { tick(color, p) }
        if (p < 1f) drawRoundRect(color.copy(alpha = color.alpha * (1f - p)), Offset(8f, 8f),
            Size(8f, 8f), CornerRadius(1f), Stroke(2f))
    }
}

@Composable
internal fun SwipeActionIcon(delete: Boolean, fraction: Float, tint: Color, label: String, modifier: Modifier) {
    val p = if (LocalExperience.current.motion == MotionLevel.FULL) fraction.coerceIn(0f, 1f) else 0f
    Glyph(modifier, label) {
        if (delete) {
            drawRoundRect(tint, Offset(6f, 8f), Size(12f, 13f), CornerRadius(2f), Stroke(2f))
            for (x in listOf(10f, 14f)) line(tint, x, 11f, x, 18f, 1.5f)
            rotate(-18f * p, Offset(5f, 6f)) {
                line(tint, 4f, 6f, 20f, 6f)
                line(tint, 10f, 4f, 14f, 4f)
            }
        } else {
            val x = 4f + 8f * p
            line(tint, 3f, 21f, x, 21f, 1.6f)
            rotate(45f - 20f * p, Offset(x, 19f)) {
                line(tint, x, 15f, x, 6f, 4.5f)
                line(tint, x - 1.5f, 2f, x + 1.5f, 2f, 2f)
                drawCircle(tint, 1f, Offset(x, 19f))
            }
        }
    }
}

@Composable
internal fun BatchCategoryIcon(trigger: Int, label: String) {
    val phase = rememberIconGesture(trigger)
    val tint = LocalContentColor.current
    Glyph(Modifier, label) {
        val p = phase.value
        rotate(90f * p, Offset(12f, 12f)) {
            repeat(4) { i ->
                rotate(i * 90f, Offset(12f, 12f)) {
                    val gap = 2f * sin(PI * p).toFloat()
                    drawRoundRect(tint, Offset(4f - gap, 4f - gap), Size(7f, 7f), CornerRadius(1.8f))
                }
            }
        }
    }
}

@Composable
internal fun BatchWalletIcon(trigger: Int, label: String) {
    val phase = rememberIconGesture(trigger)
    val tint = LocalContentColor.current
    Glyph(Modifier, label) {
        val lift = sin(PI * phase.value).toFloat()
        val top = 5f - 4f * lift
        drawRoundRect(tint, Offset(5f + 2f * lift, top), Size(13f, 9f - top), CornerRadius(1.5f), Stroke(1.8f))
        drawRoundRect(tint, Offset(3f, 9f), Size(18f, 12f), CornerRadius(2f), Stroke(2f))
        line(tint, 21f, 15f, 16f + lift * 3f, 15f, 3f)
    }
}

@Composable
internal fun ReminderBell(trigger: Int) {
    val phase = rememberIconGesture(trigger)
    val color = androidx.compose.material3.MaterialTheme.colorScheme.onPrimaryContainer
    Glyph(Modifier.size(22.dp), null) {
        val p = phase.value
        val swing = sin(4 * PI * p).toFloat() * (1f - p)
        rotate(25f * swing, Offset(12f, 3f)) {
            drawCircle(color, 2f, Offset(12f, 4f))
            drawArc(color, 180f, 180f, true, Offset(5f, 4f), Size(14f, 14f))
            drawRect(color, Offset(5f, 11f), Size(14f, 6f))
            line(color, 4f, 17f, 20f, 17f)
        }
        drawCircle(color, 2f, Offset(12f - 4f * swing, 20.5f))
    }
}

@Composable
internal fun Modifier.quoteSpin(refreshing: Boolean): Modifier {
    val angle = remember { Animatable(0f) }
    val motion = LocalExperience.current.motion
    LaunchedEffect(refreshing, motion) {
        if (motion != MotionLevel.FULL) angle.snapTo(0f)
        else if (refreshing) angle.animateTo(360f, infiniteRepeatable(tween(950, easing = LinearEasing)))
        else if (angle.value != 0f) {
            angle.animateTo(360f, VibeMotion.defaultSpatial())
            angle.snapTo(0f)
        }
    }
    return graphicsLayer { rotationZ = angle.value }
}

@Composable
internal fun PeriodCalendar(date: java.time.LocalDate) {
    val motion = LocalExperience.current.motion
    val tint = androidx.compose.material3.MaterialTheme.colorScheme.primary
    val flip = remember { Animatable(if (motion == MotionLevel.FULL) 0f else 1f) }
    var shown by remember { mutableStateOf(date) }
    LaunchedEffect(date, motion) {
        if (motion == MotionLevel.FULL) {
            if (shown != date) flip.animateTo(0f, VibeMotion.fastEffects())
            shown = date
            flip.animateTo(1f, VibeMotion.defaultSpatial())
        } else {
            shown = date
            flip.snapTo(1f)
        }
    }
    androidx.compose.foundation.layout.Box(Modifier.size(28.dp), contentAlignment = androidx.compose.ui.Alignment.Center) {
        Glyph(Modifier.size(28.dp), null) {
            drawRoundRect(tint, Offset(3f, 4f), Size(18f, 18f), CornerRadius(3f), Stroke(1.8f))
            line(tint, 4f, 8f, 20f, 8f)
            line(tint, 7f, 2f, 7f, 5f)
            line(tint, 17f, 2f, 17f, 5f)
        }
        androidx.compose.material3.Text(
            shown.dayOfMonth.toString(), color = tint, maxLines = 1,
            style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
            modifier = Modifier.graphicsLayer {
                translationY = 3.dp.toPx()
                rotationX = (1f - flip.value) * 90f
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0f)
            }
        )
    }
}
