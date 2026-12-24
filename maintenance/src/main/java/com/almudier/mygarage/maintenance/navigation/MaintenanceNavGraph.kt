package com.almudier.mygarage.maintenance.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.ui.NavDisplay
import com.almudier.mygarage.core.presentation.motion.GarageSharedKey
import com.almudier.mygarage.core.presentation.motion.SharedRows
import com.almudier.mygarage.core.presentation.motion.containerPredictiveBack
import com.almudier.mygarage.core.presentation.motion.containerTransition
import com.almudier.mygarage.core.presentation.motion.rowCloses
import com.almudier.mygarage.core.presentation.motion.rowOpens
import com.almudier.mygarage.core.presentation.motion.rowPredictiveBack
import com.almudier.mygarage.core.presentation.motion.screenBack
import com.almudier.mygarage.core.presentation.motion.screenForward
import com.almudier.mygarage.core.presentation.motion.screenPredictiveBack
import com.almudier.mygarage.core.presentation.shared.RecordPart
import com.almudier.mygarage.core.presentation.shared.sharedKey
import com.almudier.mygarage.maintenance.api.MaintenanceDetailRoute
import com.almudier.mygarage.maintenance.api.MaintenanceFormRoute
import com.almudier.mygarage.maintenance.presentation.detail.MaintenanceDetailScreen
import com.almudier.mygarage.maintenance.presentation.form.MaintenanceFormScreen

/** A new record's form grows out of the Add button. Editing slides in like any other screen. */
private val GROW_FROM_ADD_BUTTON: Map<String, Any> =
    NavDisplay.transitionSpec { containerTransition() } +
        NavDisplay.popTransitionSpec { containerTransition() } +
        NavDisplay.predictivePopTransitionSpec { containerPredictiveBack() }

fun EntryProviderScope<NavKey>.maintenanceNavGraph(rows: SharedRows) {
    entry<MaintenanceDetailRoute>(metadata = { growFromRow(rows, sharedKey(it.recordId, RecordPart.CONTAINER)) }) { route -> MaintenanceDetailScreen(route) }
    entry<MaintenanceFormRoute>(metadata = { route -> if (route.recordId == null) GROW_FROM_ADD_BUTTON else emptyMap() }) { route ->
        MaintenanceFormScreen(route)
    }
}

/** A record's page grows out of its row, or moves like any other screen when that row is not in sight. */
private fun growFromRow(rows: SharedRows, key: GarageSharedKey): Map<String, Any> =
    NavDisplay.transitionSpec { if (rows.opens(key)) rowOpens() else screenForward() } +
        NavDisplay.popTransitionSpec { if (rows.returns(key)) rowCloses() else screenBack() } +
        NavDisplay.predictivePopTransitionSpec { if (rows.returns(key)) rowPredictiveBack() else screenPredictiveBack() }
