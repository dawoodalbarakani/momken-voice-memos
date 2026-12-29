package com.momken.voicememos

import org.junit.Assert.assertEquals
import org.junit.Test

class RecordingRowPresentationTest {
    @Test
    fun selectionModeHidesManagementActionsForActiveRecordings() {
        assertEquals(false, recordingRowShowsManagementActions(isDeleted = false, isSelectionMode = true))
    }

    @Test
    fun normalLibraryShowsManagementActions() {
        assertEquals(true, recordingRowShowsManagementActions(isDeleted = false, isSelectionMode = false))
    }

    @Test
    fun deletedRecordingsKeepRestoreAndDeleteActionsInSelectionMode() {
        assertEquals(true, recordingRowShowsManagementActions(isDeleted = true, isSelectionMode = true))
    }

    @Test
    fun deletedRecordingRowActionIsDisabled() {
        assertEquals(RecordingRowAction.DISABLED, recordingRowAction(isDeleted = true, isSelectionMode = false, isBatchSelected = false))
    }

    @Test
    fun selectionModeAnnouncesSelectForUnselectedRecording() {
        assertEquals(RecordingRowAction.SELECT, recordingRowAction(isDeleted = false, isSelectionMode = true, isBatchSelected = false))
    }

    @Test
    fun selectionModeAnnouncesDeselectForSelectedRecording() {
        assertEquals(RecordingRowAction.DESELECT, recordingRowAction(isDeleted = false, isSelectionMode = true, isBatchSelected = true))
    }

    @Test
    fun normalLibraryRowAnnouncesPlay() {
        assertEquals(RecordingRowAction.PLAY, recordingRowAction(isDeleted = false, isSelectionMode = false, isBatchSelected = false))
    }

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
    @Test
    fun playbackRowAnnouncesPauseWhenCurrentlyPlaying() {
        assertEquals(RecordingRowPlaybackAction.PAUSE, recordingRowPlaybackAction(isSelected = true, isPlaying = true))
    }

    @Test
    fun playbackRowAnnouncesResumeWhenSelectedButPaused() {
        assertEquals(RecordingRowPlaybackAction.RESUME, recordingRowPlaybackAction(isSelected = true, isPlaying = false))
    }

    @Test
    fun inactiveRowAnnouncesPlay() {
        assertEquals(RecordingRowPlaybackAction.PLAY, recordingRowPlaybackAction(isSelected = false, isPlaying = false))
    }

    @Test
    fun currentPlaybackRowReceivesEmphasisOutsideSelectionMode() {
        assertEquals(true, recordingRowUsesPlaybackEmphasis(isSelected = true, isSelectionMode = false, isDeleted = false))
    }

    @Test
    fun pausedCurrentPlaybackRowKeepsEmphasis() {
        assertEquals(true, recordingRowUsesPlaybackEmphasis(isSelected = true, isSelectionMode = false, isDeleted = false))
    }

    @Test
    fun batchSelectionAndDeletedRowsDoNotUsePlaybackEmphasis() {
        assertEquals(false, recordingRowUsesPlaybackEmphasis(isSelected = true, isSelectionMode = true, isDeleted = false))
        assertEquals(false, recordingRowUsesPlaybackEmphasis(isSelected = true, isSelectionMode = false, isDeleted = true))
        assertEquals(false, recordingRowUsesPlaybackEmphasis(isSelected = false, isSelectionMode = false, isDeleted = false))
    }

}
