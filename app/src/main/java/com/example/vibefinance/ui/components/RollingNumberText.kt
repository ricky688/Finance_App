package com.example.vibefinance.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import com.example.vibefinance.ui.preferences.PrivacyText as Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private data class RollingSegment(val text: String, val isDigit: Boolean, val index: Int)

private fun splitRollingSegments(text: String): List<RollingSegment> {
    if (text.isEmpty()) return emptyList()
    val segments = ArrayList<RollingSegment>(text.length)
    val buffer = StringBuilder()
    var runStart = 0
    for (i in text.indices) {
        val ch = text[i]
        if (ch.isDigit()) {
            if (buffer.isNotEmpty()) {
                segments.add(RollingSegment(buffer.toString(), isDigit = false, index = runStart))
                buffer.clear()
            }
            segments.add(RollingSegment(ch.toString(), isDigit = true, index = i))
            runStart = i + 1
        } else {
            if (buffer.isEmpty()) runStart = i
            buffer.append(ch)
        }
    }
    if (buffer.isNotEmpty()) {
        segments.add(RollingSegment(buffer.toString(), isDigit = false, index = runStart))
    }
    return segments
}

@Composable
fun RollingNumberText(
    text: String,
    style: TextStyle,
    fontWeight: FontWeight = FontWeight.Bold,
    color: Color = Color.Unspecified,
    modifier: Modifier = Modifier,
    prefixStyle: TextStyle? = null,
    prefixColor: Color = Color.Unspecified,
) {
    val experience = com.example.vibefinance.ui.preferences.LocalExperience.current
    val displayText = if (experience.hideAmounts) com.example.vibefinance.ui.preferences.redactAmounts(text) else text
    val cleanStyle = remember(style) {
        style.copy(platformStyle = PlatformTextStyle(includeFontPadding = false))
    }
    val cleanPrefixStyle = remember(prefixStyle) {
        prefixStyle?.copy(platformStyle = PlatformTextStyle(includeFontPadding = false))
    }
    if (experience.motion != com.example.vibefinance.ui.preferences.MotionLevel.FULL || displayText != text) {
        val leadingPrefix = if (cleanPrefixStyle != null && displayText == text) {
            displayText.takeWhile { !it.isDigit() }
        } else ""
        if (leadingPrefix.isNotEmpty() && cleanPrefixStyle != null) {
            val baselineLift = ((cleanStyle.fontSize.value - cleanPrefixStyle.fontSize.value) * 0.05f)
                .coerceAtLeast(0f).dp
            Row(modifier = modifier, verticalAlignment = Alignment.Bottom) {
                Text(
                    text = leadingPrefix,
                    style = cleanPrefixStyle,
                    fontWeight = cleanPrefixStyle.fontWeight ?: FontWeight.SemiBold,
                    color = if (prefixColor != Color.Unspecified) prefixColor else color,
                    modifier = Modifier.padding(bottom = baselineLift)
                )
                Text(
                    text = displayText.drop(leadingPrefix.length),
                    style = cleanStyle,
                    fontWeight = fontWeight,
                    color = color
                )
            }
        } else {
            Text(displayText, modifier = modifier, style = style, fontWeight = fontWeight, color = color)
        }
        return
    }
    val segments = remember(text) { splitRollingSegments(text) }
    val hasStyledPrefix = cleanPrefixStyle != null && segments.firstOrNull()?.isDigit == false
    Row(
        modifier = modifier,
        verticalAlignment = if (hasStyledPrefix) Alignment.Bottom else Alignment.CenterVertically
    ) {
        segments.forEachIndexed { segPos, segment ->
            if (segment.isDigit) {
                AnimatedContent(
                    targetState = segment.text[0],
                    transitionSpec = {
                        val digitSpring = spring<androidx.compose.ui.unit.IntOffset>(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                        if (targetState >= initialState) {
                            (slideInVertically(animationSpec = digitSpring) { height -> height } + fadeIn())
                                .togetherWith(slideOutVertically(animationSpec = digitSpring) { height -> -height } + fadeOut())
                        } else {
                            (slideInVertically(animationSpec = digitSpring) { height -> -height } + fadeIn())
                                .togetherWith(slideOutVertically(animationSpec = digitSpring) { height -> height } + fadeOut())
                        }
                    },
                    label = "digit_${segment.index}"
                ) { animatedChar ->
                    Text(
                        text = animatedChar.toString(),
                        style = cleanStyle,
                        fontWeight = fontWeight,
                        color = color
                    )
                }
            } else if (segPos == 0 && cleanPrefixStyle != null) {
                val baselineLift = ((cleanStyle.fontSize.value - cleanPrefixStyle.fontSize.value) * 0.05f)
                    .coerceAtLeast(0f).dp
                Text(
                    text = segment.text,
                    style = cleanPrefixStyle,
                    fontWeight = cleanPrefixStyle.fontWeight ?: FontWeight.SemiBold,
                    color = if (prefixColor != Color.Unspecified) prefixColor else color,
                    modifier = Modifier.padding(bottom = baselineLift)
                )
            } else {
                Text(
                    text = segment.text,
                    style = cleanStyle,
                    fontWeight = fontWeight,
                    color = color
                )
            }
        }
    }
}

