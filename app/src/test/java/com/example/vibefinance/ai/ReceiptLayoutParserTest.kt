package com.example.vibefinance.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class ReceiptLayoutParserTest {

    private fun token(text: String, left: Float, top: Float, right: Float, bottom: Float): OcrToken =
        OcrToken(text = text, left = left, top = top, right = right, bottom = bottom)

    private fun page(tokens: List<OcrToken>, width: Int = 1000, height: Int = 1600): OcrPage =
        OcrPage(width = width, height = height, tokens = tokens)

    @Test
    fun hkSupermarketWithOctopusRemainingBalance_picksTotalNotRemainingValue() {
        val tokens = listOf(
            token("WELLCOME SUPERMARKET 惠康", 180f, 60f, 820f, 115f),
            token("SHOP G12, G/F, TAI KOO SHING", 140f, 130f, 860f, 165f),
            token("TEL: 2567 8901", 280f, 180f, 700f, 212f),
            token("27/12/2026 18:42", 100f, 230f, 460f, 260f),
            token("FRESH MILK 1L", 80f, 340f, 520f, 372f),
            token("26.90", 780f, 342f, 920f, 374f),
            token("ORGANIC EGGS", 80f, 400f, 490f, 432f),
            token("38.60", 780f, 402f, 920f, 434f),
            token("JAPANESE RICE 5KG", 80f, 460f, 560f, 492f),
            token("63.00", 780f, 462f, 920f, 494f),
            token("TOTAL 合計", 80f, 600f, 420f, 646f),
            token("HK$ 128.50", 690f, 602f, 920f, 648f),
            token("OCTOPUS 八達通", 80f, 680f, 460f, 712f),
            token("128.50", 780f, 682f, 920f, 714f),
            token("REMAINING VALUE 餘額", 80f, 740f, 560f, 772f),
            token("HK$ 342.80", 700f, 742f, 920f, 774f)
        )

        val result = ReceiptLayoutParser.parse(
            page = page(tokens),
            knownMerchants = listOf("Wellcome Supermarket", "ParknShop"),
            expenseCategories = listOf("Food", "Transport", "Shopping", "Utilities", "Other")
        )

        assertNotNull(result)
        assertEquals("Wellcome Supermarket", result!!.merchantName)
        assertEquals(128.50, result.totalAmount, 0.001)
        assertEquals("HKD", result.currencyCode)
        assertEquals("Food", result.category)
        assertNotNull(result.receiptDateMillis)
        assertTrue(result.confidence >= 0.80f)
    }

    @Test
    fun restaurantWithSubtotalAnd10PercentServiceCharge_picksFinalTotal() {
        val tokens = listOf(
            token("翠華餐廳 TSUI WAH RESTAURANT", 140f, 70f, 860f, 120f),
            token("TABLE: 12   PAX: 2", 80f, 160f, 520f, 192f),
            token("2026-12-27 13:15", 80f, 205f, 440f, 237f),
            token("海南雞飯", 80f, 320f, 360f, 352f),
            token("$98.00", 760f, 322f, 910f, 354f),
            token("魚蛋河", 80f, 380f, 320f, 412f),
            token("$62.00", 760f, 382f, 910f, 414f),
            token("SUBTOTAL 小計", 80f, 520f, 450f, 552f),
            token("$160.00", 750f, 522f, 910f, 554f),
            token("10% SERVICE CHARGE 服務費", 80f, 580f, 620f, 612f),
            token("$16.00", 770f, 582f, 910f, 614f),
            token("TOTAL 總計", 80f, 660f, 420f, 706f),
            token("$176.00", 730f, 662f, 910f, 708f)
        )

        val result = ReceiptLayoutParser.parse(page(tokens), defaultCurrencyCode = "HKD")

        assertNotNull(result)
        assertEquals("翠華餐廳 TSUI WAH RESTAURANT", result!!.merchantName)
        assertEquals(176.00, result.totalAmount, 0.001)
        assertEquals("HKD", result.currencyCode)
        assertEquals("Food", result.category)
    }

    @Test
    fun convenienceStoreCashTenderedAndChange_picksNetTotal() {
        val tokens = listOf(
            token("7-ELEVEN", 360f, 60f, 640f, 112f),
            token("G/F, 18 NATHAN ROAD, KOWLOON", 120f, 130f, 880f, 162f),
            token("VITA LEMON TEA", 80f, 280f, 480f, 312f),
            token("12.00", 790f, 282f, 920f, 314f),
            token("ONIGIRI SALMON", 80f, 340f, 490f, 372f),
            token("20.00", 790f, 342f, 920f, 374f),
            token("總計", 80f, 470f, 240f, 512f),
            token("$32.00", 760f, 472f, 920f, 514f),
            token("收現金", 80f, 540f, 280f, 572f),
            token("$50.00", 760f, 542f, 920f, 574f),
            token("找續", 80f, 600f, 240f, 632f),
            token("$18.00", 760f, 602f, 920f, 634f)
        )

        val result = ReceiptLayoutParser.parse(page(tokens))

        assertNotNull(result)
        assertEquals("7-ELEVEN", result!!.merchantName)
        assertEquals(32.00, result.totalAmount, 0.001)
        assertEquals("HKD", result.currencyCode)
        assertEquals("Food", result.category)
    }

    @Test
    fun hkTaxiReceipt_extractsTotalFareAndTransportCategory() {
        val tokens = listOf(
            token("香港的士 HONG KONG TAXI", 180f, 60f, 820f, 110f),
            token("TAXI NO: AB1234", 80f, 150f, 460f, 182f),
            token("2026年12月27日 22:10", 80f, 200f, 560f, 232f),
            token("起錶 FLAG FALL", 80f, 310f, 460f, 342f),
            token("HK$29.00", 740f, 312f, 920f, 344f),
            token("路程 DISTANCE", 80f, 370f, 460f, 402f),
            token("6.8 km", 760f, 372f, 920f, 404f),
            token("隧道費 TUNNEL", 80f, 430f, 460f, 462f),
            token("HK$20.00", 740f, 432f, 920f, 464f),
            token("總車費 TOTAL FARE", 80f, 540f, 520f, 586f),
            token("HK$86.50", 710f, 542f, 920f, 588f)
        )

        val result = ReceiptLayoutParser.parse(page(tokens))

        assertNotNull(result)
        assertEquals(86.50, result!!.totalAmount, 0.001)
        assertEquals("HKD", result.currencyCode)
        assertEquals("Transport", result.category)
        assertNotNull(result.receiptDateMillis)
        val cal = Calendar.getInstance().apply { timeInMillis = result.receiptDateMillis!! }
        assertEquals(2026, cal.get(Calendar.YEAR))
        assertEquals(Calendar.DECEMBER, cal.get(Calendar.MONTH))
        assertEquals(27, cal.get(Calendar.DAY_OF_MONTH))
    }

    @Test
    fun skewedTwoColumnThermalReceipt_reconstructsRowsAndExtractsTotal() {
        // Right column shifted down slightly due to paper skew
        val tokens = listOf(
            token("PACIFIC COFFEE", 240f, 70f, 740f, 120f),
            token("LATTE GRANDE", 80f, 300f, 420f, 336f),
            token("$46.00", 760f, 316f, 920f, 352f),
            token("CROISSANT", 80f, 370f, 360f, 406f),
            token("$28.00", 760f, 386f, 920f, 422f),
            token("TOTAL", 80f, 500f, 260f, 544f),
            token("HK$ 74.00", 710f, 518f, 920f, 562f)
        )

        val result = ReceiptLayoutParser.parse(page(tokens))

        assertNotNull(result)
        assertEquals("PACIFIC COFFEE", result!!.merchantName)
        assertEquals(74.00, result.totalAmount, 0.001)
        assertEquals("HKD", result.currencyCode)
        assertEquals("Food", result.category)
    }

    @Test
    fun jpyReceiptWithTaxInclusiveAnnotation_parsesJpyAndIntegerTotal() {
        val tokens = listOf(
            token("ファミリーマート 新宿店", 180f, 60f, 820f, 112f),
            token("おにぎり ツナマヨ", 80f, 280f, 520f, 314f),
            token("¥168", 780f, 282f, 920f, 316f),
            token("弁当 唐揚げ", 80f, 340f, 460f, 374f),
            token("¥598", 780f, 342f, 920f, 376f),
            token("抹茶ラテ", 80f, 400f, 400f, 434f),
            token("¥714", 780f, 402f, 920f, 436f),
            token("合計 (税込)", 80f, 540f, 420f, 586f),
            token("¥1,480", 720f, 542f, 920f, 588f),
            token("お預り", 80f, 620f, 300f, 652f),
            token("¥2,000", 740f, 622f, 920f, 654f)
        )

        val result = ReceiptLayoutParser.parse(page(tokens), defaultCurrencyCode = "HKD")

        assertNotNull(result)
        assertEquals(1480.0, result!!.totalAmount, 0.001)
        assertEquals("JPY", result.currencyCode)
        assertEquals("Food", result.category)
    }

    @Test
    fun usdReceiptAndOcrDigitGlitches_parsesUsdCleanly() {
        val tokens = listOf(
            token("BLUE BOTTLE COFFEE", 210f, 70f, 790f, 120f),
            token("SUBTOTAL", 80f, 440f, 340f, 472f),
            token("US$22.50", 720f, 442f, 920f, 474f),
            token("SALES TAX", 80f, 500f, 340f, 532f),
            token("US$2.49", 740f, 502f, 920f, 534f),
            token("TOTAL DUE", 80f, 580f, 380f, 626f),
            token("US$24.99", 710f, 582f, 920f, 628f)
        )

        val result = ReceiptLayoutParser.parse(page(tokens), defaultCurrencyCode = "HKD")

        assertNotNull(result)
        assertEquals("BLUE BOTTLE COFFEE", result!!.merchantName)
        assertEquals(24.99, result.totalAmount, 0.001)
        assertEquals("USD", result.currencyCode)

        // OCR glitch test: O -> 0 and l -> 1 in price token
        val glitchTokens = listOf(
            token("STARBUCKS COFFEE", 220f, 60f, 780f, 110f),
            token("GRAND TOTAL", 80f, 500f, 420f, 544f),
            token("HK$ l2O.50", 700f, 502f, 920f, 546f)
        )
        val glitchResult = ReceiptLayoutParser.parse(page(glitchTokens))
        assertNotNull(glitchResult)
        assertEquals(120.50, glitchResult!!.totalAmount, 0.001)
    }

    @Test
    fun eurCommaDecimalReceipt_parsesEuroDecimalCorrectly() {
        val tokens = listOf(
            token("BOULANGERIE PAUL", 230f, 60f, 770f, 112f),
            token("CROISSANT BEURRE", 80f, 300f, 500f, 332f),
            token("3,50 €", 760f, 302f, 920f, 334f),
            token("SANDWICH POULET", 80f, 360f, 500f, 392f),
            token("15,00 €", 750f, 362f, 920f, 394f),
            token("TOTAL TTC", 80f, 520f, 360f, 566f),
            token("18,50 €", 730f, 522f, 920f, 568f)
        )

        val result = ReceiptLayoutParser.parse(page(tokens), defaultCurrencyCode = "HKD")

        assertNotNull(result)
        assertEquals("BOULANGERIE PAUL", result!!.merchantName)
        assertEquals(18.50, result.totalAmount, 0.001)
        assertEquals("EUR", result.currencyCode)
    }

    @Test
    fun noisyInvoiceHeaderAndKnownMerchantFuzzyMatch_stripsBoilerplateAndMatchesMerchant() {
        val tokens = listOf(
            token("*** TAX INVOICE ***", 240f, 30f, 760f, 60f),
            token("OFFICIAL RECEIPT", 280f, 70f, 720f, 100f),
            token("WELCOME", 380f, 110f, 620f, 138f),
            token("UN1QLO HONG KONG LTD", 190f, 150f, 810f, 206f),
            token("SHOP 301, 3/F, TIMES SQUARE, CAUSEWAY BAY", 80f, 220f, 920f, 250f),
            token("TEL: 2577 5811", 320f, 260f, 680f, 290f),
            token("INV NO: UQ-99881122", 80f, 300f, 520f, 330f),
            token("AIRISM T-SHIRT", 80f, 420f, 480f, 452f),
            token("HK$ 99.00", 740f, 422f, 920f, 454f),
            token("VISA **** 4821", 80f, 600f, 420f, 634f),
            token("HK$ 99.00", 740f, 602f, 920f, 636f)
        )

        val result = ReceiptLayoutParser.parse(
            page = page(tokens),
            knownMerchants = listOf("Uniqlo", "Starbucks Coffee"),
            expenseCategories = listOf("Food", "Transport", "Wardrobe", "Other"),
            categoryMergeResolver = { if (it == "Shopping") "Wardrobe" else it }
        )

        assertNotNull(result)
        assertEquals("Uniqlo", result!!.merchantName)
        assertEquals(99.00, result.totalAmount, 0.001)
        assertEquals("HKD", result.currencyCode)
        assertEquals("Wardrobe", result.category)
    }

    @Test
    fun blankOrUnreadableOcr_returnsNullWithoutFabricatingValues() {
        assertNull(ReceiptLayoutParser.parse(page(emptyList())))

        val noiseOnly = listOf(
            token("TAX INVOICE", 300f, 50f, 700f, 85f),
            token("TEL: 2345 6789", 260f, 120f, 740f, 155f),
            token("27/12/2026 14:30", 240f, 190f, 760f, 225f),
            token("THANK YOU", 320f, 260f, 680f, 295f)
        )
        assertNull(ReceiptLayoutParser.parse(page(noiseOnly)))
    }
}
