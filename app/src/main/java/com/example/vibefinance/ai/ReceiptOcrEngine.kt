package com.example.vibefinance.ai

import android.graphics.Bitmap
import android.util.Log
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

internal object ReceiptOcrEngine {

    private const val TAG = "ReceiptOcr"

    private val recognizer: TextRecognizer by lazy {
        TextRecognition.getClient(ChineseTextRecognizerOptions.Builder().build())
    }

    suspend fun recognize(bitmap: Bitmap): OcrPage = withContext(Dispatchers.Default) {
        try {
            val inputImage = InputImage.fromBitmap(bitmap, 0)
            val result = recognizer.process(inputImage).await()
            toOcrPage(result, bitmap.width, bitmap.height)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "ML Kit text recognition failed", e)
            OcrPage(width = bitmap.width, height = bitmap.height, tokens = emptyList(), rawText = "")
        }
    }

    internal fun toOcrPage(visionText: Text, imageWidth: Int, imageHeight: Int): OcrPage {
        val tokens = mutableListOf<OcrToken>()
        for (block in visionText.textBlocks) {
            for (line in block.lines) {
                val text = line.text.trim()
                if (text.isEmpty()) continue
                val box = line.boundingBox ?: block.boundingBox ?: continue
                tokens += OcrToken(
                    text = text,
                    left = box.left.toFloat(),
                    top = box.top.toFloat(),
                    right = box.right.toFloat(),
                    bottom = box.bottom.toFloat()
                )
            }
        }
        return OcrPage(
            width = imageWidth.coerceAtLeast(1),
            height = imageHeight.coerceAtLeast(1),
            tokens = tokens,
            rawText = visionText.text.trim()
        )
    }
}
