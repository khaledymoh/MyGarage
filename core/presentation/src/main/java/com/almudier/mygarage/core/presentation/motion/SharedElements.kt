package com.almudier.mygarage.core.presentation.motion

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.util.lerp
import androidx.navigation3.ui.LocalNavAnimatedContentScope

/** Identifies one element on two screens: the same [part] (such as "icon") of the same item [id]. */
data class GarageSharedKey(val part: String, val id: String)

@OptIn(ExperimentalSharedTransitionApi::class)
private val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

/** The app-level navigation scope, set by a shell that has its own inner navigation. */
private val LocalShellScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

/** What an element opens is larger than the element, so growing means opening and shrinking means going back. */
private val SharedBoundsTransform = BoundsTransform { initial, target ->
    GarageMotion.moveSpring(Rect(1f, 1f, 1f, 1f)).playedInFull(if (target.width >= initial.width) OPENING_STALL else CLOSING_STALL)
}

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
 * into the other while the contents cross-fade. [shape] clips it on the way; leave it out for bare
 * text, whose letters would be cut off.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.garageSharedBounds(key: GarageSharedKey, shape: Shape? = null): Modifier {
    val shared = LocalSharedTransitionScope.current ?: return this
    val scope = currentScreenScope() ?: return this
    return with(shared) {
        this@garageSharedBounds.sharedBounds(
            sharedContentState = rememberSharedContentState(key),
            animatedVisibilityScope = scope,
            enter = fadeIn(GarageMotion.standard<Float>().playedInFull(CLOSING_STALL)),
            exit = fadeOut(GarageMotion.quick<Float>().playedInFull(CLOSING_STALL)),
            boundsTransform = SharedBoundsTransform,
            clipInOverlayDuringTransition = if (shape == null) NoClip else OverlayClip(shape),
        )
    }
}

/**
 * A round button on one screen and the whole screen it opens: the button grows into the screen, and
 * going back shrinks it again. Put it on both, and use [containerTransition] for the opened
 * screen's route so the screen below stays still.
 *
 * @param isOpened true on the screen, false on the button.
 * @param buttonRadius the corner of the button. It straightens out as the container reaches full width.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.garageSharedContainer(key: GarageSharedKey, isOpened: Boolean, buttonRadius: Dp): Modifier {
    val shared = LocalSharedTransitionScope.current ?: return this
    val scope = currentScreenScope() ?: return this
    return with(shared) {
        this@garageSharedContainer.sharedBounds(
            sharedContentState = rememberSharedContentState(key),
            animatedVisibilityScope = scope,
            // Going back, the screen stays visible until it is nearly the size of the button.
            enter = fadeIn(if (isOpened) GarageMotion.quick() else lateFade().playedInFull(CLOSING_STALL)),
            exit = fadeOut(if (isOpened) lateFade().playedInFull(CLOSING_STALL) else GarageMotion.quick()),
            boundsTransform = SharedBoundsTransform,
            resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(ContentScale.FillWidth, Alignment.TopCenter),
            clipInOverlayDuringTransition = NoClip,
        ).then(if (isOpened) Modifier.clipToContainer(scope, buttonRadius) else Modifier)
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
private object NoClip : SharedTransitionScope.OverlayClip {
    override fun getClipPath(
        sharedContentState: SharedTransitionScope.SharedContentState,
        bounds: Rect,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Path? = null
}

private fun lateFade(): FiniteAnimationSpec<Float> = tween(GarageMotion.QUICK, delayMillis = GarageMotion.QUICK, easing = LinearEasing)

/**
 * Clips the opened screen to its container: a circle at the size of the button, the whole screen at
 * the end. It clips the content itself, because the clip of the shared bounds is always one frame
 * late, which cuts off the edges of anything that grows.
 */
@Composable
private fun Modifier.clipToContainer(scope: AnimatedVisibilityScope, buttonRadius: Dp): Modifier {
    val progress by scope.transition.animateFloat(
        transitionSpec = {
            GarageMotion.moveSpring(0.001f).playedInFull(if (targetState == EnterExitState.Visible) OPENING_STALL else CLOSING_STALL)
        },
        label = "containerClip",
    ) { if (it == EnterExitState.Visible) 1f else 0f }
    return graphicsLayer {
        if (progress < 1f) {
            clip = true
            shape = ContainerShape(progress.coerceAtLeast(0f), buttonRadius)
        }
    }
}

/** The container at [progress], in the coordinates of the screen, which is scaled to the container's width. */
private class ContainerShape(private val progress: Float, private val buttonRadius: Dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val radius = with(density) { buttonRadius.toPx() }
        val width = lerp(2 * radius, size.width, progress)
        val scale = width / size.width
        val height = lerp(2 * radius, size.height, progress) / scale
        val corner = radius * (1f - progress * progress) / scale
        return Outline.Rounded(RoundRect(0f, 0f, size.width, height, CornerRadius(corner)))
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
