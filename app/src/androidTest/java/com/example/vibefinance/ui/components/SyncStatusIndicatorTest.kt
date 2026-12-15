package com.example.vibefinance.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import org.junit.Rule
import org.junit.Test

class SyncStatusIndicatorTest {
    @get:Rule val rule = createComposeRule()

    @Test
    fun transitionsFromLoadingIndicatorToCloudDone() {
        var syncing by mutableStateOf(true)
        rule.setContent {
            MaterialTheme {
                SyncStatusIndicator(
                    isSyncing = syncing,
                    contentDescription = "Cloud Sync"
                )
            }
        }
        rule.onNodeWithTag("SyncStatusLoading").assertIsDisplayed()
        rule.onAllNodesWithTag("SyncStatusCloudDone").fetchSemanticsNodes().let {
            org.junit.Assert.assertTrue(it.isEmpty())
        }

        syncing = false
        rule.waitUntil(5_000) {
            rule.onAllNodesWithTag("SyncStatusCloudDone").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithTag("SyncStatusCloudDone").assertIsDisplayed()
    }
}
