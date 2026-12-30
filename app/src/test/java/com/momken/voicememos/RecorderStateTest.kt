package com.momken.voicememos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Test

class RecorderStateTest {
    @Test fun waveformHistoryRetainsOnlyTheNewestSamples() {
        val samples = (0 until 64).map { it.toFloat() }

        val updated = appendBoundedWaveformSample(samples, 64f, 64)

        assertEquals(64, updated.size)
        assertEquals(1f, updated.first(), 0f)
        assertEquals(64f, updated.last(), 0f)
    }

    @Test fun waveformAppendDoesNotMutateThePublishedSnapshot() {
        val samples = listOf(0.1f, 0.2f, 0.3f)

        val updated = appendBoundedWaveformSample(samples, 0.4f, 64)

        assertEquals(listOf(0.1f, 0.2f, 0.3f), samples)
        assertNotSame(samples, updated)
        assertEquals(listOf(0.1f, 0.2f, 0.3f, 0.4f), updated)
    }

    @Test fun waveformHistorySupportsSmallWindows() {
        assertEquals(
            listOf(3f, 4f),
            appendBoundedWaveformSample(listOf(1f, 2f, 3f), 4f, 2)
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun waveformHistoryRejectsAnEmptyCapacity() {
        appendBoundedWaveformSample(emptyList(), 0.5f, 0)
    }
}
