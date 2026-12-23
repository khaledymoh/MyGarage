package com.almudier.mygarage.vehicle.presentation.form

import com.almudier.mygarage.vehicle.presentation.form.VehicleFormContract.State
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UnsavedChangesTest {
    private val car = State(manufacturer = "BMW", model = "330e", year = "2020", mileage = "48600", photoUri = "data:photo")

    private fun State.differsAfter(edit: State.() -> State) = hasUnsavedChanges(content(), edit().content())

    @Test
    fun `an untouched form has no changes`() {
        assertFalse(State().differsAfter { this })
        assertFalse(car.differsAfter { this })
    }

    @Test
    fun `every field counts`() = listOf<State.() -> State>(
        { copy(manufacturer = "Ford") },
        { copy(model = "Fusion") },
        { copy(year = "2017") },
        { copy(trim = "M Sport") },
        { copy(mileage = "50000") },
        { copy(plate = "21-88330") },
        { copy(vin = "VIN") },
        { copy(color = "White") },
        { copy(photoUri = "content://picked") },
    ).forEachIndexed { index, edit ->
        assertTrue("new, edit $index", State().differsAfter(edit))
        assertTrue("saved, edit $index", car.differsAfter(edit))
    }

    @Test
    fun `removing the photo counts only when there was one`() {
        assertTrue(car.differsAfter { copy(photoUri = "") })
        assertFalse(State().differsAfter { copy(photoUri = "") })
    }

    @Test
    fun `nothing counts before the form is ready`() = assertFalse(hasUnsavedChanges(original = null, car.content()))
}
