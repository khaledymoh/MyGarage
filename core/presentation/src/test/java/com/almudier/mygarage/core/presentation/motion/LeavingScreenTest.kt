package com.almudier.mygarage.core.presentation.motion

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Test

private const val TIMEOUT = 300L
private const val SLOP = 100f

class LeavingScreenTest {
    private val taps = Taps().apply { last = Tap(1_000, Offset(70f, 142f), screen = "form") }

    @Test
    fun `the second tap of a double tap is dropped once the first one closed the screen`() {
        assertEquals(true, isDropped(Tap(1_120, Offset(75f, 140f), screen = "dash")))
    }

    @Test
    fun `a double tap on a screen that stays is not touched`() {
        assertEquals(false, isDropped(Tap(1_120, Offset(75f, 140f), screen = "form")))
    }

    @Test
    fun `another control on the new screen works at once`() {
        assertEquals(false, isDropped(Tap(1_120, Offset(954f, 2_232f), screen = "dash")))
    }

    @Test
    fun `the same place works again after the time of a double tap`() {
        assertEquals(false, isDropped(Tap(1_300, Offset(70f, 142f), screen = "dash")))
    }

    private fun isDropped(tap: Tap) = taps.isRepeatedOnAnotherScreen(tap, TIMEOUT, SLOP)
}
