package com.almudier.mygarage.navigation

import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.get
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneDecoratorStrategy
import androidx.navigation3.scene.SceneDecoratorStrategyScope
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.NavigationEvent
import com.almudier.mygarage.core.presentation.motion.SwipeBack
import com.almudier.mygarage.core.presentation.motion.screenForward
import com.almudier.mygarage.core.presentation.motion.screenPredictiveBack

/**
 * Makes a page that is swiped back while it still opens leave with its animation for the back gesture.
 *
 * Until the opening is over, `NavDisplay` 1.2.2 takes every animation from the `transitionSpec` the opening began with,
 * also the one the page leaves with when the finger turns it around. So the answer is given here, at the moment it is asked.
 */
internal class TurningPages(private val swipeBack: SwipeBack) : SceneDecoratorStrategy<NavKey> {
    override fun SceneDecoratorStrategyScope<NavKey>.decorateScene(scene: Scene<NavKey>): Scene<NavKey> = Page(scene, swipeBack)
}

private data class Page(private val scene: Scene<NavKey>, private val swipeBack: SwipeBack) : Scene<NavKey> by scene {
    override val metadata: Map<String, Any> = scene.metadata + NavDisplay.transitionSpec {
        if (swipeBack.isInProgress) {
            initialState.metadata[NavDisplay.PredictivePopTransitionKey]?.invoke(this, NavigationEvent.EDGE_NONE) ?: screenPredictiveBack()
        } else {
            scene.metadata[NavDisplay.TransitionKey]?.invoke(this) ?: screenForward()
        }
    }
}
