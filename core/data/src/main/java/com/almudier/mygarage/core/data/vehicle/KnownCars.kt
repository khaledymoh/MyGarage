package com.almudier.mygarage.core.data.vehicle

import com.almudier.mygarage.core.domain.vehicle.Vehicle

/**
 * The cars of user [uid] as last seen, kept in memory for `VehicleRepository.knownVehicles`.
 *
 * @param all every car in order, or null until the whole list was seen once.
 */
internal data class KnownCars(
    val uid: String? = null,
    val all: List<Vehicle>? = null,
    private val byId: Map<String, Vehicle> = emptyMap(),
) {
    fun of(uid: String): KnownCars = if (uid == this.uid) this else KnownCars(uid)

    operator fun get(id: String): Vehicle? = byId[id]

    fun withAll(cars: List<Vehicle>): KnownCars = copy(all = cars, byId = cars.associateBy { it.id })

    /** A car that is not in [all] yet stays out of it: its place in the order is not known. */
    fun with(car: Vehicle): KnownCars = copy(all = all?.map { if (it.id == car.id) car else it }, byId = byId + (car.id to car))

    fun without(id: String): KnownCars = copy(all = all?.filter { it.id != id }, byId = byId - id)
}
