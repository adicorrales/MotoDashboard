package adco.motodashboard.widgets

import android.app.Notification
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log

/**
 * Exposes the current "now playing" title, artist and playback state to the
 * Media widget.
 *
 * Title/artist are read directly from the media notification extras (the most
 * reliable source for a notification listener). Playback state (playing/paused)
 * is read from the active [MediaController]s as a best-effort enhancement.
 *
 * Requires the user to grant "Notification access" in system settings.
 */
class MediaNotificationListener : NotificationListenerService() {

    companion object {
        private const val TAG = "MediaNotificationListener"
    }

    private val prefs by lazy { getSharedPreferences("moto_dashboard_widget_prefs", Context.MODE_PRIVATE) }
    private val handler = Handler(Looper.getMainLooper())
    private var mediaSessionManager: MediaSessionManager? = null
    private val controllers = mutableListOf<MediaController>()
    private val callbacks = mutableMapOf<MediaSession.Token, MediaController.Callback>()

    // ─── Title/artist from the media notification (reliable) ──────────────────

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (!isMediaNotification(sbn)) return
        val extras = sbn.notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
        if (title.isNullOrBlank()) return
        val artist = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()

        Log.d(TAG, "Now playing: $title — $artist")
        prefs.edit()
            .putString("media_title", title)
            .putString("media_artist", artist)
            .apply()
        refreshMediaWidget()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        if (isMediaNotification(sbn)) {
            prefs.edit()
                .remove("media_title")
                .remove("media_artist")
                .apply()
            refreshMediaWidget()
        }
    }

    // ─── Playback state from MediaController (best effort) ────────────────────

    private val sessionListener = MediaSessionManager.OnActiveSessionsChangedListener { active ->
        updateControllers(active)
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        Log.d(TAG, "Notification listener connected")

        // Pick up any media notification that was already active when we connected.
        for (sbn in activeNotifications) {
            if (isMediaNotification(sbn)) {
                onNotificationPosted(sbn)
                break
            }
        }

        mediaSessionManager = getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
        val componentName = ComponentName(this, MediaNotificationListener::class.java)
        try {
            mediaSessionManager?.addOnActiveSessionsChangedListener(sessionListener, componentName)
            updateControllers(mediaSessionManager?.getActiveSessions(componentName))
        } catch (e: SecurityException) {
            Log.e(TAG, "No permission for active sessions", e)
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        try {
            mediaSessionManager?.removeOnActiveSessionsChangedListener(sessionListener)
        } catch (_: Exception) {
        }
        cleanupControllers()
    }

    private fun updateControllers(active: List<MediaController>?) {
        cleanupControllers()
        active?.forEach { controller ->
            val callback = object : MediaController.Callback() {
                override fun onMetadataChanged(metadata: MediaMetadata?) {
                    applyPlaybackState(controller)
                }

                override fun onPlaybackStateChanged(state: PlaybackState?) {
                    applyPlaybackState(controller)
                }
            }
            controller.registerCallback(callback, handler)
            callbacks[controller.sessionToken] = callback
            controllers.add(controller)
            applyPlaybackState(controller)
        }
    }

    private fun cleanupControllers() {
        controllers.forEach { controller ->
            callbacks[controller.sessionToken]?.let { callback ->
                try {
                    controller.unregisterCallback(callback)
                } catch (_: Exception) {
                }
            }
        }
        controllers.clear()
        callbacks.clear()
    }

    private fun applyPlaybackState(controller: MediaController) {
        val isPlaying = controller.playbackState?.state == PlaybackState.STATE_PLAYING
        prefs.edit().putBoolean("media_playing", isPlaying).apply()
        refreshMediaWidget()
    }

    // ─── Helpers ───────────────────────────────────────────────────────────────

    private fun isMediaNotification(sbn: StatusBarNotification): Boolean {
        val n = sbn.notification
        // Media apps mark their notification with the "transport" category and/or
        // attach a media session token (stored under the hidden EXTRA_MEDIA_SESSION key).
        return n.category == Notification.CATEGORY_TRANSPORT ||
                n.extras.get("android.mediaSession") != null
    }

    private fun refreshMediaWidget() {
        val appWidgetManager = AppWidgetManager.getInstance(this)
        val ids = appWidgetManager.getAppWidgetIds(ComponentName(this, MediaWidgetProvider::class.java))
        if (ids.isNotEmpty()) {
            MediaWidgetProvider.updateMedia(this, appWidgetManager, ids)
        }
    }
}
