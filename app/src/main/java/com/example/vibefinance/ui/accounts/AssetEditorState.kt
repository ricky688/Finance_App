package com.example.vibefinance.ui.accounts

import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.vibefinance.data.entity.AccountEntity
import com.example.vibefinance.data.entity.AccountType
import com.example.vibefinance.ui.AccountSaveResult
import com.example.vibefinance.ui.FinanceIntent
import com.example.vibefinance.ui.FinanceUiState
import java.util.UUID

@Stable
class AssetEditorState {
    var isOpen by mutableStateOf(false)
        private set

    var sessionId by mutableStateOf(UUID.randomUUID().toString())
        private set

    var accountId by mutableStateOf<Long?>(null)
        private set

    var overviewAccountId by mutableStateOf<Long?>(null)
        private set

    internal var requestedOverviewId by mutableStateOf<Long?>(null)
        private set

    var prefillAccount by mutableStateOf<AccountEntity?>(null)
        private set

    var originPaymentId by mutableStateOf<String?>(null)
        private set

    var originTab by mutableStateOf<String?>(null)
        private set

    var cardBounds by mutableStateOf<Rect?>(null)
        private set

    var isTransitionActive by mutableStateOf(false)
        internal set

    fun open(
        accountId: Long? = null,
        prefill: AccountEntity? = null,
        paymentId: String? = null,
        tab: String? = null,
        sourceBounds: Rect? = null,
    ) {
        if (accountId != overviewAccountId) overviewAccountId = null
        requestedOverviewId = null
        this.accountId = accountId
        prefillAccount = prefill
        originPaymentId = paymentId
        originTab = tab
        cardBounds = sourceBounds
        sessionId = UUID.randomUUID().toString()
        isOpen = true
    }

    fun close() {
        isOpen = false
        requestedOverviewId?.let { overviewAccountId = it }
        requestedOverviewId = null
    }

    fun showOverview(id: Long) {
        if (isOpen && accountId != id) {
            if (accountId != null) {
                requestedOverviewId = id
                return
            }
            close()
        }
        overviewAccountId = id
    }

    internal fun cancelOverviewRequest() {
        requestedOverviewId = null
    }

    fun closeOverview() {
        overviewAccountId = null
    }

    companion object {
        val Saver =
            listSaver<AssetEditorState, Any>(
                save = {
                    listOf(
                        it.isOpen,
                        it.sessionId,
                        it.accountId ?: -1L,
                        it.prefillAccount?.let(::encodeEditorAccount).orEmpty(),
                        it.originPaymentId.orEmpty(),
                        it.originTab.orEmpty(),
                        it.cardBounds?.let { r -> "${r.left},${r.top},${r.right},${r.bottom}" }.orEmpty(),
                        it.overviewAccountId ?: -1L,
                        it.requestedOverviewId ?: -1L,
                    )
                },
                restore = { saved ->
                    AssetEditorState().apply {
                        isOpen = saved[0] as Boolean
                        sessionId = saved[1] as String
                        accountId = (saved[2] as Long).takeIf { it >= 0 }
                        prefillAccount =
                            (saved[3] as String)
                                .takeIf { it.isNotEmpty() }
                                ?.let(::decodeEditorAccount)
                        originPaymentId = (saved[4] as String).takeIf { it.isNotEmpty() }
                        originTab = (saved[5] as String).takeIf { it.isNotEmpty() }
                        overviewAccountId = (saved.getOrNull(7) as? Long)?.takeIf { it >= 0L }
                        requestedOverviewId = (saved.getOrNull(8) as? Long)?.takeIf { it >= 0L }
                        if (saved.size > 6) {
                            cardBounds = (saved[6] as? String)?.takeIf { it.isNotEmpty() }?.split(",")?.let { parts ->
                                if (parts.size == 4) {
                                    val l = parts[0].toFloatOrNull()
                                    val t = parts[1].toFloatOrNull()
                                    val r = parts[2].toFloatOrNull()
                                    val b = parts[3].toFloatOrNull()
                                    if (l != null && t != null && r != null && b != null) {
                                        Rect(l, t, r, b)
                                    } else null
                                } else null
                            }
                        }
                    }
                },
            )
    }
}

@Composable
fun rememberAssetEditorState(): AssetEditorState =
    rememberSaveable(saver = AssetEditorState.Saver) { AssetEditorState() }

@Composable
internal fun AssetEditorHost(
    state: FinanceUiState,
    editorState: AssetEditorState,
    onIntent: (FinanceIntent) -> Unit,
    saveResult: AccountSaveResult? = null,
    onAccountCreated: ((AccountEntity) -> Unit)? = null,
    onDismissCreate: (() -> Unit)? = null,
    transition: Transition<Boolean> = updateTransition(editorState.isOpen, label = "Asset editor"),
    /** Large screens: render inside the Assets right pane, without the window scrim. */
    inPane: Boolean = false,
    onViewAccountHistory: ((Long) -> Unit)? = null,
    draft: AssetEditorDraft? = rememberAssetEditorDraft(state, editorState),
) {
    val sessionId = editorState.sessionId
    val overview = state.accounts.firstOrNull { it.id == editorState.overviewAccountId }
    val morphOverview = !inPane && overview != null
    val editor: @Composable () -> Unit = {
        DisposableEffect(transition.currentState, transition.targetState) {
            editorState.isTransitionActive = transition.currentState || transition.targetState
            onDispose {
                editorState.isTransitionActive = false
            }
        }

        val minimalMotion = com.example.vibefinance.ui.preferences.LocalExperience.current.motion ==
            com.example.vibefinance.ui.preferences.MotionLevel.MINIMAL
        val alphaState = transition.animateFloat(
            transitionSpec = {
                if (minimalMotion) androidx.compose.animation.core.snap()
                else com.example.vibefinance.theme.VibeMotion.defaultEffects()
            },
            label = "editorAlpha"
        ) { open ->
            if (open) 1f else 0f
        }
        val slideState = transition.animateFloat(
            transitionSpec = {
                if (minimalMotion) androidx.compose.animation.core.snap()
                else com.example.vibefinance.theme.VibeMotion.defaultSpatial()
            },
            label = "editorSlide"
        ) { open ->
            if (open) 0f else 1f
        }
        val isTransitionRunning = transition.currentState != transition.targetState

        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (inPane || morphOverview) Modifier
                    else Modifier.graphicsLayer {
                        alpha = alphaState.value.coerceIn(0f, 1f)
                        translationY = if (minimalMotion) 0f else slideState.value * 32.dp.toPx()
                    }
                )
        ) {
            key(sessionId) {
                AssetEditorScreen(
                    draft = draft,
                    state = state,
                    editorState = editorState,
                    onIntent = onIntent,
                    saveResult = saveResult,
                    onAccountCreated = onAccountCreated,
                    onDismissCreate = onDismissCreate,
                    transition = transition,
                    isTransitionRunning = isTransitionRunning,
                    inPane = inPane,
                )
            }
        }
    }
    if (!inPane && overview != null) {
        var showStatementForOverview by remember(overview.id) { mutableStateOf(false) }
        AssetOverviewDialog(
            account = overview,
            editing = editorState.isOpen && editorState.accountId == overview.id,
            editor = editor,
            transactions = state.transactions,
            hideAmounts = state.hideAmounts,
            onClose = editorState::closeOverview,
            onEdit = { if (!editorState.isOpen) editorState.open(accountId = overview.id) },
            onHistory = onViewAccountHistory?.let { showHistory ->
                {
                    editorState.closeOverview()
                    showHistory(overview.id)
                }
            },
            onShowStatement = if (overview.type == AccountType.CC) {
                { showStatementForOverview = true }
            } else null,
        )
        if (showStatementForOverview && overview.type == AccountType.CC) {
            StatementCycleSheet(
                account = overview,
                transactions = state.transactions,
                hideAmounts = state.hideAmounts,
                onDismiss = { showStatementForOverview = false },
                onSetOffset = { tx, offset -> onIntent(FinanceIntent.SetStatementCycleOffset(tx, offset)) },
                onBatchSetOffsets = { updates -> onIntent(FinanceIntent.BatchSetStatementCycleOffsets(updates, silentToast = true)) },
            )
        }
    } else if (transition.currentState || transition.targetState) {
        editor()
    }
}

// Saved UI state only; no financial storage or backup schema changes.
internal fun encodeEditorAccount(account: AccountEntity): String =
    org.json
        .JSONObject()
        .apply {
            put("id", account.id)
            put("name", account.name)
            put("nickname", account.nickname ?: org.json.JSONObject.NULL)
            put("type", account.type.name)
            put("balance", account.balance)
            put("icon", account.icon)
            put("creditLimit", account.creditLimit ?: org.json.JSONObject.NULL)
            put("billingDate", account.billingDate ?: org.json.JSONObject.NULL)
            put("paymentDate", account.paymentDate ?: org.json.JSONObject.NULL)
            put("paymentDeadline", account.paymentDeadline ?: org.json.JSONObject.NULL)
            put("cardTheme", account.cardTheme ?: org.json.JSONObject.NULL)
            put("accentColorKey", account.accentColorKey ?: org.json.JSONObject.NULL)
            put("cardLast4", account.cardLast4 ?: org.json.JSONObject.NULL)
            put("cardProtocol", account.cardProtocol ?: org.json.JSONObject.NULL)
            put("cardIssuer", account.cardIssuer ?: org.json.JSONObject.NULL)
            put("cardPattern", account.cardPattern ?: org.json.JSONObject.NULL)
            put("cardImageUri", account.cardImageUri ?: org.json.JSONObject.NULL)
            put(
                "customImageAspectRatio",
                account.customImageAspectRatio ?: org.json.JSONObject.NULL,
            )
            put("cardBgOffsetX", account.cardBgOffsetX)
            put("cardBgOffsetY", account.cardBgOffsetY)
            put("cardBgScale", account.cardBgScale)
            put("minSpendThreshold", account.minSpendThreshold ?: org.json.JSONObject.NULL)
            put("linkedAppPackage", account.linkedAppPackage ?: org.json.JSONObject.NULL)
            put("notificationAliases", account.notificationAliases ?: org.json.JSONObject.NULL)
        }
        .toString()

internal fun decodeEditorAccount(value: String): AccountEntity {
    val json = org.json.JSONObject(value)
    return AccountEntity(
        id = json.getLong("id"),
        name = json.getString("name"),
        nickname = if (json.isNull("nickname")) null else json.getString("nickname"),
        type = AccountType.valueOf(json.getString("type")),
        balance = json.getDouble("balance"),
        icon = json.getString("icon"),
        creditLimit = if (json.isNull("creditLimit")) null else json.getDouble("creditLimit"),
        billingDate = if (json.isNull("billingDate")) null else json.getInt("billingDate"),
        paymentDate = if (json.isNull("paymentDate")) null else json.getInt("paymentDate"),
        paymentDeadline =
            if (json.isNull("paymentDeadline")) null else json.getInt("paymentDeadline"),
        cardTheme = if (json.isNull("cardTheme")) null else json.getString("cardTheme"),
        accentColorKey =
            if (json.isNull("accentColorKey")) null else json.getString("accentColorKey"),
        cardLast4 = if (json.isNull("cardLast4")) null else json.getString("cardLast4"),
        cardProtocol = if (json.isNull("cardProtocol")) null else json.getString("cardProtocol"),
        cardIssuer = if (json.isNull("cardIssuer")) null else json.getString("cardIssuer"),
        cardPattern = if (json.isNull("cardPattern")) null else json.getString("cardPattern"),
        cardImageUri = if (json.isNull("cardImageUri")) null else json.getString("cardImageUri"),
        customImageAspectRatio =
            if (json.isNull("customImageAspectRatio")) null
            else json.getString("customImageAspectRatio"),
        cardBgOffsetX = json.getDouble("cardBgOffsetX").toFloat(),
        cardBgOffsetY = json.getDouble("cardBgOffsetY").toFloat(),
        cardBgScale = json.getDouble("cardBgScale").toFloat(),
        minSpendThreshold =
            if (json.isNull("minSpendThreshold")) null else json.getDouble("minSpendThreshold"),
        linkedAppPackage =
            if (json.isNull("linkedAppPackage")) null else json.getString("linkedAppPackage"),
        notificationAliases =
            if (json.isNull("notificationAliases")) null else json.getString("notificationAliases"),
    )
}
