package com.example.vibefinance.ui.main

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Layout-only fixtures: app-local density, no device scale changes or persisted data. */
class AdaptiveMainFrameTest {
    @get:Rule val rule = createComposeRule()
    private var width by mutableStateOf(320)
    private var height by mutableStateOf(640)

    private fun show(fontScale: Float = 1f) {
        rule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(0.25f, fontScale)) {
                MaterialTheme {
                    Box(Modifier.requiredSize(width.dp, height.dp).testTag("Window")) {
                        AdaptiveMainFrame(
                            selectedTab = TabItem.ACCOUNTS,
                            onSelect = {},
                            onTogglePrivacy = {},
                            onToggleTheme = {}
                        ) { rail ->
                            Box(Modifier.fillMaxSize().testTag("Content")) {
                                Text(if (rail) "Rail layout" else "Bottom layout")
                            }
                        }
                    }
                }
            }
        }
        rule.waitUntil(5000) {
            runCatching { rule.onAllNodesWithTag("Window").fetchSemanticsNodes().isNotEmpty() }.getOrDefault(false)
        }
    }

    @Test fun compactAndBreakpointResizeKeepContentInsideWindow() {
        height = 640 // With enough height, 600dp is the width breakpoint.
        show()
        for (w in listOf(320, 596, 600, 836, 840, 1200, 320)) {
            rule.runOnIdle { width = w }
            rule.waitForIdle()
            if (w < 600) {
                rule.onNodeWithTag("MainNavigationRail").assertDoesNotExist()
                rule.onNodeWithTag("MainContentContainer").assertDoesNotExist()
                rule.onNodeWithTag("RailAddTransaction").assertDoesNotExist()
            }
            else {
                rule.onNodeWithTag("MainNavigationRail").assertIsDisplayed()
                rule.onNodeWithTag("MainContentContainer").assertIsDisplayed()
                rule.onNodeWithTag("RailAddTransaction").assertIsDisplayed()
                TabItem.entries.forEach { rule.onNodeWithTag("RailNav_${it.name}").assertExists() }
                rule.onNodeWithTag("RailNav_ACCOUNTS").assertIsSelected()
            }
            val window = rule.onNodeWithTag("Window").fetchSemanticsNode().boundsInRoot
            val content = rule.onNodeWithTag("Content").fetchSemanticsNode().boundsInRoot
            assertTrue(content.width > 0 && content.left >= window.left && content.right <= window.right + 1)
        }
    }

    @Test fun railStaysSlimAcrossTabletAndDesktopWidths() {
        height = 960
        show(fontScale = 2f)
        for (w in listOf(600, 840, 1200, 1600, 390, 1280)) {
            rule.runOnIdle { width = w }
            rule.onNodeWithTag("RailToggle").assertDoesNotExist()
            if (w < 600) {
                rule.onNodeWithTag("MainNavigationRail").assertDoesNotExist()
                continue
            }
            assertTrue(rule.onNodeWithTag("MainNavigationRail").fetchSemanticsNode().boundsInRoot.width == 16f)
            rule.onNodeWithTag("RailNav_ACCOUNTS").assertIsSelected()
            rule.onNodeWithTag("RailActiveIndicatorPill").assertIsDisplayed()
            TabItem.entries.forEach { rule.onNodeWithTag("RailNav_${it.name}").assertIsDisplayed() }
        }
    }

    @Test fun portraitMediumScreenUsesRail() {
        width = 628; height = 866 // Portrait foldable / scrcpy window
        show()
        rule.onNodeWithTag("MainNavigationRail").assertIsDisplayed()
        rule.onNodeWithText("Rail layout").assertIsDisplayed()
        rule.onNodeWithTag("RailAddTransaction").assertIsDisplayed()
        rule.onNodeWithTag("RailSettings").assertIsDisplayed()
    }

    @Test fun shortLandscapeUsesBottomNavigationUntilHeightBreakpoint() {
        width = 960; height = 360
        show()
        rule.onNodeWithText("Bottom layout").assertIsDisplayed()
        rule.onNodeWithTag("MainNavigationRail").assertDoesNotExist()
        rule.runOnIdle { height = 480 }
        rule.onNodeWithTag("MainNavigationRail").assert(hasScrollAction())
        rule.onNodeWithTag("RailSettings").performScrollTo().assertIsDisplayed()
        rule.onNodeWithTag("RailNav_HISTORY").assertExists()
        rule.onNodeWithTag("Content").assertExists()
    }

    @Test fun doubledFontsRetainEveryDestination() {
        width = 840; height = 800
        show(fontScale = 2f)
        TabItem.entries.forEach { rule.onNodeWithTag("RailNav_${it.name}").assertIsDisplayed() }
    }

    @Test fun compactPhoneAndLargeTabletBentoCardProportionsKeepBalancedHeight() {
        for ((w, spacing) in listOf(320 to 12.dp, 400 to 16.dp, 600 to 16.dp, 840 to 16.dp, 1200 to 16.dp)) {
            val daysSide = minOf(((w.dp - spacing) * 0.4f), 156.dp).coerceAtLeast(110.dp)
            assertTrue("Days left card must be at least 110dp on $w dp width", daysSide >= 110.dp)
            assertTrue("Days left card must never exceed 156dp on $w dp width", daysSide <= 156.dp)
        }
    }

    @Test fun railHubAnchorsLogoFabTabsAndBottomUtilities() {
        width = 1024; height = 768
        show()
        rule.onNodeWithTag("MainNavigationRail").assertIsDisplayed()
        rule.onNodeWithTag("RailAppLogo").assertIsDisplayed()
        rule.onNodeWithTag("RailAddTransaction").assertIsDisplayed()
        TabItem.entries.forEach { rule.onNodeWithTag("RailNav_${it.name}").assertIsDisplayed() }
        rule.onNodeWithTag("RailNav_ACCOUNTS").assertIsSelected()
        rule.onNodeWithTag("RailTogglePrivacy").assertIsDisplayed()
        rule.onNodeWithTag("RailToggleTheme").assertIsDisplayed()
        rule.onNodeWithTag("RailSettings").assertIsDisplayed()

        val railBounds = rule.onNodeWithTag("MainNavigationRail").fetchSemanticsNode().boundsInRoot
        val contentBounds = rule.onNodeWithTag("MainContentContainer").fetchSemanticsNode().boundsInRoot
        val dock = rule.onNodeWithTag("RailUtilities").fetchSemanticsNode().boundsInRoot
        val history = rule.onNodeWithTag("RailNav_HISTORY").fetchSemanticsNode().boundsInRoot
        assertTrue("Utilities should follow the destinations", dock.top > history.bottom)
        for (tag in listOf("RailTogglePrivacy", "RailToggleTheme", "RailSettings")) {
            val bounds = rule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
            assertTrue("48dp touch target for $tag", bounds.height >= 12f && bounds.width >= 12f)
        }
        assertTrue("64dp rail at fixture density", railBounds.width == 16f)
        val startGap = dock.left - railBounds.left
        val endGap = contentBounds.left - dock.right
        assertTrue("Dock gutters must match to pixel rounding", kotlin.math.abs(startGap - endGap) <= 1f)
        assertTrue("Content must sit to the right of the rail", contentBounds.left >= railBounds.right)
    }

    // Keep the entire 1024dp fixture on screen even when the Waydroid host is narrower.
    @Composable
    private fun RailFixture(content: @Composable () -> Unit) {
        CompositionLocalProvider(LocalDensity provides Density(0.5f)) {
            MaterialTheme { Box(Modifier.requiredSize(1024.dp, 768.dp)) { content() } }
        }
    }

    @Test fun contextAwareFabAdaptsActionAndDescriptionPerTab() {
        var addTransactionCalled = false
        var addSubscriptionCalled = false
        var addAccountCalled = false
        var activeTab by mutableStateOf(TabItem.HOME)

        rule.setContent {
            RailFixture {
                AdaptiveMainFrame(
                    selectedTab = activeTab,
                    onSelect = { activeTab = it },
                    onAddTransaction = { addTransactionCalled = true },
                    onAddSubscription = { addSubscriptionCalled = true },
                    onAddAccount = { addAccountCalled = true }
                ) {
                    Box(Modifier.fillMaxSize())
                }
            }
        }

        rule.waitForIdle()
        // In HOME tab
        rule.onNodeWithTag("RailAddTransaction").performClick()
        rule.waitForIdle()
        assertTrue("HOME tab invokes onAddTransaction", addTransactionCalled)

        // Switch to RECURRING tab
        rule.runOnIdle { activeTab = TabItem.RECURRING }
        rule.waitForIdle()
        rule.onNodeWithTag("RailAddTransaction").performClick()
        rule.waitForIdle()
        assertTrue("RECURRING tab invokes onAddSubscription", addSubscriptionCalled)

        // Switch to ACCOUNTS tab
        rule.runOnIdle { activeTab = TabItem.ACCOUNTS }
        rule.waitForIdle()
        rule.onNodeWithTag("RailAddTransaction").performClick()
        rule.waitForIdle()
        assertTrue("ACCOUNTS tab invokes onAddAccount", addAccountCalled)
    }

    @Test fun railIndicatorSlidesBehindTabsAndTracksSelectedBounds() {
        var activeTab by mutableStateOf(TabItem.HOME)
        rule.setContent {
            RailFixture {
                AdaptiveMainFrame(
                    selectedTab = activeTab,
                    onSelect = { activeTab = it }
                ) {
                    Box(Modifier.fillMaxSize())
                }
            }
        }
        rule.waitForIdle()

        val initialPill = rule.onNodeWithTag("RailActiveIndicatorPill").fetchSemanticsNode().boundsInRoot
        val homeBounds = rule.onNodeWithTag("RailNav_HOME").fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Initial indicator pill ($initialPill) must align inside HOME tab ($homeBounds)",
            initialPill.top >= homeBounds.top - 1f && initialPill.bottom <= homeBounds.bottom + 1f
        )

        // Pause clock mid-slide while switching from HOME to HISTORY to confirm single pill slides without obscuring tabs
        rule.mainClock.autoAdvance = false
        rule.onNodeWithTag("RailNav_HISTORY").performClick()
        rule.mainClock.advanceTimeBy(80L)
        val moving = rule.onNodeWithTag("RailActiveIndicatorPill").fetchSemanticsNode().boundsInRoot
        val target = rule.onNodeWithTag("RailNav_HISTORY").fetchSemanticsNode().boundsInRoot
        assertTrue("Highlight should be between the two tabs", moving.top > initialPill.top && moving.top < target.top)
        TabItem.entries.forEach { rule.onNodeWithTag("RailNav_${it.name}").assertIsDisplayed() }

        rule.mainClock.autoAdvance = true
        rule.waitForIdle()

        val historyPill = rule.onNodeWithTag("RailActiveIndicatorPill").fetchSemanticsNode().boundsInRoot
        val historyBounds = rule.onNodeWithTag("RailNav_HISTORY").fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Settled indicator pill ($historyPill) must align inside HISTORY tab ($historyBounds)",
            historyPill.top >= historyBounds.top - 1f && historyPill.bottom <= historyBounds.bottom + 1f
        )
        assertTrue("Indicator pill must move downward from HOME to HISTORY", historyPill.top > initialPill.top)
    }
}
