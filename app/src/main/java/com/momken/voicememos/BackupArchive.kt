package com.momken.voicememos

import java.io.File
import java.io.OutputStream
import java.util.Base64
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

internal data class BackupRecording(
    val file: File,
    val isFavorite: Boolean,
    val isDeleted: Boolean,
    val folderName: String?
)

/**
 * Writes a streaming, versioned ZIP backup. Audio bytes are never loaded into memory
 * as a whole; archive entry names are generated locally and never derived from paths.
 */
internal fun writeVoiceMemoBackup(
    recordings: List<BackupRecording>,
    output: OutputStream
) {
    val valid = recordings.filter { it.file.isFile && it.file.canRead() }
    require(valid.size == recordings.size) { "One or more recordings are unavailable" }

    val zip = ZipOutputStream(output, Charsets.UTF_8)
    val manifest = buildString {
        appendLine("MOMKEN_VOICE_MEMOS_BACKUP\t1")
        valid.forEachIndexed { index, item ->
            val entryName = "audio/%06d.m4a".format(index + 1)
            zip.putNextEntry(ZipEntry(entryName))
            item.file.inputStream().buffered().use { input -> input.copyTo(zip) }
            zip.closeEntry()

            append("recording\t")
            append(entryName)
            append('\t')
            append(encode(item.file.name))
            append('\t')
            append(item.isFavorite)
            append('\t')
            append(item.isDeleted)
            append('\t')
            append(item.file.lastModified())
            append('\t')
            append(encode(item.folderName.orEmpty()))
            append('\n')
        }
    }
    zip.putNextEntry(ZipEntry("manifest.tsv"))
    zip.write(manifest.toByteArray(Charsets.UTF_8))
    zip.closeEntry()
    zip.finish()
    zip.flush()
}

private fun encode(value: String): String =
    Base64.getUrlEncoder().withoutPadding().encodeToString(value.toByteArray(Charsets.UTF_8))
