package com.africapoa.hubi.data.routing

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.maplibre.android.geometry.LatLng
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point
import java.io.BufferedReader
import java.net.HttpURLConnection
import java.net.URL
import kotlin.collections.buildList
import kotlin.math.pow

private const val TAG = "OpenRouteService"
private const val DEFAULT_PROFILE = "driving-car"
private const val BASE_URL = "https://api.openrouteservice.org"

/**
 * Minimal wrapper around the OpenRouteService Directions API.
 *
 * Documentation: https://openrouteservice.org/dev/#/api-docs/v2/directions/{profile}/post
 */
class OpenRouteService(
    private val profile: String = DEFAULT_PROFILE
) {

    suspend fun fetchRoute(
        apiKey: String,
        origin: LatLng,
        destination: LatLng
    ): LineString? = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) return@withContext null
        val requestUrl = "$BASE_URL/v2/directions/$profile/geojson"
        Log.d(
            TAG,
            "Fetching route profile=$profile origin=${origin.longitude},${origin.latitude} destination=${destination.longitude},${destination.latitude}"
        )
        runCatching { performRequest(requestUrl, apiKey, origin, destination) }
            .onFailure { Log.e(TAG, "Route request failed", it) }
            .getOrNull()
    }

    private fun performRequest(
        urlString: String,
        apiKey: String,
        origin: LatLng,
        destination: LatLng
    ): LineString? {
        val url = URL(urlString)
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/geo+json, application/json")
            setRequestProperty("Authorization", apiKey)
            connectTimeout = 10_000
            readTimeout = 10_000
        }
        val payload = buildBody(origin, destination).toString()
        val startMs = System.currentTimeMillis()
        return connection.use { conn ->
            conn.outputStream.use { stream ->
                stream.write(payload.toByteArray())
            }
            val status = conn.responseCode
            val responseStream = if (status in 200..299) conn.inputStream else conn.errorStream
            val body = responseStream.bufferedReader().use(BufferedReader::readText)
            val durationMs = System.currentTimeMillis() - startMs
            Log.d(TAG, "Route response status=$status in ${durationMs}ms")
            if (status !in 200..299) {
                Log.e(TAG, "Non-success response ($status): $body")
                return null
            }
            parseRoute(body).also {
                val points = it?.coordinates()?.size ?: 0
                Log.d(TAG, "Parsed route with $points points.")
            }
        }
    }

    private fun buildBody(origin: LatLng, destination: LatLng): JSONObject {
        val coordinates = JSONArray().apply {
            put(JSONArray().apply {
                put(origin.longitude)
                put(origin.latitude)
            })
            put(JSONArray().apply {
                put(destination.longitude)
                put(destination.latitude)
            })
        }
        return JSONObject().apply {
            put("coordinates", coordinates)
            put("instructions", false)
        }
    }

    private fun parseRoute(body: String): LineString? {
        val root = JSONObject(body)
        root.optJSONArray("features")?.let { features ->
            if (features.length() == 0) return null
            val geometry = features.getJSONObject(0).optJSONObject("geometry") ?: return null
            val coordinates = geometry.optJSONArray("coordinates") ?: return null
            return coordinatesToLineString(coordinates)
        }
        root.optJSONArray("routes")?.let { routes ->
            if (routes.length() == 0) return null
            val geometryNode = routes.getJSONObject(0).opt("geometry") ?: return null
            when (geometryNode) {
                is JSONObject -> {
                    val coordinates = geometryNode.optJSONArray("coordinates") ?: return null
                    return coordinatesToLineString(coordinates)
                }
                is String -> {
                    return decodePolyline(geometryNode)
                }
            }
        }
        return null
    }

    private fun coordinatesToLineString(coordinates: JSONArray): LineString? {
        val points = buildList {
            for (i in 0 until coordinates.length()) {
                val pair = coordinates.optJSONArray(i) ?: continue
                if (pair.length() < 2) continue
                val lng = pair.optDouble(0)
                val lat = pair.optDouble(1)
                add(Point.fromLngLat(lng, lat))
            }
        }
        return if (points.isNotEmpty()) LineString.fromLngLats(points) else null
    }

    private fun decodePolyline(encoded: String, precision: Int = 5): LineString? {
        val coordinates = mutableListOf<Point>()
        var index = 0
        var lat = 0
        var lng = 0
        val factor = 10.0.pow(precision)

        while (index < encoded.length) {
            var result = 0
            var shift = 0
            var b: Int
            do {
                if (index >= encoded.length) break
                b = encoded[index++].code - 63
                result = result or ((b and 0x1f) shl shift)
                shift += 5
            } while (b >= 0x20)
            val deltaLat = if ((result and 1) != 0) (result shr 1).inv() else result shr 1
            lat += deltaLat

            result = 0
            shift = 0
            do {
                if (index >= encoded.length) break
                b = encoded[index++].code - 63
                result = result or ((b and 0x1f) shl shift)
                shift += 5
            } while (b >= 0x20)
            val deltaLng = if ((result and 1) != 0) (result shr 1).inv() else result shr 1
            lng += deltaLng

            coordinates += Point.fromLngLat(lng / factor, lat / factor)
        }

        return if (coordinates.isNotEmpty()) LineString.fromLngLats(coordinates) else null
    }

    private inline fun <T> HttpURLConnection.use(block: (HttpURLConnection) -> T): T {
        return try {
            block(this)
        } finally {
            disconnect()
        }
    }
}
