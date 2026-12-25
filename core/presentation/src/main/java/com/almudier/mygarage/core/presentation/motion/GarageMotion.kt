package com.almudier.mygarage.core.presentation.motion

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.ui.unit.IntOffset

private const val SCREEN_SLIDE_FRACTION = 8

/** About 20 dp on a phone. */
private const val PAGE_RISE_FRACTION = 45
internal const val TAB_DURATION = 200

/** How long a shared element or container travels during the back gesture. Must not exceed [SWIPE_BACK_DURATION]. */
internal const val FOLLOW_FINGER = 300

private const val BELOW_SCALE = 0.94f
private const val LEAVING_SCALE = 1.08f
internal const val SWIPE_BACK_DURATION = 340
private const val BELOW_FADE_DELAY = 50
private const val LEAVING_FADE_DURATION = 220
private val BELOW_EASING = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
private val LEAVING_EASING = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

/**
 * Durations, easings and transitions of the app: lively but quick. Everything here runs on Compose
 * animations, which follow the phone's animator scale, so nothing moves when animations are off.
 * Never drive motion with `delay()` or a clock: that would ignore the setting.
 *
 * Under a finger (the predictive back gesture) use only [followFinger] or a `tween`: its easing decides how
 * far the movement is ahead of the finger, and its length has to be known. [BlockPath] is one too. The gesture
 * jumps to a point of the transition instead of playing it, and after release plays what is left of its
 * length. A spring's long tail or the extra time of `playedInFull` would leave most of the swipe without
 * movement and keep the page waiting after release.
 */
object GarageMotion {
    /** Colour changes and anything leaving the screen. */
    const val QUICK = 150

    /** Things entering or changing size. */
    const val STANDARD = 250

    /** Large movements that lead the eye, such as a shared element. */
    const val EMPHASISED = 400

    /** Fast start, soft landing. */
    val EASE_OUT: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    fun <T> quick(): FiniteAnimationSpec<T> = tween(QUICK, easing = EASE_OUT)

    fun <T> standard(): FiniteAnimationSpec<T> = tween(STANDARD, easing = EASE_OUT)

    fun <T> emphasised(): FiniteAnimationSpec<T> = tween(EMPHASISED, easing = EASE_OUT)

    /** For things that travel during the back gesture: they move exactly as far as the finger. */
    fun <T> followFinger(): FiniteAnimationSpec<T> = tween(FOLLOW_FINGER, easing = LinearEasing)

    /** For the size of something being pressed: a light bounce. Not for the back gesture. */
    fun <T> touchSpring(): SpringSpec<T> = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)

    /** For something that bounces once in its place, such as a button that something lands on. Not for the back gesture. */
    fun <T> bounceSpring(): SpringSpec<T> = spring(dampingRatio = 0.35f, stiffness = 900f)

    /** For something that gives way under a finger before it bounces back. */
    fun <T> giveSpring(): SpringSpec<T> = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)

    /** For things that travel by themselves: settles without a visible bounce. Not for the back gesture. */
    fun <T> moveSpring(visibilityThreshold: T? = null): SpringSpec<T> =
        spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMediumLow, visibilityThreshold = visibilityThreshold)
}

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
 * Going back with the predictive back gesture: the leaving screen comes closer and fades, and the one
 * below grows to its full size. `NavDisplay` already draws the screen below underneath.
 */
fun screenPredictiveBack(): ContentTransform {
    val enter = scaleIn(tween(SWIPE_BACK_DURATION, easing = BELOW_EASING), initialScale = BELOW_SCALE) +
        fadeIn(tween(SWIPE_BACK_DURATION - 2 * BELOW_FADE_DELAY, delayMillis = BELOW_FADE_DELAY, easing = LinearOutSlowInEasing))
    val exit = scaleOut(tween(SWIPE_BACK_DURATION, easing = LEAVING_EASING), targetScale = LEAVING_SCALE) +
        fadeOut(tween(LEAVING_FADE_DURATION, easing = FastOutLinearInEasing))
    return enter togetherWith exit
}

private fun <T> linear(): FiniteAnimationSpec<T> = tween(GarageMotion.STANDARD, easing = LinearEasing)

/**
 * Opening and closing a screen that grows out of a button with [garageSharedContainer]: only the
 * container moves, the screen below it stays still. Use [containerPredictiveBack] for the back gesture.
 */
fun AnimatedContentTransitionScope<*>.containerTransition(): ContentTransform =
    onlyContainerMoves(GarageMotion.emphasised<IntOffset>().playedInFull())

/** [containerTransition] for the predictive back gesture: the screen shrinks into its button with the finger. */
fun AnimatedContentTransitionScope<*>.containerPredictiveBack(): ContentTransform =
    onlyContainerMoves(GarageMotion.followFinger())

private fun AnimatedContentTransitionScope<*>.onlyContainerMoves(length: FiniteAnimationSpec<IntOffset>): ContentTransform =
    lastsAsLongAs(length) togetherWith ExitTransition.KeepUntilTransitionsFinished

/**
 * One pixel, too small to see. A transition without an animation of its own ends at once, before the
 * container joins it. Not a fade: only the circle decides what shows.
 */
private fun lastsAsLongAs(length: FiniteAnimationSpec<IntOffset>): EnterTransition = slideInVertically(length) { 1 }

/**
 * Opening a page whose card grows out of a [garageSharedRow]: the list fades, then the page appears around
 * the card and rises a little. Use [rowCloses] and [rowPredictiveBack] for going back, and only while [SharedRows] allows it.
 */
fun AnimatedContentTransitionScope<*>.rowOpens(): ContentTransform =
    fadeIn(pageArrives()) + slideInVertically(pageRises()) { it / PAGE_RISE_FRACTION } togetherWith fadeOut(pageLeaves(byFinger = false, isOpening = true))

/**
 * Going back from a page opened with [rowOpens]: it fades early, the card shrinks into its row and the
 * list appears gradually. `NavDisplay` already draws the list underneath.
 */
fun AnimatedContentTransitionScope<*>.rowCloses(): ContentTransform = pageGivesWay(byFinger = false)

/** [rowCloses] for the predictive back gesture. */
fun AnimatedContentTransitionScope<*>.rowPredictiveBack(): ContentTransform = pageGivesWay(byFinger = true)

private fun pageGivesWay(byFinger: Boolean): ContentTransform =
    fadeIn(listReturns(byFinger)) togetherWith fadeOut(pageLeaves(byFinger, isOpening = false))

/** Switching tab: the old content fades away quickly. The new one brings its own entrance, [enterTab]. */
fun tabSwitch(): ContentTransform =
    EnterTransition.None togetherWith fadeOut(tween(TAB_DURATION / 2, easing = GarageMotion.EASE_OUT))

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
