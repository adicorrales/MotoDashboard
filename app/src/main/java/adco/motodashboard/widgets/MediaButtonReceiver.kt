package adco.motodashboard.widgets

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.SystemClock
import android.view.KeyEvent

/**
 * Handles media button taps from the Media widget (RemoteViews).
 * Sends the corresponding media key event to the active media session and
 * keeps the local play/pause state (and widget) in sync.
 */
class MediaButtonReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val action = intent.action
        val isPlayPause = action != "MEDIA_PREV" && action != "MEDIA_NEXT"
        val keyCode = when (action) {
            "MEDIA_PREV" -> KeyEvent.KEYCODE_MEDIA_PREVIOUS
            "MEDIA_NEXT" -> KeyEvent.KEYCODE_MEDIA_NEXT
            else -> KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
        }
        val now = SystemClock.uptimeMillis()
        am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
        am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))

        val prefs = context.getSharedPreferences("moto_dashboard_widget_prefs", Context.MODE_PRIVATE)
        if (isPlayPause) {
            val isPlaying = prefs.getBoolean("media_playing", false)
            prefs.edit().putBoolean("media_playing", !isPlaying).apply()
        }

        // Refresh the widget so the play/pause icon (and any title/artist change
        // after prev/next) is reflected immediately.
        val appWidgetManager = AppWidgetManager.getInstance(context)
        val ids = appWidgetManager.getAppWidgetIds(ComponentName(context, MediaWidgetProvider::class.java))
        if (ids.isNotEmpty()) {
            MediaWidgetProvider.updateMedia(context, appWidgetManager, ids)
        }
    }
}
