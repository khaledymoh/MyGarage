package com.almudier.mygarage.vehicle.presentation.form

import com.almudier.mygarage.core.presentation.mvi.UiEffect
import com.almudier.mygarage.core.presentation.mvi.UiIntent
import com.almudier.mygarage.core.presentation.mvi.UiState

object VehicleFormContract {

    data class State(
        val editing: Boolean = false,
        val vehicleId: String? = null,
        val manufacturer: String = "",
        val model: String = "",
        val year: String = "",
        val trim: String = "",
        val mileage: String = "",
        val plate: String = "",
        val vin: String = "",
        val color: String = "",
        val photoUri: String? = null,
        val minMileage: Int = 0,
        val isSaving: Boolean = false,
        val isLoading: Boolean = false,
        /** The car to edit couldn't be read or no longer exists: there is nothing to edit, and nothing may be saved over it. */
        val loadFailed: Boolean = false,
        /** The user tried to save while something was wrong: from then on [invalid] is marked. */
        val showInvalid: Boolean = false,
        /** What the form showed when it was ready to edit. Null until then. */
        val original: CarContent? = null,
        val isAskingToDiscard: Boolean = false,
    ) : UiState {
        val hasUnsavedChanges: Boolean
            get() = hasUnsavedChanges(original, content())

        val invalid: List<VehicleField>
            get() = invalidFields(manufacturer, model, year, mileage, minMileage)

        val canSave: Boolean
            get() = !isLoading && !loadFailed && invalid.isEmpty()

        /** Shown at once, not only after saving: the user can't know the limit. */
        val isMileageBelowLatestService: Boolean
            get() = isBelowLatestService(mileage, minMileage)
    }

    sealed interface Intent : UiIntent {
        data class Load(val id: String?) : Intent
        data class Update(val field: String, val value: String) : Intent
        data object Retry : Intent
        /** Closes the form, or asks first when there are unsaved changes. */
        data object Back : Intent
        data object KeepEditing : Intent
        data object Discard : Intent
        data object Save : Intent
    }

    sealed interface Effect : UiEffect {
        /** Saving was refused because of the marked fields. */
        data object SaveRefused : Effect
    }
}
