package com.example.vibefinance.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.vibefinance.theme.MotionTokens
import com.example.vibefinance.theme.ScallopBadgeShape
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun BudgetWalletBadge() {
    val colors = MaterialTheme.colorScheme
    val ink = colors.onSecondaryContainer
    val paper = colors.secondaryContainer
    Surface(shape = ScallopBadgeShape, color = paper, modifier = Modifier.size(38.dp)) {
        Box(contentAlignment = Alignment.Center) {
            BudgetWalletIcon(ink, paper)
        }
    }
}

/**
 * Shared wallet-flap & dropping-coins physics used by both `BudgetWalletBadge` (Daily Hero)
 * and `BottomNavigationIcon` (`TabItem.ACCOUNTS`).
 */
internal fun ContentDrawScope.drawWalletCoinFrame(time: Float, ink: Color, paper: Color) {
    if (time >= 1f) {
        drawContent()
    } else {
        clipRect {
            scale(size.width / 24f, size.height / 24f, Offset.Zero) {
                drawWallet(time * 1200f, ink, paper)
            }
        }
    }
}

@Composable
internal fun BudgetWalletIcon(ink: Color, paper: Color) {
    Icon(
        imageVector = Icons.Filled.AccountBalanceWallet,
        contentDescription = null,
        tint = ink,
        modifier = Modifier.size(18.dp).testTag("DailyBudgetWallet")
            .dailyIconEntrance("daily-budget-wallet") { progress ->
                onDrawWithContent {
                    drawWalletCoinFrame(progress.value, ink, paper)
                }
            }
    )
}

// Use the filled AccountBalanceWallet viewport so the final clasp aligns with the native vector.
private fun DrawScope.drawWallet(ms: Float, ink: Color, paper: Color) {
    fun phase(start: Int, duration: Int) = ((ms - start) / duration).coerceIn(0f, 1f)
    val opening = MotionTokens.Standard.transform(phase(0, 250))
    val closing = MotionTokens.FancyTransitionEasing.transform(phase(740, 390))
    val open = opening * (1f - closing)
    val first = phase(200, 300)
    val second = phase(400, 300)
    val impact = sin(PI * phase(460, 175)).toFloat() + sin(PI * phase(660, 225)).toFloat()
    val spread = impact * .85f
    val bottom = 21f + spread
    val front = 3f + 9f * open + impact * .55f
    val back = front - 4f * open
    val corner = CornerRadius(2f)

    // Draw the coins between the two panels so they disappear into the pocket.
    if (open > 0f) {
        drawRoundRect(ink, Offset(3.5f, back), Size(17f, bottom - back), corner, alpha = .52f)
        drawRoundRect(paper, Offset(5f, back + 1.4f), Size(14f, bottom - back - 1.4f), corner)
        fallingCoin(first, 8.5f, 1f, ink, paper)
        fallingCoin(second, 15f, -1f, ink, paper)
    }
    drawRoundRect(ink, Offset(3f - spread, front), Size(18f + 2f * spread, bottom - front), corner)

    // The clasp stays open a beat longer than the pocket, then snaps into place.
    val slide = opening * (1f - MotionTokens.FancyTransitionEasing.transform(phase(855, 345)))
    val x = 12f + 3.5f * slide
    val y = (front + bottom) / 2f
    val height = 8f - 4f * open
    val gap = 2f - .85f * open
    drawRoundRect(paper, Offset(x - gap, y - height / 2 - gap),
        Size(15f, height + 2 * gap), CornerRadius(gap))
    drawRect(ink, Offset(x, y - height / 2), Size(22f - x, height))
    drawCircle(paper, 1.5f - .5f * open, Offset(x + 4f - slide, y))
}

private fun DrawScope.fallingCoin(t: Float, x: Float, direction: Float, ink: Color, paper: Color) {
    if (t <= 0f || t >= 1f) return
    val center = Offset(x - direction * (1f - t) * 1.6f, -3.5f + 20f * t * (.45f + .55f * t))
    // Present the face just above the lip, with the rim visible on either side of the flip.
    val face = abs(cos(PI * 1.9 * (t - .56f))).toFloat()
    scale(.23f + .77f * face, 1f, center) {
        drawCircle(paper, 4.1f, center)
        drawCircle(ink, 3.45f, center)
        drawLine(paper, center - Offset(0f, 1.6f), center + Offset(0f, 1.6f), 1.45f, alpha = face)
    }
}
