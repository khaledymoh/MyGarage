package com.almudier.mygarage.core.presentation.motion

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.AnimationVector
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.TwoWayConverter
import androidx.compose.animation.core.VectorizedFiniteAnimationSpec
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.navigation3.ui.LocalNavAnimatedContentScope

/** What an element opens is larger than the element, so growing means opening and shrinking means going back. */
private val SHARED_BOUNDS_TRANSFORM = BoundsTransform { initial, target ->
    GarageMotion.moveSpring(Rect(1f, 1f, 1f, 1f)).playedInFull(if (target.width >= initial.width) OPENING_STALL else CLOSING_STALL)
}

/** [SHARED_BOUNDS_TRANSFORM] during the back gesture. */
private val FOLLOW_FINGER_BOUNDS = BoundsTransform { _, _ -> GarageMotion.followFinger() }

/** Identifies one element on two screens: the same [part] (such as "icon") of the same item [id]. */
data class GarageSharedKey(val part: String, val id: String)

@OptIn(ExperimentalSharedTransitionApi::class)
internal val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

/** The app-level navigation scope, set by a shell that has its own inner navigation. */
private val LocalShellScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

internal fun boundsTransform(byFinger: Boolean): BoundsTransform = if (byFinger) FOLLOW_FINGER_BOUNDS else SHARED_BOUNDS_TRANSFORM

/**
 * The animation [choose] gives at the moment something starts to move with it, told whether that is under a finger.
 *
 * Give the bounds and the fades of a shared element only this. Compose keeps the first animation it was given for them when a
 * transition turns around, so a page swiped back while it still opens would go back with the animation of the opening.
 */
internal class ChosenAtStart<T>(
    private val isByFinger: () -> Boolean,
    private val choose: (byFinger: Boolean) -> FiniteAnimationSpec<T>,
) : FiniteAnimationSpec<T> {
    constructor(swipeBack: SwipeBack?, choose: (byFinger: Boolean) -> FiniteAnimationSpec<T>) :
        this({ swipeBack?.isInProgress == true }, choose)

    override fun <V : AnimationVector> vectorize(converter: TwoWayConverter<T, V>): VectorizedFiniteAnimationSpec<V> =
        choose(Snapshot.withoutReadObservation(isByFinger)).vectorize(converter)
}

@Composable
private fun turningBoundsTransform(): BoundsTransform {
    val swipeBack = LocalSwipeBack.current

    return remember(swipeBack) {
        BoundsTransform { initial, target ->
            ChosenAtStart(swipeBack) { byFinger -> boundsTransform(byFinger).createAnimationSpec(initial, target) }
        }
    }
}

/**
 * Whether the back gesture drives this transition. Decided once per transition and kept after release:
 * the finger is gone by then, but the rest of the way has to use the same animations.
 *
 * Every animation in this file needs a version for the gesture. See [GarageMotion] for what it may use.
 */
@Composable
internal fun AnimatedVisibilityScope.isDrivenByFinger(): Boolean {
    val swipeBack = LocalSwipeBack.current ?: return false

    return remember(swipeBack, transition.currentState, transition.targetState) { swipeBack.isInProgress }
}

/**
 * Wraps the app-level navigation so [garageSharedElement] and [garageSharedContainer] work inside it.
 *
 * @param rows needed for [garageSharedRow]; give it to the nav graph of the page the rows open too.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun GarageSharedTransitionHost(modifier: Modifier = Modifier, rows: SharedRows? = null, content: @Composable () -> Unit) {
    val containers = remember { SharedContainers() }

    SharedTransitionLayout(modifier) {
        CompositionLocalProvider(
            LocalSharedTransitionScope provides this,
            LocalSharedRows provides rows,
            LocalSharedContainers provides containers,
            content = content,
        )
    }
}

/**
 * Wraps a tab shell's inner navigation. The shell is one app-level screen, so an element inside a
 * tab can only morph into a screen above the shell by following the shell's own transition; the
 * inner navigation would hide that scope, so it is captured here first.
 */
@Composable
fun GarageSharedShell(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalShellScope provides LocalNavAnimatedContentScope.current, content = content)
}

/**
 * Same content on both screens (an icon, a photo): it travels from one place to the other. Does
 * nothing outside [GarageSharedTransitionHost], for example in previews.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.garageSharedElement(key: GarageSharedKey): Modifier {
    val shared = LocalSharedTransitionScope.current ?: return this
    val scope = currentScreenScope() ?: return this

    return with(shared) {
        this@garageSharedElement.sharedElement(
            sharedContentState = rememberSharedContentState(key),
            animatedVisibilityScope = scope,
            boundsTransform = turningBoundsTransform(),
        )
    }
}

/**
 * The scope whose transition the element follows. Null for a tab that is on its way out: during a
 * tab switch two tabs can show the same item, and they must not morph into each other.
 */
@Composable
internal fun currentScreenScope(): AnimatedVisibilityScope? {
    val inner = LocalNavAnimatedContentScope.current
    val shell = LocalShellScope.current ?: return inner

    return shell.takeIf { inner.transition.targetState == EnterExitState.Visible }
}
