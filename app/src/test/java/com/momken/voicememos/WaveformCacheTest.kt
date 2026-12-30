package com.momken.voicememos

import java.io.File
import org.junit.Assert.assertEquals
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

    @Test fun cachePruningRemovesEntriesForMissingRecordings() {
        val entries = listOf(
            WaveformCacheEntry("kept.wave", 300L),
            WaveformCacheEntry("orphan.wave", 200L)
        )
        assertEquals(setOf("orphan.wave"), waveformCacheNamesToEvict(entries, setOf("kept.wave"), 128))
    }

    @Test fun cachePruningEvictsOldestEntriesWhenOverLimit() {
        val entries = listOf(
            WaveformCacheEntry("new.wave", 300L),
            WaveformCacheEntry("old.wave", 100L),
            WaveformCacheEntry("middle.wave", 200L)
        )
        assertEquals(setOf("old.wave"), waveformCacheNamesToEvict(entries, setOf("new.wave", "old.wave", "middle.wave"), 2))
    }

    @Test fun cachePruningDoesNotEvictEntriesWithinLimit() {
        val entries = listOf(WaveformCacheEntry("one.wave", 100L))
        assertEquals(emptySet<String>(), waveformCacheNamesToEvict(entries, setOf("one.wave"), 128))
    }

    @Test fun atomicCacheReplacementReplacesAnExistingEntry() {
        val directory = kotlin.io.path.createTempDirectory("waveform-cache-test").toFile()
        val destination = File(directory, "recording.wave")
        val temporary = File(directory, "recording-new.wave.tmp")
        try {
            destination.writeText("old-cache")
            temporary.writeText("new-cache")

            assertTrue(replaceWaveformCacheFile(temporary, destination))

            assertEquals("new-cache", destination.readText())
            assertFalse(temporary.exists())
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test fun cacheReplacementDoesNotDeleteThePreviousEntryWhenSourceIsMissing() {
        val directory = kotlin.io.path.createTempDirectory("waveform-cache-test").toFile()
        val destination = File(directory, "recording.wave")
        val missingTemporary = File(directory, "missing.wave.tmp")
        try {
            destination.writeText("valid-cache")

            assertFalse(replaceWaveformCacheFile(missingTemporary, destination))

            assertEquals("valid-cache", destination.readText())
        } finally {
            directory.deleteRecursively()
        }
    }
}
