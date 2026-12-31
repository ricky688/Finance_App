package com.example.vibefinance.ai

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PointF
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Normalized 4-corner quadrilateral (`[0f..1f]` in image space) representing a receipt's bounds.
 */
data class ReceiptQuad(
    val topLeft: PointF,
    val topRight: PointF,
    val bottomRight: PointF,
    val bottomLeft: PointF,
) {
    fun asList(): List<PointF> = listOf(topLeft, topRight, bottomRight, bottomLeft)

    fun withCorner(index: Int, point: PointF): ReceiptQuad {
        val clamped = PointF(point.x.coerceIn(0f, 1f), point.y.coerceIn(0f, 1f))
        return when (index) {
            0 -> copy(topLeft = clamped)
            1 -> copy(topRight = clamped)
            2 -> copy(bottomRight = clamped)
            else -> copy(bottomLeft = clamped)
        }
    }

    /** Ensures the 4 corners form a non-degenerate convex clockwise quad with usable area. */
    fun isValidConvex(minArea: Float = 0.04f): Boolean {
        val pts = asList()
        var positive = 0
        var negative = 0
        var twiceArea = 0f
        for (i in 0 until 4) {
            val a = pts[i]
            val b = pts[(i + 1) % 4]
            val c = pts[(i + 2) % 4]
            val cross = (b.x - a.x) * (c.y - b.y) - (b.y - a.y) * (c.x - b.x)
            if (cross > 1e-4f) positive++ else if (cross < -1e-4f) negative++
            twiceArea += a.x * b.y - b.x * a.y
        }
        if (positive != 4 && negative != 4) return false
        return abs(twiceArea) * 0.5f >= minArea
    }

    companion object {
        val FULL: ReceiptQuad
            get() = ReceiptQuad(
                topLeft = PointF(0f, 0f),
                topRight = PointF(1f, 0f),
                bottomRight = PointF(1f, 1f),
                bottomLeft = PointF(0f, 1f),
            )
    }
}

/**
 * Pure on-device receipt boundary detector, 4-point homography perspective warp,
 * and local shadow-removal scan cleaner. Zero Play Services or network dependency.
 */
object ReceiptDocumentWarp {

    private const val ANALYSIS_MAX_EDGE = 200
    private const val OUTPUT_MAX_EDGE = 1600

    /**
     * Automatically detects the 4 corners of a bright receipt paper against a darker desk/surface.
     * Falls back cleanly to [ReceiptQuad.FULL] when the image is already tightly cropped or uniform.
     */
    fun autoDetectQuad(source: Bitmap): ReceiptQuad {
        val sw = source.width
        val sh = source.height
        if (sw < 32 || sh < 32) return ReceiptQuad.FULL

        val scale = ANALYSIS_MAX_EDGE.toFloat() / max(sw, sh).toFloat()
        val w = (sw * scale).roundToInt().coerceIn(32, ANALYSIS_MAX_EDGE)
        val h = (sh * scale).roundToInt().coerceIn(32, ANALYSIS_MAX_EDGE)
        val small = Bitmap.createScaledBitmap(source, w, h, true)
        val pixels = IntArray(w * h)
        small.getPixels(pixels, 0, w, 0, 0, w, h)
        if (small !== source) small.recycle()

        val luma = IntArray(w * h)
        val borderSamples = ArrayList<Int>(2 * (w + h))
        val interiorSamples = ArrayList<Int>((w * h) / 2)
        val marginX = (w * 0.06f).roundToInt().coerceAtLeast(2)
        val marginY = (h * 0.06f).roundToInt().coerceAtLeast(2)

        for (y in 0 until h) {
            val rowOff = y * w
            val isBorderY = y < marginY || y >= h - marginY
            for (x in 0 until w) {
                val c = pixels[rowOff + x]
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF
                val yVal = (r * 77 + g * 150 + b * 29) shr 8
                luma[rowOff + x] = yVal
                if (isBorderY || x < marginX || x >= w - marginX) {
                    borderSamples.add(yVal)
                } else if ((x and 1) == 0 && (y and 1) == 0) {
                    interiorSamples.add(yVal)
                }
            }
        }

        if (borderSamples.isEmpty() || interiorSamples.isEmpty()) return ReceiptQuad.FULL
        borderSamples.sort()
        interiorSamples.sort()
        val borderMedian = borderSamples[borderSamples.size / 2]
        val paperLuma = interiorSamples[(interiorSamples.size * 0.80f).toInt().coerceAtMost(interiorSamples.lastIndex)]
        if (paperLuma - borderMedian < 22) return ReceiptQuad.FULL

        val threshold = (borderMedian + ((paperLuma - borderMedian) * 0.46f).roundToInt()).coerceAtLeast(95)
        val mask = BooleanArray(w * h) { luma[it] >= threshold }
        val visited = BooleanArray(w * h)
        val queue = IntArray(w * h)

        var bestPixels: IntArray? = null
        var bestCount = 0
        val centerLeft = (w * 0.2f).roundToInt()
        val centerRight = (w * 0.8f).roundToInt()
        val centerTop = (h * 0.2f).roundToInt()
        val centerBottom = (h * 0.8f).roundToInt()

        for (sy in centerTop until centerBottom) {
            for (sx in centerLeft until centerRight) {
                val startIdx = sy * w + sx
                if (!mask[startIdx] || visited[startIdx]) continue
                var head = 0
                var tail = 0
                visited[startIdx] = true
                queue[tail++] = startIdx
                while (head < tail) {
                    val idx = queue[head++]
                    val cx = idx % w
                    val cy = idx / w
                    if (cx > 0 && mask[idx - 1] && !visited[idx - 1]) { visited[idx - 1] = true; queue[tail++] = idx - 1 }
                    if (cx + 1 < w && mask[idx + 1] && !visited[idx + 1]) { visited[idx + 1] = true; queue[tail++] = idx + 1 }
                    if (cy > 0 && mask[idx - w] && !visited[idx - w]) { visited[idx - w] = true; queue[tail++] = idx - w }
                    if (cy + 1 < h && mask[idx + w] && !visited[idx + w]) { visited[idx + w] = true; queue[tail++] = idx + w }
                }
                if (tail > bestCount) {
                    bestCount = tail
                    bestPixels = queue.copyOf(tail)
                }
            }
        }

        val component = bestPixels ?: return ReceiptQuad.FULL
        val coverage = bestCount.toFloat() / (w * h).toFloat()
        if (coverage < 0.08f || coverage > 0.94f) return ReceiptQuad.FULL

        var tlScore = Int.MAX_VALUE; var tlX = 0; var tlY = 0
        var trScore = Int.MIN_VALUE; var trX = w - 1; var trY = 0
        var brScore = Int.MIN_VALUE; var brX = w - 1; var brY = h - 1
        var blScore = Int.MAX_VALUE; var blX = 0; var blY = h - 1

        for (idx in component) {
            val x = idx % w
            val y = idx / w
            val sum = x + y
            val diff = x - y
            if (sum < tlScore) { tlScore = sum; tlX = x; tlY = y }
            if (diff > trScore) { trScore = diff; trX = x; trY = y }
            if (sum > brScore) { brScore = sum; brX = x; brY = y }
            if (diff < blScore) { blScore = diff; blX = x; blY = y }
        }

        val pad = 0.015f
        val detected = ReceiptQuad(
            topLeft = PointF((tlX.toFloat() / (w - 1) - pad).coerceIn(0f, 1f), (tlY.toFloat() / (h - 1) - pad).coerceIn(0f, 1f)),
            topRight = PointF((trX.toFloat() / (w - 1) + pad).coerceIn(0f, 1f), (trY.toFloat() / (h - 1) - pad).coerceIn(0f, 1f)),
            bottomRight = PointF((brX.toFloat() / (w - 1) + pad).coerceIn(0f, 1f), (brY.toFloat() / (h - 1) + pad).coerceIn(0f, 1f)),
            bottomLeft = PointF((blX.toFloat() / (w - 1) - pad).coerceIn(0f, 1f), (blY.toFloat() / (h - 1) + pad).coerceIn(0f, 1f)),
        )
        return if (detected.isValidConvex(minArea = 0.08f)) detected else ReceiptQuad.FULL
    }

    /** Rotates a bitmap clockwise by a multiple of 90 degrees. */
    fun rotateBitmap(source: Bitmap, degrees: Int): Bitmap {
        val norm = ((degrees % 360) + 360) % 360
        if (norm == 0) return source.copy(Bitmap.Config.ARGB_8888, false)
        val matrix = Matrix().apply { postRotate(norm.toFloat()) }
        return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    }

    /**
     * Applies a true 4-point projective homography (`Matrix.setPolyToPoly`) to flatten the chosen
     * receipt quad into a rectangular document, optionally normalizing shadows for crisp scan look.
     */
    fun warpReceipt(
        source: Bitmap,
        quad: ReceiptQuad,
        enhanceScan: Boolean = true,
        maxEdgePx: Int = OUTPUT_MAX_EDGE,
    ): Bitmap {
        val sw = source.width.toFloat()
        val sh = source.height.toFloat()
        val tlx = quad.topLeft.x * sw; val tly = quad.topLeft.y * sh
        val trx = quad.topRight.x * sw; val tryY = quad.topRight.y * sh
        val brx = quad.bottomRight.x * sw; val bry = quad.bottomRight.y * sh
        val blx = quad.bottomLeft.x * sw; val bly = quad.bottomLeft.y * sh

        val topW = hypot((trx - tlx).toDouble(), (tryY - tly).toDouble()).toFloat()
        val bottomW = hypot((brx - blx).toDouble(), (bry - bly).toDouble()).toFloat()
        val leftH = hypot((blx - tlx).toDouble(), (bly - tly).toDouble()).toFloat()
        val rightH = hypot((brx - trx).toDouble(), (bry - tryY).toDouble()).toFloat()

        var dstW = max(topW, bottomW).roundToInt().coerceAtLeast(120)
        var dstH = max(leftH, rightH).roundToInt().coerceAtLeast(120)
        val longest = max(dstW, dstH)
        if (longest > maxEdgePx) {
            val factor = maxEdgePx.toFloat() / longest.toFloat()
            dstW = (dstW * factor).roundToInt().coerceAtLeast(120)
            dstH = (dstH * factor).roundToInt().coerceAtLeast(120)
        }

        val srcPts = floatArrayOf(tlx, tly, trx, tryY, brx, bry, blx, bly)
        val dstPts = floatArrayOf(0f, 0f, dstW.toFloat(), 0f, dstW.toFloat(), dstH.toFloat(), 0f, dstH.toFloat())
        val matrix = Matrix()
        val ok = matrix.setPolyToPoly(srcPts, 0, dstPts, 0, 4)

        val warped = Bitmap.createBitmap(dstW, dstH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(warped)
        canvas.drawColor(Color.WHITE)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        if (ok) {
            canvas.drawBitmap(source, matrix, paint)
        } else {
            val fallback = Bitmap.createScaledBitmap(source, dstW, dstH, true)
            canvas.drawBitmap(fallback, 0f, 0f, paint)
            if (fallback !== source) fallback.recycle()
        }

        if (!enhanceScan) return warped
        return cleanScanIllumination(warped).also {
            if (it !== warped && !warped.isRecycled) warped.recycle()
        }
    }

    /**
     * Normalizes uneven lighting/phone shadows across thermal receipts using a smooth low-frequency
     * illumination map (`pixel / localBackground * 246`) followed by gentle crisp contrast.
     */
    fun cleanScanIllumination(source: Bitmap): Bitmap {
        val w = source.width
        val h = source.height
        val bgSmall = Bitmap.createScaledBitmap(source, 24.coerceAtMost(w), 32.coerceAtMost(h), true)
        val bgFull = Bitmap.createScaledBitmap(bgSmall, w, h, true)
        if (bgSmall !== source) bgSmall.recycle()

        val srcPx = IntArray(w * h)
        val bgPx = IntArray(w * h)
        source.getPixels(srcPx, 0, w, 0, 0, w, h)
        bgFull.getPixels(bgPx, 0, w, 0, 0, w, h)
        bgFull.recycle()

        val outPx = IntArray(w * h)
        for (i in srcPx.indices) {
            val s = srcPx[i]
            val b = bgPx[i]
            val sr = (s shr 16) and 0xFF
            val sg = (s shr 8) and 0xFF
            val sb = s and 0xFF
            val bgLuma = max(48, (((b shr 16) and 0xFF) * 77 + ((b shr 8) and 0xFF) * 150 + (b and 0xFF) * 29) shr 8)

            // Normalize brightness against local shadow while keeping subtle natural color
            val nr = ((sr * 248) / bgLuma).coerceIn(0, 255)
            val ng = ((sg * 248) / bgLuma).coerceIn(0, 255)
            val nb = ((sb * 248) / bgLuma).coerceIn(0, 255)

            // Gentle crisp S-curve contrast around text ink vs paper background
            val fr = (((nr - 128) * 125) / 100 + 136).coerceIn(0, 255)
            val fg = (((ng - 128) * 125) / 100 + 136).coerceIn(0, 255)
            val fb = (((nb - 128) * 125) / 100 + 136).coerceIn(0, 255)
            outPx[i] = (0xFF shl 24) or (fr shl 16) or (fg shl 8) or fb
        }

        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(outPx, 0, w, 0, 0, w, h)
        }
    }
}
