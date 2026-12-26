package com.example.speedalert.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.example.speedalert.R

/**
 * Exact design tokens from Google Stitch "SpeedAlert GPS — Automotive Cockpit" DESIGN.md.
 */
object CockpitColors {
    val Primary = Color(0xFF38BDF8)
    val OnPrimary = Color(0xFF070A12)
    val PrimaryContainer = Color(0xFF00354A)
    val OnPrimaryContainer = Color(0xFFE3F3FF)

    val Secondary = Color(0xFFF59E0B)
    val OnSecondary = Color(0xFF070A12)

    val Error = Color(0xFFB71C1C)
    val OnError = Color(0xFFFFFFFF)
    val ErrorContainer = Color(0xFF680014)
    val OnErrorContainer = Color(0xFFFFDAD9)

    val CrimsonVivid = Color(0xFFFF1744)
    val CrimsonStart = Color(0xFFD50000)
    val CrimsonEnd = Color(0xFF7F0000)
    val OnCrimson = Color(0xFFFFFFFF)
    val DarkRedTrack = Color(0xFF450A0A)

    val AlertYellow = Color(0xFFFACC15)
    val OnAlertYellow = Color(0xFF450A0A)

    val SignalGreen = Color(0xFF22C55E)
    val OnSignalGreen = Color(0xFF052E16)

    val Background = Color(0xFF070A12)
    val OnBackground = Color(0xFFF8FAFC)
    val Surface = Color(0xFF121826)
    val OnSurface = Color(0xFFF8FAFC)
    val SurfaceContainer = Color(0xFF182032)
    val SurfaceContainerHigh = Color(0xFF1E293B)
    val OnSurfaceVariant = Color(0xFF94A3B8)
    val Outline = Color(0xFF1F2A3F)
    val OutlineVariant = Color(0xFF334155)
}

val JostFontFamily = FontFamily(
    Font(R.font.jost_bold, FontWeight.Bold),
    Font(R.font.jost_extrabold, FontWeight.ExtraBold),
)

val InstrumentSansFontFamily = FontFamily(
    Font(R.font.instrument_sans_medium, FontWeight.Medium),
    Font(R.font.instrument_sans_semibold, FontWeight.SemiBold),
    Font(R.font.instrument_sans_bold, FontWeight.Bold),
)

val SplineSansMonoFontFamily = FontFamily(
    Font(R.font.spline_sans_mono_semibold, FontWeight.SemiBold),
    Font(R.font.spline_sans_mono_bold, FontWeight.Bold),
)
