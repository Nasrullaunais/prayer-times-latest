package me.thanish.prayers.worker

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Initialise the notification channel and arm all prayer alarms.
 *
 * Call this the moment POST_NOTIFICATIONS is granted — from the first-launch dialog or from
 * the settings screen. MainActivity's own init runs before either of those can complete, so
 * without this call a user who grants the permission after launch gets no alarms until the
 * next cold start.
 *
 * Idempotent, and does its DataStore work off the main thread.
 */
fun scheduleAlarmsNow(context: Context) {
    val appCtx = context.applicationContext
    CoroutineScope(Dispatchers.IO).launch {
        NotificationWorker.initialize(appCtx)
        SchedulerWorker.initialize(appCtx)
    }
}
