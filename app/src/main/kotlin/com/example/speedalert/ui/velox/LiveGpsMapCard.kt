package com.example.speedalert.ui.velox

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.view.MotionEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.speedalert.ui.speedometer.SpeedometerUiState
import com.example.speedalert.ui.theme.DmSansFontFamily
import com.example.speedalert.ui.theme.IbmPlexMonoFontFamily
import com.example.speedalert.ui.theme.SpaceGroteskFontFamily
import com.example.speedalert.ui.theme.VeloxColors
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import java.io.File
import java.util.Locale

private const val DEFAULT_JAKARTA_LAT = -6.2088
private const val DEFAULT_JAKARTA_LON = 106.8456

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
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var followGps by remember { mutableStateOf(true) }

    val activeLat = uiState.lastLatitude ?: DEFAULT_JAKARTA_LAT
    val activeLon = uiState.lastLongitude ?: DEFAULT_JAKARTA_LON
    val hasRealOrSimCoords = uiState.lastLatitude != null && uiState.lastLongitude != null

    val darkTileFilter = remember { createDarkCockpitTileColorFilter() }
    val safeVehicleDrawable = remember(context) { createVehicleArrowDrawable(context, isOverspeed = false) }
    val dangerVehicleDrawable = remember(context) { createVehicleArrowDrawable(context, isOverspeed = true) }

    val mapView = remember(context) {
        ensureOsmDroidConfigured(context)
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            controller.setZoom(16.5)
            controller.setCenter(GeoPoint(activeLat, activeLon))
            setOnTouchListener { _, event ->
                if (event.action == MotionEvent.ACTION_MOVE && event.pointerCount >= 1) {
                    followGps = false
                }
                false
            }
        }
    }

    val routePolyline = remember(mapView) {
        Polyline(mapView).apply {
            outlinePaint.strokeWidth = 10f
            outlinePaint.strokeCap = Paint.Cap.ROUND
            outlinePaint.strokeJoin = Paint.Join.ROUND
            outlinePaint.isAntiAlias = true
            mapView.overlays.add(this)
        }
    }

    val vehicleMarker = remember(mapView) {
        Marker(mapView).apply {
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            infoWindow = null
            mapView.overlays.add(this)
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching { mapView.onDetach() }
        }
    }

    val borderColor = if (uiState.isOverspeeding) VeloxColors.StatusDanger else VeloxColors.BorderStrong

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = VeloxColors.BgSurface,
        border = BorderStroke(if (uiState.isOverspeeding) 2.dp else 1.dp, borderColor),
        modifier = modifier,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AndroidView(
                factory = { mapView },
                update = { view ->
                    view.overlayManager.tilesOverlay.setColorFilter(
                        if (uiState.isMapDarkTheme) darkTileFilter else null
                    )

                    val currentGeo = GeoPoint(activeLat, activeLon)
                    vehicleMarker.position = currentGeo
                    vehicleMarker.icon = if (uiState.isOverspeeding) dangerVehicleDrawable else safeVehicleDrawable
                    vehicleMarker.rotation = -(uiState.bearingDegrees ?: 0f)

                    val trailPoints = uiState.speedSamples.mapNotNull { sample ->
                        if (sample.latitude != null && sample.longitude != null) {
                            GeoPoint(sample.latitude, sample.longitude)
                        } else {
                            null
                        }
                    }
                    if (trailPoints.size >= 2) {
                        routePolyline.setPoints(trailPoints)
                        routePolyline.outlinePaint.color = if (uiState.isOverspeeding) {
                            android.graphics.Color.parseColor("#EF4444")
                        } else {
                            android.graphics.Color.parseColor("#10B981")
                        }
                        routePolyline.isEnabled = true
                    } else {
                        routePolyline.isEnabled = false
                    }

                    if (followGps) {
                        view.controller.animateTo(currentGeo)
                    }
                    view.invalidate()
                },
                modifier = Modifier.fillMaxSize(),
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
                                String.format(Locale.US, "%.4f, %.4f", activeLat, activeLon)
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
                    highlighted = followGps,
                    onClick = {
                        followGps = true
                        mapView.controller.animateTo(GeoPoint(activeLat, activeLon))
                    },
                )
                MapControlFab(
                    icon = Icons.Rounded.Add,
                    contentDescription = "Perbesar peta",
                    highlighted = false,
                    onClick = { mapView.controller.zoomIn() },
                )
                MapControlFab(
                    icon = Icons.Rounded.Remove,
                    contentDescription = "Perkecil peta",
                    highlighted = false,
                    onClick = { mapView.controller.zoomOut() },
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

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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

private fun ensureOsmDroidConfigured(context: Context) {
    val appCtx = context.applicationContext
    val baseDir = File(appCtx.cacheDir, "osmdroid").apply { mkdirs() }
    val tileDir = File(baseDir, "tiles").apply { mkdirs() }
    Configuration.getInstance().apply {
        userAgentValue = appCtx.packageName
        osmdroidBasePath = baseDir
        osmdroidTileCache = tileDir
    }
}

private fun createDarkCockpitTileColorFilter(): ColorMatrixColorFilter {
    // Invert luminance and tint subtly toward deep slate-navy (#0F172A) for night cockpit clarity
    val matrix = ColorMatrix(
        floatArrayOf(
            -0.82f, 0f, 0f, 0f, 218f,
            0f, -0.80f, 0f, 0f, 222f,
            0f, 0f, -0.74f, 0f, 232f,
            0f, 0f, 0f, 1f, 0f,
        )
    )
    return ColorMatrixColorFilter(matrix)
}

private fun createVehicleArrowDrawable(context: Context, isOverspeed: Boolean): BitmapDrawable {
    val sizePx = (44f * context.resources.displayMetrics.density).toInt().coerceAtLeast(64)
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bitmap)
    val cx = sizePx / 2f
    val cy = sizePx / 2f
    val r = sizePx * 0.42f

    val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isOverspeed) android.graphics.Color.parseColor("#55EF4444") else android.graphics.Color.parseColor("#4410B981")
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, r * 1.1f, haloPaint)

    val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isOverspeed) android.graphics.Color.parseColor("#EF4444") else android.graphics.Color.parseColor("#10B981")
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, r * 0.78f, circlePaint)

    val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = sizePx * 0.06f
    }
    canvas.drawCircle(cx, cy, r * 0.78f, ringPaint)

    // North-pointing navigation arrow inside puck
    val arrowPath = AndroidPath().apply {
        moveTo(cx, cy - r * 0.46f)
        lineTo(cx + r * 0.34f, cy + r * 0.36f)
        lineTo(cx, cy + r * 0.18f)
        lineTo(cx - r * 0.34f, cy + r * 0.36f)
        close()
    }
    val arrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.FILL
    }
    canvas.drawPath(arrowPath, arrowPaint)

    return BitmapDrawable(context.resources, bitmap)
}
