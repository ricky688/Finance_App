package com.example.vibefinance.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.LayoutDirection
import com.example.vibefinance.theme.MotionTokens
import kotlin.math.PI
import kotlin.math.sin

/**
 * Shared receipt-paper fall-and-roll choreography used by both Total Expenses (`DailyExpenseReceipt`)
 * and the Navigation Bar History tab (`BottomNavigationIcon` `TabItem.HISTORY`).
 */
internal fun ContentDrawScope.drawReceiptPaperFrame(
    paper: Path,
    time: Float,
    tint: Color,
    rtl: Boolean,
) {
    if (time >= 1f) {
        drawContent()
        return
    }
    // A drifting sheet accelerates into contact. Its trailing edge catches up
    // as the foot rolls over the printed lines and springs back down.
    val fall = (time / .4f).coerceAtMost(1f)
    val drift = sin(2 * PI * fall).toFloat() * (1f - fall)
    val roll = MotionTokens.Standard.transform(((time - .37f) / .26f).coerceIn(0f, 1f))
    val release = MotionTokens.FancyTransitionEasing.transform(((time - .63f) / .37f).coerceIn(0f, 1f))
    val curl = roll * (1f - release)
    // Foreshorten the tilted sheet as it flutters down into the icon viewport.
    val tilt = MotionTokens.Standard.transform(fall)
    val height = .48f + .52f * tilt
    val dy = -12.5f * (1f - fall * (.45f + .55f * fall))
    val angle = 24f * drift - 6f * curl
    val pivot = Offset(13.5f, 13f)
    paper.receiptOutline(roll, curl)
    clipRect {
        translate(if (rtl) size.width else 0f) {
            scale((if (rtl) -1f else 1f) * size.width / 24f, size.height / 24f, Offset.Zero) {
                translate(2f * drift, dy) {
                    scale(1f, height, Offset.Zero) {
                        rotate(angle, pivot) { drawPath(paper, tint) }
                    }
                }
            }
        }
    }
}

/** Drop the paper, roll its lower edge upward, then settle into the original ReceiptLong vector. */
@Composable
internal fun Modifier.receiptPaperEntrance(tint: Color): Modifier =
    dailyIconEntrance("daily-expense-icon") { progress ->
        val paper = Path()
        val rtl = layoutDirection == LayoutDirection.Rtl
        onDrawWithContent {
            drawReceiptPaperFrame(paper, progress.value, tint, rtl)
        }
    }

// ReceiptLong uses a 24-unit viewport. Keep the top serrations and printed rows
// attached to the sheet, moving only the scroll and its curved inner opening.
private fun Path.receiptOutline(roll: Float, curl: Float) {
    rewind()
    fillType = PathFillType.EvenOdd
    val bottom = 22f - 5.5f * curl
    val radius = 2f + roll + curl
    val left = 6f - 3f * roll - curl
    val fold = bottom - 2f - 4f * roll - 1.5f * curl
    val axis = bottom - radius
    val outerBend = .5523f * radius
    moveTo(6f, 2f)
    repeat(5) { tooth ->
        lineTo(7.5f + 3f * tooth, 3.5f)
        lineTo(9f + 3f * tooth, 2f)
    }
    lineTo(21f, axis)
    cubicTo(21f, axis + outerBend, 21f - radius + outerBend, bottom, 21f - radius, bottom)
    lineTo(left + radius, bottom)
    cubicTo(left + radius - outerBend, bottom, left, axis + outerBend, left, axis)
    lineTo(left, fold)
    lineTo(6f, fold)
    close()

    val inside = radius - 2f
    val bend = .5523f * inside
    val seam = 19f - 2f * inside
    moveTo(8f, 5f)
    lineTo(19f, 5f)
    lineTo(19f, axis)
    cubicTo(19f, axis + bend, 19f - inside + bend, bottom - 2f, 19f - inside, bottom - 2f)
    cubicTo(19f - inside - bend, bottom - 2f, seam, axis + bend, seam, axis)
    lineTo(seam, fold)
    lineTo(8f, fold)
    close()

    // A narrow sliver of negative space follows the turning edge of the scroll.
    if (curl > 0f) {
        val edge = fold + 2f + 1.5f * curl
        val extent = 1.6f * curl
        addRoundRect(RoundRect(left + 2f, edge, seam - 1.5f, edge + extent, CornerRadius(extent / 2)))
    }

    // The roll progressively covers the ink instead of stretching the lettering.
    repeat(2) { row ->
        val y = 7f + row * 3f
        val end = minOf(y + 2f, fold)
        if (end > y) {
            addRect(Rect(9f, y, 15f, end))
            addRect(Rect(16f, y, 18f, end))
        }
    }
}
