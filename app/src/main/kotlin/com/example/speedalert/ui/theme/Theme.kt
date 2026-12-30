package com.example.speedalert.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val MarkaColorScheme = lightColorScheme(
    primary = MarkaColors.Green,
    onPrimary = MarkaColors.White,
    primaryContainer = MarkaColors.GreenFill,
    onPrimaryContainer = MarkaColors.White,
    secondary = MarkaColors.YellowFill,
    onSecondary = MarkaColors.Ink,
    error = MarkaColors.RedFill,
    onError = MarkaColors.White,
    background = MarkaColors.Surface,
    onBackground = MarkaColors.Ink,
    surface = MarkaColors.White,
    onSurface = MarkaColors.Ink,
    surfaceVariant = MarkaColors.Surface,
    onSurfaceVariant = MarkaColors.Muted,
    outline = MarkaColors.Line,
)

@Composable
fun SpeedAlertGPSTheme(
    darkTheme: Boolean = false,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = MarkaColorScheme,
        typography = Typography,
        content = content,
    )
}
