package com.example.speedalert.ui.speedometer

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.speedalert.domain.OverspeedEvent
import com.example.speedalert.domain.SpeedCalculator
import com.example.speedalert.domain.SpeedSample
import com.example.speedalert.domain.SpeedUnit
import com.example.speedalert.ui.theme.OverpassFontFamily
import com.example.speedalert.ui.theme.RambuColors
import kotlin.math.roundToInt

/**
 * Screen 7: "7 Ringkasan Perjalanan" from Claude - Rambu.
 */
@Composable
fun PerjalananScreen(
    uiState: SpeedometerUiState,
    onSelectTab: (RambuTab) -> Unit,
    onResetTrip: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RambuColors.White),
    ) {
        // Upper Green Trip Field + Timeline Chart
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(RambuColors.Green)
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = formatRambuDateHeading(uiState.tripStartTimestampMs),
                    fontFamily = OverpassFontFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = 28.sp,
                    color = RambuColors.White,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(RambuColors.GreenFill)
                        .clickable(role = Role.Button, onClick = onResetTrip),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = "Reset perjalanan",
                        tint = RambuColors.White,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            val startClock = formatRambuClock(uiState.tripStartTimestampMs)
            val endClock = formatRambuClock(uiState.lastSampleTimestampMs)
            val distStr = formatRambuDistance(uiState.displayTripDistance, uiState.speedUnit.distanceLabel)
            Text(
                text = "$startClock sampai $endClock, $distStr",
                fontFamily = OverpassFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                color = RambuColors.White,
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "${uiState.overspeedCount} kali lewat batas",
                fontFamily = OverpassFontFamily,
                fontWeight = FontWeight.Black,
                fontSize = 38.sp,
                lineHeight = 42.sp,
                letterSpacing = (-0.5).sp,
                color = RambuColors.White,
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Total ${formatRambuDurationLong(uiState.totalOverspeedSeconds)} di atas ${uiState.displaySpeedLimit} ${uiState.speedUnit.label}",
                fontFamily = OverpassFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                color = RambuColors.White,
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Speed Area Chart with yellow overspeed peaks & mini RambuLimitSign
            TripSpeedTimelineChart(
                samples = uiState.speedSamples,
                speedLimitKmh = uiState.speedLimitKmh,
                displaySpeedLimit = uiState.displaySpeedLimit,
                unit = uiState.speedUnit,
                startClock = startClock,
                endClock = endClock,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(178.dp),
            )
        }

        // Middle White Over-Limit Events List
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            if (uiState.overspeedEvents.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 36.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (uiState.isOverspeeding) {
                            "Sedang melewati batas kecepatan — rincian akan tercatat saat kembali di bawah batas."
                        } else {
                            "Belum ada pelanggaran batas kecepatan pada perjalanan ini."
                        },
                        fontFamily = OverpassFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        lineHeight = 22.sp,
                        color = RambuColors.Muted,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                uiState.overspeedEvents.forEach { event ->
                    OverspeedEventRow(
                        event = event,
                        unit = uiState.speedUnit,
                    )
                }
            }
        }

        // Bottom Summary Strip (Durasi | Rata-rata | Tertinggi) on RambuSurface
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp)
                .background(RambuColors.Surface)
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val durationLabel = if (uiState.tripDurationMinutes <= 0) {
                "< 1 menit"
            } else {
                "${uiState.tripDurationMinutes} menit"
            }
            SummaryFooterStat(
                value = durationLabel,
                label = "Durasi",
                modifier = Modifier.weight(1f),
            )
            SummaryFooterStat(
                value = "${uiState.displayAverageSpeed} ${uiState.speedUnit.label}",
                label = "Rata-rata",
                modifier = Modifier.weight(1f),
            )
            SummaryFooterStat(
                value = "${uiState.displayMaxSpeed} ${uiState.speedUnit.label}",
                label = "Tertinggi",
                modifier = Modifier.weight(1f),
            )
        }

        RambuTabBar(
            selectedTab = uiState.selectedTab,
            onSelectTab = onSelectTab,
        )
    }
}

@Composable
private fun TripSpeedTimelineChart(
    samples: List<SpeedSample>,
    speedLimitKmh: Int,
    displaySpeedLimit: Int,
    unit: SpeedUnit,
    startClock: String,
    endClock: String,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val hasGpsGap = samples.any { it.speedKmh == null }

    Column(modifier = modifier) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            val widthPx = with(density) { maxWidth.toPx() }
            val heightPx = with(density) { maxHeight.toPx() }
            val signDiameter = 44.dp
            val signPx = with(density) { signDiameter.toPx() }
            val chartRightPx = (widthPx - signPx - with(density) { 8.dp.toPx() }).coerceAtLeast(60f)

            val maxSampleKmh = samples.mapNotNull { it.speedKmh }.maxOrNull() ?: 0f
            val chartMaxKmh = maxOf(speedLimitKmh * 1.45f, maxSampleKmh * 1.15f, 80f)
            val topHeadroomPx = with(density) { 22.dp.toPx() }
            val baselineY = heightPx - with(density) { 4.dp.toPx() }
            val usableH = (baselineY - topHeadroomPx).coerceAtLeast(20f)

            fun kmhToY(kmh: Float): Float {
                val frac = (kmh / chartMaxKmh).coerceIn(0f, 1f)
                return baselineY - frac * usableH
            }

            val limitY = kmhToY(speedLimitKmh.toFloat())

            Canvas(modifier = Modifier.fillMaxSize()) {
                // Build contiguous non-null speed segments
                if (samples.size >= 2) {
                    val totalPoints = samples.size
                    fun indexToX(idx: Int): Float {
                        return (idx.toFloat() / (totalPoints - 1).coerceAtLeast(1).toFloat()) * chartRightPx
                    }

                    var segStart = -1
                    val segments = mutableListOf<IntRange>()
                    samples.forEachIndexed { index, sample ->
                        if (sample.speedKmh != null) {
                            if (segStart == -1) segStart = index
                        } else if (segStart != -1) {
                            if (index - 1 >= segStart) segments.add(segStart..(index - 1))
                            segStart = -1
                        }
                    }
                    if (segStart != -1) segments.add(segStart..samples.lastIndex)

                    val peaks = mutableListOf<Triple<Float, Float, Int>>() // (x, y, displayPeak)

                    for (range in segments) {
                        val areaPath = Path()
                        val firstX = indexToX(range.first)
                        val lastX = if (range.first == range.last) (firstX + 6.dp.toPx()).coerceAtMost(chartRightPx) else indexToX(range.last)

                        areaPath.moveTo(firstX, baselineY)
                        var currentExcursionPeakKmh = 0f
                        var currentExcursionX = 0f
                        var currentExcursionY = 0f

                        for (i in range) {
                            val kmh = samples[i].speedKmh ?: 0f
                            val x = if (range.first == range.last) (firstX + lastX) / 2f else indexToX(i)
                            val y = kmhToY(kmh)
                            areaPath.lineTo(x, y)

                            if (kmh >= speedLimitKmh.toFloat()) {
                                if (kmh > currentExcursionPeakKmh) {
                                    currentExcursionPeakKmh = kmh
                                    currentExcursionX = x
                                    currentExcursionY = y
                                }
                            } else if (currentExcursionPeakKmh > 0f) {
                                val disp = SpeedCalculator.convertFromKmh(currentExcursionPeakKmh, unit).roundToInt()
                                peaks.add(Triple(currentExcursionX, currentExcursionY, disp))
                                currentExcursionPeakKmh = 0f
                            }
                        }
                        if (currentExcursionPeakKmh > 0f) {
                            val disp = SpeedCalculator.convertFromKmh(currentExcursionPeakKmh, unit).roundToInt()
                            peaks.add(Triple(currentExcursionX, currentExcursionY, disp))
                        }

                        if (range.first == range.last) {
                            val onlyY = kmhToY(samples[range.first].speedKmh ?: 0f)
                            areaPath.lineTo(lastX, onlyY)
                        }
                        areaPath.lineTo(lastX, baselineY)
                        areaPath.close()

                        // Draw green area below limitLine
                        clipRect(left = 0f, top = limitY, right = chartRightPx, bottom = baselineY) {
                            drawPath(path = areaPath, color = RambuColors.ChartArea)
                        }
                        // Draw yellow overspeed peak area above limitLine
                        clipRect(left = 0f, top = 0f, right = chartRightPx, bottom = limitY) {
                            drawPath(path = areaPath, color = RambuColors.YellowFill)
                        }
                    }

                    // Draw peak value labels above up to top 3 overspeed peaks
                    peaks.sortedByDescending { it.third }.take(3).forEach { (px, py, peakVal) ->
                        val measured = textMeasurer.measure(
                            text = peakVal.toString(),
                            style = TextStyle(
                                fontFamily = OverpassFontFamily,
                                fontWeight = FontWeight.Black,
                                fontSize = 15.sp,
                                color = RambuColors.White,
                                fontFeatureSettings = "tnum",
                            ),
                        )
                        drawText(
                            textLayoutResult = measured,
                            topLeft = Offset(
                                x = (px - measured.size.width / 2f).coerceIn(0f, (chartRightPx - measured.size.width).coerceAtLeast(0f)),
                                y = (py - measured.size.height - 2.dp.toPx()).coerceAtLeast(0f),
                            ),
                        )
                    }
                }

                // Horizontal white Limit Line spanning to the mini Limit Sign
                drawRect(
                    color = RambuColors.White,
                    topLeft = Offset(0f, limitY - 1.dp.toPx()),
                    size = androidx.compose.ui.geometry.Size(size.width - signPx / 2f, 2.dp.toPx()),
                )

                // Bottom white Chart Baseline
                drawRect(
                    color = RambuColors.White,
                    topLeft = Offset(0f, baselineY - 1.dp.toPx()),
                    size = androidx.compose.ui.geometry.Size(chartRightPx, 2.dp.toPx()),
                )
            }

            // Mini RambuLimitSign on the right end of Limit Line
            val signY = (limitY - signPx / 2f)
                .coerceIn(0f, (heightPx - signPx).coerceAtLeast(0f))
                .roundToInt()
            val signX = (widthPx - signPx).roundToInt()

            RambuLimitSign(
                limitValue = displaySpeedLimit,
                outerSize = signDiameter,
                modifier = Modifier.offset { IntOffset(signX, signY) },
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 52.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = startClock,
                fontFamily = OverpassFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = RambuColors.White,
            )
            if (hasGpsGap) {
                Text(
                    text = "GPS hilang",
                    fontFamily = OverpassFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = RambuColors.White,
                )
            }
            Text(
                text = endClock,
                fontFamily = OverpassFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = RambuColors.White,
            )
        }
    }
}

@Composable
private fun OverspeedEventRow(
    event: OverspeedEvent,
    unit: SpeedUnit,
) {
    val peakDisplay = SpeedCalculator.convertFromKmh(event.peakSpeedKmh.toFloat(), unit).roundToInt()
    val limitDisplay = SpeedCalculator.convertFromKmh(event.limitKmh.toFloat(), unit).roundToInt()
    val excessDisplay = (peakDisplay - limitDisplay).coerceAtLeast(1)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(76.dp)
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = peakDisplay.toString(),
                style = TextStyle(
                    fontFamily = OverpassFontFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = 36.sp,
                    fontFeatureSettings = "tnum",
                    color = RambuColors.RedFill,
                ),
                modifier = Modifier.width(56.dp),
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "Lewat $excessDisplay ${unit.label}",
                    fontFamily = OverpassFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    color = RambuColors.Ink,
                )
                Text(
                    text = "Selama ${formatRambuDurationLong(event.durationSeconds)}",
                    fontFamily = OverpassFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 15.sp,
                    color = RambuColors.Muted,
                )
            }

            Text(
                text = formatRambuClock(event.startTimestampMs),
                style = TextStyle(
                    fontFamily = OverpassFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    fontFeatureSettings = "tnum",
                    color = RambuColors.Ink,
                ),
            )
        }
        HorizontalDivider(thickness = 1.dp, color = RambuColors.Line)
    }
}

@Composable
private fun SummaryFooterStat(
    value: String,
    label: String,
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
                fontSize = 21.sp,
                fontFeatureSettings = "tnum",
                color = RambuColors.Ink,
            ),
            maxLines = 1,
        )
        Text(
            text = label,
            fontFamily = OverpassFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            color = RambuColors.Muted,
            maxLines = 1,
        )
    }
}
