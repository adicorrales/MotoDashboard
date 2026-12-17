package adco.motodashboard.service

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object WeatherFetcher {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private const val BASE_URL = "https://api.open-meteo.com/v1/forecast"
    private const val PREFS_NAME = "moto_dashboard_widget_prefs"

    suspend fun fetch(context: Context) = withContext(Dispatchers.IO) {
        try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val lat = prefs.getFloat("latitude", 0f)
            val lon = prefs.getFloat("longitude", 0f)

            val useLat = if (lat != 0f) lat.toDouble() else 19.4326
            val useLon = if (lon != 0f) lon.toDouble() else -99.1332

            val url = "$BASE_URL?latitude=$useLat&longitude=$useLon" +
                    "&current=temperature_2m,weather_code,precipitation_probability" +
                    "&temperature_unit=celsius&forecast_days=1"

            val request = Request.Builder().url(url).build()
            val response = client.newCall(request).execute()
            val body = response.body?.string() ?: return@withContext

            val json = JSONObject(body)
            val current = json.getJSONObject("current")
            val temp = current.getDouble("temperature_2m").toInt()
            val weatherCode = current.getInt("weather_code")
            val pop = current.optInt("precipitation_probability", 0)

            prefs.edit()
                .putInt("weather_temp", temp)
                .putInt("weather_pop", pop)
                .putString("weather_condition", weatherCodeToDescription(weatherCode))
                .apply()
        } catch (e: Exception) {
            Log.w("WeatherFetcher", "Failed to fetch weather", e)
        }
    }

    private fun weatherCodeToDescription(code: Int): String = when (code) {
        0 -> "Clear Sky"
        1, 2 -> "Partly Cloudy"
        3 -> "Overcast"
        45, 48 -> "Fog"
        51, 53, 55 -> "Drizzle"
        56, 57 -> "Freezing Drizzle"
        61, 63, 65 -> "Rain"
        66, 67 -> "Freezing Rain"
        71, 73, 75 -> "Snow"
        77 -> "Snow Grains"
        80, 81, 82 -> "Rain Showers"
        85, 86 -> "Snow Showers"
        95 -> "Thunderstorm"
        96, 99 -> "Thunderstorm w/ Hail"
        else -> "Unknown"
    }
}
