package com.example.vibefinance.ui.accounts

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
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
    BasicAlertDialog(
        onDismissRequest = { if (!editing) onClose() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = !editing,
            dismissOnClickOutside = !editing,
        ),
    ) {
        // A shared element cannot cross Android windows. Keep this dialog for both states.
        ExpressiveSharedTransitionRoot {
            AnimatedContent(
                targetState = editing,
                contentAlignment = Alignment.Center,
                transitionSpec = {
                    if (minimal) (EnterTransition.None togetherWith ExitTransition.None).using(null)
                    else (fadeIn(VibeMotion.defaultEffects()) togetherWith fadeOut(VibeMotion.fastEffects()))
                        .using(SizeTransform(clip = false) { _, _ -> VibeMotion.slowSpatial() })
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
                        Surface(
                            modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                                .padding(20.dp).widthIn(max = 420.dp).fillMaxWidth()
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
                else Modifier.sharedTransitionBounds("asset-identity:${account.id}"),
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
