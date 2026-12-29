package com.momken.voicememos

import android.content.Context
import java.io.File
import java.text.DateFormat
import java.util.Date

 data class Recording(val file: File) {
    val title: String get() = file.nameWithoutExtension.replace('_', ' ')
    val createdAt: String get() = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(file.lastModified()))
    val durationLabel: String get() = formatDuration(0)
}

fun formatDuration(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    return "%02d:%02d".format(safe / 60, safe % 60)
}

class RecordingRepository(private val context: Context) {
    private val directory: File
        get() = File(context.getExternalFilesDir(null) ?: context.filesDir, "recordings").apply { mkdirs() }

    fun createOutputFile(): File = File(directory, "Recording_${System.currentTimeMillis()}.m4a")

    fun list(): List<Recording> = directory.listFiles()
        ?.filter { it.isFile && it.extension.equals("m4a", ignoreCase = true) }
        ?.sortedByDescending(File::lastModified)
        ?.map(::Recording)
        .orEmpty()
}
