@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.example.vibefinance.ui.accounts

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.vibefinance.R
import com.example.vibefinance.data.entity.AccountEntity
import com.example.vibefinance.data.entity.AccountType
import com.example.vibefinance.ui.preferences.LocalExperience
import com.example.vibefinance.ui.preferences.MotionLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs

@RunWith(AndroidJUnit4::class)
class CompactAccountRowTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val fixedDay = LocalDate.of(2026, 12, 20)
    private val fixedMillis = fixedDay.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private val accounts = listOf(
        AccountEntity(id = 1, name = "Smart Octopus", type = AccountType.CASH, balance = 328.60, icon = "cash", cardLast4 = "1719"),
        AccountEntity(id = 2, name = "HSBC Premier", type = AccountType.BANK, balance = 48500.00, icon = "bank", cardLast4 = "8821"),
        AccountEntity(id = 3, name = "Mox Bank", type = AccountType.DEBIT, balance = 12450.50, icon = "card", cardLast4 = "4102"),
        AccountEntity(id = 4, name = "Hang Seng enJoy", type = AccountType.CC, balance = 2380.40, icon = "card", cardLast4 = "1691", billingDate = 15, paymentDeadline = 22),
        AccountEntity(id = 5, name = "Visa Infinite", type = AccountType.CC, balance = -182.80, icon = "card", billingDate = 10, paymentDeadline = 5),
        AccountEntity(id = 6, name = "Interactive Brokers", type = AccountType.INVESTMENT, balance = 1234567.89, icon = "invest"),
    )

    @Test fun allAccountTypesShareConsistent68dpHeightWithoutCompactClutter() {
        rule.setContent {
            CompositionLocalProvider(LocalExperience provides LocalExperience.current.copy(motion = MotionLevel.MINIMAL)) {
                MaterialTheme(colorScheme = lightColorScheme(), motionScheme = MotionScheme.expressive()) {
                    Column(Modifier.width(360.dp)) {
                        accounts.forEachIndexed { idx, acc ->
                            CompactAccountRow(
                                account = acc,
                                isFirstInGroup = idx == 0,
                                isLastInGroup = idx == accounts.lastIndex,
                                onEditClick = {},
                                onBalanceClick = {},
                                onHistoryClick = {},
                                nowMillis = fixedMillis,
                            )
                        }
                    }
                }
            }
        }
        val expectedPx = with(rule.density) { 68.dp.toPx() }
        val heights = accounts.map { acc ->
            val bounds = rule.onNodeWithTag("CompactAccountRow_${acc.id}").getUnclippedBoundsInRoot()
            val rowH = with(rule.density) { (bounds.bottom - bounds.top).toPx() }
            assertTrue("Row ${acc.id} (${acc.type}) height=${rowH}px expected≈${expectedPx}px", abs(rowH - expectedPx) <= 2.5f)
            rowH
        }
        assertTrue("All rows must match height within 2px: $heights", (heights.max() - heights.min()) <= 2.0f)

        // Approaching due warning icon shows only for CC due within 0..7 days (id 4: day 22, 2 days away).
        rule.onNodeWithTag("CompactDueWarning_4", useUnmergedTree = true).assertIsDisplayed()
        rule.onNodeWithTag("CompactDueWarning_5", useUnmergedTree = true).assertDoesNotExist()
        rule.onNodeWithTag("CompactDueWarning_1", useUnmergedTree = true).assertDoesNotExist()

        // No statement closing day or billing cycle text in compact mode.
        rule.onNodeWithText(context.getString(R.string.assets_compact_closing_day, 15)).assertDoesNotExist()
        rule.onNodeWithText(context.getString(R.string.cycle_due_in, 22, 2), substring = true).assertDoesNotExist()
        rule.onNodeWithText("•••• 1691").assertIsDisplayed()
    }

    @Test fun hugeAmountFitsWithoutTruncationAndPrivacyRedactsInDarkMode() {
        var hidden by mutableStateOf(false)
        val huge = AccountEntity(id = 9, name = "Main Vault", type = AccountType.BANK, balance = 12345678.90, icon = "bank", cardLast4 = "9999")
        rule.setContent {
            CompositionLocalProvider(LocalExperience provides LocalExperience.current.copy(hideAmounts = hidden, motion = MotionLevel.MINIMAL)) {
                MaterialTheme(colorScheme = darkColorScheme(), motionScheme = MotionScheme.expressive()) {
                    Column(Modifier.width(360.dp)) {
                        CompactAccountRow(
                            account = huge,
                            isFirstInGroup = true,
                            isLastInGroup = true,
                            onEditClick = {},
                            onBalanceClick = {},
                            onHistoryClick = {},
                        )
                    }
                }
            }
        }
        rule.onNode(hasText("$12,345,678.90") and hasAnyAncestor(hasTestTag("AccountBalance_9")), useUnmergedTree = true)
            .assertIsDisplayed()
        rule.onNodeWithContentDescription(context.getString(R.string.assets_edit_balance)).assertHeightIsAtLeast(48.dp)
        rule.onNodeWithContentDescription(context.getString(R.string.assets_view_history)).assertHeightIsAtLeast(48.dp)

        rule.runOnIdle { hidden = true }
        rule.onNode(hasText("••••") and hasAnyAncestor(hasTestTag("AccountBalance_9")), useUnmergedTree = true)
            .assertIsDisplayed()
        rule.onNode(hasText("$12,345,678.90") and hasAnyAncestor(hasTestTag("AccountBalance_9")), useUnmergedTree = true)
            .assertDoesNotExist()
    }

    @Test fun accessibilityFontScaleGrowsRowHeightWithoutClipping() {
        rule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, 1.5f),
                LocalExperience provides LocalExperience.current.copy(motion = MotionLevel.MINIMAL),
            ) {
                MaterialTheme(colorScheme = lightColorScheme(), motionScheme = MotionScheme.expressive()) {
                    Column(Modifier.width(360.dp)) {
                        CompactAccountRow(
                            account = accounts[3],
                            isFirstInGroup = true,
                            isLastInGroup = true,
                            onEditClick = {},
                            onBalanceClick = {},
                            onHistoryClick = {},
                            nowMillis = fixedMillis,
                        )
                    }
                }
            }
        }
        rule.onNodeWithTag("CompactAccountRow_4").assertHeightIsAtLeast(68.dp)
        rule.onNodeWithText("Hang Seng enJoy").assertIsDisplayed()
        rule.onNode(hasText("$2,380.40") and hasAnyAncestor(hasTestTag("AccountBalance_4")), useUnmergedTree = true)
            .assertIsDisplayed()
        rule.onNodeWithTag("CompactDueWarning_4", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test fun selectionAndDeselectionFadeSmoothly() {
        var selected by mutableStateOf(true)
        rule.mainClock.autoAdvance = false
        rule.setContent {
            MaterialTheme(colorScheme = lightColorScheme(secondaryContainer = Color.Blue)) {
                Column(Modifier.width(360.dp)) {
                    CompactAccountRow(
                        account = accounts[0],
                        isFirstInGroup = true,
                        isLastInGroup = true,
                        isSelected = selected,
                        onEditClick = {},
                        onBalanceClick = {},
                        onHistoryClick = {},
                    )
                }
            }
        }
        fun sampleRed(): Float {
            val map = rule.onNodeWithTag("CompactAccountRow_1").captureToImage().toPixelMap()
            return map[map.width / 2, with(rule.density) { 12.dp.roundToPx() }].red
        }
        rule.mainClock.advanceTimeBy(1_000)
        val active = sampleRed()
        rule.runOnIdle { selected = false }
        rule.mainClock.advanceTimeBy(48)
        val fading = sampleRed()
        rule.mainClock.advanceTimeBy(500)
        val resting = sampleRed()
        assertEquals(false, active == resting)
        assertTrue("Expected gradual fade: $active -> $fading -> $resting", active < fading && fading < resting)
    }
}
