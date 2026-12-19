package adco.motodashboard.widgets

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent

/**
 * Handles taps on the Ride Status widget.
 *
 * RemoteViews does not support long-press (the launcher intercepts it for
 * resize/remove), so this implements the closest equivalent: two taps within
 * 3 seconds confirm the reset of the max speed and trip time.
 */
class RideStatusResetReceiver : BroadcastReceiver() {

    companion object {
        const val CONFIRM_WINDOW_MS = 3000L
    }

    override fun onReceive(context: Context, intent: Intent) {
        val prefs = context.getSharedPreferences("moto_dashboard_widget_prefs", Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val pendingTime = prefs.getLong("ride_reset_pending", 0L)

        if (pendingTime > 0L && (now - pendingTime) < CONFIRM_WINDOW_MS) {
            // Second tap within the window → reset max speed and trip time.
            prefs.edit()
                .putInt("max_speed", 0)
                .putLong("ride_start_time", now)
                .putLong("ride_reset_pending", 0L)
                .apply()
        } else {
            // First tap (or previous tap expired) → arm the reset.
            prefs.edit().putLong("ride_reset_pending", now).apply()
        }

        val appWidgetManager = AppWidgetManager.getInstance(context)
        val ids = appWidgetManager.getAppWidgetIds(
            ComponentName(context, RideStatusWidgetProvider::class.java)
        )
        if (ids.isNotEmpty()) {
            RideStatusWidgetProvider.updateRideStatus(context, appWidgetManager, ids)
        }
    }
}
