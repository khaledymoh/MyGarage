package com.almudier.mygarage.welcome.presentation.welcome

import androidx.compose.runtime.Composable
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.almudier.mygarage.core.presentation.shared.FirstCarIntro

@Composable
fun WelcomeScreen(viewModel: WelcomeViewModel = hiltViewModel()) {
    FirstCarIntro(onAddCar = { viewModel.onEvent(WelcomeContract.Intent.AddFirstVehicle) })
}
