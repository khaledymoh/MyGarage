package com.almudier.mygarage.core.presentation.motion

import androidx.compose.animation.core.AnimationVector
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.AnimationVector2D
import androidx.compose.animation.core.AnimationVector4D
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.TwoWayConverter
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.VectorizedFiniteAnimationSpec
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.IntOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** The back gesture jumps to any point of a transition, forwards and backwards, and its length counts after release. */
class BackGestureSpecsTest {
    private val form = Rect(0f, 0f, 1080f, 2316f)
    private val button = Rect(870f, 2085f, 1038f, 2253f)
    private val card = Rect(42f, 252f, 1038f, 483f)
    private val row = Rect(42f, 1452f, 1038f, 1599f)
    private val rowFades = listOf(
        cardColorLeaves(byFinger = true),
        contentArrives(byFinger = true, isOpening = false),
        contentLeaves(byFinger = true, isOpening = false),
        pageLeaves(byFinger = true, isOpening = false),
        listReturns(byFinger = true),
    )

    @Test
    fun `a shared element is in the same place for the same finger position`() {
        assertSameInAnyOrder(boundsUnderFinger(), Rect.VectorConverter, form, button)
    }

    @Test
    fun `fades and the container's own animation don't depend on the way of the finger`() {
        assertSameInAnyOrder(lateFade(byFinger = true), Float.VectorConverter, 1f, 0f)
        assertSameInAnyOrder(GarageMotion.followFinger(), Float.VectorConverter, 1f, 0f)
        assertSameInAnyOrder(GarageMotion.followFinger(), IntOffset.VectorConverter, IntOffset(0, 100), IntOffset.Zero)
    }

    @Test
    fun `a shared element has moved as far as the finger`() {
        val spec = boundsUnderFinger().vectorize(Rect.VectorConverter)
        for (percent in 0..100 step 10) {
            val left = spec.valueAt(FOLLOW_FINGER * percent / 100, Rect.VectorConverter, form, button).left
            assertEquals(button.left * percent / 100, left, 0.5f)
        }
    }

    @Test
    fun `no animation under the finger is longer than the screen's`() {
        assertEquals(FOLLOW_FINGER, boundsUnderFinger().lengthMillis(Rect.VectorConverter, form, button))
        assertEquals(FOLLOW_FINGER, lateFade(byFinger = true).lengthMillis(Float.VectorConverter, 1f, 0f))
        assertTrue(FOLLOW_FINGER in 1..300)
        assertTrue(FOLLOW_FINGER <= SWIPE_BACK_DURATION)
    }

    @Test
    fun `the block of a row and its fades depend only on where the finger is`() {
        val bounds = rowBounds(byFinger = true, isOpening = false)
        assertSameInAnyOrder(bounds, Rect.VectorConverter, card, row)
        assertEquals(BLOCK_CLOSING, bounds.lengthMillis(Rect.VectorConverter, card, row))
        rowFades.forEach {
            assertSameInAnyOrder(it, Float.VectorConverter, 1f, 0f)
            assertTrue(it.lengthMillis(Float.VectorConverter, 1f, 0f) <= ROW_TRANSITION)
        }
        assertEquals(ROW_TRANSITION, rowFades.maxOf { it.lengthMillis(Float.VectorConverter, 1f, 0f) })
    }

    @Test
    fun `the block is nearly on its row in the middle of the swipe`() {
        val block = rowBounds(byFinger = true, isOpening = false).vectorize(Rect.VectorConverter)
        val left = row.top - block.valueAt(ROW_TRANSITION / 2, Rect.VectorConverter, card, row).top
        assertTrue("$left px left", left < (row.top - card.top) / 20)
    }

    @Test
    fun `the block is plain between its two places and keeps its colour until it lies on the row`() {
        val color = cardColorLeaves(byFinger = true).vectorize(Float.VectorConverter)
        val leaving = contentLeaves(byFinger = true, isOpening = false).vectorize(Float.VectorConverter)
        val arriving = contentArrives(byFinger = true, isOpening = false).vectorize(Float.VectorConverter)
        val block = rowBounds(byFinger = true, isOpening = false).vectorize(Rect.VectorConverter)
        (80..110 step 10).forEach {
            assertEquals(0f, leaving.valueAt(it, Float.VectorConverter, 1f, 0f))
            assertEquals(0f, arriving.valueAt(it, Float.VectorConverter, 0f, 1f))
        }
        assertEquals(1f, color.valueAt(BLOCK_LANDED, Float.VectorConverter, 1f, 0f))
        assertEquals(0f, color.valueAt(ROW_TRANSITION, Float.VectorConverter, 1f, 0f))
        val landed = block.valueAt(BLOCK_LANDED, Rect.VectorConverter, card, row)
        assertEquals(row.top, landed.top, 1f)
        assertEquals(row.bottom, landed.bottom, 1f)
    }

    @Test
    fun `playedInFull is unfit for the finger`() {
        val spec = GarageMotion.standard<Float>().playedInFull(CLOSING_STALL)
        assertEquals(GarageMotion.STANDARD + CLOSING_STALL, spec.lengthMillis(Float.VectorConverter, 0f, 1f))
        val vectorized = spec.vectorize(Float.VectorConverter)
        val before = vectorized.valueAt(100, Float.VectorConverter, 0f, 1f)
        vectorized.valueAt(300, Float.VectorConverter, 0f, 1f)
        assertNotEquals(before, vectorized.valueAt(100, Float.VectorConverter, 0f, 1f))
    }

    @Test
    fun `an animation that was given while the page opened is the one for the finger once the finger moves`() {
        var isByFinger = false
        val spec = ChosenAtStart({ isByFinger }, ::lateFade)
        assertEquals(lateFade(byFinger = false).lengthMillis(Float.VectorConverter, 1f, 0f), spec.lengthMillis(Float.VectorConverter, 1f, 0f))
        isByFinger = true
        assertEquals(FOLLOW_FINGER, spec.lengthMillis(Float.VectorConverter, 1f, 0f))
    }

    private fun boundsUnderFinger(): FiniteAnimationSpec<Rect> = boundsTransform(byFinger = true).createAnimationSpec(form, button)

    private fun <T, V : AnimationVector> assertSameInAnyOrder(
        spec: FiniteAnimationSpec<T>,
        converter: TwoWayConverter<T, V>,
        from: T,
        to: T,
    ) {
        val times = (0..FOLLOW_FINGER step 25).toList()
        val vectorized = spec.vectorize(converter)
        val forwards = times.associateWith { vectorized.valueAt(it, converter, from, to) }
        val jumping = times.reversed() + times.shuffled(Random(1))
        jumping.forEach { assertEquals("at $it ms", forwards[it], vectorized.valueAt(it, converter, from, to)) }
    }

    private fun <T, V : AnimationVector> VectorizedFiniteAnimationSpec<V>.valueAt(
        millis: Int,
        converter: TwoWayConverter<T, V>,
        from: T,
        to: T,
    ): T {
        val start = converter.convertToVector(from)
        return converter.convertFromVector(
            getValueFromNanos(millis * 1_000_000L, start, converter.convertToVector(to), converter.convertToVector(from).still()),
        )
    }

    private fun <T, V : AnimationVector> FiniteAnimationSpec<T>.lengthMillis(converter: TwoWayConverter<T, V>, from: T, to: T): Int =
        (vectorize(converter).getDurationNanos(
            converter.convertToVector(from),
            converter.convertToVector(to),
            converter.convertToVector(from).still(),
        ) / 1_000_000L).toInt()

    @Suppress("UNCHECKED_CAST")
    private fun <V : AnimationVector> V.still(): V = when (this) {
        is AnimationVector1D -> AnimationVector1D(0f)
        is AnimationVector2D -> AnimationVector2D(0f, 0f)
        is AnimationVector4D -> AnimationVector4D(0f, 0f, 0f, 0f)
        else -> error("Not used here: $this")
    } as V
}
