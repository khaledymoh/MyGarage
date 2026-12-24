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
import androidx.compose.runtime.remember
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
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner

/** Identifies one element on two screens: the same [part] (such as "icon") of the same item [id]. */
data class GarageSharedKey(val part: String, val id: String)

@OptIn(ExperimentalSharedTransitionApi::class)
internal val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

/** The app-level navigation scope, set by a shell that has its own inner navigation. */
private val LocalShellScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

/** What an element opens is larger than the element, so growing means opening and shrinking means going back. */
private val SharedBoundsTransform = BoundsTransform { initial, target ->
    GarageMotion.moveSpring(Rect(1f, 1f, 1f, 1f)).playedInFull(if (target.width >= initial.width) OPENING_STALL else CLOSING_STALL)
}

/** [SharedBoundsTransform] during the back gesture. */
private val FollowFinger = BoundsTransform { _, _ -> GarageMotion.followFinger() }

internal fun boundsTransform(byFinger: Boolean): BoundsTransform = if (byFinger) FollowFinger else SharedBoundsTransform

/**
 * Whether the back gesture drives this transition. Decided once per transition and kept after release:
 * the finger is gone by then, but the rest of the way has to use the same animations.
 *
 * Every animation in this file needs a version for the gesture. See [GarageMotion] for what it may use.
 */
@Composable
internal fun AnimatedVisibilityScope.isDrivenByFinger(): Boolean {
    val dispatcher = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher ?: return false
    return remember(dispatcher, transition.currentState, transition.targetState) {
        dispatcher.transitionState.value is NavigationEventTransitionState.InProgress
    }
}

/**
 * Wraps the app-level navigation so [garageSharedElement] and [garageSharedBounds] work inside it.
 *
 * @param rows needed for [garageSharedRow]; give it to the nav graph of the page the rows open too.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun GarageSharedTransitionHost(modifier: Modifier = Modifier, rows: SharedRows? = null, content: @Composable () -> Unit) {
    SharedTransitionLayout(modifier) {
        CompositionLocalProvider(LocalSharedTransitionScope provides this, LocalSharedRows provides rows, content = content)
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
    val byFinger = scope.isDrivenByFinger()
    return with(shared) {
        this@garageSharedElement.sharedElement(
            sharedContentState = rememberSharedContentState(key),
            animatedVisibilityScope = scope,
            boundsTransform = boundsTransform(byFinger),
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
    val byFinger = scope.isDrivenByFinger()
    return with(shared) {
        this@garageSharedBounds.sharedBounds(
            sharedContentState = rememberSharedContentState(key),
            animatedVisibilityScope = scope,
            enter = fadeIn(GarageMotion.standard<Float>().played(byFinger)),
            exit = fadeOut(GarageMotion.quick<Float>().played(byFinger)),
            boundsTransform = boundsTransform(byFinger),
            clipInOverlayDuringTransition = if (shape == null) ClipOfParent else OverlayClip(shape),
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
    val byFinger = scope.isDrivenByFinger()
    return with(shared) {
        this@garageSharedContainer.sharedBounds(
            sharedContentState = rememberSharedContentState(key),
            animatedVisibilityScope = scope,
            // Going back, the screen stays visible until it is nearly the size of the button.
            enter = fadeIn(if (isOpened) openingFade() else lateFade(byFinger)),
            exit = fadeOut(if (isOpened) lateFade(byFinger) else openingFade()),
            boundsTransform = boundsTransform(byFinger),
            resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(ContentScale.FillWidth, Alignment.TopCenter),
            clipInOverlayDuringTransition = NoClip,
        ).then(if (isOpened) Modifier.clipToContainer(scope, buttonRadius, byFinger) else Modifier)
    }
}

/** Not clipped by itself. Inside a [garageSharedRow] it stays under the same bars as the row. */
@OptIn(ExperimentalSharedTransitionApi::class)
private object ClipOfParent : SharedTransitionScope.OverlayClip {
    override fun getClipPath(
        sharedContentState: SharedTransitionScope.SharedContentState,
        bounds: Rect,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Path? = sharedContentState.parentSharedContentState?.clipPathInOverlay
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

private fun FiniteAnimationSpec<Float>.played(byFinger: Boolean) = if (byFinger) this else playedInFull(CLOSING_STALL)

/**
 * How the button turns into the opened screen. It leaves out stalls like the bounds and the clip do:
 * going back before the opening is over plays the opening backwards, and a fade that counts the stall
 * would only start once the small screen has stood in the button's place for as long as the stall was.
 * It is shorter than [containerTransition], so it can make up for more without making that longer. The
 * bounds need that: they only start once the screen is composed, however long it takes.
 */
internal fun openingFade(): FiniteAnimationSpec<Float> =
    GarageMotion.quick<Float>().playedInFull(CONTAINER_OPENING - GarageMotion.QUICK)

internal fun openingClip(): FiniteAnimationSpec<Float> = GarageMotion.moveSpring(0.001f).playedInFull(OPENING_STALL)

/** Under the finger the container shrinks evenly and is still large halfway, so it fades in the last fifth. */
internal fun lateFade(byFinger: Boolean): FiniteAnimationSpec<Float> =
    if (byFinger) {
        tween(FOLLOW_FINGER / 5, delayMillis = FOLLOW_FINGER * 4 / 5, easing = LinearEasing)
    } else {
        tween<Float>(GarageMotion.QUICK, delayMillis = GarageMotion.QUICK, easing = LinearEasing).playedInFull(CLOSING_STALL)
    }

/**
 * Clips the opened screen to its container: a circle at the size of the button, the whole screen at
 * the end. It clips the content itself, because the clip of the shared bounds is always one frame
 * late, which cuts off the edges of anything that grows.
 */
@Composable
private fun Modifier.clipToContainer(scope: AnimatedVisibilityScope, buttonRadius: Dp, byFinger: Boolean): Modifier {
    val progress by scope.transition.animateFloat(
        transitionSpec = {
            when {
                byFinger -> GarageMotion.followFinger()
                targetState == EnterExitState.Visible -> openingClip()
                else -> GarageMotion.moveSpring(0.001f).playedInFull(CLOSING_STALL)
            }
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
internal fun currentScreenScope(): AnimatedVisibilityScope? {
    val inner = LocalNavAnimatedContentScope.current
    val shell = LocalShellScope.current ?: return inner
    return shell.takeIf { inner.transition.targetState == EnterExitState.Visible }
}
