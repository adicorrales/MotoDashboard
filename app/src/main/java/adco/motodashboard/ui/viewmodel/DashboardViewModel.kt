package adco.motodashboard.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import adco.motodashboard.data.DashboardPreferences
import adco.motodashboard.data.DashboardSettings
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DashboardViewModel(application: Application) : AndroidViewModel(application) {
    private val preferences = DashboardPreferences(application)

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
        }
    }

    fun setCompassDisplayMode(mode: String) {
        viewModelScope.launch {
            preferences.setCompassDisplayMode(mode)
        }
    }

    fun setWeatherPopRefreshMinutes(minutes: Int) {
        viewModelScope.launch {
            preferences.setWeatherPopRefreshMinutes(minutes)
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
}
