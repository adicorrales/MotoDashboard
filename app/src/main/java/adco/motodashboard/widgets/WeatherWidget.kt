package adco.motodashboard.widgets

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider

class WeatherWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val prefs = context.getSharedPreferences("moto_dashboard_widget_prefs", Context.MODE_PRIVATE)
        val temp = prefs.getInt("weather_temp", 0)
        val condition = prefs.getString("weather_condition", "--") ?: "--"
        val pop = prefs.getInt("weather_pop", 0)
        val accentColor = prefs.getInt("accent_color", 0xFF00D2FF.toInt())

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
                            .padding(8.dp),
                        verticalAlignment = Alignment.Vertical.Top,
                        horizontalAlignment = Alignment.Horizontal.CenterHorizontally
                    ) {
                        // Main content
                        Text(
                            text = condition,
                            style = TextStyle(
                                color = ColorProvider(Color(0xFFB0B0C0)),
                                fontSize = 12.sp
                            )
                        )
                        Spacer(modifier = GlanceModifier.height(4.dp))
                        Row(
                            horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
                            verticalAlignment = Alignment.Vertical.Bottom
                        ) {
                            Column(horizontalAlignment = Alignment.Horizontal.CenterHorizontally) {
                                Text(text = "⛅", style = TextStyle(fontSize = 16.sp))
                                Text(
                                    text = "$temp°C",
                                    style = TextStyle(
                                        color = ColorProvider(Color.White),
                                        fontSize = 36.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                            Spacer(modifier = GlanceModifier.width(16.dp))
                            Column(horizontalAlignment = Alignment.Horizontal.CenterHorizontally) {
                                Text(text = "💧", style = TextStyle(fontSize = 16.sp))
                                Text(
                                    text = "$pop%",
                                    style = TextStyle(
                                        color = ColorProvider(if (pop > 50) Color(0xFFFF5555) else Color(0xFF00FF88)),
                                        fontSize = 36.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }

                        // Spacer pushes footer to bottom
                        Spacer(modifier = GlanceModifier.height(4.dp))

                        // Footer (was header)
                        Text(
                            text = "WEATHER",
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

class WeatherWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WeatherWidget()
}
