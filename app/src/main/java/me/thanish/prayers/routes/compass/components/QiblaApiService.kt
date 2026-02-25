package me.thanish.prayers.routes.compass.components

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Response from the Qibla API.
 */
data class QiblaApiResponse(
    val latitude: Double,
    val longitude: Double,
    val direction: Double,
    val success: Boolean
)

/**
 * Service to fetch Qibla direction from the Aladhan API.
 */
object QiblaApiService {
    private const val TAG = "QiblaApiService"
    private const val BASE_URL = "https://api.aladhan.com/v1"
    private const val TIMEOUT_MS = 10000

    /**
     * Fetches the Qibla direction from the API based on coordinates.
     * Returns null if the API call fails.
     */
    suspend fun fetchQiblaDirection(latitude: Double, longitude: Double): QiblaApiResponse? {
        return withContext(Dispatchers.IO) {
            try {
                val urlString = "$BASE_URL/qibla/$latitude/$longitude"
                Log.d(TAG, "Fetching Qibla direction from: $urlString")

                val url = URL(urlString)
                val connection = url.openConnection() as HttpURLConnection

                connection.apply {
                    requestMethod = "GET"
                    connectTimeout = TIMEOUT_MS
                    readTimeout = TIMEOUT_MS
                    setRequestProperty("Accept", "application/json")
                }

                val responseCode = connection.responseCode
                Log.d(TAG, "Response code: $responseCode")

                if (responseCode == HttpURLConnection.HTTP_OK) {
                    val response = connection.inputStream.bufferedReader().use { it.readText() }
                    Log.d(TAG, "Response: $response")

                    val jsonObject = JSONObject(response)
                    val code = jsonObject.getInt("code")
                    val status = jsonObject.getString("status")

                    if (code == 200 && status == "OK") {
                        val data = jsonObject.getJSONObject("data")
                        val lat = data.getDouble("latitude")
                        val lon = data.getDouble("longitude")
                        val direction = data.getDouble("direction")

                        Log.d(TAG, "Successfully fetched Qibla direction: $direction degrees")
                        return@withContext QiblaApiResponse(lat, lon, direction, true)
                    } else {
                        Log.e(TAG, "API returned error status: $status (code: $code)")
                        return@withContext null
                    }
                } else {
                    Log.e(TAG, "HTTP error code: $responseCode")
                    return@withContext null
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error fetching Qibla direction", e)
                return@withContext null
            }
        }
    }
}
