package adco.motodashboard.widgets

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.Action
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

class SpeedDialWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val prefs = context.getSharedPreferences("moto_dashboard_widget_prefs", Context.MODE_PRIVATE)
        val name1 = prefs.getString("speeddial_name_1", "Emergency") ?: "Emergency"
        val name2 = prefs.getString("speeddial_name_2", "Home") ?: "Home"
        val name3 = prefs.getString("speeddial_name_3", "Mechanic") ?: "Mechanic"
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
                        contactRow(name1, actionRunCallback<DialContact1Action>())
                        Spacer(modifier = GlanceModifier.height(3.dp))
                        contactRow(name2, actionRunCallback<DialContact2Action>())
                        Spacer(modifier = GlanceModifier.height(3.dp))
                        contactRow(name3, actionRunCallback<DialContact3Action>())

                        // Spacer pushes footer to bottom
                        Spacer(modifier = GlanceModifier.height(4.dp))

                        // Footer (was header)
                        Text(
                            text = "SPEED DIAL",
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

    @Composable
    private fun contactRow(name: String, action: Action) = Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .background(Color(0xFF1E1E2C))
            .cornerRadius(6.dp)
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .clickable(action),
        horizontalAlignment = Alignment.Horizontal.Start,
        verticalAlignment = Alignment.Vertical.CenterVertically
    ) {
        Text(text = "📞", style = TextStyle(fontSize = 13.sp))
        Spacer(modifier = GlanceModifier.width(4.dp))
        Text(
            text = name,
            style = TextStyle(
                color = ColorProvider(Color.White),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
        )
    }
}

class DialContact1Action : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val prefs = context.getSharedPreferences("moto_dashboard_widget_prefs", Context.MODE_PRIVATE)
        val phone = prefs.getString("speeddial_phone_1", "911") ?: "911"
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try { context.startActivity(intent) } catch (_: Exception) {}
    }
}

class DialContact2Action : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val prefs = context.getSharedPreferences("moto_dashboard_widget_prefs", Context.MODE_PRIVATE)
        val phone = prefs.getString("speeddial_phone_2", "555-0101") ?: "555-0101"
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try { context.startActivity(intent) } catch (_: Exception) {}
    }
}

class DialContact3Action : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val prefs = context.getSharedPreferences("moto_dashboard_widget_prefs", Context.MODE_PRIVATE)
        val phone = prefs.getString("speeddial_phone_3", "555-0199") ?: "555-0199"
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try { context.startActivity(intent) } catch (_: Exception) {}
    }
}

class SpeedDialWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SpeedDialWidget()
}
