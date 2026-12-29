package com.momken.voicememos

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.Executor

data class ServicePlaybackState(
    val path: String? = null,
    val title: String? = null,
    val status: PlaybackStatus = PlaybackStatus.IDLE,
    val positionMs: Int = 0,
    val durationMs: Int = 0,
    val speed: Float = 1f,
    val error: String? = null
)

/**
 * Activity-side connection to the service-owned Media3 player.
 * The controller is released with MediaController.releaseFuture when the UI leaves.
 */
class PlaybackServiceConnection(context: Context) : Player.Listener {
    private val appContext = context.applicationContext
    private val _state = MutableStateFlow(ServicePlaybackState())
    val state: StateFlow<ServicePlaybackState> = _state.asStateFlow()

    private var controller: MediaController? = null
    private var pendingRequest: Pair<String, String>? = null
    private var connectionFuture: com.google.common.util.concurrent.ListenableFuture<MediaController>? = null

    fun connect() {
        if (connectionFuture != null) return
        val token = SessionToken(
            appContext,
            ComponentName(appContext, PlaybackService::class.java)
        )
        val future = MediaController.Builder(appContext, token).buildAsync()
        connectionFuture = future
        future.addListener({
            runCatching { future.get() }
                .onSuccess { mediaController ->
                    if (connectionFuture !== future) {
                        MediaController.releaseFuture(future)
                        return@onSuccess
                    }
                    controller = mediaController
                    mediaController.addListener(this)
                    val pending = pendingRequest
                    pendingRequest = null
                    if (pending != null) startPlayback(mediaController, pending.first, pending.second)
                    else publishFromController()
                }
                .onFailure {
                    if (connectionFuture === future) {
                        connectionFuture = null
                        _state.value = _state.value.copy(
                            status = PlaybackStatus.ERROR,
                            error = it.message
                        )
                    }
                }
        }, Executor { command -> command.run() })
    }

    fun play(path: String, title: String) {
        val active = controller
        if (active == null) {
            pendingRequest = path to title
            _state.value = ServicePlaybackState(path = path, title = title, status = PlaybackStatus.PREPARING)
            connect()
            return
        }

        val current = _state.value
        if (current.path == path && active.mediaItemCount > 0) {
            if (active.isPlaying || active.playbackState == Player.STATE_BUFFERING) {
                active.pause()
            } else {
                active.play()
            }
            publishFromController()
            return
        }

        startPlayback(active, path, title)
    }

    private fun startPlayback(active: MediaController, path: String, title: String) {
        _state.value = ServicePlaybackState(path = path, title = title, status = PlaybackStatus.PREPARING)
        val item = MediaItem.Builder()
            .setMediaId(path)
            .setUri(Uri.fromFile(java.io.File(path)))
            .setMediaMetadata(MediaMetadata.Builder().setTitle(title).build())
            .build()
        active.setMediaItem(item)
        active.prepare()
        active.play()
    }

    fun pause() { controller?.pause(); publishFromController() }
    fun resume() { controller?.play(); publishFromController() }

    fun stop() {
        controller?.stop()
        controller?.clearMediaItems()
        _state.value = ServicePlaybackState()
    }

    fun seekTo(positionMs: Long) {
        val active = controller ?: return
        val duration = active.duration.takeIf { it > 0 } ?: Long.MAX_VALUE
        active.seekTo(positionMs.coerceIn(0L, duration))
        publishFromController()
    }

    fun skip(offsetMs: Long) {
        val active = controller ?: return
        val duration = active.duration.coerceAtLeast(0L)
        seekTo((active.currentPosition + offsetMs).coerceIn(0L, duration))
    }

    fun cycleSpeed(): Float {
        val active = controller ?: return _state.value.speed
        val speeds = listOf(0.75f, 1f, 1.25f, 1.5f, 2f)
        val current = active.playbackParameters.speed
        val next = speeds[(speeds.indexOfFirst { it == current }.coerceAtLeast(0) + 1) % speeds.size]
        active.setPlaybackSpeed(next)
        publishFromController()
        return next
    }

    fun refreshPosition() {
        val active = controller ?: return
        if (active.currentMediaItem != null) {
            _state.value = _state.value.copy(
                positionMs = active.currentPosition.coerceAtLeast(0L).toInt(),
                durationMs = active.duration.takeIf { it > 0 }?.coerceAtMost(Int.MAX_VALUE.toLong())?.toInt() ?: 0,
                speed = active.playbackParameters.speed
            )
        }
    }

    override fun onPlaybackStateChanged(playbackState: Int) = publishFromController()
    override fun onIsPlayingChanged(isPlaying: Boolean) = publishFromController()
    override fun onPlaybackParametersChanged(playbackParameters: androidx.media3.common.PlaybackParameters) = publishFromController()
    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        _state.value = _state.value.copy(
            path = mediaItem?.mediaId,
            title = mediaItem?.mediaMetadata?.title?.toString(),
            positionMs = 0,
            durationMs = 0
        )
        publishFromController()
    }
    override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
        _state.value = _state.value.copy(
            status = PlaybackStatus.ERROR,
            error = error.message
        )
    }

    private fun publishFromController() {
        val active = controller ?: return
        val current = _state.value
        val status = when {
            active.playbackState == Player.STATE_BUFFERING -> PlaybackStatus.PREPARING
            active.playbackState == Player.STATE_ENDED -> PlaybackStatus.IDLE
            active.playbackState == Player.STATE_READY && active.isPlaying -> PlaybackStatus.PLAYING
            active.playbackState == Player.STATE_READY -> PlaybackStatus.PAUSED
            else -> current.status
        }
        _state.value = current.copy(
            path = active.currentMediaItem?.mediaId ?: current.path,
            title = active.mediaMetadata.title?.toString() ?: current.title,
            status = status,
            positionMs = active.currentPosition.coerceAtLeast(0L).toInt(),
            durationMs = active.duration.takeIf { it > 0 }?.coerceAtMost(Int.MAX_VALUE.toLong())?.toInt() ?: current.durationMs,
            speed = active.playbackParameters.speed,
            error = if (status == PlaybackStatus.ERROR) current.error else null
        )
    }

    fun release() {
        controller?.removeListener(this)
        controller = null
        connectionFuture?.let { MediaController.releaseFuture(it) }
        connectionFuture = null
    }
}
