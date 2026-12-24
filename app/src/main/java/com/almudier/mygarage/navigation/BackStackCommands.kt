package com.almudier.mygarage.navigation

import androidx.navigation3.runtime.NavEntry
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

/**
 * Whether the user is on the screen with the content key [page]. Nobody is on any screen while a finger swipes the
 * last one.
 *
 * @param isSwiped the back gesture has started and moves the last screen.
 * @param isSwipedAway the gesture is over and closes the last screen, which is still on this back stack.
 */
internal fun List<NavKey>.isOpen(page: Any, isSwiped: Boolean, isSwipedAway: Boolean): Boolean {
    val open = if (isSwipedAway) getOrNull(lastIndex - 1) else lastOrNull().takeUnless { isSwiped }
    return open != null && open.contentKey() == page
}

/** The content key `NavDisplay` knows the screen of this route by. The library makes it, and changes how between versions. */
internal fun NavKey.contentKey(): Any = NavEntry(this) {}.contentKey
