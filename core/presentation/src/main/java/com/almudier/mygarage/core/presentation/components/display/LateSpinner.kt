package com.almudier.mygarage.core.presentation.components.display

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.almudier.mygarage.core.presentation.motion.GarageMotion
import com.almudier.mygarage.core.presentation.preview.GarageThemeWrapper
import com.almudier.mygarage.core.presentation.preview.ThemePreviews
import com.almudier.mygarage.core.presentation.theme.GarageDesignTheme

private const val SPINNER_DELAY = 300

/**
 * A spinner that only shows when loading takes a while. It fills [modifier]: a car or a record
 * usually comes from the phone's own copy at once, and a spinner would just flash by.
 */
@Composable
fun LateSpinner(modifier: Modifier = Modifier.fillMaxSize()) {
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) { alpha.animateTo(1f, tween(GarageMotion.QUICK, delayMillis = SPINNER_DELAY)) }

    Box(modifier.graphicsLayer { this.alpha = alpha.value }, contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = GarageDesignTheme.colors.primary)
    }
}

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun LateSpinnerPreview() = LateSpinner()
