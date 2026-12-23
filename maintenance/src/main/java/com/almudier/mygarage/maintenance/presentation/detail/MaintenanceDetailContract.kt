package com.almudier.mygarage.maintenance.presentation.detail

import com.almudier.mygarage.core.domain.vehicle.EmptyMaintenanceRecord
import com.almudier.mygarage.core.domain.vehicle.MaintenanceRecord
import com.almudier.mygarage.core.presentation.mvi.UiEffect
import com.almudier.mygarage.core.presentation.mvi.UiIntent
import com.almudier.mygarage.core.presentation.mvi.UiState

object MaintenanceDetailContract {

    data class State(
        val record: MaintenanceRecord = EmptyMaintenanceRecord,
        /** False until the record is read, and when it can't be. */
        val hasRecord: Boolean = false,
        val isLoading: Boolean = true,
        val showDelete: Boolean = false,
        /** Receipt image as a `data:` URI, loaded separately from the record. */
        val receipt: String? = null,
        val showReceipt: Boolean = false,
        val isDeleting: Boolean = false,
    ) : UiState

    sealed interface Intent : UiIntent {
        data class Load(val vehicleId: String, val id: String) : Intent
        data object Back : Intent
        data object Edit : Intent
        data object AskDelete : Intent
        data object CancelDelete : Intent
        data object ConfirmDelete : Intent
        data class ShowReceipt(val show: Boolean) : Intent
    }

    sealed interface Effect : UiEffect
}
