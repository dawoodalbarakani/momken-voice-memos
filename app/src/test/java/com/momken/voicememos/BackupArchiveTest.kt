package com.momken.voicememos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Base64
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class BackupArchiveTest {
    @Test
    fun writesAudioAndPortableMetadataWithoutEmbeddingOriginalPaths() {
        val audio = kotlin.io.path.createTempFile(suffix = ".m4a").toFile()
        try {
            audio.writeBytes(byteArrayOf(1, 2, 3, 4))
            audio.setLastModified(123456L)
            val output = ByteArrayOutputStream()

            writeVoiceMemoBackup(
                listOf(BackupRecording(audio, isFavorite = true, isDeleted = false, folderName = "Work")),
                output
            )

            val entries = mutableMapOf<String, ByteArray>()
            ZipInputStream(output.toByteArray().inputStream()).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    entries[entry.name] = zip.readBytes()
                }
            }
            assertTrue(entries.containsKey("audio/000001.m4a"))
            assertTrue(entries["audio/000001.m4a"]!!.contentEquals(byteArrayOf(1, 2, 3, 4)))
            val manifest = entries["manifest.tsv"]!!.toString(Charsets.UTF_8)
            assertTrue(manifest.contains("MOMKEN_VOICE_MEMOS_BACKUP\t1"))
            assertTrue(manifest.contains("\ttrue\tfalse\t123456\t"))
            assertFalse(manifest.contains(audio.absolutePath))
            assertTrue(manifest.contains("V29yaw"))
        } finally {
            audio.delete()
        }
    }

    @Test
    fun readsBackupAndStagesAudioWithMetadataIntact() {
        val audio = kotlin.io.path.createTempFile(suffix = ".m4a").toFile()
        val staging = kotlin.io.path.createTempDirectory().toFile()
        try {
            audio.writeBytes(byteArrayOf(9, 8, 7, 6))
            audio.setLastModified(987654L)
            val output = ByteArrayOutputStream()
            writeVoiceMemoBackup(
                listOf(BackupRecording(audio, isFavorite = true, isDeleted = true, folderName = "Work")),
                output
            )

            val restored = readVoiceMemoBackup(output.toByteArray().inputStream(), staging)

            assertEquals(1, restored.size)
            assertEquals(audio.name, restored.single().originalName)
            assertTrue(restored.single().isFavorite)
            assertTrue(restored.single().isDeleted)
            assertEquals(987654L, restored.single().modifiedAt)
            assertEquals("Work", restored.single().folderName)
            assertTrue(restored.single().stagedFile.readBytes().contentEquals(byteArrayOf(9, 8, 7, 6)))
        } finally {
            audio.delete()
            staging.deleteRecursively()
        }
    }

    @Test
    fun rejectsZipSlipAndDeletesStagingDirectory() {
        val staging = kotlin.io.path.createTempDirectory().toFile()
        val output = ByteArrayOutputStream()
        ZipOutputStream(output).use { zip ->
            zip.putNextEntry(ZipEntry("../escape.m4a"))
            zip.write(byteArrayOf(1))
            zip.closeEntry()
        }

        try {
            readVoiceMemoBackup(output.toByteArray().inputStream(), staging)
            throw AssertionError("Expected invalid archive to be rejected")
        } catch (_: IllegalArgumentException) {
            assertFalse(staging.exists())
        }
    }

    @Test
    fun rejectsManifestThatReferencesMissingAudio() {
        val staging = kotlin.io.path.createTempDirectory().toFile()
        val output = ByteArrayOutputStream()
        val name = Base64.getUrlEncoder().withoutPadding()
            .encodeToString("missing.m4a".toByteArray(Charsets.UTF_8))
        ZipOutputStream(output).use { zip ->
            zip.putNextEntry(ZipEntry("manifest.tsv"))
            zip.write("MOMKEN_VOICE_MEMOS_BACKUP\t1\nrecording\taudio/000001.m4a\t$name\tfalse\tfalse\t1\t\n".toByteArray())
            zip.closeEntry()
        }

        try {
            readVoiceMemoBackup(output.toByteArray().inputStream(), staging)
            throw AssertionError("Expected incomplete archive to be rejected")
        } catch (_: IllegalStateException) {
            assertFalse(staging.exists())
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun refusesBackupWhenAnyRecordingIsUnavailable() {
        writeVoiceMemoBackup(
            listOf(BackupRecording(File("missing-voice-memo.m4a"), false, false, null)),
            ByteArrayOutputStream()
        )
    }
}
