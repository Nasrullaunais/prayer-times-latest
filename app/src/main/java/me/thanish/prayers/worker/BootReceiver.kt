package me.thanish.prayers.worker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

/**
 * BootReceiver reschedules all prayer notifications after device boot.
 *
 * Wrapped in goAsync so the process is not killed by Android's boot-time
 * process trim before the reschedule completes. For extra reliability on
 * devices that aggressively trim background processes during boot, a short
 * foreground service (BootForegroundService) is started to keep the process
 * alive just long enough for the alarm rearm to finish.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED || context == null) return
        val appCtx = context.applicationContext
        Log.i(TAG, "Device booted, starting reschedule")

        // Best-effort: start a short foreground service to guarantee the
        // process stays alive long enough to rearm all alarms while the
        // device is still finishing its boot-time process trim.
        try {
            appCtx.startForegroundService(Intent(appCtx, BootForegroundService::class.java))
        } catch (e: Exception) {
            Log.w(TAG, "Could not start BootForegroundService, falling back to goAsync only", e)
            goAsync {
                SchedulerWorker.initialize(appCtx)
            }
        }
    }

    companion object {
        private const val TAG = "BootReceiver"
    }
}
