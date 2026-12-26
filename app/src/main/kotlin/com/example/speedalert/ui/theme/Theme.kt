package com.example.speedalert.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val RambuColorScheme = lightColorScheme(
    primary = RambuColors.Green,
    onPrimary = RambuColors.White,
    primaryContainer = RambuColors.GreenFill,
    onPrimaryContainer = RambuColors.White,
    secondary = RambuColors.YellowFill,
    onSecondary = RambuColors.Ink,
    error = RambuColors.RedFill,
    onError = RambuColors.White,
    background = RambuColors.Surface,
    onBackground = RambuColors.Ink,
    surface = RambuColors.White,
    onSurface = RambuColors.Ink,
    surfaceVariant = RambuColors.Surface,
    onSurfaceVariant = RambuColors.Muted,
    outline = RambuColors.Line,
)

@Composable
fun SpeedAlertGPSTheme(
    darkTheme: Boolean = false,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = RambuColorScheme,
        typography = Typography,
        content = content,
    )
}
