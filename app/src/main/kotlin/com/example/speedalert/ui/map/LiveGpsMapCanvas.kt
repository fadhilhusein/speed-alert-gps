package com.example.speedalert.ui.map

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.drawable.BitmapDrawable
import android.view.MotionEvent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.speedalert.ui.speedometer.SpeedometerUiState
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import java.io.File

internal const val DEFAULT_JAKARTA_LAT = -6.2088
internal const val DEFAULT_JAKARTA_LON = 106.8456

/** Credit that OpenStreetMap requires on every map that shows its tiles. */
internal const val OSM_ATTRIBUTION = "© OpenStreetMap"

/** Colors (ARGB) that adapt the shared map to a design style. */
internal class LiveMapPalette(
    val safe: Int,
    val danger: Int,
    val darkTileMatrix: FloatArray,
)

/** Connects the overlay buttons of a design style to the shared map. */
@Stable
internal class LiveMapController {
    var followGps by mutableStateOf(true)
        internal set
    internal var mapView: MapView? = null
    internal var vehiclePosition: GeoPoint = GeoPoint(DEFAULT_JAKARTA_LAT, DEFAULT_JAKARTA_LON)

    fun recenter() {
        followGps = true
        mapView?.controller?.animateTo(vehiclePosition)
    }

    fun zoomIn() {
        mapView?.controller?.zoomIn()
    }

    fun zoomOut() {
        mapView?.controller?.zoomOut()
    }
}

@Composable
internal fun rememberLiveMapController(): LiveMapController = remember { LiveMapController() }

/**
 * OSMDroid road map without any controls: tiles, driven route, and vehicle arrow.
 * Each design style draws its own controls on top and drives the map with [controller].
 */
@SuppressLint("ClickableViewAccessibility")
@Composable
internal fun LiveGpsMapCanvas(
    uiState: SpeedometerUiState,
    controller: LiveMapController,
    palette: LiveMapPalette,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val activeLat = uiState.lastLatitude ?: DEFAULT_JAKARTA_LAT
    val activeLon = uiState.lastLongitude ?: DEFAULT_JAKARTA_LON

    val darkTileFilter = remember(palette) { ColorMatrixColorFilter(ColorMatrix(palette.darkTileMatrix)) }
    val safeVehicleDrawable = remember(context, palette) { createVehicleArrowDrawable(context, palette.safe) }
    val dangerVehicleDrawable = remember(context, palette) { createVehicleArrowDrawable(context, palette.danger) }

    val mapView = remember(context) {
        ensureOsmDroidConfigured(context)
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            this.controller.setZoom(16.5)
            this.controller.setCenter(GeoPoint(activeLat, activeLon))
            setOnTouchListener { _, event ->
                if (event.action == MotionEvent.ACTION_MOVE) {
                    controller.followGps = false
                }
                false
            }
        }
    }

    val routePolyline = remember(mapView) {
        Polyline(mapView).apply {
            outlinePaint.strokeWidth = 5f * context.resources.displayMetrics.density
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
        controller.mapView = mapView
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
            controller.mapView = null
            runCatching { mapView.onDetach() }
        }
    }

    AndroidView(
        factory = { mapView },
        update = { view ->
            view.overlayManager.tilesOverlay.setColorFilter(
                if (uiState.isMapDarkTheme) darkTileFilter else null
            )

            val currentGeo = GeoPoint(activeLat, activeLon)
            controller.vehiclePosition = currentGeo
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
                routePolyline.outlinePaint.color = if (uiState.isOverspeeding) palette.danger else palette.safe
                routePolyline.isEnabled = true
            } else {
                routePolyline.isEnabled = false
            }

            if (controller.followGps) {
                view.controller.animateTo(currentGeo)
            }
            view.invalidate()
        },
        modifier = modifier,
    )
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

private fun createVehicleArrowDrawable(context: Context, color: Int): BitmapDrawable {
    val sizePx = (44f * context.resources.displayMetrics.density).toInt().coerceAtLeast(64)
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bitmap)
    val cx = sizePx / 2f
    val cy = sizePx / 2f
    val r = sizePx * 0.42f

    val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = (color and 0x00FFFFFF) or 0x4D000000
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, r * 1.1f, haloPaint)

    val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, r * 0.78f, circlePaint)

    val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = android.graphics.Color.WHITE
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
        this.color = android.graphics.Color.WHITE
        style = Paint.Style.FILL
    }
    canvas.drawPath(arrowPath, arrowPaint)

    return BitmapDrawable(context.resources, bitmap)
}
