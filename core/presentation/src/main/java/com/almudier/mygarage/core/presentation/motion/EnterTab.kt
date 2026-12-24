package com.almudier.mygarage.core.presentation.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer

/** Not 0: the old tab may be gone before the first frame of this one, and the page must not flash empty. */
private const val START_ALPHA = 0.4f

/**
 * Entrance of a tab's content: it fades in and slides from the side of the chosen tab. Use it with
 * [tabSwitch], which only takes the old content away.
 *
 * The content brings its own entrance because composing a whole tab can take longer than the
 * navigation transition, which would then be over before its first frame. This one starts once the
 * content is there.
 *
 * @param offsetPx where the content starts, in pixels: positive when it comes from the right, 0 for
 * no entrance. Only the value of the first composition counts.
 */
@Composable
fun Modifier.enterTab(offsetPx: Int): Modifier {
    val start = remember { offsetPx }
    if (start == 0) return this
    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) { progress.animateTo(1f, tween(TAB_DURATION, easing = GarageMotion.EASE_OUT)) }

    return graphicsLayer {
        alpha = START_ALPHA + (1f - START_ALPHA) * progress.value
        translationX = (1f - progress.value) * start
    }
}
