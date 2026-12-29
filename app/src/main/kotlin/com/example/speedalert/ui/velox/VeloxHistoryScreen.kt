package com.example.speedalert.ui.velox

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
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.speedalert.domain.OverspeedEvent
import com.example.speedalert.domain.SpeedCalculator
import com.example.speedalert.domain.SpeedSample
import com.example.speedalert.domain.SpeedUnit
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

/**
 * Portrait Screen 04 ("04 - Riwayat & Log Pelanggaran") of Page 1.
 */
@Composable
fun VeloxHistoryPortraitScreen(
    uiState: SpeedometerUiState,
    onSelectTab: (RambuTab) -> Unit,
    onExportGpxClick: () -> Unit,
    onResetTripClick: () -> Unit,
) {
    val startClock = formatRambuClock(uiState.tripStartTimestampMs).replace('.', ':')
    val endClock = formatRambuClock(uiState.lastSampleTimestampMs).replace('.', ':')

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
            // Header Row + GPX Export & Reset buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Analisis Perjalanan",
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        color = VeloxColors.TextPrimary,
                    )
                    Text(
                        text = "Sesi Aktif • Hari ini, $startClock–$endClock",
                        fontFamily = DmSansFontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = 11.sp,
                        color = VeloxColors.TextSecondary,
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GpxExportPill(label = "GPX", onClick = onExportGpxClick)
                    ResetPillButton(onClick = onResetTripClick)
                }
            }

            // 3 Summary Tiles: TOTAL JARAK | KEPATUHAN | ALARM AKTIF
            HistorySummaryRow(uiState = uiState)

            // Speed Profile Chart Card
            VeloxSpeedProfileChartCard(
                uiState = uiState,
                chartHeightDp = 152,
                title = "Grafik Kecepatan",
            )

            // Alarm Events Log Section
            VeloxViolationEventsSection(uiState = uiState, compact = false)

            // Driving Score Strip
            VeloxDrivingScoreStrip(uiState = uiState)

            // Telemetry Footer Strip
            VeloxHistoryFooterStrip(uiState = uiState)
        }

        VeloxBottomTabBar(
            selectedTab = RambuTab.PERJALANAN,
            isAlarmState = false,
            onSelectTab = onSelectTab,
        )
    }
}

/**
 * Landscape Screen 08 ("08 - Landscape Riwayat & Grafik") of Page 1.
 */
@Composable
fun VeloxHistoryLandscapeScreen(
    uiState: SpeedometerUiState,
    nowMs: Long,
    onSelectTab: (RambuTab) -> Unit,
    onToggleLandscapeMenu: () -> Unit = {},
    onExportGpxClick: () -> Unit,
    onResetTripClick: () -> Unit,
) {
    val startClock = formatRambuClock(uiState.tripStartTimestampMs).replace('.', ':')
    val endClock = formatRambuClock(uiState.lastSampleTimestampMs).replace('.', ':')

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(VeloxColors.BgCanvas)
            .safeDrawingPadding(),
    ) {
        VeloxLandscapeNavRail(
            uiState = uiState,
            selectedTab = RambuTab.PERJALANAN,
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
            // Top Header Strip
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
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = "Analisis Perjalanan",
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = VeloxColors.TextPrimary,
                    )
                    Text(
                        text = "Hari ini, $startClock–$endClock",
                        fontFamily = DmSansFontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = 12.sp,
                        color = VeloxColors.TextSecondary,
                        maxLines = 1,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    GpxExportPill(label = "EKSPOR GPX", onClick = onExportGpxClick)
                    ResetPillButton(onClick = onResetTripClick)
                    Text(
                        text = formatRambuClock(nowMs).replace('.', ':'),
                        fontFamily = IbmPlexMonoFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = VeloxColors.TextPrimary,
                    )
                }
            }

            // 2-Column Analytics Split
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Left Column: 3 Summary Tiles + Wide Speed Chart
                Column(
                    modifier = Modifier
                        .weight(0.54f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HistorySummaryRow(uiState = uiState)
                    VeloxSpeedProfileChartCard(
                        uiState = uiState,
                        chartHeightDp = 172,
                        title = "Grafik Kecepatan",
                    )
                }

                // Right Column: Violation Log + Safe Score Card
                Column(
                    modifier = Modifier
                        .weight(0.46f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    VeloxViolationEventsSection(uiState = uiState, compact = true)
                    VeloxDrivingScoreStrip(uiState = uiState)
                    VeloxHistoryFooterStrip(uiState = uiState)
                }
            }
        }
    }
}

@Composable
private fun GpxExportPill(
    label: String,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = VeloxColors.BgSurface,
        border = BorderStroke(1.dp, VeloxColors.BorderStrong),
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.IosShare,
                contentDescription = "Ekspor GPX",
                tint = VeloxColors.AccentAmber,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = label,
                fontFamily = IbmPlexMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                color = VeloxColors.TextPrimary,
            )
        }
    }
}

@Composable
private fun ResetPillButton(onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = VeloxColors.BgSurface,
        border = BorderStroke(1.dp, VeloxColors.BorderSubtle),
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.RestartAlt,
                contentDescription = "Reset perjalanan",
                tint = VeloxColors.TextSecondary,
                modifier = Modifier.size(15.dp),
            )
        }
    }
}

@Composable
private fun HistorySummaryRow(uiState: SpeedometerUiState) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        VeloxTelemetryTile(
            label = "JARAK",
            value = formatVeloxDistanceDot(uiState.displayTripDistance),
            unit = uiState.speedUnit.distanceLabel,
            valueColor = VeloxColors.TextPrimary,
            modifier = Modifier.weight(1f),
        )
        VeloxTelemetryTile(
            label = "KEPATUHAN",
            value = uiState.compliancePercent.toString(),
            unit = "%",
            valueColor = if (uiState.compliancePercent >= 85) VeloxColors.StatusSafe else VeloxColors.AccentAmber,
            modifier = Modifier.weight(1f),
        )
        VeloxTelemetryTile(
            label = "ALARM",
            value = uiState.overspeedCount.toString(),
            unit = "kali",
            valueColor = if (uiState.overspeedCount > 0) VeloxColors.StatusDanger else VeloxColors.StatusSafe,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun VeloxSpeedProfileChartCard(
    uiState: SpeedometerUiState,
    chartHeightDp: Int,
    title: String,
) {
    val textMeasurer = rememberTextMeasurer()
    val startClock = formatRambuClock(uiState.tripStartTimestampMs).replace('.', ':')
    val midClock = formatRambuClock((uiState.tripStartTimestampMs + uiState.lastSampleTimestampMs) / 2).replace('.', ':')
    val endClock = formatRambuClock(uiState.lastSampleTimestampMs).replace('.', ':')

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = VeloxColors.BgSurface,
        border = BorderStroke(1.dp, VeloxColors.BorderSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Chart Header + Legend
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = VeloxColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(10.dp)
                                .height(2.dp)
                                .background(VeloxColors.AccentAmber),
                        )
                        Text(
                            text = "Batas ${uiState.displaySpeedLimit}",
                            fontFamily = IbmPlexMonoFontFamily,
                            fontSize = 9.sp,
                            color = VeloxColors.AccentAmber,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(VeloxColors.StatusDanger),
                        )
                        Text(
                            text = ">${uiState.displaySpeedLimit}",
                            fontFamily = IbmPlexMonoFontFamily,
                            fontSize = 9.sp,
                            color = VeloxColors.DangerRedLight,
                        )
                    }
                }
            }

            // Plot Canvas
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(chartHeightDp.dp),
            ) {
                val samples: List<SpeedSample> = uiState.speedSamples
                val maxSampleKmh = samples.mapNotNull { it.speedKmh }.maxOrNull() ?: 0f
                val maxAxisKmh = maxOf(120f, uiState.speedLimitKmh * 1.5f, maxSampleKmh * 1.15f)

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val leftAxisW = 28.dp.toPx()
                    val topPad = 14.dp.toPx()
                    val bottomPad = 20.dp.toPx()
                    val plotW = (size.width - leftAxisW - 4.dp.toPx()).coerceAtLeast(40f)
                    val plotH = (size.height - topPad - bottomPad).coerceAtLeast(30f)
                    val plotBottom = topPad + plotH

                    fun kmhToY(v: Float): Float {
                        val frac = (v / maxAxisKmh).coerceIn(0f, 1f)
                        return plotBottom - frac * plotH
                    }

                    val limitY = kmhToY(uiState.speedLimitKmh.toFloat())

                    // 1. Horizontal grid lines & Y-axis labels (0, 40, limit, max)
                    val yMarks = listOf(0, (maxAxisKmh / 3f).roundToInt(), uiState.speedLimitKmh, maxAxisKmh.roundToInt())
                        .distinct()
                        .sorted()

                    yMarks.forEach { kmhMark ->
                        val y = kmhToY(kmhMark.toFloat())
                        val isLimitMark = kmhMark == uiState.speedLimitKmh
                        drawLine(
                            color = if (isLimitMark) VeloxColors.AccentAmber else Color(0xFF1E2633),
                            start = Offset(leftAxisW, y),
                            end = Offset(leftAxisW + plotW, y),
                            strokeWidth = if (isLimitMark) 1.5.dp.toPx() else 1.dp.toPx(),
                        )
                        val disp = SpeedCalculator.convertFromKmh(kmhMark.toFloat(), uiState.speedUnit).roundToInt()
                        val measured = textMeasurer.measure(
                            text = disp.toString(),
                            style = TextStyle(
                                fontFamily = IbmPlexMonoFontFamily,
                                fontWeight = if (isLimitMark) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 9.sp,
                                color = if (isLimitMark) VeloxColors.AccentAmber else VeloxColors.TextMuted,
                            ),
                        )
                        drawText(
                            textLayoutResult = measured,
                            topLeft = Offset(
                                x = (leftAxisW - 6.dp.toPx() - measured.size.width).coerceAtLeast(0f),
                                y = y - measured.size.height / 2f,
                            ),
                        )
                    }

                    // 2. Danger ceiling tint above limitY
                    if (limitY > topPad) {
                        drawRect(
                            color = Color(0x14EF4444),
                            topLeft = Offset(leftAxisW, topPad),
                            size = Size(plotW, limitY - topPad),
                        )
                    }

                    // 3. Plot live speed curve + gradient fill + red overspeed peaks
                    val validPoints = samples.mapIndexedNotNull { index, s ->
                        s.speedKmh?.let { index to it }
                    }
                    if (validPoints.size >= 2) {
                        val totalCount = samples.size.coerceAtLeast(2)
                        fun idxToX(idx: Int): Float =
                            leftAxisW + (idx.toFloat() / (totalCount - 1).toFloat()) * plotW

                        val linePath = Path()
                        val areaPath = Path()
                        var peakKmh = 0f
                        var peakX = 0f
                        var peakY = 0f

                        validPoints.forEachIndexed { ptIdx, (sampleIdx, kmh) ->
                            val x = idxToX(sampleIdx)
                            val y = kmhToY(kmh)
                            if (ptIdx == 0) {
                                linePath.moveTo(x, y)
                                areaPath.moveTo(x, plotBottom)
                                areaPath.lineTo(x, y)
                            } else {
                                linePath.lineTo(x, y)
                                areaPath.lineTo(x, y)
                            }
                            if (kmh > peakKmh) {
                                peakKmh = kmh
                                peakX = x
                                peakY = y
                            }
                        }
                        areaPath.lineTo(idxToX(validPoints.last().first), plotBottom)
                        areaPath.close()

                        // Emerald gradient fill under curve
                        drawPath(
                            path = areaPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(Color(0x4410B981), Color(0x0010B981)),
                                startY = topPad,
                                endY = plotBottom,
                            ),
                        )

                        // Emerald curve below limit
                        clipRect(left = leftAxisW, top = limitY, right = leftAxisW + plotW, bottom = plotBottom + 4f) {
                            drawPath(
                                path = linePath,
                                color = VeloxColors.StatusSafe,
                                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                            )
                        }

                        // Red curve above limit
                        clipRect(left = leftAxisW, top = 0f, right = leftAxisW + plotW, bottom = limitY) {
                            drawPath(
                                path = linePath,
                                color = VeloxColors.StatusDanger,
                                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                            )
                        }

                        // Peak dot + callout pill if overspeed occurred
                        if (peakKmh >= uiState.speedLimitKmh.toFloat()) {
                            drawCircle(
                                color = Color.White,
                                radius = 5.5.dp.toPx(),
                                center = Offset(peakX, peakY),
                            )
                            drawCircle(
                                color = VeloxColors.StatusDanger,
                                radius = 4.dp.toPx(),
                                center = Offset(peakX, peakY),
                            )

                            val peakDisp = SpeedCalculator.convertFromKmh(peakKmh, uiState.speedUnit).roundToInt()
                            val calloutText = "$peakDisp ${uiState.speedUnit.label}"
                            val measured = textMeasurer.measure(
                                text = calloutText,
                                style = TextStyle(
                                    fontFamily = IbmPlexMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp,
                                    color = Color.White,
                                ),
                            )
                            val pillW = measured.size.width + 10.dp.toPx()
                            val pillH = measured.size.height + 4.dp.toPx()
                            val pillX = (peakX - pillW / 2f).coerceIn(leftAxisW, (leftAxisW + plotW - pillW).coerceAtLeast(leftAxisW))
                            val pillY = (peakY - pillH - 7.dp.toPx()).coerceAtLeast(0f)
                            drawRoundRect(
                                color = VeloxColors.StatusDanger,
                                topLeft = Offset(pillX, pillY),
                                size = Size(pillW, pillH),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                            )
                            drawText(
                                textLayoutResult = measured,
                                topLeft = Offset(pillX + 5.dp.toPx(), pillY + 2.dp.toPx()),
                            )
                        }
                    }

                    // 4. X-axis time labels
                    val xLabels = listOf(leftAxisW to startClock, leftAxisW + plotW / 2f to midClock, leftAxisW + plotW to endClock)
                    xLabels.forEachIndexed { idx, (tx, clockStr) ->
                        val measured = textMeasurer.measure(
                            text = clockStr,
                            style = TextStyle(
                                fontFamily = IbmPlexMonoFontFamily,
                                fontSize = 9.sp,
                                color = VeloxColors.TextMuted,
                            ),
                        )
                        val offsetX = when (idx) {
                            0 -> tx
                            xLabels.lastIndex -> tx - measured.size.width
                            else -> tx - measured.size.width / 2f
                        }
                        drawText(
                            textLayoutResult = measured,
                            topLeft = Offset(offsetX, plotBottom + 4.dp.toPx()),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VeloxViolationEventsSection(
    uiState: SpeedometerUiState,
    compact: Boolean,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "CATATAN ALARM (${uiState.overspeedEvents.size})",
                fontFamily = IbmPlexMonoFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 10.sp,
                letterSpacing = 0.6.sp,
                color = VeloxColors.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
            )
            Text(
                text = "Batas: ${uiState.displaySpeedLimit} ${uiState.speedUnit.label}",
                fontFamily = IbmPlexMonoFontFamily,
                fontSize = 10.sp,
                color = VeloxColors.AccentAmber,
            )
        }

        if (uiState.overspeedEvents.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = VeloxColors.BgSurface,
                border = BorderStroke(1.dp, VeloxColors.BorderSubtle),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Belum ada pelanggaran batas kecepatan yang terekam pada sesi ini.",
                    fontFamily = DmSansFontFamily,
                    fontSize = 12.sp,
                    color = VeloxColors.TextSecondary,
                    modifier = Modifier.padding(14.dp),
                )
            }
        } else {
            uiState.overspeedEvents.forEachIndexed { index, event ->
                ViolationEventCard(
                    event = event,
                    unit = uiState.speedUnit,
                    isSevere = index == 0 || event.excessKmh >= 10,
                    compact = compact,
                )
            }
        }
    }
}

@Composable
private fun ViolationEventCard(
    event: OverspeedEvent,
    unit: SpeedUnit,
    isSevere: Boolean,
    compact: Boolean,
) {
    val peakDisp = SpeedCalculator.convertFromKmh(event.peakSpeedKmh.toFloat(), unit).roundToInt()
    val limDisp = SpeedCalculator.convertFromKmh(event.limitKmh.toFloat(), unit).roundToInt()
    val deltaDisp = (peakDisp - limDisp).coerceAtLeast(1)
    val clockStr = formatRambuClock(event.startTimestampMs).replace('.', ':')
    val locText = if (event.latitude != null && event.longitude != null) {
        String.format(Locale.US, "GPS %.4f, %.4f", event.latitude, event.longitude)
    } else {
        "Sesi Berkendara GPS"
    }
    val actionNote = if (event.wasSnoozedManually) "Diredam manual" else "Turun otomatis"

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = VeloxColors.BgSurface,
        border = BorderStroke(
            1.dp,
            if (isSevere) VeloxColors.BorderAlarm else VeloxColors.BorderSubtle,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                if (!compact) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSevere) VeloxColors.StatusDangerSoft else VeloxColors.AccentAmberSoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (isSevere) Icons.Rounded.Warning else Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = if (isSevere) VeloxColors.StatusDanger else VeloxColors.AccentAmber,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Column {
                    Text(
                        text = locText,
                        fontFamily = DmSansFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = VeloxColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "$clockStr • ${event.durationSeconds} dtk • $actionNote",
                        fontFamily = DmSansFontFamily,
                        fontSize = 10.sp,
                        color = VeloxColors.TextSecondary,
                        maxLines = 1,
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "$peakDisp ${unit.label}",
                    fontFamily = ChakraPetchFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = if (isSevere) VeloxColors.DangerRedLight else VeloxColors.AccentAmber,
                )
                Text(
                    text = "+$deltaDisp ${unit.label}",
                    fontFamily = IbmPlexMonoFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.sp,
                    color = if (isSevere) VeloxColors.StatusDanger else VeloxColors.TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun VeloxDrivingScoreStrip(uiState: SpeedometerUiState) {
    val grade = when {
        uiState.compliancePercent >= 95 -> "Sangat Baik"
        uiState.compliancePercent >= 80 -> "Baik"
        else -> "Perlu Waspada"
    }
    val safeMinutes = ((uiState.tripElapsedSeconds - uiState.totalOverspeedSeconds).coerceAtLeast(0)) / 60.0

    Surface(
        shape = RoundedCornerShape(13.dp),
        color = VeloxColors.StatusSafeSoft,
        border = BorderStroke(1.dp, VeloxColors.StatusSafeBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.VerifiedUser,
                contentDescription = null,
                tint = VeloxColors.StatusSafe,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = "Skor Aman Berkendara: $grade (${String.format(Locale.US, "%.1f", safeMinutes)} mnt di bawah batas)",
                fontFamily = DmSansFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                color = VeloxColors.StatusSafe,
            )
        }
    }
}

@Composable
private fun VeloxHistoryFooterStrip(uiState: SpeedometerUiState) {
    val elevText = uiState.altitudeMeters?.let { "ELEV ${it.roundToInt()} M" } ?: "ELEV -- M"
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
                text = "AVG ${uiState.displayAverageSpeed} ${uiState.speedUnit.label.uppercase()} • ${uiState.tripDurationMinutes} MNT",
                fontFamily = IbmPlexMonoFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 10.sp,
                color = VeloxColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
            )
            Text(
                text = elevText,
                fontFamily = IbmPlexMonoFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 10.sp,
                color = VeloxColors.TextMuted,
            )
        }
    }
}
