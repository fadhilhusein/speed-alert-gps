package com.example.speedalert.ui.speedometer

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.speedalert.ui.theme.OverpassFontFamily
import com.example.speedalert.ui.theme.RambuColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Circular speed limit traffic sign ("Rambu Batas Kecepatan") used across all screens
 * in the Claude - Rambu design.
 */
@Composable
fun RambuLimitSign(
    limitValue: Int,
    outerSize: Dp,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val ringDiameter = outerSize / 1.12f
    val textStr = limitValue.toString()
    val fontFactor = if (textStr.length >= 3) 0.30f else 0.42f
    val fontSizeSp = (ringDiameter.value * fontFactor).sp
    val opticalTopOffset = (ringDiameter.value * 0.03f).dp

    Box(
        modifier = modifier
            .size(outerSize)
            .clip(CircleShape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(role = Role.Button, onClick = onClick)
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val outerR = size.minDimension / 2f
            drawCircle(
                color = RambuColors.White,
                radius = outerR,
            )
            val ringR = outerR / 1.12f
            val strokePx = (ringR * 2f) * 0.13f
            drawCircle(
                color = RambuColors.RedFill,
                radius = ringR - strokePx / 2f,
                style = Stroke(width = strokePx),
            )
        }

        Text(
            text = textStr,
            style = TextStyle(
                fontFamily = OverpassFontFamily,
                fontWeight = FontWeight.Black,
                fontSize = fontSizeSp,
                fontFeatureSettings = "tnum",
                color = RambuColors.Ink,
                textAlign = TextAlign.Center,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
            modifier = Modifier.padding(top = opticalTopOffset),
        )
    }
}

/**
 * Reusable 3-item bottom tab bar ("Kecepatan", "Alarm", "Perjalanan") from Claude - Rambu.
 */
@Composable
fun RambuTabBar(
    selectedTab: RambuTab,
    onSelectTab: (RambuTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(RambuColors.White)
            .navigationBarsPadding(),
    ) {
        HorizontalDivider(thickness = 1.dp, color = RambuColors.Line)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RambuTabItem(
                label = "Kecepatan",
                icon = Icons.Rounded.Speed,
                selected = selectedTab == RambuTab.KECEPATAN,
                onClick = { onSelectTab(RambuTab.KECEPATAN) },
                modifier = Modifier.weight(1f),
            )
            RambuTabItem(
                label = "Alarm",
                icon = Icons.Rounded.NotificationsActive,
                selected = selectedTab == RambuTab.ALARM,
                onClick = { onSelectTab(RambuTab.ALARM) },
                modifier = Modifier.weight(1f),
            )
            RambuTabItem(
                label = "Perjalanan",
                icon = Icons.Rounded.Route,
                selected = selectedTab == RambuTab.PERJALANAN,
                onClick = { onSelectTab(RambuTab.PERJALANAN) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun RambuTabItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pillColor by animateColorAsState(
        targetValue = if (selected) RambuColors.Green else RambuColors.White.copy(alpha = 0f),
        animationSpec = tween(150),
        label = "tabPillColor",
    )
    val iconTint by animateColorAsState(
        targetValue = if (selected) RambuColors.White else RambuColors.Muted,
        animationSpec = tween(150),
        label = "tabIconTint",
    )
    val labelColor by animateColorAsState(
        targetValue = if (selected) RambuColors.Green else RambuColors.Muted,
        animationSpec = tween(150),
        label = "tabLabelColor",
    )

    Column(
        modifier = modifier
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .width(64.dp)
                .height(32.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(pillColor),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(24.dp),
            )
        }
        Text(
            text = label,
            fontFamily = OverpassFontFamily,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
            fontSize = 13.sp,
            color = labelColor,
        )
    }
}

/**
 * Pill switch matching Screen 6 "Vibration Switch" (52x32dp, RambuGreen active track).
 */
@Composable
fun RambuSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) RambuColors.Green else RambuColors.Line,
        animationSpec = tween(140),
        label = "rambuSwitchTrack",
    )
    val knobOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 0.dp,
        animationSpec = tween(140),
        label = "rambuSwitchKnob",
    )

    Box(
        modifier = modifier
            .width(52.dp)
            .height(32.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(trackColor)
            .clickable(role = Role.Switch) { onCheckedChange(!checked) }
            .padding(4.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = knobOffset)
                .size(24.dp)
                .clip(CircleShape)
                .background(RambuColors.White),
        )
    }
}

private val INDONESIAN_LOCALE: Locale = Locale.forLanguageTag("id-ID")

fun formatRambuDistance(distance: Double, unitLabel: String): String {
    return String.format(INDONESIAN_LOCALE, "%.1f %s", distance, unitLabel)
}

fun formatRambuDurationLong(totalSeconds: Int): String {
    if (totalSeconds <= 0) return "0 detik"
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return when {
        minutes > 0 && seconds > 0 -> "$minutes menit $seconds detik"
        minutes > 0 -> "$minutes menit"
        else -> "$seconds detik"
    }
}

fun formatRambuClock(timestampMs: Long): String {
    val sdf = SimpleDateFormat("HH.mm", INDONESIAN_LOCALE)
    return sdf.format(Date(timestampMs))
}

fun formatRambuDateHeading(timestampMs: Long): String {
    val sdf = SimpleDateFormat("EEEE, d MMMM", INDONESIAN_LOCALE)
    val raw = sdf.format(Date(timestampMs))
    return raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(INDONESIAN_LOCALE) else it.toString() }
}
