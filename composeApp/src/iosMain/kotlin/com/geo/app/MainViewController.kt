package com.geo.app

import androidx.compose.ui.window.ComposeUIViewController
import com.geo.app.data.IosLocationRepository
import com.geo.app.presentation.LocationViewModel
import com.geo.app.ui.App

/**
 * Função chamada pelo Swift no iosApp/ContentView.swift.
 * Cria as dependências e entrega o ComposeUIViewController.
 */
fun MainViewController() = ComposeUIViewController {
    val repository = IosLocationRepository()
    val viewModel = LocationViewModel(repository)
    App(viewModel = viewModel)
}
