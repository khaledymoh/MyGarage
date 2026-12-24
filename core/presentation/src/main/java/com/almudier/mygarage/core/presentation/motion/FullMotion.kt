package com.almudier.mygarage.core.presentation.motion

import androidx.compose.animation.core.AnimationVector
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.TwoWayConverter
import androidx.compose.animation.core.VectorizedFiniteAnimationSpec

/** A frame that takes longer than this is a stall. The animation goes on as if it had taken this long. */
private const val LONGEST_STEP_NANOS = 32_000_000L

/**
 * How much stalled time an animation makes up for, in milliseconds. It is also how much longer it
 * counts as running. Short when going back: the screen that leaves is still on top for that time.
 */
internal const val OPENING_STALL = 500
internal const val CLOSING_STALL = 150

/**
 * The same animation, played in full when the screen it brings in is slow to build.
 *
 * A screen is composed in the first frame of its own transition. The animation clock goes on during
 * that frame, so a heavy screen would skip most of its entrance, or all of it. This doesn't count
 * that time. Use it for screen transitions only: they count as running for a moment after they have
 * visibly ended. Going back in that time plays the transition backwards, so animations that belong
 * together must all be played in full, or none of them: otherwise they come back at different times.
 *
 * Never use it under a finger. The clock remembers the time it was last asked for, so the predictive back
 * gesture, which jumps back and forth, would get a different value for the same point. The added time also
 * counts in the length of the gesture. Use [GarageMotion.followFinger] or a plain tween there.
 */
internal fun <T> FiniteAnimationSpec<T>.playedInFull(maxStall: Int = OPENING_STALL): FiniteAnimationSpec<T> =
    FullMotionSpec(this, maxStall)

private data class FullMotionSpec<T>(private val motion: FiniteAnimationSpec<T>, private val maxStall: Int) : FiniteAnimationSpec<T> {
    override fun <V : AnimationVector> vectorize(converter: TwoWayConverter<T, V>): VectorizedFiniteAnimationSpec<V> =
        VectorizedFullMotion(motion.vectorize(converter), maxStall * 1_000_000L)
}

private class VectorizedFullMotion<V : AnimationVector>(
    private val motion: VectorizedFiniteAnimationSpec<V>,
    private val maxStallNanos: Long,
) : VectorizedFiniteAnimationSpec<V> {
    private val clock = StallFreeClock(LONGEST_STEP_NANOS, maxStallNanos)

    override fun getDurationNanos(initialValue: V, targetValue: V, initialVelocity: V): Long =
        motion.getDurationNanos(initialValue, targetValue, initialVelocity) + maxStallNanos

    override fun getValueFromNanos(playTimeNanos: Long, initialValue: V, targetValue: V, initialVelocity: V): V =
        motion.getValueFromNanos(clock.advanceTo(playTimeNanos), initialValue, targetValue, initialVelocity)

    override fun getVelocityFromNanos(playTimeNanos: Long, initialValue: V, targetValue: V, initialVelocity: V): V =
        motion.getVelocityFromNanos(clock.timeAt(playTimeNanos), initialValue, targetValue, initialVelocity)

    override fun getEndVelocity(initialValue: V, targetValue: V, initialVelocity: V): V =
        motion.getEndVelocity(initialValue, targetValue, initialVelocity)
}

/** Turns play time into time without stalls: each step counts for at most [longestStep], up to [maxStall] in all. */
internal class StallFreeClock(private val longestStep: Long, private val maxStall: Long) {
    private var last = 0L
    private var stalled = 0L

    fun advanceTo(playTime: Long): Long {
        val step = playTime - last
        if (step > longestStep) stalled = (stalled + step - longestStep).coerceAtMost(maxStall)
        last = playTime
        return timeAt(playTime)
    }

    fun timeAt(playTime: Long): Long = (playTime - stalled).coerceAtLeast(0L)
}
