package com.momken.voicememos

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.media.MediaRecorder
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

object RecorderState {
    private val mutable = MutableStateFlow(false)
    val isRecording = mutable.asStateFlow()
    internal fun setRecording(value: Boolean) { mutable.value = value }
    private val saved = MutableStateFlow<String?>(null)
    val lastSavedPath = saved.asStateFlow()
    internal fun saved(path: String) { saved.value = path }
}

class RecordingService : Service() {
    private var recorder: MediaRecorder? = null
    private var outputPath: String? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startRecording()
            ACTION_STOP -> stopRecording()
        }
        return START_NOT_STICKY
    }

    private fun startRecording() {
        if (recorder != null) return
        createChannel()
        startForeground(NOTIFICATION_ID, notification())
        try {
            val file = RecordingRepository(this).createOutputFile()
            val mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(this) else @Suppress("DEPRECATION") MediaRecorder()
            mediaRecorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            mediaRecorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mediaRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mediaRecorder.setAudioEncodingBitRate(128_000)
            mediaRecorder.setAudioSamplingRate(44_100)
            mediaRecorder.setOutputFile(file.absolutePath)
            mediaRecorder.prepare()
            mediaRecorder.start()
            recorder = mediaRecorder
            outputPath = file.absolutePath
            RecorderState.setRecording(true)
            getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, notification())
        } catch (_: Exception) {
            recorder?.release()
            recorder = null
            outputPath?.let { java.io.File(it).delete() }
            outputPath = null
            RecorderState.setRecording(false)
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun stopRecording() {
        val active = recorder ?: run { stopSelf(); return }
        try {
            active.stop()
            outputPath?.let(RecorderState::saved)
        } catch (_: RuntimeException) {
            outputPath?.let { java.io.File(it).delete() }
        } finally {
            active.reset()
            active.release()
            recorder = null
            outputPath = null
            RecorderState.setRecording(false)
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "Voice recording", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun notification(): Notification = NotificationCompat.Builder(this, CHANNEL_ID)
        .setSmallIcon(android.R.drawable.ic_btn_speak_now)
        .setContentTitle("Recording audio")
        .setContentText("Momken Voice Memos is recording")
        .setOngoing(true)
        .build()

    override fun onDestroy() {
        recorder?.run { try { stop() } catch (_: RuntimeException) { } ; release() }
        recorder = null
        RecorderState.setRecording(false)
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.momken.voicememos.START_RECORDING"
        const val ACTION_STOP = "com.momken.voicememos.STOP_RECORDING"
        private const val CHANNEL_ID = "voice_recording"
        private const val NOTIFICATION_ID = 41
    }
}
