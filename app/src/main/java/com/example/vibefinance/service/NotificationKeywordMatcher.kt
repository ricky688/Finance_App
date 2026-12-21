package com.example.vibefinance.service

import java.util.Locale
import kotlin.math.abs

enum class ExtractedKeywordRole {
    TYPE,
    AMOUNT,
    ACCOUNT,
    MERCHANT,
    BALANCE
}

enum class KeywordSourceZone {
    APP_HEADER,
    RAW_BODY
}

/**
 * One extracted field inside an intercepted notification, pointing back to the exact character
 * range inside either the notification app header or the raw title/body string.
 */
data class ExtractedKeywordStep(
    val role: ExtractedKeywordRole,
    val sourceZone: KeywordSourceZone,
    val range: IntRange,
    val subWordRanges: List<IntRange>,
    val extractedText: String,
    val resolvedMeaning: String? = null
)

/**
 * A leftover non-keyword word/clause chunk in the raw notification that will animate into the
 * rubbish bin after all useful keywords finish settling.
 */
data class FillerTokenChunk(
    val range: IntRange,
    val text: String
)

data class NotificationExtractionPlan(
    val appHeaderText: String,
    val combinedRawText: String,
    val titleLength: Int,
    val steps: List<ExtractedKeywordStep>,
    val fillerChunks: List<FillerTokenChunk>
)

data class NotificationOverlayEvent(
    val id: String,
    val packageName: String,
    val appLabel: String,
    val rawTitle: String,
    val rawText: String,
    val receivedAt: Long,
    val amount: Double,
    val merchant: String,
    val assetHint: String,
    val cardLast4: String? = null,
    val balanceRemaining: Double? = null,
    val transactionType: String = "EXPENSE",
    val isTopUp: Boolean = false,
    val isPending: Boolean = false,
    val paymentId: String? = null,
    val transactionId: Long? = null,
    val resolvedAccountName: String? = null,
    val resolvedCategory: String? = null,
    val isReplay: Boolean = false,
    val isDemo: Boolean = false
)

/**
 * Deterministically maps parsed notification attributes back onto non-overlapping character spans
 * in the raw notification header/body, plus extracts remaining filler chunks for the post-parse
 * rubbish-bin cleanup animation.
 */
object NotificationKeywordMatcher {

    private val typeKeywords: List<String> = listOf(
        "自動增值", "增值", "轉數快", "轉賬", "轉帳", "退款", "退回", "退還",
        "存入", "入帳", "收入", "發薪", "出糧", "簽賬", "簽帳", "消費", "付款", "扣款", "支出",
        "top-up", "top up", "topup", "refunded", "refund", "transfer", "received",
        "deposited", "salary", "spent", "paid", "payment", "purchase", "charged", "debited"
    )

    fun buildPlan(event: NotificationOverlayEvent): NotificationExtractionPlan {
        val cleanTitle = event.rawTitle.trim()
        val cleanBody = event.rawText.trim()
        val combinedRaw = when {
            cleanTitle.isNotBlank() && cleanBody.isNotBlank() && cleanTitle != cleanBody -> "$cleanTitle\n$cleanBody"
            cleanBody.isNotBlank() -> cleanBody
            else -> cleanTitle
        }
        val titleLen = if (cleanTitle.isNotBlank() && cleanBody.isNotBlank() && cleanTitle != cleanBody) {
            cleanTitle.length
        } else 0

        val usedBodyRanges = mutableListOf<IntRange>()
        val steps = mutableListOf<ExtractedKeywordStep>()

        fun claimIfFree(candidate: IntRange?): IntRange? {
            if (candidate == null || candidate.isEmpty()) return null
            if (candidate.first < 0 || candidate.last >= combinedRaw.length) return null
            val overlaps = usedBodyRanges.any { existing ->
                candidate.first <= existing.last && existing.first <= candidate.last
            }
            if (overlaps) return null
            usedBodyRanges.add(candidate)
            return candidate
        }

        // Reserve higher-priority semantic fields first (Amount, Card/Last4, Merchant, Balance, Type)
        // so that e.g. a Merchant name isn't accidentally partially claimed by a generic Type word,
        // while keeping display cascade order natural: Type -> Amount -> Account -> Merchant -> Balance.
        val amountRange = claimIfFree(findAmountRange(combinedRaw, event.amount, usedBodyRanges))

        val accountMatch = findAccountMatch(
            combinedRaw = combinedRaw,
            appHeader = event.appLabel,
            cardLast4 = event.cardLast4,
            assetHint = event.assetHint,
            usedBodyRanges = usedBodyRanges
        )
        if (accountMatch?.first == KeywordSourceZone.RAW_BODY) {
            usedBodyRanges.add(accountMatch.second)
        }

        val merchantRange = claimIfFree(findMerchantRange(combinedRaw, event.merchant, usedBodyRanges))

        val balanceRange = if (event.balanceRemaining != null && event.balanceRemaining.isFinite()) {
            claimIfFree(findBalanceRange(combinedRaw, event.balanceRemaining, usedBodyRanges))
        } else null

        val bodyStart = if (titleLen > 0 && titleLen + 1 < combinedRaw.length) titleLen + 1 else 0
        val typeRange = claimIfFree(findTypeRange(combinedRaw, usedBodyRanges, bodyStart))

        if (typeRange != null) {
            val text = combinedRaw.substring(typeRange.first, typeRange.last + 1)
            steps.add(
                ExtractedKeywordStep(
                    role = ExtractedKeywordRole.TYPE,
                    sourceZone = KeywordSourceZone.RAW_BODY,
                    range = typeRange,
                    subWordRanges = splitSubWords(combinedRaw, typeRange),
                    extractedText = text,
                    resolvedMeaning = resolveTypeMeaning(event)
                )
            )
        }

        if (amountRange != null) {
            val text = combinedRaw.substring(amountRange.first, amountRange.last + 1)
            steps.add(
                ExtractedKeywordStep(
                    role = ExtractedKeywordRole.AMOUNT,
                    sourceZone = KeywordSourceZone.RAW_BODY,
                    range = amountRange,
                    subWordRanges = splitSubWords(combinedRaw, amountRange),
                    extractedText = text,
                    resolvedMeaning = formatMoneyMeaning(event.amount)
                )
            )
        }

        if (accountMatch != null) {
            val (zone, range) = accountMatch
            val src = if (zone == KeywordSourceZone.APP_HEADER) event.appLabel else combinedRaw
            val text = src.substring(range.first, range.last + 1)
            steps.add(
                ExtractedKeywordStep(
                    role = ExtractedKeywordRole.ACCOUNT,
                    sourceZone = zone,
                    range = range,
                    subWordRanges = splitSubWords(src, range),
                    extractedText = text,
                    resolvedMeaning = event.resolvedAccountName?.takeIf { it.isNotBlank() }
                        ?: event.assetHint.takeIf { it.isNotBlank() && !it.equals(text, ignoreCase = true) }
                )
            )
        }

        if (merchantRange != null) {
            val text = combinedRaw.substring(merchantRange.first, merchantRange.last + 1)
            val category = event.resolvedCategory?.takeIf { it.isNotBlank() }
                ?: PaymentNotificationListener.determineCategory(event.merchant)
            steps.add(
                ExtractedKeywordStep(
                    role = ExtractedKeywordRole.MERCHANT,
                    sourceZone = KeywordSourceZone.RAW_BODY,
                    range = merchantRange,
                    subWordRanges = splitSubWords(combinedRaw, merchantRange),
                    extractedText = text,
                    resolvedMeaning = category
                )
            )
        }

        if (balanceRange != null && event.balanceRemaining != null) {
            val text = combinedRaw.substring(balanceRange.first, balanceRange.last + 1)
            steps.add(
                ExtractedKeywordStep(
                    role = ExtractedKeywordRole.BALANCE,
                    sourceZone = KeywordSourceZone.RAW_BODY,
                    range = balanceRange,
                    subWordRanges = splitSubWords(combinedRaw, balanceRange),
                    extractedText = text,
                    resolvedMeaning = formatMoneyMeaning(event.balanceRemaining)
                )
            )
        }

        val fillerChunks = extractFillerChunks(combinedRaw, usedBodyRanges)

        return NotificationExtractionPlan(
            appHeaderText = event.appLabel,
            combinedRawText = combinedRaw,
            titleLength = titleLen,
            steps = steps,
            fillerChunks = fillerChunks
        )
    }

    private fun resolveTypeMeaning(event: NotificationOverlayEvent): String = when {
        event.isTopUp -> "Top-up"
        event.transactionType.equals("INCOME", ignoreCase = true) -> "Income"
        event.transactionType.equals("TRANSFER", ignoreCase = true) -> "Transfer"
        else -> "Expense"
    }

    private fun formatMoneyMeaning(value: Double): String =
        String.format(Locale.US, "HK$%.2f", value)

    private fun isFree(range: IntRange, used: List<IntRange>): Boolean =
        used.none { range.first <= it.last && it.first <= range.last }

    private fun findAmountRange(text: String, amount: Double, used: List<IntRange>): IntRange? {
        if (text.isBlank() || amount <= 0.0) return null
        val regex = Regex(
            "(?:(?:HKD|HK\\$|USD|US\\$|RMB|CNY|MOP|\\$|港幣|港元|人民幣)\\s*)?(\\d{1,3}(?:,\\d{3})*|\\d+)(\\.\\d{1,2})?",
            RegexOption.IGNORE_CASE
        )
        return regex.findAll(text).firstOrNull { match ->
            val integerPart = match.groupValues[1].replace(",", "")
            val decimalPart = match.groupValues.getOrNull(2).orEmpty()
            val parsed = (integerPart + decimalPart).toDoubleOrNull() ?: return@firstOrNull false
            abs(parsed - amount) < 0.015 && isFree(match.range, used)
        }?.range
    }

    private fun findBalanceRange(text: String, balance: Double, used: List<IntRange>): IntRange? {
        if (text.isBlank()) return null
        val regex = Regex(
            "(?:(?:餘額|結餘|可用餘額|balance|bal(?:ance)?)[:：\\s]*)?(?:(?:HKD|HK\\$|USD|US\\$|RMB|CNY|MOP|\\$)\\s*)?(\\d{1,3}(?:,\\d{3})*|\\d+)(?:\\.\\d{1,2})?",
            RegexOption.IGNORE_CASE
        )
        val numRegex = Regex("(\\d{1,3}(?:,\\d{3})*|\\d+)(?:\\.\\d{1,2})?")
        return regex.findAll(text).firstOrNull { match ->
            val numStr = numRegex.find(match.value)?.value?.replace(",", "") ?: return@firstOrNull false
            val parsed = numStr.toDoubleOrNull() ?: return@firstOrNull false
            abs(parsed - balance) < 0.015 && isFree(match.range, used)
        }?.range
    }

    private fun findAccountMatch(
        combinedRaw: String,
        appHeader: String,
        cardLast4: String?,
        assetHint: String,
        usedBodyRanges: List<IntRange>
    ): Pair<KeywordSourceZone, IntRange>? {
        val cleanLast4 = cardLast4?.trim()?.takeIf { it.length == 4 }
        if (cleanLast4 != null) {
            val cardRegex = Regex(
                "(?:(?:信用卡|卡號|尾號|尾數|card|ending\\s+in|ending|x|X|\\*|•|●)+\\s*)*${Regex.escape(cleanLast4)}\\b"
            )
            cardRegex.findAll(combinedRaw).firstOrNull { isFree(it.range, usedBodyRanges) }?.let {
                return KeywordSourceZone.RAW_BODY to it.range
            }
            val bareIdx = combinedRaw.indexOf(cleanLast4)
            if (bareIdx >= 0) {
                val range = bareIdx until (bareIdx + cleanLast4.length)
                if (isFree(range, usedBodyRanges)) {
                    return KeywordSourceZone.RAW_BODY to range
                }
            }
        }

        val cleanHint = assetHint.trim()
        if (cleanHint.isNotBlank() && cleanHint != "Unknown") {
            findCaseInsensitiveFreeRange(combinedRaw, cleanHint, usedBodyRanges)?.let {
                return KeywordSourceZone.RAW_BODY to it
            }
        }

        if (appHeader.isNotBlank()) {
            return KeywordSourceZone.APP_HEADER to (0 until appHeader.length)
        }
        return null
    }

    private fun findMerchantRange(combinedRaw: String, merchant: String, used: List<IntRange>): IntRange? {
        val cleanMerchant = merchant.trim()
        if (cleanMerchant.isBlank() || cleanMerchant == "Unknown Merchant") return null
        findCaseInsensitiveFreeRange(combinedRaw, cleanMerchant, used)?.let { return it }

        // Try longest significant token if normalized merchant removed prefixes/suffixes
        val parts = cleanMerchant.split(Regex("\\s+")).filter { it.length >= 3 }
        for (part in parts.sortedByDescending { it.length }) {
            findCaseInsensitiveFreeRange(combinedRaw, part, used)?.let { return it }
        }
        return null
    }

    private fun findTypeRange(
        combinedRaw: String,
        used: List<IntRange>,
        preferredStart: Int = 0
    ): IntRange? {
        fun searchFrom(startOffset: Int): IntRange? {
            for (kw in typeKeywords) {
                val isAscii = kw.all { it.code < 128 }
                if (isAscii) {
                    val regex = Regex("\\b${Regex.escape(kw)}\\b", RegexOption.IGNORE_CASE)
                    regex.findAll(combinedRaw, startOffset).firstOrNull { isFree(it.range, used) }?.let {
                        return it.range
                    }
                } else {
                    findCaseInsensitiveFreeRange(combinedRaw, kw, used, startOffset)?.let { return it }
                }
            }
            return null
        }

        if (preferredStart > 0) {
            searchFrom(preferredStart)?.let { return it }
        }
        return searchFrom(0)
    }

    private fun findCaseInsensitiveFreeRange(
        text: String,
        needle: String,
        used: List<IntRange>,
        initialStartIndex: Int = 0
    ): IntRange? {
        var startIndex = initialStartIndex.coerceAtLeast(0)
        while (startIndex <= text.length - needle.length) {
            val idx = text.indexOf(needle, startIndex = startIndex, ignoreCase = true)
            if (idx < 0) return null
            val range = idx until (idx + needle.length)
            if (isFree(range, used)) return range
            startIndex = idx + 1
        }
        return null
    }

    /**
     * Splits a matched keyword span into word-by-word animation units capped cleanly so multi-word
     * or CJK tokens feel rhythmic (~60-80ms per unit) without lagging on long merchant strings.
     */
    internal fun splitSubWords(source: String, range: IntRange): List<IntRange> {
        if (range.isEmpty() || range.first < 0 || range.last >= source.length) return emptyList()
        val slice = source.substring(range.first, range.last + 1)

        // First split by whitespace
        val spaceSplit = mutableListOf<IntRange>()
        var i = 0
        while (i < slice.length) {
            while (i < slice.length && slice[i].isWhitespace()) i++
            if (i >= slice.length) break
            val start = i
            while (i < slice.length && !slice[i].isWhitespace()) i++
            spaceSplit.add((range.first + start)..(range.first + i - 1))
        }
        if (spaceSplit.size > 1) return spaceSplit.take(6)

        // Single unbroken token: split currency prefix if present (e.g. "HK$48.50" -> "HK$", "48.50")
        val prefixMatch = Regex("^(HKD|HK\\$|USD|US\\$|RMB|CNY|MOP|\\$|••••|尾號)(\\S+)$", RegexOption.IGNORE_CASE)
            .find(slice)
        if (prefixMatch != null) {
            val g1 = prefixMatch.groups[1]?.range
            val g2 = prefixMatch.groups[2]?.range
            if (g1 != null && g2 != null) {
                return listOf(
                    (range.first + g1.first)..(range.first + g1.last),
                    (range.first + g2.first)..(range.first + g2.last)
                )
            }
        }

        // Pure CJK string >= 3 characters: split into 2-char bursts for visible word-by-word sweep
        if (slice.length >= 3 && slice.all { isCjk(it) }) {
            val out = mutableListOf<IntRange>()
            var pos = 0
            while (pos < slice.length && out.size < 5) {
                val step = if (slice.length - pos <= 2) slice.length - pos else 2
                out.add((range.first + pos)..(range.first + pos + step - 1))
                pos += step
            }
            if (pos < slice.length && out.isNotEmpty()) {
                val prev = out.removeAt(out.lastIndex)
                out.add(prev.first..range.last)
            }
            return out
        }

        return listOf(range)
    }

    internal fun extractFillerChunks(text: String, usedBodyRanges: List<IntRange>): List<FillerTokenChunk> {
        if (text.isBlank()) return emptyList()
        val sortedUsed = usedBodyRanges.sortedBy { it.first }
        val gaps = mutableListOf<IntRange>()
        var cursor = 0
        for (used in sortedUsed) {
            if (used.first > cursor) {
                gaps.add(cursor until used.first)
            }
            cursor = maxOf(cursor, used.last + 1)
        }
        if (cursor < text.length) {
            gaps.add(cursor until text.length)
        }

        val chunks = mutableListOf<FillerTokenChunk>()
        for (gap in gaps) {
            val segment = text.substring(gap.first, gap.last + 1)
            // Group non-whitespace tokens, and further break long CJK prose into 2-4 char chunks
            // so the rubbish-bin throw looks lively and readable.
            var pos = 0
            while (pos < segment.length) {
                while (pos < segment.length && segment[pos].isWhitespace()) pos++
                if (pos >= segment.length) break
                val tokenStart = pos
                while (pos < segment.length && !segment[pos].isWhitespace()) pos++
                val tokenEnd = pos // exclusive
                val token = segment.substring(tokenStart, tokenEnd)
                if (token.isBlank()) continue
                val cjkCount = token.count { isCjk(it) }
                if (cjkCount >= 5) {
                    var sub = 0
                    while (sub < token.length) {
                        val take = minOf(3, token.length - sub)
                        val absStart = gap.first + tokenStart + sub
                        val absEnd = absStart + take - 1
                        val subStr = token.substring(sub, sub + take)
                        if (subStr.any { !it.isWhitespace() }) {
                            chunks.add(FillerTokenChunk(absStart..absEnd, subStr))
                        }
                        sub += take
                    }
                } else {
                    val absStart = gap.first + tokenStart
                    val absEnd = gap.first + tokenEnd - 1
                    chunks.add(FillerTokenChunk(absStart..absEnd, token))
                }
            }
        }
        return chunks
    }

    private fun isCjk(ch: Char): Boolean {
        val block = Character.UnicodeBlock.of(ch)
        return block == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS ||
            block == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS_EXTENSION_A ||
            block == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS_EXTENSION_B ||
            block == Character.UnicodeBlock.CJK_COMPATIBILITY_IDEOGRAPHS
    }
}
