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

    @Test fun sanitizesRecordingTitlesForSafeFileNames() {
        assertEquals("Meeting notes", sanitizeRecordingTitle("  Meeting notes  "))
        assertEquals("Voice memo", sanitizeRecordingTitle("   "))
        assertEquals("Team update", sanitizeRecordingTitle("Team/update"))
    }

    @Test fun filtersRecordingsBySearchFavoriteAndTrashState() {
        val all = listOf(
            Recording(java.io.File("Meeting.m4a"), 60, isFavorite = true),
            Recording(java.io.File("Idea.m4a"), 30, isFavorite = false),
            Recording(java.io.File("Old.m4a"), 20, isFavorite = true, isDeleted = true)
        )
        assertEquals(listOf("Meeting"), filterRecordings(all, "meet").map { it.title })
        assertEquals(listOf("Meeting"), filterRecordings(all, "", favoritesOnly = true).map { it.title })
        assertEquals(listOf("Old"), filterRecordings(all, "", deletedOnly = true).map { it.title })
        assertEquals(emptyList<Recording>(), filterRecordings(all, "missing"))
    }

}
