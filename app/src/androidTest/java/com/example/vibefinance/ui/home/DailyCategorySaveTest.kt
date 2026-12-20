package com.example.vibefinance.ui.home

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.example.vibefinance.R
import com.example.vibefinance.data.entity.ExpenseSymbol
import com.example.vibefinance.data.repository.CategoryBudgetProgress
import com.example.vibefinance.data.repository.DailyBudgetInfo
import com.example.vibefinance.ui.FinanceIntent
import com.example.vibefinance.ui.FinanceUiState
import com.example.vibefinance.ui.preferences.*
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class DailyCategorySaveTest {
    @get:Rule val rule = createComposeRule()

    @Test fun dailySavesOnlyLimitsAndReopensWithConfirmedValue() {
        val now = System.currentTimeMillis()
        val food = CategoryBudgetProgress(ExpenseSymbol.FOOD, 200.0, 0.0, 200.0, 0f, false)
        var info by mutableStateOf(DailyBudgetInfo(
            9000.0, 0.0, 9000.0, 900.0, 900.0, 10, now, now + 9 * 86400000L,
            categoryBudgets = listOf(food)
        ))
        var request: FinanceIntent.SetCategoryBudgets? = null
        val save = InstrumentationRegistry.getInstrumentation().targetContext.getString(R.string.loc_category_budgets_save)
        rule.setContent {
            CompositionLocalProvider(
                LocalExperience provides ExperiencePreferences(motion = MotionLevel.MINIMAL),
                LocalAmbientMotionEnabled provides false
            ) {
                MaterialTheme {
                    HomeScreen(
                        state = FinanceUiState(isLoading = false, budgetInfo = info,
                            dailyCardOrder = listOf("daily-category-budgets", "daily-hero")),
                        onIntent = { if (it is FinanceIntent.SetCategoryBudgets) request = it }
                    )
                }
            }
        }
        val card = rule.onNodeWithTag("CategoryBudgetsCard")
        val sheet = rule.onNodeWithTag("EditCategoryBudgetsSheet")
        card.performClick()
        rule.onNode(hasSetTextAction()).performTextReplacement("350")
        rule.onNodeWithText(save).performClick()
        sheet.assertExists()
        rule.runOnIdle {
            assertEquals(FinanceIntent.SetCategoryBudgets(info.startDate, info.endDate, mapOf("FOOD" to 350.0)), request)
            info = info.copy(categoryBudgets = listOf(food.copy(budgetAmount = 350.0, remainingAmount = 350.0)))
        }
        rule.waitUntil(5000) { rule.onAllNodesWithTag("EditCategoryBudgetsSheet").fetchSemanticsNodes().isEmpty() }
        card.performClick()
        rule.onNode(hasSetTextAction()).assertTextContains("350")
    }
}
