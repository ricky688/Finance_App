package com.example.vibefinance.ai

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import com.example.vibefinance.data.entity.CategoryKind
import com.example.vibefinance.data.entity.CategoryMergeRules
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ScannedReceipt(
    val merchantName: String,
    val totalAmount: Double,
    val category: String,
    val currencyCode: String = "HKD",
    val receiptDateMillis: Long? = null,
    val rawText: String = "",
    val confidence: Float = 0f,
    val candidateAmounts: List<Double> = emptyList()
)

object ReceiptScannerEngine {

    private const val TAG = "ReceiptOcr"
    private const val HIGH_CONFIDENCE_THRESHOLD = 0.75f

    /**
     * On-device receipt scanner backed by EXIF-corrected image preprocessing,
     * ML Kit Chinese + Latin OCR, and spatial layout parsing.
     * Runs contrast-enhanced thermal OCR first, falling back to the raw upright
     * bitmap when needed and keeping the higher-confidence result.
     */
    suspend fun scanReceipt(
        context: Context,
        imageUri: Uri,
        defaultCurrencyCode: String = "HKD",
        knownMerchants: List<String> = emptyList(),
        expenseCategories: List<String> = emptyList(),
        categoryMergeRules: CategoryMergeRules = CategoryMergeRules()
    ): ScannedReceipt? = withContext(Dispatchers.IO) {
        var uprightBitmap: Bitmap? = null
        var enhancedBitmap: Bitmap? = null
        try {
            uprightBitmap = ReceiptImagePreprocessor.loadUprightBitmap(context, imageUri)
                ?: return@withContext null

            val categoryLookup: (String) -> String? = { merchant ->
                MerchantRuleEngine.suggestCategory(context, merchant)
            }
            val mergeResolver: (String) -> String = { category ->
                categoryMergeRules.resolve(category, CategoryKind.EXPENSE)
            }

            enhancedBitmap = ReceiptImagePreprocessor.enhanceForThermalOcr(uprightBitmap)
            val enhancedPage = ReceiptOcrEngine.recognize(enhancedBitmap)
            val enhancedResult = ReceiptLayoutParser.parse(
                page = enhancedPage,
                defaultCurrencyCode = defaultCurrencyCode,
                knownMerchants = knownMerchants,
                expenseCategories = expenseCategories,
                merchantCategoryLookup = categoryLookup,
                categoryMergeResolver = mergeResolver
            )

            if (enhancedResult != null && enhancedResult.confidence >= HIGH_CONFIDENCE_THRESHOLD) {
                return@withContext enhancedResult
            }

            val rawPage = ReceiptOcrEngine.recognize(uprightBitmap)
            val rawResult = ReceiptLayoutParser.parse(
                page = rawPage,
                defaultCurrencyCode = defaultCurrencyCode,
                knownMerchants = knownMerchants,
                expenseCategories = expenseCategories,
                merchantCategoryLookup = categoryLookup,
                categoryMergeResolver = mergeResolver
            )

            when {
                enhancedResult == null -> rawResult
                rawResult == null -> enhancedResult
                rawResult.confidence > enhancedResult.confidence -> rawResult
                else -> enhancedResult
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "Receipt scan failed for uri=$imageUri", e)
            null
        } finally {
            if (enhancedBitmap != null && !enhancedBitmap.isRecycled) {
                enhancedBitmap.recycle()
            }
            if (uprightBitmap != null && !uprightBitmap.isRecycled) {
                uprightBitmap.recycle()
            }
        }
    }
}
