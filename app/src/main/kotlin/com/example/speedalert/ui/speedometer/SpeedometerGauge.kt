package com.example.speedalert.ui.speedometer

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.speedalert.domain.SpeedUnit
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
    onUnitClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val maxScaleKmh = if (speedKmh > 170f || speedLimitKmh > 170) 240f else 180f

    val animatedSpeed by animateFloatAsState(
        targetValue = speedKmh.coerceIn(0f, maxScaleKmh),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "speedSweep",
    )

    val activeArcColor by animateColorAsState(
        targetValue = when {
            isOverspeeding -> Color(0xFFFFFFFF)
            isApproachingLimit -> Color(0xFFF59E0B)
            else -> Color(0xFF38BDF8)
        },
        animationSpec = tween(220),
        label = "arcColor",
    )

    val speedTextColor by animateColorAsState(
        targetValue = when {
            isOverspeeding -> Color.White
            isApproachingLimit -> Color(0xFFFDE68A)
            else -> Color(0xFFF8FAFC)
        },
        animationSpec = tween(220),
        label = "speedTextColor",
    )

    Box(
        modifier = modifier
            .fillMaxWidth(0.88f)
            .aspectRatio(1.05f),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 22.dp.toPx()
            val inset = strokeWidth / 2f + 16.dp.toPx()
            val arcDiameter = minOf(size.width, size.height) - inset * 2f
            val topLeft = Offset(
                x = (size.width - arcDiameter) / 2f,
                y = (size.height - arcDiameter) / 2f + 8.dp.toPx(),
            )
            val arcSize = Size(arcDiameter, arcDiameter)
            val center = Offset(topLeft.x + arcDiameter / 2f, topLeft.y + arcDiameter / 2f)
            val radius = arcDiameter / 2f

            // Background track arc
            drawArc(
                color = if (isOverspeeding) Color.White.copy(alpha = 0.25f) else Color(0xFF1E293B),
                startAngle = GAUGE_START_ANGLE,
                sweepAngle = GAUGE_SWEEP_ANGLE,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )

            // Danger zone shading past speed limit on the track
            if (isLimitEnabled && speedLimitKmh > 0) {
                val limitFraction = (speedLimitKmh / maxScaleKmh).coerceIn(0f, 1f)
                val dangerStart = GAUGE_START_ANGLE + limitFraction * GAUGE_SWEEP_ANGLE
                val dangerSweep = (1f - limitFraction) * GAUGE_SWEEP_ANGLE
                if (dangerSweep > 0f) {
                    drawArc(
                        color = if (isOverspeeding) {
                            Color(0xFFFFD54F).copy(alpha = 0.45f)
                        } else {
                            Color(0xFFEF4444).copy(alpha = 0.24f)
                        },
                        startAngle = dangerStart,
                        sweepAngle = dangerSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
                    )
                }
            }

            // Major and minor ticks inside the arc
            val majorCount = 9
            val minorPerMajor = 2
            val totalTicks = majorCount * minorPerMajor
            for (i in 0..totalTicks) {
                val fraction = i.toFloat() / totalTicks.toFloat()
                val angleDeg = GAUGE_START_ANGLE + fraction * GAUGE_SWEEP_ANGLE
                val angleRad = angleDeg * (PI / 180.0)
                val isMajor = i % minorPerMajor == 0

                val outerR = radius - strokeWidth / 2f - 8.dp.toPx()
                val innerR = outerR - if (isMajor) 12.dp.toPx() else 6.dp.toPx()

                val startPt = Offset(
                    x = center.x + (outerR * cos(angleRad)).toFloat(),
                    y = center.y + (outerR * sin(angleRad)).toFloat(),
                )
                val endPt = Offset(
                    x = center.x + (innerR * cos(angleRad)).toFloat(),
                    y = center.y + (innerR * sin(angleRad)).toFloat(),
                )

                val tickColor = when {
                    isOverspeeding -> Color.White.copy(alpha = if (isMajor) 0.85f else 0.45f)
                    isMajor -> Color(0xFF94A3B8)
                    else -> Color(0xFF475569)
                }
                drawLine(
                    color = tickColor,
                    start = startPt,
                    end = endPt,
                    strokeWidth = if (isMajor) 2.5.dp.toPx() else 1.5.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }

            // Active live speed progress arc
            val speedSweep = (animatedSpeed / maxScaleKmh).coerceIn(0f, 1f) * GAUGE_SWEEP_ANGLE
            if (speedSweep > 0.5f) {
                val sweepBrush = when {
                    isOverspeeding -> Brush.sweepGradient(
                        colors = listOf(Color(0xFFFFF176), Color.White, Color(0xFFFFF176)),
                        center = center,
                    )
                    isApproachingLimit -> Brush.sweepGradient(
                        colors = listOf(Color(0xFF38BDF8), Color(0xFFF59E0B), Color(0xFFEF4444)),
                        center = center,
                    )
                    else -> Brush.sweepGradient(
                        colors = listOf(Color(0xFF22D3EE), Color(0xFF38BDF8), Color(0xFF818CF8)),
                        center = center,
                    )
                }
                drawArc(
                    brush = sweepBrush,
                    startAngle = GAUGE_START_ANGLE,
                    sweepAngle = speedSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )

                // Glowing tip dot at current speed position
                val tipAngleRad = (GAUGE_START_ANGLE + speedSweep) * (PI / 180.0)
                val tipPos = Offset(
                    x = center.x + (radius * cos(tipAngleRad)).toFloat(),
                    y = center.y + (radius * sin(tipAngleRad)).toFloat(),
                )
                drawCircle(
                    color = activeArcColor.copy(alpha = 0.35f),
                    radius = 15.dp.toPx(),
                    center = tipPos,
                )
                drawCircle(
                    color = Color.White,
                    radius = 6.dp.toPx(),
                    center = tipPos,
                )
            }

            // Speed limit marker pin on the arc
            if (isLimitEnabled && speedLimitKmh > 0) {
                val limitFraction = (speedLimitKmh / maxScaleKmh).coerceIn(0f, 1f)
                val limitAngleRad = (GAUGE_START_ANGLE + limitFraction * GAUGE_SWEEP_ANGLE) * (PI / 180.0)
                val markerOuter = radius + strokeWidth / 2f + 6.dp.toPx()
                val markerInner = radius - strokeWidth / 2f - 4.dp.toPx()

                val p1 = Offset(
                    x = center.x + (markerInner * cos(limitAngleRad)).toFloat(),
                    y = center.y + (markerInner * sin(limitAngleRad)).toFloat(),
                )
                val p2 = Offset(
                    x = center.x + (markerOuter * cos(limitAngleRad)).toFloat(),
                    y = center.y + (markerOuter * sin(limitAngleRad)).toFloat(),
                )
                drawLine(
                    color = if (isOverspeeding) Color(0xFFFFEB3B) else Color(0xFFFF3B30),
                    start = p1,
                    end = p2,
                    strokeWidth = 4.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }

        // Center digital readout
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(top = 18.dp),
        ) {
            Text(
                text = displaySpeed.toString(),
                style = TextStyle(
                    fontSize = 84.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-2).sp,
                    fontFeatureSettings = "tnum",
                    color = speedTextColor,
                ),
            )

            Surface(
                shape = RoundedCornerShape(50),
                color = if (isOverspeeding) Color.Black.copy(alpha = 0.35f) else Color(0xFF1E293B),
                modifier = Modifier.clickable(onClick = onUnitClick),
            ) {
                Text(
                    text = unit.label.uppercase(),
                    color = if (isOverspeeding) Color.White else Color(0xFF94A3B8),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = when {
                    !isLimitEnabled -> Color(0xFF1E293B).copy(alpha = 0.7f)
                    isOverspeeding -> Color(0xFFFFEB3B)
                    isApproachingLimit -> Color(0xFFF59E0B).copy(alpha = 0.2f)
                    else -> Color(0xFFEF4444).copy(alpha = 0.16f)
                },
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Speed,
                        contentDescription = null,
                        tint = when {
                            !isLimitEnabled -> Color(0xFF64748B)
                            isOverspeeding -> Color(0xFF7F0000)
                            isApproachingLimit -> Color(0xFFFBBF24)
                            else -> Color(0xFFF87171)
                        },
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = if (isLimitEnabled) {
                            "Batas $displaySpeedLimit ${unit.label}"
                        } else {
                            "Batas Nonaktif"
                        },
                        color = when {
                            !isLimitEnabled -> Color(0xFF94A3B8)
                            isOverspeeding -> Color(0xFF7F0000)
                            isApproachingLimit -> Color(0xFFFDE68A)
                            else -> Color(0xFFFCA5A5)
                        },
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}
