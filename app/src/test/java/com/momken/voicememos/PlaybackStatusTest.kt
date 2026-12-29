package com.momken.voicememos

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
}
