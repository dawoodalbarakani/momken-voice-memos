package com.momken.voicememos

import kotlin.math.sqrt

internal fun normalizeRecorderAmplitude(amplitude: Int): Float {
    val linear = (amplitude.coerceIn(0, 32_767) / 32_767f).coerceIn(0f, 1f)
    return sqrt(linear).coerceIn(0.04f, 1f)
}
