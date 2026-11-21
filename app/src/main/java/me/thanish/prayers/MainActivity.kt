package me.thanish.prayers

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import me.thanish.prayers.domain.LocationBasedCity
import me.thanish.prayers.domain.NotificationOffset
import me.thanish.prayers.domain.PrayerTimeCity
import me.thanish.prayers.domain.PrayerTimeMethod
import me.thanish.prayers.domain.FirstLaunch
import me.thanish.prayers.domain.HijriCalendarOffset
import me.thanish.prayers.theme.PrayersTheme
import me.thanish.prayers.worker.NotificationWorker
import me.thanish.prayers.worker.SchedulerWorker

/**
 * MainActivity is the main activity of the app.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Enable edge-to-edge display and fix navigation bar color
        enableEdgeToEdge()

        // Initialize workers asynchronously. Every cold start we:
        //   1. Create the notification channel if it doesn't exist yet (cheap, idempotent).
        //   2. Redraw the Prayer Grid widget so it reflects the latest settings.
        //   3. Run SchedulerWorker.initialize() — this is the critical step that
        //      schedules all prayer alarms. It is gated only on the user's
        //      notification preference (NotificationOffset), not on the OS
        //      permission state. If the user later grants POST_NOTIFICATIONS,
        //      the permission-dialog success handler triggers another
        //      SchedulerWorker.initialize().
        CoroutineScope(Dispatchers.IO).launch {
            val ctx = applicationContext

            if (FirstLaunch.isFirstLaunch(ctx)) {
                HijriCalendarOffset.set(
                    ctx,
                    HijriCalendarOffset(HijriCalendarOffset.DEFAULT_OFFSET)
                )
                FirstLaunch.markAsLaunched(ctx)
            }

            me.thanish.prayers.widget.prayergrid.PrayerGridWidgetAlarmReceiver.requestRefresh(ctx)

            // Always (re)initialise the notification channel if notifications
            // are enabled in user settings. NotificationChannel.createNotificationChannel
            // is a no-op if the channel already exists, so this is safe to call
            // on every cold start. We must NOT recreate it for the case where
            // notifications are disabled — we want to keep the channel (so the
            // user's permission grant survives), but no alarms will fire
            // because SchedulerWorker.schedule checks NotificationOffset itself.
            if (NotificationOffset.isEnabled(ctx)) {
                val permissionGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    ContextCompat.checkSelfPermission(
                        ctx, Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                } else true

                NotificationWorker.initialize(ctx)
                Log.i(
                    "MainActivity",
                    "Notification preference on, OS permission granted=$permissionGranted — scheduling alarms"
                )

                SchedulerWorker.initialize(ctx)

                if (!permissionGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    // Permission not yet granted: the permission dialog will be
                    // shown by the Compose layer. The success handler there calls
                    // SchedulerWorker.initialize again once the user grants it.
                    Log.w(
                        "MainActivity",
                        "POST_NOTIFICATIONS not granted yet — alarms will not show until user enables in dialog"
                    )
                }
            } else {
                Log.i("MainActivity", "Notifications disabled in user settings — cancelling any stale alarms")
                // IMPORTANT: SchedulerWorker.schedule short-circuits when notifications
                // are disabled — it only cancels the daily 03:00 reschedule alarm,
                // NOT the individual prayer alarms. We must cancel those explicitly
                // here, otherwise alarms armed while notifications were enabled
                // continue to fire (wasting battery) even after the user disabled
                // notifications.
                NotificationWorker.cancelAll(ctx)
                NotificationWorker.clearActiveNotifications(ctx)
                SchedulerWorker.schedule(ctx, PrayerTimeMethod.get(ctx), PrayerTimeCity.get(ctx))
            }
        }

        // Detect location and set city if using ACJU method
        detectAndSetLocationBasedCity()

        setContent {
            PrayersTheme {
                Navigation()
            }
        }
    }

    /**
     * Detects user's location and sets the nearest city if ACJU method is selected.
     * Only runs if location permission is granted.
     * Reschedules notifications if city changes.
     */
    private fun detectAndSetLocationBasedCity() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Only update city if using ACJU method
                val currentMethod = PrayerTimeMethod.get(applicationContext)
                if (currentMethod != PrayerTimeMethod.acju) {
                    return@launch
                }

                // Check if location permission is granted
                val hasLocationPermission = ContextCompat.checkSelfPermission(
                    applicationContext,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED

                if (hasLocationPermission) {
                    // Get current city before detection
                    val currentCity = PrayerTimeCity.get(applicationContext)

                    // Detect nearest city based on location
                    val nearestCity = LocationBasedCity.detectNearestCity(applicationContext)

                    // Only update and reschedule if city actually changed
                    if (nearestCity != currentCity) {
                        // Update the city setting
                        PrayerTimeCity.set(applicationContext, nearestCity)

                        // Reschedule notifications with new city if notifications are enabled
                        if (me.thanish.prayers.domain.NotificationOffset.isEnabled(applicationContext)) {
                            me.thanish.prayers.worker.SchedulerWorker.schedule(
                                applicationContext,
                                currentMethod,
                                nearestCity
                            )
                        }

                        // Force widget alarm/work reschedule for new city so widget shows correct times
                        try {
                            me.thanish.prayers.widget.WidgetAlarmScheduler.rescheduleAll(applicationContext)
                        } catch (_: Exception) {
                            // best-effort; ignore failures
                        }
                    }
                }
            } catch (_: Exception) {
                // If anything goes wrong, silently fail - user can set city manually
            }
        }
    }
}
