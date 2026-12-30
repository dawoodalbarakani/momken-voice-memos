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
    val current = currentPositionMs.toLong()
    val target = when {
        offsetMs > 0 && current > Long.MAX_VALUE - offsetMs -> Long.MAX_VALUE
        offsetMs < 0 && current < Long.MIN_VALUE - offsetMs -> Long.MIN_VALUE
        else -> current + offsetMs
    }
    val duration = durationMs.coerceAtLeast(0).toLong()
    return target.coerceIn(0L, duration).toInt()
}
