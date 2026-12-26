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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.speedalert.alert.SpeedAlertController
import com.example.speedalert.data.GpsSpeedTracker
import com.example.speedalert.data.SharedPrefsSpeedRepository
import com.example.speedalert.domain.GpsStatus

private val LANDSCAPE_QUICK_PRESETS = listOf(30, 50, 80, 100)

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
        if (!granted) {
            viewModel.dismissPermissionOnboarding()
        }
    }

    val requestLocationPermission = {
        permissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION,
            )
        )
    }

    val openLocationSettings = {
        runCatching {
            context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
        }
        Unit
    }

    // Sync initial permission state without covering Screen 1 ("1 Izin Lokasi")
    LaunchedEffect(Unit) {
        val granted = context.hasLocationPermission()
        hasPermission = granted
        viewModel.onLocationPermissionChanged(
            granted = granted,
            isGpsProviderEnabled = gpsTracker.isGpsProviderEnabled(),
        )
    }

    // Keep screen awake while using the speedometer
    DisposableEffect(context) {
        val window = context.findActivity()?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Lifecycle observer for foreground GPS state and clean alarm pause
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

    // Collect live GPS updates when permission is granted and app is visible
    LaunchedEffect(hasPermission, isForeground) {
        if (hasPermission && isForeground) {
            gpsTracker.observeGpsUpdates().collect { event ->
                viewModel.onGpsEvent(event)
            }
        }
    }

    // Play/stop audible alarm & vibration (respects "Senyapkan alarm" snooze)
    LaunchedEffect(
        uiState.shouldPlayActiveAlarm,
        uiState.alarmSoundMode,
        uiState.isVibrationEnabled,
        isForeground,
    ) {
        alertController.updateAlertState(
            isOverspeeding = uiState.shouldPlayActiveAlarm && isForeground,
            soundMode = uiState.alarmSoundMode,
            vibrationEnabled = uiState.isVibrationEnabled,
        )
    }

    SpeedometerScreen(
        uiState = uiState,
        onAllowLocationClick = requestLocationPermission,
        onDismissOnboarding = viewModel::dismissPermissionOnboarding,
        onSelectTab = viewModel::selectTab,
        onSnoozeAlarm = viewModel::snoozeAlarm,
        onUnsnoozeAlarm = viewModel::unsnoozeAlarm,
        onSpeedLimitChange = viewModel::setSpeedLimitKmh,
        onSpeedLimitAdjust = viewModel::adjustSpeedLimitKmh,
        onCycleEarlyWarning = viewModel::cycleEarlyWarningKmh,
        onCycleAlarmSound = viewModel::cycleAlarmSoundMode,
        onToggleVibration = viewModel::toggleVibration,
        onToggleUnit = viewModel::toggleSpeedUnit,
        onToggleSimulation = { enabled ->
            viewModel.setSimulationMode(enabled)
            if (enabled && uiState.simulatedSpeedKmh == 0f) {
                viewModel.setSimulatedSpeedKmh((uiState.speedLimitKmh - 12).coerceAtLeast(15).toFloat())
            }
        },
        onSimulatedSpeedChange = viewModel::setSimulatedSpeedKmh,
        onResetTrip = viewModel::resetTrip,
        onGpsActionClick = {
            when {
                uiState.isSimulationMode -> {
                    viewModel.selectTab(RambuTab.ALARM)
                }
                uiState.gpsStatus == GpsStatus.NO_PERMISSION -> requestLocationPermission()
                uiState.gpsStatus == GpsStatus.GPS_DISABLED -> openLocationSettings()
                else -> Unit
            }
        },
    )
}

@Composable
fun SpeedometerScreen(
    uiState: SpeedometerUiState,
    onAllowLocationClick: () -> Unit,
    onDismissOnboarding: () -> Unit,
    onSelectTab: (RambuTab) -> Unit,
    onSnoozeAlarm: () -> Unit,
    onUnsnoozeAlarm: () -> Unit,
    onSpeedLimitChange: (Int) -> Unit,
    onSpeedLimitAdjust: (Int) -> Unit,
    onCycleEarlyWarning: () -> Unit,
    onCycleAlarmSound: () -> Unit,
    onToggleVibration: () -> Unit,
    onToggleUnit: () -> Unit,
    onToggleSimulation: (Boolean) -> Unit,
    onSimulatedSpeedChange: (Float) -> Unit,
    onResetTrip: () -> Unit,
    onGpsActionClick: () -> Unit,
) {
    val view = LocalView.current

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isLandscape = maxWidth > maxHeight

        // Match Status Bar icon contrast to the active Claude - Rambu screen background
        val useDarkStatusIcons = when {
            isLandscape -> uiState.hasReadableSpeed && uiState.isApproachingLimit
            uiState.showPermissionOnboarding -> false
            uiState.selectedTab == RambuTab.ALARM -> true
            uiState.selectedTab == RambuTab.PERJALANAN -> false
            else -> uiState.hasReadableSpeed && uiState.isApproachingLimit
        }
        val useDarkNavIcons = !isLandscape && !uiState.isOverspeeding

        if (!view.isInEditMode) {
            SideEffect {
                val activity = view.context.findActivity() ?: return@SideEffect
                val controller = WindowCompat.getInsetsController(activity.window, view)
                controller.isAppearanceLightStatusBars = useDarkStatusIcons
                controller.isAppearanceLightNavigationBars = useDarkNavIcons
            }
        }

        when {
            isLandscape -> {
                KecepatanLandscapeScreen(
                    uiState = uiState,
                    onSnoozeAlarm = onSnoozeAlarm,
                    onUnsnoozeAlarm = onUnsnoozeAlarm,
                    onToggleUnit = onToggleUnit,
                    onOpenAlarmTabInPortrait = {
                        val idx = LANDSCAPE_QUICK_PRESETS.indexOf(uiState.speedLimitKmh)
                        val nextPreset = LANDSCAPE_QUICK_PRESETS[(idx + 1) % LANDSCAPE_QUICK_PRESETS.size]
                        onSpeedLimitChange(nextPreset)
                    },
                    onGpsActionClick = onGpsActionClick,
                )
            }

            uiState.showPermissionOnboarding -> {
                IzinLokasiScreen(
                    displaySpeedLimit = uiState.displaySpeedLimit,
                    onAllowLocationClick = onAllowLocationClick,
                    onLaterClick = onDismissOnboarding,
                )
            }

            else -> {
                // If overspeeding occurs while on another tab, automatically surface the emergency alarm screen
                val effectiveTab = if (uiState.isOverspeeding && !uiState.isAlarmSnoozed) {
                    RambuTab.KECEPATAN
                } else {
                    uiState.selectedTab
                }

                when (effectiveTab) {
                    RambuTab.KECEPATAN -> {
                        KecepatanPortraitScreen(
                            uiState = uiState,
                            onSelectTab = onSelectTab,
                            onSnoozeAlarm = onSnoozeAlarm,
                            onUnsnoozeAlarm = onUnsnoozeAlarm,
                            onToggleUnit = onToggleUnit,
                            onGpsActionClick = onGpsActionClick,
                        )
                    }

                    RambuTab.ALARM -> {
                        AturAlarmScreen(
                            uiState = uiState,
                            onSelectTab = onSelectTab,
                            onSpeedLimitChange = onSpeedLimitChange,
                            onSpeedLimitAdjust = onSpeedLimitAdjust,
                            onCycleEarlyWarning = onCycleEarlyWarning,
                            onCycleAlarmSound = onCycleAlarmSound,
                            onToggleVibration = onToggleVibration,
                            onToggleSimulation = onToggleSimulation,
                            onSimulatedSpeedChange = onSimulatedSpeedChange,
                        )
                    }

                    RambuTab.PERJALANAN -> {
                        PerjalananScreen(
                            uiState = uiState,
                            onSelectTab = onSelectTab,
                            onResetTrip = onResetTrip,
                        )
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
