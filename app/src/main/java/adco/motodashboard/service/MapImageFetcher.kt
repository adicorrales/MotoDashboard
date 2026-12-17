package adco.motodashboard.service

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Fetches static map images from map tile services.
 * Uses OpenStreetMap tiles by default (free, no API key required).
 */
object MapImageFetcher {
    
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()
    
    private const val CACHE_DIR = "map_cache"
    private const val MAP_WIDTH = 400
    private const val MAP_HEIGHT = 300
    private const val DEFAULT_ZOOM = 15
    
    /**
     * Fetches a static map image centered on the given coordinates.
     * Returns the cached file path, or null if fetch failed.
     */
    suspend fun fetchMapImage(context: Context, lat: Double, lng: Double): String? = withContext(Dispatchers.IO) {
        try {
            val cacheDir = File(context.cacheDir, CACHE_DIR)
            if (!cacheDir.exists()) cacheDir.mkdirs()
            
            val cacheKey = "map_${lat}_${lng}_${DEFAULT_ZOOM}"
            val cacheFile = File(cacheDir, "$cacheKey.png")
            
            // Return cached file if it exists and is recent (< 5 minutes)
            if (cacheFile.exists() && System.currentTimeMillis() - cacheFile.lastModified() < 5 * 60 * 1000) {
                return@withContext cacheFile.absolutePath
            }
            
            // Fetch map image from OpenStreetMap static map service
            // Using a simple tile-based approach
            val tileX = lonToTileX(lng, DEFAULT_ZOOM)
            val tileY = latToTileY(lat, DEFAULT_ZOOM)
            
            // Fetch the main tile
            val tileUrl = "https://tile.openstreetmap.org/$DEFAULT_ZOOM/$tileX/$tileY.png"
            val request = Request.Builder()
                .url(tileUrl)
                .header("User-Agent", "MotoDashboard/1.0")
                .build()
            
            val response = client.newCall(request).execute()
            if (!response.isSuccessful) return@withContext null
            
            val bitmap = response.body?.byteStream()?.use { inputStream ->
                BitmapFactory.decodeStream(inputStream)
            } ?: return@withContext null
            
            // Save to cache
            FileOutputStream(cacheFile).use { outputStream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 90, outputStream)
            }
            
            cacheFile.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
    
    /**
     * Converts longitude to tile X coordinate for the given zoom level.
     */
    private fun lonToTileX(lon: Double, zoom: Int): Int {
        val n = Math.pow(2.0, zoom.toDouble())
        return ((lon + 180.0) / 360.0 * n).toInt().coerceIn(0, n.toInt() - 1)
    }
    
    /**
     * Converts latitude to tile Y coordinate for the given zoom level.
     */
    private fun latToTileY(lat: Double, zoom: Int): Int {
        val n = Math.pow(2.0, zoom.toDouble())
        val latRad = Math.toRadians(lat)
        return ((1.0 - Math.log(Math.tan(latRad) + 1.0 / Math.cos(latRad)) / Math.PI) / 2.0 * n)
            .toInt().coerceIn(0, n.toInt() - 1)
    }
    
    /**
     * Clears the map image cache.
     */
    fun clearCache(context: Context) {
        val cacheDir = File(context.cacheDir, CACHE_DIR)
        if (cacheDir.exists()) {
            cacheDir.deleteRecursively()
        }
    }
}
