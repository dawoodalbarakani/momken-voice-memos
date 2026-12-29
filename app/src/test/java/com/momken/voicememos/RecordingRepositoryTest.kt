package com.momken.voicememos

import org.junit.Assert.assertEquals
import org.junit.Test

class RecordingRepositoryTest {
    @Test fun formatsShortDurationsAsMinutesAndSeconds() {
        assertEquals("00:00", formatDuration(0))
        assertEquals("01:05", formatDuration(65))
        assertEquals("59:59", formatDuration(3599))
    }

    @Test fun formatsLongDurationsWithHours() {
        assertEquals("1:00:00", formatDuration(3600))
        assertEquals("1:01:01", formatDuration(3661))
    }

    @Test fun clampsNegativeDurationsToZero() {
        assertEquals("00:00", formatDuration(-8))
    }
}
