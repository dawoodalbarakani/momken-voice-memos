package com.momken.voicememos

internal enum class AudioFocusEvent {
    GAIN,
    LOSS,
    TRANSIENT_LOSS,
    TRANSIENT_DUCK
}

internal data class AudioFocusDecision(
    val pausePlayback: Boolean = false,
    val resumePlayback: Boolean = false,
    val resumeOnGain: Boolean = false
)

internal fun audioFocusDecision(
    event: AudioFocusEvent,
    wasPlaying: Boolean,
    resumePending: Boolean
): AudioFocusDecision = when (event) {
    AudioFocusEvent.GAIN -> AudioFocusDecision(
        resumePlayback = resumePending,
        resumeOnGain = false
    )
    AudioFocusEvent.LOSS -> AudioFocusDecision(
        pausePlayback = wasPlaying,
        resumeOnGain = false
    )
    AudioFocusEvent.TRANSIENT_LOSS,
    AudioFocusEvent.TRANSIENT_DUCK -> AudioFocusDecision(
        pausePlayback = wasPlaying,
        resumeOnGain = wasPlaying
    )
}
