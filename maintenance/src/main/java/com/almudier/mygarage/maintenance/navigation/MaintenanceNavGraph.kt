package com.almudier.mygarage.maintenance.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.ui.NavDisplay
import com.almudier.mygarage.core.presentation.motion.containerPredictiveBack
import com.almudier.mygarage.core.presentation.motion.containerTransition
import com.almudier.mygarage.maintenance.api.MaintenanceDetailRoute
import com.almudier.mygarage.maintenance.api.MaintenanceFormRoute
import com.almudier.mygarage.maintenance.presentation.detail.MaintenanceDetailScreen
import com.almudier.mygarage.maintenance.presentation.form.MaintenanceFormScreen

fun EntryProviderScope<NavKey>.maintenanceNavGraph() {
    entry<MaintenanceDetailRoute> { route -> MaintenanceDetailScreen(route) }
    entry<MaintenanceFormRoute>(metadata = { route -> if (route.recordId == null) growFromAddButton else emptyMap() }) { route ->
        MaintenanceFormScreen(route)
    }
}

/** A new record's form grows out of the Add button. Editing slides in like any other screen. */
private val growFromAddButton: Map<String, Any> =
    NavDisplay.transitionSpec { containerTransition() } +
        NavDisplay.popTransitionSpec { containerTransition() } +
        NavDisplay.predictivePopTransitionSpec { containerPredictiveBack() }
