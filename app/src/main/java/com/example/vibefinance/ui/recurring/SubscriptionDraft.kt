package com.example.vibefinance.ui.recurring

import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.vibefinance.data.entity.AccountEntity
import com.example.vibefinance.data.entity.AccountType
import com.example.vibefinance.data.entity.SubscriptionEntity
import com.example.vibefinance.ui.FinanceUiState

/** Owned by the editing session, above both the compact host and the detail pane. */
@Stable
class SubscriptionDraft internal constructor(
    val selectedCurrency: MutableState<String>,
    val selectedSheetTab: MutableState<Int>,
    val nameText: MutableState<String>,
    val amountText: MutableState<String>,
    val categoryText: MutableState<String>,
    val intervalText: MutableState<String>,
    val frequencyText: MutableState<String>,
    val accountIdText: MutableState<Long>,
    val nextPaymentDateState: MutableState<Long>,
    val isPaidState: MutableState<Boolean>,
    val isAutoPaidState: MutableState<Boolean>,
    val iconPackageNameState: MutableState<String?>,
    val billingChannelState: MutableState<String?>,
    val billingChannelCustomState: MutableState<String>,
    val installmentNameText: MutableState<String>,
    val installmentTotalAmountText: MutableState<String>,
    val installmentCategoryText: MutableState<String>,
    val installmentMonths: MutableState<Int>,
    val installmentAccountId: MutableState<Long>,
    val installmentFirstDueDate: MutableState<Long>,
)

@Composable
internal fun rememberSubscriptionDraft(state: FinanceUiState, editor: SubscriptionEditorState): SubscriptionDraft? {
    if (!editor.isOpen) return null
    return key(editor.sessionId) {
        val sub = editor.subscription ?: state.subscriptions.firstOrNull { it.id == editor.subscriptionId }
        val categories = remember(editor.sessionId) {
            resolveRecurringExpenseCategories(
                state.transactions, state.subscriptions, state.categoryLimits, state.categoryMergeRules,
                POPULAR_SUBSCRIPTION_PRESETS.map { it.category } + listOfNotNull(sub?.category, editor.initialPreset?.category)
            )
        }
        rememberSubscriptionFields(sub, editor.initialPreset, state.accounts, categories)
    }
}

@Composable
internal fun rememberSubscriptionFields(
    subscription: SubscriptionEntity?,
    initialPreset: SubscriptionPreset?,
    accounts: List<AccountEntity>,
    expenseCategories: List<String>,
): SubscriptionDraft {
    val defaultExpenseCategory = expenseCategories.firstOrNull() ?: "Food"
    val selectedCurrency = rememberSaveable { mutableStateOf("HKD") }
    val selectedSheetTab = rememberSaveable { mutableIntStateOf(0) }
    // --- Subscription Form State ---
    val nameText = rememberSaveable { mutableStateOf(subscription?.name ?: initialPreset?.name ?: "") }
    val amountText = rememberSaveable {
        val initialAmount = subscription?.amount ?: initialPreset?.defaultAmount
        mutableStateOf(
            initialAmount?.let(com.example.vibefinance.data.InMemoryDatabase::formatEditableMoney) ?: ""
        )
    }
    val categoryText = rememberSaveable {
        mutableStateOf(subscription?.category ?: initialPreset?.category ?: defaultExpenseCategory)
    }
    val intervalText = rememberSaveable { mutableStateOf((subscription?.interval ?: 1).toString()) }
    val frequencyText = rememberSaveable {
        mutableStateOf(subscription?.frequency ?: initialPreset?.frequency ?: "Monthly")
    }
    val accountIdText = rememberSaveable {
        val defaultAcc = accounts.firstOrNull()?.id ?: 0L
        mutableStateOf(subscription?.accountId ?: defaultAcc)
    }
    val nextPaymentDateState = rememberSaveable {
        mutableStateOf(subscription?.nextPaymentDate ?: (System.currentTimeMillis() + (7 * 24 * 60 * 60 * 1000L)))
    }
    val isPaidState = rememberSaveable {
        mutableStateOf(subscription?.isPaid ?: false)
    }
    val isAutoPaidState = rememberSaveable {
        mutableStateOf(subscription?.isAutoPaid ?: true)
    }
    val iconPackageNameState = rememberSaveable {
        mutableStateOf(subscription?.iconPackageName)
    }
    val billingChannelState = rememberSaveable {
        mutableStateOf(subscription?.billingChannel ?: initialPreset?.defaultBillingChannel?.name)
    }
    val billingChannelCustomState = rememberSaveable {
        mutableStateOf(subscription?.billingChannelCustom.orEmpty())
    }

    // --- Installment Form State ---
    val installmentNameText = rememberSaveable { mutableStateOf("") }
    val installmentTotalAmountText = rememberSaveable { mutableStateOf("") }
    val installmentCategoryText = rememberSaveable {
        mutableStateOf(
            expenseCategories.firstOrNull { it.equals("Shopping", ignoreCase = true) }
                ?: defaultExpenseCategory
        )
    }
    val installmentMonths = rememberSaveable { mutableIntStateOf(12) }
    val installmentAccountId = rememberSaveable {
        val defaultCc = accounts.firstOrNull { it.type == AccountType.CC }?.id ?: accounts.firstOrNull()?.id ?: 0L
        mutableLongStateOf(defaultCc)
    }
    val installmentFirstDueDate = rememberSaveable {
        mutableLongStateOf(System.currentTimeMillis())
    }
    return remember {
        SubscriptionDraft(
            selectedCurrency, selectedSheetTab, nameText, amountText, categoryText, intervalText,
            frequencyText, accountIdText, nextPaymentDateState, isPaidState, isAutoPaidState,
            iconPackageNameState, billingChannelState, billingChannelCustomState,
            installmentNameText, installmentTotalAmountText, installmentCategoryText, installmentMonths,
            installmentAccountId, installmentFirstDueDate
        )
    }
}
