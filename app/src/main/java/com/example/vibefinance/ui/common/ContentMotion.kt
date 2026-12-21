package com.example.vibefinance.ui.common

import androidx.compose.animation.*
import androidx.compose.animation.core.snap
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.vibefinance.theme.VibeMotion
import com.example.vibefinance.ui.preferences.LocalExperience
import com.example.vibefinance.ui.preferences.MotionLevel

@Composable
internal fun MotionSection(visible: Boolean, content: @Composable () -> Unit) {
    val motion = LocalExperience.current.motion
    val full = motion == MotionLevel.FULL
    val minimal = motion == MotionLevel.MINIMAL
    AnimatedVisibility(
        visible,
        enter = when {
            minimal -> EnterTransition.None
            full -> fadeIn(VibeMotion.defaultEffects()) + expandVertically(VibeMotion.defaultSpatial())
            else -> fadeIn(VibeMotion.fastEffects())
        },
        exit = when {
            minimal -> ExitTransition.None
            full -> fadeOut(VibeMotion.fastEffects()) + shrinkVertically(VibeMotion.defaultSpatial())
            else -> fadeOut(VibeMotion.fastEffects())
        }
    ) { content() }
}

@Composable
internal fun <T> MotionSwap(value: T, contentKey: (T) -> Any?, content: @Composable (T) -> Unit) {
    val motion = LocalExperience.current.motion
    AnimatedContent(value, contentKey = contentKey, transitionSpec = {
        if (motion == MotionLevel.MINIMAL) (EnterTransition.None togetherWith ExitTransition.None).using(null)
        else (fadeIn(VibeMotion.defaultEffects()) togetherWith fadeOut(VibeMotion.fastEffects()))
            .using(SizeTransform { _, _ -> if (motion == MotionLevel.FULL) VibeMotion.defaultSpatial() else snap() })
    }, label = "inline content") { content(it) }
}

@Composable
internal fun LazyItemScope.motionItem(): Modifier = when (LocalExperience.current.motion) {
    MotionLevel.FULL -> Modifier.animateItem(VibeMotion.defaultEffects(), VibeMotion.defaultSpatial(), VibeMotion.fastEffects())
    MotionLevel.REDUCED -> Modifier.animateItem(VibeMotion.fastEffects(), null, VibeMotion.fastEffects())
    MotionLevel.MINIMAL -> Modifier
}
