package com.geo.app.presentation

import com.geo.app.domain.LocationData
import com.geo.app.domain.LocationRepository
import com.geo.app.domain.PermissionStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Estado da tela de localização.
 */
data class LocationUiState(
    val permissionStatus: PermissionStatus = PermissionStatus.NOT_DETERMINED,
    val location: LocationData? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isTracking: Boolean = false
)

/**
 * ViewModel compartilhado no commonMain.
 * Usa CoroutineScope manual (sem dependência de androidx.lifecycle).
 */
class LocationViewModel(
    private val repository: LocationRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val _uiState = MutableStateFlow(LocationUiState())
    val uiState: StateFlow<LocationUiState> = _uiState.asStateFlow()

    init {
        checkInitialPermission()
    }

    private fun checkInitialPermission() {
        val status = repository.checkPermission()
        _uiState.value = _uiState.value.copy(permissionStatus = status)
    }

    /** Chamado quando o usuário toca em "Conceder Permissão". */
    fun requestPermission() {
        scope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            val result = repository.requestPermission()
            _uiState.value = _uiState.value.copy(
                permissionStatus = result,
                isLoading = false
            )
        }
    }

    /** Busca uma única leitura de localização (via botão). */
    fun fetchLocation() {
        scope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            try {
                val location = repository.getCurrentLocation()
                _uiState.value = _uiState.value.copy(
                    location = location,
                    isLoading = false,
                    errorMessage = if (location == null) "Não foi possível obter a localização." else null
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = "Erro: ${e.message}"
                )
            }
        }
    }

    /** Inicia rastreamento contínuo de localização. */
    fun startTracking() {
        if (_uiState.value.isTracking) return
        _uiState.value = _uiState.value.copy(isTracking = true, errorMessage = null)
        scope.launch {
            try {
                repository.locationUpdates().collect { location ->
                    _uiState.value = _uiState.value.copy(location = location)
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isTracking = false,
                    errorMessage = "Erro no rastreamento: ${e.message}"
                )
            }
        }
    }

    /** Para o rastreamento contínuo cancelando o scope e recriando. */
    fun stopTracking() {
        scope.cancel()
        _uiState.value = _uiState.value.copy(isTracking = false)
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }

    fun onCleared() {
        scope.cancel()
    }
}
