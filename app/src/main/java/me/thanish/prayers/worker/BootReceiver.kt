package me.thanish.prayers.worker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

/**
 * BootReceiver reschedules all prayer notifications and widget alarms after device boot.
 *
 * Responds to both:
 *  - ACTION_BOOT_COMPLETED: fired after the user's first unlock (normal boot)
 *  - ACTION_LOCKED_BOOT_COMPLETED: fired immediately after kernel boot, before first unlock
 *
 * The LOCKED_BOOT_COMPLETED handler is critical on Android 14 for Fajr: if the device
 * reboots during the night, we need alarms rearmed before the user unlocks (which may be
 * after Fajr time). The class must be android:directBootAware="true" in the manifest
 * for LOCKED_BOOT_COMPLETED to be delivered.
 *
 * Wrapped in goAsync so the process is not killed by Android's boot-time process trim
 * before the reschedule completes. A short foreground service (BootForegroundService)
 * is started for extra reliability on devices that aggressively trim background processes.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        val action = intent?.action ?: return
        if (context == null) return

        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_LOCKED_BOOT_COMPLETED
        ) return

        val appCtx = context.applicationContext
        Log.i(TAG, "Boot event ($action) — rearming all alarms")

        // Best-effort: start a short foreground service to guarantee the
        // process stays alive long enough to rearm all alarms while the
        // device is still finishing its boot-time process trim.
        //
        // Note: BootForegroundService itself calls SchedulerWorker.initialize()
        // and WidgetAlarmScheduler.rescheduleAll() — we do not duplicate that here.
        try {
            appCtx.startForegroundService(Intent(appCtx, BootForegroundService::class.java))
        } catch (e: Exception) {
            Log.w(TAG, "Could not start BootForegroundService, falling back to goAsync", e)
            goAsync {
                SchedulerWorker.initialize(appCtx)
                try {
                    me.thanish.prayers.widget.WidgetAlarmScheduler.rescheduleAll(appCtx)
                } catch (t: Throwable) {
                    Log.w(TAG, "Widget alarm rearm failed", t)
                }
            }
        }
    }

    companion object {
        private const val TAG = "BootReceiver"
    }
}
