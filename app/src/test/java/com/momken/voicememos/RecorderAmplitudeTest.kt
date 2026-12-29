package com.momken.voicememos

import org.junit.Assert.assertEquals
import org.junit.Test

class RecorderAmplitudeTest {
    @Test fun silenceUsesVisibleMinimumHeight() {
        assertEquals(0.04f, normalizeRecorderAmplitude(0), 0.0001f)
    }
    @Test fun fullScaleAmplitudeFillsWaveform() {
        assertEquals(1f, normalizeRecorderAmplitude(32_767), 0.0001f)
    }
    @Test fun negativeAndOversizedValuesAreClamped() {
        assertEquals(0.04f, normalizeRecorderAmplitude(-100), 0.0001f)
        assertEquals(1f, normalizeRecorderAmplitude(40_000), 0.0001f)
    }
    @Test fun squareRootCompressionKeepsQuieterSignalsVisible() {
        assertEquals(kotlin.math.sqrt(8_192f / 32_767f), normalizeRecorderAmplitude(8_192), 0.0001f)
    }
}
