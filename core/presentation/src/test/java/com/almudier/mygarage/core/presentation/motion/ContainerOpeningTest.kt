package com.almudier.mygarage.core.presentation.motion

import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.VectorizedFiniteAnimationSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val FRAME = 8

/** What a stalled frame counts for, however long it took. */
private const val LONGEST_STEP = 32
private const val TWO_FRAMES = 2 * 16
private val START = AnimationVector1D(0f)
private val END = AnimationVector1D(1f)

/** Going back while a container still opens plays the opening backwards, after a first frame that was slow. */
class ContainerOpeningTest {

    @Test
    fun `played backwards, the small screen turns into the button without standing still`() {
        for (stall in listOf(0, 100, 300, 480)) {
            val clip = goBack(openingClip(), stall, after = CONTAINER_OPENING)
            val fade = goBack(openingFade(), stall, after = CONTAINER_OPENING)
            val isSmall = clip.entries.first { it.value < 0.02f }.key
            val isGone = fade.entries.first { it.value < 0.02f }.key
            assertTrue("stall $stall: small at $isSmall ms, gone at $isGone ms", isSmall - isGone <= TWO_FRAMES)
        }
    }

    @Test
    fun `the fade waits for a first frame of 0,7 s and doesn't make the opening longer`() {
        val afterOneStep = GarageMotion.quick<Float>().vectorize(Float.VectorConverter).valueAt(LONGEST_STEP)
        val fade = openingFade().vectorize(Float.VectorConverter)
        fade.valueAt(0)
        assertEquals(afterOneStep, fade.valueAt(700), 0.001f)
        assertEquals(CONTAINER_OPENING, fade.lengthMillis())
    }

    @Test
    fun `going back moves at once, whenever the opening is interrupted`() {
        for (after in listOf(300, 500, 700, CONTAINER_OPENING)) {
            for (stall in listOf(0, 100, 300)) {
                val wayBack = goBack(openingClip(), stall, after)
                val starts = wayBack.entries.first { it.value < 0.95f * wayBack.values.first() }.key
                val arrives = wayBack.entries.first { it.value < 0.02f }.key
                assertTrue("after $after, stall $stall: starts at $starts ms", starts <= 100)
                assertTrue("after $after, stall $stall: arrives at $arrives ms", arrives <= 300)
            }
        }
    }

    @Test
    fun `an opening that goes on after all still ends where it should`() {
        val clip = openingClip().vectorize(Float.VectorConverter)
        (0..600 step FRAME).forEach { clip.valueAt(it) }
        (600 downTo 300 step FRAME).forEach { clip.valueAt(it) }
        val end = clip.lengthMillis()
        (300..end step FRAME).forEach { clip.valueAt(it) }
        assertEquals(1f, clip.valueAt(end), 0.01f)
    }

    /**
     * The values on the way back by milliseconds since Back, when that comes [after] so many milliseconds.
     * `NavDisplay` then runs through the same time again, from there to 0, with a plain `tween`.
     */
    private fun goBack(spec: FiniteAnimationSpec<Float>, stall: Int, after: Int): Map<Int, Float> {
        val animation = spec.vectorize(Float.VectorConverter)
        animation.valueAt(0)
        (stall..after step FRAME).forEach { animation.valueAt(it) }
        animation.valueAt(after)
        return (0..after step FRAME).associateWith {
            animation.valueAt((after * (1f - FastOutSlowInEasing.transform(it.toFloat() / after))).toInt())
        }
    }

    private fun VectorizedFiniteAnimationSpec<AnimationVector1D>.valueAt(millis: Int): Float =
        getValueFromNanos(millis * 1_000_000L, START, END, START).value

    private fun VectorizedFiniteAnimationSpec<AnimationVector1D>.lengthMillis(): Int =
        (getDurationNanos(START, END, START) / 1_000_000L).toInt()
}
