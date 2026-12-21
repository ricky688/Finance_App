@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.example.vibefinance.ui.accounts

import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.vibefinance.R
import com.example.vibefinance.data.entity.AccountEntity
import com.example.vibefinance.data.entity.AccountType
import com.example.vibefinance.data.entity.TransactionEntity
import com.example.vibefinance.theme.VibeMotion
import com.example.vibefinance.ui.FinanceUiState
import com.example.vibefinance.ui.main.rememberAssetModeCardCorners
import com.example.vibefinance.ui.motion.ExpressiveSharedTransitionRoot
import com.example.vibefinance.ui.motion.LocalIsSharedTargetPage
import com.example.vibefinance.ui.motion.LocalSharedContentScope
import com.example.vibefinance.ui.preferences.LocalExperience
import com.example.vibefinance.ui.preferences.MotionLevel
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs

@RunWith(AndroidJUnit4::class)
class AssetCardModeTransitionTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val fixedDay = LocalDate.of(2026, 12, 20)
    private val fixedMillis = fixedDay.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private val accounts = listOf(
        AccountEntity(id = 1, name = "Smart Octopus", type = AccountType.CASH, balance = 328.60, icon = "cash", cardLast4 = "1719"),
        AccountEntity(id = 2, name = "HSBC Premier", type = AccountType.BANK, balance = 48500.00, icon = "bank", cardLast4 = "8821"),
        AccountEntity(id = 3, name = "Mox Bank", type = AccountType.DEBIT, balance = 12450.50, icon = "card", cardLast4 = "4102"),
        AccountEntity(id = 4, name = "Hang Seng enJoy", type = AccountType.CC, balance = 2380.40, icon = "card", cardLast4 = "1691", creditLimit = 10000.0, billingDate = 15, paymentDeadline = 22),
        AccountEntity(id = 5, name = "Interactive Brokers", type = AccountType.INVESTMENT, balance = 1234567.89, icon = "invest"),
    )
    private val ccTransactions = listOf(
        TransactionEntity(id = 10, amount = 2500.0, category = "Dining", timestamp = fixedMillis, accountId = 4, description = "Test"),
    )

    @Test fun allDetailedCardsShareConsistent176dpHeightWithUtilizationRing() {
        rule.setContent {
            CompositionLocalProvider(LocalExperience provides LocalExperience.current.copy(motion = MotionLevel.MINIMAL)) {
                MaterialTheme(colorScheme = lightColorScheme(), motionScheme = MotionScheme.expressive()) {
                    Column(Modifier.width(380.dp)) {
                        accounts.forEach { acc ->
                            ExpressiveAccountListItem(acc, ccTransactions, {}, {}, {}, nowMillis = fixedMillis)
                        }
                    }
                }
            }
        }
        val expectedPx = with(rule.density) { 176.dp.toPx() }
        val heights = accounts.map { acc ->
            val bounds = rule.onNodeWithTag("DetailedAccountCard_${acc.id}").getUnclippedBoundsInRoot()
            val h = with(rule.density) { (bounds.bottom - bounds.top).toPx() }
            assertTrue("Detailed card ${acc.id} (${acc.type}) height=${h}px expected≈${expectedPx}px", abs(h - expectedPx) <= 3.0f)
            h
        }
        assertTrue("All detailed cards must share consistent height: $heights", (heights.max() - heights.min()) <= 2.5f)
        rule.onNodeWithTag("AccountUtilizationRing_4", useUnmergedTree = true).assertIsDisplayed()
        rule.onNodeWithTag("DetailedDueWarning_4", useUnmergedTree = true).assertIsDisplayed()
        rule.onNodeWithText(context.getString(R.string.cycle_spent, 2500.0)).assertDoesNotExist()
        rule.onNode(hasText("$1,234,567.89") and hasAnyAncestor(hasTestTag("AccountBalance_5")), useUnmergedTree = true).assertIsDisplayed()
    }

    @Test fun bidirectionalSharedTransitionChecksIntermediateFramesAndElements() {
        var compact by mutableStateOf(true)
        rule.mainClock.autoAdvance = false
        rule.setContent {
            CompositionLocalProvider(LocalExperience provides LocalExperience.current.copy(motion = MotionLevel.FULL)) {
                MaterialTheme(colorScheme = lightColorScheme(), motionScheme = MotionScheme.expressive()) {
                    val (topDp, bottomDp) = rememberAssetModeCardCorners(isCompact = compact, isFirst = true, isLast = false)
                    val sharedShape = remember(topDp, bottomDp) {
                        RoundedCornerShape(topStart = topDp, topEnd = topDp, bottomEnd = bottomDp, bottomStart = bottomDp)
                    }
                    ExpressiveSharedTransitionRoot {
                        AnimatedContent(
                            targetState = compact,
                            transitionSpec = {
                                (EnterTransition.None togetherWith ExitTransition.None)
                                    .using(SizeTransform(clip = false) { _, _ -> VibeMotion.slowSpatial() })
                            },
                            label = "testAccountViewMode"
                        ) { isCompact ->
                            CompositionLocalProvider(
                                LocalSharedContentScope provides this,
                                LocalIsSharedTargetPage provides (isCompact == compact),
                            ) {
                                if (isCompact) {
                                    CompactAccountRow(accounts[3], ccTransactions, isFirstInGroup = true, isLastInGroup = false, onEditClick = {}, onBalanceClick = {}, onHistoryClick = {}, nowMillis = fixedMillis, overrideShape = sharedShape)
                                } else {
                                    ExpressiveAccountListItem(accounts[3], ccTransactions, onEditClick = {}, onBalanceClick = {}, onHistoryClick = {}, nowMillis = fixedMillis, overrideShape = sharedShape)
                                }
                            }
                        }
                    }
                }
            }
        }
        val sharedTags = listOf("AssetName_4", "AssetLast4_4", "AssetBalanceLabel_4", "AssetBalanceAmount_4", "AssetEditIcon_4", "AssetHistoryIcon_4")
        fun topOf(tag: String) = rule.onAllNodesWithTag(tag, useUnmergedTree = true).onFirst().getUnclippedBoundsInRoot().top.value
        fun heightOf(tag: String) = rule.onNodeWithTag(tag).getUnclippedBoundsInRoot().let { (it.bottom - it.top).value }

        rule.mainClock.advanceTimeBy(1_500)
        val compactH = heightOf("CompactAccountRow_4")
        val compactStarts = sharedTags.associateWith(::topOf)

        // Expand: compact -> detailed
        rule.runOnIdle { compact = false }
        rule.mainClock.advanceTimeBy(120)
        sharedTags.forEach { tag ->
            assertTrue("Missing mid-expand shared element $tag", rule.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())
        }
        val midExpandContainer = rule.onNodeWithTag("DetailedAccountCard_4").getUnclippedBoundsInRoot().let { (it.bottom - it.top).value }
        rule.mainClock.advanceTimeBy(1_500)
        val detailedH = heightOf("DetailedAccountCard_4")
        val detailedEnds = sharedTags.associateWith(::topOf)

        assertTrue("Expansion must grow continuously: compact=$compactH detailed=$detailedH mid=$midExpandContainer", compactH < detailedH && midExpandContainer > compactH)
        assertTrue("Balance amount must travel vertically between modes: ${compactStarts["AssetBalanceAmount_4"]} -> ${detailedEnds["AssetBalanceAmount_4"]}",
            abs((compactStarts["AssetBalanceAmount_4"] ?: 0f) - (detailedEnds["AssetBalanceAmount_4"] ?: 0f)) > 4f)
        assertTrue("Edit icon must travel vertically between modes: ${compactStarts["AssetEditIcon_4"]} -> ${detailedEnds["AssetEditIcon_4"]}",
            abs((compactStarts["AssetEditIcon_4"] ?: 0f) - (detailedEnds["AssetEditIcon_4"] ?: 0f)) > 16f)

        // Contract: detailed -> compact (reverse direction)
        rule.runOnIdle { compact = true }
        rule.mainClock.advanceTimeBy(110)
        sharedTags.forEach { tag ->
            assertTrue("Missing mid-contract shared element $tag", rule.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())
        }
        val midContractEditTop = topOf("AssetEditIcon_4")
        assertTrue("Edit icon must not snap immediately on contract: start=${detailedEnds["AssetEditIcon_4"]} mid=$midContractEditTop end=${compactStarts["AssetEditIcon_4"]}",
            midContractEditTop > (compactStarts["AssetEditIcon_4"] ?: 0f))

        // Rapid interruption settles cleanly without duplicates or crashes.
        rule.runOnIdle { compact = false }
        rule.mainClock.advanceTimeBy(64)
        rule.runOnIdle { compact = true }
        rule.mainClock.advanceTimeBy(1_600)
        rule.onNodeWithTag("CompactAccountRow_4").assertIsDisplayed()
        assertTrue(rule.onAllNodesWithTag("AssetName_4", useUnmergedTree = true).fetchSemanticsNodes().size == 1)
    }

    @Test fun continuousCornerMorphingInterpolatesTopAndBottomRadiiIndependently() {
        var compact by mutableStateOf(true)
        var firstTop: Dp = 0.dp
        var firstBottom: Dp = 0.dp
        var midTop: Dp = 0.dp
        var midBottom: Dp = 0.dp
        rule.mainClock.autoAdvance = false
        rule.setContent {
            CompositionLocalProvider(LocalExperience provides LocalExperience.current.copy(motion = MotionLevel.FULL)) {
                val (ft, fb) = rememberAssetModeCardCorners(isCompact = compact, isFirst = true, isLast = false)
                val (mt, mb) = rememberAssetModeCardCorners(isCompact = compact, isFirst = false, isLast = false)
                firstTop = ft; firstBottom = fb; midTop = mt; midBottom = mb
            }
        }
        rule.mainClock.advanceTimeBy(1_500)
        assertTrue("Expected compact resting (20,4) & (4,4), got ($firstTop,$firstBottom) ($midTop,$midBottom)",
            firstTop == 20.dp && firstBottom == 4.dp && midTop == 4.dp && midBottom == 4.dp)

        rule.runOnIdle { compact = false }
        rule.mainClock.advanceTimeBy(120)
        assertTrue("First row corners must interpolate independently: ($firstTop, $firstBottom)",
            firstTop > 20.dp && firstTop < 28.dp && firstBottom > 4.dp && firstBottom < 28.dp && firstTop != firstBottom)
        assertTrue("Middle row corners must interpolate smoothly: ($midTop, $midBottom)",
            midTop > 4.dp && midTop < 28.dp && midBottom > 4.dp && midBottom < 28.dp)

        rule.mainClock.advanceTimeBy(1_600)
        assertTrue("Detailed corners must settle to 28dp: ($firstTop, $firstBottom)",
            abs(firstTop.value - 28f) < 0.2f && abs(firstBottom.value - 28f) < 0.2f)

        rule.runOnIdle { compact = true }
        rule.mainClock.advanceTimeBy(120)
        assertTrue("Reverse corner morph must interpolate smoothly: ($firstTop, $firstBottom)",
            firstTop > 20.dp && firstTop < 28.dp && firstBottom > 4.dp && firstBottom < 28.dp)
    }

    @Test fun privacyModeReplacesUtilizationRingWithNeutralPlaceholder() {
        var hidden by mutableStateOf(true)
        val highUsageTx = listOf(
            TransactionEntity(id = 20, amount = 9500.0, category = "Shopping", timestamp = fixedMillis, accountId = 4, description = "Big"),
        )
        rule.setContent {
            CompositionLocalProvider(
                LocalExperience provides LocalExperience.current.copy(hideAmounts = hidden, motion = MotionLevel.MINIMAL),
            ) {
                MaterialTheme(colorScheme = lightColorScheme(error = Color.Red), motionScheme = MotionScheme.expressive()) {
                    Column(Modifier.width(360.dp)) {
                        ExpressiveAccountListItem(accounts[3], highUsageTx, {}, {}, {}, nowMillis = fixedMillis)
                    }
                }
            }
        }
        val ringNode = rule.onNodeWithTag("AccountUtilizationRing_4", useUnmergedTree = true).fetchSemanticsNode()
        assertNull("Hidden ring must NOT leak ProgressBarRangeInfo", ringNode.config.getOrElseNullable(SemanticsProperties.ProgressBarRangeInfo) { null })
        rule.onNodeWithText("••", useUnmergedTree = true).assertIsDisplayed()
        rule.onNodeWithText("95%", useUnmergedTree = true).assertDoesNotExist()
        val hiddenMap = rule.onNodeWithTag("AccountUtilizationRing_4", useUnmergedTree = true).captureToImage().toPixelMap()
        val hiddenRedCount = (0 until hiddenMap.height).sumOf { y ->
            (0 until hiddenMap.width).count { x -> val p = hiddenMap[x, y]; p.red > 0.7f && p.green < 0.25f && p.blue < 0.25f }
        }
        assertTrue("Hidden ring must NOT render red error progress pixels (found $hiddenRedCount)", hiddenRedCount == 0)

        rule.runOnIdle { hidden = false }
        rule.onNodeWithText("95%", useUnmergedTree = true).assertIsDisplayed()
        val visibleMap = rule.onNodeWithTag("AccountUtilizationRing_4", useUnmergedTree = true).captureToImage().toPixelMap()
        val visibleRedCount = (0 until visibleMap.height).sumOf { y ->
            (0 until visibleMap.width).count { x -> val p = visibleMap[x, y]; p.red > 0.7f && p.green < 0.25f && p.blue < 0.25f }
        }
        assertTrue("Visible 95% ring must render red error progress pixels (found $visibleRedCount)", visibleRedCount > 10)
    }

    @Test fun accountsScreenIntegrationVerifiesRealToggleScrollAndPrivacy() {
        val isolated = object : ContextWrapper(rule.activity) {
            override fun getSharedPreferences(name: String, mode: Int) =
                InstrumentationRegistry.getInstrumentation().context.getSharedPreferences("mode_int_$name", Context.MODE_PRIVATE)
        }
        isolated.getSharedPreferences("assets_display", Context.MODE_PRIVATE).edit().clear().commit()
        var hidden by mutableStateOf(false)
        rule.setContent {
            CompositionLocalProvider(
                LocalContext provides isolated,
                LocalExperience provides LocalExperience.current.copy(hideAmounts = hidden, motion = MotionLevel.FULL),
            ) {
                MaterialTheme(colorScheme = darkColorScheme(), motionScheme = MotionScheme.expressive()) {
                    AccountsScreen(
                        state = FinanceUiState(isLoading = false, accounts = accounts, transactions = ccTransactions),
                        onIntent = {},
                    )
                }
            }
        }
        // Real toggle: Detailed -> Compact -> Detailed -> Rapid double toggle -> Scroll to CC
        val compactBtn = context.getString(R.string.assets_compact_mode)
        val detailedBtn = context.getString(R.string.assets_detailed_mode)
        rule.onNodeWithTag("AssetsList").performScrollToNode(hasText(compactBtn))
        rule.onNodeWithText(compactBtn).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("AssetsList").performScrollToNode(hasText("Smart Octopus"))
        rule.onNodeWithTag("CompactAccountRow_1").assertIsDisplayed()

        rule.onNodeWithTag("AssetsList").performScrollToNode(hasText(detailedBtn))
        rule.onNodeWithText(detailedBtn).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("AssetsList").performScrollToNode(hasText("Hang Seng enJoy"))
        rule.onNodeWithTag("DetailedAccountCard_4").assertHeightIsAtLeast(176.dp)

        // Rapid double-toggle settles without duplicate nodes.
        rule.onNodeWithTag("AssetsList").performScrollToNode(hasText(compactBtn))
        rule.onNodeWithText(compactBtn).performClick()
        rule.onNodeWithText(detailedBtn).performClick()
        rule.waitForIdle()
        assertTrue(rule.onAllNodesWithTag("AssetName_1", useUnmergedTree = true).fetchSemanticsNodes().size == 1)

        // Privacy mode hides balance and utilization ring inside the real AccountsScreen.
        rule.runOnIdle { hidden = true }
        rule.onNodeWithTag("AssetsList").performScrollToNode(hasText("Hang Seng enJoy"))
        rule.onNode(hasText("••••") and hasAnyAncestor(hasTestTag("AccountBalance_4")), useUnmergedTree = true).assertIsDisplayed()
    }
}
