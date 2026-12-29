package com.example.speedalert.ui.speedometer

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GpsNotFixed
import androidx.compose.material.icons.rounded.GpsOff
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.speedalert.domain.GpsStatus
import com.example.speedalert.ui.theme.OverpassFontFamily
import com.example.speedalert.ui.theme.RambuColors
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Portrait Live Speedometer implementing Screens 2, 3, 4, and 5 of Claude - Rambu:
 *  - 2 Berkendara - Aman (Green + rising GreenFill + bottom Trip Panel & TabBar)
 *  - 3 Berkendara - Mendekati Batas (Yellow + rising YellowFill + dark Ink foreground)
 *  - 4 Alarm - Melewati Batas (Flashing Red + rising RedFill + yellow Over Limit Band + Senyapkan alarm button)
 *  - 5 Berkendara - Sinyal GPS Hilang (Slate + "--" speed + paused alarm notice)
 */
@Composable
fun KecepatanPortraitScreen(
    uiState: SpeedometerUiState,
    onSelectTab: (RambuTab) -> Unit,
    onSnoozeAlarm: () -> Unit,
    onUnsnoozeAlarm: () -> Unit,
    onToggleUnit: () -> Unit,
    onGpsActionClick: () -> Unit,
) {
    val isOverspeed = uiState.isOverspeeding
    val isApproaching = uiState.isApproachingLimit
    val hasSpeed = uiState.hasReadableSpeed

    val maxScale = if (uiState.displaySpeedLimit > 125 || uiState.displaySpeed > 130) 180 else 140
    val animatedDisplaySpeed by animateFloatAsState(
        targetValue = if (hasSpeed) uiState.displaySpeed.toFloat().coerceIn(0f, maxScale.toFloat()) else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "portraitSpeedLevel",
    )

    // Flashing red pulse when overspeeding (strong flash while ringing, calmer when snoozed)
    val infiniteTransition = rememberInfiniteTransition(label = "rambuRedFlash")
    val flashPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 360, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "redFlashAlpha",
    )

    val targetBaseBg = when {
        !hasSpeed -> RambuColors.Slate
        isOverspeed -> RambuColors.Red
        isApproaching -> RambuColors.Yellow
        else -> RambuColors.Green
    }
    val smoothBaseBg by animateColorAsState(
        targetValue = targetBaseBg,
        animationSpec = tween(200),
        label = "baseBgColor",
    )
    val canvasBg = if (isOverspeed && !uiState.isAlarmSnoozed) {
        lerp(RambuColors.Red, RambuColors.RedFlash, flashPhase)
    } else {
        smoothBaseBg
    }

    val levelFillColor = when {
        !hasSpeed -> Color.Transparent
        isOverspeed && !uiState.isAlarmSnoozed -> lerp(RambuColors.RedFill, RambuColors.RedFillFlash, flashPhase)
        isOverspeed -> RambuColors.RedFill
        isApproaching -> RambuColors.YellowFill
        else -> RambuColors.GreenFill
    }

    val fgColor = if (hasSpeed && isApproaching) RambuColors.Ink else RambuColors.White

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(canvasBg),
    ) {
        // Upper Driving Field + Right-Edge Vertical Ruler
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            VerticalSpeedField(
                uiState = uiState,
                animatedDisplaySpeed = animatedDisplaySpeed,
                maxScale = maxScale,
                levelFillColor = levelFillColor,
                fgColor = fgColor,
                topInset = 86.dp,
                bottomInset = if (isOverspeed) 196.dp else 28.dp,
                signSize = 76.dp,
                signMinTop = 44.dp,
                onSignClick = { onSelectTab(RambuTab.ALARM) },
            )

            // Left foreground column: GPS Status + Giant Speed Readout + Status Message
            val heroFontSp = (maxHeight.value * 0.28f).coerceIn(136f, 212f).sp
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(start = 20.dp, end = 118.dp, top = 12.dp, bottom = 16.dp),
            ) {
                GpsStatusHeader(
                    uiState = uiState,
                    fgColor = fgColor,
                    onClick = onGpsActionClick,
                )

                Spacer(modifier = Modifier.height(28.dp))

                Text(
                    text = if (hasSpeed) uiState.displaySpeed.toString() else "--",
                    style = TextStyle(
                        fontFamily = OverpassFontFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = heroFontSp,
                        lineHeight = heroFontSp,
                        letterSpacing = (-6).sp,
                        fontFeatureSettings = "tnum",
                        color = fgColor,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                    maxLines = 1,
                )

                Text(
                    text = uiState.speedUnit.label,
                    fontFamily = OverpassFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 30.sp,
                    color = fgColor,
                    modifier = Modifier
                        .padding(start = 4.dp)
                        .clickable(onClick = onToggleUnit),
                )

                Spacer(modifier = Modifier.height(28.dp))

                val (statusTitle, statusDetail) = resolveDrivingStatusCopy(uiState)
                Text(
                    text = statusTitle,
                    fontFamily = OverpassFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 30.sp,
                    lineHeight = 33.sp,
                    color = fgColor,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = statusDetail,
                    fontFamily = OverpassFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp,
                    lineHeight = 24.sp,
                    color = fgColor,
                )
            }

            // Full-screen Alarm bottom CTA ("Senyapkan alarm" + hint) matching Screen 4
            if (isOverspeed) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    MuteAlarmButton(
                        isSnoozed = uiState.isAlarmSnoozed,
                        onSnooze = onSnoozeAlarm,
                        onUnsnooze = onUnsnoozeAlarm,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = if (uiState.isAlarmSnoozed) {
                            "Disenyapkan. Aktif lagi setelah Anda kembali ke batas."
                        } else {
                            "Aktif lagi setelah Anda kembali ke batas."
                        },
                        fontFamily = OverpassFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        color = RambuColors.White,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        // Bottom White Trip Panel + Tab Bar (shown in Safe, Warning, and GPS Lost states)
        if (!isOverspeed) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(RambuColors.White),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(98.dp)
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    TripMetricItem(
                        value = formatRambuDistance(uiState.displayTripDistance, uiState.speedUnit.distanceLabel),
                        label = "Jarak",
                        valueColor = RambuColors.Ink,
                        labelColor = RambuColors.Muted,
                        modifier = Modifier.weight(1f),
                    )
                    TripMetricItem(
                        value = "${uiState.displayAverageSpeed} ${uiState.speedUnit.label}",
                        label = "Rata-rata",
                        valueColor = RambuColors.Ink,
                        labelColor = RambuColors.Muted,
                        modifier = Modifier.weight(1f),
                    )
                    TripMetricItem(
                        value = "${uiState.displayMaxSpeed} ${uiState.speedUnit.label}",
                        label = "Tertinggi",
                        valueColor = RambuColors.Ink,
                        labelColor = RambuColors.Muted,
                        modifier = Modifier.weight(1f),
                    )
                }

                RambuTabBar(
                    selectedTab = uiState.selectedTab,
                    onSelectTab = onSelectTab,
                )
            }
        }
    }
}

/**
 * Rising speed level with the vertical ruler and the limit sign on the right edge
 * (Screens 2 to 5). The portrait screen and the landscape driving panel share it.
 */
@Composable
private fun VerticalSpeedField(
    uiState: SpeedometerUiState,
    animatedDisplaySpeed: Float,
    maxScale: Int,
    levelFillColor: Color,
    fgColor: Color,
    topInset: Dp,
    bottomInset: Dp,
    signSize: Dp,
    signMinTop: Dp,
    onSignClick: () -> Unit,
) {
    val isOverspeed = uiState.isOverspeeding
    val hasSpeed = uiState.hasReadableSpeed
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }

        // Ruler vertical bounds inside the driving field
        val topInsetPx = with(density) { topInset.toPx() }
        val bottomInsetPx = with(density) { bottomInset.toPx() }
        val rulerTopY = topInsetPx.coerceAtMost(heightPx * 0.25f)
        val rulerBottomY = (heightPx - bottomInsetPx).coerceAtLeast(rulerTopY + 120f)
        val rulerSpanPx = (rulerBottomY - rulerTopY).coerceAtLeast(1f)

        fun speedToY(value: Float): Float {
            val frac = (value / maxScale.toFloat()).coerceIn(0f, 1f)
            return rulerBottomY - frac * rulerSpanPx
        }

        val currentSpeedY = speedToY(animatedDisplaySpeed)
        val limitY = speedToY(uiState.displaySpeedLimit.toFloat())

        // Rising Speed Level + Over Limit Band + Ticks + Scale Labels + Pointer
        Canvas(modifier = Modifier.fillMaxSize()) {
            // 1. Rising Speed Level rectangle from currentSpeedY down to bottom of driving area
            if (hasSpeed && animatedDisplaySpeed > 0.2f) {
                drawRect(
                    color = levelFillColor,
                    topLeft = Offset(0f, currentSpeedY),
                    size = Size(size.width, (size.height - currentSpeedY).coerceAtLeast(0f)),
                )
            }

            // 2. Yellow Over Limit Band on the right edge between currentSpeedY and limitY
            if (isOverspeed && uiState.isLimitEnabled && currentSpeedY < limitY) {
                val bandWidth = 36.dp.toPx()
                drawRect(
                    color = RambuColors.YellowFill,
                    topLeft = Offset(size.width - bandWidth, currentSpeedY),
                    size = Size(bandWidth, limitY - currentSpeedY),
                )
            }

            // 3. Vertical speed ticks every 5 units (0..maxScale)
            val majorWidth = 32.dp.toPx()
            val majorHeight = 3.dp.toPx()
            val minorWidth = 18.dp.toPx()
            val minorHeight = 2.dp.toPx()

            for (v in 0..maxScale step 5) {
                val y = speedToY(v.toFloat())
                val isMajor = v % 20 == 0
                val tw = if (isMajor) majorWidth else minorWidth
                val th = if (isMajor) majorHeight else minorHeight

                val inOverBand = isOverspeed &&
                    uiState.isLimitEnabled &&
                    v > uiState.displaySpeedLimit &&
                    v <= uiState.displaySpeed
                val tickColor = if (inOverBand) RambuColors.Ink else fgColor

                drawRect(
                    color = tickColor,
                    topLeft = Offset(size.width - tw, y - th / 2f),
                    size = Size(tw, th),
                )
            }

            // 4. Scale numbers (0, 20, 40, ..., maxScale) avoiding collision with RambuLimitSign
            val scaleLabelRightX = size.width - 40.dp.toPx()
            val signClearancePx = 46.dp.toPx()
            for (v in 0..maxScale step 20) {
                val y = speedToY(v.toFloat())
                if (uiState.isLimitEnabled && abs(y - limitY) < signClearancePx) continue

                val layoutResult = textMeasurer.measure(
                    text = v.toString(),
                    style = TextStyle(
                        fontFamily = OverpassFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = fgColor,
                        fontFeatureSettings = "tnum",
                    ),
                )
                drawText(
                    textLayoutResult = layoutResult,
                    topLeft = Offset(
                        x = scaleLabelRightX - layoutResult.size.width,
                        y = y - layoutResult.size.height / 2f,
                    ),
                )
            }

            // 5. Horizontal Limit Line on the right edge
            if (uiState.isLimitEnabled) {
                val limitLineW = 42.dp.toPx()
                val limitLineH = 6.dp.toPx()
                drawRect(
                    color = fgColor,
                    topLeft = Offset(size.width - limitLineW, limitY - limitLineH / 2f),
                    size = Size(limitLineW, limitLineH),
                )
            }

            // 6. Right-pointing triangular Speed Pointer
            if (hasSpeed) {
                val ptrW = 16.dp.toPx()
                val ptrH = 20.dp.toPx()
                val ptrX = size.width - 52.dp.toPx()
                val path = Path().apply {
                    moveTo(ptrX, currentSpeedY - ptrH / 2f)
                    lineTo(ptrX + ptrW, currentSpeedY)
                    lineTo(ptrX, currentSpeedY + ptrH / 2f)
                    close()
                }
                drawPath(path = path, color = fgColor)
            }
        }

        // Floating RambuLimitSign aligned to limitY on the vertical ruler (tap -> Alarm settings!)
        if (uiState.isLimitEnabled) {
            val signSizePx = with(density) { signSize.toPx() }
            val signX = (widthPx - with(density) { (signSize + 38.dp).toPx() }).roundToInt()
            val signY = (limitY - signSizePx / 2f)
                .coerceIn(with(density) { signMinTop.toPx() }, (heightPx - signSizePx - 8f).coerceAtLeast(with(density) { signMinTop.toPx() }))
                .roundToInt()

            RambuLimitSign(
                limitValue = uiState.displaySpeedLimit,
                outerSize = signSize,
                onClick = onSignClick,
                modifier = Modifier.offset { IntOffset(signX, signY) },
            )
        }
    }
}

/** Colors of the driving field for the current state (Aman, Hampir batas, Terlalu cepat, GPS hilang). */
private data class DrivingFieldColors(
    val background: Color,
    val levelFill: Color,
    val foreground: Color,
)

@Composable
private fun rememberDrivingFieldColors(uiState: SpeedometerUiState): DrivingFieldColors {
    val isOverspeed = uiState.isOverspeeding
    val isApproaching = uiState.isApproachingLimit
    val hasSpeed = uiState.hasReadableSpeed

    val infiniteTransition = rememberInfiniteTransition(label = "landscapeRedFlash")
    val flashPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 360, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "landscapeFlashPhase",
    )

    val targetBaseBg = when {
        !hasSpeed -> RambuColors.Slate
        isOverspeed -> RambuColors.Red
        isApproaching -> RambuColors.Yellow
        else -> RambuColors.Green
    }
    val smoothBaseBg by animateColorAsState(
        targetValue = targetBaseBg,
        animationSpec = tween(200),
        label = "landscapeBaseBg",
    )
    val canvasBg = if (isOverspeed && !uiState.isAlarmSnoozed) {
        lerp(RambuColors.Red, RambuColors.RedFlash, flashPhase)
    } else {
        smoothBaseBg
    }

    val levelFillColor = when {
        !hasSpeed -> Color.Transparent
        isOverspeed && !uiState.isAlarmSnoozed -> lerp(RambuColors.RedFill, RambuColors.RedFillFlash, flashPhase)
        isOverspeed -> RambuColors.RedFill
        isApproaching -> RambuColors.YellowFill
        else -> RambuColors.GreenFill
    }

    return DrivingFieldColors(
        background = canvasBg,
        levelFill = levelFillColor,
        foreground = if (hasSpeed && isApproaching) RambuColors.Ink else RambuColors.White,
    )
}

/**
 * Landscape Live Speedometer of Claude - Rambu. Wide windows show the navigation rail and one of:
 *  - Peta: driving panel + live road map
 *  - Slot GMaps: driving panel + empty area for a Google Maps window
 *  - Info: Screens 8 & 9 with the horizontal ruler
 * Narrow windows (Android split-screen) show a compact version of the Info layout.
 */
@Composable
fun KecepatanLandscapeScreen(
    uiState: SpeedometerUiState,
    onSelectTab: (RambuTab) -> Unit,
    onToggleLandscapeMenu: () -> Unit,
    onSnoozeAlarm: () -> Unit,
    onUnsnoozeAlarm: () -> Unit,
    onToggleUnit: () -> Unit,
    onGpsActionClick: () -> Unit,
    onSelectRightMode: (LandscapeRightMode) -> Unit,
    onToggleMapDarkTheme: () -> Unit,
    onLaunchGoogleMaps: () -> Unit,
) {
    val maxScale = if (uiState.displaySpeedLimit > 125 || uiState.displaySpeed > 130) 180 else 140
    val animatedDisplaySpeed by animateFloatAsState(
        targetValue = if (uiState.hasReadableSpeed) {
            uiState.displaySpeed.toFloat().coerceIn(0f, maxScale.toFloat())
        } else {
            0f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "landscapeSpeedLevel",
    )
    val colors = rememberDrivingFieldColors(uiState)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= RAMBU_WIDE_LANDSCAPE_MIN_WIDTH
        val infoField = @Composable {
            LandscapeInfoField(
                uiState = uiState,
                animatedDisplaySpeed = animatedDisplaySpeed,
                maxScale = maxScale,
                colors = colors,
                isCompactWindow = !isWide,
                onSnoozeAlarm = onSnoozeAlarm,
                onUnsnoozeAlarm = onUnsnoozeAlarm,
                onToggleUnit = onToggleUnit,
                onOpenAlarmTab = { onSelectTab(RambuTab.ALARM) },
                onGpsActionClick = onGpsActionClick,
                onSelectRightMode = onSelectRightMode,
            )
        }

        if (!isWide) {
            infoField()
            return@BoxWithConstraints
        }

        RambuLandscapeScaffold(
            selectedTab = RambuTab.KECEPATAN,
            isRailCollapsed = uiState.isLandscapeMenuCollapsed,
            topStripColor = colors.background,
            onSelectTab = onSelectTab,
            onToggleRail = onToggleLandscapeMenu,
        ) {
            if (uiState.landscapeRightMode == LandscapeRightMode.CONTROLS_PANEL) {
                infoField()
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val panelWidth = (maxWidth * 0.40f).coerceIn(264.dp, 380.dp)
                    val alarmFrameColor = if (uiState.isAlarmSnoozed) RambuColors.RedFill else colors.levelFill
                    Row(modifier = Modifier.fillMaxSize()) {
                        LandscapeDrivingPanel(
                            uiState = uiState,
                            animatedDisplaySpeed = animatedDisplaySpeed,
                            maxScale = maxScale,
                            colors = colors,
                            onSnoozeAlarm = onSnoozeAlarm,
                            onUnsnoozeAlarm = onUnsnoozeAlarm,
                            onToggleUnit = onToggleUnit,
                            onOpenAlarmTab = { onSelectTab(RambuTab.ALARM) },
                            onGpsActionClick = onGpsActionClick,
                            modifier = Modifier
                                .width(panelWidth)
                                .fillMaxHeight(),
                        )
                        val paneModifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                        if (uiState.landscapeRightMode == LandscapeRightMode.INTEGRATED_MAP) {
                            RambuLiveMapPane(
                                uiState = uiState,
                                alarmFrameColor = alarmFrameColor,
                                onSelectMode = onSelectRightMode,
                                onToggleMapDarkTheme = onToggleMapDarkTheme,
                                onLaunchGoogleMaps = onLaunchGoogleMaps,
                                modifier = paneModifier,
                            )
                        } else {
                            RambuGoogleMapsSlotPane(
                                uiState = uiState,
                                alarmFrameColor = alarmFrameColor,
                                onSelectMode = onSelectRightMode,
                                onLaunchGoogleMaps = onLaunchGoogleMaps,
                                modifier = paneModifier,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Left panel beside the map: the portrait driving field at a landscape size. */
@Composable
private fun LandscapeDrivingPanel(
    uiState: SpeedometerUiState,
    animatedDisplaySpeed: Float,
    maxScale: Int,
    colors: DrivingFieldColors,
    onSnoozeAlarm: () -> Unit,
    onUnsnoozeAlarm: () -> Unit,
    onToggleUnit: () -> Unit,
    onOpenAlarmTab: () -> Unit,
    onGpsActionClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isOverspeed = uiState.isOverspeeding
    val (statusTitle, statusDetail) = resolveDrivingStatusCopy(uiState)

    Box(modifier = modifier.background(colors.background)) {
        VerticalSpeedField(
            uiState = uiState,
            animatedDisplaySpeed = animatedDisplaySpeed,
            maxScale = maxScale,
            levelFillColor = colors.levelFill,
            fgColor = colors.foreground,
            topInset = 24.dp,
            bottomInset = if (isOverspeed) 92.dp else 28.dp,
            signSize = 60.dp,
            signMinTop = 8.dp,
            onSignClick = onOpenAlarmTab,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp),
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(end = 88.dp),
            ) {
                // Two digits need 1.3 em and three digits need 1.75 em in Overpass Black
                val digitWidthEm = if (uiState.displaySpeed >= 100) 1.75f else 1.32f
                val speedSize = min(maxWidth.value / digitWidthEm, maxHeight.value * 0.44f)
                    .coerceIn(56f, 168f)
                    .dp
                val speedFontSp = with(LocalDensity.current) { speedSize.toSp() }

                Column(modifier = Modifier.fillMaxSize()) {
                    GpsStatusHeader(
                        uiState = uiState,
                        fgColor = colors.foreground,
                        compact = true,
                        onClick = onGpsActionClick,
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = if (uiState.hasReadableSpeed) uiState.displaySpeed.toString() else "--",
                        style = TextStyle(
                            fontFamily = OverpassFontFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = speedFontSp,
                            lineHeight = speedFontSp,
                            letterSpacing = (-3).sp,
                            fontFeatureSettings = "tnum",
                            color = colors.foreground,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                        maxLines = 1,
                        softWrap = false,
                    )
                    Text(
                        text = uiState.speedUnit.label,
                        fontFamily = OverpassFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 20.sp,
                        color = colors.foreground,
                        modifier = Modifier
                            // Close the empty space below the digits
                            .offset(y = -speedSize * 0.1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onToggleUnit)
                            .padding(end = 12.dp),
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = statusTitle,
                        fontFamily = OverpassFontFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = 22.sp,
                        lineHeight = 24.sp,
                        color = colors.foreground,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = statusDetail,
                        fontFamily = OverpassFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        lineHeight = 18.sp,
                        color = colors.foreground,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (isOverspeed) {
                Spacer(modifier = Modifier.height(10.dp))
                MuteAlarmButton(
                    isSnoozed = uiState.isAlarmSnoozed,
                    onSnooze = onSnoozeAlarm,
                    onUnsnooze = onUnsnoozeAlarm,
                    compact = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/** Screens 8 & 9: rising level from left to right with the ruler along the bottom edge. */
@Composable
private fun LandscapeInfoField(
    uiState: SpeedometerUiState,
    animatedDisplaySpeed: Float,
    maxScale: Int,
    colors: DrivingFieldColors,
    isCompactWindow: Boolean,
    onSnoozeAlarm: () -> Unit,
    onUnsnoozeAlarm: () -> Unit,
    onToggleUnit: () -> Unit,
    onOpenAlarmTab: () -> Unit,
    onGpsActionClick: () -> Unit,
    onSelectRightMode: (LandscapeRightMode) -> Unit,
) {
    val isOverspeed = uiState.isOverspeeding
    val hasSpeed = uiState.hasReadableSpeed
    val fgColor = colors.foreground
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val rulerLeftX = with(density) { 26.dp.toPx() }
        val rulerRightX = (widthPx - with(density) { 26.dp.toPx() }).coerceAtLeast(rulerLeftX + 120f)
        val rulerSpanPx = (rulerRightX - rulerLeftX).coerceAtLeast(1f)

        fun speedToX(value: Float): Float {
            val frac = (value / maxScale.toFloat()).coerceIn(0f, 1f)
            return rulerLeftX + frac * rulerSpanPx
        }

        val currentSpeedX = speedToX(animatedDisplaySpeed)
        val limitX = speedToX(uiState.displaySpeedLimit.toFloat())

        // The limit sign moves along the ruler, so the text must stay above the full sign
        val signSize = if (isCompactWindow) 64.dp else 68.dp
        val contentBottom = if (uiState.isLimitEnabled) signSize + 52.dp else 66.dp

        // Background Canvas: Horizontal Left-to-Right Speed Level + Bottom Ruler
        Canvas(modifier = Modifier.fillMaxSize()) {
            // 1. Horizontal Speed Level fill from left edge to currentSpeedX
            if (hasSpeed && animatedDisplaySpeed > 0.2f) {
                drawRect(
                    color = colors.levelFill,
                    topLeft = Offset(0f, 0f),
                    size = Size(currentSpeedX.coerceIn(0f, size.width), size.height),
                )
            }

            // 2. Yellow Over Limit Band along bottom edge between limitX and currentSpeedX
            if (isOverspeed && uiState.isLimitEnabled && currentSpeedX > limitX) {
                val bandH = 36.dp.toPx()
                drawRect(
                    color = RambuColors.YellowFill,
                    topLeft = Offset(limitX, size.height - bandH),
                    size = Size(currentSpeedX - limitX, bandH),
                )
            }

            // 3. Bottom horizontal ticks every 5 units
            val majorH = 32.dp.toPx()
            val majorW = 3.dp.toPx()
            val minorH = 18.dp.toPx()
            val minorW = 2.dp.toPx()

            for (v in 0..maxScale step 5) {
                val x = speedToX(v.toFloat())
                val isMajor = v % 20 == 0
                val tw = if (isMajor) majorW else minorW
                val th = if (isMajor) majorH else minorH

                val inOverBand = isOverspeed &&
                    uiState.isLimitEnabled &&
                    v > uiState.displaySpeedLimit &&
                    v <= uiState.displaySpeed
                val tickColor = if (inOverBand) RambuColors.Ink else fgColor

                drawRect(
                    color = tickColor,
                    topLeft = Offset(x - tw / 2f, size.height - th),
                    size = Size(tw, th),
                )
            }

            // 4. Scale numbers above major ticks (avoiding RambuLimitSign above limitX)
            val labelBottomY = size.height - 38.dp.toPx()
            val signClearancePx = 54.dp.toPx()
            for (v in 0..maxScale step 20) {
                val x = speedToX(v.toFloat())
                if (uiState.isLimitEnabled && abs(x - limitX) < signClearancePx) continue

                val layoutResult = textMeasurer.measure(
                    text = v.toString(),
                    style = TextStyle(
                        fontFamily = OverpassFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = fgColor,
                        fontFeatureSettings = "tnum",
                    ),
                )
                drawText(
                    textLayoutResult = layoutResult,
                    topLeft = Offset(
                        x = x - layoutResult.size.width / 2f,
                        y = labelBottomY - layoutResult.size.height,
                    ),
                )
            }

            // 5. Vertical Limit Line along bottom edge
            if (uiState.isLimitEnabled) {
                val lw = 6.dp.toPx()
                val lh = 42.dp.toPx()
                drawRect(
                    color = fgColor,
                    topLeft = Offset(limitX - lw / 2f, size.height - lh),
                    size = Size(lw, lh),
                )
            }
        }

        // Floating RambuLimitSign directly above limitX near bottom ruler
        if (uiState.isLimitEnabled) {
            val signSizePx = with(density) { signSize.toPx() }
            val signX = (limitX - signSizePx / 2f)
                .coerceIn(8f, (widthPx - signSizePx - 8f).coerceAtLeast(8f))
                .roundToInt()
            val signY = (heightPx - signSizePx - with(density) { 44.dp.toPx() })
                .coerceAtLeast(8f)
                .roundToInt()

            RambuLimitSign(
                limitValue = uiState.displaySpeedLimit,
                outerSize = signSize,
                onClick = onOpenAlarmTab,
                modifier = Modifier.offset { IntOffset(signX, signY) },
            )
        }

        // Foreground content above the bottom ruler
        val (statusTitle, statusDetail) = resolveDrivingStatusCopy(uiState)

        if (isCompactWindow) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = contentBottom),
            ) {
                GpsStatusHeader(
                    uiState = uiState,
                    fgColor = fgColor,
                    onClick = onGpsActionClick,
                )

                SpeedReadout(
                    uiState = uiState,
                    color = fgColor,
                    unitFontSize = 24.dp,
                    onToggleUnit = onToggleUnit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                )

                if (isOverspeed) {
                    MuteAlarmButton(
                        isSnoozed = uiState.isAlarmSnoozed,
                        onSnooze = onSnoozeAlarm,
                        onUnsnooze = onUnsnoozeAlarm,
                        compact = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    Text(
                        text = statusTitle,
                        fontFamily = OverpassFontFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = 20.sp,
                        lineHeight = 24.sp,
                        color = fgColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = statusDetail,
                        fontFamily = OverpassFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        lineHeight = 19.sp,
                        color = fgColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        } else {
            val isShort = maxHeight < 380.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = contentBottom),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Top Row: GPS status on the left + mode switcher on the right
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GpsStatusHeader(
                        uiState = uiState,
                        fgColor = fgColor,
                        onClick = onGpsActionClick,
                    )
                    RambuLandscapeModeSwitcher(
                        selectedMode = uiState.landscapeRightMode,
                        onSelectMode = onSelectRightMode,
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    // Left column: speed readout
                    SpeedReadout(
                        uiState = uiState,
                        color = fgColor,
                        unitFontSize = 28.dp,
                        onToggleUnit = onToggleUnit,
                        modifier = Modifier
                            .weight(0.54f)
                            .fillMaxHeight(),
                    )

                    // Right column: status and trip metrics
                    Column(
                        modifier = Modifier
                            .weight(0.46f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text(
                                text = statusTitle,
                                fontFamily = OverpassFontFamily,
                                fontWeight = FontWeight.Black,
                                fontSize = if (isShort) 26.sp else 32.sp,
                                lineHeight = if (isShort) 28.sp else 36.sp,
                                color = fgColor,
                                maxLines = if (isShort) 1 else 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(if (isShort) 2.dp else 6.dp))
                            Text(
                                text = statusDetail,
                                fontFamily = OverpassFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = if (isShort) 15.sp else 18.sp,
                                lineHeight = if (isShort) 19.sp else 23.sp,
                                color = fgColor,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        if (isOverspeed) {
                            MuteAlarmButton(
                                isSnoozed = uiState.isAlarmSnoozed,
                                onSnooze = onSnoozeAlarm,
                                onUnsnooze = onUnsnoozeAlarm,
                                compact = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                TripMetricItem(
                                    value = formatRambuDistance(uiState.displayTripDistance, uiState.speedUnit.distanceLabel),
                                    label = "Jarak",
                                    valueColor = fgColor,
                                    labelColor = fgColor.copy(alpha = 0.85f),
                                    compact = true,
                                    modifier = Modifier.weight(1f),
                                )
                                TripMetricItem(
                                    value = "${uiState.displayAverageSpeed} ${uiState.speedUnit.label}",
                                    label = "Rata-rata",
                                    valueColor = fgColor,
                                    labelColor = fgColor.copy(alpha = 0.85f),
                                    compact = true,
                                    modifier = Modifier.weight(1f),
                                )
                                TripMetricItem(
                                    value = "${uiState.displayMaxSpeed} ${uiState.speedUnit.label}",
                                    label = "Tertinggi",
                                    valueColor = fgColor,
                                    labelColor = fgColor.copy(alpha = 0.85f),
                                    compact = true,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Speed digits and unit on one baseline. The digits fill the space that the layout gives them. */
@Composable
private fun SpeedReadout(
    uiState: SpeedometerUiState,
    color: Color,
    unitFontSize: Dp,
    onToggleUnit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.CenterStart) {
        // Two digits need 1.3 em and three digits need 1.75 em in Overpass Black
        val digitWidthEm = if (uiState.displaySpeed >= 100) 1.75f else 1.32f
        val unitWidth = unitFontSize.value * 2.8f + 8f
        val digitSize = min((maxWidth.value - unitWidth) / digitWidthEm, maxHeight.value * 0.96f)
            .coerceIn(40f, 224f)
            .dp
        val density = LocalDensity.current
        val digitSp = with(density) { digitSize.toSp() }
        val unitSp = with(density) { unitFontSize.toSp() }

        Row {
            Text(
                text = if (uiState.hasReadableSpeed) uiState.displaySpeed.toString() else "--",
                style = TextStyle(
                    fontFamily = OverpassFontFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = digitSp,
                    lineHeight = digitSp,
                    letterSpacing = (-4).sp,
                    fontFeatureSettings = "tnum",
                    color = color,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.alignByBaseline(),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = uiState.speedUnit.label,
                fontFamily = OverpassFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = unitSp,
                color = color,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .alignByBaseline()
                    .clickable(onClick = onToggleUnit),
            )
        }
    }
}

@Composable
private fun GpsStatusHeader(
    uiState: SpeedometerUiState,
    fgColor: Color,
    compact: Boolean = false,
    onClick: () -> Unit,
) {
    val (icon, text) = when {
        uiState.isSimulationMode -> Icons.Rounded.Science to "Simulasi kecepatan aktif"
        uiState.gpsStatus == GpsStatus.LOCKED -> {
            val acc = uiState.gpsAccuracyMeters?.let { ", ±${it.roundToInt()} m" } ?: ""
            Icons.Rounded.MyLocation to "GPS akurat$acc"
        }
        uiState.gpsStatus == GpsStatus.SEARCHING -> {
            val satellites = if (uiState.satellitesVisible > 0) {
                ", ${uiState.satellitesUsed} dari ${uiState.satellitesVisible} satelit"
            } else {
                ""
            }
            Icons.Rounded.GpsNotFixed to "Mencari GPS$satellites"
        }
        uiState.gpsStatus == GpsStatus.GPS_DISABLED -> Icons.Rounded.GpsOff to "GPS mati • Ketuk untuk aktifkan"
        else -> Icons.Rounded.GpsOff to "Izin lokasi mati • Ketuk untuk izinkan"
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .height(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(end = 8.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = fgColor,
            modifier = Modifier.size(if (compact) 20.dp else 22.dp),
        )
        Text(
            text = text,
            fontFamily = OverpassFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = if (compact) 14.sp else 16.sp,
            lineHeight = if (compact) 16.sp else 20.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            color = fgColor,
        )
    }
}

@Composable
private fun MuteAlarmButton(
    isSnoozed: Boolean,
    onSnooze: () -> Unit,
    onUnsnooze: () -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val corner = if (compact) 14.dp else 20.dp
    Surface(
        shape = RoundedCornerShape(corner),
        color = RambuColors.White,
        modifier = modifier
            .height(if (compact) 48.dp else 84.dp)
            .clip(RoundedCornerShape(corner))
            .clickable(
                role = Role.Button,
                onClick = if (isSnoozed) onUnsnooze else onSnooze,
            ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (compact) 10.dp else 16.dp),
        ) {
            Icon(
                imageVector = if (isSnoozed) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                contentDescription = null,
                tint = RambuColors.Ink,
                modifier = Modifier.size(if (compact) 20.dp else 30.dp),
            )
            Spacer(modifier = Modifier.width(if (compact) 8.dp else 12.dp))
            Text(
                text = if (isSnoozed) {
                    if (compact) "Nyalakan alarm" else "Nyalakan alarm lagi"
                } else {
                    "Senyapkan alarm"
                },
                fontFamily = OverpassFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = if (compact) 15.sp else 23.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = RambuColors.Ink,
            )
        }
    }
}

@Composable
fun TripMetricItem(
    value: String,
    label: String,
    valueColor: Color,
    labelColor: Color,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = value,
            style = TextStyle(
                fontFamily = OverpassFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = if (compact) 18.sp else 22.sp,
                fontFeatureSettings = "tnum",
                color = valueColor,
            ),
            maxLines = 1,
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

private fun resolveDrivingStatusCopy(uiState: SpeedometerUiState): Pair<String, String> {
    val unit = uiState.speedUnit.label
    return when {
        !uiState.hasReadableSpeed -> {
            val detail = when (uiState.gpsStatus) {
                GpsStatus.NO_PERMISSION -> "Izin lokasi belum aktif. Ketuk status GPS di atas untuk mengizinkan akses."
                GpsStatus.GPS_DISABLED -> "GPS perangkat belum menyala. Ketuk status GPS di atas untuk membuka pengaturan."
                GpsStatus.SEARCHING if !uiState.hasLockedOnce -> {
                    "Alarm belum aktif. Pindah ke tempat terbuka agar satelit terbaca."
                }
                else -> "Alarm dijeda dan aktif lagi saat sinyal kembali. Lihat speedometer kendaraan."
            }
            "Kecepatan tidak terbaca" to detail
        }

        uiState.isOverspeeding -> {
            val detail = if (uiState.excessDisplaySpeed > 0) {
                "Turunkan ${uiState.excessDisplaySpeed} $unit untuk kembali ke batas ${uiState.displaySpeedLimit}"
            } else {
                "Kurangi kecepatan di bawah batas ${uiState.displaySpeedLimit} $unit"
            }
            "Terlalu cepat" to detail
        }

        uiState.isApproachingLimit -> {
            val rem = uiState.remainingToLimitDisplaySpeed.coerceAtLeast(1)
            "Hampir batas" to "$rem $unit lagi alarm berbunyi"
        }

        !uiState.isLimitEnabled -> {
            "Aman" to "Alarm batas kecepatan sedang dimatikan"
        }

        else -> {
            "Aman" to "${uiState.remainingToLimitDisplaySpeed} $unit lagi sampai batas Anda"
        }
    }
}
