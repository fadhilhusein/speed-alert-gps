package com.example.speedalert.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val CockpitDarkColorScheme = darkColorScheme(
    primary = CockpitColors.Primary,
    onPrimary = CockpitColors.OnPrimary,
    primaryContainer = CockpitColors.PrimaryContainer,
    onPrimaryContainer = CockpitColors.OnPrimaryContainer,
    secondary = CockpitColors.Secondary,
    onSecondary = CockpitColors.OnSecondary,
    error = CockpitColors.Error,
    onError = CockpitColors.OnError,
    errorContainer = CockpitColors.ErrorContainer,
    onErrorContainer = CockpitColors.OnErrorContainer,
    background = CockpitColors.Background,
    onBackground = CockpitColors.OnBackground,
    surface = CockpitColors.Surface,
    onSurface = CockpitColors.OnSurface,
    surfaceVariant = CockpitColors.SurfaceContainer,
    onSurfaceVariant = CockpitColors.OnSurfaceVariant,
    outline = CockpitColors.Outline,
    outlineVariant = CockpitColors.OutlineVariant,
)

@Composable
fun SpeedAlertGPSTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = CockpitDarkColorScheme,
        typography = Typography,
        content = content,
    )
}
