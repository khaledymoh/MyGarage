package com.almudier.mygarage.core.presentation.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

private const val COUNT_MILLIS = 600

/**
 * The number to draw while a total counts to [value]: from zero when [play] is true, and from the
 * number shown to the new one whenever [value] changes later. It ends on exactly [value]. For
 * drawing only: give accessibility services [value] itself.
 */
@Composable
fun rememberCountUp(value: Double, play: Boolean): State<Double> {
    val progress = remember { Animatable(if (play) 0f else 1f) }
    var from by remember { mutableDoubleStateOf(if (play) 0.0 else value) }
    var to by remember { mutableDoubleStateOf(value) }
    val shown = remember {
        derivedStateOf { if (progress.value >= 1f) to else from + (to - from) * progress.value }
    }

    LaunchedEffect(value) {
        if (value != to) {
            from = shown.value
            to = value
            progress.snapTo(0f)
        }
        progress.animateTo(1f, tween(COUNT_MILLIS, easing = GarageMotion.EASE_OUT))
    }

    return shown
}
