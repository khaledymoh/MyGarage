package com.almudier.mygarage.core.presentation.motion

import androidx.compose.animation.core.AnimationVector
import androidx.compose.animation.core.FastOutSlowInEasing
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
 * visibly ended. Going back in that time plays the transition backwards. [StallFreeClock] leaves out the
 * part that shows nothing, so animations that belong together must all be played in full, or none of
 * them: otherwise they come back at different times.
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
        motion.getVelocityFromNanos(clock.time(), initialValue, targetValue, initialVelocity)

    override fun getEndVelocity(initialValue: V, targetValue: V, initialVelocity: V): V =
        motion.getEndVelocity(initialValue, targetValue, initialVelocity)
}

/**
 * Turns play time into the animation's own time: each step forward counts for at most [longestStep], up to [maxStall]
 * less in all.
 *
 * `NavDisplay` plays an opening backwards when the user goes back before it is over, all of it, also the
 * time in which nothing moved, and it starts slowly. Backwards the own time therefore starts where the
 * movement had practically ended and runs at the speed of the phone's clock.
 */
internal class StallFreeClock(private val longestStep: Long, private val maxStall: Long) {
    private var last = 0L
    private var own = 0L
    private var turn: Turn? = null

    fun advanceTo(playTime: Long): Long {
        if (playTime < last) {
            val turn = turn ?: Turn(playTime = last, own = own.coerceAtMost(SEEN_UNTIL_NANOS)).also { turn = it }
            own = (turn.own - turn.timeSince(playTime)).coerceAtLeast(0L)
        } else if (playTime > last) {
            turn = null
            own = (own + (playTime - last).coerceAtMost(longestStep)).coerceAtLeast(playTime - maxStall)
        }
        last = playTime
        return own
    }

    fun time(): Long = own

    private class Turn(val playTime: Long, val own: Long) {
        /** `NavDisplay` takes as long for the way back as the way there took, on the curve of a plain `tween`. */
        fun timeSince(now: Long): Long = (playTime * timeAt(1f - now.toFloat() / playTime)).toLong()
    }
}

/** What an opening shows after this is too little to see. */
private const val SEEN_UNTIL_NANOS = 250_000_000L

/** When [FastOutSlowInEasing] has come [part] of the way, as a part of its length. */
private fun timeAt(part: Float): Float {
    var early = 0f
    var late = 1f
    repeat(EASING_STEPS) {
        val middle = (early + late) / 2
        if (FastOutSlowInEasing.transform(middle) < part) early = middle else late = middle
    }
    return (early + late) / 2
}

/** Halving the range this often is exact to a thousandth. */
private const val EASING_STEPS = 10
