@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class
)

package com.example.vibefinance.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.vibefinance.ui.preferences.ExperiencePreferences
import com.example.vibefinance.ui.preferences.LocalExperience
import com.example.vibefinance.ui.preferences.MotionLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.atomic.AtomicInteger

@RunWith(AndroidJUnit4::class)
class AnimatedCategoryIconTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun animatedCategoryIcon_zeroContentRecompositionDuringAnimation() {
        val parentRecompositions = AtomicInteger(0)
        var isSelected by mutableStateOf(false)
        var trigger by mutableIntStateOf(0)

        rule.setContent {
            CompositionLocalProvider(
                LocalExperience provides ExperiencePreferences(motion = MotionLevel.FULL)
            ) {
                Box(modifier = Modifier.size(60.dp)) {
                    parentRecompositions.incrementAndGet()
                    AnimatedCategoryIcon(
                        category = "Food",
                        isSelected = isSelected,
                        trigger = trigger,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("test_food_icon")
                    )
                }
            }
        }
        rule.waitForIdle()

        val initialCount = parentRecompositions.get()
        assertEquals(1, initialCount)

        // Select the icon
        rule.runOnIdle {
            trigger++
            isSelected = true
        }
        rule.waitForIdle()

        // Parent must only recompose once for the state change, not on animation frames
        val afterSelectCount = parentRecompositions.get()
        assertEquals(2, afterSelectCount)

        // Reselect already selected icon
        rule.runOnIdle {
            trigger++
        }
        rule.waitForIdle()

        val afterReselectCount = parentRecompositions.get()
        assertEquals(3, afterReselectCount)
    }

    @Test
    fun animatedCategoryIcon_motionLevelsRenderWithoutCrash() {
        var isSelected by mutableStateOf(false)
        var trigger by mutableIntStateOf(0)

        rule.setContent {
            Column {
                CompositionLocalProvider(LocalExperience provides ExperiencePreferences(motion = MotionLevel.FULL)) {
                    AnimatedCategoryIcon("Food", isSelected, trigger = trigger)
                    AnimatedCategoryIcon("Coffee", isSelected, trigger = trigger)
                    AnimatedCategoryIcon("Transport", isSelected, trigger = trigger)
                    AnimatedCategoryIcon("Entertainment", isSelected, trigger = trigger)
                    AnimatedCategoryIcon("Health", isSelected, trigger = trigger)
                    AnimatedCategoryIcon("Fitness", isSelected, trigger = trigger)
                    AnimatedCategoryIcon("Travel", isSelected, trigger = trigger)
                    AnimatedCategoryIcon("Savings", isSelected, trigger = trigger)
                    AnimatedCategoryIcon("Education", isSelected, trigger = trigger)
                    AnimatedCategoryIcon("Gift", isSelected, trigger = trigger)
                    AnimatedCategoryIcon("Investment", isSelected, trigger = trigger)
                    AnimatedCategoryIcon("Software", isSelected, trigger = trigger)
                    AnimatedCategoryIcon("Bills", isSelected, trigger = trigger)
                    AnimatedCategoryIcon("Pets", isSelected, trigger = trigger)
                    AnimatedCategoryIcon("Movies", isSelected, trigger = trigger)
                    AnimatedCategoryIcon("Work", isSelected, trigger = trigger)
                }
                CompositionLocalProvider(LocalExperience provides ExperiencePreferences(motion = MotionLevel.REDUCED)) {
                    AnimatedCategoryIcon("Shopping", isSelected, trigger = trigger)
                    AnimatedCategoryIcon("Game", isSelected, trigger = trigger)
                }
                CompositionLocalProvider(LocalExperience provides ExperiencePreferences(motion = MotionLevel.MINIMAL)) {
                    AnimatedCategoryIcon("Utilities", isSelected, trigger = trigger)
                    AnimatedCategoryIcon("Housing", isSelected, trigger = trigger)
                }
            }
        }
        rule.waitForIdle()

        rule.runOnIdle {
            isSelected = true
            trigger++
        }
        rule.waitForIdle()

        rule.runOnIdle {
            trigger++
        }
        rule.waitForIdle()

        rule.runOnIdle {
            isSelected = false
        }
        rule.waitForIdle()
    }

    @Test
    fun animatedAddCategoryIcon_togglesAndReplays() {
        var isExpanded by mutableStateOf(false)
        var trigger by mutableIntStateOf(0)

        rule.setContent {
            CompositionLocalProvider(
                LocalExperience provides ExperiencePreferences(motion = MotionLevel.FULL)
            ) {
                AnimatedAddCategoryIcon(
                    isExpanded = isExpanded,
                    trigger = trigger,
                    modifier = Modifier.testTag("test_add_icon")
                )
            }
        }
        rule.waitForIdle()

        // Toggle expand
        rule.runOnIdle {
            trigger++
            isExpanded = true
        }
        rule.waitForIdle()

        // Retrigger when expanded
        rule.runOnIdle {
            trigger++
        }
        rule.waitForIdle()

        // Toggle collapse
        rule.runOnIdle {
            trigger++
            isExpanded = false
        }
        rule.waitForIdle()
    }

    @Test
    fun allCategoryFamiliesVisiblyAnimateMidwayAndSettleToStatic() {
        fun diffPixels(a: ImageBitmap, b: ImageBitmap): Int {
            val pa = a.toPixelMap(); val pb = b.toPixelMap()
            var count = 0
            for (y in 0 until a.height) for (x in 0 until a.width) {
                if (abs(pa[x, y].red - pb[x, y].red) +
                    abs(pa[x, y].green - pb[x, y].green) +
                    abs(pa[x, y].blue - pb[x, y].blue) > 0.03f
                ) count++
            }
            return count
        }

        val samples = listOf(
            "Food", "Coffee", "Transport", "Car", "Shopping", "Bills", "Housing", "Health",
            "Movies", "Gaming", "Education", "Software / AI", "Fitness", "Travel", "Pets",
            "Gift", "Salary", "Investment", "Work", "Bonus", "Transfer", "Bubble Tea"
        )
        var currentCategory by mutableStateOf(samples.first())
        var selected by mutableStateOf(false)
        var trigger by mutableIntStateOf(0)

        rule.mainClock.autoAdvance = false
        rule.setContent {
            CompositionLocalProvider(
                LocalExperience provides ExperiencePreferences(motion = MotionLevel.FULL)
            ) {
                MaterialTheme {
                    androidx.compose.material3.Surface(color = MaterialTheme.colorScheme.surface) {
                        Column {
                            Box(modifier = Modifier.size(32.dp).testTag("staticRef"), contentAlignment = androidx.compose.ui.Alignment.Center) {
                                com.example.vibefinance.ui.home.CategoryIcon(
                                    category = currentCategory,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Box(modifier = Modifier.size(32.dp).testTag("catSlot"), contentAlignment = androidx.compose.ui.Alignment.Center) {
                                AnimatedCategoryIcon(
                                    category = currentCategory,
                                    isSelected = selected,
                                    trigger = trigger,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    iconSize = 24.dp
                                )
                            }
                        }
                    }
                }
            }
        }
        rule.mainClock.advanceTimeBy(1000)
        rule.waitForIdle()

        for (cat in samples) {
            rule.runOnIdle {
                currentCategory = cat
                selected = false
            }
            rule.mainClock.advanceTimeBy(600)
            rule.waitForIdle()
            val staticUnselected = rule.onNodeWithTag("staticRef", useUnmergedTree = true).captureToImage()
            val restBefore = rule.onNodeWithTag("catSlot", useUnmergedTree = true).captureToImage()
            assertEquals("$cat resting icon before tap must match static CategoryIcon", 0, diffPixels(staticUnselected, restBefore))

            // Start frame (t=0, first committed frame upon selection)
            rule.runOnIdle {
                selected = true
                trigger++
            }
            rule.mainClock.advanceTimeByFrame()
            rule.waitForIdle()
            val startFrame = rule.onNodeWithTag("catSlot", useUnmergedTree = true).captureToImage()
            assertEquals("$cat start frame (t=0) must match static CategoryIcon", 0, diffPixels(staticUnselected, startFrame))

            // Mid-flight frame must visibly animate
            rule.mainClock.advanceTimeBy(240)
            rule.waitForIdle()
            val midFrame = rule.onNodeWithTag("catSlot", useUnmergedTree = true).captureToImage()

            // Settled end frame
            rule.mainClock.advanceTimeBy(1400)
            rule.waitForIdle()
            val settledFrame = rule.onNodeWithTag("catSlot", useUnmergedTree = true).captureToImage()
            assertTrue("$cat must visibly animate midway", diffPixels(midFrame, settledFrame) > 0)

            // Idle check after settle
            rule.mainClock.advanceTimeBy(600)
            rule.waitForIdle()
            val idleFrame = rule.onNodeWithTag("catSlot", useUnmergedTree = true).captureToImage()
            assertEquals("$cat must sleep after settling", 0, diffPixels(settledFrame, idleFrame))

            // Deselect and confirm exact return to static CategoryIcon
            rule.runOnIdle { selected = false }
            rule.mainClock.advanceTimeBy(600)
            rule.waitForIdle()
            val afterDeselect = rule.onNodeWithTag("catSlot", useUnmergedTree = true).captureToImage()
            assertEquals("$cat must return identically to static CategoryIcon after deselect", 0, diffPixels(staticUnselected, afterDeselect))
        }
    }
}
