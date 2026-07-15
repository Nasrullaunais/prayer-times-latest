package me.thanish.prayers

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import me.thanish.prayers.domain.LocationBasedCity
import me.thanish.prayers.domain.PrayerTimeCity
import me.thanish.prayers.domain.PrayerTimeMethod
import me.thanish.prayers.domain.FirstLaunch
import me.thanish.prayers.domain.HijriCalendarOffset
import me.thanish.prayers.theme.PrayersTheme
import me.thanish.prayers.worker.NotificationWorker
import me.thanish.prayers.worker.SchedulerWorker
import me.thanish.prayers.widget.prayergrid.PrayerGridWidgetAlarmReceiver

/**
 * MainActivity is the main activity of the app.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Enable edge-to-edge display and fix navigation bar color
        enableEdgeToEdge()

        // Initialize workers asynchronously
        CoroutineScope(Dispatchers.IO).launch {
            if (FirstLaunch.isFirstLaunch(applicationContext)) {
                HijriCalendarOffset.set(
                    applicationContext,
                    HijriCalendarOffset(HijriCalendarOffset.DEFAULT_OFFSET)
                )
                FirstLaunch.markAsLaunched(applicationContext)
                // Create the notification channel exactly once on first launch.
                // Never recreate it on subsequent cold starts — that resets
                // user-customised sound/importance settings.
                NotificationWorker.initialize(applicationContext)
            }

            // Cancel legacy unversioned WorkManager workers from older app versions.
            me.thanish.prayers.widget.prayergrid.PrayerGridWidgetUpdateWorker
                .cancelLegacyWork(applicationContext)

            SchedulerWorker.initialize(applicationContext)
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
                            PrayerGridWidgetAlarmReceiver.forceReschedule(applicationContext)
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
