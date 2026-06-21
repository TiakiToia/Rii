package com.remotehub.android.presentation.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Dark-first per spec. The dark scheme uses true black (#000000) as the
 * surface, not a dark gray — this is what makes it OLED-friendly (pixels for
 * black content are actually off, which matters most for the always-visible
 * Low-Power Remote Mode described in ARCHITECTURE.md §7).
 */
private val DarkColors = darkColorScheme(
    primary = Color(0xFF8AB4F8),
    background = Color(0xFF000000),
    surface = Color(0xFF000000),
    onBackground = Color(0xFFE3E3E3),
    onSurface = Color(0xFFE3E3E3),
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF1A73E8),
)

@Composable
fun RemoteHubTheme(
    useDarkTheme: Boolean = true, // dark-first default per spec, not following system by default
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (useDarkTheme) DarkColors else LightColors,
        content = content,
    )
}
