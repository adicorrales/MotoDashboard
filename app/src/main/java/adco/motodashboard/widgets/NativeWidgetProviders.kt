package adco.motodashboard.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.RemoteViews
import adco.motodashboard.R
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Shared helper to map accent color to the matching rounded border drawable.
 */
fun borderDrawableForColor(color: Int): Int = when (color) {
    0xFFFF6B00.toInt() -> R.drawable.widget_border_orange
    0xFFFFB300.toInt() -> R.drawable.widget_border_amber
    0xFF10B981.toInt() -> R.drawable.widget_border_green
    0xFFEC4899.toInt() -> R.drawable.widget_border_pink
    0xFF8B5CF6.toInt() -> R.drawable.widget_border_violet
    else -> R.drawable.widget_border_blue
}

/**
 * Applies accent color to border and footer of a RemoteViews.
 */
fun applyAccent(views: RemoteViews, accentColor: Int) {
    views.setInt(R.id.border, "setBackgroundResource", borderDrawableForColor(accentColor))
    views.setInt(R.id.footer, "setTextColor", accentColor)
}

// ─── Speedometer ───────────────────────────────────────────────────────────────

class SpeedometerWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateSpeedometer(context, appWidgetManager, appWidgetIds)
    }

    companion object {
        fun updateSpeedometer(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
            val prefs = context.getSharedPreferences("moto_dashboard_widget_prefs", Context.MODE_PRIVATE)
            val speed = prefs.getInt("current_speed", 0)
            val trip = prefs.getFloat("trip_distance", 0f)
            val accent = prefs.getInt("accent_color", 0xFF00D2FF.toInt())

            for (id in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_speedometer)
                views.setTextViewText(R.id.speed_value, "$speed")
                views.setTextViewText(R.id.speed_trip, "TRIP ${String.format(Locale.US, "%.1f", trip)} km")
                applyAccent(views, accent)
                appWidgetManager.updateAppWidget(id, views)
            }
        }
    }
}

// ─── Battery ──────────────────────────────────────────────────────────────────

class BatteryWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateBattery(context, appWidgetManager, appWidgetIds)
    }

    companion object {
        fun updateBattery(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
            val prefs = context.getSharedPreferences("moto_dashboard_widget_prefs", Context.MODE_PRIVATE)
            val accent = prefs.getInt("accent_color", 0xFF00D2FF.toInt())

            val batteryStatus = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = batteryStatus?.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = batteryStatus?.getIntExtra(android.os.BatteryManager.EXTRA_SCALE, -1) ?: 100
            val pct = if (level >= 0 && scale > 0) (level * 100 / scale) else 0
            val status = batteryStatus?.getIntExtra(android.os.BatteryManager.EXTRA_STATUS, -1) ?: -1
            val charging = status == android.os.BatteryManager.BATTERY_STATUS_CHARGING || status == android.os.BatteryManager.BATTERY_STATUS_FULL
            val statusText = if (charging) "⚡ Charging" else "🔋 Discharging"

            for (id in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_battery)
                views.setTextViewText(R.id.battery_value, "$pct%")
                views.setTextViewText(R.id.battery_status, statusText)
                applyAccent(views, accent)
                appWidgetManager.updateAppWidget(id, views)
            }
        }
    }
}

// ─── Compass ──────────────────────────────────────────────────────────────────

class CompassWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateCompass(context, appWidgetManager, appWidgetIds)
    }

    companion object {
        private val directions = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")

        fun updateCompass(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
            val prefs = context.getSharedPreferences("moto_dashboard_widget_prefs", Context.MODE_PRIVATE)
            val headingIndex = prefs.getInt("compass_heading_index", 0)
            val cardinal = prefs.getString("compass_cardinal", directions[headingIndex % directions.size]) ?: "N"
            val degrees = prefs.getInt("compass_degrees", headingIndex * 45)
            val displayMode = prefs.getString("compass_display_mode", "cardinal") ?: "cardinal"
            val accent = prefs.getInt("accent_color", 0xFF00D2FF.toInt())

            val main = if (displayMode == "degrees") "${degrees}°" else cardinal
            val sub = if (displayMode == "degrees") cardinal else "${degrees}°"

            for (id in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_compass)
                views.setTextViewText(R.id.compass_value, main)
                views.setTextViewText(R.id.compass_sub, "$sub · Tap to toggle")
                views.setOnClickPendingIntent(R.id.border, togglePendingIntent(context))
                applyAccent(views, accent)
                appWidgetManager.updateAppWidget(id, views)
            }
        }

        private fun togglePendingIntent(context: Context): PendingIntent {
            val intent = Intent(context, CompassToggleReceiver::class.java)
            return PendingIntent.getBroadcast(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}

// ─── Weather (temp + POP only) ────────────────────────────────────────────────

class WeatherWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateWeather(context, appWidgetManager, appWidgetIds)
    }

    companion object {
        fun updateWeather(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
            val prefs = context.getSharedPreferences("moto_dashboard_widget_prefs", Context.MODE_PRIVATE)
            val temp = prefs.getInt("weather_temp", 0)
            val pop = prefs.getInt("weather_pop", 0)
            val accent = prefs.getInt("accent_color", 0xFF00D2FF.toInt())

            val popColor = if (pop > 50) 0xFFFF5555.toInt() else 0xFF00FF88.toInt()

            for (id in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_weather)
                views.setTextViewText(R.id.weather_temp, "${temp}°C")
                views.setTextViewText(R.id.weather_pop, "$pop%")
                views.setInt(R.id.weather_pop, "setTextColor", popColor)
                applyAccent(views, accent)
                appWidgetManager.updateAppWidget(id, views)
            }
        }
    }
}

// ─── Ride Status ──────────────────────────────────────────────────────────────

class RideStatusWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateRideStatus(context, appWidgetManager, appWidgetIds)
    }

    companion object {
        fun updateRideStatus(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
            val prefs = context.getSharedPreferences("moto_dashboard_widget_prefs", Context.MODE_PRIVATE)
            val maxSpeed = prefs.getInt("max_speed", 0)
            val rideStart = prefs.getLong("ride_start_time", 0L)
            val duration = if (rideStart > 0L) {
                val ms = System.currentTimeMillis() - rideStart
                String.format(Locale.US, "%02d:%02d", ms / 3600000, (ms % 3600000) / 60000)
            } else "00:00"
            val gpsStatus = prefs.getString("gps_status", "NO FIX") ?: "NO FIX"
            val gpsFixed = prefs.getBoolean("gps_fixed", false)
            val accent = prefs.getInt("accent_color", 0xFF00D2FF.toInt())

            val gpsColor = when {
                gpsFixed -> 0xFF00FF88.toInt()                        // green: locked
                gpsStatus.startsWith("LOW ACC") -> 0xFFFFB300.toInt() // amber: poor accuracy
                else -> 0xFFFF5555.toInt()                            // red: no fix / no permission
            }

            val pendingReset = prefs.getLong("ride_reset_pending", 0L)
            val resetArmed = pendingReset > 0L &&
                    (System.currentTimeMillis() - pendingReset) < RideStatusResetReceiver.CONFIRM_WINDOW_MS

            for (id in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_ride_status)
                views.setTextViewText(R.id.ride_max, "$maxSpeed")
                views.setTextViewText(R.id.ride_time, duration)
                views.setTextViewText(R.id.ride_gps, gpsStatus)
                views.setTextColor(R.id.ride_gps, gpsColor)
                applyAccent(views, accent)
                if (resetArmed) {
                    views.setTextViewText(R.id.footer, "TAP AGAIN TO RESET")
                    views.setTextColor(R.id.footer, 0xFFFF5555.toInt())
                }
                views.setOnClickPendingIntent(R.id.border, resetPendingIntent(context))
                appWidgetManager.updateAppWidget(id, views)
            }
        }

        private fun resetPendingIntent(context: Context): PendingIntent {
            val intent = Intent(context, RideStatusResetReceiver::class.java)
            return PendingIntent.getBroadcast(
                context,
                100,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}

// ─── Speed Dial ───────────────────────────────────────────────────────────────

class SpeedDialWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateSpeedDial(context, appWidgetManager, appWidgetIds)
    }

    companion object {
        fun updateSpeedDial(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
            val prefs = context.getSharedPreferences("moto_dashboard_widget_prefs", Context.MODE_PRIVATE)
            val name1 = prefs.getString("speeddial_name_1", "Emergency") ?: "Emergency"
            val name2 = prefs.getString("speeddial_name_2", "Home") ?: "Home"
            val name3 = prefs.getString("speeddial_name_3", "Mechanic") ?: "Mechanic"
            val phone1 = prefs.getString("speeddial_phone_1", "911") ?: "911"
            val phone2 = prefs.getString("speeddial_phone_2", "555-0101") ?: "555-0101"
            val phone3 = prefs.getString("speeddial_phone_3", "555-0199") ?: "555-0199"
            val accent = prefs.getInt("accent_color", 0xFF00D2FF.toInt())

            for (id in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_speed_dial)
                views.setTextViewText(R.id.contact1_text, "📞 $name1")
                views.setTextViewText(R.id.contact2_text, "📞 $name2")
                views.setTextViewText(R.id.contact3_text, "📞 $name3")
                views.setOnClickPendingIntent(R.id.contact1, dialPendingIntent(context, 1, phone1))
                views.setOnClickPendingIntent(R.id.contact2, dialPendingIntent(context, 2, phone2))
                views.setOnClickPendingIntent(R.id.contact3, dialPendingIntent(context, 3, phone3))
                applyAccent(views, accent)
                appWidgetManager.updateAppWidget(id, views)
            }
        }

        private fun dialPendingIntent(context: Context, requestCode: Int, phone: String): PendingIntent {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
            return PendingIntent.getActivity(context, requestCode, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }
    }
}

// ─── Media ────────────────────────────────────────────────────────────────────

class MediaWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateMedia(context, appWidgetManager, appWidgetIds)
    }

    companion object {
        fun updateMedia(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
            val prefs = context.getSharedPreferences("moto_dashboard_widget_prefs", Context.MODE_PRIVATE)
            val accent = prefs.getInt("accent_color", 0xFF00D2FF.toInt())
            val am = context.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
            val musicActive = am.isMusicActive
            val isPlaying = prefs.getBoolean("media_playing", musicActive)
            // Song title/artist are populated by MediaNotificationListener when a
            // media session is active; fall back to a neutral label otherwise.
            val title = prefs.getString("media_title", null) ?: if (musicActive) "Audio" else "No Audio"
            val artist = prefs.getString("media_artist", null) ?: if (musicActive) "" else "Start playing music"

            for (id in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_media)
                views.setTextViewText(R.id.media_title, title)
                views.setTextViewText(R.id.media_artist, artist)
                views.setImageViewResource(R.id.media_play, if (isPlaying) R.drawable.ic_media_pause else R.drawable.ic_media_play)
                views.setOnClickPendingIntent(R.id.media_prev, mediaPendingIntent(context, 10, "MEDIA_PREV"))
                views.setOnClickPendingIntent(R.id.media_play, mediaPendingIntent(context, 11, "MEDIA_PLAY_PAUSE"))
                views.setOnClickPendingIntent(R.id.media_next, mediaPendingIntent(context, 12, "MEDIA_NEXT"))
                applyAccent(views, accent)
                appWidgetManager.updateAppWidget(id, views)
            }
        }

        private fun mediaPendingIntent(context: Context, requestCode: Int, action: String): PendingIntent {
            val intent = Intent(context, MediaButtonReceiver::class.java).apply {
                this.action = action
            }
            return PendingIntent.getBroadcast(context, requestCode, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }
    }
}

// ─── Map ──────────────────────────────────────────────────────────────────────

class MapWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateMap(context, appWidgetManager, appWidgetIds)
    }

    companion object {
        fun updateMap(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
            val prefs = context.getSharedPreferences("moto_dashboard_widget_prefs", Context.MODE_PRIVATE)
            val lat = prefs.getFloat("latitude", 0f).toDouble()
            val lng = prefs.getFloat("longitude", 0f).toDouble()
            val gpsStatus = prefs.getString("gps_status", "SEARCHING...") ?: "SEARCHING..."
            val accent = prefs.getInt("accent_color", 0xFF00D2FF.toInt())

            // Load cached map bitmap from a fixed path
            val cacheDir = File(context.cacheDir, "map_cache")
            val mapBitmap = if (cacheDir.exists()) {
                val files = cacheDir.listFiles { f -> f.name.endsWith(".png") }
                files?.maxByOrNull { it.lastModified() }?.let { BitmapFactory.decodeFile(it.absolutePath) }
            } else null

            for (id in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_map)
                if (mapBitmap != null) {
                    views.setImageViewBitmap(R.id.map_image, mapBitmap)
                }
                views.setTextViewText(R.id.map_gps_status, gpsStatus)
                views.setInt(R.id.border, "setBackgroundResource", borderDrawableForColor(accent))
                appWidgetManager.updateAppWidget(id, views)
            }
        }
    }
}
