package com.momken.voicememos

import androidx.media3.common.Player

internal fun servicePlaybackStatus(
    playbackState: Int,
    isPlaying: Boolean,
    current: PlaybackStatus
): PlaybackStatus = when {
    playbackState == Player.STATE_BUFFERING -> PlaybackStatus.PREPARING
    playbackState == Player.STATE_ENDED -> PlaybackStatus.IDLE
    playbackState == Player.STATE_READY && isPlaying -> PlaybackStatus.PLAYING
    playbackState == Player.STATE_READY -> PlaybackStatus.PAUSED
    else -> current
}
