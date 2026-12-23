package com.almudier.mygarage.vehicle.presentation.form

/** A detail a car can't be saved without, in screen order. */
enum class VehicleField { Manufacturer, Model, Year, Mileage }

/**
 * What stops the car from being saved, in screen order.
 *
 * @param minMileage the mileage of the latest service: the car can't have less.
 */
fun invalidFields(manufacturer: String, model: String, year: String, mileage: String, minMileage: Int): List<VehicleField> = buildList {
    if (manufacturer.isBlank()) add(VehicleField.Manufacturer)
    if (model.isBlank()) add(VehicleField.Model)
    if (year.toIntOrNull() == null) add(VehicleField.Year)
    if (mileage.toIntOrNull() == null || isBelowLatestService(mileage, minMileage)) add(VehicleField.Mileage)
}

fun isBelowLatestService(mileage: String, minMileage: Int): Boolean = mileage.toIntOrNull()?.let { it < minMileage } ?: false
