package com.almudier.mygarage.main

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.navigationevent.compose.rememberNavigationEventDispatcherOwner
import com.almudier.mygarage.core.presentation.navigation.Navigator
import com.almudier.mygarage.navigation.EarlyBack
import com.almudier.mygarage.vehicle.api.CarHomeRoute

/** @param isOnTop whether a route is the last one on the app's back stack, so the screen the user is on. */
internal fun EntryProviderScope<NavKey>.mainNavGraph(navigator: Navigator, earlyBack: EarlyBack, isOnTop: (NavKey) -> Boolean) {
    entry<CarHomeRoute> { route ->
        HandlesBackWhile(isOnTop(route)) {
            MainScreen(vehicleId = route.vehicleId, navigator = navigator, earlyBack = earlyBack)
        }
    }
}

/**
 * Turns off every back handler in [content] while [active] is false. The shell and its tabs have their own
 * handlers and stay composed until the transition to the next screen or tab ends. Handlers added later win,
 * so without this the one being left would take the back press meant for the new one.
 *
 * Decide [active] from the back stack, not from the transition: during a back gesture that is cancelled,
 * the transition already leads to the shell although the screen above it stays open.
 */
@Composable
internal fun HandlesBackWhile(active: Boolean, content: @Composable () -> Unit) {
    val owner = rememberNavigationEventDispatcherOwner(enabled = active)
    // The owner applies the change a moment later. Until then nothing would handle back, and a quick
    // second press would close the app.
    SideEffect { owner.navigationEventDispatcher.isEnabled = active }

    CompositionLocalProvider(LocalNavigationEventDispatcherOwner provides owner, content = content)
}
