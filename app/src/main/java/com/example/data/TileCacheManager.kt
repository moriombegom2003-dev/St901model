package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

enum class MapLayer(val labelBn: String) {
    STREET("রাস্তা"),
    SATELLITE("স্যাটেলাইট"),
    GOOGLE_TRAFFIC("Google ট্রাফিক")
}

class TileCacheManager(context: Context) {
    private val cacheDir = File(context.applicationContext.cacheDir, "map_tiles_v2").apply { mkdirs() }
    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private val memoryCache = object : LruCache<String, Bitmap>(96) {}
    private val failedKeys = mutableSetOf<String>()

    fun getCached(layer: MapLayer, z: Int, x: Int, y: Int): Bitmap? {
        return memoryCache.get("${layer.name}/$z/$x/$y")
    }

    suspend fun loadTile(layer: MapLayer, z: Int, x: Int, y: Int): Bitmap? = withContext(Dispatchers.IO) {
        if (layer == MapLayer.GOOGLE_TRAFFIC) return@withContext null
        val key = "${layer.name}/$z/$x/$y"
        memoryCache.get(key)?.let { return@withContext it }

        val diskFile = File(cacheDir, "${layer.name}_${z}_${x}_${y}.img")
        if (diskFile.exists() && diskFile.length() > 128L) {
            val decoded = BitmapFactory.decodeFile(diskFile.absolutePath)
            if (decoded != null) {
                memoryCache.put(key, decoded)
                return@withContext decoded
            }
        }

        if (failedKeys.contains(key)) return@withContext null

        val url = when (layer) {
            MapLayer.STREET -> "https://tile.openstreetmap.org/$z/$x/$y.png"
            MapLayer.SATELLITE ->
                "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/$z/$y/$x"
            MapLayer.GOOGLE_TRAFFIC -> return@withContext null
        }

        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "ST901TrackAndroid/1.1 (personal-gps-companion)")
            .build()

        return@withContext try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    failedKeys.add(key)
                    return@use null
                }
                val bytes = response.body?.bytes() ?: return@use null
                val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@use null
                runCatching { diskFile.writeBytes(bytes) }
                memoryCache.put(key, bitmap)
                bitmap
            }
        } catch (_: Exception) {
            failedKeys.add(key)
            null
        }
    }

    fun clearFailures() {
        failedKeys.clear()
    }
}
