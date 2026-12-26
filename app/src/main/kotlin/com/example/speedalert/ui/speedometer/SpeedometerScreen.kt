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
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.GpsNotFixed
import androidx.compose.material.icons.rounded.GpsOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.example.speedalert.domain.SpeedUnit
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

    // Request permission automatically once on launch if not yet granted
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

    // Keep screen awake while driving on the speedometer screen
    DisposableEffect(context) {
        val window = context.findActivity()?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Track foreground lifecycle for GPS status refresh and clean audio pause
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

    // Observe GPS updates while permission is granted and app is in foreground
    LaunchedEffect(hasPermission, isForeground) {
        if (hasPermission && isForeground) {
            gpsTracker.observeGpsUpdates().collect { event ->
                viewModel.onGpsEvent(event)
            }
        }
    }

    // Trigger/stop audible alarm & vibration whenever overspeed state changes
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
        onToggleSimulation = viewModel::setSimulationMode,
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
    val infiniteTransition = rememberInfiniteTransition(label = "overspeedFlash")
    val flashPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 280, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "redFlashPhase",
    )

    val backgroundBrush = if (uiState.isOverspeeding) {
        val topFlash = lerp(Color(0xFF7F0000), Color(0xFFFF1744), flashPhase)
        val bottomFlash = lerp(Color(0xFFB71C1C), Color(0xFFD50000), flashPhase)
        Brush.verticalGradient(colors = listOf(topFlash, bottomFlash))
    } else {
        Brush.verticalGradient(
            colors = listOf(Color(0xFF090D16), Color(0xFF101827), Color(0xFF0A0F1A))
        )
    }

    val cardColor = if (uiState.isOverspeeding) {
        Color(0xFF3A040A).copy(alpha = 0.72f)
    } else {
        Color(0xFF151E30)
    }
    val cardBorderColor = if (uiState.isOverspeeding) {
        Color(0xFFFFCDD2).copy(alpha = 0.45f)
    } else {
        Color(0xFF25324B)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundBrush)
            .safeDrawingPadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Top bar: GPS status pill + sound & vibration toggles
            TopStatusRow(
                uiState = uiState,
                onToggleSound = onToggleSound,
                onToggleVibration = onToggleVibration,
            )

            // Prominent flashing overspeed alert banner
            AnimatedVisibility(
                visible = uiState.isOverspeeding,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFFFEB3B),
                    shadowElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = "Peringatan Kecepatan",
                            tint = Color(0xFF7F0000),
                            modifier = Modifier.size(26.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "MELEBIHI BATAS KECEPATAN!",
                                color = Color(0xFF7F0000),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.6.sp,
                            )
                            Text(
                                text = if (uiState.excessDisplaySpeed > 0) {
                                    "Kurangi kecepatan (+${uiState.excessDisplaySpeed} ${uiState.speedUnit.label} di atas batas)"
                                } else {
                                    "Kecepatan mencapai batas ${uiState.displaySpeedLimit} ${uiState.speedUnit.label}"
                                },
                                color = Color(0xFF4A0000),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }

            // Permission or GPS disabled banner
            if (!uiState.isSimulationMode && uiState.gpsStatus == GpsStatus.NO_PERMISSION) {
                ActionNoticeCard(
                    title = "Izin Lokasi GPS Diperlukan",
                    subtitle = "Aktifkan izin lokasi agar speedometer dapat membaca kecepatan kendaraan secara live.",
                    buttonText = "Izinkan Akses GPS",
                    onClick = onRequestPermission,
                )
            } else if (!uiState.isSimulationMode && uiState.gpsStatus == GpsStatus.GPS_DISABLED) {
                ActionNoticeCard(
                    title = "GPS Belum Aktif",
                    subtitle = "Nyalakan layanan Lokasi / GPS di pengaturan HP untuk mulai mengukur kecepatan.",
                    buttonText = "Buka Pengaturan GPS",
                    onClick = onOpenLocationSettings,
                )
            }

            // Main radial speedometer gauge
            SpeedometerGauge(
                speedKmh = uiState.activeSpeedKmh,
                displaySpeed = uiState.displaySpeed,
                speedLimitKmh = uiState.speedLimitKmh,
                displaySpeedLimit = uiState.displaySpeedLimit,
                unit = uiState.speedUnit,
                isLimitEnabled = uiState.isLimitEnabled,
                isOverspeeding = uiState.isOverspeeding,
                isApproachingLimit = uiState.isApproachingLimit,
                onUnitClick = onToggleUnit,
            )

            // Trip telemetry metrics row
            TripMetricsCard(
                uiState = uiState,
                cardColor = cardColor,
                borderColor = cardBorderColor,
                onResetTrip = onResetTrip,
            )

            // Speed limit configuration card
            SpeedLimitControlCard(
                uiState = uiState,
                cardColor = cardColor,
                borderColor = cardBorderColor,
                onLimitEnabledChange = onLimitEnabledChange,
                onSpeedLimitChange = onSpeedLimitChange,
                onSpeedLimitAdjust = onSpeedLimitAdjust,
            )

            // Simulation mode card for indoor / quick testing
            SimulationControlCard(
                uiState = uiState,
                cardColor = cardColor,
                borderColor = cardBorderColor,
                onToggleSimulation = onToggleSimulation,
                onSimulatedSpeedChange = onSimulatedSpeedChange,
            )

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun TopStatusRow(
    uiState: SpeedometerUiState,
    onToggleSound: () -> Unit,
    onToggleVibration: () -> Unit,
) {
    val (statusText, statusColor, statusIcon) = when {
        uiState.isSimulationMode -> Triple(
            "Mode Simulasi Aktif",
            Color(0xFFC084FC),
            Icons.Rounded.Science,
        )

        uiState.gpsStatus == GpsStatus.LOCKED -> {
            val accText = uiState.gpsAccuracyMeters?.let { " • ±${it.roundToInt()}m" } ?: ""
            Triple("GPS Aktif$accText", Color(0xFF34D399), Icons.Rounded.GpsFixed)
        }

        uiState.gpsStatus == GpsStatus.SEARCHING -> Triple(
            "Mencari Sinyal GPS...",
            Color(0xFFFBBF24),
            Icons.Rounded.GpsNotFixed,
        )

        uiState.gpsStatus == GpsStatus.GPS_DISABLED -> Triple(
            "GPS Nonaktif",
            Color(0xFFF87171),
            Icons.Rounded.GpsOff,
        )

        else -> Triple(
            "Menunggu Izin GPS",
            Color(0xFF94A3B8),
            Icons.Rounded.GpsOff,
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = if (uiState.isOverspeeding) Color.Black.copy(alpha = 0.35f) else Color(0xFF151E30),
            border = BorderStroke(
                1.dp,
                if (uiState.isOverspeeding) Color.White.copy(alpha = 0.35f) else statusColor.copy(alpha = 0.4f),
            ),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Icon(
                    imageVector = statusIcon,
                    contentDescription = null,
                    tint = if (uiState.isOverspeeding) Color.White else statusColor,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = statusText,
                    color = if (uiState.isOverspeeding) Color.White else Color(0xFFE2E8F0),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalIconButton(
                onClick = onToggleSound,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = if (uiState.isSoundEnabled) {
                        if (uiState.isOverspeeding) Color.White.copy(alpha = 0.25f) else Color(0xFF1E3A5F)
                    } else {
                        Color(0xFF1E293B)
                    },
                    contentColor = if (uiState.isSoundEnabled) Color.White else Color(0xFF64748B),
                ),
            ) {
                Icon(
                    imageVector = if (uiState.isSoundEnabled) {
                        Icons.AutoMirrored.Rounded.VolumeUp
                    } else {
                        Icons.AutoMirrored.Rounded.VolumeOff
                    },
                    contentDescription = if (uiState.isSoundEnabled) "Matikan suara alarm" else "Nyalakan suara alarm",
                )
            }

            FilledTonalIconButton(
                onClick = onToggleVibration,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = if (uiState.isVibrationEnabled) {
                        if (uiState.isOverspeeding) Color.White.copy(alpha = 0.25f) else Color(0xFF1E3A5F)
                    } else {
                        Color(0xFF1E293B)
                    },
                    contentColor = if (uiState.isVibrationEnabled) Color.White else Color(0xFF64748B),
                ),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Vibration,
                    contentDescription = if (uiState.isVibrationEnabled) "Matikan getar" else "Nyalakan getar",
                )
            }
        }
    }
}

@Composable
private fun ActionNoticeCard(
    title: String,
    subtitle: String,
    buttonText: String,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF1E293B),
        border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = subtitle,
                color = Color(0xFFCBD5E1),
                fontSize = 13.sp,
                lineHeight = 18.sp,
            )
            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF0EA5E9),
                    contentColor = Color.White,
                ),
                shape = RoundedCornerShape(12.dp),
            ) {
                Text(text = buttonText, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun TripMetricsCard(
    uiState: SpeedometerUiState,
    cardColor: Color,
    borderColor: Color,
    onResetTrip: () -> Unit,
) {
    val formattedDistance = String.format(Locale.US, "%.2f", uiState.displayTripDistance)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cardColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            MetricItem(
                label = "MAKS",
                value = "${uiState.displayMaxSpeed}",
                unit = uiState.speedUnit.label,
                modifier = Modifier.weight(1f),
            )
            MetricItem(
                label = "RATA-RATA",
                value = "${uiState.displayAverageSpeed}",
                unit = uiState.speedUnit.label,
                modifier = Modifier.weight(1f),
            )
            MetricItem(
                label = "JARAK",
                value = formattedDistance,
                unit = uiState.speedUnit.distanceLabel,
                modifier = Modifier.weight(1f),
            )
            MetricItem(
                label = "ALARM",
                value = "${uiState.overspeedCount}x",
                unit = "lewat",
                modifier = Modifier.weight(0.85f),
            )
            FilledTonalIconButton(
                onClick = onResetTrip,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = Color.White.copy(alpha = 0.08f),
                    contentColor = Color(0xFFCBD5E1),
                ),
                modifier = Modifier.size(38.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Reset statistik perjalanan",
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun MetricItem(
    label: String,
    value: String,
    unit: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            color = Color(0xFF94A3B8),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            color = Color.White,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = unit,
            color = Color(0xFF94A3B8),
            fontSize = 11.sp,
        )
    }
}

@Composable
private fun SpeedLimitControlCard(
    uiState: SpeedometerUiState,
    cardColor: Color,
    borderColor: Color,
    onLimitEnabledChange: (Boolean) -> Unit,
    onSpeedLimitChange: (Int) -> Unit,
    onSpeedLimitAdjust: (Int) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cardColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Batas Kecepatan",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (uiState.isLimitEnabled) {
                            "Bunyi & layar merah saat ≥ ${uiState.displaySpeedLimit} ${uiState.speedUnit.label}"
                        } else {
                            "Peringatan batas kecepatan sedang dimatikan"
                        },
                        color = Color(0xFFCBD5E1),
                        fontSize = 12.sp,
                    )
                }
                Switch(
                    checked = uiState.isLimitEnabled,
                    onCheckedChange = onLimitEnabledChange,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = Color(0xFFEF4444),
                        uncheckedThumbColor = Color(0xFF94A3B8),
                        uncheckedTrackColor = Color(0xFF0F172A),
                    ),
                )
            }

            // Stepper + readout
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilledTonalIconButton(
                    onClick = { onSpeedLimitAdjust(-5) },
                    enabled = uiState.isLimitEnabled,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = Color.White.copy(alpha = 0.1f),
                        contentColor = Color.White,
                    ),
                ) {
                    Icon(Icons.Rounded.Remove, contentDescription = "Kurangi batas 5 km/h")
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${uiState.displaySpeedLimit} ${uiState.speedUnit.label}",
                        color = if (uiState.isLimitEnabled) Color.White else Color(0xFF64748B),
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Black,
                    )
                }

                FilledTonalIconButton(
                    onClick = { onSpeedLimitAdjust(5) },
                    enabled = uiState.isLimitEnabled,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = Color.White.copy(alpha = 0.1f),
                        contentColor = Color.White,
                    ),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Tambah batas 5 km/h")
                }
            }

            Slider(
                value = uiState.speedLimitKmh.toFloat(),
                onValueChange = { onSpeedLimitChange(it.roundToInt()) },
                valueRange = 10f..180f,
                enabled = uiState.isLimitEnabled,
                colors = SliderDefaults.colors(
                    thumbColor = Color(0xFFEF4444),
                    activeTrackColor = Color(0xFFEF4444),
                    inactiveTrackColor = Color(0xFF334155),
                ),
            )

            // Quick road-limit presets
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SPEED_PRESETS_KMH.forEach { presetKmh ->
                    val selected = uiState.speedLimitKmh == presetKmh
                    val labelValue = SpeedCalculator.convertFromKmh(presetKmh.toFloat(), uiState.speedUnit).roundToInt()
                    OutlinedButton(
                        onClick = { onSpeedLimitChange(presetKmh) },
                        enabled = uiState.isLimitEnabled,
                        contentPadding = PaddingValues(horizontal = 0.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (selected) Color(0xFFEF4444) else Color(0xFF334155),
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (selected) Color(0xFFEF4444).copy(alpha = 0.25f) else Color.Transparent,
                            contentColor = if (selected) Color.White else Color(0xFFCBD5E1),
                        ),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = "$labelValue",
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SimulationControlCard(
    uiState: SpeedometerUiState,
    cardColor: Color,
    borderColor: Color,
    onToggleSimulation: (Boolean) -> Unit,
    onSimulatedSpeedChange: (Float) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cardColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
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
                        imageVector = Icons.Rounded.Science,
                        contentDescription = null,
                        tint = Color(0xFFC084FC),
                        modifier = Modifier.size(20.dp),
                    )
                    Column {
                        Text(
                            text = "Mode Simulasi (Tes Alarm)",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Uji alarm & layar merah tanpa perlu berkendara",
                            color = Color(0xFF94A3B8),
                            fontSize = 12.sp,
                        )
                    }
                }
                Switch(
                    checked = uiState.isSimulationMode,
                    onCheckedChange = onToggleSimulation,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = Color(0xFF9333EA),
                        uncheckedThumbColor = Color(0xFF94A3B8),
                        uncheckedTrackColor = Color(0xFF0F172A),
                    ),
                )
            }

            AnimatedVisibility(visible = uiState.isSimulationMode) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Slider(
                        value = uiState.simulatedSpeedKmh,
                        onValueChange = onSimulatedSpeedChange,
                        valueRange = 0f..180f,
                        colors = SliderDefaults.colors(
                            thumbColor = Color(0xFFC084FC),
                            activeTrackColor = Color(0xFFA855F7),
                            inactiveTrackColor = Color(0xFF334155),
                        ),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = { onSimulatedSpeedChange((uiState.speedLimitKmh - 15).coerceAtLeast(0).toFloat()) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Aman", fontSize = 13.sp, color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { onSimulatedSpeedChange((uiState.speedLimitKmh + 15).coerceAtMost(180).toFloat()) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Tes Melebihi Batas", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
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
