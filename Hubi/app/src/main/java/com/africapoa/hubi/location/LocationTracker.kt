package com.africapoa.hubi.location

import android.annotation.SuppressLint
import android.content.Context
import android.os.Looper
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.maplibre.android.geometry.LatLng
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Lightweight tracker that exposes the latest location as a [StateFlow].
 * Call [start] when the relevant permission has been granted and [stop] when
 * location updates are no longer needed.
 */
class LocationTracker(context: Context) {

    private val appContext = context.applicationContext
    private val fusedClient = LocationServices.getFusedLocationProviderClient(appContext)
    private val isStarted = AtomicBoolean(false)
    private var singleUpdateToken: CancellationTokenSource? = null

    private val _location = MutableStateFlow<LatLng?>(null)
    val location: StateFlow<LatLng?> = _location.asStateFlow()

    private val locationRequest = LocationRequest.Builder(
        Priority.PRIORITY_BALANCED_POWER_ACCURACY,
        UPDATE_INTERVAL_MS
    )
        .setMinUpdateDistanceMeters(MIN_DISTANCE_METERS)
        .build()

    private val callback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            val lastLocation = result.lastLocation ?: return
            val latLng = LatLng(lastLocation.latitude, lastLocation.longitude)
            Log.d(TAG, "Location update: $latLng")
            _location.value = latLng
        }
    }

    @SuppressLint("MissingPermission")
    fun start() {
        if (!isStarted.compareAndSet(false, true)) return
        Log.d(TAG, "Starting location tracking...")
        fusedClient.requestLocationUpdates(
            locationRequest,
            callback,
            Looper.getMainLooper()
        )
        fusedClient.lastLocation.addOnSuccessListener { location ->
            if (location != null) {
                val latLng = LatLng(location.latitude, location.longitude)
                Log.d(TAG, "Got last known location: $latLng")
                _location.value = latLng
            } else {
                Log.d(TAG, "No last known location available")
            }
        }
        requestCurrentLocation()
    }

    fun stop() {
        if (!isStarted.compareAndSet(true, false)) return
        fusedClient.removeLocationUpdates(callback)
        singleUpdateToken?.cancel()
        singleUpdateToken = null
    }

    @SuppressLint("MissingPermission")
    private fun requestCurrentLocation() {
        singleUpdateToken?.cancel()
        val tokenSource = CancellationTokenSource().also { singleUpdateToken = it }
        Log.d(TAG, "Requesting current location with high accuracy...")
        fusedClient.getCurrentLocation(
            Priority.PRIORITY_HIGH_ACCURACY,
            tokenSource.token
        ).addOnSuccessListener { location ->
            if (location != null) {
                val latLng = LatLng(location.latitude, location.longitude)
                Log.d(TAG, "Got current location: $latLng")
                _location.value = latLng
            } else {
                Log.w(TAG, "Current location request returned null")
            }
        }.addOnFailureListener { e ->
            Log.e(TAG, "Failed to get current location", e)
        }
    }

    private companion object {
        private const val TAG = "LocationTracker"
        private const val UPDATE_INTERVAL_MS = 5_000L
        private const val MIN_DISTANCE_METERS = 25f
    }
}
