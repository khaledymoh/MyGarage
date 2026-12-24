package com.almudier.mygarage.core.presentation.motion

import org.junit.Assert.assertEquals
import org.junit.Test

class SwipeBackTest {

    @Test
    fun `the page goes on at the pace it would have had without the finger`() {
        assertEquals(FOLLOW_FINGER, restOfTheWay(0f))
        assertEquals(FOLLOW_FINGER / 2, restOfTheWay(0.5f))
        assertEquals(0, restOfTheWay(1f))
    }
}
