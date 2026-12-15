@file:OptIn(
    androidx.compose.animation.ExperimentalSharedTransitionApi::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class
)

package com.example.vibefinance.ui.components

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.vibefinance.R
import com.example.vibefinance.service.ExtractedKeywordRole
import com.example.vibefinance.service.ExtractedKeywordStep
import com.example.vibefinance.service.FillerTokenChunk
import com.example.vibefinance.service.KeywordSourceZone
import com.example.vibefinance.service.NotificationExtractionPlan
import com.example.vibefinance.service.NotificationKeywordMatcher
import com.example.vibefinance.service.NotificationOverlayEvent
import com.example.vibefinance.theme.MotionTokens
import com.example.vibefinance.theme.VibeMotion
import com.example.vibefinance.ui.preferences.PrivacyText as Text
import com.example.vibefinance.ui.settings.rememberAppIconBitmap
import com.example.vibefinance.util.VibeHaptics
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

private const val BANNER_AUTO_DISMISS_MS = 5000L

/**
 * Applies a subtle RenderEffect blur to the underlying background when the Focus Extraction
 * theater is visible on Android 12+ (falls back gracefully to no-op on older versions).
 */
fun Modifier.notificationTheaterBackdropBlur(active: Boolean): Modifier {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return this
    return this.graphicsLayer {
        renderEffect = if (active && !VibeMotion.reduced) {
            RenderEffect.createBlurEffect(18f, 18f, Shader.TileMode.CLAMP).asComposeRenderEffect()
        } else null
    }
}

private enum class OverlayPresentationMode {
    NONE,
    BANNER,
    FOCUSED
}

private enum class ExtractionPhase {
    FOCUSING,
    HIGHLIGHTING,
    FLYING,
    TRASHING,
    COMPLETED
}

private data class FlyingFillerVisual(
    val chunk: FillerTokenChunk,
    val startCenter: Offset,
    val index: Int
)

/**
 * Top-level overlay host placed inside MainScreen above navigation and sheets.
 * Displays the Morphe-style heads-up pill when notifications arrive and expands via container
 * transform into [NotificationFocusExtractionTheater] on tap or explicit replay.
 */
@Composable
fun NotificationExtractionOverlayHost(
    queuedEvents: List<NotificationOverlayEvent>,
    focusedEvent: NotificationOverlayEvent?,
    onDismissBanner: (NotificationOverlayEvent) -> Unit,
    onTapBanner: (NotificationOverlayEvent) -> Unit,
    onDismissTheater: (NotificationOverlayEvent) -> Unit,
    onChooseAccountForPending: (NotificationOverlayEvent) -> Unit,
    onViewTransactionDetail: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeBanner = if (focusedEvent == null) queuedEvents.firstOrNull() else null
    val mode = when {
        focusedEvent != null -> OverlayPresentationMode.FOCUSED
        activeBanner != null -> OverlayPresentationMode.BANNER
        else -> OverlayPresentationMode.NONE
    }

    val currentEvent = focusedEvent ?: activeBanner

    Box(modifier = modifier.fillMaxSize()) {
        SharedTransitionLayout {
            AnimatedContent(
                targetState = Pair(mode, currentEvent),
                transitionSpec = {
                    val isMorphingBetweenBannerAndFocus =
                        (initialState.first == OverlayPresentationMode.BANNER && targetState.first == OverlayPresentationMode.FOCUSED) ||
                            (initialState.first == OverlayPresentationMode.FOCUSED && targetState.first == OverlayPresentationMode.BANNER)
                    if (isMorphingBetweenBannerAndFocus) {
                        fadeIn(VibeMotion.defaultEffects()) togetherWith fadeOut(VibeMotion.fastEffects())
                    } else if (targetState.first == OverlayPresentationMode.BANNER) {
                        (slideInVertically(VibeMotion.defaultSpatial()) { -it } + fadeIn(VibeMotion.fastEffects())) togetherWith
                            (slideOutVertically(VibeMotion.fastSpatial()) { -it } + fadeOut(VibeMotion.fastEffects()))
                    } else if (targetState.first == OverlayPresentationMode.FOCUSED) {
                        (scaleIn(initialScale = 0.90f, animationSpec = VibeMotion.defaultSpatial()) + fadeIn(VibeMotion.defaultEffects())) togetherWith
                            fadeOut(VibeMotion.fastEffects())
                    } else {
                        fadeIn(VibeMotion.fastEffects()) togetherWith
                            (slideOutVertically(VibeMotion.fastSpatial()) { -it / 2 } + fadeOut(VibeMotion.fastEffects()))
                    }
                },
                label = "NotificationOverlayHostTransition"
            ) { (targetMode, event) ->
                when (targetMode) {
                    OverlayPresentationMode.NONE -> Unit
                    OverlayPresentationMode.BANNER -> {
                        if (event != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(WindowInsets.safeDrawing.asPaddingValues())
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                MorpheStyleNotificationBanner(
                                    event = event,
                                    queuedCount = queuedEvents.size,
                                    onTap = { onTapBanner(event) },
                                    onDismiss = { onDismissBanner(event) },
                                    modifier = Modifier.sharedBounds(
                                        sharedContentState = rememberSharedContentState(key = "notif_card_${event.id}"),
                                        animatedVisibilityScope = this@AnimatedContent,
                                        boundsTransform = { _, _ -> VibeMotion.slowSpatial() }
                                    )
                                )
                            }
                        }
                    }
                    OverlayPresentationMode.FOCUSED -> {
                        if (event != null) {
                            NotificationFocusExtractionTheater(
                                event = event,
                                cardModifier = Modifier.sharedBounds(
                                    sharedContentState = rememberSharedContentState(key = "notif_card_${event.id}"),
                                    animatedVisibilityScope = this@AnimatedContent,
                                    boundsTransform = { _, _ -> VibeMotion.slowSpatial() }
                                ),
                                onDismiss = { onDismissTheater(event) },
                                onChooseAccount = if (event.isPending) {
                                    { onChooseAccountForPending(event) }
                                } else null,
                                onViewTransaction = event.transactionId?.let { txId ->
                                    { onViewTransactionDetail(txId) }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Full-screen Compose Dialog wrapper so TransactionDetailDialog (which itself sits in a Dialog window)
 * can replay [NotificationFocusExtractionTheater] above the detail window cleanly.
 */
@Composable
fun NotificationExtractionDialog(
    event: NotificationOverlayEvent,
    onDismiss: () -> Unit,
    onEditTransaction: (() -> Unit)? = null
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        NotificationFocusExtractionTheater(
            event = event,
            onDismiss = onDismiss,
            onChooseAccount = null,
            onViewTransaction = onEditTransaction
        )
    }
}

/**
 * Morphe Manager–style top floating heads-up M3 Expressive overlay banner.
 * Supports tap to launch focus + extraction theater OR horizontal/upward swipe to dismiss.
 */
@Composable
fun MorpheStyleNotificationBanner(
    event: NotificationOverlayEvent,
    queuedCount: Int,
    onTap: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val appIcon = rememberAppIconBitmap(context, event.packageName)

    val offsetX = remember(event.id) { Animatable(0f) }
    val offsetY = remember(event.id) { Animatable(0f) }
    var isDragging by remember(event.id) { mutableStateOf(false) }
    var remainingMs by remember(event.id) { mutableStateOf(BANNER_AUTO_DISMISS_MS) }
    var dismissed by remember(event.id) { mutableStateOf(false) }

    // 5-second auto-dismiss countdown paused while dragging (ticker avoids blocking Compose waitForIdle)
    LaunchedEffect(event.id, isDragging, dismissed) {
        if (dismissed || isDragging) return@LaunchedEffect
        val stepMs = 40L
        while (remainingMs > 0L && !isDragging && !dismissed) {
            delay(stepMs)
            remainingMs = (remainingMs - stepMs).coerceAtLeast(0L)
        }
        if (!isDragging && !dismissed && remainingMs <= 0L) {
            dismissed = true
            onDismiss()
        }
    }
    val timerFraction = (remainingMs.toFloat() / BANNER_AUTO_DISMISS_MS.toFloat()).coerceIn(0f, 1f)

    val dragDistance = maxOf(abs(offsetX.value) / 280f, abs(offsetY.value.coerceAtMost(0f)) / 140f)
        .coerceIn(0f, 1f)

    Surface(
        modifier = modifier
            .widthIn(max = 520.dp)
            .fillMaxWidth()
            .testTag("MorpheNotificationBanner")
            .graphicsLayer {
                translationX = offsetX.value
                translationY = offsetY.value
                rotationZ = (offsetX.value / 35f).coerceIn(-6f, 6f)
                val s = 1f - dragDistance * 0.05f
                scaleX = s
                scaleY = s
                alpha = (1f - dragDistance * 0.45f).coerceIn(0.35f, 1f)
            }
            .pointerInput(event.id) {
                val velocityTracker = VelocityTracker()
                detectDragGestures(
                    onDragStart = { isDragging = true },
                    onDragCancel = {
                        isDragging = false
                        scope.launch {
                            offsetX.animateTo(0f, VibeMotion.defaultSpatial())
                            offsetY.animateTo(0f, VibeMotion.defaultSpatial())
                        }
                    },
                    onDragEnd = {
                        isDragging = false
                        val vx = velocityTracker.calculateVelocity().x
                        val vy = velocityTracker.calculateVelocity().y
                        val thresholdX = with(density) { 104.dp.toPx() }
                        val thresholdY = with(density) { 48.dp.toPx() }
                        val dismissHoriz = abs(offsetX.value) > thresholdX || abs(vx) > 950f
                        val dismissUp = offsetY.value < -thresholdY || vy < -850f
                        if (dismissHoriz || dismissUp) {
                            dismissed = true
                            VibeHaptics.lightTick(view)
                            scope.launch {
                                if (dismissUp && !dismissHoriz) {
                                    offsetY.animateTo(-260f, VibeMotion.fastSpatial())
                                } else {
                                    val dir = if (offsetX.value >= 0f) 1f else -1f
                                    offsetX.animateTo(dir * 900f, VibeMotion.fastSpatial())
                                }
                                onDismiss()
                            }
                        } else {
                            scope.launch { offsetX.animateTo(0f, VibeMotion.defaultSpatial()) }
                            scope.launch { offsetY.animateTo(0f, VibeMotion.defaultSpatial()) }
                        }
                    }
                ) { change, dragAmount ->
                    change.consume()
                    velocityTracker.addPosition(change.uptimeMillis, change.position)
                    scope.launch {
                        offsetX.snapTo(offsetX.value + dragAmount.x)
                        // Allow free upward pull and gently damped slight downward rubber-band
                        val nextY = offsetY.value + dragAmount.y
                        val clampedY = if (nextY > 0f) nextY * 0.28f else nextY
                        offsetY.snapTo(clampedY)
                    }
                }
            }
            .clip(RoundedCornerShape(26.dp))
            .clickable {
                if (!dismissed) {
                    dismissed = true
                    VibeHaptics.selection(view)
                    onTap()
                }
            },
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 8.dp,
        shadowElevation = 10.dp,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                colors = listOf(
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.32f),
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                )
            )
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Subtle top swipe affordance pill
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(34.dp)
                        .height(3.5.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f))
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 12.dp, top = 6.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Tonal source icon container
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (event.isPending) MaterialTheme.colorScheme.tertiaryContainer
                    else MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (appIcon != null) {
                            Image(
                                bitmap = appIcon,
                                contentDescription = event.appLabel,
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.NotificationsActive,
                                contentDescription = null,
                                tint = if (event.isPending) MaterialTheme.colorScheme.onTertiaryContainer
                                else MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = event.appLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (event.isPending) MaterialTheme.colorScheme.tertiaryContainer
                            else MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = stringResource(
                                    if (event.isPending) R.string.notif_overlay_status_pending
                                    else R.string.notif_overlay_status_logged
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (event.isPending) MaterialTheme.colorScheme.onTertiaryContainer
                                else MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        if (queuedCount > 1) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = "+${queuedCount - 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = event.merchant.ifBlank { event.rawTitle.ifBlank { event.appLabel } },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (event.amount > 0.0) {
                            Text(
                                text = String.format(Locale.US, "HK$%.2f", event.amount),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (event.transactionType.equals("INCOME", ignoreCase = true)) {
                                    Color(0xFF1B8A5A)
                                } else MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Text(
                        text = stringResource(R.string.notif_overlay_banner_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = {
                        if (!dismissed) {
                            dismissed = true
                            VibeHaptics.lightTick(view)
                            onDismiss()
                        }
                    },
                    modifier = Modifier
                        .size(30.dp)
                        .testTag("MorpheBannerCloseBtn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.btn_close),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Sleek edge-to-edge countdown bar at the bottom of the pill
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 6.dp)
                    .height(2.5.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(timerFraction)
                        .height(2.5.dp)
                        .clip(CircleShape)
                        .background(
                            if (event.isPending) MaterialTheme.colorScheme.tertiary
                            else MaterialTheme.colorScheme.primary
                        )
                )
            }
        }
    }
}

/**
 * Centered Hero extraction theater:
 * 1. Focuses the raw notification card in the center over a dimmed backdrop.
 * 2. Scans and highlights each extracted keyword word-by-word, flying it smoothly down into
 *    a labeled result chip showing both the extracted text and VibeFinance meaning.
 * 3. Sweeps remaining non-keyword filler words in smooth curved arcs into a bouncing rubbish bin.
 * 4. Stops cleanly with a "Successfully Interpreted" badge and context actions.
 */
@Composable
fun NotificationFocusExtractionTheater(
    event: NotificationOverlayEvent,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    cardModifier: Modifier = Modifier,
    onChooseAccount: (() -> Unit)? = null,
    onViewTransaction: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val view = LocalView.current
    val appIcon = rememberAppIconBitmap(context, event.packageName)
    val plan = remember(event.id, event.rawTitle, event.rawText, event.amount, event.merchant, event.cardLast4) {
        NotificationKeywordMatcher.buildPlan(event)
    }

    var replayNonce by remember(event.id) { mutableIntStateOf(0) }
    var phase by remember(event.id, replayNonce) { mutableStateOf(ExtractionPhase.FOCUSING) }
    var activeStepIdx by remember(event.id, replayNonce) { mutableIntStateOf(-1) }
    var activeWordIdx by remember(event.id, replayNonce) { mutableIntStateOf(-1) }
    var settledSteps by remember(event.id, replayNonce) { mutableStateOf(emptySet<Int>()) }

    // Flying keyword visual state
    val flyProgress = remember(event.id, replayNonce) { Animatable(0f) }
    var flyStartCenter by remember(event.id, replayNonce) { mutableStateOf<Offset?>(null) }
    var flyEndCenter by remember(event.id, replayNonce) { mutableStateOf<Offset?>(null) }
    var flyingStep by remember(event.id, replayNonce) { mutableStateOf<ExtractedKeywordStep?>(null) }

    // Trash cleanup visual state
    var fillersCleared by remember(event.id, replayNonce) { mutableStateOf(false) }
    var activeFillers by remember(event.id, replayNonce) { mutableStateOf<List<FlyingFillerVisual>>(emptyList()) }
    val trashProgress = remember(event.id, replayNonce) { Animatable(0f) }
    val binScale = remember(event.id, replayNonce) { Animatable(0f) }
    var binVisible by remember(event.id, replayNonce) { mutableStateOf(false) }

    // Measurement coordinates inside the theater root Box
    var rootCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var headerAppCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var headerAppLayout by remember { mutableStateOf<TextLayoutResult?>(null) }
    var bodyCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var bodyLayout by remember { mutableStateOf<TextLayoutResult?>(null) }
    var binCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var trayFallbackCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val slotCoordsMap = remember { mutableStateMapOf<Int, LayoutCoordinates>() }

    fun toRootCenter(coords: LayoutCoordinates?, localRect: Rect?): Offset? {
        val root = rootCoords ?: return null
        if (coords == null || !coords.isAttached || !root.isAttached) return null
        val localOffset = localRect?.center ?: Offset(coords.size.width / 2f, coords.size.height / 2f)
        return runCatching { root.localPositionOf(coords, localOffset) }.getOrNull()
    }

    // Main deterministic extraction & trash-bin choreography coroutine
    LaunchedEffect(event.id, replayNonce) {
        phase = ExtractionPhase.FOCUSING
        activeStepIdx = -1
        activeWordIdx = -1
        settledSteps = emptySet()
        fillersCleared = false
        activeFillers = emptyList()
        binVisible = false
        flyProgress.snapTo(0f)
        trashProgress.snapTo(0f)
        binScale.snapTo(0f)

        val reduced = VibeMotion.reduced
        delay(if (reduced) 90L else 220L)

        // Sequential per-keyword word-by-word highlight + move down into labeled chip
        for (idx in plan.steps.indices) {
            val step = plan.steps[idx]
            activeStepIdx = idx
            phase = ExtractionPhase.HIGHLIGHTING

            val wordCount = step.subWordRanges.size.coerceAtLeast(1)
            for (w in 0 until wordCount) {
                activeWordIdx = w
                if (w == 0) VibeHaptics.lightTick(view)
                delay(if (reduced) 55L else 85L)
            }
            if (!reduced) delay(110L)

            // Measure exact origin in raw card -> destination in labeled chip slot BEFORE hiding source span
            val srcLayout = if (step.sourceZone == KeywordSourceZone.APP_HEADER) headerAppLayout else bodyLayout
            val srcCoords = if (step.sourceZone == KeywordSourceZone.APP_HEADER) headerAppCoords else bodyCoords
            val srcRect = srcLayout?.let { measureSpanRect(it, step.range) }
            val computedStart = toRootCenter(srcCoords, srcRect)
            val computedEnd = toRootCenter(slotCoordsMap[idx], null) ?: toRootCenter(trayFallbackCoords, null)

            if (!reduced && computedStart != null && computedEnd != null) {
                flyingStep = step
                flyStartCenter = computedStart
                flyEndCenter = computedEnd
                phase = ExtractionPhase.FLYING
                flyProgress.snapTo(0f)
                flyProgress.animateTo(1f, animationSpec = VibeMotion.defaultSpatial())
                flyingStep = null
            }

            settledSteps = settledSteps + idx
            VibeHaptics.selection(view)
            delay(if (reduced) 45L else 70L)
        }

        // Phase 3: Sweep useless leftover filler words into the dedicated rubbish bin dock!
        if (plan.fillerChunks.isNotEmpty()) {
            phase = ExtractionPhase.TRASHING
            if (reduced) {
                fillersCleared = true
                delay(120L)
            } else {
                binVisible = true
                binScale.animateTo(1f, VibeMotion.fastSpatial())

                // Wait cleanly for dedicated bin dock and layout pass to settle
                delay(90L)
                val layout = bodyLayout
                val bCoords = bodyCoords
                val root = rootCoords
                val binCenter = toRootCenter(binCoords, null)

                if (layout != null && bCoords != null && root != null && binCenter != null) {
                    val visuals = plan.fillerChunks.mapIndexedNotNull { i, chunk ->
                        val rect = measureSpanRect(layout, chunk.range) ?: return@mapIndexedNotNull null
                        val center = toRootCenter(bCoords, rect) ?: return@mapIndexedNotNull null
                        FlyingFillerVisual(chunk = chunk, startCenter = center, index = i)
                    }
                    if (visuals.isNotEmpty()) {
                        fillersCleared = true
                        activeFillers = visuals
                        trashProgress.snapTo(0f)
                        val duration = (560 + (visuals.size.coerceAtMost(14) * 35)).coerceIn(640, 1100)
                        trashProgress.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = duration, easing = MotionTokens.Standard)
                        )
                        // Bin swallow bounce when last filler drops in
                        VibeHaptics.impactMedium(view)
                        binScale.animateTo(1.18f, VibeMotion.fastSpatial())
                        binScale.animateTo(1.0f, VibeMotion.defaultSpatial())
                        delay(150L)
                        activeFillers = emptyList()
                    } else {
                        fillersCleared = true
                    }
                } else {
                    fillersCleared = true
                    delay(180L)
                }

                binScale.animateTo(0f, VibeMotion.fastEffects())
                binVisible = false
            }
        }

        activeStepIdx = -1
        activeWordIdx = -1
        phase = ExtractionPhase.COMPLETED
        VibeHaptics.successConfirm(view)
    }

    val scrimAlpha by animateFloatAsState(
        targetValue = 0.56f,
        animationSpec = VibeMotion.slowEffects(),
        label = "TheaterScrimAlpha"
    )

    // Root box stays completely unpadded so rootCoords (0,0) matches Alignment.TopStart offsets
    // for all flying keyword and trash-bin overlay fragments down to the exact pixel.
    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("NotificationFocusTheater")
            .onGloballyPositioned { rootCoords = it }
            .background(Color.Black.copy(alpha = scrimAlpha))
            .pointerInput(event.id) {
                detectTapGestures {
                    if (phase == ExtractionPhase.COMPLETED) onDismiss()
                }
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(WindowInsets.safeDrawing.asPaddingValues())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            val scrollState = rememberScrollState()
            Surface(
                modifier = cardModifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .heightIn(max = 680.dp)
                    .pointerInput(Unit) {
                        detectTapGestures { /* consume card surface taps without merging descendant semantics */ }
                    },
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 10.dp,
                shadowElevation = 14.dp,
                border = BorderStroke(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                        )
                    )
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(scrollState)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Header status strip: Focusing -> Scanning -> Cleaning -> Interpreted!
                    TheaterHeaderStatusRow(
                        phase = phase,
                        onReplay = {
                            VibeHaptics.lightTick(view)
                            replayNonce++
                        },
                        onClose = {
                            VibeHaptics.lightTick(view)
                            onDismiss()
                        }
                    )

                    // Hero Raw Notification Card
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Notification App Header
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (appIcon != null) {
                                            Image(
                                                bitmap = appIcon,
                                                contentDescription = event.appLabel,
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Outlined.NotificationsActive,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }

                                val headerStepIdx = plan.steps.indexOfFirst { it.sourceZone == KeywordSourceZone.APP_HEADER }
                                val headerMoved = headerStepIdx >= 0 && (
                                    headerStepIdx in settledSteps ||
                                        (activeStepIdx == headerStepIdx && phase == ExtractionPhase.FLYING)
                                    )
                                val headerAnnotated = remember(
                                    plan.appHeaderText,
                                    headerStepIdx,
                                    activeStepIdx,
                                    activeWordIdx,
                                    headerMoved
                                ) {
                                    buildHeaderAnnotatedString(
                                        text = plan.appHeaderText,
                                        headerStep = plan.steps.getOrNull(headerStepIdx),
                                        isActive = headerStepIdx >= 0 && activeStepIdx == headerStepIdx && phase == ExtractionPhase.HIGHLIGHTING,
                                        activeWordIdx = activeWordIdx,
                                        isMoved = headerMoved,
                                        highlightBg = Color(0xFFD0E4FF),
                                        highlightFg = Color(0xFF001D36),
                                        settledFg = Color(0xFF0A3820).copy(alpha = 0.45f)
                                    )
                                }
                                Text(
                                    text = headerAnnotated,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    onTextLayout = { headerAppLayout = it },
                                    modifier = Modifier
                                        .weight(1f)
                                        .onGloballyPositioned { headerAppCoords = it }
                                )

                                // Compact check badge inside header once body finishes clearing (no duplicate text)
                                AnimatedVisibility(
                                    visible = phase == ExtractionPhase.COMPLETED,
                                    enter = fadeIn(VibeMotion.defaultEffects()) + scaleIn(VibeMotion.fastSpatial()),
                                    exit = fadeOut(VibeMotion.fastEffects())
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = stringResource(R.string.notif_overlay_phase_completed),
                                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Collapse cleared empty body space once COMPLETED so layout stays compact & balanced
                            AnimatedVisibility(
                                visible = phase != ExtractionPhase.COMPLETED,
                                enter = expandVertically(VibeMotion.defaultSpatial()) + fadeIn(VibeMotion.defaultEffects()),
                                exit = shrinkVertically(VibeMotion.defaultSpatial()) + fadeOut(VibeMotion.fastEffects())
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    // Raw Title + Body annotated: highlighted word-by-word, hidden as soon as
                                    // moved out to chips or swept to rubbish bin (true MOVE semantics, no copy!)
                                    val highlightBg = MaterialTheme.colorScheme.primaryContainer
                                    val highlightFg = MaterialTheme.colorScheme.onPrimaryContainer
                                    val trashedInk = Color.Transparent
                                    val primaryInk = MaterialTheme.colorScheme.onSurface

                                    val annotatedBody = remember(
                                        plan,
                                        activeStepIdx,
                                        activeWordIdx,
                                        settledSteps,
                                        fillersCleared,
                                        phase
                                    ) {
                                        buildRawBodyAnnotatedString(
                                            plan = plan,
                                            activeStepIdx = activeStepIdx,
                                            activeWordIdx = activeWordIdx,
                                            isFlyingPhase = phase == ExtractionPhase.FLYING,
                                            settledSteps = settledSteps,
                                            fillersCleared = fillersCleared,
                                            primaryInk = primaryInk,
                                            highlightBg = highlightBg,
                                            highlightFg = highlightFg,
                                            trashedInk = trashedInk
                                        )
                                    }

                                    Text(
                                        text = annotatedBody,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            lineHeight = 23.sp,
                                            fontFamily = FontFamily.Default
                                        ),
                                        onTextLayout = { bodyLayout = it },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .onGloballyPositioned { bodyCoords = it }
                                    )

                                    // Dedicated Rubbish Bin footer dock (never overlaps text, fixed coordinate target!)
                                    AnimatedVisibility(
                                        visible = binVisible,
                                        enter = expandVertically(VibeMotion.fastSpatial()) + fadeIn(VibeMotion.fastEffects()),
                                        exit = shrinkVertically(VibeMotion.fastEffects()) + fadeOut(VibeMotion.fastEffects())
                                    ) {
                                        val binShakeAngle = if (phase == ExtractionPhase.TRASHING && trashProgress.value in 0.1f..0.95f) {
                                            sin(trashProgress.value * 24f) * 8f
                                        } else 0f
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.End,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.errorContainer,
                                                tonalElevation = 4.dp,
                                                shadowElevation = 6.dp,
                                                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .testTag("NotificationTrashBin")
                                                    .onGloballyPositioned { binCoords = it }
                                                    .graphicsLayer {
                                                        scaleX = binScale.value
                                                        scaleY = binScale.value
                                                        rotationZ = binShakeAngle
                                                    }
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.DeleteOutline,
                                                        contentDescription = stringResource(R.string.notif_overlay_trash_bin_cd),
                                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                                        modifier = Modifier.size(22.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Extracted Keyword Result Chips — balanced 2-column Bento grid
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned { trayFallbackCoords = it },
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.notif_overlay_extracted_section),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        val indexedSteps = remember(plan.steps) { plan.steps.mapIndexed { i, s -> i to s } }
                        val rows = remember(indexedSteps) { indexedSteps.chunked(2) }
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rows.forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    pair.forEach { (idx, step) ->
                                        val isSettled = idx in settledSteps
                                        ExtractedKeywordChipSlot(
                                            step = step,
                                            settled = isSettled,
                                            modifier = Modifier
                                                .weight(1f)
                                                .onGloballyPositioned { slotCoordsMap[idx] = it }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Context-sensitive Footer Actions (visible cleanly once extraction & cleanup end)
                    AnimatedVisibility(
                        visible = phase == ExtractionPhase.COMPLETED,
                        enter = fadeIn(VibeMotion.defaultEffects()) +
                            slideInVertically(VibeMotion.defaultSpatial()) { it / 2 },
                        exit = fadeOut(VibeMotion.fastEffects())
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CompletePressFilledTonalButton(
                                onClick = {
                                    VibeHaptics.lightTick(view)
                                    onDismiss()
                                },
                                shapes = AppButtonDefaults.shapes(),
                                modifier = Modifier.testTag("NotificationTheaterDoneBtn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(ButtonDefaults.IconSize)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.notif_overlay_btn_done))
                            }

                            if (onChooseAccount != null) {
                                CompletePressButton(
                                    onClick = {
                                        VibeHaptics.selection(view)
                                        onChooseAccount()
                                    },
                                    shapes = AppButtonDefaults.shapes(),
                                    modifier = Modifier.testTag("NotificationTheaterChooseBtn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.AccountBalanceWallet,
                                        contentDescription = null,
                                        modifier = Modifier.size(ButtonDefaults.IconSize)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.notif_overlay_btn_choose_account))
                                }
                            } else if (onViewTransaction != null) {
                                CompletePressButton(
                                    onClick = {
                                        VibeHaptics.selection(view)
                                        onViewTransaction()
                                    },
                                    shapes = AppButtonDefaults.shapes(),
                                    modifier = Modifier.testTag("NotificationTheaterViewBtn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = null,
                                        modifier = Modifier.size(ButtonDefaults.IconSize)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.notif_overlay_btn_view_detail))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Layer 1 Overlay: Flying Extracted Keyword Pill gliding down from raw text into its chip slot
        val currentFlyStep = flyingStep
        val startC = flyStartCenter
        val endC = flyEndCenter
        if (currentFlyStep != null && startC != null && endC != null) {
            val t = flyProgress.value.coerceIn(0f, 1.1f)
            val arcOffsetY = -sin(t.coerceIn(0f, 1f) * Math.PI).toFloat() * 18f
            val curX = startC.x + (endC.x - startC.x) * t
            val curY = startC.y + (endC.y - startC.y) * t + arcOffsetY

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.primary,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset { IntOffset(curX.roundToInt(), curY.roundToInt()) }
                    .graphicsLayer {
                        translationX = -size.width / 2f
                        translationY = -size.height / 2f
                        val scale = 1.12f - 0.12f * t.coerceIn(0f, 1f)
                        scaleX = scale
                        scaleY = scale
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = roleIcon(currentFlyStep.role),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = currentFlyStep.extractedText,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }

        // Layer 2 Overlay: Useless filler word chunks arcing into the Rubbish Bin
        val binC = toRootCenter(binCoords, null)
        if (activeFillers.isNotEmpty() && binC != null) {
            val globalT = trashProgress.value.coerceIn(0f, 1f)
            val totalFillers = activeFillers.size.coerceAtLeast(1)
            activeFillers.forEach { visual ->
                val staggerStart = (visual.index.toFloat() / totalFillers) * 0.42f
                val span = 0.58f
                val localT = ((globalT - staggerStart) / span).coerceIn(0f, 1f)
                if (localT < 0.99f) {
                    val eased = FastOutLinearInEasing.transform(localT)
                    val sx = visual.startCenter.x
                    val sy = visual.startCenter.y
                    // Subtle upward toss then plunge down into the rubbish bin
                    val tossArc = -sin(eased * Math.PI).toFloat() * 44f
                    val px = sx + (binC.x - sx) * eased
                    val py = sy + (binC.y - sy) * eased + tossArc
                    val rot = ((if (visual.index % 2 == 0) 1 else -1) * 26f) * eased

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.92f),
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .offset { IntOffset(px.roundToInt(), py.roundToInt()) }
                            .graphicsLayer {
                                translationX = -size.width / 2f
                                translationY = -size.height / 2f
                                val shrink = 1f - 0.82f * eased
                                scaleX = shrink
                                scaleY = shrink
                                rotationZ = rot
                                alpha = (1f - eased * eased).coerceIn(0f, 1f)
                            }
                    ) {
                        Text(
                            text = visual.chunk.text,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TheaterHeaderStatusRow(
    phase: ExtractionPhase,
    onReplay: () -> Unit,
    onClose: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        val statusRes = when (phase) {
            ExtractionPhase.FOCUSING -> R.string.notif_overlay_phase_focusing
            ExtractionPhase.HIGHLIGHTING, ExtractionPhase.FLYING -> R.string.notif_overlay_phase_extracting
            ExtractionPhase.TRASHING -> R.string.notif_overlay_phase_cleaning
            ExtractionPhase.COMPLETED -> R.string.notif_overlay_phase_completed
        }
        val isCompleted = phase == ExtractionPhase.COMPLETED

        Surface(
            shape = RoundedCornerShape(999.dp),
            color = if (isCompleted) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.secondaryContainer
        ) {
            AnimatedContent(
                targetState = statusRes,
                transitionSpec = {
                    fadeIn(VibeMotion.defaultEffects()) togetherWith fadeOut(VibeMotion.fastEffects())
                },
                label = "TheaterStatusPill"
            ) { resId ->
                val badgeDone = resId == R.string.notif_overlay_phase_completed
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (badgeDone) Icons.Default.CheckCircle else Icons.Outlined.NotificationsActive,
                        contentDescription = null,
                        tint = if (badgeDone) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(resId),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (badgeDone) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onSecondaryContainer,
                        maxLines = 1,
                        modifier = Modifier.testTag(
                            if (badgeDone) "NotificationTheaterCompletedBadge" else "NotificationTheaterActiveBadge"
                        )
                    )
                }
            }
        }

        Spacer(Modifier.weight(1f))

        if (isCompleted) {
            IconButton(
                onClick = onReplay,
                modifier = Modifier
                    .size(34.dp)
                    .testTag("NotificationTheaterReplayBtn")
            ) {
                Icon(
                    imageVector = Icons.Default.Replay,
                    contentDescription = stringResource(R.string.notif_overlay_replay),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        IconButton(
            onClick = onClose,
            modifier = Modifier
                .size(34.dp)
                .testTag("NotificationTheaterCloseBtn")
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = stringResource(R.string.btn_close),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun ExtractedKeywordChipSlot(
    step: ExtractedKeywordStep,
    settled: Boolean,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (settled) 1f else 0.90f,
        animationSpec = VibeMotion.fastSpatial(),
        label = "ChipSettleScale_${step.role.name}"
    )
    val alpha by animateFloatAsState(
        targetValue = if (settled) 1f else 0.18f,
        animationSpec = VibeMotion.defaultEffects(),
        label = "ChipSettleAlpha_${step.role.name}"
    )

    val labelRes = when (step.role) {
        ExtractedKeywordRole.TYPE -> R.string.notif_overlay_role_type
        ExtractedKeywordRole.AMOUNT -> R.string.notif_overlay_role_amount
        ExtractedKeywordRole.ACCOUNT -> R.string.notif_overlay_role_account
        ExtractedKeywordRole.MERCHANT -> R.string.notif_overlay_role_merchant
        ExtractedKeywordRole.BALANCE -> R.string.notif_overlay_role_balance
    }

    val containerColor = if (settled) {
        when (step.role) {
            ExtractedKeywordRole.AMOUNT -> MaterialTheme.colorScheme.primaryContainer
            ExtractedKeywordRole.ACCOUNT -> MaterialTheme.colorScheme.tertiaryContainer
            else -> MaterialTheme.colorScheme.secondaryContainer
        }
    } else MaterialTheme.colorScheme.surfaceContainerHighest

    val contentColor = if (settled) {
        when (step.role) {
            ExtractedKeywordRole.AMOUNT -> MaterialTheme.colorScheme.onPrimaryContainer
            ExtractedKeywordRole.ACCOUNT -> MaterialTheme.colorScheme.onTertiaryContainer
            else -> MaterialTheme.colorScheme.onSecondaryContainer
        }
    } else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(
            width = 1.dp,
            color = if (settled) contentColor.copy(alpha = 0.22f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)
        ),
        modifier = modifier
            .heightIn(min = 58.dp)
            .testTag("ExtractedChip_${step.role.name}")
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
            }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = roleIcon(step.role),
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(16.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = stringResource(labelRes),
                    style = MaterialTheme.typography.labelSmall,
                    color = contentColor.copy(alpha = 0.78f),
                    maxLines = 1
                )
                val primaryDisplay = if (!settled) {
                    "•••"
                } else if (!step.resolvedMeaning.isNullOrBlank() &&
                    !step.resolvedMeaning.equals(step.extractedText, ignoreCase = true)
                ) {
                    "${step.extractedText} → ${step.resolvedMeaning}"
                } else {
                    step.extractedText
                }
                Text(
                    text = primaryDisplay,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 13.sp,
                        lineHeight = 17.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = contentColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun roleIcon(role: ExtractedKeywordRole): ImageVector = when (role) {
    ExtractedKeywordRole.TYPE -> Icons.Default.SwapHoriz
    ExtractedKeywordRole.AMOUNT -> Icons.Default.MonetizationOn
    ExtractedKeywordRole.ACCOUNT -> Icons.Default.CreditCard
    ExtractedKeywordRole.MERCHANT -> Icons.Default.Store
    ExtractedKeywordRole.BALANCE -> Icons.Outlined.AccountBalanceWallet
}

private fun buildHeaderAnnotatedString(
    text: String,
    headerStep: ExtractedKeywordStep?,
    isActive: Boolean,
    activeWordIdx: Int,
    isMoved: Boolean,
    highlightBg: Color,
    highlightFg: Color,
    settledFg: Color
) = buildAnnotatedString {
    append(text)
    if (headerStep != null && text.isNotEmpty()) {
        val safeEnd = (headerStep.range.last + 1).coerceAtMost(text.length)
        if (headerStep.range.first < safeEnd) {
            if (isMoved) {
                addStyle(SpanStyle(color = settledFg), headerStep.range.first, safeEnd)
            } else if (isActive && activeWordIdx >= 0) {
                val activeSubEnd = headerStep.subWordRanges.getOrNull(activeWordIdx)?.last
                    ?.plus(1)?.coerceAtMost(safeEnd) ?: safeEnd
                addStyle(SpanStyle(background = highlightBg, color = highlightFg), headerStep.range.first, activeSubEnd)
            }
        }
    }
}

private fun buildRawBodyAnnotatedString(
    plan: NotificationExtractionPlan,
    activeStepIdx: Int,
    activeWordIdx: Int,
    isFlyingPhase: Boolean,
    settledSteps: Set<Int>,
    fillersCleared: Boolean,
    primaryInk: Color,
    highlightBg: Color,
    highlightFg: Color,
    trashedInk: Color
) = buildAnnotatedString {
    val body = plan.combinedRawText
    append(body)
    if (body.isEmpty()) return@buildAnnotatedString

    addStyle(SpanStyle(color = primaryInk), 0, body.length)

    // Distinguish optional title on line 1 cleanly
    if (plan.titleLength > 0 && plan.titleLength <= body.length) {
        addStyle(SpanStyle(fontWeight = FontWeight.Bold), 0, plan.titleLength)
    }

    // Fade filler words once they begin flying into the rubbish bin
    if (fillersCleared) {
        for (chunk in plan.fillerChunks) {
            val s = chunk.range.first.coerceIn(0, body.length)
            val e = (chunk.range.last + 1).coerceIn(s, body.length)
            if (s < e) {
                addStyle(SpanStyle(color = trashedInk), s, e)
            }
        }
    }

    // Highlight word-by-word while scanning, then hide the span as soon as it lifts off to move down
    plan.steps.forEachIndexed { idx, step ->
        if (step.sourceZone != KeywordSourceZone.RAW_BODY) return@forEachIndexed
        val s = step.range.first.coerceIn(0, body.length)
        val e = (step.range.last + 1).coerceIn(s, body.length)
        if (s >= e) return@forEachIndexed

        val hasLiftedOut = idx in settledSteps || (idx == activeStepIdx && isFlyingPhase)
        if (hasLiftedOut) {
            addStyle(SpanStyle(color = Color.Transparent), s, e)
        } else if (idx == activeStepIdx && activeWordIdx >= 0) {
            val activeEnd = step.subWordRanges.getOrNull(activeWordIdx)?.last
                ?.plus(1)?.coerceIn(s, e) ?: e
            addStyle(
                SpanStyle(
                    background = highlightBg,
                    color = highlightFg,
                    fontWeight = FontWeight.Bold
                ),
                s,
                activeEnd
            )
        }
    }
}

private fun measureSpanRect(layout: TextLayoutResult, range: IntRange): Rect? {
    val len = layout.layoutInput.text.length
    if (len == 0 || range.first < 0 || range.first >= len) return null
    val safeEnd = range.last.coerceIn(range.first, len - 1)
    val line = layout.getLineForOffset(range.first)
    val sameLineEnd = (range.first..safeEnd).lastOrNull { layout.getLineForOffset(it) == line } ?: range.first
    val startBox = layout.getBoundingBox(range.first)
    val endBox = layout.getBoundingBox(sameLineEnd)
    return Rect(
        left = minOf(startBox.left, endBox.left),
        top = minOf(startBox.top, endBox.top),
        right = maxOf(startBox.right, endBox.right),
        bottom = maxOf(startBox.bottom, endBox.bottom)
    )
}
