package com.geo.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import com.geo.app.data.AndroidLocationRepository
import com.geo.app.presentation.LocationViewModel
import com.geo.app.ui.App
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

class MainActivity : ComponentActivity() {

    // Launcher do sistema para pedir permissão
    private var permissionContinuation: ((Boolean) -> Unit)? = null

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionContinuation?.invoke(granted)
        permissionContinuation = null
    }

    // Função suspensa que conecta o launcher ao ViewModel
    private suspend fun askPermission(): Boolean =
        suspendCancellableCoroutine { cont ->
            permissionContinuation = { granted -> cont.resume(granted) }
            permissionLauncher.launch(android.Manifest.permission.ACCESS_FINE_LOCATION)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Montagem das dependências (injeção manual / poor-man's DI)
        val repository = AndroidLocationRepository(
            context = applicationContext,
            permissionRequester = ::askPermission
        )
        val viewModel = LocationViewModel(repository)

        setContent {
            App(viewModel = viewModel)
        }
    }
}
