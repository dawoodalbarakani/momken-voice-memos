package com.momken.voicememos

import android.content.Context
import android.media.MediaMetadataRetriever
import java.io.File
import java.text.DateFormat
import java.util.Date

data class Recording(val file: File, val durationSeconds: Int) {
    val title: String get() = file.nameWithoutExtension.replace('_', ' ')
    val createdAt: String
        get() = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
            .format(Date(file.lastModified()))
    val durationLabel: String get() = formatDuration(durationSeconds)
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

    fun createOutputFile(): File = File(directory, "Recording_${System.currentTimeMillis()}.m4a")

    fun list(): List<Recording> = directory.listFiles()
        ?.filter { it.isFile && it.extension.equals("m4a", ignoreCase = true) }
        ?.sortedByDescending(File::lastModified)
        ?.map { file -> Recording(file, readDurationSeconds(file)) }
        .orEmpty()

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
