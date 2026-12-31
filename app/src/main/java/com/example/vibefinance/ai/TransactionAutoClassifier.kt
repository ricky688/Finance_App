package com.example.vibefinance.ai

import android.content.Context
import com.example.vibefinance.data.InMemoryDatabase
import com.example.vibefinance.data.entity.CategoryKind
import com.example.vibefinance.data.entity.ExpenseIcon
import com.example.vibefinance.data.entity.ExpenseSymbol
import com.example.vibefinance.data.entity.TransactionEntity
import java.util.Locale

data class AutoClassificationResult(
    val category: String,
    val customIcon: String? = null,
    val confidence: Float = 0f,
    val source: String = "fallback"
)

internal data class NormalizedMerchant(
    val canonical: String,
    val wordTokens: Set<String>,
    val cjkTerms: Set<String>,
    val cjkBigrams: Set<String>
)

/**
 * Lightweight, zero-dependency, sub-millisecond on-device transaction classifier & auto-icon engine.
 *
 * Pipeline:
 * 0. Bank/POS merchant normalization (strips gateway prefixes like BBMSL*, PAYME*, store IDs, branch tags).
 * 1. Personalized learning from user rules ([MerchantRuleEngine]) and existing ledger history
 *    (exact normalized merchant match + recency-weighted token/bigram similarity).
 * 2. Multi-signal weighted scoring across merchant lexicon, notification context, and source package,
 *    outputting both a category and a fine-grained [ExpenseSymbol] auto-icon.
 */
object TransactionAutoClassifier {

    private val GATEWAY_PREFIX_REGEX = Regex(
        """^(?:bbmsl|sq|payme|alipayhk|alipay|wechat|wxpay|fps|ocl|stripe|paypal|google|apple\.com|klk|pos|eps|visa|mastercard|unionpay)\s*[\*\-:/]\s*""",
        RegexOption.IGNORE_CASE
    )
    private val PAREN_BRANCH_REGEX = Regex("""\s*\([^)]*\)?\s*$""")
    private val TRAILING_CODE_REGEX = Regex("""(?:\s+#?\d{2,}(?:\.\.\.)?|\s+\d{2,}[a-z]?|\s*\.\.\.)+$""", RegexOption.IGNORE_CASE)
    private val CORP_SUFFIX_REGEX = Regex(
        """(?:\s+(?:hong\s+kong|hkg|hk|limited|ltd\.?|co\.?|inc\.?|corp\.?|holdings|group|intl|international))+$""",
        RegexOption.IGNORE_CASE
    )
    private val ASCII_TOKEN_REGEX = Regex("""[a-z0-9][a-z0-9'&+\-]*""")
    private val CJK_RUN_REGEX = Regex("""[\p{IsHan}]+""")

    private val STOP_WORDS = setOf(
        "the", "and", "for", "with", "from", "shop", "store", "branch", "center", "centre",
        "plaza", "mall", "tower", "building", "road", "street", "station", "purchase", "payment",
        "hong", "kong", "hk", "hkg", "ltd", "limited", "co", "inc", "bbmsl"
    )

    internal fun normalizeMerchant(raw: String): NormalizedMerchant {
        var cleaned = raw.trim()
        // Strip stacked gateway prefixes such as "BBMSL*Sushiro" or "PAYME*STARBUCKS"
        repeat(2) {
            cleaned = GATEWAY_PREFIX_REGEX.replace(cleaned, "").trim()
        }
        // Strip parenthesized branch codes like "(NGA..." or "(CWB)"
        cleaned = PAREN_BRANCH_REGEX.replace(cleaned, "").trim()
        // Strip trailing store numbers / ellipses like "McDonalds 900194" or "MASTER BEEF 30..."
        cleaned = TRAILING_CODE_REGEX.replace(cleaned, "").trim()
        // Strip corporate & region suffixes like "HONG KONG", "LTD", "HK"
        cleaned = CORP_SUFFIX_REGEX.replace(cleaned, "").trim()
        // Re-strip trailing codes exposed after removing suffix
        cleaned = TRAILING_CODE_REGEX.replace(cleaned, "").trim()

        val lowered = cleaned.lowercase(Locale.ROOT).replace(Regex("""\s+"""), " ").trim()
        val words = ASCII_TOKEN_REGEX.findAll(lowered)
            .map { it.value.trim('\'', '-', '+') }
            .filter { it.length >= 2 && it !in STOP_WORDS && !it.all(Char::isDigit) }
            .toSet()

        val cjkRuns = CJK_RUN_REGEX.findAll(lowered).map { it.value }.toSet()
        val cjkBigrams = buildSet {
            cjkRuns.forEach { run ->
                if (run.length == 1) {
                    add(run)
                } else {
                    for (i in 0 until run.length - 1) {
                        add(run.substring(i, i + 2))
                    }
                }
            }
        }
        return NormalizedMerchant(
            canonical = lowered,
            wordTokens = words,
            cjkTerms = cjkRuns,
            cjkBigrams = cjkBigrams
        )
    }

    private data class SignalRule(
        val category: String,
        val symbol: ExpenseSymbol?,
        val exactTokens: Set<String> = emptySet(),
        val phrases: Set<String> = emptySet(),
        val cjkKeywords: Set<String> = emptySet(),
        val weight: Float = 3.0f
    )

    private val TOP_UP_CUES = listOf(
        "增值", "充值", "儲值", "轉賬至八達通", "轉帳至八達通", "至八達通",
        "ocl*", "aavs", "top-up", "top up"
    )

    private val TRANSFER_CUES = listOf(
        "轉出", "轉入", "轉賬", "轉帳", "轉數快", "經轉數快", "fps",
        "存入", "收到款項", "向你付款", "向您付款"
    )

    private val PACKAGE_PRIORS: Map<String, Pair<String, ExpenseSymbol>> = mapOf(
        "com.ubercab" to ("Transport" to ExpenseSymbol.CAR),
        "com.deliveroo" to ("Food & Drink" to ExpenseSymbol.FOOD),
        "com.global.foodpanda" to ("Food & Drink" to ExpenseSymbol.FOOD),
        "com.sankuai.meituan.takeoutnew" to ("Food & Drink" to ExpenseSymbol.FOOD),
        "com.openrice" to ("Food & Drink" to ExpenseSymbol.FOOD),
        "com.klook" to ("Travel" to ExpenseSymbol.FLIGHT),
        "com.trip" to ("Travel" to ExpenseSymbol.FLIGHT),
        "com.agoda" to ("Travel" to ExpenseSymbol.FLIGHT),
        "com.booking" to ("Travel" to ExpenseSymbol.FLIGHT),
        "com.valvesoftware.android.steam" to ("Entertainment" to ExpenseSymbol.GAMES),
        "com.scee.psxandroid" to ("Entertainment" to ExpenseSymbol.GAMES),
        "com.netflix.mediaclient" to ("Entertainment" to ExpenseSymbol.MOVIES),
        "com.spotify.music" to ("Entertainment" to ExpenseSymbol.MOVIES),
    )

    private val SIGNAL_RULES: List<SignalRule> = listOf(
        // Coffee & Tea (specific COFFEE icon under Food & Drink)
        SignalRule(
            category = "Food & Drink",
            symbol = ExpenseSymbol.COFFEE,
            exactTokens = setOf("starbucks", "coffee", "espresso", "roastery", "cafe", "café", "arabica", "luckin", "cotti", "heytea", "chicha", "chagee", "gongcha", "tenren"),
            phrases = setOf("pacific coffee", "blue bottle", "tea house", "bubble tea", "milk tea", "noc coffee", "percent arabica", "starbucks coffee"),
            cjkKeywords = setOf("星巴克", "太平洋咖啡", "瑞幸", "咖啡", "手搖", "茶飲", "奶茶", "天仁", "喜茶", "奈雪", "霸王茶姬", "貢茶"),
            weight = 4.2f
        ),
        // Food & Dining
        SignalRule(
            category = "Food & Drink",
            symbol = ExpenseSymbol.FOOD,
            exactTokens = setOf(
                "sushiro", "genki", "mcdonald", "mcdonalds", "mcdonald's", "kfc", "jollibee", "subway",
                "burger", "pizza", "pasta", "bistro", "grill", "bbq", "yakiniku", "izakaya", "ramen",
                "noodle", "noodles", "sushi", "beef", "steak", "hotpot", "shabu", "buffet", "brunch",
                "bakery", "kitchen", "diner", "eatery", "canteen", "restaurant", "food", "dining",
                "tamjai", "samgor", "fairwood", "maxims", "maxim", "saizeriya", "yoshinoya", "dimdimsum",
                "deliveroo", "foodpanda", "keeta", "kangaroo", "openrice", "shake", "nando", "fiveguys", "genki"
            ),
            phrases = setOf(
                "master beef", "pepper lunch", "cafe de coral", "tsui wah", "gyu-kaku", "gyu kaku",
                "mou mou", "dim sum", "pizza hut", "mos burger", "five guys", "shake shack",
                "tai hing", "spaghetti house", "itacho", "hanamaru", "marugame", "ichiran", "outback"
            ),
            cjkKeywords = setOf(
                "壽司郎", "元氣", "麥當勞", "肯德基", "牛大人", "牛角", "大家樂", "大快活", "美心", "翠華",
                "譚仔", "三哥", "太興", "吉野家", "薩莉亞", "敏華", "冰室", "茶餐廳", "茶記", "餐廳",
                "火鍋", "打邊爐", "燒肉", "放題", "拉麵", "壽司", "米線", "燒味", "點心", "外賣",
                "堂食", "餐飲", "飲食", "美食", "甜品", "餅店", "麵包", "烘焙", "會所", "酒樓", "酒家"
            ),
            weight = 3.6f
        ),
        // Public Transport
        SignalRule(
            category = "Transport",
            symbol = ExpenseSymbol.TRANSPORT,
            exactTokens = setOf(
                "mtr", "kmb", "citybus", "lwb", "nwfb", "tram", "tramways", "ferry", "minibus",
                "taxi", "uber", "didi", "transport", "transit", "commute", "bus", "kowloon"
            ),
            phrases = setOf("transit-ticket", "transit ticket", "star ferry", "first ferry", "hk taxi", "peak tram", "airport express"),
            cjkKeywords = setOf(
                "港鐵", "地鐵", "輕鐵", "九巴", "城巴", "新巴", "龍運", "巴士", "小巴", "專線小巴",
                "綠色小巴", "紅色小巴", "的士", "電車", "渡輪", "天星小輪", "小輪", "船票", "車費",
                "乘車", "交通", "入閘", "出閘"
            ),
            weight = 3.8f
        ),
        // Car, Fuel & Parking (CAR icon under Transport)
        SignalRule(
            category = "Transport",
            symbol = ExpenseSymbol.CAR,
            exactTokens = setOf("shell", "esso", "caltex", "sinopec", "petrochina", "parking", "carpark", "autotoll", "hketoll", "fuel", "petrol", "supercharger"),
            phrases = setOf("wilson parking", "metro parking", "ev charge", "gas station", "car wash"),
            cjkKeywords = setOf("中石化", "蜆殼", "加德士", "埃索", "油站", "入油", "加油", "泊車", "停車場", "隧道費", "易通行", "洗車"),
            weight = 4.0f
        ),
        // Flight & Travel
        SignalRule(
            category = "Travel",
            symbol = ExpenseSymbol.FLIGHT,
            exactTokens = setOf("cathay", "hkexpress", "airline", "airlines", "flight", "hotel", "agoda", "expedia", "airbnb", "klook", "kkday", "airport"),
            phrases = setOf("hk express", "hong kong airlines", "greater bay airlines", "booking.com", "trip.com", "eva air", "china airlines", "singapore airlines"),
            cjkKeywords = setOf("國泰", "快運", "航空", "機票", "酒店", "飯店", "民宿", "旅遊", "旅行", "機場"),
            weight = 4.0f
        ),
        // Groceries & Convenience
        SignalRule(
            category = "Groceries",
            symbol = ExpenseSymbol.SHOPPING,
            exactTokens = setOf(
                "parknshop", "fusion", "taste", "wellcome", "marketplace", "hktvmall", "donki",
                "yata", "citysuper", "supermarket", "grocery", "groceries", "walmart", "costco", "target", "7-eleven", "7-11", "711", "759"
            ),
            phrases = setOf("circle k", "market place", "don don donki", "marks & spencer", "best mart", "aeon supermarket"),
            cjkKeywords = setOf("百佳", "惠康", "超市", "超級市場", "便利店", "ok便利店", "街市", "一田", "阿信屋", "大生", "優品360", "佳寶"),
            weight = 3.6f
        ),
        // Shopping & Retail (including MONO MONO, MUJI, UNIQLO, etc.)
        SignalRule(
            category = "Shopping",
            symbol = ExpenseSymbol.SHOPPING,
            exactTokens = setOf(
                "muji", "uniqlo", "zara", "decathlon", "sogo", "log-on", "amazon", "taobao", "tmall",
                "nike", "adidas", "sephora", "sasa", "shopping", "retail", "department", "fashion", "boutique", "cosmetics"
            ),
            phrases = setOf("mono mono", "h&m", "harbour city", "citygate", "log on", "apple store", "aeon style", "aeon living"),
            cjkKeywords = setOf("無印", "優衣庫", "崇光", "莎莎", "絲芙蘭", "淘寶", "天貓", "百貨", "商場", "購物", "零售", "服飾"),
            weight = 3.4f
        ),
        // Electronics
        SignalRule(
            category = "Electronics",
            symbol = ExpenseSymbol.WORK,
            exactTokens = setOf("apple", "sony", "bose", "samsung", "electronics", "computer", "gadgets", "fortress", "broadway"),
            phrases = setOf("best buy", "golden computer", "sham shui po"),
            cjkKeywords = setOf("豐澤", "百老滙", "百老匯", "蘇寧", "電器", "電腦", "數碼"),
            weight = 3.4f
        ),
        // Personal Care & Drugstore (Shopping category + HEALTH icon)
        SignalRule(
            category = "Shopping",
            symbol = ExpenseSymbol.HEALTH,
            exactTokens = setOf("mannings", "watsons"),
            cjkKeywords = setOf("萬寧", "屈臣氏"),
            weight = 3.8f
        ),
        // Health & Medical
        SignalRule(
            category = "Health",
            symbol = ExpenseSymbol.HEALTH,
            exactTokens = setOf("pharmacy", "clinic", "hospital", "dental", "dentist", "medical", "doctor", "optical", "medicine"),
            phrases = setOf("dr.", "health care", "medical centre", "medical center"),
            cjkKeywords = setOf("藥房", "藥局", "診所", "醫院", "牙醫", "醫療", "看診", "體檢", "眼鏡", "保健"),
            weight = 3.8f
        ),
        // Fitness & Gym (FITNESS icon under Health)
        SignalRule(
            category = "Health",
            symbol = ExpenseSymbol.FITNESS,
            exactTokens = setOf("gym", "fitness", "yoga", "pilates", "badminton", "crossfit", "workout"),
            phrases = setOf("24/7 fitness", "anytime fitness", "pure fitness", "snap fitness", "go24 fitness"),
            cjkKeywords = setOf("健身", "瑜伽", "運動", "球場", "泳池"),
            weight = 4.0f
        ),
        // Utilities & Bills
        SignalRule(
            category = "Utilities",
            symbol = ExpenseSymbol.BILLS,
            exactTokens = setOf(
                "clp", "towngas", "hkt", "csl", "1010", "smartone", "3hk", "cmhk", "hkbn", "netvigator",
                "icloud", "cloudflare", "aws", "telecom", "utility", "utilities", "electricity", "broadband", "bill", "insurance", "tax"
            ),
            phrases = setOf("hk electric", "china mobile", "google one", "water bill", "power bill", "phone bill"),
            cjkKeywords = setOf("中電", "港燈", "煤氣", "水費", "電費", "寬頻", "電訊", "話費", "月費", "繳費", "帳單", "保險", "稅局"),
            weight = 3.6f
        ),
        // Games (GAMES icon under Entertainment)
        SignalRule(
            category = "Entertainment",
            symbol = ExpenseSymbol.GAMES,
            exactTokens = setOf(
                "steam", "nintendo", "eshop", "playstation", "psn", "xbox", "riot", "mihoyo", "hoyoverse",
                "genshin", "arknights", "hypergryph", "supercell", "blizzard", "roblox", "game", "games", "gaming"
            ),
            phrases = setOf("epic games", "battle.net", "google play games", "app store game"),
            cjkKeywords = setOf("遊戲", "電玩", "課金", "點數", "明日方舟", "原神", "星穹鐵道"),
            weight = 4.2f
        ),
        // Movies & Streaming (MOVIES icon under Entertainment)
        SignalRule(
            category = "Entertainment",
            symbol = ExpenseSymbol.MOVIES,
            exactTokens = setOf("netflix", "disney", "spotify", "youtube", "hulu", "hbo", "cinema", "movie", "imax", "concert", "urbtix", "cityline", "google"),
            phrases = setOf("apple tv", "apple music", "emperor cinema", "mcl cinema", "broadway circuit", "b+ cinema", "disney+"),
            cjkKeywords = setOf("戲院", "影城", "電影", "演唱會", "門票", "娛樂", "串流"),
            weight = 3.6f
        ),
        // Education & Books
        SignalRule(
            category = "Education",
            symbol = ExpenseSymbol.EDUCATION,
            exactTokens = setOf("eslite", "bookstore", "udemy", "coursera", "tuition", "university", "college", "school", "kindle"),
            phrases = setOf("commercial press", "joint publishing", "chung hwa", "book store"),
            cjkKeywords = setOf("誠品", "商務印書", "三聯", "中華書局", "書店", "書局", "學費", "課程", "補習", "考試"),
            weight = 3.8f
        ),
        // Home & Furniture
        SignalRule(
            category = "Home",
            symbol = ExpenseSymbol.HOME,
            exactTokens = setOf("ikea", "pricerite", "francfranc", "furniture", "hardware", "rent"),
            phrases = setOf("management fee", "home depot"),
            cjkKeywords = setOf("宜家", "實惠", "傢俬", "家具", "五金", "租金", "管理費", "維修"),
            weight = 3.6f
        ),
        // Pets
        SignalRule(
            category = "Pets",
            symbol = ExpenseSymbol.PETS,
            exactTokens = setOf("pet", "pets", "vet", "veterinary", "petco", "q-pets"),
            phrases = setOf("pet shop", "animal clinic", "vet clinic"),
            cjkKeywords = setOf("寵物", "獸醫", "貓糧", "狗糧"),
            weight = 4.0f
        ),
        // Work & Productivity Software
        SignalRule(
            category = "Work",
            symbol = ExpenseSymbol.WORK,
            exactTokens = setOf("openai", "chatgpt", "claude", "anthropic", "github", "notion", "figma", "adobe", "slack", "zoom"),
            phrases = setOf("microsoft 365", "office 365", "google workspace"),
            cjkKeywords = setOf("辦公", "文具", "影印"),
            weight = 3.8f
        ),
    )

    private val NON_LEARNABLE_CATEGORIES = setOf(
        "", "other", "others", "transfer", "top-up", "repayment", "balance adjustment", "income", "salary"
    )

    /**
     * Classifies a transaction (from notification, receipt scan, or manual entry) into a category
     * and fine-grained [ExpenseIcon] token using on-device normalization, user rules, historical
     * ledger learning, and multi-signal lexicon scoring.
     */
    fun classify(
        context: Context? = null,
        merchant: String,
        rawTitle: String = "",
        rawText: String = "",
        sourcePackage: String? = null,
        history: List<TransactionEntity> = InMemoryDatabase.transactions.value
    ): AutoClassificationResult {
        val rawCombined = "$merchant $rawTitle $rawText".lowercase(Locale.ROOT)
        if (TOP_UP_CUES.any { rawCombined.contains(it) }) {
            return AutoClassificationResult(category = "Top-up", customIcon = null, confidence = 1.0f, source = "top_up")
        }
        if (TRANSFER_CUES.any { rawCombined.contains(it) }) {
            return AutoClassificationResult(category = "Transfer", customIcon = null, confidence = 1.0f, source = "transfer")
        }

        val merchantNorm = normalizeMerchant(merchant)
        val contextNorm = normalizeMerchant("$rawTitle $rawText")

        // Stage 1A: Explicit user learned rules (highest priority, respects manual edits)
        if (context != null) {
            val learned = MerchantRuleEngine.findLearnedRule(context, merchant, merchantNorm)
            if (learned != null) {
                val resolvedCat = resolveExpenseCategory(learned.category)
                val icon = ExpenseIcon.normalize(learned.customIcon)
                    ?: inferSymbolFor(merchantNorm, contextNorm, sourcePackage)?.let(ExpenseIcon::symbol)
                    ?: ExpenseIcon.matchExpenseSymbol(resolvedCat, null)?.let(ExpenseIcon::symbol)
                return AutoClassificationResult(
                    category = resolvedCat,
                    customIcon = icon,
                    confidence = 0.98f,
                    source = "user_rule"
                )
            }
        }

        // Stage 1B: On-device personalized learning from user's existing ledger history
        val historyMatch = scoreFromHistory(merchantNorm, history)
        if (historyMatch != null) {
            val resolvedCat = resolveExpenseCategory(historyMatch.category)
            val icon = ExpenseIcon.normalize(historyMatch.customIcon)
                ?: inferSymbolFor(merchantNorm, contextNorm, sourcePackage)?.let(ExpenseIcon::symbol)
                ?: ExpenseIcon.matchExpenseSymbol(resolvedCat, null)?.let(ExpenseIcon::symbol)
            return historyMatch.copy(category = resolvedCat, customIcon = icon)
        }

        // Stage 2: Multi-signal weighted lexicon & package scorer
        val lexiconMatch = scoreFromLexicon(merchant, rawCombined, merchantNorm, contextNorm, sourcePackage)
        if (lexiconMatch != null) {
            val resolvedCat = resolveExpenseCategory(lexiconMatch.category)
            return lexiconMatch.copy(category = resolvedCat)
        }

        return AutoClassificationResult(
            category = resolveExpenseCategory("Other"),
            customIcon = null,
            confidence = 0f,
            source = "fallback"
        )
    }

    private fun resolveExpenseCategory(category: String): String {
        val rules = InMemoryDatabase.categoryMergeRules.value
        val direct = rules.resolve(category, CategoryKind.EXPENSE)
        if (direct != category) return direct
        if (category == "Food & Drink") {
            val foodAlias = rules.resolve("Food", CategoryKind.EXPENSE)
            if (foodAlias != "Food") return foodAlias
        }
        return direct
    }

    private fun scoreFromHistory(
        target: NormalizedMerchant,
        history: List<TransactionEntity>
    ): AutoClassificationResult? {
        if (target.canonical.length < 2 || history.isEmpty()) return null
        val targetFeatures = target.wordTokens + target.cjkBigrams
        val now = System.currentTimeMillis()
        val categoryScores = mutableMapOf<String, Float>()
        val iconVotes = mutableMapOf<String, MutableMap<String, Float>>()

        for (tx in history) {
            if (tx.amount <= 0.0 || tx.toAccountId != null || tx.isBalanceAdjustment || tx.isReimbursement) continue
            if (tx.description.isBlank()) continue
            val catLower = tx.category.trim().lowercase(Locale.ROOT)
            val hasExplicitIcon = !tx.customIcon.isNullOrBlank()
            if (catLower in NON_LEARNABLE_CATEGORIES && !hasExplicitIcon) continue

            val histNorm = normalizeMerchant(tx.description)
            if (histNorm.canonical.length < 2) continue

            val similarity = when {
                histNorm.canonical == target.canonical -> 1.0f
                targetFeatures.isNotEmpty() -> {
                    val histFeatures = histNorm.wordTokens + histNorm.cjkBigrams
                    if (histFeatures.isEmpty()) 0f
                    else {
                        val intersection = targetFeatures.count { it in histFeatures }
                        val union = (targetFeatures + histFeatures).size
                        val jaccard = if (union > 0) intersection.toFloat() / union.toFloat() else 0f
                        if (jaccard >= 0.5f) jaccard * 0.8f else 0f
                    }
                }
                else -> 0f
            }
            if (similarity <= 0f) continue

            val ageDays = ((now - tx.timestamp).coerceAtLeast(0L) / 86_400_000.0).toFloat()
            val recencyWeight = 1f / (1f + ageDays / 180f)
            val weight = similarity * (1f + recencyWeight)

            val catKey = tx.category.trim()
            categoryScores[catKey] = (categoryScores[catKey] ?: 0f) + weight
            ExpenseIcon.normalize(tx.customIcon)?.let { normIcon ->
                val votes = iconVotes.getOrPut(catKey) { mutableMapOf() }
                votes[normIcon] = (votes[normIcon] ?: 0f) + weight
            }
        }

        val best = categoryScores.maxByOrNull { it.value } ?: return null
        if (best.value < 0.75f) return null
        val bestIcon = iconVotes[best.key]?.maxByOrNull { it.value }?.key
        return AutoClassificationResult(
            category = best.key,
            customIcon = bestIcon,
            confidence = (best.value / (best.value + 1f)).coerceIn(0.65f, 0.95f),
            source = "history"
        )
    }

    private fun scoreFromLexicon(
        rawMerchant: String,
        rawCombined: String,
        merchantNorm: NormalizedMerchant,
        contextNorm: NormalizedMerchant,
        sourcePackage: String?
    ): AutoClassificationResult? {
        var bestRule: SignalRule? = null
        var bestScore = 0f

        fun scoreZone(norm: NormalizedMerchant, rawZone: String, multiplier: Float, rule: SignalRule): Float {
            var score = 0f
            if (rule.exactTokens.any { it in norm.wordTokens }) {
                score += rule.weight * multiplier
            }
            if (rule.phrases.any { phrase -> norm.canonical.contains(phrase) || rawZone.contains(phrase) }) {
                score += (rule.weight + 0.8f) * multiplier
            }
            if (rule.cjkKeywords.any { kw -> rawZone.contains(kw) || norm.canonical.contains(kw) }) {
                score += rule.weight * multiplier
            }
            return score
        }

        val rawMerchantLower = rawMerchant.lowercase(Locale.ROOT)
        for (rule in SIGNAL_RULES) {
            var score = scoreZone(merchantNorm, rawMerchantLower, 1.0f, rule)
            score += scoreZone(contextNorm, rawCombined, 0.45f, rule)
            if (sourcePackage != null) {
                val pkgPrior = PACKAGE_PRIORS.entries.firstOrNull { (prefix, _) ->
                    sourcePackage.startsWith(prefix, ignoreCase = true)
                }?.value
                if (pkgPrior != null && pkgPrior.first == rule.category && pkgPrior.second == rule.symbol) {
                    score += 2.6f
                }
            }
            if (score > bestScore) {
                bestScore = score
                bestRule = rule
            }
        }

        // Legacy POS terminal quirks: truncated KMB "THE KOWLOOHHONGKONG HKG", or pure BBMSL POS fallback
        if (bestScore < 1.2f) {
            if (rawCombined.contains("kowloo")) {
                return AutoClassificationResult("Transport", ExpenseIcon.symbol(ExpenseSymbol.TRANSPORT), 0.78f, "pos_quirk")
            }
            if (rawCombined.contains("bbmsl")) {
                return AutoClassificationResult("Food & Drink", ExpenseIcon.symbol(ExpenseSymbol.FOOD), 0.60f, "pos_quirk")
            }
            if (sourcePackage != null) {
                val pkgPrior = PACKAGE_PRIORS.entries.firstOrNull { (prefix, _) ->
                    sourcePackage.startsWith(prefix, ignoreCase = true)
                }?.value
                if (pkgPrior != null) {
                    return AutoClassificationResult(pkgPrior.first, ExpenseIcon.symbol(pkgPrior.second), 0.72f, "package_prior")
                }
            }
            return null
        }

        val winner = bestRule ?: return null
        return AutoClassificationResult(
            category = winner.category,
            customIcon = winner.symbol?.let(ExpenseIcon::symbol),
            confidence = (bestScore / (bestScore + 2.5f)).coerceIn(0.55f, 0.94f),
            source = "lexicon"
        )
    }

    private fun inferSymbolFor(
        merchantNorm: NormalizedMerchant,
        contextNorm: NormalizedMerchant,
        sourcePackage: String?
    ): ExpenseSymbol? {
        val raw = "${merchantNorm.canonical} ${contextNorm.canonical}"
        val match = scoreFromLexicon(merchantNorm.canonical, raw, merchantNorm, contextNorm, sourcePackage)
        return match?.customIcon?.let { ExpenseIcon.matchExpenseSymbol("", it) }
    }
}
