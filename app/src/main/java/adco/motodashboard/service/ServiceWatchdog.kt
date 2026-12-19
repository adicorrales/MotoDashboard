package adco.motodashboard.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock

/**
 * Watchdog heartbeat that periodically checks whether the motorcycle conditions
 * (BT connected + charging) are met and restarts DashboardService if it was
 * killed unexpectedly. Scheduled via AlarmManager so it survives process death.
 */
class ServiceWatchdog : BroadcastReceiver() {

    companion object {
        private const val REQUEST_CODE = 2001
        private const val INTERVAL_MS = 60_000L // check every 60 seconds

        fun schedule(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, ServiceWatchdog::class.java)
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val triggerAt = SystemClock.elapsedRealtime() + INTERVAL_MS
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAt, pendingIntent)
            } else {
                alarmManager.setExact(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAt, pendingIntent)
            }
        }

        fun cancel(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, ServiceWatchdog::class.java)
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.cancel(pendingIntent)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        val prefs = context.getSharedPreferences(DashboardService.PREFS_NAME, Context.MODE_PRIVATE)
        val hibernationEnabled = prefs.getBoolean("hibernation_enabled", true)

        val shouldRun = if (hibernationEnabled) {
            RideCondition.isRideActive(context)
        } else {
            true // hibernation disabled — always keep running
        }

        if (shouldRun) {
            // (Re)start the service. startForegroundService is idempotent:
            // if already running, it just delivers onStartCommand again.
            DashboardService.start(context)
            // Keep the heartbeat alive for the next check
            schedule(context)
        } else {
            // Conditions not met — stop scheduling and let the service die
            cancel(context)
        }
    }
}
