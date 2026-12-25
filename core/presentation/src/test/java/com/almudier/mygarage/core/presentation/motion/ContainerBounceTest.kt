package com.almudier.mygarage.core.presentation.motion

import org.junit.Assert.assertEquals
import org.junit.Test

class ContainerBounceTest {
    private val moments = BounceMoments()
    private val bounces = mutableListOf<Bounce>()

    @Test
    fun `the X bounces once when the screen has opened and the button once when it has closed`() {
        move(0f, 0.3f, 0.9f, 0.99f, 1f, 1f)
        assertEquals(listOf(Bounce.CLOSE_ICON), bounces)
        move(1f, 0.6f, 0.1f, 0.01f, 0.001f, 0f, null)
        assertEquals(listOf(Bounce.CLOSE_ICON, Bounce.BUTTON), bounces)
    }

    @Test
    fun `a spring that swings around its end bounces nothing again`() {
        move(0f, 0.5f, 1f, 0.9999f, 1f, 0.9999f, 1f)
        assertEquals(listOf(Bounce.CLOSE_ICON), bounces)
        move(0.5f, 0.001f, 0f, 0.001f, 0f)
        assertEquals(listOf(Bounce.CLOSE_ICON, Bounce.BUTTON), bounces)
    }

    @Test
    fun `a screen that is simply there bounces nothing`() {
        move(1f, 1f, null)
        move(null, null, 1f)
        assertEquals(emptyList<Bounce>(), bounces)
    }

    @Test
    fun `going back while it opens bounces only on landing`() {
        move(0f, 0.3f, 0.6f, 0.4f, 0.01f, 0f)
        assertEquals(listOf(Bounce.BUTTON), bounces)
    }

    @Test
    fun `opening again on the way back bounces only the X`() {
        move(1f, 0.5f, 0.2f, 0.5f, 1f)
        assertEquals(listOf(Bounce.CLOSE_ICON), bounces)
    }

    @Test
    fun `a swipe that is let go bounces on landing`() {
        move(1f)
        move(0.9f, 0.4f, finger = Finger.HOLDS)
        assertEquals(emptyList<Bounce>(), bounces)
        move(0.2f, 0f, finger = Finger.LET_GO)
        move(0f, null)
        assertEquals(listOf(Bounce.BUTTON), bounces)
    }

    @Test
    fun `a cancelled swipe bounces nothing, however far it went and whenever it began`() {
        move(1f)
        move(0.5f, 0.01f, 0f, finger = Finger.HOLDS)
        move(0f, 0.4f, 1f)
        move(null)
        move(0f, 0.5f)
        move(0.8f, 0.7f, finger = Finger.HOLDS)
        move(0.7f, 0.9f, 1f)
        assertEquals(emptyList<Bounce>(), bounces)
    }

    @Test
    fun `it lands also when the last frames are missing`() {
        move(1f, 0.4f, null)
        assertEquals(listOf(Bounce.BUTTON), bounces)
    }

    @Test
    fun `the circle has the scale of its button at first and none of it once it is large`() {
        assertEquals(0.9f, circleScale(0f, 0.9f))
        assertEquals(1f, circleScale(0.15f, 0.9f))
        assertEquals(1f, circleScale(1f, 0.9f))
        assertEquals(1f, circleScale(0.05f, 1f))
    }

    private fun move(vararg places: Float?, finger: Finger = Finger.NONE) {
        places.forEach { place -> moments.next(place, finger)?.let(bounces::add) }
    }
}
