package com.geo.app.data

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.os.Looper
import androidx.core.content.ContextCompat
import com.geo.app.domain.LocationData
import com.geo.app.domain.LocationRepository
import com.geo.app.domain.PermissionStatus
import com.google.android.gms.location.*
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Implementação Android usando FusedLocationProviderClient (Google Play Services).
 * Fica em androidMain — invisível para iOS.
 */
class AndroidLocationRepository(
    private val context: Context,
    private val permissionRequester: suspend () -> Boolean
) : LocationRepository {

    private val fusedClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)

    // ── Permissão ─────────────────────────────────────────────────────────────

    override fun checkPermission(): PermissionStatus {
        val fine = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.ACCESS_FINE_LOCATION
        )
        return if (fine == PackageManager.PERMISSION_GRANTED) {
            PermissionStatus.GRANTED
        } else {
            PermissionStatus.NOT_DETERMINED
        }
    }

    override suspend fun requestPermission(): PermissionStatus {
        val granted = permissionRequester()
        return if (granted) PermissionStatus.GRANTED else PermissionStatus.DENIED
    }

    // ── Localização única ─────────────────────────────────────────────────────

    @SuppressLint("MissingPermission")
    override suspend fun getCurrentLocation(): LocationData? =
        suspendCancellableCoroutine { cont ->
            fusedClient.getCurrentLocation(
                Priority.PRIORITY_HIGH_ACCURACY,
                null
            ).addOnSuccessListener { location: Location? ->
                cont.resume(location?.toLocationData())
            }.addOnFailureListener {
                cont.resume(null)
            }
        }

    // ── Rastreamento contínuo ─────────────────────────────────────────────────

    @SuppressLint("MissingPermission")
    override fun locationUpdates(): Flow<LocationData> = callbackFlow {
        val request = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY,
            3_000L  // intervalo de 3 segundos
        ).setMinUpdateIntervalMillis(1_000L).build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { trySend(it.toLocationData()) }
            }
        }

        fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())

        awaitClose {
            fusedClient.removeLocationUpdates(callback)
        }
    }

    // ── Extensão de conversão ─────────────────────────────────────────────────

    private fun Location.toLocationData() = LocationData(
        latitude = latitude,
        longitude = longitude
    )
}
