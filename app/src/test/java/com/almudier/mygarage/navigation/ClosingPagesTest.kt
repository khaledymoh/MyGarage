package com.almudier.mygarage.navigation

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClosingPagesTest {

    @Test
    fun `closing one or more pages is a way back`() {
        assertTrue(isWayBack(from = listOf("home", "form"), to = listOf("home")))
        assertTrue(isWayBack(from = listOf("home", "record", "form"), to = listOf("home", "record")))
        assertTrue(isWayBack(from = listOf("home", "record", "form"), to = listOf("home")))
    }

    @Test
    fun `opening a page is no way back`() {
        assertFalse(isWayBack(from = listOf("home"), to = listOf("home", "form")))
    }

    @Test
    fun `replacing pages is no way back`() {
        assertFalse(isWayBack(from = listOf("home", "form"), to = listOf("sign-in")))
        assertFalse(isWayBack(from = listOf("home", "form"), to = listOf("home", "record")))
        assertFalse(isWayBack(from = listOf("home", "record", "form"), to = listOf("home", "profile")))
    }

    @Test
    fun `staying on the same page is no way back`() {
        assertFalse(isWayBack(from = listOf("home"), to = listOf("home")))
    }
}
