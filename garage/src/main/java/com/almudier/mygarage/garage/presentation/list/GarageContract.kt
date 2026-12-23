package com.almudier.mygarage.garage.presentation.list

import com.almudier.mygarage.core.domain.maintenance.ServiceInterval
import com.almudier.mygarage.core.domain.vehicle.MaintenanceRecord
import com.almudier.mygarage.core.domain.vehicle.Vehicle
import com.almudier.mygarage.core.presentation.mvi.UiEffect
import com.almudier.mygarage.core.presentation.mvi.UiIntent
import com.almudier.mygarage.core.presentation.mvi.UiState

object GarageContract {

    data class State(
        val vehicles: List<Vehicle> = emptyList(),
        /** By car. A car whose records are still loading, or couldn't be loaded, is missing. */
        val records: Map<String, List<MaintenanceRecord>> = emptyMap(),
        val intervals: List<ServiceInterval> = emptyList(),
        val isLoading: Boolean = true,
        /** Loading ended with an error and no cars are known, which is not the same as having none. */
        val loadFailed: Boolean = false,
    ) : UiState

    sealed interface Intent : UiIntent {
        data class OpenVehicle(val id: String) : Intent
        data object AddVehicle : Intent
        data object Retry : Intent
        data object OpenSettings : Intent
    }

    sealed interface Effect : UiEffect
}
