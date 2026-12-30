package com.momken.voicememos

internal fun timelinePositionMs(x: Float, width: Float, durationMs: Long): Long {
    if (width <= 0f || durationMs <= 0L || !x.isFinite()) return 0L
    val fraction = (x / width).coerceIn(0f, 1f)
    return (fraction * durationMs).toLong().coerceIn(0L, durationMs)
}
