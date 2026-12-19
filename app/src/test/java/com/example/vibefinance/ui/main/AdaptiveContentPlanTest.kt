package com.example.vibefinance.ui.main

import androidx.compose.ui.unit.dp
import org.junit.Assert.*
import org.junit.Test

class AdaptiveContentPlanTest {
    private fun daily(width: Int, height: Int = 800, fontScale: Float = 1f) =
        contentPlan(width.dp, height.dp, fontScale, true)

    @Test fun dailyUsesMeasuredWidthAndReservesTheEditorBeforeOpening() {
        assertFalse(daily(588).split)
        assertFalse(daily(655).split)
        assertTrue(daily(656).split)
        assertFalse(daily(703).editorBeside)
        assertTrue(daily(704).editorBeside)
        assertEquals(320.dp, daily(704).left)
        assertEquals(448.dp, daily(912).left)
    }

    @Test fun shortWindowsAndLargeFontsGetOneReadablePane() {
        assertFalse(daily(900, 479).split)
        assertTrue(daily(900, 480).split)
        assertFalse(daily(728, fontScale = 2f).split)
        assertFalse(contentPlan(800.dp, 600.dp, 2f, false).split)
    }

    @Test fun assetsKeepAReadableInspectorAtTheSplitBoundary() {
        fun assets(width: Int) = contentPlan(width.dp, 600.dp, 1f, false)
        assertFalse(assets(723).split)
        assertEquals(340.dp, assets(724).left)
        assertEquals(344.dp, assets(728).left)
        assertEquals(400.dp, assets(1000).left)
    }

    @Test fun separatingFoldUsesItsActualBoundsOrTheLargerSide() {
        fun folded(x: Int) = contentPlan(920.dp, 800.dp, 1f, false, x.dp, (x + 18).dp)
        assertEquals(370.dp, folded(370).left)
        assertEquals(18.dp, folded(370).gap)
        assertFalse(folded(300).split)
        assertEquals(318.dp, folded(300).insetLeft)
        assertEquals(220.dp, folded(700).insetRight)
    }
}
