package com.almudier.mygarage.core.domain.vehicle

import kotlinx.coroutines.flow.Flow

interface VehicleRepository {
    fun observeVehicles(): Flow<List<Vehicle>>
    fun observeVehicle(id: String): Flow<Vehicle?>
    suspend fun deleteVehicle(id: String): Result<Unit>
    suspend fun saveVehicle(vehicle: Vehicle): Result<Vehicle>
}
