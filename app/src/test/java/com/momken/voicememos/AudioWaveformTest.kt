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

    @Test fun estimatesFrameCountUsingTheDecoderSampleRate() {
        assertEquals(48_000L, waveformEstimatedFrameCount(1_000_000L, 48_000))
        assertEquals(44_100L, waveformEstimatedFrameCount(1_000_000L, 44_100))
    }

    @Test fun frameCountNeverBecomesZeroForShortOrUnknownDurations() {
        assertEquals(1L, waveformEstimatedFrameCount(0L, 48_000))
        assertEquals(1L, waveformEstimatedFrameCount(1L, 8_000))
    }

    @Test fun nonFinitePeaksFallBackToVisibleSilenceFloor() {
        assertEquals(0.035f, normalizeWaveformPeak(Float.NaN), 0.0001f)
        assertEquals(0.035f, normalizeWaveformPeak(Float.POSITIVE_INFINITY), 0.0001f)
    }
}
