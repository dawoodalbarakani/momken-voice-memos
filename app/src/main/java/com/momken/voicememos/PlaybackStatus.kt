package com.momken.voicememos

import android.media.MediaPlayer

internal enum class PlaybackStatus {
    IDLE,
    PREPARING,
    READY,
    PLAYING,
    PAUSED,
    ERROR;

    fun canSeek(): Boolean = this == READY || this == PLAYING || this == PAUSED
}


internal fun releaseMediaPlayer(mediaPlayer: MediaPlayer?) {
    if (mediaPlayer == null) return
    runCatching { mediaPlayer.setOnPreparedListener(null) }
    runCatching { mediaPlayer.setOnCompletionListener(null) }
    runCatching { mediaPlayer.setOnErrorListener(null) }
    runCatching { mediaPlayer.release() }
}

internal fun skipPosition(currentPositionMs: Int, durationMs: Int, offsetMs: Long): Int {
    val duration = durationMs.coerceAtLeast(0).toLong()
    return (currentPositionMs.toLong() + offsetMs)
        .coerceIn(0L, duration)
        .toInt()
}
