package com.momken.voicememos

import org.junit.Assert.assertEquals
import org.junit.Test

class FolderRepositoryTest {
    @Test
    fun sanitizesFolderNamesAndProvidesFallbackForBlankInput() {
        assertEquals("Team notes", sanitizeFolderName(" Team/notes "))
        assertEquals("New folder", sanitizeFolderName("   "))
    }

    @Test
    fun movesOnlyTheMatchingRecordingFolderAssignment() {
        val assignments = mapOf("/recordings/a.m4a" to "Work", "/recordings/b.m4a" to "Personal")
        assertEquals(
            mapOf("/recordings/a-renamed.m4a" to "Work", "/recordings/b.m4a" to "Personal"),
            folderAssignmentsAfterMove(assignments, "/recordings/a.m4a", "/recordings/a-renamed.m4a")
        )
    }

    @Test
    fun renamingFolderUpdatesOnlyAssignmentsForThatFolder() {
        val assignments = mapOf("/a.m4a" to "Work", "/b.m4a" to "Personal")
        assertEquals(
            mapOf("/a.m4a" to "Projects", "/b.m4a" to "Personal"),
            folderAssignmentsAfterRename(assignments, "Work", "Projects")
        )
    }

    @Test
    fun deletingFolderUnassignsItsRecordingsButPreservesOtherFolders() {
        val assignments = mapOf("/a.m4a" to "Work", "/b.m4a" to "Personal")
        assertEquals(
            mapOf("/b.m4a" to "Personal"),
            folderAssignmentsAfterDelete(assignments, "Work")
        )
    }
}
