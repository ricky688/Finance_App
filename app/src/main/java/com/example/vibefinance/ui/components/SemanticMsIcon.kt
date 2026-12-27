package com.example.vibefinance.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.vibefinance.R
import com.example.vibefinance.theme.VibeMotion
import com.example.vibefinance.ui.preferences.LocalExperience
import com.example.vibefinance.ui.preferences.MotionLevel
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Material Symbols Outlined icons upgraded to multi-path semantic animations. */
enum class SemanticIconKind {
    SAVINGS,
    BANK,
    WALLET,
    CREDIT_CARD,
    TRENDING_UP,
    HISTORY,
    EDIT,
}

@DrawableRes
internal fun SemanticIconKind.msDrawableRes(filled: Boolean = false): Int = when (this) {
    SemanticIconKind.SAVINGS -> R.drawable.ms_savings_outlined
    SemanticIconKind.BANK -> R.drawable.ms_account_balance_outlined
    SemanticIconKind.WALLET -> if (filled) R.drawable.ms_wallet_filled else R.drawable.ms_wallet_outlined
    SemanticIconKind.CREDIT_CARD -> R.drawable.ms_credit_card_outlined
    SemanticIconKind.TRENDING_UP -> R.drawable.ms_trending_up_outlined
    SemanticIconKind.HISTORY -> R.drawable.ms_history_outlined
    SemanticIconKind.EDIT -> R.drawable.ms_edit_outlined
}

private val EaseOutQuart = CubicBezierEasing(0.2f, 0f, 0f, 1f)
private val OvershootSpin = CubicBezierEasing(0.48f, 0.19f, 0.05f, 1.03f)

/** Extracts a single semantic layer path from a multi-path Material Symbols vector verbatim. */
internal fun msVectorLayerCount(vector: ImageVector): Int {
    val first = if (vector.root.size > 0) vector.root[0] else null
    val group = if (vector.root.size == 1 && first is VectorGroup) first else null
    return (group ?: vector.root).size
}

internal fun msVectorLayer(vector: ImageVector, layerIndex: Int): ImageVector {
    val builder = ImageVector.Builder(
        name = "${vector.name}_layer_$layerIndex",
        defaultWidth = vector.defaultWidth,
        defaultHeight = vector.defaultHeight,
        viewportWidth = vector.viewportWidth,
        viewportHeight = vector.viewportHeight,
        autoMirror = vector.autoMirror,
    )
    val first = if (vector.root.size > 0) vector.root[0] else null
    val group = if (vector.root.size == 1 && first is VectorGroup) first else null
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
        pathData = path.pathData,
        pathFillType = path.pathFillType,
        name = path.name,
        fill = path.fill,
        fillAlpha = path.fillAlpha,
        stroke = path.stroke,
        strokeAlpha = path.strokeAlpha,
        strokeLineWidth = path.strokeLineWidth,
        strokeLineCap = path.strokeLineCap,
        strokeLineJoin = path.strokeLineJoin,
        strokeLineMiter = path.strokeLineMiter,
        trimPathStart = path.trimPathStart,
        trimPathEnd = path.trimPathEnd,
        trimPathOffset = path.trimPathOffset,
    )
    if (group != null) builder.clearGroup()
    return builder.build()
}

@Composable
fun SemanticMsIcon(
    kind: SemanticIconKind,
    modifier: Modifier = Modifier.size(18.dp),
    tint: Color = LocalContentColor.current,
    contentDescription: String? = null,
    selected: Boolean = false,
    pressed: Boolean = false,
    trigger: Int = 0,
    playOnEnter: Boolean = false,
    enterDelayMs: Long = 120L,
    entranceKey: String? = null,
) {
    val motion = LocalExperience.current.motion
    val density = LocalDensity.current.density
    val tabEntrance = com.example.vibefinance.ui.common.LocalTabContentEntranceState.current
    val vector = ImageVector.vectorResource(kind.msDrawableRes(filled = selected && kind == SemanticIconKind.WALLET))
    val scope = rememberCoroutineScope()
    var activeJob by remember { mutableStateOf<Job?>(null) }

    val alreadySeenInTab = entranceKey != null && tabEntrance?.revealed?.get(entranceKey) == true
    var entered by androidx.compose.runtime.saveable.rememberSaveable(kind, entranceKey) { mutableStateOf(alreadySeenInTab) }
    val mainP = remember(kind) {
        Animatable(if (playOnEnter && !entered && motion == MotionLevel.FULL && kind == SemanticIconKind.TRENDING_UP) 0f else 1f)
    }
    val restCol = if (kind == SemanticIconKind.BANK) {
        if (playOnEnter && !entered && motion == MotionLevel.FULL) 0.25f else 1f
    } else 0f
    val partA = remember(kind) { Animatable(restCol) }
    val partB = remember(kind) { Animatable(restCol) }
    val partC = remember(kind) { Animatable(restCol) }
    val auxScale = remember(kind) {
        Animatable(if (playOnEnter && !entered && motion == MotionLevel.FULL && kind == SemanticIconKind.TRENDING_UP) 0.55f else 1f)
    }
    val spin = remember(kind) { Animatable(0f) }
    var wasSelected by remember { mutableStateOf(selected) }
    var lastTrigger by remember { mutableIntStateOf(trigger) }

    val pressTilt by animateFloatAsState(
        targetValue = when {
            !pressed || motion != MotionLevel.FULL -> 0f
            kind == SemanticIconKind.EDIT -> -14f
            kind == SemanticIconKind.HISTORY -> -42f
            kind == SemanticIconKind.CREDIT_CARD -> -8f
            else -> 0f
        },
        animationSpec = if (motion == MotionLevel.FULL) VibeMotion.fastSpatial() else tween(80),
        label = "msIconPressTilt",
    )

    suspend fun playChoreography(initialDelay: Long, isEntrance: Boolean = false) {
        val pace = if (isEntrance) 1.6f else 1f
        fun scaled(ms: Int): Int = (ms * pace).toInt()
        fun scaledDelay(ms: Long): Long = (ms * pace).toLong()
        val settle = if (isEntrance) {
            VibeMotion.slowSpatial()
        } else {
            spring<Float>(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow)
        }
        if (initialDelay > 0L) delay(initialDelay)
        when (kind) {
            SemanticIconKind.SAVINGS -> coroutineScope {
                launch {
                    mainP.snapTo(1f)
                    mainP.animateTo(0.86f, tween(scaled(90), easing = EaseOutQuart))
                    mainP.animateTo(1.06f, tween(scaled(110), easing = EaseOutQuart))
                    mainP.animateTo(1f, settle)
                }
                launch {
                    partA.snapTo(-1.8f)
                    partA.animateTo(0.6f, tween(scaled(130), easing = EaseOutQuart))
                    partA.animateTo(0f, settle)
                }
                launch {
                    delay(scaledDelay(120L))
                    auxScale.animateTo(0.22f, tween(scaled(70)))
                    auxScale.animateTo(1f, tween(scaled(110), easing = EaseOutQuart))
                }
            }
            SemanticIconKind.BANK -> coroutineScope {
                // Stage 2 physical storytelling: columns rise sequentially and push the roof up,
                // then the roof drops back under gravity onto the columns.
                listOf(partA, partB, partC).forEachIndexed { idx, anim ->
                    launch {
                        anim.snapTo(0.22f)
                        delay(idx * scaledDelay(50L))
                        anim.animateTo(1.12f, tween(scaled(150), easing = EaseOutQuart))
                        anim.animateTo(1f, settle)
                    }
                }
                launch {
                    delay(scaledDelay(70L))
                    spin.snapTo(0f)
                    spin.animateTo(-2.4f, tween(scaled(150), easing = EaseOutQuart))
                    delay(scaledDelay(45L))
                    spin.animateTo(0.55f, tween(scaled(110), easing = EaseOutQuart))
                    spin.animateTo(0f, settle)
                }
            }
            SemanticIconKind.WALLET -> coroutineScope {
                launch {
                    partA.animateTo(0.75f, tween(scaled(110), easing = EaseOutQuart))
                    partA.animateTo(0f, spring(dampingRatio = 1f, stiffness = Spring.StiffnessMediumLow))
                }
                launch {
                    delay(scaledDelay(40L))
                    partB.animateTo(2.4f, tween(scaled(140), easing = EaseOutQuart))
                    partB.animateTo(-0.5f, tween(scaled(100)))
                    partB.animateTo(0f, settle)
                }
                launch {
                    delay(scaledDelay(100L))
                    auxScale.animateTo(0.7f, tween(scaled(80)))
                    auxScale.animateTo(1.38f, tween(scaled(120)))
                    auxScale.animateTo(1f, settle)
                }
            }
            SemanticIconKind.CREDIT_CARD -> coroutineScope {
                // Stage 2 physical storytelling: contactless NFC tap tilt + expanding wave ripples.
                launch {
                    spin.snapTo(0f)
                    spin.animateTo(-16f, tween(scaled(130), easing = EaseOutQuart))
                    spin.animateTo(3f, tween(scaled(150), easing = EaseOutQuart))
                    spin.animateTo(0f, settle)
                }
                launch {
                    partA.snapTo(-4.5f)
                    partA.animateTo(0.8f, tween(scaled(220), easing = EaseOutQuart))
                    partA.animateTo(0f, settle)
                }
                launch {
                    delay(scaledDelay(85L))
                    partB.snapTo(0.01f)
                    partB.animateTo(1f, tween(scaled(340), easing = LinearEasing))
                    partB.snapTo(0f)
                }
            }
            SemanticIconKind.TRENDING_UP -> coroutineScope {
                mainP.snapTo(0f)
                auxScale.snapTo(0.55f)
                launch { mainP.animateTo(1f, tween(scaled(340), easing = LinearEasing)) }
                launch {
                    delay(scaledDelay(210L))
                    auxScale.animateTo(1.28f, tween(scaled(120), easing = EaseOutQuart))
                    auxScale.animateTo(1f, settle)
                }
            }
            SemanticIconKind.HISTORY -> coroutineScope {
                launch {
                    spin.snapTo(0f)
                    spin.animateTo(-360f, tween(if (isEntrance) 640 else 540, easing = OvershootSpin))
                    spin.snapTo(0f)
                }
                launch {
                    partA.snapTo(0f)
                    partA.animateTo(-52f, tween(scaled(160), easing = EaseOutQuart))
                    partA.animateTo(0f, settle)
                }
            }
            SemanticIconKind.EDIT -> coroutineScope {
                // Stage 2 physical storytelling: pencil dips onto paper and writes two crisp strokes
                // with a live ink trail before lifting smoothly back to rest.
                launch {
                    spin.snapTo(0f)
                    spin.animateTo(-18f, tween(scaled(80), easing = EaseOutQuart))
                    spin.animateTo(-8f, tween(scaled(95), easing = EaseOutQuart))
                    spin.animateTo(-16f, tween(scaled(95), easing = EaseOutQuart))
                    spin.animateTo(0f, settle)
                }
                launch {
                    partA.snapTo(0f)
                    partA.animateTo(2.4f, tween(scaled(115), easing = EaseOutQuart))
                    partA.animateTo(0.9f, tween(scaled(75), easing = EaseOutQuart))
                    partA.animateTo(3.0f, tween(scaled(105), easing = EaseOutQuart))
                    partA.animateTo(0f, settle)
                }
                launch {
                    partB.snapTo(0f)
                    partB.animateTo(1f, tween(scaled(240), easing = EaseOutQuart))
                    delay(scaledDelay(70L))
                    partB.animateTo(0f, tween(scaled(140), easing = EaseOutQuart))
                }
            }
        }
    }

    LaunchedEffect(motion) {
        if (motion != MotionLevel.FULL) {
            activeJob?.cancel()
            activeJob = null
            mainP.snapTo(1f)
            val restCol = if (kind == SemanticIconKind.BANK) 1f else 0f
            partA.snapTo(restCol); partB.snapTo(restCol); partC.snapTo(restCol)
            auxScale.snapTo(1f); spin.snapTo(0f)
        }
    }
    com.example.vibefinance.ui.common.EntranceEffect(kind, selected, trigger, motion, playOnEnter, entranceKey, tabEntrance) {
        val enteringSelect = selected && !wasSelected
        val triggered = trigger != lastTrigger
        val seenInTab = entranceKey != null && tabEntrance?.revealed?.get(entranceKey) == true
        val firstEnter = playOnEnter && !entered && !seenInTab
        wasSelected = selected
        lastTrigger = trigger
        if (playOnEnter) {
            entered = true
            if (entranceKey != null) tabEntrance?.revealed?.set(entranceKey, true)
        }
        if (motion == MotionLevel.FULL && (enteringSelect || triggered || firstEnter)) {
            activeJob?.cancel()
            val isEntrance = firstEnter && !enteringSelect && !triggered
            activeJob = scope.launch {
                playChoreography(
                    initialDelay = if (firstEnter) enterDelayMs else 0L,
                    isEntrance = isEntrance,
                )
            }
        }
    }

    val semanticsMod = if (contentDescription != null) {
        modifier.semantics { this.contentDescription = contentDescription }
    } else modifier
    val layerCount = remember(vector) { msVectorLayerCount(vector) }

    Box(semanticsMod) {
        when (kind) {
            SemanticIconKind.SAVINGS -> if (layerCount >= 3) {
                val body = remember(vector) { msVectorLayer(vector, 0) }
                val slot = remember(vector) { msVectorLayer(vector, 1) }
                val eye = remember(vector) { msVectorLayer(vector, 2) }
                Icon(body, null, Modifier.fillMaxSize().graphicsLayer {
                    transformOrigin = TransformOrigin(0.5f, 0.85f)
                    scaleY = mainP.value
                    scaleX = 1f + (1f - mainP.value) * 0.45f
                }, tint = tint)
                Icon(slot, null, Modifier.fillMaxSize().graphicsLayer {
                    translationY = partA.value * density
                }, tint = tint)
                Icon(eye, null, Modifier.fillMaxSize().graphicsLayer {
                    transformOrigin = TransformOrigin(640f / 960f, 400f / 960f)
                    scaleY = auxScale.value
                }, tint = tint)
            }
            SemanticIconKind.BANK -> if (layerCount >= 5) {
                val base = remember(vector) { msVectorLayer(vector, 0) }
                val col1 = remember(vector) { msVectorLayer(vector, 1) }
                val col2 = remember(vector) { msVectorLayer(vector, 2) }
                val col3 = remember(vector) { msVectorLayer(vector, 3) }
                val roof = remember(vector) { msVectorLayer(vector, 4) }
                Icon(base, null, Modifier.fillMaxSize(), tint = tint)
                listOf(col1 to partA, col2 to partB, col3 to partC).forEach { (col, anim) ->
                    Icon(col, null, Modifier.fillMaxSize().graphicsLayer {
                        transformOrigin = TransformOrigin(0.5f, 680f / 960f)
                        scaleY = anim.value.coerceAtLeast(0.01f)
                    }, tint = tint)
                }
                Icon(roof, null, Modifier.fillMaxSize().graphicsLayer {
                    translationY = spin.value * density
                }, tint = tint)
            }
            SemanticIconKind.WALLET -> if (layerCount >= 2) {
                val body = remember(vector) { msVectorLayer(vector, 0) }
                val flap = remember(vector) { msVectorLayer(vector, 1) }
                val snap = remember(vector, layerCount) { if (layerCount >= 3) msVectorLayer(vector, 2) else null }
                Icon(body, null, Modifier.fillMaxSize().graphicsLayer {
                    translationY = partA.value * density
                }, tint = tint)
                Icon(flap, null, Modifier.fillMaxSize().graphicsLayer {
                    translationX = partB.value * density
                    translationY = partA.value * density * 0.5f
                }, tint = tint)
                if (snap != null) {
                    Icon(snap, null, Modifier.fillMaxSize().graphicsLayer {
                        translationX = partB.value * density
                        translationY = partA.value * density * 0.5f
                        transformOrigin = TransformOrigin(640f / 960f, 480f / 960f)
                        scaleX = auxScale.value
                        scaleY = auxScale.value
                    }, tint = tint)
                }
            }
            SemanticIconKind.CREDIT_CARD -> if (layerCount >= 2) {
                val frame = remember(vector) { msVectorLayer(vector, 0) }
                val stripe = remember(vector) { msVectorLayer(vector, 1) }
                Box(Modifier.fillMaxSize().drawWithContent {
                    drawContent()
                    val wave = partB.value
                    if (wave > 0.01f && wave < 0.99f) {
                        val origin = Offset(size.width * 0.84f, size.height * 0.18f)
                        listOf(0f, 0.28f).forEach { offset ->
                            val local = ((wave - offset) / 0.72f).coerceIn(0f, 1f)
                            if (local > 0.01f && local < 0.99f) {
                                val r = size.minDimension * (0.14f + 0.28f * local)
                                drawArc(
                                    color = tint.copy(alpha = (1f - local) * 0.85f),
                                    startAngle = -75f,
                                    sweepAngle = 70f,
                                    useCenter = false,
                                    topLeft = Offset(origin.x - r, origin.y - r),
                                    size = Size(r * 2f, r * 2f),
                                    style = Stroke(width = size.minDimension * 0.075f, cap = StrokeCap.Round)
                                )
                            }
                        }
                    }
                }) {
                    Box(Modifier.fillMaxSize().graphicsLayer { rotationZ = spin.value + pressTilt }) {
                        Icon(frame, null, Modifier.fillMaxSize(), tint = tint)
                        Box(Modifier.fillMaxSize().drawWithContent {
                            clipRect(left = 80f / 960f * size.width, right = 880f / 960f * size.width) {
                                this@drawWithContent.drawContent()
                            }
                        }) {
                            Icon(stripe, null, Modifier.fillMaxSize().graphicsLayer {
                                translationX = partA.value * density
                            }, tint = tint)
                        }
                    }
                }
            }
            SemanticIconKind.TRENDING_UP -> if (layerCount >= 2) {
                val line = remember(vector) { msVectorLayer(vector, 0) }
                val head = remember(vector) { msVectorLayer(vector, 1) }
                Box(Modifier.fillMaxSize().drawWithContent {
                    clipRect(right = size.width * mainP.value.coerceIn(0f, 1f)) {
                        this@drawWithContent.drawContent()
                    }
                }) {
                    Icon(line, null, Modifier.fillMaxSize(), tint = tint)
                }
                Icon(head, null, Modifier.fillMaxSize().graphicsLayer {
                    transformOrigin = TransformOrigin(800f / 960f, 320f / 960f)
                    scaleX = auxScale.value
                    scaleY = auxScale.value
                }, tint = tint)
            }
            SemanticIconKind.HISTORY -> if (layerCount >= 2) {
                val ring = remember(vector) { msVectorLayer(vector, 0) }
                val hands = remember(vector) { msVectorLayer(vector, 1) }
                Box(Modifier.fillMaxSize().graphicsLayer { rotationZ = pressTilt }) {
                    Icon(ring, null, Modifier.fillMaxSize().graphicsLayer {
                        rotationZ = spin.value
                    }, tint = tint)
                    Icon(hands, null, Modifier.fillMaxSize().graphicsLayer {
                        rotationZ = partA.value
                    }, tint = tint)
                }
            }
            SemanticIconKind.EDIT -> {
                Box(Modifier.fillMaxSize().drawWithContent {
                    val ink = partB.value.coerceIn(0f, 1f)
                    if (ink > 0.02f) {
                        val y = size.height * 0.88f
                        val startX = size.width * 0.14f
                        val endX = startX + size.width * 0.56f * ink
                        drawLine(
                            color = tint.copy(alpha = ink * 0.85f),
                            start = Offset(startX, y),
                            end = Offset(endX, y),
                            strokeWidth = size.minDimension * 0.085f,
                            cap = StrokeCap.Round
                        )
                    }
                    drawContent()
                }) {
                    Icon(vector, null, Modifier.fillMaxSize().graphicsLayer {
                        transformOrigin = TransformOrigin(140f / 960f, 820f / 960f)
                        rotationZ = spin.value + pressTilt
                        translationX = partA.value * density
                    }, tint = tint)
                }
            }
        }
    }
}
