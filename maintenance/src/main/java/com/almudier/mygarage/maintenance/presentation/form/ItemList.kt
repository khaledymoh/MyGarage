package com.almudier.mygarage.maintenance.presentation.form

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.withResumed
import com.almudier.mygarage.core.presentation.motion.GarageMotion

private const val FIRST_ITEMS = 2

/** An item as it is drawn. A removed one stays, with its last [index], until it has closed. */
private class ShownItem(var item: MaintenanceFormContract.ItemForm, var index: Int, val visible: MutableTransitionState<Boolean>) {
    val isClosed get() = !visible.currentState && !visible.targetState
}

private class ShownItems(items: List<MaintenanceFormContract.ItemForm>) {
    var all = items.mapIndexed { index, item -> ShownItem(item, index, MutableTransitionState(true)) }
        private set

    fun update(items: List<MaintenanceFormContract.ItemForm>) {
        val previous = all.filterNot { it.isClosed }
        val byId = previous.associateBy { it.item.id }
        val next = items.mapIndexedTo(mutableListOf()) { index, item ->
            val shown = byId[item.id] ?: ShownItem(item, index, MutableTransitionState(false))
            shown.also {
                it.item = item
                it.index = index
                it.visible.targetState = true
            }
        }
        val current = items.mapTo(HashSet()) { it.id }
        previous.forEachIndexed { place, shown ->
            if (shown.item.id !in current) {
                shown.visible.targetState = false
                next.add(place.coerceAtMost(next.size), shown)
            }
        }
        all = next
    }
}

/**
 * The items one below the other: an added one opens, a removed one closes. The ones there from the
 * start don't animate. [content] is told when its item was removed, so that it ignores input.
 *
 * An item is heavy to build. Only the first ones, which fill the screen, are there while it opens;
 * the others follow one per frame once it has settled, so that a long visit doesn't hold it up.
 */
@Composable
internal fun AnimatedItems(
    items: List<MaintenanceFormContract.ItemForm>,
    content: @Composable (index: Int, item: MaintenanceFormContract.ItemForm, isRemoved: Boolean) -> Unit,
) {
    val shown = remember { ShownItems(items) }
    shown.update(items)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var limit by remember { mutableIntStateOf(FIRST_ITEMS) }

    LaunchedEffect(lifecycle) {
        lifecycle.withResumed { }
        while (limit < shown.all.size) withFrameNanos { limit++ }
        limit = Int.MAX_VALUE
    }
    shown.all.take(limit).forEach { entry ->
        key(entry.item.id) {
            AnimatedVisibility(
                visibleState = entry.visible,
                enter = expandVertically(GarageMotion.standard()) + fadeIn(GarageMotion.standard()),
                exit = shrinkVertically(GarageMotion.standard()) + fadeOut(GarageMotion.quick()),
            ) { content(entry.index, entry.item, !entry.visible.targetState) }
        }
    }
}
