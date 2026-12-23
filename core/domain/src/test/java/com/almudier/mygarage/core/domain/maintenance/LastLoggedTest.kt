package com.almudier.mygarage.core.domain.maintenance

import com.almudier.mygarage.core.domain.vehicle.MaintenanceItem
import com.almudier.mygarage.core.domain.vehicle.MaintenanceRecord
import com.almudier.mygarage.core.domain.vehicle.RecordType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LastLoggedTest {

    private fun record(
        date: String,
        place: String,
        vararg items: MaintenanceItem,
        type: RecordType = RecordType.Detailing,
    ) = MaintenanceRecord(id = date + place, vehicleId = "v", date = date, mileage = 0, workshop = place, items = items.toList(), type = type)

    private fun lastWash(vararg records: MaintenanceRecord) = lastDetailing(records.toList(), "Car wash")

    @Test
    fun `the newest wins, whatever the order of the list`() {
        val older = record("2026-09-06", "Old", MaintenanceItem("Car wash", 17.0))
        val newest = record("2026-10-12", "Shine", MaintenanceItem("Car wash", 5.0))
        val noDate = record("", "Undated", MaintenanceItem("Car wash", 9.0))
        assertEquals(LastLogged(5.0, "Shine"), lastWash(noDate, older, newest))
        assertEquals(LastLogged(5.0, "Shine"), lastWash(newest, older, noDate))
    }

    @Test
    fun `on equal dates the first in the list wins`() {
        val first = record("2026-10-12", "First", MaintenanceItem("Car wash", 5.0))
        val second = record("2026-10-12", "Second", MaintenanceItem("Car wash", 6.0))
        assertEquals(LastLogged(5.0, "First"), lastWash(first, second))
    }

    @Test
    fun `other services and other types don't count`() {
        val wash = record("2026-09-06", "Shine", MaintenanceItem("Car wash", 5.0))
        val wax = record("2026-10-12", "Wax place", MaintenanceItem("Wax", 40.0))
        val maintenance = record("2026-10-13", "Bavaria", MaintenanceItem("Car wash", 8.0), type = RecordType.Maintenance)
        val upgrade = record("2026-10-14", "Tune Lab", MaintenanceItem("Car wash", 9.0), type = RecordType.Upgrade)
        assertEquals(LastLogged(5.0, "Shine"), lastWash(upgrade, maintenance, wax, wash))
    }

    @Test
    fun `the cost is that of the item, not of the whole record`() {
        val both = record("2026-10-12", "Shine", MaintenanceItem("Wax", 40.0), MaintenanceItem("Car wash", 5.0))
        assertEquals(LastLogged(5.0, "Shine"), lastWash(both))
        assertEquals(LastLogged(40.0, "Shine"), lastDetailing(listOf(both), "Wax"))
    }

    @Test
    fun `case and surrounding spaces don't matter`() {
        assertEquals(LastLogged(5.0, "Shine"), lastWash(record("2026-10-12", " Shine ", MaintenanceItem(" CAR Wash ", 5.0))))
    }

    @Test
    fun `old labor is part of the cost`() {
        assertEquals(LastLogged(0.3, "Shine"), lastWash(record("2026-10-12", "Shine", MaintenanceItem("Car wash", 0.1, 0.2))))
    }

    @Test
    fun `an empty place stays empty, even when an older record has one`() {
        val older = record("2026-09-06", "Shine", MaintenanceItem("Car wash", 5.0))
        assertEquals(LastLogged(6.0, ""), lastWash(record("2026-10-12", "", MaintenanceItem("Car wash", 6.0)), older))
    }

    @Test
    fun `nothing when it was never logged`() {
        assertNull(lastWash())
        assertNull(lastWash(record("2026-10-12", "Shine", MaintenanceItem("Wax", 40.0))))
    }
}
