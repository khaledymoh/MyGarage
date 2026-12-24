package com.almudier.mygarage.core.data.maintenance

import com.almudier.mygarage.core.domain.vehicle.MaintenanceRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class KnownRecordsTest {
    private val oil = MaintenanceRecord("oil", "car", "2026-10-16", 98000, "Bavaria", 35.0, items = emptyList())
    private val tires = oil.copy(id = "tires")
    private val known = KnownRecords("user").withAll("car", listOf(oil, tires))

    @Test
    fun `finds a record of its car only`() {
        assertEquals(oil, known.get("car", "oil"))
        assertNull(known.get("other car", "oil"))
    }

    @Test
    fun `a changed record replaces the old one and a deleted one is gone`() {
        val changed = oil.copy(workshop = "Garage")
        assertEquals(changed, known.with("car", "oil", changed).get("car", "oil"))
        val without = known.with("car", "oil", null)
        assertNull(without.get("car", "oil"))
        assertEquals(tires, without.get("car", "tires"))
    }

    @Test
    fun `another user never sees them`() {
        assertEquals(oil, known.of("user").get("car", "oil"))
        assertNull(known.of("someone else").get("car", "oil"))
    }
}
