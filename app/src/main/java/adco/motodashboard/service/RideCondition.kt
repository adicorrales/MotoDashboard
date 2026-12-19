package adco.motodashboard.service

import android.Manifest
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.BatteryManager
import android.os.Build
import androidx.core.content.ContextCompat

/**
 * Centralizes the "is the motorcycle in use?" check shared by the auto-start
 * receivers and the service's sticky-restart re-check.
 *
 * A ride is considered active only when BOTH conditions hold:
 *  1. The device is charging (typically the motorcycle's USB/12V outlet).
 *  2. The configured motorcycle Bluetooth device is connected.
 *
 * Keeping this logic in one place avoids the drift that previously caused
 * MotoBtReceiver and PowerConnectionReceiver to disagree (e.g. a null address
 * meant "any device" in one place but "no device" in the other).
 */
object RideCondition {

    fun isCharging(context: Context): Boolean {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val plugged = intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1) ?: -1
        return plugged == BatteryManager.BATTERY_PLUGGED_AC ||
                plugged == BatteryManager.BATTERY_PLUGGED_USB ||
                plugged == BatteryManager.BATTERY_PLUGGED_WIRELESS
    }

    fun isMotoBtConnected(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return false

        val prefs = context.getSharedPreferences(DashboardService.PREFS_NAME, Context.MODE_PRIVATE)
        val targetAddress = prefs.getString("moto_bt_address", null)

        // On Android 12+ (API 31), enumerating connected devices requires the
        // BLUETOOTH_CONNECT runtime permission. Without it we cannot verify the
        // connection, so we must report "not connected" instead of throwing.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }

        return try {
            val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager

            // Query connected devices across the profiles a motorcycle is likely to
            // use: classic A2DP/HFP audio and BLE (GATT).
            val profiles = listOf(
                BluetoothProfile.A2DP,
                BluetoothProfile.HEADSET,
                BluetoothProfile.GATT
            )

            val connected: List<BluetoothDevice> = profiles.flatMap { profile ->
                try {
                    btManager.getConnectedDevices(profile)
                } catch (_: Exception) {
                    emptyList()
                }
            }

            if (targetAddress.isNullOrBlank()) {
                // No specific device configured: treat any connected BT device
                // (paired with charging) as "the motorcycle".
                connected.isNotEmpty()
            } else {
                connected.any { it.address.equals(targetAddress, ignoreCase = true) }
            }
        } catch (_: Exception) {
            false
        }
    }

    fun isRideActive(context: Context): Boolean = isCharging(context) && isMotoBtConnected(context)
}
