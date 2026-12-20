package com.example.vibefinance.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Icon
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import com.example.vibefinance.theme.VibeMotion
import com.example.vibefinance.ui.preferences.LocalExperience
import com.example.vibefinance.ui.preferences.MotionLevel
import com.example.vibefinance.ui.preferences.PrivacyText as Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.vibefinance.R

/** One compact explanation and a useful next action, shared by chart and list states. */
@Composable
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
fun HistoryEmptyState(
    message: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
    onAddTransaction: (() -> Unit)? = null,
    onViewAllRecords: (() -> Unit)? = null
) {
    val motion = LocalExperience.current.motion
    val entrance = remember { Animatable(if (motion == MotionLevel.MINIMAL) 1f else 0f) }
    LaunchedEffect(message, motion) {
        when (motion) {
            MotionLevel.MINIMAL -> entrance.snapTo(1f)
            MotionLevel.REDUCED -> entrance.animateTo(1f, tween(220, easing = FastOutSlowInEasing))
            MotionLevel.FULL -> entrance.animateTo(1f, VibeMotion.defaultSpatial())
        }
    }
    Column(
        modifier
            .fillMaxWidth()
            .graphicsLayer {
                val p = entrance.value
                alpha = p.coerceIn(0f, 1f)
                if (motion == MotionLevel.FULL) translationY = (1f - p) * 14.dp.toPx()
            }
            .testTag("HistoryEmptyState"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(message, Modifier.fillMaxWidth().testTag("HistoryEmptyMessage"),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (hint != null) Text(hint, Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (onViewAllRecords != null || onAddTransaction != null) {
            val viewAll = onViewAllRecords != null
            CompletePressFilledTonalButton(
                onClick = { if (viewAll) onViewAllRecords?.invoke() else onAddTransaction?.invoke() },
                shapes = AppButtonDefaults.largeShapes(),
                modifier = Modifier.heightIn(min = 48.dp)
                    .testTag(if (viewAll) "HistoryEmptyViewAll" else "HistoryEmptyAdd")
            ) {
                Icon(
                    if (viewAll) Icons.Default.History else Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp).postPressIconBounce()
                )
                androidx.compose.foundation.layout.Spacer(Modifier.size(8.dp))
                Text(stringResource(if (viewAll) R.string.analytics_view_all_records else R.string.analytics_add_transaction))
            }
        }
    }
}
