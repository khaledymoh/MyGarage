package com.almudier.mygarage.core.presentation.motion

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.geometry.lerp as lerpOffset
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.util.lerp
import com.almudier.mygarage.core.presentation.components.icons.GarageIcons
import com.almudier.mygarage.core.presentation.components.icons.drawAddBecomingClose
import com.almudier.mygarage.core.presentation.theme.GarageDesignTheme

/** The part of the way on which the colour of the button gives way to the screen. */
private const val COLOR_LEAVES_FROM = 0.05f
private const val COLOR_LEFT_AT = 0.4f

/** Where the parts of a button and of the screen it opens are. The two are rarely composed at the same time. */
internal class SharedContainer {
    val button = PlaceInRoot()
    val buttonIcon = PlaceInRoot()
    val closeIcon = PlaceInRoot()

    /** The button is pressed or bounces. Its circle has the same scale as long as it is about as small. */
    val buttonScale = Animatable(1f)
    val closeIconScale = Animatable(1f)

    /** 0 at the size of the button, 1 at the size of the screen, null while there is no screen. */
    val progress = mutableStateOf<State<Float>?>(null)
}

/** Remembers the last place of something that has left. */
internal class PlaceInRoot {
    var coordinates: LayoutCoordinates? = null

    /** Without a scale of the element itself, such as [pressScale]. Null as long as it never was placed. */
    var bounds: Rect? = null
        get() {
            val now = coordinates?.takeIf { it.isAttached } ?: return field
            val center = now.localToRoot(now.size.toSize().center)
            field = Rect(center - now.size.toSize().center, now.size.toSize())
            return field
        }
        private set
}

internal class SharedContainers {
    private val all = mutableMapOf<GarageSharedKey, SharedContainer>()

    operator fun get(key: GarageSharedKey): SharedContainer = all.getOrPut(key) { SharedContainer() }
}

internal val LocalSharedContainers = compositionLocalOf { SharedContainers() }

/**
 * The round button that opens a [garageSharedContainer]. It stays where it is: the circle grows out of it and lies
 * over it until it has closed again. It gives under a tap and bounces once when the circle lands on it.
 *
 * @param interactions of the button. This takes the place of [pressScale].
 */
@Composable
fun Modifier.garageContainerButton(key: GarageSharedKey, interactions: InteractionSource): Modifier {
    val container = LocalSharedContainers.current[key]

    BouncesWith(container, Bounce.BUTTON, container.buttonScale)
    GivesUnder(interactions, container.buttonScale)

    return this
        .onPlaced { container.button.coordinates = it }
        .graphicsLayer {
            scaleX = container.buttonScale.value
            scaleY = container.buttonScale.value
        }
}

/**
 * The [GarageIcons.Add] of a [garageContainerButton] or the [GarageIcons.Close] of the screen it opens: on the way, the one
 * travels to the place of the other and turns into it. The X bounces a little when it arrives.
 *
 * @param isOpened true on the screen, false on the button.
 */
@Composable
fun Modifier.garageContainerIcon(key: GarageSharedKey, isOpened: Boolean): Modifier {
    val container = LocalSharedContainers.current[key]
    if (!isOpened) return onPlaced { container.buttonIcon.coordinates = it }

    return this
        .onPlaced { container.closeIcon.coordinates = it }
        .drawWithContent {
            // The travelling one is drawn instead, unless there is no button it could come from.
            val isTravelling = (container.progress.value?.value ?: 1f) < 1f && container.button.bounds != null
            if (!isTravelling) scale(container.closeIconScale.value) { this@drawWithContent.drawContent() }
        }
}

/**
 * The whole screen a round button opens. The button turns into it: a circle grows out of the button until it covers the
 * screen, the button's colour gives way to the screen and its + becomes the X. Going back plays the same backwards.
 *
 * Use [garageContainerButton] on the button and [garageContainerIcon] on both icons with the same [key], and
 * [containerTransition] for the screen's route so the screen below stays still. The screen needs a background of its own.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.garageSharedContainer(key: GarageSharedKey): Modifier {
    val shared = LocalSharedTransitionScope.current ?: return this
    val scope = currentScreenScope() ?: return this
    val container = LocalSharedContainers.current[key]
    val progress = scope.containerProgress()
    val colors = GarageDesignTheme.colors
    val picture = rememberGraphicsLayer()
    val place = remember { PlaceInRoot() }

    DisposableEffect(container, progress) {
        container.progress.value = progress
        onDispose { if (container.progress.value === progress) container.progress.value = null }
    }

    BouncesWith(container, Bounce.CLOSE_ICON, container.closeIconScale)

    return with(shared) {
        this@garageSharedContainer
            .onPlaced { place.coordinates = it }
            // After closing and opening again quickly the screen can lie below the one with the button.
            .renderInSharedTransitionScopeOverlay(renderInOverlay = { progress.value < 1f })
            .drawWithContent {
                val now = progress.value.coerceIn(0f, 1f)
                val origin = place.bounds?.topLeft ?: Offset.Zero
                val button = container.button.bounds?.translate(-origin)
                if (now == 1f || button == null) {
                    drawContent()
                    return@drawWithContent
                }
                // Only the button itself is left, and it can be pressed again already.
                if (now == 0f) return@drawWithContent

                val scale = circleScale(now, container.buttonScale.value)
                val circle = openingCircle(now, size, button).scaled(scale)
                picture.record { this@drawWithContent.drawContent() }
                picture.clip = true
                picture.setRoundRectOutline(circle.topLeft, circle.size, circle.width / 2)
                drawLayer(picture)

                val color = buttonColorLeft(now)
                drawCircle(colors.primary, circle.width / 2, circle.center, alpha = color)

                val add = container.buttonIcon.bounds
                val close = container.closeIcon.bounds?.translate(-origin)
                if (add != null && close != null) {
                    drawAddBecomingClose(
                        progress = now,
                        // Scaled with the circle, from its middle.
                        center = lerpOffset(circle.center, lerpOffset(button.center, close.center, now), scale),
                        iconSize = lerp(add.width, close.width, now) * scale * container.closeIconScale.value,
                        color = lerpColor(colors.text, colors.onPrimary, iconColorLeft(color)),
                    )
                }
            }
    }
}

/**
 * The circle a screen of the size [screen] is seen through on its way out of [button] and back. At a [progress] of 0 it is
 * the button, at 1 it just holds the whole screen.
 *
 * @param button in the coordinates of the screen.
 */
internal fun openingCircle(progress: Float, screen: Size, button: Rect): Rect {
    val radius = lerp(button.width / 2, Offset(screen.width, screen.height).getDistance() / 2, progress)
    return Rect(lerpOffset(button.center, screen.center, progress), radius)
}

private fun Rect.scaled(scale: Float): Rect = Rect(center, width / 2 * scale)

/** How much of the button's colour still lies over the screen, from 1 to 0. */
internal fun buttonColorLeft(progress: Float): Float =
    1f - ((progress - COLOR_LEAVES_FROM) / (COLOR_LEFT_AT - COLOR_LEAVES_FROM)).coerceIn(0f, 1f)

/** How much of its own colour on the button the icon keeps. It changes quickly halfway, or it would be hard to see. */
internal fun iconColorLeft(buttonColorLeft: Float): Float = ((buttonColorLeft - 0.4f) / 0.2f).coerceIn(0f, 1f)

internal fun containerOpens(): FiniteAnimationSpec<Float> = GarageMotion.moveSpring(0.001f).playedInFull(OPENING_STALL)

private fun containerCloses(): FiniteAnimationSpec<Float> = GarageMotion.moveSpring(0.001f).playedInFull(CLOSING_STALL)

/** How far the container is open: 0 at the size of the button, 1 at the size of the screen. */
@Composable
private fun AnimatedVisibilityScope.containerProgress(): State<Float> {
    val byFinger = isDrivenByFinger()

    return transition.animateFloat(
        transitionSpec = {
            when {
                byFinger -> GarageMotion.followFinger()
                targetState == EnterExitState.Visible -> containerOpens()
                else -> containerCloses()
            }
        },
        label = "container",
    ) { if (it == EnterExitState.Visible) 1f else 0f }
}
