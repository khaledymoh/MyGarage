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
    fun `the card of a row and its fades depend only on where the finger is`() {
        assertSameInAnyOrder(rowBounds(byFinger = true, isOpening = false), Rect.VectorConverter, form, button)
        listOf(cardColorLeaves(byFinger = true), rowReturns(byFinger = true), pageLeaves(byFinger = true)).forEach {
            assertSameInAnyOrder(it, Float.VectorConverter, 1f, 0f)
            assertTrue(it.lengthMillis(Float.VectorConverter, 1f, 0f) <= FOLLOW_FINGER)
        }
        assertEquals(FOLLOW_FINGER, rowBounds(byFinger = true, isOpening = false).lengthMillis(Rect.VectorConverter, form, button))
    }

    @Test
    fun `the page fades early and the card keeps its colour until it is nearly there`() {
        val page = pageLeaves(byFinger = true).vectorize(Float.VectorConverter)
        val color = cardColorLeaves(byFinger = true).vectorize(Float.VectorConverter)
        assertEquals(0f, page.valueAt(FOLLOW_FINGER * 30 / 100, Float.VectorConverter, 1f, 0f))
        assertEquals(1f, color.valueAt(FOLLOW_FINGER * 90 / 100, Float.VectorConverter, 1f, 0f))
        assertEquals(0f, color.valueAt(FOLLOW_FINGER, Float.VectorConverter, 1f, 0f))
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
