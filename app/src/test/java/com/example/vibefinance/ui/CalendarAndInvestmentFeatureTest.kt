package com.example.vibefinance.ui

import com.example.vibefinance.data.calendar.CalendarCashflowRule
import com.example.vibefinance.data.calendar.CalendarCashflowType
import com.example.vibefinance.data.calendar.CalendarEventInstance
import com.example.vibefinance.data.calendar.CalendarLinkScope
import com.example.vibefinance.data.calendar.CalendarLinkSnapshot
import com.example.vibefinance.data.calendar.CalendarLinkStore
import com.example.vibefinance.data.calendar.CalendarOccurrenceResolution
import com.example.vibefinance.data.calendar.OccurrenceResolutionStatus
import com.example.vibefinance.data.investment.InvestmentAssetClass
import com.example.vibefinance.data.investment.InvestmentHolding
import com.example.vibefinance.data.investment.InvestmentQuote
import com.example.vibefinance.data.investment.InvestmentQuoteRepository
import com.example.vibefinance.data.investment.QuoteProviderId
import com.example.vibefinance.data.investment.SymbolNormalizer
import com.example.vibefinance.ui.common.FilePickerOption
import com.example.vibefinance.ui.common.sortFilePickerOptions
import com.example.vibefinance.util.CalendarCashflowMatcher
import com.example.vibefinance.util.GoogleFinanceNotificationParser
import com.example.vibefinance.util.InvestmentValuationEngine
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CalendarAndInvestmentFeatureTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun filePickerSorting_ranksPhoneNativeFileManagerBeforeDocumentsUi() {
        val sorted = sortFilePickerOptions(
            listOf(
                FilePickerOption("com.google.android.documentsui", "A", "Files", "ACTION_GET_CONTENT", isSystemDocumentsUi = true),
                FilePickerOption("com.sec.android.app.myfiles", "B", "My Files", "com.sec.android.app.myfiles.PICK_DATA", isSystemDocumentsUi = false),
                FilePickerOption("com.google.android.apps.nbu.files", "C", "Files by Google", "ACTION_GET_CONTENT", isSystemDocumentsUi = false),
            )
        )
        assertEquals("com.sec.android.app.myfiles", sorted.first().packageName)
        assertEquals("com.google.android.documentsui", sorted.last().packageName)
    }

    @Test
    fun calendarMatcher_recognizesRecurringSeriesAnd30MinLiveWindowAfterEnd() {
        val rule = CalendarCashflowRule(
            ruleId = "r1",
            calendarId = 1L,
            eventId = 100L,
            scope = CalendarLinkScope.RECURRING_SERIES,
            cachedTitle = "Weekly Tutoring",
            type = CalendarCashflowType.INCOME,
            expectedAmount = 600.0,
            category = "Side Income",
        )
        val t0 = 1_700_000_000_000L
        val hour = 3_600_000L
        val week = 7L * 86_400_000L
        val instances = listOf(
            CalendarEventInstance(1L, 100L, "Weekly Tutoring", t0, t0 + hour, false, isRecurring = true, rrule = "FREQ=WEEKLY"),
            CalendarEventInstance(1L, 100L, "Weekly Tutoring", t0 + week, t0 + week + hour, false, isRecurring = true, rrule = "FREQ=WEEKLY"),
            CalendarEventInstance(1L, 100L, "Weekly Tutoring", t0 + 2 * week, t0 + 2 * week + hour, false, isRecurring = true, rrule = "FREQ=WEEKLY"),
        )
        val skippedFirst = listOf(
            CalendarOccurrenceResolution(instances[0].occurrenceKey, "r1", OccurrenceResolutionStatus.SKIPPED, null, t0 + hour)
        )

        // Exactly 10 minutes after the 2nd occurrence finished -> inside 30-min Live Notification window
        val now = instances[1].endMillis + 10 * 60_000L
        val items = CalendarCashflowMatcher.buildItems(listOf(rule), instances, skippedFirst, now)
        assertEquals(2, items.size) // 1st skipped, 2nd & 3rd remain
        val active = items.first()
        assertTrue(active.isRecurring)
        assertTrue(active.isDueNow)
        assertTrue(active.isInLiveNotificationWindow)
        assertEquals(20 * 60_000L, active.liveNotificationRemainingMs)

        // 35 minutes after finish -> Live Notification expired, still due on Daily card
        val afterWindow = CalendarCashflowMatcher.buildItems(
            listOf(rule),
            instances,
            skippedFirst,
            instances[1].endMillis + 35 * 60_000L,
        )
        assertFalse(afterWindow.first().isInLiveNotificationWindow)
        assertTrue(afterWindow.first().isDueNow)
    }

    @Test
    fun calendarLinkStore_roundTripSerialization() {
        val snap = CalendarLinkSnapshot(
            enabled = true,
            liveReminderEnabled = true,
            selectedCalendarIds = setOf(1L, 2L),
            rules = listOf(
                CalendarCashflowRule(
                    ruleId = "rule-abc",
                    calendarId = 1L,
                    eventId = 42L,
                    scope = CalendarLinkScope.RECURRING_SERIES,
                    cachedTitle = "Gym PT",
                    type = CalendarCashflowType.EXPENSE,
                    expectedAmount = 500.0,
                    category = "Health",
                    accountId = 9L,
                )
            ),
        )
        val decoded = CalendarLinkStore.deserialize(CalendarLinkStore.serialize(snap))
        assertEquals(snap.enabled, decoded.enabled)
        assertEquals(snap.selectedCalendarIds, decoded.selectedCalendarIds)
        assertEquals(1, decoded.rules.size)
        assertEquals(CalendarLinkScope.RECURRING_SERIES, decoded.rules.first().scope)
        assertEquals(500.0, decoded.rules.first().expectedAmount, 0.001)
    }

    @Test
    fun symbolNormalizer_andProviderParsers_handleHkUsEtfAndCrypto() {
        assertEquals("0700.HK" to InvestmentAssetClass.HK_EQUITY, SymbolNormalizer.normalize("700"))
        assertEquals("0700.HK" to InvestmentAssetClass.HK_EQUITY, SymbolNormalizer.normalize("00700.hk"))
        assertEquals("0700.HK", SymbolNormalizer.toYahooSymbol("0700.HK", InvestmentAssetClass.HK_EQUITY))
        assertEquals("BRK-B", SymbolNormalizer.toYahooSymbol("BRK.B", InvestmentAssetClass.US_EQUITY))
        assertEquals("AAPL", SymbolNormalizer.toYahooSymbol("AAPL", InvestmentAssetClass.US_EQUITY))
        assertEquals("700.hk", SymbolNormalizer.toStooqSymbol("0700.HK", InvestmentAssetClass.HK_EQUITY))
        assertEquals("aapl.us", SymbolNormalizer.toStooqSymbol("AAPL", InvestmentAssetClass.US_EQUITY))
        assertEquals("0700:HKEX", SymbolNormalizer.toTwelveDataQuery("0700.HK", InvestmentAssetClass.HK_EQUITY))
        assertEquals("bitcoin", SymbolNormalizer.toCoinGeckoId("BTC"))

        val now = 1_700_000_000_000L
        val yahooUsJson = """{"chart":{"result":[{"meta":{"currency":"USD","symbol":"AAPL","regularMarketPrice":344.28,"chartPreviousClose":340.0,"regularMarketTime":1798500000}}]}}"""
        val yahooUs = InvestmentQuoteRepository.parseYahooChartJson("AAPL", InvestmentAssetClass.US_EQUITY, yahooUsJson, now)
        assertEquals(344.28, yahooUs.unitPrice, 0.001)
        assertEquals("USD", yahooUs.quoteCurrency)
        assertEquals(QuoteProviderId.YAHOO_FINANCE, yahooUs.provider)
        assertEquals(((344.28 - 340.0) / 340.0) * 100.0, yahooUs.changePercent!!, 0.01)

        val yahooHkJson = """{"chart":{"result":[{"meta":{"currency":"HKD","symbol":"0700.HK","regularMarketPrice":351.80,"chartPreviousClose":350.0,"regularMarketTime":1798500000}}]}}"""
        val yahooHk = InvestmentQuoteRepository.parseYahooChartJson("0700.HK", InvestmentAssetClass.HK_EQUITY, yahooHkJson, now)
        assertEquals(351.80, yahooHk.unitPrice, 0.001)
        assertEquals("HKD", yahooHk.quoteCurrency)
        assertEquals(QuoteProviderId.YAHOO_FINANCE, yahooHk.provider)

        val stooqCsv = "Symbol,Date,Time,Open,High,Low,Close,Volume\n700.HK,2026-12-05,16:08:00,400.0,415.0,398.0,412.6,12000000"
        val stooqQuote = InvestmentQuoteRepository.parseStooqCsv("0700.HK", InvestmentAssetClass.HK_EQUITY, stooqCsv, now)
        assertEquals(412.6, stooqQuote.unitPrice, 0.001)
        assertEquals("HKD", stooqQuote.quoteCurrency)
        assertEquals(QuoteProviderId.STOOQ_EOD, stooqQuote.provider)

        val cgJson = """{"bitcoin":{"hkd":755000.5,"usd":96800.0,"hkd_24h_change":2.45}}"""
        val cgQuote = InvestmentQuoteRepository.parseCoinGeckoSimplePrice("BTC", "bitcoin", cgJson, now)
        assertEquals(755000.5, cgQuote.unitPrice, 0.001)
        assertEquals("HKD", cgQuote.quoteCurrency)

        val tdJson = """{"price":"448.27"}"""
        val tdQuote = InvestmentQuoteRepository.parseTwelveDataPrice("MSFT", InvestmentAssetClass.US_EQUITY, tdJson, now)
        assertEquals(448.27, tdQuote.unitPrice, 0.001)

        val fhJson = """{"c":225.4,"dp":1.15}"""
        val fhQuote = InvestmentQuoteRepository.parseFinnhubQuote("AAPL", InvestmentAssetClass.US_EQUITY, fhJson, now)
        assertEquals(225.4, fhQuote.unitPrice, 0.001)
    }

    @Test
    fun googleFinanceNotificationParser_parsesRealScreenshotFormatAndChineseVariant() {
        val tracked = listOf(
            InvestmentHolding(
                accountId = 5L,
                canonicalSymbol = "MSFT",
                displayName = "Microsoft Corp",
                assetClass = InvestmentAssetClass.US_EQUITY,
                quantity = 10.0,
            ),
            InvestmentHolding(
                accountId = 5L,
                canonicalSymbol = "0700.HK",
                displayName = "騰訊控股",
                assetClass = InvestmentAssetClass.HK_EQUITY,
                quantity = 100.0,
            ),
        )

        val msft = GoogleFinanceNotificationParser.parse(
            packageName = GoogleFinanceNotificationParser.GOOGLE_APP_PACKAGE,
            title = "MSFT is down 4.0%",
            text = "📉 Microsoft Corp fell to \$448.27 today",
            trackedHoldings = tracked,
            timestampMillis = 1_700_000_000_000L,
        )
        assertNotNull(msft)
        assertEquals("MSFT", msft!!.canonicalSymbol)
        assertEquals(448.27, msft.unitPrice, 0.001)
        assertEquals("USD", msft.quoteCurrency)
        assertEquals(-4.0, msft.changePercent!!, 0.001)
        assertEquals(QuoteProviderId.GOOGLE_FINANCE_NOTIFICATION, msft.provider)

        val hk = GoogleFinanceNotificationParser.parse(
            packageName = GoogleFinanceNotificationParser.GOOGLE_APP_PACKAGE,
            title = "0700.HK 上漲 2.1%",
            text = "📈 騰訊控股今日升至 HK\$412.60",
            trackedHoldings = tracked,
            timestampMillis = 1_700_000_000_000L,
        )
        assertNotNull(hk)
        assertEquals("0700.HK", hk!!.canonicalSymbol)
        assertEquals(412.60, hk.unitPrice, 0.001)
        assertEquals("HKD", hk.quoteCurrency)
        assertEquals(2.1, hk.changePercent!!, 0.001)

        // Unrelated package or notification without an explicit price is ignored safely.
        assertNull(
            GoogleFinanceNotificationParser.parse(
                packageName = "com.example.other",
                title = "MSFT is down 4.0%",
                text = "Microsoft Corp fell to \$448.27 today",
                trackedHoldings = tracked,
            )
        )
        assertNull(
            GoogleFinanceNotificationParser.parse(
                packageName = GoogleFinanceNotificationParser.GOOGLE_APP_PACKAGE,
                title = "MSFT is down 4.0%",
                text = "Markets are moving today",
                trackedHoldings = tracked,
            )
        )
    }

    @Test
    fun investmentRepositoryCacheAndValuationEngine_workOfflineAndKeepBigDecimalPrecision() = runBlocking {
        var now = 1_700_000_000_000L
        var fetchCalls = 0
        val repo = InvestmentQuoteRepository(
            cacheDirectory = tempFolder.newFolder("quotes"),
            clock = { now },
            preferredEquityProvider = { QuoteProviderId.STOOQ_EOD },
            customFetch = { sym, cls, prov ->
                fetchCalls++
                if (fetchCalls == 1) {
                    InvestmentQuote(sym, cls, 448.27, "USD", "2026-12-05", now, prov)
                } else {
                    throw RuntimeException("Offline")
                }
            }
        )

        val first = repo.loadQuote("MSFT", InvestmentAssetClass.US_EQUITY, forceRefresh = false)
        assertEquals(448.27, first.quote!!.unitPrice, 0.001)
        assertEquals(1, fetchCalls)

        // Within 15-min TTL -> cache hit, no network call
        now += 5 * 60_000L
        val cached = repo.loadQuote("MSFT", InvestmentAssetClass.US_EQUITY, forceRefresh = false)
        assertEquals(1, fetchCalls)
        assertFalse(cached.offline)

        // Force refresh fails -> falls back to cached quote cleanly
        val offlineFallback = repo.loadQuote("MSFT", InvestmentAssetClass.US_EQUITY, forceRefresh = true)
        assertTrue(offlineFallback.offline)
        assertEquals(448.27, offlineFallback.quote!!.unitPrice, 0.001)

        val holding = InvestmentHolding(
            accountId = 1L,
            canonicalSymbol = "MSFT",
            displayName = "Microsoft Corp",
            assetClass = InvestmentAssetClass.US_EQUITY,
            quantity = 10.0,
            averageCost = 400.0,
        )
        val valuation = InvestmentValuationEngine.evaluate(holding, offlineFallback.quote, fxRateToHkd = 7.8)
        assertEquals(4482.70, valuation.marketValueInQuoteCurrency, 0.001)
        assertEquals(34965.06, valuation.marketValueInHkd, 0.001)
        assertEquals(3765.06, valuation.unrealizedPnlInHkd!!, 0.001)

        // Market value (8370) + quantity (100) -> implied unit price 83.70
        val implied = com.example.vibefinance.ui.accounts.computeImpliedUnitPrice(8370.0, 100.0)
        assertNotNull(implied)
        assertEquals(83.70, implied!!, 0.0001)
        assertNull(com.example.vibefinance.ui.accounts.computeImpliedUnitPrice(8370.0, 0.0))

        // Auto-sync runs for linked holdings unless the user explicitly opted out after accepting disclaimer.
        assertFalse(
            com.example.vibefinance.data.investment.InvestmentQuoteSyncEngine.shouldAutoSync(
                com.example.vibefinance.data.investment.InvestmentSettingsState(),
                emptyList(),
            )
        )
        assertTrue(
            com.example.vibefinance.data.investment.InvestmentQuoteSyncEngine.shouldAutoSync(
                com.example.vibefinance.data.investment.InvestmentSettingsState(quoteSyncEnabled = false, disclaimerAccepted = false),
                listOf(holding),
            )
        )
        assertFalse(
            com.example.vibefinance.data.investment.InvestmentQuoteSyncEngine.shouldAutoSync(
                com.example.vibefinance.data.investment.InvestmentSettingsState(quoteSyncEnabled = false, disclaimerAccepted = true),
                listOf(holding),
            )
        )
        assertTrue(
            com.example.vibefinance.data.investment.InvestmentQuoteSyncEngine.shouldAutoSync(
                com.example.vibefinance.data.investment.InvestmentSettingsState(quoteSyncEnabled = true, disclaimerAccepted = true),
                listOf(holding),
            )
        )
    }
}
