package com.example.speedalert.ui.speedometer

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.speedalert.domain.SpeedUnit
import com.example.speedalert.ui.theme.CockpitColors
import com.example.speedalert.ui.theme.InstrumentSansFontFamily
import com.example.speedalert.ui.theme.JostFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val GAUGE_START_ANGLE = 150f
private const val GAUGE_SWEEP_ANGLE = 240f

@Composable
fun SpeedometerGauge(
    speedKmh: Float,
    displaySpeed: Int,
    speedLimitKmh: Int,
    displaySpeedLimit: Int,
    unit: SpeedUnit,
    isLimitEnabled: Boolean,
    isOverspeeding: Boolean,
    isApproachingLimit: Boolean,
    showInnerDashedRing: Boolean = false,
    compact: Boolean = false,
    onUnitClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val maxScaleKmh = if (speedKmh > 175f || speedLimitKmh > 175) 240f else 180f

    val animatedSpeed by animateFloatAsState(
        targetValue = speedKmh.coerceIn(0f, maxScaleKmh),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "gaugeSpeedSweep",
    )

    val speedTextColor by animateColorAsState(
        targetValue = when {
            isOverspeeding -> CockpitColors.OnCrimson
            isApproachingLimit -> CockpitColors.AlertYellow
            else -> CockpitColors.OnBackground
        },
        animationSpec = tween(120),
        label = "speedTextColor",
    )

    BoxWithConstraints(
        modifier = modifier.aspectRatio(340f / 300f),
        contentAlignment = Alignment.Center,
    ) {
        val scaleFactor = (minOf(maxWidth.value, maxHeight.value) / 280f).coerceIn(0.72f, 1.15f)
        val heroFontSize = (if (compact) 74f else 92f) * scaleFactor

        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = (18.dp.toPx() * scaleFactor).coerceIn(12.dp.toPx(), 20.dp.toPx())
            val overspeedStrokePx = (20.dp.toPx() * scaleFactor).coerceIn(14.dp.toPx(), 22.dp.toPx())
            val pad = overspeedStrokePx / 2f + 12.dp.toPx() * scaleFactor
            val diameter = minOf(size.width - pad * 2f, size.height * 1.12f - pad * 2f).coerceAtLeast(80f)
            val center = Offset(
                x = size.width / 2f,
                y = size.height * (166f / 300f),
            )
            val radius = diameter / 2f
            val topLeft = Offset(center.x - radius, center.y - radius)
            val arcSize = Size(diameter, diameter)

            // Subtle inner instrument cluster dashed ring (featured in landscape cockpit)
            if (showInnerDashedRing) {
                drawCircle(
                    color = if (isOverspeeding) {
                        CockpitColors.AlertYellow.copy(alpha = 0.35f)
                    } else {
                        CockpitColors.Outline.copy(alpha = 0.65f)
                    },
                    radius = radius * (108f / 134f),
                    center = center,
                    style = Stroke(
                        width = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 6.dp.toPx())),
                    ),
                )
            }

            // 1. Background 240-degree track
            drawArc(
                color = if (isOverspeeding) {
                    CockpitColors.DarkRedTrack.copy(alpha = 0.70f)
                } else {
                    CockpitColors.SurfaceContainer
                },
                startAngle = GAUGE_START_ANGLE,
                sweepAngle = GAUGE_SWEEP_ANGLE,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )

            // 2. Danger zone shading past configured speed limit (normal & approaching states)
            if (!isOverspeeding && isLimitEnabled && speedLimitKmh > 0) {
                val limitFraction = (speedLimitKmh / maxScaleKmh).coerceIn(0f, 1f)
                val dangerStart = GAUGE_START_ANGLE + limitFraction * GAUGE_SWEEP_ANGLE
                val dangerSweep = (1f - limitFraction) * GAUGE_SWEEP_ANGLE
                if (dangerSweep > 0.5f) {
                    drawArc(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                CockpitColors.Secondary.copy(alpha = 0.35f),
                                CockpitColors.CrimsonVivid.copy(alpha = 0.45f),
                                CockpitColors.Error.copy(alpha = 0.55f),
                            ),
                            start = Offset(topLeft.x, topLeft.y),
                            end = Offset(topLeft.x + diameter, topLeft.y + diameter),
                        ),
                        startAngle = dangerStart,
                        sweepAngle = dangerSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round),
                    )
                }
            }

            // 3. Radial tick marks (0..maxScale every 10% step)
            val tickCount = 10
            val limitTickIdx = if (isLimitEnabled && speedLimitKmh > 0) {
                ((speedLimitKmh / maxScaleKmh) * tickCount).toInt().coerceIn(0, tickCount)
            } else {
                -1
            }
            for (i in 0..tickCount) {
                val fraction = i.toFloat() / tickCount.toFloat()
                val angleRad = (GAUGE_START_ANGLE + fraction * GAUGE_SWEEP_ANGLE) * (PI / 180.0)
                val isMajor = i % 2 == 0
                val isLimitTick = i == limitTickIdx

                val outerR = radius - strokePx * 0.78f
                val innerR = outerR - (if (isMajor || isLimitTick) 12.dp.toPx() else 9.dp.toPx()) * scaleFactor

                val p1 = Offset(
                    x = center.x + (outerR * cos(angleRad)).toFloat(),
                    y = center.y + (outerR * sin(angleRad)).toFloat(),
                )
                val p2 = Offset(
                    x = center.x + (innerR * cos(angleRad)).toFloat(),
                    y = center.y + (innerR * sin(angleRad)).toFloat(),
                )

                val tickColor = when {
                    isLimitTick && isOverspeeding -> CockpitColors.AlertYellow
                    isLimitTick -> CockpitColors.CrimsonVivid
                    isOverspeeding && isMajor -> Color.White
                    isOverspeeding -> Color(0xFFFCA5A5).copy(alpha = 0.6f)
                    isMajor -> CockpitColors.OnSurfaceVariant
                    else -> CockpitColors.OutlineVariant
                }
                val tickWidth = when {
                    isLimitTick -> 3.dp.toPx()
                    isMajor -> 2.5.dp.toPx()
                    else -> 2.dp.toPx()
                }
                drawLine(
                    color = tickColor,
                    start = p1,
                    end = p2,
                    strokeWidth = tickWidth,
                    cap = StrokeCap.Round,
                )
            }

            // 4. Glowing active progress arc
            val speedSweep = (animatedSpeed / maxScaleKmh).coerceIn(0f, 1f) * GAUGE_SWEEP_ANGLE
            if (speedSweep > 0.5f) {
                val glowColor = when {
                    isOverspeeding -> CockpitColors.AlertYellow
                    isApproachingLimit -> CockpitColors.Secondary
                    else -> CockpitColors.Primary
                }
                // Soft outer neon halo glow matching Stitch SVG feGaussianBlur
                drawArc(
                    color = glowColor.copy(alpha = if (isOverspeeding) 0.32f else 0.24f),
                    startAngle = GAUGE_START_ANGLE,
                    sweepAngle = speedSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(
                        width = (if (isOverspeeding) overspeedStrokePx else strokePx) + 10.dp.toPx() * scaleFactor,
                        cap = StrokeCap.Round,
                    ),
                )

                if (isOverspeeding) {
                    drawArc(
                        brush = Brush.linearGradient(
                            colors = listOf(Color.White, CockpitColors.AlertYellow, Color.White),
                            start = Offset(topLeft.x, topLeft.y + diameter),
                            end = Offset(topLeft.x + diameter, topLeft.y),
                        ),
                        startAngle = GAUGE_START_ANGLE,
                        sweepAngle = speedSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = overspeedStrokePx, cap = StrokeCap.Round),
                    )
                } else {
                    drawArc(
                        color = if (isApproachingLimit) CockpitColors.Secondary else CockpitColors.Primary,
                        startAngle = GAUGE_START_ANGLE,
                        sweepAngle = speedSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round),
                    )
                }
            }

            // 5. Stitch circular limit marker pin directly on the arc
            if (isLimitEnabled && speedLimitKmh > 0) {
                val limitFraction = (speedLimitKmh / maxScaleKmh).coerceIn(0f, 1f)
                val limitAngleRad = (GAUGE_START_ANGLE + limitFraction * GAUGE_SWEEP_ANGLE) * (PI / 180.0)
                val pinCenter = Offset(
                    x = center.x + (radius * cos(limitAngleRad)).toFloat(),
                    y = center.y + (radius * sin(limitAngleRad)).toFloat(),
                )
                val outerRadius = (if (isOverspeeding) 10.dp.toPx() else 9.dp.toPx()) * scaleFactor
                val ringWidth = 3.dp.toPx() * scaleFactor
                val innerDotRadius = (if (isOverspeeding) 3.5.dp.toPx() else 3.dp.toPx()) * scaleFactor

                drawCircle(
                    color = if (isOverspeeding) CockpitColors.AlertYellow else CockpitColors.CrimsonVivid,
                    radius = outerRadius,
                    center = pinCenter,
                )
                drawCircle(
                    color = if (isOverspeeding) CockpitColors.DarkRedTrack else CockpitColors.Background,
                    radius = outerRadius,
                    center = pinCenter,
                    style = Stroke(width = ringWidth),
                )
                drawCircle(
                    color = if (isOverspeeding) CockpitColors.DarkRedTrack else Color.White,
                    radius = innerDotRadius,
                    center = pinCenter,
                )
            }
        }

        // Center readout inside the arc
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp),
            modifier = Modifier.padding(top = if (compact) 14.dp else 22.dp),
        ) {
            Text(
                text = displaySpeed.toString(),
                style = TextStyle(
                    fontFamily = JostFontFamily,
                    fontSize = heroFontSize.sp,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = (heroFontSize * 0.96f).sp,
                    letterSpacing = (-2).sp,
                    fontFeatureSettings = "tnum",
                    color = speedTextColor,
                ),
            )

            // Tappable unit pill (KM/H or MPH)
            Surface(
                shape = CircleShape,
                color = if (isOverspeeding) {
                    CockpitColors.ErrorContainer.copy(alpha = 0.85f)
                } else {
                    CockpitColors.SurfaceContainer
                },
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isOverspeeding) {
                        CockpitColors.OnCrimson.copy(alpha = 0.30f)
                    } else {
                        CockpitColors.OutlineVariant
                    },
                ),
                modifier = Modifier
                    .height(if (compact) 30.dp else 36.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onUnitClick),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = if (compact) 12.dp else 16.dp),
                ) {
                    Text(
                        text = unit.label.uppercase(),
                        fontFamily = InstrumentSansFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        letterSpacing = 1.2.sp,
                        color = if (isOverspeeding) CockpitColors.AlertYellow else CockpitColors.Primary,
                    )
                }
            }

            // Speed-limit status badge pill
            Surface(
                shape = CircleShape,
                color = when {
                    !isLimitEnabled -> CockpitColors.Surface.copy(alpha = 0.7f)
                    isOverspeeding -> CockpitColors.AlertYellow
                    else -> CockpitColors.Surface
                },
                border = if (!isOverspeeding) {
                    BorderStroke(1.dp, CockpitColors.Outline)
                } else {
                    null
                },
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(
                        horizontal = 12.dp,
                        vertical = if (compact) 4.dp else 5.dp,
                    ),
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    !isLimitEnabled -> CockpitColors.OnSurfaceVariant
                                    isOverspeeding -> CockpitColors.Error
                                    else -> CockpitColors.CrimsonVivid
                                }
                            ),
                    )
                    Text(
                        text = if (isLimitEnabled) {
                            "Batas: $displaySpeedLimit ${unit.label}"
                        } else {
                            "Batas Nonaktif"
                        },
                        style = TextStyle(
                            fontFamily = InstrumentSansFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            letterSpacing = 0.3.sp,
                            fontFeatureSettings = "tnum",
                            color = when {
                                !isLimitEnabled -> CockpitColors.OnSurfaceVariant
                                isOverspeeding -> CockpitColors.OnAlertYellow
                                else -> CockpitColors.OnSurface
                            },
                        ),
                    )
                }
            }
        }
    }
}
