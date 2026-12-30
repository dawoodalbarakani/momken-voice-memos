package com.momken.voicememos

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import java.io.File
import java.nio.ByteBuffer
import java.text.DateFormat
import java.util.Date

data class Recording(
    val file: File,
    val durationSeconds: Int,
    val isFavorite: Boolean = false,
    val isDeleted: Boolean = false
) {
    val title: String get() = file.nameWithoutExtension.replace('_', ' ')
    val createdAt: String
        get() = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
            .format(Date(file.lastModified()))
    val durationLabel: String get() = formatDuration(durationSeconds)
}

fun sanitizeRecordingTitle(value: String): String {
    val safe = value.trim()
        .replace(Regex("[\\\\/:*?\"<>|]"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()
        .take(80)
    return safe.ifBlank { "Voice memo" }
}

fun filterRecordings(
    recordings: List<Recording>,
    query: String,
    favoritesOnly: Boolean = false,
    deletedOnly: Boolean = false
): List<Recording> {
    val normalizedQuery = query.trim()
    return recordings.filter { recording ->
        recording.isDeleted == deletedOnly &&
            (!favoritesOnly || recording.isFavorite) &&
            (normalizedQuery.isBlank() || recording.title.contains(normalizedQuery, ignoreCase = true))
    }
}

enum class RecordingSortOrder { NEWEST, OLDEST, NAME_ASC, DURATION_DESC }

fun sortRecordings(
    recordings: List<Recording>,
    order: RecordingSortOrder
): List<Recording> = when (order) {
    RecordingSortOrder.NEWEST -> recordings.sortedByDescending { it.file.lastModified() }
    RecordingSortOrder.OLDEST -> recordings.sortedBy { it.file.lastModified() }
    RecordingSortOrder.NAME_ASC -> recordings.sortedBy { it.title.lowercase() }
    RecordingSortOrder.DURATION_DESC -> recordings.sortedByDescending { it.durationSeconds }
}

internal data class FileReplaceResult(
    val replaced: Boolean,
    val originalRestored: Boolean
)

internal fun copyRecordingFile(source: File, destination: File): Boolean {
    if (!source.isFile || !source.canRead() || destination.exists()) return false
    if (!destination.createNewFile()) return false
    return try {
        source.inputStream().buffered().use { input ->
            destination.outputStream().buffered().use { output -> input.copyTo(output) }
        }
        destination.setLastModified(source.lastModified())
        true
    } catch (error: Exception) {
        destination.delete()
        throw error
    }
}

internal fun replaceFileWithRollback(
    original: File,
    replacement: File,
    backup: File
): FileReplaceResult {
    if (!original.renameTo(backup)) {
        return FileReplaceResult(replaced = false, originalRestored = true)
    }
    if (replacement.renameTo(original)) {
        backup.delete()
        return FileReplaceResult(replaced = true, originalRestored = true)
    }
    return FileReplaceResult(
        replaced = false,
        originalRestored = backup.renameTo(original)
    )
}

fun canShareRecording(recording: Recording): Boolean =
    !recording.isDeleted && recording.file.isFile && recording.file.canRead()

fun shareableRecordings(recordings: List<Recording>): List<Recording> =
    recordings.filter(::canShareRecording)

fun isValidTrimRange(startMs: Long, endMs: Long, durationMs: Long): Boolean =
    durationMs > 0L && startMs >= 0L && endMs > startMs && endMs <= durationMs

fun migrateFavoriteKeys(storedKeys: Set<String>, files: List<File>): Set<String> {
    val keys = storedKeys.toMutableSet()
    storedKeys.filterNot { File(it).isAbsolute }.forEach { legacyName ->
        val matches = files.filter { it.name == legacyName }
        if (matches.isNotEmpty()) {
            keys.remove(legacyName)
            matches.forEach { keys.add(it.absolutePath) }
        }
    }
    return keys
}

fun favoriteKeysAfterMove(keys: Set<String>, oldFile: File, newFile: File): Set<String> =
    keys.toMutableSet().apply {
        if (remove(oldFile.absolutePath)) add(newFile.absolutePath)
    }

fun favoriteKeysAfterDelete(keys: Set<String>, file: File): Set<String> =
    keys - file.absolutePath

fun formatDuration(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    val hours = safe / 3600
    val minutes = (safe % 3600) / 60
    val remainingSeconds = safe % 60
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, remainingSeconds)
    } else {
        "%02d:%02d".format(minutes, remainingSeconds)
    }
}

class RecordingRepository(private val context: Context) {
    private companion object {
        const val DEFAULT_TRIM_BUFFER_SIZE = 1_048_576
        const val MIN_TRIM_BUFFER_SIZE = 64 * 1024
        const val MAX_TRIM_BUFFER_SIZE = 4 * 1024 * 1024
    }

    private val preferences by lazy {
        context.getSharedPreferences("recording_library", Context.MODE_PRIVATE)
    }

    private fun favoritePaths(): MutableSet<String> =
        preferences.getStringSet("favorite_recordings", emptySet()).orEmpty().toMutableSet()

    private fun saveFavoritePaths(names: Set<String>) {
        check(preferences.edit().putStringSet("favorite_recordings", names.toSet()).commit()) {
            "Unable to save favorite recordings"
        }
    }

    private val directory: File
        get() = File(context.getExternalFilesDir(null) ?: context.filesDir, "recordings")
            .apply { mkdirs() }
    private val trashDirectory: File
        get() = File(context.filesDir, "recordings_trash").apply { mkdirs() }

    fun createOutputFile(): File = File(directory, "Recording_${System.currentTimeMillis()}.m4a")

    suspend fun list(includeDeleted: Boolean = true): List<Recording> {
        val activeFiles = directory.listFiles().orEmpty().filter { it.isAudioRecording() }
        val deletedFiles = if (includeDeleted) trashDirectory.listFiles().orEmpty().filter { it.isAudioRecording() } else emptyList()
        val allFiles = activeFiles + deletedFiles
        val favorites = migrateFavoriteKeys(favoritePaths(), allFiles)
        if (favorites != favoritePaths()) saveFavoritePaths(favorites)
        val active = activeFiles.map { file -> Recording(file, readDurationSeconds(file), file.absolutePath in favorites) }
        val deleted = deletedFiles.map { file -> Recording(file, readDurationSeconds(file), file.absolutePath in favorites, true) }
        return (active + deleted).sortedByDescending { it.file.lastModified() }
    }


    suspend fun trimRecordingCopy(
        recording: Recording,
        startMs: Long,
        endMs: Long,
        requestedTitle: String? = null
    ): File {
        require(!recording.isDeleted) { "Restore the recording before editing it" }
        require(isValidTrimRange(startMs, endMs, recording.durationSeconds * 1_000L)) {
            "Trim range must be inside the recording duration"
        }

        val extractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        var outputFile: File? = null
        try {
            extractor.setDataSource(recording.file.absolutePath)
            val audioTrack = (0 until extractor.trackCount).firstOrNull { index ->
                extractor.getTrackFormat(index).getString(android.media.MediaFormat.KEY_MIME)
                    ?.startsWith("audio/") == true
            } ?: error("No audio track found")

            val format = extractor.getTrackFormat(audioTrack)
            val maxInputSize = (if (format.containsKey(android.media.MediaFormat.KEY_MAX_INPUT_SIZE)) {
                format.getInteger(android.media.MediaFormat.KEY_MAX_INPUT_SIZE)
            } else {
                DEFAULT_TRIM_BUFFER_SIZE
            }).coerceIn(MIN_TRIM_BUFFER_SIZE, MAX_TRIM_BUFFER_SIZE)

            val destination = uniqueFile(
                recording.file.parentFile ?: directory,
                sanitizeRecordingTitle(requestedTitle ?: "${recording.file.nameWithoutExtension} (trimmed)"),
                "m4a"
            )
            outputFile = destination
            val activeMuxer = MediaMuxer(destination.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            muxer = activeMuxer
            val outputTrack = activeMuxer.addTrack(format)
            activeMuxer.start()
            muxerStarted = true

            extractor.selectTrack(audioTrack)
            extractor.seekTo(startMs * 1_000L, MediaExtractor.SEEK_TO_NEXT_SYNC)
            val buffer = ByteBuffer.allocate(maxInputSize)
            val bufferInfo = MediaCodec.BufferInfo()
            var firstSampleTimeUs = -1L
            var samplesWritten = 0

            while (true) {
                buffer.clear()
                val sampleSize = extractor.readSampleData(buffer, 0)
                if (sampleSize <= 0) break

                val sampleTimeUs = extractor.sampleTime
                if (sampleTimeUs < 0L || sampleTimeUs >= endMs * 1_000L) break
                if (firstSampleTimeUs < 0L) firstSampleTimeUs = sampleTimeUs

                bufferInfo.set(
                    0,
                    sampleSize,
                    sampleTimeUs - firstSampleTimeUs,
                    extractor.sampleFlags
                )
                activeMuxer.writeSampleData(outputTrack, buffer, bufferInfo)
                samplesWritten++
                if (!extractor.advance()) break
            }

            check(samplesWritten > 0) { "No audio samples found in the selected range" }
            activeMuxer.stop()
            muxerStarted = false
            return destination
        } catch (error: Exception) {
            outputFile?.delete()
            throw error
        } finally {
            if (muxerStarted) runCatching { muxer?.stop() }
            runCatching { muxer?.release() }
            runCatching { extractor.release() }
        }
    }

    suspend fun replaceRecordingWithTrimmedCopy(
        recording: Recording,
        startMs: Long,
        endMs: Long
    ): File {
        require(!recording.isDeleted) { "Restore the recording before editing it" }
        val parent = recording.file.parentFile ?: directory
        val trimmedCopy = trimRecordingCopy(
            recording,
            startMs,
            endMs,
            recording.file.nameWithoutExtension
        )
        val backup = uniqueFile(
            parent,
            "${recording.file.nameWithoutExtension} (backup)",
            "bak"
        )
        val result = replaceFileWithRollback(recording.file, trimmedCopy, backup)
        if (!result.replaced) {
            trimmedCopy.delete()
            val message = if (result.originalRestored) {
                "Unable to replace the recording. The original was restored."
            } else {
                "Replacement failed. The original is preserved at ${backup.absolutePath}."
            }
            throw IllegalStateException(message)
        }
        return recording.file
    }

    suspend fun duplicate(recording: Recording): File {
        require(!recording.isDeleted) { "Restore the recording before duplicating it" }
        val destination = uniqueFile(
            recording.file.parentFile ?: directory,
            "${recording.file.nameWithoutExtension} copy",
            recording.file.extension
        )
        check(copyRecordingFile(recording.file, destination)) { "Unable to duplicate recording" }
        return destination
    }

    suspend fun rename(recording: Recording, requestedTitle: String): File {
        val safeTitle = sanitizeRecordingTitle(requestedTitle)
        if (safeTitle == recording.file.nameWithoutExtension) return recording.file
        val destination = uniqueFile(recording.file.parentFile ?: directory, safeTitle, recording.file.extension)
        check(recording.file.renameTo(destination)) { "Unable to rename recording" }
        updateFavoriteFilePath(recording.file, destination)
        return destination
    }

    suspend fun setFavorite(recording: Recording, favorite: Boolean) {
        val favorites = favoritePaths()
        if (favorite) favorites.add(recording.file.absolutePath) else favorites.remove(recording.file.absolutePath)
        saveFavoritePaths(favorites)
    }

    suspend fun moveToTrash(recording: Recording): File {
        require(!recording.isDeleted) { "Recording is already in trash" }
        val destination = uniqueFile(trashDirectory, recording.file.nameWithoutExtension, recording.file.extension)
        check(recording.file.renameTo(destination)) { "Unable to move recording to trash" }
        updateFavoriteFilePath(recording.file, destination)
        return destination
    }

    suspend fun restore(recording: Recording): File {
        require(recording.isDeleted) { "Recording is not in trash" }
        val destination = uniqueFile(directory, recording.file.nameWithoutExtension, recording.file.extension)
        check(recording.file.renameTo(destination)) { "Unable to restore recording" }
        updateFavoriteFilePath(recording.file, destination)
        return destination
    }

    private fun updateFavoriteFilePath(oldFile: File, newFile: File) {
        val favorites = favoriteKeysAfterMove(favoritePaths(), oldFile, newFile)
        if (favorites != favoritePaths()) saveFavoritePaths(favorites)
    }

    suspend fun permanentlyDelete(recording: Recording) {
        require(recording.isDeleted) { "Only trashed recordings can be permanently deleted" }
        check(recording.file.delete()) { "Unable to permanently delete recording" }
        val favorites = favoriteKeysAfterDelete(favoritePaths(), recording.file)
        if (favorites != favoritePaths()) saveFavoritePaths(favorites)
    }

    /**
     * Installs already-validated staged backup files. New files are removed again if
     * any metadata write fails, so a partial restore is not left in the library.
     */
    internal suspend fun importBackupRecordings(
        records: List<RestoredBackupRecording>,
        folderRepository: FolderRepository
    ): Int {
        require(records.size <= BackupArchiveLimits.MAX_RECORDINGS) { "Too many recordings" }
        val originalFavorites = favoritePaths()
        val installed = mutableListOf<RestoredBackupRecording>()
        val destinations = mutableListOf<File>()
        val createdFolders = mutableSetOf<String>()

        try {
            records.forEach { record ->
                require(record.stagedFile.isFile && record.stagedFile.canRead()) {
                    "A staged backup recording is unavailable"
                }
                val parent = if (record.isDeleted) trashDirectory else directory
                val title = sanitizeRecordingTitle(record.originalName.substringBeforeLast('.', record.originalName))
                val destination = uniqueFile(parent, title, "m4a")
                val temporary = File(parent, ".restore-" + java.util.UUID.randomUUID().toString() + ".tmp")
                try {
                    record.stagedFile.inputStream().buffered().use { input ->
                        temporary.outputStream().buffered().use { output -> input.copyTo(output) }
                    }
                    check(temporary.renameTo(destination)) { "Unable to install restored recording" }
                } finally {
                    temporary.delete()
                }
                destinations.add(destination)
                destination.setLastModified(record.modifiedAt)
                installed.add(record.copy(stagedFile = destination))
            }

            val favorites = originalFavorites.toMutableSet()
            installed.forEach { record ->
                if (record.isFavorite) favorites.add(record.stagedFile.absolutePath)
                record.folderName?.let { requestedFolder ->
                    val existing = folderRepository.listFolders()
                        .firstOrNull { it.equals(requestedFolder, ignoreCase = true) }
                    val folder = existing ?: folderRepository.createFolder(requestedFolder).also(createdFolders::add)
                    folderRepository.assign(record.stagedFile, folder)
                }
            }
            saveFavoritePaths(favorites)
            return installed.size
        } catch (error: Exception) {
            installed.forEach { record -> runCatching { folderRepository.assign(record.stagedFile, null) } }
            createdFolders.forEach { folder -> runCatching { folderRepository.deleteFolder(folder) } }
            runCatching { saveFavoritePaths(originalFavorites) }
            destinations.forEach { it.delete() }
            throw error
        }
    }

    private fun uniqueFile(parent: File, title: String, extension: String): File {
        var candidate = File(parent, "$title.$extension")
        var suffix = 2
        while (candidate.exists()) {
            candidate = File(parent, "$title ($suffix).$extension")
            suffix++
        }
        return candidate
    }

    private fun File.isAudioRecording(): Boolean =
        isFile && extension.equals("m4a", ignoreCase = true)

    private fun readDurationSeconds(file: File): Int {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            (retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()?.div(1000L) ?: 0L)
                .coerceAtLeast(0L)
                .coerceAtMost(Int.MAX_VALUE.toLong())
                .toInt()
        } catch (_: Exception) {
            0
        } finally {
            try { retriever.release() } catch (_: Exception) { }
        }
    }
}
