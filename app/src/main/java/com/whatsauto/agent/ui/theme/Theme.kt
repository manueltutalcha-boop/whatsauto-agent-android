package com.whatsauto.agent.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val WhatsAutoDarkColorScheme = darkColorScheme(
    primary = AccentEmerald,
    onPrimary = BackgroundDark,
    primaryContainer = AccentEmeraldMuted,
    onPrimaryContainer = AccentEmerald,
    secondary = AccentAmber,
    onSecondary = BackgroundDark,
    secondaryContainer = AccentAmberMuted,
    onSecondaryContainer = AccentAmber,
    error = AccentRed,
    onError = TextPrimary,
    errorContainer = AccentRedMuted,
    onErrorContainer = AccentRed,
    background = BackgroundDark,
    onBackground = TextPrimary,
    surface = SurfaceDark,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = BorderSubtle,
    outlineVariant = BorderSubtle
)

@Composable
fun WhatsAutoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = WhatsAutoDarkColorScheme,
        typography = WhatsAutoTypography,
        content = content
    )
}
