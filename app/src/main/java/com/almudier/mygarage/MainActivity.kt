package com.almudier.mygarage

import android.content.res.Resources
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.drawable.toDrawable
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.almudier.mygarage.core.domain.settings.AppearanceMode
import com.almudier.mygarage.core.presentation.components.snackbar.GarageSnackbarHost
import com.almudier.mygarage.core.presentation.components.snackbar.SnackbarManager
import com.almudier.mygarage.core.presentation.navigation.Navigator
import com.almudier.mygarage.core.presentation.shared.LocalCurrency
import com.almudier.mygarage.core.presentation.theme.GarageDesignTheme
import com.almudier.mygarage.core.presentation.theme.GarageTheme
import com.almudier.mygarage.navigation.AppNavDisplay
import com.almudier.mygarage.update.UpdateSheet
import com.almudier.mygarage.widget.GarageWidget
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var navigator: Navigator
    @Inject lateinit var snackbarManager: SnackbarManager

    private val viewModel: MainActivityViewModel by viewModels()
    private var darkTheme = false

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        splashScreen.setKeepOnScreenCondition {
            viewModel.uiState.value is StartDestinationUiState.Loading || viewModel.appearance.value == null
        }
        // The garage zooms towards you as the splash fades into the app.
        splashScreen.setOnExitAnimationListener { provider ->
            provider.iconView.animate().scaleX(1.25f).scaleY(1.25f).setDuration(320L).start()
            provider.view.animate().alpha(0f).setDuration(320L).withEndAction {
                provider.remove()
                // Removing the splash resets the bar icons to the phone's theme, which can differ from ours.
                applyWindowTheme(darkTheme)
            }.start()
        }
        enableEdgeToEdge()
        setContent {
            val appearance by viewModel.appearance.collectAsStateWithLifecycle()
            val dark = when (appearance) {
                AppearanceMode.Light -> false
                AppearanceMode.Dark -> true
                AppearanceMode.System, null -> isSystemInDarkTheme()
            }
            LaunchedEffect(appearance) { appearance?.let(::rememberSplashTheme) }
            GarageTheme(darkTheme = dark) {
                val background = GarageDesignTheme.colors.background
                LaunchedEffect(dark) {
                    darkTheme = dark
                    applyWindowTheme(dark)
                    window.setBackgroundDrawable(background.toArgb().toDrawable())
                }
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                val currency by viewModel.currency.collectAsStateWithLifecycle()
                val update by viewModel.update.collectAsStateWithLifecycle()
                when (val current = state) {
                    StartDestinationUiState.Loading -> Unit
                    is StartDestinationUiState.Ready -> CompositionLocalProvider(LocalCurrency provides currency) {
                        Box(Modifier.fillMaxSize()) {
                            AppNavDisplay(navigator, current.startRoute)
                            GarageSnackbarHost(
                                manager = snackbarManager,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .navigationBarsPadding()
                                    .imePadding(),
                            )
                            update?.let { UpdateSheet(it, onLater = viewModel::postponeUpdate) }
                        }
                    }
                }
            }
        }
    }

    /** System bar icons follow the theme in use, which can differ from the phone's. */
    private fun applyWindowTheme(dark: Boolean) {
        val style = if (dark) {
            SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(Color.TRANSPARENT, darkScrim = LEGACY_BAR_SCRIM)
        }
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }

    /**
     * The system draws the splash before the app runs, so it is told now which one the next start needs.
     * Before Android 12 this isn't possible and the splash follows the phone.
     */
    private fun rememberSplashTheme(appearance: AppearanceMode) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        splashScreen.setSplashScreenTheme(
            when (appearance) {
                AppearanceMode.Light -> R.style.Theme_MyGarage_Splash_Light
                AppearanceMode.Dark -> R.style.Theme_MyGarage_Splash_Dark
                AppearanceMode.System -> Resources.ID_NULL
            },
        )
    }

    /** Leaving the app is when records or settings may have changed: refresh the home-screen widget. */
    override fun onStop() {
        super.onStop()
        val context = applicationContext
        lifecycleScope.launch { GarageWidget().updateAll(context) }
    }
}

/** Behind the bar icons on Android versions that can only draw them white. */
private const val LEGACY_BAR_SCRIM = 0x801B1B1B.toInt()
