package com.almudier.mygarage.maintenance.presentation.form

import com.almudier.mygarage.core.domain.vehicle.RecordType
import com.almudier.mygarage.core.presentation.mvi.UiEffect
import com.almudier.mygarage.core.presentation.mvi.UiIntent
import com.almudier.mygarage.core.presentation.mvi.UiState

object MaintenanceFormContract {

    data class ItemForm(
        /** Tells items apart while others are added and removed; it is not stored. */
        val id: Int = 0,
        val service: String = "",
        val cost: String = "",
        /** Kept while the record's type has no labor field, so that switching back brings it back. */
        val laborCost: String = "",
        val notes: String = "",
    ) {
        /** The labor that counts for a record of [type]. */
        fun labor(type: RecordType): Double = if (type.tracksLabor) laborCost.toDoubleOrNull() ?: 0.0 else 0.0

        fun total(type: RecordType): Double = (cost.toDoubleOrNull() ?: 0.0) + labor(type)
    }

    data class State(
        val vehicleId: String = "",
        val recordId: String? = null,
        val date: String = "",
        val mileage: String = "",
        val workshop: String = "",
        val notes: String = "",
        val type: RecordType = RecordType.Maintenance,
        /** Receipt image: stored `data:` URI or a newly picked content URI; null = none. */
        val receipt: String? = null,
        /** The stored record has a receipt that isn't in [receipt], because it is still loading or couldn't be loaded. Saving keeps it. */
        val hasUnloadedReceipt: Boolean = false,
        val items: List<ItemForm> = listOf(ItemForm()),
        val services: List<String> = emptyList(),
        val isSaving: Boolean = false,
        val isLoading: Boolean = false,
        /** The record to edit couldn't be read or no longer exists: there is nothing to edit, and nothing may be saved over it. */
        val loadFailed: Boolean = false,
        /** The user tried to save while something was missing: from then on [missing] is marked. */
        val showMissing: Boolean = false,
        val filledIn: FilledIn = FilledIn(),
        /** What the form showed when it was ready to edit. Null until then. */
        val original: RecordContent? = null,
        val isAskingToDiscard: Boolean = false,
    ) : UiState {
        val hasUnsavedChanges: Boolean
            get() = hasUnsavedChanges(original, content(), isNew = recordId == null)

        val missing: List<FormField>
            get() = missingFields(type, date, mileage, items)

        val canSave: Boolean
            get() = !isLoading && !loadFailed && vehicleId.isNotBlank() && items.isNotEmpty() && missing.isEmpty()

        val totalCost: Double
            get() = items.sumOf { it.total(type) }
    }

    sealed interface Intent : UiIntent {
        data class Load(val vehicleId: String, val recordId: String?, val type: RecordType? = null) : Intent
        data class Update(val field: String, val value: String) : Intent
        data class UpdateItem(val index: Int, val field: String, val value: String) : Intent
        data class RemoveItem(val index: Int) : Intent
        data class SetType(val type: RecordType) : Intent
        data class SetReceipt(val uri: String?) : Intent
        /** Fills the first item with a preset service (detailing quick picks), and in a new record its last cost and place. */
        data class Preset(val service: String) : Intent
        data object AddItem : Intent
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
