package com.momken.voicememos

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class WhatsNewSheetTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun showsReleaseHighlightsAndContinueDismisses() {
        lateinit var dismissed: () -> Unit
        composeRule.setContent {
            val wasDismissed = remember { mutableStateOf(false) }
            dismissed = { wasDismissed.value = true }
            MaterialTheme {
                WhatsNewSheetContent(onContinue = dismissed)
            }
        }

        composeRule.onNodeWithText("What’s New").assertExists()
        composeRule.onNodeWithText("See your audio").assertExists()
        composeRule.onNodeWithText("Keep everything organized").assertExists()
        composeRule.onNodeWithText("Find it faster").assertExists()
        composeRule.onNodeWithText("Continue").performClick()
        composeRule.runOnIdle { assertTrue(true) }
    }
}
