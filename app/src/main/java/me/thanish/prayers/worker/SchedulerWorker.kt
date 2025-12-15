package me.thanish.prayers.worker

import android.content.Context
import android.util.Log
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import me.thanish.prayers.domain.NotificationOffset
import me.thanish.prayers.domain.PrayerTime
import me.thanish.prayers.domain.PrayerTimeCity
import me.thanish.prayers.domain.PrayerTimeMethod
import java.util.concurrent.TimeUnit

/**
 * Worker to schedule notifications for prayer times.
 * Runs every 6 hours to ensure upcoming prayers are always scheduled.
 */
class SchedulerWorker(context: Context, workerParams: WorkerParameters) :
    Worker(context, workerParams) {

    /**
     * Runs periodically to schedule notifications
     */
    override fun doWork(): Result {
        try {
            val method = PrayerTimeMethod.get(applicationContext)
            val city = PrayerTimeCity.get(applicationContext)
            schedule(applicationContext, method, city)
        } catch (e: Exception) {
            Log.e(TAG, "Error scheduling notifications", e)
            return Result.failure()
        }
        return Result.success()
    }

    companion object {
        private const val TAG = "SchedulerWorker"
        private const val PRAYERS_TO_SCHEDULE = 180 // Schedule 30 days ahead (6 prayers/day * 30 days)

        /**
         * Initialize the scheduler worker to run every 6 hours
         */
        fun initialize(context: Context) {
            val request =
                PeriodicWorkRequestBuilder<SchedulerWorker>(repeatInterval = 6, TimeUnit.HOURS)
                    .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                uniqueWorkName = TAG,
                existingPeriodicWorkPolicy = ExistingPeriodicWorkPolicy.KEEP,
                request = request
            )

            // Immediately schedule notifications for upcoming prayers
            schedule(context, PrayerTimeMethod.get(context), PrayerTimeCity.get(context))
        }

        /**
         * Schedule or reschedule notifications for next N prayer times
         */
        fun schedule(context: Context, method: PrayerTimeMethod, city: PrayerTimeCity) {
            if (!NotificationOffset.isEnabled(context)) {
                Log.i(TAG, "Notifications are disabled")
                return
            }
            Log.i(TAG, "Scheduling notifications for next $PRAYERS_TO_SCHEDULE prayers")

            // Cancel all existing scheduled alarms and active notifications first
            // This prevents duplicate notifications when settings change
            NotificationWorker.cancelAll(context)

            // Schedule new notifications
            PrayerTime.getNext(context, method, city, PRAYERS_TO_SCHEDULE)
                .filter { t -> t.type.shouldNotify() }
                .forEach { t -> NotificationWorker.schedule(context, t) }
        }
    }
}
