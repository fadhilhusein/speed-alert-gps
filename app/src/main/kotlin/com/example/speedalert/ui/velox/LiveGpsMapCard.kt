package com.example.speedalert.ui.velox

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.speedalert.ui.map.DEFAULT_JAKARTA_LAT
import com.example.speedalert.ui.map.DEFAULT_JAKARTA_LON
import com.example.speedalert.ui.map.LiveGpsMapCanvas
import com.example.speedalert.ui.map.LiveMapPalette
import com.example.speedalert.ui.map.OSM_ATTRIBUTION
import com.example.speedalert.ui.map.rememberLiveMapController
import com.example.speedalert.ui.speedometer.SpeedometerUiState
import com.example.speedalert.ui.theme.DmSansFontFamily
import com.example.speedalert.ui.theme.IbmPlexMonoFontFamily
import com.example.speedalert.ui.theme.SpaceGroteskFontFamily
import com.example.speedalert.ui.theme.VeloxColors
import java.util.Locale


/**
 * Native embedded live GPS road map (OSMDroid) with dark/day cockpit tiles,
 * live vehicle navigation arrow, driven route polyline, auto-follow GPS lock,
 * and 1-tap Google Maps adjacent split-screen launcher.
 */
@Composable
fun LiveGpsMapCard(
    uiState: SpeedometerUiState,
    onToggleDarkTheme: () -> Unit,
    onLaunchGoogleMapsAdjacent: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val mapController = rememberLiveMapController()
    val hasRealOrSimCoords = uiState.lastLatitude != null && uiState.lastLongitude != null

    val borderColor = if (uiState.isOverspeeding) VeloxColors.StatusDanger else VeloxColors.BorderStrong

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = VeloxColors.BgSurface,
        border = BorderStroke(if (uiState.isOverspeeding) 2.dp else 1.dp, borderColor),
        modifier = modifier,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            LiveGpsMapCanvas(
                uiState = uiState,
                controller = mapController,
                palette = VeloxMapPalette,
                modifier = Modifier.fillMaxSize(),
            )

            Text(
                text = OSM_ATTRIBUTION,
                fontFamily = DmSansFontFamily,
                fontSize = 10.sp,
                color = VeloxColors.TextPrimary,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 12.dp, bottom = 10.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(VeloxColors.BgCanvas.copy(alpha = 0.7f))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )

            // Top Map Overlay Bar: Live Coordinate Pill + "Google Maps ↗" Launcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = VeloxColors.BgCanvas.copy(alpha = 0.86f),
                    border = BorderStroke(1.dp, VeloxColors.BorderStrong),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (hasRealOrSimCoords) VeloxColors.StatusSafe else VeloxColors.AccentAmber),
                        )
                        Text(
                            text = if (hasRealOrSimCoords) {
                                String.format(Locale.US, "%.4f, %.4f", uiState.lastLatitude, uiState.lastLongitude)
                            } else {
                                "Menunggu posisi GPS..."
                            },
                            fontFamily = IbmPlexMonoFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.sp,
                            color = VeloxColors.TextPrimary,
                        )
                    }
                }

                // Launch Google Maps side-by-side button
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = VeloxColors.BgCanvas.copy(alpha = 0.90f),
                    border = BorderStroke(1.dp, VeloxColors.AccentAmberBorder),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Button, onClick = onLaunchGoogleMapsAdjacent),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = "Buka Google Maps",
                            tint = VeloxColors.AccentAmber,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "Google Maps",
                            fontFamily = DmSansFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = VeloxColors.AccentAmber,
                        )
                    }
                }
            }

            // Bottom-Right Floating Map Controls (Day/Night, Recenter GPS, Zoom +/-)
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.End,
            ) {
                MapControlFab(
                    icon = if (uiState.isMapDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    contentDescription = "Tema peta gelap/terang",
                    highlighted = false,
                    onClick = onToggleDarkTheme,
                )
                MapControlFab(
                    icon = Icons.Rounded.MyLocation,
                    contentDescription = "Ikuti posisi GPS",
                    highlighted = mapController.followGps,
                    onClick = mapController::recenter,
                )
                MapControlFab(
                    icon = Icons.Rounded.Add,
                    contentDescription = "Perbesar peta",
                    highlighted = false,
                    onClick = mapController::zoomIn,
                )
                MapControlFab(
                    icon = Icons.Rounded.Remove,
                    contentDescription = "Perkecil peta",
                    highlighted = false,
                    onClick = mapController::zoomOut,
                )
            }
        }
    }
}

@Composable
private fun MapControlFab(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    highlighted: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(11.dp),
        color = if (highlighted) VeloxColors.AccentAmber else VeloxColors.BgCanvas.copy(alpha = 0.88f),
        border = BorderStroke(
            1.dp,
            if (highlighted) VeloxColors.AccentAmber else VeloxColors.BorderStrong,
        ),
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(11.dp))
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (highlighted) VeloxColors.TextInverse else VeloxColors.TextPrimary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/**
 * Dedicated uncluttered dock slot on the right half of Landscape so the driver can place
 * Google Maps Picture-in-Picture (PiP) floating window or launch Google Maps Split-Screen.
 */
@Composable
fun GoogleMapsDockSlotCard(
    isOverspeed: Boolean,
    onLaunchGoogleMapsAdjacent: () -> Unit,
    onSwitchToIntegratedMap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (isOverspeed) VeloxColors.BgAlarmCard.copy(alpha = 0.55f) else VeloxColors.BgSurface.copy(alpha = 0.45f),
        border = BorderStroke(
            width = 1.dp,
            color = if (isOverspeed) VeloxColors.BorderAlarm else VeloxColors.BorderSubtle,
        ),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(VeloxColors.AccentAmberSoft)
                    .border(1.dp, VeloxColors.AccentAmberBorder, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Map,
                    contentDescription = null,
                    tint = VeloxColors.AccentAmber,
                    modifier = Modifier.size(24.dp),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Area Kosong Google Maps",
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = VeloxColors.TextPrimary,
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Tempatkan jendela mengambang (PiP) atau Split-Screen Google Maps di sisi kanan ini tanpa menutupi speedometer.",
                fontFamily = DmSansFontFamily,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = VeloxColors.TextSecondary,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(14.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = VeloxColors.AccentAmber,
                    modifier = Modifier
                        .height(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Button, onClick = onLaunchGoogleMapsAdjacent),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 14.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = VeloxColors.TextInverse,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Buka Google Maps",
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = VeloxColors.TextInverse,
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = VeloxColors.BgSurfaceAlt,
                    border = BorderStroke(1.dp, VeloxColors.BorderStrong),
                    modifier = Modifier
                        .height(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Button, onClick = onSwitchToIntegratedMap),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 14.dp),
                    ) {
                        Text(
                            text = "Pakai Peta App",
                            fontFamily = DmSansFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = VeloxColors.TextPrimary,
                        )
                    }
                }
            }
        }
    }
}

fun launchGoogleMapsAdjacentOrFallback(
    context: Context,
    latitude: Double?,
    longitude: Double?,
) {
    val lat = latitude ?: DEFAULT_JAKARTA_LAT
    val lon = longitude ?: DEFAULT_JAKARTA_LON
    val geoUri = Uri.parse(String.format(Locale.US, "geo:%f,%f?z=16", lat, lon))

    val gmapsIntent = Intent(Intent.ACTION_VIEW, geoUri).apply {
        setPackage("com.google.android.apps.maps")
        addFlags(Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT or Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    val launched = runCatching {
        context.startActivity(gmapsIntent)
        true
    }.getOrDefault(false)

    if (!launched) {
        runCatching {
            val webUri = Uri.parse(String.format(Locale.US, "https://www.google.com/maps/@%f,%f,16z", lat, lon))
            val fallbackIntent = Intent(Intent.ACTION_VIEW, webUri).apply {
                addFlags(Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallbackIntent)
        }
    }
}

private val VeloxMapPalette = LiveMapPalette(
    safe = 0xFF10B981.toInt(),
    danger = 0xFFEF4444.toInt(),
    // Invert luminance and tint subtly toward deep slate-navy (#0F172A) for night cockpit clarity
    darkTileMatrix = floatArrayOf(
        -0.82f, 0f, 0f, 0f, 218f,
        0f, -0.80f, 0f, 0f, 222f,
        0f, 0f, -0.74f, 0f, 232f,
        0f, 0f, 0f, 1f, 0f,
    ),
)
