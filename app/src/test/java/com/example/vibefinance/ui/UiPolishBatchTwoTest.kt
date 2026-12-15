package com.example.vibefinance.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.vibefinance.ui.common.ContentEntranceState
import com.example.vibefinance.ui.components.DonutTapResult
import com.example.vibefinance.ui.components.SplitLeadingRestShape
import com.example.vibefinance.ui.components.SplitPillShape
import com.example.vibefinance.ui.components.SplitPressedShape
import com.example.vibefinance.ui.components.SplitTrailingRestShape
import com.example.vibefinance.ui.components.computeAdaptiveDonutSize
import com.example.vibefinance.ui.components.computeDonutArcSpecs
import com.example.vibefinance.ui.components.computeDonutCenterAmountFontSize
import com.example.vibefinance.ui.components.hitTestDonutCategory
import com.example.vibefinance.ui.components.interpolateRoundedShape
import com.example.vibefinance.ui.history.computeMapAttributionBottomMarginPx
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UiPolishBatchTwoTest {

    @Test
    fun mapAttributionMargin_liftsAboveBottomOverlay() {
        val density = 3f
        val withoutOverlay = computeMapAttributionBottomMarginPx(bottomOverlayInsetPx = 0, density = density)
        val withOverlay = computeMapAttributionBottomMarginPx(bottomOverlayInsetPx = 420, density = density)
        assertEquals(24, withoutOverlay)
        assertEquals(444, withOverlay)
        assertTrue(withOverlay > 420)
    }

    @Test
    fun splitButtonShapes_morphVisiblyOnPressAndChecked() {
        val density = Density(2f)
        val size = Size(width = 240f, height = 80f) // 120dp x 40dp -> 50% corner = 40px, 4dp = 8px, 12dp = 24px

        val leadingRest = interpolateRoundedShape(SplitLeadingRestShape, SplitPressedShape, 0f)
        val leadingPressed = interpolateRoundedShape(SplitLeadingRestShape, SplitPressedShape, 1f)
        assertEquals(40f, leadingRest.topStart.toPx(size, density), 0.1f)
        assertEquals(8f, leadingRest.topEnd.toPx(size, density), 0.1f)
        assertEquals(24f, leadingPressed.topStart.toPx(size, density), 0.1f)
        assertEquals(24f, leadingPressed.topEnd.toPx(size, density), 0.1f)

        val trailingRest = interpolateRoundedShape(SplitTrailingRestShape, SplitPillShape, 0f)
        val trailingChecked = interpolateRoundedShape(SplitTrailingRestShape, SplitPillShape, 1f)
        assertEquals(8f, trailingRest.topStart.toPx(size, density), 0.1f)
        assertEquals(40f, trailingRest.topEnd.toPx(size, density), 0.1f)
        assertEquals(40f, trailingChecked.topStart.toPx(size, density), 0.1f)
        assertEquals(40f, trailingChecked.topEnd.toPx(size, density), 0.1f)
    }

    @Test
    fun donutAdaptiveSizeAndFontScale_preventOverflow() {
        val compact = computeAdaptiveDonutSize(280.dp, stackLegendItems = true)
        val phone = computeAdaptiveDonutSize(360.dp, stackLegendItems = false)
        val tablet = computeAdaptiveDonutSize(500.dp, stackLegendItems = false)
        assertTrue(compact < phone)
        assertTrue(phone < tablet)

        val shortAmount = computeDonutCenterAmountFontSize("$88", phone)
        val longAmount = computeDonutCenterAmountFontSize("HK$ 1,234,567", phone)
        assertTrue(longAmount.value < shortAmount.value)
        assertTrue(longAmount.value >= 10f)
    }

    @Test
    fun donutArcSpecsAndHitTesting_distinguishSlicesCenterAndOutside() {
        val segments = listOf("Food" to 60.0, "Transport" to 40.0)
        val fullSpecs = computeDonutArcSpecs(segments, total = 100.0, sweepProgress = 1f)
        assertEquals(2, fullSpecs.size)
        assertTrue(fullSpecs[0].sweepAngle > fullSpecs[1].sweepAngle)
        assertTrue(fullSpecs[0].sweepAngle + fullSpecs[1].sweepAngle < 360f)

        val halfSpecs = computeDonutArcSpecs(segments, total = 100.0, sweepProgress = 0.5f)
        assertEquals(1, halfSpecs.size)
        assertEquals("Food", halfSpecs[0].key)

        val canvas = IntSize(200, 200)
        assertEquals(DonutTapResult.Center, hitTestDonutCategory(Offset(100f, 100f), canvas, segments, 100.0))
        assertEquals(DonutTapResult.Outside, hitTestDonutCategory(Offset(250f, 250f), canvas, segments, 100.0))
        // Right side (angle 0 deg -> relAngle 90 deg) falls in Food (0..216 deg)
        assertEquals(DonutTapResult.Category("Food"), hitTestDonutCategory(Offset(175f, 100f), canvas, segments, 100.0))
        // Upper-left (angle -135 deg -> relAngle 315 deg) falls in Transport (216..360 deg)
        assertEquals(DonutTapResult.Category("Transport"), hitTestDonutCategory(Offset(45f, 45f), canvas, segments, 100.0))
    }

    @Test
    fun tabScopedContentEntranceState_persistsRevealedKeys() {
        val state = ContentEntranceState()
        state.revealed["period"] = true
        state.revealed["analytics"] = true
        assertEquals(true, state.revealed["period"])
        assertEquals(true, state.revealed["analytics"])
        assertEquals(null, state.revealed["unseen"])
    }
}
