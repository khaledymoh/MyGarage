package com.almudier.mygarage.maintenance.presentation.form

import com.almudier.mygarage.core.domain.vehicle.RecordType

/** Everything in the form that would be lost when it closes without saving. */
data class RecordContent(
    val type: RecordType,
    val date: String,
    val mileage: String,
    val workshop: String,
    val notes: String,
    val receipt: String?,
    val hasUnloadedReceipt: Boolean,
    val items: List<MaintenanceFormContract.ItemForm>,
)

/** The ids of the items are left out: they say nothing about what was entered. */
fun MaintenanceFormContract.State.content() = RecordContent(
    type, date, mileage, workshop, notes, receipt, hasUnloadedReceipt, items.map { it.copy(id = 0) },
)

/**
 * Whether closing the form would lose something the user entered.
 *
 * @param original what the form showed when it was ready; null while there is nothing to edit yet.
 * @param isNew in a new record the type and empty items alone are nothing to lose.
 */
fun hasUnsavedChanges(original: RecordContent?, current: RecordContent, isNew: Boolean): Boolean {
    if (original == null) return false
    if (!isNew) return current != original
    fun RecordContent.entered() = copy(type = original.type, items = items.filter { it != MaintenanceFormContract.ItemForm() })
    return current.entered() != original.entered()
}
