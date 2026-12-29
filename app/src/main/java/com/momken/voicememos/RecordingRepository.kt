package com.momken.voicememos

import android.content.Context
import android.media.MediaMetadataRetriever
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.File
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.flow.first

private val Context.recordingDataStore by preferencesDataStore(name = "recording_library")
private val FAVORITES_KEY = stringSetPreferencesKey("favorite_recordings")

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
    private val directory: File
        get() = File(context.getExternalFilesDir(null) ?: context.filesDir, "recordings")
            .apply { mkdirs() }
    private val trashDirectory: File
        get() = File(context.filesDir, "recordings_trash").apply { mkdirs() }

    fun createOutputFile(): File = File(directory, "Recording_${System.currentTimeMillis()}.m4a")

    suspend fun list(includeDeleted: Boolean = true): List<Recording> {
        val favorites = context.recordingDataStore.data.first()[FAVORITES_KEY].orEmpty()
        val active = directory.listFiles().orEmpty()
            .filter { it.isAudioRecording() }
            .map { file -> Recording(file, readDurationSeconds(file), file.name in favorites) }
        val deleted = if (includeDeleted) {
            trashDirectory.listFiles().orEmpty()
                .filter { it.isAudioRecording() }
                .map { file -> Recording(file, readDurationSeconds(file), file.name in favorites, true) }
        } else emptyList()
        return (active + deleted).sortedByDescending { it.file.lastModified() }
    }

    suspend fun rename(recording: Recording, requestedTitle: String): File {
        val safeTitle = sanitizeRecordingTitle(requestedTitle)
        if (safeTitle == recording.file.nameWithoutExtension) return recording.file
        val destination = uniqueFile(recording.file.parentFile ?: directory, safeTitle, recording.file.extension)
        check(recording.file.renameTo(destination)) { "Unable to rename recording" }
        updateFavoriteFileName(recording.file.name, destination.name)
        return destination
    }

    suspend fun setFavorite(recording: Recording, favorite: Boolean) {
        context.recordingDataStore.edit { preferences ->
            val favorites = preferences[FAVORITES_KEY].orEmpty().toMutableSet()
            if (favorite) favorites.add(recording.file.name) else favorites.remove(recording.file.name)
            preferences[FAVORITES_KEY] = favorites
        }
    }

    suspend fun moveToTrash(recording: Recording) {
        require(!recording.isDeleted) { "Recording is already in trash" }
        val destination = uniqueFile(trashDirectory, recording.file.nameWithoutExtension, recording.file.extension)
        check(recording.file.renameTo(destination)) { "Unable to move recording to trash" }
        updateFavoriteFileName(recording.file.name, destination.name)
    }

    suspend fun restore(recording: Recording) {
        require(recording.isDeleted) { "Recording is not in trash" }
        val destination = uniqueFile(directory, recording.file.nameWithoutExtension, recording.file.extension)
        check(recording.file.renameTo(destination)) { "Unable to restore recording" }
        updateFavoriteFileName(recording.file.name, destination.name)
    }

    private suspend fun updateFavoriteFileName(oldName: String, newName: String) {
        if (oldName == newName) return
        context.recordingDataStore.edit { preferences ->
            val favorites = preferences[FAVORITES_KEY].orEmpty().toMutableSet()
            if (favorites.remove(oldName)) favorites.add(newName)
            preferences[FAVORITES_KEY] = favorites
        }
    }

    suspend fun permanentlyDelete(recording: Recording) {
        require(recording.isDeleted) { "Only trashed recordings can be permanently deleted" }
        check(recording.file.delete()) { "Unable to permanently delete recording" }
        context.recordingDataStore.edit { preferences ->
            val favorites = preferences[FAVORITES_KEY].orEmpty().toMutableSet()
            favorites.remove(recording.file.name)
            preferences[FAVORITES_KEY] = favorites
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
