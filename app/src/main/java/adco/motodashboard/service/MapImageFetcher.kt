package adco.motodashboard.service

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

/**
 * Fetches static map images from map tile services.
 * Uses OpenStreetMap tiles by default (free, no API key required).
 * Keeps the position marker fixed at the center while tiles are shifted
 * by the sub-tile offset, so the surrounding area is always visible.
 */
object MapImageFetcher {
    
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()
    
    private const val CACHE_DIR = "map_cache"
    private const val TILE_SIZE = 256 // Standard OSM tile size
    private const val BITMAP_SIZE = 512 // Output bitmap size (2x2 tiles viewport)
    private const val GRID_SIZE = 3 // 3x3 tiles to cover shifting without gaps
    private const val DEFAULT_ZOOM = 16 // Higher zoom for better detail
    
    /**
     * Fetches a static map image with the GPS position fixed at the center and
     * a red marker. Tiles are shifted by the sub-tile pixel offset for smooth
     * movement, and the result is clipped to rounded corners.
     * Returns the cached file path, or null if fetch failed.
     */
    suspend fun fetchMapImage(context: Context, lat: Double, lng: Double): String? = withContext(Dispatchers.IO) {
        try {
            val cacheDir = File(context.cacheDir, CACHE_DIR)
            if (!cacheDir.exists()) cacheDir.mkdirs()

            // Read configured zoom level (default 16)
            val zoom = context.getSharedPreferences("moto_dashboard_widget_prefs", Context.MODE_PRIVATE)
                .getInt("map_zoom_level", 16)

            // Use lower precision for cache key (to avoid too many cached files)
            val latKey = (lat * 10000).toLong()
            val lngKey = (lng * 10000).toLong()
            val cacheKey = "map_${latKey}_${lngKey}_${zoom}"
            val cacheFile = File(cacheDir, "$cacheKey.png")
            
            // Return cached file if it exists and is recent (< 30 seconds)
            if (cacheFile.exists() && System.currentTimeMillis() - cacheFile.lastModified() < 30 * 1000) {
                return@withContext cacheFile.absolutePath
            }
            
            // Fractional tile coordinates for precise positioning
            val xFrac = lonToTileXFrac(lng, zoom)
            val yFrac = latToTileYFrac(lat, zoom)
            val tileX = xFrac.toInt()
            val tileY = yFrac.toInt()
            // Sub-tile pixel offset (0..256) of the GPS fix within the current tile
            val xOffset = ((xFrac - tileX) * TILE_SIZE).toFloat()
            val yOffset = ((yFrac - tileY) * TILE_SIZE).toFloat()
            
            // The GPS position maps to the center of the output bitmap.
            val centerX = BITMAP_SIZE / 2f
            val centerY = BITMAP_SIZE / 2f
            
            // Fetch 3x3 grid of tiles centered on the current tile
            val tiles = mutableListOf<Bitmap?>()
            for (dy in 0 until GRID_SIZE) {
                for (dx in 0 until GRID_SIZE) {
                    val tx = tileX + dx - 1
                    val ty = tileY + dy - 1
                    tiles.add(fetchTile(tx, ty, zoom))
                }
            }
            
            // Create output bitmap
            val composite = Bitmap.createBitmap(BITMAP_SIZE, BITMAP_SIZE, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(composite)
            
            // Clip to rounded corners so tiles don't overflow the rounded frame
            val density = context.resources.displayMetrics.density
            val cornerRadius = 14 * density
            val clipPath = Path().apply {
                addRoundRect(
                    RectF(0f, 0f, BITMAP_SIZE.toFloat(), BITMAP_SIZE.toFloat()),
                    cornerRadius, cornerRadius, Path.Direction.CW
                )
            }
            canvas.clipPath(clipPath)
            
            // Draw tiles shifted so the GPS fix lands exactly at the center
            var index = 0
            for (dy in 0 until GRID_SIZE) {
                for (dx in 0 until GRID_SIZE) {
                    tiles[index]?.let { tile ->
                        // Tile (dx,dy) covers grid slot (dx-1, dy-1) relative to the current tile.
                        // Its top-left in output = center - offset + (slot * TILE_SIZE)
                        val drawX = centerX - xOffset + ((dx - 1) * TILE_SIZE).toFloat()
                        val drawY = centerY - yOffset + ((dy - 1) * TILE_SIZE).toFloat()
                        canvas.drawBitmap(tile, drawX, drawY, null)
                    }
                    index++
                }
            }
            
            // Draw fixed red marker at the center (white outline + red dot)
            val outlinePaint = Paint().apply {
                color = Color.WHITE
                isAntiAlias = true
                style = Paint.Style.FILL
            }
            val markerPaint = Paint().apply {
                color = Color.RED
                isAntiAlias = true
                style = Paint.Style.FILL
            }
            canvas.drawCircle(centerX, centerY, 10f, outlinePaint)
            canvas.drawCircle(centerX, centerY, 7f, markerPaint)
            
            // Save to cache
            FileOutputStream(cacheFile).use { outputStream ->
                composite.compress(Bitmap.CompressFormat.PNG, 90, outputStream)
            }
            
            cacheFile.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
    
    /**
     * Fetches a single tile from OpenStreetMap.
     */
    private suspend fun fetchTile(tileX: Int, tileY: Int, zoom: Int): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val tileUrl = "https://tile.openstreetmap.org/$zoom/$tileX/$tileY.png"
            val request = Request.Builder()
                .url(tileUrl)
                .header("User-Agent", "MotoDashboard/1.0")
                .build()
            
            val response = client.newCall(request).execute()
            if (!response.isSuccessful) return@withContext null
            
            response.body?.byteStream()?.use { inputStream ->
                BitmapFactory.decodeStream(inputStream)
            }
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
     * Converts longitude to fractional tile X coordinate for precise positioning.
     */
    private fun lonToTileXFrac(lon: Double, zoom: Int): Double {
        val n = Math.pow(2.0, zoom.toDouble())
        return (lon + 180.0) / 360.0 * n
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
     * Converts latitude to fractional tile Y coordinate for precise positioning.
     */
    private fun latToTileYFrac(lat: Double, zoom: Int): Double {
        val n = Math.pow(2.0, zoom.toDouble())
        val latRad = Math.toRadians(lat)
        return (1.0 - Math.log(Math.tan(latRad) + 1.0 / Math.cos(latRad)) / Math.PI) / 2.0 * n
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
