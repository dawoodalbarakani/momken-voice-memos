package com.momken.voicememos

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper

internal enum class MediaSessionPhase {
    INACTIVE,
    BUFFERING,
    PLAYING,
    PAUSED
}

internal fun mediaSessionPhase(status: PlaybackStatus): MediaSessionPhase = when (status) {
    PlaybackStatus.PREPARING -> MediaSessionPhase.BUFFERING
    PlaybackStatus.PLAYING -> MediaSessionPhase.PLAYING
    PlaybackStatus.PAUSED, PlaybackStatus.READY -> MediaSessionPhase.PAUSED
    PlaybackStatus.IDLE, PlaybackStatus.ERROR -> MediaSessionPhase.INACTIVE
}

internal data class PlaybackSessionCallbacks(
    val onPlay: () -> Unit = {},
    val onPause: () -> Unit = {},
    val onStop: () -> Unit = {},
    val onSeekTo: (Long) -> Unit = {},
    val onRewind: () -> Unit = {},
    val onFastForward: () -> Unit = {}
)

internal class PlaybackSessionController(context: Context) {
    private val appContext = context.applicationContext
    private val session = MediaSession(appContext, SESSION_TAG)
    private var callbacks = PlaybackSessionCallbacks()
    private var metadataTitle: String? = null
    private var metadataDurationMs = -1L

    init {
        session.setFlags(
            MediaSession.FLAG_HANDLES_MEDIA_BUTTONS or
                MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS
        )
        session.setSessionActivity(
            PendingIntent.getActivity(
                appContext,
                SESSION_REQUEST_CODE,
                Intent(appContext, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        )
        session.setCallback(object : MediaSession.Callback() {
            override fun onPlay() = callbacks.onPlay()
            override fun onPause() = callbacks.onPause()
            override fun onStop() = callbacks.onStop()
            override fun onSeekTo(pos: Long) = callbacks.onSeekTo(pos)
            override fun onRewind() = callbacks.onRewind()
            override fun onFastForward() = callbacks.onFastForward()
        }, Handler(Looper.getMainLooper()))
    }

    fun setCallbacks(value: PlaybackSessionCallbacks) {
        callbacks = value
    }

    fun update(
        title: String?,
        durationMs: Long,
        positionMs: Long,
        status: PlaybackStatus,
        speed: Float
    ) {
        val phase = mediaSessionPhase(status)
        if (phase == MediaSessionPhase.INACTIVE) {
            session.setPlaybackState(
                PlaybackState.Builder()
                    .setState(PlaybackState.STATE_NONE, PlaybackState.PLAYBACK_POSITION_UNKNOWN, 0f)
                    .setActions(0L)
                    .build()
            )
            session.isActive = false
            if (metadataTitle != null) {
                session.setMetadata(null)
                metadataTitle = null
                metadataDurationMs = -1L
            }
            return
        }

        val safeTitle = title ?: appContext.getString(R.string.app_name)
        val safeDuration = durationMs.coerceAtLeast(0L)
        if (metadataTitle != safeTitle || metadataDurationMs != safeDuration) {
            session.setMetadata(
                MediaMetadata.Builder()
                    .putString(MediaMetadata.METADATA_KEY_TITLE, safeTitle)
                    .putString(MediaMetadata.METADATA_KEY_ARTIST, appContext.getString(R.string.app_name))
                    .putLong(MediaMetadata.METADATA_KEY_DURATION, safeDuration)
                    .build()
            )
            metadataTitle = safeTitle
            metadataDurationMs = safeDuration
        }

        val state = when (phase) {
            MediaSessionPhase.BUFFERING -> PlaybackState.STATE_BUFFERING
            MediaSessionPhase.PLAYING -> PlaybackState.STATE_PLAYING
            MediaSessionPhase.PAUSED -> PlaybackState.STATE_PAUSED
            MediaSessionPhase.INACTIVE -> PlaybackState.STATE_NONE
        }
        val actions = PlaybackState.ACTION_PLAY or
            PlaybackState.ACTION_PAUSE or
            PlaybackState.ACTION_PLAY_PAUSE or
            PlaybackState.ACTION_STOP or
            PlaybackState.ACTION_SEEK_TO or
            PlaybackState.ACTION_REWIND or
            PlaybackState.ACTION_FAST_FORWARD
        session.setPlaybackState(
            PlaybackState.Builder()
                .setActions(actions)
                .setState(
                    state,
                    positionMs.coerceAtLeast(0L),
                    if (phase == MediaSessionPhase.PLAYING) speed.coerceAtLeast(0f) else 0f
                )
                .build()
        )
        session.isActive = true
    }

    fun release() {
        session.setCallback(null, null)
        session.isActive = false
        session.release()
    }

    private companion object {
        const val SESSION_TAG = "MomkenVoiceMemos"
        const val SESSION_REQUEST_CODE = 51
    }
}
