package com.example.vibefinance.ui.recurring

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.example.vibefinance.ui.main.LocalMainWindowWidth
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.example.vibefinance.R
import com.example.vibefinance.ui.FinanceUiState
import com.example.vibefinance.data.entity.AccountEntity
import com.example.vibefinance.data.entity.AccountType
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

/** Existing Recurring FAB/Add Subscription/Close paths explored with ARTEMIS and ADB. */
class SubscriptionEditorRestorationTest {
    @get:Rule val rule = createComposeRule()
    @Test fun resizingKeepsOneSubscriptionDraftAcrossAllThreeLayouts() {
        var width by mutableIntStateOf(390)
        val state = FinanceUiState(isLoading = false, accounts = listOf(
            AccountEntity(id = 1, name = "Bank", type = AccountType.BANK, balance = 1000.0, icon = "bank")
        ))
        rule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(0.5f), LocalMainWindowWidth provides width.dp) {
                MaterialTheme {
                    val editor = rememberSubscriptionEditorState()
                    LaunchedEffect(Unit) { editor.open() }
                    Box(Modifier.requiredSize(width.dp, 1000.dp)) {
                        RecurringScreen(state, { error("This draft must never be saved") }, editorState = editor)
                    }
                }
            }
        }
        rule.waitUntil(5000) { rule.onAllNodesWithTag("SubscriptionAmount").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithTag("SubscriptionAmount").performTextReplacement("88.50")
        rule.onNodeWithTag("SubscriptionName").performScrollTo().performTextReplacement("Music")
        for (size in listOf(1024, 700, 390)) {
            rule.runOnIdle { width = size }
            rule.waitForIdle()
            rule.onNodeWithTag(if (size < 600) "SubscriptionEntryScreen" else "SubscriptionEditorPane").assertExists()
            if (size == 1024) rule.onNodeWithTag("RecurringList").assertExists()
            if (size == 700) rule.onNodeWithTag("RecurringList").assertDoesNotExist()
            rule.onNodeWithTag("SubscriptionName").assertTextContains("Music")
            rule.onNodeWithTag("SubscriptionAmount").assertTextContains("88.50")
        }
    }

    @Test fun subscriptionDraftSurvivesRestorationAndCloseWithoutSaving() {
        val restorer = StateRestorationTester(rule)
        lateinit var editor: SubscriptionEditorState
        restorer.setContent {
            MaterialTheme {
                editor = rememberSubscriptionEditorState()
                Box(Modifier.fillMaxSize()) {
                    Box(Modifier.align(androidx.compose.ui.Alignment.BottomEnd).padding(16.dp).size(56.dp)
                        .testTag("OpenSubscriptionFab")
                        .clickable { editor.open() })
                    SubscriptionEntryHost(editor.isOpen, FinanceUiState(isLoading = false,
                        accounts = listOf(AccountEntity(id = 1, name = "Bank", type = AccountType.BANK, balance = 1000.0, icon = "bank"))), editor,
                        onIntent = { error("Memory-only fixture must not persist") })
                }
            }
        }
        rule.onNodeWithTag("OpenSubscriptionFab").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("SubscriptionEntryScreen").assertExists()
        rule.onNodeWithTag("SubscriptionAmount").performTextReplacement("88.50")
        rule.onNodeWithTag("SubscriptionName").performScrollTo().performTextReplacement("測試服務 🎵")
        restorer.emulateSavedInstanceStateRestore()
        rule.waitForIdle()
        rule.onNodeWithTag("SubscriptionEntryScreen").assertExists()
        rule.onNodeWithTag("SubscriptionName").assertTextContains("測試服務 🎵")
        rule.onNodeWithTag("SubscriptionAmount").assertTextContains("88.50")
        val close = InstrumentationRegistry.getInstrumentation().targetContext.getString(R.string.btn_close)
        rule.onNodeWithContentDescription(close).performClick()
        rule.waitUntil(5000) { rule.onAllNodesWithTag("SubscriptionEntryScreen").fetchSemanticsNodes().isEmpty() }
    }
}
