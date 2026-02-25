package me.thanish.prayers.routes.compass


import android.hardware.SensorManager
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.NavController
import me.thanish.prayers.R
import me.thanish.prayers.routes.RouteSpec
import me.thanish.prayers.routes.RouteType
import me.thanish.prayers.routes.compass.components.CalibrationGuideDialog
import me.thanish.prayers.routes.compass.components.CurrentHeading
import me.thanish.prayers.routes.compass.components.QiblaCompass
import me.thanish.prayers.theme.PrayersTheme

/**
 * Describes the route to use with navigation.
 */
val CompassRouteSpec = RouteSpec(
    name = "compass",
    text = R.string.route_compass_name,
    type = RouteType.PRIMARY,
    icon = {
        Pair(
            ImageVector.vectorResource(R.drawable.baseline_explore_24),
            ImageVector.vectorResource(R.drawable.outline_explore_24),
        )
    },
    content = { nav: NavController, modifier: Modifier -> CompassRoute(nav, modifier) }
)

/**
 * The main route with all the states and event handlers.
 * Uses QiblaState singleton to avoid refetching location/qibla on every navigation.
 */
@Composable
fun CompassRoute(nav: NavController, modifier: Modifier = Modifier) {
    var heading by remember { mutableFloatStateOf(0f) }
    var priority by remember { mutableIntStateOf(0) }
    var showCalibrationDialog by remember { mutableStateOf(false) }
    var calibrationDialogDismissed by remember { mutableStateOf(false) }

    // Only listen to heading changes - Qibla is fetched once at app launch
    CurrentHeading(onHeadingChanged = { newHeading, newPriority ->
        heading = newHeading
        priority = newPriority
    })

    // Show calibration dialog when accuracy is unreliable
    LaunchedEffect(priority) {
        if (priority == SensorManager.SENSOR_STATUS_UNRELIABLE && !calibrationDialogDismissed) {
            // Wait for 2 seconds to see if it stabilizes
            kotlinx.coroutines.delay(2000)
            // Check again if it's still unreliable
            if (priority == SensorManager.SENSOR_STATUS_UNRELIABLE) {
                showCalibrationDialog = true
            }
        } else if (priority >= SensorManager.SENSOR_STATUS_ACCURACY_LOW) {
            // Auto-dismiss when calibration improves
            showCalibrationDialog = false
        }
    }

    // Get Qibla direction from singleton state (already calculated at app launch)
    val qibla = QiblaState.qiblaDirection

    if (showCalibrationDialog) {
        CalibrationGuideDialog(
            onDismiss = {
                showCalibrationDialog = false
                calibrationDialogDismissed = true
            }
        )
    }

    CompassRouteView(qibla, heading, priority, modifier)
}

/**
 * The main route view without any states or event handlers.
 */
@Composable
fun CompassRouteView(
    qibla: Float,
    heading: Float,
    priority: Int,
    modifier: Modifier = Modifier
) {
    QiblaCompass(qibla, heading, priority)
}

/**
 * Preview of the main route with some example data.
 */
@Preview
@Composable
fun CompassRoutePreview() {
    PrayersTheme {
        Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
            CompassRouteView(
                qibla = (Math.PI / 8f).toFloat(),
                heading = (Math.PI / 4f).toFloat(),
                priority = SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM,
                modifier = Modifier.padding(innerPadding)
            )
        }
    }
}

/**
 * Preview of the main route with some example data.
 */
@Preview
@Composable
fun CompassRoutePreviewLowAccuracy() {
    PrayersTheme {
        Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
            CompassRouteView(
                qibla = (Math.PI / 8f).toFloat(),
                heading = (Math.PI / 4f).toFloat(),
                priority = SensorManager.SENSOR_STATUS_ACCURACY_LOW,
                modifier = Modifier.padding(innerPadding)
            )
        }
    }
}
