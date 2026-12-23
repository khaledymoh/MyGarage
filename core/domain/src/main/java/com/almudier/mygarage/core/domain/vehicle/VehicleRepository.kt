package com.almudier.mygarage.core.domain.vehicle

import kotlinx.coroutines.flow.Flow

interface VehicleRepository {
    /**
     * The cars as last seen by this run of the app, without waiting; null when they weren't seen yet. For
     * the first frame of a screen, so a photo can travel to it. Observe the cars for what is true now.
     */
    fun knownVehicles(): List<Vehicle>?

    /** Like [knownVehicles], for one car. */
    fun knownVehicle(id: String): Vehicle?

    fun observeVehicles(): Flow<List<Vehicle>>
    fun observeVehicle(id: String): Flow<Vehicle?>
    suspend fun deleteVehicle(id: String): Result<Unit>
    suspend fun saveVehicle(vehicle: Vehicle): Result<Vehicle>
}
