package com.almudier.mygarage.core.presentation.motion

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SharedContainerTest {
    private val screen = Size(1080f, 2400f)
    private val button = Rect(870f, 2148f, 1038f, 2316f)
    private val buttons = listOf(
        button,
        // Right to left, in a corner, and on a wide screen in the middle.
        Rect(42f, 2148f, 210f, 2316f),
        Rect(912f, 2232f, 1080f, 2400f),
        Rect(456f, 1116f, 624f, 1284f),
    )
    private val way = (0..100).map { it / 100f }

    @Test
    fun `open, it is just large enough to hold the whole screen`() {
        val circle = openingCircle(1f, screen, button)
        val corners = listOf(Offset.Zero, Offset(1080f, 0f), Offset(0f, 2400f), Offset(1080f, 2400f))
        corners.forEach { assertEquals(circle.width / 2, (it - circle.center).getDistance(), 0.5f) }
    }

    @Test
    fun `closed, it is the button`() {
        buttons.forEach { assertEquals(it, openingCircle(0f, screen, it)) }
    }

    @Test
    fun `it is always round and only ever grows, so it covers the button all the way`() {
        buttons.forEach { button ->
            val circles = way.map { openingCircle(it, screen, button) }
            circles.forEach { assertEquals(it.width, it.height, 0.5f) }
            circles.zipWithNext { smaller, larger ->
                val moved = (larger.center - smaller.center).getDistance()
                assertTrue("$smaller to $larger", moved + smaller.width / 2 <= larger.width / 2 + 0.5f)
            }
        }
    }

    @Test
    fun `the travelling icon never leaves the circle`() {
        // The X at the left and, right to left, at the right.
        listOf(Offset(105f, 230f), Offset(975f, 230f)).forEach { close ->
            buttons.forEach { button ->
                way.forEach {
                    val circle = openingCircle(it, screen, button)
                    val icon = lerp(button.center, close, it)
                    assertTrue("at $it", (icon - circle.center).getDistance() <= circle.width / 2)
                }
            }
        }
    }

    @Test
    fun `the button's colour covers the screen at the button and is gone before half of the way`() {
        assertEquals(1f, buttonColorLeft(0f))
        assertEquals(0f, buttonColorLeft(0.5f))
        assertEquals(0f, buttonColorLeft(1f))
        way.map(::buttonColorLeft).zipWithNext { before, after -> assertTrue(after <= before) }
    }

    @Test
    fun `the icon has the colour of its button on most of the blue and that of the screen on a trace of it`() {
        listOf(1f, 0.7f).forEach { assertEquals(1f, iconColorLeft(it)) }
        listOf(0.3f, 0f).forEach { assertEquals(0f, iconColorLeft(it)) }
    }
}
