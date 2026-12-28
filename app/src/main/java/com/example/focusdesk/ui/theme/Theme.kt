package com.example.focusdesk.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val FocusDeskDarkColorScheme = darkColorScheme(
    primary = FdColors.Sky,
    onPrimary = FdColors.Bg,
    secondary = FdColors.Green,
    onSecondary = FdColors.Bg,
    tertiary = FdColors.Amber,
    onTertiary = FdColors.Bg,
    background = FdColors.Bg,
    onBackground = FdColors.TextPrimary,
    surface = FdColors.Surface,
    onSurface = FdColors.TextPrimary,
    surfaceVariant = FdColors.Elevated,
    onSurfaceVariant = FdColors.TextMuted,
    outline = FdColors.Border,
    outlineVariant = FdColors.Divider,
    error = FdColors.Red,
    onError = FdColors.Bg
)

@Composable
fun FocusDeskTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = FocusDeskDarkColorScheme,
        typography = Typography,
        content = content
    )
}
