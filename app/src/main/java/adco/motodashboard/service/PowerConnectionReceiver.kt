package adco.motodashboard.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter

/**
 * Detects when the device starts/stops charging. If the motorcycle BT is connected
 * and the device starts charging, this triggers the service to start.
 * If the device stops charging while BT is connected, the service stops.
 */
class PowerConnectionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_POWER_CONNECTED -> {
                val prefs = context.getSharedPreferences(DashboardService.PREFS_NAME, Context.MODE_PRIVATE)
                val hibernationEnabled = prefs.getBoolean("hibernation_enabled", true)

                if (hibernationEnabled && isMotoBtConnected(context)) {
                    // Motorcycle BT connected + now charging → start service
                    DashboardService.start(context)
                }
            }
            Intent.ACTION_POWER_DISCONNECTED -> {
                val prefs = context.getSharedPreferences(DashboardService.PREFS_NAME, Context.MODE_PRIVATE)
                val hibernationEnabled = prefs.getBoolean("hibernation_enabled", true)

                if (hibernationEnabled && isMotoBtConnected(context)) {
                    // Unplugged while riding → stop service to save battery
                    DashboardService.stop(context)
                }
            }
        }
    }

    private fun isMotoBtConnected(context: Context): Boolean {
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.M) return false

        val prefs = context.getSharedPreferences(DashboardService.PREFS_NAME, Context.MODE_PRIVATE)
        val targetAddress = prefs.getString("moto_bt_address", null) ?: return false

        return try {
            val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as android.bluetooth.BluetoothManager
            val a2dp = btManager.getConnectedDevices(android.bluetooth.BluetoothProfile.A2DP)
            val headset = btManager.getConnectedDevices(android.bluetooth.BluetoothProfile.HEADSET)
            (a2dp + headset).any { it.address == targetAddress }
        } catch (e: Exception) {
            false
        }
    }
}
