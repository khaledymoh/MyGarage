package com.almudier.mygarage.vehicle.presentation.form

/** Everything in the form that would be lost when it closes without saving. */
data class CarContent(
    val manufacturer: String,
    val model: String,
    val year: String,
    val trim: String,
    val mileage: String,
    val plate: String,
    val vin: String,
    val color: String,
    val photoUri: String,
)

/** A removed photo is an empty text and a missing one is null: both are the same, no photo. */
fun VehicleFormContract.State.content() =
    CarContent(manufacturer, model, year, trim, mileage, plate, vin, color, photoUri.orEmpty())

/**
 * Whether closing the form would lose something the user entered.
 *
 * @param original what the form showed when it was ready; null while there is nothing to edit yet.
 */
fun hasUnsavedChanges(original: CarContent?, current: CarContent): Boolean = original != null && current != original
