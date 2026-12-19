package adco.motodashboard.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Detects when the device starts/stops charging. If the motorcycle BT is connected
 * and the device starts charging, this triggers the service to start.
 * If the device stops charging while riding, the service stops.
 */
class PowerConnectionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val prefs = context.getSharedPreferences(DashboardService.PREFS_NAME, Context.MODE_PRIVATE)
        val hibernationEnabled = prefs.getBoolean("hibernation_enabled", true)

        when (intent.action) {
            Intent.ACTION_POWER_CONNECTED -> {
                if (hibernationEnabled && RideCondition.isMotoBtConnected(context)) {
                    // Motorcycle BT connected + now charging → start service
                    DashboardService.start(context)
                }
            }
            Intent.ACTION_POWER_DISCONNECTED -> {
                // Intentionally do NOT stop the service here. DashboardService's
                // internal eventReceiver handles this with a 30s grace period so
                // a brief charger disconnect (or BT reconnect) while riding does
                // not kill the service.
            }
        }
    }
}
