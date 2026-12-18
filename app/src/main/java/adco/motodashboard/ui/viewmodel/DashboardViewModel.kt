package adco.motodashboard.ui.viewmodel

import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import androidx.glance.appwidget.GlanceAppWidgetManager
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
            motoBtAddress = null
        )
    )

    fun setAccentColor(colorInt: Int) {
        viewModelScope.launch {
            preferences.setAccentColor(colorInt)
            // Force immediate refresh using AppWidgetManager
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

    /**
     * Force immediate refresh of all widgets using AppWidgetManager directly.
     * This bypasses Glance's caching mechanism by sending explicit UPDATE broadcasts.
     */
    private fun forceImmediateRefresh() {
        viewModelScope.launch {
            kotlinx.coroutines.delay(50)
            
            val appWidgetManager = AppWidgetManager.getInstance(context)
            
            // Map of receiver classes
            val receiverClasses = listOf(
                SpeedometerWidgetReceiver::class.java,
                ClockWidgetReceiver::class.java,
                BatteryWidgetReceiver::class.java,
                CompassWidgetReceiver::class.java,
                MapWidgetReceiver::class.java,
                MediaWidgetReceiver::class.java,
                WeatherWidgetReceiver::class.java,
                SpeedDialWidgetReceiver::class.java,
                RiderInfoWidgetReceiver::class.java
            )
            
            receiverClasses.forEach { receiverClass ->
                try {
                    val componentName = ComponentName(context, receiverClass)
                    val widgetIds = appWidgetManager.getAppWidgetIds(componentName)
                    
                    if (widgetIds.isNotEmpty()) {
                        android.util.Log.d("DashboardViewModel", 
                            "Forcing refresh on ${receiverClass.simpleName}: ${widgetIds.size} instances")
                        
                        // Send explicit broadcast to force immediate update
                        val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE).apply {
                            component = componentName
                            putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, widgetIds)
                        }
                        context.sendBroadcast(intent)
                    }
                } catch (e: Exception) {
                    android.util.Log.e("DashboardViewModel", 
                        "Failed to refresh ${receiverClass.simpleName}", e)
                }
            }
        }
    }
}
