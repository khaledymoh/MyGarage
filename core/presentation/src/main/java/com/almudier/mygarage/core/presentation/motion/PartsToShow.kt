package com.almudier.mygarage.core.presentation.motion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos

/**
 * How many of a screen's [total] parts to compose now: [perFrame] in the first frame and as many
 * again in each frame after it. A screen that builds everything in one frame holds up the
 * transition that brings it in, most of all before the phone has compiled the app.
 *
 * @param gradual from [rememberPlayOnce]. When false every part is there at once: a screen that
 * comes back needs its full height to return to its scroll position.
 */
@Composable
fun rememberPartsToShow(total: Int, gradual: Boolean, perFrame: Int = 1): Int {
    var shown by remember { mutableIntStateOf(if (gradual) perFrame else total) }

    LaunchedEffect(total) {
        while (shown < total) withFrameNanos { shown += perFrame }
    }

    return shown.coerceAtMost(total)
}
