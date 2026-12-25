package com.almudier.mygarage.vehicle.presentation.dash

import com.almudier.mygarage.core.domain.maintenance.ServiceInterval
import com.almudier.mygarage.core.domain.vehicle.EMPTY_VEHICLE
import com.almudier.mygarage.core.domain.vehicle.MaintenanceRecord
import com.almudier.mygarage.core.domain.vehicle.RecordType
import com.almudier.mygarage.core.domain.vehicle.Vehicle
import com.almudier.mygarage.core.presentation.mvi.UiEffect
import com.almudier.mygarage.core.presentation.mvi.UiIntent
import com.almudier.mygarage.core.presentation.mvi.UiState

object DashContract {
    data class State(
        /** While [isLoading] this is the car as last seen, or empty. */
        val vehicle: Vehicle = EMPTY_VEHICLE,
        val records: List<MaintenanceRecord> = emptyList(),
        val intervals: List<ServiceInterval> = emptyList(),
        val isLoading: Boolean = true,
        /** Loading ended without any records to show. */
        val loadFailed: Boolean = false,
    ) : UiState

    sealed interface Intent : UiIntent {
        data class Load(val vehicleId: String) : Intent
        data object Retry : Intent
        data object OpenProfile : Intent
        data object SwitchCar : Intent
        data object AddRecord : Intent
        data class OpenRecord(val id: String) : Intent
        data class OpenLog(val type: RecordType) : Intent
    }

    sealed interface Effect : UiEffect {
        /** Choose the Log tab, which only the tab shell can do. */
        data object ShowLog : Effect
    }
}
