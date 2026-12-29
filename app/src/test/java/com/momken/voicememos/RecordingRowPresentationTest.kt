package com.momken.voicememos

import org.junit.Assert.assertEquals
import org.junit.Test

class RecordingRowPresentationTest {
    @Test
    fun selectionModeShowsCheckedIconForBatchSelectedRecording() {
        assertEquals(
            RecordingRowIconState.SELECTED,
            recordingRowIconState(
                isSelectionMode = true,
                isDeleted = false,
                isBatchSelected = true,
                isSelected = false,
                isPlaying = false
            )
        )
    }

    @Test
    fun selectionModeShowsEmptyCircleForUnselectedRecording() {
        assertEquals(
            RecordingRowIconState.SELECTABLE,
            recordingRowIconState(
                isSelectionMode = true,
                isDeleted = false,
                isBatchSelected = false,
                isSelected = false,
                isPlaying = false
            )
        )
    }

    @Test
    fun playingRecordingShowsPauseIcon() {
        assertEquals(
            RecordingRowIconState.PAUSE,
            recordingRowIconState(
                isSelectionMode = false,
                isDeleted = false,
                isBatchSelected = false,
                isSelected = true,
                isPlaying = true
            )
        )
    }

    @Test
    fun inactiveOrDeletedRecordingShowsPlayIcon() {
        assertEquals(
            RecordingRowIconState.PLAY,
            recordingRowIconState(
                isSelectionMode = true,
                isDeleted = true,
                isBatchSelected = false,
                isSelected = true,
                isPlaying = false
            )
        )
    }
}
