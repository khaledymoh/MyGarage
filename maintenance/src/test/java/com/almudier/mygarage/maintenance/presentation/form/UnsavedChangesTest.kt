package com.almudier.mygarage.maintenance.presentation.form

import com.almudier.mygarage.core.domain.vehicle.RecordType
import com.almudier.mygarage.maintenance.presentation.form.MaintenanceFormContract.ItemForm
import com.almudier.mygarage.maintenance.presentation.form.MaintenanceFormContract.State
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UnsavedChangesTest {
    private val new = State(vehicleId = "car", date = "2026-12-24")
    private val saved = State(
        vehicleId = "car", recordId = "r1", date = "2026-10-16", mileage = "98000", workshop = "Bavaria", notes = "Notes", receipt = "data:receipt",
        items = listOf(ItemForm(id = 1, service = "Engine oil", cost = "30", laborCost = "5"), ItemForm(id = 2, service = "Air filter", cost = "12.5")),
    )

    private fun State.differsAfter(edit: State.() -> State) = hasUnsavedChanges(content(), edit().content(), isNew = recordId == null)

    private fun State.withFirst(edit: ItemForm.() -> ItemForm) = copy(items = listOf(items.first().edit()) + items.drop(1))

    @Test
    fun `an untouched form has no changes`() {
        assertFalse(new.differsAfter { this })
        assertFalse(saved.differsAfter { this })
    }

    @Test
    fun `every field counts, in a new and in a saved record`() {
        val edits = listOf<State.() -> State>(
            { copy(date = "2026-01-01") },
            { copy(mileage = "5") },
            { copy(workshop = "Home") },
            { copy(notes = "Note") },
            { copy(receipt = "content://picked") },
            { withFirst { copy(service = "Brake pads") } },
            { withFirst { copy(cost = "1") } },
            { withFirst { copy(laborCost = "1") } },
            { withFirst { copy(notes = "Note") } },
        )
        edits.forEachIndexed { index, edit ->
            assertTrue("new, edit $index", new.differsAfter(edit))
            assertTrue("saved, edit $index", saved.differsAfter(edit))
        }
    }

    @Test
    fun `the type counts only in a saved record`() {
        assertFalse(new.differsAfter { copy(type = RecordType.DETAILING) })
        assertTrue(saved.differsAfter { copy(type = RecordType.DETAILING) })
    }

    @Test
    fun `empty items don't count in a new record, filled ones do`() {
        assertFalse(new.differsAfter { copy(items = items + ItemForm(id = 1) + ItemForm(id = 2)) })
        assertTrue(new.differsAfter { copy(items = items + ItemForm(id = 1, cost = "5")) })
    }

    @Test
    fun `adding or removing an item of a saved record counts`() {
        assertTrue(saved.differsAfter { copy(items = items + ItemForm(id = 3)) })
        assertTrue(saved.differsAfter { copy(items = items.drop(1)) })
    }

    @Test
    fun `an item removed and entered again is no change`() =
        assertFalse(saved.differsAfter { copy(items = items.dropLast(1) + items.last().copy(id = 9)) })

    @Test
    fun `removing a receipt counts, also one that isn't loaded`() {
        assertTrue(saved.differsAfter { copy(receipt = null) })
        assertTrue(saved.copy(receipt = null, hasUnloadedReceipt = true).differsAfter { copy(hasUnloadedReceipt = false) })
    }

    @Test
    fun `nothing counts before the form is ready`() = assertFalse(hasUnsavedChanges(original = null, saved.content(), isNew = false))
}
