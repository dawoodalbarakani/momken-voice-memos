package com.momken.voicememos

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class PrimaryNavigationBarTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun selectedDestinationIsExposedToAccessibility() {
        composeRule.setContent {
            MaterialTheme {
                PrimaryNavigationBar(selectedDestination = "recordings", onDestinationSelected = {})
            }
        }

        composeRule.onNodeWithText("Recordings").assertIsSelected()
        composeRule.onNodeWithText("Search").assertExists()
    }

    @Test
    fun selectingSearchReportsTheRequestedDestination() {
        var selectedDestination = "recordings"
        composeRule.setContent {
            MaterialTheme {
                PrimaryNavigationBar(
                    selectedDestination = selectedDestination,
                    onDestinationSelected = { selectedDestination = it }
                )
            }
        }

        composeRule.onNodeWithText("Search").performClick()
        composeRule.runOnIdle {
            assertEquals("search", selectedDestination)
        }
    }
}
