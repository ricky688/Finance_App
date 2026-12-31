package com.example.vibefinance.ui.accounts

import android.graphics.Color as AndroidColor
import android.os.Build
import android.view.ViewGroup
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.luminance
import com.example.vibefinance.theme.LocalIsDarkTheme
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.example.vibefinance.R
import com.example.vibefinance.data.entity.AccountEntity
import com.example.vibefinance.data.entity.AccountType
import com.example.vibefinance.data.entity.TransactionEntity
import com.example.vibefinance.theme.VibeMotion
import com.example.vibefinance.ui.components.AppButtonDefaults
import com.example.vibefinance.ui.components.CompletePressButton
import com.example.vibefinance.ui.components.CompletePressTextButton
import com.example.vibefinance.ui.motion.ExpressiveSharedTransitionRoot
import com.example.vibefinance.ui.motion.LocalIsSharedTargetPage
import com.example.vibefinance.ui.motion.LocalSharedContentScope
import com.example.vibefinance.ui.motion.sharedTransitionBounds
import com.example.vibefinance.ui.preferences.LocalExperience
import com.example.vibefinance.ui.preferences.MotionLevel
import java.util.Locale

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalSharedTransitionApi::class,
)
@Composable
internal fun AssetOverviewDialog(
    account: AccountEntity,
    transactions: List<TransactionEntity>,
    hideAmounts: Boolean,
    editing: Boolean,
    editor: @Composable () -> Unit,
    onClose: () -> Unit,
    onEdit: () -> Unit,
    onHistory: (() -> Unit)?,
    onShowStatement: (() -> Unit)? = null,
) {
    val minimal = LocalExperience.current.motion == MotionLevel.MINIMAL
    val isDark = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.surface.luminance() < 0.5f)
    BasicAlertDialog(
        onDismissRequest = { if (!editing) onClose() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = !editing,
            dismissOnClickOutside = !editing,
        ),
    ) {
        val dialogView = LocalView.current
        SideEffect {
            val window = (dialogView.parent as? DialogWindowProvider)?.window
            if (window != null) {
                WindowCompat.setDecorFitsSystemWindows(window, false)
                window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
                @Suppress("DEPRECATION")
                window.clearFlags(
                    WindowManager.LayoutParams.FLAG_DIM_BEHIND or
                        WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS or
                        WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION
                )
                @Suppress("DEPRECATION")
                window.statusBarColor = AndroidColor.TRANSPARENT
                @Suppress("DEPRECATION")
                window.navigationBarColor = AndroidColor.TRANSPARENT
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    @Suppress("DEPRECATION")
                    window.isStatusBarContrastEnforced = false
                    window.isNavigationBarContrastEnforced = false
                }
                val attrs = window.attributes
                var attrsChanged = false
                if (attrs.dimAmount != 0f) {
                    attrs.dimAmount = 0f
                    attrsChanged = true
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    if (attrs.layoutInDisplayCutoutMode != WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS) {
                        attrs.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                        attrsChanged = true
                    }
                    if (attrs.fitInsetsTypes != 0) {
                        attrs.fitInsetsTypes = 0
                        attrsChanged = true
                    }
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    if (attrs.layoutInDisplayCutoutMode != WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES) {
                        attrs.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                        attrsChanged = true
                    }
                }
                if (attrsChanged) {
                    window.attributes = attrs
                }
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !isDark
                    isAppearanceLightNavigationBars = !isDark
                }
            }
        }
        // Keep the dialog window full-size in both stages so WindowManager never resizes or
        // shifts status-bar insets mid-transition, and keep the editor Box at full-screen
        // bounds from frame 1 (no remeasure = true wrapper fighting Scaffold/TopAppBar).
        ExpressiveSharedTransitionRoot {
            AnimatedContent(
                targetState = editing,
                contentAlignment = Alignment.Center,
                transitionSpec = {
                    if (minimal) EnterTransition.None togetherWith ExitTransition.None
                    else fadeIn(VibeMotion.defaultEffects()) togetherWith fadeOut(VibeMotion.fastEffects())
                },
                label = "Asset overview and editor",
            ) { showEditor ->
                CompositionLocalProvider(
                    LocalSharedContentScope provides this,
                    LocalIsSharedTargetPage provides (showEditor == editing),
                ) {
                    if (showEditor) {
                        Box(Modifier.fillMaxSize()) { editor() }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f))
                                .pointerInput(Unit) { detectTapGestures { onClose() } },
                            contentAlignment = Alignment.Center,
                        ) {
                            Surface(
                                modifier = Modifier
                                    .windowInsetsPadding(WindowInsets.safeDrawing)
                                    .padding(20.dp)
                                    .widthIn(max = 420.dp)
                                    .fillMaxWidth()
                                    .pointerInput(Unit) { detectTapGestures { } }
                                    .testTag("AssetOverviewDialog"),
                                shape = RoundedCornerShape(32.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                            ) {
                                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    AssetOverviewSummary(
                                        account, transactions, hideAmounts,
                                        Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                                        onShowStatement = onShowStatement,
                                    )
                                    FlowRow(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                                    ) {
                                        if (onHistory != null) {
                                            CompletePressTextButton(onClick = onHistory, modifier = Modifier.heightIn(min = 48.dp)) {
                                                Text(stringResource(R.string.assets_view_history))
                                            }
                                        }
                                        CompletePressTextButton(
                                            onClick = onClose,
                                            modifier = Modifier.heightIn(min = 48.dp).testTag("AssetOverviewClose"),
                                        ) {
                                            Text(stringResource(R.string.btn_close))
                                        }
                                        CompletePressButton(
                                            onClick = onEdit,
                                            modifier = Modifier.heightIn(min = 48.dp).testTag("AssetOverviewEdit"),
                                            shapes = AppButtonDefaults.shapes(),
                                        ) { Text(stringResource(R.string.btn_edit)) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
internal fun AssetOverviewSummary(
    account: AccountEntity,
    transactions: List<TransactionEntity>,
    hideAmounts: Boolean,
    modifier: Modifier = Modifier,
    onShowStatement: (() -> Unit)? = null,
) {
    val amountsHidden = hideAmounts || LocalExperience.current.hideAmounts
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AssetCardItem(
            account = account,
            onClick = null,
            modifier = if (LocalExperience.current.motion == MotionLevel.MINIMAL) Modifier
                else Modifier.sharedTransitionBounds(
                    key = "asset-identity:${account.id}",
                    boundsTransform = BoundsTransform { _, _ -> VibeMotion.slowEffects() },
                ),
            fillWidth = true,
            elevation = 0.dp,
            hideAmounts = amountsHidden,
        )
        if (account.type == AccountType.CC) {
            account.creditLimit?.takeIf { it > 0.0 }?.let { limit ->
                val amount = if (amountsHidden) "••••" else String.format(Locale.US, "$%,.2f", limit)
                Text("${stringResource(R.string.ah_credit_limit_amount)} $amount", style = MaterialTheme.typography.bodyMedium)
            }
            CreditCardCycleBadges(account, transactions, onShowStatement = onShowStatement, showAmounts = !amountsHidden)
        }
    }
}
