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
import androidx.glance.appwidget.state.getAppWidgetState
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
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import java.util.Locale

class RiderInfoWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val state = getAppWidgetState(context, PreferencesGlanceStateDefinition, id)
        val maxSpeed = state[WidgetKeys.MAX_SPEED] ?: 0
        val rideStart = state[WidgetKeys.RIDE_START_TIME] ?: 0L
        val duration = if (rideStart > 0L) {
            val ms = System.currentTimeMillis() - rideStart
            String.format(Locale.US, "%02d:%02d", ms / 3600000, (ms % 3600000) / 60000)
        } else "00:00"
        val gpsStatus = state[WidgetKeys.GPS_STATUS] ?: "NO FIX"
        val accentColor = state[WidgetKeys.ACCENT_COLOR] ?: 0xFF00D2FF.toInt()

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
                        Row(
                            modifier = GlanceModifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.Horizontal.CenterHorizontally
                        ) {
                            Column(horizontalAlignment = Alignment.Horizontal.CenterHorizontally) {
                                Text(
                                    text = "MAX",
                                    style = TextStyle(color = ColorProvider(Color(0xFF808090)), fontSize = 11.sp)
                                )
                                Text(
                                    text = "$maxSpeed",
                                    style = TextStyle(color = ColorProvider(Color.White), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                )
                            }
                            Spacer(modifier = GlanceModifier.width(12.dp))
                            Column(horizontalAlignment = Alignment.Horizontal.CenterHorizontally) {
                                Text(
                                    text = "TIME",
                                    style = TextStyle(color = ColorProvider(Color(0xFF808090)), fontSize = 11.sp)
                                )
                                Text(
                                    text = duration,
                                    style = TextStyle(color = ColorProvider(Color.White), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                )
                            }
                            Spacer(modifier = GlanceModifier.width(12.dp))
                            Column(horizontalAlignment = Alignment.Horizontal.CenterHorizontally) {
                                Text(
                                    text = "GPS",
                                    style = TextStyle(color = ColorProvider(Color(0xFF808090)), fontSize = 11.sp)
                                )
                                Text(
                                    text = gpsStatus,
                                    style = TextStyle(color = ColorProvider(Color(0xFF00FF88)), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                )
                            }
                        }

                        Spacer(modifier = GlanceModifier.height(4.dp))

                        Text(
                            text = "RIDE STATUS",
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

class RiderInfoWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = RiderInfoWidget()
}
