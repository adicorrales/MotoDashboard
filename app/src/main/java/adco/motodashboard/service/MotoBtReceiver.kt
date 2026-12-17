package adco.motodashboard.service

import android.Manifest
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

/**
 * Static BroadcastReceiver that detects motorcycle Bluetooth connection events
 * even when DashboardService is not running. This allows the app to auto-start
 * the service only when the motorcycle is in use (BT + charging), and completely
 * shut down otherwise for zero battery impact.
 */
class MotoBtReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val device: BluetoothDevice? = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
                intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
            else ->
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        }
        val address = device?.address

        when (intent.action) {
            BluetoothDevice.ACTION_ACL_CONNECTED -> {
                val prefs = context.getSharedPreferences(DashboardService.PREFS_NAME, Context.MODE_PRIVATE)
                val targetAddress = prefs.getString("moto_bt_address", null)

                // Check if this is the configured motorcycle BT device
                if (targetAddress == null || address == targetAddress) {
                    // BT connected — check if device is charging
                    if (isDeviceCharging(context)) {
                        // Motorcycle in use — start the service
                        DashboardService.start(context)
                    }
                }
            }
            BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                val prefs = context.getSharedPreferences(DashboardService.PREFS_NAME, Context.MODE_PRIVATE)
                val targetAddress = prefs.getString("moto_bt_address", null)

                // If the motorcycle BT disconnected, stop the service
                if (targetAddress == null || address == targetAddress) {
                    DashboardService.stop(context)
                }
            }
        }
    }

    private fun isDeviceCharging(context: Context): Boolean {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val plugged = intent?.getIntExtra(android.os.BatteryManager.EXTRA_PLUGGED, -1) ?: -1
        return plugged == android.os.BatteryManager.BATTERY_PLUGGED_AC ||
               plugged == android.os.BatteryManager.BATTERY_PLUGGED_USB ||
               plugged == android.os.BatteryManager.BATTERY_PLUGGED_WIRELESS
    }
}
