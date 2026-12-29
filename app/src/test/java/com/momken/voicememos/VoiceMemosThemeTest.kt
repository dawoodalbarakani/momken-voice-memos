package com.momken.voicememos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class VoiceMemosThemeTest {
    @Test
    fun spacingTokensFollowFourDpRhythm() {
        assertEquals(4f, MemoSpacing.xSmall.value)
        assertEquals(8f, MemoSpacing.small.value)
        assertEquals(12f, MemoSpacing.medium.value)
        assertEquals(16f, MemoSpacing.large.value)
        assertEquals(24f, MemoSpacing.xLarge.value)
        assertEquals(32f, MemoSpacing.xxLarge.value)
    }

    @Test
    fun lightAndDarkThemesShareBrandAccent() {
        assertEquals(0xFFC83F3AL.toInt(), MemoLightColors.primary.value.toLong().toInt())
        assertEquals(0xFFFF8A80L.toInt(), MemoDarkColors.primary.value.toLong().toInt())
        assertNotEquals(MemoLightColors.background, MemoLightColors.surface)
        assertNotEquals(MemoDarkColors.background, MemoDarkColors.surface)
    }

    @Test
    fun darkThemeUsesReadableNeutralSurfaceHierarchy() {
        assertNotEquals(MemoDarkColors.surface, MemoDarkColors.surfaceVariant)
        assertNotEquals(MemoDarkColors.onSurface, MemoDarkColors.onSurfaceVariant)
        assertEquals(0xFF121214L.toInt(), MemoDarkColors.background.value.toLong().toInt())
    }
}
