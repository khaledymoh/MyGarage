package com.almudier.mygarage.core.presentation.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

private const val STAGGER_MILLIS = 40
private const val STAGGERED_ITEMS = 6
private val RISE = 12.dp

/**
 * Entrance of a list or a column of cards: item [index] fades in and rises, a little after the one
 * before it. Items past the sixth come in with the sixth, so a long list never keeps the user waiting.
 *
 * @param play from [rememberPlayOnce], called once by the screen and not by each item: an item
 * scrolled into view later must not play.
 */
@Composable
fun Modifier.enterStagger(index: Int, play: Boolean): Modifier {
    if (!play) return this
    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        val delay = index.coerceAtMost(STAGGERED_ITEMS - 1) * STAGGER_MILLIS
        progress.animateTo(1f, tween(GarageMotion.STANDARD, delayMillis = delay, easing = GarageMotion.EASE_OUT))
    }

    return graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * RISE.toPx()
    }
}
