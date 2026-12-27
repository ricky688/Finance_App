package com.example.vibefinance.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import com.example.vibefinance.theme.MotionTokens
import kotlin.math.PI
import kotlin.math.sin

private fun stage(t: Float, start: Float, duration: Float): Float =
    ((t - start) / duration).coerceIn(0f, 1f)

/**
 * Stage 1 — HOME (Today Calendar): tears/flips yesterday's sheet off the top rings with
 * perspective foreshortening, then stamps today's date square onto the page before settling.
 */
internal fun ContentDrawScope.drawCalendarFlipStampFrame(
    time: Float,
    ink: Color,
    surface: Color,
) {
    if (time >= 1f) {
        drawContent()
        return
    }
    val flip = MotionTokens.Standard.transform(stage(time, 0f, 0.46f))
    val stampDrop = MotionTokens.FancyTransitionEasing.transform(stage(time, 0.36f, 0.36f))
    val settleRecoil = sin(PI * stage(time, 0.62f, 0.28f)).toFloat()
    val bodyDy = 0.75f * settleRecoil

    clipRect {
        scale(size.width / 24f, size.height / 24f, Offset.Zero) {
            translate(top = bodyDy) {
                // Calendar outer body & top binding rings
                drawRoundRect(ink, Offset(3f, 5f), Size(18f, 16f), CornerRadius(2.4f), style = Stroke(2f))
                drawRect(ink, Offset(3.5f, 5.5f), Size(17f, 4.2f))
                drawLine(ink, Offset(7.5f, 2.5f), Offset(7.5f, 6.2f), 2f, StrokeCap.Round)
                drawLine(ink, Offset(16.5f, 2.5f), Offset(16.5f, 6.2f), 2f, StrokeCap.Round)

                // Flipping yesterday page hinging off the header bar (y = 9.7f)
                if (flip < 0.99f) {
                    val sheetHeight = (1f - flip).coerceAtLeast(0.04f)
                    val flutter = sin(PI * flip).toFloat() * 1.1f
                    translate(left = flutter, top = 9.7f) {
                        scale(1f, sheetHeight, Offset(12f, 0f)) {
                            drawRoundRect(
                                color = ink.copy(alpha = (1f - flip) * 0.36f),
                                topLeft = Offset(4.5f, 0.4f),
                                size = Size(15f, 9.8f),
                                cornerRadius = CornerRadius(1.2f)
                            )
                            drawLine(
                                color = surface.copy(alpha = (1f - flip) * 0.7f),
                                start = Offset(7f, 4.5f),
                                end = Offset(17f, 4.5f),
                                strokeWidth = 1.4f,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }

                // Today's date square stamping down into bottom-left slot (matches ms_today dot)
                if (stampDrop > 0.01f) {
                    val stampScale = 1.38f - 0.38f * stampDrop - 0.08f * settleRecoil
                    val stampDy = -3.4f * (1f - stampDrop)
                    val cx = 9.2f
                    val cy = 14.6f
                    translate(top = stampDy) {
                        scale(stampScale, stampScale, Offset(cx, cy)) {
                            drawRoundRect(
                                color = ink.copy(alpha = stampDrop.coerceIn(0f, 1f)),
                                topLeft = Offset(cx - 2.2f, cy - 2.2f),
                                size = Size(4.4f, 4.4f),
                                cornerRadius = CornerRadius(0.9f)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Stage 1 — RECURRING (Event Repeat): bottom-right repeat arrow cranks 360° with overshoot while
 * the calendar interior scrolls the old cycle upward and pulls the next billing period into place.
 */
internal fun ContentDrawScope.drawRecurringFlipRollFrame(
    time: Float,
    ink: Color,
    surface: Color,
) {
    if (time >= 1f) {
        drawContent()
        return
    }
    val scroll = MotionTokens.FancyTransitionEasing.transform(stage(time, 0.08f, 0.74f))
    val arrowSpin = MotionTokens.FancyTransitionEasing.transform(stage(time, 0f, 0.88f)) * 360f
    val pop = 1f + 0.06f * sin(PI * stage(time, 0.65f, 0.35f)).toFloat()

    clipRect {
        scale(size.width / 24f, size.height / 24f, Offset.Zero) {
            // Calendar outer frame & rings
            drawRoundRect(ink, Offset(3f, 4.8f), Size(16.5f, 15.2f), CornerRadius(2.2f), style = Stroke(2f))
            drawLine(ink, Offset(3.5f, 9.2f), Offset(19f, 9.2f), 1.8f)
            drawLine(ink, Offset(7.2f, 2.6f), Offset(7.2f, 5.8f), 2f, StrokeCap.Round)
            drawLine(ink, Offset(15.2f, 2.6f), Offset(15.2f, 5.8f), 2f, StrokeCap.Round)

            // Scrolling billing sheet clipped cleanly inside calendar window
            clipRect(left = 4.6f, top = 10.2f, right = 18.2f, bottom = 18.8f) {
                val dyOut = -9.2f * scroll
                val dyIn = 9.2f * (1f - scroll)
                // Outgoing period rows
                translate(top = dyOut) {
                    drawLine(ink.copy(alpha = 1f - scroll), Offset(6.8f, 13f), Offset(14.5f, 13f), 1.7f, StrokeCap.Round)
                    drawLine(ink.copy(alpha = 1f - scroll), Offset(6.8f, 16.2f), Offset(12.2f, 16.2f), 1.7f, StrokeCap.Round)
                }
                // Incoming next-period rows
                translate(top = dyIn) {
                    drawLine(ink.copy(alpha = scroll), Offset(6.8f, 13f), Offset(14.8f, 13f), 1.7f, StrokeCap.Round)
                    drawLine(ink.copy(alpha = scroll), Offset(6.8f, 16.2f), Offset(11.8f, 16.2f), 1.7f, StrokeCap.Round)
                }
            }

            // Bottom-right circular repeat badge cranking 360 degrees
            val badgeCenter = Offset(18.2f, 18.2f)
            drawCircle(surface, radius = 4.6f, center = badgeCenter)
            scale(pop, pop, badgeCenter) {
                rotate(arrowSpin, badgeCenter) {
                    drawArc(
                        color = ink,
                        startAngle = -50f,
                        sweepAngle = 275f,
                        useCenter = false,
                        topLeft = Offset(badgeCenter.x - 3.1f, badgeCenter.y - 3.1f),
                        size = Size(6.2f, 6.2f),
                        style = Stroke(1.8f, cap = StrokeCap.Round)
                    )
                    // Arrow tip at end of arc
                    drawLine(ink, Offset(badgeCenter.x + 1.6f, badgeCenter.y - 3.6f), Offset(badgeCenter.x + 3.2f, badgeCenter.y - 1.9f), 1.6f, StrokeCap.Round)
                    drawLine(ink, Offset(badgeCenter.x + 3.2f, badgeCenter.y - 1.9f), Offset(badgeCenter.x + 1.2f, badgeCenter.y - 1.4f), 1.6f, StrokeCap.Round)
                }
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
