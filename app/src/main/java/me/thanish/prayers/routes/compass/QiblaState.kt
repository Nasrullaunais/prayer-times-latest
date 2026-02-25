package me.thanish.prayers.routes.compass

import android.content.Context
import android.location.Location
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import me.thanish.prayers.routes.compass.components.QiblaApiService

/**
 * Singleton to manage Qibla direction state across the entire app lifecycle.
 * Ensures location is fetched only once and Qibla direction is calculated once per app launch.
 */
object QiblaState {
    private var _location by mutableStateOf<Location?>(null)
    private var _qiblaDirection by mutableStateOf<Float?>(null)
    private var _isInitialized by mutableStateOf(false)

    val location: Location?
        get() = _location

    val qiblaDirection: Float
        get() = _qiblaDirection ?: 0f

    val isInitialized: Boolean
        get() = _isInitialized

    /**
     * Initialize location and Qibla direction. Called once per app launch.
     */
    fun initialize(context: Context, onComplete: () -> Unit = {}) {
        if (_isInitialized) {
            onComplete()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Fetch location once
                val fetchedLocation = fetchLocation(context)
                _location = fetchedLocation

                // Calculate Qibla direction once
                if (fetchedLocation != null) {
                    _qiblaDirection = calculateQiblaDirection(fetchedLocation)
                }

                _isInitialized = true
                onComplete()
            } catch (e: Exception) {
                android.util.Log.e("QiblaState", "Failed to initialize", e)
                _isInitialized = true
                onComplete()
            }
        }
    }

    /**
     * Reset state (useful for testing or if user wants to refresh location).
     */
    fun reset() {
        _location = null
        _qiblaDirection = null
        _isInitialized = false
    }

    /**
     * Fetch location using FusedLocationProviderClient.
     */
    private suspend fun fetchLocation(context: Context): Location? {
        return try {
            val client = com.google.android.gms.location.LocationServices.getFusedLocationProviderClient(context)

            // Try to get last location first (fastest)
            val lastLocation = try {
                @Suppress("MissingPermission")
                client.lastLocation.await()
            } catch (e: Exception) {
                null
            }

            if (lastLocation != null) {
                android.util.Log.d(
                    "QiblaState",
                    "Using last known location: ${lastLocation.latitude}, ${lastLocation.longitude}"
                )
                return lastLocation
            }

            // If no last location, try current location
            val cancellationToken = com.google.android.gms.tasks.CancellationTokenSource()
            val currentLocation = try {
                @Suppress("MissingPermission")
                client.getCurrentLocation(
                    com.google.android.gms.location.Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                    cancellationToken.token
                ).await()
            } catch (e: Exception) {
                null
            }

            if (currentLocation != null) {
                android.util.Log.d(
                    "QiblaState",
                    "Current location obtained: ${currentLocation.latitude}, ${currentLocation.longitude}"
                )
                return currentLocation
            }

            // Default to Colombo if all else fails
            android.util.Log.w("QiblaState", "Using default location (Colombo)")
            Location("app").apply {
                latitude = 6.9270
                longitude = 79.8612
            }
        } catch (e: Exception) {
            android.util.Log.e("QiblaState", "Error fetching location", e)
            // Default to Colombo
            Location("app").apply {
                latitude = 6.9270
                longitude = 79.8612
            }
        }
    }

    /**
     * Calculate Qibla direction using API with fallback.
     */
    private suspend fun calculateQiblaDirection(location: Location): Float {
        android.util.Log.d("QiblaState", "Calculating Qibla direction for: ${location.latitude}, ${location.longitude}")

        // Try API first
        val apiResponse = QiblaApiService.fetchQiblaDirection(location.latitude, location.longitude)

        if (apiResponse != null && apiResponse.success) {
            android.util.Log.d("QiblaState", "✅ API SUCCESS - Qibla direction: ${apiResponse.direction}° (degrees)")
            val qiblaRadians = Math.toRadians(apiResponse.direction).toFloat()
            android.util.Log.d("QiblaState", "Converted to radians: $qiblaRadians")
            return qiblaRadians
        }

        // Fall back to calculation
        android.util.Log.e("QiblaState", "❌ API FAILED - Using calculation method")
        return calculateQiblaDirectionMath(location)
    }

    /**
     * Calculate Qibla direction using mathematical formula (fallback).
     */
    private fun calculateQiblaDirectionMath(location: Location): Float {
        val MAKKAH_LAT = Math.toRadians(21.4225)
        val MAKKAH_LON = Math.toRadians(39.8262)

        val lat = Math.toRadians(location.latitude)
        val lon = Math.toRadians(location.longitude)

        val y = kotlin.math.sin(MAKKAH_LON - lon) * kotlin.math.cos(MAKKAH_LAT)
        val x = kotlin.math.cos(lat) * kotlin.math.sin(MAKKAH_LAT) -
                kotlin.math.sin(lat) * kotlin.math.cos(MAKKAH_LAT) * kotlin.math.cos(MAKKAH_LON - lon)

        val qiblaRadians = kotlin.math.atan2(y, x).toFloat()
        val normalizedQibla = ((qiblaRadians + 2 * kotlin.math.PI) % (2 * kotlin.math.PI)).toFloat()

        val qiblaDegrees = Math.toDegrees(normalizedQibla.toDouble())
        android.util.Log.d("QiblaState", "✅ CALCULATION SUCCESS - Qibla direction: $qiblaDegrees° (degrees)")

        return normalizedQibla
    }
}
