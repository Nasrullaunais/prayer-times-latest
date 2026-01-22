package me.thanish.prayers.widget.prayergrid

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

/**
 * PrayerGridWidgetUpdateWorker updates the prayer grid widget periodically.
 */
class PrayerGridWidgetUpdateWorker(
    private val context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            // Update all widget instances
            val manager = GlanceAppWidgetManager(context)
            val glanceIds = manager.getGlanceIds(PrayerGridWidget::class.java)
            glanceIds.forEach { glanceId ->
                PrayerGridWidget().update(context, glanceId)
            }
            Result.success()
        } catch (e: Exception) {
            e.printStackTrace()
            Result.retry()
        }
    }

    companion object {
        private const val WORK_NAME = "PrayerGridWidgetUpdateWorker"

        /**
         * Schedule periodic widget updates every 15 minutes (Android minimum for periodic work).
         * For more frequent updates, the widget uses a DataStore with 30-second refresh interval.
         * Initial delay is minimized to ensure quick first update.
         */
        fun schedulePeriodicUpdates(context: Context) {
            val updateRequest = PeriodicWorkRequestBuilder<PrayerGridWidgetUpdateWorker>(
                repeatInterval = 15,
                repeatIntervalTimeUnit = TimeUnit.MINUTES
            )
                .setInitialDelay(0, TimeUnit.SECONDS)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.REPLACE,
                updateRequest
            )
        }

        /**
         * Cancel scheduled widget updates.
         */
        fun cancelPeriodicUpdates(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
    }
}
