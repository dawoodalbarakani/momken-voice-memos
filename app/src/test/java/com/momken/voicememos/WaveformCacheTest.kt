package com.momken.voicememos

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WaveformCacheTest {
    @Test fun cacheMatchesSameAudioFileAndEnvelopeSize() {
        val file = File("/recordings/meeting.m4a")
        val identity = WaveformCacheIdentity(file.path, 12_000L, 100L, 180)
        assertTrue(identity.matches(file.path, 12_000L, 100L, 180))
    }

    @Test fun changedAudioSizeInvalidatesCache() {
        val file = File("/recordings/meeting.m4a")
        val identity = WaveformCacheIdentity(file.path, 12_000L, 100L, 180)
        assertFalse(identity.matches(file.path, 12_001L, 100L, 180))
    }

    @Test fun changedTimestampInvalidatesCache() {
        val file = File("/recordings/meeting.m4a")
        val identity = WaveformCacheIdentity(file.path, 12_000L, 100L, 180)
        assertFalse(identity.matches(file.path, 12_000L, 101L, 180))
    }

    @Test fun changedBucketCountInvalidatesCache() {
        val file = File("/recordings/meeting.m4a")
        val identity = WaveformCacheIdentity(file.path, 12_000L, 100L, 180)
        assertFalse(identity.matches(file.path, 12_000L, 100L, 120))
    }
}
