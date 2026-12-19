package com.example.vibefinance.ui.accounts

import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.vibefinance.data.entity.AccountEntity
import com.example.vibefinance.data.entity.AccountType
import com.example.vibefinance.data.investment.InvestmentHolding
import com.example.vibefinance.ui.FinanceUiState
import java.util.Locale

/** The form outlives the dialog, list-detail scene and right pane that present it. */
@Stable
internal class AssetEditorDraft(
    val openingAccount: AccountEntity?,
    val baseline: MutableState<String?>,
    val editorScrollState: androidx.compose.foundation.ScrollState,
    val appearanceScrollState: androidx.compose.foundation.ScrollState,
    val settingsScrollState: androidx.compose.foundation.ScrollState,
    val section: MutableState<AssetEditorSectionTab>,
    val quickAdjustExpanded: MutableState<Boolean>,
    val holdingsExpanded: MutableState<Boolean>,
    val holdingsChanged: MutableState<Boolean>,
    val showDeleteConfirmDialog: MutableState<Boolean>,
    val nameText: MutableState<String>,
    val nicknameText: MutableState<String>,
    val typeState: MutableState<AccountType>,
    val originalBalance: MutableState<Double?>,
    val balanceText: MutableState<String>,
    val quickAdjustAmountText: MutableState<String>,
    val creditLimitText: MutableState<String>,
    val billingDateText: MutableState<String>,
    val paymentDateText: MutableState<String>,
    val paymentDeadlineText: MutableState<String>,
    val selectedCardTheme: MutableState<String>,
    val selectedAccentColorKey: MutableState<String?>,
    val selectedLinkedAppPackage: MutableState<String?>,
    val showAppPickerDialog: MutableState<Boolean>,
    val cardLast4Text: MutableState<String>,
    val notificationAliasesList: MutableState<List<String>>,
    val newAliasInput: MutableState<String>,
    val selectedCardProtocol: MutableState<String>,
    val selectedCardPattern: MutableState<String>,
    val selectedCardImageUri: MutableState<String>,
    val selectedAspectRatio: MutableState<String>,
    val selectedCardBgOffsetX: MutableState<Float>,
    val selectedCardBgOffsetY: MutableState<Float>,
    val selectedCardBgScale: MutableState<Float>,
    val cropSourcePath: MutableState<String?>,
    val showCropDialog: MutableState<Boolean>,
    val pendingSaveRequest: MutableState<String?>,
    val showDiscard: MutableState<Boolean>,
    val draftInvestmentHoldings: MutableState<List<InvestmentHolding>>,
)

@Composable
internal fun rememberAssetEditorDraft(state: FinanceUiState, editorState: AssetEditorState): AssetEditorDraft? {
    if (!editorState.isOpen && !editorState.isTransitionActive) return null
    val editingAccount = state.accounts.firstOrNull { it.id == editorState.accountId }
    if (editorState.accountId != null && editingAccount == null) return null
    val initialPrefillAccount = editorState.prefillAccount
    val hasSections = editingAccount != null
    return key(editorState.sessionId) {
        val openingAccountJson =
            rememberSaveable {
                (editingAccount ?: initialPrefillAccount)?.let(::encodeEditorAccount).orEmpty()
            }
        val openingAccount =
            remember(openingAccountJson) {
                openingAccountJson.takeIf { it.isNotEmpty() }?.let(::decodeEditorAccount)
            }
        AssetEditorDraft(
            openingAccount = openingAccount,
            baseline = rememberSaveable { mutableStateOf(null) },
            editorScrollState = rememberScrollState(),
            appearanceScrollState = rememberScrollState(),
            settingsScrollState = rememberScrollState(),
            section = rememberSaveable { mutableStateOf(AssetEditorSectionTab.DATA) },
            quickAdjustExpanded = rememberSaveable { mutableStateOf(false) },
            holdingsExpanded = rememberSaveable { mutableStateOf(false) },
            holdingsChanged = rememberSaveable { mutableStateOf(false) },
            showDeleteConfirmDialog = rememberSaveable { mutableStateOf(false) },
            nameText = rememberSaveable {
                mutableStateOf(openingAccount?.name ?: initialPrefillAccount?.name ?: "")
            },
            nicknameText = rememberSaveable {
                mutableStateOf(openingAccount?.nickname.orEmpty())
            },
            typeState = rememberSaveable {
                mutableStateOf(openingAccount?.type ?: initialPrefillAccount?.type ?: AccountType.BANK)
            },
            originalBalance = rememberSaveable {
                mutableStateOf(editingAccount?.balance)
            },
            balanceText = rememberSaveable {
                mutableStateOf(
                    openingAccount?.balance?.let(com.example.vibefinance.data.InMemoryDatabase::formatEditableMoney)
                        ?: "0"
                )
            },
            quickAdjustAmountText = rememberSaveable { mutableStateOf("") },
            creditLimitText = rememberSaveable {
                mutableStateOf(
                    openingAccount?.creditLimit?.let(com.example.vibefinance.data.InMemoryDatabase::formatEditableMoney)
                        ?: if (hasSections) "" else "5000"
                )
            },
            billingDateText = rememberSaveable {
                mutableStateOf(openingAccount?.billingDate?.toString().orEmpty())
            },
            paymentDateText = rememberSaveable {
                mutableStateOf(openingAccount?.paymentDate?.toString().orEmpty())
            },
            paymentDeadlineText = rememberSaveable {
                mutableStateOf(openingAccount?.paymentDeadline?.toString().orEmpty())
            },
            selectedCardTheme = rememberSaveable {
                mutableStateOf(openingAccount?.cardTheme ?: "default")
            },
            selectedAccentColorKey = rememberSaveable {
                mutableStateOf(
                    openingAccount?.accentColorKey?.takeIf {
                        it in setOf("primary", "secondary", "tertiary")
                    }
                )
            },
            selectedLinkedAppPackage = rememberSaveable {
                mutableStateOf(
                    openingAccount?.linkedAppPackage ?: initialPrefillAccount?.linkedAppPackage
                )
            },
            showAppPickerDialog = rememberSaveable { mutableStateOf(false) },
            cardLast4Text = rememberSaveable {
                mutableStateOf(openingAccount?.cardLast4 ?: initialPrefillAccount?.cardLast4 ?: "")
            },
            notificationAliasesList = rememberSaveable(
                stateSaver = listSaver<List<String>, String>(save = { it }, restore = { it.toList() }),
            ) {
                mutableStateOf(
                    openingAccount?.getNotificationAliasList()
                        ?: initialPrefillAccount?.getNotificationAliasList()
                        ?: emptyList()
                )
            },
            newAliasInput = rememberSaveable { mutableStateOf("") },
            selectedCardProtocol = rememberSaveable {
                mutableStateOf(
                    when (openingAccount?.cardProtocol?.lowercase(Locale.US)) {
                        "visa" -> "Visa"
                        "mastercard" -> "Mastercard"
                        "unionpay" -> "UnionPay"
                        "jcb" -> "JCB"
                        else -> "None"
                    }
                )
            },
            selectedCardPattern = rememberSaveable {
                mutableStateOf(
                    when (openingAccount?.cardPattern?.lowercase(Locale.US)) {
                        "cyber grid" -> "Cyber Grid"
                        "neon waves" -> "Neon Waves"
                        "geometric mesh" -> "Geometric Mesh"
                        else -> "None"
                    }
                )
            },
            selectedCardImageUri = rememberSaveable {
                mutableStateOf(openingAccount?.cardImageUri ?: "")
            },
            selectedAspectRatio = rememberSaveable {
                mutableStateOf(openingAccount?.customImageAspectRatio ?: "1.586:1")
            },
            selectedCardBgOffsetX = rememberSaveable {
                mutableStateOf(openingAccount?.cardBgOffsetX ?: 0f)
            },
            selectedCardBgOffsetY = rememberSaveable {
                mutableStateOf(openingAccount?.cardBgOffsetY ?: 0f)
            },
            selectedCardBgScale = rememberSaveable {
                mutableStateOf(openingAccount?.cardBgScale ?: 1f)
            },
            cropSourcePath = rememberSaveable { mutableStateOf<String?>(null) },
            showCropDialog = rememberSaveable { mutableStateOf(false) },
            pendingSaveRequest = rememberSaveable { mutableStateOf<String?>(null) },
            showDiscard = rememberSaveable { mutableStateOf(false) },
            draftInvestmentHoldings = rememberSaveable(
                stateSaver = Saver<List<InvestmentHolding>, ArrayList<InvestmentHolding>>(
                    save = { ArrayList(it) },
                    restore = { it.toList() },
                ),
            ) {
                mutableStateOf(
                    editingAccount?.id?.let {
                        com.example.vibefinance.data.investment.InvestmentHoldingsStore.holdingsForAccount(it)
                    } ?: emptyList()
                )
            },
        )
    }
}
