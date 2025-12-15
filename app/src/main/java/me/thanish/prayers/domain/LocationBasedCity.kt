package me.thanish.prayers.domain

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * LocationBasedCity provides functionality to determine the nearest city based on GPS location.
 */
object LocationBasedCity {

    /**
     * City coordinates for each available city
     */
    private data class CityCoordinates(
        val city: PrayerTimeCity,
        val latitude: Double,
        val longitude: Double
    )

    private val cityCoordinates = listOf(
        CityCoordinates(PrayerTimeCity.colombo, 6.9271, 79.8612),
        CityCoordinates(PrayerTimeCity.kandy, 7.2906, 80.6337),
        CityCoordinates(PrayerTimeCity.galle, 6.0535, 80.2210),
        CityCoordinates(PrayerTimeCity.batticaloa, 7.7310, 81.6747),
        CityCoordinates(PrayerTimeCity.kurunegala, 7.4867, 80.3647),
        CityCoordinates(PrayerTimeCity.rathnapura_kegalle, 6.7056, 80.3847)
    )

    /**
     * Maximum distance in km to consider a location as being in a specific city.
     * If user is farther than this from all cities, default to Colombo.
     */
    private const val MAX_DISTANCE_KM = 100.0

    /**
     * Get the user's current location and determine the nearest city.
     * Defaults to Colombo if location cannot be determined or is too far from any city.
     */
    @SuppressLint("MissingPermission")
    suspend fun detectNearestCity(context: Context): PrayerTimeCity {
        return try {
            val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)
            val location = getCurrentLocation(fusedLocationClient)

            if (location != null) {
                findNearestCity(location.latitude, location.longitude)
            } else {
                PrayerTimeCity.colombo
            }
        } catch (e: Exception) {
            // If anything goes wrong, default to Colombo
            PrayerTimeCity.colombo
        }
    }

    /**
     * Get current location using FusedLocationProviderClient with timeout
     */
    @SuppressLint("MissingPermission")
    private suspend fun getCurrentLocation(client: FusedLocationProviderClient): Location? {
        return try {
            val cancellationTokenSource = CancellationTokenSource()

            // Use withTimeout to prevent hanging indefinitely
            withTimeout(10000L) { // 10 second timeout
                client.getCurrentLocation(
                    Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                    cancellationTokenSource.token
                ).await()
            }
        } catch (_: Exception) {
            // Timeout, no location, or other error - return null
            null
        }
    }

    /**
     * Find the nearest city based on coordinates.
     * Always returns the closest city, regardless of distance.
     */
    private fun findNearestCity(latitude: Double, longitude: Double): PrayerTimeCity {
        var nearestCity = PrayerTimeCity.colombo
        var minDistance = Double.MAX_VALUE

        for (cityCoord in cityCoordinates) {
            val distance = calculateDistance(
                latitude, longitude,
                cityCoord.latitude, cityCoord.longitude
            )

            if (distance < minDistance) {
                minDistance = distance
                nearestCity = cityCoord.city
            }
        }

        // Always return the nearest city
        return nearestCity
    }

    /**
     * Calculate distance between two coordinates in kilometers using Haversine formula
     */
    private fun calculateDistance(
        lat1: Double, lon1: Double,
        lat2: Double, lon2: Double
    ): Double {
        val earthRadiusKm = 6371.0

        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)

        val a = kotlin.math.sin(dLat / 2).pow(2) +
                kotlin.math.cos(Math.toRadians(lat1)) *
                kotlin.math.cos(Math.toRadians(lat2)) *
                kotlin.math.sin(dLon / 2).pow(2)

        val c = 2 * kotlin.math.atan2(sqrt(a), sqrt(1 - a))

        return earthRadiusKm * c
    }
}

