package adco.motodashboard

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import adco.motodashboard.service.DashboardService
import adco.motodashboard.ui.screens.DashboardScreen
import adco.motodashboard.ui.theme.MotoDashboardTheme
import adco.motodashboard.ui.viewmodel.DashboardViewModel

class MainActivity : ComponentActivity() {

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        if (results.values.all { it }) {
            DashboardService.start(this)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        requestPermissionsAndStartService()

        setContent {
            val viewModel: DashboardViewModel = viewModel()
            val settings by viewModel.settings.collectAsState()

            MotoDashboardTheme(
                customAccentColor = Color(settings.accentColor)
            ) {
                DashboardScreen(
                    settings = settings,
                    onAccentColorChanged = { viewModel.setAccentColor(it) },
                    onWidgetToggled = { id, enabled -> viewModel.setWidgetEnabled(id, enabled) },
                    onSpeedDialChanged = { index, name, phone -> viewModel.setSpeedDialContact(index, name, phone) },
                    onCompassModeChanged = { mode -> viewModel.setCompassDisplayMode(mode) },
                    onWeatherPopRefreshChanged = { minutes -> viewModel.setWeatherPopRefreshMinutes(minutes) },
                    onHibernationToggled = { enabled -> viewModel.setHibernationEnabled(enabled) },
                    onMotoBtChanged = { address -> viewModel.setMotoBtAddress(address) },
                    onForceServiceStart = { DashboardService.start(this) }
                )
            }
        }
    }

    private fun requestPermissionsAndStartService() {
        val permissions = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // BLUETOOTH_CONNECT needed to read paired device names
            permissions.add(Manifest.permission.BLUETOOTH_CONNECT)
        }

        val needsRequest = permissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }

        if (needsRequest.isEmpty()) {
            // Don't auto-start the service here. The static receivers
            // (MotoBtReceiver, PowerConnectionReceiver) will start it
            // when motorcycle conditions are met (BT + charging).
            // This ensures zero battery consumption when not riding.
        } else {
            permissionLauncher.launch(needsRequest.toTypedArray())
        }
    }
}
