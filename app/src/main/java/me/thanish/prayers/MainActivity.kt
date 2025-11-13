package me.thanish.prayers

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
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

        // Initialize workers asynchronously
        CoroutineScope(Dispatchers.IO).launch {
            SchedulerWorker.initialize(applicationContext)
            NotificationWorker.initialize(applicationContext)
        }

        setContent {
            PrayersTheme {
                Navigation()
            }
        }
    }
}
