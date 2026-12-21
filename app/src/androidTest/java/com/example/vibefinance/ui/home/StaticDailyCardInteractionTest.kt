@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.example.vibefinance.ui.home

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import com.example.vibefinance.data.entity.TransactionEntity
import org.junit.Assert.assertEquals
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.geometry.Offset
import kotlin.math.abs
import org.junit.Assert.assertTrue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.vibefinance.ui.FinanceUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Daily calendar and its controls explored on Waydroid with ARTEMIS; fixtures do not persist data. */
@RunWith(AndroidJUnit4::class)
class StaticDailyCardInteractionTest {
    @get:Rule val rule = createComposeRule()

    @Test fun trendKeepsTactilePressWithoutHoverAndModeButtonsRemainInteractive() {
        rule.setContent { MaterialTheme {
            DailySpendingLineChart(FinanceUiState(isLoading = false), Modifier.testTag("trend"))
        } }
        assertNoCardHover("trend")
        rule.onNodeWithTag("SpendingTrendMode_DAILY").assertHasClickAction().performClick()
        rule.onNodeWithTag("SpendingTrendMode_CUMULATIVE").assertHasClickAction().performClick()
    }

    @Test fun rhythmAndCalendarKeepTactilePressWithoutHoverAndSwitcherRemainsInteractive() {
        rule.setContent { MaterialTheme {
            SpendsCalendar(FinanceUiState(isLoading = false, budgetInfo =
                com.example.vibefinance.data.repository.DailyBudgetInfo(1000.0, 0.0, 1000.0, 100.0, 100.0, 10,
                    System.currentTimeMillis(), System.currentTimeMillis() + 86400000L)), Modifier.testTag("calendar"))
        } }
        assertNoCardHover("calendar")
        val context = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
        rule.onNodeWithText(context.getString(com.example.vibefinance.R.string.loc_month)).performClick()
        assertNoCardHover("calendar")
        rule.onNodeWithText(context.getString(com.example.vibefinance.R.string.loc_habit)).performClick()
        assertNoCardHover("calendar")
    }

    @Test fun informationalSpendingCardKeepsTactilePressWithoutHover() {
        rule.setContent { MaterialTheme {
            MinMaxSpentCard(isMin = true, spends = emptyList(), modifier = Modifier.testTag("minimum"))
        } }
        assertNoCardHover("minimum")
    }
    @Test fun lightCategoryAnalyticsOnlyHighlightsActionTargets() = verifyCategoryAnalytics(false)
    @Test fun darkCategoryAnalyticsOnlyHighlightsActionTargets() = verifyCategoryAnalytics(true)

    private fun verifyCategoryAnalytics(dark: Boolean) {
        val opened = mutableListOf<String>()
        rule.setContent { MaterialTheme(if (dark) darkColorScheme() else lightColorScheme()) {
            CategoryDonutChart(FinanceUiState(isLoading = false, transactions = listOf(
                TransactionEntity(id = 1, amount = 20.0, category = "Transport", accountId = 1, timestamp = System.currentTimeMillis()),
                TransactionEntity(id = 2, amount = 10.0, category = "Food", accountId = 1, timestamp = System.currentTimeMillis())
            )), onCategoryClick = { opened.add(it) })
        } }
        assertNoCardHover("DailyCategoryAnalyticsCard")
        rule.runOnIdle { assertTrue("Background press does not navigate", opened.isEmpty()) }
        val card = rule.onNodeWithTag("DailyCategoryAnalyticsCard")
        val before = card.captureToImage().toPixelMap()
        val title = rule.onNodeWithTag("DailyCategoryAnalyticsTitle", useUnmergedTree = true).assertIsEnabled()
        title.performMouseInput { enter(center) }
        rule.waitForIdle()
        val hovered = card.captureToImage().toPixelMap()
        assertTrue("Title hover must not tint the whole card", samePixel(before[before.width / 2, 10], hovered[hovered.width / 2, 10]))
        title.performMouseInput { click(); exit() }
        rule.runOnIdle { assertEquals(listOf("Transport"), opened) }
        val food = rule.onNodeWithTag("DailyCategoryAnalyticsItem_Food")
        fun rowFill(): Color {
            val pixels = food.captureToImage().toPixelMap()
            return pixels[pixels.width / 2, pixels.height / 8]
        }
        val initialFill = rowFill()
        food.performMouseInput { enter(center); click(); exit() }
        assertTrue("Selected row should be tinted", !samePixel(initialFill, rowFill()))
        food.assertIsSelected()
        rule.runOnIdle { assertEquals(listOf("Transport"), opened) }
        // Selection previews the amount. Only the heading opens the filtered history.
        title.performMouseInput { enter(center); click(); exit() }
        rule.runOnIdle { assertEquals(listOf("Transport", "Food"), opened) }
        food.performClick().assertIsNotSelected()
        val ring = rule.onNodeWithTag("DailyCategoryDonutRing", useUnmergedTree = true)
        ring.performTouchInput { click(Offset(width * .12f, height * .5f)) }
        food.assertIsSelected()
        val reset = rule.onNodeWithTag("DailyCategoryReset", useUnmergedTree = true)
        reset.performClick()
        food.assertIsNotSelected()
        reset.assertDoesNotExist()
        rule.waitUntil(2_000) { samePixel(initialFill, rowFill()) }
        food.performClick()
        rule.onNodeWithTag("DailyCategoryScope_1").performClick()
        food.assertIsNotSelected()
        rule.onNodeWithTag("DailyCategoryScope_1").assertIsSelected()
    }

    @Test fun selectingSixthSliceTemporarilyReplacesLastRow() {
        val rows = (1L..6L).map {
            TransactionEntity(id = it, amount = 10.0, category = "Group$it", accountId = 1,
                timestamp = System.currentTimeMillis())
        }
        rule.setContent { MaterialTheme {
            CategoryDonutChart(FinanceUiState(isLoading = false, transactions = rows))
        } }
        val fifth = rule.onNodeWithTag("DailyCategoryAnalyticsItem_Group5")
        val sixth = rule.onNodeWithTag("DailyCategoryAnalyticsItem_Group6")
        fifth.assertExists()
        sixth.assertDoesNotExist()
        val ring = rule.onNodeWithTag("DailyCategoryDonutRing", useUnmergedTree = true)
        ring.performTouchInput { click(Offset(width * .31f, height * .17f)) }
        sixth.assertIsSelected()
        fifth.assertDoesNotExist()
        ring.performTouchInput { click(center) }
        fifth.assertExists()
        sixth.assertDoesNotExist()
        val context = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
        rule.onNodeWithText(context.getString(com.example.vibefinance.R.string.analytics_total_spending)).assertExists()
    }

    @Test fun emptyCategoryAnalyticsKeepsTactilePressWithoutNavigation() {
        var opened = 0
        rule.setContent { MaterialTheme {
            CategoryDonutChart(FinanceUiState(isLoading = false), onCategoryClick = { opened++ })
        } }
        assertNoCardHover("DailyCategoryAnalyticsCard")
        val title = rule.onNodeWithTag("DailyCategoryAnalyticsTitle", useUnmergedTree = true).assertIsNotEnabled()
        title.performMouseInput { enter(center); click(); exit() }
        rule.runOnIdle { assertEquals(0, opened) }
    }

    private fun assertNoCardHover(tag: String) {
        val card = rule.onNodeWithTag(tag).assertHasClickAction()
        val before = card.captureToImage().toPixelMap()
        card.performMouseInput { enter(Offset(width / 2f, 10f)) }
        rule.waitForIdle()
        val hovered = card.captureToImage().toPixelMap()
        val a = before[before.width / 2, 10]
        val b = hovered[hovered.width / 2, 10]
        assertTrue("$tag background must not highlight on hover",
            samePixel(a, b))
        card.performMouseInput { exit() }
        rule.waitForIdle()
        val resting = card.captureToImage().toPixelMap()
        card.performTouchInput { down(Offset(width / 2f, 10f)) }
        rule.mainClock.advanceTimeBy(220)
        rule.waitForIdle()
        val pressed = card.captureToImage().toPixelMap()
        val corner = with(rule.density) { 6.dp.roundToPx() }
        val old = resting[corner, corner]
        val held = pressed[corner, corner]
        assertTrue("$tag keeps shape morphing on press",
            abs(old.red - held.red) + abs(old.green - held.green) + abs(old.blue - held.blue) + abs(old.alpha - held.alpha) > 0.03f)
        card.performTouchInput { up() }
        rule.waitForIdle()
        // Android's hardware ripple uses real time, independently of the Compose frame clock.
        val baseline = resting[resting.width / 2, 10]
        rule.waitUntil(2_000) {
            val settled = card.captureToImage().toPixelMap()
            val current = settled[settled.width / 2, 10]
            samePixel(baseline, current)
        }
    }

    // PixelCopy/native ripple blending can round by one 8-bit channel step.
    private fun samePixel(a: Color, b: Color): Boolean = maxOf(
        abs(a.red - b.red), abs(a.green - b.green), abs(a.blue - b.blue), abs(a.alpha - b.alpha)
    ) <= 1f / 255f + 0.00001f

}
