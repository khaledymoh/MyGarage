package com.almudier.mygarage.core.presentation.motion

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey

/** Two taps closer than this are meant for the same control. */
private val SAME_SPOT = 48.dp

/**
 * Gives touches only to the screen the user is on, from the moment that changes. The others are drawn until
 * the transition ends, so a quick second tap would otherwise press a button that is already gone. They let touches
 * through instead of swallowing them, because any of them can lie on top: a closed screen does until the transition
 * ends, and `NavDisplay` can put the screen below over one that was closed and opened again quickly.
 * Use [ignoreSecondTap] around the navigation with it.
 *
 * @param isOpen whether the user is on the screen with this content key. Decide it from the back stack, not from the
 * transition: going back before a screen has fully opened, the transition still leads to that screen. It is also asked
 * when a finger goes down, so it has to read the state as it is then.
 */
fun onlyOpenScreenTakesTouches(isOpen: (contentKey: Any) -> Boolean): NavEntryDecorator<NavKey> = NavEntryDecorator { entry ->
    val key = entry.contentKey
    Box(if (isOpen(key)) Modifier.dropTouchesWhen { !isOpen(key) } else Modifier.letTouchesThrough()) { entry.Content() }
}

/**
 * Drops a touch that starts while [isClosed]. For the moment between closing a screen and the next composition, which
 * takes the screen out of the way: until then it still gets the touches, and the screen meant isn't there yet.
 */
private fun Modifier.dropTouchesWhen(isClosed: () -> Boolean): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        if (!isClosed()) return@awaitEachGesture

        down.consume()
        do {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            event.changes.fastForEach { it.consume() }
        } while (event.changes.any { it.pressed })
    }
}

/**
 * Still drawn, but not there for touches. Consuming them doesn't help the screen that should get them: Compose
 * gives a touch only to the topmost content it hits. A layer clipped to nothing isn't hit, and what it
 * holds is recorded inside it and drawn outside it.
 */
@Composable
private fun Modifier.letTouchesThrough(): Modifier {
    val picture = rememberGraphicsLayer()

    return this
        .drawWithContent {
            drawContent()
            drawLayer(picture)
        }
        .graphicsLayer {
            clip = true
            shape = Nowhere
        }
        .drawWithContent { picture.record { this@drawWithContent.drawContent() } }
}

private object Nowhere : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline = Outline.Rectangle(Rect.Zero)
}

/**
 * Drops the second tap of a double tap when the first one changed the screen. It was meant for what
 * the first one hit, not for whatever has come to that place since.
 *
 * @param screen identifies the screen the user is on.
 */
@Composable
fun Modifier.ignoreSecondTap(screen: () -> Any?): Modifier {
    val currentScreen by rememberUpdatedState(screen)
    val configuration = LocalViewConfiguration.current
    val taps = remember { Taps() }

    return pointerInput(configuration) {
        val slop = SAME_SPOT.toPx()
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val now = currentScreen()
            if (taps.isRepeatedOnAnotherScreen(Tap(down.uptimeMillis, down.position, now), configuration.doubleTapTimeoutMillis, slop)) {
                down.consume()
                do {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    event.changes.fastForEach { it.consume() }
                } while (event.changes.any { it.pressed })
            } else {
                taps.last = Tap(down.uptimeMillis, down.position, now)
            }
        }
    }
}

internal data class Tap(val timeMillis: Long, val position: Offset, val screen: Any?)

internal class Taps {
    var last: Tap? = null

    fun isRepeatedOnAnotherScreen(tap: Tap, timeoutMillis: Long, slop: Float): Boolean {
        val first = last ?: return false
        return first.screen != tap.screen &&
            tap.timeMillis - first.timeMillis < timeoutMillis &&
            (tap.position - first.position).getDistance() < slop
    }
}
