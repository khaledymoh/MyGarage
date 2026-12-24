package com.almudier.mygarage.core.presentation.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

private const val SHAKE_MILLIS = 320

/** Shakes the element once, by 6dp, each time [attempts] changes while it is [invalid]. */
@Composable
fun Modifier.shakeOnAttempt(attempts: Int, invalid: Boolean): Modifier {
    val offset = remember { Animatable(0f) }
    var seen by remember { mutableIntStateOf(attempts) }

    LaunchedEffect(attempts) {
        val isNew = attempts != seen
        seen = attempts
        if (isNew && invalid) {
            offset.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = SHAKE_MILLIS
                    6f at 50
                    -6f at 120
                    4f at 190
                    -2f at 260
                },
            )
        }
    }

    return graphicsLayer { translationX = offset.value.dp.toPx() }
}
