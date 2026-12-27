package com.example.vibefinance.ui.motion

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.vibefinance.ui.preferences.ExperiencePreferences
import com.example.vibefinance.ui.preferences.LocalExperience
import com.example.vibefinance.ui.preferences.MotionLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PaneEntranceTest {
    @get:Rule val rule = createComposeRule()

    @Test
    fun paneEntrance_entersUpwardAndExitsUpward() {
        rule.mainClock.autoAdvance = false
        var exiting by mutableStateOf(false)
        rule.setContent {
            CompositionLocalProvider(
                LocalExperience provides ExperiencePreferences(motion = MotionLevel.FULL)
            ) {
                MaterialTheme {
                    StaggeredPane(
                        modifier = Modifier.fillMaxSize().padding(top = 64.dp),
                        exiting = exiting,
                    ) {
                        Column(Modifier.fillMaxWidth()) {
                            Box(Modifier.paneEntrance(0).fillMaxWidth().height(48.dp).testTag("PaneSection0")) {
                                Text("Section 0")
                            }
                            Box(Modifier.paneEntrance(1).fillMaxWidth().height(48.dp).testTag("PaneSection1")) {
                                Text("Section 1")
                            }
                        }
                    }
                }
            }
        }
        rule.mainClock.advanceTimeByFrame()
        val initialTop = rule.onNodeWithTag("PaneSection0").fetchSemanticsNode().boundsInRoot.top

        rule.mainClock.advanceTimeBy(1_500)
        rule.waitForIdle()
        val restingTop = rule.onNodeWithTag("PaneSection0").fetchSemanticsNode().boundsInRoot.top
        assertTrue("Entrance must rise from below ($initialTop -> $restingTop)", initialTop > restingTop + 1f)

        rule.runOnIdle { exiting = true }
        rule.mainClock.advanceTimeBy(60)
        val exitMidTop = rule.onNodeWithTag("PaneSection0").fetchSemanticsNode().boundsInRoot.top
        assertTrue("Fast exit must already move upward ($restingTop -> $exitMidTop)", exitMidTop < restingTop - 1f)
    }

    @Test
    fun paneEntrance_entersWithUnhurriedSlowSpring() {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            CompositionLocalProvider(
                LocalExperience provides ExperiencePreferences(motion = MotionLevel.FULL)
            ) {
                MaterialTheme {
                    StaggeredPane(modifier = Modifier.fillMaxSize().padding(top = 64.dp)) {
                        Column(Modifier.fillMaxWidth()) {
                            Box(Modifier.paneEntrance(0).fillMaxWidth().height(48.dp).testTag("SlowPaneSection0")) {
                                Text("Section 0")
                            }
                        }
                    }
                }
            }
        }
        rule.mainClock.advanceTimeByFrame()
        val initialTop = rule.onNodeWithTag("SlowPaneSection0").fetchSemanticsNode().boundsInRoot.top

        rule.mainClock.advanceTimeBy(140)
        val midTop = rule.onNodeWithTag("SlowPaneSection0").fetchSemanticsNode().boundsInRoot.top

        rule.mainClock.advanceTimeBy(1_500)
        rule.waitForIdle()
        val restingTop = rule.onNodeWithTag("SlowPaneSection0").fetchSemanticsNode().boundsInRoot.top

        assertTrue("Section should still be mid-rise at 140ms ($initialTop -> $midTop -> $restingTop)",
            initialTop > midTop + 1f && midTop > restingTop + 1f)
    }

    @Test
    fun paneEntrance_minimalMotionSettlesAndClosesImmediately() {
        rule.mainClock.autoAdvance = false
        var paneState: PaneEntranceState? = null
        var closed = false
        rule.setContent {
            CompositionLocalProvider(
                LocalExperience provides ExperiencePreferences(motion = MotionLevel.MINIMAL)
            ) {
                MaterialTheme {
                    StaggeredPane(modifier = Modifier.fillMaxSize().padding(top = 64.dp)) { state ->
                        paneState = state
                        Column(Modifier.fillMaxWidth()) {
                            Box(Modifier.paneEntrance(0).fillMaxWidth().height(48.dp).testTag("MinPaneSection0")) {
                                Text("Section 0")
                            }
                            Box(Modifier.paneEntrance(1).fillMaxWidth().height(48.dp).testTag("MinPaneSection1")) {
                                Text("Section 1")
                            }
                        }
                    }
                }
            }
        }
        rule.mainClock.advanceTimeByFrame()
        val initialTop = rule.onNodeWithTag("MinPaneSection0").fetchSemanticsNode().boundsInRoot.top
        rule.mainClock.advanceTimeBy(1_000)
        val settledTop = rule.onNodeWithTag("MinPaneSection0").fetchSemanticsNode().boundsInRoot.top
        assertEquals("Minimal motion must start at resting position", settledTop, initialTop, 0.1f)

        rule.runOnIdle { paneState?.close { closed = true } }
        assertTrue("Minimal motion close must invoke callback immediately", closed)
    }
}
