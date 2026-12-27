package com.example.vibefinance.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.vibefinance.R
import com.example.vibefinance.data.entity.AccountEntity
import com.example.vibefinance.data.entity.AccountType
import com.example.vibefinance.data.entity.SubscriptionEntity
import com.example.vibefinance.data.entity.TransactionEntity
import com.example.vibefinance.ui.FinanceUiState
import com.example.vibefinance.ui.accounts.AccountsScreen
import com.example.vibefinance.ui.history.HistoryScreen
import com.example.vibefinance.ui.recurring.RecurringScreen
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** ARTEMIS/ADB explored all three pages, their scrolling, controls and empty states first.
 * Fixtures stay in Compose memory: no financial records or preferences are replaced. */
@RunWith(AndroidJUnit4::class)
class PageContentEntranceTest {
    @get:Rule val rule = createComposeRule()

    @Test
    fun launchOverlayReleasesFirstCardAndNestedEffectOnceDuringReveal() {
        val state = ContentEntranceState()
        val starts = java.util.concurrent.atomic.AtomicInteger()
        host {
            com.example.vibefinance.ui.components.MaterialYouAppLaunchOverlay {
                androidx.compose.runtime.CompositionLocalProvider(LocalTabContentEntranceState provides state) {
                    ContentEntranceViewport {
                        PageContentEntrance("hero") {
                            EntranceEffect(Unit) { starts.incrementAndGet() }
                            Box(Modifier.fillMaxWidth().height(96.dp).background(Color.White))
                        }
                    }
                }
            }
        }
        rule.mainClock.advanceTimeBy(700)
        rule.runOnIdle {
            assertTrue(state.revealed.isEmpty())
            assertEquals(0, starts.get())
        }
        rule.mainClock.advanceTimeBy(550)
        rule.runOnIdle {
            assertEquals(1, starts.get())
            assertTrue(state.revealed.isEmpty())
        }
        rule.mainClock.advanceTimeBy(1_000)
        rule.runOnIdle {
            assertTrue(state.revealed["hero"] == true)
            assertEquals(1, starts.get())
        }
    }

    @Test
    fun nestedAssetAnimationsStartOnceAsBothEntrancesSettle() {
        val starts = java.util.concurrent.atomic.AtomicInteger()
        val state = ContentEntranceState()
        host {
            androidx.compose.runtime.CompositionLocalProvider(LocalTabContentEntranceState provides state) {
                ContentEntranceViewport {
                    PageContentEntrance("summary") {
                        PageContentEntrance("allocation-chart", delayMillis = 90) {
                            androidx.compose.runtime.LaunchedEffect(Unit) { starts.incrementAndGet() }
                            Box(Modifier.height(96.dp))
                        }
                    }
                }
            }
        }
        rule.mainClock.advanceTimeBy(1_500)
        rule.runOnIdle {
            assertTrue(state.revealed["summary"] == true)
            assertTrue(state.revealed["allocation-chart"] == true)
            assertEquals(1, starts.get())
        }
    }

    @Test
    fun movingViewportDoesNotRecomposeFinancialContent() {
        var bottomInset by mutableStateOf(100.dp)
        val bodyCompositions = java.util.concurrent.atomic.AtomicInteger()
        rule.setContent {
            MaterialTheme {
                ContentEntranceViewport(Modifier.width(360.dp).height(440.dp), bottomVisibilityInsetProvider = { bottomInset }) {
                    androidx.compose.runtime.SideEffect { bodyCompositions.incrementAndGet() }
                    PageContentEntrance("stable") { Box(Modifier.height(100.dp).background(Color.Red)) }
                }
            }
        }
        rule.waitForIdle()
        val settled = bodyCompositions.get()
        repeat(8) { index ->
            rule.runOnIdle { bottomInset = (90 - index * 10).dp }
            rule.waitForIdle()
        }
        assertEquals("Bar motion must not recompose financial content", settled, bodyCompositions.get())
    }

    @Test
    fun workbookHistoryRemainsLazyAndReadOnlyAcrossLongScrolls() {
        org.junit.Assume.assumeTrue(InstrumentationRegistry.getArguments().getString("scrollWorkbook") == "true")
        val descriptor = InstrumentationRegistry.getInstrumentation().uiAutomation
            .executeShellCommand("cat /data/local/tmp/asset-editor-test.xlsx")
        val imported = android.os.ParcelFileDescriptor.AutoCloseInputStream(descriptor).use {
            com.example.vibefinance.util.FinancialDataImportEngine.parseStream(it, "asset-editor-test.xlsx")
        }
        assertEquals(null, imported.error)
        assertEquals(868, imported.rawTransactions.size)
        val accounts = imported.detectedAccounts.mapIndexed { index, raw ->
            AccountEntity(index + 1L, raw.name, type = raw.detectedType, balance = 0.0, icon = "bank")
        }
        assertEquals(14, accounts.size)
        val ids = accounts.associate { it.name to it.id }
        val transactions = imported.rawTransactions.mapIndexed { index, raw ->
            TransactionEntity(index + 1L, raw.amount, raw.category, raw.timestamp, ids.getValue(raw.sourceAccountName),
                if (raw.isTransfer) ids[raw.destinationAccountName] else null, description = raw.description)
        }
        assertEquals(52831.49, transactions.filter { it.amount > 0 && it.toAccountId == null }.sumOf { it.amount }, .001)
        val list = androidx.compose.foundation.lazy.LazyListState()
        var mutations = 0
        rule.setContent { MaterialTheme {
            HistoryScreen(FinanceUiState(isLoading = false, accounts = accounts, transactions = transactions),
                { mutations++ }, listState = list)
        } }
        rule.waitForIdle()
        val count = list.layoutInfo.totalItemsCount
        assertTrue(count >= transactions.size)
        for (index in listOf(count / 3, count * 2 / 3, count - 1, 0)) {
            rule.onNodeWithTag("HistoryList").performSemanticsAction(SemanticsActions.ScrollToIndex) { it(index) }
            rule.waitForIdle()
            assertTrue("History must compose only its visible window", list.layoutInfo.visibleItemsInfo.size in 1..30)
        }
        assertEquals(0, mutations)
        assertEquals(868, transactions.map { it.id }.toSet().size)
    }
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val accounts = (1L..24L).map {
        AccountEntity(it, "Account ${it.toString().padStart(2, '0')}", type = AccountType.CASH,
            balance = 100.0, icon = "Savings")
    }
    private val now = System.currentTimeMillis()
    private val subscriptions = (1L..24L).map {
        SubscriptionEntity(it, "Bill $it", 20.0, "Entertainment", "Monthly", now + 86_400_000L, 1L)
    }
    private val transactions = (1L..24L).map {
        TransactionEntity(id = it, amount = 12.0, category = "Food", accountId = 1L,
            timestamp = now - it * 60_000L, description = "Expense $it")
    }

    @Test
    fun assets_cardsArriveOnScroll_withoutLayoutJumps_orReplayAfterDataUpdatesAndDisposal() {
        var state by mutableStateOf(FinanceUiState(isLoading = false, accounts = accounts))
        host { AccountsScreen(state, {}) }
        assertArrival("AssetsArrival:summary")
        scrollToTag("AssetsList", "AssetsArrival:account:12")
        assertArrival("AssetsArrival:account:12")
        assertSettledAfterUpdate("AssetsArrival:account:12") {
            state = state.copy(accounts = accounts.map { it.copy(balance = 200.0) })
        }
        assertSettledOnReturn("AssetsList", "AssetsArrival:summary", "AssetsArrival:account:12")
    }

    @Test
    fun recurring_eventsArriveOnScroll_andSeenEventsStaySettledAfterUpdates() {
        var state by mutableStateOf(FinanceUiState(isLoading = false,
            accounts = accounts.take(1), subscriptions = subscriptions))
        host { RecurringScreen(state, {}) }
        assertArrival("RecurringArrival:summary")
        scrollToTag("RecurringList", "RecurringArrival:subscription:12")
        assertArrival("RecurringArrival:subscription:12")
        assertSettledAfterUpdate("RecurringArrival:subscription:12") {
            state = state.copy(subscriptions = subscriptions.map { it.copy(amount = 25.0) })
        }
        assertSettledOnReturn("RecurringList", "RecurringArrival:summary", "RecurringArrival:subscription:12")
    }

    @Test
    fun history_eventsArriveOnScroll_andRemainInteractiveAfterArrival() {
        host { HistoryScreen(FinanceUiState(isLoading = false,
            accounts = accounts.take(1), transactions = transactions), {}) }
        assertArrival("HistoryArrival:analytics")
        scrollToTag("HistoryList", "HistoryArrival:transaction:12")
        val row = rule.onNodeWithTag("TransactionRow_12")
        val initialTop = row.fetchSemanticsNode().boundsInRoot.top
        assertArrival("HistoryArrival:transaction:12")
        assertEquals("A History row must fade in at its final position",
            initialTop, row.fetchSemanticsNode().boundsInRoot.top, 0.1f)
        assertSettledOnReturn("HistoryList", "HistoryArrival:analytics", "HistoryArrival:transaction:12")
        rule.onNodeWithTag("TransactionRow_12").performClick()
        rule.mainClock.advanceTimeBy(1_000)
        rule.onNodeWithTag("DetailEditButton").performClick()
        rule.mainClock.advanceTimeBy(1_000)
        rule.waitUntil(5_000) {
            rule.onAllNodes(hasTestTag("EditTransactionSave")).fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithTag("EditTransactionSave").assertExists()
    }

    @Test
    fun contentBehindMovingBars_waitsUntilTheUnobscuredViewportReachesIt() {
        val starts = java.util.concurrent.atomic.AtomicInteger()
        var bottomInset by mutableStateOf(200.dp)
        host {
            ContentEntranceViewport(Modifier.width(360.dp).height(440.dp),
                bottomVisibilityInset = bottomInset, tagPrefix = "BarsArrival") {
                Column {
                    Spacer(Modifier.height(300.dp))
                    PageContentEntrance("card") {
                        EntranceEffect(Unit) { starts.incrementAndGet() }
                        Box(Modifier.fillMaxWidth().height(100.dp).background(Color.White).testTag("BarCardBody"))
                    }
                }
            }
        }
        rule.mainClock.advanceTimeBy(1_000)
        assertTrue("A card behind the navigation bar must remain unrevealed",
            brightness(rule.onNodeWithTag("BarsArrival:card").captureToImage()) < 2f)
        assertEquals(0, starts.get())
        rule.runOnIdle { bottomInset = 0.dp }
        assertArrival("BarsArrival:card")
        assertEquals(1, starts.get())
    }

    @Test
    fun moduleBelowThreeQuartersVisible_waitsUntilThreeQuartersInViewportAndSettlesOnce() {
        val state = ContentEntranceState()
        val starts = java.util.concurrent.atomic.AtomicInteger()
        var version by mutableIntStateOf(0)
        var densityPxPerDp = 1f
        lateinit var scrollState: androidx.compose.foundation.ScrollState
        lateinit var scrollScope: CoroutineScope
        host {
            densityPxPerDp = LocalDensity.current.density
            scrollState = rememberScrollState()
            scrollScope = rememberCoroutineScope()
            CompositionLocalProvider(LocalTabContentEntranceState provides state) {
                ContentEntranceViewport(
                    Modifier.width(360.dp).height(400.dp),
                    tagPrefix = "ThresholdArrival",
                ) {
                    Column(
                        Modifier.fillMaxSize()
                            .verticalScroll(scrollState)
                            .testTag("ThresholdScroll"),
                    ) {
                        Spacer(Modifier.height(320.dp))
                        PageContentEntrance("module") {
                            EntranceEffect(Unit) { starts.incrementAndGet() }
                            Box(Modifier.fillMaxWidth().height(160.dp).background(Color.White)) {
                                if (version >= 0) Spacer(Modifier.height(1.dp))
                            }
                        }
                        Spacer(Modifier.height(500.dp))
                    }
                }
            }
        }
        fun scrollToDp(dp: Float) {
            rule.runOnIdle {
                scrollScope.launch { scrollState.scrollTo((dp * densityPxPerDp).roundToInt()) }
            }
            rule.mainClock.advanceTimeBy(48)
            rule.waitForIdle()
        }
        // Initially 80dp of 160dp is visible (50% < 75%): entrance and gate must stay closed.
        rule.mainClock.advanceTimeBy(1_200)
        assertTrue(
            "A module at 50% visible must remain unrevealed",
            brightness(rule.onNodeWithTag("ThresholdArrival:module").captureToImage()) < 2f,
        )
        assertEquals(0, starts.get())
        assertTrue(state.revealed["module"] != true)

        // Scroll to 112dp of 160dp visible (70% < 75%): still must not trigger.
        scrollToDp(32f)
        rule.mainClock.advanceTimeBy(1_000)
        assertTrue(
            "A module at 70% visible must still remain unrevealed",
            brightness(rule.onNodeWithTag("ThresholdArrival:module").captureToImage()) < 2f,
        )
        assertEquals(0, starts.get())
        assertTrue(state.revealed["module"] != true)

        // Scroll past 3/4 visibility (128dp of 160dp = 80% >= 75%): triggers once and settles.
        scrollToDp(48f)
        assertArrival("ThresholdArrival:module")
        assertEquals(1, starts.get())
        assertTrue(state.revealed["module"] == true)

        // Financial data update and scroll-back must never replay the entrance.
        assertSettledAfterUpdate("ThresholdArrival:module") { version++ }
        val settledBrightness = brightness(rule.onNodeWithTag("ThresholdArrival:module").captureToImage())
        scrollToDp(0f)
        scrollToDp(48f)
        assertTrue(
            "Scrolling back must not replay a settled entrance",
            abs(settledBrightness - brightness(rule.onNodeWithTag("ThresholdArrival:module").captureToImage())) < 6f,
        )
        assertEquals(1, starts.get())
    }

    @Test
    fun tallModuleExceedingViewportHeight_triggersOnceThreeQuartersOfViewportCovered() {
        val state = ContentEntranceState()
        val starts = java.util.concurrent.atomic.AtomicInteger()
        var densityPxPerDp = 1f
        lateinit var scrollState: androidx.compose.foundation.ScrollState
        lateinit var scrollScope: CoroutineScope
        host {
            densityPxPerDp = LocalDensity.current.density
            scrollState = rememberScrollState()
            scrollScope = rememberCoroutineScope()
            CompositionLocalProvider(LocalTabContentEntranceState provides state) {
                ContentEntranceViewport(
                    Modifier.width(360.dp).height(320.dp),
                    tagPrefix = "TallArrival",
                ) {
                    Column(
                        Modifier.fillMaxSize()
                            .verticalScroll(scrollState)
                            .testTag("TallScroll"),
                    ) {
                        Spacer(Modifier.height(160.dp))
                        PageContentEntrance("tall") {
                            EntranceEffect(Unit) { starts.incrementAndGet() }
                            Box(Modifier.fillMaxWidth().height(520.dp).background(Color.White))
                        }
                        Spacer(Modifier.height(200.dp))
                    }
                }
            }
        }
        fun scrollToDp(dp: Float) {
            rule.runOnIdle {
                scrollScope.launch { scrollState.scrollTo((dp * densityPxPerDp).roundToInt()) }
            }
            rule.mainClock.advanceTimeBy(48)
            rule.waitForIdle()
        }
        // Tall module (520dp) in 320dp viewport: 160dp visible (50% of viewport < 75%).
        rule.mainClock.advanceTimeBy(1_000)
        assertTrue(
            "Tall module covering 50% of viewport must remain unrevealed",
            brightness(rule.onNodeWithTag("TallArrival:tall").captureToImage()) < 2f,
        )
        assertEquals(0, starts.get())

        // 220dp visible (68.75% of viewport < 75%): still unrevealed.
        scrollToDp(60f)
        rule.mainClock.advanceTimeBy(1_000)
        assertTrue(
            "Tall module covering 68.75% of viewport must remain unrevealed",
            brightness(rule.onNodeWithTag("TallArrival:tall").captureToImage()) < 2f,
        )
        assertEquals(0, starts.get())

        // 260dp visible (81.25% of viewport >= 75%): triggers cleanly without deadlocking.
        scrollToDp(100f)
        assertArrival("TallArrival:tall")
        assertEquals(1, starts.get())
        assertTrue(state.revealed["tall"] == true)
    }

    @Test
    fun recurring_emptyStateHasNoOneTapServiceSuggestions_andOrdinaryAddStillOpensForm() {
        var openAdd by mutableStateOf(false)
        rule.setContent {
            MaterialTheme {
                RecurringScreen(
                    state = FinanceUiState(isLoading = false),
                    onIntent = {},
                    showAddSheet = openAdd,
                    onDismissAddSheet = { openAdd = false },
                )
            }
        }
        rule.onNodeWithTag("RecurringList")
            .performScrollToNode(hasTestTag("RecurringArrival:empty"))
        rule.onNodeWithText(context.getString(R.string.ui_recurring_quick_presets)).assertDoesNotExist()
        rule.onNodeWithText(context.getString(R.string.btn_add_subscription)).assertDoesNotExist()
        // EmptyRecurringCard intentionally omits a duplicate inline Add button (showEmptyAddButton = false);
        // the ordinary Recurring add control in MainScreen (FAB / rail) opens the editor via showAddSheet.
        rule.runOnIdle { openAdd = true }
        rule.waitUntil(5_000) {
            rule.onAllNodes(hasText(context.getString(R.string.sub_name_label)) and hasSetTextAction()).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun host(content: @Composable () -> Unit) {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            MaterialTheme(colorScheme = lightColorScheme(surface = Color(0xFFCCCCCC),
                surfaceVariant = Color(0xFFCCCCCC), surfaceContainerLow = Color(0xFFCCCCCC))) {
                Box(Modifier.width(360.dp).height(440.dp).background(Color.Black)) { content() }
            }
        }
        rule.mainClock.advanceTimeByFrame()
        rule.waitForIdle()
    }

    private fun scrollToTag(listTag: String, tag: String) {
        // These indexes belong to the deterministic memory fixture, not screen coordinates.
        // ScrollToIndex jumps without an animated-scroll wait; the stable target tag verifies
        // the resulting UI. This lets the paused clock capture the entrance's first frames.
        val fixtureIndex = when (tag) {
            "AssetsArrival:summary", "RecurringArrival:summary" -> 0
            "HistoryArrival:analytics" -> 1
            "AssetsArrival:account:12" -> 16 // summary, filter, title, mode, group, then 12th account
            "RecurringArrival:subscription:12" -> 14 // summary, controls, heading, then 12th bill
            "HistoryArrival:transaction:12" -> 14 // period, analytics, date, then 12th expense
            else -> error("No fixture index for $tag")
        }
        rule.onNodeWithTag(listTag).performSemanticsAction(SemanticsActions.ScrollToIndex) {
            assertTrue(it(fixtureIndex))
        }
        rule.mainClock.advanceTimeBy(48)
        rule.waitForIdle()
        rule.onNodeWithTag(tag).assertExists()
    }

    private fun assertArrival(tag: String) {
        rule.mainClock.advanceTimeByFrame()
        val node = rule.onNodeWithTag(tag)
        // A replacement subtree can have identical bounds and opacity while restarting its effects.
        fun SemanticsNode.descendantIds(): List<Int> = children.flatMap { listOf(it.id) + it.descendantIds() }
        fun contentIds() = rule.onNodeWithTag(tag, useUnmergedTree = true)
            .fetchSemanticsNode().descendantIds()
        val initialBody = contentIds()
        val bounds = node.fetchSemanticsNode().boundsInRoot
        val initial = brightness(node.captureToImage())
        rule.mainClock.advanceTimeBy(220)
        val middle = brightness(node.captureToImage())
        rule.mainClock.advanceTimeBy(1_000)
        val complete = brightness(node.captureToImage())
        assertTrue("$tag fades in when visible: $initial -> $middle", middle > initial + 4f)
        assertTrue("$tag finishes at full opacity: $middle -> $complete", complete > middle + 4f)
        assertTrue("$tag must keep its content mounted", initialBody.intersect(contentIds().toSet()).isNotEmpty())
        assertEquals("Arrival must preserve layout geometry", bounds, node.fetchSemanticsNode().boundsInRoot)
    }

    private fun assertSettledAfterUpdate(tag: String, update: () -> Unit) {
        val node = rule.onNodeWithTag(tag)
        val before = brightness(node.captureToImage())
        rule.runOnIdle(update)
        rule.mainClock.advanceTimeBy(32)
        assertTrue("A financial update must not restart the entrance",
            abs(before - brightness(node.captureToImage())) < 6f)
        rule.mainClock.advanceTimeBy(1_000)
    }

    private fun assertSettledOnReturn(listTag: String, topTag: String, itemTag: String) {
        val before = brightness(rule.onNodeWithTag(itemTag).captureToImage())
        scrollToTag(listTag, topTag)
        rule.mainClock.advanceTimeBy(48)
        rule.onNodeWithTag(itemTag).assertDoesNotExist()
        scrollToTag(listTag, itemTag)
        rule.mainClock.advanceTimeBy(48)
        assertTrue("Lazy disposal must not replay an already seen arrival",
            abs(before - brightness(rule.onNodeWithTag(itemTag).captureToImage())) < 6f)
    }

    private fun brightness(bitmap: ImageBitmap): Float {
        val pixels = bitmap.toPixelMap()
        val values = mutableListOf<Float>()
        for (y in (bitmap.height * .25f).toInt() until (bitmap.height * .75f).toInt() step 3) {
            for (x in (bitmap.width * .2f).toInt() until (bitmap.width * .8f).toInt() step 3) {
                val pixel = pixels[x, y]
                values += (pixel.red + pixel.green + pixel.blue) * 255f / 3f
            }
        }
        return values.sorted()[values.size / 2]
    }
}
