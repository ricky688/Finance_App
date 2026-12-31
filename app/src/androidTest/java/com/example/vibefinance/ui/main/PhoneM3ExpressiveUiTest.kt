@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.example.vibefinance.ui.main

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationItemIconPosition
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import com.example.vibefinance.data.entity.AccountEntity
import com.example.vibefinance.data.entity.AccountType
import com.example.vibefinance.data.entity.TransactionEntity
import com.example.vibefinance.ui.history.TransactionDetailPage
import com.example.vibefinance.ui.preferences.ExperiencePreferences
import com.example.vibefinance.ui.preferences.LocalExperience
import com.example.vibefinance.ui.preferences.MotionLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class PhoneM3ExpressiveUiTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun shortNavigationBarLaysOutAllFourTabsWithDistinctBounds() {
        var selected by mutableIntStateOf(0)
        val labels = listOf("Daily", "Assets", "Recurring", "History")
        val icons = listOf(
            Icons.Default.Today,
            Icons.Default.AccountBalanceWallet,
            Icons.Default.EventRepeat,
            Icons.Default.ReceiptLong
        )

        rule.setContent {
            MaterialTheme {
                Box(Modifier.width(412.dp)) {
                    ShortNavigationBar(modifier = Modifier.testTag("PhoneShortNavigationBar")) {
                        labels.forEachIndexed { idx, label ->
                            ShortNavigationBarItem(
                                selected = selected == idx,
                                onClick = { selected = idx },
                                icon = { Icon(icons[idx], contentDescription = label) },
                                label = { Text(label) },
                                iconPosition = NavigationItemIconPosition.Top,
                                modifier = Modifier.testTag("ShortNavItem_$idx")
                            )
                        }
                    }
                }
            }
        }

        val bounds = (0..3).map { idx ->
            rule.onNodeWithTag("ShortNavItem_$idx").assertIsDisplayed().getUnclippedBoundsInRoot()
        }
        for (i in 0..3) {
            assertTrue("Tab $i must have positive width", (bounds[i].right - bounds[i].left) > 40.dp)
            if (i > 0) {
                assertTrue("Tab $i must sit to the right of tab ${i - 1}", bounds[i].left >= bounds[i - 1].right - 2.dp)
            }
        }
        rule.onNodeWithTag("ShortNavItem_3").performClick()
        rule.runOnIdle { assertEquals(3, selected) }
    }

    @Test
    fun transactionDetailFloatingToolbarCollapsesOnScrollDownAndExpandsOnScrollUp() {
        val account = AccountEntity(id = 1L, name = "Main Bank", type = AccountType.BANK, balance = 1000.0, icon = "bank")
        val tx = TransactionEntity(
            id = 77L,
            amount = 240.0,
            category = "Food & Drink",
            timestamp = System.currentTimeMillis() - 60_000L,
            accountId = 1L,
            description = "Dinner with friends and long note to exercise scrolling on compact phones",
            locationName = "Causeway Bay, Hong Kong",
            aaSplitCount = 3
        )

        rule.setContent {
            CompositionLocalProvider(LocalExperience provides ExperiencePreferences(motion = MotionLevel.REDUCED)) {
                MaterialTheme {
                    Box(Modifier.width(380.dp).height(340.dp)) {
                        TransactionDetailPage(
                            transaction = tx,
                            accounts = listOf(account),
                            embedded = true,
                            editing = false,
                            editUi = null,
                            onClose = {},
                            onEdit = {},
                            onCancelEdit = {},
                            onDelete = {},
                            allTransactions = listOf(tx)
                        )
                    }
                }
            }
        }

        fun toolbarState(): String? = rule.onNodeWithTag("TransactionViewToolbar")
            .fetchSemanticsNode()
            .config[SemanticsProperties.StateDescription]

        assertEquals("expanded", toolbarState())
        rule.onNodeWithTag("DetailEditButton").assertIsDisplayed()

        // Scroll down past hysteresis threshold -> toolbar collapses while Edit button remains visible
        rule.onNodeWithTag("TransactionDetailScrollColumn").performTouchInput {
            swipeUp(startY = centerY, endY = top + 16f)
        }
        rule.waitForIdle()
        assertEquals("collapsed", toolbarState())
        rule.onNodeWithTag("DetailEditButton").assertIsDisplayed()

        // Scroll back up -> toolbar re-expands
        rule.onNodeWithTag("TransactionDetailScrollColumn").performTouchInput {
            swipeDown(startY = top + 40f, endY = centerY + 80f)
        }
        rule.waitForIdle()
        assertEquals("expanded", toolbarState())
    }
}
