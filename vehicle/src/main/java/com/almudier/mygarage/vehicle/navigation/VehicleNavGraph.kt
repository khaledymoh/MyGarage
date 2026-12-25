package com.almudier.mygarage.vehicle.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.almudier.mygarage.vehicle.api.DashRoute
import com.almudier.mygarage.vehicle.api.InsightsRoute
import com.almudier.mygarage.vehicle.api.LogRoute
import com.almudier.mygarage.vehicle.api.VehicleFormRoute
import com.almudier.mygarage.vehicle.api.VehicleProfileRoute
import com.almudier.mygarage.vehicle.presentation.dash.DashScreen
import com.almudier.mygarage.vehicle.presentation.form.VehicleFormScreen
import com.almudier.mygarage.vehicle.presentation.insights.InsightsScreen
import com.almudier.mygarage.vehicle.presentation.log.LogScreen
import com.almudier.mygarage.vehicle.presentation.profile.VehicleProfileScreen

/** @param onShowLog chooses the Log tab; only the tab shell has one. */
fun EntryProviderScope<NavKey>.vehicleNavGraph(onShowLog: () -> Unit = {}) {
    entry<DashRoute> { route -> DashScreen(route, onShowLog) }
    entry<LogRoute> { route -> LogScreen(route) }
    entry<InsightsRoute> { route -> InsightsScreen(route) }
    entry<VehicleProfileRoute> { route -> VehicleProfileScreen(route) }
    entry<VehicleFormRoute> { route -> VehicleFormScreen(route) }
}
