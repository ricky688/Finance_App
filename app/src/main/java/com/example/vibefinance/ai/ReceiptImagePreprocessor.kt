package com.example.vibefinance.ai

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import android.provider.MediaStore
import android.util.LruCache
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max

object ReceiptImagePreprocessor {

    private const val CAPTURE_DIR_NAME = "receipt_captures"
    private const val RECEIPT_PHOTOS_DIR_NAME = "receipt_photos"
    private const val DEFAULT_MAX_EDGE_PX = 1800
    private const val STORED_PHOTO_MAX_EDGE_PX = 1600
    private const val STORED_PHOTO_JPEG_QUALITY = 86

    private val bitmapCache = object : LruCache<String, Bitmap>(8 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    fun createTempCaptureFile(context: Context): Pair<File, Uri> {
        val dir = File(context.cacheDir, CAPTURE_DIR_NAME).apply { mkdirs() }
        val file = File(dir, "receipt_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return file to uri
    }

    fun cleanupTempFile(file: File?) {
        if (file == null) return
        try {
            if (file.exists()) {
                file.delete()
            }
        } catch (_: Exception) {
            // Best-effort cleanup of temp cache capture
        }
    }

    fun hasCameraApp(context: Context): Boolean {
        return try {
            val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
            intent.resolveActivity(context.packageManager) != null
        } catch (_: Exception) {
            false
        }
    }

    internal fun loadUprightBitmap(
        context: Context,
        imageUri: Uri,
        maxEdgePx: Int = DEFAULT_MAX_EDGE_PX
    ): Bitmap? {
        val orientation = readExifOrientation(context, imageUri)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val opened = context.contentResolver.openInputStream(imageUri)?.use { input ->
            BitmapFactory.decodeStream(input, null, bounds)
            true
        } ?: false

        if (!opened || bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = computeSampleSize(bounds.outWidth, bounds.outHeight, maxEdgePx)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = context.contentResolver.openInputStream(imageUri)?.use { input ->
            BitmapFactory.decodeStream(input, null, decodeOptions)
        } ?: return null

        return transformUprightAndScale(decoded, orientation, maxEdgePx)
    }

    internal fun enhanceForThermalOcr(source: Bitmap): Bitmap {
        val output = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val grayscale = ColorMatrix().apply { setSaturation(0f) }
        val contrast = 1.45f
        val translate = -45f
        val contrastMatrix = ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, translate,
                0f, contrast, 0f, 0f, translate,
                0f, 0f, contrast, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
        grayscale.postConcat(contrastMatrix)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(grayscale)
        }
        canvas.drawBitmap(source, 0f, 0f, paint)
        return output
    }

    private fun readExifOrientation(context: Context, imageUri: Uri): Int {
        return try {
            context.contentResolver.openInputStream(imageUri)?.use { input ->
                ExifInterface(input).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        } catch (_: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }
    }

    private fun computeSampleSize(width: Int, height: Int, maxEdgePx: Int): Int {
        var sampleSize = 1
        val maxDim = max(width, height)
        while (maxDim / (sampleSize * 2) >= maxEdgePx) {
            sampleSize *= 2
        }
        return sampleSize
    }

    private fun transformUprightAndScale(
        bitmap: Bitmap,
        orientation: Int,
        maxEdgePx: Int
    ): Bitmap {
        val matrix = Matrix()
        var needsTransform = false
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> {
                matrix.postRotate(90f); needsTransform = true
            }
            ExifInterface.ORIENTATION_ROTATE_180 -> {
                matrix.postRotate(180f); needsTransform = true
            }
            ExifInterface.ORIENTATION_ROTATE_270 -> {
                matrix.postRotate(270f); needsTransform = true
            }
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> {
                matrix.postScale(-1f, 1f); needsTransform = true
            }
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> {
                matrix.postScale(1f, -1f); needsTransform = true
            }
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f); matrix.postScale(-1f, 1f); needsTransform = true
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f); matrix.postScale(-1f, 1f); needsTransform = true
            }
        }
        val maxDim = max(bitmap.width, bitmap.height)
        if (maxDim > maxEdgePx) {
            val scale = maxEdgePx.toFloat() / maxDim.toFloat()
            matrix.postScale(scale, scale)
            needsTransform = true
        }
        if (!needsTransform) return bitmap

        val transformed = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (transformed !== bitmap && !bitmap.isRecycled) {
            bitmap.recycle()
        }
        return transformed
    }

    /**
     * Persists an already upright/warped bitmap as a JPEG inside app-private storage
     * (`filesDir/receipt_photos/`) and returns its portable relative path.
     */
    fun persistReceiptBitmap(context: Context, bitmap: Bitmap): String? {
        return try {
            val dir = File(context.filesDir, RECEIPT_PHOTOS_DIR_NAME).apply { mkdirs() }
            val fileName = "receipt_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}.jpg"
            val target = File(dir, fileName)
            FileOutputStream(target).use { out ->
                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, STORED_PHOTO_JPEG_QUALITY, out)) {
                    target.delete()
                    return null
                }
            }
            "$RECEIPT_PHOTOS_DIR_NAME/$fileName"
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Persists an EXIF-corrected JPEG copy of a scanned receipt inside app-private storage
     * (`filesDir/receipt_photos/`) and returns its portable relative path.
     */
    fun persistReceiptPhoto(context: Context, imageUri: Uri): String? {
        var upright: Bitmap? = null
        return try {
            upright = loadUprightBitmap(context, imageUri, maxEdgePx = STORED_PHOTO_MAX_EDGE_PX)
                ?: return null
            persistReceiptBitmap(context, upright)
        } catch (_: Exception) {
            null
        } finally {
            if (upright != null && !upright.isRecycled) {
                upright.recycle()
            }
        }
    }

    /** Resolves a stored receipt photo path safely inside `filesDir/receipt_photos/`. */
    fun resolveReceiptPhotoFile(context: Context, storedPath: String?): File? {
        val clean = storedPath?.trim()?.takeIf { it.isNotEmpty() && !it.contains("..") } ?: return null
        val photosDir = File(context.filesDir, RECEIPT_PHOTOS_DIR_NAME).canonicalFile
        val candidate = if (clean.startsWith("/")) File(clean) else File(context.filesDir, clean)
        val canonical = runCatching { candidate.canonicalFile }.getOrNull() ?: return null
        if (!canonical.path.startsWith(photosDir.path + File.separator)) return null
        return canonical.takeIf { it.exists() && it.isFile }
    }

    fun deleteReceiptPhoto(context: Context, storedPath: String?) {
        val file = resolveReceiptPhotoFile(context, storedPath) ?: return
        runCatching { file.delete() }
        bitmapCache.evictAll()
    }

    /** Decodes and caches a downsampled bitmap for History rows or fullscreen inspection. */
    fun loadReceiptBitmap(context: Context, storedPath: String?, maxEdgePx: Int = 256): Bitmap? {
        if (storedPath.isNullOrBlank()) return null
        val cacheKey = "$storedPath@$maxEdgePx"
        bitmapCache.get(cacheKey)?.takeIf { !it.isRecycled }?.let { return it }
        val file = resolveReceiptPhotoFile(context, storedPath) ?: return null
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            val opts = BitmapFactory.Options().apply {
                inSampleSize = computeSampleSize(bounds.outWidth, bounds.outHeight, maxEdgePx)
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return null
            bitmapCache.put(cacheKey, decoded)
            decoded
        } catch (_: Exception) {
            null
        }
    }
}
