package com.momken.voicememos

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.MediaRecorder
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

enum class RecorderStatus { IDLE, RECORDING, PAUSED, ERROR }

object RecorderState {
    private val mutable = MutableStateFlow(RecorderStatus.IDLE)
    val status = mutable.asStateFlow()
    internal fun setStatus(value: RecorderStatus) { mutable.value = value }

    private val saved = MutableStateFlow<String?>(null)
    val lastSavedPath = saved.asStateFlow()
    internal fun saved(path: String) { saved.value = path }

    private val error = MutableStateFlow<String?>(null)
    val errorMessage = error.asStateFlow()
    internal fun setError(message: String?) { error.value = message }
}

class RecordingService : Service() {
    private var recorder: MediaRecorder? = null
    private var outputPath: String? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startRecording()
            ACTION_PAUSE -> pauseRecording()
            ACTION_RESUME -> resumeRecording()
            ACTION_STOP -> stopRecording()
        }
        return START_NOT_STICKY
    }

    private fun startRecording() {
        if (recorder != null) return
        createChannel()
        try {
            startInForeground("Recording in progress")
            RecorderState.setError(null)
            val file = RecordingRepository(this).createOutputFile()
            val mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(this)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            try {
                mediaRecorder.setAudioSource(MediaRecorder.AudioSource.MIC)
                mediaRecorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                mediaRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                mediaRecorder.setAudioEncodingBitRate(128_000)
                mediaRecorder.setAudioSamplingRate(44_100)
                mediaRecorder.setOutputFile(file.absolutePath)
                mediaRecorder.prepare()
                mediaRecorder.start()
            } catch (error: Exception) {
                mediaRecorder.release()
                file.delete()
                throw error
            }
            recorder = mediaRecorder
            outputPath = file.absolutePath
            RecorderState.setStatus(RecorderStatus.RECORDING)
            updateNotification("Recording in progress")
        } catch (error: Exception) {
            outputPath?.let { File(it).delete() }
            outputPath = null
            recorder?.release()
            recorder = null
            RecorderState.setStatus(RecorderStatus.ERROR)
            RecorderState.setError(error.localizedMessage ?: "Unable to start recording")
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun pauseRecording() {
        val active = recorder ?: return
        if (RecorderState.status.value != RecorderStatus.RECORDING) return
        try {
            active.pause()
            RecorderState.setStatus(RecorderStatus.PAUSED)
            updateNotification("Recording paused")
        } catch (error: RuntimeException) {
            failRecording(error)
        }
    }

    private fun resumeRecording() {
        val active = recorder ?: return
        if (RecorderState.status.value != RecorderStatus.PAUSED) return
        try {
            active.resume()
            RecorderState.setStatus(RecorderStatus.RECORDING)
            updateNotification("Recording in progress")
        } catch (error: RuntimeException) {
            failRecording(error)
        }
    }

    private fun stopRecording() {
        val active = recorder ?: run {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return
        }
        var savedSuccessfully = false
        try {
            active.stop()
            outputPath?.let(RecorderState::saved)
            savedSuccessfully = true
        } catch (_: RuntimeException) {
            outputPath?.let { File(it).delete() }
        } finally {
            active.reset()
            active.release()
            recorder = null
            outputPath = null
            RecorderState.setStatus(if (savedSuccessfully) RecorderStatus.IDLE else RecorderStatus.ERROR)
            if (!savedSuccessfully) {
                RecorderState.setError("Recording was too short or could not be saved")
            } else {
                RecorderState.setError(null)
            }
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun failRecording(error: Exception) {
        recorder?.run {
            try { stop() } catch (_: RuntimeException) { }
            release()
        }
        recorder = null
        outputPath?.let { File(it).delete() }
        outputPath = null
        RecorderState.setStatus(RecorderStatus.ERROR)
        RecorderState.setError(error.localizedMessage ?: "Recording failed")
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun startInForeground(message: String) {
        val notification = notification(message)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateNotification(message: String) {
        getSystemService(NotificationManager::class.java)
            .notify(NOTIFICATION_ID, notification(message))
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Voice recording",
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun notification(message: String): Notification =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("Momken Voice Memos")
            .setContentText(message)
            .setOngoing(true)
            .build()

    override fun onDestroy() {
        recorder?.run {
            try { stop() } catch (_: RuntimeException) { }
            release()
        }
        recorder = null
        outputPath?.let { File(it).delete() }
        outputPath = null
        if (RecorderState.status.value != RecorderStatus.ERROR) {
            RecorderState.setStatus(RecorderStatus.IDLE)
        }
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.momken.voicememos.START_RECORDING"
        const val ACTION_PAUSE = "com.momken.voicememos.PAUSE_RECORDING"
        const val ACTION_RESUME = "com.momken.voicememos.RESUME_RECORDING"
        const val ACTION_STOP = "com.momken.voicememos.STOP_RECORDING"
        private const val CHANNEL_ID = "voice_recording"
        private const val NOTIFICATION_ID = 41
    }
}
