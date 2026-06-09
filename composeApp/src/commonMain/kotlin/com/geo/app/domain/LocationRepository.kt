package com.geo.app.domain

import kotlinx.coroutines.flow.Flow

/**
 * Modelo de domínio representando uma coordenada geográfica.
 */
data class LocationData(
    val latitude: Double,
    val longitude: Double
)

/**
 * Estado da permissão de localização.
 */
enum class PermissionStatus {
    GRANTED,
    DENIED,
    NOT_DETERMINED
}

/**
 * Contrato (interface) do repositório de localização.
 * Vive no commonMain — sem dependências nativas.
 */
interface LocationRepository {
    /** Retorna o estado atual da permissão. */
    fun checkPermission(): PermissionStatus

    /** Solicita permissão ao usuário (efeito colateral na plataforma). */
    suspend fun requestPermission(): PermissionStatus

    /** Emite atualizações contínuas de localização enquanto coletado. */
    fun locationUpdates(): Flow<LocationData>

    /** Obtém uma única leitura de localização. */
    suspend fun getCurrentLocation(): LocationData?
}
