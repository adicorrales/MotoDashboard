package adco.motodashboard.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.appwidget.AppWidgetManager
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Geocoder
import android.location.Location
import android.os.Build
import android.os.IBinder
import android.os.Looper
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import adco.motodashboard.MainActivity
import adco.motodashboard.R
import adco.motodashboard.service.MapImageFetcher
import adco.motodashboard.widgets.*
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.*
import java.util.Locale

/**
 * Foreground service that runs ONLY when the motorcycle is in use.
 * 
 * Started by MotoBtReceiver (BT connected + charging) or PowerConnectionReceiver
 * (charging started + BT connected). Stops itself when BT disconnects or charging stops.
 * 
 * When not on the motorcycle, this service doesn't run at all → zero battery impact.
 */
class DashboardService : Service(), SensorEventListener {

    companion object {
        const val TAG = "DashboardService"
        const val CHANNEL_ID = "moto_dashboard_channel"
        const val NOTIFICATION_ID = 1001
        const val PREFS_NAME = "moto_dashboard_widget_prefs"

        // Refresh intervals while riding
        // Native RemoteViews widgets can update much more frequently than Glance.
        const val WIDGET_REFRESH_MS = 30_000L           // 30s
        const val WEATHER_REFRESH_MS = 30 * 60_000L     // 30min default

        fun start(context: Context) {
            val intent = Intent(context, DashboardService::class.java)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (e: Exception) {
                // ForegroundServiceStartNotAllowedException / SecurityException on
                // Android 12+ when starting from the background without a valid
                // exemption (e.g. missing ACCESS_BACKGROUND_LOCATION).
                android.util.Log.e(TAG, "Could not start DashboardService", e)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, DashboardService::class.java))
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val prefs by lazy { getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }
    private lateinit var fusedLocationClient: com.google.android.gms.location.FusedLocationProviderClient
    private lateinit var sensorManager: SensorManager
    private var lastLocation: Location? = null
    private var locationCallback: LocationCallback? = null
    private var weatherJob: Job? = null
    private var widgetRefreshJob: Job? = null
    private var lastCompassRefresh = 0L
    private var lastWidgetRefresh = 0L
    private var started = false
    private var receiverRegistered = false
    private val handler = android.os.Handler(android.os.Looper.getMainLooper())
    private var stopRunnable: Runnable? = null

    // ─── Broadcast receiver for BT disconnect / power changes ─────────────────

    private val eventReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                    val device: BluetoothDevice? = when {
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
                            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                        else ->
                            @Suppress("DEPRECATION")
                            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    }
                    val targetAddress = prefs.getString("moto_bt_address", null)
                    if (targetAddress == null || device?.address == targetAddress) {
                        // Motorcycle BT disconnected — stop after a grace period
                        // (tolerates a brief reconnect while riding).
                        scheduleStopAfter(30_000L)
                    }
                }
                Intent.ACTION_POWER_DISCONNECTED -> {
                    // Unplugged — stop after a grace period
                    scheduleStopAfter(30_000L)
                }
            }
        }
    }

    private fun scheduleStopAfter(delayMs: Long) {
        stopRunnable?.let { handler.removeCallbacks(it) }
        stopRunnable = Runnable {
            // Only stop if the ride conditions are clearly no longer met.
            if (!RideCondition.isRideActive(this@DashboardService)) {
                android.util.Log.d(TAG, "Stop conditions confirmed — stopping service")
                stopSelf()
            } else {
                android.util.Log.d(TAG, "Conditions still met — keeping service alive")
            }
        }
        handler.postDelayed(stopRunnable!!, delayMs)
    }

    // ─── Lifecycle ────────────────────────────────────────────────────────────

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager

        if (!prefs.contains("ride_start_time")) {
            prefs.edit().putLong("ride_start_time", System.currentTimeMillis()).apply()
        }

        // Clear any stale GPS status left over from a previous app version so the
        // widget never shows an outdated format (e.g. the old "FIXED • 3m" string).
        prefs.edit()
            .putString("gps_status", "NO FIX")
            .putBoolean("gps_fixed", false)
            .apply()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        android.util.Log.d(TAG, "=== Service starting (action=${intent?.action}) ===")

        // On a sticky restart (null intent) the previous process was killed by the
        // system/OEM. Re-check the ride conditions: if the bike is gone, do not
        // linger — stop immediately and do not ask to be restarted again.
        if (intent == null && !started) {
            if (!RideCondition.isRideActive(this)) {
                android.util.Log.d(TAG, "Sticky restart but ride no longer active → stopping")
                stopSelf()
                return START_NOT_STICKY
            }
        }

        if (!started) {
            try {
                // The 3-arg startForeground overload (with FGS type) is API 29+.
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(NOTIFICATION_ID, buildNotification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
                } else {
                    startForeground(NOTIFICATION_ID, buildNotification())
                }
                started = true
                android.util.Log.d(TAG, "Foreground service started")
            } catch (e: Exception) {
                // Typically SecurityException / ForegroundServiceStartNotAllowedException
                // when started from the background without ACCESS_BACKGROUND_LOCATION.
                android.util.Log.e(TAG, "Failed to promote to foreground service", e)
                stopSelf()
                return START_NOT_STICKY
            }

            registerEventReceiver()

            // Start all sensors immediately
            android.util.Log.d(TAG, "Starting sensors...")
            startLocationUpdates()
            startCompassSensor()
            android.util.Log.d(TAG, "Sensors started")

            // Start periodic refresh loops
            startWeatherLoop()
            startWidgetRefreshLoop()
            android.util.Log.d(TAG, "Refresh loops started")

            // Initial weather fetch
            serviceScope.launch {
                android.util.Log.d(TAG, "Fetching initial weather...")
                WeatherFetcher.fetch(this@DashboardService)
                android.util.Log.d(TAG, "Initial weather fetched, refreshing widgets...")
                refreshWidgets()
                android.util.Log.d(TAG, "Widgets refreshed")
            }
        }

        android.util.Log.d(TAG, "=== Service fully started ===")
        // Schedule the watchdog to restart us if we get killed unexpectedly.
        ServiceWatchdog.schedule(this@DashboardService)
        return START_STICKY // Restart if killed while the ride is still active
    }

    private fun registerEventReceiver() {
        if (receiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(eventReceiver, filter, RECEIVER_EXPORTED)
        } else {
            registerReceiver(eventReceiver, filter)
        }
        receiverRegistered = true
    }

    override fun onDestroy() {
        started = false
        stopRunnable?.let { handler.removeCallbacks(it) }
        stopLocationUpdates()
        stopCompassSensor()
        weatherJob?.cancel()
        widgetRefreshJob?.cancel()
        if (receiverRegistered) {
            try { unregisterReceiver(eventReceiver) } catch (_: Exception) {}
            receiverRegistered = false
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent): IBinder? = null

    // ─── Notification ─────────────────────────────────────────────────────────

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Moto Dashboard",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Active while riding"
                setShowBadge(false)
            }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val pendingIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Moto Dashboard")
            .setContentText("Riding — GPS active")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setCategory(Notification.CATEGORY_SERVICE)
            .build()
    }

    // ─── Location / GPS ───────────────────────────────────────────────────────

    private fun startLocationUpdates() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED
        ) {
            prefs.edit().putString("gps_status", "NO PERMISSION").apply()
            return
        }

        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1000L)
            .setMinUpdateDistanceMeters(1f)
            .setWaitForAccurateLocation(false)
            .build()

        locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { processLocation(it) }
            }
        }
        fusedLocationClient.requestLocationUpdates(request, locationCallback!!, Looper.getMainLooper())
    }

    private fun stopLocationUpdates() {
        locationCallback?.let { fusedLocationClient.removeLocationUpdates(it) }
        locationCallback = null
    }

    private fun processLocation(location: Location) {
        android.util.Log.d("DashboardService", "Processing location: lat=${location.latitude}, lon=${location.longitude}, speed=${location.speed}")
        val editor = prefs.edit()

        // Speed (m/s → km/h)
        val speedKmh = if (location.hasSpeed() && location.speed >= 0) {
            (location.speed * 3.6).toInt()
        } else 0
        editor.putInt("current_speed", speedKmh)
        android.util.Log.d("DashboardService", "Speed: $speedKmh km/h")

        // Max speed
        val prevMax = prefs.getInt("max_speed", 0)
        if (speedKmh > prevMax) editor.putInt("max_speed", speedKmh)

        // Trip distance
        lastLocation?.let { last ->
            if (last.accuracy < 50f && location.accuracy < 50f) {
                val dist = last.distanceTo(location)
                if (dist < 500f) {
                    val trip = prefs.getFloat("trip_distance", 0f)
                    editor.putFloat("trip_distance", trip + dist / 1000f)
                }
            }
        }

        // Coordinates
        editor.putFloat("latitude", location.latitude.toFloat())
        editor.putFloat("longitude", location.longitude.toFloat())

        // GPS status: the green color already signals "locked", so show only the
        // accuracy when fixed; keep the label only for poor accuracy.
        val acc = location.accuracy.toInt()
        val fixed = acc < 30
        val status = if (fixed) "${acc}m" else "LOW ACC • ${acc}m"
        editor.putString("gps_status", status)
        editor.putBoolean("gps_fixed", fixed)

        // Ride duration
        val rideStart = prefs.getLong("ride_start_time", System.currentTimeMillis())
        val durationMs = System.currentTimeMillis() - rideStart
        val h = durationMs / 3600000
        val m = (durationMs % 3600000) / 60000
        editor.putString("ride_duration", String.format(Locale.US, "%02d:%02d", h, m))

        editor.apply()
        lastLocation = location

        // Geocode + fetch map image (async)
        serviceScope.launch(Dispatchers.IO) {
            val name = reverseGeocode(location.latitude, location.longitude)
            if (name != null) {
                prefs.edit().putString("current_location_name", name).apply()
            }
            // Pre-fetch map image for the widget
            MapImageFetcher.fetchMapImage(this@DashboardService, location.latitude, location.longitude)
            refreshWidgets()
        }
    }

    private fun reverseGeocode(lat: Double, lon: Double): String? {
        return try {
            val geocoder = Geocoder(this, Locale.getDefault())
            @Suppress("DEPRECATION")
            val addresses = geocoder.getFromLocation(lat, lon, 1)
            addresses?.firstOrNull()?.let { addr ->
                addr.thoroughfare ?: addr.featureName ?: addr.subLocality ?: addr.locality ?: "Unknown"
            }
        } catch (_: Exception) { null }
    }

    // ─── Compass ──────────────────────────────────────────────────────────────

    private fun startCompassSensor() {
        val rotationVector = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        if (rotationVector != null) {
            sensorManager.registerListener(this, rotationVector, SensorManager.SENSOR_DELAY_UI)
        }
    }

    private fun stopCompassSensor() {
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type != Sensor.TYPE_ROTATION_VECTOR) return

        val rotationMatrix = FloatArray(9)
        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)

        // The raw azimuth tracks the device's +Y (top) axis, which in a landscape
        // mount points sideways — hence the wrong readings. Remap so the result's
        // Y axis is the device's Z axis (out of the screen), which corresponds to
        // the direction of travel in the field mount.
        val remapped = FloatArray(9)
        SensorManager.remapCoordinateSystem(
            rotationMatrix,
            SensorManager.AXIS_X,
            SensorManager.AXIS_Z,
            remapped
        )
        val orientation = FloatArray(3)
        SensorManager.getOrientation(remapped, orientation)
        var azimuthDeg = Math.toDegrees(orientation[0].toDouble())

        // Manual calibration offset (fine-tunes for mount tilt / misalignment).
        azimuthDeg += prefs.getInt("compass_offset_degrees", 0)

        val heading = ((azimuthDeg % 360 + 360) % 360).toInt()

        val directions = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        val index = ((heading + 22) / 45) % 8

        prefs.edit()
            .putInt("compass_degrees", heading)
            .putString("compass_cardinal", directions[index])
            .putInt("compass_heading_index", index)
            .apply()

        // Throttle compass refresh to every 5 seconds
        val now = System.currentTimeMillis()
        if (now - lastCompassRefresh > 5000) {
            lastCompassRefresh = now
            refreshWidgets()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    // ─── Weather Loop ─────────────────────────────────────────────────────────

    private fun startWeatherLoop() {
        weatherJob?.cancel()
        val userMinutes = prefs.getInt("weather_pop_refresh_minutes", 30)
        val intervalMs = if (userMinutes > 0) userMinutes * 60_000L else WEATHER_REFRESH_MS

        weatherJob = serviceScope.launch {
            while (true) {
                android.util.Log.d("DashboardService", "Waiting ${intervalMs}ms before next weather fetch")
                delay(intervalMs)
                android.util.Log.d("DashboardService", "Periodic weather fetch triggered")
                WeatherFetcher.fetch(this@DashboardService)
                refreshWidgets()
            }
        }
    }

    // ─── Widget Refresh Loop ──────────────────────────────────────────────────

    private fun startWidgetRefreshLoop() {
        widgetRefreshJob?.cancel()
        widgetRefreshJob = serviceScope.launch {
            android.util.Log.d("DashboardService", "=== WIDGET REFRESH LOOP STARTED (interval: ${WIDGET_REFRESH_MS}ms) ===")
            while (isActive) {
                try {
                    delay(WIDGET_REFRESH_MS)
                    android.util.Log.d("DashboardService", ">>> PERIODIC WIDGET REFRESH - Loop is running <<<")
                    refreshWidgets()
                } catch (e: Exception) {
                    android.util.Log.e("DashboardService", "Error in widget refresh loop", e)
                }
            }
            android.util.Log.d("DashboardService", "Widget refresh loop ended")
        }
        android.util.Log.d("DashboardService", "Widget refresh job launched")
    }

    // ─── Widget Refresh ───────────────────────────────────────────────────────

    private fun refreshWidgets() {
        // Throttle widget updates to at most once every 3 seconds to avoid
        // triggering Android's widget update throttling (which causes the
        // "instant updates followed by freezing" behavior).
        val now = System.currentTimeMillis()
        if (now - lastWidgetRefresh < 3_000L) return
        lastWidgetRefresh = now

        serviceScope.launch {
            val appWidgetManager = AppWidgetManager.getInstance(this@DashboardService)

            // Update each native RemoteViews widget
            updateNative(appWidgetManager, ClockWidgetProvider::class.java) { ids ->
                ClockWidgetProvider.updateClock(this@DashboardService, appWidgetManager, ids)
            }
            updateNative(appWidgetManager, SpeedometerWidgetProvider::class.java) { ids ->
                SpeedometerWidgetProvider.updateSpeedometer(this@DashboardService, appWidgetManager, ids)
            }
            updateNative(appWidgetManager, CompassWidgetProvider::class.java) { ids ->
                CompassWidgetProvider.updateCompass(this@DashboardService, appWidgetManager, ids)
            }
            updateNative(appWidgetManager, MapWidgetProvider::class.java) { ids ->
                MapWidgetProvider.updateMap(this@DashboardService, appWidgetManager, ids)
            }
            updateNative(appWidgetManager, RideStatusWidgetProvider::class.java) { ids ->
                RideStatusWidgetProvider.updateRideStatus(this@DashboardService, appWidgetManager, ids)
            }
            updateNative(appWidgetManager, MediaWidgetProvider::class.java) { ids ->
                MediaWidgetProvider.updateMedia(this@DashboardService, appWidgetManager, ids)
            }
            updateNative(appWidgetManager, BatteryWidgetProvider::class.java) { ids ->
                BatteryWidgetProvider.updateBattery(this@DashboardService, appWidgetManager, ids)
            }
            updateNative(appWidgetManager, WeatherWidgetProvider::class.java) { ids ->
                WeatherWidgetProvider.updateWeather(this@DashboardService, appWidgetManager, ids)
            }
            updateNative(appWidgetManager, SpeedDialWidgetProvider::class.java) { ids ->
                SpeedDialWidgetProvider.updateSpeedDial(this@DashboardService, appWidgetManager, ids)
            }
        }
    }

    private fun updateNative(
        appWidgetManager: AppWidgetManager,
        providerClass: Class<*>,
        updater: (IntArray) -> Unit
    ) {
        try {
            val componentName = ComponentName(this@DashboardService, providerClass)
            val ids = appWidgetManager.getAppWidgetIds(componentName)
            if (ids.isNotEmpty()) {
                updater(ids)
            }
        } catch (e: Exception) {
            android.util.Log.e("DashboardService", "Failed to update ${providerClass.simpleName}", e)
        }
    }
}
