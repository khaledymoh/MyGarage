package com.almudier.mygarage.core.presentation.motion

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.toSize

/** The colour lies under the row, and both under the elements that travel inside them. */
private const val CARD_LAYER = -3f
private const val ROW_LAYER = -2f

/**
 * A row in a list that grows into the coloured [garageSharedCard] of the page it opens. Going back, the
 * card shrinks into it again. Use [rowOpens], [rowCloses] and [rowPredictiveBack] for the page's route,
 * as long as [SharedRows] says that the row takes part.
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
    val byFinger = scope.isDrivenByFinger()
    val takesPart = scope.takesPart(rows, key)
    return with(shared) {
        this@garageSharedRow
            .onPlaced { at.coordinates = it }
            .sharedBounds(
                sharedContentState = rememberSharedContentState(key, EnabledWhen(takesPart)),
                animatedVisibilityScope = scope,
                enter = fadeIn(rowReturns(byFinger)),
                exit = fadeOut(GarageMotion.quick<Float>().playedInFull()),
                boundsTransform = { _, _ -> rowBounds(byFinger, isOpening = scope.isLeaving()) },
                // Both are equally wide, so this doesn't scale. It keeps the row's own height and centres it.
                resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(ContentScale.FillWidth, Alignment.Center),
                zIndexInOverlay = ROW_LAYER,
                clipInOverlayDuringTransition = remember(rows, key) { UnderTheBars(rows, key) },
            )
    }
}

/**
 * The coloured card at the top of a page that a [garageSharedRow] opens. It draws the card itself.
 * Elements inside it that travel on their own go along; give everything else [garageCardText].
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
    val byFinger = scope.isDrivenByFinger()
    val takesPart = scope.takesPart(rows, key)
    return with(shared) {
        this@garageSharedCard
            .sharedBounds(
                sharedContentState = rememberSharedContentState(key, EnabledWhen(takesPart)),
                animatedVisibilityScope = scope,
                enter = fadeIn(GarageMotion.quick<Float>().playedInFull()),
                exit = fadeOut(cardColorLeaves(byFinger)),
                boundsTransform = { _, _ -> rowBounds(byFinger, isOpening = !scope.isLeaving()) },
                resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
                zIndexInOverlay = CARD_LAYER,
                clipInOverlayDuringTransition = remember(rows, key) { UnderTheBars(rows, key) },
            )
            .then(card)
            .skipToLookaheadSize()
    }
}

/** Text of a [garageSharedCard] that the row doesn't have: it makes room for the row's own. */
@Composable
fun Modifier.garageCardText(key: GarageSharedKey): Modifier {
    val rows = LocalSharedRows.current ?: return this
    val scope = currentScreenScope() ?: return this
    val byFinger = scope.isDrivenByFinger()
    if (!scope.takesPart(rows, key)) return this
    return with(scope) { this@garageCardText.animateEnterExit(enter = fadeIn(pageArrives()), exit = fadeOut(pageLeaves(byFinger))) }
}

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

/** The way of the card. Under the finger it is as even as the finger, from the first moment to the last. */
internal fun rowBounds(byFinger: Boolean, isOpening: Boolean): FiniteAnimationSpec<Rect> =
    if (byFinger) {
        GarageMotion.followFinger()
    } else {
        GarageMotion.moveSpring(Rect(1f, 1f, 1f, 1f)).playedInFull(if (isOpening) OPENING_STALL else CLOSING_STALL)
    }

/**
 * The card keeps its colour until it is nearly there, so it can be seen the whole way. Without it, the
 * row's text would be drawn over the text of the rows it passes.
 */
internal fun cardColorLeaves(byFinger: Boolean): FiniteAnimationSpec<Float> =
    partOfTheWayBack(byFinger, from = if (byFinger) 0.9f else 0.8f, to = 1f)

/** The row's own text comes back while the card still has its colour. */
internal fun rowReturns(byFinger: Boolean): FiniteAnimationSpec<Float> = partOfTheWayBack(byFinger, from = 0.45f, to = 0.75f)

/** Everything on the page but the card is gone early. */
internal fun pageLeaves(byFinger: Boolean): FiniteAnimationSpec<Float> = partOfTheWayBack(byFinger, from = 0f, to = 0.3f)

/** Around the growing card, once the list has faded. */
internal fun pageArrives(): FiniteAnimationSpec<Float> =
    tween<Float>(GarageMotion.STANDARD, delayMillis = GarageMotion.QUICK / 2, easing = LinearEasing).playedInFull()

private fun partOfTheWayBack(byFinger: Boolean, from: Float, to: Float): FiniteAnimationSpec<Float> {
    val way = if (byFinger) FOLLOW_FINGER else ROW_CLOSING
    val part = tween<Float>((way * (to - from)).toInt(), delayMillis = (way * from).toInt(), easing = LinearEasing)
    return if (byFinger) part else part.playedInFull(CLOSING_STALL)
}

/**
 * Longer than [GarageMotion.moveSpring] visibly moves: the card starts a frame or two after the fades,
 * and its colour may only leave once it lies on its row.
 */
private const val ROW_CLOSING = 380
