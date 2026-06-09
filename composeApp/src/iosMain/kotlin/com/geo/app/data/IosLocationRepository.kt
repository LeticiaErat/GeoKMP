package com.geo.app.data

import com.geo.app.domain.LocationData
import com.geo.app.domain.LocationRepository
import com.geo.app.domain.PermissionStatus
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.CoreLocation.*
import platform.darwin.NSObject
import kotlin.coroutines.resume

/**
 * Implementação iOS usando CLLocationManager nativo.
 * Fica em iosMain — invisível para Android.
 */
@OptIn(ExperimentalForeignApi::class)
class IosLocationRepository : LocationRepository, CLLocationManagerDelegateProtocol, NSObject() {

    private val manager = CLLocationManager()
    private var permissionContinuation: ((PermissionStatus) -> Unit)? = null
    private var locationContinuation: ((LocationData?) -> Unit)? = null

    init {
        manager.delegate = this
        manager.desiredAccuracy = kCLLocationAccuracyBest
    }

    // ── Permissão ─────────────────────────────────────────────────────────────

    override fun checkPermission(): PermissionStatus {
        return when (CLLocationManager.authorizationStatus()) {
            kCLAuthorizationStatusAuthorizedAlways,
            kCLAuthorizationStatusAuthorizedWhenInUse -> PermissionStatus.GRANTED
            kCLAuthorizationStatusDenied,
            kCLAuthorizationStatusRestricted -> PermissionStatus.DENIED
            else -> PermissionStatus.NOT_DETERMINED
        }
    }

    override suspend fun requestPermission(): PermissionStatus =
        suspendCancellableCoroutine { cont ->
            permissionContinuation = { status -> cont.resume(status) }
            manager.requestWhenInUseAuthorization()
        }

    // Delegate: chamado quando o usuário responde ao diálogo de permissão
    override fun locationManagerDidChangeAuthorization(manager: CLLocationManager) {
        val status = checkPermission()
        permissionContinuation?.invoke(status)
        permissionContinuation = null
    }

    // ── Localização única ─────────────────────────────────────────────────────

    override suspend fun getCurrentLocation(): LocationData? =
        suspendCancellableCoroutine { cont ->
            locationContinuation = { data -> cont.resume(data) }
            manager.requestLocation()
        }

    // ── Rastreamento contínuo ─────────────────────────────────────────────────

    override fun locationUpdates(): Flow<LocationData> = callbackFlow {
        val delegate = object : NSObject(), CLLocationManagerDelegateProtocol {
            override fun locationManager(
                manager: CLLocationManager,
                didUpdateLocations: List<*>
            ) {
                val last = didUpdateLocations.lastOrNull() as? CLLocation ?: return
                last.coordinate.useContents {
                    trySend(LocationData(latitude, longitude))
                }
            }
            override fun locationManager(manager: CLLocationManager, didFailWithError: NSError) {
                close(Exception(didFailWithError.localizedDescription))
            }
        }
        manager.delegate = delegate
        manager.startUpdatingLocation()
        awaitClose {
            manager.stopUpdatingLocation()
            manager.delegate = this@IosLocationRepository
        }
    }

    // Delegate para requestLocation()
    override fun locationManager(
        manager: CLLocationManager,
        didUpdateLocations: List<*>
    ) {
        val last = didUpdateLocations.lastOrNull() as? CLLocation ?: return
        val data = last.coordinate.useContents { LocationData(latitude, longitude) }
        locationContinuation?.invoke(data)
        locationContinuation = null
    }

    override fun locationManager(manager: CLLocationManager, didFailWithError: NSError) {
        locationContinuation?.invoke(null)
        locationContinuation = null
    }
}
