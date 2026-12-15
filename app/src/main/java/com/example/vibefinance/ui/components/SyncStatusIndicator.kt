@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.example.vibefinance.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.example.vibefinance.theme.VibeMotion
import com.example.vibefinance.ui.preferences.LocalExperience
import com.example.vibefinance.ui.preferences.MotionLevel

/**
 * Morphs cleanly between the M3 Expressive [LoadingIndicator] and [Icons.Default.CloudDone]
 * during startup / manual cloud sync using [VibeMotion] springs and a subtle completion halo.
 */
@Composable
fun SyncStatusIndicator(
    isSyncing: Boolean,
    contentDescription: String,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary
) {
    val minimal = LocalExperience.current.motion == MotionLevel.MINIMAL
    var wasSyncing by remember { mutableStateOf(isSyncing) }
    val completionPulse = remember { Animatable(0f) }

    LaunchedEffect(isSyncing, minimal) {
        val finishedSync = wasSyncing && !isSyncing
        wasSyncing = isSyncing
        if (finishedSync && !minimal) {
            completionPulse.snapTo(0f)
            completionPulse.animateTo(1f, VibeMotion.slowSpatial())
        } else {
            completionPulse.snapTo(0f)
        }
    }

    Box(modifier = modifier.size(28.dp), contentAlignment = Alignment.Center) {
        if (completionPulse.value > 0f && completionPulse.value < 1f) {
            val p = completionPulse.value
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .graphicsLayer {
                        val s = lerp(0.6f, 1.35f, p)
                        scaleX = s
                        scaleY = s
                        alpha = (1f - p).coerceIn(0f, 1f) * 0.28f
                    }
                    .background(tint, CircleShape)
            )
        }

        AnimatedContent(
            targetState = isSyncing,
            transitionSpec = {
                if (minimal) {
                    EnterTransition.None togetherWith ExitTransition.None
                } else {
                    val enter = if (targetState) {
                        fadeIn(VibeMotion.defaultEffects()) +
                            scaleIn(VibeMotion.defaultSpatial(), initialScale = 0.6f)
                    } else {
                        fadeIn(VibeMotion.defaultEffects()) +
                            scaleIn(VibeMotion.fastSpatial(), initialScale = 0.55f)
                    }
                    val exit = fadeOut(VibeMotion.fastEffects()) +
                        scaleOut(VibeMotion.fastSpatial(), targetScale = 0.6f)
                    enter togetherWith exit using SizeTransform(clip = false) { _, _ ->
                        VibeMotion.defaultSpatial()
                    }
                }
            },
            label = "CloudSyncStatusMorph"
        ) { syncing ->
            if (syncing) {
                LoadingIndicator(
                    modifier = Modifier
                        .size(20.dp)
                        .testTag("SyncStatusLoading"),
                    color = tint
                )
            } else {
                Icon(
                    imageVector = Icons.Default.CloudDone,
                    contentDescription = contentDescription,
                    tint = tint,
                    modifier = Modifier.testTag("SyncStatusCloudDone")
                )
            }
        }
    }
}
