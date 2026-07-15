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
        // v2 = migrated to alarm-driven primary updates; this periodic worker
        // is a safety net only. Versioned so UPDATE policy can replace v1 cleanly.
        private const val WORK_VERSION = 2
        private const val WORK_NAME = "PrayerGridWidgetUpdateWorker.v$WORK_VERSION"

        /**
         * Schedule periodic widget updates every 30 minutes as a safety net.
         *
         * Primary updates are driven by exact one-time alarms scheduled around prayer times.
         * This periodic worker (30 min) ensures the widget still refreshes if alarms are missed
         * (for example after a reboot or alarm cancellation on some devices).
         */
        fun schedulePeriodicUpdates(context: Context) {
            val updateRequest = PeriodicWorkRequestBuilder<PrayerGridWidgetUpdateWorker>(
                repeatInterval = 30,
                repeatIntervalTimeUnit = TimeUnit.MINUTES
            )
                .setInitialDelay(0, TimeUnit.SECONDS)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                updateRequest
            )
        }

        /**
         * Cancel scheduled widget updates.
         */
        fun cancelPeriodicUpdates(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }

        /**
         * One-shot migration helper to cancel the v1 (unversioned) work on upgrade.
         * Idempotent — safe to call multiple times.
         */
        fun cancelLegacyWork(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork("PrayerGridWidgetUpdateWorker")
        }
    }
}
