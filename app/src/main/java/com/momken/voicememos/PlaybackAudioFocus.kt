package com.momken.voicememos

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Handler
import android.os.Looper

internal class PlaybackAudioFocus(
    context: Context,
    private val isPlaying: () -> Boolean,
    private val onPause: () -> Unit,
    private val onResume: () -> Unit
) {
    private val audioManager = context.getSystemService(AudioManager::class.java)
    private var resumeOnGain = false

    private val listener = AudioManager.OnAudioFocusChangeListener { change ->
        val event = when (change) {
            AudioManager.AUDIOFOCUS_GAIN -> AudioFocusEvent.GAIN
            AudioManager.AUDIOFOCUS_LOSS -> AudioFocusEvent.LOSS
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> AudioFocusEvent.TRANSIENT_LOSS
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> AudioFocusEvent.TRANSIENT_DUCK
            else -> null
        }
        if (event != null) {
            val decision = audioFocusDecision(event, isPlaying(), resumeOnGain)
            resumeOnGain = decision.resumeOnGain
            if (decision.pausePlayback) onPause()
            if (decision.resumePlayback) onResume()
        }
    }

    private val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
        )
        .setWillPauseWhenDucked(true)
        .setOnAudioFocusChangeListener(listener, Handler(Looper.getMainLooper()))
        .build()

    fun request(): Boolean {
        val granted = audioManager.requestAudioFocus(request) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        if (!granted) resumeOnGain = false
        return granted
    }

    fun abandon() {
        resumeOnGain = false
        audioManager.abandonAudioFocusRequest(request)
    }

    fun release() {
        abandon()
    }
}
