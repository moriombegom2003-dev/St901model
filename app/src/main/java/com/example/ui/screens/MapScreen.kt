package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.EditLocationAlt
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.GpsNotFixed
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.SatelliteAlt
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Traffic
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppTab
import com.example.data.IntentHelpers
import com.example.data.LocationPointEntity
import com.example.data.MapLayer
import com.example.data.MoreSubScreen
import com.example.data.St901SmsParser
import com.example.data.TileCacheManager
import com.example.ui.TrackerUiState
import com.example.ui.components.DEFAULT_BANGLADESH_LAT
import com.example.ui.components.DEFAULT_BANGLADESH_LNG
import com.example.ui.components.GoogleTrafficWebMap
import com.example.ui.components.OsmTrackerMap
import com.example.ui.theme.EmeraldValidDot
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.util.Locale

@Composable
fun MapScreen(
    state: TrackerUiState,
    tileCacheManager: TileCacheManager,
    onPasteSmsClick: () -> Unit,
    onManualCoordClick: () -> Unit,
    onSyncTraccarClick: () -> Unit,
    onToggleGeofenceQuick: () -> Unit,
    onLogCommand: (titleBn: String, cmd: String, type: String) -> Unit,
    onGoToMoreSub: (MoreSubScreen) -> Unit,
    onGoToTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activePoint = state.activeMapPoint
    val targetLat = activePoint?.latitude ?: DEFAULT_BANGLADESH_LAT
    val targetLng = activePoint?.longitude ?: DEFAULT_BANGLADESH_LNG
    val pw = St901SmsParser.normalizePassword(state.device.smsPassword)
    val locCmd = "669$pw"

    var selectedLayer by remember { mutableStateOf(MapLayer.STREET) }
    var recenterCounter by remember { mutableIntStateOf(0) }

    Box(modifier = modifier.fillMaxSize()) {
        // Full-bleed Map Canvas / Google Traffic WebView
        AnimatedContent(
            targetState = selectedLayer == MapLayer.GOOGLE_TRAFFIC,
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
            label = "map_layer_switch"
        ) { isTraffic ->
            if (isTraffic) {
                GoogleTrafficWebMap(
                    latitude = targetLat,
                    longitude = targetLng,
                    zoom = if (activePoint != null) 15 else 13
                )
            } else {
                OsmTrackerMap(
                    activePoint = activePoint,
                    mapLayer = selectedLayer,
                    trailPoints = state.locations,
                    geofenceEnabled = state.device.geofenceEnabled,
                    geofenceLat = state.device.geofenceLat,
                    geofenceLng = state.device.geofenceLng,
                    geofenceRadiusMeters = state.device.geofenceRadiusMeters,
                    isDarkTheme = state.darkMode,
                    tileCacheManager = tileCacheManager,
                    recenterSignal = recenterCounter,
                    showEmbeddedZoom = true
                )
            }
        }

        // Top Clean TrackPro-style White Status Header Bar
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Brand/Vehicle Avatar badge
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Filled.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (state.device.vehiclePlate.isNotBlank()) {
                                "${state.device.name} • ${state.device.vehiclePlate}"
                            } else {
                                state.device.name
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        // Inline hardware status telemetry icons (TrackPro style)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusChipInline(
                                icon = if (activePoint?.isValidFix() == true) Icons.Filled.GpsFixed else Icons.Filled.GpsNotFixed,
                                text = "GPS",
                                tint = if (activePoint?.isValidFix() == true) EmeraldValidDot
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            StatusChipInline(
                                icon = Icons.Filled.Speed,
                                text = if (activePoint != null) "${activePoint.speedKmh.toInt()} km/h" else "অফলাইন",
                                tint = if (activePoint != null && activePoint.speedKmh > 1f) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            StatusChipInline(
                                icon = Icons.Filled.BatteryStd,
                                text = activePoint?.batteryLevel?.let { if (it in 1..5) "$it/5" else "$it%" } ?: "ST-901",
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                    if (state.device.traccarUrl.isNotBlank()) {
                        IconButton(
                            onClick = onSyncTraccarClick,
                            enabled = !state.isSyncing,
                            modifier = Modifier.testTag("map_sync_button")
                        ) {
                            if (state.isSyncing) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Filled.Sync, contentDescription = "সার্ভার সিঙ্ক")
                            }
                        }
                    }
                    IconButton(
                        onClick = { onGoToTab(AppTab.MORE) },
                        modifier = Modifier.testTag("map_menu_button")
                    ) {
                        Icon(Icons.Filled.Menu, contentDescription = "আরও মেনু")
                    }
                }
            }

            if (state.isOutsideGeofence) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Filled.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        val distText = state.distanceFromGeofenceMeters?.toInt() ?: 0
                        Text(
                            text = "সতর্কতা: ট্র্যাকার জিও-ফেন্সের বাইরে (${distText} মি. দূরে)",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
        }

        // Right-side Vertical Floating Tool Rail (TrackPro Signature UI!)
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            tonalElevation = 4.dp,
            shadowElevation = 6.dp,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp, bottom = 36.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = { selectedLayer = MapLayer.STREET },
                    modifier = Modifier.testTag("map_layer_street")
                ) {
                    Icon(
                        Icons.Filled.Layers,
                        contentDescription = "রাস্তা ম্যাপ",
                        tint = if (selectedLayer == MapLayer.STREET) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = { selectedLayer = MapLayer.SATELLITE },
                    modifier = Modifier.testTag("map_layer_satellite")
                ) {
                    Icon(
                        Icons.Filled.SatelliteAlt,
                        contentDescription = "স্যাটেলাইট ম্যাপ",
                        tint = if (selectedLayer == MapLayer.SATELLITE) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = { selectedLayer = MapLayer.GOOGLE_TRAFFIC },
                    modifier = Modifier.testTag("map_layer_google_traffic")
                ) {
                    Icon(
                        Icons.Filled.Traffic,
                        contentDescription = "Google লাইভ ট্রাফিক",
                        tint = if (selectedLayer == MapLayer.GOOGLE_TRAFFIC) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                HorizontalDivider(modifier = Modifier.width(28.dp))
                IconButton(
                    onClick = { IntentHelpers.openGoogleMapsDirections(context, targetLat, targetLng) },
                    modifier = Modifier.testTag("map_directions_button")
                ) {
                    Icon(
                        Icons.Filled.Directions,
                        contentDescription = "দিকনির্দেশনা",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(
                    onClick = { recenterCounter += 1 },
                    modifier = Modifier.testTag("map_recenter_button")
                ) {
                    Icon(
                        Icons.Filled.MyLocation,
                        contentDescription = "কেন্দ্রে আনুন",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onToggleGeofenceQuick,
                    modifier = Modifier.testTag("map_geofence_quick_button")
                ) {
                    Icon(
                        Icons.Filled.Radar,
                        contentDescription = "জিও-ফেন্স চালু/বন্ধ",
                        tint = if (state.device.geofenceEnabled) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Bottom Floating White Sheet Card (TrackPro + Bengali Admin Card blend!)
        if (activePoint != null) {
            CleanLocationSheet(
                point = activePoint,
                todayKm = state.historyStats.todayKm,
                onCopyCoords = {
                    val text = String.format(Locale.US, "%.6f, %.6f", activePoint.latitude, activePoint.longitude)
                    IntentHelpers.copyToClipboard(context, "ST-901 লোকেশন", text)
                },
                onOpenGoogleTraffic = {
                    IntentHelpers.openGoogleMapsTraffic(context, activePoint.latitude, activePoint.longitude)
                },
                onRequestSms = {
                    if (IntentHelpers.openSmsCommand(context, state.device.simNumber, locCmd)) {
                        onLogCommand("লোকেশন নিন ($locCmd)", locCmd, "SMS")
                    }
                },
                onCallTracker = {
                    if (IntentHelpers.dialTracker(context, state.device.simNumber)) {
                        onLogCommand("কল করে লোকেশন", state.device.simNumber, "DIAL")
                    }
                },
                onPasteClick = onPasteSmsClick,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .widthIn(max = 580.dp)
                    .fillMaxWidth()
            )
        } else {
            CleanQuickStartSheet(
                locCmd = locCmd,
                onPasteClick = onPasteSmsClick,
                onRequestSms = {
                    if (IntentHelpers.openSmsCommand(context, state.device.simNumber, locCmd)) {
                        onLogCommand("লোকেশন নিন ($locCmd)", locCmd, "SMS")
                    }
                },
                onSetupClick = { onGoToMoreSub(MoreSubScreen.SETUP_WIZARD) },
                onManualClick = onManualCoordClick,
                onOpenGoogleTraffic = {
                    IntentHelpers.openGoogleMapsTraffic(context, targetLat, targetLng, 13)
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .widthIn(max = 580.dp)
                    .fillMaxWidth()
            )
        }
    }
}

@Composable
private fun StatusChipInline(
    icon: ImageVector,
    text: String,
    tint: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(13.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun CleanLocationSheet(
    point: LocationPointEntity,
    todayKm: Double,
    onCopyCoords: () -> Unit,
    onOpenGoogleTraffic: () -> Unit,
    onRequestSms: () -> Unit,
    onCallTracker: () -> Unit,
    onPasteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
        shadowElevation = 10.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Subtle bottom sheet drag handle
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )

            // Coordinates + source status
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    Icons.Filled.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = String.format(Locale.US, "%.6f, %.6f", point.latitude, point.longitude),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "${if (point.speedKmh > 1f) "চলমান" else "স্থির"} • ${point.deviceTimeLabel} • আজ ${String.format(Locale.US, "%.2f", todayKm)} km",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Full-width "Google Maps-এ লাইভ দেখুন" + copy button (matching user's Screenshot 7!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onOpenGoogleTraffic,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .testTag("map_open_gmaps_button")
                ) {
                    Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Google Maps-এ লাইভ ট্রাফিক", maxLines = 1)
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    IconButton(onClick = onCopyCoords) {
                        Icon(
                            Icons.Filled.ContentCopy,
                            contentDescription = "লোকেশন কপি",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Quick Actions: 669 SMS / কল / পেস্ট
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = onRequestSms,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("map_sms_669_button")
                ) {
                    Icon(Icons.Filled.Sms, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("SMS 669", maxLines = 1)
                }
                FilledTonalButton(
                    onClick = onCallTracker,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("map_call_button")
                ) {
                    Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("কল", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onPasteClick,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("map_paste_button")
                ) {
                    Icon(Icons.Filled.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("পেস্ট", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun CleanQuickStartSheet(
    locCmd: String,
    onPasteClick: () -> Unit,
    onRequestSms: () -> Unit,
    onSetupClick: () -> Unit,
    onManualClick: () -> Unit,
    onOpenGoogleTraffic: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
        shadowElevation = 10.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("এখনো ST-901 লোকেশন নেই", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "ডানপাশের বাটন থেকে রাস্তা, স্যাটেলাইট বা Google ট্রাফিক দেখুন",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onManualClick,
                    modifier = Modifier.testTag("empty_manual_coord_button")
                ) {
                    Icon(Icons.Filled.EditLocationAlt, contentDescription = "ম্যানুয়াল Lat/Lng")
                }
            }
            Button(
                onClick = onOpenGoogleTraffic,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .testTag("empty_open_google_traffic_button")
            ) {
                Icon(Icons.Filled.Traffic, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Google Maps-এ লাইভ ট্রাফিক দেখুন")
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = onPasteClick,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("empty_paste_sms_button")
                ) {
                    Icon(Icons.Filled.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("SMS পেস্ট", maxLines = 1)
                }
                FilledTonalButton(
                    onClick = onRequestSms,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("empty_send_669_button")
                ) {
                    Icon(Icons.Filled.Sms, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(locCmd, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onSetupClick,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("empty_setup_tracker_button")
                ) {
                    Icon(Icons.Filled.Checklist, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("সেটআপ", maxLines = 1)
                }
            }
        }
    }
}
