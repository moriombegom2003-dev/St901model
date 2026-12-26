package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.data.LocationPointEntity
import com.example.data.MapLayer
import com.example.data.TileCacheManager
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sinh
import kotlin.math.tan

private const val TILE_SIZE = 256.0
const val DEFAULT_BANGLADESH_LAT = 23.8103
const val DEFAULT_BANGLADESH_LNG = 90.4125

@Composable
fun OsmTrackerMap(
    activePoint: LocationPointEntity?,
    mapLayer: MapLayer,
    trailPoints: List<LocationPointEntity>,
    geofenceEnabled: Boolean,
    geofenceLat: Double?,
    geofenceLng: Double?,
    geofenceRadiusMeters: Int,
    isDarkTheme: Boolean,
    tileCacheManager: TileCacheManager,
    modifier: Modifier = Modifier,
    recenterSignal: Int = 0,
    showEmbeddedZoom: Boolean = true
) {
    val anchorLat = activePoint?.latitude ?: DEFAULT_BANGLADESH_LAT
    val anchorLng = activePoint?.longitude ?: DEFAULT_BANGLADESH_LNG
    val anchorKey = activePoint?.id ?: -1L

    var centerLat by remember(anchorKey) { mutableDoubleStateOf(anchorLat) }
    var centerLng by remember(anchorKey) { mutableDoubleStateOf(anchorLng) }
    var zoom by remember { mutableIntStateOf(if (activePoint != null) 15 else 12) }
    var mapSize by remember { mutableStateOf(IntSize.Zero) }

    val loadedTiles = remember { mutableStateMapOf<String, Bitmap>() }
    var tileTrigger by remember { mutableIntStateOf(0) }

    LaunchedEffect(recenterSignal) {
        if (recenterSignal > 0) {
            centerLat = anchorLat
            centerLng = anchorLng
            tileCacheManager.clearFailures()
            tileTrigger += 1
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "beacon_pulse")
    val pulseProgress by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_ring"
    )

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val amber = MaterialTheme.colorScheme.tertiary
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    val bgColor = MaterialTheme.colorScheme.background

    val tilePaint = remember(isDarkTheme, mapLayer) {
        if (!isDarkTheme || mapLayer == MapLayer.SATELLITE) {
            Paint(Paint.FILTER_BITMAP_FLAG)
        } else {
            val invert = ColorMatrix(
                floatArrayOf(
                    -0.84f, 0f, 0f, 0f, 240f,
                    0f, -0.89f, 0f, 0f, 228f,
                    0f, 0f, -0.89f, 0f, 232f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            val tint = ColorMatrix()
            tint.setSaturation(0.28f)
            invert.postConcat(tint)
            Paint(Paint.FILTER_BITMAP_FLAG).apply {
                colorFilter = ColorMatrixColorFilter(invert)
            }
        }
    }

    val visibleRange = remember(centerLat, centerLng, zoom, mapSize) {
        if (mapSize.width == 0 || mapSize.height == 0) return@remember null
        val worldCenterX = lngToWorldX(centerLng, zoom)
        val worldCenterY = latToWorldY(centerLat, zoom)
        val leftX = worldCenterX - mapSize.width / 2.0
        val topY = worldCenterY - mapSize.height / 2.0
        val maxTile = (1 shl zoom) - 1
        val minTx = floor(leftX / TILE_SIZE).toInt()
        val maxTx = floor((leftX + mapSize.width) / TILE_SIZE).toInt()
        val minTy = floor(topY / TILE_SIZE).toInt().coerceIn(0, maxTile)
        val maxTy = floor((topY + mapSize.height) / TILE_SIZE).toInt().coerceIn(0, maxTile)
        TileRange(minTx, maxTx, minTy, maxTy, leftX, topY)
    }

    LaunchedEffect(visibleRange, zoom, mapLayer, tileTrigger) {
        val range = visibleRange ?: return@LaunchedEffect
        val maxTile = (1 shl zoom)
        for (tx in range.minTx..range.maxTx) {
            for (ty in range.minTy..range.maxTy) {
                val wrappedX = ((tx % maxTile) + maxTile) % maxTile
                val key = "${mapLayer.name}/$zoom/$wrappedX/$ty"
                if (loadedTiles.containsKey(key)) continue
                tileCacheManager.getCached(mapLayer, zoom, wrappedX, ty)?.let {
                    loadedTiles[key] = it
                    continue
                }
                launch {
                    val bmp = tileCacheManager.loadTile(mapLayer, zoom, wrappedX, ty)
                    if (bmp != null) {
                        loadedTiles[key] = bmp
                    }
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
            .onSizeChanged { mapSize = it }
            .pointerInput(zoom) {
                detectTransformGestures { _, pan, gestureZoom, _ ->
                    val worldX = lngToWorldX(centerLng, zoom) - pan.x
                    val worldY = latToWorldY(centerLat, zoom) - pan.y
                    centerLng = worldXToLng(worldX, zoom).coerceIn(-180.0, 180.0)
                    centerLat = worldYToLat(worldY, zoom).coerceIn(-85.0, 85.0)
                    if (gestureZoom > 1.24f && zoom < 18) zoom += 1
                    else if (gestureZoom < 0.78f && zoom > 3) zoom -= 1
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val worldCenterX = lngToWorldX(centerLng, zoom)
            val worldCenterY = latToWorldY(centerLat, zoom)
            val leftX = worldCenterX - size.width / 2.0
            val topY = worldCenterY - size.height / 2.0
            val maxTile = 1 shl zoom

            // Subtle coordinate fallback grid
            val step = 64.dp.toPx()
            var gx = 0f
            while (gx < size.width) {
                drawLine(gridColor, Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1f)
                gx += step
            }
            var gy = 0f
            while (gy < size.height) {
                drawLine(gridColor, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
                gy += step
            }

            // Tiles (Street OSM or Satellite Esri)
            val minTx = floor(leftX / TILE_SIZE).toInt()
            val maxTx = floor((leftX + size.width) / TILE_SIZE).toInt()
            val minTy = floor(topY / TILE_SIZE).toInt().coerceIn(0, maxTile - 1)
            val maxTy = floor((topY + size.height) / TILE_SIZE).toInt().coerceIn(0, maxTile - 1)

            drawIntoCanvas { canvas ->
                for (tx in minTx..maxTx) {
                    for (ty in minTy..maxTy) {
                        val wrappedX = ((tx % maxTile) + maxTile) % maxTile
                        val bmp = loadedTiles["${mapLayer.name}/$zoom/$wrappedX/$ty"] ?: continue
                        val drawX = (tx * TILE_SIZE - leftX).toFloat()
                        val drawY = (ty * TILE_SIZE - topY).toFloat()
                        val dst = android.graphics.RectF(
                            drawX,
                            drawY,
                            drawX + TILE_SIZE.toFloat() + 1f,
                            drawY + TILE_SIZE.toFloat() + 1f
                        )
                        canvas.nativeCanvas.drawBitmap(bmp, null, dst, tilePaint)
                    }
                }
            }

            // Geofence circle
            if (geofenceEnabled && geofenceLat != null && geofenceLng != null) {
                val gxPos = (lngToWorldX(geofenceLng, zoom) - leftX).toFloat()
                val gyPos = (latToWorldY(geofenceLat, zoom) - topY).toFloat()
                val metersPerPx = (156543.03392 * cos(geofenceLat * PI / 180.0)) / 2.0.pow(zoom)
                val radiusPx = (geofenceRadiusMeters / metersPerPx).toFloat().coerceAtLeast(18f)
                drawCircle(
                    color = amber.copy(alpha = 0.14f),
                    radius = radiusPx,
                    center = Offset(gxPos, gyPos)
                )
                drawCircle(
                    color = amber.copy(alpha = 0.85f),
                    radius = radiusPx,
                    center = Offset(gxPos, gyPos),
                    style = Stroke(width = 2.dp.toPx())
                )
            }

            // Route history trail polyline
            if (trailPoints.size > 1) {
                val chronological = trailPoints.asReversed()
                val path = Path()
                chronological.forEachIndexed { idx, pt ->
                    val px = (lngToWorldX(pt.longitude, zoom) - leftX).toFloat()
                    val py = (latToWorldY(pt.latitude, zoom) - topY).toFloat()
                    if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                drawPath(
                    path = path,
                    color = secondary.copy(alpha = 0.35f),
                    style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = path,
                    color = secondary,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                chronological.forEach { pt ->
                    val px = (lngToWorldX(pt.longitude, zoom) - leftX).toFloat()
                    val py = (latToWorldY(pt.latitude, zoom) - topY).toFloat()
                    drawCircle(color = Color.White, radius = 4.dp.toPx(), center = Offset(px, py))
                    drawCircle(color = secondary, radius = 2.5.dp.toPx(), center = Offset(px, py))
                }
            }

            // Pulsing active ST-901 tracker marker (only when real coordinate exists!)
            if (activePoint != null) {
                val mx = (lngToWorldX(activePoint.longitude, zoom) - leftX).toFloat()
                val my = (latToWorldY(activePoint.latitude, zoom) - topY).toFloat()
                val markerColor = if (activePoint.isValidFix()) primaryColor else amber

                drawCircle(
                    color = markerColor.copy(alpha = (1f - pulseProgress) * 0.45f),
                    radius = (14.dp.toPx() + pulseProgress * 34.dp.toPx()),
                    center = Offset(mx, my)
                )
                drawCircle(
                    color = markerColor.copy(alpha = 0.28f),
                    radius = 18.dp.toPx(),
                    center = Offset(mx, my)
                )
                drawCircle(
                    color = Color.White,
                    radius = 11.dp.toPx(),
                    center = Offset(mx, my)
                )
                drawCircle(
                    color = markerColor,
                    radius = 8.dp.toPx(),
                    center = Offset(mx, my)
                )
            }
        }

        if (showEmbeddedZoom) {
            // Left-side sleek vertical zoom pill (TrackPro style, 48dp touch targets)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                tonalElevation = 4.dp,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 12.dp, top = 40.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(
                        onClick = { if (zoom < 18) zoom += 1 },
                        modifier = Modifier.testTag("map_zoom_in_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "জুম ইন")
                    }
                    IconButton(
                        onClick = { if (zoom > 3) zoom -= 1 },
                        modifier = Modifier.testTag("map_zoom_out_button")
                    ) {
                        Icon(Icons.Filled.Remove, contentDescription = "জুম আউট")
                    }
                }
            }
        }

        // Attribution pill
        Surface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 12.dp, top = 90.dp),
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.82f)
        ) {
            Text(
                text = when (mapLayer) {
                    MapLayer.STREET -> "© OpenStreetMap • Z$zoom"
                    MapLayer.SATELLITE -> "© Esri Imagery • Z$zoom"
                    MapLayer.GOOGLE_TRAFFIC -> "Google Maps"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}

private data class TileRange(
    val minTx: Int,
    val maxTx: Int,
    val minTy: Int,
    val maxTy: Int,
    val leftX: Double,
    val topY: Double
)

private fun lngToWorldX(lng: Double, zoom: Int): Double {
    val mapSize = TILE_SIZE * (1 shl zoom)
    return ((lng + 180.0) / 360.0) * mapSize
}

private fun latToWorldY(lat: Double, zoom: Int): Double {
    val clamped = lat.coerceIn(-85.0511, 85.0511)
    val rad = clamped * PI / 180.0
    val mapSize = TILE_SIZE * (1 shl zoom)
    return ((1.0 - ln(tan(rad) + 1.0 / cos(rad)) / PI) / 2.0) * mapSize
}

private fun worldXToLng(worldX: Double, zoom: Int): Double {
    val mapSize = TILE_SIZE * (1 shl zoom)
    return (worldX / mapSize) * 360.0 - 180.0
}

private fun worldYToLat(worldY: Double, zoom: Int): Double {
    val mapSize = TILE_SIZE * (1 shl zoom)
    val n = PI - 2.0 * PI * (worldY / mapSize)
    return (180.0 / PI) * atan(sinh(n))
}
