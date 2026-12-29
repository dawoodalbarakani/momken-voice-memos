package com.momken.voicememos

import org.junit.Assert.assertEquals
import org.junit.Test

class AudioFocusPolicyTest {
    @Test
    fun transientFocusLossPausesAndSchedulesResumeOnlyWhenPlaying() {
        assertEquals(
            AudioFocusDecision(pausePlayback = true, resumeOnGain = true),
            audioFocusDecision(AudioFocusEvent.TRANSIENT_LOSS, wasPlaying = true, resumePending = false)
        )
        assertEquals(
            AudioFocusDecision(),
            audioFocusDecision(AudioFocusEvent.TRANSIENT_LOSS, wasPlaying = false, resumePending = false)
        )
    }

    @Test
    fun focusGainResumesOnlyWhenTransientLossInterruptedPlayback() {
        assertEquals(
            AudioFocusDecision(resumePlayback = true),
            audioFocusDecision(AudioFocusEvent.GAIN, wasPlaying = false, resumePending = true)
        )
        assertEquals(
            AudioFocusDecision(),
            audioFocusDecision(AudioFocusEvent.GAIN, wasPlaying = false, resumePending = false)
        )
    }

    @Test
    fun permanentFocusLossNeverSchedulesAutomaticResume() {
        assertEquals(
            AudioFocusDecision(pausePlayback = true),
            audioFocusDecision(AudioFocusEvent.LOSS, wasPlaying = true, resumePending = true)
        )
    }

    @Test
    fun transientDuckUsesPausePolicyForSpeechContent() {
        assertEquals(
            AudioFocusDecision(pausePlayback = true, resumeOnGain = true),
            audioFocusDecision(AudioFocusEvent.TRANSIENT_DUCK, wasPlaying = true, resumePending = false)
        )
    }
}
