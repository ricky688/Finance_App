package com.example.vibefinance.ui.main

import android.graphics.Bitmap
import android.graphics.PointF
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.vibefinance.R
import com.example.vibefinance.ai.ReceiptDocumentWarp
import com.example.vibefinance.ai.ReceiptImagePreprocessor
import com.example.vibefinance.ai.ReceiptQuad
import com.example.vibefinance.theme.VibeMotion
import com.example.vibefinance.ui.common.bouncyClickable
import com.example.vibefinance.ui.components.AppButtonDefaults
import com.example.vibefinance.ui.components.CompletePressButton
import com.example.vibefinance.ui.components.CompletePressOutlinedButton
import com.example.vibefinance.ui.preferences.PrivacyText as Text
import com.example.vibefinance.util.VibeHaptics
import java.io.File
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal data class PendingReceiptCrop(
    val uri: Uri,
    val tempFile: File?,
)

private fun computeFitRect(canvasSize: IntSize, bmpW: Int, bmpH: Int, paddingPx: Float): Rect {
    if (canvasSize.width <= 0 || canvasSize.height <= 0 || bmpW <= 0 || bmpH <= 0) return Rect.Zero
    val availW = (canvasSize.width - paddingPx * 2f).coerceAtLeast(1f)
    val availH = (canvasSize.height - paddingPx * 2f).coerceAtLeast(1f)
    val scale = min(availW / bmpW.toFloat(), availH / bmpH.toFloat())
    val drawW = bmpW * scale
    val drawH = bmpH * scale
    val left = (canvasSize.width - drawW) * 0.5f
    val top = (canvasSize.height - drawH) * 0.5f
    return Rect(left, top, left + drawW, top + drawH)
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ReceiptCropAdjustDialog(
    pending: PendingReceiptCrop,
    onDismiss: () -> Unit,
    onConfirmWarped: (storedPhotoPath: String, photoUri: Uri) -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    var sourceBitmap by remember(pending.uri) { mutableStateOf<Bitmap?>(null) }
    var workingBitmap by remember(pending.uri) { mutableStateOf<Bitmap?>(null) }
    var quad by remember(pending.uri) { mutableStateOf(ReceiptQuad.FULL) }
    var enhanceScan by remember(pending.uri) { mutableStateOf(true) }
    var rotationDegrees by remember(pending.uri) { mutableIntStateOf(0) }
    var activeCorner by remember { mutableIntStateOf(-1) }
    var isLoading by remember(pending.uri) { mutableStateOf(true) }
    var isApplying by remember { mutableStateOf(false) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(pending.uri) {
        isLoading = true
        val loaded = withContext(Dispatchers.IO) {
            ReceiptImagePreprocessor.loadUprightBitmap(context, pending.uri, maxEdgePx = 1800)
        }
        if (loaded == null) {
            onDismiss()
            return@LaunchedEffect
        }
        sourceBitmap = loaded
        workingBitmap = loaded
        quad = withContext(Dispatchers.Default) { ReceiptDocumentWarp.autoDetectQuad(loaded) }
        isLoading = false
    }

    DisposableEffect(pending.uri) {
        onDispose {
            val w = workingBitmap
            val s = sourceBitmap
            if (w != null && w !== s && !w.isRecycled) w.recycle()
            if (s != null && !s.isRecycled) s.recycle()
        }
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val handleHitRadiusPx = with(density) { 42.dp.toPx() }
    val canvasPadPx = with(density) { 20.dp.toPx() }

    Dialog(
        onDismissRequest = { if (!isApplying) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0E1112))
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("ReceiptCropAdjustDialog")
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.receipt_crop_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = stringResource(R.string.receipt_crop_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.12f)
                ) {
                    IconButton(
                        enabled = !isApplying,
                        onClick = onDismiss,
                        modifier = Modifier.size(40.dp).testTag("ReceiptCropClose")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.btn_close),
                            tint = Color.White
                        )
                    }
                }
            }

            // Interactive 4-corner crop canvas
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .onSizeChanged { canvasSize = it },
                contentAlignment = Alignment.Center
            ) {
                val bmp = workingBitmap
                if (isLoading || bmp == null) {
                    LoadingIndicator(color = primaryColor, modifier = Modifier.size(44.dp))
                } else {
                    val imgRect = remember(canvasSize, bmp.width, bmp.height, canvasPadPx) {
                        computeFitRect(canvasSize, bmp.width, bmp.height, canvasPadPx)
                    }
                    val imageBmp = remember(bmp) { bmp.asImageBitmap() }

                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(bmp, imgRect, isApplying) {
                                if (isApplying || imgRect == Rect.Zero) return@pointerInput
                                detectDragGestures(
                                    onDragStart = { start ->
                                        val pts = quad.asList().map { p ->
                                            Offset(imgRect.left + p.x * imgRect.width, imgRect.top + p.y * imgRect.height)
                                        }
                                        val nearest = pts.indices.minByOrNull { i ->
                                            hypot((pts[i].x - start.x).toDouble(), (pts[i].y - start.y).toDouble())
                                        } ?: -1
                                        if (nearest >= 0) {
                                            val dist = hypot((pts[nearest].x - start.x).toDouble(), (pts[nearest].y - start.y).toDouble())
                                            if (dist <= handleHitRadiusPx * 1.45) {
                                                activeCorner = nearest
                                                VibeHaptics.lightTick(view)
                                            }
                                        }
                                    },
                                    onDragEnd = { activeCorner = -1 },
                                    onDragCancel = { activeCorner = -1 },
                                    onDrag = { change, dragAmount ->
                                        val idx = activeCorner
                                        if (idx in 0..3) {
                                            change.consume()
                                            val cur = quad.asList()[idx]
                                            val nx = ((cur.x * imgRect.width + dragAmount.x) / imgRect.width).coerceIn(0f, 1f)
                                            val ny = ((cur.y * imgRect.height + dragAmount.y) / imgRect.height).coerceIn(0f, 1f)
                                            val candidate = quad.withCorner(idx, PointF(nx, ny))
                                            if (candidate.isValidConvex(minArea = 0.04f)) {
                                                quad = candidate
                                            }
                                        }
                                    }
                                )
                            }
                            .testTag("ReceiptCropCanvas")
                    ) {
                        if (imgRect == Rect.Zero) return@Canvas
                        drawImage(
                            image = imageBmp,
                            dstOffset = IntOffset(imgRect.left.roundToInt(), imgRect.top.roundToInt()),
                            dstSize = IntSize(imgRect.width.roundToInt(), imgRect.height.roundToInt())
                        )

                        val corners = quad.asList().map { p ->
                            Offset(imgRect.left + p.x * imgRect.width, imgRect.top + p.y * imgRect.height)
                        }
                        val quadPath = Path().apply {
                            moveTo(corners[0].x, corners[0].y)
                            lineTo(corners[1].x, corners[1].y)
                            lineTo(corners[2].x, corners[2].y)
                            lineTo(corners[3].x, corners[3].y)
                            close()
                        }
                        val scrimPath = Path().apply {
                            fillType = PathFillType.EvenOdd
                            addRect(Rect(Offset.Zero, size))
                            addPath(quadPath)
                        }
                        drawPath(scrimPath, Color.Black.copy(alpha = 0.56f))

                        // Subtle 3x3 alignment grid while dragging
                        if (activeCorner in 0..3) {
                            for (step in 1..2) {
                                val f = step / 3f
                                val topP = Offset(
                                    corners[0].x + (corners[1].x - corners[0].x) * f,
                                    corners[0].y + (corners[1].y - corners[0].y) * f
                                )
                                val botP = Offset(
                                    corners[3].x + (corners[2].x - corners[3].x) * f,
                                    corners[3].y + (corners[2].y - corners[3].y) * f
                                )
                                drawLine(Color.White.copy(alpha = 0.35f), topP, botP, strokeWidth = 1.dp.toPx())
                                val leftP = Offset(
                                    corners[0].x + (corners[3].x - corners[0].x) * f,
                                    corners[0].y + (corners[3].y - corners[0].y) * f
                                )
                                val rightP = Offset(
                                    corners[1].x + (corners[2].x - corners[1].x) * f,
                                    corners[1].y + (corners[2].y - corners[1].y) * f
                                )
                                drawLine(Color.White.copy(alpha = 0.35f), leftP, rightP, strokeWidth = 1.dp.toPx())
                            }
                        }

                        drawPath(
                            path = quadPath,
                            color = primaryColor,
                            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )

                        corners.forEachIndexed { idx, pt ->
                            val isActive = idx == activeCorner
                            val outerR = if (isActive) 15.dp.toPx() else 12.dp.toPx()
                            val innerR = if (isActive) 8.dp.toPx() else 6.dp.toPx()
                            drawCircle(Color.White, radius = outerR, center = pt)
                            drawCircle(primaryColor, radius = innerR, center = pt)
                        }
                    }

                    // Live circular magnifier loupe in opposite top corner while dragging
                    val draggedPt = quad.asList().getOrNull(activeCorner)
                    val loupeAlign = if (draggedPt != null && draggedPt.x < 0.5f) Alignment.TopEnd else Alignment.TopStart
                    androidx.compose.animation.AnimatedVisibility(
                        visible = draggedPt != null,
                        enter = fadeIn(VibeMotion.fastEffects()) + scaleIn(VibeMotion.fastSpatial(), initialScale = 0.85f),
                        exit = fadeOut(VibeMotion.fastEffects()) + scaleOut(VibeMotion.fastSpatial(), targetScale = 0.85f),
                        modifier = Modifier.align(loupeAlign).padding(16.dp)
                    ) {
                        val pt = draggedPt ?: return@AnimatedVisibility
                        Surface(
                            shape = CircleShape,
                            color = Color.Black,
                            border = BorderStroke(2.5.dp, primaryColor),
                            shadowElevation = 6.dp,
                            modifier = Modifier.size(92.dp)
                        ) {
                            Canvas(Modifier.fillMaxSize()) {
                                val srcR = (min(bmp.width, bmp.height) * 0.14f).roundToInt().coerceAtLeast(24)
                                val cx = (pt.x * bmp.width).roundToInt()
                                val cy = (pt.y * bmp.height).roundToInt()
                                val srcLeft = (cx - srcR).coerceIn(0, (bmp.width - 1).coerceAtLeast(0))
                                val srcTop = (cy - srcR).coerceIn(0, (bmp.height - 1).coerceAtLeast(0))
                                val srcW = ((cx + srcR).coerceAtMost(bmp.width) - srcLeft).coerceAtLeast(1)
                                val srcH = ((cy + srcR).coerceAtMost(bmp.height) - srcTop).coerceAtLeast(1)
                                drawImage(
                                    image = imageBmp,
                                    srcOffset = IntOffset(srcLeft, srcTop),
                                    srcSize = IntSize(srcW, srcH),
                                    dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt())
                                )
                                val mid = Offset(size.width / 2f, size.height / 2f)
                                drawLine(primaryColor, Offset(mid.x - 12.dp.toPx(), mid.y), Offset(mid.x + 12.dp.toPx(), mid.y), 1.8.dp.toPx())
                                drawLine(primaryColor, Offset(mid.x, mid.y - 12.dp.toPx()), Offset(mid.x, mid.y + 12.dp.toPx()), 1.8.dp.toPx())
                            }
                        }
                    }
                }
            }

            // Bottom M3E Expressive control dock
            Surface(
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CropToolPill(
                            icon = Icons.Rounded.DocumentScanner,
                            label = stringResource(R.string.receipt_crop_auto),
                            selected = false,
                            enabled = !isApplying && workingBitmap != null,
                            onClick = {
                                val bmp = workingBitmap ?: return@CropToolPill
                                VibeHaptics.selection(view)
                                scope.launch {
                                    quad = withContext(Dispatchers.Default) { ReceiptDocumentWarp.autoDetectQuad(bmp) }
                                }
                            }
                        )
                        CropToolPill(
                            icon = Icons.Rounded.CropFree,
                            label = stringResource(R.string.receipt_crop_full),
                            selected = quad == ReceiptQuad.FULL,
                            enabled = !isApplying && workingBitmap != null,
                            onClick = {
                                VibeHaptics.selection(view)
                                quad = ReceiptQuad.FULL
                            }
                        )
                        CropToolPill(
                            icon = Icons.AutoMirrored.Rounded.RotateRight,
                            label = stringResource(R.string.receipt_crop_rotate),
                            selected = false,
                            enabled = !isApplying && sourceBitmap != null,
                            onClick = {
                                val src = sourceBitmap ?: return@CropToolPill
                                VibeHaptics.selection(view)
                                val nextRot = (rotationDegrees + 90) % 360
                                rotationDegrees = nextRot
                                scope.launch {
                                    val rotated = withContext(Dispatchers.Default) {
                                        if (nextRot == 0) src else ReceiptDocumentWarp.rotateBitmap(src, nextRot)
                                    }
                                    val prev = workingBitmap
                                    workingBitmap = rotated
                                    if (prev != null && prev !== src && prev !== rotated && !prev.isRecycled) {
                                        prev.recycle()
                                    }
                                    quad = withContext(Dispatchers.Default) { ReceiptDocumentWarp.autoDetectQuad(rotated) }
                                }
                            }
                        )
                        CropToolPill(
                            icon = Icons.Rounded.AutoFixHigh,
                            label = stringResource(
                                if (enhanceScan) R.string.receipt_crop_enhance_on else R.string.receipt_crop_enhance_off
                            ),
                            selected = enhanceScan,
                            enabled = !isApplying,
                            onClick = {
                                VibeHaptics.selection(view)
                                enhanceScan = !enhanceScan
                            }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CompletePressOutlinedButton(
                            enabled = !isApplying,
                            onClick = onDismiss,
                            shapes = AppButtonDefaults.shapes(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.btn_cancel), maxLines = 1)
                        }
                        CompletePressButton(
                            enabled = !isApplying && workingBitmap != null,
                            onClick = {
                                val bmp = workingBitmap ?: return@CompletePressButton
                                isApplying = true
                                VibeHaptics.successConfirm(view)
                                scope.launch {
                                    val result = withContext(Dispatchers.IO) {
                                        val warped = ReceiptDocumentWarp.warpReceipt(
                                            source = bmp,
                                            quad = quad,
                                            enhanceScan = enhanceScan
                                        )
                                        try {
                                            val storedPath = ReceiptImagePreprocessor.persistReceiptBitmap(context, warped)
                                            val resolvedFile = ReceiptImagePreprocessor.resolveReceiptPhotoFile(context, storedPath)
                                            if (storedPath != null && resolvedFile != null) {
                                                storedPath to Uri.fromFile(resolvedFile)
                                            } else null
                                        } finally {
                                            if (!warped.isRecycled) warped.recycle()
                                        }
                                    }
                                    isApplying = false
                                    if (result != null) {
                                        onConfirmWarped(result.first, result.second)
                                    } else {
                                        onDismiss()
                                    }
                                }
                            },
                            shapes = AppButtonDefaults.shapes(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.weight(1.4f).testTag("ReceiptCropApply")
                        ) {
                            if (isApplying) {
                                LoadingIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.receipt_crop_apply), fontWeight = FontWeight.SemiBold, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CropToolPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val bg = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh
    val fg = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
    Surface(
        shape = CircleShape,
        color = bg,
        border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)) else null,
        modifier = Modifier
            .clip(CircleShape)
            .bouncyClickable(enabled = enabled, shape = CircleShape, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = fg,
                maxLines = 1
            )
        }
    }
}
