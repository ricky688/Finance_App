@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.example.vibefinance.ui.history

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.vibefinance.R
import com.example.vibefinance.ui.common.horizontalFadingEdge
import com.example.vibefinance.ui.common.rememberPreferredFilePicker
import com.example.vibefinance.ui.components.AppButtonDefaults
import com.example.vibefinance.ui.components.CompletePressButton
import com.example.vibefinance.ui.components.CompletePressFilledTonalButton
import com.example.vibefinance.ui.components.CompletePressOutlinedButton
import com.example.vibefinance.ui.components.CompletePressTextButton
import com.example.vibefinance.ui.preferences.PrivacyText as Text
import com.example.vibefinance.util.VibeHaptics
import kotlinx.coroutines.launch
import java.util.UUID

@Composable
internal fun SplitParticipantAvatarDialog(
    initialParticipant: SplitParticipant?,
    isDark: Boolean,
    onDismiss: () -> Unit,
    onSave: (SplitParticipant) -> Unit,
    onRemove: ((SplitParticipant) -> Unit)? = null
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val stableId = remember(initialParticipant?.id) {
        initialParticipant?.id ?: "manual:${UUID.randomUUID()}"
    }
    var nameInput by remember(stableId) { mutableStateOf(initialParticipant?.name.orEmpty()) }
    var selectedPresetIcon by remember(stableId) { mutableStateOf(initialParticipant?.presetIcon) }
    var selectedColorIndex by remember(stableId) {
        mutableIntStateOf(initialParticipant?.colorIndex ?: defaultColorIndexFor(stableId))
    }
    var photoPath by remember(stableId) { mutableStateOf(initialParticipant?.photoPath) }

    val palette = if (isDark) AA_AVATAR_PALETTE_DARK else AA_AVATAR_PALETTE_LIGHT
    val previewColor = palette[selectedColorIndex.coerceIn(palette.indices)]
    val previewParticipant = SplitParticipant(
        id = stableId,
        name = nameInput.trim().ifEmpty { "?" },
        photoPath = photoPath,
        isSelf = false,
        presetIcon = selectedPresetIcon,
        colorIndex = selectedColorIndex
    )

    val pickPhotoLauncher = rememberPreferredFilePicker("image/*") { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val saved = saveCustomAvatarFromUri(context, uri, stableId)
                if (saved != null) {
                    VibeHaptics.successConfirm(view)
                    photoPath = saved
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                text = stringResource(
                    if (initialParticipant == null) R.string.split_bill_add_person
                    else R.string.split_bill_edit_person
                )
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    ContactAvatarBadge(
                        participant = previewParticipant,
                        accentColor = previewColor,
                        size = 64.dp,
                        isDark = isDark
                    )
                }

                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    placeholder = { Text(stringResource(R.string.split_bill_add_person_hint)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("SplitAvatarNameField")
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.split_bill_avatar_preset_label),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val iconScroll = rememberScrollState()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalFadingEdge(iconScroll, 12.dp)
                            .horizontalScroll(iconScroll),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AA_PRESET_AVATAR_ICONS.forEach { icon ->
                            val selected = photoPath == null && selectedPresetIcon == icon
                            Surface(
                                shape = CircleShape,
                                color = if (selected) previewColor.copy(alpha = 0.24f)
                                else MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) previewColor else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        VibeHaptics.lightTick(view)
                                        selectedPresetIcon = icon
                                        photoPath = null
                                    }
                                    .testTag("SplitPresetIcon_${icon ?: "monogram"}")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = icon ?: (nameInput.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "A"),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontSize = if (icon != null) 18.sp else 15.sp
                                        ),
                                        fontWeight = FontWeight.Bold,
                                        color = if (icon != null) Color.Unspecified else previewColor
                                    )
                                }
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.split_bill_avatar_color_label),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        palette.forEachIndexed { idx, color ->
                            val selected = selectedColorIndex == idx
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .then(
                                        if (selected) Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                        else Modifier
                                    )
                                    .clickable {
                                        VibeHaptics.lightTick(view)
                                        selectedColorIndex = idx
                                    }
                                    .testTag("SplitAvatarColor_$idx"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = if (isDark) Color.Black else Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompletePressFilledTonalButton(
                        onClick = {
                            VibeHaptics.selection(view)
                            pickPhotoLauncher()
                        },
                        shapes = AppButtonDefaults.shapes(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f).height(38.dp).testTag("SplitAvatarPickPhotoButton")
                    ) {
                        Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.split_bill_avatar_pick_photo), style = MaterialTheme.typography.labelMedium)
                    }
                    if (photoPath != null) {
                        CompletePressOutlinedButton(
                            onClick = {
                                VibeHaptics.lightTick(view)
                                photoPath = null
                            },
                            shapes = AppButtonDefaults.shapes(),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.height(38.dp).testTag("SplitAvatarClearPhotoButton")
                        ) {
                            Text(stringResource(R.string.split_bill_avatar_clear_photo), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                if (initialParticipant != null && onRemove != null) {
                    CompletePressTextButton(
                        onClick = {
                            VibeHaptics.selection(view)
                            onRemove(initialParticipant)
                        },
                        shapes = AppButtonDefaults.shapes(),
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.align(Alignment.Start).testTag("SplitAvatarRemoveButton")
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.split_bill_remove_from_bench))
                    }
                }
            }
        },
        confirmButton = {
            CompletePressButton(
                enabled = nameInput.trim().isNotEmpty(),
                onClick = {
                    val trimmed = nameInput.trim()
                    if (trimmed.isNotEmpty()) {
                        onSave(
                            SplitParticipant(
                                id = stableId,
                                name = trimmed,
                                photoPath = photoPath,
                                isSelf = false,
                                presetIcon = selectedPresetIcon,
                                colorIndex = selectedColorIndex
                            )
                        )
                    }
                },
                shapes = AppButtonDefaults.shapes(),
                modifier = Modifier.testTag("SplitAvatarSaveButton")
            ) {
                Text(stringResource(R.string.btn_save))
            }
        },
        dismissButton = {
            CompletePressTextButton(
                onClick = onDismiss,
                shapes = AppButtonDefaults.shapes()
            ) {
                Text(stringResource(R.string.btn_cancel))
            }
        }
    )
}
