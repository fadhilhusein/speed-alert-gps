package com.example.speedalert.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.example.speedalert.R

/**
 * Exact design tokens from the "Claude - Rambu" page in gps-speedometer-app.pen.
 */
object RambuColors {
    val Green = Color(0xFF00573F)
    val GreenFill = Color(0xFF007A58)
    val Yellow = Color(0xFFFFD75E)
    val YellowFill = Color(0xFFFFB800)
    val Red = Color(0xFF98101A)
    val RedFill = Color(0xFFC9202B)
    val RedFlash = Color(0xFFE11D2E)
    val RedFillFlash = Color(0xFFFF3344)
    val Slate = Color(0xFF36423D)
    val Ink = Color(0xFF14201B)
    val Muted = Color(0xFF52605A)
    val White = Color(0xFFFFFFFF)
    val Surface = Color(0xFFEEF3F0)
    val Line = Color(0xFFCDD8D2)
    val ChartArea = Color(0xFF4FB593)
}

val OverpassFontFamily = FontFamily(
    Font(R.font.overpass_medium, FontWeight.Medium),
    Font(R.font.overpass_semibold, FontWeight.SemiBold),
    Font(R.font.overpass_bold, FontWeight.Bold),
    Font(R.font.overpass_extrabold, FontWeight.ExtraBold),
    Font(R.font.overpass_black, FontWeight.Black),
)
