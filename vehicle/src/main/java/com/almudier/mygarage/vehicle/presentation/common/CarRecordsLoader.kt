package com.almudier.mygarage.vehicle.presentation.common

import com.almudier.mygarage.core.domain.maintenance.MaintenanceRepository
import com.almudier.mygarage.core.domain.settings.AppSettingsRepository
import com.almudier.mygarage.core.domain.vehicle.MaintenanceRecord
import com.almudier.mygarage.core.domain.vehicle.Vehicle
import com.almudier.mygarage.core.domain.vehicle.VehicleRepository
import com.almudier.mygarage.core.domain.vehicle.withServiceMileage
import com.almudier.mygarage.core.presentation.navigation.Navigator
import com.almudier.mygarage.garage.api.GarageRoute
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject

class CarRecordsLoader @Inject constructor(
    private val vehicleRepository: VehicleRepository,
    private val maintenanceRepository: MaintenanceRepository,
    private val appSettings: AppSettingsRepository,
    private val navigator: Navigator,
) {
    fun observe(vehicleId: String): Flow<CarData?> =
        combine(vehicleRepository.observeVehicle(vehicleId), maintenanceRepository.observeRecords(vehicleId)) { vehicle, records ->
            vehicle?.let { CarData(it.withServiceMileage(records), records) }
        }

    /** The car as last seen, for the first frame of a screen: its photo is on the way from the screen before. */
    fun knownCar(vehicleId: String): Vehicle? = vehicleRepository.knownVehicle(vehicleId)

    /** Goes back to the garage to pick another car. */
    fun switchCar() = navigator.navigate(GarageRoute)

    /** The picked car no longer exists (deleted elsewhere): forget it and show the garage. */
    suspend fun onCarMissing() {
        appSettings.selectVehicle(null)
        navigator.replaceAll(GarageRoute)
    }
}

/** The picked car with its records, as one stream for Dash, Log and Insights. */
data class CarData(val vehicle: Vehicle, val records: List<MaintenanceRecord>)
