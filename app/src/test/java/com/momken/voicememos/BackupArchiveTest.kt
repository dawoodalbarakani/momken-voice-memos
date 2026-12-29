package com.momken.voicememos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream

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

    @Test(expected = IllegalArgumentException::class)
    fun refusesBackupWhenAnyRecordingIsUnavailable() {
        writeVoiceMemoBackup(
            listOf(BackupRecording(java.io.File("missing-voice-memo.m4a"), false, false, null)),
            ByteArrayOutputStream()
        )
    }
}
