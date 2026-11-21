package me.thanish.prayers.worker

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

/**
 * Safety-net CoroutineWorker that re-runs the notification schedule if the
 * primary setAlarmClock broadcast was killed before completing.
 *
 * Queued as a OneTimeWorkRequest with a 15-minute initial delay by
 * SchedulerWorker.schedule(). If the broadcast receiver completed successfully,
 * a new reschedule alarm is already set for tomorrow and this worker's work is
 * redundant (running it again is idempotent). If the receiver was killed,
 * this worker ensures prayers are still scheduled.
 *
 * WorkManager workers can be deferred during Doze/App Standby — that is expected
 * and acceptable because this is purely a safety net. The primary scheduling path
 * is always the setAlarmClock alarm.
 */
class NotificationUpdateWorker(
    private val context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    companion object {
        private const val TAG = "NotificationUpdateWorker"
    }

    override suspend fun doWork(): Result {
        return try {
            Log.i(TAG, "Safety-net reschedule running")
            SchedulerWorker.initialize(context.applicationContext)
            Log.i(TAG, "Safety-net reschedule completed")
            Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "Safety-net reschedule failed", e)
            Result.retry()
        }
    }
}
