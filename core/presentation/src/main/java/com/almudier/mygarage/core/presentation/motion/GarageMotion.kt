package com.almudier.mygarage.core.presentation.motion

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.ui.unit.IntOffset

/**
 * Durations, easings and transitions of the app: lively but quick. Everything here runs on Compose
 * animations, which follow the phone's animator scale, so nothing moves when animations are off.
 * Never drive motion with `delay()` or a clock: that would ignore the setting.
 */
object GarageMotion {
    /** Colour changes and anything leaving the screen. */
    const val QUICK = 150

    /** Things entering or changing size. */
    const val STANDARD = 250

    /** Large movements that lead the eye, such as a shared element. */
    const val EMPHASISED = 400

    /** Fast start, soft landing. */
    val EaseOut: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    fun <T> quick(): FiniteAnimationSpec<T> = tween(QUICK, easing = EaseOut)

    fun <T> standard(): FiniteAnimationSpec<T> = tween(STANDARD, easing = EaseOut)

    fun <T> emphasised(): FiniteAnimationSpec<T> = tween(EMPHASISED, easing = EaseOut)

    /** For size under a finger: a light bounce. */
    fun <T> touchSpring(): SpringSpec<T> = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)

    /** For things that travel: settles without a visible bounce. */
    fun <T> moveSpring(visibilityThreshold: T? = null): SpringSpec<T> =
        spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMediumLow, visibilityThreshold = visibilityThreshold)
}

private const val SCREEN_SLIDE_FRACTION = 8
internal const val TAB_DURATION = 200

/** Opening a screen: it slides in a short way from the end edge while the old one fades. */
fun AnimatedContentTransitionScope<*>.screenForward(): ContentTransform = screenSlide(SlideDirection.Start, OPENING_STALL)

/** Going back: [screenForward] reversed. */
fun AnimatedContentTransitionScope<*>.screenBack(): ContentTransform = screenSlide(SlideDirection.End, CLOSING_STALL)

private fun AnimatedContentTransitionScope<*>.screenSlide(towards: SlideDirection, maxStall: Int): ContentTransform {
    val enter = slideIntoContainer(towards, GarageMotion.standard<IntOffset>().playedInFull(maxStall)) { it / SCREEN_SLIDE_FRACTION } +
        fadeIn(GarageMotion.standard<Float>().playedInFull(maxStall))
    val exit = slideOutOfContainer(towards, GarageMotion.standard<IntOffset>().playedInFull(maxStall)) { it / SCREEN_SLIDE_FRACTION } +
        fadeOut(GarageMotion.quick<Float>().playedInFull(maxStall))
    return enter togetherWith exit
}

/**
 * [screenBack] for the predictive back gesture. The finger drives its progress, so it is linear and
 * the leaving screen stays visible for the whole drag.
 */
fun AnimatedContentTransitionScope<*>.screenPredictiveBack(): ContentTransform {
    val enter = slideIntoContainer(SlideDirection.End, linear()) { it / SCREEN_SLIDE_FRACTION } + fadeIn(linear())
    val exit = slideOutOfContainer(SlideDirection.End, linear()) { it / SCREEN_SLIDE_FRACTION } + fadeOut(linear())
    return enter togetherWith exit
}

private fun <T> linear(): FiniteAnimationSpec<T> = tween(GarageMotion.STANDARD, easing = LinearEasing)

/**
 * Opening and closing a screen that grows out of a button with [garageSharedContainer], also with the
 * predictive back gesture: only the container moves, the screen below it stays still.
 */
fun AnimatedContentTransitionScope<*>.containerTransition(): ContentTransform {
    // One pixel, too small to see. A transition without an animation of its own ends at once, before the
    // container joins it. Not a fade: that draws the screen in a layer, and the container's clip then lags behind.
    val enter = slideInVertically(GarageMotion.emphasised<IntOffset>().playedInFull()) { 1 }
    return enter togetherWith ExitTransition.KeepUntilTransitionsFinished
}

/** Switching tab: the old content fades away quickly. The new one brings its own entrance, [enterTab]. */
fun tabSwitch(): ContentTransform =
    EnterTransition.None togetherWith fadeOut(tween(TAB_DURATION / 2, easing = GarageMotion.EaseOut))

/**
 * Going back to the first tab with the predictive back gesture. The finger drives its progress.
 *
 * @param offsetPx where the new content starts, in pixels: positive when it comes from the right.
 */
fun tabPredictiveBack(offsetPx: Int): ContentTransform {
    val enter = slideInHorizontally(linear()) { offsetPx } + fadeIn(linear())
    val exit = slideOutHorizontally(linear()) { -offsetPx } + fadeOut(linear())
    return enter togetherWith exit
}
