package com.momken.voicememos

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WhatsNewVersionTest {
    @Test
    fun showsForANewerInstalledVersion() {
        assertTrue(shouldShowWhatsNew(currentVersionCode = 2, lastSeenVersionCode = 1))
    }

    @Test
    fun doesNotRepeatForTheVersionAlreadySeen() {
        assertFalse(shouldShowWhatsNew(currentVersionCode = 2, lastSeenVersionCode = 2))
    }

    @Test
    fun doesNotShowWhenStoredVersionIsAhead() {
        assertFalse(shouldShowWhatsNew(currentVersionCode = 1, lastSeenVersionCode = 2))
    }
}
