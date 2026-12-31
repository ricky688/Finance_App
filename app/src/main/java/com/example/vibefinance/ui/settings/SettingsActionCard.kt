package com.example.vibefinance.ui.settings

import com.example.vibefinance.util.VibeHaptics
import androidx.compose.ui.platform.LocalView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.vibefinance.ui.components.completePressShape
import com.example.vibefinance.ui.components.rememberCompletePressProgress
import com.example.vibefinance.ui.main.rememberGroupedListRowShape

/** One native click target drives both the subcard outline and its bounded ripple. */
@Composable
internal fun SettingsActionCard(
    onClick: () -> Unit,
    shape: RoundedCornerShape = RoundedCornerShape(SettingsTokens.ActionCardCorner),
    color: Color = SettingsTokens.cardSurface,
    modifier: Modifier = Modifier,
    border: BorderStroke? = SettingsTokens.borderUnselected(),
    pressedCorner: Dp = SettingsTokens.ActionCardCornerPressed,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val progress by rememberCompletePressProgress(source)
    Surface(
        onClick = { VibeHaptics.selection(view); onClick() },
        interactionSource = source,
        shape = completePressShape(shape, RoundedCornerShape(pressedCorner), progress),
        color = color,
        modifier = modifier,
        border = border,
        content = content
    )
}

/**
 * M3E grouped inset-list row inside an expanded settings section: outer ends sit at 20.dp,
 * inner seams at 4.dp, and pressing springs corners interactively via [rememberGroupedListRowShape].
 */
@Composable
internal fun SettingsGroupedRowCard(
    isFirst: Boolean,
    isLast: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = SettingsTokens.cardSurface,
    border: BorderStroke? = SettingsTokens.borderUnselected(),
    hapticToggle: Boolean = false,
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val rowShape = rememberGroupedListRowShape(
        isFirst = isFirst,
        isLast = isLast,
        isPressed = isPressed
    )
    Surface(
        onClick = {
            if (hapticToggle) VibeHaptics.toggle(view) else VibeHaptics.selection(view)
            onClick()
        },
        interactionSource = interactionSource,
        shape = rowShape,
        color = color,
        border = border,
        modifier = modifier,
        content = content
    )
}
