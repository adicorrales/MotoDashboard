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
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import java.util.Locale

class SpeedometerWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val prefs = context.getSharedPreferences("moto_dashboard_widget_prefs", Context.MODE_PRIVATE)
        val speed = prefs.getInt("current_speed", 0)
        val trip = prefs.getFloat("trip_distance", 0f)
        val accentColor = prefs.getInt("accent_color", 0xFF00D2FF.toInt())
        
        // Debug log
        android.util.Log.d("SpeedometerWidget", "Accent color: ${String.format("0x%08X", accentColor)}")

        provideContent {
            GlanceTheme {
                // Border layer
                Box(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(Color(accentColor))
                        .cornerRadius(16.dp)
                        .padding(2.dp)
                ) {
                    // Content layer - top aligned, footer at bottom
                    Column(
                        modifier = GlanceModifier
                            .fillMaxSize()
                            .background(Color(0xFF14141E))
                            .cornerRadius(14.dp)
                            .padding(8.dp),
                        verticalAlignment = Alignment.Vertical.Top,
                        horizontalAlignment = Alignment.Horizontal.CenterHorizontally
                    ) {
                        // Main speed value
                        Row(
                            horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
                            verticalAlignment = Alignment.Vertical.Bottom
                        ) {
                            Text(
                                text = "$speed",
                                style = TextStyle(
                                    color = ColorProvider(Color.White),
                                    fontSize = 48.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Spacer(modifier = GlanceModifier.width(4.dp))
                            Text(
                                text = "km/h",
                                style = TextStyle(
                                    color = ColorProvider(Color(accentColor)),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            )
                        }

                        Spacer(modifier = GlanceModifier.height(4.dp))

                        // Trip bar
                        Row(
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .background(Color(0xFF1E1E2C))
                                .cornerRadius(6.dp)
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                .clickable(actionRunCallback<ResetTripAction>()),
                            horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
                            verticalAlignment = Alignment.Vertical.CenterVertically
                        ) {
                            Text(
                                text = "TRIP ${String.format(Locale.US, "%.1f", trip)} km · Tap Reset",
                                style = TextStyle(
                                    color = ColorProvider(Color(0xFFB0B0C0)),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            )
                        }

                        // Spacer pushes footer to bottom
                        Spacer(modifier = GlanceModifier.height(4.dp))

                        // Footer (was header)
                        Text(
                            text = "SPEED",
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

class ResetTripAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val prefs = context.getSharedPreferences("moto_dashboard_widget_prefs", Context.MODE_PRIVATE)
        prefs.edit().putFloat("trip_distance", 0.0f).apply()
        SpeedometerWidget().update(context, glanceId)
    }
}

class SpeedometerWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SpeedometerWidget()
}
