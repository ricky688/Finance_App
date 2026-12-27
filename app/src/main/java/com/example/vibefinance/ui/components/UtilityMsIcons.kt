package com.example.vibefinance.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.vibefinance.R
import com.example.vibefinance.theme.VibeMotion
import com.example.vibefinance.ui.preferences.LocalExperience
import com.example.vibefinance.ui.preferences.MotionLevel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val UtilityEaseOut = CubicBezierEasing(0.2f, 0f, 0f, 1f)
private val UtilityOvershoot = CubicBezierEasing(0.48f, 0.19f, 0.05f, 1.03f)

/**
 * Multi-path Material Symbols privacy eye: blinks shut and sweeps the slash when hiding amounts,
 * then opens with an independent pupil focus bounce when revealing amounts.
 */
@Composable
fun PrivacyVisibilityMsIcon(
    hidden: Boolean,
    contentDescription: String?,
    modifier: Modifier = Modifier.size(24.dp),
    tint: Color = LocalContentColor.current,
) {
    val motion = LocalExperience.current.motion
    val density = LocalDensity.current.density
    var displayedHidden by remember { mutableStateOf(hidden) }
    val lidScaleY = remember { Animatable(1f) }
    val pupilScale = remember { Animatable(1f) }
    val pupilOffsetX = remember { Animatable(0f) }
    val slashReveal = remember { Animatable(1f) }
    val recoilDeg = remember { Animatable(0f) }

    LaunchedEffect(hidden, motion) {
        if (motion != MotionLevel.FULL) {
            displayedHidden = hidden
            lidScaleY.snapTo(1f); pupilScale.snapTo(1f); pupilOffsetX.snapTo(0f)
            slashReveal.snapTo(1f); recoilDeg.snapTo(0f)
            return@LaunchedEffect
        }
        if (displayedHidden == hidden) return@LaunchedEffect
        if (hidden) {
            coroutineScope {
                launch { lidScaleY.animateTo(0.14f, tween(95, easing = UtilityEaseOut)) }
                launch { pupilScale.animateTo(0.35f, tween(95, easing = UtilityEaseOut)) }
            }
            displayedHidden = true
            slashReveal.snapTo(0f)
            recoilDeg.snapTo(-6f)
            coroutineScope {
                launch { lidScaleY.animateTo(1f, VibeMotion.fastSpatial()) }
                launch { slashReveal.animateTo(1f, tween(210, easing = UtilityEaseOut)) }
                launch { recoilDeg.animateTo(0f, VibeMotion.fastSpatial()) }
            }
            pupilScale.snapTo(1f)
        } else {
            lidScaleY.animateTo(0.18f, tween(85, easing = UtilityEaseOut))
            displayedHidden = false
            pupilScale.snapTo(0.42f)
            pupilOffsetX.snapTo(-1.8f)
            coroutineScope {
                launch { lidScaleY.animateTo(1f, VibeMotion.defaultSpatial()) }
                launch {
                    delay(45L)
                    pupilScale.animateTo(1.24f, tween(110, easing = UtilityEaseOut))
                    pupilScale.animateTo(1f, VibeMotion.fastSpatial())
                }
                launch {
                    delay(55L)
                    pupilOffsetX.animateTo(1.1f, tween(110, easing = UtilityEaseOut))
                    pupilOffsetX.animateTo(0f, VibeMotion.fastSpatial())
                }
            }
        }
    }

    val openVec = ImageVector.vectorResource(R.drawable.ms_visibility_outlined)
    val offVec = ImageVector.vectorResource(R.drawable.ms_visibility_off_outlined)
    val semMod = if (contentDescription != null) {
        modifier.semantics { this.contentDescription = contentDescription }
    } else modifier

    Box(semMod) {
        if (motion == MotionLevel.FULL) {
            if (displayedHidden) {
                Box(
                    Modifier.fillMaxSize()
                        .graphicsLayer {
                            scaleY = lidScaleY.value
                            rotationZ = recoilDeg.value
                        }
                        .drawWithContent {
                            val p = slashReveal.value.coerceIn(0f, 1f)
                            if (p >= 0.99f) {
                                drawContent()
                            } else {
                                clipRect(right = size.width * (0.25f + 0.75f * p)) {
                                    this@drawWithContent.drawContent()
                                }
                            }
                        }
                ) {
                    Icon(offVec, null, Modifier.fillMaxSize(), tint = tint)
                }
            } else {
                val eyeLayer = remember(openVec) { msVectorLayer(openVec, 0) }
                val pupilLayer = remember(openVec) { msVectorLayer(openVec, 1) }
                Icon(eyeLayer, null, Modifier.fillMaxSize().graphicsLayer {
                    scaleY = lidScaleY.value
                }, tint = tint)
                Icon(pupilLayer, null, Modifier.fillMaxSize().graphicsLayer {
                    transformOrigin = TransformOrigin(0.5f, 460f / 960f)
                    scaleX = pupilScale.value
                    scaleY = pupilScale.value * lidScaleY.value
                    translationX = pupilOffsetX.value * density
                }, tint = tint)
            }
        } else {
            Crossfade(
                targetState = hidden,
                animationSpec = tween(if (motion == MotionLevel.REDUCED) 150 else 0),
                label = "privacyIconCrossfade"
            ) { isHidden ->
                Icon(if (isHidden) offVec else openVec, null, Modifier.fillMaxSize(), tint = tint)
            }
        }
    }
}

/**
 * Multi-path Material Symbols theme icon: sun core pops with staggered rotating cardinal + diagonal
 * rays in dark mode, and crescent moon arcs into place with a smooth pendulum settle in light mode.
 */
@Composable
fun ThemeModeMsIcon(
    isDark: Boolean,
    contentDescription: String?,
    modifier: Modifier = Modifier.size(24.dp),
    tint: Color = LocalContentColor.current,
) {
    val motion = LocalExperience.current.motion
    val density = LocalDensity.current.density
    var displayedDark by remember { mutableStateOf(isDark) }
    val coreScale = remember { Animatable(1f) }
    val cardinalScale = remember { Animatable(1f) }
    val diagonalScale = remember { Animatable(1f) }
    val rayRotation = remember { Animatable(0f) }
    val moonRotation = remember { Animatable(0f) }
    val moonLift = remember { Animatable(0f) }

    LaunchedEffect(isDark, motion) {
        if (motion != MotionLevel.FULL) {
            displayedDark = isDark
            coreScale.snapTo(1f); cardinalScale.snapTo(1f); diagonalScale.snapTo(1f)
            rayRotation.snapTo(0f); moonRotation.snapTo(0f); moonLift.snapTo(0f)
            return@LaunchedEffect
        }
        if (displayedDark == isDark) return@LaunchedEffect
        if (isDark) {
            // Leaving moon -> blooming sun
            coroutineScope {
                launch { moonRotation.animateTo(28f, tween(90, easing = UtilityEaseOut)) }
                launch { coreScale.animateTo(0.55f, tween(90, easing = UtilityEaseOut)) }
            }
            displayedDark = true
            cardinalScale.snapTo(0.45f)
            diagonalScale.snapTo(0.45f)
            rayRotation.snapTo(-45f)
            coroutineScope {
                launch {
                    coreScale.animateTo(1.14f, tween(130, easing = UtilityEaseOut))
                    coreScale.animateTo(1f, VibeMotion.fastSpatial())
                }
                launch {
                    rayRotation.animateTo(0f, tween(420, easing = UtilityOvershoot))
                }
                launch {
                    cardinalScale.animateTo(1.16f, tween(140, easing = UtilityEaseOut))
                    cardinalScale.animateTo(1f, VibeMotion.fastSpatial())
                }
                launch {
                    delay(55L)
                    diagonalScale.animateTo(1.18f, tween(150, easing = UtilityEaseOut))
                    diagonalScale.animateTo(1f, VibeMotion.fastSpatial())
                }
            }
            moonRotation.snapTo(0f)
        } else {
            // Leaving sun -> rising crescent moon
            coroutineScope {
                launch { cardinalScale.animateTo(0.45f, tween(95, easing = UtilityEaseOut)) }
                launch { diagonalScale.animateTo(0.45f, tween(95, easing = UtilityEaseOut)) }
                launch { rayRotation.animateTo(32f, tween(95, easing = UtilityEaseOut)) }
                launch { coreScale.animateTo(0.72f, tween(95, easing = UtilityEaseOut)) }
            }
            displayedDark = false
            moonRotation.snapTo(-44f)
            moonLift.snapTo(3.2f)
            coroutineScope {
                launch {
                    coreScale.animateTo(1.08f, tween(150, easing = UtilityEaseOut))
                    coreScale.animateTo(1f, VibeMotion.defaultSpatial())
                }
                launch {
                    moonRotation.animateTo(9f, tween(210, easing = UtilityEaseOut))
                    moonRotation.animateTo(0f, VibeMotion.defaultSpatial())
                }
                launch {
                    moonLift.animateTo(-1.2f, tween(160, easing = UtilityEaseOut))
                    moonLift.animateTo(0f, VibeMotion.defaultSpatial())
                }
            }
            cardinalScale.snapTo(1f); diagonalScale.snapTo(1f); rayRotation.snapTo(0f)
        }
    }

    val sunVec = ImageVector.vectorResource(R.drawable.ms_light_mode_outlined)
    val moonVec = ImageVector.vectorResource(R.drawable.ms_dark_mode_outlined)
    val semMod = if (contentDescription != null) {
        modifier.semantics { this.contentDescription = contentDescription }
    } else modifier

    Box(semMod) {
        if (motion == MotionLevel.FULL) {
            if (displayedDark) {
                val core = remember(sunVec) { msVectorLayer(sunVec, 0) }
                val cardinal = remember(sunVec) { msVectorLayer(sunVec, 1) }
                val diagonal = remember(sunVec) { msVectorLayer(sunVec, 2) }
                Icon(core, null, Modifier.fillMaxSize().graphicsLayer {
                    scaleX = coreScale.value
                    scaleY = coreScale.value
                }, tint = tint)
                Icon(cardinal, null, Modifier.fillMaxSize().graphicsLayer {
                    scaleX = cardinalScale.value
                    scaleY = cardinalScale.value
                    rotationZ = rayRotation.value
                }, tint = tint)
                Icon(diagonal, null, Modifier.fillMaxSize().graphicsLayer {
                    scaleX = diagonalScale.value
                    scaleY = diagonalScale.value
                    rotationZ = rayRotation.value
                }, tint = tint)
            } else {
                Icon(moonVec, null, Modifier.fillMaxSize().graphicsLayer {
                    scaleX = coreScale.value
                    scaleY = coreScale.value
                    rotationZ = moonRotation.value
                    translationY = moonLift.value * density
                }, tint = tint)
            }
        } else {
            Crossfade(
                targetState = isDark,
                animationSpec = tween(if (motion == MotionLevel.REDUCED) 150 else 0),
                label = "themeIconCrossfade"
            ) { dark ->
                Icon(if (dark) sunVec else moonVec, null, Modifier.fillMaxSize(), tint = tint)
            }
        }
    }
}

/**
 * Multi-path Material Symbols settings gear: outer toothed ring executes a 120-degree mechanical
 * ratchet spin with overshoot while the anchored center hub performs a tactile counter-pulse.
 */
@Composable
fun SettingsGearMsIcon(
    trigger: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier.size(24.dp),
    tint: Color = LocalContentColor.current,
) {
    val motion = LocalExperience.current.motion
    var lastTrigger by remember { mutableIntStateOf(trigger) }
    val ringRotation = remember { Animatable(0f) }
    val hubScale = remember { Animatable(1f) }

    LaunchedEffect(trigger, motion) {
        val fired = trigger != lastTrigger
        lastTrigger = trigger
        if (motion != MotionLevel.FULL) {
            ringRotation.snapTo(0f)
            hubScale.snapTo(1f)
            return@LaunchedEffect
        }
        if (fired) {
            val start = ringRotation.value % 360f
            ringRotation.snapTo(start)
            coroutineScope {
                launch {
                    ringRotation.animateTo(start + 120f, tween(480, easing = UtilityOvershoot))
                    ringRotation.snapTo((start + 120f) % 360f)
                }
                launch {
                    hubScale.animateTo(0.74f, tween(95, easing = UtilityEaseOut))
                    hubScale.animateTo(1.18f, tween(135, easing = UtilityEaseOut))
                    hubScale.animateTo(1f, VibeMotion.fastSpatial())
                }
            }
        }
    }

    val gearVec = ImageVector.vectorResource(R.drawable.ms_settings_outlined)
    val ringLayer = remember(gearVec) { msVectorLayer(gearVec, 0) }
    val hubLayer = remember(gearVec) { msVectorLayer(gearVec, 1) }
    val semMod = if (contentDescription != null) {
        modifier.semantics { this.contentDescription = contentDescription }
    } else modifier

    Box(semMod) {
        Icon(ringLayer, null, Modifier.fillMaxSize().graphicsLayer {
            rotationZ = ringRotation.value
        }, tint = tint)
        Icon(hubLayer, null, Modifier.fillMaxSize().graphicsLayer {
            scaleX = hubScale.value
            scaleY = hubScale.value
        }, tint = tint)
    }
}
