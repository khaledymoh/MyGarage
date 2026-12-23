package com.almudier.mygarage.maintenance.presentation.form

import com.almudier.mygarage.core.domain.vehicle.RecordType

/** A field of the form that can stop it from being saved. */
sealed interface FormField {
    data object Date : FormField
    data object Mileage : FormField

    /** A field of the item with [itemId]. */
    sealed interface OfItem : FormField {
        val itemId: Int
    }

    data class Service(override val itemId: Int) : OfItem
    data class Cost(override val itemId: Int) : OfItem
    data class Labor(override val itemId: Int) : OfItem
}

/**
 * The fields that are missing or not valid, in the order they appear on the screen. Both saving and
 * the marks on the screen use it, so they can't disagree.
 */
fun missingFields(
    type: RecordType,
    date: String,
    mileage: String,
    items: List<MaintenanceFormContract.ItemForm>,
): List<FormField> = buildList {
    if (date.isBlank()) add(FormField.Date)
    if (type.tracksMileage && mileage.isNotBlank() && mileage.toIntOrNull() == null) add(FormField.Mileage)
    items.forEach { item ->
        if (item.service.isBlank()) add(FormField.Service(item.id))
        if (item.cost.toDoubleOrNull() == null) add(FormField.Cost(item.id))
        // Detailing has no labour field, so a value typed under another type must not block saving.
        val hasLabor = type != RecordType.Detailing
        if (hasLabor && item.laborCost.isNotBlank() && item.laborCost.toDoubleOrNull() == null) add(FormField.Labor(item.id))
    }
}
