package com.almudier.mygarage.garage.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.almudier.mygarage.garage.api.GarageRoute
import com.almudier.mygarage.garage.presentation.list.GarageScreen

fun EntryProviderScope<NavKey>.garageNavGraph() {
    entry<GarageRoute> {
        GarageScreen()
    }
}
