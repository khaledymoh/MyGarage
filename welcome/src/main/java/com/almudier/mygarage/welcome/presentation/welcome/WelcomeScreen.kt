package com.almudier.mygarage.welcome.presentation.welcome

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.almudier.mygarage.core.presentation.components.buttons.GarageButton
import com.almudier.mygarage.core.presentation.components.layout.GarageHeroLayout
import com.almudier.mygarage.welcome.R as ResR

@Composable
fun WelcomeScreen(viewModel: WelcomeViewModel = hiltViewModel()) {
    GarageHeroLayout(
        title = stringResource(ResR.string.welcome_title),
        text = stringResource(ResR.string.welcome_subtitle),
        footer = stringResource(ResR.string.welcome_footer),
    ) {
        GarageButton(
            text = stringResource(ResR.string.welcome_add_first_car).trim().removePrefix("＋").trim(),
            onClick = { viewModel.onEvent(WelcomeContract.Intent.AddFirstVehicle) },
            leadingIcon = Icons.Rounded.Add,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
