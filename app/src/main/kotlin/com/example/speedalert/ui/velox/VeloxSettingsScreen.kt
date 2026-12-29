package com.example.speedalert.ui.velox

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.speedalert.domain.AlarmPattern
import com.example.speedalert.domain.SpeedCalculator
import com.example.speedalert.domain.SpeedUnit
import com.example.speedalert.domain.UiDesignStyle
import com.example.speedalert.ui.speedometer.RambuTab
import com.example.speedalert.ui.speedometer.SpeedometerUiState
import com.example.speedalert.ui.speedometer.formatRambuClock
import com.example.speedalert.ui.theme.ChakraPetchFontFamily
import com.example.speedalert.ui.theme.DmSansFontFamily
import com.example.speedalert.ui.theme.IbmPlexMonoFontFamily
import com.example.speedalert.ui.theme.SpaceGroteskFontFamily
import com.example.speedalert.ui.theme.VeloxColors
import kotlin.math.roundToInt

private val VELOX_ROAD_PRESETS = listOf(
    30 to "Sekolah",
    50 to "Kota",
    80 to "Arteri",
    100 to "Tol",
)

private val SLIDER_SCALE_MARKS = listOf(20, 50, 80, 110, 140, 160)

/**
 * Portrait Screen 03 ("03 - Pengaturan Alarm Kecepatan") of Page 1.
 */
@Composable
fun VeloxSettingsPortraitScreen(
    uiState: SpeedometerUiState,
    onSelectTab: (RambuTab) -> Unit,
    onLimitEnabledChange: (Boolean) -> Unit,
    onSpeedLimitChange: (Int) -> Unit,
    onSpeedLimitAdjust: (Int) -> Unit,
    onSelectUnit: (SpeedUnit) -> Unit,
    onCycleBuffer: () -> Unit,
    onCycleAlarmPattern: () -> Unit,
    onAlarmPauseChange: (Int) -> Unit,
    onCycleValidationDelay: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleVibration: () -> Unit,
    onToggleTts: () -> Unit,
    onToggleSimulation: (Boolean) -> Unit,
    onSimulatedSpeedChange: (Float) -> Unit,
    onTestAlarmClick: () -> Unit,
    onSwitchUiStyle: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VeloxColors.BgCanvas),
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
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Atur Alarm Kecepatan",
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp,
                    color = VeloxColors.TextPrimary,
                )
                ArmedStatusPill(
                    armed = uiState.isLimitEnabled,
                    onClick = { onLimitEnabledChange(!uiState.isLimitEnabled) },
                )
            }

            // Speed Limit Tuner Card
            SpeedLimitTunerCard(
                uiState = uiState,
                bigDigitSizeSp = 54,
                onSpeedLimitChange = onSpeedLimitChange,
                onSpeedLimitAdjust = onSpeedLimitAdjust,
                onSelectUnit = onSelectUnit,
            )

            // Road Presets Section
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "PRESET BATAS JALAN",
                    fontFamily = IbmPlexMonoFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.sp,
                    letterSpacing = 0.6.sp,
                    color = VeloxColors.TextMuted,
                )
                RoadPresetRow(
                    uiState = uiState,
                    onSpeedLimitChange = onSpeedLimitChange,
                )
            }

            // GPS Trigger Rules Card
            GpsTriggerRulesCard(
                uiState = uiState,
                onCycleBuffer = onCycleBuffer,
                onCycleAlarmPattern = onCycleAlarmPattern,
                onAlarmPauseChange = onAlarmPauseChange,
                onCycleValidationDelay = onCycleValidationDelay,
            )

            // Alert Output Modes Card (+ Simulation & UI Style switcher)
            AlertOutputModesCard(
                uiState = uiState,
                onToggleSound = onToggleSound,
                onToggleVibration = onToggleVibration,
                onToggleTts = onToggleTts,
                onToggleSimulation = onToggleSimulation,
                onSimulatedSpeedChange = onSimulatedSpeedChange,
                onSwitchUiStyle = onSwitchUiStyle,
            )

            // Footer CTA Row (Tes Alarm + Terapkan Batas)
            SettingsFooterActions(
                uiState = uiState,
                onTestAlarmClick = onTestAlarmClick,
                onApplyClick = {
                    onLimitEnabledChange(true)
                    onSelectTab(RambuTab.KECEPATAN)
                },
            )
        }

        VeloxBottomTabBar(
            selectedTab = RambuTab.ALARM,
            isAlarmState = false,
            onSelectTab = onSelectTab,
        )
    }
}

/**
 * Landscape Screen 07 ("07 - Landscape Pengaturan Alarm") of Page 1.
 */
@Composable
fun VeloxSettingsLandscapeScreen(
    uiState: SpeedometerUiState,
    nowMs: Long,
    onSelectTab: (RambuTab) -> Unit,
    onToggleLandscapeMenu: () -> Unit = {},
    onLimitEnabledChange: (Boolean) -> Unit,
    onSpeedLimitChange: (Int) -> Unit,
    onSpeedLimitAdjust: (Int) -> Unit,
    onSelectUnit: (SpeedUnit) -> Unit,
    onCycleBuffer: () -> Unit,
    onCycleAlarmPattern: () -> Unit,
    onAlarmPauseChange: (Int) -> Unit,
    onCycleValidationDelay: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleVibration: () -> Unit,
    onToggleTts: () -> Unit,
    onToggleSimulation: (Boolean) -> Unit,
    onSimulatedSpeedChange: (Float) -> Unit,
    onTestAlarmClick: () -> Unit,
    onSwitchUiStyle: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(VeloxColors.BgCanvas)
            .safeDrawingPadding(),
    ) {
        VeloxLandscapeNavRail(
            uiState = uiState,
            selectedTab = RambuTab.ALARM,
            isAlarmState = false,
            onSelectTab = onSelectTab,
            onToggleCollapse = onToggleLandscapeMenu,
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Header Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Atur Alarm Kecepatan Maksimal",
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = VeloxColors.TextPrimary,
                    )
                    ArmedStatusPill(
                        armed = uiState.isLimitEnabled,
                        onClick = { onLimitEnabledChange(!uiState.isLimitEnabled) },
                    )
                }

                Text(
                    text = formatRambuClock(nowMs).replace('.', ':'),
                    fontFamily = IbmPlexMonoFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = VeloxColors.TextPrimary,
                )
            }

            // 2-Column Split
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Left Column: Tuner Card + Presets Row
                Column(
                    modifier = Modifier
                        .weight(0.47f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SpeedLimitTunerCard(
                        uiState = uiState,
                        bigDigitSizeSp = 52,
                        onSpeedLimitChange = onSpeedLimitChange,
                        onSpeedLimitAdjust = onSpeedLimitAdjust,
                        onSelectUnit = onSelectUnit,
                    )
                    RoadPresetRow(
                        uiState = uiState,
                        onSpeedLimitChange = onSpeedLimitChange,
                    )
                }

                // Right Column: Trigger Rules + Output Modes + Actions
                Column(
                    modifier = Modifier
                        .weight(0.53f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    GpsTriggerRulesCard(
                        uiState = uiState,
                        onCycleBuffer = onCycleBuffer,
                        onCycleAlarmPattern = onCycleAlarmPattern,
                        onAlarmPauseChange = onAlarmPauseChange,
                        onCycleValidationDelay = onCycleValidationDelay,
                    )
                    AlertOutputModesCard(
                        uiState = uiState,
                        onToggleSound = onToggleSound,
                        onToggleVibration = onToggleVibration,
                        onToggleTts = onToggleTts,
                        onToggleSimulation = onToggleSimulation,
                        onSimulatedSpeedChange = onSimulatedSpeedChange,
                        onSwitchUiStyle = onSwitchUiStyle,
                    )
                    SettingsFooterActions(
                        uiState = uiState,
                        onTestAlarmClick = onTestAlarmClick,
                        onApplyClick = {
                            onLimitEnabledChange(true)
                            onSelectTab(RambuTab.KECEPATAN)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ArmedStatusPill(
    armed: Boolean,
    onClick: () -> Unit,
) {
    val bg = if (armed) VeloxColors.AccentAmberSoft else VeloxColors.BgSurfaceAlt
    val border = if (armed) VeloxColors.AccentAmberBorder else VeloxColors.BorderSubtle
    val fg = if (armed) VeloxColors.AccentAmber else VeloxColors.TextMuted

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(1.dp, border),
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(fg),
            )
            Text(
                text = if (armed) "SIAGA AKTIF" else "NONAKTIF",
                fontFamily = IbmPlexMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                color = fg,
            )
        }
    }
}

@Composable
private fun SpeedLimitTunerCard(
    uiState: SpeedometerUiState,
    bigDigitSizeSp: Int,
    onSpeedLimitChange: (Int) -> Unit,
    onSpeedLimitAdjust: (Int) -> Unit,
    onSelectUnit: (SpeedUnit) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = VeloxColors.BgSurface,
        border = BorderStroke(1.dp, VeloxColors.AccentAmberBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "BATAS MAKSIMAL",
                    fontFamily = IbmPlexMonoFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.sp,
                    letterSpacing = 0.6.sp,
                    color = VeloxColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                )

                // KM/J | MPH segmented toggle pill
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = VeloxColors.BgCanvas,
                    border = BorderStroke(1.dp, VeloxColors.BorderSubtle),
                ) {
                    Row(
                        modifier = Modifier.padding(2.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        UnitChip(
                            label = "KM/J",
                            selected = uiState.speedUnit == SpeedUnit.KMH,
                            onClick = { onSelectUnit(SpeedUnit.KMH) },
                        )
                        UnitChip(
                            label = "MPH",
                            selected = uiState.speedUnit == SpeedUnit.MPH,
                            onClick = { onSelectUnit(SpeedUnit.MPH) },
                        )
                    }
                }
            }

            // Fine Limit Adjuster Row (-1 | 80 km/jam | +1)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FineAdjustButton(label = "−1", onClick = { onSpeedLimitAdjust(-1) })

                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = uiState.displaySpeedLimit.toString(),
                        style = TextStyle(
                            fontFamily = ChakraPetchFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = bigDigitSizeSp.sp,
                            lineHeight = bigDigitSizeSp.sp,
                            fontFeatureSettings = "tnum",
                            color = VeloxColors.AccentAmber,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                    Text(
                        text = uiState.speedUnit.label,
                        fontFamily = DmSansFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = VeloxColors.TextSecondary,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }

                FineAdjustButton(label = "+1", onClick = { onSpeedLimitAdjust(1) })
            }

            // Slider + Scale Marks (20..160)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Slider(
                    value = uiState.speedLimitKmh.coerceIn(20, 160).toFloat(),
                    onValueChange = { onSpeedLimitChange(it.roundToInt()) },
                    valueRange = 20f..160f,
                    colors = SliderDefaults.colors(
                        thumbColor = VeloxColors.AccentAmber,
                        activeTrackColor = VeloxColors.AccentAmber,
                        inactiveTrackColor = VeloxColors.StatusDangerSoft,
                    ),
                    modifier = Modifier.height(28.dp),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    SLIDER_SCALE_MARKS.forEach { mark ->
                        val dispMark = SpeedCalculator.convertFromKmh(mark.toFloat(), uiState.speedUnit).roundToInt()
                        val isClose = kotlin.math.abs(uiState.speedLimitKmh - mark) <= 5
                        Text(
                            text = dispMark.toString(),
                            fontFamily = IbmPlexMonoFontFamily,
                            fontWeight = if (isClose) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 10.sp,
                            color = if (isClose) VeloxColors.AccentAmber else VeloxColors.TextMuted,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UnitChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (selected) VeloxColors.AccentAmber else VeloxColors.BgCanvas)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            text = label,
            fontFamily = IbmPlexMonoFontFamily,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            fontSize = 10.sp,
            color = if (selected) VeloxColors.TextInverse else VeloxColors.TextMuted,
        )
    }
}

@Composable
private fun FineAdjustButton(
    label: String,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = VeloxColors.BgSurfaceAlt,
        border = BorderStroke(1.dp, VeloxColors.BorderStrong),
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontFamily = ChakraPetchFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = VeloxColors.TextPrimary,
            )
        }
    }
}

@Composable
private fun RoadPresetRow(
    uiState: SpeedometerUiState,
    onSpeedLimitChange: (Int) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        VELOX_ROAD_PRESETS.forEach { (kmh, title) ->
            val selected = uiState.speedLimitKmh == kmh
            val dispVal = SpeedCalculator.convertFromKmh(kmh.toFloat(), uiState.speedUnit).roundToInt()

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (selected) VeloxColors.AccentAmberSoft else VeloxColors.BgSurface,
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) VeloxColors.AccentAmber else VeloxColors.BorderSubtle,
                ),
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button) { onSpeedLimitChange(kmh) },
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = dispVal.toString(),
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = if (selected) VeloxColors.AccentAmber else VeloxColors.TextPrimary,
                    )
                    Text(
                        text = title,
                        fontFamily = DmSansFontFamily,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 11.sp,
                        color = if (selected) VeloxColors.AccentAmber else VeloxColors.TextSecondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun GpsTriggerRulesCard(
    uiState: SpeedometerUiState,
    onCycleBuffer: () -> Unit,
    onCycleAlarmPattern: () -> Unit,
    onAlarmPauseChange: (Int) -> Unit,
    onCycleValidationDelay: () -> Unit,
) {
    val dispBuffer = SpeedCalculator.convertFromKmh(uiState.speedBufferKmh.toFloat(), uiState.speedUnit).roundToInt()
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = VeloxColors.BgSurface,
        border = BorderStroke(1.dp, VeloxColors.BorderSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            RuleItemRow(
                title = "Toleransi Buffer Kecepatan",
                subtitle = "Alarm berbunyi mulai ${uiState.displayTriggerSpeed} ${uiState.speedUnit.label}",
                badgeText = "+$dispBuffer ${uiState.speedUnit.label}",
                onClick = onCycleBuffer,
            )
            HorizontalDivider(thickness = 1.dp, color = VeloxColors.BorderSubtle)
            RuleItemRow(
                title = "Pola Alarm",
                subtitle = "Untuk suara, getar, dan kedip layar",
                badgeText = uiState.alarmPattern.label,
                onClick = onCycleAlarmPattern,
            )
            if (uiState.alarmPattern == AlarmPattern.TRIPLE) {
                HorizontalDivider(thickness = 1.dp, color = VeloxColors.BorderSubtle)
                RuleItemRow(
                    title = "Jeda Alarm",
                    subtitle = "Setelah 3 bip. Ketuk untuk menambah 5 detik",
                    badgeText = "${uiState.alarmPauseSec} dtk",
                    onClick = {
                        val next = uiState.alarmPauseSec + AlarmPattern.PAUSE_STEP_SEC
                        onAlarmPauseChange(if (next > AlarmPattern.MAX_PAUSE_SEC) AlarmPattern.MIN_PAUSE_SEC else next)
                    },
                )
            }
            HorizontalDivider(thickness = 1.dp, color = VeloxColors.BorderSubtle)
            RuleItemRow(
                title = "Jeda Validasi Sinyal GPS",
                subtitle = "Abaikan lonjakan kecepatan sesaat",
                badgeText = "${uiState.gpsValidationDelaySec}.0 dtk",
                onClick = onCycleValidationDelay,
            )
        }
    }
}

@Composable
private fun RuleItemRow(
    title: String,
    subtitle: String,
    badgeText: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp),
        ) {
            Text(
                text = title,
                fontFamily = DmSansFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                color = VeloxColors.TextPrimary,
            )
            Text(
                text = subtitle,
                fontFamily = DmSansFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 10.sp,
                color = VeloxColors.TextSecondary,
            )
        }
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = VeloxColors.BgSurfaceAlt,
            border = BorderStroke(1.dp, VeloxColors.BorderStrong),
        ) {
            Text(
                text = badgeText,
                fontFamily = IbmPlexMonoFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                color = VeloxColors.AccentAmber,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun AlertOutputModesCard(
    uiState: SpeedometerUiState,
    onToggleSound: () -> Unit,
    onToggleVibration: () -> Unit,
    onToggleTts: () -> Unit,
    onToggleSimulation: (Boolean) -> Unit,
    onSimulatedSpeedChange: (Float) -> Unit,
    onSwitchUiStyle: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = VeloxColors.BgSurface,
        border = BorderStroke(1.dp, VeloxColors.BorderSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutputModeToggleRow(
                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                title = "Sirene Kabin",
                subtitle = "Prioritas di atas musik Bluetooth",
                checked = uiState.isSoundEnabled,
                onCheckedChange = { onToggleSound() },
            )
            HorizontalDivider(thickness = 1.dp, color = VeloxColors.BorderSubtle)
            OutputModeToggleRow(
                icon = Icons.Rounded.Vibration,
                title = "Getar Haptik & Layar Merah",
                subtitle = "Kedip latar merah saat darurat",
                checked = uiState.isVibrationEnabled,
                onCheckedChange = { onToggleVibration() },
            )
            HorizontalDivider(thickness = 1.dp, color = VeloxColors.BorderSubtle)
            OutputModeToggleRow(
                icon = Icons.Rounded.RecordVoiceOver,
                title = "Peringatan Suara (TTS)",
                subtitle = "\"Peringatan, kecepatan melebihi batas\"",
                checked = uiState.isTtsEnabled,
                onCheckedChange = { onToggleTts() },
            )
            HorizontalDivider(thickness = 1.dp, color = VeloxColors.BorderSubtle)
            OutputModeToggleRow(
                icon = Icons.Rounded.Science,
                title = "Mode Simulasi GPS",
                subtitle = "Uji kecepatan & alarm tanpa berkendara",
                checked = uiState.isSimulationMode,
                onCheckedChange = onToggleSimulation,
            )

            AnimatedVisibility(visible = uiState.isSimulationMode) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Laju Simulasi: ${uiState.displaySpeed} ${uiState.speedUnit.label}",
                        fontFamily = IbmPlexMonoFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        color = VeloxColors.AccentAmber,
                    )
                    Slider(
                        value = uiState.simulatedSpeedKmh,
                        onValueChange = onSimulatedSpeedChange,
                        valueRange = 0f..160f,
                        colors = SliderDefaults.colors(
                            thumbColor = VeloxColors.AccentAmber,
                            activeTrackColor = VeloxColors.AccentAmber,
                            inactiveTrackColor = VeloxColors.BgElevated,
                        ),
                        modifier = Modifier.height(26.dp),
                    )
                }
            }

            HorizontalDivider(thickness = 1.dp, color = VeloxColors.BorderSubtle)

            // Quick switch between Page 1 (Velox Dark) and Page 2 (Claude - Rambu)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onSwitchUiStyle)
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = VeloxColors.AccentAmber,
                        modifier = Modifier.size(18.dp),
                    )
                    Column {
                        Text(
                            text = "Gaya Desain Tampilan",
                            fontFamily = DmSansFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = VeloxColors.TextPrimary,
                        )
                        Text(
                            text = "Ketuk untuk pindah ke Rambu Jalan (Claude)",
                            fontFamily = DmSansFontFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = 10.sp,
                            color = VeloxColors.TextSecondary,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = VeloxColors.AccentAmberSoft,
                    border = BorderStroke(1.dp, VeloxColors.AccentAmberBorder),
                ) {
                    Text(
                        text = if (uiState.uiDesignStyle == UiDesignStyle.VELOX_DARK) "VELOX" else "RAMBU",
                        fontFamily = IbmPlexMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = VeloxColors.AccentAmber,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun OutputModeToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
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
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) VeloxColors.AccentAmber else VeloxColors.TextMuted,
                modifier = Modifier.size(18.dp),
            )
            Column {
                Text(
                    text = title,
                    fontFamily = DmSansFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = VeloxColors.TextPrimary,
                )
                Text(
                    text = subtitle,
                    fontFamily = DmSansFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 10.sp,
                    color = VeloxColors.TextSecondary,
                )
            }
        }
        VeloxSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            width = 40.dp,
            height = 22.dp,
        )
    }
}

@Composable
private fun SettingsFooterActions(
    uiState: SpeedometerUiState,
    onTestAlarmClick: () -> Unit,
    onApplyClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(46.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(13.dp),
            color = VeloxColors.BgSurfaceAlt,
            border = BorderStroke(1.dp, VeloxColors.BorderStrong),
            modifier = Modifier
                .width(108.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(13.dp))
                .clickable(role = Role.Button, onClick = onTestAlarmClick),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxSize(),
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = VeloxColors.TextPrimary,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Tes Alarm",
                    fontFamily = DmSansFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = VeloxColors.TextPrimary,
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(13.dp),
            color = VeloxColors.AccentAmber,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(13.dp))
                .clickable(role = Role.Button, onClick = onApplyClick),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxSize(),
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = VeloxColors.TextInverse,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Terapkan Batas ${uiState.displaySpeedLimit} ${uiState.speedUnit.label}",
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = VeloxColors.TextInverse,
                )
            }
        }
    }
}
