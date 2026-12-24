package com.almudier.mygarage.core.presentation.motion

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.toSize

/** The colour lies under the row's content. */
private const val CARD_LAYER = -3f
private const val ROW_LAYER = -2f

/** How long it all takes: opening, and going back with the landing of the colour. */
internal const val ROW_TRANSITION = 300
internal const val BLOCK_CLOSING = 260

/** What is left of [BLOCK_CLOSING] moves the block less than a pixel up or down. */
internal const val BLOCK_LANDED = 200
private const val PAGE_OUT = 110
private const val PAGE_IN = 220
private const val LIST_IN_DELAY = 50
private const val CONTENT_OUT = 80
private const val END_IN = 150
private const val END_OUT = 60

private val BLOCK_EASING = CubicBezierEasing(0.3f, 0.2f, 0.1f, 1f)
private val BLOCK_OPENS = BlockPath.acrossFirst(ROW_TRANSITION, BLOCK_EASING)
private val BLOCK_CLOSES = BlockPath.uprightFirst(BLOCK_CLOSING, BLOCK_EASING)

/**
 * A row in a list that turns into the coloured [garageSharedCard] of the page it opens, and back again. On
 * the way it is a plain block of the card's colour: the content of the place it leaves is gone at once,
 * and the content of the place it reaches comes in as it arrives.
 *
 * Use [rowOpens], [rowCloses] and [rowPredictiveBack] for the page's route, as long as [SharedRows] says
 * that the row takes part.
 *
 * @param place what decides where the row stands in its list, such as its date. When the page shows
 * another one, the row may have moved out of sight and the page leaves without it.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.garageSharedRow(key: GarageSharedKey, place: Any): Modifier {
    val shared = LocalSharedTransitionScope.current ?: return this
    val rows = LocalSharedRows.current ?: return this
    val scope = currentScreenScope() ?: return this
    val at = remember { PlaceOnScreen() }

    DisposableEffect(rows, key, place) {
        val row = SharedRows.RowInPlace(place, at::bounds)
        rows.rowShows(key, row)
        onDispose { rows.rowLeaves(key, row) }
    }

    val swipeBack = LocalSwipeBack.current
    val byFinger = scope.isDrivenByFinger()
    val takesPart = scope.takesPart(rows, key)
    val isSeen = scope.contentIsSeen(byFinger, takesPart, isOpening = scope.isLeaving())

    return with(shared) {
        val state = rememberSharedContentState(key, EnabledWhen(takesPart))
        this@garageSharedRow
            .onPlaced { at.coordinates = it }
            .sharedBounds(
                sharedContentState = state,
                animatedVisibilityScope = scope,
                enter = fadeIn(remember(swipeBack) { ChosenAtStart(swipeBack) { endArrives(it, isOpening = false) } }),
                exit = fadeOut(rowLeaves()),
                boundsTransform = { _, _ -> ChosenAtStart(swipeBack) { rowBounds(it, isOpening = scope.isLeaving()) } },
                resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
                zIndexInOverlay = ROW_LAYER,
                clipInOverlayDuringTransition = remember(rows, key) { UnderTheBars(rows, key) },
            )
            .graphicsLayer { alpha = if (state.isMatchFound) isSeen.value else 1f }
            .skipToLookaheadSize()
    }
}

/**
 * The coloured card at the top of a page that a [garageSharedRow] opens. It draws the card itself, and
 * what it holds fades as a whole.
 *
 * @param place the `place` of the row as it is now, or null when the item is gone.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.garageSharedCard(key: GarageSharedKey, place: Any?, color: Color, shape: Shape): Modifier {
    val card = Modifier.clip(shape).background(color)
    val shared = LocalSharedTransitionScope.current ?: return then(card)
    val rows = LocalSharedRows.current ?: return then(card)
    val scope = currentScreenScope() ?: return then(card)

    SideEffect { rows.cardShows(key, place) }
    DisposableEffect(rows, key) { onDispose { rows.cardLeaves(key) } }

    val swipeBack = LocalSwipeBack.current
    val byFinger = scope.isDrivenByFinger()
    val takesPart = scope.takesPart(rows, key)
    val isSeen = scope.contentIsSeen(byFinger, takesPart, isOpening = !scope.isLeaving())

    return with(shared) {
        val state = rememberSharedContentState(key, EnabledWhen(takesPart))
        this@garageSharedCard
            .sharedBounds(
                sharedContentState = state,
                animatedVisibilityScope = scope,
                enter = fadeIn(endArrives(byFinger, isOpening = true)),
                exit = fadeOut(remember(swipeBack) { ChosenAtStart(swipeBack, ::cardColorLeaves) }),
                boundsTransform = { _, _ -> ChosenAtStart(swipeBack) { rowBounds(it, isOpening = !scope.isLeaving()) } },
                resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
                zIndexInOverlay = CARD_LAYER,
                clipInOverlayDuringTransition = remember(rows, key) { UnderTheBars(rows, key) },
            )
            .then(card)
            .graphicsLayer { alpha = if (state.isMatchFound) isSeen.value else 1f }
            .skipToLookaheadSize()
    }
}

/** How much of the content of a row or card shows. Between the two places neither does. */
@Composable
private fun AnimatedVisibilityScope.contentIsSeen(byFinger: Boolean, takesPart: Boolean, isOpening: Boolean): State<Float> =
    transition.animateFloat(
        transitionSpec = {
            when {
                !takesPart -> snap()
                targetState == EnterExitState.Visible -> contentArrives(byFinger, isOpening)
                else -> contentLeaves(byFinger, isOpening)
            }
        },
        label = "rowContent",
    ) { if (it == EnterExitState.Visible) 1f else 0f }

/** Something a [garageSharedRow] scrolls under, such as a floating bar of this [shape]. A row lands under it, not over it. */
@Composable
fun Modifier.coversSharedRows(shape: Shape): Modifier {
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current

    return registerBar { at ->
        SharedRows.Bar(isAbove = false, at::bounds) {
            at.bounds()?.let { bounds ->
                Path().apply {
                    addOutline(shape.createOutline(bounds.size, layoutDirection, density))
                    translate(bounds.topLeft)
                }
            }
        }
    }
}

/** Like [coversSharedRows], for a header that stays at the top while the rows go under it. */
@Composable
fun Modifier.headsSharedRows(): Modifier = registerBar { at -> SharedRows.Bar(isAbove = true, at::bounds) }

@Composable
private fun Modifier.registerBar(create: (PlaceOnScreen) -> SharedRows.Bar): Modifier {
    val rows = LocalSharedRows.current ?: return this
    val at = remember { PlaceOnScreen() }

    DisposableEffect(rows) {
        val bar = create(at)
        rows.barShows(bar)
        onDispose { rows.barLeaves(bar) }
    }

    return onPlaced { at.coordinates = it }
}

/** Decided once per transition, like the page's own animation: a cancelled gesture must not switch halfway. */
@Composable
private fun AnimatedVisibilityScope.takesPart(rows: SharedRows, key: GarageSharedKey): Boolean =
    remember(rows, key, transition.currentState, transition.targetState) { rows.returns(key) }

private fun AnimatedVisibilityScope.isLeaving(): Boolean = transition.targetState != EnterExitState.Visible

private class PlaceOnScreen {
    var coordinates: LayoutCoordinates? = null

    fun bounds(): Rect? = coordinates?.takeIf { it.isAttached }?.let { Rect(it.positionInRoot(), it.size.toSize()) }
}

@OptIn(ExperimentalSharedTransitionApi::class)
private data class EnabledWhen(private val takesPart: Boolean) : SharedTransitionScope.SharedContentConfig {
    override val SharedTransitionScope.SharedContentState.isEnabled: Boolean get() = takesPart
}

@OptIn(ExperimentalSharedTransitionApi::class)
private class UnderTheBars(private val rows: SharedRows, private val key: GarageSharedKey) : SharedTransitionScope.OverlayClip {
    override fun getClipPath(
        sharedContentState: SharedTransitionScope.SharedContentState,
        bounds: Rect,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Path? = rows.visiblePartOf(key, bounds)
}

/** The way of the block: quick at first and soft at the end, also under the finger. */
internal fun rowBounds(byFinger: Boolean, isOpening: Boolean): FiniteAnimationSpec<Rect> =
    (if (isOpening) BLOCK_OPENS else BLOCK_CLOSES).played(byFinger, isOpening)

/** The row, or the card with its colour, where the block starts. */
private fun endArrives(byFinger: Boolean, isOpening: Boolean): FiniteAnimationSpec<Float> =
    tween<Float>(END_IN).played(byFinger, isOpening)

/** After its content, which fades on its own. The row has no colour to lose. */
private fun rowLeaves(): FiniteAnimationSpec<Float> =
    tween<Float>(END_OUT, delayMillis = END_IN).played(byFinger = false, isOpening = true)

/** A row isn't coloured, so the block loses its colour once it lies there, under the row's content. */
internal fun cardColorLeaves(byFinger: Boolean): FiniteAnimationSpec<Float> =
    tween<Float>(ROW_TRANSITION - BLOCK_LANDED, delayMillis = BLOCK_LANDED, easing = LinearEasing).played(byFinger, isOpening = false)

internal fun contentArrives(byFinger: Boolean, isOpening: Boolean): FiniteAnimationSpec<Float> =
    tween<Float>(ROW_TRANSITION - PAGE_OUT, delayMillis = PAGE_OUT, easing = LinearOutSlowInEasing).played(byFinger, isOpening)

internal fun contentLeaves(byFinger: Boolean, isOpening: Boolean): FiniteAnimationSpec<Float> =
    tween<Float>(CONTENT_OUT, easing = FastOutLinearInEasing).played(byFinger, isOpening)

/** The list when a record opens, and the page around the card when it closes. */
internal fun pageLeaves(byFinger: Boolean, isOpening: Boolean): FiniteAnimationSpec<Float> =
    tween<Float>(PAGE_OUT, easing = FastOutLinearInEasing).played(byFinger, isOpening)

/** Around the growing card, once the list has faded. */
internal fun pageArrives(): FiniteAnimationSpec<Float> =
    tween<Float>(PAGE_IN, delayMillis = PAGE_OUT, easing = LinearOutSlowInEasing).played(byFinger = false, isOpening = true)

/** The short way up that goes with [pageArrives]. */
internal fun pageRises(): FiniteAnimationSpec<IntOffset> =
    tween<IntOffset>(ROW_TRANSITION - PAGE_OUT, delayMillis = PAGE_OUT, easing = BLOCK_EASING).played(byFinger = false, isOpening = true)

/** The list under the leaving page. */
internal fun listReturns(byFinger: Boolean): FiniteAnimationSpec<Float> =
    tween<Float>(PAGE_IN, delayMillis = LIST_IN_DELAY, easing = LinearOutSlowInEasing).played(byFinger, isOpening = false)

private fun <T> FiniteAnimationSpec<T>.played(byFinger: Boolean, isOpening: Boolean): FiniteAnimationSpec<T> =
    if (byFinger) this else playedInFull(if (isOpening) OPENING_STALL else CLOSING_STALL)
