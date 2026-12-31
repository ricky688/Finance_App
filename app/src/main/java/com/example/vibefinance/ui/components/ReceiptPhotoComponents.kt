package com.example.vibefinance.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.vibefinance.R
import com.example.vibefinance.ai.ReceiptImagePreprocessor
import com.example.vibefinance.theme.VibeMotion
import com.example.vibefinance.ui.common.bouncyClickable
import com.example.vibefinance.ui.preferences.PrivacyText as Text
import com.example.vibefinance.util.VibeHaptics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun rememberReceiptPhotoBitmap(
    storedPath: String?,
    maxEdgePx: Int = 240,
): Bitmap? {
    val context = LocalContext.current
    val clean = storedPath?.trim()?.takeIf { it.isNotEmpty() }
    return produceState<Bitmap?>(initialValue = null, key1 = clean, key2 = maxEdgePx) {
        value = if (clean == null) {
            null
        } else {
            withContext(Dispatchers.IO) {
                ReceiptImagePreprocessor.loadReceiptBitmap(context, clean, maxEdgePx)
            }
        }
    }.value
}

/**
 * Compact M3E receipt photo thumbnail rendered directly inside a History list row.
 * Keeps row height uniform (`44.dp`) while displaying the real scanned photo; tap opens fullscreen viewer.
 */
@Composable
internal fun HistoryReceiptThumbnail(
    receiptImagePath: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bitmap = rememberReceiptPhotoBitmap(receiptImagePath, maxEdgePx = 180) ?: return
    val view = LocalView.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        shadowElevation = 1.dp,
        modifier = modifier
            .size(width = 36.dp, height = 44.dp)
            .clip(RoundedCornerShape(10.dp))
            .bouncyClickable(shape = RoundedCornerShape(10.dp)) {
                VibeHaptics.selection(view)
                onClick()
            }
            .testTag("HistoryReceiptThumbnail")
    ) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = stringResource(R.string.receipt_photo_title),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

/**
 * Compact attached receipt preview pill shown inside the Add Transaction form right after scanning.
 */
@Composable
internal fun EntryReceiptAttachmentChip(
    receiptImagePath: String?,
    onPreview: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bitmap = rememberReceiptPhotoBitmap(receiptImagePath, maxEdgePx = 180)
    val view = LocalView.current
    AnimatedVisibility(
        visible = bitmap != null && !receiptImagePath.isNullOrBlank(),
        enter = expandVertically(VibeMotion.fastSpatial()) + fadeIn(VibeMotion.fastEffects()),
        exit = shrinkVertically(VibeMotion.fastSpatial()) + fadeOut(VibeMotion.fastEffects()),
        modifier = modifier
    ) {
        val current = bitmap ?: return@AnimatedVisibility
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .bouncyClickable(shape = RoundedCornerShape(16.dp)) {
                    VibeHaptics.selection(view)
                    onPreview()
                }
                .testTag("EntryReceiptAttachmentChip")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.size(width = 34.dp, height = 40.dp)
                ) {
                    Image(
                        bitmap = current.asImageBitmap(),
                        contentDescription = stringResource(R.string.receipt_photo_title),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.receipt_photo_attached),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.receipt_photo_view_full),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.72f),
                        maxLines = 1
                    )
                }
                IconButton(
                    onClick = {
                        VibeHaptics.lightTick(view)
                        onRemove()
                    },
                    modifier = Modifier.size(32.dp).testTag("EntryReceiptAttachmentRemove")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.receipt_photo_remove),
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

/**
 * Full-width M3E card shown inside Transaction Detail (phone & tablet right pane) displaying
 * the scanned receipt photo with one-tap fullscreen pinch-to-zoom viewer.
 */
@Composable
internal fun ReceiptPhotoDetailCard(
    receiptImagePath: String?,
    onViewFull: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bitmap = rememberReceiptPhotoBitmap(receiptImagePath, maxEdgePx = 720) ?: return
    val view = LocalView.current
    Surface(
        modifier = modifier.testTag("TransactionReceiptPhotoCard"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.ReceiptLong,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(R.string.receipt_photo_title),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    modifier = Modifier
                        .clip(CircleShape)
                        .bouncyClickable(shape = CircleShape) {
                            VibeHaptics.selection(view)
                            onViewFull()
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ZoomIn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stringResource(R.string.receipt_photo_view_full),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .bouncyClickable(shape = RoundedCornerShape(16.dp)) {
                        VibeHaptics.selection(view)
                        onViewFull()
                    }
            ) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = stringResource(R.string.receipt_photo_title),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

/**
 * Fullscreen pinch-to-zoom and double-tap-to-zoom receipt photo viewer.
 */
@Composable
internal fun ReceiptPhotoViewerDialog(
    receiptImagePath: String?,
    onDismiss: () -> Unit,
) {
    val clean = receiptImagePath?.trim()?.takeIf { it.isNotEmpty() } ?: return
    val bitmap = rememberReceiptPhotoBitmap(clean, maxEdgePx = 1600)
    var scale by remember(clean) { mutableFloatStateOf(1f) }
    var offset by remember(clean) { mutableStateOf(Offset.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.92f))
                .pointerInput(clean) {
                    detectTapGestures(
                        onDoubleTap = {
                            if (scale > 1.2f) {
                                scale = 1f
                                offset = Offset.Zero
                            } else {
                                scale = 2.4f
                            }
                        }
                    )
                }
                .pointerInput(clean) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val nextScale = (scale * zoom).coerceIn(1f, 4f)
                        scale = nextScale
                        offset = if (nextScale <= 1.02f) Offset.Zero else offset + pan
                    }
                }
                .testTag("ReceiptPhotoViewerDialog"),
            contentAlignment = Alignment.Center
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = stringResource(R.string.receipt_photo_title),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offset.x
                            translationY = offset.y
                        }
                )
            }
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(16.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(44.dp).testTag("ReceiptPhotoViewerClose")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.btn_close),
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}

/**
 * Compact M3E review strip shown under the entry description right after scanning a receipt:
 * lets the user one-tap switch between candidate amounts, apply the parsed receipt date,
 * or inspect the raw ML Kit OCR text.
 */
@Composable
internal fun ReceiptScanReviewStrip(
    scanned: com.example.vibefinance.ai.ScannedReceipt?,
    currentTypedAmount: String,
    appliedDateMillis: Long?,
    onSelectAmount: (Double) -> Unit,
    onToggleReceiptDate: (Long?) -> Unit,
    onViewRawText: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val result = scanned ?: return
    val hasAmounts = result.candidateAmounts.size > 1
    val hasDate = result.receiptDateMillis != null
    val hasRaw = result.rawText.isNotBlank()
    if (!hasAmounts && !hasDate && !hasRaw) return

    val view = LocalView.current
    val currentVal = currentTypedAmount.toDoubleOrNull()
    val dateLabel = remember(result.receiptDateMillis) {
        result.receiptDateMillis?.let {
            java.text.SimpleDateFormat("yyyy/MM/dd", java.util.Locale.getDefault()).format(java.util.Date(it))
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(androidx.compose.foundation.rememberScrollState())
            .testTag("ReceiptScanReviewStrip"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (hasAmounts) {
            result.candidateAmounts.forEach { amt ->
                val isSelected = currentVal != null && kotlin.math.abs(currentVal - amt) < 0.005
                val formatted = com.example.vibefinance.util.CurrencyEngine.formatOriginal(amt, result.currencyCode)
                ReviewMiniPill(
                    label = formatted,
                    selected = isSelected,
                    onClick = {
                        VibeHaptics.selection(view)
                        onSelectAmount(amt)
                    }
                )
            }
        }
        if (hasDate && dateLabel != null) {
            val dateApplied = appliedDateMillis == result.receiptDateMillis
            ReviewMiniPill(
                label = stringResource(
                    if (dateApplied) R.string.receipt_date_applied_fmt else R.string.receipt_date_apply_fmt,
                    dateLabel
                ),
                selected = dateApplied,
                onClick = {
                    VibeHaptics.selection(view)
                    onToggleReceiptDate(if (dateApplied) null else result.receiptDateMillis)
                }
            )
        }
        if (hasRaw) {
            ReviewMiniPill(
                label = stringResource(R.string.receipt_view_ocr_text),
                selected = false,
                onClick = {
                    VibeHaptics.selection(view)
                    onViewRawText()
                }
            )
        }
    }
}

@Composable
private fun ReviewMiniPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val bg = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh
    val fg = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        shape = CircleShape,
        color = bg,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        ),
        modifier = Modifier
            .clip(CircleShape)
            .bouncyClickable(shape = CircleShape, onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = fg,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
internal fun ReceiptRawTextDialog(
    rawText: String?,
    onDismiss: () -> Unit,
) {
    val clean = rawText?.trim()?.takeIf { it.isNotEmpty() } ?: return
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                text = stringResource(R.string.receipt_ocr_text_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            androidx.compose.foundation.text.selection.SelectionContainer {
                Text(
                    text = clean,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .verticalScroll(androidx.compose.foundation.rememberScrollState())
                )
            }
        },
        confirmButton = {
            CompletePressTextButton(onClick = onDismiss) {
                Text(stringResource(R.string.btn_close))
            }
        }
    )
}
