package com.example.speedalert.ui.velox

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowLeft
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowRight
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowUp
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.speedalert.domain.GpsStatus
import com.example.speedalert.domain.SpeedUnit
import com.example.speedalert.ui.speedometer.RambuTab
import com.example.speedalert.ui.speedometer.SpeedometerUiState
import com.example.speedalert.ui.theme.ChakraPetchFontFamily
import com.example.speedalert.ui.theme.DmSansFontFamily
import com.example.speedalert.ui.theme.IbmPlexMonoFontFamily
import com.example.speedalert.ui.theme.VeloxColors
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private const val DIAL_START_DEG = 150f
private const val DIAL_SWEEP_DEG = 240f

/**
 * Reusable Telemetry Tile ("m2SLtN") from Page 1 UI Component Kit.
 */
@Composable
fun VeloxTelemetryTile(
    label: String,
    value: String,
    unit: String,
    valueColor: Color = VeloxColors.TextPrimary,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = VeloxColors.BgSurface,
        border = BorderStroke(1.dp, VeloxColors.BorderSubtle),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = label,
                fontFamily = IbmPlexMonoFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 10.sp,
                letterSpacing = 0.6.sp,
                color = VeloxColors.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = value,
                    style = TextStyle(
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        fontFeatureSettings = "tnum",
                        color = valueColor,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                    maxLines = 1,
                )
                Text(
                    text = unit,
                    fontFamily = DmSansFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    color = VeloxColors.TextSecondary,
                    maxLines = 1,
                    modifier = Modifier.padding(bottom = 2.dp),
                )
            }
        }
    }
}

/**
 * Portrait 4-tab capsule bottom navigation ("ec5Qp") from Page 1.
 */
@Composable
fun VeloxBottomTabBar(
    selectedTab: RambuTab,
    isAlarmState: Boolean,
    onSelectTab: (RambuTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 10.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = if (isAlarmState) VeloxColors.BgAlarmCapsule else VeloxColors.BgTabCapsule,
            border = BorderStroke(
                width = 1.dp,
                color = if (isAlarmState) VeloxColors.BorderAlarm else VeloxColors.BorderSubtle,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                VeloxBottomTabItem(
                    label = "Speedo",
                    icon = Icons.Rounded.Speed,
                    selected = selectedTab == RambuTab.KECEPATAN,
                    onClick = { onSelectTab(RambuTab.KECEPATAN) },
                    modifier = Modifier.weight(1f),
                )
                VeloxBottomTabItem(
                    label = "Batas Alarm",
                    icon = Icons.Rounded.NotificationsActive,
                    selected = selectedTab == RambuTab.ALARM,
                    onClick = { onSelectTab(RambuTab.ALARM) },
                    modifier = Modifier.weight(1f),
                )
                VeloxBottomTabItem(
                    label = "Riwayat",
                    icon = Icons.AutoMirrored.Rounded.TrendingUp,
                    selected = selectedTab == RambuTab.PERJALANAN,
                    onClick = { onSelectTab(RambuTab.PERJALANAN) },
                    modifier = Modifier.weight(1f),
                )
                VeloxBottomTabItem(
                    label = "HUD",
                    icon = Icons.Rounded.OpenInFull,
                    selected = selectedTab == RambuTab.HUD,
                    onClick = { onSelectTab(RambuTab.HUD) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun VeloxBottomTabItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val bg by animateColorAsState(
        targetValue = if (selected) VeloxColors.AccentAmberSoft else Color.Transparent,
        animationSpec = tween(150),
        label = "veloxTabBg",
    )
    val fg by animateColorAsState(
        targetValue = if (selected) VeloxColors.AccentAmber else VeloxColors.TextMuted,
        animationSpec = tween(150),
        label = "veloxTabFg",
    )

    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(24.dp))
            .background(bg)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = fg,
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontFamily = DmSansFontFamily,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            fontSize = 10.sp,
            color = fg,
            maxLines = 1,
        )
    }
}

/**
 * Collapsible Landscape left Navigation Rail ("fndyK") from Page 1.
 * Toggles smoothly between expanded (74dp with labels) and collapsed (46dp icon-only).
 */
@Composable
fun VeloxLandscapeNavRail(
    uiState: SpeedometerUiState,
    selectedTab: RambuTab,
    isAlarmState: Boolean,
    onSelectTab: (RambuTab) -> Unit,
    onToggleCollapse: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val collapsed = uiState.isLandscapeMenuCollapsed
    val railWidth by animateDpAsState(
        targetValue = if (collapsed) 46.dp else 74.dp,
        animationSpec = tween(180),
        label = "landscapeRailWidth",
    )

    Row(modifier = modifier.fillMaxHeight()) {
        Column(
            modifier = Modifier
                .width(railWidth)
                .fillMaxHeight()
                .background(if (isAlarmState) VeloxColors.BgAlarmRail else VeloxColors.BgRail)
                .padding(vertical = 10.dp, horizontal = if (collapsed) 4.dp else 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top Collapse / Expand Toggle Button
            Box(
                modifier = Modifier
                    .size(if (collapsed) 34.dp else 36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (collapsed) VeloxColors.BgSurfaceAlt else VeloxColors.AccentAmber)
                    .clickable(role = Role.Button, onClick = onToggleCollapse),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (collapsed) {
                        Icons.Rounded.KeyboardDoubleArrowRight
                    } else {
                        Icons.Rounded.KeyboardDoubleArrowLeft
                    },
                    contentDescription = if (collapsed) "Buka label menu" else "Ciutkan menu kiri",
                    tint = if (collapsed) VeloxColors.AccentAmber else VeloxColors.TextInverse,
                    modifier = Modifier.size(18.dp),
                )
            }

            // 4 Rail Destinations
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                VeloxRailItem(
                    label = "Speedo",
                    icon = Icons.Rounded.Speed,
                    selected = selectedTab == RambuTab.KECEPATAN,
                    collapsed = collapsed,
                    onClick = { onSelectTab(RambuTab.KECEPATAN) },
                )
                VeloxRailItem(
                    label = "Alarm",
                    icon = Icons.Rounded.NotificationsActive,
                    selected = selectedTab == RambuTab.ALARM,
                    collapsed = collapsed,
                    onClick = { onSelectTab(RambuTab.ALARM) },
                )
                VeloxRailItem(
                    label = "Riwayat",
                    icon = Icons.AutoMirrored.Rounded.TrendingUp,
                    selected = selectedTab == RambuTab.PERJALANAN,
                    collapsed = collapsed,
                    onClick = { onSelectTab(RambuTab.PERJALANAN) },
                )
                VeloxRailItem(
                    label = "HUD",
                    icon = Icons.Rounded.OpenInFull,
                    selected = selectedTab == RambuTab.HUD,
                    collapsed = collapsed,
                    onClick = { onSelectTab(RambuTab.HUD) },
                )
            }

            // Bottom Satellite Pill (dot-only when collapsed)
            val gpsOk = uiState.isSimulationMode || uiState.gpsStatus == GpsStatus.LOCKED
            val pillBg = if (gpsOk) VeloxColors.StatusSafeSoft else VeloxColors.AccentAmberSoft
            val pillFg = if (gpsOk) VeloxColors.StatusSafe else VeloxColors.AccentAmber
            val satText = when {
                uiState.isSimulationMode -> "SIM"
                uiState.satellitesUsed > 0 -> "${uiState.satellitesUsed}S"
                uiState.gpsStatus == GpsStatus.LOCKED -> "GPS"
                else -> "0S"
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(pillBg)
                    .padding(horizontal = if (collapsed) 6.dp else 7.dp, vertical = 4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(pillFg),
                )
                if (!collapsed) {
                    Text(
                        text = satText,
                        fontFamily = IbmPlexMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        color = pillFg,
                    )
                }
            }
        }

        // Right 1dp border
        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(if (isAlarmState) VeloxColors.BorderAlarm else VeloxColors.BorderSubtle),
        )
    }
}

@Composable
private fun VeloxRailItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    collapsed: Boolean,
    onClick: () -> Unit,
) {
    val bg = if (selected) VeloxColors.AccentAmberSoft else Color.Transparent
    val fg = if (selected) VeloxColors.AccentAmber else VeloxColors.TextMuted
    Column(
        modifier = Modifier
            .width(if (collapsed) 36.dp else 58.dp)
            .height(if (collapsed) 36.dp else 48.dp)
            .clip(RoundedCornerShape(if (collapsed) 11.dp else 14.dp))
            .background(bg)
            .clickable(role = Role.Tab, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = fg,
            modifier = Modifier.size(19.dp),
        )
        if (!collapsed) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                fontFamily = DmSansFontFamily,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 9.sp,
                color = fg,
                maxLines = 1,
            )
        }
    }
}

/**
 * Amber pill toggle switch from Page 1.
 */
@Composable
fun VeloxSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    width: Dp = 44.dp,
    height: Dp = 24.dp,
) {
    val knobSize = height - 6.dp
    val trackColor by animateColorAsState(
        targetValue = if (checked) VeloxColors.AccentAmber else Color(0xFF263040),
        animationSpec = tween(140),
        label = "veloxSwitchTrack",
    )
    val knobOffset by animateDpAsState(
        targetValue = if (checked) width - knobSize - 6.dp else 0.dp,
        animationSpec = tween(140),
        label = "veloxSwitchOffset",
    )

    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .clip(CircleShape)
            .background(trackColor)
            .clickable(role = Role.Switch) { onCheckedChange(!checked) }
            .padding(3.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = knobOffset)
                .size(knobSize)
                .clip(CircleShape)
                .background(if (checked) VeloxColors.TextInverse else VeloxColors.TextSecondary),
        )
    }
}

/**
 * Speedometer Gauge Stage Card ("Speedometer Stage" / "Alarm Gauge Stage") with 240° radial dial,
 * scale labels, limit marker, top tags, center Chakra Petch readout, and bottom status pill.
 */
@Composable
fun VeloxSpeedometerStage(
    uiState: SpeedometerUiState,
    activeAlarmSeconds: Int,
    flashPhase: Float,
    onLimitTagClick: () -> Unit,
    onUnitClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isOverspeed = uiState.isOverspeeding
    val isApproaching = uiState.isApproachingLimit
    val hasSpeed = uiState.hasReadableSpeed
    val maxScale = if (uiState.displaySpeedLimit > 160 || uiState.displaySpeed > 165) 240f else 180f

    val animatedSpeed by animateFloatAsState(
        targetValue = if (hasSpeed) uiState.displaySpeed.toFloat().coerceIn(0f, maxScale) else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "veloxDialSweep",
    )

    val cardBg = if (isOverspeed) {
        if (!uiState.isAlarmSnoozed) {
            androidx.compose.ui.graphics.lerp(VeloxColors.BgAlarmCard, VeloxColors.BgAlarmCardFlash, flashPhase)
        } else {
            VeloxColors.BgAlarmCard
        }
    } else {
        VeloxColors.BgSurface
    }
    val cardBorder = if (isOverspeed) {
        BorderStroke(2.dp, VeloxColors.StatusDanger)
    } else {
        BorderStroke(1.dp, VeloxColors.BorderSubtle)
    }

    val textMeasurer = rememberTextMeasurer()

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = cardBg,
        border = cardBorder,
        modifier = modifier,
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            // The dial fills the space between the header tags and the status pill
            val isNarrow = maxWidth < 280.dp
            val headerHeight = 40.dp
            val footerHeight = 44.dp
            val dialStroke = if (maxHeight < 285.dp) 14.dp else 16.dp
            val dialRadius = minOf(
                (maxWidth - 32.dp - dialStroke) / 2,
                (maxHeight - headerHeight - footerHeight - dialStroke) / 1.5f,
            ).coerceAtLeast(40.dp)
            val dialHeight = dialRadius * 1.5f + dialStroke
            val dialTop = headerHeight + ((maxHeight - headerHeight - footerHeight - dialHeight) / 2).coerceAtLeast(0.dp)
            val dialCenterY = dialTop + dialStroke / 2 + dialRadius
            val showScaleNumbers = dialRadius >= 108.dp
            // Three digits must fit inside the ticks and the scale numbers
            val digitSpace = dialRadius - dialStroke / 2 - if (showScaleNumbers) 38.dp else 18.dp
            val digitSize = (digitSpace * 2 / 1.95f).coerceIn(28.dp, 78.dp)

            // Top-left & Top-right header tags
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val leftTagText = when {
                    isOverspeed -> String.format(Locale.US, if (isNarrow) "ALARM %02d:%02d" else "ALARM TERPICU • %02d:%02d", activeAlarmSeconds / 60, activeAlarmSeconds % 60)
                    uiState.isSimulationMode -> if (isNarrow) "SIMULASI" else "MODE SIMULASI • UJI LIVE"
                    else -> if (isNarrow) "GPS" else "SPEEDOMETER GPS"
                }
                Text(
                    text = leftTagText,
                    fontFamily = IbmPlexMonoFontFamily,
                    fontWeight = if (isOverspeed) FontWeight.SemiBold else FontWeight.Medium,
                    fontSize = 10.sp,
                    color = if (isOverspeed) VeloxColors.DangerPink else VeloxColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                )

                if (isOverspeed) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        border = BorderStroke(2.dp, VeloxColors.StatusDanger),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onLimitTagClick),
                    ) {
                        Text(
                            text = "BATAS ${uiState.displaySpeedLimit}",
                            fontFamily = ChakraPetchFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = Color(0xFFB91C1C),
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = VeloxColors.AccentAmberSoft,
                        border = BorderStroke(1.dp, VeloxColors.AccentAmberBorder),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onLimitTagClick),
                    ) {
                        Text(
                            text = if (uiState.isLimitEnabled) "MAX ${uiState.displaySpeedLimit}" else "MAX OFF",
                            fontFamily = ChakraPetchFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = VeloxColors.AccentAmber,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            // 240° Radial Speed Dial Canvas
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeW = dialStroke.toPx()
                val radius = dialRadius.toPx()
                val diameter = radius * 2f
                val center = Offset(size.width / 2f, dialCenterY.toPx())
                val topLeft = Offset(center.x - radius, center.y - radius)
                val arcSize = Size(diameter, diameter)

                // Base track arc
                drawArc(
                    color = if (isOverspeed) Color(0xFF3F131A) else Color(0xFF1E2633),
                    startAngle = DIAL_START_DEG,
                    sweepAngle = DIAL_SWEEP_DEG,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round),
                )

                // Danger zone shading past limit
                if (uiState.isLimitEnabled && uiState.displaySpeedLimit > 0) {
                    val limFrac = (uiState.displaySpeedLimit / maxScale).coerceIn(0f, 1f)
                    val dangerStart = DIAL_START_DEG + limFrac * DIAL_SWEEP_DEG
                    val dangerSweep = (1f - limFrac) * DIAL_SWEEP_DEG
                    if (dangerSweep > 1f) {
                        drawArc(
                            color = VeloxColors.StatusDanger.copy(alpha = if (isOverspeed) 0.35f else 0.22f),
                            startAngle = dangerStart,
                            sweepAngle = dangerSweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round),
                        )
                    }
                }

                // Ticks & scale numbers (0, 30, 60, 90, 120, 150, 180)
                val majorSteps = 6
                val minorPerMajor = 5
                val totalTicks = majorSteps * minorPerMajor
                for (i in 0..totalTicks) {
                    val frac = i.toFloat() / totalTicks.toFloat()
                    val deg = DIAL_START_DEG + frac * DIAL_SWEEP_DEG
                    val rad = deg * (PI / 180.0)
                    val isMajor = i % minorPerMajor == 0

                    val outerR = radius - strokeW / 2f - 6.dp.toPx()
                    val innerR = outerR - if (isMajor) 10.dp.toPx() else 5.dp.toPx()
                    val p1 = Offset(
                        center.x + (outerR * cos(rad)).toFloat(),
                        center.y + (outerR * sin(rad)).toFloat(),
                    )
                    val p2 = Offset(
                        center.x + (innerR * cos(rad)).toFloat(),
                        center.y + (innerR * sin(rad)).toFloat(),
                    )
                    drawLine(
                        color = when {
                            isOverspeed && isMajor -> VeloxColors.DangerPink
                            isOverspeed -> VeloxColors.BorderAlarmStrong
                            isMajor -> VeloxColors.TextSecondary
                            else -> VeloxColors.BorderStrong
                        },
                        start = p1,
                        end = p2,
                        strokeWidth = if (isMajor) 2.dp.toPx() else 1.2.dp.toPx(),
                        cap = StrokeCap.Round,
                    )

                    if (isMajor && showScaleNumbers) {
                        val scaleVal = ((maxScale / majorSteps) * (i / minorPerMajor)).roundToInt()
                        val labelR = innerR - 12.dp.toPx()
                        val lx = center.x + (labelR * cos(rad)).toFloat()
                        val ly = center.y + (labelR * sin(rad)).toFloat()
                        val measured = textMeasurer.measure(
                            text = scaleVal.toString(),
                            style = TextStyle(
                                fontFamily = IbmPlexMonoFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 9.sp,
                                color = if (isOverspeed) VeloxColors.DangerPink.copy(alpha = 0.8f) else VeloxColors.TextMuted,
                            ),
                        )
                        drawText(
                            textLayoutResult = measured,
                            topLeft = Offset(lx - measured.size.width / 2f, ly - measured.size.height / 2f),
                        )
                    }
                }

                // Active speed progress arc
                val speedSweep = (animatedSpeed / maxScale).coerceIn(0f, 1f) * DIAL_SWEEP_DEG
                if (speedSweep > 0.5f) {
                    val mainArcColor = when {
                        isOverspeed -> VeloxColors.StatusDanger
                        isApproaching -> VeloxColors.AccentAmber
                        else -> VeloxColors.StatusSafe
                    }
                    // Soft glow halo
                    drawArc(
                        color = mainArcColor.copy(alpha = 0.25f),
                        startAngle = DIAL_START_DEG,
                        sweepAngle = speedSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeW + 8.dp.toPx(), cap = StrokeCap.Round),
                    )
                    drawArc(
                        brush = when {
                            isOverspeed -> Brush.sweepGradient(
                                colors = listOf(VeloxColors.AccentAmber, VeloxColors.StatusDanger, Color.White),
                                center = center,
                            )
                            isApproaching -> Brush.sweepGradient(
                                colors = listOf(VeloxColors.StatusSafe, VeloxColors.AccentAmber),
                                center = center,
                            )
                            else -> Brush.sweepGradient(
                                colors = listOf(Color(0xFF059669), VeloxColors.StatusSafe, Color(0xFF34D399)),
                                center = center,
                            )
                        },
                        startAngle = DIAL_START_DEG,
                        sweepAngle = speedSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round),
                    )
                }

                // Limit marker pin on the dial arc
                if (uiState.isLimitEnabled && uiState.displaySpeedLimit > 0) {
                    val limFrac = (uiState.displaySpeedLimit / maxScale).coerceIn(0f, 1f)
                    val limRad = (DIAL_START_DEG + limFrac * DIAL_SWEEP_DEG) * (PI / 180.0)
                    val pinCenter = Offset(
                        center.x + (radius * cos(limRad)).toFloat(),
                        center.y + (radius * sin(limRad)).toFloat(),
                    )
                    drawCircle(
                        color = if (isOverspeed) Color.White else VeloxColors.AccentAmber,
                        radius = 7.dp.toPx(),
                        center = pinCenter,
                    )
                    drawCircle(
                        color = if (isOverspeed) VeloxColors.StatusDanger else VeloxColors.BgCanvas,
                        radius = 3.dp.toPx(),
                        center = pinCenter,
                    )
                }
            }

            // Center Chakra Petch Speed Readout
            val digitSp = with(LocalDensity.current) { digitSize.toSp() }
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = dialCenterY - digitSize * 0.62f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = if (hasSpeed) uiState.displaySpeed.toString() else "--",
                    style = TextStyle(
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = digitSp,
                        lineHeight = digitSp,
                        fontFeatureSettings = "tnum",
                        color = if (isOverspeed) Color.White else VeloxColors.TextPrimary,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                    maxLines = 1,
                    softWrap = false,
                )
                Text(
                    text = if (uiState.speedUnit == SpeedUnit.KMH) "KM / JAM" else "MILES / H",
                    fontFamily = IbmPlexMonoFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                    letterSpacing = 1.6.sp,
                    color = if (isOverspeed) VeloxColors.DangerPink else VeloxColors.TextSecondary,
                    modifier = Modifier.clickable(onClick = onUnitClick),
                )
            }

            // Bottom Margin / Overspeed Delta Pill
            val (pillBg, pillBorder, pillFg, pillIcon, pillText) = when {
                !hasSpeed -> PillSpec(
                    bg = VeloxColors.BgSurfaceAlt,
                    border = VeloxColors.BorderStrong,
                    fg = VeloxColors.TextSecondary,
                    icon = Icons.Rounded.Warning,
                    text = if (isNarrow) "MENUNGGU GPS" else "MENUNGGU SINYAL SATELIT GPS",
                )
                isOverspeed -> PillSpec(
                    bg = VeloxColors.StatusDanger,
                    border = VeloxColors.StatusDanger,
                    fg = Color.White,
                    icon = Icons.Rounded.KeyboardDoubleArrowUp,
                    text = if (isNarrow) "+${uiState.excessDisplaySpeed} ${uiState.speedUnit.label.uppercase()} DI ATAS" else "+${uiState.excessDisplaySpeed} ${uiState.speedUnit.label.uppercase()} DI ATAS BATAS ${uiState.displaySpeedLimit}",
                )
                isApproaching -> PillSpec(
                    bg = VeloxColors.AccentAmberSoft,
                    border = VeloxColors.AccentAmberBorder,
                    fg = VeloxColors.AccentAmber,
                    icon = Icons.Rounded.Warning,
                    text = if (isNarrow) "WASPADA • ${uiState.remainingToLimitDisplaySpeed} ${uiState.speedUnit.label.uppercase()}" else "WASPADA • ${uiState.remainingToLimitDisplaySpeed} ${uiState.speedUnit.label.uppercase()} KE BATAS",
                )
                !uiState.isLimitEnabled -> PillSpec(
                    bg = VeloxColors.BgSurfaceAlt,
                    border = VeloxColors.BorderSubtle,
                    fg = VeloxColors.TextSecondary,
                    icon = Icons.Rounded.VerifiedUser,
                    text = if (isNarrow) "ALARM NONAKTIF" else "ALARM BATAS KECEPATAN NONAKTIF",
                )
                else -> PillSpec(
                    bg = VeloxColors.StatusSafeSoft,
                    border = VeloxColors.StatusSafeBorder,
                    fg = VeloxColors.StatusSafe,
                    icon = Icons.Rounded.VerifiedUser,
                    text = if (isNarrow) "AMAN • SISA ${uiState.remainingToLimitDisplaySpeed} ${uiState.speedUnit.label.uppercase()}" else "AMAN • ${uiState.remainingToLimitDisplaySpeed} ${uiState.speedUnit.label.uppercase()} DI BAWAH BATAS",
                )
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = pillBg,
                border = BorderStroke(1.dp, pillBorder),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 10.dp, end = 10.dp, bottom = 10.dp)
                    .height(28.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 12.dp),
                ) {
                    Icon(
                        imageVector = pillIcon,
                        contentDescription = null,
                        tint = pillFg,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = pillText,
                        fontFamily = IbmPlexMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = pillFg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

private data class PillSpec(
    val bg: Color,
    val border: Color,
    val fg: Color,
    val icon: ImageVector,
    val text: String,
)

/**
 * 24-bar animated Audio Pulse Visualizer ("ftUrK") on Overspeed Alarm cards (Screens 02 & 06).
 */
@Composable
fun VeloxAudioPulseBars(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
) {
    val baseHeights = remember {
        intArrayOf(8, 16, 22, 14, 20, 10, 22, 18, 12, 22, 15, 9, 19, 22, 14, 20, 11, 17, 22, 13, 18, 10, 16, 8)
    }
    val infiniteTransition = rememberInfiniteTransition(label = "sirenAudioBars")
    val wave by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI.toFloat()),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 520, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "sirenWavePhase",
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(22.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        baseHeights.forEachIndexed { idx, baseH ->
            val factor = if (isPlaying) {
                0.55f + 0.45f * ((sin(wave + idx * 0.65f) + 1f) / 2f)
            } else {
                0.22f
            }
            val barHeight = (baseH * factor).coerceIn(4f, 22f).dp
            val isAmber = idx % 3 == 0
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(barHeight)
                    .clip(RoundedCornerShape(3.dp))
                    .background(if (isAmber) VeloxColors.AccentAmber else VeloxColors.StatusDanger),
            )
        }
    }
}

fun formatVeloxTripTimer(totalSeconds: Int): String {
    val h = totalSeconds / 3600
    val m = (totalSeconds % 3600) / 60
    val s = totalSeconds % 60
    return String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
}

fun formatVeloxDistanceDot(distance: Double): String {
    return String.format(Locale.US, "%.1f", distance)
}

fun formatVeloxGpsBadgeText(uiState: SpeedometerUiState): String {
    return when {
        uiState.isSimulationMode -> "SIMULASI GPS"
        uiState.gpsStatus == GpsStatus.LOCKED -> {
            val satPart = if (uiState.satellitesUsed > 0) "${uiState.satellitesUsed} SAT" else "GPS OK"
            val accPart = uiState.gpsAccuracyMeters?.let { "±${String.format(Locale.US, "%.1f", it)}m" } ?: "LOCK"
            "$satPart • $accPart"
        }
        uiState.gpsStatus == GpsStatus.SEARCHING && uiState.satellitesVisible > 0 -> {
            "MENCARI ${uiState.satellitesUsed}/${uiState.satellitesVisible} SAT"
        }
        uiState.gpsStatus == GpsStatus.SEARCHING -> "MENCARI SAT..."
        uiState.gpsStatus == GpsStatus.GPS_DISABLED -> "GPS MATI"
        else -> "IZIN LOKASI"
    }
}

fun formatVeloxCoordinatesOrMode(uiState: SpeedometerUiState): String {
    return when {
        uiState.isSimulationMode -> "Simulasi Kecepatan Aktif"
        uiState.lastLatitude != null && uiState.lastLongitude != null -> {
            String.format(Locale.US, "GPS %.4f, %.4f", uiState.lastLatitude, uiState.lastLongitude)
        }
        uiState.gpsStatus == GpsStatus.SEARCHING -> "Mencari koordinat satelit..."
        uiState.gpsStatus == GpsStatus.GPS_DISABLED -> "Layanan Lokasi GPS nonaktif"
        else -> "Ketuk badge GPS untuk izinkan lokasi"
    }
}
