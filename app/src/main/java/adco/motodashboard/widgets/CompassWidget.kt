package adco.motodashboard.widgets

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider

class CompassWidget : GlanceAppWidget() {
    private val directions = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val prefs = context.getSharedPreferences("moto_dashboard_widget_prefs", Context.MODE_PRIVATE)
        val headingIndex = prefs.getInt("compass_heading_index", 0) % directions.size
        val cardinal = prefs.getString("compass_cardinal", directions[headingIndex]) ?: directions[headingIndex]
        val degrees = prefs.getInt("compass_degrees", headingIndex * 45)
        val displayMode = prefs.getString("compass_display_mode", "cardinal") ?: "cardinal"
        val accentColor = prefs.getInt("accent_color", 0xFF00D2FF.toInt())

        val mainText = if (displayMode == "degrees") "${degrees}°" else cardinal
        val subText = if (displayMode == "degrees") cardinal else "${degrees}°"

        provideContent {
            GlanceTheme {
                Box(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(Color(accentColor))
                        .cornerRadius(16.dp)
                        .padding(2.dp)
                ) {
                    Column(
                        modifier = GlanceModifier
                            .fillMaxSize()
                            .background(Color(0xFF14141E))
                            .cornerRadius(14.dp)
                            .padding(8.dp)
                            .clickable(actionRunCallback<ToggleCompassAction>()),
                        verticalAlignment = Alignment.Vertical.Top,
                        horizontalAlignment = Alignment.Horizontal.CenterHorizontally
                    ) {
                        // Main content
                        Text(
                            text = mainText,
                            style = TextStyle(
                                color = ColorProvider(Color.White),
                                fontSize = 44.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = "$subText · Tap→toggle",
                            style = TextStyle(
                                color = ColorProvider(Color(0xFF808090)),
                                fontSize = 10.sp
                            )
                        )

                        // Spacer pushes footer to bottom
                        Spacer(modifier = GlanceModifier.height(4.dp))

                        // Footer (was header)
                        Text(
                            text = "COMPASS",
                            style = TextStyle(
                                color = ColorProvider(Color(accentColor)),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
        }
    }
}

class ToggleCompassAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val prefs = context.getSharedPreferences("moto_dashboard_widget_prefs", Context.MODE_PRIVATE)
        val mode = prefs.getString("compass_display_mode", "cardinal") ?: "cardinal"
        prefs.edit()
            .putString("compass_display_mode", if (mode == "cardinal") "degrees" else "cardinal")
            .apply()
        CompassWidget().update(context, glanceId)
    }
}

class CompassWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CompassWidget()
}
