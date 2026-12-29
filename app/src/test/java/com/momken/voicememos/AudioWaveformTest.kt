package com.momken.voicememos

import org.junit.Assert.assertEquals
import org.junit.Test

class AudioWaveformTest {
    @Test fun mapsFramesAcrossEnvelopeBuckets() {
        assertEquals(0, waveformBucketIndex(0, 100, 10))
        assertEquals(4, waveformBucketIndex(49, 100, 10))
        assertEquals(9, waveformBucketIndex(99, 100, 10))
        assertEquals(9, waveformBucketIndex(150, 100, 10))
    }

    @Test fun keepsPeakEnvelopeWithinValidRange() {
        assertEquals(0.035f, normalizeWaveformPeak(0f), 0.0001f)
        assertEquals(1f, normalizeWaveformPeak(1f), 0.0001f)
        assertEquals(1f, normalizeWaveformPeak(4f), 0.0001f)
        assertEquals(0.5f, normalizeWaveformPeak(0.25f), 0.0001f)
    }
}
