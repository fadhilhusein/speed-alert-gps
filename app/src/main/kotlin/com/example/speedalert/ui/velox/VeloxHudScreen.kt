package com.example.speedalert.ui.velox

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.speedalert.domain.SpeedUnit
import com.example.speedalert.ui.speedometer.RambuTab
import com.example.speedalert.ui.speedometer.SpeedometerUiState
import com.example.speedalert.ui.theme.ChakraPetchFontFamily
import com.example.speedalert.ui.theme.DmSansFontFamily
import com.example.speedalert.ui.theme.IbmPlexMonoFontFamily
import com.example.speedalert.ui.theme.VeloxColors

/**
 * 4th Tab ("HUD") from Page 1 navigation:
 * High-brightness OLED Windshield Head-Up Display with 1-tap Mirror Flip ("Cermin Kaca Depan")
 * and full-screen crimson red flash on overspeed.
 */
@Composable
fun VeloxHudScreen(
    uiState: SpeedometerUiState,
    isLandscape: Boolean,
    onToggleMirror: () -> Unit,
    onSelectTab: (RambuTab) -> Unit,
) {
    val isOverspeed = uiState.isOverspeeding
    val isApproaching = uiState.isApproachingLimit
    val infiniteTransition = rememberInfiniteTransition(label = "hudFlash")
    val flashPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 320, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "hudFlashPhase",
    )

    val bg = when {
        isOverspeed && !uiState.isAlarmSnoozed -> lerp(Color(0xFF1A0307), Color(0xFF991B1B), flashPhase)
        isOverspeed -> Color(0xFF26080D)
        else -> Color.Black
    }

    val digitColor = when {
        !uiState.hasReadableSpeed -> VeloxColors.TextMuted
        isOverspeed -> Color.White
        isApproaching -> VeloxColors.AccentAmber
        else -> VeloxColors.StatusSafe
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
            .safeDrawingPadding(),
    ) {
        // Top HUD toolbar (never mirrored so user can always read & tap controls)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (uiState.isHudMirrored) VeloxColors.AccentAmber else VeloxColors.BgSurface,
                border = BorderStroke(1.dp, if (uiState.isHudMirrored) VeloxColors.AccentAmber else VeloxColors.BorderStrong),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button, onClick = onToggleMirror),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Flip,
                        contentDescription = null,
                        tint = if (uiState.isHudMirrored) VeloxColors.TextInverse else VeloxColors.AccentAmber,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = if (uiState.isHudMirrored) "Cermin Kaca: ON" else "Cermin Kaca Depan",
                        fontFamily = DmSansFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = if (uiState.isHudMirrored) VeloxColors.TextInverse else VeloxColors.TextPrimary,
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = VeloxColors.BgSurface,
                border = BorderStroke(1.dp, VeloxColors.BorderSubtle),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button) { onSelectTab(RambuTab.KECEPATAN) },
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloseFullscreen,
                        contentDescription = null,
                        tint = VeloxColors.TextSecondary,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = "Kokpit",
                        fontFamily = DmSansFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = VeloxColors.TextPrimary,
                    )
                }
            }
        }

        // Giant Projected HUD Readout (horizontally mirrored when Cermin Kaca is ON!)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .graphicsLayer {
                    scaleX = if (uiState.isHudMirrored) -1f else 1f
                },
            contentAlignment = Alignment.Center,
        ) {
            val speedFontSize = (minOf(maxWidth.value * 0.45f, maxHeight.value * 0.62f)).coerceIn(110f, 220f).sp

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = if (uiState.hasReadableSpeed) uiState.displaySpeed.toString() else "--",
                    style = TextStyle(
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = speedFontSize,
                        lineHeight = speedFontSize,
                        fontFeatureSettings = "tnum",
                        color = digitColor,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = if (uiState.speedUnit == SpeedUnit.KMH) "KM / JAM" else "MPH",
                        fontFamily = IbmPlexMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        letterSpacing = 2.sp,
                        color = digitColor.copy(alpha = 0.85f),
                    )

                    if (uiState.isLimitEnabled) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isOverspeed) VeloxColors.StatusDanger else VeloxColors.AccentAmberSoft,
                            border = BorderStroke(
                                1.5.dp,
                                if (isOverspeed) Color.White else VeloxColors.AccentAmber,
                            ),
                        ) {
                            Text(
                                text = "MAX ${uiState.displaySpeedLimit}",
                                fontFamily = ChakraPetchFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = if (isOverspeed) Color.White else VeloxColors.AccentAmber,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        }

        if (!isLandscape) {
            VeloxBottomTabBar(
                selectedTab = RambuTab.HUD,
                isAlarmState = isOverspeed,
                onSelectTab = onSelectTab,
            )
        }
    }
}
