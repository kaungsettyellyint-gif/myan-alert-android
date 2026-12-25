package com.myanalert.android.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.tasks.await

data class DeviceCoordinate(
    val lat: Double,
    val lng: Double,
    val accuracyMeters: Float = 0f,
)

class DeviceLocationProvider(private val context: Context) {

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocation(): Result<DeviceCoordinate> = runCatching {
        if (!hasLocationPermission()) {
            error("Location permission not granted.")
        }
        val client = LocationServices.getFusedLocationProviderClient(context)
        val cts = CancellationTokenSource()
        val loc = runCatching {
            client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token).await()
        }.getOrNull() ?: client.lastLocation.await()
            ?: error("Unable to acquire GPS fix. Move near an open window and retry.")
        DeviceCoordinate(
            lat = loc.latitude,
            lng = loc.longitude,
            accuracyMeters = loc.accuracy,
        )
    }
}
