package com.example.focusdesk.wear.presentation.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.MaterialTheme

object WearColors {
    val OledBlack = Color(0xFF000000)
    val Surface = Color(0xFF12151A)
    val Elevated = Color(0xFF191D24)
    val Track = Color(0xFF181C22)
    val Border = Color(0xFF242A33)
    val BorderStrong = Color(0xFF2C3340)

    val Sky = Color(0xFF38BDF8)
    val Green = Color(0xFF22C55E)
    val Amber = Color(0xFFF59E0B)
    val AmberDarkBg = Color(0xFF1A150C)
    val Red = Color(0xFFEF4444)
    val RedSoft = Color(0xFFFCA5A5)
    val RedDarkBg = Color(0xFF1C1214)

    val TextPrimary = Color(0xFFF4F6F8)
    val TextSecondary = Color(0xFFD1D5DB)
    val TextMuted = Color(0xFF9CA3AF)
    val TextSubtle = Color(0xFF6B7280)
}

private val FocusDeskWearColorScheme = ColorScheme(
    primary = WearColors.Sky,
    onPrimary = WearColors.OledBlack,
    secondary = WearColors.Green,
    onSecondary = WearColors.OledBlack,
    error = WearColors.Red,
    onError = WearColors.OledBlack,
    background = WearColors.OledBlack,
    onBackground = WearColors.TextPrimary,
    surfaceContainer = WearColors.Surface,
    onSurface = WearColors.TextPrimary,
    onSurfaceVariant = WearColors.TextMuted
)

@Composable
fun FocusDeskTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = FocusDeskWearColorScheme,
        content = content
    )
}
