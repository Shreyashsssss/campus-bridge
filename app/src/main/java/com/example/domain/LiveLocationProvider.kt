package com.example.domain

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

sealed interface LiveLocationResult {
    data class Success(
        val latitude: Double,
        val longitude: Double,
        val accuracyMeters: Float,
        val timestampMs: Long
    ) : LiveLocationResult

    data class Failure(val reason: String) : LiveLocationResult
}

class LiveLocationProvider(private val context: Context) {
    private val fusedClient by lazy {
        LocationServices.getFusedLocationProviderClient(context)
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentLocation(): LiveLocationResult {
        val freshLocation = getFreshHighAccuracyFix()
        if (freshLocation != null) {
            return LiveLocationResult.Success(
                latitude = freshLocation.latitude,
                longitude = freshLocation.longitude,
                accuracyMeters = freshLocation.accuracy,
                timestampMs = freshLocation.time.takeIf { it > 0L } ?: System.currentTimeMillis()
            )
        }

        val lastKnown = getLastKnownFix()
        if (lastKnown != null) {
            return LiveLocationResult.Success(
                latitude = lastKnown.latitude,
                longitude = lastKnown.longitude,
                accuracyMeters = lastKnown.accuracy,
                timestampMs = lastKnown.time.takeIf { it > 0L } ?: System.currentTimeMillis()
            )
        }

        return LiveLocationResult.Failure(
            "Unable to acquire a live GPS fix. Ensure Location Services are enabled and retry."
        )
    }

    @SuppressLint("MissingPermission")
    private suspend fun getFreshHighAccuracyFix(): Location? =
        suspendCancellableCoroutine { cont ->
            val cts = CancellationTokenSource()
            cont.invokeOnCancellation { cts.cancel() }
            try {
                fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
                    .addOnSuccessListener { loc ->
                        if (cont.isActive) cont.resume(loc)
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume(null)
                    }
            } catch (_: SecurityException) {
                if (cont.isActive) cont.resume(null)
            } catch (_: Exception) {
                if (cont.isActive) cont.resume(null)
            }
        }

    @SuppressLint("MissingPermission")
    private suspend fun getLastKnownFix(): Location? =
        suspendCancellableCoroutine { cont ->
            try {
                fusedClient.lastLocation
                    .addOnSuccessListener { loc ->
                        if (cont.isActive) cont.resume(loc)
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume(null)
                    }
            } catch (_: SecurityException) {
                if (cont.isActive) cont.resume(null)
            } catch (_: Exception) {
                if (cont.isActive) cont.resume(null)
            }
        }
}
