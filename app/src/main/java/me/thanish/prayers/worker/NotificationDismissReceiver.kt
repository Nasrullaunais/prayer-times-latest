package me.thanish.prayers.worker

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

/**
 * BroadcastReceiver to dismiss prayer notifications after countdown completes.
 * This serves as a backup for setTimeoutAfter() which may not work reliably on all devices.
 */
class NotificationDismissReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null || intent == null) return

        val notificationId = intent.getIntExtra("notificationId", -1)
        if (notificationId == -1) {
            Log.w(TAG, "Invalid notification ID for dismissal")
            return
        }

        Log.i(TAG, "Dismissing notification $notificationId after countdown completion")
        val notificationManager = context.getSystemService(NotificationManager::class.java)
        notificationManager.cancel(notificationId)
    }

    companion object {
        private const val TAG = "NotificationDismiss"
    }
}

