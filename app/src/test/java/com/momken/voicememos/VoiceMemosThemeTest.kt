package com.momken.voicememos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import androidx.compose.ui.graphics.Color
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
        assertEquals(Color(0xFFC83F3A), MemoLightColors.primary)
        assertEquals(Color(0xFFFF8A80), MemoDarkColors.primary)
        assertNotEquals(MemoLightColors.background, MemoLightColors.surface)
        assertNotEquals(MemoDarkColors.background, MemoDarkColors.surface)
    }

    @Test
    fun darkThemeUsesReadableNeutralSurfaceHierarchy() {
        assertNotEquals(MemoDarkColors.surface, MemoDarkColors.surfaceVariant)
        assertNotEquals(MemoDarkColors.onSurface, MemoDarkColors.onSurfaceVariant)
        assertEquals(Color(0xFF121214), MemoDarkColors.background)
    }
}
