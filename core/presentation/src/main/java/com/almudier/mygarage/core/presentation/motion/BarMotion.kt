package com.almudier.mygarage.core.presentation.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

private const val BAR_MILLIS = 500
private const val BAR_STAGGER_MILLIS = 30
private const val CHART_MILLIS = 780

/**
 * Lengths of a chart's bars while they grow. Read it only in the draw phase: a frame then costs a
 * redraw, not a recomposition.
 */
@Stable
class BarMotion internal constructor(initial: List<Float>, private val groupSize: Int, play: Boolean) {
    private var from by mutableStateOf(if (play) List(initial.size) { 0f } else initial)
    private var to by mutableStateOf(initial)
    private val progress = Animatable(if (play) 0f else 1f)

    private val groups get() = (to.size + groupSize - 1) / groupSize

    /** Shrinks when there are many bars, so the whole chart stays under [CHART_MILLIS]. */
    private val stagger
        get() = if (groups <= 1) 0f else minOf(BAR_STAGGER_MILLIS.toFloat(), (CHART_MILLIS - BAR_MILLIS) / (groups - 1f))

    private val totalMillis get() = BAR_MILLIS + stagger * (groups - 1).coerceAtLeast(0)

    /** Current length of bar [index], in the unit of the lengths given to [rememberBarMotion]. */
    operator fun get(index: Int): Float {
        val target = to.getOrElse(index) { 0f }
        if (progress.value >= 1f) return target
        val start = from.getOrElse(index) { 0f }
        val elapsed = progress.value * totalMillis - (index / groupSize) * stagger
        return start + (target - start) * GarageMotion.EASE_OUT.transform((elapsed / BAR_MILLIS).coerceIn(0f, 1f))
    }

    internal suspend fun animateTo(lengths: List<Float>) {
        if (lengths != to) {
            from = List(lengths.size) { get(it) }
            to = lengths
            progress.snapTo(0f)
        }
        progress.animateTo(1f, tween(totalMillis.toInt(), easing = LinearEasing))
    }
}

/**
 * Grows bars from zero to [lengths] when [play] is true, each group a little after the one before,
 * and moves them from the old length to the new one when [lengths] changes later.
 *
 * @param groupSize how many consecutive lengths belong to one column and move together.
 */
@Composable
fun rememberBarMotion(lengths: List<Float>, play: Boolean, groupSize: Int = 1): BarMotion {
    val motion = remember(groupSize) { BarMotion(lengths, groupSize.coerceAtLeast(1), play) }

    LaunchedEffect(motion, lengths) { motion.animateTo(lengths) }

    return motion
}
