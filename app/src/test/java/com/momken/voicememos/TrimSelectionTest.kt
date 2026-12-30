package com.momken.voicememos

import org.junit.Assert.assertEquals
import org.junit.Test

class TrimSelectionTest {
    @Test
    fun mapsTrimBoundsToWaveformFractions() {
        assertEquals(0.25f to 0.75f, trimSelectionFractions(2_500f, 7_500f, 10_000f))
    }

    @Test
    fun clampsTrimBoundsToRecordingDuration() {
        assertEquals(0f to 1f, trimSelectionFractions(-500f, 12_000f, 10_000f))
    }

    @Test
    fun keepsEndAtOrAfterStartWhenBoundsAreReversed() {
        assertEquals(0.6f to 0.6f, trimSelectionFractions(6_000f, 2_000f, 10_000f))
    }

    @Test
    fun handlesZeroDurationWithoutDivisionByZero() {
        assertEquals(0f to 0f, trimSelectionFractions(0f, 0f, 0f))
    }
}
