@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.example.vibefinance.ui.settings

import com.example.vibefinance.ui.components.AppButtonDefaults

import com.example.vibefinance.util.VibeHaptics
import androidx.compose.ui.platform.LocalView
import com.example.vibefinance.ui.common.ScrollBlurContainer
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag

import com.example.vibefinance.ui.components.CompletePressButton
import com.example.vibefinance.ui.components.CompletePressFilledTonalButton
import com.example.vibefinance.ui.components.CompletePressTextButton

import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.example.vibefinance.ui.components.completePressShape
import com.example.vibefinance.ui.components.rememberCompletePressProgress
import com.example.vibefinance.ui.common.pressBounce
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.FilledTonalButton
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.net.Uri
import com.example.vibefinance.theme.IconShapeMode
import com.example.vibefinance.theme.rememberIconShape
import com.example.vibefinance.theme.ScallopBadgeShape
import com.example.vibefinance.theme.paletteColorScheme
import com.example.vibefinance.ui.components.AppSwitch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.example.vibefinance.ui.components.rememberSheetDismissAction
import androidx.compose.material3.HorizontalDivider
import com.example.vibefinance.ui.components.AppModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import com.example.vibefinance.ui.preferences.PrivacyText as Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.material3.DrawerState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.vibefinance.R
import com.example.vibefinance.data.InMemoryDatabase
import com.example.vibefinance.data.entity.RolloverMode
import com.example.vibefinance.data.repository.DailyBudgetInfo
import com.example.vibefinance.theme.ThemeMode
import com.example.vibefinance.ui.AppLanguage
import com.example.vibefinance.ui.FinanceIntent
import com.example.vibefinance.ui.FinanceUiState
import com.example.vibefinance.ui.FinanceViewModel
import com.example.vibefinance.util.LocalAppManager
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

private enum class SettingsGroup {
    APPEARANCE, LANGUAGE, SMART_LOGGING, CATEGORIES, BUDGET, PRIVACY, ABOUT, INCOME_REMINDERS, CALENDAR_CASHFLOW, INVESTMENT_QUOTES
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    state: FinanceUiState,
    budgetInfo: DailyBudgetInfo,
    viewModel: FinanceViewModel,
    onDismiss: () -> Unit,
    onOpenNewPeriod: () -> Unit,
    onOpenDatePicker: () -> Unit,
    selectedEndDateMillis: Long?,
    budgetConfigurationOnly: Boolean = false,
    drawerState: DrawerState? = null,
    onOpenInterceptedNotifications: () -> Unit = {}
) {
    var showCategoryManager by rememberSaveable { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val settingsScrollState = rememberScrollState()
    val context = LocalContext.current
    val appPackage = remember(context) {
        context.packageManager.getPackageInfo(context.packageName, 0)
    }
    val view = LocalView.current

    val launchFilePicker = com.example.vibefinance.ui.common.rememberPreferredFilePicker("*/*") { uri: Uri? ->
        if (uri != null) {
            onDismiss()
            val fileName = com.example.vibefinance.util.FinancialDataImportEngine.getFileNameFromUri(context, uri)
            viewModel.dispatch(FinanceIntent.AnalyzeImportFile(uri, fileName))
        }
    }

    val googleSignInLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val task = com.google.android.gms.auth.api.signin.GoogleSignIn.getSignedInAccountFromIntent(result.data)
        try {
            val account = task.getResult(com.google.android.gms.common.api.ApiException::class.java)
            if (account != null) {
                com.example.vibefinance.util.GoogleDriveSyncEngine.onSignInSuccess(context, account)
            }
        } catch (e: Exception) {
            android.util.Log.e("SettingsSheet", "Google Sign In failed", e)
            android.widget.Toast.makeText(context, e.localizedMessage ?: "登入失敗", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    val backupActions = rememberFullBackupActions {
        viewModel.refreshAppearanceAfterRestore()
        onDismiss()
        var hostContext: android.content.Context = context
        while (hostContext is android.content.ContextWrapper && hostContext !is android.app.Activity) {
            hostContext = hostContext.baseContext
        }
        (hostContext as? android.app.Activity)?.recreate()
    }

    // Local mutable state for editing budget limits and category caps
    var budgetAmountText by remember(budgetInfo.totalMonthlyBudget) {
        mutableStateOf(
            if (budgetInfo.totalMonthlyBudget > 0.0) {
                if (budgetInfo.totalMonthlyBudget % 1.0 == 0.0) {
                    budgetInfo.totalMonthlyBudget.toInt().toString()
                } else {
                    String.format(Locale.US, "%.2f", budgetInfo.totalMonthlyBudget)
                }
            } else ""
        )
    }

    var selectedRolloverMode by remember(budgetInfo.rolloverMode) {
        mutableStateOf(budgetInfo.rolloverMode)
    }

    var showResetConfirmDialog by remember { mutableStateOf(false) }
    var showAppSelectionDialog by remember { mutableStateOf(false) }
    var showPaletteSheet by remember { mutableStateOf(false) }
    var showShapePickerDialog by rememberSaveable { mutableStateOf(false) }
    var expandedSection by rememberSaveable { mutableStateOf<String?>(null) }

    val dismissAfterSave by rememberUpdatedState {
        saveChanges(budgetAmountText, selectedEndDateMillis, budgetInfo, selectedRolloverMode, viewModel)
        onDismiss()
    }
    val dismissSheet = rememberSheetDismissAction(sheetState)
    val closeSettings = if (drawerState == null) ({ dismissSheet { dismissAfterSave() } })
        else rememberSettingsDrawerClose(drawerState) { dismissAfterSave() }

    // Intercepted apps flow
    val selectedApps by InMemoryDatabase.selectedInterceptApps.collectAsStateWithLifecycle()
    val installedPackages by produceState<Set<String>>(emptySet(), context, selectedApps, budgetConfigurationOnly) {
        value = if (budgetConfigurationOnly) emptySet() else kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            LocalAppManager.getInstalledPackageNames(context)
        }
    }
    val openNotificationAccess: () -> Unit = {
        try {
            context.startActivity(Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        } catch (_: Exception) {
            android.widget.Toast.makeText(context, R.string.auto_logging_access_unavailable,
                android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    // Notification Permission State Sync
    var autoLogEnabled by remember {
        mutableStateOf(
            InMemoryDatabase.isNotificationLoggingEnabled &&
                    androidx.core.app.NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)
        )
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val isGranted = androidx.core.app.NotificationManagerCompat.getEnabledListenerPackages(context)
                    .contains(context.packageName)
                autoLogEnabled = InMemoryDatabase.isNotificationLoggingEnabled && isGranted
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Reset Database Confirmation Dialog
    if (showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showResetConfirmDialog = false },
            title = {
                Text(
                    text = stringResource(R.string.settings_reset_confirm_title),
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.settings_reset_confirm_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                CompletePressButton(
                    onClick = {
                        VibeHaptics.warningAlert(view)
                        viewModel.dispatch(FinanceIntent.SeedMockData)
                        showResetConfirmDialog = false
                        onDismiss()
                    },
                    shapes = AppButtonDefaults.shapes(),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(stringResource(R.string.btn_confirm), color = MaterialTheme.colorScheme.onError, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                CompletePressTextButton(
                    onClick = {
                        VibeHaptics.lightTick(view)
                        showResetConfirmDialog = false
                    },
                    shapes = AppButtonDefaults.shapes(),
                ) {
                    Text(stringResource(R.string.btn_cancel))
                }
            },
            shape = RoundedCornerShape(24.dp)
        )
    }

    if (showAppSelectionDialog) {
        com.example.vibefinance.ui.main.AllowedInterceptAppsDialog(onDismiss = { showAppSelectionDialog = false })
    }

    if (showShapePickerDialog) {
        IconShapePickerDialog(
            currentShape = state.iconShape,
            onSelectShape = { mode ->
                viewModel.dispatch(FinanceIntent.SetIconShape(mode))
            },
            onDismiss = { showShapePickerDialog = false }
        )
    }

    // Predictive back for nested dialogs and sheets
    androidx.activity.compose.PredictiveBackHandler(enabled = showPaletteSheet) { progressFlow ->
        try {
            progressFlow.collect { }
            showPaletteSheet = false
        } catch (e: kotlinx.coroutines.CancellationException) {
        }
    }

    androidx.activity.compose.PredictiveBackHandler(enabled = showResetConfirmDialog && !showPaletteSheet) { progressFlow ->
        try {
            progressFlow.collect { }
            showResetConfirmDialog = false
        } catch (e: kotlinx.coroutines.CancellationException) {
        }
    }

    androidx.activity.compose.PredictiveBackHandler(enabled = showAppSelectionDialog && !showPaletteSheet && !showResetConfirmDialog) { progressFlow ->
        try {
            progressFlow.collect { }
            showAppSelectionDialog = false
        } catch (e: kotlinx.coroutines.CancellationException) {
        }
    }

    androidx.activity.compose.PredictiveBackHandler(enabled = showShapePickerDialog && !showPaletteSheet && !showResetConfirmDialog && !showAppSelectionDialog) { progressFlow ->
        try {
            progressFlow.collect { }
            showShapePickerDialog = false
        } catch (e: kotlinx.coroutines.CancellationException) {
        }
    }

    if (showCategoryManager) {
        CategoryMergeDialog(state,
            onMerge = { kind, sources, target -> viewModel.dispatch(FinanceIntent.MergeCategories(kind, sources, target)) },
            onDismiss = { showCategoryManager = false })
    }

    val settingsContent: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (drawerState != null) Modifier.fillMaxHeight().background(MaterialTheme.colorScheme.surfaceContainerLowest) else Modifier)
                .navigationBarsPadding()
        ) {
            if (drawerState != null) {
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp)
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.settings_sheet_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { VibeHaptics.lightTick(view); closeSettings() }, modifier = Modifier.testTag("SettingsClose")) {
                        Icon(Icons.Filled.Close, stringResource(R.string.btn_close),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
            } else {
            // The focused budget form retains its existing headline.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(17.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(52.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (budgetConfigurationOnly) Icons.Filled.AccountBalanceWallet else Icons.Filled.Tune,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(26.dp)
                        )
                        }
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = stringResource(if (budgetConfigurationOnly) R.string.settings_section_budget_mgmt else R.string.settings_sheet_title),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (!budgetConfigurationOnly) Text(
                            text = stringResource(R.string.settings_sheet_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(
                    onClick = { VibeHaptics.lightTick(view); closeSettings() },
                    modifier = Modifier.testTag("SettingsClose")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.btn_close),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            }

            // Only overflowing scroll edges fade/blur; the pinned header remains sharp.
            ScrollBlurContainer(
                scrollState = settingsScrollState,
                modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                vertical = true,
                tagPrefix = "SettingsScroll",
                blurActive = LocalWindowInfo.current.isWindowFocused
            ) { sourceModifier ->
                Column(
                    modifier = sourceModifier
                        .fillMaxWidth()
                        .verticalScroll(settingsScrollState)
                        .padding(horizontal = if (drawerState != null) 10.dp else 20.dp,
                            vertical = if (drawerState != null) 4.dp else 12.dp)
                        .testTag("SettingsScrollContent"),
                    verticalArrangement = Arrangement.spacedBy(if (drawerState != null) 6.dp else 12.dp)
                ) {
                    if (!budgetConfigurationOnly) {
                    // ==========================================
                    // ==========================================
                    // SECTION 1: CUSTOMIZATION (自訂)
                    // ==========================================
                    val isDark = when (state.themeMode) {
                        ThemeMode.SYSTEM -> isSystemInDarkTheme()
                        ThemeMode.LIGHT -> false
                        ThemeMode.DARK -> true
                    }

                    SettingsSectionContainer(
                        title = stringResource(R.string.settings_section_appearance),
                        icon = Icons.Filled.Palette,
                        expanded = expandedSection == SettingsGroup.APPEARANCE.name,
                        onToggle = {
                            expandedSection = if (expandedSection == SettingsGroup.APPEARANCE.name) null
                            else SettingsGroup.APPEARANCE.name
                        }
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            // Item 1: 色彩方案 (Color scheme) -> Opens AppearancePickerSheet
                            SettingsActionCard(
                                onClick = { showPaletteSheet = true },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 88.dp).padding(horizontal = 14.dp, vertical = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .background(MaterialTheme.colorScheme.primaryContainer, rememberIconShape("settings.palette")),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Palette,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(14.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.appearance_palette_title),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = stringResource(R.string.appearance_palette_desc),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    // Scallop Rosette badge with live preview & edit pencil
                                    val currentPreview = remember(state.appearancePalette, isDark, state.appearanceContrast, state.paletteStyle, state.paletteSeeds) {
                                        paletteColorScheme(state.appearancePalette, isDark, state.appearanceContrast, state.paletteStyle, state.paletteSeeds[state.appearancePalette] ?: state.appearancePalette.seedArgb)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(54.dp)
                                            .background(
                                                MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f),
                                                ScallopBadgeShape
                                            )
                                            .border(
                                                1.dp,
                                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                                ScallopBadgeShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        // Circular color disc
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                        ) {
                                            Column(Modifier.fillMaxSize()) {
                                                Box(
                                                    Modifier
                                                        .fillMaxWidth()
                                                        .weight(1f)
                                                        .background(currentPreview.primary)
                                                )
                                                Row(Modifier.fillMaxWidth().weight(1f)) {
                                                    Box(
                                                        Modifier
                                                            .fillMaxHeight()
                                                            .weight(1f)
                                                            .background(currentPreview.tertiary)
                                                    )
                                                    Box(
                                                        Modifier
                                                            .fillMaxHeight()
                                                            .weight(1f)
                                                            .background(currentPreview.secondary)
                                                    )
                                                }
                                            }
                                        }
                                        // Center edit badge
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .background(currentPreview.primary, CircleShape)
                                                .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Edit,
                                                contentDescription = null,
                                                tint = currentPreview.onPrimary,
                                                modifier = Modifier.size(11.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Item 2: 動態色彩 (Dynamic color)
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        VibeHaptics.toggle(view)
                                        viewModel.dispatch(FinanceIntent.SetDynamicColorEnabled(!state.dynamicColorEnabled))
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 88.dp).padding(horizontal = 14.dp, vertical = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .background(MaterialTheme.colorScheme.primaryContainer, rememberIconShape("settings.dynamic-color")),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Colorize,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(14.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.dynamic_color_title),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = stringResource(R.string.dynamic_color_desc),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    AppSwitch(
                                        checked = state.dynamicColorEnabled,
                                        onCheckedChange = { enabled ->
                                            viewModel.dispatch(FinanceIntent.SetDynamicColorEnabled(enabled))
                                        }
                                    )
                                }
                            }

                            // Item 3: 純黑深色模式 (Pure black dark mode)
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 88.dp).padding(horizontal = 14.dp, vertical = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .background(MaterialTheme.colorScheme.primaryContainer, rememberIconShape("settings.pure-black")),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DarkMode,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(14.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.appearance_pure_black_title),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = stringResource(R.string.appearance_pure_black_desc),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    AppSwitch(
                                        checked = state.pureBlackDarkMode,
                                        onCheckedChange = { viewModel.dispatch(FinanceIntent.SetPureBlackDarkMode(it)) }
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth().testTag("LaunchAnimationSetting")
                            ) {
                                Row(Modifier.fillMaxWidth().heightIn(min = 88.dp).padding(horizontal = 14.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        Modifier.size(42.dp).background(MaterialTheme.colorScheme.primaryContainer,
                                            rememberIconShape("settings.launch-animation")),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Filled.Animation, null, Modifier.size(22.dp),
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer)
                                    }
                                    Spacer(Modifier.width(14.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(stringResource(R.string.appearance_launch_animation_title),
                                            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Spacer(Modifier.height(4.dp))
                                        Text(stringResource(R.string.appearance_launch_animation_desc),
                                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    AppSwitch(
                                        checked = state.launchAnimationEnabled,
                                        onCheckedChange = { viewModel.dispatch(FinanceIntent.SetLaunchAnimationEnabled(it)) },
                                        modifier = Modifier.testTag("LaunchAnimationSwitch").semantics {
                                            contentDescription = context.getString(R.string.appearance_launch_animation_title)
                                        }
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        VibeHaptics.toggle(view)
                                        viewModel.dispatch(FinanceIntent.SetHapticFeedbackEnabled(!state.hapticFeedbackEnabled))
                                    }
                                    .testTag("HapticFeedbackSetting")
                            ) {
                                Row(Modifier.fillMaxWidth().heightIn(min = 88.dp).padding(horizontal = 14.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        Modifier.size(42.dp).background(MaterialTheme.colorScheme.primaryContainer,
                                            rememberIconShape("settings.haptic-feedback")),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Filled.Vibration, null, Modifier.size(22.dp),
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer)
                                    }
                                    Spacer(Modifier.width(14.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(stringResource(R.string.appearance_haptic_feedback_title),
                                            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Spacer(Modifier.height(4.dp))
                                        Text(stringResource(R.string.appearance_haptic_feedback_desc),
                                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    AppSwitch(
                                        checked = state.hapticFeedbackEnabled,
                                        onCheckedChange = {
                                            viewModel.dispatch(FinanceIntent.SetHapticFeedbackEnabled(it))
                                        },
                                        modifier = Modifier.testTag("HapticFeedbackSwitch").semantics {
                                            contentDescription = context.getString(R.string.appearance_haptic_feedback_title)
                                        }
                                    )
                                }
                            }

                            com.example.vibefinance.ui.preferences.HapticStrengthSettings(state, viewModel::dispatch)
                            com.example.vibefinance.ui.preferences.MotionBlurSettings(state, viewModel::dispatch)

                            // Item 4: 圖示形狀 (Icon shape)
                            SettingsActionCard(
                                onClick = { showShapePickerDialog = true },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 88.dp).padding(horizontal = 14.dp, vertical = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .background(MaterialTheme.colorScheme.primaryContainer, rememberIconShape("settings.icon-shape")),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AutoAwesome,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(14.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.appearance_icon_shape_title),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        val isZh = androidx.compose.ui.platform.LocalConfiguration.current.locales[0].language.startsWith("zh")
                                        Text(
                                            text = "${state.iconShape.localizedTitle(isZh)} · ${stringResource(R.string.appearance_icon_shape_desc)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    val shapePreview = if (state.iconShape == IconShapeMode.RANDOM) {
                                        RoundedCornerShape(16.dp)
                                    } else state.iconShape.shape
                                    Box(
                                        modifier = Modifier
                                            .size(54.dp)
                                            .background(
                                                MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f),
                                                shapePreview
                                            )
                                            .border(
                                                1.dp,
                                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                                shapePreview
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (state.iconShape == IconShapeMode.RANDOM) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                listOf(IconShapeMode.COOKIE_4, IconShapeMode.CIRCLE, IconShapeMode.ARCH).forEach { mode ->
                                                    Box(Modifier.size(13.dp).background(
                                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), mode.shape
                                                    ))
                                                }
                                            }
                                        } else Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .border(
                                                    2.dp,
                                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                                    state.iconShape.shape
                                                )
                                        )
                                    }
                                }
                            }

                            // Theme Mode Selector (夜間模式)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.theme_mode_label),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val currentTheme = state.themeMode
                                ThemeOptionCard(
                                    title = stringResource(R.string.theme_system),
                                    icon = Icons.Filled.BrightnessAuto,
                                    isSelected = currentTheme == ThemeMode.SYSTEM,
                                    onClick = { viewModel.dispatch(FinanceIntent.SetThemeMode(ThemeMode.SYSTEM)) },
                                    modifier = Modifier.weight(1f)
                                )
                                ThemeOptionCard(
                                    title = stringResource(R.string.theme_light),
                                    icon = Icons.Filled.LightMode,
                                    isSelected = currentTheme == ThemeMode.LIGHT,
                                    onClick = { viewModel.dispatch(FinanceIntent.SetThemeMode(ThemeMode.LIGHT)) },
                                    modifier = Modifier.weight(1f)
                                )
                                ThemeOptionCard(
                                    title = stringResource(R.string.theme_dark),
                                    icon = Icons.Filled.DarkMode,
                                    isSelected = currentTheme == ThemeMode.DARK,
                                    onClick = { viewModel.dispatch(FinanceIntent.SetThemeMode(ThemeMode.DARK)) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // ==========================================
                    // SECTION 2: LANGUAGE & REGION
                    // ==========================================
                    SettingsSectionContainer(
                        title = stringResource(R.string.settings_section_language),
                        icon = Icons.Filled.Language,
                        expanded = expandedSection == SettingsGroup.LANGUAGE.name,
                        onToggle = {
                            expandedSection = if (expandedSection == SettingsGroup.LANGUAGE.name) null
                            else SettingsGroup.LANGUAGE.name
                        }
                    ) {
                        Text(
                            text = stringResource(R.string.language_label),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val currentLang = state.appLanguage
                            LanguageOptionCard(
                                title = stringResource(R.string.lang_system),
                                subtitle = stringResource(R.string.loc_automatic),
                                isSelected = currentLang == AppLanguage.SYSTEM,
                                onClick = { viewModel.dispatch(FinanceIntent.SetAppLanguage(AppLanguage.SYSTEM)) },
                                modifier = Modifier.weight(1f)
                            )
                            LanguageOptionCard(
                                title = stringResource(R.string.lang_en),
                                subtitle = "EN",
                                isSelected = currentLang == AppLanguage.ENGLISH,
                                onClick = { viewModel.dispatch(FinanceIntent.SetAppLanguage(AppLanguage.ENGLISH)) },
                                modifier = Modifier.weight(1f)
                            )
                            LanguageOptionCard(
                                title = stringResource(R.string.lang_zh_hant),
                                subtitle = "中文",
                                isSelected = currentLang == AppLanguage.TRADITIONAL_CHINESE,
                                onClick = { viewModel.dispatch(FinanceIntent.SetAppLanguage(AppLanguage.TRADITIONAL_CHINESE)) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // ==========================================
                    // SECTION 3: SMART NOTIFICATIONS & AUTO-LOGGING
                    // ==========================================
                    SettingsSectionContainer(
                        title = stringResource(R.string.settings_section_smart_logging),
                        icon = Icons.Filled.NotificationsActive,
                        expanded = expandedSection == SettingsGroup.SMART_LOGGING.name,
                        onToggle = {
                            expandedSection = if (expandedSection == SettingsGroup.SMART_LOGGING.name) null
                            else SettingsGroup.SMART_LOGGING.name
                        }
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            VibeHaptics.toggle(view)
                                            val isGranted = androidx.core.app.NotificationManagerCompat.getEnabledListenerPackages(context)
                                                .contains(context.packageName)
                                            if (!isGranted) {
                                                openNotificationAccess()
                                            } else {
                                                val target = !autoLogEnabled
                                                InMemoryDatabase.updateNotificationLoggingEnabled(target)
                                                autoLogEnabled = target
                                            }
                                        },
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(MaterialTheme.colorScheme.primaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.NotificationsActive,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = stringResource(R.string.settings_auto_logging_title),
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = stringResource(R.string.settings_auto_logging_desc),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                            )
                                        }
                                    }
                                    AppSwitch(
                                        checked = autoLogEnabled,
                                        modifier = Modifier.testTag("AutoLoggingSwitch").semantics {
                                            contentDescription = context.getString(R.string.settings_auto_logging_title)
                                        },
                                        onCheckedChange = { checked ->
                                            val isGranted = androidx.core.app.NotificationManagerCompat.getEnabledListenerPackages(context)
                                                .contains(context.packageName)
                                            if (!isGranted) {
                                                openNotificationAccess()
                                            } else {
                                                InMemoryDatabase.updateNotificationLoggingEnabled(checked)
                                                autoLogEnabled = checked
                                            }
                                        }
                                    )
                                }

                                AutoLoggingPanel(autoLogEnabled, openNotificationAccess) {
                                    val selectedInstalledPackages = remember(installedPackages, selectedApps) {
                                        selectedApps.filter { it in installedPackages }.sorted()
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(1.dp)
                                            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))

                                    AutoLoggingAppsSummary(selectedInstalledPackages) {
                                        VibeHaptics.lightTick(view)
                                        showAppSelectionDialog = true
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))
                                InterceptedNotificationLogEntryCard(
                                    onClick = {
                                        VibeHaptics.selection(view)
                                        onOpenInterceptedNotifications()
                                    }
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                NotificationLocationSettingsCard()
                                Spacer(modifier = Modifier.height(14.dp))
                                MtrTransitSettingsCard()
                                Spacer(modifier = Modifier.height(14.dp))
                                com.example.vibefinance.ui.accounts.GoogleFinanceInterceptionToggleCard(
                                    openNotificationAccess = openNotificationAccess
                                )

                                // Custom Notification Templates
                                val templates by InMemoryDatabase.notificationTemplates.collectAsStateWithLifecycle()
                                if (templates.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(1.dp)
                                            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))

                                    Text(
                                        text = stringResource(R.string.vst_templates_title),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))

                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        templates.forEach { tmpl ->
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = MaterialTheme.colorScheme.surface,
                                                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = tmpl.name,
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                        Text(
                                                            text = if (tmpl.rawSample.isNotBlank()) tmpl.rawSample else tmpl.regexPattern,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    androidx.compose.material3.IconButton(
                                                        onClick = { VibeHaptics.warningAlert(view); InMemoryDatabase.deleteNotificationTemplate(tmpl.id) },
                                                        modifier = Modifier.size(32.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Close,
                                                            contentDescription = stringResource(R.string.btn_delete),
                                                            tint = MaterialTheme.colorScheme.error,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    SettingsSectionContainer(
                        title = stringResource(R.string.entry_settings_categories),
                        icon = Icons.Default.Category,
                        expanded = expandedSection == SettingsGroup.CATEGORIES.name,
                        onToggle = {
                            expandedSection = if (expandedSection == SettingsGroup.CATEGORIES.name) null else SettingsGroup.CATEGORIES.name
                        }
                    ) {
                        Text(stringResource(R.string.category_merge_settings_hint), style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(12.dp))
                        CompletePressFilledTonalButton(
                            onClick = { VibeHaptics.lightTick(view); showCategoryManager = true },
                            shapes = AppButtonDefaults.largeShapes(),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(
                                Icons.Default.Category,
                                null,
                                Modifier.size(20.dp).then(com.example.vibefinance.ui.components.LocalPostPressIconBounce.current)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.category_merge_title))
                        }
                    }

                    }
                    // ==========================================
                    // SECTION 4: BUDGET & PERIOD CONFIGURATION
                    // ==========================================
                    SettingsSectionContainer(
                        title = stringResource(R.string.settings_section_budget_mgmt),
                        icon = Icons.Filled.AccountBalanceWallet,
                        expanded = budgetConfigurationOnly || expandedSection == SettingsGroup.BUDGET.name,
                        showHeader = !budgetConfigurationOnly,
                        onToggle = {
                            expandedSection = if (expandedSection == SettingsGroup.BUDGET.name) null
                            else SettingsGroup.BUDGET.name
                        }
                    ) {
                        // Budget Limit Text Field
                        OutlinedTextField(
                            visualTransformation = if (com.example.vibefinance.ui.preferences.LocalExperience.current.hideAmounts)
                                androidx.compose.ui.text.input.PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,

                            value = budgetAmountText,
                            onValueChange = { budgetAmountText = it },
                            textStyle = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            prefix = {
                                Text(
                                    "HK$ ",
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                )
                            },
                            label = { Text(stringResource(R.string.settings_budget_limit_label)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // End Date Selector Button
                        val today = LocalDate.now()
                        val endLocalDate = selectedEndDateMillis?.let {
                            Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate()
                        }
                        val days = if (endLocalDate != null) {
                            (ChronoUnit.DAYS.between(today, endLocalDate) + 1).coerceAtLeast(1).toInt()
                        } else 0

                        val endTextFormatted = endLocalDate?.let {
                            val pattern = if (state.appLanguage == AppLanguage.TRADITIONAL_CHINESE ||
                                (state.appLanguage == AppLanguage.SYSTEM && Locale.getDefault().language == "zh")
                            ) "yyyy年M月d日" else "dd MMM yyyy"
                            it.format(DateTimeFormatter.ofPattern(pattern, Locale.getDefault()))
                        } ?: stringResource(R.string.settings_select_end_date)

                        val buttonText = if (days > 0 && endLocalDate != null) {
                            stringResource(R.string.settings_period_ends_format, endTextFormatted, days)
                        } else endTextFormatted

                        CompletePressButton(
                            onClick = { VibeHaptics.lightTick(view); onOpenDatePicker() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                contentColor = MaterialTheme.colorScheme.onSurface
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                            shapes = AppButtonDefaults.largeShapes(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            elevation = AppButtonDefaults.elevation(),
                        ) {
                            Icon(
                                imageVector = Icons.Default.DateRange,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp).then(com.example.vibefinance.ui.components.LocalPostPressIconBounce.current)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = buttonText,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Rollover Mode Selector
                        Text(
                            text = stringResource(R.string.settings_rollover_section_title),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.settings_rollover_section_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        // Rollover Option 1
                        val isDistribute = selectedRolloverMode == RolloverMode.DISTRIBUTE_EVENLY
                        RolloverOptionCard(
                            title = stringResource(R.string.settings_rollover_distribute_title),
                            desc = stringResource(R.string.settings_rollover_distribute_desc),
                            isSelected = isDistribute,
                            onClick = { selectedRolloverMode = RolloverMode.DISTRIBUTE_EVENLY }
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Rollover Option 2
                        val isAddNext = selectedRolloverMode == RolloverMode.ADD_TO_NEXT_DAY
                        RolloverOptionCard(
                            title = stringResource(R.string.settings_rollover_next_day_title),
                            desc = stringResource(R.string.settings_rollover_next_day_desc),
                            isSelected = isAddNext,
                            onClick = { selectedRolloverMode = RolloverMode.ADD_TO_NEXT_DAY }
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Start New Period Action Button
                        com.example.vibefinance.ui.components.CompletePressOutlinedButton(
                            onClick = {
                                VibeHaptics.lightTick(view)
                                onDismiss()
                                onOpenNewPeriod()
                            },
                            shapes = AppButtonDefaults.largeShapes(),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp).then(com.example.vibefinance.ui.components.LocalPostPressIconBounce.current)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.settings_btn_start_new_period),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    if (!budgetConfigurationOnly) {
                    // ==========================================
                    // SECTION 5: DATA & PRIVACY
                    // ==========================================
                    SettingsSectionContainer(
                        title = stringResource(R.string.settings_section_data_privacy),
                        icon = Icons.Filled.Security,
                        contentHorizontalPadding = 0.dp,
                        expanded = expandedSection == SettingsGroup.PRIVACY.name,
                        onToggle = {
                            expandedSection = if (expandedSection == SettingsGroup.PRIVACY.name) null
                            else SettingsGroup.PRIVACY.name
                        }
                    ) {
                        Column(Modifier.padding(horizontal = 12.dp)) {
                            com.example.vibefinance.ui.preferences.PrivacySettings(state, viewModel::dispatch)

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Security,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = stringResource(R.string.settings_privacy_badge),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )

                        Column(Modifier.padding(horizontal = 12.dp)) {
                            GoogleDriveSyncCard(
                                onLaunchSignIn = {
                                    googleSignInLauncher.launch(
                                        com.example.vibefinance.util.GoogleDriveSyncEngine.getSignInClient(context).signInIntent
                                    )
                                }
                            )
                            Spacer(modifier = Modifier.height(14.dp))

                            backupActions()
                            Spacer(modifier = Modifier.height(10.dp))

                            CompletePressFilledTonalButton(
                                onClick = {
                                    VibeHaptics.lightTick(view)
                                    launchFilePicker()
                                },
                                shapes = AppButtonDefaults.largeShapes(),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                    contentColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.UploadFile,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp).then(com.example.vibefinance.ui.components.LocalPostPressIconBounce.current)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.import_btn_select_file),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )

                        Column(Modifier.padding(horizontal = 12.dp)) {
                            com.example.vibefinance.ui.components.CompletePressOutlinedButton(
                                onClick = { VibeHaptics.warningAlert(view); showResetConfirmDialog = true },
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error
                                ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                                shapes = AppButtonDefaults.largeShapes(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp).then(com.example.vibefinance.ui.components.LocalPostPressIconBounce.current)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.settings_btn_reset_mock),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                    }

                    if (!budgetConfigurationOnly) {
                        com.example.vibefinance.ui.calendar.CalendarCashflowSettingsSection(
                            state = state,
                            expanded = expandedSection == SettingsGroup.CALENDAR_CASHFLOW.name,
                            onToggle = {
                                expandedSection = if (expandedSection == SettingsGroup.CALENDAR_CASHFLOW.name) null
                                else SettingsGroup.CALENDAR_CASHFLOW.name
                            }
                        )
                        com.example.vibefinance.ui.accounts.InvestmentQuoteSettingsSection(
                            expanded = expandedSection == SettingsGroup.INVESTMENT_QUOTES.name,
                            onToggle = {
                                expandedSection = if (expandedSection == SettingsGroup.INVESTMENT_QUOTES.name) null
                                else SettingsGroup.INVESTMENT_QUOTES.name
                            }
                        )
                        if (com.example.vibefinance.ui.common.PreferredFilePickerPrefs.hasAnySaved(context)) {
                            CompletePressTextButton(
                                onClick = {
                                    VibeHaptics.lightTick(view)
                                    com.example.vibefinance.ui.common.PreferredFilePickerPrefs.clear(context)
                                },
                                shapes = AppButtonDefaults.shapes(),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(stringResource(R.string.file_picker_reset_default))
                            }
                        }
                        IncomeReminderSettings(
                            expanded = expandedSection == SettingsGroup.INCOME_REMINDERS.name,
                            onToggle = {
                                expandedSection = if (expandedSection == SettingsGroup.INCOME_REMINDERS.name) null
                                else SettingsGroup.INCOME_REMINDERS.name
                            }
                        )
                        AboutUpdatesSection(
                            appPackage = appPackage,
                            expanded = expandedSection == SettingsGroup.ABOUT.name,
                            onToggle = {
                                expandedSection = if (expandedSection == SettingsGroup.ABOUT.name) null
                                else SettingsGroup.ABOUT.name
                            }
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.settings_about_app_info, appPackage.versionName.orEmpty()),
                            modifier = Modifier.align(Alignment.CenterHorizontally).padding(vertical = 12.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    }
                }
            }
        }
    }

    if (drawerState != null) {
        settingsContent()
    } else {
        AppModalBottomSheet(
            onDismissRequest = { dismissAfterSave() },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) { settingsContent() }
    }

    if (showPaletteSheet) {
        AppearancePickerSheet(
            state = state,
            onIntent = viewModel::dispatch,
            onDismiss = { showPaletteSheet = false }
        )
    }
}

private fun saveChanges(
    budgetAmountText: String,
    selectedEndDateMillis: Long?,
    budgetInfo: DailyBudgetInfo,
    selectedRolloverMode: RolloverMode,
    viewModel: FinanceViewModel
) {
    val amt = budgetAmountText.toDoubleOrNull()
    val end = selectedEndDateMillis
    if (amt != null && end != null) {
        val isAmountChanged = kotlin.math.abs(amt - budgetInfo.totalMonthlyBudget) > 0.001
        val isEndDateChanged = end != budgetInfo.endDate
        val isRolloverChanged = selectedRolloverMode != budgetInfo.rolloverMode

        if (isAmountChanged || isEndDateChanged || isRolloverChanged) {
            val finalStart = if (budgetInfo.startDate > 0L) {
                budgetInfo.startDate
            } else {
                LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
            }
            viewModel.dispatch(
                FinanceIntent.SetCustomPeriodBudget(
                    amount = amt,
                    startDate = finalStart,
                    endDate = end,
                    rolloverMode = selectedRolloverMode,
                    categoryBudgets = budgetInfo.categoryBudgets.associate { it.symbol.name to it.budgetAmount },
                    showToast = false
                )
            )
        }
    }
}

@Composable
internal fun SettingsSectionContainer(
    title: String,
    icon: ImageVector,
    expanded: Boolean,
    onToggle: () -> Unit,
    showHeader: Boolean = true,
    contentHorizontalPadding: Dp = 12.dp,
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    val headerInteraction = remember { MutableInteractionSource() }
    val pressProgress by rememberCompletePressProgress(headerInteraction)
    val corner by animateDpAsState(
        targetValue = if (expanded) 28.dp else 24.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "settingsSectionCorner"
    )
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "settingsSectionArrow"
    )
    val sectionColor by animateColorAsState(
        targetValue = if (expanded) MaterialTheme.colorScheme.surfaceContainer else
            lerp(MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.colorScheme.surfaceContainerLowest, 0.4f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "settingsSectionColor"
    )
    val stateLabel = stringResource(
        if (expanded) R.string.settings_section_expanded else R.string.settings_section_collapsed
    )
    // Keep the card outline and its bounded header ripple on the same press shape.
    val headerShape = completePressShape(
        resting = RoundedCornerShape(corner),
        pressed = RoundedCornerShape(16.dp),
        progress = pressProgress
    )
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = headerShape,
        color = sectionColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
    ) {
        Column {
            if (showHeader) Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(headerShape)
                    .semantics { stateDescription = stateLabel }
                    .clickable(
                        interactionSource = headerInteraction,
                        indication = ripple(bounded = true),
                        onClick = { VibeHaptics.toggle(view); onToggle() }
                    )
                    .heightIn(min = 72.dp)
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = rememberIconShape("settings.section.$title"),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Filled.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp).rotate(arrowRotation)
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(
                    expandFrom = Alignment.Top,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                ) + fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)),
                exit = shrinkVertically(
                    shrinkTowards = Alignment.Top,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                ) + fadeOut(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
            ) {
                Column(Modifier.padding(bottom = 16.dp, top = if (showHeader) 0.dp else 16.dp)) {
                    if (showHeader) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp),
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                    }
                    Column(Modifier.padding(horizontal = contentHorizontalPadding)) { content() }
                }
            }
        }
    }
}

@Composable
internal fun ThemeOptionCard(
    title: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val corner by animateDpAsState(
        targetValue = if (isSelected) SettingsTokens.OptionCardCornerSelected else SettingsTokens.OptionCardCornerUnselected,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "themeOptionCorner"
    )
    SettingsActionCard(
        onClick = onClick,
        shape = RoundedCornerShape(corner),
        color = if (isSelected) SettingsTokens.cardSurfaceSelected else SettingsTokens.cardSurface,
        border = if (isSelected) SettingsTokens.borderSelected() else SettingsTokens.borderUnselected(),
        modifier = modifier.heightIn(min = SettingsTokens.MinTouchTarget)
    ) {
        Column(
            modifier = Modifier.padding(vertical = SettingsTokens.CardPaddingVertical, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(SettingsTokens.VerticalIconToLabelGap))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun LanguageOptionCard(
    title: String,
    subtitle: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val corner by animateDpAsState(
        targetValue = if (isSelected) SettingsTokens.OptionCardCornerSelected else SettingsTokens.OptionCardCornerUnselected,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "languageOptionCorner"
    )
    SettingsActionCard(
        onClick = onClick,
        shape = RoundedCornerShape(corner),
        color = if (isSelected) SettingsTokens.cardSurfaceSelected else SettingsTokens.cardSurface,
        border = if (isSelected) SettingsTokens.borderSelected() else SettingsTokens.borderUnselected(),
        modifier = modifier.heightIn(min = SettingsTokens.MinTouchTarget)
    ) {
        Column(
            modifier = Modifier.padding(vertical = SettingsTokens.CardPaddingVertical, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            )
            Spacer(modifier = Modifier.height(SettingsTokens.LabelToSublabelGap))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun RolloverOptionCard(
    title: String,
    desc: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    SettingsActionCard(
        onClick = onClick,
        interactionSource = interaction,
        shape = RoundedCornerShape(SettingsTokens.OptionRowCorner),
        color = if (isSelected) SettingsTokens.cardSurfaceSelected else SettingsTokens.cardSurface,
        border = if (isSelected) SettingsTokens.borderSelected() else SettingsTokens.borderUnselected(),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = SettingsTokens.MinTouchTarget)
            .semantics {
                role = Role.RadioButton
                selected = isSelected
            }
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(
                selected = isSelected,
                onClick = null,
                interactionSource = interaction
            )
            Spacer(modifier = Modifier.width(SettingsTokens.HorizontalIconToTextGap))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(SettingsTokens.TitleToDescriptionGap))
                Text(
                    text = desc,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun InAppNotificationOverlayToggleCard() {
    val context = LocalContext.current
    val view = LocalView.current
    androidx.compose.runtime.LaunchedEffect(Unit) {
        com.example.vibefinance.service.NotificationOverlayQueue.initialize(context)
    }
    val overlayEnabled by com.example.vibefinance.service.NotificationOverlayQueue.enabled.collectAsStateWithLifecycle()

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("InAppNotificationOverlayToggleCard")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = stringResource(R.string.notif_overlay_settings_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.notif_overlay_settings_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            AppSwitch(
                checked = overlayEnabled,
                onCheckedChange = { checked ->
                    VibeHaptics.toggle(view)
                    com.example.vibefinance.service.NotificationOverlayQueue.setEnabled(context, checked)
                },
                modifier = Modifier.testTag("InAppNotificationOverlaySwitch")
            )
        }
    }
}

@Composable
private fun InterceptedNotificationLogEntryCard(
    onClick: () -> Unit
) {
    val context = LocalContext.current
    androidx.compose.runtime.LaunchedEffect(Unit) {
        com.example.vibefinance.service.InterceptedNotificationLog.initialize(context)
    }
    val entries by com.example.vibefinance.service.InterceptedNotificationLog.entries.collectAsStateWithLifecycle()

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("InterceptedNotificationsEntry")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.intercepted_log_entry_title),
                style = MaterialTheme.typography.titleSmall
            )
            Text(
                text = if (entries.isEmpty()) {
                    stringResource(R.string.intercepted_log_entry_empty)
                } else {
                    stringResource(R.string.intercepted_log_entry_desc, entries.size)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            CompletePressTextButton(
                onClick = onClick,
                shapes = AppButtonDefaults.largeShapes(),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(stringResource(R.string.intercepted_log_open))
            }
        }
    }
}
