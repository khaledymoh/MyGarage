package com.almudier.mygarage.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.scene.SceneInfo
import androidx.navigation3.scene.SinglePaneSceneStrategy
import androidx.navigation3.scene.rememberSceneState
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.almudier.mygarage.authentication.navigation.authNavGraph
import com.almudier.mygarage.core.presentation.motion.GarageSharedTransitionHost
import com.almudier.mygarage.core.presentation.motion.HandlesSwipeBack
import com.almudier.mygarage.core.presentation.motion.SharedRows
import com.almudier.mygarage.core.presentation.motion.SwipeBack
import com.almudier.mygarage.core.presentation.motion.ignoreSecondTap
import com.almudier.mygarage.core.presentation.motion.onlyOpenScreenTakesTouches
import com.almudier.mygarage.core.presentation.motion.rememberSwipeBack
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

@Composable
fun AppNavDisplay(navigator: Navigator, startRoute: NavKey) {
    val backStack = rememberNavBackStack(startRoute)
    val rows = remember { SharedRows() }

    val earlyBack = rememberEarlyBack(backStack.lastOrNull())
    val swipeBack = rememberSwipeBack { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) }

    LaunchedEffect(navigator) {
        navigator.commands.collect { command ->
            // The same screen can be opened again, which only counts as new once the old one was seen to go.
            if (swipeBack.finish()) withFrameNanos {}
            backStack.follow(command)
        }
    }

    val entries = rememberDecoratedNavEntries(
        backStack = backStack,
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
            remember(swipeBack) { onlyOpenScreenTakesTouches { page -> backStack.isOpen(page, swipeBack) } },
        ),
        entryProvider = entryProvider {
            mainNavGraph(navigator, earlyBack, isOnTop = { it == backStack.lastOrNull() })
            authNavGraph { navigator.replaceAll(GarageRoute) }
            garageNavGraph()
            vehicleNavGraph()
            maintenanceNavGraph(rows)
            settingsNavGraph()
        },
    )
    // Both screens are see-through while they cross-fade, so the page background has to be behind them.
    GarageSharedTransitionHost(
        Modifier.fillMaxSize().background(GarageDesignTheme.colors.background).ignoreSecondTap { backStack.lastOrNull() },
        rows,
    ) {
        AppPages(entries, swipeBack)
    }
}

private fun List<NavKey>.isOpen(page: Any, swipeBack: SwipeBack): Boolean =
    isOpen(page, isSwiped = swipeBack.isInProgress, isSwipedAway = swipeBack.isFinishing)

@Composable
private fun AppPages(entries: List<NavEntry<NavKey>>, swipeBack: SwipeBack) {
    val sceneState = rememberSceneState(
        entries = entries,
        sceneStrategies = listOf(SinglePaneSceneStrategy()),
        sceneDecoratorStrategies = remember(swipeBack) { listOf(TurningPages(swipeBack)) },
        onBack = swipeBack.close,
    )
    val scene = sceneState.currentScene
    val gesture = rememberNavigationEventState(SceneInfo(scene), backInfo = sceneState.previousScenes.map { SceneInfo(it) })

    HandlesSwipeBack(swipeBack, isEnabled = scene.previousEntries.isNotEmpty()) {
        CompositionLocalProvider(LocalNavigationEventDispatcherOwner provides swipeBack.forNavDisplay) {
            NavigationBackHandler(gesture, isBackEnabled = scene.previousEntries.isNotEmpty(), onBackCompleted = swipeBack.close)
        }
        NavDisplay(
            sceneState = sceneState,
            navigationEventState = gesture,
            transitionSpec = { screenForward() },
            popTransitionSpec = { screenBack() },
            predictivePopTransitionSpec = { screenPredictiveBack() },
        )
    }
}
