package com.example.vibefinance.ui.home

import android.os.SystemClock
import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.click
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.vibefinance.data.entity.TransactionEntity
import com.example.vibefinance.ui.FinanceUiState
import com.example.vibefinance.ui.common.ContentEntranceState
import com.example.vibefinance.ui.common.LocalTabContentEntranceState
import com.example.vibefinance.ui.preferences.ExperiencePreferences
import com.example.vibefinance.ui.preferences.LocalExperience
import com.example.vibefinance.ui.preferences.MotionLevel
import java.util.concurrent.atomic.AtomicInteger
import java.io.File
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Startup, bento rows and chart scrolling were explored with ARTEMIS + ADB on Waydroid first. */
@RunWith(AndroidJUnit4::class)
class DailyCardEntranceTest {
    @get:Rule val rule = createComposeRule()

    @Test
    fun initialAndScrolledCards_arriveWithoutLayoutJumps_andDoNotReplayOnUpdatesOrReturn() {
        rule.mainClock.autoAdvance = false
        var state by mutableStateOf(FinanceUiState(isLoading = false))
        val budgetClicks = AtomicInteger(0)
        rule.setContent {
            MaterialTheme(colorScheme = lightColorScheme(surfaceVariant = Color(0xFFCCCCCC))) {
                // Short viewport: the first bento row is visible, but its second row is not.
                Box(Modifier.width(360.dp).height(440.dp).background(Color.Black)) {
                    HomeScreen(state = state, onIntent = {}, onOpenBudgetDialog = { budgetClicks.incrementAndGet() })
                }
            }
        }
        rule.mainClock.advanceTimeByFrame()
        awaitStagger()

        val hero = rule.onNodeWithTag("DailyArrival:hero")
        val wallet = rule.onNodeWithTag("DailyBudgetWallet", useUnmergedTree = true)
        val walletId = wallet.fetchSemanticsNode().id
        val heroSlot = hero.fetchSemanticsNode().boundsInRoot
        val initial = brightness(capture("hero-start", hero))
        rule.mainClock.advanceTimeBy(208)
        val arriving = brightness(capture("hero-mid", hero))
        rule.mainClock.advanceTimeBy(1_200)
        val settled = brightness(capture("hero-complete", hero))
        assertTrue("Initially visible cards must fade in over multiple frames", arriving > initial + 5f)
        assertTrue("The entrance must finish at full opacity", settled > arriving + 5f)
        assertEquals("Arrival must not change the measured slot", heroSlot, hero.fetchSemanticsNode().boundsInRoot)
        assertEquals("The wallet must stay mounted through arrival", walletId, wallet.fetchSemanticsNode().id)
        hero.performTouchInput { click() }
        rule.waitUntil(5_000) { budgetClicks.get() == 1 }

        // The second row shares a composed bento item with the first: it must still wait
        // for its own visibility rather than finish its animation during lazy prefetch.
        val list = rule.onNodeWithTag("DailyCardsList")
        val lowest = rule.onNodeWithTag("DailyArrival:lowest")
        val viewportHeight = list.fetchSemanticsNode().boundsInRoot.height
        fun scrollBy(pixels: Float) {
            // High-level scroll searching waits for layout while the clock is paused.
            // Dispatch native semantic ScrollBy, then drive scrolling and entrance frames.
            list.performSemanticsAction(SemanticsActions.ScrollBy) { action ->
                assertTrue("Daily list must accept semantic scrolling", action(0f, pixels))
            }
            rule.mainClock.advanceTimeBy(48)
        }
        fun showLowest() {
            val distance = lowest.fetchSemanticsNode().positionInRoot.y -
                list.fetchSemanticsNode().positionInRoot.y - viewportHeight * 0.1f
            scrollBy(distance)
        }
        // Only reveal ~40% of the below-the-fold card (<3/4 threshold): it must stay hidden.
        val listBounds = list.fetchSemanticsNode().boundsInRoot
        val lowestFullHeight = lowest.fetchSemanticsNode().size.height.toFloat()
        val partialDistance = lowest.fetchSemanticsNode().positionInRoot.y -
            (listBounds.bottom - lowestFullHeight * 0.4f)
        if (partialDistance > 0f && lowestFullHeight > 0f) {
            scrollBy(partialDistance)
            awaitStagger()
            rule.mainClock.advanceTimeBy(320)
            val partialBrightness = brightness(capture("lowest-partial", lowest))
            assertTrue("Card under 3/4 visibility must not start entering (brightness=$partialBrightness)",
                partialBrightness < initial + 12f)
        }
        showLowest()
        awaitStagger()
        val lowestSlot = lowest.fetchSemanticsNode().size
        val justVisible = brightness(capture("lowest-start", lowest))
        rule.mainClock.advanceTimeBy(208)
        val scrollingIn = brightness(capture("lowest-mid", lowest))
        rule.mainClock.advanceTimeBy(1_200)
        val fullyVisible = brightness(capture("lowest-complete", lowest))
        assertTrue("An offscreen bento child must start only when scrolled into view", scrollingIn > justVisible + 4f)
        assertTrue("The scrolled card must complete its fade", fullyVisible > scrollingIn + 4f)
        // Visible bounds change as scrolling uncovers the card; its full slot size must not.
        assertEquals(lowestSlot, lowest.fetchSemanticsNode().size)

        rule.runOnIdle {
            state = state.copy(transactions = listOf(TransactionEntity(
                id = 991, amount = 12.6, category = "Transport", accountId = 1,
                timestamp = System.currentTimeMillis(), description = "Entrance fixture"
            )))
        }
        rule.mainClock.advanceTimeByFrame()
        assertTrue("Financial updates must not restart an already visible card",
            abs(fullyVisible - brightness(capture("lowest-data-update", lowest))) < 6f)

        scrollBy(viewportHeight * 6f)
        rule.mainClock.advanceTimeBy(1_000)
        lowest.assertDoesNotExist()
        scrollBy(-viewportHeight * 8f)
        rule.mainClock.advanceTimeBy(1_000)
        showLowest()
        assertTrue("Scrolling back must retain the completed arrival",
            abs(fullyVisible - brightness(capture("lowest-revisited", lowest))) < 6f)
    }

    @Test
    fun budgetRow_stacksOnNarrowWidths_andSharesHeightWhenSideBySide() {
        rule.mainClock.autoAdvance = false
        val state = FinanceUiState(isLoading = false)
        var availableWidth by mutableStateOf(280.dp)
        rule.setContent {
            MaterialTheme {
                Box(Modifier.requiredWidth(availableWidth).height(800.dp)) {
                    HomeScreen(
                        state = state,
                        onIntent = {},
                        onOpenBudgetDialog = {},
                    )
                }
            }
        }
        for (width in listOf(280.dp, 360.dp, 600.dp, 840.dp)) {
            rule.runOnIdle { availableWidth = width }
            rule.mainClock.advanceTimeByFrame()
            val days = rule.onNodeWithTag("DailyArrival:days").fetchSemanticsNode().size
            val remaining = rule.onNodeWithTag("DailyArrival:remaining").fetchSemanticsNode().size
            assertTrue("Days Left must have positive dimensions at $width", days.width > 0)
            if (width == 280.dp) {
                val mosaic = rule.onNodeWithTag("DailyBentoTripleRow").fetchSemanticsNode().size
                val lowest = rule.onNodeWithTag("DailyArrival:lowest").fetchSemanticsNode().size
                val highest = rule.onNodeWithTag("DailyArrival:highest").fetchSemanticsNode().size
                assertEquals(remaining.width, mosaic.width)
                assertEquals(mosaic.height, days.height)
                assertTrue(days.height > lowest.height + highest.height)
                assertTrue(days.width < remaining.width)
            } else {
                assertEquals("Days Left must be square at $width", days.width, days.height)
                assertEquals("Both cards must share a height at $width", days.height, remaining.height)
            }
        }
    }

    @Test
    fun categoryRanksMoveBeforeSettlingAndEmptyStateCanRecover() {
        rule.mainClock.autoAdvance = false
        val initial = (1L..3L).map {
            TransactionEntity(id = it, amount = 40.0 - it * 10, category = "Group$it",
                accountId = 1, timestamp = System.currentTimeMillis())
        }
        var rows by mutableStateOf(initial)
        rule.setContent {
            MaterialTheme { CategoryDonutChart(FinanceUiState(isLoading = false, transactions = rows)) }
        }
        val first = rule.onNodeWithTag("DailyCategoryAnalyticsItem_Group1")
        fun top() = first.fetchSemanticsNode().boundsInRoot.top
        rule.mainClock.advanceTimeBy(1_200)
        val start = top()
        rule.runOnIdle { rows = initial.drop(1) + initial.first().copy(amount = 1.0) }
        rule.mainClock.advanceTimeBy(80)
        val mid = top()
        rule.mainClock.advanceTimeBy(800)
        val end = top()
        assertTrue("Rank should travel between slots: $start, $mid, $end", start < mid && mid < end)
        rule.runOnIdle { rows = emptyList() }
        rule.mainClock.advanceTimeBy(800)
        first.assertDoesNotExist()
        rule.runOnIdle { rows = initial }
        rule.mainClock.advanceTimeBy(1000)
        assertEquals(start, top(), 1f)
    }

    @Test
    fun categoryRingSweepsInWithoutMovingTheCard() {
        rule.mainClock.autoAdvance = false
        val now = System.currentTimeMillis()
        val rows = listOf("Food" to 805.0, "Shopping" to 448.0, "Transport" to 108.0,
            "Entertainment" to 88.0, "Groceries" to 76.0).mapIndexed { index, (name, value) ->
            TransactionEntity(id = index + 1L, amount = value, category = name, accountId = 1, timestamp = now)
        }
        rule.setContent {
            MaterialTheme {
                Box(Modifier.width(360.dp)) {
                    CategoryDonutChart(FinanceUiState(isLoading = false, transactions = rows))
                }
            }
        }
        val card = rule.onNodeWithTag("DailyCategoryAnalyticsCard")
        val ring = rule.onNodeWithTag("DailyCategoryDonutRing", useUnmergedTree = true)
        fun colouredPixels(): Int {
            val pixels = ring.captureToImage().toPixelMap()
            var count = 0
            for (y in 0 until pixels.height) for (x in 0 until pixels.width) {
                val c = pixels[x, y]
                if (maxOf(c.red, c.blue, c.green) - minOf(c.red, c.blue, c.green) > .22f) count++
            }
            return count
        }
        rule.mainClock.advanceTimeBy(48)
        val bounds = card.fetchSemanticsNode().boundsInRoot
        val start = colouredPixels()
        rule.mainClock.advanceTimeBy(240)
        val middle = colouredPixels()
        capture("category-mid", card)
        rule.mainClock.advanceTimeBy(1_000)
        val end = colouredPixels()
        capture("category-complete", card)
        assertTrue("Sweep pixel counts $start, $middle, $end", start < middle && middle < end)
        assertEquals(bounds, card.fetchSemanticsNode().boundsInRoot)
        // The last, smallest slice must expand without obscuring its neighbours.
        rule.onNodeWithTag("DailyCategoryAnalyticsItem_Groceries").performClick()
        rule.mainClock.advanceTimeBy(600)
        capture("category-small-selected", card)
    }

    @Test
    fun categoryChartWaitsForThreeQuartersVisibilityBeforeSweeping() {
        rule.mainClock.autoAdvance = false
        val now = System.currentTimeMillis()
        val rows = listOf("Food" to 805.0, "Shopping" to 448.0, "Transport" to 108.0,
            "Entertainment" to 88.0, "Groceries" to 76.0).mapIndexed { index, (name, value) ->
            TransactionEntity(id = index + 1L, amount = value, category = name, accountId = 1, timestamp = now)
        }
        rule.setContent {
            MaterialTheme {
                Box(
                    Modifier
                        .width(360.dp)
                        .height(420.dp)
                        .clipToBounds()
                        .testTag("CategoryViewport")
                        .verticalScroll(rememberScrollState())
                ) {
                    Column {
                        // Push card so ~200dp (~43% of card) is visible (<75%) while the donut ring itself is in view.
                        Spacer(Modifier.height(220.dp))
                        CategoryDonutChart(FinanceUiState(isLoading = false, transactions = rows))
                        Spacer(Modifier.height(120.dp))
                    }
                }
            }
        }
        val viewport = rule.onNodeWithTag("CategoryViewport")
        val card = rule.onNodeWithTag("DailyCategoryAnalyticsCard")
        val ring = rule.onNodeWithTag("DailyCategoryDonutRing", useUnmergedTree = true)
        fun colouredPixels(): Int {
            val pixels = ring.captureToImage().toPixelMap()
            var count = 0
            for (y in 0 until pixels.height) for (x in 0 until pixels.width) {
                val c = pixels[x, y]
                if (maxOf(c.red, c.blue, c.green) - minOf(c.red, c.blue, c.green) > .22f) count++
            }
            return count
        }
        rule.mainClock.advanceTimeBy(600)
        assertEquals("Donut ring must not start sweeping when card is under 3/4 visible", 0, colouredPixels())

        val scrollAmount = card.fetchSemanticsNode().positionInRoot.y - viewport.fetchSemanticsNode().positionInRoot.y
        viewport.performSemanticsAction(SemanticsActions.ScrollBy) { action -> action(0f, scrollAmount) }
        rule.mainClock.advanceTimeBy(48)
        val afterVisibleStart = colouredPixels()
        rule.mainClock.advanceTimeBy(240)
        val middle = colouredPixels()
        rule.mainClock.advanceTimeBy(1_000)
        val end = colouredPixels()
        assertTrue("Donut should sweep smoothly once >=3/4 visible: $afterVisibleStart, $middle, $end",
            afterVisibleStart < middle && middle < end)
    }

    @Test
    fun receiptDropsAndCurlsOnlyInsideIconWithoutReplaying() {
        rule.mainClock.autoAdvance = false
        val tab = ContentEntranceState()
        var shown by mutableStateOf(true)
        var total by mutableStateOf(3275.0)
        var motion by mutableStateOf(MotionLevel.FULL)
        rule.setContent {
            MaterialTheme {
                CompositionLocalProvider(
                    LocalTabContentEntranceState provides tab,
                    LocalExperience provides ExperiencePreferences(motion = motion)
                ) {
                    if (shown) {
                        val item = TransactionEntity(accountId = 1, category = "Food", amount = total, timestamp = 0)
                        TotalExpensesRow(
                            FinanceUiState(isLoading = false, transactions = listOf(item)),
                            onViewAllClick = {}, modifier = Modifier.width(360.dp).testTag("expense-card")
                        )
                    }
                }
            }
        }
        val card = rule.onNodeWithTag("expense-card")
        val icon = rule.onNodeWithTag("DailyExpenseReceipt", useUnmergedTree = true)
        rule.mainClock.advanceTimeByFrame()
        val initial = card.captureToImage().asAndroidBitmap()
        val bounds = card.fetchSemanticsNode().boundsInRoot
        val area = icon.fetchSemanticsNode().boundsInRoot.translate(-bounds.topLeft)
        fun paperBottom(): Int {
            val frame = card.captureToImage().asAndroidBitmap()
            assertEquals(bounds, card.fetchSemanticsNode().boundsInRoot)
            var bottom = -1
            for (y in 0 until initial.height) for (x in 0 until initial.width) {
                if (frame.getPixel(x, y) == initial.getPixel(x, y)) continue
                assertTrue("Movement outside icon at $x, $y", x >= area.left && x < area.right &&
                    y >= area.top && y < area.bottom)
                bottom = y
            }
            return bottom
        }
        rule.mainClock.advanceTimeBy(240)
        val falling = paperBottom()
        rule.mainClock.advanceTimeBy(240)
        val landed = paperBottom()
        rule.mainClock.advanceTimeBy(240)
        val curled = paperBottom()
        rule.mainClock.advanceTimeBy(640)
        val settled = paperBottom()
        assertTrue("Paper falls, rolls up and settles: $falling $landed $curled $settled",
            falling >= 0 && falling < landed && curled < landed && settled > curled)
        val complete = icon.captureToImage().asAndroidBitmap()
        rule.runOnIdle { total += 25.0 }
        rule.mainClock.advanceTimeBy(176)
        assertTrue(complete.sameAs(icon.captureToImage().asAndroidBitmap()))
        rule.runOnIdle { shown = false }
        rule.mainClock.advanceTimeBy(64)
        rule.runOnIdle { shown = true }
        rule.mainClock.advanceTimeBy(176)
        assertTrue(complete.sameAs(icon.captureToImage().asAndroidBitmap()))
        rule.runOnIdle { shown = false; tab.revealed.clear(); motion = MotionLevel.REDUCED }
        rule.mainClock.advanceTimeBy(64)
        rule.runOnIdle { shown = true }
        rule.mainClock.advanceTimeBy(64)
        assertTrue(complete.sameAs(icon.captureToImage().asAndroidBitmap()))
    }

    @Test
    fun walletDepositsOnlyInsideTheIcon() {
        rule.mainClock.autoAdvance = false
        val tab = ContentEntranceState()
        var shown by mutableStateOf(true)
        var motion by mutableStateOf(MotionLevel.FULL)
        var amount by mutableStateOf(9000.0)
        rule.setContent {
            MaterialTheme {
                CompositionLocalProvider(
                    LocalTabContentEntranceState provides tab,
                    LocalExperience provides ExperiencePreferences(motion = motion)
                ) {
                    if (shown) WholeBudgetCard(
                        // Omit the independent period badge and progress animations for this pixel test.
                        budget = amount, startDate = 0L, endDate = 0L,
                        modifier = Modifier.width(360.dp).testTag("budget-card")
                    )
                }
            }
        }
        val card = rule.onNodeWithTag("budget-card")
        val icon = rule.onNodeWithTag("DailyBudgetWallet", useUnmergedTree = true)
        rule.mainClock.advanceTimeByFrame()
        val bounds = card.fetchSemanticsNode().boundsInRoot
        val area = icon.fetchSemanticsNode().boundsInRoot.translate(-bounds.topLeft)
        val initial = card.captureToImage().asAndroidBitmap()
        fun sample(delta: Long): Bitmap {
            rule.mainClock.advanceTimeBy(delta)
            val frame = card.captureToImage().asAndroidBitmap()
            assertEquals(bounds, card.fetchSemanticsNode().boundsInRoot)
            for (y in 0 until initial.height) for (x in 0 until initial.width) {
                if (frame.getPixel(x, y) == initial.getPixel(x, y)) continue
                assertTrue("Movement outside wallet at $x, $y", x >= area.left && x < area.right &&
                    y >= area.top && y < area.bottom)
            }
            return icon.captureToImage().asAndroidBitmap()
        }
        val open = sample(176)
        val first = sample(192)
        val second = sample(192)
        val closing = sample(304)
        val settled = sample(512)
        assertTrue(!open.sameAs(first) && !first.sameAs(second) && !closing.sameAs(settled))
        rule.runOnIdle { amount += 100 }
        rule.mainClock.advanceTimeBy(192)
        assertTrue(settled.sameAs(icon.captureToImage().asAndroidBitmap()))
        rule.runOnIdle { shown = false }
        rule.mainClock.advanceTimeBy(64)
        rule.runOnIdle { shown = true }
        rule.mainClock.advanceTimeBy(192)
        assertTrue(settled.sameAs(icon.captureToImage().asAndroidBitmap()))
        rule.runOnIdle { shown = false; tab.revealed.clear(); motion = MotionLevel.MINIMAL }
        rule.mainClock.advanceTimeBy(64)
        rule.runOnIdle { shown = true }
        rule.mainClock.advanceTimeBy(192)
        assertTrue(settled.sameAs(icon.captureToImage().asAndroidBitmap()))
    }

    private fun awaitStagger() {
        // Coroutine delays use real time; the actual fade/translation use the controlled clock.
        val start = SystemClock.elapsedRealtime()
        rule.waitUntil(5_000) { SystemClock.elapsedRealtime() - start >= 260 }
    }

    private fun capture(name: String, node: SemanticsNodeInteraction): ImageBitmap {
        val image = node.captureToImage()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val folder = File(context.getExternalFilesDir(null) ?: context.filesDir, "daily-card-entrance-test-frames")
        check(folder.exists() || folder.mkdirs())
        File(folder, "$name.png").outputStream().use {
            check(image.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it))
        }
        return image
    }

    private fun brightness(image: ImageBitmap): Float {
        val pixels = image.toPixelMap()
        val values = ArrayList<Float>()
        for (y in image.height / 4 until image.height * 3 / 4) {
            for (x in image.width / 5 until image.width * 4 / 5) {
                val color = pixels[x, y]
                values.add((color.red + color.green + color.blue) * 255f / 3f)
            }
        }
        return values.sorted()[values.size / 2]
    }
}
