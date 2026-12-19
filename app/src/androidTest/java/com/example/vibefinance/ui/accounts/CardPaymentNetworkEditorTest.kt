package com.example.vibefinance.ui.accounts

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp
import com.example.vibefinance.ui.main.LocalMainWindowWidth
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.vibefinance.R
import com.example.vibefinance.data.entity.AccountEntity
import com.example.vibefinance.data.entity.AccountType
import com.example.vibefinance.ui.AccountSaveResult
import com.example.vibefinance.ui.FinanceIntent
import com.example.vibefinance.ui.FinanceUiState
import java.util.concurrent.CopyOnWriteArrayList
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Card Design and its payment-network menu were explored with ARTEMIS on Waydroid first. */
@RunWith(AndroidJUnit4::class)
class CardPaymentNetworkEditorTest {
    @get:Rule val rule = createComposeRule()

    @Test
    fun unionPayAndJcb_saveAndReopenWithTheNetworkSelected_withoutAnIssuerEditor() {
        val bank = AccountEntity(
            id = 701,
            name = "Network editor bank fixture",
            type = AccountType.BANK,
            balance = 500.0,
            icon = "bank"
        )
        val initialCard = AccountEntity(
            id = 702,
            name = CARD_NAME,
            type = AccountType.CC,
            balance = 125.0,
            icon = "cc",
            creditLimit = 5000.0,
            cardProtocol = "visa",
            cardIssuer = "hsbc"
        )
        var state by mutableStateOf(FinanceUiState(isLoading = false, accounts = listOf(bank, initialCard)))
        var saveResult by mutableStateOf<AccountSaveResult?>(null)
        val savedCards = CopyOnWriteArrayList<AccountEntity>()
        rule.setContent {
            // This fixture verifies the compact dialog, even on a tablet test host.
            CompositionLocalProvider(LocalMainWindowWidth provides 390.dp) {
                MaterialTheme {
                    AccountsScreen(
                        state = state, saveResult = saveResult,
                        onIntent = { intent ->
                            if (intent is FinanceIntent.SaveAccount) {
                                savedCards += intent.account
                                saveResult = AccountSaveResult.Saved(intent.editorRequestId!!, intent.account)
                                state = state.copy(accounts = state.accounts.map { account ->
                                    if (account.id == intent.account.id) intent.account else account
                                })
                            }
                        }
                    )
                }
            }
        }

        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val protocolLabel = context.getString(R.string.ah_protocol)
        val issuerLabel = context.getString(R.string.ah_issuer)
        val editorTitle = context.getString(R.string.ah_modify_account, CARD_NAME)
        // Read-only Material text fields may omit SetText, but still expose EditableText.
        // Both alternatives identify the field rather than its repeated section heading.
        val protocolField = hasText(protocolLabel) and (
            hasSetTextAction() or SemanticsMatcher.keyIsDefined(SemanticsProperties.EditableText)
        )

        fun waitFor(matcher: SemanticsMatcher) {
            rule.waitUntil(TIMEOUT_MILLIS) {
                rule.onAllNodes(matcher).fetchSemanticsNodes().size == 1
            }
        }

        fun openCardDesign(expectedNetwork: String) {
            waitFor(hasTestTag("AssetsList"))
            // LazyColumn must compose a card below the bank before its name can be clicked.
            rule.onNodeWithTag("AssetsList").performScrollToNode(hasText(CARD_NAME))
            rule.onNodeWithText(CARD_NAME).performScrollTo().performClick()
            rule.onNodeWithTag("AssetOverviewEdit").performClick()
            waitFor(hasText(editorTitle))
            rule.onNodeWithTag("AssetEditorTab:SETTINGS").performClick()
            waitFor(protocolField)
            rule.onNode(protocolField).performScrollTo()
                .assertIsDisplayed().assertTextContains(expectedNetwork)
            rule.onNodeWithText(issuerLabel, useUnmergedTree = true).assertDoesNotExist()
        }

        fun waitForEditorToClose() {
            rule.waitUntil(TIMEOUT_MILLIS) {
                rule.onAllNodesWithText(editorTitle).fetchSemanticsNodes().isEmpty()
            }
        }

        openCardDesign("Visa")
        listOf("UnionPay" to "unionpay", "JCB" to "jcb").forEachIndexed { index, (label, canonical) ->
            rule.onNode(protocolField).performClick()
            waitFor(hasText(label) and hasClickAction())
            rule.onNode(hasText(label) and hasClickAction()).assertIsDisplayed().performClick()
            rule.onNode(protocolField).assertTextContains(label)
            rule.onNodeWithTag("AssetEditorSave").assertIsDisplayed().performClick()
            rule.waitUntil(TIMEOUT_MILLIS) { savedCards.size == index + 1 }
            val saved = savedCards[index]
            assertEquals(initialCard.id, saved.id)
            assertEquals(canonical, saved.cardProtocol)
            assertEquals("Legacy issuer data must survive removal of its editor", initialCard.cardIssuer, saved.cardIssuer)
            assertEquals(initialCard.balance, saved.balance, 0.0)
            assertEquals(bank, state.accounts.first { it.id == bank.id })
            waitForEditorToClose()
            rule.onNodeWithTag("AssetOverviewClose").performClick()
            openCardDesign(label)
        }

        // End the regression without leaving an open editor or issuing an extra save.
        rule.onNodeWithTag("AssetEditorCancel").performClick()
        waitForEditorToClose()
        assertEquals(2, savedCards.size)
    }

    private companion object {
        const val CARD_NAME = "Payment network card fixture"
        const val TIMEOUT_MILLIS = 5_000L
    }
}
