package com.momken.voicememos

import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.Base64
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

internal data class BackupRecording(
    val file: File,
    val isFavorite: Boolean,
    val isDeleted: Boolean,
    val folderName: String?
)

internal data class RestoredBackupRecording(
    val stagedFile: File,
    val originalName: String,
    val isFavorite: Boolean,
    val isDeleted: Boolean,
    val modifiedAt: Long,
    val folderName: String?
)

internal object BackupArchiveLimits {
    const val MAX_RECORDINGS = 5_000
    const val MAX_MANIFEST_BYTES = 4 * 1024 * 1024
    const val MAX_RECORDING_BYTES = 512L * 1024 * 1024
    const val MAX_TOTAL_AUDIO_BYTES = 2L * 1024 * 1024 * 1024
}

/**
 * Writes a streaming, versioned ZIP backup. Audio bytes are never loaded into memory
 * as a whole; archive entry names are generated locally and never derived from paths.
 */
internal fun writeVoiceMemoBackup(
    recordings: List<BackupRecording>,
    output: OutputStream
) {
    require(recordings.size <= BackupArchiveLimits.MAX_RECORDINGS) { "Too many recordings" }
    val valid = recordings.filter { it.file.isFile && it.file.canRead() }
    require(valid.size == recordings.size) { "One or more recordings are unavailable" }
    var totalAudioBytes = 0L
    valid.forEach { item ->
        val size = item.file.length()
        require(size in 1..BackupArchiveLimits.MAX_RECORDING_BYTES) { "A recording has an unsupported size" }
        require(size <= BackupArchiveLimits.MAX_TOTAL_AUDIO_BYTES - totalAudioBytes) {
            "Backup audio exceeds the allowed size"
        }
        totalAudioBytes += size
    }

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
    require(manifest.toByteArray(Charsets.UTF_8).size <= BackupArchiveLimits.MAX_MANIFEST_BYTES) {
        "Backup manifest is too large"
    }
    zip.putNextEntry(ZipEntry("manifest.tsv"))
    zip.write(manifest.toByteArray(Charsets.UTF_8))
    zip.closeEntry()
    zip.finish()
    zip.flush()
}

/**
 * Extracts only generated audio entry names into a private staging directory.
 * The manifest is validated in full before the caller can import any recording.
 */
internal fun readVoiceMemoBackup(input: InputStream, stagingDirectory: File): List<RestoredBackupRecording> {
    require(stagingDirectory.mkdirs() || stagingDirectory.isDirectory) { "Unable to create staging directory" }
    val extracted = linkedMapOf<String, File>()
    var totalAudioBytes = 0L
    var manifestBytes: ByteArray? = null

    try {
        ZipInputStream(input.buffered(), Charsets.UTF_8).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                require(!entry.isDirectory) { "Directories are not allowed in this backup" }
                when {
                    entry.name == "manifest.tsv" -> {
                        require(manifestBytes == null) { "Duplicate backup manifest" }
                        manifestBytes = zip.readBounded(BackupArchiveLimits.MAX_MANIFEST_BYTES.toLong())
                    }
                    AUDIO_ENTRY.matches(entry.name) -> {
                        require(entry.name !in extracted) { "Duplicate audio entry" }
                        require(extracted.size < BackupArchiveLimits.MAX_RECORDINGS) { "Too many recordings" }
                        val target = File(stagingDirectory, "audio-%06d.m4a".format(extracted.size + 1))
                        var entryBytes = 0L
                        target.outputStream().buffered().use { output ->
                            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                            while (true) {
                                val count = zip.read(buffer)
                                if (count < 0) break
                                entryBytes += count
                                totalAudioBytes += count
                                require(entryBytes <= BackupArchiveLimits.MAX_RECORDING_BYTES) {
                                    "A recording exceeds the allowed size"
                                }
                                require(totalAudioBytes <= BackupArchiveLimits.MAX_TOTAL_AUDIO_BYTES) {
                                    "Backup audio exceeds the allowed size"
                                }
                                output.write(buffer, 0, count)
                            }
                        }
                        require(entryBytes > 0L) { "Empty audio entries are not allowed" }
                        extracted[entry.name] = target
                    }
                    else -> throw IllegalArgumentException("Unexpected backup entry")
                }
                zip.closeEntry()
            }
        }

        val manifest = manifestBytes ?: error("Backup manifest is missing")
        val lines = manifest.toString(Charsets.UTF_8).lineSequence().filter { it.isNotEmpty() }.toList()
        require(lines.firstOrNull() == "MOMKEN_VOICE_MEMOS_BACKUP\t1") { "Unsupported backup format" }
        require(lines.size - 1 <= BackupArchiveLimits.MAX_RECORDINGS) { "Too many recordings in manifest" }

        val records = lines.drop(1).map { line ->
            val fields = line.split('\t')
            require(fields.size == 7 && fields[0] == "recording") { "Invalid backup manifest row" }
            val entryName = fields[1]
            require(AUDIO_ENTRY.matches(entryName)) { "Invalid audio entry reference" }
            val staged = extracted[entryName] ?: error("Backup audio entry is missing")
            val originalName = decode(fields[2])
            require(originalName.isNotBlank() && originalName.length <= 255) { "Invalid recording name" }
            require(!originalName.contains('/') && !originalName.contains('\\')) { "Invalid recording name" }
            require(originalName.substringAfterLast('.', "").equals("m4a", ignoreCase = true)) {
                "Unsupported recording format"
            }
            val favorite = fields[3].toBooleanStrictOrNull() ?: error("Invalid favorite flag")
            val deleted = fields[4].toBooleanStrictOrNull() ?: error("Invalid deleted flag")
            val modifiedAt = fields[5].toLongOrNull()?.takeIf { it >= 0L } ?: error("Invalid recording timestamp")
            val folder = decode(fields[6]).takeIf { it.isNotBlank() }?.let(::sanitizeFolderName)
            RestoredBackupRecording(staged, originalName, favorite, deleted, modifiedAt, folder)
        }
        require(records.map { record -> extracted.entries.first { it.value == record.stagedFile }.key }.toSet().size == records.size) {
            "Duplicate manifest audio reference"
        }
        require(records.size == extracted.size) { "Backup contains unlisted audio files" }
        return records
    } catch (error: Exception) {
        stagingDirectory.deleteRecursively()
        throw error
    }
}

private fun InputStream.readBounded(limit: Long): ByteArray {
    val output = java.io.ByteArrayOutputStream()
    val buffer = ByteArray(8 * 1024)
    var total = 0L
    while (true) {
        val count = read(buffer)
        if (count < 0) break
        total += count
        require(total <= limit) { "Backup manifest is too large" }
        output.write(buffer, 0, count)
    }
    return output.toByteArray()
}

private fun encode(value: String): String =
    Base64.getUrlEncoder().withoutPadding().encodeToString(value.toByteArray(Charsets.UTF_8))

private fun decode(value: String): String =
    Base64.getUrlDecoder().decode(value).toString(Charsets.UTF_8)

private val AUDIO_ENTRY = Regex("audio/[0-9]{6}\\.m4a")
