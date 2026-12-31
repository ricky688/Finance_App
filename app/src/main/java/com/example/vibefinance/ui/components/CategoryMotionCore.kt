package com.example.vibefinance.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import com.example.vibefinance.theme.MotionTokens
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

internal enum class CategoryMotionFamily(val durationMs: Int) {
    FOOD(660),
    COFFEE(700),
    TRANSPORT(700),
    CAR(680),
    SHOPPING(700),
    BILLS(700),
    HOUSING(680),
    HEALTH(680),
    MOVIES(660),
    GAMING(660),
    EDUCATION(700),
    SOFTWARE_AI(680),
    FITNESS(680),
    TRAVEL(720),
    PETS(700),
    GIFT(700),
    SAVINGS(740),
    INVESTMENT(660),
    WORK(680),
    BONUS(640),
    TRANSFER(660),
    CUSTOM_CATEGORY(680),
}

internal fun resolveCategoryMotionFamily(category: String): CategoryMotionFamily {
    val normalized = category.trim().replaceFirst(Regex("^[^\\p{L}\\p{N}]+"), "").lowercase(Locale.US).trim()
    return when (normalized) {
        "food", "food & drink", "restaurant", "food & dining" -> CategoryMotionFamily.FOOD
        "coffee", "cafe" -> CategoryMotionFamily.COFFEE
        "transport", "transit", "commute", "bus", "taxi" -> CategoryMotionFamily.TRANSPORT
        "car", "driving", "fuel", "gas" -> CategoryMotionFamily.CAR
        "shopping", "clothing", "groceries", "supermarket" -> CategoryMotionFamily.SHOPPING
        "bills", "utilities", "electricity", "water", "electronics", "gadgets" -> CategoryMotionFamily.BILLS
        "housing", "rent", "home" -> CategoryMotionFamily.HOUSING
        "health", "medical", "health & medical" -> CategoryMotionFamily.HEALTH
        "entertainment", "movie", "movies", "netflix", "premium", "subscription", "recurring" -> CategoryMotionFamily.MOVIES
        "game", "games", "gaming" -> CategoryMotionFamily.GAMING
        "education", "tuition", "school" -> CategoryMotionFamily.EDUCATION
        "software / ai", "software", "ai" -> CategoryMotionFamily.SOFTWARE_AI
        "fitness", "gym" -> CategoryMotionFamily.FITNESS
        "travel", "holiday", "flight" -> CategoryMotionFamily.TRAVEL
        "pets", "pet" -> CategoryMotionFamily.PETS
        "gift", "redpocket", "allowance", "petty cash" -> CategoryMotionFamily.GIFT
        "salary", "paycheck", "wages", "income", "savings" -> CategoryMotionFamily.SAVINGS
        "investment", "dividend", "stocks" -> CategoryMotionFamily.INVESTMENT
        "work", "part-time", "freelance", "side hustle" -> CategoryMotionFamily.WORK
        "bonus", "reward" -> CategoryMotionFamily.BONUS
        "transfer", "借錢", "還錢" -> CategoryMotionFamily.TRANSFER
        else -> CategoryMotionFamily.CUSTOM_CATEGORY
    }
}

private fun cStage(t: Float, start: Float, duration: Float): Float =
    ((t - start) / duration).coerceIn(0f, 1f)

private fun cStd(t: Float, start: Float, duration: Float): Float =
    MotionTokens.Standard.transform(cStage(t, start, duration))

private fun cFancy(t: Float, start: Float, duration: Float): Float =
    MotionTokens.FancyTransitionEasing.transform(cStage(t, start, duration))

private fun cBell(t: Float, start: Float, duration: Float): Float =
    sin(PI * cStage(t, start, duration)).toFloat()

/**
 * Animates the REAL verbatim `CategoryIcon` vector (`drawContent()`) via clipped sub-regions,
 * GPU transforms, and zero-endpoint accents (`alpha = 0` at t=0 and t=1).
 * Guarantees zero silhouette pop at animation start (t=0 -> t=0.02) and end (t=0.98 -> t=1).
 */
internal fun ContentDrawScope.drawCategoryPhysicalFrame(
    family: CategoryMotionFamily,
    time: Float,
    ink: Color,
    scratchPath: Path,
) {
    if (time <= 0.001f || time >= 0.999f) {
        drawContent()
        return
    }
    val u = size.width / 24f
    val h = size.height / 24f

    fun drawFull() {
        this@drawCategoryPhysicalFrame.drawContent()
    }

    fun drawSlice(left: Float = 0f, top: Float = 0f, right: Float = 24f, bottom: Float = 24f) {
        clipRect(left = left * u, top = top * h, right = right * u, bottom = bottom * h) {
            this@drawCategoryPhysicalFrame.drawContent()
        }
    }

    clipRect {
        when (family) {
            // 1. FOOD (Restaurant): real left fork & right knife lean in for a crisp double clink + sparks
            CategoryMotionFamily.FOOD -> {
                val tilt = 14f * cBell(time, 0.04f, 0.34f) + 18f * cBell(time, 0.38f, 0.42f)
                val spark = cBell(time, 0.16f, 0.16f) + cBell(time, 0.52f, 0.20f)
                rotate(tilt, Offset(7.5f * u, 21f * h)) { drawSlice(right = 12.6f) }
                rotate(-tilt, Offset(16.5f * u, 21f * h)) { drawSlice(left = 12.6f) }
                if (spark > 0.05f) {
                    val a = spark.coerceIn(0f, 1f)
                    drawLine(ink.copy(alpha = a), Offset(12f * u, 1.5f * h), Offset(12f * u, 4.2f * h), 1.3f * u, StrokeCap.Round)
                    drawLine(ink.copy(alpha = a * 0.8f), Offset(9.5f * u, 2.8f * h), Offset(10.6f * u, 4.4f * h), 1.1f * u, StrokeCap.Round)
                    drawLine(ink.copy(alpha = a * 0.8f), Offset(14.5f * u, 2.8f * h), Offset(13.4f * u, 4.4f * h), 1.1f * u, StrokeCap.Round)
                }
            }

            // 2. COFFEE (LocalCafe): real saucer stays grounded while real mug lifts & tilts + rising steam wisps
            CategoryMotionFamily.COFFEE -> {
                val lift = -1.8f * cBell(time, 0.04f, 0.72f)
                val tilt = -7f * cBell(time, 0.06f, 0.52f)
                val steam = cStd(time, 0.08f, 0.80f)
                val steamAlpha = cBell(time, 0.08f, 0.80f)
                drawSlice(top = 18.0f)
                translate(top = lift * h) {
                    rotate(tilt, Offset(10f * u, 15f * h)) { drawSlice(bottom = 18.0f) }
                }
                if (steamAlpha > 0.02f) {
                    for (i in 0..1) {
                        val bx = (if (i == 0) 8.2f else 12.6f) * u
                        val dy = -3.8f * steam * h
                        val sway = sin(PI * 2.0 * steam + i * 1.4).toFloat() * 1.0f * u
                        scratchPath.rewind()
                        scratchPath.moveTo(bx, 4.4f * h + dy * 0.35f)
                        scratchPath.quadraticTo(bx + sway, 2.6f * h + dy * 0.65f, bx - sway * 0.5f, 1.0f * h + dy * 0.9f)
                        drawPath(scratchPath, ink.copy(alpha = steamAlpha * 0.85f), style = Stroke(1.3f * u, cap = StrokeCap.Round))
                    }
                }
            }

            // 3. TRANSPORT (Commute): real vehicle dips, glides across clipped slot and brakes cleanly
            CategoryMotionFamily.TRANSPORT -> {
                val out = cStd(time, 0.05f, 0.38f)
                val enter = cFancy(time, 0.43f, 0.52f)
                val dx = if (time < 0.43f) 24f * out else -23f * (1f - enter)
                val pitch = if (time < 0.43f) -6f * cBell(time, 0.03f, 0.36f) else 5f * cBell(time, 0.72f, 0.24f)
                val rumble = -0.6f * sin(PI * 4.0 * time).toFloat() * cBell(time, 0f, 0.9f)
                translate(left = dx * u, top = rumble * h) {
                    rotate(pitch, Offset(12f * u, 18f * h)) { drawFull() }
                }
            }

            // 4. CAR (DirectionsCar): real tires stay planted while real car chassis bounces + headlight flash
            CategoryMotionFamily.CAR -> {
                val dy = (1.1f * cBell(time, 0.04f, 0.34f) - 1.2f * cBell(time, 0.38f, 0.44f)) * h
                val beam = cBell(time, 0.22f, 0.44f)
                drawSlice(top = 17.5f)
                translate(top = dy) { drawSlice(bottom = 17.5f) }
                if (beam > 0.05f) {
                    val a = beam * 0.85f
                    drawLine(ink.copy(alpha = a), Offset(2.2f * u, 12.2f * h), Offset(0.4f * u, 11.4f * h), 1.4f * u, StrokeCap.Round)
                    drawLine(ink.copy(alpha = a), Offset(21.8f * u, 12.2f * h), Offset(23.6f * u, 11.4f * h), 1.4f * u, StrokeCap.Round)
                    drawLine(ink.copy(alpha = a * 0.75f), Offset(2.2f * u, 14.6f * h), Offset(0.4f * u, 15.4f * h), 1.2f * u, StrokeCap.Round)
                    drawLine(ink.copy(alpha = a * 0.75f), Offset(21.8f * u, 14.6f * h), Offset(23.6f * u, 15.4f * h), 1.2f * u, StrokeCap.Round)
                }
            }

            // 5. SHOPPING (ShoppingBag): real bag lifts & swings from handle pivot while catching a falling item
            CategoryMotionFamily.SHOPPING -> {
                val lift = -2.2f * cBell(time, 0.02f, 0.42f) * h
                val swing = (18f * sin(PI * 2.5 * cStd(time, 0.04f, 0.90f)).toFloat()) * (1f - cStage(time, 0.15f, 0.85f))
                val itemT = cStage(time, 0.08f, 0.40f)
                if (itemT > 0.01f && itemT < 0.98f) {
                    val iy = (1.6f + 7.2f * itemT * itemT) * h
                    drawCircle(ink.copy(alpha = sin(PI * itemT).toFloat() * 0.85f), 1.5f * u, Offset(12f * u, iy))
                }
                translate(top = lift) {
                    rotate(swing, Offset(12f * u, 5.2f * h)) { drawFull() }
                }
            }

            // 6. BILLS (ReceiptLong): real receipt lifts gently while bottom foot curls up & springs flat
            CategoryMotionFamily.BILLS -> {
                val curl = cBell(time, 0.04f, 0.82f)
                val lift = -1.6f * cBell(time, 0.02f, 0.72f) * h
                val tilt = -7.5f * curl
                translate(top = lift) {
                    rotate(tilt, Offset(13f * u, 11f * h)) {
                        drawSlice(bottom = 14.5f)
                        scale(1f, 1f - 0.36f * curl, Offset(12f * u, 14.5f * h)) {
                            drawSlice(top = 14.5f)
                        }
                    }
                }
            }

            // 7. HOUSING (Home): real roof lifts & settles onto real walls while a chimney puff drifts up
            CategoryMotionFamily.HOUSING -> {
                val roofLift = -2.1f * cBell(time, 0.04f, 0.60f) * h
                val puff = cStd(time, 0.14f, 0.76f)
                val puffAlpha = cBell(time, 0.14f, 0.76f)
                if (puffAlpha > 0.02f) {
                    val sx = (17.2f + sin(PI * 2.0 * puff).toFloat() * 0.9f) * u
                    val sy = (6.2f - 4.2f * puff) * h
                    drawCircle(ink.copy(alpha = puffAlpha * 0.55f), (1.0f + 0.65f * puff) * u, Offset(sx, sy))
                }
                drawSlice(top = 12.0f)
                translate(top = roofLift) { drawSlice(bottom = 12.0f) }
            }

            // 8. HEALTH (LocalHospital): real hospital badge performs Lub-DUB cardiac double pulse
            CategoryMotionFamily.HEALTH -> {
                val s = 1f + 0.14f * cBell(time, 0.04f, 0.32f) + 0.24f * cBell(time, 0.28f, 0.48f)
                scale(s, s, Offset(12f * u, 12f * h)) { drawFull() }
            }

            // 9. MOVIES (Movie): real clapperboard top arm opens & clacks shut twice against real slate body
            CategoryMotionFamily.MOVIES -> {
                val clapAngle = -28f * cBell(time, 0.02f, 0.36f) - 22f * cBell(time, 0.42f, 0.42f)
                val recoil = 0.8f * (cBell(time, 0.34f, 0.12f) + cBell(time, 0.80f, 0.14f)) * h
                translate(top = recoil) {
                    drawSlice(top = 8.8f)
                    rotate(clapAngle, Offset(2.4f * u, 8.8f * h)) { drawSlice(bottom = 8.8f) }
                }
            }

            // 10. GAMING (SportsEsports): real gamepad rocks playfully with squash & victory pop
            CategoryMotionFamily.GAMING -> {
                val rock = 12f * sin(PI * 2.0 * cStd(time, 0.04f, 0.84f)).toFloat() * cBell(time, 0.02f, 0.88f)
                val s = 1f - 0.10f * cBell(time, 0.04f, 0.30f) + 0.18f * cBell(time, 0.42f, 0.44f)
                scale(s, s, Offset(12f * u, 12f * h)) {
                    rotate(rock, Offset(12f * u, 12f * h)) { drawFull() }
                }
            }

            // 11. EDUCATION (School): real graduation cap tosses up while real tassel swings independently
            CategoryMotionFamily.EDUCATION -> {
                val toss = -3.0f * cBell(time, 0.04f, 0.72f) * h
                val tilt = -12f * cBell(time, 0.04f, 0.42f) + 7f * cBell(time, 0.46f, 0.38f)
                val tasselSwing = 22f * sin(PI * 2.2 * cStd(time, 0.12f, 0.80f)).toFloat() * cBell(time, 0.10f, 0.84f)
                translate(top = toss) {
                    rotate(tilt, Offset(11.5f * u, 11f * h)) {
                        drawSlice(right = 20.0f)
                        drawSlice(left = 20.0f, bottom = 10.2f)
                        rotate(tasselSwing, Offset(21.2f * u, 10.2f * h)) {
                            drawSlice(left = 20.0f, top = 10.2f)
                        }
                    }
                }
            }

            // 12. SOFTWARE / AI (Memory): real chip outer stays crisp while real inner core pulses + circuit sparks
            CategoryMotionFamily.SOFTWARE_AI -> {
                val coreScale = 1f + 0.36f * cBell(time, 0.14f, 0.62f)
                val pulse = cBell(time, 0.06f, 0.78f)
                drawSlice(bottom = 8.4f); drawSlice(top = 15.6f)
                drawSlice(top = 8.4f, bottom = 15.6f, right = 8.4f)
                drawSlice(top = 8.4f, bottom = 15.6f, left = 15.6f)
                scale(coreScale, coreScale, Offset(12f * u, 12f * h)) {
                    drawSlice(left = 8.4f, top = 8.4f, right = 15.6f, bottom = 15.6f)
                }
                if (pulse > 0.05f) {
                    val p = (1.5f + 1.8f * cStd(time, 0.06f, 0.78f))
                    val a = pulse * 0.8f
                    drawCircle(ink.copy(alpha = a), 0.9f * u, Offset(12f * u, (3.2f - p * 0.5f) * h))
                    drawCircle(ink.copy(alpha = a), 0.9f * u, Offset(12f * u, (20.8f + p * 0.5f) * h))
                    drawCircle(ink.copy(alpha = a), 0.9f * u, Offset((3.2f - p * 0.5f) * u, 12f * h))
                    drawCircle(ink.copy(alpha = a), 0.9f * u, Offset((20.8f + p * 0.5f) * u, 12f * h))
                }
            }

            // 13. FITNESS (FitnessCenter): real dumbbell lifts in a curl press with firm drop settle
            CategoryMotionFamily.FITNESS -> {
                val dy = (-3.2f * cBell(time, 0.04f, 0.70f) + 1.0f * cBell(time, 0.72f, 0.22f)) * h
                val tilt = -14f * cBell(time, 0.04f, 0.44f) + 7f * cBell(time, 0.48f, 0.34f)
                translate(top = dy) {
                    rotate(tilt, Offset(12f * u, 12f * h)) { drawFull() }
                }
            }

            // 14. TRAVEL (Flight): real airplane takes off upward out of frame and glides smoothly back from bottom
            CategoryMotionFamily.TRAVEL -> {
                val depart = cStd(time, 0.02f, 0.42f)
                val arrive = cFancy(time, 0.46f, 0.50f)
                val dy = if (time < 0.45f) -24f * depart else 24f * (1f - arrive)
                val bank = 8f * cBell(time, 0.02f, 0.40f) - 5f * cBell(time, 0.50f, 0.42f)
                translate(top = dy * h) {
                    rotate(bank, Offset(12f * u, 12f * h)) { drawFull() }
                }
            }

            // 15. PETS (Pets): 4 real paw toes hop in sequence followed by a playful main-pad bounce
            CategoryMotionFamily.PETS -> {
                val bands = listOf(
                    Triple(0f, 7.2f, 0.04f),
                    Triple(7.2f, 12.0f, 0.14f),
                    Triple(12.0f, 16.8f, 0.24f),
                    Triple(16.8f, 24f, 0.34f),
                )
                bands.forEach { (l, r, start) ->
                    val hop = cBell(time, start, 0.34f)
                    translate(top = -2.0f * hop * h) {
                        drawSlice(left = l, right = r, bottom = 12.4f)
                    }
                }
                val padPop = cBell(time, 0.42f, 0.42f)
                scale(1f + 0.16f * padPop, 1f - 0.08f * padPop + 0.14f * padPop, Offset(12f * u, 16.5f * h)) {
                    drawSlice(top = 12.4f)
                }
            }

            // 16. GIFT (CardGiftcard): real lid & bow pop open with celebration sparkles and snap shut
            CategoryMotionFamily.GIFT -> {
                val lift = -2.5f * cBell(time, 0.06f, 0.68f) * h
                val tilt = -10f * cBell(time, 0.06f, 0.42f) + 6f * cBell(time, 0.48f, 0.32f)
                val spark = cBell(time, 0.18f, 0.46f)
                drawSlice(top = 10.6f)
                translate(top = lift) {
                    rotate(tilt, Offset(12f * u, 10.6f * h)) { drawSlice(bottom = 10.6f) }
                }
                if (spark > 0.05f) {
                    val a = spark * 0.9f
                    drawCircle(ink.copy(alpha = a), 0.9f * u, Offset(12f * u, (2.0f - 0.7f * spark) * h))
                    drawCircle(ink.copy(alpha = a * 0.85f), 0.8f * u, Offset((6.2f - 1.0f * spark) * u, 3.2f * h))
                    drawCircle(ink.copy(alpha = a * 0.85f), 0.8f * u, Offset((17.8f + 1.0f * spark) * u, 3.2f * h))
                }
            }

            // 17. SAVINGS / SALARY (Savings): 3D-spinning coin drops into real piggy bank with belly bounce
            CategoryMotionFamily.SAVINGS -> {
                val coinT = cStage(time, 0.04f, 0.48f)
                val bounce = cBell(time, 0.44f, 0.36f)
                if (coinT > 0.01f && coinT < 0.98f) {
                    val cy = (1.2f + 7.8f * coinT * coinT) * h
                    val face = abs(cos(PI * 1.8 * coinT)).toFloat()
                    val alpha = sin(PI * coinT).toFloat().coerceIn(0f, 1f)
                    scale(0.28f + 0.72f * face, 1f, Offset(12f * u, cy)) {
                        drawCircle(ink.copy(alpha = alpha), 2.3f * u, Offset(12f * u, cy))
                        drawLine(Color.Transparent, Offset(12f * u, cy - 1.0f * h), Offset(12f * u, cy + 1.0f * h), 0.9f * u, StrokeCap.Round, blendMode = BlendMode.Clear)
                    }
                }
                scale(1f + 0.14f * bounce, 1f - 0.09f * bounce, Offset(12f * u, 20f * h)) { drawFull() }
            }

            // 18. INVESTMENT (TrendingUp): real trend arrow surges up-right with peak pop & glint
            CategoryMotionFamily.INVESTMENT -> {
                val surge = cBell(time, 0.04f, 0.74f)
                val s = 1f + 0.14f * cBell(time, 0.24f, 0.54f)
                translate(left = 2.0f * surge * u, top = -2.0f * surge * h) {
                    scale(s, s, Offset(14f * u, 11f * h)) { drawFull() }
                }
                val glint = cBell(time, 0.34f, 0.44f)
                if (glint > 0.05f) {
                    drawCircle(ink.copy(alpha = glint * 0.85f), 1.0f * u, Offset(20.6f * u, 4.6f * h))
                }
            }

            // 19. WORK (Work): real briefcase upper handle & lid click open and snap shut
            CategoryMotionFamily.WORK -> {
                val lift = -2.0f * cBell(time, 0.06f, 0.68f) * h
                drawSlice(top = 11.4f)
                translate(top = lift) { drawSlice(bottom = 11.4f) }
            }

            // 20. BONUS (Add): real plus spins 90 degrees (exact 4-fold symmetry!) with radiating sparkle ticks
            CategoryMotionFamily.BONUS -> {
                val spin = 90f * cFancy(time, 0.04f, 0.74f)
                val pop = 1f + 0.20f * cBell(time, 0.06f, 0.64f)
                val spark = cBell(time, 0.16f, 0.56f)
                scale(pop, pop, Offset(12f * u, 12f * h)) {
                    rotate(spin, Offset(12f * u, 12f * h)) { drawFull() }
                }
                if (spark > 0.05f) {
                    val d = (5.4f + 2.2f * spark) * u
                    for (angle in listOf(45f, 135f, 225f, 315f)) {
                        rotate(angle, Offset(12f * u, 12f * h)) {
                            drawLine(ink.copy(alpha = spark * 0.85f), Offset(12f * u, 12f * h - d), Offset(12f * u, 12f * h - d - 1.7f * h), 1.3f * u, StrokeCap.Round)
                        }
                    }
                }
            }

            // 21. TRANSFER (SwapHoriz): real top arrow slides right while real bottom arrow slides left
            CategoryMotionFamily.TRANSFER -> {
                val shift = 3.2f * cBell(time, 0.04f, 0.78f) * u
                translate(left = shift) { drawSlice(bottom = 12.0f) }
                translate(left = -shift) { drawSlice(top = 12.0f) }
            }

            // 22. CUSTOM / OTHER (Category): real triangle hops, real square spins 90°, real circle pulses
            CategoryMotionFamily.CUSTOM_CATEGORY -> {
                val triHop = -2.0f * cBell(time, 0.02f, 0.44f) * h
                val sqSpin = 90f * cFancy(time, 0.16f, 0.56f)
                val cirPop = 1f + 0.26f * cBell(time, 0.34f, 0.46f)
                translate(top = triHop) { drawSlice(bottom = 12.0f) }
                rotate(sqSpin, Offset(7.0f * u, 17.5f * h)) { drawSlice(top = 12.0f, right = 12.0f) }
                scale(cirPop, cirPop, Offset(17.5f * u, 17.5f * h)) { drawSlice(top = 12.0f, left = 12.0f) }
            }
        }
    }
}
