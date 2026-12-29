package com.momken.voicememos

internal enum class PlaybackStatus {
    IDLE,
    PREPARING,
    READY,
    PLAYING,
    PAUSED,
    ERROR;

    fun canSeek(): Boolean = this == READY || this == PLAYING || this == PAUSED
}
