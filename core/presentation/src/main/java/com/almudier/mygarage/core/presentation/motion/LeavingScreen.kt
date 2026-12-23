package com.almudier.mygarage.core.presentation.motion

import androidx.compose.animation.EnterExitState
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.ui.LocalNavAnimatedContentScope

/**
 * Makes a screen ignore touches from the moment it starts to leave. It stays on top until its
 * transition ends, so a quick second tap would otherwise press a button that is already gone.
 */
fun ignoreTouchesWhileLeaving(): NavEntryDecorator<NavKey> = NavEntryDecorator { entry ->
    Box(Modifier.ignoreTouches(isLeaving())) { entry.Content() }
}

@Composable
private fun isLeaving(): Boolean = LocalNavAnimatedContentScope.current.transition.targetState != EnterExitState.Visible

private fun Modifier.ignoreTouches(ignore: Boolean): Modifier = pointerInput(ignore) {
    if (!ignore) return@pointerInput
    awaitPointerEventScope {
        while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
    }
}
