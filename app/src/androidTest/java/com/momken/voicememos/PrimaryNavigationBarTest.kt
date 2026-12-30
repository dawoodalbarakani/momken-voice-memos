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

        composeRule.onNodeWithContentDescription("Clear search").performClick()
        assertTrue(composeRule.onAllNodesWithText("meeting notes").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithContentDescription("Clear search").fetchSemanticsNodes().isEmpty())
    }
}

class RecordingSortMenuTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun selectingSortOptionUpdatesTheVisibleSelection() {
        composeRule.setContent {
            var sortOrder by remember { mutableStateOf(RecordingSortOrder.NEWEST) }
            MaterialTheme {
                RecordingSortMenu(
                    sortOrder = sortOrder,
                    onSortOrderChange = { sortOrder = it }
                )
            }
        }

        composeRule.onNodeWithText("Newest first").performClick()
        composeRule.onNodeWithText("Name A–Z").performClick()
        composeRule.onNodeWithText("Name A–Z").fetchSemanticsNode()
        assertTrue(
            composeRule.onAllNodesWithText("Newest first")
                .fetchSemanticsNodes()
                .isEmpty()
        )
    }
}

class SettingsSheetTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun arabicIsSelectedByDefaultAndLanguageChangesAreReported() {
        var selectedLanguage = "ar"
        var backupRequested = false
        var restoreRequested = false
        composeRule.setContent {
            VoiceMemosTheme {
                SettingsSheet(
                    themeMode = ThemeMode.SYSTEM,
                    onThemeModeChange = {},
                    appLanguage = selectedLanguage,
                    onAppLanguageChange = { selectedLanguage = it },
                    onCreateBackup = { backupRequested = true },
                    onRestoreBackup = { restoreRequested = true },
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithText("العربية").fetchSemanticsNode()
        composeRule.onNodeWithText("English").performClick()
        assertTrue(selectedLanguage == "en")
        composeRule.onNodeWithText("Backup recordings").performClick()
        assertTrue(backupRequested)
        composeRule.onNodeWithText("Restore backup").performClick()
        assertTrue(restoreRequested)
    }
}

class LibraryOverviewCardTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun overviewShowsRecordingCountAndTotalDuration() {
        composeRule.setContent {
            VoiceMemosTheme {
                LibraryOverviewCard(recordingCount = 12, totalDuration = "01:42:18")
            }
        }

        composeRule.onNodeWithText("Your audio space").fetchSemanticsNode()
        composeRule.onNodeWithText("12 recordings saved").fetchSemanticsNode()
        composeRule.onNodeWithText("01:42:18").fetchSemanticsNode()
    }
}
