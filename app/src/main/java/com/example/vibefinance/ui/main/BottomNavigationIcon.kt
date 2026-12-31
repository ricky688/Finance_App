package com.example.vibefinance.ui.main

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.vibefinance.theme.MotionTokens
import com.example.vibefinance.ui.components.drawMsReceiptRollFrame
import com.example.vibefinance.ui.components.drawRecurringScrollOverlay
import com.example.vibefinance.ui.components.drawTodayPageFlipOverlay
import com.example.vibefinance.ui.components.drawWalletCoinsBehindBody
import com.example.vibefinance.ui.components.navStage
import com.example.vibefinance.ui.preferences.LocalExperience
import com.example.vibefinance.ui.preferences.MotionLevel
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/** Only the vector layer moves; the navigation indicator, label and 24dp slot stay fixed. */
@Composable
internal fun BottomNavigationIcon(
    tab: TabItem,
    selected: Boolean,
    title: String,
    filledIcon: ImageVector,
    outlinedIcon: ImageVector,
    trigger: Int = 0,
) {
    val motion = LocalExperience.current.motion
    val density = LocalDensity.current.density
    val animationScope = rememberCoroutineScope()
    var activeJob by remember { mutableStateOf<Job?>(null) }
    val scale = remember { Animatable(1f) }
    val accentScale = remember { Animatable(1f) }
    val walletFlapX = remember { Animatable(0f) }
    val historyX = remember { List(3) { Animatable(0f) } }
    val physicalProgress = remember { Animatable(1f) }
    val columnsY = remember { List(3) { Animatable(0f) } }
    val roofY = remember { Animatable(0f) }
    val baseY = remember { Animatable(0f) }
    val rotation = remember { Animatable(0f) }
    var wasSelected by remember { mutableStateOf(selected) }
    var lastTrigger by remember { mutableIntStateOf(trigger) }
    LaunchedEffect(motion) {
        if (motion != MotionLevel.FULL) {
            activeJob?.cancel()
            activeJob = null
            scale.snapTo(1f); accentScale.snapTo(1f); walletFlapX.snapTo(0f); rotation.snapTo(0f)
            columnsY.forEach { it.snapTo(0f) }
            roofY.snapTo(0f); baseY.snapTo(0f)
            historyX.forEach { it.snapTo(0f) }
            physicalProgress.snapTo(1f)
        }
    }
    LaunchedEffect(selected, trigger, motion) {
        val entering = selected && !wasSelected
        val reselected = selected && wasSelected && (trigger != lastTrigger)
        wasSelected = selected
        lastTrigger = trigger
        val isLayeredMs = filledIcon.viewportWidth == 960f
        // Decouple playback from deselection so quickly switching tabs lets both icons finish smoothly.
        if ((entering || reselected) && motion == MotionLevel.FULL) {
            activeJob?.cancel()
            activeJob = animationScope.launch {
                val settle = spring<Float>(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow)
                when (tab) {
                    TabItem.HOME -> {
                        if (isLayeredMs) {
                            physicalProgress.snapTo(0f)
                            physicalProgress.animateTo(1f, tween(780, easing = LinearEasing))
                        } else {
                            scale.animateTo(0.92f, tween(70))
                            scale.animateTo(1.15f, tween(100))
                            scale.animateTo(1f, settle)
                        }
                    }
                    TabItem.ACCOUNTS -> {
                        if (isLayeredMs) {
                            physicalProgress.snapTo(0f)
                            physicalProgress.animateTo(1f, tween(980, easing = LinearEasing))
                        } else coroutineScope {
                            listOf(roofY, baseY).forEachIndexed { index, offset ->
                                launch {
                                    delay(index * 250L)
                                    offset.animateTo(-0.75f, tween(120, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)))
                                    offset.animateTo(0f, spring(dampingRatio = 1f, stiffness = Spring.StiffnessMediumLow))
                                }
                            }
                            columnsY.forEachIndexed { column, offset ->
                                launch {
                                    delay(column * 100L)
                                    offset.animateTo(-1f, tween(120, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)))
                                    offset.animateTo(0f, spring(dampingRatio = 1f, stiffness = Spring.StiffnessMediumLow))
                                }
                            }
                        }
                    }
                    TabItem.RECURRING -> {
                        if (isLayeredMs) {
                            physicalProgress.snapTo(0f)
                            physicalProgress.animateTo(1f, tween(840, easing = LinearEasing))
                        } else {
                            val start = rotation.value % 360f
                            rotation.snapTo(start)
                            val target = if (start > 180f) 720f else 360f
                            rotation.animateTo(target, tween(600, easing = CubicBezierEasing(0.48f, 0.19f, 0.05f, 1.03f)))
                            rotation.snapTo(0f)
                        }
                    }
                    TabItem.HISTORY -> {
                        if (isLayeredMs) {
                            // Unified with Total Expenses (`ReceiptPaperEntrance`): drop, roll lower edge up, and settle.
                            physicalProgress.snapTo(0f)
                            physicalProgress.animateTo(1f, tween(920, easing = LinearEasing))
                        } else coroutineScope {
                            val travel = 24f
                            for (row in 0 until 3) {
                                launch {
                                    delay(row * 100L)
                                    val easing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)
                                    historyX[row].animateTo(travel, tween(180, easing = easing))
                                    historyX[row].snapTo(-travel)
                                    historyX[row].animateTo(0f, tween(240, easing = easing))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    val isMsPair = filledIcon.viewportWidth == 960f
    Box(Modifier.size(24.dp).testTag("BottomNavIcon_${tab.name}")) {
        if (isMsPair) {
            val vector = if (selected) filledIcon else outlinedIcon
            val isAnimatedLayer = selected
            val iconInk = LocalContentColor.current
            if (tab == TabItem.RECURRING && isAnimatedLayer && vectorLayerCount(vector) >= 2) {
                val body = remember(vector) { vectorLayer(vector, 0) }
                val arrow = remember(vector) { vectorLayer(vector, 1) }
                Box(Modifier.size(24.dp).semantics { contentDescription = title }) {
                    Icon(
                        body,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp).drawWithCache {
                            onDrawWithContent {
                                drawRecurringScrollOverlay(physicalProgress.value, iconInk)
                            }
                        }
                    )
                    Icon(
                        arrow,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp).graphicsLayer {
                            val t = physicalProgress.value
                            transformOrigin = TransformOrigin(760f / 960f, 760f / 960f)
                            if (t > 0.001f && t < 0.999f) {
                                val spin = MotionTokens.FancyTransitionEasing.transform(navStage(t, 0f, 0.90f))
                                val pop = 1f + 0.08f * sin(PI * navStage(t, 0.65f, 0.33f)).toFloat()
                                rotationZ = -360f * spin
                                scaleX = pop
                                scaleY = pop
                            }
                        }
                    )
                }
            } else if (tab == TabItem.ACCOUNTS && isAnimatedLayer && vectorLayerCount(vector) >= 2) {
                val body = remember(vector) { vectorLayer(vector, 0) }
                val flap = remember(vector) { vectorLayer(vector, 1) }
                Box(
                    Modifier
                        .size(24.dp)
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .semantics { contentDescription = title }
                ) {
                    Spacer(
                        Modifier.matchParentSize().drawWithCache {
                            onDrawBehind {
                                drawWalletCoinsBehindBody(physicalProgress.value, iconInk)
                            }
                        }
                    )
                    Icon(
                        body,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp).graphicsLayer {
                            val t = physicalProgress.value
                            transformOrigin = TransformOrigin(0.5f, 840f / 960f)
                            if (t > 0.001f && t < 0.999f) {
                                val opening = MotionTokens.Standard.transform(navStage(t, 0f, 0.22f))
                                val closing = MotionTokens.FancyTransitionEasing.transform(navStage(t, 0.62f, 0.32f))
                                val open = (opening * (1f - closing)).coerceIn(0f, 1f)
                                val impact = sin(PI * navStage(t, 0.38f, 0.16f)).toFloat() +
                                    sin(PI * navStage(t, 0.54f, 0.18f)).toFloat()
                                scaleY = 1f - 0.15f * open + 0.035f * impact
                                scaleX = 1f + 0.045f * impact
                                translationY = size.height * (48f * open + 18f * impact) / 960f
                            }
                        }
                    )
                    Icon(
                        flap,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp).graphicsLayer {
                            val t = physicalProgress.value
                            transformOrigin = TransformOrigin(840f / 960f, 480f / 960f)
                            if (t > 0.001f && t < 0.999f) {
                                val opening = MotionTokens.Standard.transform(navStage(t, 0f, 0.22f))
                                val closing = MotionTokens.FancyTransitionEasing.transform(navStage(t, 0.62f, 0.32f))
                                val open = (opening * (1f - closing)).coerceIn(0f, 1f)
                                val slide = (opening * (1f - MotionTokens.FancyTransitionEasing.transform(navStage(t, 0.68f, 0.30f)))).coerceIn(0f, 1f)
                                val impact = sin(PI * navStage(t, 0.38f, 0.16f)).toFloat() +
                                    sin(PI * navStage(t, 0.54f, 0.18f)).toFloat()
                                translationX = size.width * (84f * slide) / 960f
                                translationY = size.height * (28f * open + 14f * impact) / 960f
                                rotationZ = -7f * slide
                            }
                        }
                    )
                }
            } else if (tab == TabItem.HISTORY && isAnimatedLayer) {
                Icon(
                    vector,
                    contentDescription = title,
                    modifier = Modifier.size(24.dp).drawWithCache {
                        val paper = Path()
                        val rtl = layoutDirection == LayoutDirection.Rtl
                        onDrawWithContent {
                            drawMsReceiptRollFrame(paper, physicalProgress.value, iconInk, rtl)
                        }
                    }
                )
            } else if (tab == TabItem.HOME && isAnimatedLayer && vectorLayerCount(vector) >= 2) {
                val body = remember(vector) { vectorLayer(vector, 0) }
                val dot = remember(vector) { vectorLayer(vector, 1) }
                Box(Modifier.size(24.dp).semantics { contentDescription = title }) {
                    Icon(
                        body,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp)
                            .graphicsLayer {
                                val t = physicalProgress.value
                                if (t > 0.001f && t < 0.999f) {
                                    val recoil = sin(PI * navStage(t, 0.62f, 0.28f)).toFloat()
                                    translationY = size.height * (28f / 960f) * recoil
                                }
                            }
                            .drawWithCache {
                                onDrawWithContent {
                                    drawTodayPageFlipOverlay(physicalProgress.value, iconInk)
                                }
                            }
                    )
                    Icon(
                        dot,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp).graphicsLayer {
                            val t = physicalProgress.value
                            transformOrigin = TransformOrigin(360f / 960f, 560f / 960f)
                            if (t > 0.001f && t < 0.999f) {
                                if (t < 0.34f) {
                                    val peel = MotionTokens.Standard.transform(navStage(t, 0f, 0.32f))
                                    alpha = (1f - peel).coerceIn(0f, 1f)
                                    translationY = -size.height * (140f / 960f) * peel
                                    scaleY = (1f - 0.65f * peel).coerceAtLeast(0.2f)
                                } else {
                                    val stampDrop = MotionTokens.FancyTransitionEasing.transform(navStage(t, 0.36f, 0.38f))
                                    val recoil = sin(PI * navStage(t, 0.62f, 0.28f)).toFloat()
                                    alpha = navStage(t, 0.34f, 0.14f)
                                    val s = 1.32f - 0.32f * stampDrop - 0.08f * recoil
                                    scaleX = s
                                    scaleY = s
                                    translationY = -size.height * (135f / 960f) * (1f - stampDrop) +
                                        size.height * (28f / 960f) * recoil
                                }
                            }
                        }
                    )
                }
            } else {
                Icon(vector, contentDescription = title, modifier = Modifier.size(24.dp))
            }
        } else Crossfade(
            targetState = if (selected) filledIcon else outlinedIcon,
            animationSpec = tween(if (motion == MotionLevel.FULL) 180 else 0),
            label = "Bottom navigation icon fill",
        ) { vector ->
            if (tab == TabItem.RECURRING) {
                val fixed = remember(vector) { autoModeLayer(vector, arrows = false) }
                val arrows = remember(vector) { autoModeLayer(vector, arrows = true) }
                val arrowPivot = TransformOrigin.Center
                Icon(fixed, contentDescription = title, modifier = Modifier.size(24.dp))
                Icon(arrows, contentDescription = null, modifier = Modifier.size(24.dp).graphicsLayer {
                    transformOrigin = arrowPivot
                    rotationZ = rotation.value
                })
            } else if (tab == TabItem.ACCOUNTS) {
                Box(Modifier.size(24.dp).semantics { contentDescription = title }) {
                    listOf(roofY, baseY).forEachIndexed { index, offset ->
                        Icon(vector, contentDescription = null, modifier = Modifier.size(24.dp)
                            .graphicsLayer { translationY = offset.value * density }
                            .drawWithContent {
                                val top = if (index == 0) 0f else 18f / 24f * size.height
                                val bottom = if (index == 0) 9f / 24f * size.height else size.height
                                clipRect(top = top, bottom = bottom) { this@drawWithContent.drawContent() }
                            })
                    }
                    columnsY.forEachIndexed { column, offset ->
                        Icon(vector, contentDescription = null, modifier = Modifier.size(24.dp)
                            .graphicsLayer { translationY = offset.value * density }
                            .drawWithContent {
                                // Clip before translating so the original roof/base never enter the moving layer.
                                clipRect(left = column * size.width / 3f, right = (column + 1) * size.width / 3f,
                                    top = 9f / 24f * size.height, bottom = 18f / 24f * size.height) {
                                    this@drawWithContent.drawContent()
                                }
                            })
                    }
                }
            } else if (tab == TabItem.HISTORY) {
                Box(Modifier.size(24.dp).semantics { contentDescription = title }) {
                    // Slice the original vector between rows, without redrawing its bullets or lines.
                    historyX.forEachIndexed { row, offset ->
                        Box(Modifier.matchParentSize().drawWithContent {
                            val top = if (row == 0) 0f else (6f + row * 4f) / 24f * size.height
                            val bottom = if (row == 2) size.height else (10f + row * 4f) / 24f * size.height
                            clipRect(top = top, bottom = bottom) { this@drawWithContent.drawContent() }
                        }) {
                            Icon(vector, contentDescription = null,
                                modifier = Modifier.size(24.dp).graphicsLayer {
                                    translationX = offset.value * density
                                })
                        }
                    }
                }
            } else {
                Icon(vector, contentDescription = title,
                    modifier = Modifier.size(24.dp).graphicsLayer {
                        scaleX = scale.value
                        scaleY = scale.value
                    })
            }
        }
    }
}

private fun vectorLayerCount(vector: ImageVector): Int {
    val firstNode = vector.root[0]
    val group = if (vector.root.size == 1 && firstNode is VectorGroup) firstNode else null
    return (group ?: vector.root).size
}

/** Extracts a single semantic layer path from a multi-path Material Symbols vector verbatim. */
private fun vectorLayer(vector: ImageVector, layerIndex: Int): ImageVector {
    val builder = ImageVector.Builder(
        name = "${vector.name}_layer_$layerIndex",
        defaultWidth = vector.defaultWidth, defaultHeight = vector.defaultHeight,
        viewportWidth = vector.viewportWidth, viewportHeight = vector.viewportHeight,
        autoMirror = vector.autoMirror,
    )
    val firstNode = vector.root[0]
    val group = if (vector.root.size == 1 && firstNode is VectorGroup) firstNode else null
    if (group != null) {
        builder.addGroup(
            name = group.name,
            rotate = group.rotation,
            pivotX = group.pivotX,
            pivotY = group.pivotY,
            scaleX = group.scaleX,
            scaleY = group.scaleY,
            translationX = group.translationX,
            translationY = group.translationY,
            clipPathData = group.clipPathData,
        )
    }
    val container = group ?: vector.root
    val path = container[layerIndex] as VectorPath
    builder.addPath(
        pathData = path.pathData, pathFillType = path.pathFillType, name = path.name,
        fill = path.fill, fillAlpha = path.fillAlpha, stroke = path.stroke,
        strokeAlpha = path.strokeAlpha, strokeLineWidth = path.strokeLineWidth,
        strokeLineCap = path.strokeLineCap, strokeLineJoin = path.strokeLineJoin,
        strokeLineMiter = path.strokeLineMiter, trimPathStart = path.trimPathStart,
        trimPathEnd = path.trimPathEnd, trimPathOffset = path.trimPathOffset,
    )
    if (group != null) {
        builder.clearGroup()
    }
    return builder.build()
}

/** AutoMode / Material Symbols event_repeat's final path is its circular arrow; retain original paths verbatim. */
internal fun autoModeLayer(vector: ImageVector, arrows: Boolean): ImageVector {
    val builder = ImageVector.Builder(
        name = "${vector.name}_${if (arrows) "arrows" else "fixed"}",
        defaultWidth = vector.defaultWidth, defaultHeight = vector.defaultHeight,
        viewportWidth = vector.viewportWidth, viewportHeight = vector.viewportHeight,
        autoMirror = vector.autoMirror,
    )
    val firstNode = vector.root[0]
    val group = if (vector.root.size == 1 && firstNode is VectorGroup) firstNode else null
    if (group != null) {
        builder.addGroup(
            name = group.name,
            rotate = group.rotation,
            pivotX = group.pivotX,
            pivotY = group.pivotY,
            scaleX = group.scaleX,
            scaleY = group.scaleY,
            translationX = group.translationX,
            translationY = group.translationY,
            clipPathData = group.clipPathData,
        )
    }
    val container = group ?: vector.root
    for (index in 0 until container.size) {
        if ((index == container.size - 1) != arrows) continue
        val path = container[index] as VectorPath
        builder.addPath(
            pathData = path.pathData, pathFillType = path.pathFillType, name = path.name,
            fill = path.fill, fillAlpha = path.fillAlpha, stroke = path.stroke,
            strokeAlpha = path.strokeAlpha, strokeLineWidth = path.strokeLineWidth,
            strokeLineCap = path.strokeLineCap, strokeLineJoin = path.strokeLineJoin,
            strokeLineMiter = path.strokeLineMiter, trimPathStart = path.trimPathStart,
            trimPathEnd = path.trimPathEnd, trimPathOffset = path.trimPathOffset,
        )
    }
    if (group != null) {
        builder.clearGroup()
    }
    return builder.build()
}
