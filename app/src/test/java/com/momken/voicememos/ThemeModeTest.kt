package com.momken.voicememos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeModeTest {
    @Test
    fun systemModeFollowsDeviceAppearance() {
        assertTrue(ThemeMode.SYSTEM.resolveDarkTheme(true))
        assertFalse(ThemeMode.SYSTEM.resolveDarkTheme(false))
    }

    @Test
    fun explicitModesOverrideDeviceAppearance() {
        assertFalse(ThemeMode.LIGHT.resolveDarkTheme(true))
        assertFalse(ThemeMode.LIGHT.resolveDarkTheme(false))
        assertTrue(ThemeMode.DARK.resolveDarkTheme(true))
        assertTrue(ThemeMode.DARK.resolveDarkTheme(false))
    }

    @Test
    fun storedValuesRoundTripAndUnknownValuesFallBackToSystem() {
        ThemeMode.values().forEach { mode ->
            assertEquals(mode, ThemeMode.fromStorageValue(mode.storageValue))
        }
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStorageValue(null))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStorageValue("unexpected"))
    }
}
