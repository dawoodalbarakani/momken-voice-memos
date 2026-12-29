package com.momken.voicememos

import org.junit.Assert.assertEquals
import org.junit.Test

class RecordingRepositoryTest {
    @Test fun formatsDurationWithoutNegativeValues() {
        assertEquals("00:00", formatDuration(0))
        assertEquals("01:05", formatDuration(65))
        assertEquals("00:00", formatDuration(-8))
    }
}
