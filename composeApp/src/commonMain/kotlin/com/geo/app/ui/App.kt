package com.geo.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.geo.app.domain.PermissionStatus
import com.geo.app.presentation.LocationViewModel

@Composable
fun App(viewModel: LocationViewModel) {
    val uiState by viewModel.uiState.collectAsState()

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Color(0xFF4FC3F7),
            background = Color(0xFF1A1A2E),
            surface = Color(0xFF16213E),
            onBackground = Color.White,
            onSurface = Color.White
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            when (uiState.permissionStatus) {
                PermissionStatus.NOT_DETERMINED,
                PermissionStatus.DENIED -> {
                    PermissionScreen(
                        isDenied = uiState.permissionStatus == PermissionStatus.DENIED,
                        isLoading = uiState.isLoading,
                        onRequestPermission = { viewModel.requestPermission() }
                    )
                }
                PermissionStatus.GRANTED -> {
                    LocationDashboard(
                        latitude = uiState.location?.latitude,
                        longitude = uiState.location?.longitude,
                        isLoading = uiState.isLoading,
                        isTracking = uiState.isTracking,
                        errorMessage = uiState.errorMessage,
                        onFetchOnce = { viewModel.fetchLocation() },
                        onStartTracking = { viewModel.startTracking() },
                        onStopTracking = { viewModel.stopTracking() },
                        onClearError = { viewModel.clearError() }
                    )
                }
            }
        }
    }
}

// ─── Tela de Permissão ───────────────────────────────────────────────────────

@Composable
private fun PermissionScreen(
    isDenied: Boolean,
    isLoading: Boolean,
    onRequestPermission: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "📍",
            fontSize = 72.sp,
            modifier = Modifier.padding(bottom = 24.dp)
        )

        Text(
            text = "Permissão de Localização",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(16.dp))

        Text(
            text = if (isDenied)
                "O acesso à localização foi negado. Por favor, conceda a permissão para continuar usando o app."
            else
                "Este app precisa acessar sua localização para exibir as coordenadas em tempo real.",
            fontSize = 16.sp,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f)
        )

        Spacer(Modifier.height(40.dp))

        Button(
            onClick = onRequestPermission,
            enabled = !isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary
            )
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )
            } else {
                Text(
                    text = if (isDenied) "Tentar Novamente" else "Conceder Permissão",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

// ─── Dashboard de Coordenadas ─────────────────────────────────────────────────

@Composable
private fun LocationDashboard(
    latitude: Double?,
    longitude: Double?,
    isLoading: Boolean,
    isTracking: Boolean,
    errorMessage: String?,
    onFetchOnce: () -> Unit,
    onStartTracking: () -> Unit,
    onStopTracking: () -> Unit,
    onClearError: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "🌍 GeoKMP",
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Text(
            text = "Dashboard de Localização",
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
            modifier = Modifier.padding(bottom = 40.dp)
        )

        // Card de Latitude
        CoordinateCard(
            label = "Latitude",
            value = latitude?.let { "%.6f°".format(it) } ?: "—",
            isTracking = isTracking
        )

        Spacer(Modifier.height(16.dp))

        // Card de Longitude
        CoordinateCard(
            label = "Longitude",
            value = longitude?.let { "%.6f°".format(it) } ?: "—",
            isTracking = isTracking
        )

        Spacer(Modifier.height(40.dp))

        // Erro
        errorMessage?.let { msg ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF8B0000).copy(alpha = 0.7f)
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = msg,
                        color = Color.White,
                        fontSize = 13.sp,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onClearError) {
                        Text("✕", color = Color.White)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }

        // Botão: busca única
        Button(
            onClick = onFetchOnce,
            enabled = !isLoading && !isTracking,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary
            )
        ) {
            if (isLoading && !isTracking) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )
            } else {
                Text("📌 Obter Localização Atual", fontWeight = FontWeight.SemiBold)
            }
        }

        Spacer(Modifier.height(12.dp))

        // Botão: rastreamento contínuo
        Button(
            onClick = if (isTracking) onStopTracking else onStartTracking,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isTracking) Color(0xFFE53935) else Color(0xFF43A047)
            )
        ) {
            Text(
                text = if (isTracking) "⏹ Parar Rastreamento" else "▶ Iniciar Rastreamento",
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun CoordinateCard(
    label: String,
    value: String,
    isTracking: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = label,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
                Text(
                    text = value,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (isTracking) {
                // Indicador de rastreamento ativo
                Box {
                    CircularProgressIndicator(
                        modifier = Modifier.size(28.dp),
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 3.dp
                    )
                }
            }
        }
    }
}
