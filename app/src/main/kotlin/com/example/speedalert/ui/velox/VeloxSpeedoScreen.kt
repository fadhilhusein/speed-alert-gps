package com.example.speedalert.ui.velox

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.speedalert.domain.GpsStatus
import com.example.speedalert.domain.SpeedCalculator
import com.example.speedalert.ui.speedometer.LandscapeRightMode
import com.example.speedalert.ui.speedometer.RambuTab
import com.example.speedalert.ui.speedometer.SpeedometerUiState
import com.example.speedalert.ui.speedometer.formatRambuClock
import com.example.speedalert.ui.theme.ChakraPetchFontFamily
import com.example.speedalert.ui.theme.DmSansFontFamily
import com.example.speedalert.ui.theme.IbmPlexMonoFontFamily
import com.example.speedalert.ui.theme.SpaceGroteskFontFamily
import com.example.speedalert.ui.theme.VeloxColors
import java.util.Locale
import kotlin.math.roundToInt

private val QUICK_PRESETS = listOf(
    30 to "30 Sekolah",
    50 to "50 Kota",
    80 to "80 Arteri",
    100 to "100 Tol",
)

/**
 * Portrait Screens 01 & 02 of Page 1:
 *  - 01 - Live Speedometer
 *  - 02 - Overspeed Alarm Active (Flashing crimson background + red border + siren equalizer + 30s snooze)
 */
@Composable
fun VeloxSpeedoPortraitScreen(
    uiState: SpeedometerUiState,
    nowMs: Long,
    onSelectTab: (RambuTab) -> Unit,
    onLimitEnabledChange: (Boolean) -> Unit,
    onSpeedLimitAdjust: (Int) -> Unit,
    onSnooze30s: () -> Unit,
    onUnsnooze: () -> Unit,
    onRaiseLimitNextTier: () -> Unit,
    onToggleTripPause: () -> Unit,
    onToggleUnit: () -> Unit,
    onGpsActionClick: () -> Unit,
) {
    val isOverspeed = uiState.isOverspeeding
    val infiniteTransition = rememberInfiniteTransition(label = "veloxPortraitFlash")
    val flashPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 340, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "veloxFlashPhase",
    )

    val screenBg = when {
        isOverspeed && !uiState.isAlarmSnoozed -> lerp(VeloxColors.BgAlarm, VeloxColors.BgAlarmFlash, flashPhase)
        isOverspeed -> VeloxColors.BgAlarm
        else -> VeloxColors.BgCanvas
    }

    val activeAlarmSec = if (isOverspeed && uiState.activeOverspeedStartedMs > 0L) {
        (((nowMs - uiState.activeOverspeedStartedMs).coerceAtLeast(0L)) / 1_000L).toInt()
    } else {
        0
    }
    val snoozeRemainingSec = if (uiState.isAlarmSnoozed && uiState.snoozeUntilTimestampMs > nowMs) {
        (((uiState.snoozeUntilTimestampMs - nowMs) + 999L) / 1_000L).toInt()
    } else {
        0
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(screenBg)
            .then(
                if (isOverspeed) {
                    Modifier.border(
                        width = 2.dp,
                        color = lerp(VeloxColors.BorderAlarm, VeloxColors.StatusDanger, flashPhase),
                    )
                } else {
                    Modifier
                }
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp),
        ) {
            if (isOverspeed) {
                // Screen 02 Top Flashing Emergency Banner
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = lerp(Color(0xFFB91C1C), VeloxColors.StatusDanger, flashPhase),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Warning,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = "MELEWATI BATAS KECEPATAN!",
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                letterSpacing = 0.4.sp,
                                color = Color.White,
                                maxLines = 1,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            } else {
                // Screen 01 App Top Bar: Brand Group + GPS Signal Badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(VeloxColors.AccentAmber),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Explore,
                                contentDescription = null,
                                tint = VeloxColors.TextInverse,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                        Text(
                            text = "VELOX GPS",
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            letterSpacing = 0.5.sp,
                            color = VeloxColors.TextPrimary,
                        )
                    }

                    VeloxGpsBadge(
                        uiState = uiState,
                        includeHz = false,
                        onClick = onGpsActionClick,
                    )
                }
            }

            // Main Radial Speedometer Stage (Screens 01 & 02)
            VeloxSpeedometerStage(
                uiState = uiState,
                activeAlarmSeconds = activeAlarmSec,
                flashPhase = flashPhase,
                onLimitTagClick = { onSelectTab(RambuTab.ALARM) },
                onUnitClick = onToggleUnit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isOverspeed) 298.dp else 290.dp),
            )

            if (isOverspeed) {
                // Screen 02: Active Siren Status Card + Equalizer Bars
                VeloxSirenStatusCard(
                    uiState = uiState,
                    snoozeRemainingSec = snoozeRemainingSec,
                )

                // Screen 02: Driver Safe Action Stack (Snooze 30s + Raise Limit / Disable)
                VeloxEmergencyActionStack(
                    uiState = uiState,
                    snoozeRemainingSec = snoozeRemainingSec,
                    compact = false,
                    onSnooze30s = onSnooze30s,
                    onUnsnooze = onUnsnooze,
                    onRaiseLimitNextTier = onRaiseLimitNextTier,
                    onDisableLimit = { onLimitEnabledChange(false) },
                )

                // Screen 02: Violation Log Strip
                VeloxViolationLogStrip(uiState = uiState)
            } else {
                // Screen 01: Quick Limit Control Card
                VeloxQuickLimitControlCard(
                    uiState = uiState,
                    showQuickPresets = false,
                    onLimitEnabledChange = onLimitEnabledChange,
                    onSpeedLimitAdjust = onSpeedLimitAdjust,
                    onPresetSelect = {},
                    onOpenAlarmTab = { onSelectTab(RambuTab.ALARM) },
                )

                // Screen 01: Trip Telemetry Grid (3 tiles)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    VeloxTelemetryTile(
                        label = "JARAK TRIP",
                        value = formatVeloxDistanceDot(uiState.displayTripDistance),
                        unit = uiState.speedUnit.distanceLabel,
                        modifier = Modifier.weight(1f),
                    )
                    VeloxTelemetryTile(
                        label = "RATA-RATA",
                        value = uiState.displayAverageSpeed.toString(),
                        unit = uiState.speedUnit.label,
                        modifier = Modifier.weight(1f),
                    )
                    VeloxTelemetryTile(
                        label = "PUNCAK",
                        value = uiState.displayMaxSpeed.toString(),
                        unit = uiState.speedUnit.label,
                        modifier = Modifier.weight(1f),
                    )
                }

                // Screen 01: Active Route Bar + Pause Trip Button
                VeloxActiveRouteBar(
                    uiState = uiState,
                    onToggleTripPause = onToggleTripPause,
                )

                // Screen 01: Heading and Mode Strip
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = VeloxColors.BgStrip,
                    border = BorderStroke(1.dp, VeloxColors.BorderSubtle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = SpeedCalculator.formatHeadingIndonesian(uiState.bearingDegrees),
                            fontFamily = IbmPlexMonoFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.sp,
                            color = VeloxColors.TextSecondary,
                        )
                        Text(
                            text = "OLED NIGHT • AUTO-LOCK",
                            fontFamily = IbmPlexMonoFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 10.sp,
                            color = VeloxColors.TextMuted,
                        )
                    }
                }
            }
        }

        VeloxBottomTabBar(
            selectedTab = uiState.selectedTab,
            isAlarmState = isOverspeed,
            onSelectTab = onSelectTab,
        )
    }
}

/**
 * Landscape Screens 05 & 06 of Page 1 + Collapsible Left Panel, Integrated Live GPS Map,
 * Google Maps PiP/Split-Screen Dock, and Multi-Window narrow Split-Screen mode.
 */
@Composable
fun VeloxSpeedoLandscapeScreen(
    uiState: SpeedometerUiState,
    nowMs: Long,
    onSelectTab: (RambuTab) -> Unit,
    onToggleLandscapeMenu: () -> Unit,
    onSelectRightMode: (LandscapeRightMode) -> Unit,
    onToggleMapDarkTheme: () -> Unit,
    onLaunchGoogleMaps: () -> Unit,
    onLimitEnabledChange: (Boolean) -> Unit,
    onSpeedLimitChange: (Int) -> Unit,
    onSpeedLimitAdjust: (Int) -> Unit,
    onSnooze30s: () -> Unit,
    onUnsnooze: () -> Unit,
    onRaiseLimitNextTier: () -> Unit,
    onToggleTripPause: () -> Unit,
    onToggleUnit: () -> Unit,
    onGpsActionClick: () -> Unit,
) {
    val isOverspeed = uiState.isOverspeeding
    val infiniteTransition = rememberInfiniteTransition(label = "veloxLandscapeFlash")
    val flashPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 340, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "veloxLsFlashPhase",
    )

    val screenBg = when {
        isOverspeed && !uiState.isAlarmSnoozed -> lerp(VeloxColors.BgAlarm, VeloxColors.BgAlarmFlash, flashPhase)
        isOverspeed -> VeloxColors.BgAlarm
        else -> VeloxColors.BgCanvas
    }

    val activeAlarmSec = if (isOverspeed && uiState.activeOverspeedStartedMs > 0L) {
        (((nowMs - uiState.activeOverspeedStartedMs).coerceAtLeast(0L)) / 1_000L).toInt()
    } else {
        0
    }
    val snoozeRemainingSec = if (uiState.isAlarmSnoozed && uiState.snoozeUntilTimestampMs > nowMs) {
        (((uiState.snoozeUntilTimestampMs - nowMs) + 999L) / 1_000L).toInt()
    } else {
        0
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(screenBg)
            .then(
                if (isOverspeed) {
                    Modifier.border(
                        width = 2.dp,
                        color = lerp(VeloxColors.BorderAlarm, VeloxColors.StatusDanger, flashPhase),
                    )
                } else {
                    Modifier
                }
            )
            .safeDrawingPadding(),
    ) {
        // If running side-by-side with Google Maps in Android Multi-Window Split-Screen (narrow window)
        val isAndroidSplitScreenWindow = maxWidth < 540.dp

        if (isAndroidSplitScreenWindow) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (isOverspeed) "MELEBIHI BATAS!" else "VELOX SPLIT",
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = if (isOverspeed) Color.White else VeloxColors.TextPrimary,
                    )
                    VeloxGpsBadge(
                        uiState = uiState,
                        includeHz = false,
                        onClick = onGpsActionClick,
                    )
                }

                VeloxSpeedometerStage(
                    uiState = uiState,
                    activeAlarmSeconds = activeAlarmSec,
                    flashPhase = flashPhase,
                    onLimitTagClick = { onSelectTab(RambuTab.ALARM) },
                    onUnitClick = onToggleUnit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                )

                CompactLeftActionStrip(
                    uiState = uiState,
                    snoozeRemainingSec = snoozeRemainingSec,
                    onSpeedLimitAdjust = onSpeedLimitAdjust,
                    onOpenAlarmTab = { onSelectTab(RambuTab.ALARM) },
                    onSnooze30s = onSnooze30s,
                    onUnsnooze = onUnsnooze,
                )
            }
        } else {
            Row(modifier = Modifier.fillMaxSize()) {
                VeloxLandscapeNavRail(
                    uiState = uiState,
                    selectedTab = RambuTab.KECEPATAN,
                    isAlarmState = isOverspeed,
                    onSelectTab = onSelectTab,
                    onToggleCollapse = onToggleLandscapeMenu,
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Top Strip: Alert Banner or Brand/GPS + Right Mode Switcher (Peta Live | Slot GMaps | Kontrol)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(32.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (isOverspeed) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = lerp(Color(0xFFB91C1C), VeloxColors.StatusDanger, flashPhase),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .padding(end = 8.dp),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Warning,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = "MELEWATI BATAS (${uiState.displaySpeedLimit} ${uiState.speedUnit.label.uppercase()})!",
                                        fontFamily = SpaceGroteskFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (!uiState.isLandscapeMenuCollapsed) {
                                    Text(
                                        text = "VELOX GPS",
                                        fontFamily = SpaceGroteskFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        letterSpacing = 0.5.sp,
                                        color = VeloxColors.TextPrimary,
                                    )
                                }
                                VeloxGpsBadge(
                                    uiState = uiState,
                                    includeHz = !uiState.isLandscapeMenuCollapsed,
                                    onClick = onGpsActionClick,
                                )
                            }
                        }

                        // 3-Mode Right Side Switcher: Peta Live | Slot GMaps | Kontrol
                        LandscapeModeSelectorPill(
                            activeMode = uiState.landscapeRightMode,
                            isOverspeed = isOverspeed,
                            onSelectMode = onSelectRightMode,
                        )
                    }

                    // Main 2-Column Landscape Area
                    val isCompactLeft = uiState.landscapeRightMode != LandscapeRightMode.CONTROLS_PANEL
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        // Left Speedometer Column (collapses cleanly to 38% width in Map / GMaps Dock modes)
                        Column(
                            modifier = Modifier
                                .weight(if (isCompactLeft) 0.38f else 0.47f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            VeloxSpeedometerStage(
                                uiState = uiState,
                                activeAlarmSeconds = activeAlarmSec,
                                flashPhase = flashPhase,
                                onLimitTagClick = { onSelectTab(RambuTab.ALARM) },
                                onUnitClick = onToggleUnit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                            )

                            if (isCompactLeft) {
                                CompactLeftActionStrip(
                                    uiState = uiState,
                                    snoozeRemainingSec = snoozeRemainingSec,
                                    onSpeedLimitAdjust = onSpeedLimitAdjust,
                                    onOpenAlarmTab = { onSelectTab(RambuTab.ALARM) },
                                    onSnooze30s = onSnooze30s,
                                    onUnsnooze = onUnsnooze,
                                )
                            }
                        }

                        // Right Column: Integrated Live Map OR Google Maps Dock Slot OR Full Controls Panel
                        when (uiState.landscapeRightMode) {
                            LandscapeRightMode.INTEGRATED_MAP -> {
                                LiveGpsMapCard(
                                    uiState = uiState,
                                    onToggleDarkTheme = onToggleMapDarkTheme,
                                    onLaunchGoogleMapsAdjacent = onLaunchGoogleMaps,
                                    modifier = Modifier
                                        .weight(0.62f)
                                        .fillMaxHeight(),
                                )
                            }

                            LandscapeRightMode.GMAPS_DOCK -> {
                                GoogleMapsDockSlotCard(
                                    isOverspeed = isOverspeed,
                                    onLaunchGoogleMapsAdjacent = onLaunchGoogleMaps,
                                    onSwitchToIntegratedMap = { onSelectRightMode(LandscapeRightMode.INTEGRATED_MAP) },
                                    modifier = Modifier
                                        .weight(0.62f)
                                        .fillMaxHeight(),
                                )
                            }

                            LandscapeRightMode.CONTROLS_PANEL -> {
                                Column(
                                    modifier = Modifier
                                        .weight(0.53f)
                                        .fillMaxHeight()
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    if (isOverspeed) {
                                        VeloxSirenStatusCard(
                                            uiState = uiState,
                                            snoozeRemainingSec = snoozeRemainingSec,
                                        )
                                        VeloxEmergencyActionStack(
                                            uiState = uiState,
                                            snoozeRemainingSec = snoozeRemainingSec,
                                            compact = true,
                                            onSnooze30s = onSnooze30s,
                                            onUnsnooze = onUnsnooze,
                                            onRaiseLimitNextTier = onRaiseLimitNextTier,
                                            onDisableLimit = { onLimitEnabledChange(false) },
                                        )
                                        VeloxViolationLogStrip(uiState = uiState)
                                    } else {
                                        VeloxQuickLimitControlCard(
                                            uiState = uiState,
                                            showQuickPresets = true,
                                            onLimitEnabledChange = onLimitEnabledChange,
                                            onSpeedLimitAdjust = onSpeedLimitAdjust,
                                            onPresetSelect = onSpeedLimitChange,
                                            onOpenAlarmTab = { onSelectTab(RambuTab.ALARM) },
                                        )

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            VeloxTelemetryTile(
                                                label = "JARAK TRIP",
                                                value = formatVeloxDistanceDot(uiState.displayTripDistance),
                                                unit = uiState.speedUnit.distanceLabel,
                                                modifier = Modifier.weight(1f),
                                            )
                                            VeloxTelemetryTile(
                                                label = "RATA-RATA",
                                                value = uiState.displayAverageSpeed.toString(),
                                                unit = uiState.speedUnit.label,
                                                modifier = Modifier.weight(1f),
                                            )
                                            VeloxTelemetryTile(
                                                label = "PUNCAK",
                                                value = uiState.displayMaxSpeed.toString(),
                                                unit = uiState.speedUnit.label,
                                                modifier = Modifier.weight(1f),
                                            )
                                        }

                                        VeloxActiveRouteBar(
                                            uiState = uiState,
                                            onToggleTripPause = onToggleTripPause,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LandscapeModeSelectorPill(
    activeMode: LandscapeRightMode,
    isOverspeed: Boolean,
    onSelectMode: (LandscapeRightMode) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isOverspeed) VeloxColors.BgAlarmCard else VeloxColors.BgSurface,
        border = BorderStroke(
            1.dp,
            if (isOverspeed) VeloxColors.BorderAlarm else VeloxColors.BorderSubtle,
        ),
    ) {
        Row(
            modifier = Modifier.padding(2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LandscapeRightMode.entries.forEach { mode ->
                val selected = mode == activeMode
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) VeloxColors.AccentAmber else Color.Transparent)
                        .clickable { onSelectMode(mode) }
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = mode.shortLabel,
                        fontFamily = DmSansFontFamily,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 10.sp,
                        color = if (selected) VeloxColors.TextInverse else VeloxColors.TextSecondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactLeftActionStrip(
    uiState: SpeedometerUiState,
    snoozeRemainingSec: Int,
    onSpeedLimitAdjust: (Int) -> Unit,
    onOpenAlarmTab: () -> Unit,
    onSnooze30s: () -> Unit,
    onUnsnooze: () -> Unit,
) {
    if (uiState.isOverspeeding) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = VeloxColors.AccentAmber,
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(
                    role = Role.Button,
                    onClick = if (uiState.isAlarmSnoozed) onUnsnooze else onSnooze30s,
                ),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxSize(),
            ) {
                Icon(
                    imageVector = if (uiState.isAlarmSnoozed) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                    contentDescription = null,
                    tint = VeloxColors.TextInverse,
                    modifier = Modifier.size(17.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (uiState.isAlarmSnoozed) "Diredam ($snoozeRemainingSec dtk)" else "Redam 30 Detik",
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = VeloxColors.TextInverse,
                )
            }
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = VeloxColors.BgSurface,
                border = BorderStroke(1.dp, VeloxColors.BorderSubtle),
                modifier = Modifier
                    .width(48.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(role = Role.Button) { onSpeedLimitAdjust(-5) },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "−5",
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = VeloxColors.TextPrimary,
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = VeloxColors.BgSurface,
                border = BorderStroke(1.dp, VeloxColors.AccentAmberBorder),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenAlarmTab),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    Text(
                        text = "BATAS ${uiState.displaySpeedLimit} ${uiState.speedUnit.label.uppercase()}",
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = VeloxColors.AccentAmber,
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = VeloxColors.BgSurface,
                border = BorderStroke(1.dp, VeloxColors.BorderSubtle),
                modifier = Modifier
                    .width(48.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(role = Role.Button) { onSpeedLimitAdjust(5) },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "+5",
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = VeloxColors.TextPrimary,
                    )
                }
            }
        }
    }
}

@Composable
private fun VeloxGpsBadge(
    uiState: SpeedometerUiState,
    includeHz: Boolean,
    onClick: () -> Unit,
) {
    val isGood = uiState.isSimulationMode || uiState.gpsStatus == GpsStatus.LOCKED
    val bg = if (isGood) VeloxColors.StatusSafeSoft else VeloxColors.AccentAmberSoft
    val border = if (isGood) VeloxColors.StatusSafeBorder else VeloxColors.AccentAmberBorder
    val fg = if (isGood) VeloxColors.StatusSafe else VeloxColors.AccentAmber

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = bg,
        border = BorderStroke(1.dp, border),
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(fg),
            )
            Text(
                text = formatVeloxGpsBadgeText(uiState, includeHz),
                fontFamily = IbmPlexMonoFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 10.sp,
                color = fg,
            )
        }
    }
}

@Composable
private fun VeloxQuickLimitControlCard(
    uiState: SpeedometerUiState,
    showQuickPresets: Boolean,
    onLimitEnabledChange: (Boolean) -> Unit,
    onSpeedLimitAdjust: (Int) -> Unit,
    onPresetSelect: (Int) -> Unit,
    onOpenAlarmTab: () -> Unit,
) {
    val subText = buildList {
        if (uiState.isSoundEnabled) add("Sirene 95 dB")
        if (uiState.isVibrationEnabled) add("Getar Haptik")
        if (uiState.isTtsEnabled) add("Suara TTS")
    }.let {
        if (!uiState.isLimitEnabled) "Alarm batas kecepatan nonaktif"
        else if (it.isEmpty()) "Peringatan visual layar merah aktif"
        else it.joinToString(" + ") + " aktif"
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = VeloxColors.BgSurface,
        border = BorderStroke(1.dp, VeloxColors.BorderStrong),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(VeloxColors.AccentAmberSoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = VeloxColors.AccentAmber,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Column {
                        Text(
                            text = "Alarm Batas Kecepatan",
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = VeloxColors.TextPrimary,
                        )
                        Text(
                            text = subText,
                            fontFamily = DmSansFontFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = 11.sp,
                            color = VeloxColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                VeloxSwitch(
                    checked = uiState.isLimitEnabled,
                    onCheckedChange = onLimitEnabledChange,
                )
            }

            // Stepper Row (-5 | 80 km/jam Jalan Raya | +5)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = VeloxColors.BgSurfaceAlt,
                    border = BorderStroke(1.dp, VeloxColors.BorderSubtle),
                    modifier = Modifier
                        .width(62.dp)
                        .height(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Button) { onSpeedLimitAdjust(-5) },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "− 5",
                            fontFamily = ChakraPetchFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = VeloxColors.TextPrimary,
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = VeloxColors.BgCanvas,
                    border = BorderStroke(1.dp, VeloxColors.AccentAmberBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenAlarmTab),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        Text(
                            text = uiState.displaySpeedLimit.toString(),
                            fontFamily = ChakraPetchFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 27.sp,
                            color = VeloxColors.AccentAmber,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(
                                text = uiState.speedUnit.longLabel,
                                fontFamily = DmSansFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp,
                                color = VeloxColors.TextPrimary,
                            )
                            Text(
                                text = SpeedCalculator.roadPresetName(uiState.speedLimitKmh),
                                fontFamily = IbmPlexMonoFontFamily,
                                fontWeight = FontWeight.Normal,
                                fontSize = 9.sp,
                                color = VeloxColors.AccentAmber,
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = VeloxColors.BgSurfaceAlt,
                    border = BorderStroke(1.dp, VeloxColors.BorderSubtle),
                    modifier = Modifier
                        .width(62.dp)
                        .height(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Button) { onSpeedLimitAdjust(5) },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "+ 5",
                            fontFamily = ChakraPetchFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = VeloxColors.TextPrimary,
                        )
                    }
                }
            }

            if (showQuickPresets) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    QUICK_PRESETS.forEach { (kmh, label) ->
                        val active = uiState.speedLimitKmh == kmh
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) VeloxColors.AccentAmberSoft else VeloxColors.BgSurfaceAlt,
                            border = BorderStroke(
                                1.dp,
                                if (active) VeloxColors.AccentAmber else VeloxColors.BorderSubtle,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(26.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onPresetSelect(kmh) },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    fontFamily = IbmPlexMonoFontFamily,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 9.sp,
                                    color = if (active) VeloxColors.AccentAmber else VeloxColors.TextSecondary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VeloxActiveRouteBar(
    uiState: SpeedometerUiState,
    onToggleTripPause: () -> Unit,
) {
    val altPart = uiState.altitudeMeters?.let { " • Alt ${it.roundToInt()} mdpl" } ?: ""
    val timerPart = "Durasi ${formatVeloxTripTimer(uiState.tripElapsedSeconds)}$altPart"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = VeloxColors.BgSurface,
            border = BorderStroke(1.dp, VeloxColors.BorderSubtle),
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocationOn,
                    contentDescription = null,
                    tint = VeloxColors.StatusSafe,
                    modifier = Modifier.size(18.dp),
                )
                Column {
                    Text(
                        text = formatVeloxCoordinatesOrMode(uiState),
                        fontFamily = DmSansFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = VeloxColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = timerPart,
                        fontFamily = IbmPlexMonoFontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = 10.sp,
                        color = VeloxColors.TextSecondary,
                        maxLines = 1,
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (uiState.isTripPaused) VeloxColors.AccentAmberSoft else VeloxColors.BgSurfaceAlt,
            border = BorderStroke(
                1.dp,
                if (uiState.isTripPaused) VeloxColors.AccentAmber else VeloxColors.BorderStrong,
            ),
            modifier = Modifier
                .width(94.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(14.dp))
                .clickable(role = Role.Button, onClick = onToggleTripPause),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxSize(),
            ) {
                Icon(
                    imageVector = if (uiState.isTripPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                    contentDescription = null,
                    tint = if (uiState.isTripPaused) VeloxColors.AccentAmber else VeloxColors.TextPrimary,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = if (uiState.isTripPaused) "Lanjut" else "Jeda",
                    fontFamily = DmSansFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = if (uiState.isTripPaused) VeloxColors.AccentAmber else VeloxColors.TextPrimary,
                )
            }
        }
    }
}

@Composable
private fun VeloxSirenStatusCard(
    uiState: SpeedometerUiState,
    snoozeRemainingSec: Int,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = VeloxColors.BgAlarmCard,
        border = BorderStroke(1.dp, VeloxColors.BorderAlarm),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (uiState.isAlarmSnoozed) {
                            "Sirene Diredam Sementara ($snoozeRemainingSec dtk)"
                        } else {
                            "Sirene Darurat & Getar Aktif"
                        },
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = VeloxColors.DangerPinkLight,
                    )
                    Text(
                        text = "Otomatis berhenti saat laju turun < ${uiState.displayTriggerSpeed} ${uiState.speedUnit.label}",
                        fontFamily = DmSansFontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = 11.sp,
                        color = VeloxColors.DangerPink,
                    )
                }
                Text(
                    text = if (uiState.isAlarmSnoozed) "DIREDAM" else "VOL 95%",
                    fontFamily = IbmPlexMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = VeloxColors.AccentAmber,
                )
            }

            VeloxAudioPulseBars(isPlaying = uiState.shouldPlayActiveAlarm)
        }
    }
}

@Composable
private fun VeloxEmergencyActionStack(
    uiState: SpeedometerUiState,
    snoozeRemainingSec: Int,
    compact: Boolean,
    onSnooze30s: () -> Unit,
    onUnsnooze: () -> Unit,
    onRaiseLimitNextTier: () -> Unit,
    onDisableLimit: () -> Unit,
) {
    val nextTierKmh = when {
        uiState.speedLimitKmh < 50 -> 50
        uiState.speedLimitKmh < 80 -> 80
        uiState.speedLimitKmh < 100 -> 100
        uiState.speedLimitKmh < 120 -> 120
        else -> (uiState.speedLimitKmh + 20).coerceAtMost(180)
    }
    val nextTierDisplay = SpeedCalculator.convertFromKmh(nextTierKmh.toFloat(), uiState.speedUnit).roundToInt()

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Primary Amber Snooze 30s CTA
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = VeloxColors.AccentAmber,
            modifier = Modifier
                .fillMaxWidth()
                .height(if (compact) 58.dp else 56.dp)
                .clip(RoundedCornerShape(16.dp))
                .clickable(
                    role = Role.Button,
                    onClick = if (uiState.isAlarmSnoozed) onUnsnooze else onSnooze30s,
                ),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
            ) {
                Icon(
                    imageVector = if (uiState.isAlarmSnoozed) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                    contentDescription = null,
                    tint = VeloxColors.TextInverse,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = if (uiState.isAlarmSnoozed) {
                            "Diredam ($snoozeRemainingSec dtk) • Ketuk bunyikan"
                        } else {
                            "Redam Alarm 30 Detik"
                        },
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = VeloxColors.TextInverse,
                    )
                    if (compact && !uiState.isAlarmSnoozed) {
                        Text(
                            text = "Sentuh sekali • Tetap memantau kecepatan GPS",
                            fontFamily = DmSansFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.sp,
                            color = Color(0xFF291A02),
                        )
                    }
                }
            }
        }

        // Secondary Emergency Actions Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = VeloxColors.BgAlarmBtn,
                border = BorderStroke(1.dp, VeloxColors.BorderAlarmStrong),
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(role = Role.Button, onClick = onRaiseLimitNextTier),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "Naikkan Batas → $nextTierDisplay ${uiState.speedUnit.label}",
                        fontFamily = DmSansFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = Color(0xFFFECACA),
                        maxLines = 1,
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = VeloxColors.BgAlarmBtn,
                border = BorderStroke(1.dp, VeloxColors.BorderAlarm),
                modifier = Modifier
                    .width(108.dp)
                    .height(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(role = Role.Button, onClick = onDisableLimit),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "Matikan",
                        fontFamily = DmSansFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = VeloxColors.DangerPink,
                    )
                }
            }
        }
    }
}

@Composable
private fun VeloxViolationLogStrip(uiState: SpeedometerUiState) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = VeloxColors.BgAlarmStrip,
        border = BorderStroke(1.dp, VeloxColors.BorderAlarm),
        modifier = Modifier
            .fillMaxWidth()
            .height(36.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "LOC: ${formatVeloxCoordinatesOrMode(uiState)}",
                fontFamily = IbmPlexMonoFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 10.sp,
                color = VeloxColors.DangerPink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "● DIREKAM KE LOG",
                fontFamily = IbmPlexMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                color = VeloxColors.DangerRedLight,
            )
        }
    }
}
