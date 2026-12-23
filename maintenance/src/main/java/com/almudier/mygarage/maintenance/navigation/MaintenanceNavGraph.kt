package com.almudier.mygarage.maintenance.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.almudier.mygarage.maintenance.api.MaintenanceDetailRoute
import com.almudier.mygarage.maintenance.api.MaintenanceFormRoute
import com.almudier.mygarage.maintenance.presentation.detail.MaintenanceDetailScreen
import com.almudier.mygarage.maintenance.presentation.form.MaintenanceFormScreen

fun EntryProviderScope<NavKey>.maintenanceNavGraph() {
    entry<MaintenanceDetailRoute> { route -> MaintenanceDetailScreen(route) }
    entry<MaintenanceFormRoute> { route -> MaintenanceFormScreen(route) }
}
