package com.momken.voicememos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackStatusTest {
    @Test
    fun seekingIsAvailableOnlyAfterPreparation() {
        assertFalse(PlaybackStatus.IDLE.canSeek())
        assertFalse(PlaybackStatus.PREPARING.canSeek())
        assertTrue(PlaybackStatus.READY.canSeek())
        assertTrue(PlaybackStatus.PLAYING.canSeek())
        assertTrue(PlaybackStatus.PAUSED.canSeek())
        assertFalse(PlaybackStatus.ERROR.canSeek())
    }
    @Test
    fun skipPositionClampsForwardAndBackwardWithinTrackBounds() {
        assertEquals(25_000, skipPosition(10_000, 60_000, 15_000))
        assertEquals(60_000, skipPosition(55_000, 60_000, 15_000))
        assertEquals(0, skipPosition(10_000, 60_000, -15_000))
    }

    @Test
    fun skipPositionHandlesInvalidDurationAndLargeOffsets() {
        assertEquals(0, skipPosition(10_000, -1, 15_000))
        assertEquals(Int.MAX_VALUE, skipPosition(Int.MAX_VALUE, Int.MAX_VALUE, Long.MAX_VALUE))
    }
    @Test
    fun mediaSessionPhaseReflectsPlaybackLifecycle() {
        assertEquals(MediaSessionPhase.INACTIVE, mediaSessionPhase(PlaybackStatus.IDLE))
        assertEquals(MediaSessionPhase.BUFFERING, mediaSessionPhase(PlaybackStatus.PREPARING))
        assertEquals(MediaSessionPhase.PLAYING, mediaSessionPhase(PlaybackStatus.PLAYING))
        assertEquals(MediaSessionPhase.PAUSED, mediaSessionPhase(PlaybackStatus.PAUSED))
        assertEquals(MediaSessionPhase.PAUSED, mediaSessionPhase(PlaybackStatus.READY))
        assertEquals(MediaSessionPhase.INACTIVE, mediaSessionPhase(PlaybackStatus.ERROR))
    }
}
