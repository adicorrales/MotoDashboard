package adco.motodashboard.service

import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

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
                val hibernationEnabled = prefs.getBoolean("hibernation_enabled", true)

                // Ignore this event if it is not the configured motorcycle device.
                val isTarget = targetAddress.isNullOrBlank() || address == targetAddress
                if (!isTarget) return

                if (hibernationEnabled) {
                    // Only start when the device is also charging (on the bike).
                    if (RideCondition.isCharging(context)) {
                        DashboardService.start(context)
                    }
                } else {
                    // Hibernation off → ride tracking is manual; the service is
                    // started from the app, so do nothing here.
                }
            }
            BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                val prefs = context.getSharedPreferences(DashboardService.PREFS_NAME, Context.MODE_PRIVATE)
                val targetAddress = prefs.getString("moto_bt_address", null)

                // Stop only if it is the configured motorcycle device that left.
                if (targetAddress.isNullOrBlank() || address == targetAddress) {
                    DashboardService.stop(context)
                }
            }
        }
    }
}
