package com.almudier.mygarage.core.presentation.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.util.lerp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** How far the button gives under a tap. */
private const val PRESSED = 0.9f

/** In scales per second. With [GarageMotion.bounceSpring] the button goes on to about 0.88 and the X to about 1.15. */
private const val LANDING_SPEED = -5.7f
private const val ARRIVING_SPEED = 7.1f

/** Where the circle counts as landed. It is slow on what is left of its way, and the bounce has to take over before that. */
private const val LANDS_AT = 0.02f

/** Where the X counts as arrived, for the same reason. */
private const val ARRIVES_AT = 0.985f

/** From here on the circle has nothing left of the scale of its button. */
private const val BUTTON_SCALE_GONE_AT = 0.15f

/** The scale of the circle, which starts as a button with the scale [button]. */
internal fun circleScale(progress: Float, button: Float): Float =
    lerp(button, 1f, (progress / BUTTON_SCALE_GONE_AT).coerceIn(0f, 1f))

internal enum class Bounce { BUTTON, CLOSE_ICON }

/** What a finger that swipes a screen back does. After [LET_GO] the screen closes. */
internal enum class Finger { NONE, HOLDS, LET_GO }

/** Finds the moments at which something bounces from the way of a container's progress. It never changes that way. */
internal class BounceMoments {
    private var last: Float? = null
    private var isClosing = false
    private var isOpening = false

    /** On what is left of the way after landing nothing may land again. */
    private var hasLanded = false

    /** @param progress null when the screen has gone. */
    fun next(progress: Float?, finger: Finger): Bounce? {
        val before = last
        last = progress
        if (progress != null && progress > LANDS_AT) hasLanded = false
        when {
            // Under a finger nothing is decided yet, and a screen that comes back from there hasn't been opened.
            finger == Finger.HOLDS -> {
                isClosing = false
                isOpening = false
            }
            before == null -> isOpening = progress != null && progress <= LANDS_AT
            // Not on the last trace of the opening, where the spring swings a little around its end.
            progress != null && progress < before && progress < ARRIVES_AT -> {
                isClosing = !hasLanded
                isOpening = true
            }
            progress != null && progress > before -> isClosing = false
        }
        return when {
            isClosing && (progress ?: 0f) <= LANDS_AT -> {
                isClosing = false
                hasLanded = true
                Bounce.BUTTON
            }
            isOpening && !isClosing && progress != null && progress >= ARRIVES_AT -> {
                isOpening = false
                Bounce.CLOSE_ICON
            }
            else -> null
        }
    }
}

/** Plays the bounce of [of] on [scale] whenever it is due. */
@Composable
internal fun BouncesWith(container: SharedContainer, of: Bounce, scale: Animatable<Float, AnimationVector1D>) {
    val swipeBack = LocalSwipeBack.current

    LaunchedEffect(container, swipeBack) {
        val moments = BounceMoments()
        scale.snapTo(1f)
        snapshotFlow { container.progress.value?.value?.coerceIn(0f, 1f) to swipeBack.finger() }.collect { (progress, finger) ->
            if (moments.next(progress, finger) == of) {
                val speed = if (of == Bounce.BUTTON) LANDING_SPEED else ARRIVING_SPEED
                launch { scale.animateTo(1f, GarageMotion.bounceSpring(), initialVelocity = speed) }
            }
        }
    }
}

/** Lets [scale] give while [interactions] are pressed. It gives all the way also under a tap that is shorter than that takes. */
@Composable
internal fun GivesUnder(interactions: InteractionSource, scale: Animatable<Float, AnimationVector1D>) {
    LaunchedEffect(interactions, scale) {
        var giving: Job? = null
        interactions.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> giving = launch {
                    // With the phone's animations off it would leap to its pressed size and back.
                    if (coroutineContext[MotionDurationScale]?.scaleFactor != 0f) scale.animateTo(PRESSED, GarageMotion.giveSpring())
                }
                is PressInteraction.Release, is PressInteraction.Cancel -> {
                    val before = giving
                    launch {
                        before?.join()
                        // Something else has moved it since, such as the next tap or a landing.
                        if (before === giving && before?.isCancelled == false) scale.animateTo(1f, GarageMotion.bounceSpring())
                    }
                }
            }
        }
    }
}

private fun SwipeBack?.finger(): Finger = when {
    this == null || !isInProgress -> Finger.NONE
    isFinishing -> Finger.LET_GO
    else -> Finger.HOLDS
}
