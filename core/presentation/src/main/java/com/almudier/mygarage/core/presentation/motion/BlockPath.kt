package com.almudier.mygarage.core.presentation.motion

import androidx.compose.animation.core.AnimationVector
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.TwoWayConverter
import androidx.compose.animation.core.VectorizedFiniteAnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.ui.geometry.Rect
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Moves a block along a curve instead of a straight line: its left and right edges follow [across], its
 * top and bottom edges [upright]. Create it with [acrossFirst] or [uprightFirst].
 *
 * It has a known length and depends only on the time it is asked for, so it is fit for the back gesture.
 */
internal class BlockPath private constructor(
    private val across: FiniteAnimationSpec<Rect>,
    private val upright: FiniteAnimationSpec<Rect>,
) : FiniteAnimationSpec<Rect> {
    override fun <V : AnimationVector> vectorize(converter: TwoWayConverter<Rect, V>): VectorizedFiniteAnimationSpec<V> =
        VectorizedBlockPath(converter, across.vectorize(converter), upright.vectorize(converter))

    companion object {
        private const val QUARTER_TURN = (PI / 2).toFloat()

        /** Sideways ahead of up and down, for opening. */
        fun acrossFirst(durationMs: Int, easing: Easing) =
            BlockPath(across = tween(durationMs, easing = ahead(easing)), upright = tween(durationMs, easing = behind(easing)))

        /** Up and down ahead of sideways, for going back: [acrossFirst] reversed. */
        fun uprightFirst(durationMs: Int, easing: Easing) =
            BlockPath(across = tween(durationMs, easing = behind(easing)), upright = tween(durationMs, easing = ahead(easing)))

        private fun ahead(easing: Easing) = Easing { sin(easing.transform(it) * QUARTER_TURN) }

        private fun behind(easing: Easing) = Easing { 1f - cos(easing.transform(it) * QUARTER_TURN) }
    }
}

private class VectorizedBlockPath<V : AnimationVector>(
    private val converter: TwoWayConverter<Rect, V>,
    private val across: VectorizedFiniteAnimationSpec<V>,
    private val upright: VectorizedFiniteAnimationSpec<V>,
) : VectorizedFiniteAnimationSpec<V> {
    override fun getDurationNanos(initialValue: V, targetValue: V, initialVelocity: V): Long =
        maxOf(
            across.getDurationNanos(initialValue, targetValue, initialVelocity),
            upright.getDurationNanos(initialValue, targetValue, initialVelocity),
        )

    override fun getValueFromNanos(playTimeNanos: Long, initialValue: V, targetValue: V, initialVelocity: V): V =
        join { getValueFromNanos(playTimeNanos, initialValue, targetValue, initialVelocity) }

    override fun getVelocityFromNanos(playTimeNanos: Long, initialValue: V, targetValue: V, initialVelocity: V): V =
        join { getVelocityFromNanos(playTimeNanos, initialValue, targetValue, initialVelocity) }

    private fun join(part: VectorizedFiniteAnimationSpec<V>.() -> V): V {
        val sides = converter.convertFromVector(across.part())
        val ends = converter.convertFromVector(upright.part())
        return converter.convertToVector(Rect(sides.left, ends.top, sides.right, ends.bottom))
    }
}
