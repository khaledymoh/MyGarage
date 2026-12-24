package com.almudier.mygarage.vehicle.presentation.form

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InvalidFieldsTest {
    private fun check(manufacturer: String = "BMW", model: String = "330e", year: String = "2020", mileage: String = "98000", min: Int = 0) =
        invalidFields(manufacturer, model, year, mileage, min)

    @Test
    fun `a complete car has nothing wrong`() = assertEquals(emptyList<VehicleField>(), check())

    @Test
    fun `everything empty is reported in screen order`() = assertEquals(VehicleField.entries, check("", " ", "", ""))

    @Test
    fun `a year or mileage that is not a number is wrong`() =
        assertEquals(listOf(VehicleField.YEAR, VehicleField.MILEAGE), check(year = "x", mileage = "9999999999"))

    @Test
    fun `mileage may equal the latest service but not be below it`() {
        assertEquals(emptyList<VehicleField>(), check(mileage = "48600", min = 48600))
        assertEquals(listOf(VehicleField.MILEAGE), check(mileage = "48599", min = 48600))
    }

    @Test
    fun `empty mileage is missing, not below the latest service`() {
        assertFalse(isBelowLatestService("", 48600))
        assertTrue(isBelowLatestService("0", 48600))
    }
}
