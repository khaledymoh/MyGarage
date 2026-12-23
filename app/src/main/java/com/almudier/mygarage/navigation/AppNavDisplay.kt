package com.almudier.mygarage.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.almudier.mygarage.authentication.navigation.authNavGraph
import com.almudier.mygarage.core.presentation.motion.GarageSharedTransitionHost
import com.almudier.mygarage.core.presentation.motion.ignoreTouchesWhileLeaving
import com.almudier.mygarage.core.presentation.motion.screenBack
import com.almudier.mygarage.core.presentation.motion.screenForward
import com.almudier.mygarage.core.presentation.motion.screenPredictiveBack
import com.almudier.mygarage.core.presentation.navigation.NavigationCommand
import com.almudier.mygarage.core.presentation.navigation.Navigator
import com.almudier.mygarage.core.presentation.theme.GarageDesignTheme
import com.almudier.mygarage.garage.api.GarageRoute
import com.almudier.mygarage.garage.navigation.garageNavGraph
import com.almudier.mygarage.main.mainNavGraph
import com.almudier.mygarage.maintenance.navigation.maintenanceNavGraph
import com.almudier.mygarage.settings.navigation.settingsNavGraph
import com.almudier.mygarage.vehicle.navigation.vehicleNavGraph
import com.almudier.mygarage.welcome.navigation.welcomeNavGraph

@Composable
fun AppNavDisplay(navigator: Navigator, startRoute: NavKey) {
    val backStack = rememberNavBackStack(startRoute)

    LaunchedEffect(navigator) {
        navigator.commands.collect { command ->
            when (command) {
                is NavigationCommand.Navigate -> {
                    command.popUpToInclusive?.let { target ->
                        val index = backStack.indexOfLast { it == target }
                        if (index >= 0) while (backStack.size > index) backStack.removeAt(backStack.lastIndex)
                    }
                    if (!command.singleTop || backStack.lastOrNull() != command.key) backStack.add(command.key)
                }
                NavigationCommand.Back -> if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
                is NavigationCommand.ReplaceAll -> { backStack.clear(); backStack.add(command.key) }
            }
        }
    }

    // Both screens are see-through while they cross-fade, so the page background has to be behind them.
    GarageSharedTransitionHost(Modifier.fillMaxSize().background(GarageDesignTheme.colors.background)) {
        NavDisplay(
            backStack = backStack,
            onBack = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) },
            transitionSpec = { screenForward() },
            popTransitionSpec = { screenBack() },
            predictivePopTransitionSpec = { screenPredictiveBack() },
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
                remember { ignoreTouchesWhileLeaving() },
            ),
            entryProvider = entryProvider {
                mainNavGraph(navigator)
                authNavGraph { navigator.replaceAll(GarageRoute) }
                welcomeNavGraph()
                garageNavGraph()
                vehicleNavGraph()
                maintenanceNavGraph()
                settingsNavGraph()
            },
        )
    }
}
