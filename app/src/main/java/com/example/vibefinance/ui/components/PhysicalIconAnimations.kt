package com.example.vibefinance.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import com.example.vibefinance.theme.MotionTokens
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

internal fun navStage(t: Float, start: Float, duration: Float): Float =
    ((t - start) / duration).coerceIn(0f, 1f)

private fun stage(t: Float, start: Float, duration: Float): Float = navStage(t, start, duration)

/**
 * HOME (`ms_today_filled` 960×960): draws a subtle flipping yesterday sheet inside the verbatim
 * calendar body window (`x=200..760, y=400..800`). Strictly zero opacity at t=0 and t=1.
 */
internal fun ContentDrawScope.drawTodayPageFlipOverlay(time: Float, ink: Color) {
    drawContent()
    if (time <= 0.001f || time >= 0.999f) return
    val flip = MotionTokens.Standard.transform(stage(time, 0.02f, 0.44f))
    val alpha = sin(PI * flip).toFloat() * 0.34f
    if (alpha <= 0.005f) return
    scale(size.width / 960f, size.height / 960f, Offset.Zero) {
        clipRect(left = 200f, top = 400f, right = 760f, bottom = 800f) {
            val sheetH = (1f - flip).coerceAtLeast(0.05f)
            val flutter = sin(PI * flip).toFloat() * 34f
            translate(left = flutter, top = 400f) {
                scale(1f, sheetH, Offset(480f, 0f)) {
                    drawRoundRect(
                        color = ink.copy(alpha = alpha),
                        topLeft = Offset(220f, 16f),
                        size = Size(520f, 360f),
                        cornerRadius = CornerRadius(32f)
                    )
                }
            }
        }
    }
}

/**
 * ACCOUNTS (`ms_wallet_filled` 960×960): draws the back pocket rim and two 3D-spinning coins
 * dropping behind the verbatim wallet body. Uses transparent BlendMode.Clear slot (requires
 * CompositingStrategy.Offscreen on the parent Box). Strictly empty at t=0 and t=1.
 */
internal fun DrawScope.drawWalletCoinsBehindBody(time: Float, ink: Color) {
    if (time <= 0.001f || time >= 0.999f) return
    val opening = MotionTokens.Standard.transform(stage(time, 0f, 0.22f))
    val closing = MotionTokens.FancyTransitionEasing.transform(stage(time, 0.62f, 0.32f))
    val open = (opening * (1f - closing)).coerceIn(0f, 1f)
    if (open <= 0.005f) return
    val first = stage(time, 0.14f, 0.28f)
    val second = stage(time, 0.30f, 0.28f)
    clipRect {
        scale(size.width / 960f, size.height / 960f, Offset.Zero) {
            clipRect(left = 80f, top = 0f, right = 880f, bottom = 520f) {
                drawRoundRect(
                    color = ink.copy(alpha = 0.36f * open),
                    topLeft = Offset(148f, 130f - 28f * open),
                    size = Size(664f, 280f),
                    cornerRadius = CornerRadius(72f)
                )
                drawFallingMsCoin(first, 340f, 1f, ink)
                drawFallingMsCoin(second, 560f, -1f, ink)
            }
        }
    }
}

private fun DrawScope.drawFallingMsCoin(t: Float, x: Float, direction: Float, ink: Color) {
    if (t <= 0f || t >= 1f) return
    val center = Offset(x - direction * (1f - t) * 58f, -60f + 540f * t * (0.45f + 0.55f * t))
    val face = abs(cos(PI * 1.9 * (t - 0.54f))).toFloat()
    scale(0.24f + 0.76f * face, 1f, center) {
        drawCircle(ink, radius = 104f, center = center)
        drawLine(
            color = Color.Transparent,
            start = center - Offset(0f, 44f),
            end = center + Offset(0f, 44f),
            strokeWidth = 34f,
            cap = StrokeCap.Round,
            blendMode = BlendMode.Clear
        )
    }
}

/**
 * RECURRING (`ms_event_repeat_filled` 960×960): renders subtle scrolling billing-cycle bars
 * inside the verbatim calendar interior (`x=230..530, y=430..770`, safely clear of the repeat
 * arrow notch). Fades strictly from 0 -> visible -> 0 so t=0 and t=1 match the empty static body.
 */
internal fun ContentDrawScope.drawRecurringScrollOverlay(time: Float, ink: Color) {
    drawContent()
    if (time <= 0.001f || time >= 0.999f) return
    val scroll = MotionTokens.FancyTransitionEasing.transform(stage(time, 0.06f, 0.78f))
    val envelope = sin(PI * stage(time, 0.04f, 0.84f)).toFloat()
    if (envelope <= 0.005f) return
    scale(size.width / 960f, size.height / 960f, Offset.Zero) {
        clipRect(left = 230f, top = 430f, right = 530f, bottom = 770f) {
            val dyOut = -340f * scroll
            val dyIn = 340f * (1f - scroll)
            val outAlpha = ((1f - scroll) * envelope * 0.72f).coerceIn(0f, 1f)
            val inAlpha = (scroll * envelope * 0.72f).coerceIn(0f, 1f)
            translate(top = dyOut) {
                drawLine(ink.copy(alpha = outAlpha), Offset(270f, 520f), Offset(490f, 520f), 64f, StrokeCap.Round)
                drawLine(ink.copy(alpha = outAlpha), Offset(270f, 650f), Offset(430f, 650f), 64f, StrokeCap.Round)
            }
            translate(top = dyIn) {
                drawLine(ink.copy(alpha = inAlpha), Offset(270f, 520f), Offset(490f, 520f), 64f, StrokeCap.Round)
                drawLine(ink.copy(alpha = inAlpha), Offset(270f, 650f), Offset(430f, 650f), 64f, StrokeCap.Round)
            }
        }
    }
}

/**
 * HISTORY (`ms_receipt_long_filled` 960×960): lifts and curls the receipt's lower edge upward
 * over the printed rows, then springs it flat back into the exact static `ms_receipt_long_filled`
 * geometry. Both t=0 and t=1 match the verbatim static vector pixel-for-pixel (zero empty flash).
 */
internal fun ContentDrawScope.drawMsReceiptRollFrame(
    paper: Path,
    time: Float,
    tint: Color,
    rtl: Boolean,
) {
    if (time <= 0.001f || time >= 0.999f) {
        drawContent()
        return
    }
    val rollIn = MotionTokens.Standard.transform(stage(time, 0f, 0.34f))
    val unroll = MotionTokens.FancyTransitionEasing.transform(stage(time, 0.36f, 0.60f))
    val curl = (rollIn * (1f - unroll)).coerceIn(0f, 1.15f)
    val lift = sin(PI * stage(time, 0f, 0.72f)).toFloat()
    val sway = sin(2.0 * PI * stage(time, 0f, 0.68f)).toFloat() * (1f - stage(time, 0f, 0.68f))
    if (curl <= 0.002f && abs(lift) <= 0.002f && abs(sway) <= 0.002f) {
        drawContent()
        return
    }
    val dy = -48f * lift
    val angle = -7.5f * curl + 3.2f * sway
    paper.msReceiptOutline(curl)
    clipRect {
        translate(if (rtl) size.width else 0f) {
            scale((if (rtl) -1f else 1f) * size.width / 960f, size.height / 960f, Offset.Zero) {
                translate(top = dy) {
                    rotate(angle, Offset(520f, 480f)) {
                        drawPath(paper, tint)
                    }
                }
            }
        }
    }
}

private fun Path.msReceiptOutline(curl: Float) {
    rewind()
    fillType = PathFillType.EvenOdd
    val bottom = 880f - 210f * curl
    val outerR = 120f + 24f * curl
    val leftFoot = 120f - 16f * curl
    val foldY = bottom - 240f - 120f * curl
    val axisY = bottom - outerR
    val ok = 0.5523f * outerR

    // Outer contour — exact match to ms_receipt_long_filled.xml when curl == 0
    moveTo(240f, 80f)
    repeat(5) { tooth ->
        lineTo(300f + 120f * tooth, 140f)
        lineTo(360f + 120f * tooth, 80f)
    }
    lineTo(840f, axisY)
    cubicTo(840f, axisY + ok, 840f - outerR + ok, bottom, 840f - outerR, bottom)
    lineTo(leftFoot + outerR, bottom)
    cubicTo(leftFoot + outerR - ok, bottom, leftFoot, axisY + ok, leftFoot, axisY)
    lineTo(leftFoot, foldY)
    lineTo(240f, foldY)
    close()

    // Inner hollow sheet + curled bottom-right seam — exact match to ms_receipt_long_filled.xml when curl == 0
    val innerR = 40f + 18f * curl
    val innerBottom = bottom - 80f
    val innerAxis = innerBottom - innerR
    val seamX = 760f - 2f * innerR
    val ik = 0.5523f * innerR
    moveTo(320f, 200f)
    lineTo(760f, 200f)
    lineTo(760f, innerAxis)
    cubicTo(760f, innerAxis + ik, 760f - innerR + ik, innerBottom, 760f - innerR, innerBottom)
    cubicTo(760f - innerR - ik, innerBottom, seamX, innerAxis + ik, seamX, innerAxis)
    lineTo(seamX, foldY)
    lineTo(320f, foldY)
    close()

    // Narrow hollow roll highlight visible only while curled
    if (curl > 0.02f) {
        val sliverTop = foldY + 70f + 50f * curl
        val sliverH = 62f * curl
        addRoundRect(RoundRect(leftFoot + 72f, sliverTop, seamX - 48f, sliverTop + sliverH, CornerRadius(sliverH / 2f)))
    }

    // Printed row1 & row2 (bars + circular dots) — exact match to ms_receipt_long_filled.xml
    repeat(2) { row ->
        val top = 280f + row * 120f
        val barBottom = minOf(top + 80f, foldY)
        if (barBottom > top) {
            addRect(Rect(360f, top, 600f, barBottom))
            if (barBottom >= top + 24f) {
                addOval(Rect(640f, top, 720f, barBottom))
            }
        }
    }
}

/**
 * Stage 2 — Category Budgets Pie Icon: upper-right pie wedge slides smoothly outward along 45°,
 * pauses briefly to highlight budget slicing, then snaps back into the pie.
 */
internal fun ContentDrawScope.drawPieWedgeSliceFrame(
    time: Float,
    ink: Color,
) {
    if (time >= 1f) {
        drawContent()
        return
    }
    val pullOut = MotionTokens.Standard.transform(stage(time, 0.05f, 0.36f))
    val snapBack = MotionTokens.FancyTransitionEasing.transform(stage(time, 0.52f, 0.44f))
    val offsetDist = 2.7f * pullOut * (1f - snapBack)
    val settlePop = 1f + 0.05f * sin(PI * stage(time, 0.78f, 0.22f)).toFloat()

    clipRect {
        scale(size.width / 24f, size.height / 24f, Offset.Zero) {
            scale(settlePop, settlePop, Offset(12f, 12f)) {
                // Main 270-degree pie body (bottom-right, bottom-left, top-left)
                drawArc(
                    color = ink,
                    startAngle = 2f,
                    sweepAngle = 266f,
                    useCenter = true,
                    topLeft = Offset(2.5f, 2.5f),
                    size = Size(19f, 19f)
                )
                // Upper-right 90-degree wedge sliding out along northeast diagonal
                translate(left = offsetDist, top = -offsetDist) {
                    drawArc(
                        color = ink,
                        startAngle = -88f,
                        sweepAngle = 86f,
                        useCenter = true,
                        topLeft = Offset(3.1f, 1.9f),
                        size = Size(19f, 19f)
                    )
                }
            }
        }
    }
}

/**
 * Stage 2 — Camera Receipt Scanner: mechanical iris shutter snaps closed and reopens inside the
 * camera lens while a tiny top-right flash glints cleanly before launching the receipt sheet.
 */
internal fun ContentDrawScope.drawCameraShutterFrame(
    time: Float,
    ink: Color,
    surface: Color,
) {
    if (time <= 0f || time >= 1f) {
        drawContent()
        return
    }
    val close = MotionTokens.Standard.transform(stage(time, 0f, 0.36f))
    val reopen = MotionTokens.FancyTransitionEasing.transform(stage(time, 0.38f, 0.54f))
    val shutterClosed = close * (1f - reopen)
    val flashGlow = sin(PI * stage(time, 0.24f, 0.46f)).toFloat()
    val bodySquash = 1f - 0.08f * sin(PI * stage(time, 0f, 0.48f)).toFloat()

    clipRect {
        scale(size.width / 24f, size.height / 24f, Offset.Zero) {
            scale(bodySquash, bodySquash, Offset(12f, 12.5f)) {
                // Camera body & prism top
                drawRoundRect(ink, Offset(2.5f, 6.5f), Size(19f, 13.5f), CornerRadius(2.4f))
                drawRoundRect(ink, Offset(7.5f, 4f), Size(9f, 3.8f), CornerRadius(1.4f))
                // Outer lens ring cutout
                val lensCenter = Offset(12f, 13.2f)
                drawCircle(surface, radius = 4.3f, center = lensCenter)
                // Inner mechanical iris closing to pinpoint and snapping open
                val openRadius = 2.9f * (1f - 0.88f * shutterClosed)
                drawCircle(ink, radius = 3.2f, center = lensCenter)
                drawCircle(surface, radius = openRadius.coerceAtLeast(0.35f), center = lensCenter)
                // Top-right flash pulse
                if (flashGlow > 0.05f) {
                    val flashCenter = Offset(18.4f, 9.1f)
                    drawCircle(surface, radius = 0.9f + 0.8f * flashGlow, center = flashCenter, alpha = flashGlow)
                }
            }
        }
    }
}
