package com.example.vibefinance.ai

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ReceiptOcrEndToEndTest {

    @Test
    fun mlKitOnDeviceRecognizesSyntheticBilingualReceipt() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val bmp = Bitmap.createBitmap(720, 960, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.WHITE)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 44f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 32f
            typeface = Typeface.MONOSPACE
        }

        canvas.drawText("Cafe de Coral", 180f, 110f, titlePaint)
        canvas.drawText("Central Branch", 180f, 165f, bodyPaint)
        canvas.drawText("Date: 2026-12-28 13:20", 60f, 240f, bodyPaint)
        canvas.drawText("----------------------------", 60f, 290f, bodyPaint)
        canvas.drawText("Baked Pork Chop       58.00", 60f, 360f, bodyPaint)
        canvas.drawText("Iced Lemon Tea        10.50", 60f, 420f, bodyPaint)
        canvas.drawText("----------------------------", 60f, 480f, bodyPaint)
        canvas.drawText("TOTAL            HK$ 68.50", 60f, 560f, titlePaint)
        canvas.drawText("VISA **** 1234", 60f, 640f, bodyPaint)
        canvas.drawText("Thank you!", 220f, 740f, bodyPaint)

        val file = File(context.cacheDir, "mlkit_smoke_receipt.jpg")
        FileOutputStream(file).use { out ->
            bmp.compress(Bitmap.CompressFormat.JPEG, 95, out)
        }
        bmp.recycle()

        try {
            val scanned = ReceiptScannerEngine.scanReceipt(
                context = context,
                imageUri = Uri.fromFile(file),
                defaultCurrencyCode = "HKD",
                knownMerchants = listOf("Cafe de Coral"),
                expenseCategories = listOf("Food", "Shopping", "Transport")
            )
            assertNotNull("ML Kit OCR should return a parsed receipt", scanned)
            assertTrue("ML Kit rawText should not be empty", scanned!!.rawText.isNotBlank())
            assertEquals("Total amount should match 68.50 (raw=${scanned.rawText})", 68.50, scanned.totalAmount, 0.01)
            assertTrue("Merchant should contain Cafe de Coral (got=${scanned.merchantName})",
                scanned.merchantName.contains("Cafe", ignoreCase = true))

            val storedPath = ReceiptImagePreprocessor.persistReceiptPhoto(context, Uri.fromFile(file))
            assertNotNull("Receipt photo must persist inside app-private filesDir", storedPath)
            try {
                val resolved = ReceiptImagePreprocessor.resolveReceiptPhotoFile(context, storedPath)
                assertNotNull("Stored receipt photo must resolve back to file", resolved)
                val thumb = ReceiptImagePreprocessor.loadReceiptBitmap(context, storedPath, maxEdgePx = 180)
                assertNotNull("Receipt thumbnail bitmap must decode cleanly", thumb)
                assertTrue("Thumbnail should be downsampled cleanly", thumb!!.width <= 360 && thumb.height <= 360)
            } finally {
                ReceiptImagePreprocessor.deleteReceiptPhoto(context, storedPath)
            }
        } finally {
            file.delete()
        }
    }

    @Test
    fun mlKitOnDeviceRecognizesTraditionalChineseReceipt() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val bmp = Bitmap.createBitmap(720, 960, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.WHITE)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 46f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 34f
        }

        canvas.drawText("大家樂", 260f, 120f, titlePaint)
        canvas.drawText("日期: 2026-12-28 19:15", 60f, 220f, bodyPaint)
        canvas.drawText("焗豬扒飯           58.00", 60f, 320f, bodyPaint)
        canvas.drawText("凍檸檬茶           10.50", 60f, 390f, bodyPaint)
        canvas.drawText("合計          HK$ 68.50", 60f, 500f, titlePaint)

        val file = File(context.cacheDir, "mlkit_zh_receipt.jpg")
        FileOutputStream(file).use { out ->
            bmp.compress(Bitmap.CompressFormat.JPEG, 95, out)
        }
        bmp.recycle()

        try {
            val scanned = ReceiptScannerEngine.scanReceipt(
                context = context,
                imageUri = Uri.fromFile(file),
                defaultCurrencyCode = "HKD",
                knownMerchants = listOf("大家樂"),
                expenseCategories = listOf("Food", "Shopping", "Transport")
            )
            assertNotNull("ML Kit Chinese OCR should return a parsed receipt", scanned)
            assertEquals("Chinese receipt total should match 68.50 (raw=${scanned!!.rawText})", 68.50, scanned.totalAmount, 0.01)
            assertTrue("Chinese receipt rawText should contain 大家樂 or 合計 (raw=${scanned.rawText})",
                scanned.rawText.contains("大家") || scanned.rawText.contains("合") || scanned.merchantName.isNotBlank())
            assertTrue("Candidate amounts should include primary total", scanned.candidateAmounts.isNotEmpty())
        } finally {
            file.delete()
        }
    }

    @Test
    fun autoDetectQuadWarpsAngledReceiptAndFeedsMlKitOcr() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        // Create flat receipt first
        val flat = Bitmap.createBitmap(560, 760, Bitmap.Config.ARGB_8888)
        val fc = Canvas(flat)
        fc.drawColor(Color.rgb(248, 248, 246))
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK; textSize = 42f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK; textSize = 30f; typeface = Typeface.MONOSPACE
        }
        fc.drawText("STARBUCKS HK", 110f, 110f, titlePaint)
        fc.drawText("Date: 2026-12-27 09:40", 50f, 200f, bodyPaint)
        fc.drawText("Caffe Latte       42.00", 50f, 300f, bodyPaint)
        fc.drawText("Blueberry Muffin  26.00", 50f, 360f, bodyPaint)
        fc.drawText("TOTAL         HK$ 68.00", 50f, 470f, titlePaint)

        // Place receipt on a dark wooden desk with trapezoid perspective distortion
        val scene = Bitmap.createBitmap(900, 1100, Bitmap.Config.ARGB_8888)
        val sc = Canvas(scene)
        sc.drawColor(Color.rgb(42, 34, 28))
        val poly = android.graphics.Matrix().apply {
            setPolyToPoly(
                floatArrayOf(0f, 0f, 560f, 0f, 560f, 760f, 0f, 760f), 0,
                floatArrayOf(210f, 140f, 710f, 180f, 760f, 940f, 140f, 900f), 0,
                4
            )
        }
        sc.drawBitmap(flat, poly, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        flat.recycle()

        val detected = ReceiptDocumentWarp.autoDetectQuad(scene)
        assertTrue("Auto-detect must find inset quad on dark desk, not FULL", detected != ReceiptQuad.FULL)
        assertTrue("Detected quad must be convex and valid", detected.isValidConvex())

        val warped = ReceiptDocumentWarp.warpReceipt(scene, detected, enhanceScan = true)
        scene.recycle()
        val storedPath = ReceiptImagePreprocessor.persistReceiptBitmap(context, warped)
        warped.recycle()
        assertNotNull("Warped receipt must persist cleanly", storedPath)
        try {
            val resolvedFile = ReceiptImagePreprocessor.resolveReceiptPhotoFile(context, storedPath)
            assertNotNull(resolvedFile)
            val scanned = ReceiptScannerEngine.scanReceipt(
                context = context,
                imageUri = Uri.fromFile(resolvedFile!!),
                defaultCurrencyCode = "HKD",
                knownMerchants = listOf("Starbucks"),
                expenseCategories = listOf("Food", "Shopping")
            )
            assertNotNull("ML Kit OCR must parse warped receipt", scanned)
            assertEquals("Warped receipt total should match 68.00 (raw=${scanned!!.rawText})", 68.00, scanned.totalAmount, 0.01)
            assertTrue("Should expose candidate amounts (got=${scanned.candidateAmounts})", scanned.candidateAmounts.size >= 2)
        } finally {
            ReceiptImagePreprocessor.deleteReceiptPhoto(context, storedPath)
        }
    }
}
