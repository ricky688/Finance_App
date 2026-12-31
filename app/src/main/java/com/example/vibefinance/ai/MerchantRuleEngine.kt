package com.example.vibefinance.ai

import android.content.Context
import android.content.SharedPreferences
import com.example.vibefinance.data.InMemoryDatabase
import com.example.vibefinance.data.entity.CategoryKind
import com.example.vibefinance.data.entity.ExpenseIcon
import java.util.Locale

data class LearnedMerchantRule(
    val category: String,
    val customIcon: String? = null
)

object MerchantRuleEngine {

    private const val PREFS_NAME = "vibe_merchant_rules"
    private const val ICON_KEY_PREFIX = "icon:"

    private fun getPrefs(context: Context): SharedPreferences {
        return com.example.vibefinance.util.CoordinatedPreferences.get(context, PREFS_NAME)
    }

    internal fun findLearnedRule(
        context: Context,
        rawDescription: String,
        normalized: NormalizedMerchant = TransactionAutoClassifier.normalizeMerchant(rawDescription)
    ): LearnedMerchantRule? {
        val cleanInput = rawDescription.lowercase(Locale.ROOT).trim()
        if (cleanInput.isEmpty() && normalized.canonical.isEmpty()) return null
        val prefs = getPrefs(context)
        val allRules = prefs.all

        // 1. Exact canonical match first (handles branch codes like "McDonalds 900194" -> "mcdonalds")
        if (normalized.canonical.isNotEmpty()) {
            val exactCat = allRules[normalized.canonical] as? String
            if (!exactCat.isNullOrBlank()) {
                val icon = ExpenseIcon.normalize(allRules["$ICON_KEY_PREFIX${normalized.canonical}"] as? String)
                return LearnedMerchantRule(category = exactCat, customIcon = icon)
            }
        }

        // 2. Longest-key substring/token match across legacy and canonical learned rules
        var bestKey: String? = null
        var bestCat: String? = null
        for ((key, value) in allRules) {
            if (key.startsWith(ICON_KEY_PREFIX) || value !is String || value.isBlank()) continue
            val lowerKey = key.lowercase(Locale.ROOT).trim()
            if (lowerKey.isEmpty()) continue
            val matched = (normalized.canonical.isNotEmpty() && normalized.canonical.contains(lowerKey)) ||
                cleanInput.contains(lowerKey)
            if (matched && (bestKey == null || lowerKey.length > bestKey.length)) {
                bestKey = lowerKey
                bestCat = value
            }
        }
        val winningKey = bestKey ?: return null
        val winningCat = bestCat ?: return null
        val icon = ExpenseIcon.normalize(allRules["$ICON_KEY_PREFIX$winningKey"] as? String)
        return LearnedMerchantRule(category = winningCat, customIcon = icon)
    }

    /**
     * Recommends both a category and a fine-grained [ExpenseIcon] for a merchant/description input.
     */
    fun suggestClassification(
        context: Context,
        description: String,
        rawTitle: String = "",
        rawText: String = "",
        sourcePackage: String? = null
    ): AutoClassificationResult? {
        if (description.isBlank() && rawTitle.isBlank() && rawText.isBlank()) return null
        val result = TransactionAutoClassifier.classify(
            context = context,
            merchant = description,
            rawTitle = rawTitle,
            rawText = rawText,
            sourcePackage = sourcePackage
        )
        return if (result.source == "fallback") null else result
    }

    /**
     * Recommends a category for a given merchant/description input based on learned rules,
     * historical ledger patterns, and the built-in HK/international lexicon.
     */
    fun suggestCategory(context: Context, description: String): String? {
        val cleanInput = description.lowercase(Locale.ROOT).trim()
        if (cleanInput.isEmpty()) return null
        val result = suggestClassification(context, description) ?: return null
        return InMemoryDatabase.categoryMergeRules.value.resolve(result.category, CategoryKind.EXPENSE)
    }

    /**
     * Learns a new categorization (and optional custom icon) rule when the user creates or edits
     * a transaction for a merchant.
     */
    fun learnRule(
        context: Context,
        description: String,
        category: String,
        customIcon: String? = null
    ) {
        val cleanInput = description.lowercase(Locale.ROOT).trim()
        val cleanCategory = category.trim()
        if (cleanInput.isEmpty() || cleanCategory.isEmpty()) return
        if (cleanCategory.equals("Other", ignoreCase = true) && customIcon.isNullOrBlank()) return

        val normalized = TransactionAutoClassifier.normalizeMerchant(description)
        val key = normalized.canonical.takeIf { it.length >= 2 }
            ?: cleanInput.split(" ").firstOrNull { it.length >= 2 }
            ?: cleanInput
        val editor = getPrefs(context).edit().putString(key, cleanCategory)
        val normIcon = ExpenseIcon.normalize(customIcon)
        if (normIcon != null) {
            editor.putString("$ICON_KEY_PREFIX$key", normIcon)
        }
        editor.apply()
    }
}
