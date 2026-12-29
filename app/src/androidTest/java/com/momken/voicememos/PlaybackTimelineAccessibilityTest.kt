package com.momken.voicememos

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
import org.junit.Rule
import org.junit.Test

class PlaybackTimelineAccessibilityTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun announcesCurrentAndTotalTimeAndKeepsAccessibleSeeking() {
        composeRule.setContent {
            var positionMs by remember { mutableLongStateOf(42_000L) }
            MaterialTheme {
                PlaybackTimeline(
                    positionMs = positionMs,
                    durationMs = 125_000L,
                    waveformSamples = emptyList(),
                    enabled = true,
                    onPositionChange = { positionMs = it },
                    onSeekFinished = {}
                )
            }
        }

        composeRule.onNodeWithContentDescription("Playback position 00:42 of 02:05").assertExists()
        composeRule.onNodeWithContentDescription("Playback position 00:42 of 02:05")
            .performSemanticsAction(SemanticsActions.SetProgress) { setProgress -> setProgress(0.5f) }
        composeRule.onNodeWithContentDescription("Playback position 01:02 of 02:05").assertExists()
    }
}
