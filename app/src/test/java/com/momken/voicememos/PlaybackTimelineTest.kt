package com.momken.voicememos

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackTimelineTest {
    @Test
    fun mapsTrackCoordinatesToPlaybackTime() {
        assertEquals(0L, timelinePositionMs(0f, 100f, 60_000L))
        assertEquals(30_000L, timelinePositionMs(50f, 100f, 60_000L))
        assertEquals(60_000L, timelinePositionMs(100f, 100f, 60_000L))
    }

    @Test
    fun clampsCoordinatesOutsideTrack() {
        assertEquals(0L, timelinePositionMs(-10f, 100f, 60_000L))
        assertEquals(60_000L, timelinePositionMs(120f, 100f, 60_000L))
    }

    @Test
    fun invalidDimensionsAndNonFiniteCoordinatesReturnZero() {
        assertEquals(0L, timelinePositionMs(10f, 0f, 60_000L))
        assertEquals(0L, timelinePositionMs(10f, 100f, 0L))
        assertEquals(0L, timelinePositionMs(Float.NaN, 100f, 60_000L))
    }
}
