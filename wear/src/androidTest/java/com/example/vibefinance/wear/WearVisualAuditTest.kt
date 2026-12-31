package com.example.vibefinance.wear

import android.graphics.Bitmap
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.wear.compose.foundation.AmbientMode
import androidx.wear.compose.foundation.AmbientModeManager
import androidx.wear.compose.foundation.LocalAmbientModeManager
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.MotionScheme
import com.example.vibefinance.wear.contract.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class WearVisualAuditTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    @Before fun keepAwake() {
        rule.activityRule.scenario.onActivity {
            it.setTurnScreenOn(true)
            it.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    private fun saveCapture(name: String) {
        rule.waitForIdle()
        val img = rule.onRoot().captureToImage().asAndroidBitmap()
        val dir = InstrumentationRegistry.getInstrumentation().targetContext.cacheDir
        File(dir, "$name.png").outputStream().use {
            img.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    private fun sampleCompanion(): CachedCompanion {
        val now = System.currentTimeMillis()
        val snap = WearCompanionSnapshot(
            revision = 10L,
            status = BudgetStatus.READY,
            generatedAt = now - 60_000L,
            freshUntil = now + 3_600_000L,
            expiresAt = now + 86_400_000L,
            calculationDate = "2026-12-29",
            zoneId = "Asia/Hong_Kong",
            dailyAmount = "HK$ 320.00",
            compactDailyAmount = "$320",
            periodAmount = "HK$ 2,439.50",
            daysLeft = 8,
            dailyProgress = 0.72f,
            periodProgress = 0.65f,
            isOverspent = false,
            motion = "FULL",
            pendingEnabled = true,
            recentEnabled = true,
            pendingItems = listOf(
                WearPendingItem(
                    id = "p1",
                    merchant = "Starbucks Central",
                    amountText = "HK$ 52.00",
                    transactionType = "EXPENSE",
                    sourceLabel = "HSBC PayMe",
                    detectedAt = now - 120_000L,
                    suggestedAccountId = 1L,
                    suggestedAccountName = "HSBC Red",
                    candidateAccounts = listOf(
                        WearAccountOption(1L, "HSBC Red", "1691"),
                        WearAccountOption(2L, "Mox Bank", "4102"),
                    )
                ),
                WearPendingItem(
                    id = "p2",
                    merchant = "MTR Octopus",
                    amountText = "HK$ 18.50",
                    transactionType = "EXPENSE",
                    sourceLabel = "Octopus",
                    detectedAt = now - 300_000L,
                    suggestedAccountId = 3L,
                    suggestedAccountName = "Smart Octopus",
                    candidateAccounts = listOf(
                        WearAccountOption(3L, "Smart Octopus", "1719"),
                    )
                )
            ),
            recentTransactions = listOf(
                WearRecentTransaction(1L, "notification:1", "Pepper Lunch", "-HK$ 116.00", "Food & Drink", "Hang Seng enJoy", now - 600_000L, true),
                WearRecentTransaction(2L, "", "MTR Commute", "-HK$ 24.50", "Transport", "Smart Octopus", now - 3_600_000L, false),
            ),
            upcomingBill = WearUpcomingBill("Netflix", "HK$ 93.00", "Jan 2", 4),
            quickEntryAccounts = listOf(
                WearAccountOption(1L, "HSBC Red", "1691"),
                WearAccountOption(2L, "Mox Bank", "4102"),
                WearAccountOption(3L, "Smart Octopus", "1719"),
            ),
            quickEntryCategories = listOf("Food & Drink", "Transport", "Shopping", "Utilities", "Entertainment")
        )
        return CachedCompanion(snapshot = snap, stale = false, expired = false)
    }

    @Test fun captureHeroAndDetailsPages() {
        val comp = sampleCompanion()
        val budget = CachedBudget(
            WearBudgetSnapshot(
                10L, BudgetStatus.READY, comp.snapshot!!.generatedAt, comp.snapshot!!.expiresAt,
                "2026-12-29", "Asia/Hong_Kong", "HK$ 320.00", "HK$ 2,439.50", 8, "FULL"
            )
        )
        rule.setContent {
            MaterialTheme(
                colorScheme = VibeWearFallbackColorScheme,
                typography = VibeWearTypography,
                motionScheme = MotionScheme.expressive()
            ) {
                BudgetScreen(
                    budget = budget, refreshing = false, failed = false, refresh = {},
                    companion = comp, queuedCount = 0,
                    onOpenPending = {}, onOpenQuickAdd = {}, onOpenRecent = {},
                    onQuickUndoRecent = {}, onQuickCategoryRecent = {}, onFlushQueued = {}
                )
            }
        }
        saveCapture("wear_audit_hero_page0")
        rule.onNodeWithTag("BudgetHeroList").performTouchInput { swipeLeft() }
        rule.waitForIdle()
        saveCapture("wear_audit_details_page1")
        rule.onNodeWithTag("BudgetList").performScrollToNode(hasTestTag("RecentTx_0"))
        saveCapture("wear_audit_details_recent")
    }

    @Test fun captureQuickAddFlow() {
        val comp = sampleCompanion().snapshot!!
        rule.setContent {
            MaterialTheme(
                colorScheme = VibeWearFallbackColorScheme,
                typography = VibeWearTypography,
                motionScheme = MotionScheme.expressive()
            ) {
                WearQuickAddScreen(
                    categories = comp.quickEntryCategories,
                    accounts = comp.quickEntryAccounts,
                    fullMotion = true,
                    onSendCommand = { null },
                    onEnqueueOffline = {},
                    onClose = {}
                )
            }
        }
        saveCapture("wear_audit_quick_categories")
        rule.onNodeWithTag("QuickCat_0").performClick()
        rule.waitForIdle()
        saveCapture("wear_audit_quick_amount")
        rule.onNodeWithTag("Key_5").performClick()
        rule.onNodeWithTag("Key_0").performClick()
        rule.onNodeWithTag("QuickAmountNext").performClick()
        rule.waitForIdle()
        saveCapture("wear_audit_quick_confirm")
    }

    @Test fun capturePendingMultiPager() {
        val comp = sampleCompanion().snapshot!!
        rule.setContent {
            MaterialTheme(
                colorScheme = VibeWearFallbackColorScheme,
                typography = VibeWearTypography,
                motionScheme = MotionScheme.expressive()
            ) {
                WearPendingScreen(
                    items = comp.pendingItems,
                    fullMotion = true,
                    onSendCommand = { null },
                    onOpenOnPhone = { true },
                    onClose = {}
                )
            }
        }
        saveCapture("wear_audit_pending_pager")
    }
}
