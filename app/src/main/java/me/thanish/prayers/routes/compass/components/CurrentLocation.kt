package me.thanish.prayers.routes.compass.components

import android.Manifest.permission.ACCESS_COARSE_LOCATION
import android.annotation.SuppressLint
import android.location.Location
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import me.thanish.prayers.device.RequestPermission

private const val TAG = "CurrentLocation"

/**
 * The default location to use if no location is available (Colombo, Sri Lanka).
 */
private val DEFAULT_LOCATION = Location("app").apply {
    latitude = 6.9270
    longitude = 79.8612
}

/**
 * A composable that requests the current location of the user ONCE on app launch.
 * Does not continuously track location - only fetches it once.
 */
@Composable
fun CurrentLocation(onLocationResult: (Location?) -> Unit) {
    val context = LocalContext.current
    val client = remember { LocationServices.getFusedLocationProviderClient(context) }
    var launched by remember { mutableStateOf(false) }

    // Run only the first time
    LaunchedEffect(key1 = Unit) {
        if (launched) {
            return@LaunchedEffect
        }
        launched = true
        // emit the default location until the user grants permission
        onLocationResult(DEFAULT_LOCATION)
    }

    RequestPermission(
        requestedPermissions = arrayOf(ACCESS_COARSE_LOCATION),
        handleSuccess = { requestSingleLocation(client, onLocationResult) },
        handleFailure = { onLocationResult(DEFAULT_LOCATION) }
    )
}

/**
 * Requests a single location update from the FusedLocationProviderClient.
 * First tries to get the last known location, if not available requests a current location.
 */
@SuppressLint("MissingPermission")
private fun requestSingleLocation(
    fusedLocationClient: FusedLocationProviderClient,
    onLocationResult: (Location?) -> Unit
) {
    // First, try to get the last known location (fastest)
    fusedLocationClient.lastLocation.addOnSuccessListener { location ->
        if (location != null) {
            Log.d(TAG, "Using last known location: ${location.latitude}, ${location.longitude}")
            onLocationResult(location)
        } else {
            // If last location is null, request a fresh location
            Log.d(TAG, "Last location not available, requesting current location")
            requestCurrentLocation(fusedLocationClient, onLocationResult)
        }
    }.addOnFailureListener { e ->
        Log.e(TAG, "Failed to get last location", e)
        requestCurrentLocation(fusedLocationClient, onLocationResult)
    }
}

/**
 * Requests the current location once.
 */
@SuppressLint("MissingPermission")
private fun requestCurrentLocation(
    fusedLocationClient: FusedLocationProviderClient,
    onLocationResult: (Location?) -> Unit
) {
    val cancellationTokenSource = CancellationTokenSource()

    fusedLocationClient.getCurrentLocation(
        Priority.PRIORITY_BALANCED_POWER_ACCURACY,
        cancellationTokenSource.token
    ).addOnSuccessListener { location ->
        if (location != null) {
            Log.d(TAG, "Current location obtained: ${location.latitude}, ${location.longitude}")
            onLocationResult(location)
        } else {
            Log.w(TAG, "Current location is null, using default")
            onLocationResult(DEFAULT_LOCATION)
        }
    }.addOnFailureListener { e ->
        Log.e(TAG, "Failed to get current location", e)
        onLocationResult(DEFAULT_LOCATION)
    }
}
