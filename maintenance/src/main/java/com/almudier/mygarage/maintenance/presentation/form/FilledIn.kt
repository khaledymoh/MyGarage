package com.almudier.mygarage.maintenance.presentation.form

import com.almudier.mygarage.core.domain.maintenance.LastLogged

/**
 * What a quick pick filled in and the user hasn't changed: the cost of the item with the id [costOf],
 * and the [place]. Only these and empty fields may be replaced; everything else is the user's own.
 */
data class FilledIn(val costOf: Int? = null, val place: Boolean = false)

/** Fills in the cost of the first item and the place from [last], or clears what was filled in when it is null. */
fun MaintenanceFormContract.State.fillIn(last: LastLogged?): MaintenanceFormContract.State {
    val first = items.firstOrNull() ?: return this
    val fillCost = first.cost.isBlank() || filledIn.costOf == first.id
    val fillPlace = workshop.isBlank() || filledIn.place
    return copy(
        items = if (fillCost) listOf(first.copy(cost = last?.cost?.asInput().orEmpty())) + items.drop(1) else items,
        workshop = if (fillPlace) last?.place.orEmpty() else workshop,
        filledIn = FilledIn(costOf = first.id.takeIf { fillCost }, place = fillPlace),
    )
}

/** For a type without quick picks: what they filled in goes, what the user typed stays. */
fun MaintenanceFormContract.State.takeOutFilledIn(): MaintenanceFormContract.State = copy(
    items = items.map { if (it.id == filledIn.costOf) it.copy(cost = "") else it },
    workshop = if (filledIn.place) "" else workshop,
    filledIn = FilledIn(),
)

/** Call it on the state after typing: a filled-in value that differs from the one [before] is the user's own from now on. */
fun MaintenanceFormContract.State.keepingTyped(before: MaintenanceFormContract.State): MaintenanceFormContract.State {
    fun MaintenanceFormContract.State.filledCost() = items.firstOrNull { it.id == before.filledIn.costOf }?.cost
    return copy(
        filledIn = FilledIn(
            costOf = filledIn.costOf.takeIf { filledCost() == before.filledCost() },
            place = filledIn.place && workshop == before.workshop,
        ),
    )
}
