package adco.motodashboard.widgets

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent

/**
 * Handles taps on the Compass widget (RemoteViews): toggles the display between
 * cardinal ("N", "NE", ...) and degrees ("0–359") and refreshes the widget.
 */
class CompassToggleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prefs = context.getSharedPreferences("moto_dashboard_widget_prefs", Context.MODE_PRIVATE)
        val current = prefs.getString("compass_display_mode", "cardinal") ?: "cardinal"
        val next = if (current == "cardinal") "degrees" else "cardinal"
        prefs.edit().putString("compass_display_mode", next).apply()

        val appWidgetManager = AppWidgetManager.getInstance(context)
        val ids = appWidgetManager.getAppWidgetIds(ComponentName(context, CompassWidgetProvider::class.java))
        if (ids.isNotEmpty()) {
            CompassWidgetProvider.updateCompass(context, appWidgetManager, ids)
        }
    }
}
