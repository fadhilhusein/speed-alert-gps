package com.example.speedalert.ui.speedometer

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val INDONESIAN_LOCALE: Locale = Locale.forLanguageTag("id-ID")

fun formatDistance(distance: Double, unitLabel: String): String {
    return String.format(INDONESIAN_LOCALE, "%.1f %s", distance, unitLabel)
}

fun formatDurationLong(totalSeconds: Int): String {
    if (totalSeconds <= 0) return "0 detik"
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return when {
        minutes > 0 && seconds > 0 -> "$minutes menit $seconds detik"
        minutes > 0 -> "$minutes menit"
        else -> "$seconds detik"
    }
}

fun formatClock(timestampMs: Long): String {
    val sdf = SimpleDateFormat("HH.mm", INDONESIAN_LOCALE)
    return sdf.format(Date(timestampMs))
}

fun formatDateHeading(timestampMs: Long): String {
    val sdf = SimpleDateFormat("EEEE, d MMMM", INDONESIAN_LOCALE)
    val raw = sdf.format(Date(timestampMs))
    return raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(INDONESIAN_LOCALE) else it.toString() }
}
