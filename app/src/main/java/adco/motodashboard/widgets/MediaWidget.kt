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

class MediaWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
        val musicActive = am.isMusicActive
        val prefs = context.getSharedPreferences("moto_dashboard_widget_prefs", Context.MODE_PRIVATE)
        val isPlaying = prefs.getBoolean("media_playing", musicActive)
        val title = if (musicActive) "♪ Audio Active" else "No Audio"
        val artist = if (musicActive) "Tap controls below" else "Start playing music"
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
                        Column(
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .background(Color(0xFF1E1E2C))
                                .cornerRadius(8.dp)
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.Horizontal.CenterHorizontally
                        ) {
                            Text(
                                text = title,
                                style = TextStyle(
                                    color = ColorProvider(Color.White),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                text = artist,
                                style = TextStyle(
                                    color = ColorProvider(Color(0xFFB0B0C0)),
                                    fontSize = 12.sp
                                )
                            )
                            Spacer(modifier = GlanceModifier.height(4.dp))
                            Row(
                                modifier = GlanceModifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
                                verticalAlignment = Alignment.Vertical.CenterVertically
                            ) {
                                Text(
                                    text = "⏮",
                                    modifier = GlanceModifier.clickable(actionRunCallback<PrevTrackAction>()),
                                    style = TextStyle(
                                        color = ColorProvider(Color(0x40FFFFFF)),
                                        fontSize = 11.sp
                                    )
                                )
                                Spacer(modifier = GlanceModifier.width(24.dp))
                                Text(
                                    text = if (isPlaying) "⏸" else "⏵",
                                    modifier = GlanceModifier.clickable(actionRunCallback<TogglePlayAction>()),
                                    style = TextStyle(
                                        color = ColorProvider(Color(0x40FFFFFF)),
                                        fontSize = 11.sp
                                    )
                                )
                                Spacer(modifier = GlanceModifier.width(24.dp))
                                Text(
                                    text = "⏭",
                                    modifier = GlanceModifier.clickable(actionRunCallback<NextTrackAction>()),
                                    style = TextStyle(
                                        color = ColorProvider(Color(0x40FFFFFF)),
                                        fontSize = 11.sp
                                    )
                                )
                            }
                        }

                        // Spacer pushes footer to bottom
                        Spacer(modifier = GlanceModifier.height(4.dp))

                        // Footer (was header)
                        Text(
                            text = "MEDIA",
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

class TogglePlayAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val prefs = context.getSharedPreferences("moto_dashboard_widget_prefs", Context.MODE_PRIVATE)
        val isPlaying = prefs.getBoolean("media_playing", false)
        prefs.edit().putBoolean("media_playing", !isPlaying).apply()
        sendMediaKey(context, android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
        MediaWidget().update(context, glanceId)
    }
}

class NextTrackAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        sendMediaKey(context, android.view.KeyEvent.KEYCODE_MEDIA_NEXT)
        MediaWidget().update(context, glanceId)
    }
}

class PrevTrackAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        sendMediaKey(context, android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS)
        MediaWidget().update(context, glanceId)
    }
}

private fun sendMediaKey(context: Context, keyCode: Int) {
    val am = context.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
    val now = android.os.SystemClock.uptimeMillis()
    am.dispatchMediaKeyEvent(android.view.KeyEvent(now, now, android.view.KeyEvent.ACTION_DOWN, keyCode, 0))
    am.dispatchMediaKeyEvent(android.view.KeyEvent(now, now, android.view.KeyEvent.ACTION_UP, keyCode, 0))
}

class MediaWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MediaWidget()
}
