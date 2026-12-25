package com.almudier.mygarage.navigation

import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.navigation3.runtime.NavKey
import androidx.navigationevent.NavigationEventHandler
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import com.almudier.mygarage.vehicle.api.CarHomeRoute

/**
 * Holds a Back that comes before the tab shell can take it, and passes it on once the shell is ready.
 *
 * The shell is gone while a settled screen lies above it. When that screen closes, the shell is composed again a frame
 * or more later, and until then nothing would want Back: Android would close the app. The shell has to say when it is
 * [ready][shellIsReady] and when it [leaves][shellLeaves]; use [ShellTakesBack] for that.
 *
 * @param passOn sends Back once more to whatever wants it now.
 */
internal class EarlyBack(private val passOn: () -> Unit) :
    NavigationEventHandler<NavigationEventInfo>(NavigationEventInfo.None, isBackEnabled = false) {
    /** The same route can be composed twice for a moment, so each shell counts by itself. */
    private val readyShells = mutableMapOf<Any, NavKey>()
    private var openShell: CarHomeRoute? = null
    private var isHeld = false

    /** @param screen the last route on the app's back stack. */
    fun screenIs(screen: NavKey?) {
        val shell = screen as? CarHomeRoute
        // The held Back was meant for the shell that was open then.
        if (shell != openShell) isHeld = false
        openShell = shell
        update()
    }

    fun shellIsReady(shell: Any, route: NavKey) {
        readyShells[shell] = route
        update()
    }

    fun shellLeaves(shell: Any) {
        readyShells -= shell
        update()
    }

    override fun onBackCompleted() {
        isHeld = true
        update()
    }

    private fun update() {
        val shell = openShell
        // Off before the Back is passed on, or it would come straight back here.
        isBackEnabled = shell != null && shell !in readyShells.values
        if (isHeld && !isBackEnabled) {
            isHeld = false
            passOn()
        }
    }
}

/**
 * Call it before anything else that handles Back: of two handlers the one added last is asked first, and this one is
 * only for a Back that nobody else wants.
 *
 * @param screen the last route on the app's back stack.
 */
@Composable
internal fun rememberEarlyBack(screen: NavKey?): EarlyBack {
    val phone = checkNotNull(LocalNavigationEventDispatcherOwner.current).navigationEventDispatcher
    val activity = checkNotNull(LocalOnBackPressedDispatcherOwner.current)
    val earlyBack = remember(activity) { EarlyBack(passOn = { activity.onBackPressedDispatcher.onBackPressed() }) }

    DisposableEffect(phone, earlyBack) {
        phone.addHandler(earlyBack)
        onDispose { earlyBack.remove() }
    }

    SideEffect { earlyBack.screenIs(screen) }

    return earlyBack
}

/** Tells [earlyBack] that the shell of [route] takes Back itself. Call it after the shell's own back handlers. */
@Composable
internal fun ShellTakesBack(earlyBack: EarlyBack, route: NavKey) {
    val shell = remember(earlyBack) { Any() }

    // Not in the DisposableEffect: Compose turns the shell's handlers on in a SideEffect, and those run after it.
    SideEffect { earlyBack.shellIsReady(shell, route) }

    DisposableEffect(earlyBack, shell) {
        onDispose { earlyBack.shellLeaves(shell) }
    }
}
