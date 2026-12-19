package adco.motodashboard.widgets

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

/**
 * Keys for all widget data stored in the Glance state (DataStore).
 * Using Glance state instead of SharedPreferences ensures cross-process
 * data sharing between the app's service and the launcher's widget process.
 */
object WidgetKeys {
    val ACCENT_COLOR = intPreferencesKey("accent_color")
    val CURRENT_SPEED = intPreferencesKey("current_speed")
    val TRIP_DISTANCE = floatPreferencesKey("trip_distance")
    val MAX_SPEED = intPreferencesKey("max_speed")
    val RIDE_START_TIME = longPreferencesKey("ride_start_time")
    val GPS_STATUS = stringPreferencesKey("gps_status")
    val LATITUDE = floatPreferencesKey("latitude")
    val LONGITUDE = floatPreferencesKey("longitude")
    val COMPASS_DEGREES = intPreferencesKey("compass_degrees")
    val COMPASS_CARDINAL = stringPreferencesKey("compass_cardinal")
    val COMPASS_HEADING_INDEX = intPreferencesKey("compass_heading_index")
    val COMPASS_DISPLAY_MODE = stringPreferencesKey("compass_display_mode")
    val WEATHER_TEMP = intPreferencesKey("weather_temp")
    val WEATHER_POP = intPreferencesKey("weather_pop")
    val WEATHER_CONDITION = stringPreferencesKey("weather_condition")
    val MEDIA_PLAYING = booleanPreferencesKey("media_playing")
    val SPEEDDIAL_NAME_1 = stringPreferencesKey("speeddial_name_1")
    val SPEEDDIAL_NAME_2 = stringPreferencesKey("speeddial_name_2")
    val SPEEDDIAL_NAME_3 = stringPreferencesKey("speeddial_name_3")
    val REVISION = intPreferencesKey("widget_revision")
}
