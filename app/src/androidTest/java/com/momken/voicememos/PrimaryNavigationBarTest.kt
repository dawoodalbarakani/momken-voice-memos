package com.momken.voicememos

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertTrue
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
        composeRule.onNodeWithText("Search").fetchSemanticsNode()
    }

    @Test
    fun selectingSearchReportsTheRequestedDestination() {
        composeRule.setContent {
            var selectedDestination by remember { mutableStateOf("recordings") }
            MaterialTheme {
                PrimaryNavigationBar(
                    selectedDestination = selectedDestination,
                    onDestinationSelected = { selectedDestination = it }
                )
            }
        }

        composeRule.onNodeWithText("Recordings").assertIsSelected()
        composeRule.onNodeWithText("Search").performClick()
        composeRule.onNodeWithText("Search").assertIsSelected()
        composeRule.onNodeWithText("Recordings").assertIsNotSelected()
    }
}

 
class RecordingSearchFieldTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun clearActionAppearsOnlyWhenQueryHasTextAndClearsIt() {
        composeRule.setContent {
            var query by remember { mutableStateOf("meeting notes") }
            MaterialTheme {
                RecordingSearchField(query = query, onQueryChange = { query = it })
            }
        }

        composeRule.onNodeWithContentDescription("Clear search").fetchSemanticsNode().performClick()
        assertTrue(composeRule.onAllNodesWithText("meeting notes").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithContentDescription("Clear search").fetchSemanticsNodes().isEmpty())
    }
}
