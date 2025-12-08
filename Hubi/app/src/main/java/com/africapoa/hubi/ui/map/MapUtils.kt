package com.africapoa.hubi.ui.map

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Log
import androidx.core.content.ContextCompat
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point
import org.maplibre.android.geometry.LatLng
import com.africapoa.hubi.ui.screens.ServiceProvider

/**
 * Utility functions for the map feature.
 * Contains routing, distance calculations, and permission helpers.
 */

val REQUIRED_LOCATION_PERMISSIONS = arrayOf(
    Manifest.permission.ACCESS_FINE_LOCATION,
    Manifest.permission.ACCESS_COARSE_LOCATION
)

/**
 * Check if location permission is granted.
 */
fun checkLocationPermission(context: Context): Boolean {
    val fineResult = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_FINE_LOCATION
    )
    val coarseResult = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_COARSE_LOCATION
    )
    val fineGranted = fineResult == PackageManager.PERMISSION_GRANTED
    val coarseGranted = coarseResult == PackageManager.PERMISSION_GRANTED

    Log.d("MapUtils", "checkLocationPermission: FINE=$fineResult (granted=$fineGranted), COARSE=$coarseResult (granted=$coarseGranted)")
    return fineGranted || coarseGranted
}

/**
 * Launch phone dialer with the given number.
 * Note: This is a general utility, also used by other screens.
 */
fun launchDialer(context: Context, phoneNumber: String) {
    val sanitized = phoneNumber.trim()
    if (sanitized.isEmpty()) return
    val uri = Uri.parse("tel:${Uri.encode(sanitized)}")
    val intent = Intent(Intent.ACTION_DIAL, uri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}

/**
 * Build a straight line from user location to provider location.
 */
fun buildStraightLine(
    userLocation: LatLng,
    provider: ServiceProvider
): LineString? {
    val lat = provider.latitude ?: return null
    val lng = provider.longitude ?: return null
    val points = listOf(
        Point.fromLngLat(userLocation.longitude, userLocation.latitude),
        Point.fromLngLat(lng, lat)
    )
    return LineString.fromLngLats(points)
}

/**
 * Calculate total distance in meters from a LineString using Haversine formula.
 */
fun calculateRouteDistance(lineString: LineString): Double {
    val coordinates = lineString.coordinates()
    if (coordinates.size < 2) return 0.0

    var totalDistance = 0.0
    for (i in 0 until coordinates.size - 1) {
        val start = coordinates[i]
        val end = coordinates[i + 1]
        totalDistance += haversineDistance(
            start.latitude(), start.longitude(),
            end.latitude(), end.longitude()
        )
    }
    return totalDistance
}

/**
 * Haversine formula to calculate distance between two points in meters.
 */
fun haversineDistance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val R = 6371000.0 // Earth radius in meters
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = kotlin.math.sin(dLat / 2) * kotlin.math.sin(dLat / 2) +
            kotlin.math.cos(Math.toRadians(lat1)) * kotlin.math.cos(Math.toRadians(lat2)) *
            kotlin.math.sin(dLon / 2) * kotlin.math.sin(dLon / 2)
    val c = 2 * kotlin.math.atan2(kotlin.math.sqrt(a), kotlin.math.sqrt(1 - a))
    return R * c
}

/**
 * Estimate travel time in minutes based on distance (assumes average speed of 30 km/h in city).
 */
fun estimateTravelTime(distanceMeters: Double): Int {
    val avgSpeedKmh = 30.0 // Average city driving speed
    val distanceKm = distanceMeters / 1000.0
    val hours = distanceKm / avgSpeedKmh
    return (hours * 60).toInt().coerceAtLeast(1)
}
