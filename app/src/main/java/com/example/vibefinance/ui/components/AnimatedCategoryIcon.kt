package com.example.vibefinance.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.vibefinance.theme.VibeMotion
import com.example.vibefinance.ui.home.CategoryIcon
import com.example.vibefinance.ui.preferences.LocalExperience
import com.example.vibefinance.ui.preferences.MotionLevel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * Material 3 Expressive Animated Category Icon.
 * Drives a single-timeline physical storytelling choreography per category family inside
 * `drawWithCache` + `CompositingStrategy.Offscreen` (zero parent recompositions, crisp
 * `BlendMode.Clear` cutouts, clipped inside the icon slot) and settles seamlessly onto the
 * verbatim static `CategoryIcon` at both `t = 0` and `t = 1`.
 */
@Composable
fun AnimatedCategoryIcon(
    category: String,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    trigger: Int = 0,
    tint: Color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
    iconSize: Dp = 18.dp
) {
    val motion = LocalExperience.current.motion
    val family = remember(category) { resolveCategoryMotionFamily(category) }
    val physicalProgress = remember { Animatable(1f) }
    val selectedScale = remember { Animatable(if (isSelected) 1.06f else 1f) }

    var wasSelected by remember { mutableStateOf(isSelected) }
    var lastTrigger by remember { mutableIntStateOf(trigger) }

    LaunchedEffect(isSelected, trigger, motion, family) {
        val entering = isSelected && !wasSelected
        val reselected = isSelected && wasSelected && (trigger != lastTrigger)
        wasSelected = isSelected
        lastTrigger = trigger

        if ((entering || reselected) && motion == MotionLevel.FULL) {
            coroutineScope {
                launch {
                    selectedScale.animateTo(1.06f, VibeMotion.fastSpatial())
                }
                launch {
                    physicalProgress.snapTo(0f)
                    physicalProgress.animateTo(1f, tween(family.durationMs, easing = LinearEasing))
                }
            }
        } else if (isSelected) {
            physicalProgress.snapTo(1f)
            if (motion == MotionLevel.REDUCED) {
                selectedScale.animateTo(1.06f, tween(120))
            } else {
                selectedScale.snapTo(1.06f)
            }
        } else {
            physicalProgress.snapTo(1f)
            if (motion == MotionLevel.MINIMAL) {
                selectedScale.snapTo(1f)
            } else {
                selectedScale.animateTo(1f, VibeMotion.fastSpatial())
            }
        }
    }

    Box(
        modifier = modifier
            .testTag("animatedCategoryIcon_$category")
            .graphicsLayer {
                compositingStrategy = CompositingStrategy.Offscreen
                scaleX = selectedScale.value
                scaleY = selectedScale.value
            },
        contentAlignment = Alignment.Center
    ) {
        CategoryIcon(
            category = category,
            tint = tint,
            modifier = Modifier
                .size(iconSize)
                .drawWithCache {
                    val scratchPath = Path()
                    onDrawWithContent {
                        drawCategoryPhysicalFrame(family, physicalProgress.value, tint, scratchPath)
                    }
                }
        )
    }
}

/**
 * Animated Add Category icon with 45°/90° spring spin on toggle and micro-bounce on click.
 */
@Composable
fun AnimatedAddCategoryIcon(
    isExpanded: Boolean,
    trigger: Int = 0,
    modifier: Modifier = Modifier,
    iconSize: Dp = 16.dp
) {
    val motion = LocalExperience.current.motion
    val rotation = remember { Animatable(if (isExpanded) 45f else 0f) }
    val scale = remember { Animatable(1f) }
    var lastTrigger by remember { mutableIntStateOf(trigger) }

    LaunchedEffect(isExpanded, trigger, motion) {
        val retriggered = trigger != lastTrigger
        lastTrigger = trigger
        val targetRot = if (isExpanded) 45f else 0f

        if (motion == MotionLevel.FULL) {
            coroutineScope {
                launch {
                    rotation.animateTo(targetRot, VibeMotion.defaultSpatial())
                }
                if (retriggered) {
                    launch {
                        scale.snapTo(1f)
                        scale.animateTo(1.22f, tween(70, easing = FastOutSlowInEasing))
                        scale.animateTo(1f, VibeMotion.fastSpatial())
                    }
                }
            }
        } else if (motion == MotionLevel.REDUCED) {
            rotation.animateTo(targetRot, tween(120))
            scale.snapTo(1f)
        } else {
            rotation.snapTo(targetRot)
            scale.snapTo(1f)
        }
    }

    Box(
        modifier = modifier
            .testTag("animatedAddCategoryIcon")
            .graphicsLayer {
                rotationZ = rotation.value
                scaleX = scale.value
                scaleY = scale.value
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.Add,
            contentDescription = null,
            modifier = Modifier.size(iconSize)
        )
    }
}
