package com.almudier.mygarage.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.NavMetadataKey
import androidx.navigation3.runtime.get
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneDecoratorStrategy
import androidx.navigation3.scene.SceneDecoratorStrategyScope
import androidx.navigation3.ui.NavDisplay
import com.almudier.mygarage.core.presentation.motion.screenBack
import com.almudier.mygarage.core.presentation.motion.screenForward

/**
 * Makes a page that is closed always leave with its closing animation.
 *
 * `NavDisplay` 1.1.2 compares the back stack with the one it noted when the last transition ended. A page closed in that
 * very moment is already missing from the note, so `NavDisplay` sees no way back and asks the page below for its
 * opening animation. Here that request is answered from the back stacks of the two pages. Remove this when the
 * library is fixed: open Add log and go back 1.04 to 1.16 s later, about 25 times, to find out.
 */
internal class ClosingPages : SceneDecoratorStrategy<NavKey> {
    override fun SceneDecoratorStrategyScope<NavKey>.decorateScene(scene: Scene<NavKey>): Scene<NavKey> = Page(scene)
}

private data class Page(private val scene: Scene<NavKey>) : Scene<NavKey> by scene {
    override val metadata: Map<String, Any> = scene.metadata + NavDisplay.transitionSpec {
        if (isWayBack(from = initialState.backStack(), to = targetState.backStack())) {
            transitionOf(initialState, NavDisplay.PopTransitionKey) ?: screenBack()
        } else {
            transitionOf(scene, NavDisplay.TransitionKey) ?: screenForward()
        }
    }
}

/** Whether the back stack [to] is [from] with one or more of its last pages closed. */
internal fun isWayBack(from: List<Any>, to: List<Any>): Boolean = to.size < from.size && from.subList(0, to.size) == to

private fun Scene<*>.backStack(): List<Any> = (previousEntries + entries).map { it.contentKey }

private fun AnimatedContentTransitionScope<Scene<*>>.transitionOf(
    scene: Scene<*>,
    key: NavMetadataKey<AnimatedContentTransitionScope<Scene<*>>.() -> ContentTransform>,
): ContentTransform? = scene.metadata[key]?.invoke(this)
