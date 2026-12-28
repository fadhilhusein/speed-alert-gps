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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.speedalert.domain.GpsStatus
import com.example.speedalert.ui.theme.OverpassFontFamily
import com.example.speedalert.ui.theme.RambuColors
import com.example.speedalert.ui.velox.GoogleMapsDockSlotCard
import com.example.speedalert.ui.velox.LiveGpsMapCard
import kotlin.math.abs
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
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current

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
            val widthPx = with(density) { maxWidth.toPx() }
            val heightPx = with(density) { maxHeight.toPx() }

            // Ruler vertical bounds inside the driving field
            val topInsetPx = with(density) { 86.dp.toPx() }
            val bottomInsetPx = with(density) { (if (isOverspeed) 196.dp else 28.dp).toPx() }
            val rulerTopY = topInsetPx.coerceAtMost(heightPx * 0.25f)
            val rulerBottomY = (heightPx - bottomInsetPx).coerceAtLeast(rulerTopY + 120f)
            val rulerSpanPx = (rulerBottomY - rulerTopY).coerceAtLeast(1f)

            fun speedToY(value: Float): Float {
                val frac = (value / maxScale.toFloat()).coerceIn(0f, 1f)
                return rulerBottomY - frac * rulerSpanPx
            }

            val currentSpeedY = speedToY(animatedDisplaySpeed)
            val limitY = speedToY(uiState.displaySpeedLimit.toFloat())

            // Background Canvas: Rising Speed Level + Over Limit Band + Ticks + Scale Labels + Pointer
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
                val signSize = 76.dp
                val signSizePx = with(density) { signSize.toPx() }
                val signX = (widthPx - with(density) { 114.dp.toPx() }).roundToInt()
                val signY = (limitY - signSizePx / 2f)
                    .coerceIn(with(density) { 44.dp.toPx() }, (heightPx - signSizePx - 8f).coerceAtLeast(44f))
                    .roundToInt()

                RambuLimitSign(
                    limitValue = uiState.displaySpeedLimit,
                    outerSize = signSize,
                    onClick = { onSelectTab(RambuTab.ALARM) },
                    modifier = Modifier.offset { IntOffset(signX, signY) },
                )
            }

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
 * Landscape Live Speedometer implementing Screens 8 & 9 of Claude - Rambu:
 *  - 8 Landscape - Aman (Horizontal rising GreenFill + bottom horizontal ruler + right Status & Trip Stats)
 *  - 9 Landscape - Alarm (Flashing Red + horizontal RedFill + yellow Over Limit Band + Senyapkan alarm button)
 *  - Plus Warning (Yellow) and GPS Lost (Slate) landscape states.
 */
@Composable
fun KecepatanLandscapeScreen(
    uiState: SpeedometerUiState,
    onSnoozeAlarm: () -> Unit,
    onUnsnoozeAlarm: () -> Unit,
    onToggleUnit: () -> Unit,
    onOpenAlarmTabInPortrait: () -> Unit,
    onGpsActionClick: () -> Unit,
    onSelectRightMode: (LandscapeRightMode) -> Unit = {},
    onToggleMapDarkTheme: () -> Unit = {},
    onLaunchGoogleMaps: () -> Unit = {},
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
        label = "landscapeSpeedLevel",
    )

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

    val fgColor = if (hasSpeed && isApproaching) RambuColors.Ink else RambuColors.White
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(canvasBg),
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

        // Background Canvas: Horizontal Left-to-Right Speed Level + Bottom Ruler
        Canvas(modifier = Modifier.fillMaxSize()) {
            // 1. Horizontal Speed Level fill from left edge to currentSpeedX
            if (hasSpeed && animatedDisplaySpeed > 0.2f) {
                drawRect(
                    color = levelFillColor,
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
            val signSize = 78.dp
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
                onClick = onOpenAlarmTabInPortrait,
                modifier = Modifier.offset { IntOffset(signX, signY) },
            )
        }

        // Foreground content above the bottom ruler (supports Split-Screen, Integrated Map, GMaps Dock, or Full Info)
        val isAndroidSplitScreenWindow = maxWidth < 540.dp
        val isMapOrDockMode = !isAndroidSplitScreenWindow && uiState.landscapeRightMode != LandscapeRightMode.CONTROLS_PANEL
        val (statusTitle, statusDetail) = resolveDrivingStatusCopy(uiState)

        if (isAndroidSplitScreenWindow) {
            val splitFontSp = (maxHeight.value * 0.40f).coerceIn(88f, 150f).sp
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 64.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                GpsStatusHeader(
                    uiState = uiState,
                    fgColor = fgColor,
                    onClick = onGpsActionClick,
                )

                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = if (hasSpeed) uiState.displaySpeed.toString() else "--",
                        style = TextStyle(
                            fontFamily = OverpassFontFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = splitFontSp,
                            lineHeight = splitFontSp,
                            letterSpacing = (-4).sp,
                            fontFeatureSettings = "tnum",
                            color = fgColor,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                        maxLines = 1,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = uiState.speedUnit.label,
                        fontFamily = OverpassFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 24.sp,
                        color = fgColor,
                        modifier = Modifier
                            .padding(bottom = 14.dp)
                            .clickable(onClick = onToggleUnit),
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
                    Text(
                        text = "$statusTitle • $statusDetail",
                        fontFamily = OverpassFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = fgColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        } else {
            val heroFontSp = if (isMapOrDockMode) {
                (maxHeight.value * 0.36f).coerceIn(86f, 144f).sp
            } else {
                (maxHeight.value * 0.54f).coerceIn(130f, 224f).sp
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 66.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Top Row: GPS Status on Left + Collapse/Map Switcher Pill on Right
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
                        fgColor = fgColor,
                        onSelectMode = onSelectRightMode,
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    // Left column: compacts to 37% when right side displays Map or Google Maps Dock
                    Column(
                        modifier = Modifier
                            .weight(if (isMapOrDockMode) 0.37f else 0.54f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        if (isMapOrDockMode) {
                            Text(
                                text = statusTitle,
                                fontFamily = OverpassFontFamily,
                                fontWeight = FontWeight.Black,
                                fontSize = 22.sp,
                                color = fgColor,
                                maxLines = 1,
                            )
                        } else {
                            Spacer(modifier = Modifier.height(2.dp))
                        }

                        Row(
                            verticalAlignment = Alignment.Bottom,
                            modifier = Modifier.padding(bottom = if (isMapOrDockMode) 2.dp else 8.dp),
                        ) {
                            Text(
                                text = if (hasSpeed) uiState.displaySpeed.toString() else "--",
                                style = TextStyle(
                                    fontFamily = OverpassFontFamily,
                                    fontWeight = FontWeight.Black,
                                    fontSize = heroFontSp,
                                    lineHeight = heroFontSp,
                                    letterSpacing = if (isMapOrDockMode) (-4).sp else (-6).sp,
                                    fontFeatureSettings = "tnum",
                                    color = fgColor,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                                maxLines = 1,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = uiState.speedUnit.label,
                                fontFamily = OverpassFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = if (isMapOrDockMode) 22.sp else 32.sp,
                                color = fgColor,
                                modifier = Modifier
                                    .padding(bottom = if (isMapOrDockMode) 12.dp else 22.dp)
                                    .clickable(onClick = onToggleUnit),
                            )
                        }

                        if (isMapOrDockMode && isOverspeed) {
                            MuteAlarmButton(
                                isSnoozed = uiState.isAlarmSnoozed,
                                onSnooze = onSnoozeAlarm,
                                onUnsnooze = onUnsnoozeAlarm,
                                compact = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    // Right column: Integrated Map, Google Maps Empty Dock, or Full Status & Trip Metrics
                    when (uiState.landscapeRightMode) {
                        LandscapeRightMode.INTEGRATED_MAP -> {
                            LiveGpsMapCard(
                                uiState = uiState,
                                onToggleDarkTheme = onToggleMapDarkTheme,
                                onLaunchGoogleMapsAdjacent = onLaunchGoogleMaps,
                                modifier = Modifier
                                    .weight(0.63f)
                                    .fillMaxHeight(),
                            )
                        }

                        LandscapeRightMode.GMAPS_DOCK -> {
                            GoogleMapsDockSlotCard(
                                isOverspeed = isOverspeed,
                                onLaunchGoogleMapsAdjacent = onLaunchGoogleMaps,
                                onSwitchToIntegratedMap = { onSelectRightMode(LandscapeRightMode.INTEGRATED_MAP) },
                                modifier = Modifier
                                    .weight(0.63f)
                                    .fillMaxHeight(),
                            )
                        }

                        LandscapeRightMode.CONTROLS_PANEL -> {
                            Column(
                                modifier = Modifier
                                    .weight(0.46f)
                                    .fillMaxHeight()
                                    .padding(top = 8.dp),
                                verticalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column {
                                    Text(
                                        text = statusTitle,
                                        fontFamily = OverpassFontFamily,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 36.sp,
                                        lineHeight = 40.sp,
                                        color = fgColor,
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = statusDetail,
                                        fontFamily = OverpassFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 19.sp,
                                        lineHeight = 25.sp,
                                        color = fgColor,
                                    )
                                }

                                if (isOverspeed) {
                                    MuteAlarmButton(
                                        isSnoozed = uiState.isAlarmSnoozed,
                                        onSnooze = onSnoozeAlarm,
                                        onUnsnooze = onUnsnoozeAlarm,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                } else {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        TripMetricItem(
                                            value = formatRambuDistance(uiState.displayTripDistance, uiState.speedUnit.distanceLabel),
                                            label = "Jarak",
                                            valueColor = fgColor,
                                            labelColor = fgColor.copy(alpha = 0.85f),
                                            modifier = Modifier.weight(1f),
                                        )
                                        TripMetricItem(
                                            value = "${uiState.displayAverageSpeed} ${uiState.speedUnit.label}",
                                            label = "Rata-rata",
                                            valueColor = fgColor,
                                            labelColor = fgColor.copy(alpha = 0.85f),
                                            modifier = Modifier.weight(1f),
                                        )
                                        TripMetricItem(
                                            value = "${uiState.displayMaxSpeed} ${uiState.speedUnit.label}",
                                            label = "Tertinggi",
                                            valueColor = fgColor,
                                            labelColor = fgColor.copy(alpha = 0.85f),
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
    }
}

@Composable
private fun RambuLandscapeModeSwitcher(
    selectedMode: LandscapeRightMode,
    fgColor: Color,
    onSelectMode: (LandscapeRightMode) -> Unit,
) {
    val options = listOf(
        LandscapeRightMode.INTEGRATED_MAP to "Peta Live",
        LandscapeRightMode.GMAPS_DOCK to "Slot GMaps",
        LandscapeRightMode.CONTROLS_PANEL to "Info Teks",
    )
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.Black.copy(alpha = 0.22f),
        border = BorderStroke(1.dp, fgColor.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            options.forEach { (mode, label) ->
                val active = selectedMode == mode
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (active) RambuColors.White else Color.Transparent)
                        .clickable(role = Role.Tab) { onSelectMode(mode) }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        fontFamily = OverpassFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp,
                        color = if (active) RambuColors.Ink else fgColor,
                    )
                }
            }
        }
    }
}

@Composable
private fun GpsStatusHeader(
    uiState: SpeedometerUiState,
    fgColor: Color,
    onClick: () -> Unit,
) {
    val (icon, text) = when {
        uiState.isSimulationMode -> Icons.Rounded.Science to "Simulasi kecepatan aktif"
        uiState.gpsStatus == GpsStatus.LOCKED -> {
            val acc = uiState.gpsAccuracyMeters?.let { ", ±${it.roundToInt()} m" } ?: ""
            Icons.Rounded.MyLocation to "GPS akurat$acc"
        }
        uiState.gpsStatus == GpsStatus.SEARCHING -> Icons.Rounded.GpsNotFixed to "Mencari sinyal GPS"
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
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = text,
            fontFamily = OverpassFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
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
            .height(if (compact) 46.dp else 84.dp)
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
private fun TripMetricItem(
    value: String,
    label: String,
    valueColor: Color,
    labelColor: Color,
    modifier: Modifier = Modifier,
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
                fontSize = 22.sp,
                fontFeatureSettings = "tnum",
                color = valueColor,
            ),
            maxLines = 1,
        )
        Text(
            text = label,
            fontFamily = OverpassFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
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
