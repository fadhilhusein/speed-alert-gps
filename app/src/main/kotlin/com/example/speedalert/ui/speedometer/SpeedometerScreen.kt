package com.example.speedalert.ui.speedometer

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.GpsOff
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SatelliteAlt
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.speedalert.alert.SpeedAlertController
import com.example.speedalert.data.GpsSpeedTracker
import com.example.speedalert.data.SharedPrefsSpeedRepository
import com.example.speedalert.domain.GpsStatus
import com.example.speedalert.domain.SpeedCalculator
import com.example.speedalert.ui.theme.CockpitColors
import com.example.speedalert.ui.theme.InstrumentSansFontFamily
import com.example.speedalert.ui.theme.JostFontFamily
import com.example.speedalert.ui.theme.SplineSansMonoFontFamily
import java.util.Locale
import kotlin.math.roundToInt

private val SPEED_PRESETS_KMH = listOf(40, 60, 80, 100, 120)

@Composable
fun SpeedometerRoute() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val repository = remember(context) { SharedPrefsSpeedRepository(context) }
    val gpsTracker = remember(context) { GpsSpeedTracker(context) }
    val alertController = remember(context) { SpeedAlertController(context) }
    val viewModel: SpeedometerViewModel = viewModel(
        factory = SpeedometerViewModel.factory(repository),
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var hasPermission by remember { mutableStateOf(context.hasLocationPermission()) }
    var isForeground by remember { mutableStateOf(true) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasPermission = granted
        viewModel.onLocationPermissionChanged(
            granted = granted,
            isGpsProviderEnabled = gpsTracker.isGpsProviderEnabled(),
        )
    }

    LaunchedEffect(Unit) {
        val granted = context.hasLocationPermission()
        hasPermission = granted
        viewModel.onLocationPermissionChanged(
            granted = granted,
            isGpsProviderEnabled = gpsTracker.isGpsProviderEnabled(),
        )
        if (!granted) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                )
            )
        }
    }

    DisposableEffect(context) {
        val window = context.findActivity()?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    isForeground = true
                    val granted = context.hasLocationPermission()
                    hasPermission = granted
                    viewModel.onLocationPermissionChanged(
                        granted = granted,
                        isGpsProviderEnabled = gpsTracker.isGpsProviderEnabled(),
                    )
                }

                Lifecycle.Event.ON_PAUSE -> {
                    isForeground = false
                    alertController.stop()
                }

                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            alertController.release()
        }
    }

    LaunchedEffect(hasPermission, isForeground) {
        if (hasPermission && isForeground) {
            gpsTracker.observeGpsUpdates().collect { event ->
                viewModel.onGpsEvent(event)
            }
        }
    }

    LaunchedEffect(
        uiState.isOverspeeding,
        uiState.isSoundEnabled,
        uiState.isVibrationEnabled,
        isForeground,
    ) {
        alertController.updateAlertState(
            isOverspeeding = uiState.isOverspeeding && isForeground,
            soundEnabled = uiState.isSoundEnabled,
            vibrationEnabled = uiState.isVibrationEnabled,
        )
    }

    SpeedometerScreen(
        uiState = uiState,
        onRequestPermission = {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                )
            )
        },
        onOpenLocationSettings = {
            runCatching {
                context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
            }
        },
        onSpeedLimitChange = viewModel::setSpeedLimitKmh,
        onSpeedLimitAdjust = viewModel::adjustSpeedLimitKmh,
        onLimitEnabledChange = viewModel::setLimitEnabled,
        onToggleSound = viewModel::toggleSound,
        onToggleVibration = viewModel::toggleVibration,
        onToggleUnit = viewModel::toggleSpeedUnit,
        onToggleSimulation = { enabled ->
            viewModel.setSimulationMode(enabled)
            if (enabled && uiState.simulatedSpeedKmh == 0f) {
                viewModel.setSimulatedSpeedKmh(64f)
            }
        },
        onSimulatedSpeedChange = viewModel::setSimulatedSpeedKmh,
        onResetTrip = viewModel::resetTrip,
    )
}

@Composable
fun SpeedometerScreen(
    uiState: SpeedometerUiState,
    onRequestPermission: () -> Unit,
    onOpenLocationSettings: () -> Unit,
    onSpeedLimitChange: (Int) -> Unit,
    onSpeedLimitAdjust: (Int) -> Unit,
    onLimitEnabledChange: (Boolean) -> Unit,
    onToggleSound: () -> Unit,
    onToggleVibration: () -> Unit,
    onToggleUnit: () -> Unit,
    onToggleSimulation: (Boolean) -> Unit,
    onSimulatedSpeedChange: (Float) -> Unit,
    onResetTrip: () -> Unit,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "overspeedPulse")
    val flashPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 420, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "crimsonFlashPhase",
    )

    val backgroundBrush = if (uiState.isOverspeeding) {
        val topFlash = lerp(CockpitColors.CrimsonStart, CockpitColors.CrimsonVivid, flashPhase)
        val bottomFlash = lerp(CockpitColors.CrimsonEnd, CockpitColors.Error, flashPhase)
        Brush.verticalGradient(colors = listOf(topFlash, bottomFlash))
    } else {
        Brush.verticalGradient(colors = listOf(CockpitColors.Background, CockpitColors.Background))
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundBrush)
            .safeDrawingPadding(),
    ) {
        val isLandscape = maxWidth > maxHeight

        if (isLandscape) {
            LandscapeCockpitLayout(
                uiState = uiState,
                onRequestPermission = onRequestPermission,
                onOpenLocationSettings = onOpenLocationSettings,
                onSpeedLimitChange = onSpeedLimitChange,
                onSpeedLimitAdjust = onSpeedLimitAdjust,
                onLimitEnabledChange = onLimitEnabledChange,
                onToggleSound = onToggleSound,
                onToggleVibration = onToggleVibration,
                onToggleUnit = onToggleUnit,
                onToggleSimulation = onToggleSimulation,
                onSimulatedSpeedChange = onSimulatedSpeedChange,
                onResetTrip = onResetTrip,
            )
        } else {
            PortraitCockpitLayout(
                uiState = uiState,
                isCompactHeight = maxHeight < 700.dp,
                onRequestPermission = onRequestPermission,
                onOpenLocationSettings = onOpenLocationSettings,
                onSpeedLimitChange = onSpeedLimitChange,
                onSpeedLimitAdjust = onSpeedLimitAdjust,
                onLimitEnabledChange = onLimitEnabledChange,
                onToggleSound = onToggleSound,
                onToggleVibration = onToggleVibration,
                onToggleUnit = onToggleUnit,
                onToggleSimulation = onToggleSimulation,
                onSimulatedSpeedChange = onSimulatedSpeedChange,
                onResetTrip = onResetTrip,
            )
        }
    }
}

@Composable
private fun PortraitCockpitLayout(
    uiState: SpeedometerUiState,
    isCompactHeight: Boolean,
    onRequestPermission: () -> Unit,
    onOpenLocationSettings: () -> Unit,
    onSpeedLimitChange: (Int) -> Unit,
    onSpeedLimitAdjust: (Int) -> Unit,
    onLimitEnabledChange: (Boolean) -> Unit,
    onToggleSound: () -> Unit,
    onToggleVibration: () -> Unit,
    onToggleUnit: () -> Unit,
    onToggleSimulation: (Boolean) -> Unit,
    onSimulatedSpeedChange: (Float) -> Unit,
    onResetTrip: () -> Unit,
) {
    val isOverspeed = uiState.isOverspeeding

    Column(
        modifier = Modifier
            .fillMaxSize()
            .let { if (isCompactHeight || uiState.isSimulationMode) it.verticalScroll(rememberScrollState()) else it }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(if (isOverspeed) 10.dp else 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // 1. Top Status Bar (GPS pill + Sound, Vibration, Simulation icon buttons)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GpsStatusPill(
                uiState = uiState,
                compact = false,
                onClick = when {
                    !uiState.isSimulationMode && uiState.gpsStatus == GpsStatus.NO_PERMISSION -> onRequestPermission
                    !uiState.isSimulationMode && uiState.gpsStatus == GpsStatus.GPS_DISABLED -> onOpenLocationSettings
                    else -> null
                },
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CockpitIconButton(
                    icon = if (uiState.isSoundEnabled) {
                        Icons.AutoMirrored.Rounded.VolumeUp
                    } else {
                        Icons.AutoMirrored.Rounded.VolumeOff
                    },
                    contentDescription = if (uiState.isSoundEnabled) "Matikan suara peringatan" else "Aktifkan suara peringatan",
                    active = uiState.isSoundEnabled,
                    isOverspeed = isOverspeed,
                    onClick = onToggleSound,
                )
                CockpitIconButton(
                    icon = Icons.Rounded.Vibration,
                    contentDescription = if (uiState.isVibrationEnabled) "Matikan getar" else "Aktifkan getar",
                    active = uiState.isVibrationEnabled,
                    isOverspeed = isOverspeed,
                    onClick = onToggleVibration,
                )
                CockpitIconButton(
                    icon = Icons.Rounded.Science,
                    contentDescription = if (uiState.isSimulationMode) "Keluar dari mode simulasi" else "Aktifkan mode simulasi",
                    active = uiState.isSimulationMode,
                    isOverspeed = isOverspeed,
                    highlightSolidWhenActive = true,
                    onClick = { onToggleSimulation(!uiState.isSimulationMode) },
                )
            }
        }

        // 2. Overspeed Emergency Yellow Banner
        AnimatedVisibility(
            visible = isOverspeed,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            OverspeedBannerPortrait(uiState = uiState)
        }

        // Permission or GPS-off action notice (only when not in simulation mode)
        if (!uiState.isSimulationMode && (uiState.gpsStatus == GpsStatus.NO_PERMISSION || uiState.gpsStatus == GpsStatus.GPS_DISABLED)) {
            GpsActionNotice(
                isNoPermission = uiState.gpsStatus == GpsStatus.NO_PERMISSION,
                onAction = if (uiState.gpsStatus == GpsStatus.NO_PERMISSION) onRequestPermission else onOpenLocationSettings,
            )
        }

        // Optional Simulation Test Strip (toggled from top-right Science button)
        AnimatedVisibility(
            visible = uiState.isSimulationMode,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            SimulationControlStrip(
                uiState = uiState,
                compact = false,
                onSimulatedSpeedChange = onSimulatedSpeedChange,
            )
        }

        // 3. Hero Centerpiece: 240-Degree Radial Speedometer Gauge
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .let { if (!isCompactHeight && !uiState.isSimulationMode) it.weight(1f) else it.padding(vertical = 4.dp) },
            contentAlignment = Alignment.Center,
        ) {
            SpeedometerGauge(
                speedKmh = uiState.activeSpeedKmh,
                displaySpeed = uiState.displaySpeed,
                speedLimitKmh = uiState.speedLimitKmh,
                displaySpeedLimit = uiState.displaySpeedLimit,
                unit = uiState.speedUnit,
                isLimitEnabled = uiState.isLimitEnabled,
                isOverspeeding = isOverspeed,
                isApproachingLimit = uiState.isApproachingLimit,
                showInnerDashedRing = false,
                compact = isOverspeed || isCompactHeight,
                onUnitClick = onToggleUnit,
                modifier = Modifier.widthIn(max = if (isOverspeed) 316.dp else 336.dp),
            )
        }

        // 4. Bottom Controls Stack: Telemetry Strip + Speed Limit Panel
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(if (isOverspeed) 10.dp else 12.dp),
        ) {
            PortraitTelemetryCard(
                uiState = uiState,
                onResetTrip = onResetTrip,
            )

            SpeedLimitControlCard(
                uiState = uiState,
                compact = false,
                onLimitEnabledChange = onLimitEnabledChange,
                onSpeedLimitChange = onSpeedLimitChange,
                onSpeedLimitAdjust = onSpeedLimitAdjust,
            )
        }
    }
}

@Composable
private fun LandscapeCockpitLayout(
    uiState: SpeedometerUiState,
    onRequestPermission: () -> Unit,
    onOpenLocationSettings: () -> Unit,
    onSpeedLimitChange: (Int) -> Unit,
    onSpeedLimitAdjust: (Int) -> Unit,
    onLimitEnabledChange: (Boolean) -> Unit,
    onToggleSound: () -> Unit,
    onToggleVibration: () -> Unit,
    onToggleUnit: () -> Unit,
    onToggleSimulation: (Boolean) -> Unit,
    onSimulatedSpeedChange: (Float) -> Unit,
    onResetTrip: () -> Unit,
) {
    val isOverspeed = uiState.isOverspeeding

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Full-Width Yellow Overspeed Banner across top (matching SpeedometerOverspeedLandscape.html)
        AnimatedVisibility(
            visible = isOverspeed,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            OverspeedBannerLandscape(uiState = uiState)
        }

        // Asymmetric 2-Column Landscape Cockpit: Left 52% | Right 48%
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // LEFT COLUMN (~52%): GPS Status Pill + Full-Height Radial Gauge (+ optional compact simulation bar)
            Column(
                modifier = Modifier
                    .weight(0.52f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GpsStatusPill(
                        uiState = uiState,
                        compact = true,
                        onClick = when {
                            !uiState.isSimulationMode && uiState.gpsStatus == GpsStatus.NO_PERMISSION -> onRequestPermission
                            !uiState.isSimulationMode && uiState.gpsStatus == GpsStatus.GPS_DISABLED -> onOpenLocationSettings
                            else -> null
                        },
                    )
                    if (!uiState.isSimulationMode && (uiState.gpsStatus == GpsStatus.NO_PERMISSION || uiState.gpsStatus == GpsStatus.GPS_DISABLED)) {
                        Surface(
                            shape = CircleShape,
                            color = CockpitColors.Primary,
                            modifier = Modifier
                                .height(32.dp)
                                .clip(CircleShape)
                                .clickable(
                                    onClick = if (uiState.gpsStatus == GpsStatus.NO_PERMISSION) onRequestPermission else onOpenLocationSettings,
                                ),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp),
                            ) {
                                Text(
                                    text = if (uiState.gpsStatus == GpsStatus.NO_PERMISSION) "Izinkan GPS" else "Aktifkan GPS",
                                    fontFamily = InstrumentSansFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = CockpitColors.OnPrimary,
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    SpeedometerGauge(
                        speedKmh = uiState.activeSpeedKmh,
                        displaySpeed = uiState.displaySpeed,
                        speedLimitKmh = uiState.speedLimitKmh,
                        displaySpeedLimit = uiState.displaySpeedLimit,
                        unit = uiState.speedUnit,
                        isLimitEnabled = uiState.isLimitEnabled,
                        isOverspeeding = isOverspeed,
                        isApproachingLimit = uiState.isApproachingLimit,
                        showInnerDashedRing = true,
                        compact = true,
                        onUnitClick = onToggleUnit,
                        modifier = Modifier.fillMaxHeight(0.96f),
                    )
                }

                AnimatedVisibility(visible = uiState.isSimulationMode) {
                    SimulationControlStrip(
                        uiState = uiState,
                        compact = true,
                        onSimulatedSpeedChange = onSimulatedSpeedChange,
                    )
                }
            }

            // RIGHT COLUMN (~48%): Top-right 4 Icon Buttons + Compact Telemetry + Batas Kecepatan Card
            Column(
                modifier = Modifier
                    .weight(0.48f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Top-Right Icon Buttons (Sound, Vibration, Simulation, Reset)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CockpitIconButton(
                            icon = if (uiState.isSoundEnabled) {
                                Icons.AutoMirrored.Rounded.VolumeUp
                            } else {
                                Icons.AutoMirrored.Rounded.VolumeOff
                            },
                            contentDescription = "Suara peringatan",
                            active = uiState.isSoundEnabled,
                            isOverspeed = isOverspeed,
                            size = 44.dp,
                            onClick = onToggleSound,
                        )
                        CockpitIconButton(
                            icon = Icons.Rounded.Vibration,
                            contentDescription = "Getar peringatan",
                            active = uiState.isVibrationEnabled,
                            isOverspeed = isOverspeed,
                            size = 44.dp,
                            onClick = onToggleVibration,
                        )
                        CockpitIconButton(
                            icon = Icons.Rounded.Science,
                            contentDescription = "Mode simulasi",
                            active = uiState.isSimulationMode,
                            isOverspeed = isOverspeed,
                            highlightSolidWhenActive = true,
                            size = 44.dp,
                            onClick = { onToggleSimulation(!uiState.isSimulationMode) },
                        )
                        CockpitIconButton(
                            icon = Icons.Rounded.RestartAlt,
                            contentDescription = "Reset telemetri perjalanan",
                            active = false,
                            isOverspeed = isOverspeed,
                            size = 44.dp,
                            onClick = onResetTrip,
                        )
                    }
                }

                // Middle Compact 3-Column Telemetry Card
                LandscapeTelemetryCard(uiState = uiState)

                // Bottom Speed Limit Control Card
                SpeedLimitControlCard(
                    uiState = uiState,
                    compact = true,
                    onLimitEnabledChange = onLimitEnabledChange,
                    onSpeedLimitChange = onSpeedLimitChange,
                    onSpeedLimitAdjust = onSpeedLimitAdjust,
                )
            }
        }
    }
}

@Composable
private fun GpsStatusPill(
    uiState: SpeedometerUiState,
    compact: Boolean,
    onClick: (() -> Unit)?,
) {
    val isOverspeed = uiState.isOverspeeding
    val (label, icon, iconTint) = when {
        uiState.isSimulationMode -> Triple(
            "Mode Simulasi",
            Icons.Rounded.Science,
            if (isOverspeed) CockpitColors.AlertYellow else CockpitColors.Primary,
        )

        uiState.gpsStatus == GpsStatus.LOCKED -> {
            val acc = uiState.gpsAccuracyMeters?.let { " • ±${it.roundToInt()}m" } ?: ""
            Triple("GPS Aktif$acc", Icons.Rounded.SatelliteAlt, CockpitColors.SignalGreen)
        }

        uiState.gpsStatus == GpsStatus.SEARCHING -> Triple(
            "Mencari GPS...",
            Icons.Rounded.SatelliteAlt,
            CockpitColors.Secondary,
        )

        uiState.gpsStatus == GpsStatus.GPS_DISABLED -> Triple(
            "GPS Nonaktif",
            Icons.Rounded.GpsOff,
            CockpitColors.CrimsonVivid,
        )

        else -> Triple(
            "Izin GPS",
            Icons.Rounded.GpsOff,
            CockpitColors.OnSurfaceVariant,
        )
    }

    val surfaceColor = if (isOverspeed) {
        CockpitColors.ErrorContainer.copy(alpha = 0.80f)
    } else {
        CockpitColors.Surface
    }
    val borderColor = if (isOverspeed) {
        CockpitColors.OnCrimson.copy(alpha = 0.25f)
    } else {
        CockpitColors.Outline
    }

    Surface(
        shape = CircleShape,
        color = surfaceColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .height(if (compact) 34.dp else 48.dp)
            .clip(CircleShape)
            .let { if (onClick != null) it.clickable(onClick = onClick) else it },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 12.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                fontFamily = InstrumentSansFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                color = if (isOverspeed) CockpitColors.OnCrimson else CockpitColors.OnSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun CockpitIconButton(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    isOverspeed: Boolean,
    highlightSolidWhenActive: Boolean = false,
    size: Dp = 48.dp,
    onClick: () -> Unit,
) {
    val bgColor = when {
        highlightSolidWhenActive && active && isOverspeed -> CockpitColors.AlertYellow
        highlightSolidWhenActive && active -> CockpitColors.Primary
        isOverspeed -> CockpitColors.ErrorContainer.copy(alpha = 0.80f)
        else -> CockpitColors.Surface
    }
    val borderColor = when {
        highlightSolidWhenActive && active && isOverspeed -> CockpitColors.ErrorContainer
        highlightSolidWhenActive && active -> CockpitColors.Primary
        isOverspeed -> CockpitColors.OnCrimson.copy(alpha = 0.25f)
        else -> CockpitColors.Outline
    }
    val tintColor = when {
        highlightSolidWhenActive && active && isOverspeed -> CockpitColors.OnAlertYellow
        highlightSolidWhenActive && active -> CockpitColors.OnPrimary
        isOverspeed && active -> CockpitColors.AlertYellow
        isOverspeed -> CockpitColors.OnCrimson.copy(alpha = 0.72f)
        active -> CockpitColors.Primary
        else -> CockpitColors.OnSurfaceVariant
    }

    Surface(
        shape = CircleShape,
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tintColor,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun OverspeedBannerPortrait(uiState: SpeedometerUiState) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = CockpitColors.AlertYellow,
        border = BorderStroke(2.dp, CockpitColors.ErrorContainer),
        shadowElevation = 8.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Warning,
                contentDescription = "Peringatan melebihi batas kecepatan",
                tint = CockpitColors.OnAlertYellow,
                modifier = Modifier.size(28.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "MELEBIHI BATAS KECEPATAN!",
                    fontFamily = JostFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    letterSpacing = 0.5.sp,
                    color = CockpitColors.OnAlertYellow,
                )
                Text(
                    text = if (uiState.excessDisplaySpeed > 0) {
                        "Kurangi kecepatan (+${uiState.excessDisplaySpeed} ${uiState.speedUnit.label} di atas batas)"
                    } else {
                        "Kecepatan mencapai batas ${uiState.displaySpeedLimit} ${uiState.speedUnit.label}"
                    },
                    fontFamily = InstrumentSansFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = CockpitColors.OnAlertYellow,
                )
            }
        }
    }
}

@Composable
private fun OverspeedBannerLandscape(uiState: SpeedometerUiState) {
    val detail = if (uiState.excessDisplaySpeed > 0) {
        "+${uiState.excessDisplaySpeed} ${uiState.speedUnit.label} di atas batas"
    } else {
        "mencapai batas ${uiState.displaySpeedLimit} ${uiState.speedUnit.label}"
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = CockpitColors.AlertYellow,
        border = BorderStroke(2.dp, CockpitColors.ErrorContainer),
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Warning,
                contentDescription = "Peringatan melebihi batas kecepatan",
                tint = CockpitColors.OnAlertYellow,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "MELEBIHI BATAS KECEPATAN! — $detail",
                fontFamily = JostFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                letterSpacing = 0.4.sp,
                color = CockpitColors.OnAlertYellow,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun GpsActionNotice(
    isNoPermission: Boolean,
    onAction: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CockpitColors.Surface,
        border = BorderStroke(1.dp, CockpitColors.Primary.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isNoPermission) "Izin Lokasi GPS Diperlukan" else "GPS Belum Aktif",
                    fontFamily = InstrumentSansFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = CockpitColors.OnSurface,
                )
                Text(
                    text = if (isNoPermission) {
                        "Izinkan GPS untuk membaca kecepatan live."
                    } else {
                        "Nyalakan Lokasi di pengaturan perangkat."
                    },
                    fontFamily = InstrumentSansFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    color = CockpitColors.OnSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CockpitColors.Primary,
                    contentColor = CockpitColors.OnPrimary,
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Text(
                    text = if (isNoPermission) "Izinkan" else "Aktifkan",
                    fontFamily = InstrumentSansFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                )
            }
        }
    }
}

@Composable
private fun SimulationControlStrip(
    uiState: SpeedometerUiState,
    compact: Boolean,
    onSimulatedSpeedChange: (Float) -> Unit,
) {
    val isOverspeed = uiState.isOverspeeding
    val bgColor = if (isOverspeed) CockpitColors.ErrorContainer.copy(alpha = 0.85f) else CockpitColors.Surface
    val borderColor = if (isOverspeed) CockpitColors.AlertYellow.copy(alpha = 0.5f) else CockpitColors.Primary.copy(alpha = 0.45f)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = 12.dp,
                vertical = if (compact) 6.dp else 10.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "SIMULASI: ${uiState.displaySpeed} ${uiState.speedUnit.label}",
                    fontFamily = SplineSansMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = if (isOverspeed) CockpitColors.AlertYellow else CockpitColors.Primary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SimQuickChip(
                        label = "Aman",
                        isDanger = false,
                        onClick = { onSimulatedSpeedChange((uiState.speedLimitKmh - 16).coerceAtLeast(0).toFloat()) },
                    )
                    SimQuickChip(
                        label = "Overspeed",
                        isDanger = true,
                        onClick = { onSimulatedSpeedChange((uiState.speedLimitKmh + 15).coerceAtMost(180).toFloat()) },
                    )
                }
            }
            Slider(
                value = uiState.simulatedSpeedKmh,
                onValueChange = onSimulatedSpeedChange,
                valueRange = 0f..180f,
                colors = SliderDefaults.colors(
                    thumbColor = if (isOverspeed) CockpitColors.AlertYellow else CockpitColors.Primary,
                    activeTrackColor = if (isOverspeed) CockpitColors.AlertYellow else CockpitColors.Primary,
                    inactiveTrackColor = if (isOverspeed) Color.White.copy(alpha = 0.25f) else CockpitColors.SurfaceContainerHigh,
                ),
                modifier = Modifier.height(if (compact) 26.dp else 32.dp),
            )
        }
    }
}

@Composable
private fun SimQuickChip(
    label: String,
    isDanger: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (isDanger) CockpitColors.CrimsonVivid else CockpitColors.SurfaceContainer,
        border = BorderStroke(1.dp, if (isDanger) CockpitColors.CrimsonVivid else CockpitColors.OutlineVariant),
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            fontFamily = InstrumentSansFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun PortraitTelemetryCard(
    uiState: SpeedometerUiState,
    onResetTrip: () -> Unit,
) {
    val isOverspeed = uiState.isOverspeeding
    val bgColor = if (isOverspeed) CockpitColors.ErrorContainer.copy(alpha = 0.80f) else CockpitColors.Surface
    val borderColor = if (isOverspeed) CockpitColors.OnCrimson.copy(alpha = 0.20f) else CockpitColors.Outline
    val dividerColor = if (isOverspeed) CockpitColors.OnCrimson.copy(alpha = 0.20f) else CockpitColors.Outline
    val labelColor = if (isOverspeed) CockpitColors.OnErrorContainer else CockpitColors.OnSurfaceVariant
    val distanceText = String.format(Locale.US, "%.1f %s", uiState.displayTripDistance, uiState.speedUnit.distanceLabel)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TelemetryColumn(
                label = "MAKS",
                value = "${uiState.displayMaxSpeed} ${uiState.speedUnit.label}",
                labelColor = labelColor,
                valueColor = if (isOverspeed) CockpitColors.AlertYellow else CockpitColors.OnSurface,
                modifier = Modifier.weight(1f),
            )
            VerticalMetricDivider(color = dividerColor)
            TelemetryColumn(
                label = "RATA-RATA",
                value = "${uiState.displayAverageSpeed} ${uiState.speedUnit.label}",
                labelColor = labelColor,
                valueColor = if (isOverspeed) CockpitColors.OnCrimson else CockpitColors.OnSurface,
                modifier = Modifier.weight(1f),
            )
            VerticalMetricDivider(color = dividerColor)
            TelemetryColumn(
                label = "JARAK",
                value = distanceText,
                labelColor = labelColor,
                valueColor = if (isOverspeed) CockpitColors.OnCrimson else CockpitColors.Primary,
                modifier = Modifier.weight(1f),
            )

            // Circular Reset Button (48dp touch target)
            Surface(
                shape = CircleShape,
                color = if (isOverspeed) CockpitColors.Error.copy(alpha = 0.60f) else CockpitColors.SurfaceContainer,
                border = BorderStroke(
                    1.dp,
                    if (isOverspeed) CockpitColors.OnCrimson.copy(alpha = 0.25f) else CockpitColors.Outline,
                ),
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onResetTrip),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = "Reset telemetri perjalanan",
                        tint = if (isOverspeed) CockpitColors.OnCrimson else CockpitColors.OnSurfaceVariant,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun LandscapeTelemetryCard(uiState: SpeedometerUiState) {
    val isOverspeed = uiState.isOverspeeding
    val bgColor = if (isOverspeed) CockpitColors.ErrorContainer.copy(alpha = 0.80f) else CockpitColors.Surface
    val borderColor = if (isOverspeed) CockpitColors.OnCrimson.copy(alpha = 0.20f) else CockpitColors.Outline
    val dividerColor = if (isOverspeed) CockpitColors.OnCrimson.copy(alpha = 0.20f) else CockpitColors.Outline
    val labelColor = if (isOverspeed) CockpitColors.OnErrorContainer else CockpitColors.OnSurfaceVariant
    val distanceText = String.format(Locale.US, "%.1f %s", uiState.displayTripDistance, uiState.speedUnit.distanceLabel)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TelemetryColumn(
                label = "MAKS",
                value = "${uiState.displayMaxSpeed}",
                labelColor = labelColor,
                valueColor = if (isOverspeed) CockpitColors.AlertYellow else CockpitColors.OnSurface,
                modifier = Modifier.weight(1f),
            )
            VerticalMetricDivider(color = dividerColor)
            TelemetryColumn(
                label = "RATA",
                value = "${uiState.displayAverageSpeed}",
                labelColor = labelColor,
                valueColor = if (isOverspeed) CockpitColors.OnCrimson else CockpitColors.OnSurface,
                modifier = Modifier.weight(1f),
            )
            VerticalMetricDivider(color = dividerColor)
            TelemetryColumn(
                label = "JARAK",
                value = distanceText,
                labelColor = labelColor,
                valueColor = if (isOverspeed) CockpitColors.OnCrimson else CockpitColors.Primary,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun TelemetryColumn(
    label: String,
    value: String,
    labelColor: Color,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            fontFamily = InstrumentSansFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            letterSpacing = 0.5.sp,
            color = labelColor,
            maxLines = 1,
        )
        Text(
            text = value,
            style = TextStyle(
                fontFamily = SplineSansMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                fontFeatureSettings = "tnum",
                color = valueColor,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun VerticalMetricDivider(color: Color) {
    Box(
        modifier = Modifier
            .width(1.dp)
            .fillMaxHeight(0.8f)
            .background(color),
    )
}

@Composable
private fun SpeedLimitControlCard(
    uiState: SpeedometerUiState,
    compact: Boolean,
    onLimitEnabledChange: (Boolean) -> Unit,
    onSpeedLimitChange: (Int) -> Unit,
    onSpeedLimitAdjust: (Int) -> Unit,
) {
    val isOverspeed = uiState.isOverspeeding
    val bgColor = if (isOverspeed) CockpitColors.ErrorContainer.copy(alpha = 0.80f) else CockpitColors.Surface
    val borderColor = if (isOverspeed) CockpitColors.OnCrimson.copy(alpha = 0.20f) else CockpitColors.Outline
    val controlsAlpha = if (uiState.isLimitEnabled) 1f else 0.45f

    Surface(
        shape = RoundedCornerShape(if (compact) 18.dp else 24.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(if (compact) 12.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 12.dp),
        ) {
            // Header row: Speed icon + Title + Stitch green pill toggle switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Speed,
                        contentDescription = null,
                        tint = if (isOverspeed) CockpitColors.AlertYellow else CockpitColors.Primary,
                        modifier = Modifier.size(if (compact) 18.dp else 22.dp),
                    )
                    Text(
                        text = "Batas Kecepatan",
                        fontFamily = InstrumentSansFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (compact) 15.sp else 18.sp,
                        color = if (isOverspeed) CockpitColors.OnCrimson else CockpitColors.OnSurface,
                    )
                }

                CockpitToggleSwitch(
                    checked = uiState.isLimitEnabled,
                    compact = compact,
                    onCheckedChange = onLimitEnabledChange,
                )
            }

            // Stepper Row (-5 | 80 km/h | +5)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(controlsAlpha),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StepperButton(
                    label = "-5",
                    enabled = uiState.isLimitEnabled,
                    isOverspeed = isOverspeed,
                    compact = compact,
                    onClick = { onSpeedLimitAdjust(-5) },
                )

                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "${uiState.displaySpeedLimit}",
                        style = TextStyle(
                            fontFamily = JostFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (compact) 22.sp else 28.sp,
                            fontFeatureSettings = "tnum",
                            color = if (isOverspeed) CockpitColors.OnCrimson else CockpitColors.OnBackground,
                        ),
                    )
                    Text(
                        text = uiState.speedUnit.label,
                        fontFamily = InstrumentSansFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = if (isOverspeed) CockpitColors.OnErrorContainer else CockpitColors.OnSurfaceVariant,
                        modifier = Modifier.padding(bottom = 3.dp),
                    )
                }

                StepperButton(
                    label = "+5",
                    enabled = uiState.isLimitEnabled,
                    isOverspeed = isOverspeed,
                    compact = compact,
                    onClick = { onSpeedLimitAdjust(5) },
                )
            }

            // Horizontal Slider (10..180 km/h)
            Slider(
                value = uiState.speedLimitKmh.toFloat(),
                onValueChange = { onSpeedLimitChange(it.roundToInt()) },
                valueRange = 10f..180f,
                enabled = uiState.isLimitEnabled,
                colors = SliderDefaults.colors(
                    thumbColor = if (isOverspeed) CockpitColors.AlertYellow else CockpitColors.Primary,
                    activeTrackColor = if (isOverspeed) CockpitColors.AlertYellow else CockpitColors.Primary,
                    inactiveTrackColor = if (isOverspeed) Color.White.copy(alpha = 0.25f) else CockpitColors.SurfaceContainerHigh,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (compact) 26.dp else 34.dp)
                    .alpha(controlsAlpha),
            )

            // 5 Quick-Select Preset Chips (40, 60, 80, 100, 120)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(controlsAlpha),
                horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp),
            ) {
                SPEED_PRESETS_KMH.forEach { presetKmh ->
                    val selected = uiState.speedLimitKmh == presetKmh
                    val labelValue = SpeedCalculator.convertFromKmh(presetKmh.toFloat(), uiState.speedUnit).roundToInt()

                    val chipBg = when {
                        selected && isOverspeed -> CockpitColors.AlertYellow
                        selected -> CockpitColors.Primary
                        isOverspeed -> CockpitColors.Error.copy(alpha = 0.50f)
                        else -> CockpitColors.SurfaceContainer
                    }
                    val chipText = when {
                        selected && isOverspeed -> CockpitColors.OnAlertYellow
                        selected -> CockpitColors.OnPrimary
                        isOverspeed -> CockpitColors.OnErrorContainer
                        else -> CockpitColors.OnSurfaceVariant
                    }
                    val chipBorder = when {
                        selected -> null
                        isOverspeed -> BorderStroke(1.dp, CockpitColors.OnCrimson.copy(alpha = 0.20f))
                        else -> BorderStroke(1.dp, CockpitColors.Outline)
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = chipBg,
                        border = chipBorder,
                        modifier = Modifier
                            .weight(1f)
                            .height(if (compact) 40.dp else 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = uiState.isLimitEnabled) { onSpeedLimitChange(presetKmh) },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "$labelValue",
                                style = TextStyle(
                                    fontFamily = SplineSansMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    fontFeatureSettings = "tnum",
                                    color = chipText,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StepperButton(
    label: String,
    enabled: Boolean,
    isOverspeed: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isOverspeed) CockpitColors.Error.copy(alpha = 0.60f) else CockpitColors.SurfaceContainer,
        border = BorderStroke(
            1.dp,
            if (isOverspeed) CockpitColors.OnCrimson.copy(alpha = 0.25f) else CockpitColors.Outline,
        ),
        modifier = Modifier
            .height(if (compact) 42.dp else 48.dp)
            .widthIn(min = if (compact) 56.dp else 64.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp),
        ) {
            Text(
                text = label,
                style = TextStyle(
                    fontFamily = SplineSansMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    fontFeatureSettings = "tnum",
                    color = if (isOverspeed) CockpitColors.OnCrimson else CockpitColors.OnSurface,
                ),
            )
        }
    }
}

@Composable
private fun CockpitToggleSwitch(
    checked: Boolean,
    compact: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val trackWidth = if (compact) 48.dp else 56.dp
    val trackHeight = if (compact) 28.dp else 32.dp
    val thumbSize = if (compact) 22.dp else 24.dp
    val pad = (trackHeight - thumbSize) / 2

    val trackColor by animateColorAsState(
        targetValue = if (checked) CockpitColors.SignalGreen else CockpitColors.SurfaceContainerHigh,
        animationSpec = tween(120),
        label = "switchTrackColor",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) trackWidth - thumbSize - pad * 2 else 0.dp,
        animationSpec = tween(120),
        label = "switchThumbOffset",
    )

    Box(
        modifier = Modifier
            .width(trackWidth)
            .height(trackHeight)
            .clip(CircleShape)
            .background(trackColor)
            .then(
                if (!checked) Modifier.border(1.dp, CockpitColors.OutlineVariant, CircleShape) else Modifier
            )
            .clickable(role = Role.Switch) { onCheckedChange(!checked) }
            .padding(pad),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(thumbSize)
                .clip(CircleShape)
                .background(if (checked) CockpitColors.OnBackground else CockpitColors.OnSurfaceVariant),
        )
    }
}

private fun Context.hasLocationPermission(): Boolean {
    val fine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    val coarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    return fine || coarse
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
