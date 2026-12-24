package com.almudier.mygarage.authentication.presentation.signin

import androidx.activity.compose.LocalActivity
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.almudier.mygarage.authentication.R
import com.almudier.mygarage.core.presentation.components.buttons.GarageButton
import com.almudier.mygarage.core.presentation.components.display.GarageArt
import com.almudier.mygarage.core.presentation.motion.GarageMotion
import com.almudier.mygarage.core.presentation.motion.rememberPlayOnce
import com.almudier.mygarage.core.presentation.preview.GarageThemeWrapper
import com.almudier.mygarage.core.presentation.preview.ThemePreviews
import com.almudier.mygarage.core.presentation.theme.GarageDesignTheme

/** The splash is still fading out over the first part of the screen's time. */
private const val SPLASH_MILLIS = 250
private const val ENTRANCE_MILLIS = 900
private const val NAME_START = 450
private const val TEXT_START = 530
private const val BUTTON_START = 610

/** Where the drawing and the text sit in the space above the button: a little above its middle. */
private const val CONTENT_BIAS = -0.3f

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
    val play = rememberPlayOnce()
    // One clock for the whole entrance: every part reads its own share of it while drawing.
    val clock = remember { Animatable(if (play) 0f else ENTRANCE_MILLIS.toFloat()) }

    LaunchedEffect(Unit) {
        clock.animateTo(ENTRANCE_MILLIS.toFloat(), tween(ENTRANCE_MILLIS, delayMillis = SPLASH_MILLIS, easing = LinearEasing))
    }

    SignInLayout(isLoading, onContinueWithGoogle, clock = { clock.value })
}

/** [clock] is the time since the entrance began, up to [ENTRANCE_MILLIS]. */
@Composable
private fun SignInLayout(isLoading: Boolean, onContinueWithGoogle: () -> Unit, clock: () -> Float) {
    val colors = GarageDesignTheme.colors
    val spacing = GarageDesignTheme.spacing
    val typography = GarageDesignTheme.typography

    Column(
        Modifier.fillMaxSize().background(colors.background).statusBarsPadding().navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            Modifier.weight(1f).fillMaxWidth().padding(top = spacing.lr, bottom = spacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(0.dp, BiasAlignment.Vertical(CONTENT_BIAS)),
        ) {
            // Only the drawing gives way when the screen is short or the font is large.
            GarageArt(
                Modifier.weight(1f, fill = false).widthIn(max = 400.dp).fillMaxWidth(0.87f),
                door = { progress(clock(), start = 0, duration = 500) },
                lights = { progress(clock(), start = 400, duration = 220) },
            )
            Text(
                stringResource(R.string.auth_app_name),
                style = typography.hero,
                modifier = Modifier.padding(top = 52.dp).riseIn(clock, NAME_START).semantics { heading() },
            )
            Text(
                stringResource(R.string.auth_text),
                style = typography.bodyLarge.copy(color = colors.dim, fontSize = 18.sp, lineHeight = 27.sp, textAlign = TextAlign.Center),
                modifier = Modifier.padding(top = 10.dp).padding(horizontal = spacing.lr).riseIn(clock, TEXT_START),
            )
        }
        Column(
            Modifier.padding(horizontal = spacing.nr).padding(bottom = spacing.lr).riseIn(clock, BUTTON_START),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            GarageButton(
                text = stringResource(R.string.auth_google_button),
                onClick = onContinueWithGoogle,
                loading = isLoading,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                stringResource(R.string.auth_footer),
                style = typography.caption.copy(textAlign = TextAlign.Center),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private fun progress(time: Float, start: Int, duration: Int): Float =
    GarageMotion.EASE_OUT.transform(((time - start) / duration).coerceIn(0f, 1f))

private fun Modifier.riseIn(clock: () -> Float, start: Int): Modifier = graphicsLayer {
    val shown = progress(clock(), start, GarageMotion.STANDARD)
    alpha = shown
    translationY = (1f - shown) * 12.dp.toPx()
}

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun AuthScreenPreview() = AuthScreenContent(isLoading = false, onContinueWithGoogle = {})

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun AuthScreenSigningInPreview() = AuthScreenContent(isLoading = true, onContinueWithGoogle = {})

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun AuthScreenEntranceStartPreview() = SignInLayout(isLoading = false, onContinueWithGoogle = {}, clock = { 0f })

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun AuthScreenEntranceMiddlePreview() = SignInLayout(isLoading = false, onContinueWithGoogle = {}, clock = { 520f })

@Preview(widthDp = 360, heightDp = 640, fontScale = 1.3f)
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun AuthScreenSmallPhonePreview() = AuthScreenContent(isLoading = false, onContinueWithGoogle = {})
