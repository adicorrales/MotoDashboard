package adco.motodashboard.widgets

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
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
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import adco.motodashboard.service.MapImageFetcher
import java.io.File

class MapWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val prefs = context.getSharedPreferences("moto_dashboard_widget_prefs", Context.MODE_PRIVATE)
        val lat = prefs.getFloat("latitude", 0f).toDouble()
        val lng = prefs.getFloat("longitude", 0f).toDouble()
        val gpsStatus = prefs.getString("gps_status", "SEARCHING...") ?: "SEARCHING..."
        val accentColor = prefs.getInt("accent_color", 0xFF00D2FF.toInt())
        
        // Fetch map image if we have valid coordinates
        val mapImagePath = if (lat != 0.0 && lng != 0.0) {
            MapImageFetcher.fetchMapImage(context, lat, lng)
        } else null
        
        // Load bitmap if image exists
        val mapBitmap = mapImagePath?.let { path ->
            val file = File(path)
            if (file.exists()) BitmapFactory.decodeFile(path) else null
        }

        provideContent {
            GlanceTheme {
                Box(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(Color(accentColor))
                        .cornerRadius(16.dp)
                        .padding(2.dp)
                ) {
                    // Map image or placeholder - takes full space
                    if (mapBitmap != null) {
                        Box(
                            modifier = GlanceModifier
                                .fillMaxSize()
                                .background(Color(0xFF14141E))
                                .cornerRadius(14.dp)
                                .clickable(actionRunCallback<OpenMapAction>()),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                provider = ImageProvider(mapBitmap),
                                contentDescription = "Map preview"
                            )
                        }
                    } else {
                        // Placeholder when no map available
                        Box(
                            modifier = GlanceModifier
                                .fillMaxSize()
                                .background(Color(0xFF14141E))
                                .cornerRadius(14.dp)
                                .clickable(actionRunCallback<OpenMapAction>()),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.Horizontal.CenterHorizontally
                            ) {
                                Text(
                                    text = "🗺️",
                                    style = TextStyle(fontSize = 32.sp)
                                )
                                Text(
                                    text = if (lat != 0.0 && lng != 0.0) "Loading map..." else "Waiting for GPS...",
                                    style = TextStyle(
                                        color = ColorProvider(Color(0xFF808090)),
                                        fontSize = 11.sp
                                    )
                                )
                            }
                        }
                    }
                    
                    // Footer overlay at bottom using padding
                    Column(
                        modifier = GlanceModifier
                            .fillMaxSize()
                            .padding(bottom = 8.dp),
                        verticalAlignment = Alignment.Vertical.Bottom,
                        horizontalAlignment = Alignment.Horizontal.CenterHorizontally
                    ) {
                        // Semi-transparent background for footer
                        Column(
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .background(Color(0xCC14141E))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalAlignment = Alignment.Horizontal.CenterHorizontally
                        ) {
                            // GPS status
                            Text(
                                text = gpsStatus,
                                style = TextStyle(
                                    color = ColorProvider(Color(0xFF00FF88)),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            )
                            
                            // Coordinates (if available)
                            if (lat != 0.0 && lng != 0.0) {
                                Text(
                                    text = "${String.format("%.4f", lat)}, ${String.format("%.4f", lng)}",
                                    style = TextStyle(
                                        color = ColorProvider(Color(0xFFB0B0C0)),
                                        fontSize = 9.sp
                                    )
                                )
                            }

                            // Footer
                            Text(
                                text = "MAP · TAP TO OPEN",
                                style = TextStyle(
                                    color = ColorProvider(Color(accentColor)),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

class OpenMapAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val prefs = context.getSharedPreferences("moto_dashboard_widget_prefs", Context.MODE_PRIVATE)
        val lat = prefs.getFloat("latitude", 0f).toDouble()
        val lng = prefs.getFloat("longitude", 0f).toDouble()
        
        val uri = if (lat != 0.0 && lng != 0.0) {
            "geo:$lat,$lng?q=$lat,$lng"
        } else {
            "geo:0,0?q=Current+Location"
        }
        
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uri)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try { context.startActivity(intent) } catch (_: Exception) {}
    }
}

class MapWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MapWidget()
}
