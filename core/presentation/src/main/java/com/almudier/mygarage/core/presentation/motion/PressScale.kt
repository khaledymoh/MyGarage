package com.almudier.mygarage.core.presentation.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer

private const val PRESSED_SCALE = 0.97f
private const val UNSETTLED_SCALE = 0.9f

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

/** Springs the element into place from slightly smaller when it becomes [selected], but not when it starts out so. */
@Composable
fun Modifier.settleWhenSelected(selected: Boolean): Modifier {
    val scale = remember { Animatable(1f) }
    var wasSelected by remember { mutableStateOf(selected) }

    LaunchedEffect(selected) {
        val becameSelected = selected && !wasSelected
        wasSelected = selected
        if (becameSelected) scale.snapTo(UNSETTLED_SCALE)
        scale.animateTo(1f, GarageMotion.touchSpring())
    }

    return graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}
