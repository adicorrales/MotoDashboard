package adco.motodashboard.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore by preferencesDataStore(name = "dashboard_preferences")

data class SpeedDialContact(
    val name: String,
    val phone: String
)

data class DashboardSettings(
    val accentColor: Int, // Color int, default Electric Blue (0xFF00D2FF)
    val widgetsEnabled: Map<String, Boolean>,
    val speedDialContacts: List<SpeedDialContact>,
    val compassDisplayMode: String = "cardinal", // "cardinal" or "degrees"
    val compassOffsetDegrees: Int = 0, // Manual heading correction (-180..180)
    val weatherPopRefreshMinutes: Int = 30, // Auto-refresh interval for POP, 0 = disabled
    val hibernationEnabled: Boolean = true, // If true, only activate when BT device connected + screen on
    val motoBtAddress: String? = null, // MAC address of the motorcycle BT device
    val mapZoomLevel: Int = 16 // OSM tile zoom level for the map widget
)

class DashboardPreferences(private val context: Context) {

    companion object {
        val ACCENT_COLOR_KEY = intPreferencesKey("accent_color")
        val COMPASS_MODE_KEY = stringPreferencesKey("compass_display_mode")
        val COMPASS_OFFSET_KEY = intPreferencesKey("compass_offset_degrees")
        val WEATHER_POP_REFRESH_KEY = intPreferencesKey("weather_pop_refresh_minutes")
        val HIBERNATION_ENABLED_KEY = booleanPreferencesKey("hibernation_enabled")
        val MOTO_BT_ADDRESS_KEY = stringPreferencesKey("moto_bt_address")
        val MAP_ZOOM_KEY = intPreferencesKey("map_zoom_level")
    }

    // Widget keys
    fun widgetKey(widgetId: String) = booleanPreferencesKey("widget_enabled_$widgetId")

    // Speed dial keys (1 to 3)
    fun speedDialNameKey(index: Int) = stringPreferencesKey("speeddial_name_$index")
    fun speedDialPhoneKey(index: Int) = stringPreferencesKey("speeddial_phone_$index")

    val widgetIds = listOf(
        "speedometer",
        "map",
        "media",
        "clock",
        "weather",
        "compass",
        "battery",
        "speed_dial",
        "rider_info"
    )

    val settingsFlow: Flow<DashboardSettings> = context.dataStore.data.map { preferences ->
        val accentColor = preferences[ACCENT_COLOR_KEY] ?: 0xFF00D2FF.toInt() // Electric Blue default

        val widgetsMap = widgetIds.associateWith { id ->
            preferences[widgetKey(id)] ?: true // default enabled
        }

        val speedDials = (1..3).map { index ->
            SpeedDialContact(
                name = preferences[speedDialNameKey(index)] ?: "Contact $index",
                phone = preferences[speedDialPhoneKey(index)] ?: ""
            )
        }

        DashboardSettings(
            accentColor = accentColor,
            widgetsEnabled = widgetsMap,
            speedDialContacts = speedDials,
            compassDisplayMode = preferences[COMPASS_MODE_KEY] ?: "cardinal",
            compassOffsetDegrees = preferences[COMPASS_OFFSET_KEY] ?: 0,
            weatherPopRefreshMinutes = preferences[WEATHER_POP_REFRESH_KEY] ?: 30,
            hibernationEnabled = preferences[HIBERNATION_ENABLED_KEY] ?: true,
            motoBtAddress = preferences[MOTO_BT_ADDRESS_KEY],
            mapZoomLevel = preferences[MAP_ZOOM_KEY] ?: 16
        )
    }

    suspend fun setAccentColor(colorInt: Int) {
        context.dataStore.edit { preferences ->
            preferences[ACCENT_COLOR_KEY] = colorInt
        }
        // Sync to widget prefs using commit() instead of apply() for immediate sync
        context.getSharedPreferences("moto_dashboard_widget_prefs", Context.MODE_PRIVATE)
            .edit().putInt("accent_color", colorInt).commit()
    }

    suspend fun setWidgetEnabled(widgetId: String, enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[widgetKey(widgetId)] = enabled
        }
    }

    suspend fun setSpeedDialContact(index: Int, name: String, phone: String) {
        context.dataStore.edit { preferences ->
            preferences[speedDialNameKey(index)] = name
            preferences[speedDialPhoneKey(index)] = phone
        }
    }

    suspend fun setCompassDisplayMode(mode: String) {
        context.dataStore.edit { preferences ->
            preferences[COMPASS_MODE_KEY] = mode
        }
        // Also update widget prefs for the compass widget to read
        context.getSharedPreferences("moto_dashboard_widget_prefs", Context.MODE_PRIVATE)
            .edit().putString("compass_display_mode", mode).apply()
    }

    suspend fun setCompassOffset(degrees: Int) {
        val clamped = degrees.coerceIn(-180, 180)
        context.dataStore.edit { preferences ->
            preferences[COMPASS_OFFSET_KEY] = clamped
        }
        // Mirror to shared prefs so DashboardService reads the live value.
        context.getSharedPreferences("moto_dashboard_widget_prefs", Context.MODE_PRIVATE)
            .edit().putInt("compass_offset_degrees", clamped).apply()
    }

    suspend fun setWeatherPopRefreshMinutes(minutes: Int) {
        context.dataStore.edit { preferences ->
            preferences[WEATHER_POP_REFRESH_KEY] = minutes
        }
        // Sync to shared prefs for the service
        context.getSharedPreferences("moto_dashboard_widget_prefs", Context.MODE_PRIVATE)
            .edit().putInt("weather_pop_refresh_minutes", minutes).apply()
    }

    suspend fun setHibernationEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[HIBERNATION_ENABLED_KEY] = enabled
        }
        // Sync to shared prefs for the service to read
        context.getSharedPreferences("moto_dashboard_widget_prefs", Context.MODE_PRIVATE)
            .edit().putBoolean("hibernation_enabled", enabled).apply()
    }

    suspend fun setMotoBtAddress(address: String?) {
        context.dataStore.edit { preferences ->
            if (address != null) {
                preferences[MOTO_BT_ADDRESS_KEY] = address
            } else {
                preferences.remove(MOTO_BT_ADDRESS_KEY)
            }
        }
        // Sync to shared prefs for the service to read
        val widgetPrefs = context.getSharedPreferences("moto_dashboard_widget_prefs", Context.MODE_PRIVATE)
        val editor = widgetPrefs.edit()
        if (address != null) {
            editor.putString("moto_bt_address", address)
        } else {
            editor.remove("moto_bt_address")
        }
        editor.apply()
    }

    suspend fun setMapZoomLevel(zoom: Int) {
        context.dataStore.edit { preferences ->
            preferences[MAP_ZOOM_KEY] = zoom
        }
        // Sync to shared prefs for the map fetcher to read
        context.getSharedPreferences("moto_dashboard_widget_prefs", Context.MODE_PRIVATE)
            .edit().putInt("map_zoom_level", zoom).apply()
    }
}
