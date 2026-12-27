@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
)

package com.example.vibefinance.ui.main

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.vibefinance.R
import com.example.vibefinance.ai.ReceiptImagePreprocessor
import com.example.vibefinance.theme.VibeMotion
import com.example.vibefinance.ui.common.rememberPreferredFilePicker
import com.example.vibefinance.ui.components.AppButtonDefaults
import com.example.vibefinance.ui.components.AppModalBottomSheet
import com.example.vibefinance.ui.components.CompletePressButton
import com.example.vibefinance.ui.components.CompletePressFilledTonalButton
import com.example.vibefinance.ui.components.rememberSheetDismissAction
import com.example.vibefinance.ui.preferences.LocalExperience
import com.example.vibefinance.ui.preferences.MotionLevel
import com.example.vibefinance.ui.preferences.PrivacyText as Text
import com.example.vibefinance.util.VibeHaptics
import java.io.File
import java.util.Locale
import kotlin.math.abs

internal sealed interface ReceiptScanStatus {
    data object Scanning : ReceiptScanStatus

    data class Success(
        val currencyCode: String,
        val formattedAmount: String,
        val merchantName: String,
    ) : ReceiptScanStatus

    data class Error(
        val message: String,
    ) : ReceiptScanStatus
}

internal fun formatScannedDisplayAmount(amount: Double, currencyCode: String): String {
    val roundedWhole = kotlin.math.round(amount)
    val isWhole = abs(amount - roundedWhole) < 0.005
    return if (isWhole && (currencyCode.equals("JPY", ignoreCase = true) || currencyCode.equals("TWD", ignoreCase = true))) {
        String.format(Locale.US, "%,.0f", amount)
    } else {
        String.format(Locale.US, "%,.2f", amount)
    }
}

@Stable
internal class ReceiptCaptureController(
    val hasCameraApp: Boolean,
    private val onLaunchCamera: () -> Unit,
    private val onLaunchGallery: () -> Unit,
) {
    fun launchCamera() = onLaunchCamera()
    fun launchGallery() = onLaunchGallery()
}

@Composable
internal fun rememberReceiptCaptureController(
    onImageSelected: (uri: Uri, tempFile: File?) -> Unit,
    onCameraLaunchError: () -> Unit,
): ReceiptCaptureController {
    val context = LocalContext.current
    val currentOnImageSelected by rememberUpdatedState(onImageSelected)
    val currentOnCameraLaunchError by rememberUpdatedState(onCameraLaunchError)

    var pendingCameraFile by remember { mutableStateOf<File?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { captured ->
        val file = pendingCameraFile
        val uri = pendingCameraUri
        pendingCameraFile = null
        pendingCameraUri = null
        if (captured && uri != null) {
            currentOnImageSelected(uri, file)
        } else {
            try {
                // Capture cancelled or unsuccessful; no OCR to run.
            } finally {
                ReceiptImagePreprocessor.cleanupTempFile(file)
            }
        }
    }

    val launchGalleryPicker = rememberPreferredFilePicker("image/*") { uri ->
        if (uri != null) {
            currentOnImageSelected(uri, null)
        }
    }

    val hasCamera = remember(context) { ReceiptImagePreprocessor.hasCameraApp(context) }

    return remember(context, hasCamera, takePictureLauncher, launchGalleryPicker) {
        ReceiptCaptureController(
            hasCameraApp = hasCamera,
            onLaunchCamera = {
                ReceiptImagePreprocessor.cleanupTempFile(pendingCameraFile)
                pendingCameraFile = null
                pendingCameraUri = null
                var createdFile: File? = null
                var launched = false
                try {
                    val (file, uri) = ReceiptImagePreprocessor.createTempCaptureFile(context)
                    createdFile = file
                    pendingCameraFile = file
                    pendingCameraUri = uri
                    takePictureLauncher.launch(uri)
                    launched = true
                } catch (_: Throwable) {
                    pendingCameraFile = null
                    pendingCameraUri = null
                    currentOnCameraLaunchError()
                } finally {
                    if (!launched) {
                        ReceiptImagePreprocessor.cleanupTempFile(createdFile)
                    }
                }
            },
            onLaunchGallery = { launchGalleryPicker() },
        )
    }
}

private val TopOptionShape: Shape = RoundedCornerShape(
    topStart = 20.dp,
    topEnd = 20.dp,
    bottomStart = 6.dp,
    bottomEnd = 6.dp,
)

private val BottomOptionShape: Shape = RoundedCornerShape(
    topStart = 6.dp,
    topEnd = 6.dp,
    bottomStart = 20.dp,
    bottomEnd = 20.dp,
)

@Composable
internal fun ReceiptCaptureSheet(
    hasCameraApp: Boolean,
    isScanning: Boolean,
    onTakePhoto: () -> Unit,
    onChooseFromGallery: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val dismissSheet = rememberSheetDismissAction(sheetState)
    val hapticView = LocalView.current

    AppModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { BottomSheetDefaults.DragHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding()
                .testTag("ReceiptCaptureSheet"),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(R.string.receipt_capture_sheet_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.receipt_capture_sheet_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                CompletePressButton(
                    onClick = {
                        VibeHaptics.selection(hapticView)
                        dismissSheet {
                            onDismiss()
                            onTakePhoto()
                        }
                    },
                    enabled = hasCameraApp && !isScanning,
                    shapes = AppButtonDefaults.largeShapes(
                        shape = TopOptionShape,
                        pressedShape = RoundedCornerShape(12.dp),
                    ),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                    ),
                    elevation = AppButtonDefaults.elevation(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 68.dp)
                        .testTag("ReceiptCaptureCameraBtn"),
                ) {
                    ReceiptCaptureOptionRow(
                        icon = Icons.Default.CameraAlt,
                        iconContainerColor = if (hasCameraApp) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHighest
                        },
                        iconTint = if (hasCameraApp) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        title = stringResource(R.string.receipt_capture_take_photo),
                        subtitle = if (hasCameraApp) {
                            stringResource(R.string.receipt_capture_take_photo_desc)
                        } else {
                            stringResource(R.string.receipt_capture_no_camera)
                        },
                        showChevron = hasCameraApp,
                    )
                }

                CompletePressFilledTonalButton(
                    onClick = {
                        VibeHaptics.selection(hapticView)
                        dismissSheet {
                            onDismiss()
                            onChooseFromGallery()
                        }
                    },
                    enabled = !isScanning,
                    shapes = AppButtonDefaults.largeShapes(
                        shape = BottomOptionShape,
                        pressedShape = RoundedCornerShape(12.dp),
                    ),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    elevation = AppButtonDefaults.tonalElevation(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 68.dp)
                        .testTag("ReceiptCaptureGalleryBtn"),
                ) {
                    ReceiptCaptureOptionRow(
                        icon = Icons.Default.PhotoLibrary,
                        iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                        title = stringResource(R.string.receipt_capture_choose_gallery),
                        subtitle = stringResource(R.string.receipt_capture_choose_gallery_desc),
                        showChevron = true,
                    )
                }
            }
        }
    }
}

@Composable
private fun ReceiptCaptureOptionRow(
    icon: ImageVector,
    iconContainerColor: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    showChevron: Boolean,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(iconContainerColor),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(22.dp),
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = LocalContentColor.current.copy(alpha = 0.78f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (showChevron) {
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
internal fun ReceiptScanStatusPill(
    status: ReceiptScanStatus?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val minimalMotion = LocalExperience.current.motion == MotionLevel.MINIMAL
    val enter = if (minimalMotion) {
        EnterTransition.None
    } else {
        fadeIn(VibeMotion.fastEffects()) +
            expandVertically(
                animationSpec = VibeMotion.defaultSpatial(),
                expandFrom = Alignment.Top,
            ) +
            slideInVertically(animationSpec = VibeMotion.defaultSpatial()) { -it / 4 }
    }
    val exit = if (minimalMotion) {
        ExitTransition.None
    } else {
        fadeOut(VibeMotion.fastEffects()) +
            shrinkVertically(
                animationSpec = VibeMotion.defaultSpatial(),
                shrinkTowards = Alignment.Top,
            )
    }

    var lastStatus by remember { mutableStateOf(status) }
    if (status != null) {
        lastStatus = status
    }

    AnimatedVisibility(
        visible = status != null,
        enter = enter,
        exit = exit,
        modifier = modifier,
    ) {
        val displayed = status ?: lastStatus ?: return@AnimatedVisibility
        val containerColor = when (displayed) {
            ReceiptScanStatus.Scanning -> MaterialTheme.colorScheme.surfaceContainerHigh
            is ReceiptScanStatus.Success -> MaterialTheme.colorScheme.secondaryContainer
            is ReceiptScanStatus.Error -> MaterialTheme.colorScheme.errorContainer
        }
        val contentColor = when (displayed) {
            ReceiptScanStatus.Scanning -> MaterialTheme.colorScheme.onSurface
            is ReceiptScanStatus.Success -> MaterialTheme.colorScheme.onSecondaryContainer
            is ReceiptScanStatus.Error -> MaterialTheme.colorScheme.onErrorContainer
        }
        val borderColor = when (displayed) {
            ReceiptScanStatus.Scanning -> MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
            is ReceiptScanStatus.Success -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)
            is ReceiptScanStatus.Error -> MaterialTheme.colorScheme.error.copy(alpha = 0.28f)
        }
        val dismissible = displayed !is ReceiptScanStatus.Scanning
        val hapticView = LocalView.current

        Surface(
            onClick = {
                VibeHaptics.selection(hapticView)
                onDismiss()
            },
            enabled = dismissible,
            shape = RoundedCornerShape(16.dp),
            color = containerColor,
            contentColor = contentColor,
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
                .testTag("ReceiptScanStatusPill"),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                when (displayed) {
                    ReceiptScanStatus.Scanning -> {
                        LoadingIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    is ReceiptScanStatus.Success -> {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    is ReceiptScanStatus.Error -> {
                        Icon(
                            imageVector = Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                val label = when (displayed) {
                    ReceiptScanStatus.Scanning -> stringResource(R.string.receipt_scan_scanning)
                    is ReceiptScanStatus.Success -> if (displayed.merchantName.isNotBlank()) {
                        stringResource(
                            R.string.receipt_scan_success,
                            displayed.currencyCode,
                            displayed.formattedAmount,
                            displayed.merchantName,
                        )
                    } else {
                        stringResource(
                            R.string.receipt_scan_success_no_merchant,
                            displayed.currencyCode,
                            displayed.formattedAmount,
                        )
                    }
                    is ReceiptScanStatus.Error -> displayed.message
                }

                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = contentColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )

                if (dismissible) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.receipt_scan_dismiss),
                        tint = contentColor.copy(alpha = 0.72f),
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}
