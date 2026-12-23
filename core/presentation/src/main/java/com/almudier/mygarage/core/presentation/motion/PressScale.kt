package com.almudier.mygarage.core.presentation.motion

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer

private const val PRESSED_SCALE = 0.97f

/**
 * Shrinks the element slightly while [interactionSource] is pressed and springs back. Put it
 * before the background and clip, and pass the same source to `clickable`.
 */
@Composable
fun Modifier.pressScale(interactionSource: InteractionSource): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale = animateFloatAsState(if (pressed) PRESSED_SCALE else 1f, GarageMotion.touchSpring(), label = "pressScale")
    return graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}
