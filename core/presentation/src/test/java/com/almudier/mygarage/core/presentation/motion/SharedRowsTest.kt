package com.almudier.mygarage.core.presentation.motion

import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SharedRowsTest {
    private val rows = SharedRows()
    private val key = GarageSharedKey("container", "record")
    private val place = "2026-12-03"

    private fun showRow(top: Float = 1000f, place: Any = this.place, key: GarageSharedKey = this.key): SharedRows.RowInPlace =
        SharedRows.RowInPlace(place) { Rect(40f, top, 1040f, top + 100f) }.also { rows.rowShows(key, it) }

    private fun showBar(top: Float, bottom: Float, isAbove: Boolean): SharedRows.Bar =
        SharedRows.Bar(isAbove, bounds = { Rect(0f, top, 1080f, bottom) }).also { rows.barShows(it) }

    @Test
    fun `a page grows from its row and returns to it`() {
        val row = showRow()
        assertTrue(rows.opens(key))
        rows.rowLeaves(key, row)
        rows.cardShows(key, place)
        assertTrue(rows.returns(key))
    }

    @Test
    fun `asking again once the list has gone gives the same answer`() {
        val row = showRow()
        assertTrue(rows.opens(key))
        rows.rowLeaves(key, row)
        assertTrue(rows.opens(key))
    }

    @Test
    fun `a page that wasn't opened from a row leaves like any other`() {
        assertFalse(rows.opens(key))
        assertFalse(rows.returns(key))
    }

    @Test
    fun `a row that isn't laid out doesn't grow`() {
        rows.rowShows(key, SharedRows.RowInPlace(place) { null })
        assertFalse(rows.opens(key))
    }

    @Test
    fun `an item with another place now doesn't return`() {
        showRow()
        rows.opens(key)
        rows.cardShows(key, "2026-11-30")
        assertFalse(rows.returns(key))
    }

    @Test
    fun `a deleted item doesn't return`() {
        showRow()
        rows.opens(key)
        rows.cardShows(key, place = null)
        assertFalse(rows.returns(key))
    }

    @Test
    fun `only the row of the page returns`() {
        val other = GarageSharedKey("container", "other")
        showRow()
        showRow(top = 1200f, key = other)
        rows.opens(key)
        assertFalse(rows.returns(other))
    }

    @Test
    fun `the same item in a leaving tab doesn't take out the one that shows`() {
        val leaving = showRow()
        showRow(top = 500f)
        rows.rowLeaves(key, leaving)
        assertTrue(rows.opens(key))
    }

    @Test
    fun `a row takes part while a quarter of it is in sight`() {
        val bar = showBar(top = 1030f, bottom = 1200f, isAbove = false)
        showRow()
        assertTrue(rows.opens(key))
        rows.barLeaves(bar)
        showBar(top = 1020f, bottom = 1200f, isAbove = false)
        assertFalse(rows.opens(key))
        assertFalse(rows.returns(key))
    }

    @Test
    fun `a row under a header doesn't take part`() {
        showBar(top = 900f, bottom = 1080f, isAbove = true)
        showRow()
        assertFalse(rows.opens(key))
    }

    @Test
    fun `the header cuts the card only when it slides under it`() {
        assertEquals(0f, hiddenOnTheWay(covered = 60f, distance = 500f))
        assertEquals(20f, hiddenOnTheWay(covered = 60f, distance = 40f))
        assertEquals(60f, hiddenOnTheWay(covered = 60f, distance = 0f))
    }
}
