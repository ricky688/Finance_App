package com.example.vibefinance.ui.main

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.vibefinance.data.entity.AccountEntity
import com.example.vibefinance.data.entity.AccountType
import com.example.vibefinance.data.entity.TransactionEntity
import com.example.vibefinance.ui.FinanceUiState
import com.example.vibefinance.ui.accounts.AccountsScreen
import com.example.vibefinance.ui.accounts.rememberAssetEditorState
import com.example.vibefinance.ui.history.HistoryScreen
import com.example.vibefinance.ui.history.TransactionDetailPage
import com.example.vibefinance.ui.home.SpendsCalendar
import com.example.vibefinance.ui.preferences.ExperiencePreferences
import com.example.vibefinance.ui.preferences.LocalExperience
import com.example.vibefinance.ui.preferences.MotionLevel
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class LargeScreenAdaptivePolishTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun wideSpendsCalendarDisplaysCurrentAndUpcomingMonthSideBySide() {
        var widthDp by mutableStateOf(800)
        rule.setContent {
            CompositionLocalProvider(
                LocalExperience provides ExperiencePreferences(motion = MotionLevel.MINIMAL)
            ) {
                MaterialTheme {
                    Box(Modifier.requiredSize(widthDp.dp, 900.dp)) {
                        SpendsCalendar(state = FinanceUiState(isLoading = false, budgetInfo = null))
                    }
                }
            }
        }
        rule.waitForIdle()

        rule.onNodeWithTag("CalendarDualMonthRow", useUnmergedTree = true).assertIsDisplayed()
        rule.onNodeWithTag("CalendarUpcomingMonth", useUnmergedTree = true).assertIsDisplayed()
        val currentMonthDay = LocalDate.now().withDayOfMonth(1)
        val upcomingMonthDay = YearMonth.now().plusMonths(1).atDay(1)
        val currBounds = rule.onNodeWithTag("CalendarDay_$currentMonthDay", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val nextBounds = rule.onNodeWithTag("CalendarDay_$upcomingMonthDay", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Upcoming month ($nextBounds) must sit to the right of current month ($currBounds)",
            nextBounds.left > currBounds.right
        )

        // Compact width keeps single-column calendar
        rule.runOnIdle { widthDp = 340 }
        rule.waitForIdle()
        rule.onNodeWithTag("CalendarDualMonthRow", useUnmergedTree = true).assertDoesNotExist()
        rule.onNodeWithTag("CalendarUpcomingMonth", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun wideHistoryOpensAddPaneByDefaultWhenEmpty() {
        var historyDefaultOpened by mutableStateOf(false)

        rule.setContent {
            CompositionLocalProvider(
                LocalDensity provides Density(0.25f, 1f),
                LocalMainWindowWidth provides 1100.dp,
                LocalExperience provides ExperiencePreferences(motion = MotionLevel.MINIMAL)
            ) {
                MaterialTheme {
                    Box(Modifier.requiredSize(1000.dp, 800.dp)) {
                        HistoryScreen(
                            state = FinanceUiState(isLoading = false),
                            onIntent = {},
                            onRequestDefaultAddPane = { historyDefaultOpened = true }
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
        assertTrue("History dual pane should trigger default add pane when nothing is selected", historyDefaultOpened)
    }

    @Test
    fun wideAssetsOpensAddPaneByDefaultWhenEmpty() {
        var assetsOpened by mutableStateOf(false)

        rule.setContent {
            CompositionLocalProvider(
                LocalDensity provides Density(0.25f, 1f),
                LocalMainWindowWidth provides 1100.dp,
                LocalExperience provides ExperiencePreferences(motion = MotionLevel.MINIMAL)
            ) {
                MaterialTheme {
                    val editorState = rememberAssetEditorState()
                    assetsOpened = editorState.isOpen
                    Box(Modifier.requiredSize(1000.dp, 800.dp)) {
                        AccountsScreen(
                            state = FinanceUiState(
                                isLoading = false,
                                accounts = listOf(AccountEntity(id = 1L, name = "Bank", type = AccountType.BANK, balance = 100.0, icon = "bank"))
                            ),
                            onIntent = {},
                            editorState = editorState,
                            renderEditor = false,
                            editorPane = { Box(Modifier.fillMaxSize()) }
                        )
                    }
                }
            }
        }
        rule.waitUntil(5_000) { assetsOpened }
        assertTrue("Assets dual pane should auto-open add editor by default", assetsOpened)
    }

    @Test
    fun embeddedTransactionDetailPageUsesEnlargedMapAndAccessibleButtonTargets() {
        val tx = TransactionEntity(
            id = 42L,
            amount = 95.0,
            category = "Food",
            accountId = 1L,
            timestamp = System.currentTimeMillis(),
            description = "Lunch",
            latitude = 22.2819,
            longitude = 114.1589,
            locationName = "Central, Hong Kong"
        )
        rule.setContent {
            CompositionLocalProvider(
                LocalDensity provides Density(1f, 1f),
                LocalExperience provides ExperiencePreferences(motion = MotionLevel.MINIMAL)
            ) {
                MaterialTheme {
                    Box(Modifier.requiredSize(600.dp, 900.dp)) {
                        TransactionDetailPage(
                            transaction = tx,
                            accounts = listOf(AccountEntity(id = 1L, name = "Bank", type = AccountType.BANK, balance = 100.0, icon = "bank")),
                            embedded = true,
                            editing = false,
                            editUi = null,
                            onClose = {},
                            onEdit = {},
                            onCancelEdit = {},
                            onDelete = {},
                            onOpenFullScreenMap = {}
                        )
                    }
                }
            }
        }
        rule.waitUntil(5_000) {
            rule.onAllNodesWithTag("OsmMapPreviewContainer").fetchSemanticsNodes().isNotEmpty()
        }

        rule.onNodeWithTag("OsmMapPreviewContainer").assertHeightIsAtLeast(260.dp)
        rule.onNodeWithTag("OpenFullScreenOsmButton").assertHeightIsAtLeast(48.dp)
    }
}
