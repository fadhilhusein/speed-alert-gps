package com.example.speedalert.ui.marka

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
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.example.speedalert.ui.theme.MarkaColors
import com.example.speedalert.ui.theme.OverpassFontFamily

/**
 * Screen 1: "1 Izin Lokasi" from Marka.
 */
@Composable
fun MarkaPermissionScreen(
    displaySpeedLimit: Int,
    onAllowLocationClick: () -> Unit,
    onLaterClick: () -> Unit,
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MarkaColors.Green),
    ) {
        if (maxWidth > maxHeight) {
            Row(modifier = Modifier.fillMaxSize()) {
                SignOnPole(
                    displaySpeedLimit = displaySpeedLimit,
                    modifier = Modifier
                        .weight(0.4f)
                        .fillMaxHeight()
                        .windowInsetsPadding(
                            WindowInsets.safeDrawing.only(WindowInsetsSides.Start + WindowInsetsSides.Top)
                        ),
                )
                Box(
                    modifier = Modifier
                        .weight(0.6f)
                        .fillMaxHeight()
                        .background(MarkaColors.White)
                        .windowInsetsPadding(
                            WindowInsets.safeDrawing.only(WindowInsetsSides.End + WindowInsetsSides.Vertical)
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    PermissionSheet(
                        onAllowLocationClick = onAllowLocationClick,
                        onLaterClick = onLaterClick,
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                    )
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                SignOnPole(
                    displaySpeedLimit = displaySpeedLimit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .statusBarsPadding(),
                )
                PermissionSheet(
                    onAllowLocationClick = onAllowLocationClick,
                    onLaterClick = onLaterClick,
                    modifier = Modifier
                        .background(MarkaColors.White)
                        .navigationBarsPadding(),
                )
            }
        }
    }
}

/** Large limit sign on its pole. */
@Composable
private fun SignOnPole(displaySpeedLimit: Int, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.BottomCenter) {
        val signSize = min(maxWidth * 0.85f, maxHeight * 0.82f).coerceAtMost(358.dp)
        val poleHeight = (maxHeight - signSize * 0.82f).coerceAtLeast(48.dp)

        // Vertical sign pole anchored to bottom center
        Box(
            modifier = Modifier
                .width(40.dp)
                .height(poleHeight)
                .background(MarkaColors.Line)
                .align(Alignment.BottomCenter),
        )

        // Large circular speed limit sign
        SpeedLimitSign(
            limitValue = displaySpeedLimit,
            outerSize = signSize,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 16.dp),
        )
    }
}

/** Reason for the location permission and the two answers. */
@Composable
private fun PermissionSheet(
    onAllowLocationClick: () -> Unit,
    onLaterClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 24.dp),
    ) {
        Text(
            text = "Pasang batas. Dengar alarm saat lewat.",
            fontFamily = OverpassFontFamily,
            fontWeight = FontWeight.Black,
            fontSize = 30.sp,
            lineHeight = 34.sp,
            color = MarkaColors.Ink,
            modifier = Modifier.padding(horizontal = 4.dp),
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Kecepatan dihitung dari GPS. Izinkan lokasi akurat selama aplikasi dipakai agar alarm berbunyi tepat waktu.",
            fontFamily = OverpassFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 17.sp,
            lineHeight = 24.sp,
            color = MarkaColors.Muted,
            modifier = Modifier.padding(horizontal = 4.dp),
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Primary green CTA button: "Izinkan lokasi"
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MarkaColors.Green,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(RoundedCornerShape(16.dp))
                .clickable(role = Role.Button, onClick = onAllowLocationClick),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxSize(),
            ) {
                Icon(
                    imageVector = Icons.Rounded.MyLocation,
                    contentDescription = null,
                    tint = MarkaColors.White,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Izinkan lokasi",
                    fontFamily = OverpassFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp,
                    color = MarkaColors.White,
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Secondary text button: "Nanti saja"
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(role = Role.Button, onClick = onLaterClick),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Nanti saja",
                fontFamily = OverpassFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = MarkaColors.Green,
            )
        }
    }
}
