package com.momken.voicememos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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

    @Test fun migratesLegacyFavoriteNamesToEveryMatchingAbsolutePath() {
        val active = java.io.File("/data/app/recordings/Meeting.m4a")
        val trashed = java.io.File("/data/app/trash/Meeting.m4a")
        val other = java.io.File("/data/app/recordings/Idea.m4a")

        assertEquals(
            setOf(active.absolutePath, trashed.absolutePath, "orphaned.m4a"),
            migrateFavoriteKeys(setOf("Meeting.m4a", "orphaned.m4a"), listOf(active, trashed, other))
        )
    }

    @Test fun movesOnlyTheMatchingFavoritePathWhenFilesShareAName() {
        val active = java.io.File("/data/app/recordings/Meeting.m4a")
        val trashed = java.io.File("/data/app/trash/Meeting.m4a")
        val restored = java.io.File("/data/app/recordings/Meeting (2).m4a")

        assertEquals(
            setOf(trashed.absolutePath, restored.absolutePath),
            favoriteKeysAfterMove(setOf(active.absolutePath, trashed.absolutePath), active, restored)
        )
    }

    @Test fun removesOnlyTheDeletedRecordingFavoritePath() {
        val active = java.io.File("/data/app/recordings/Meeting.m4a")
        val trashed = java.io.File("/data/app/trash/Meeting.m4a")

        assertEquals(
            setOf(active.absolutePath),
            favoriteKeysAfterDelete(setOf(active.absolutePath, trashed.absolutePath), trashed)
        )
    }

    @Test
    fun sortsRecordingsByNameAndDuration() {
        val zulu = Recording(java.io.File("/tmp/Zulu.m4a"), 30)
        val alpha = Recording(java.io.File("/tmp/alpha.m4a"), 90)

        assertEquals(
            listOf("alpha", "Zulu"),
            sortRecordings(listOf(zulu, alpha), RecordingSortOrder.NAME_ASC).map { it.title }
        )
        assertEquals(
            listOf("alpha", "Zulu"),
            sortRecordings(listOf(zulu, alpha), RecordingSortOrder.DURATION_DESC).map { it.title }
        )
    }

    @Test
    fun sortsRecordingsNewestFirstAndOldestFirst() {
        val oldestFile = java.io.File.createTempFile("old", ".m4a")
        val newestFile = java.io.File.createTempFile("new", ".m4a")
        try {
            oldestFile.setLastModified(1_000L)
            newestFile.setLastModified(2_000L)
            val oldest = Recording(oldestFile, 10)
            val newest = Recording(newestFile, 20)

            assertEquals(
                listOf(newest, oldest),
                sortRecordings(listOf(oldest, newest), RecordingSortOrder.NEWEST)
            )
            assertEquals(
                listOf(oldest, newest),
                sortRecordings(listOf(newest, oldest), RecordingSortOrder.OLDEST)
            )
        } finally {
            oldestFile.delete()
            newestFile.delete()
        }
    }
    @Test
    fun validatesTrimRangesAgainstRecordingDuration() {
        assertTrue(isValidTrimRange(1_000L, 5_000L, 10_000L))
        assertFalse(isValidTrimRange(-1L, 5_000L, 10_000L))
        assertFalse(isValidTrimRange(5_000L, 5_000L, 10_000L))
        assertFalse(isValidTrimRange(6_000L, 5_000L, 10_000L))
        assertFalse(isValidTrimRange(1_000L, 11_000L, 10_000L))
        assertFalse(isValidTrimRange(0L, 1_000L, 0L))
    }
    @Test
    fun sharingRequiresAnExistingReadableNonDeletedRecording() {
        val file = java.io.File.createTempFile("share", ".m4a")
        try {
            assertTrue(canShareRecording(Recording(file, 5)))
            assertFalse(canShareRecording(Recording(file, 5, isDeleted = true)))
            assertFalse(canShareRecording(Recording(java.io.File(file.parentFile, "missing.m4a"), 5)))
        } finally {
            file.delete()
        }
    }
    @Test
    fun replacesRecordingOnlyAfterNewFileIsReadyAndRemovesBackupOnSuccess() {
        val original = java.io.File.createTempFile("original", ".m4a")
        val replacement = java.io.File(original.parentFile, "replacement.m4a")
        val backup = java.io.File(original.parentFile, "original.backup")
        try {
            original.writeText("original audio")
            replacement.writeText("trimmed audio")

            val result = replaceFileWithRollback(original, replacement, backup)

            assertEquals(FileReplaceResult(replaced = true, originalRestored = true), result)
            assertEquals("trimmed audio", original.readText())
            assertFalse(backup.exists())
        } finally {
            original.delete()
            replacement.delete()
            backup.delete()
        }
    }

    @Test
    fun restoresOriginalWhenReplacementMoveFails() {
        val original = java.io.File.createTempFile("original", ".m4a")
        val missingReplacement = java.io.File(original.parentFile, "missing-replacement.m4a")
        val backup = java.io.File(original.parentFile, "original.backup")
        try {
            original.writeText("original audio")

            val result = replaceFileWithRollback(original, missingReplacement, backup)

            assertEquals(FileReplaceResult(replaced = false, originalRestored = true), result)
            assertEquals("original audio", original.readText())
            assertFalse(backup.exists())
        } finally {
            original.delete()
            backup.delete()
        }
    }
    @Test
    fun duplicateCopiesAudioWithoutChangingTheOriginal() {
        val source = java.io.File.createTempFile("voice-memo", ".m4a")
        val duplicate = java.io.File(source.parentFile, "voice-memo-copy.m4a")
        try {
            source.writeBytes(byteArrayOf(0, 1, 2, 3, 4, 5))
            source.setLastModified(1_700_000_000_000L)

            assertTrue(copyRecordingFile(source, duplicate))
            assertEquals(source.readBytes().toList(), duplicate.readBytes().toList())
            assertEquals(source.lastModified(), duplicate.lastModified())
            assertTrue(source.exists())
        } finally {
            source.delete()
            duplicate.delete()
        }
    }

    @Test
    fun duplicateDoesNotOverwriteAnExistingDestination() {
        val source = java.io.File.createTempFile("voice-memo", ".m4a")
        val duplicate = java.io.File(source.parentFile, "voice-memo-copy.m4a")
        try {
            source.writeText("original")
            duplicate.writeText("existing")

            assertFalse(copyRecordingFile(source, duplicate))
            assertEquals("original", source.readText())
            assertEquals("existing", duplicate.readText())
        } finally {
            source.delete()
            duplicate.delete()
        }
    }

    @Test
    fun batchShareFiltersDeletedAndUnavailableFiles() {
        val available = java.io.File.createTempFile("available", ".m4a")
        try {
            val recordings = listOf(
                Recording(available, 5),
                Recording(available, 5, isDeleted = true),
                Recording(java.io.File(available.parentFile, "missing-batch.m4a"), 5)
            )
            assertEquals(listOf(recordings.first()), shareableRecordings(recordings))
        } finally {
            available.delete()
        }
    }
}
