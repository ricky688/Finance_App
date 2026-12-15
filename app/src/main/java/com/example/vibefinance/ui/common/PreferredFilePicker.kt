@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.example.vibefinance.ui.common

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.vibefinance.R
import com.example.vibefinance.ui.components.AppButtonDefaults
import com.example.vibefinance.ui.components.CompletePressButton
import com.example.vibefinance.ui.components.CompletePressOutlinedButton
import com.example.vibefinance.ui.components.CompletePressTextButton

private const val PREF_FILE = "preferred_file_picker_prefs"
private const val ACTION_SAMSUNG_MYFILES_PICK = "com.sec.android.app.myfiles.PICK_DATA"
private val SYSTEM_DOCUMENTS_UI_PACKAGES = setOf(
    "com.android.documentsui",
    "com.google.android.documentsui",
)

internal data class FilePickerOption(
    val packageName: String,
    val activityName: String,
    val label: String,
    val action: String,
    val isSystemDocumentsUi: Boolean,
)

internal data class SavedFilePickerChoice(
    val packageName: String,
    val activityName: String,
    val action: String,
    val label: String,
)

internal object PreferredFilePickerPrefs {
    private fun keyPrefix(mimeType: String): String =
        if (mimeType.startsWith("image/")) "image" else "file"

    fun get(context: Context, mimeType: String): SavedFilePickerChoice? {
        val prefs = context.getSharedPreferences(PREF_FILE, Context.MODE_PRIVATE)
        val p = keyPrefix(mimeType)
        val pkg = prefs.getString("${p}_pkg", null) ?: return null
        val act = prefs.getString("${p}_act", null) ?: return null
        val action = prefs.getString("${p}_action", Intent.ACTION_GET_CONTENT) ?: Intent.ACTION_GET_CONTENT
        val label = prefs.getString("${p}_label", pkg) ?: pkg
        return SavedFilePickerChoice(pkg, act, action, label)
    }

    fun save(context: Context, mimeType: String, option: FilePickerOption) {
        val prefs = context.getSharedPreferences(PREF_FILE, Context.MODE_PRIVATE)
        val p = keyPrefix(mimeType)
        prefs.edit()
            .putString("${p}_pkg", option.packageName)
            .putString("${p}_act", option.activityName)
            .putString("${p}_action", option.action)
            .putString("${p}_label", option.label)
            .apply()
    }

    fun clear(context: Context, mimeType: String? = null) {
        val prefs = context.getSharedPreferences(PREF_FILE, Context.MODE_PRIVATE)
        if (mimeType == null) {
            prefs.edit().clear().apply()
        } else {
            val p = keyPrefix(mimeType)
            prefs.edit()
                .remove("${p}_pkg")
                .remove("${p}_act")
                .remove("${p}_action")
                .remove("${p}_label")
                .apply()
        }
    }

    fun hasAnySaved(context: Context): Boolean =
        get(context, "*/*") != null || get(context, "image/*") != null
}

internal fun buildBasePickerIntent(mimeType: String, action: String = Intent.ACTION_GET_CONTENT): Intent {
    return if (action == ACTION_SAMSUNG_MYFILES_PICK) {
        Intent(ACTION_SAMSUNG_MYFILES_PICK).apply {
            putExtra("CONTENT_TYPE", mimeType)
            addCategory(Intent.CATEGORY_DEFAULT)
        }
    } else {
        Intent(Intent.ACTION_GET_CONTENT).apply {
            type = mimeType
            addCategory(Intent.CATEGORY_OPENABLE)
            putExtra(Intent.EXTRA_LOCAL_ONLY, false)
        }
    }
}

internal fun buildTargetedPickerIntent(option: FilePickerOption, mimeType: String): Intent {
    return buildBasePickerIntent(mimeType, option.action).apply {
        component = ComponentName(option.packageName, option.activityName)
    }
}

/**
 * Ranks available file pickers so OEM / phone-native file managers (e.g. Samsung My Files, Gallery)
 * appear before Android's generic AOSP DocumentsUI.
 */
internal fun sortFilePickerOptions(options: List<FilePickerOption>): List<FilePickerOption> {
    return options.distinctBy { it.packageName }.sortedWith(
        compareBy<FilePickerOption>(
            { it.isSystemDocumentsUi },
            { !it.packageName.startsWith("com.sec.android.") && !it.packageName.startsWith("com.samsung.") },
            { it.label.lowercase() }
        )
    )
}

internal fun queryFilePickerOptions(context: Context, mimeType: String): List<FilePickerOption> {
    val pm = context.packageManager
    val collected = mutableListOf<FilePickerOption>()

    fun collectForIntent(intent: Intent, action: String) {
        val matches = if (Build.VERSION.SDK_INT >= 33) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
        }
        matches.forEach { info ->
            val activityInfo = info.activityInfo ?: return@forEach
            if (!activityInfo.exported) return@forEach
            val pkg = activityInfo.packageName ?: return@forEach
            val name = activityInfo.name ?: return@forEach
            val label = runCatching { info.loadLabel(pm).toString() }.getOrDefault(pkg)
            collected.add(
                FilePickerOption(
                    packageName = pkg,
                    activityName = name,
                    label = label,
                    action = action,
                    isSystemDocumentsUi = pkg in SYSTEM_DOCUMENTS_UI_PACKAGES,
                )
            )
        }
    }

    collectForIntent(buildBasePickerIntent(mimeType, Intent.ACTION_GET_CONTENT), Intent.ACTION_GET_CONTENT)
    if (!mimeType.startsWith("image/")) {
        collectForIntent(buildBasePickerIntent(mimeType, ACTION_SAMSUNG_MYFILES_PICK), ACTION_SAMSUNG_MYFILES_PICK)
    }
    return sortFilePickerOptions(collected)
}

/**
 * File picker launcher that lets the user choose their phone's native file manager (e.g., Samsung My Files)
 * with both "Just once" and "Always" options, while safely falling back to standard ACTION_GET_CONTENT.
 */
@Composable
internal fun rememberPreferredFilePicker(
    mimeType: String = "*/*",
    onResult: (Uri?) -> Unit,
): () -> Unit {
    val context = LocalContext.current
    val currentOnResult by rememberUpdatedState(onResult)
    var pendingOptions by remember { mutableStateOf<List<FilePickerOption>?>(null) }
    var selectedOption by remember { mutableStateOf<FilePickerOption?>(null) }

    val activityLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uri = if (result.resultCode == Activity.RESULT_OK) result.data?.data else null
        currentOnResult(uri)
    }

    fun launchOption(option: FilePickerOption?) {
        val intent = if (option != null) {
            buildTargetedPickerIntent(option, mimeType)
        } else {
            buildBasePickerIntent(mimeType, Intent.ACTION_GET_CONTENT)
        }
        runCatching {
            activityLauncher.launch(intent)
        }.onFailure {
            if (option != null) {
                PreferredFilePickerPrefs.clear(context, mimeType)
                runCatching {
                    activityLauncher.launch(buildBasePickerIntent(mimeType, Intent.ACTION_GET_CONTENT))
                }.onFailure {
                    currentOnResult(null)
                }
            } else {
                currentOnResult(null)
            }
        }
    }

    val optionsDialog = pendingOptions
    if (optionsDialog != null) {
        AlertDialog(
            onDismissRequest = {
                pendingOptions = null
                currentOnResult(null)
            },
            shape = RoundedCornerShape(28.dp),
            icon = {
                Icon(
                    imageVector = Icons.Filled.FolderOpen,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    text = stringResource(R.string.file_picker_choose_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.file_picker_choose_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    optionsDialog.forEach { option ->
                        val isSelected = selectedOption?.packageName == option.packageName
                        val appIconBitmap = remember(option.packageName) {
                            runCatching {
                                val drawable = context.packageManager.getApplicationIcon(option.packageName)
                                val bmp = Bitmap.createBitmap(72, 72, Bitmap.Config.ARGB_8888)
                                val canvas = Canvas(bmp)
                                drawable.setBounds(0, 0, canvas.width, canvas.height)
                                drawable.draw(canvas)
                                bmp.asImageBitmap()
                            }.getOrNull()
                        }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { selectedOption = option }
                                .testTag("FilePickerOption_${option.packageName}"),
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            border = BorderStroke(
                                width = if (isSelected) 1.4.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (appIconBitmap != null) {
                                    Image(
                                        bitmap = appIconBitmap,
                                        contentDescription = null,
                                        modifier = Modifier.size(30.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.FolderOpen,
                                        contentDescription = null,
                                        modifier = Modifier.size(28.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = option.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (!option.isSystemDocumentsUi &&
                                        (option.packageName.startsWith("com.sec.android.") || option.packageName.startsWith("com.samsung."))
                                    ) {
                                        Text(
                                            text = stringResource(R.string.file_picker_phone_default_badge),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                RadioButton(
                                    selected = isSelected,
                                    onClick = { selectedOption = option }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CompletePressOutlinedButton(
                        onClick = {
                            val chosen = selectedOption ?: optionsDialog.firstOrNull()
                            pendingOptions = null
                            launchOption(chosen)
                        },
                        shapes = AppButtonDefaults.shapes(),
                        modifier = Modifier.testTag("FilePickerJustOnceButton")
                    ) {
                        Text(stringResource(R.string.file_picker_just_once))
                    }
                    CompletePressButton(
                        onClick = {
                            val chosen = selectedOption ?: optionsDialog.firstOrNull()
                            if (chosen != null) {
                                PreferredFilePickerPrefs.save(context, mimeType, chosen)
                            }
                            pendingOptions = null
                            launchOption(chosen)
                        },
                        shapes = AppButtonDefaults.shapes(),
                        modifier = Modifier.testTag("FilePickerAlwaysButton")
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.file_picker_always))
                    }
                }
            },
            dismissButton = {
                CompletePressTextButton(
                    onClick = {
                        pendingOptions = null
                        currentOnResult(null)
                    },
                    shapes = AppButtonDefaults.shapes()
                ) {
                    Text(stringResource(R.string.btn_cancel))
                }
            }
        )
    }

    return {
        val options = queryFilePickerOptions(context, mimeType)
        val saved = PreferredFilePickerPrefs.get(context, mimeType)
        val matchedSaved = saved?.let { choice ->
            options.firstOrNull { it.packageName == choice.packageName && it.activityName == choice.activityName }
                ?: options.firstOrNull { it.packageName == choice.packageName }
        }
        when {
            matchedSaved != null -> launchOption(matchedSaved)
            options.size > 1 -> {
                selectedOption = options.first()
                pendingOptions = options
            }
            options.size == 1 -> launchOption(options.first())
            else -> launchOption(null)
        }
    }
}
