package com.example.speedalert.ui.speedometer

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.os.SystemClock
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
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
import com.example.speedalert.domain.AlarmSoundMode
import com.example.speedalert.domain.GpsStatus
import com.example.speedalert.domain.SpeedUnit
import com.example.speedalert.domain.UiDesignStyle
import com.example.speedalert.ui.alarm.LocalAlarmStartMs
import com.example.speedalert.ui.marka.MarkaAlarmLandscapeScreen
import com.example.speedalert.ui.marka.MarkaAlarmScreen
import com.example.speedalert.ui.marka.MarkaPermissionScreen
import com.example.speedalert.ui.marka.MarkaSpeedLandscapeScreen
import com.example.speedalert.ui.marka.MarkaSpeedPortraitScreen
import com.example.speedalert.ui.marka.MarkaTripLandscapeScreen
import com.example.speedalert.ui.marka.MarkaTripScreen
import com.example.speedalert.ui.marka.WIDE_LANDSCAPE_MIN_WIDTH
import com.example.speedalert.ui.velox.VeloxHistoryLandscapeScreen
import com.example.speedalert.ui.velox.VeloxHistoryPortraitScreen
import com.example.speedalert.ui.velox.VeloxHudScreen
import com.example.speedalert.ui.velox.VeloxSettingsLandscapeScreen
import com.example.speedalert.ui.velox.VeloxSettingsPortraitScreen
import com.example.speedalert.ui.velox.VeloxSpeedoLandscapeScreen
import com.example.speedalert.ui.velox.VeloxSpeedoPortraitScreen
import com.example.speedalert.ui.velox.launchGoogleMapsAdjacentOrFallback
import kotlinx.coroutines.delay

private const val SMALL_WINDOW_MAX_FONT_SCALE = 1.1f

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
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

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

    // Initial permission check; auto-request on first launch in Velox Dark mode
    LaunchedEffect(Unit) {
        val granted = context.hasLocationPermission()
        hasPermission = granted
        viewModel.onLocationPermissionChanged(
            granted = granted,
            isGpsProviderEnabled = gpsTracker.isGpsProviderEnabled(),
        )
        if (!granted && uiState.uiDesignStyle == UiDesignStyle.VELOX_DARK) {
            requestLocationPermission()
        }
    }

    // 1-second ticker for live alarm timer, 30s snooze expiry, map simulation movement, and clock display
    LaunchedEffect(isForeground) {
        while (isForeground) {
            nowMs = System.currentTimeMillis()
            viewModel.checkSnoozeExpiry(nowMs)
            viewModel.checkGpsTimeout(nowMs)
            viewModel.advanceSimulationTick(nowMs)
            delay(1_000L)
        }
    }

    // Keep screen awake while driving
    DisposableEffect(context) {
        val window = context.findActivity()?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Lifecycle observer for GPS refresh and clean audio pause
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

    // Collect live GPS & GNSS updates
    LaunchedEffect(hasPermission, isForeground) {
        if (hasPermission && isForeground) {
            gpsTracker.observeGpsUpdates().collect { event ->
                viewModel.onGpsEvent(event)
            }
        }
    }

    // One start time keeps the sound, the vibration and the screen flash together
    val alarmStartMs = remember(
        uiState.shouldPlayActiveAlarm,
        uiState.alarmPattern,
        uiState.alarmPauseSec,
        isForeground,
    ) {
        SystemClock.elapsedRealtime()
    }

    // Play/stop audible siren, Indonesian TTS, & vibration
    LaunchedEffect(
        alarmStartMs,
        uiState.shouldPlayActiveAlarm,
        uiState.alarmSoundMode,
        uiState.isVibrationEnabled,
        uiState.isTtsEnabled,
        isForeground,
    ) {
        alertController.updateAlertState(
            isOverspeeding = uiState.shouldPlayActiveAlarm && isForeground,
            soundMode = uiState.alarmSoundMode,
            vibrationEnabled = uiState.isVibrationEnabled,
            ttsEnabled = uiState.isTtsEnabled,
            pattern = uiState.alarmPattern,
            pauseSec = uiState.alarmPauseSec,
            startedAtMs = alarmStartMs,
        )
    }

    val handleExportGpx = {
        runCatching {
            val gpxXml = viewModel.buildGpxExportXml()
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/gpx+xml"
                putExtra(Intent.EXTRA_SUBJECT, "VELOX GPS — Log Perjalanan.gpx")
                putExtra(Intent.EXTRA_TEXT, gpxXml)
            }
            context.startActivity(Intent.createChooser(sendIntent, "Bagikan / Ekspor Data GPX"))
        }
        Unit
    }

    val handleTestAlarm = {
        // The simulated overspeed below starts the real alarm. A preview at the same time would
        // mix two rhythms, so it plays only when the real alarm is silent.
        if (uiState.alarmSoundMode == AlarmSoundMode.OFF || uiState.isAlarmSnoozed) {
            alertController.playTestAlarmPreview(
                soundMode = uiState.alarmSoundMode,
                vibrationEnabled = uiState.isVibrationEnabled,
                ttsEnabled = uiState.isTtsEnabled,
                pattern = uiState.alarmPattern,
            )
        }
        viewModel.setLimitEnabled(true)
        viewModel.setSimulationMode(true)
        viewModel.setSimulatedSpeedKmh((uiState.speedLimitKmh + 14).coerceAtMost(180).toFloat())
        viewModel.selectTab(AppTab.KECEPATAN)
    }

    CompositionLocalProvider(LocalAlarmStartMs provides alarmStartMs) {
        SpeedometerScreen(
            uiState = uiState,
            nowMs = nowMs,
            onAllowLocationClick = requestLocationPermission,
            onDismissOnboarding = viewModel::dismissPermissionOnboarding,
            onSelectTab = viewModel::selectTab,
            onToggleLandscapeMenu = viewModel::toggleLandscapeMenuCollapsed,
            onSelectRightMode = viewModel::setLandscapeRightMode,
            onToggleMapDarkTheme = viewModel::toggleMapDarkTheme,
            onLaunchGoogleMaps = {
                launchGoogleMapsAdjacentOrFallback(
                    context = context,
                    latitude = uiState.lastLatitude,
                    longitude = uiState.lastLongitude,
                )
            },
            onSnoozeAlarm = {
                val duration = if (uiState.uiDesignStyle == UiDesignStyle.VELOX_DARK) 30_000L else 3_600_000L
                viewModel.snoozeAlarm(duration)
            },
            onUnsnoozeAlarm = viewModel::unsnoozeAlarm,
            onRaiseLimitNextTier = viewModel::raiseSpeedLimitToNextTier,
            onLimitEnabledChange = viewModel::setLimitEnabled,
            onSpeedLimitChange = viewModel::setSpeedLimitKmh,
            onSpeedLimitAdjust = viewModel::adjustSpeedLimitKmh,
            onSelectUnit = viewModel::setSpeedUnit,
            onToggleUnit = viewModel::toggleSpeedUnit,
            onCycleEarlyWarning = viewModel::cycleEarlyWarningKmh,
            onCycleBuffer = viewModel::cycleSpeedBufferKmh,
            onCycleValidationDelay = viewModel::cycleGpsValidationDelaySec,
            onCycleAlarmSound = viewModel::cycleAlarmSoundMode,
            onCycleAlarmPattern = viewModel::cycleAlarmPattern,
            onAlarmPauseChange = viewModel::setAlarmPauseSec,
            onToggleSound = viewModel::toggleSound,
            onToggleVibration = viewModel::toggleVibration,
            onToggleTts = viewModel::toggleTts,
            onToggleTripPause = viewModel::toggleTripPause,
            onToggleHudMirror = viewModel::toggleHudMirror,
            onToggleSimulation = { enabled ->
                viewModel.setSimulationMode(enabled)
                if (enabled && uiState.simulatedSpeedKmh == 0f) {
                    viewModel.setSimulatedSpeedKmh((uiState.speedLimitKmh - 16).coerceAtLeast(20).toFloat())
                }
            },
            onSimulatedSpeedChange = viewModel::setSimulatedSpeedKmh,
            onResetTrip = viewModel::resetTrip,
            onExportGpx = handleExportGpx,
            onTestAlarm = handleTestAlarm,
            onSwitchUiStyle = viewModel::toggleUiDesignStyle,
            onGpsActionClick = {
                when {
                    uiState.isSimulationMode -> viewModel.selectTab(AppTab.ALARM)
                    uiState.gpsStatus == GpsStatus.NO_PERMISSION -> requestLocationPermission()
                    uiState.gpsStatus == GpsStatus.GPS_DISABLED -> openLocationSettings()
                    else -> Unit
                }
            },
        )
    }
}

@Composable
fun SpeedometerScreen(
    uiState: SpeedometerUiState,
    nowMs: Long,
    onAllowLocationClick: () -> Unit,
    onDismissOnboarding: () -> Unit,
    onSelectTab: (AppTab) -> Unit,
    onToggleLandscapeMenu: () -> Unit,
    onSelectRightMode: (LandscapeRightMode) -> Unit,
    onToggleMapDarkTheme: () -> Unit,
    onLaunchGoogleMaps: () -> Unit,
    onSnoozeAlarm: () -> Unit,
    onUnsnoozeAlarm: () -> Unit,
    onRaiseLimitNextTier: () -> Unit,
    onLimitEnabledChange: (Boolean) -> Unit,
    onSpeedLimitChange: (Int) -> Unit,
    onSpeedLimitAdjust: (Int) -> Unit,
    onSelectUnit: (SpeedUnit) -> Unit,
    onToggleUnit: () -> Unit,
    onCycleEarlyWarning: () -> Unit,
    onCycleBuffer: () -> Unit,
    onCycleValidationDelay: () -> Unit,
    onCycleAlarmSound: () -> Unit,
    onCycleAlarmPattern: () -> Unit,
    onAlarmPauseChange: (Int) -> Unit,
    onToggleSound: () -> Unit,
    onToggleVibration: () -> Unit,
    onToggleTts: () -> Unit,
    onToggleTripPause: () -> Unit,
    onToggleHudMirror: () -> Unit,
    onToggleSimulation: (Boolean) -> Unit,
    onSimulatedSpeedChange: (Float) -> Unit,
    onResetTrip: () -> Unit,
    onExportGpx: () -> Unit,
    onTestAlarm: () -> Unit,
    onSwitchUiStyle: () -> Unit,
    onGpsActionClick: () -> Unit,
) {
    val view = LocalView.current

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isLandscape = maxWidth > maxHeight
        val isWideLandscape = isLandscape && maxWidth >= WIDE_LANDSCAPE_MIN_WIDTH
        val isVelox = uiState.uiDesignStyle == UiDesignStyle.VELOX_DARK

        // Marka tab on screen, or null while the permission onboarding is visible.
        // An active alarm always brings the driver back to the speed screen.
        val activeTab = when {
            uiState.showPermissionOnboarding -> null
            uiState.isOverspeeding && !uiState.isAlarmSnoozed -> AppTab.KECEPATAN
            uiState.selectedTab == AppTab.HUD -> AppTab.KECEPATAN
            else -> uiState.selectedTab
        }

        // System bar icon contrast
        val useDarkStatusIcons = if (isVelox) {
            false
        } else {
            when (activeTab) {
                null -> false
                AppTab.ALARM -> true
                AppTab.PERJALANAN -> false
                else -> uiState.hasReadableSpeed && uiState.isApproachingLimit
            }
        }
        val useDarkNavIcons = !isVelox && when {
            activeTab == null -> true
            !isLandscape -> !uiState.isOverspeeding
            activeTab == AppTab.KECEPATAN -> isWideLandscape &&
                uiState.landscapeRightMode != LandscapeRightMode.CONTROLS_PANEL
            else -> true
        }

        if (!view.isInEditMode) {
            SideEffect {
                val activity = view.context.findActivity() ?: return@SideEffect
                val controller = WindowCompat.getInsetsController(activity.window, view)
                controller.isAppearanceLightStatusBars = useDarkStatusIcons
                controller.isAppearanceLightNavigationBars = useDarkNavIcons
            }
        }

        // The screens set only font sizes. Without this, small labels inherit the 24 sp line height
        // of the Material body style and no longer fit in their cards.
        // Small windows have fixed-height cards, so very large system fonts are limited there.
        val systemDensity = LocalDensity.current
        val isSmallWindow = minOf(maxWidth, maxHeight) < 400.dp
        val screenDensity = if (isSmallWindow && systemDensity.fontScale > SMALL_WINDOW_MAX_FONT_SCALE) {
            Density(systemDensity.density, SMALL_WINDOW_MAX_FONT_SCALE)
        } else {
            systemDensity
        }
        CompositionLocalProvider(
            LocalTextStyle provides TextStyle.Default,
            LocalDensity provides screenDensity,
        ) {
            if (isVelox) {
                // Page 1: VELOX GPS Tactical Dark UI (8 Portrait & Landscape Screens + HUD)
                val effectiveTab = if (uiState.isOverspeeding && !uiState.isAlarmSnoozed && uiState.selectedTab != AppTab.HUD) {
                    AppTab.KECEPATAN
                } else {
                    uiState.selectedTab
                }

                when (effectiveTab) {
                    AppTab.KECEPATAN -> {
                        if (isLandscape) {
                            VeloxSpeedoLandscapeScreen(
                                uiState = uiState,
                                nowMs = nowMs,
                                onSelectTab = onSelectTab,
                                onToggleLandscapeMenu = onToggleLandscapeMenu,
                                onSelectRightMode = onSelectRightMode,
                                onToggleMapDarkTheme = onToggleMapDarkTheme,
                                onLaunchGoogleMaps = onLaunchGoogleMaps,
                                onLimitEnabledChange = onLimitEnabledChange,
                                onSpeedLimitChange = onSpeedLimitChange,
                                onSpeedLimitAdjust = onSpeedLimitAdjust,
                                onSnooze30s = onSnoozeAlarm,
                                onUnsnooze = onUnsnoozeAlarm,
                                onRaiseLimitNextTier = onRaiseLimitNextTier,
                                onToggleTripPause = onToggleTripPause,
                                onToggleUnit = onToggleUnit,
                                onGpsActionClick = onGpsActionClick,
                            )
                        } else {
                            VeloxSpeedoPortraitScreen(
                                uiState = uiState,
                                nowMs = nowMs,
                                onSelectTab = onSelectTab,
                                onLimitEnabledChange = onLimitEnabledChange,
                                onSpeedLimitAdjust = onSpeedLimitAdjust,
                                onSnooze30s = onSnoozeAlarm,
                                onUnsnooze = onUnsnoozeAlarm,
                                onRaiseLimitNextTier = onRaiseLimitNextTier,
                                onToggleTripPause = onToggleTripPause,
                                onToggleUnit = onToggleUnit,
                                onGpsActionClick = onGpsActionClick,
                            )
                        }
                    }

                    AppTab.ALARM -> {
                        if (isWideLandscape) {
                            VeloxSettingsLandscapeScreen(
                                uiState = uiState,
                                nowMs = nowMs,
                                onSelectTab = onSelectTab,
                                onToggleLandscapeMenu = onToggleLandscapeMenu,
                                onLimitEnabledChange = onLimitEnabledChange,
                                onSpeedLimitChange = onSpeedLimitChange,
                                onSpeedLimitAdjust = onSpeedLimitAdjust,
                                onSelectUnit = onSelectUnit,
                                onCycleBuffer = onCycleBuffer,
                                onCycleAlarmPattern = onCycleAlarmPattern,
                                onAlarmPauseChange = onAlarmPauseChange,
                                onCycleValidationDelay = onCycleValidationDelay,
                                onToggleSound = onToggleSound,
                                onToggleVibration = onToggleVibration,
                                onToggleTts = onToggleTts,
                                onToggleSimulation = onToggleSimulation,
                                onSimulatedSpeedChange = onSimulatedSpeedChange,
                                onTestAlarmClick = onTestAlarm,
                                onSwitchUiStyle = onSwitchUiStyle,
                            )
                        } else {
                            VeloxSettingsPortraitScreen(
                                uiState = uiState,
                                onSelectTab = onSelectTab,
                                onLimitEnabledChange = onLimitEnabledChange,
                                onSpeedLimitChange = onSpeedLimitChange,
                                onSpeedLimitAdjust = onSpeedLimitAdjust,
                                onSelectUnit = onSelectUnit,
                                onCycleBuffer = onCycleBuffer,
                                onCycleAlarmPattern = onCycleAlarmPattern,
                                onAlarmPauseChange = onAlarmPauseChange,
                                onCycleValidationDelay = onCycleValidationDelay,
                                onToggleSound = onToggleSound,
                                onToggleVibration = onToggleVibration,
                                onToggleTts = onToggleTts,
                                onToggleSimulation = onToggleSimulation,
                                onSimulatedSpeedChange = onSimulatedSpeedChange,
                                onTestAlarmClick = onTestAlarm,
                                onSwitchUiStyle = onSwitchUiStyle,
                            )
                        }
                    }

                    AppTab.PERJALANAN -> {
                        if (isWideLandscape) {
                            VeloxHistoryLandscapeScreen(
                                uiState = uiState,
                                nowMs = nowMs,
                                onSelectTab = onSelectTab,
                                onToggleLandscapeMenu = onToggleLandscapeMenu,
                                onExportGpxClick = onExportGpx,
                                onResetTripClick = onResetTrip,
                            )
                        } else {
                            VeloxHistoryPortraitScreen(
                                uiState = uiState,
                                onSelectTab = onSelectTab,
                                onExportGpxClick = onExportGpx,
                                onResetTripClick = onResetTrip,
                            )
                        }
                    }

                    AppTab.HUD -> {
                        VeloxHudScreen(
                            uiState = uiState,
                            isLandscape = isLandscape,
                            onToggleMirror = onToggleHudMirror,
                            onSelectTab = onSelectTab,
                        )
                    }
                }
            } else {
                // Marka UI (default)
                when (activeTab) {
                    null -> {
                        MarkaPermissionScreen(
                            displaySpeedLimit = uiState.displaySpeedLimit,
                            onAllowLocationClick = onAllowLocationClick,
                            onLaterClick = onDismissOnboarding,
                        )
                    }

                    AppTab.ALARM -> {
                        if (isWideLandscape) {
                            MarkaAlarmLandscapeScreen(
                                uiState = uiState,
                                onSelectTab = onSelectTab,
                                onToggleLandscapeMenu = onToggleLandscapeMenu,
                                onSpeedLimitChange = onSpeedLimitChange,
                                onSpeedLimitAdjust = onSpeedLimitAdjust,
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
                        } else {
                            MarkaAlarmScreen(
                                uiState = uiState,
                                onSelectTab = onSelectTab,
                                onSpeedLimitChange = onSpeedLimitChange,
                                onSpeedLimitAdjust = onSpeedLimitAdjust,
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

                    AppTab.PERJALANAN -> {
                        if (isWideLandscape) {
                            MarkaTripLandscapeScreen(
                                uiState = uiState,
                                onSelectTab = onSelectTab,
                                onToggleLandscapeMenu = onToggleLandscapeMenu,
                                onResetTrip = onResetTrip,
                                onExportGpx = onExportGpx,
                            )
                        } else {
                            MarkaTripScreen(
                                uiState = uiState,
                                onSelectTab = onSelectTab,
                                onResetTrip = onResetTrip,
                                onExportGpx = onExportGpx,
                                isShortWindow = isLandscape,
                            )
                        }
                    }

                    else -> {
                        if (isLandscape) {
                            MarkaSpeedLandscapeScreen(
                                uiState = uiState,
                                onSelectTab = onSelectTab,
                                onToggleLandscapeMenu = onToggleLandscapeMenu,
                                onSnoozeAlarm = onSnoozeAlarm,
                                onUnsnoozeAlarm = onUnsnoozeAlarm,
                                onToggleUnit = onToggleUnit,
                                onGpsActionClick = onGpsActionClick,
                                onSelectRightMode = onSelectRightMode,
                                onToggleMapDarkTheme = onToggleMapDarkTheme,
                                onLaunchGoogleMaps = onLaunchGoogleMaps,
                            )
                        } else {
                            MarkaSpeedPortraitScreen(
                                uiState = uiState,
                                onSelectTab = onSelectTab,
                                onSnoozeAlarm = onSnoozeAlarm,
                                onUnsnoozeAlarm = onUnsnoozeAlarm,
                                onToggleUnit = onToggleUnit,
                                onGpsActionClick = onGpsActionClick,
                            )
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
