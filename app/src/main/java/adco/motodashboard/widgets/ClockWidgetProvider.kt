package adco.motodashboard.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import adco.motodashboard.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Clock widget using native RemoteViews (no Glance).
 * This allows frequent updates via AppWidgetManager.updateAppWidget(),
 * matching how Tasker/KWGT widgets work.
 */
class ClockWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateClock(context, appWidgetManager, appWidgetIds)
    }

    companion object {
        fun updateClock(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
            val prefs = context.getSharedPreferences("moto_dashboard_widget_prefs", Context.MODE_PRIVATE)
            val accentColor = prefs.getInt("accent_color", 0xFF00D2FF.toInt())
            val borderDrawable = borderDrawableForColor(accentColor)

            // No seconds — 30s update interval is sufficient
            val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            val date = SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date())

            for (appWidgetId in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_clock)
                views.setTextViewText(R.id.clock_time, time)
                views.setTextViewText(R.id.clock_date, date)
                // Apply dynamic accent color to the border (preserves rounded corners)
                views.setInt(R.id.clock_border, "setBackgroundResource", borderDrawable)
                appWidgetManager.updateAppWidget(appWidgetId, views)
            }
        }

        private fun borderDrawableForColor(color: Int): Int = when (color) {
            0xFFFF6B00.toInt() -> R.drawable.widget_border_orange
            0xFFFFB300.toInt() -> R.drawable.widget_border_amber
            0xFF10B981.toInt() -> R.drawable.widget_border_green
            0xFFEC4899.toInt() -> R.drawable.widget_border_pink
            0xFF8B5CF6.toInt() -> R.drawable.widget_border_violet
            else -> R.drawable.widget_border_blue
        }
    }
}
