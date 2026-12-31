package com.example.vibefinance.ai

import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

data class OcrToken(
    val text: String,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    val width: Float get() = (right - left).coerceAtLeast(0f)
    val height: Float get() = (bottom - top).coerceAtLeast(0f)
    val centerX: Float get() = (left + right) / 2f
    val centerY: Float get() = (top + bottom) / 2f
}

data class OcrPage(
    val width: Int,
    val height: Int,
    val tokens: List<OcrToken>,
    val rawText: String = ""
)

data class ReceiptRow(
    val tokens: List<OcrToken>,
    val text: String,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    val height: Float get() = (bottom - top).coerceAtLeast(0f)
    val centerY: Float get() = (top + bottom) / 2f
}

object ReceiptLayoutParser {

    private val supportedCurrencyCodes = setOf("HKD", "USD", "JPY", "EUR", "GBP", "CNY", "TWD")

    fun parse(
        page: OcrPage,
        defaultCurrencyCode: String = "HKD",
        knownMerchants: List<String> = emptyList(),
        expenseCategories: List<String> = emptyList(),
        merchantCategoryLookup: (String) -> String? = { null },
        categoryMergeResolver: (String) -> String = { it }
    ): ScannedReceipt? {
        val rows = reconstructRows(page.tokens)
        if (rows.isEmpty()) return null

        val effectiveWidth = max(page.width.toFloat(), rows.maxOfOrNull { it.right } ?: 1f).coerceAtLeast(1f)
        val effectiveHeight = max(page.height.toFloat(), rows.maxOfOrNull { it.bottom } ?: 1f).coerceAtLeast(1f)
        val medianHeight = computeMedianHeight(page.tokens)
        val fullText = if (page.rawText.isNotBlank()) page.rawText else rows.joinToString("\n") { it.text }
        val normalizedDefaultCurrency = defaultCurrencyCode.uppercase(Locale.ROOT)
            .takeIf { it in supportedCurrencyCodes } ?: "HKD"

        val documentCurrency = detectDocumentCurrency(rows, fullText)
        val totalResult = extractTotals(rows, effectiveWidth, effectiveHeight, medianHeight)
            ?: return null
        val totalSelection = totalResult.best

        val currencyCode = resolveCurrencyCode(
            candidateCurrency = totalSelection.explicitCurrency,
            documentCurrency = documentCurrency,
            amount = totalSelection.amount,
            hasDecimalPart = totalSelection.hasDecimalPart,
            fullText = fullText,
            defaultCurrencyCode = normalizedDefaultCurrency
        )

        val merchantResult = extractMerchant(rows, effectiveWidth, effectiveHeight, medianHeight, knownMerchants)
        val merchantName = merchantResult.name
        val category = resolveCategory(
            merchantName = merchantName,
            rawMerchantCandidate = merchantResult.rawCandidate,
            fullText = fullText,
            expenseCategories = expenseCategories,
            merchantCategoryLookup = merchantCategoryLookup,
            categoryMergeResolver = categoryMergeResolver
        )
        val receiptDateMillis = extractReceiptDateMillis(rows)
        val confidence = computeConfidence(
            totalSelection = totalSelection,
            explicitCurrencyFound = totalSelection.explicitCurrency != null || documentCurrency != null,
            merchantResult = merchantResult,
            dateFound = receiptDateMillis != null,
            rowCount = rows.size
        )

        return ScannedReceipt(
            merchantName = merchantName,
            totalAmount = totalSelection.amount,
            category = category,
            currencyCode = currencyCode,
            receiptDateMillis = receiptDateMillis,
            rawText = fullText,
            confidence = confidence,
            candidateAmounts = totalResult.alternatives
        )
    }

    internal fun reconstructRows(tokens: List<OcrToken>): List<ReceiptRow> {
        val valid = tokens.filter { it.text.trim().isNotEmpty() }
        if (valid.isEmpty()) return emptyList()

        val medianHeight = computeMedianHeight(valid)
        val sorted = valid.sortedWith(compareBy<OcrToken> { it.centerY }.thenBy { it.left })

        class MutableRow(first: OcrToken) {
            val items = mutableListOf(first)
            var sumCenterY = first.centerY
            var sumHeight = first.height
            val avgCenterY: Float get() = sumCenterY / items.size
            val avgHeight: Float get() = sumHeight / items.size

            fun verticalOverlapRatio(token: OcrToken): Float {
                val top = items.minOf { it.top }
                val bottom = items.maxOf { it.bottom }
                val overlap = (min(bottom, token.bottom) - max(top, token.top)).coerceAtLeast(0f)
                val minH = min((bottom - top).coerceAtLeast(1f), token.height.coerceAtLeast(1f))
                return overlap / minH
            }

            fun add(token: OcrToken) {
                items += token
                sumCenterY += token.centerY
                sumHeight += token.height
            }
        }

        val groups = mutableListOf<MutableRow>()
        for (token in sorted) {
            val bestGroup = groups
                .filter { group ->
                    val dy = abs(token.centerY - group.avgCenterY)
                    dy <= 0.55f * medianHeight || group.verticalOverlapRatio(token) >= 0.40f
                }
                .minByOrNull { abs(token.centerY - it.avgCenterY) }
            if (bestGroup != null) {
                bestGroup.add(token)
            } else {
                groups += MutableRow(token)
            }
        }

        return groups.map { group ->
            val ordered = group.items.sortedWith(compareBy<OcrToken> { it.left }.thenBy { it.centerX })
            val joined = joinRowTokens(ordered, medianHeight)
            ReceiptRow(
                tokens = ordered,
                text = joined,
                left = ordered.minOf { it.left },
                top = ordered.minOf { it.top },
                right = ordered.maxOf { it.right },
                bottom = ordered.maxOf { it.bottom }
            )
        }.sortedWith(compareBy<ReceiptRow> { it.centerY }.thenBy { it.top })
    }

    private fun joinRowTokens(ordered: List<OcrToken>, medianHeight: Float): String {
        val sb = StringBuilder()
        var prev: OcrToken? = null
        for (token in ordered) {
            val clean = token.text.trim()
            if (clean.isEmpty()) continue
            if (prev != null) {
                val gap = token.left - prev.right
                val prevLast = prev.text.trim().lastOrNull()
                val currFirst = clean.firstOrNull()
                val bothCjk = prevLast != null && currFirst != null && isCjk(prevLast) && isCjk(currFirst)
                if (!(bothCjk && gap <= 0.35f * medianHeight)) {
                    sb.append(' ')
                }
            }
            sb.append(clean)
            prev = token
        }
        return sb.toString().replace(Regex("\\s+"), " ").trim()
    }

    private fun computeMedianHeight(tokens: List<OcrToken>): Float {
        val heights = tokens.map { it.height }.filter { it > 0f }.sorted()
        if (heights.isEmpty()) return 20f
        return heights[heights.size / 2]
    }

    private fun normalizeFullWidth(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            sb.append(
                when (ch) {
                    in '０'..'９' -> ('0'.code + (ch.code - '０'.code)).toChar()
                    '．' -> '.'
                    '，' -> ','
                    '＄' -> '$'
                    '￥' -> '¥'
                    '：' -> ':'
                    '－', '—', '–' -> '-'
                    '％' -> '%'
                    else -> ch
                }
            )
        }
        return sb.toString()
    }

    private fun detectDocumentCurrency(rows: List<ReceiptRow>, fullText: String): String? {
        val text = normalizeFullWidth(fullText)
        val upper = text.uppercase(Locale.ROOT)
        return when {
            Regex("""HK\s*\$|\bHKD\b|港幣|港元|港紙""").containsMatchIn(upper) -> "HKD"
            Regex("""NT\s*\$|\bNTD\b|\bTWD\b|新台幣|新臺幣|台幣|臺幣""").containsMatchIn(upper) -> "TWD"
            Regex("""US\s*\$|\bUSD\b|美元|美金""").containsMatchIn(upper) -> "USD"
            Regex("""€|\bEUR\b|歐元|欧元""").containsMatchIn(upper) -> "EUR"
            Regex("""£|\bGBP\b|英鎊|英镑""").containsMatchIn(upper) -> "GBP"
            Regex("""JP\s*¥|\bJPY\b|日圓|日元|円|税込|税抜|お会計""").containsMatchIn(upper) ||
                text.any { it in '\u3040'..'\u30FF' } -> "JPY"
            Regex("""CN\s*¥|\bRMB\b|\bCNY\b|人民幣|人民币""").containsMatchIn(upper) -> "CNY"
            text.contains('¥') -> null // Disambiguate using amount decimal/script cues later
            else -> null
        }
    }

    private fun resolveCurrencyCode(
        candidateCurrency: String?,
        documentCurrency: String?,
        amount: Double,
        hasDecimalPart: Boolean,
        fullText: String,
        defaultCurrencyCode: String
    ): String {
        val chosen = when {
            candidateCurrency == "YEN_OR_YUAN" -> disambiguateYenOrYuan(documentCurrency, hasDecimalPart, fullText, defaultCurrencyCode)
            candidateCurrency != null && candidateCurrency in supportedCurrencyCodes -> candidateCurrency
            documentCurrency != null && documentCurrency in supportedCurrencyCodes -> documentCurrency
            fullText.contains('¥') || fullText.contains('￥') -> disambiguateYenOrYuan(documentCurrency, hasDecimalPart, fullText, defaultCurrencyCode)
            else -> defaultCurrencyCode
        }
        return chosen.takeIf { it in supportedCurrencyCodes } ?: "HKD"
    }

    private fun disambiguateYenOrYuan(
        documentCurrency: String?,
        hasDecimalPart: Boolean,
        fullText: String,
        defaultCurrencyCode: String
    ): String {
        if (documentCurrency == "JPY" || documentCurrency == "CNY") return documentCurrency
        if (fullText.any { it in '\u3040'..'\u30FF' } || fullText.contains("円") || fullText.contains("税込")) {
            return "JPY"
        }
        if (fullText.contains("人民币") || fullText.contains("人民幣") || fullText.contains("支付宝") || fullText.contains("微信")) {
            return "CNY"
        }
        if (!hasDecimalPart) return "JPY"
        return if (defaultCurrencyCode == "JPY") "JPY" else "CNY"
    }

    private data class TotalCandidate(
        val rowIndex: Int,
        val amount: Double,
        val explicitCurrency: String?,
        val hasCurrencySymbol: Boolean,
        val hasDecimalPart: Boolean,
        val centerX: Float,
        val score: Float,
        val anchorStrength: Int // 3 = strong total, 2 = adjacent strong, 1 = payment tender, 0 = fallback
    )

    private data class RawAmountMatch(
        val amount: Double,
        val explicitCurrency: String?,
        val hasCurrencySymbol: Boolean,
        val hasDecimalPart: Boolean,
        val centerX: Float,
        val startIndex: Int,
        val endIndex: Int
    )

    private val maskPatterns = listOf(
        Regex("""\b\d{4}\s*[/\-.]\s*\d{1,2}\s*[/\-.]\s*\d{1,2}\b"""),
        Regex("""\b\d{1,2}\s*[/\-.]\s*\d{1,2}\s*[/\-.]\s*\d{2,4}\b"""),
        Regex("""\d{4}\s*年\s*\d{1,2}\s*月\s*\d{1,2}\s*日?"""),
        Regex("""\b\d{1,2}:\d{2}(?::\d{2})?\b"""),
        Regex("""\b\d+(?:[.,]\d+)?\s*%"""),
        Regex("""(?i)\b(?:TEL|FAX|PHONE|HOTLINE)\s*[:#.]?\s*\+?[0-9\-\s()]{6,}"""),
        Regex("""(?i)\b(?:INV(?:OICE)?|RECEIPT|TXN|REF|AUTH|APPROVAL|TRACE|TID|MID|BATCH|SEQ|ORDER|CHECK)\s*(?:NO\.?)?\s*[:#.]?\s*[A-Z0-9\-*/]{3,}"""),
        Regex("""(?i)\bNO\.\s*[A-Z0-9\-*/]{3,}"""),
        Regex("""(?:電話|傳真|熱線|單號|收據編號|卡號|交易編號|機號|發票號碼)\s*[:#：.]?\s*[A-Za-z0-9\-*/\s]{3,}"""),
        Regex("""(?:\*{2,}|[xX]{2,}|\.{2,})\s*\d{3,4}\b"""),
        Regex("""(?i)\b\d+(?:[.,]\d+)?\s*(?:x|pcs|pc|ea|kg|g|mg|ml|l|km|m|cm|min|mins|hr|hrs|sec|件|個|份|樽|包|支|公里|分鐘)\b"""),
        Regex("""(?i)(?:^|\s)[x@]\s*\d+(?:[.,]\d+)?\b"""),
        Regex("""\b\d{7,}\b""")
    )

    private val amountPattern = Regex(
        """(?i)(?:(HK\s*\$|US\s*\$|NT\s*\$|CN\s*¥|JP\s*¥|HKD|USD|TWD|NTD|EUR|GBP|CNY|RMB|JPY|[€£¥$])\s*)?""" +
            """([0-9OoIl]{1,3}(?:\.[0-9OoIl]{3})+,[0-9OoIl]{2}|[0-9OoIl]{1,3}(?:,[0-9OoIl]{3})+\.[0-9OoIl]{1,2}|[0-9OoIl]{1,6}\s*\.\s*[0-9OoIl]{1,2}|[0-9OoIl]{1,6},[0-9OoIl]{2}(?!\d)|[0-9OoIl]{1,3}(?:,[0-9OoIl]{3})+(?!\d)|[0-9]{1,6})""" +
            """(?:\s*(HKD|USD|TWD|NTD|EUR|GBP|CNY|RMB|JPY|[€£円]))?"""
    )

    private fun maskNonMonetarySpans(normalized: String): String {
        val chars = normalized.toCharArray()
        for (pattern in maskPatterns) {
            for (match in pattern.findAll(normalized)) {
                for (i in match.range) {
                    chars[i] = ' '
                }
            }
        }
        return String(chars)
    }

    private fun extractAmountsFromRow(row: ReceiptRow): List<RawAmountMatch> {
        val normalized = normalizeFullWidth(row.text)
        val masked = maskNonMonetarySpans(normalized)
        val matches = mutableListOf<RawAmountMatch>()
        val rowLen = normalized.length.coerceAtLeast(1)

        for (m in amountPattern.findAll(masked)) {
            val prefix = m.groupValues[1].trim()
            val numRaw = m.groupValues[2].trim()
            val suffix = m.groupValues[3].trim()
            val start = m.range.first
            val end = m.range.last

            // Reject if glued to an alphanumeric character outside currency prefix/suffix
            if (start > 0 && prefix.isEmpty() && normalized[start - 1].isLetterOrDigit()) continue
            if (end + 1 < normalized.length && suffix.isEmpty() && normalized[end + 1].isLetterOrDigit()) continue

            // Reject negative/discount amounts like -10.00, -$10.00, ($10.00)
            val beforeText = normalized.substring(0, start).trimEnd()
            if (beforeText.endsWith("-") || (beforeText.endsWith("(") && normalized.substring(end + 1).trimStart().startsWith(")"))) {
                continue
            }

            if (numRaw.none { it in '0'..'9' }) continue
            val parsed = parseNormalizedNumber(numRaw) ?: continue
            val (amount, hasDecimal) = parsed
            if (!amount.isFinite() || amount <= 0.0 || amount > 10_000_000.0) continue

            val currency = parseCurrencyToken(prefix) ?: parseCurrencyToken(suffix)
            val hasCurrency = prefix.isNotEmpty() || suffix.isNotEmpty()
            val fracX = ((start + end) / 2f) / rowLen.toFloat()
            val centerX = row.left + fracX * (row.right - row.left)

            matches += RawAmountMatch(
                amount = amount,
                explicitCurrency = currency,
                hasCurrencySymbol = hasCurrency,
                hasDecimalPart = hasDecimal,
                centerX = centerX,
                startIndex = start,
                endIndex = end
            )
        }
        return matches
    }

    private fun parseNormalizedNumber(raw: String): Pair<Double, Boolean>? {
        val cleaned = raw
            .replace(" ", "")
            .replace('O', '0')
            .replace('o', '0')
            .replace('I', '1')
            .replace('l', '1')

        val lastDot = cleaned.lastIndexOf('.')
        val lastComma = cleaned.lastIndexOf(',')
        val (canonical, hasDecimal) = when {
            lastDot >= 0 && lastComma >= 0 -> {
                if (lastComma > lastDot) {
                    // European: 1.234,50
                    cleaned.replace(".", "").replace(',', '.') to true
                } else {
                    // Standard: 1,234.50
                    cleaned.replace(",", "") to true
                }
            }
            lastComma >= 0 -> {
                val digitsAfter = cleaned.length - lastComma - 1
                val commaCount = cleaned.count { it == ',' }
                if (commaCount == 1 && digitsAfter == 2) {
                    cleaned.replace(',', '.') to true
                } else {
                    cleaned.replace(",", "") to false
                }
            }
            lastDot >= 0 -> cleaned to true
            else -> cleaned to false
        }
        val value = canonical.toDoubleOrNull() ?: return null
        return value to hasDecimal
    }

    private fun parseCurrencyToken(token: String): String? {
        val upper = token.uppercase(Locale.ROOT).replace(" ", "")
        return when {
            upper.isEmpty() -> null
            upper == "HK$" || upper == "HKD" -> "HKD"
            upper == "US$" || upper == "USD" -> "USD"
            upper == "NT$" || upper == "NTD" || upper == "TWD" -> "TWD"
            upper == "EUR" || upper == "€" -> "EUR"
            upper == "GBP" || upper == "£" -> "GBP"
            upper == "JP¥" || upper == "JPY" || upper == "円" -> "JPY"
            upper == "CN¥" || upper == "CNY" || upper == "RMB" -> "CNY"
            upper == "¥" -> "YEN_OR_YUAN"
            upper == "$" -> null // Plain $ defers to document currency or defaultCurrencyCode
            else -> null
        }
    }

    private val strongPrimaryTotalRegex = Regex(
        """(?i)(?:\b(?:GRAND\s+TOTAL|NET\s+TOTAL|TOTAL\s+DUE|AMOUNT\s+DUE|BALANCE\s+DUE|TOTAL\s+AMOUNT|TOTAL\s+PAYABLE|NET\s+AMOUNT|TOTAL\s+FARE|FINAL\s+TOTAL)\b|車費總計|總車費|應付總額|實付金額|實付總額|消費總額|付款總額|合計金額|總金額|お会計|ご請求額)"""
    )
    private val strongSecondaryTotalRegex = Regex(
        """(?i)(?:(?<!SUB)(?<!SUB-)(?<!SUB\s)\bTOTAL\b|\bNET\b|合計|總計|總額|實付|應付|淨額|总计|合计|实付|应付|总额|净额|共計|共计)"""
    )
    private val paymentTenderRegex = Regex(
        """(?i)(?:\b(?:OCTOPUS|VISA|MASTERCARD|MASTER|AMEX|UNIONPAY|PAYME|FPS|ALIPAY|WECHAT|EPS|APPLE\s+PAY|GOOGLE\s+PAY|SAMSUNG\s+PAY|AMOUNT\s+PAID|PAID|PAYMENT)\b|八達通|八达通|銀聯|轉數快|支付寶|支付宝|微信|易辦事|已付|扣款|扣除|扣數|交易金額|付款)"""
    )
    private val heavyNegativeRegex = Regex(
        """(?i)(?:\b(?:SUB[\s-]?TOTAL|CHANGE|TENDERED|CASH\s+TENDERED|DISCOUNT|DISC|SAVINGS|YOU\s+SAVED|COUPON|VOUCHER|SERVICE\s+CHARGE|SVC\s*CHG|GRATUITY|TIPS?|POINTS?|PTS|BONUS|REWARD|REMAINING\s+VALUE|REMAINING\s+BAL(?:ANCE)?|REMAINING|CARD\s+BALANCE|NEW\s+BALANCE|PREV(?:IOUS)?\s+BALANCE|LAST\s+ADD\s+VALUE|ADD\s+VALUE|TOP\s*UP|FLAG\s+FALL|SURCHARGE|TUNNEL|LUGGAGE)\b|小計|小计|找續|找贖|找零|收現金|現金收|實收現金|折扣|優惠|減免|節省|服務費|加一|積分|积分|獎賞|印花|餘額|卡餘額|八達通餘額|剩餘|余額|余额|卡余额|上次增值|增值|起錶|附加費|隧道費|行李|お預り|お預かり|お釣り|おつり)"""
    )
    private val standaloneTaxNegativeRegex = Regex(
        """(?i)(?:\b(?:TAX|GST|VAT|HST|PST|SALES\s+TAX)\b|稅額|消費稅|消費税|外税)"""
    )
    private val taxInclusiveAnnotationRegex = Regex("""(?i)(?:税込|稅込|INCL\.?\s*(?:TAX|VAT|GST)|TAX\s+INCL)""")
    private val balanceDueRegex = Regex("""(?i)\bBALANCE\s+DUE\b""")
    private val standaloneBalanceRegex = Regex("""(?i)\bBALANCE\b""")
    private val changeLineRegex = Regex("""(?i)(?:\bCHANGE\b|找續|找贖|找零)""")
    private val cashLineRegex = Regex("""(?i)(?:\bCASH\b|現金|现金|實收)""")

    private fun isRowHeavyNegative(normalizedRow: String, receiptHasChange: Boolean): Boolean {
        val hasBalanceDue = balanceDueRegex.containsMatchIn(normalizedRow)
        if (heavyNegativeRegex.containsMatchIn(normalizedRow)) return true
        if (!hasBalanceDue && standaloneBalanceRegex.containsMatchIn(normalizedRow)) return true
        if (standaloneTaxNegativeRegex.containsMatchIn(normalizedRow) &&
            !strongPrimaryTotalRegex.containsMatchIn(normalizedRow) &&
            !strongSecondaryTotalRegex.containsMatchIn(normalizedRow) &&
            !taxInclusiveAnnotationRegex.containsMatchIn(normalizedRow)
        ) {
            return true
        }
        if (receiptHasChange && cashLineRegex.containsMatchIn(normalizedRow) &&
            !strongPrimaryTotalRegex.containsMatchIn(normalizedRow) &&
            !strongSecondaryTotalRegex.containsMatchIn(normalizedRow)
        ) {
            return true
        }
        return false
    }

    private fun rowStrongAnchorScore(normalizedRow: String): Int {
        if (strongPrimaryTotalRegex.containsMatchIn(normalizedRow)) return 120
        if (strongSecondaryTotalRegex.containsMatchIn(normalizedRow)) return 95
        if (Regex("""實收""").containsMatchIn(normalizedRow) && !Regex("""現金|现金""").containsMatchIn(normalizedRow)) {
            return 90
        }
        return 0
    }

    private data class TotalResult(
        val best: TotalCandidate,
        val alternatives: List<Double>,
    )

    private fun extractTotals(
        rows: List<ReceiptRow>,
        pageWidth: Float,
        pageHeight: Float,
        medianHeight: Float
    ): TotalResult? {
        val normalizedRows = rows.map { normalizeFullWidth(it.text) }
        val rowAmounts = rows.map { extractAmountsFromRow(it) }
        val receiptHasChange = normalizedRows.any { changeLineRegex.containsMatchIn(it) }

        val subtotalAmount = normalizedRows.indices.mapNotNull { idx ->
            val text = normalizedRows[idx]
            if (Regex("""(?i)\bSUB[\s-]?TOTAL\b|小計|小计""").containsMatchIn(text)) {
                rowAmounts[idx].lastOrNull()?.amount
            } else {
                null
            }
        }.maxOrNull()

        val candidates = mutableListOf<TotalCandidate>()
        for (idx in rows.indices) {
            val row = rows[idx]
            val normText = normalizedRows[idx]
            val amounts = rowAmounts[idx]
            if (amounts.isEmpty()) continue

            val negative = isRowHeavyNegative(normText, receiptHasChange)
            val strongHere = if (negative) 0 else rowStrongAnchorScore(normText)
            val prevLabelStrong = if (!negative && strongHere == 0 && idx > 0 && rowAmounts[idx - 1].isEmpty() && !isRowHeavyNegative(normalizedRows[idx - 1], receiptHasChange)) {
                rowStrongAnchorScore(normalizedRows[idx - 1])
            } else 0
            val nextLabelStrong = if (!negative && strongHere == 0 && prevLabelStrong == 0 && idx + 1 < rows.size && rowAmounts[idx + 1].isEmpty() && !isRowHeavyNegative(normalizedRows[idx + 1], receiptHasChange)) {
                rowStrongAnchorScore(normalizedRows[idx + 1])
            } else 0
            val paymentHere = if (!negative && strongHere == 0 && paymentTenderRegex.containsMatchIn(normText)) 45 else 0

            val yRatio = row.centerY / pageHeight
            val heightRatio = if (medianHeight > 0f) row.height / medianHeight else 1f

            for ((amtIdx, match) in amounts.withIndex()) {
                // Skip bare integers without currency or anchor (likely qty, table#, postal/store code)
                val hasAnyPositiveAnchor = strongHere > 0 || prevLabelStrong > 0 || nextLabelStrong > 0 || paymentHere > 0
                if (!match.hasDecimalPart && !match.hasCurrencySymbol && !hasAnyPositiveAnchor) continue

                var score = 0f
                val anchorStrength: Int
                when {
                    negative -> {
                        score -= 180f
                        anchorStrength = 0
                    }
                    strongHere > 0 -> {
                        score += strongHere
                        anchorStrength = 3
                    }
                    prevLabelStrong > 0 -> {
                        score += 78f
                        anchorStrength = 2
                    }
                    nextLabelStrong > 0 -> {
                        score += 65f
                        anchorStrength = 2
                    }
                    paymentHere > 0 -> {
                        score += paymentHere
                        anchorStrength = 1
                    }
                    else -> anchorStrength = 0
                }

                if (yRatio >= 0.45f) score += 12f
                if (yRatio >= 0.65f) score += 6f
                if (yRatio < 0.15f) score -= 18f
                if (match.centerX / pageWidth >= 0.55f) score += 10f
                if (heightRatio >= 1.18f) score += 14f
                if (match.hasCurrencySymbol) score += 12f
                if (match.hasDecimalPart) score += 10f
                if (amtIdx == amounts.lastIndex && amounts.size > 1) score += 10f
                if (!negative && subtotalAmount != null && match.amount >= subtotalAmount - 0.005) {
                    score += 8f
                }

                candidates += TotalCandidate(
                    rowIndex = idx,
                    amount = match.amount,
                    explicitCurrency = match.explicitCurrency,
                    hasCurrencySymbol = match.hasCurrencySymbol,
                    hasDecimalPart = match.hasDecimalPart,
                    centerX = match.centerX,
                    score = score,
                    anchorStrength = anchorStrength
                )
            }
        }

        if (candidates.isEmpty()) return null

        val bestAnchored = candidates
            .filter { it.score >= 30f && it.anchorStrength >= 1 }
            .maxWithOrNull(compareBy<TotalCandidate> { it.score }.thenBy { it.rowIndex }.thenBy { it.amount })

        val best = bestAnchored ?: run {
            val nonExcluded = candidates.filter { it.score >= 0f }
            val bottomHalf = nonExcluded.filter { rows[it.rowIndex].centerY / pageHeight >= 0.40f }
            val pool = if (bottomHalf.isNotEmpty()) bottomHalf else nonExcluded
            pool.maxWithOrNull(
                compareBy<TotalCandidate> { it.hasCurrencySymbol || it.hasDecimalPart }
                    .thenBy { it.amount }
                    .thenBy { it.score }
            )
        } ?: return null

        val rankedAmounts = linkedListOfDistinct(best.amount)
        candidates
            .filter { it.score >= -10f }
            .sortedWith(compareByDescending<TotalCandidate> { it.score }.thenByDescending { it.amount })
            .forEach { c ->
                if (rankedAmounts.size < 4 && rankedAmounts.none { abs(it - c.amount) < 0.005 }) {
                    rankedAmounts.add(c.amount)
                }
            }
        return TotalResult(best = best, alternatives = rankedAmounts)
    }

    private fun linkedListOfDistinct(first: Double): MutableList<Double> = mutableListOf(first)

    private data class MerchantResult(
        val name: String,
        val rawCandidate: String,
        val matchedKnown: Boolean,
        val isFallback: Boolean
    )

    private val boilerplateLineRegex = Regex(
        """(?i)^[\s*=~#\-_]*(?:TAX\s+INVOICE|OFFICIAL\s+RECEIPT|CUSTOMER\s+COPY|MERCHANT\s+COPY|SALES\s+RECEIPT|PAYMENT\s+RECEIPT|E-?RECEIPT|RECEIPT|INVOICE|DUPLICATE|REPRINT|THANK\s+YOU.*|THANKS.*|WELCOME|收據|正式收據|發票|電子發票|統一發票|客戶存根|顧客聯|交易憑證|領収書|レシート|歡迎光臨|歡迎惠顧|多謝惠顧|謝謝光臨|いらっしゃいませ)[\s*=~#\-_!]*$"""
    )
    private val greetingPrefixRegex = Regex("""(?i)^[\s*=~#\-_]*(?:WELCOME\s+TO\s+|歡迎光臨\s*|歡迎惠顧\s*)""")
    private val contactOrMetaLineRegex = Regex(
        """(?i)(?:\b(?:TEL|FAX|PHONE|HOTLINE|HTTP|HTTPS|WWW\.|EMAIL|GST\s*REG|VAT\s*NO|BR\s*NO|CASHIER|SERVER|TABLE|ORDER|CHECK|POS|STAFF|DATE|TIME|TERM(?:INAL)?|TID|MID|AUTH|REF|TXN|INV(?:OICE)?\s*NO|RECEIPT\s*NO|STORE\s*#|BRANCH\s*#)\b|\.COM\b|\.HK\b|@|電話|傳真|熱線|網址|統編|收銀員|桌號|檯號|單號|日期|時間|人數|交易編號|收據編號|機號)"""
    )
    private val addressLineRegex = Regex(
        """(?i)(?:\b(?:G/F|LG\d?|UG\d?|B\d|\d+/F|SHOP\s+\w|UNIT\s+\w|ROOM\s+\w|RM\.?\s*\w|FLAT\s+\w|FLOOR|FL\.?\s*\d|BLOCK\s+\w|BLK\s+\w|TOWER\s+\w|BUILDING|BLDG|ROAD|RD\.?|STREET|ST\.?|AVENUE|AVE\.?|LANE|DRIVE|NO\.\s*\d)\b|號舖|地下|大廈|道\s*\d|街\s*\d|路\s*\d|\d+\s*樓|(?:\d+\s*號))"""
    )
    private val locationOnlyLineRegex = Regex(
        """(?i)^[\s,]*(?:HONG\s+KONG|KOWLOON|NEW\s+TERRITORIES|CENTRAL|CAUSEWAY\s+BAY|MONG\s+KOK|TSIM\s+SHA\s+TSUI|WAN\s+CHAI|SHATIN|QUARRY\s+BAY|TAI\s+KOO|香港|九龍|新界|銅鑼灣|旺角|尖沙咀|中環|灣仔|沙田|[\s,./\-])+[\s,]*$"""
    )
    private val dateOrTimeOnlyRegex = Regex("""^[\d\s/\-.:年年月日T]+$""")

    private fun extractMerchant(
        rows: List<ReceiptRow>,
        pageWidth: Float,
        pageHeight: Float,
        medianHeight: Float,
        knownMerchants: List<String>
    ): MerchantResult {
        val topCutoffY = pageHeight * 0.36f
        val topRows = rows.filterIndexed { index, row -> index < 8 || row.top <= topCutoffY }
            .ifEmpty { rows.take(5) }

        // Direct known-merchant scan across top lines first
        val cleanKnown = knownMerchants.map { it.trim() }.filter { it.length >= 2 }.distinct()
        var bestText = ""
        var bestScore = Float.NEGATIVE_INFINITY

        for ((index, row) in topRows.withIndex()) {
            val cleaned = cleanMerchantCandidate(row.text)
            if (cleaned.length < 2) continue
            if (boilerplateLineRegex.matches(cleaned)) continue
            if (contactOrMetaLineRegex.containsMatchIn(cleaned)) continue
            if (addressLineRegex.containsMatchIn(cleaned) || locationOnlyLineRegex.matches(cleaned)) continue
            if (dateOrTimeOnlyRegex.matches(cleaned)) continue
            // Reject rows that look like item price lines or total lines
            if (strongPrimaryTotalRegex.containsMatchIn(cleaned) || strongSecondaryTotalRegex.containsMatchIn(cleaned)) continue
            if (heavyNegativeRegex.containsMatchIn(cleaned)) continue
            if (extractAmountsFromRow(row).any { it.hasCurrencySymbol || it.hasDecimalPart }) continue

            val letterOrCjkCount = cleaned.count { it.isLetter() || isCjk(it) }
            val digitCount = cleaned.count { it.isDigit() }
            if (letterOrCjkCount < 2) continue
            val letterRatio = letterOrCjkCount.toFloat() / cleaned.length.coerceAtLeast(1)
            if (digitCount > letterOrCjkCount && cleaned.length >= 5) continue

            var score = 40f - index * 6f
            val yRatio = row.top / pageHeight
            if (yRatio <= 0.18f) score += 16f else if (yRatio <= 0.30f) score += 8f

            val heightRatio = if (medianHeight > 0f) row.height / medianHeight else 1f
            if (heightRatio >= 1.25f) score += 22f else if (heightRatio >= 1.10f) score += 10f

            score += letterRatio * 18f
            val rowCenterX = (row.left + row.right) / 2f
            if (abs(rowCenterX - pageWidth / 2f) <= pageWidth * 0.20f) score += 8f
            if (cleaned.length in 3..36) score += 8f
            if (matchKnownMerchant(cleaned, cleanKnown) != null) score += 35f

            if (score > bestScore) {
                bestScore = score
                bestText = cleaned
            }
        }

        if (bestText.isNotEmpty()) {
            val matched = matchKnownMerchant(bestText, cleanKnown)
            return MerchantResult(
                name = (matched ?: bestText).take(48),
                rawCandidate = bestText,
                matchedKnown = matched != null,
                isFallback = false
            )
        }

        // Last-resort known merchant match anywhere in top rows
        for (row in topRows) {
            val matched = matchKnownMerchant(cleanMerchantCandidate(row.text), cleanKnown)
            if (matched != null) {
                return MerchantResult(
                    name = matched.take(48),
                    rawCandidate = row.text.trim(),
                    matchedKnown = true,
                    isFallback = false
                )
            }
        }

        return MerchantResult(name = "Receipt", rawCandidate = "", matchedKnown = false, isFallback = true)
    }

    private fun cleanMerchantCandidate(raw: String): String {
        val stripped = greetingPrefixRegex.replace(normalizeFullWidth(raw).trim(), "")
        return stripped
            .trim { it.isWhitespace() || it in "*=~#-|_<>•·" }
            .replace(Regex("""\s+"""), " ")
    }

    private fun normalizeForMatching(text: String): String {
        return text.lowercase(Locale.ROOT)
            .replace(Regex("""\b(?:ltd\.?|limited|co\.?|inc\.?|llc|corp\.?|hk|hong\s+kong)\b"""), "")
            .replace("有限公司", "")
            .filter { it.isLetterOrDigit() || isCjk(it) }
    }

    private fun matchKnownMerchant(candidate: String, knownMerchants: List<String>): String? {
        val normCand = normalizeForMatching(candidate)
        if (normCand.length < 2) return null

        var bestMatch: String? = null
        var bestScore = 0f
        for (known in knownMerchants) {
            val normKnown = normalizeForMatching(known)
            if (normKnown.length < 2) continue
            val similarity = when {
                normCand == normKnown -> 1.0f
                normCand.length >= 4 && normKnown.length >= 4 &&
                    (normCand.contains(normKnown) || normKnown.contains(normCand)) -> {
                    val shorter = min(normCand.length, normKnown.length).toFloat()
                    val longer = max(normCand.length, normKnown.length).toFloat()
                    if (shorter / longer >= 0.50f) 0.90f else 0f
                }
                normCand.length >= 4 && normKnown.length >= 4 -> {
                    val dist = levenshteinDistance(normCand, normKnown)
                    1f - (dist.toFloat() / max(normCand.length, normKnown.length).toFloat())
                }
                else -> 0f
            }
            if (similarity >= 0.78f && similarity > bestScore) {
                bestScore = similarity
                bestMatch = known
            }
        }
        return bestMatch
    }

    private fun levenshteinDistance(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        var prev = IntArray(b.length + 1) { it }
        var curr = IntArray(b.length + 1)
        for (i in 1..a.length) {
            curr[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = min(min(curr[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost)
            }
            val tmp = prev
            prev = curr
            curr = tmp
        }
        return prev[b.length]
    }

    private val transportKeywords = listOf(
        "taxi", "的士", "計程車", "出租車", "mtr", "港鐵", "kmb", "九巴", "citybus", "城巴",
        "uber", "grab", "didi", "tram", "電車", "ferry", "渡輪", "parking", "泊車", "停車場",
        "tunnel", "隧道", "toll", "petrol", "fuel", "shell", "esso", "sinopec", "caltex",
        "airport express", "機場快綫", "車費", "總車費", "起錶", "flag fall", "suica", "pasmo", "jr "
    )

    private val foodKeywords = listOf(
        "cafe", "coffee", "starbucks", "pacific coffee", "tea", "茶餐廳", "餐廳", "酒樓", "飯店",
        "拉麵", "壽司", "sushi", "ramen", "noodle", "bakery", "麵包", "餅店", "mcdonald", "麥當勞",
        "kfc", "pizza", "burger", "kitchen", "bistro", "grill", "restaurant", "dining",
        "supermarket", "超級市場", "超市", "wellcome", "惠康", "parknshop", "百佳", "aeon",
        "donki", "7-eleven", "7-11", "circle k", "ok便利店", "便利店", "market place", "citysuper",
        "yoshinoya", "吉野家", "fairwood", "大快活", "cafe de coral", "大家樂", "maxim", "美心",
        "genki", "元気", "tamjai", "譚仔", "服務費", "service charge", "dine in", "takeaway",
        "堂食", "外賣", "套餐", "飲品", "食品", "grocery", "lawson", "familymart", "ファミリーマート", "ローソン", "セブン", "おにぎり", "弁当"
    )

    private val shoppingKeywords = listOf(
        "uniqlo", "zara", "h&m", "muji", "無印良品", "ikea", "apple store", "fortress", "豐澤",
        "broadway", "百老匯", "sasa", "莎莎", "mannings", "萬寧", "watsons", "屈臣氏",
        "decathlon", "nike", "adidas", "log-on", "eslite", "誠品", "fashion", "apparel",
        "clothing", "electronics", "pharmacy", "藥房", "cosmetic", "department store", "百貨",
        "sogo", "崇光", "amazon", "hktvmall", "retail"
    )

    private val utilitiesKeywords = listOf(
        "clp", "中電", "hke", "港燈", "towngas", "煤氣", "water bill", "水費", "電費",
        "hkt", "pccw", "csl", "smartone", "數碼通", "3hk", "cmhk", "china mobile", "hkbn",
        "香港寬頻", "internet", "broadband", "telecom", "mobile plan", "繳費", "帳單",
        "clinic", "hospital", "medical", "診所", "醫院", "醫療"
    )

    private fun resolveCategory(
        merchantName: String,
        rawMerchantCandidate: String,
        fullText: String,
        expenseCategories: List<String>,
        merchantCategoryLookup: (String) -> String?,
        categoryMergeResolver: (String) -> String
    ): String {
        val ruleSuggested = merchantCategoryLookup(merchantName)?.takeIf { it.isNotBlank() }
            ?: rawMerchantCandidate.takeIf { it.isNotBlank() && it != merchantName }
                ?.let { merchantCategoryLookup(it) }
                ?.takeIf { it.isNotBlank() }

        val combined = "$merchantName\n$fullText".lowercase(Locale.ROOT)
        val rawCategory = ruleSuggested ?: when {
            transportKeywords.any { combined.contains(it) } -> "Transport"
            foodKeywords.any { combined.contains(it) } -> "Food"
            shoppingKeywords.any { combined.contains(it) } -> "Shopping"
            utilitiesKeywords.any { combined.contains(it) } -> "Utilities"
            else -> "Other"
        }

        val merged = categoryMergeResolver(rawCategory).ifBlank { rawCategory }
        if (expenseCategories.isEmpty()) return merged

        return expenseCategories.firstOrNull { it.equals(merged, ignoreCase = true) }
            ?: expenseCategories.firstOrNull { categoryMergeResolver(it).equals(merged, ignoreCase = true) }
            ?: expenseCategories.firstOrNull { it.equals("Other", ignoreCase = true) }
            ?: merged
    }

    private val isoDateRegex = Regex("""\b(20\d{2})\s*[/\-.]\s*(\d{1,2})\s*[/\-.]\s*(\d{1,2})\b""")
    private val dmyDateRegex = Regex("""\b(\d{1,2})\s*[/\-.]\s*(\d{1,2})\s*[/\-.]\s*(20\d{2})\b""")
    private val cjkDateRegex = Regex("""(20\d{2})\s*年\s*(\d{1,2})\s*月\s*(\d{1,2})\s*日""")
    private val timeRegex = Regex("""\b([01]?\d|2[0-3]):([0-5]\d)(?::([0-5]\d))?\b""")

    internal fun extractReceiptDateMillis(rows: List<ReceiptRow>): Long? {
        for (row in rows) {
            val text = normalizeFullWidth(row.text)
            val ymd = cjkDateRegex.find(text)?.let {
                Triple(it.groupValues[1].toIntOrNull(), it.groupValues[2].toIntOrNull(), it.groupValues[3].toIntOrNull())
            } ?: isoDateRegex.find(text)?.let {
                Triple(it.groupValues[1].toIntOrNull(), it.groupValues[2].toIntOrNull(), it.groupValues[3].toIntOrNull())
            } ?: dmyDateRegex.find(text)?.let {
                val p1 = it.groupValues[1].toIntOrNull()
                val p2 = it.groupValues[2].toIntOrNull()
                val year = it.groupValues[3].toIntOrNull()
                if (p1 != null && p2 != null && year != null) {
                    if (p1 > 12) Triple(year, p2, p1)
                    else if (p2 > 12) Triple(year, p1, p2)
                    else Triple(year, p2, p1) // Default DD/MM/YYYY (HK / EU / UK receipts)
                } else null
            } ?: continue

            val (year, month, day) = ymd
            if (year == null || month == null || day == null) continue
            if (year !in 2000..2100 || month !in 1..12 || day !in 1..31) continue

            val timeMatch = timeRegex.find(text)
            val hour = timeMatch?.groupValues?.get(1)?.toIntOrNull() ?: 12
            val minute = timeMatch?.groupValues?.get(2)?.toIntOrNull() ?: 0
            val second = timeMatch?.groupValues?.get(3)?.toIntOrNull() ?: 0

            val cal = Calendar.getInstance().apply {
                isLenient = false
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, month - 1)
                set(Calendar.DAY_OF_MONTH, day)
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, second)
                set(Calendar.MILLISECOND, 0)
            }
            val millis = runCatching { cal.timeInMillis }.getOrNull()
            if (millis != null) return millis
        }
        return null
    }

    private fun computeConfidence(
        totalSelection: TotalCandidate,
        explicitCurrencyFound: Boolean,
        merchantResult: MerchantResult,
        dateFound: Boolean,
        rowCount: Int
    ): Float {
        var score = when (totalSelection.anchorStrength) {
            3 -> 0.56f
            2 -> 0.46f
            1 -> 0.38f
            else -> 0.22f
        }
        if (explicitCurrencyFound) score += 0.10f
        if (!merchantResult.isFallback) score += if (merchantResult.matchedKnown) 0.24f else 0.18f
        if (dateFound) score += 0.05f
        if (rowCount >= 3) score += 0.05f
        return score.coerceIn(0.05f, 0.99f)
    }

    private fun isCjk(ch: Char): Boolean {
        val block = Character.UnicodeBlock.of(ch)
        return block == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS ||
            block == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS_EXTENSION_A ||
            block == Character.UnicodeBlock.CJK_COMPATIBILITY_IDEOGRAPHS ||
            block == Character.UnicodeBlock.HIRAGANA ||
            block == Character.UnicodeBlock.KATAKANA
    }
}
