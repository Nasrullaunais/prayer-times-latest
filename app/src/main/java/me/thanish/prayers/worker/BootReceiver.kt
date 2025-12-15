package me.thanish.prayers.worker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

/**
 * BootReceiver receives broadcast when the device boots up
 * and reschedules all prayer notifications.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {
            Log.i(TAG, "Device booted, rescheduling notifications")
            context?.let {
                // Reinitialize the scheduler which will schedule upcoming prayers
                SchedulerWorker.initialize(it)
            }
        }
    }

    companion object {
        private const val TAG = "BootReceiver"
    }
}

