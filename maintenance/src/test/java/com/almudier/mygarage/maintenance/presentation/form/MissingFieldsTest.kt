package com.almudier.mygarage.maintenance.presentation.form

import com.almudier.mygarage.core.domain.vehicle.RecordType
import com.almudier.mygarage.maintenance.presentation.form.MaintenanceFormContract.ItemForm
import org.junit.Assert.assertEquals
import org.junit.Test

class MissingFieldsTest {
    private val oil = ItemForm(id = 1, service = "Engine oil", cost = "30")

    private fun missing(
        type: RecordType = RecordType.MAINTENANCE,
        date: String = "2026-10-16",
        mileage: String = "",
        items: List<ItemForm> = listOf(oil),
    ) = missingFields(type, date, mileage, items)

    @Test
    fun `a complete record misses nothing`() = assertEquals(emptyList<FormField>(), missing(mileage = "98000"))

    @Test
    fun `mileage and labor are optional`() = assertEquals(emptyList<FormField>(), missing(mileage = "", items = listOf(oil.copy(laborCost = ""))))

    @Test
    fun `an empty form misses its fields in screen order`() = assertEquals(
        listOf(FormField.Date, FormField.Service(1), FormField.Cost(1), FormField.Service(2), FormField.Cost(2)),
        missing(date = "", items = listOf(ItemForm(id = 1), ItemForm(id = 2))),
    )

    @Test
    fun `a cost of zero is a cost`() = assertEquals(emptyList<FormField>(), missing(items = listOf(oil.copy(cost = "0"))))

    @Test
    fun `numbers that can't be read are marked`() = assertEquals(
        listOf(FormField.Mileage, FormField.Cost(1), FormField.Labor(1)),
        missing(mileage = "99999999999", items = listOf(oil.copy(cost = ".", laborCost = "."))),
    )

    @Test
    fun `fields the type doesn't show are never marked`() {
        val hidden = listOf(oil.copy(laborCost = "."))
        assertEquals(listOf(FormField.Labor(1)), missing(RecordType.UPGRADE, mileage = "99999999999", items = hidden))
        assertEquals(emptyList<FormField>(), missing(RecordType.DETAILING, mileage = "99999999999", items = hidden))
    }
}
