package com.example.vibefinance.ui.main

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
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
import androidx.compose.ui.unit.dp
import com.example.vibefinance.ui.preferences.LocalExperience
import com.example.vibefinance.ui.preferences.MotionLevel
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
                    TabItem.HOME -> coroutineScope {
                        launch {
                            scale.animateTo(if (isLayeredMs) 0.94f else 0.92f, tween(70))
                            scale.animateTo(if (isLayeredMs) 1.05f else 1.15f, tween(100))
                            scale.animateTo(1f, settle)
                        }
                        if (isLayeredMs) {
                            launch {
                                delay(40L)
                                accentScale.animateTo(0.60f, tween(80))
                                accentScale.animateTo(1.38f, tween(120))
                                accentScale.animateTo(1f, settle)
                            }
                        }
                    }
                    TabItem.ACCOUNTS -> coroutineScope {
                        if (isLayeredMs) {
                            launch {
                                roofY.animateTo(0.75f, tween(110, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)))
                                roofY.animateTo(0f, spring(dampingRatio = 1f, stiffness = Spring.StiffnessMediumLow))
                            }
                            launch {
                                delay(40L)
                                walletFlapX.animateTo(2.4f, tween(140, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)))
                                walletFlapX.animateTo(-0.5f, tween(100))
                                walletFlapX.animateTo(0f, settle)
                            }
                            launch {
                                delay(100L)
                                accentScale.animateTo(0.70f, tween(80))
                                accentScale.animateTo(1.38f, tween(120))
                                accentScale.animateTo(1f, settle)
                            }
                        } else {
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
                        val start = rotation.value % 360f
                        rotation.snapTo(start)
                        val target = if (start > 180f) 720f else 360f
                        rotation.animateTo(target, tween(600, easing = CubicBezierEasing(0.48f, 0.19f, 0.05f, 1.03f)))
                        rotation.snapTo(0f)
                    }
                    TabItem.HISTORY -> coroutineScope {
                        val rowCount = if (isLayeredMs) 2 else 3
                        val travel = if (isLayeredMs) 12f else 24f
                        for (row in 0 until rowCount) {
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
    Box(Modifier.size(24.dp).testTag("BottomNavIcon_${tab.name}")) {
        Crossfade(
            targetState = if (selected) filledIcon else outlinedIcon,
            animationSpec = tween(if (motion == MotionLevel.FULL) 180 else 0),
            label = "Bottom navigation icon fill",
        ) { vector ->
            val isLayeredMs = vector.viewportWidth == 960f
            if (tab == TabItem.RECURRING) {
                val fixed = remember(vector) { autoModeLayer(vector, arrows = false) }
                val arrows = remember(vector) { autoModeLayer(vector, arrows = true) }
                val arrowPivot = if (isLayeredMs) {
                    TransformOrigin(760f / 960f, 760f / 960f)
                } else {
                    TransformOrigin.Center
                }
                Icon(fixed, contentDescription = title, modifier = Modifier.size(24.dp))
                Icon(arrows, contentDescription = null, modifier = Modifier.size(24.dp).graphicsLayer {
                    transformOrigin = arrowPivot
                    rotationZ = rotation.value
                })
            } else if (tab == TabItem.ACCOUNTS && isLayeredMs) {
                val body = remember(vector) { vectorLayer(vector, 0) }
                val flap = remember(vector) { vectorLayer(vector, 1) }
                val hasSnap = remember(vector) { vectorLayerCount(vector) >= 3 }
                val snap = remember(vector, hasSnap) { if (hasSnap) vectorLayer(vector, 2) else null }
                Box(Modifier.size(24.dp).semantics { contentDescription = title }) {
                    Icon(body, contentDescription = null, modifier = Modifier.size(24.dp).graphicsLayer {
                        translationY = roofY.value * density
                    })
                    Icon(flap, contentDescription = null, modifier = Modifier.size(24.dp).graphicsLayer {
                        translationX = walletFlapX.value * density
                        translationY = roofY.value * density * 0.5f
                    })
                    if (snap != null) {
                        Icon(snap, contentDescription = null, modifier = Modifier.size(24.dp).graphicsLayer {
                            translationX = walletFlapX.value * density
                            translationY = roofY.value * density * 0.5f
                            transformOrigin = TransformOrigin(640f / 960f, 480f / 960f)
                            scaleX = accentScale.value
                            scaleY = accentScale.value
                        })
                    }
                }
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
            } else if (tab == TabItem.HISTORY && isLayeredMs) {
                val paper = remember(vector) { vectorLayer(vector, 0) }
                val row1 = remember(vector) { vectorLayer(vector, 1) }
                val row2 = remember(vector) { vectorLayer(vector, 2) }
                Box(Modifier.size(24.dp).semantics { contentDescription = title }) {
                    Icon(paper, contentDescription = null, modifier = Modifier.size(24.dp))
                    listOf(row1 to historyX[0], row2 to historyX[1]).forEach { (rowVec, offset) ->
                        Box(Modifier.matchParentSize().drawWithContent {
                            clipRect(
                                left = 320f / 960f * size.width,
                                right = 740f / 960f * size.width
                            ) { this@drawWithContent.drawContent() }
                        }) {
                            Icon(rowVec, contentDescription = null, modifier = Modifier.size(24.dp).graphicsLayer {
                                translationX = offset.value * density
                            })
                        }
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
            } else if (tab == TabItem.HOME && isLayeredMs) {
                val body = remember(vector) { vectorLayer(vector, 0) }
                val dot = remember(vector) { vectorLayer(vector, 1) }
                Box(Modifier.size(24.dp).semantics { contentDescription = title }) {
                    Icon(body, contentDescription = null, modifier = Modifier.size(24.dp).graphicsLayer {
                        scaleX = scale.value
                        scaleY = scale.value
                    })
                    Icon(dot, contentDescription = null, modifier = Modifier.size(24.dp).graphicsLayer {
                        transformOrigin = TransformOrigin(360f / 960f, 560f / 960f)
                        scaleX = accentScale.value * scale.value
                        scaleY = accentScale.value * scale.value
                    })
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
