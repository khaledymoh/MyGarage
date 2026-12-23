package com.almudier.mygarage.core.presentation.motion

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.RectangleShape
import androidx.navigation3.ui.LocalNavAnimatedContentScope

/** Identifies one element on two screens: the same [part] (such as "icon") of the same item [id]. */
data class GarageSharedKey(val part: String, val id: String)

@OptIn(ExperimentalSharedTransitionApi::class)
private val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

/** The app-level navigation scope, set by a shell that has its own inner navigation. */
private val LocalShellScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

private val SharedBoundsTransform = BoundsTransform { _, _ -> GarageMotion.moveSpring(Rect(1f, 1f, 1f, 1f)) }

/** Wraps the app-level navigation so [garageSharedElement] and [garageSharedBounds] work inside it. */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun GarageSharedTransitionHost(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    SharedTransitionLayout(modifier) {
        CompositionLocalProvider(LocalSharedTransitionScope provides this, content = content)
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
            boundsTransform = SharedBoundsTransform,
        )
    }
}

/**
 * Different content on both screens (a list row and the card it opens): the container grows from one
 * into the other while the contents cross-fade. [shape] clips it on the way.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.garageSharedBounds(key: GarageSharedKey, shape: Shape = RectangleShape): Modifier {
    val shared = LocalSharedTransitionScope.current ?: return this
    val scope = currentScreenScope() ?: return this
    return with(shared) {
        this@garageSharedBounds.sharedBounds(
            sharedContentState = rememberSharedContentState(key),
            animatedVisibilityScope = scope,
            enter = fadeIn(GarageMotion.standard()),
            exit = fadeOut(GarageMotion.quick()),
            boundsTransform = SharedBoundsTransform,
            clipInOverlayDuringTransition = OverlayClip(shape),
        )
    }
}

/**
 * The scope whose transition the element follows. Null for a tab that is on its way out: during a
 * tab switch two tabs can show the same item, and they must not morph into each other.
 */
@Composable
private fun currentScreenScope(): AnimatedVisibilityScope? {
    val inner = LocalNavAnimatedContentScope.current
    val shell = LocalShellScope.current ?: return inner
    return shell.takeIf { inner.transition.targetState == EnterExitState.Visible }
}
