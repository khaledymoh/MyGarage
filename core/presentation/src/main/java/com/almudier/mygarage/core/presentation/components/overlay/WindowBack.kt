package com.almudier.mygarage.core.presentation.components.overlay

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.navigationevent.findViewTreeNavigationEventDispatcherOwner

/**
 * Makes back close a sheet or dialog from the moment it opens. Call it right before the window, with the same
 * action as its `onDismissRequest`, and put the window's content in [OwnWindowBack].
 *
 * A sheet or dialog is a window of its own and only gets back presses once it has focus, a moment after it
 * opens. A press before that goes to the page behind it, which would leave the page instead.
 */
@Composable
fun BackUntilWindowHasFocus(onBack: () -> Unit) = BackHandler(onBack = onBack)

/**
 * Registers the back handlers in [content] with the window they are drawn in. A part of the app that provides
 * its own back dispatcher (a tab shell, for example) would otherwise keep them in the window behind.
 */
@Composable
fun OwnWindowBack(content: @Composable () -> Unit) {
    val view = LocalView.current
    val owner = remember(view) { view.findViewTreeNavigationEventDispatcherOwner() }

    if (owner == null) {
        content()
    } else {
        CompositionLocalProvider(LocalNavigationEventDispatcherOwner provides owner, content = content)
    }
}
