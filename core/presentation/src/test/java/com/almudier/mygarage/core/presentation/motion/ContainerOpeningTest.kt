package com.almudier.mygarage.core.presentation.motion

import androidx.compose.animation.core.AnimationVector1D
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
            val clip = playBackwards(openingClip(), stall)
            val fade = playBackwards(openingFade(), stall)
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

    /** The values on the way back, by play time, from the latest to 0. */
    private fun playBackwards(spec: FiniteAnimationSpec<Float>, stall: Int): Map<Int, Float> {
        val animation = spec.vectorize(Float.VectorConverter)
        animation.valueAt(0)
        val times = (stall..animation.lengthMillis() step FRAME).toList()
        times.forEach { animation.valueAt(it) }
        return (times.reversed() + (stall downTo 0 step FRAME)).associateWith { animation.valueAt(it) }
    }

    private fun VectorizedFiniteAnimationSpec<AnimationVector1D>.valueAt(millis: Int): Float =
        getValueFromNanos(millis * 1_000_000L, START, END, START).value

    private fun VectorizedFiniteAnimationSpec<AnimationVector1D>.lengthMillis(): Int =
        (getDurationNanos(START, END, START) / 1_000_000L).toInt()
}
