package com.example.speedalert.ui.speedometer

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.speedalert.ui.map.LiveGpsMapCanvas
import com.example.speedalert.ui.map.LiveMapPalette
import com.example.speedalert.ui.map.OSM_ATTRIBUTION
import com.example.speedalert.ui.map.rememberLiveMapController
import com.example.speedalert.ui.theme.OverpassFontFamily
import com.example.speedalert.ui.theme.RambuColors

/** Narrower landscape windows (Android split-screen) have no room for the rail or the map. */
val RAMBU_WIDE_LANDSCAPE_MIN_WIDTH: Dp = 540.dp

private val RambuMapPalette = LiveMapPalette(
    safe = RambuColors.GreenFill.toArgb(),
    danger = RambuColors.RedFill.toArgb(),
    // Invert the tiles and tint them toward RambuColors.Ink for night driving
    darkTileMatrix = floatArrayOf(
        -0.78f, 0f, 0f, 0f, 212f,
        0f, -0.78f, 0f, 0f, 224f,
        0f, 0f, -0.78f, 0f, 218f,
        0f, 0f, 0f, 1f, 0f,
    ),
)

/**
 * Landscape frame of Claude - Rambu: a colored strip below the status bar, the navigation
 * rail on the left, and the screen content on the right.
 */
@Composable
fun RambuLandscapeScaffold(
    selectedTab: RambuTab,
    isRailCollapsed: Boolean,
    topStripColor: Color,
    onSelectTab: (RambuTab) -> Unit,
    onToggleRail: () -> Unit,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(topStripColor),
    ) {
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsTopHeight(WindowInsets.statusBars),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .consumeWindowInsets(WindowInsets.statusBars),
        ) {
            RambuNavRail(
                selectedTab = selectedTab,
                isCollapsed = isRailCollapsed,
                onSelectTab = onSelectTab,
                onToggleCollapsed = onToggleRail,
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .consumeWindowInsets(WindowInsets.safeDrawing.only(WindowInsetsSides.Start)),
            ) {
                content()
            }
        }
    }
}

@Composable
private fun RambuNavRail(
    selectedTab: RambuTab,
    isCollapsed: Boolean,
    onSelectTab: (RambuTab) -> Unit,
    onToggleCollapsed: () -> Unit,
) {
    val railWidth by animateDpAsState(
        targetValue = if (isCollapsed) 64.dp else 96.dp,
        animationSpec = tween(180),
        label = "rambuRailWidth",
    )
    Row(
        modifier = Modifier
            .fillMaxHeight()
            .background(RambuColors.White)
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Start + WindowInsetsSides.Bottom)
            ),
    ) {
        Column(
            modifier = Modifier
                .width(railWidth)
                .fillMaxHeight()
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(role = Role.Button, onClick = onToggleCollapsed),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isCollapsed) {
                        Icons.AutoMirrored.Rounded.KeyboardArrowRight
                    } else {
                        Icons.AutoMirrored.Rounded.KeyboardArrowLeft
                    },
                    contentDescription = if (isCollapsed) "Lebarkan menu" else "Ciutkan menu",
                    tint = RambuColors.Muted,
                    modifier = Modifier.size(26.dp),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            ) {
                RambuRailItem("Kecepatan", Icons.Rounded.Speed, selectedTab == RambuTab.KECEPATAN, !isCollapsed) {
                    onSelectTab(RambuTab.KECEPATAN)
                }
                RambuRailItem("Alarm", Icons.Rounded.NotificationsActive, selectedTab == RambuTab.ALARM, !isCollapsed) {
                    onSelectTab(RambuTab.ALARM)
                }
                RambuRailItem("Perjalanan", Icons.Rounded.Route, selectedTab == RambuTab.PERJALANAN, !isCollapsed) {
                    onSelectTab(RambuTab.PERJALANAN)
                }
            }
        }
        VerticalDivider(thickness = 1.dp, color = RambuColors.Line)
    }
}

@Composable
private fun RambuRailItem(
    label: String,
    icon: ImageVector,
    isSelected: Boolean,
    showLabel: Boolean,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .semantics { selected = isSelected }
            .clickable(role = Role.Tab, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
    ) {
        Box(
            modifier = Modifier
                .width(56.dp)
                .height(32.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(if (isSelected) RambuColors.Green else Color.Transparent),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = if (showLabel) null else label,
                tint = if (isSelected) RambuColors.White else RambuColors.Muted,
                modifier = Modifier.size(24.dp),
            )
        }
        if (showLabel) {
            Text(
                text = label,
                fontFamily = OverpassFontFamily,
                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                fontSize = 13.sp,
                maxLines = 1,
                color = if (isSelected) RambuColors.Green else RambuColors.Muted,
            )
        }
    }
}

/** Switch between the live map, the empty Google Maps slot, and the full text layout. */
@Composable
fun RambuLandscapeModeSwitcher(
    selectedMode: LandscapeRightMode,
    onSelectMode: (LandscapeRightMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val options = listOf(
        LandscapeRightMode.INTEGRATED_MAP to "Peta",
        LandscapeRightMode.GMAPS_DOCK to "Slot GMaps",
        LandscapeRightMode.CONTROLS_PANEL to "Info",
    )
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = RambuColors.White,
        border = BorderStroke(2.dp, RambuColors.Line),
        modifier = modifier.height(48.dp),
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            options.forEach { (mode, label) ->
                val active = selectedMode == mode
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) RambuColors.Green else Color.Transparent)
                        .semantics { selected = active }
                        .clickable(role = Role.Tab) { onSelectMode(mode) }
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        fontFamily = OverpassFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        color = if (active) RambuColors.White else RambuColors.Muted,
                    )
                }
            }
        }
    }
}

/**
 * Live map in the Claude - Rambu style: edge-to-edge road map, large white controls, and the
 * white trip panel from the portrait screens along the bottom edge.
 */
@Composable
fun RambuLiveMapPane(
    uiState: SpeedometerUiState,
    alarmFrameColor: Color,
    onSelectMode: (LandscapeRightMode) -> Unit,
    onToggleMapDarkTheme: () -> Unit,
    onLaunchGoogleMaps: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val mapController = rememberLiveMapController()
    val hasPosition = uiState.lastLatitude != null && uiState.lastLongitude != null
    val isDark = uiState.isMapDarkTheme

    Column(modifier = modifier.background(RambuColors.Surface)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            LiveGpsMapCanvas(
                uiState = uiState,
                controller = mapController,
                palette = RambuMapPalette,
                modifier = Modifier.fillMaxSize(),
            )

            // The frame keeps the alarm visible while the driver looks at the map
            if (uiState.isOverspeeding) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .border(8.dp, alarmFrameColor),
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.End))
                    .padding(12.dp),
            ) {
                RambuLandscapeModeSwitcher(
                    selectedMode = uiState.landscapeRightMode,
                    onSelectMode = onSelectMode,
                    modifier = Modifier.align(Alignment.TopStart),
                )

                RambuMapButton(
                    icon = if (isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    contentDescription = if (isDark) "Pakai peta siang" else "Pakai peta malam",
                    isDark = isDark,
                    onClick = onToggleMapDarkTheme,
                    modifier = Modifier.align(Alignment.TopEnd),
                )

                Column(
                    modifier = Modifier.align(Alignment.BottomEnd),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    RambuMapButton(
                        icon = Icons.Rounded.Add,
                        contentDescription = "Perbesar peta",
                        isDark = isDark,
                        onClick = mapController::zoomIn,
                    )
                    RambuMapButton(
                        icon = Icons.Rounded.Remove,
                        contentDescription = "Perkecil peta",
                        isDark = isDark,
                        onClick = mapController::zoomOut,
                    )
                    RambuMapButton(
                        icon = Icons.Rounded.MyLocation,
                        contentDescription = "Ikuti posisi kendaraan",
                        isDark = isDark,
                        isActive = mapController.followGps,
                        onClick = mapController::recenter,
                    )
                }

                Column(
                    modifier = Modifier.align(Alignment.BottomStart),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (!hasPosition) {
                        RambuMapLabel(text = "Menunggu posisi GPS", fontSizeSp = 15)
                    }
                    RambuMapLabel(text = OSM_ATTRIBUTION, fontSizeSp = 11)
                }
            }
        }

        RambuMapTripBar(uiState = uiState, onLaunchGoogleMaps = onLaunchGoogleMaps)
    }
}

@Composable
private fun RambuMapLabel(text: String, fontSizeSp: Int) {
    Text(
        text = text,
        fontFamily = OverpassFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = fontSizeSp.sp,
        color = RambuColors.Ink,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(RambuColors.White.copy(alpha = 0.9f))
            .padding(horizontal = 8.dp, vertical = 4.dp),
    )
}

@Composable
private fun RambuMapButton(
    icon: ImageVector,
    contentDescription: String,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isActive: Boolean = false,
) {
    val container = when {
        isActive -> RambuColors.Green
        isDark -> RambuColors.Ink
        else -> RambuColors.White
    }
    val outline = when {
        isActive -> RambuColors.Green
        isDark -> RambuColors.Muted
        else -> RambuColors.Line
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = container,
        border = BorderStroke(2.dp, outline),
        modifier = modifier
            .size(48.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (isActive || isDark) RambuColors.White else RambuColors.Ink,
                modifier = Modifier.size(26.dp),
            )
        }
    }
}

@Composable
private fun RambuMapTripBar(
    uiState: SpeedometerUiState,
    onLaunchGoogleMaps: () -> Unit,
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .background(RambuColors.White)
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.End + WindowInsetsSides.Bottom)
            ),
    ) {
        val showButtonLabel = maxWidth >= 420.dp
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val unit = uiState.speedUnit
            TripMetricItem(
                value = formatRambuDistance(uiState.displayTripDistance, unit.distanceLabel),
                label = "Jarak",
                valueColor = RambuColors.Ink,
                labelColor = RambuColors.Muted,
                compact = true,
                modifier = Modifier.weight(1f),
            )
            TripMetricItem(
                value = "${uiState.displayAverageSpeed} ${unit.label}",
                label = "Rata-rata",
                valueColor = RambuColors.Ink,
                labelColor = RambuColors.Muted,
                compact = true,
                modifier = Modifier.weight(1f),
            )
            TripMetricItem(
                value = "${uiState.displayMaxSpeed} ${unit.label}",
                label = "Tertinggi",
                valueColor = RambuColors.Ink,
                labelColor = RambuColors.Muted,
                compact = true,
                modifier = Modifier.weight(1f),
            )
            RambuActionButton(
                label = if (showButtonLabel) "Google Maps" else null,
                contentDescription = "Buka Google Maps",
                icon = Icons.AutoMirrored.Rounded.OpenInNew,
                isPrimary = true,
                onClick = onLaunchGoogleMaps,
            )
        }
    }
}

@Composable
private fun RambuActionButton(
    label: String?,
    contentDescription: String?,
    icon: ImageVector,
    isPrimary: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val contentColor = if (isPrimary) RambuColors.White else RambuColors.Ink
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isPrimary) RambuColors.Green else RambuColors.White,
        border = BorderStroke(2.dp, if (isPrimary) RambuColors.Green else RambuColors.Line),
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription.takeIf { label == null },
                tint = contentColor,
                modifier = Modifier.size(20.dp),
            )
            if (label != null) {
                Text(
                    text = label,
                    fontFamily = OverpassFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = contentColor,
                )
            }
        }
    }
}

/** Empty area where the driver can place a floating or split-screen Google Maps window. */
@Composable
fun RambuGoogleMapsSlotPane(
    uiState: SpeedometerUiState,
    alarmFrameColor: Color,
    onSelectMode: (LandscapeRightMode) -> Unit,
    onLaunchGoogleMaps: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .background(RambuColors.Surface)
            .then(
                if (uiState.isOverspeeding) Modifier.border(8.dp, alarmFrameColor) else Modifier
            )
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.End + WindowInsetsSides.Bottom)
            )
            .padding(12.dp),
    ) {
        RambuLandscapeModeSwitcher(
            selectedMode = uiState.landscapeRightMode,
            onSelectMode = onSelectMode,
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = "Ruang untuk Google Maps",
                fontFamily = OverpassFontFamily,
                fontWeight = FontWeight.Black,
                fontSize = 26.sp,
                lineHeight = 30.sp,
                color = RambuColors.Ink,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Letakkan jendela Google Maps di sini. Kecepatan tetap terlihat di kiri.",
                fontFamily = OverpassFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                lineHeight = 22.sp,
                color = RambuColors.Muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 360.dp),
            )
            Spacer(modifier = Modifier.height(18.dp))
            Column(
                modifier = Modifier.width(250.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                RambuActionButton(
                    label = "Buka Google Maps",
                    contentDescription = null,
                    icon = Icons.AutoMirrored.Rounded.OpenInNew,
                    isPrimary = true,
                    onClick = onLaunchGoogleMaps,
                    modifier = Modifier.fillMaxWidth(),
                )
                RambuActionButton(
                    label = "Pakai peta di aplikasi",
                    contentDescription = null,
                    icon = Icons.Rounded.Map,
                    isPrimary = false,
                    onClick = { onSelectMode(LandscapeRightMode.INTEGRATED_MAP) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
