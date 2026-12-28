package com.example.speedalert.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.example.speedalert.R

/**
 * Exact design tokens from "Page 1" (VELOX GPS) in gps-speedometer-app.pen.
 */
object VeloxColors {
    val BgCanvas = Color(0xFF0B0D10)
    val BgSurface = Color(0xFF13171D)
    val BgSurfaceAlt = Color(0xFF1A2029)
    val BgElevated = Color(0xFF202733)
    val BgStrip = Color(0xFF10141A)
    val BgRail = Color(0xFF10141B)
    val BgTabCapsule = Color(0xFF151A22)

    val BgAlarm = Color(0xFF19090C)
    val BgAlarmFlash = Color(0xFF6E0E1A)
    val BgAlarmCard = Color(0xFF260E13)
    val BgAlarmCardFlash = Color(0xFF421119)
    val BgAlarmBtn = Color(0xFF2E1117)
    val BgAlarmStrip = Color(0xFF220C10)
    val BgAlarmRail = Color(0xFF200A0E)
    val BgAlarmCapsule = Color(0xFF220D11)

    val BorderSubtle = Color(0xFF232B38)
    val BorderStrong = Color(0xFF333F52)
    val BorderAlarm = Color(0xFF7F1D1D)
    val BorderAlarmStrong = Color(0xFF991B1B)

    val TextPrimary = Color(0xFFF4F7FB)
    val TextSecondary = Color(0xFF94A3B8)
    val TextMuted = Color(0xFF64748B)
    val TextInverse = Color(0xFF0B0D10)

    val AccentAmber = Color(0xFFF59E0B)
    val AccentAmberSoft = Color(0x22F59E0B)
    val AccentAmberBorder = Color(0x66F59E0B)

    val StatusSafe = Color(0xFF10B981)
    val StatusSafeSoft = Color(0x2210B981)
    val StatusSafeBorder = Color(0x4410B981)

    val StatusDanger = Color(0xFFEF4444)
    val StatusDangerSoft = Color(0x26EF4444)
    val DangerPink = Color(0xFFFCA5A5)
    val DangerPinkLight = Color(0xFFFEE2E2)
    val DangerRedLight = Color(0xFFF87171)
}

val ChakraPetchFontFamily = FontFamily(
    Font(R.font.chakra_petch_semibold, FontWeight.SemiBold),
    Font(R.font.chakra_petch_bold, FontWeight.Bold),
)

val SpaceGroteskFontFamily = FontFamily(
    Font(R.font.space_grotesk_semibold, FontWeight.SemiBold),
    Font(R.font.space_grotesk_bold, FontWeight.Bold),
)

val DmSansFontFamily = FontFamily(
    Font(R.font.dm_sans_regular, FontWeight.Normal),
    Font(R.font.dm_sans_medium, FontWeight.Medium),
    Font(R.font.dm_sans_semibold, FontWeight.SemiBold),
    Font(R.font.dm_sans_bold, FontWeight.Bold),
)

val IbmPlexMonoFontFamily = FontFamily(
    Font(R.font.ibm_plex_mono_regular, FontWeight.Normal),
    Font(R.font.ibm_plex_mono_medium, FontWeight.Medium),
    Font(R.font.ibm_plex_mono_semibold, FontWeight.SemiBold),
    Font(R.font.ibm_plex_mono_bold, FontWeight.Bold),
)
