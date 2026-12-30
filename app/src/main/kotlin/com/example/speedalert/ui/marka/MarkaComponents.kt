package com.example.speedalert.ui.marka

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
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.example.speedalert.ui.speedometer.AppTab
import com.example.speedalert.ui.theme.MarkaColors
import com.example.speedalert.ui.theme.OverpassFontFamily

/**
 * Circular speed limit traffic sign ("rambu batas kecepatan") used across all screens
 * in the Marka design.
 */
@Composable
fun SpeedLimitSign(
    limitValue: Int,
    outerSize: Dp,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val ringDiameter = outerSize / 1.12f
    val textStr = limitValue.toString()
    val fontFactor = if (textStr.length >= 3) 0.30f else 0.42f
    // The number follows the size of the sign, not the system font size
    val fontSizeSp = with(LocalDensity.current) { (ringDiameter * fontFactor).toSp() }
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
                color = MarkaColors.White,
                radius = outerR,
            )
            val ringR = outerR / 1.12f
            val strokePx = (ringR * 2f) * 0.13f
            drawCircle(
                color = MarkaColors.RedFill,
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
                color = MarkaColors.Ink,
                textAlign = TextAlign.Center,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(top = opticalTopOffset),
        )
    }
}

/**
 * Reusable 3-item bottom tab bar ("Kecepatan", "Alarm", "Perjalanan") from Marka.
 */
@Composable
fun MarkaTabBar(
    selectedTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MarkaColors.White)
            .navigationBarsPadding(),
    ) {
        HorizontalDivider(thickness = 1.dp, color = MarkaColors.Line)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MarkaTabItem(
                label = "Kecepatan",
                icon = Icons.Rounded.Speed,
                selected = selectedTab == AppTab.KECEPATAN,
                onClick = { onSelectTab(AppTab.KECEPATAN) },
                modifier = Modifier.weight(1f),
            )
            MarkaTabItem(
                label = "Alarm",
                icon = Icons.Rounded.NotificationsActive,
                selected = selectedTab == AppTab.ALARM,
                onClick = { onSelectTab(AppTab.ALARM) },
                modifier = Modifier.weight(1f),
            )
            MarkaTabItem(
                label = "Perjalanan",
                icon = Icons.Rounded.Route,
                selected = selectedTab == AppTab.PERJALANAN,
                onClick = { onSelectTab(AppTab.PERJALANAN) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun MarkaTabItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pillColor by animateColorAsState(
        targetValue = if (selected) MarkaColors.Green else MarkaColors.White.copy(alpha = 0f),
        animationSpec = tween(150),
        label = "tabPillColor",
    )
    val iconTint by animateColorAsState(
        targetValue = if (selected) MarkaColors.White else MarkaColors.Muted,
        animationSpec = tween(150),
        label = "tabIconTint",
    )
    val labelColor by animateColorAsState(
        targetValue = if (selected) MarkaColors.Green else MarkaColors.Muted,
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
            maxLines = 1,
        )
    }
}

/**
 * Pill switch matching Screen 6 "Vibration Switch" (52x32dp, MarkaGreen active track).
 */
@Composable
fun MarkaSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) MarkaColors.Green else MarkaColors.Line,
        animationSpec = tween(140),
        label = "markaSwitchTrack",
    )
    val knobOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 0.dp,
        animationSpec = tween(140),
        label = "markaSwitchKnob",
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
                .background(MarkaColors.White),
        )
    }
}

/**
 * Large speed digits. The size comes from the measured text, so one, two, and three digits
 * always fit in [maxWidth] and [maxHeight].
 */
@Composable
fun SpeedDigits(
    text: String,
    color: Color,
    maxWidth: Dp,
    maxHeight: Dp,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val style = TextStyle(
        fontFamily = OverpassFontFamily,
        fontWeight = FontWeight.Black,
        letterSpacing = (-0.03).em,
        fontFeatureSettings = "tnum",
        platformStyle = PlatformTextStyle(includeFontPadding = false),
    )
    val widthEm = remember(text, density) {
        with(density) {
            val probe = 100.dp
            measurer.measure(text, style.copy(fontSize = probe.toSp()), softWrap = false).size.width / probe.toPx()
        }
    }
    val digitSize = min(maxWidth / (widthEm + 0.02f), maxHeight).coerceIn(36.dp, 224.dp)
    val digitSp = with(density) { digitSize.toSp() }
    Text(
        text = text,
        style = style.copy(fontSize = digitSp, lineHeight = digitSp, color = color),
        maxLines = 1,
        softWrap = false,
        modifier = modifier,
    )
}

/** One value with its label below, for the trip panels. The value shrinks when the column is narrow. */
@Composable
fun TripMetricItem(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MarkaColors.Ink,
    labelColor: Color = MarkaColors.Muted,
    compact: Boolean = false,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        OneLineText(
            text = value,
            maxFontSize = if (compact) 18.sp else 22.sp,
            style = TextStyle(
                fontFamily = OverpassFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontFeatureSettings = "tnum",
                color = valueColor,
            ),
        )
        Text(
            text = label,
            fontFamily = OverpassFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = if (compact) 13.sp else 14.sp,
            color = labelColor,
            maxLines = 1,
        )
    }
}

/** Text on one line that gets smaller, down to 12 sp, before it is cut. */
@Composable
fun OneLineText(
    text: String,
    maxFontSize: TextUnit,
    style: TextStyle,
    modifier: Modifier = Modifier,
) {
    BasicText(
        text = text,
        style = style,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = maxFontSize, stepSize = 0.5.sp),
        modifier = modifier,
    )
}
