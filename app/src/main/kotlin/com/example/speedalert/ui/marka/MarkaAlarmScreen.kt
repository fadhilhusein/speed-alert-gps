package com.example.speedalert.ui.marka

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.example.speedalert.domain.AlarmPattern
import com.example.speedalert.domain.AlarmSoundMode
import com.example.speedalert.domain.SpeedCalculator
import com.example.speedalert.domain.SpeedUnit
import com.example.speedalert.ui.speedometer.AppTab
import com.example.speedalert.ui.speedometer.SpeedometerUiState
import com.example.speedalert.ui.theme.MarkaColors
import com.example.speedalert.ui.theme.OverpassFontFamily
import kotlin.math.abs
import kotlin.math.roundToInt

private data class RoadPreset(val speedKmh: Int, val label: String)

private val ROAD_PRESETS = listOf(
    RoadPreset(30, "Permukiman"),
    RoadPreset(50, "Kota"),
    RoadPreset(80, "Antarkota"),
    RoadPreset(100, "Tol"),
)

/**
 * Screen 6: "6 Atur Batas Alarm" from Marka.
 */
@Composable
fun MarkaAlarmScreen(
    uiState: SpeedometerUiState,
    onSelectTab: (AppTab) -> Unit,
    onSpeedLimitChange: (Int) -> Unit,
    onSpeedLimitAdjust: (Int) -> Unit,
    onCycleEarlyWarning: () -> Unit,
    onCycleAlarmSound: () -> Unit,
    onToggleVibration: () -> Unit,
    onToggleSimulation: (Boolean) -> Unit,
    onSimulatedSpeedChange: (Float) -> Unit,
    onToggleTts: () -> Unit,
    onCycleBuffer: () -> Unit,
    onCycleAlarmPattern: () -> Unit,
    onAlarmPauseChange: (Int) -> Unit,
    onSwitchUiStyle: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MarkaColors.Surface),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(top = 12.dp),
        ) {
            // Header
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                Text(
                    text = "Batas alarm",
                    fontFamily = OverpassFontFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = 30.sp,
                    color = MarkaColors.Ink,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Geser penanda atau pilih jenis jalan",
                    fontFamily = OverpassFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    color = MarkaColors.Muted,
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Upper Interactive Split: Left Sign + Stepper | Right Draggable Vertical Zone Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(338.dp)
                    .padding(start = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Left column: Big SpeedLimitSign + (- / km/j / +) Stepper
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                ) {
                    val signSize = min(maxWidth * 0.92f, 212.dp)
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        SpeedLimitSign(
                            limitValue = uiState.displaySpeedLimit,
                            outerSize = signSize,
                        )

                        LimitStepper(
                            uiState = uiState,
                            onSpeedLimitAdjust = onSpeedLimitAdjust,
                            modifier = Modifier.padding(bottom = 12.dp),
                        )
                    }
                }

                // Right column: Interactive Vertical Zone Ruler with Draggable Handle
                InteractiveZoneRuler(
                    uiState = uiState,
                    onSpeedLimitChange = onSpeedLimitChange,
                    modifier = Modifier
                        .width(126.dp)
                        .fillMaxHeight(),
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            RoadPresetsRow(
                uiState = uiState,
                onSpeedLimitChange = onSpeedLimitChange,
                modifier = Modifier.padding(horizontal = 20.dp),
            )

            Spacer(modifier = Modifier.height(16.dp))

            AlarmOptionsList(
                uiState = uiState,
                onSelectTab = onSelectTab,
                onCycleEarlyWarning = onCycleEarlyWarning,
                onCycleAlarmSound = onCycleAlarmSound,
                onToggleVibration = onToggleVibration,
                onToggleTts = onToggleTts,
                onCycleBuffer = onCycleBuffer,
                onCycleAlarmPattern = onCycleAlarmPattern,
                onAlarmPauseChange = onAlarmPauseChange,
                onToggleSimulation = onToggleSimulation,
                onSimulatedSpeedChange = onSimulatedSpeedChange,
                onSwitchUiStyle = onSwitchUiStyle,
            )
        }

        MarkaTabBar(
            selectedTab = uiState.selectedTab,
            onSelectTab = onSelectTab,
        )
    }
}

/**
 * Landscape version of Screen 6: limit controls on the left, alarm options on the right.
 */
@Composable
fun MarkaAlarmLandscapeScreen(
    uiState: SpeedometerUiState,
    onSelectTab: (AppTab) -> Unit,
    onToggleLandscapeMenu: () -> Unit,
    onSpeedLimitChange: (Int) -> Unit,
    onSpeedLimitAdjust: (Int) -> Unit,
    onCycleEarlyWarning: () -> Unit,
    onCycleAlarmSound: () -> Unit,
    onToggleVibration: () -> Unit,
    onToggleTts: () -> Unit,
    onCycleBuffer: () -> Unit,
    onCycleAlarmPattern: () -> Unit,
    onAlarmPauseChange: (Int) -> Unit,
    onToggleSimulation: (Boolean) -> Unit,
    onSimulatedSpeedChange: (Float) -> Unit,
    onSwitchUiStyle: () -> Unit,
) {
    MarkaLandscapeScaffold(
        selectedTab = AppTab.ALARM,
        isRailCollapsed = uiState.isLandscapeMenuCollapsed,
        topStripColor = MarkaColors.Surface,
        onSelectTab = onSelectTab,
        onToggleRail = onToggleLandscapeMenu,
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .weight(0.53f)
                    .fillMaxHeight()
                    .background(MarkaColors.Surface)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
                    .padding(top = 8.dp, bottom = 12.dp),
            ) {
                Text(
                    text = "Batas alarm",
                    fontFamily = OverpassFontFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = 26.sp,
                    color = MarkaColors.Ink,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(start = 20.dp, top = 6.dp, bottom = 10.dp),
                ) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center,
                    ) {
                        val signSize = min(maxWidth * 0.8f, maxHeight - 60.dp).coerceIn(72.dp, 190.dp)
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            SpeedLimitSign(limitValue = uiState.displaySpeedLimit, outerSize = signSize)
                            LimitStepper(uiState = uiState, onSpeedLimitAdjust = onSpeedLimitAdjust, compact = true)
                        }
                    }
                    InteractiveZoneRuler(
                        uiState = uiState,
                        onSpeedLimitChange = onSpeedLimitChange,
                        modifier = Modifier
                            .width(126.dp)
                            .fillMaxHeight(),
                    )
                }
                RoadPresetsRow(
                    uiState = uiState,
                    onSpeedLimitChange = onSpeedLimitChange,
                    compact = true,
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
            }

            Column(
                modifier = Modifier
                    .weight(0.47f)
                    .fillMaxHeight()
                    .background(MarkaColors.White)
                    .verticalScroll(rememberScrollState())
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(WindowInsetsSides.End + WindowInsetsSides.Bottom)
                    ),
            ) {
                AlarmOptionsList(
                    uiState = uiState,
                    onSelectTab = onSelectTab,
                    onCycleEarlyWarning = onCycleEarlyWarning,
                    onCycleAlarmSound = onCycleAlarmSound,
                    onToggleVibration = onToggleVibration,
                    onToggleTts = onToggleTts,
                    onCycleBuffer = onCycleBuffer,
                    onCycleAlarmPattern = onCycleAlarmPattern,
                    onAlarmPauseChange = onAlarmPauseChange,
                    onToggleSimulation = onToggleSimulation,
                    onSimulatedSpeedChange = onSimulatedSpeedChange,
                    onSwitchUiStyle = onSwitchUiStyle,
                )
            }
        }
    }
}

@Composable
private fun LimitStepper(
    uiState: SpeedometerUiState,
    onSpeedLimitAdjust: (Int) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    Row(
        modifier = modifier
            .widthIn(max = 212.dp)
            .fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val buttonSize = if (compact) 48.dp else 60.dp
        StepperSquareButton(
            icon = Icons.Rounded.Remove,
            contentDescription = "Kurangi batas 5 km/j",
            size = buttonSize,
            onClick = { onSpeedLimitAdjust(-5) },
        )
        Text(
            text = uiState.speedUnit.label,
            fontFamily = OverpassFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = if (compact) 18.sp else 22.sp,
            color = MarkaColors.Ink,
            maxLines = 1,
            softWrap = false,
        )
        StepperSquareButton(
            icon = Icons.Rounded.Add,
            contentDescription = "Tambah batas 5 km/j",
            size = buttonSize,
            onClick = { onSpeedLimitAdjust(5) },
        )
    }
}

/** Road type presets: Permukiman 30, Kota 50, Antarkota 80, Tol 100. */
@Composable
private fun RoadPresetsRow(
    uiState: SpeedometerUiState,
    onSpeedLimitChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp),
    ) {
        ROAD_PRESETS.forEach { preset ->
            val selected = uiState.speedLimitKmh == preset.speedKmh
            val displayVal = SpeedCalculator
                .convertFromKmh(preset.speedKmh.toFloat(), uiState.speedUnit)
                .roundToInt()

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (selected) MarkaColors.Green else MarkaColors.White,
                border = BorderStroke(
                    width = 2.dp,
                    color = if (selected) MarkaColors.Green else MarkaColors.Line,
                ),
                modifier = Modifier
                    // Long labels get more room
                    .weight(if (preset.label.length > 8) 1.25f else 1f)
                    .height(if (compact) 56.dp else 68.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(role = Role.Button) { onSpeedLimitChange(preset.speedKmh) },
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    Text(
                        text = displayVal.toString(),
                        style = TextStyle(
                            fontFamily = OverpassFontFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = 24.sp,
                            fontFeatureSettings = "tnum",
                            color = if (selected) MarkaColors.White else MarkaColors.Ink,
                        ),
                    )
                    Text(
                        text = preset.label,
                        fontFamily = OverpassFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (compact) 11.sp else 12.sp,
                        color = if (selected) MarkaColors.White else MarkaColors.Muted,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

/** White list of alarm options from Screen 6, shared by portrait and landscape. */
@Composable
private fun AlarmOptionsList(
    uiState: SpeedometerUiState,
    onSelectTab: (AppTab) -> Unit,
    onCycleEarlyWarning: () -> Unit,
    onCycleAlarmSound: () -> Unit,
    onToggleVibration: () -> Unit,
    onToggleTts: () -> Unit,
    onCycleBuffer: () -> Unit,
    onCycleAlarmPattern: () -> Unit,
    onAlarmPauseChange: (Int) -> Unit,
    onToggleSimulation: (Boolean) -> Unit,
    onSimulatedSpeedChange: (Float) -> Unit,
    onSwitchUiStyle: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MarkaColors.White),
    ) {
        val earlyWarningText = if (uiState.earlyWarningKmh <= 0) {
            "Mati"
        } else {
            val converted = SpeedCalculator
                .convertFromKmh(uiState.earlyWarningKmh.toFloat(), uiState.speedUnit)
                .roundToInt()
                .coerceAtLeast(1)
            "$converted ${uiState.speedUnit.label}"
        }

        AlarmOptionChevronRow(
            icon = Icons.Rounded.Warning,
            title = "Peringatan awal",
            subtitle = "Layar kuning sebelum batas",
            valueText = earlyWarningText,
            onClick = onCycleEarlyWarning,
        )

        AlarmOptionChevronRow(
            icon = if (uiState.alarmSoundMode == AlarmSoundMode.OFF) {
                Icons.AutoMirrored.Rounded.VolumeOff
            } else {
                Icons.AutoMirrored.Rounded.VolumeUp
            },
            title = "Suara alarm",
            subtitle = "Berulang sampai melambat",
            valueText = uiState.alarmSoundMode.label,
            onClick = onCycleAlarmSound,
        )

        AlarmOptionChevronRow(
            icon = Icons.Rounded.Repeat,
            title = "Pola alarm",
            subtitle = "Untuk suara, getar, dan kedip layar",
            valueText = uiState.alarmPattern.label,
            onClick = onCycleAlarmPattern,
        )

        if (uiState.alarmPattern == AlarmPattern.TRIPLE) {
            AlarmPauseRow(pauseSec = uiState.alarmPauseSec, onPauseChange = onAlarmPauseChange)
        }

        AlarmOptionSwitchRow(
            icon = Icons.Rounded.Vibration,
            title = "Getar",
            subtitle = "Saat melewati batas",
            checked = uiState.isVibrationEnabled,
            onCheckedChange = { onToggleVibration() },
        )

        AlarmOptionSwitchRow(
            icon = Icons.Rounded.RecordVoiceOver,
            title = "Peringatan suara",
            subtitle = "Ucapan Bahasa Indonesia saat lewat batas",
            checked = uiState.isTtsEnabled,
            onCheckedChange = { onToggleTts() },
        )

        AlarmOptionChevronRow(
            icon = Icons.Rounded.Tune,
            title = "Toleransi",
            subtitle = "Alarm berbunyi mulai ${uiState.displayTriggerSpeed} ${uiState.speedUnit.label}",
            valueText = "+${uiState.displayTriggerSpeed - uiState.displaySpeedLimit} ${uiState.speedUnit.label}",
            onClick = onCycleBuffer,
        )

        // Indoor Simulation Mode Option for instant testing of all Marka states
        AlarmOptionSwitchRow(
            icon = Icons.Rounded.Science,
            title = "Mode simulasi",
            subtitle = "Uji tampilan & bunyi alarm tanpa jalan",
            checked = uiState.isSimulationMode,
            onCheckedChange = onToggleSimulation,
        )

        AnimatedVisibility(visible = uiState.isSimulationMode) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MarkaColors.Surface.copy(alpha = 0.6f))
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Kecepatan uji: ${uiState.displaySpeed} ${uiState.speedUnit.label}",
                        fontFamily = OverpassFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        color = MarkaColors.Ink,
                    )
                    Text(
                        text = "Lihat layar →",
                        fontFamily = OverpassFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        color = MarkaColors.Green,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSelectTab(AppTab.KECEPATAN) }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }

                Slider(
                    value = uiState.simulatedSpeedKmh,
                    onValueChange = onSimulatedSpeedChange,
                    valueRange = 0f..140f,
                    colors = SliderDefaults.colors(
                        thumbColor = MarkaColors.Green,
                        activeTrackColor = MarkaColors.Green,
                        inactiveTrackColor = MarkaColors.Line,
                    ),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SimPresetChip(
                        label = "Aman",
                        bgColor = MarkaColors.Green,
                        textColor = MarkaColors.White,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onSimulatedSpeedChange((uiState.speedLimitKmh - 12).coerceAtLeast(10).toFloat())
                            onSelectTab(AppTab.KECEPATAN)
                        },
                    )
                    SimPresetChip(
                        label = "Hampir",
                        bgColor = MarkaColors.Yellow,
                        textColor = MarkaColors.Ink,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            val warn = uiState.earlyWarningKmh.coerceAtLeast(3)
                            onSimulatedSpeedChange((uiState.speedLimitKmh - warn + 1).coerceAtLeast(5).toFloat())
                            onSelectTab(AppTab.KECEPATAN)
                        },
                    )
                    SimPresetChip(
                        label = "Lewat batas",
                        bgColor = MarkaColors.RedFill,
                        textColor = MarkaColors.White,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onSimulatedSpeedChange((uiState.speedLimitKmh + 12).coerceAtMost(140).toFloat())
                            onSelectTab(AppTab.KECEPATAN)
                        },
                    )
                }
            }
        }

        AlarmOptionChevronRow(
            icon = Icons.Rounded.Palette,
            title = "Gaya tampilan",
            subtitle = "Pindah ke Velox Dark, ada mode HUD",
            valueText = "Marka",
            onClick = onSwitchUiStyle,
        )
    }
}

@Composable
private fun InteractiveZoneRuler(
    uiState: SpeedometerUiState,
    onSpeedLimitChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    // The scale uses the selected unit, so it agrees with the number on the sign
    val unit = uiState.speedUnit
    val speedLimit = uiState.displaySpeedLimit
    val earlyWarning = SpeedCalculator.convertFromKmh(uiState.earlyWarningKmh.toFloat(), unit)
    val maxScale = when {
        unit == SpeedUnit.MPH -> if (speedLimit > 100) 120 else 100
        speedLimit > 140 -> 180
        else -> 140
    }
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val currentOnLimitChange by rememberUpdatedState(onSpeedLimitChange)

    BoxWithConstraints(modifier = modifier) {
        val heightPx = with(density) { maxHeight.toPx() }
        val topPadPx = with(density) { 8.dp.toPx() }
        val bottomPadPx = with(density) { 12.dp.toPx() }
        val spanPx = (heightPx - topPadPx - bottomPadPx).coerceAtLeast(1f)

        fun speedToY(v: Float): Float {
            val frac = (v / maxScale.toFloat()).coerceIn(0f, 1f)
            return (topPadPx + spanPx) - frac * spanPx
        }

        fun yToSnappedKmh(y: Float): Int {
            val frac = (((topPadPx + spanPx) - y) / spanPx).coerceIn(0f, 1f)
            val raw = frac * maxScale
            val snapped = ((raw / 5f).roundToInt() * 5).coerceIn(10, maxScale)
            return (snapped / unit.kmhFactor).roundToInt()
        }

        val limitY = speedToY(speedLimit.toFloat())
        val warnY = speedToY((speedLimit - earlyWarning).coerceAtLeast(0f))
        val zeroY = speedToY(0f)
        val topY = speedToY(maxScale.toFloat())

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(maxScale, unit, heightPx) {
                    detectTapGestures { offset ->
                        currentOnLimitChange(yToSnappedKmh(offset.y))
                    }
                }
                .pointerInput(maxScale, unit, heightPx) {
                    detectVerticalDragGestures { change, _ ->
                        change.consume()
                        currentOnLimitChange(yToSnappedKmh(change.position.y))
                    }
                },
        ) {
            val barWidth = 40.dp.toPx()
            val barLeft = size.width - barWidth

            // 1. Over Zone (Red, from topY down to limitY)
            if (limitY > topY) {
                drawRect(
                    color = MarkaColors.RedFill,
                    topLeft = Offset(barLeft, topY),
                    size = Size(barWidth, limitY - topY),
                )
            }

            // 2. Warning Zone (Yellow, from limitY down to warnY)
            if (warnY > limitY) {
                drawRect(
                    color = MarkaColors.YellowFill,
                    topLeft = Offset(barLeft, limitY),
                    size = Size(barWidth, warnY - limitY),
                )
            }

            // 3. Safe Zone (Green, from warnY down to zeroY)
            if (zeroY > warnY) {
                drawRect(
                    color = MarkaColors.GreenFill,
                    topLeft = Offset(barLeft, warnY),
                    size = Size(barWidth, zeroY - warnY),
                )
            }

            // 4. White ticks inside the 40dp zone bar every 10 km/j
            val majorTickW = 26.dp.toPx()
            val minorTickW = 16.dp.toPx()
            val tickH = 2.dp.toPx()
            for (v in 0..maxScale step 10) {
                val y = speedToY(v.toFloat())
                val tw = if (v % 20 == 0) majorTickW else minorTickW
                drawRect(
                    color = MarkaColors.White,
                    topLeft = Offset(size.width - tw, y - tickH / 2f),
                    size = Size(tw, tickH),
                )
            }

            // 5. Scale numbers (0, 20, ..., maxScale) avoiding collision with the drag handle
            val labelRightX = barLeft - 10.dp.toPx()
            val handleClearance = 34.dp.toPx()
            for (v in 0..maxScale step 20) {
                val y = speedToY(v.toFloat())
                if (abs(y - limitY) < handleClearance) continue

                val measured = textMeasurer.measure(
                    text = v.toString(),
                    style = TextStyle(
                        fontFamily = OverpassFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MarkaColors.Muted,
                        fontFeatureSettings = "tnum",
                    ),
                )
                drawText(
                    textLayoutResult = measured,
                    topLeft = Offset(
                        x = labelRightX - measured.size.width,
                        y = y - measured.size.height / 2f,
                    ),
                )
            }

            // 6. Dark Limit Line connecting drag handle to zone bar
            val lineW = 72.dp.toPx()
            val lineH = 5.dp.toPx()
            drawRect(
                color = MarkaColors.Ink,
                topLeft = Offset(size.width - lineW, limitY - lineH / 2f),
                size = Size(lineW, lineH),
            )
        }

        // Draggable 56dp circular Limit Drag Handle matching Screen 6
        val handleSize = 56.dp
        val handleSizePx = with(density) { handleSize.toPx() }
        val handleX = with(density) { (maxWidth - 108.dp).toPx() }.roundToInt()
        val handleY = (limitY - handleSizePx / 2f)
            .coerceIn(0f, (heightPx - handleSizePx).coerceAtLeast(0f))
            .roundToInt()

        Box(
            modifier = Modifier
                .offset { IntOffset(handleX, handleY) }
                .size(handleSize)
                .clip(CircleShape)
                .background(MarkaColors.Ink),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.UnfoldMore,
                contentDescription = "Geser batas kecepatan",
                tint = MarkaColors.White,
                modifier = Modifier.size(30.dp),
            )
        }
    }
}

@Composable
private fun StepperSquareButton(
    icon: ImageVector,
    contentDescription: String,
    size: Dp = 60.dp,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MarkaColors.White,
        border = BorderStroke(2.dp, MarkaColors.Line),
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) MarkaColors.Ink else MarkaColors.Line,
                modifier = Modifier.size(size / 2),
            )
        }
    }
}

/** Input for the pause between two groups of three pulses. */
@Composable
private fun AlarmPauseRow(pauseSec: Int, onPauseChange: (Int) -> Unit) {
    AlarmOptionRow(icon = Icons.Rounded.Timer, title = "Jeda alarm", subtitle = "Setelah 3 bip") {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            StepperSquareButton(
                icon = Icons.Rounded.Remove,
                contentDescription = "Kurangi jeda ${AlarmPattern.PAUSE_STEP_SEC} detik",
                size = 48.dp,
                enabled = pauseSec > AlarmPattern.MIN_PAUSE_SEC,
                onClick = { onPauseChange(pauseSec - AlarmPattern.PAUSE_STEP_SEC) },
            )
            Text(
                text = "$pauseSec dtk",
                fontFamily = OverpassFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp,
                color = MarkaColors.Green,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.widthIn(min = 52.dp),
            )
            StepperSquareButton(
                icon = Icons.Rounded.Add,
                contentDescription = "Tambah jeda ${AlarmPattern.PAUSE_STEP_SEC} detik",
                size = 48.dp,
                enabled = pauseSec < AlarmPattern.MAX_PAUSE_SEC,
                onClick = { onPauseChange(pauseSec + AlarmPattern.PAUSE_STEP_SEC) },
            )
        }
    }
}

@Composable
private fun AlarmOptionChevronRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    valueText: String,
    onClick: () -> Unit,
) {
    AlarmOptionRow(icon = icon, title = title, subtitle = subtitle, valueText = valueText, onClick = onClick) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MarkaColors.Muted,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
private fun AlarmOptionSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    AlarmOptionRow(icon = icon, title = title, subtitle = subtitle, onClick = { onCheckedChange(!checked) }) {
        MarkaSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

/**
 * Base of all alarm option rows. A narrow list (landscape on a small phone) hides the icon and
 * shows the value below the text, because they do not fit beside it.
 */
@Composable
private fun AlarmOptionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    valueText: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(thickness = 1.dp, color = MarkaColors.Line)
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isNarrow = maxWidth < 340.dp
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 74.dp)
                    .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
                    .padding(horizontal = if (isNarrow) 14.dp else 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (isNarrow) 8.dp else 14.dp),
            ) {
                if (!isNarrow) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MarkaColors.Ink,
                        modifier = Modifier.size(26.dp),
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = title,
                        fontFamily = OverpassFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        color = MarkaColors.Ink,
                    )
                    Text(
                        text = subtitle,
                        fontFamily = OverpassFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp,
                        lineHeight = 18.sp,
                        color = MarkaColors.Muted,
                    )
                    if (isNarrow && valueText != null) OptionValueText(valueText)
                }
                if (!isNarrow && valueText != null) OptionValueText(valueText)
                trailing()
            }
        }
    }
}

@Composable
private fun OptionValueText(text: String) {
    Text(
        text = text,
        fontFamily = OverpassFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 16.sp,
        color = MarkaColors.Green,
        maxLines = 1,
    )
}

@Composable
private fun SimPresetChip(
    label: String,
    bgColor: androidx.compose.ui.graphics.Color,
    textColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontFamily = OverpassFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp,
                color = textColor,
            )
        }
    }
}
