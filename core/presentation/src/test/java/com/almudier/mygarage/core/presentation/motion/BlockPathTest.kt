package com.almudier.mygarage.core.presentation.motion

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.TargetBasedAnimation
import androidx.compose.animation.core.VectorConverter
import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BlockPathTest {
    private val row = Rect(left = 370f, top = 145f, right = 459f, bottom = 224f)
    private val card = Rect(left = 54f, top = 19f, right = 412f, bottom = 59f)
    private val easing = CubicBezierEasing(0.3f, 0.2f, 0.1f, 1f)
    private val opens = BlockPath.acrossFirst(300, easing)
    private val closes = BlockPath.uprightFirst(260, easing)

    @Test
    fun `starts and ends in its two places`() {
        assertEquals(row, frames(opens, row, card).first())
        assertEquals(card, frames(opens, row, card).last())
        assertEquals(card, frames(closes, card, row).first())
        assertEquals(row, frames(closes, card, row).last())
    }

    @Test
    fun `takes the time it is given`() {
        assertEquals(300L, move(opens, row, card).durationNanos / 1_000_000L)
        assertEquals(260L, move(closes, card, row).durationNanos / 1_000_000L)
    }

    @Test
    fun `never gets smaller or larger than its two places`() {
        (frames(opens, row, card) + frames(closes, card, row)).forEach {
            assertTrue("height ${it.height}", it.height in 39.9f..79.1f)
            assertTrue("width ${it.width}", it.width in 88.9f..358.1f)
        }
    }

    @Test
    fun `takes the same side of the straight line both ways`() {
        (frames(opens, row, card).drop(1).dropLast(1) + frames(closes, card, row).drop(1).dropLast(1)).forEach {
            val along = (row.left - it.left) / (row.left - card.left)
            val straight = row.top + (card.top - row.top) * along
            assertTrue("top ${it.top} on $straight", it.top >= straight - 0.1f)
        }
    }

    private fun move(spec: FiniteAnimationSpec<Rect>, from: Rect, to: Rect) =
        TargetBasedAnimation(spec, Rect.VectorConverter, from, to, Rect.Zero)

    private fun frames(spec: FiniteAnimationSpec<Rect>, from: Rect, to: Rect): List<Rect> {
        val move = move(spec, from, to)
        return (0..30).map { move.getValueFromNanos(move.durationNanos * it / 30) }
    }
}
