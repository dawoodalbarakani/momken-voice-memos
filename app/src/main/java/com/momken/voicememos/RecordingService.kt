package com.momken.voicememos

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.MediaRecorder
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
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

    private val elapsed = MutableStateFlow(0L)
    val elapsedMillis = elapsed.asStateFlow()
    internal fun setElapsed(value: Long) { elapsed.value = value }

    private val waveform = MutableStateFlow<List<Float>>(emptyList())
    val waveformSamples = waveform.asStateFlow()
    internal fun addAmplitude(value: Float) {
        waveform.value = appendBoundedWaveformSample(waveform.value, value, MAX_WAVEFORM_SAMPLES)
    }
    internal fun resetMeter() {
        elapsed.value = 0L
        waveform.value = emptyList()
    }
    private const val MAX_WAVEFORM_SAMPLES = 64
}

internal fun appendBoundedWaveformSample(
    samples: List<Float>,
    value: Float,
    maxSamples: Int
): List<Float> {
    require(maxSamples > 0) { "maxSamples must be positive" }
    val firstRetainedIndex = (samples.size - maxSamples + 1).coerceAtLeast(0)
    return buildList(minOf(samples.size + 1, maxSamples)) {
        for (index in firstRetainedIndex until samples.size) add(samples[index])
        add(value)
    }
}

class RecordingService : Service() {
    private var recorder: MediaRecorder? = null
    private var outputPath: String? = null
    private val handler = Handler(Looper.getMainLooper())
    private var elapsedBeforeSegment = 0L
    private var lastMeterAt = 0L
    private var lastElapsedPublishedAt = 0L

    private val meterTask = object : Runnable {
        override fun run() {
            if (RecorderState.status.value != RecorderStatus.RECORDING) return
            val now = SystemClock.elapsedRealtime()
            elapsedBeforeSegment += (now - lastMeterAt).coerceAtLeast(0L)
            lastMeterAt = now
            if (now - lastElapsedPublishedAt >= ELAPSED_UI_INTERVAL_MS) {
                RecorderState.setElapsed(elapsedBeforeSegment)
                lastElapsedPublishedAt = now
            }
            val amplitude = runCatching { recorder?.maxAmplitude ?: 0 }.getOrDefault(0)
            RecorderState.addAmplitude(normalizeRecorderAmplitude(amplitude))
            handler.postDelayed(this, METER_INTERVAL_MS)
        }
    }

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
            startInForeground(getString(R.string.notification_recording))
            RecorderState.setError(null)
            RecorderState.resetMeter()
            elapsedBeforeSegment = 0L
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
            lastMeterAt = SystemClock.elapsedRealtime()
            lastElapsedPublishedAt = lastMeterAt
            handler.removeCallbacks(meterTask)
            handler.post(meterTask)
            updateNotification(getString(R.string.notification_recording))
        } catch (error: Exception) {
            outputPath?.let { File(it).delete() }
            outputPath = null
            recorder?.release()
            recorder = null
            RecorderState.setStatus(RecorderStatus.ERROR)
            RecorderState.setError(error.localizedMessage ?: getString(R.string.recording_start_error))
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun pauseRecording() {
        val active = recorder ?: return
        if (RecorderState.status.value != RecorderStatus.RECORDING) return
        try {
            val now = SystemClock.elapsedRealtime()
            elapsedBeforeSegment += (now - lastMeterAt).coerceAtLeast(0L)
            RecorderState.setElapsed(elapsedBeforeSegment)
            lastElapsedPublishedAt = now
            handler.removeCallbacks(meterTask)
            active.pause()
            RecorderState.setStatus(RecorderStatus.PAUSED)
            updateNotification(getString(R.string.notification_paused))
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
            lastMeterAt = SystemClock.elapsedRealtime()
            lastElapsedPublishedAt = lastMeterAt
            handler.removeCallbacks(meterTask)
            handler.post(meterTask)
            updateNotification(getString(R.string.notification_recording))
        } catch (error: RuntimeException) {
            failRecording(error)
        }
    }

    private fun stopRecording() {
        handler.removeCallbacks(meterTask)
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
            runCatching { active.reset() }
            runCatching { active.release() }
            recorder = null
            outputPath = null
            RecorderState.setStatus(if (savedSuccessfully) RecorderStatus.IDLE else RecorderStatus.ERROR)
            if (!savedSuccessfully) {
                RecorderState.setError(getString(R.string.recording_save_error))
            } else {
                RecorderState.setError(null)
            }
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun failRecording(error: Exception) {
        handler.removeCallbacks(meterTask)
        recorder?.run {
            try { stop() } catch (_: RuntimeException) { }
            runCatching { reset() }
            runCatching { release() }
        }
        recorder = null
        outputPath?.let { File(it).delete() }
        outputPath = null
        RecorderState.setStatus(RecorderStatus.ERROR)
        RecorderState.setError(error.localizedMessage ?: getString(R.string.recording_start_error))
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
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun serviceAction(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, RecordingService::class.java).setAction(action)
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun notification(message: String): Notification {
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle(getString(R.string.notification_title))
            .setContentText(message)
            .setOngoing(true)
        when (RecorderState.status.value) {
            RecorderStatus.RECORDING -> builder.addAction(
                android.R.drawable.ic_media_pause,
                getString(R.string.notification_pause_action),
                serviceAction(ACTION_PAUSE, 42)
            )
            RecorderStatus.PAUSED -> builder.addAction(
                android.R.drawable.ic_media_play,
                getString(R.string.notification_resume_action),
                serviceAction(ACTION_RESUME, 43)
            )
            else -> Unit
        }
        if (RecorderState.status.value == RecorderStatus.RECORDING ||
            RecorderState.status.value == RecorderStatus.PAUSED
        ) {
            builder.addAction(
                R.drawable.ic_stop,
                getString(R.string.notification_stop_action),
                serviceAction(ACTION_STOP, 44)
            )
        }
        return builder.build()
    }

    override fun onDestroy() {
        handler.removeCallbacks(meterTask)
        recorder?.run {
            try { stop() } catch (_: RuntimeException) { }
            runCatching { reset() }
            runCatching { release() }
        }
        recorder = null
        outputPath?.let { File(it).delete() }
        outputPath = null
        RecorderState.resetMeter()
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
        private const val METER_INTERVAL_MS = 120L
        private const val ELAPSED_UI_INTERVAL_MS = 1_000L
    }
}
