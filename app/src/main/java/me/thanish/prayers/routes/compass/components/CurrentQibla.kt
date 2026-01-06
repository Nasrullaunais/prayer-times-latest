package me.thanish.prayers.routes.compass.components

import android.location.Location
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

private const val TAG = "CurrentQibla"

/**
 * The location of the Qibla in Makkah, Saudi Arabia.
 */
private val MAKKAH_LOCATION = Location("app").apply {
    latitude = 21.4225
    longitude = 39.8262
}

/**
 * A composable that calculates Qibla direction using API with fallback to calculation.
 */
@Composable
fun CurrentQibla(location: Location?, onQiblaResult: (Float) -> Unit) {
    var processedLocationKey by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(location) {
        if (location != null) {
            // Create a unique key for this location (rounded to avoid minor GPS fluctuations)
            val locationKey = "${String.format("%.4f", location.latitude)},${String.format("%.4f", location.longitude)}"

            // Only process if we haven't already processed this location
            if (locationKey != processedLocationKey) {
                processedLocationKey = locationKey
                Log.d(TAG, "Starting Qibla direction fetch for location: ${location.latitude}, ${location.longitude}")

                // Try to fetch from API first
                val apiResponse = QiblaApiService.fetchQiblaDirection(
                    location.latitude,
                    location.longitude
                )

                if (apiResponse != null && apiResponse.success) {
                    Log.d(TAG, "✅ API SUCCESS - Qibla direction: ${apiResponse.direction}° (degrees)")
                    Log.d(TAG, "API Response - Lat: ${apiResponse.latitude}, Lon: ${apiResponse.longitude}")
                    // Convert degrees to radians
                    val qiblaRadians = Math.toRadians(apiResponse.direction).toFloat()
                    Log.d(TAG, "Converted to radians: $qiblaRadians")
                    Log.d(TAG, "Sending Qibla to compass: ${apiResponse.direction}° (${qiblaRadians} rad)")
                    onQiblaResult(qiblaRadians)
                } else {
                    // Fall back to calculation method
                    Log.e(TAG, "❌ API FAILED - Falling back to calculation method")
                    val qiblaRadians = calculateQiblaDirection(location)
                    val qiblaDegrees = Math.toDegrees(qiblaRadians?.toDouble() ?: 0.0)
                    Log.d(TAG, "✅ CALCULATION SUCCESS - Qibla direction: $qiblaDegrees° (degrees)")
                    Log.d(TAG, "Converted to radians: $qiblaRadians")
                    Log.d(TAG, "Sending Qibla to compass: $qiblaDegrees° ($qiblaRadians rad)")
                    onQiblaResult(qiblaRadians ?: 0f)
                }
            }
        }
    }
}

/**
 * Calculates the Qibla direction (angle in radians) relative to North using the great circle formula.
 * This is the fallback method when API fails.
 */
private fun calculateQiblaDirection(location: Location?): Float? {
    if (location == null) {
        return null
    }

    val makkahLat = Math.toRadians(MAKKAH_LOCATION.latitude)
    val makkahLon = Math.toRadians(MAKKAH_LOCATION.longitude)

    val lat = Math.toRadians(location.latitude)
    val lon = Math.toRadians(location.longitude)

    val y = sin(makkahLon - lon) * cos(makkahLat)
    val x = cos(lat) * sin(makkahLat) - sin(lat) * cos(makkahLat) * cos(makkahLon - lon)

    return normalizeAngle(atan2(y, x).toFloat())
}
