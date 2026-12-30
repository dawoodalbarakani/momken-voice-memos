package com.momken.voicememos

import androidx.media3.common.Player
import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackStatePolicyTest {
    @Test
    fun bufferingMapsToPreparing() {
        assertEquals(
            PlaybackStatus.PREPARING,
            servicePlaybackStatus(Player.STATE_BUFFERING, false, PlaybackStatus.IDLE)
        )
    }

    @Test
    fun readyStateReflectsWhetherAudioIsActuallyPlaying() {
        assertEquals(
            PlaybackStatus.PLAYING,
            servicePlaybackStatus(Player.STATE_READY, true, PlaybackStatus.PREPARING)
        )
        assertEquals(
            PlaybackStatus.PAUSED,
            servicePlaybackStatus(Player.STATE_READY, false, PlaybackStatus.PLAYING)
        )
    }

    @Test
    fun endedStateReturnsToIdle() {
        assertEquals(
            PlaybackStatus.IDLE,
            servicePlaybackStatus(Player.STATE_ENDED, false, PlaybackStatus.PLAYING)
        )
    }

    @Test
    fun idleStatePreservesCurrentStateUntilControllerPublishesMediaChange() {
        assertEquals(
            PlaybackStatus.PREPARING,
            servicePlaybackStatus(Player.STATE_IDLE, false, PlaybackStatus.PREPARING)
        )
    }
}
