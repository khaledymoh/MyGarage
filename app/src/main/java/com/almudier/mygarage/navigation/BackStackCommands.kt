package com.almudier.mygarage.navigation

import androidx.navigation3.runtime.NavKey
import com.almudier.mygarage.core.presentation.navigation.NavigationCommand

/** Applies [command] to this back stack. The first screen is never closed: leaving it leaves the app. */
internal fun MutableList<NavKey>.follow(command: NavigationCommand) {
    when (command) {
        is NavigationCommand.Navigate -> {
            command.popUpToInclusive?.let { target ->
                val index = indexOfLast { it == target }
                if (index >= 0) while (size > index) removeAt(lastIndex)
            }
            // A double tap asks for the same screen twice, and back would then seem to do nothing.
            if (lastOrNull() != command.key) add(command.key)
        }
        is NavigationCommand.Back -> if (size > 1 && command.from.isInstance(lastOrNull())) removeAt(lastIndex)
        is NavigationCommand.ReplaceAll -> { clear(); add(command.key) }
    }
}
