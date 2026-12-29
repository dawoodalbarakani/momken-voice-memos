package com.momken.voicememos

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val MemoLightColors = lightColorScheme(
    primary = Color(0xFFC83F3A),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFE2DE),
    onPrimaryContainer = Color(0xFF410006),
    secondary = Color(0xFF765A55),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF8DED8),
    onSecondaryContainer = Color(0xFF2C1512),
    background = Color(0xFFF7F6F2),
    onBackground = Color(0xFF242321),
    surface = Color(0xFFFFFEFC),
    onSurface = Color(0xFF242321),
    surfaceVariant = Color(0xFFECEAE5),
    onSurfaceVariant = Color(0xFF706D67),
    outline = Color(0xFF8B8780),
    outlineVariant = Color(0xFFD6D2CA),
    error = Color(0xFFBA1A1A)
)

private val MemoDarkColors = darkColorScheme(
    primary = Color(0xFFFF8A80),
    onPrimary = Color(0xFF690006),
    primaryContainer = Color(0xFF930F17),
    onPrimaryContainer = Color(0xFFFFDAD6),
    secondary = Color(0xFFE7BDB5),
    onSecondary = Color(0xFF442925),
    secondaryContainer = Color(0xFF5D3F3A),
    onSecondaryContainer = Color(0xFFFFDAD4),
    background = Color(0xFF171615),
    onBackground = Color(0xFFE9E5DE),
    surface = Color(0xFF211F1D),
    onSurface = Color(0xFFE9E5DE),
    surfaceVariant = Color(0xFF35322F),
    onSurfaceVariant = Color(0xFFC1BBB2),
    outline = Color(0xFF8D8780),
    outlineVariant = Color(0xFF4A4540),
    error = Color(0xFFFFB4AB)
)

@Composable
fun VoiceMemosTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) MemoDarkColors else MemoLightColors,
        content = content
    )
}
