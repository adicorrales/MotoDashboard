package adco.motodashboard.ui.viewmodel

import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import adco.motodashboard.data.DashboardPreferences
import adco.motodashboard.data.DashboardSettings
import adco.motodashboard.widgets.*
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DashboardViewModel(application: Application) : AndroidViewModel(application) {
    private val preferences = DashboardPreferences(application)
    private val context = application

    val settings: StateFlow<DashboardSettings> = preferences.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DashboardSettings(
            accentColor = 0xFF00D2FF.toInt(),
            widgetsEnabled = preferences.widgetIds.associateWith { true },
            speedDialContacts = listOf(),
            compassDisplayMode = "cardinal",
            weatherPopRefreshMinutes = 30,
            hibernationEnabled = true,
            motoBtAddress = null,
            mapZoomLevel = 16
        )
    )

    fun setAccentColor(colorInt: Int) {
        viewModelScope.launch {
            preferences.setAccentColor(colorInt)
            forceImmediateRefresh()
        }
    }

    fun setWidgetEnabled(widgetId: String, enabled: Boolean) {
        viewModelScope.launch {
            preferences.setWidgetEnabled(widgetId, enabled)
        }
    }

    fun setSpeedDialContact(index: Int, name: String, phone: String) {
        viewModelScope.launch {
            preferences.setSpeedDialContact(index, name, phone)
            forceImmediateRefresh()
        }
    }

    fun setCompassDisplayMode(mode: String) {
        viewModelScope.launch {
            preferences.setCompassDisplayMode(mode)
            forceImmediateRefresh()
        }
    }

    fun setCompassOffset(degrees: Int) {
        viewModelScope.launch {
            preferences.setCompassOffset(degrees)
            forceImmediateRefresh()
        }
    }

    fun setWeatherPopRefreshMinutes(minutes: Int) {
        viewModelScope.launch {
            preferences.setWeatherPopRefreshMinutes(minutes)
            forceImmediateRefresh()
        }
    }

    fun setHibernationEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setHibernationEnabled(enabled)
        }
    }

    fun setMotoBtAddress(address: String?) {
        viewModelScope.launch {
            preferences.setMotoBtAddress(address)
        }
    }

    fun setMapZoomLevel(zoom: Int) {
        viewModelScope.launch {
            preferences.setMapZoomLevel(zoom)
            forceImmediateRefresh()
        }
    }

    /**
     * Force immediate refresh of all native RemoteViews widgets.
     */
    private fun forceImmediateRefresh() {
        viewModelScope.launch {
            kotlinx.coroutines.delay(50)
            val appWidgetManager = AppWidgetManager.getInstance(context)

            updateNative(appWidgetManager, ClockWidgetProvider::class.java) { ids ->
                ClockWidgetProvider.updateClock(context, appWidgetManager, ids)
            }
            updateNative(appWidgetManager, SpeedometerWidgetProvider::class.java) { ids ->
                SpeedometerWidgetProvider.updateSpeedometer(context, appWidgetManager, ids)
            }
            updateNative(appWidgetManager, CompassWidgetProvider::class.java) { ids ->
                CompassWidgetProvider.updateCompass(context, appWidgetManager, ids)
            }
            updateNative(appWidgetManager, MapWidgetProvider::class.java) { ids ->
                MapWidgetProvider.updateMap(context, appWidgetManager, ids)
            }
            updateNative(appWidgetManager, RideStatusWidgetProvider::class.java) { ids ->
                RideStatusWidgetProvider.updateRideStatus(context, appWidgetManager, ids)
            }
            updateNative(appWidgetManager, MediaWidgetProvider::class.java) { ids ->
                MediaWidgetProvider.updateMedia(context, appWidgetManager, ids)
            }
            updateNative(appWidgetManager, BatteryWidgetProvider::class.java) { ids ->
                BatteryWidgetProvider.updateBattery(context, appWidgetManager, ids)
            }
            updateNative(appWidgetManager, WeatherWidgetProvider::class.java) { ids ->
                WeatherWidgetProvider.updateWeather(context, appWidgetManager, ids)
            }
            updateNative(appWidgetManager, SpeedDialWidgetProvider::class.java) { ids ->
                SpeedDialWidgetProvider.updateSpeedDial(context, appWidgetManager, ids)
            }
        }
    }

    private fun updateNative(
        appWidgetManager: AppWidgetManager,
        providerClass: Class<*>,
        updater: (IntArray) -> Unit
    ) {
        try {
            val componentName = ComponentName(context, providerClass)
            val ids = appWidgetManager.getAppWidgetIds(componentName)
            if (ids.isNotEmpty()) {
                updater(ids)
            }
        } catch (e: Exception) {
            android.util.Log.e("DashboardViewModel",
                "Failed to refresh ${providerClass.simpleName}", e)
        }
    }
}
