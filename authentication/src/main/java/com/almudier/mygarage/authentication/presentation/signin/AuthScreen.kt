package com.almudier.mygarage.authentication.presentation.signin

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.almudier.mygarage.authentication.R as ResR
import com.almudier.mygarage.core.presentation.components.buttons.GarageButton
import com.almudier.mygarage.core.presentation.components.layout.GarageHeroLayout
import com.almudier.mygarage.core.presentation.preview.GarageThemeWrapper
import com.almudier.mygarage.core.presentation.preview.ThemePreviews

@Composable
fun AuthScreen(
    onAuthenticated: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val activity = LocalActivity.current

    LaunchedEffect(viewModel) {
        viewModel.uiEffect.collect { effect ->
            when (effect) {
                AuthContract.Effect.NavigateToMain -> onAuthenticated()
            }
        }
    }

    AuthScreenContent(
        isLoading = state.isLoading,
        onContinueWithGoogle = {
            activity?.let { viewModel.onEvent(AuthContract.Intent.ContinueWithGoogleClicked(it)) }
        },
    )
}

@Composable
fun AuthScreenContent(
    isLoading: Boolean,
    onContinueWithGoogle: () -> Unit,
) {
    GarageHeroLayout(
        title = stringResource(ResR.string.auth_title),
        text = stringResource(ResR.string.auth_subtitle),
        footer = stringResource(ResR.string.auth_footer),
    ) {
        GarageButton(
            text = stringResource(ResR.string.auth_google_button),
            onClick = onContinueWithGoogle,
            loading = isLoading,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun AuthScreenPreview() {
    AuthScreenContent(
        isLoading = false,
        onContinueWithGoogle = {},
    )
}
