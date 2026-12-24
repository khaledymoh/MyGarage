package com.almudier.mygarage.core.presentation.motion

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventDispatcherOwner
import androidx.navigationevent.NavigationEventHandler
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** How far the page goes in one frame of a 60 Hz screen. */
private const val FIRST_STEP = 16f / FOLLOW_FINGER

/**
 * Stands between the phone's back events and a `NavDisplay`, and finishes a swipe itself.
 *
 * `NavDisplay` closes the page when the finger lets go: it builds the screen anew and starts a new clock,
 * so the page stands still for a few frames in the middle of its way. Here the finger's movement goes on
 * to the end and the page is closed after it, when there is nothing left to see. Until then the page is
 * still on the back stack, so call [finish] before anything else happens to the stack.
 *
 * Back without a finger (a key, a button) closes the page at once with the page's normal animation.
 */
class SwipeBack internal constructor(
    private val scope: CoroutineScope,
    /** Closes the page on top at once. */
    val close: () -> Unit,
) {
    private val input = DirectNavigationEventInput()
    private var finger: NavigationEvent? = null

    /** The finger has moved since the last frame. */
    private var hasMoved = false
    private var rest: Job? = null

    /** What the `NavDisplay` has to listen to instead of the phone. */
    val forNavDisplay: NavigationEventDispatcherOwner = object : NavigationEventDispatcherOwner {
        override val navigationEventDispatcher = NavigationEventDispatcher().also { it.addInput(input) }
    }

    /** The finger has let go and the page goes the rest of its way, although it is still on the back stack. */
    var isFinishing: Boolean by mutableStateOf(false)
        private set

    /** From the finger's first move until the page is closed or back in its place. */
    var isInProgress: Boolean by mutableStateOf(false)
        private set

    /** Closes a page that is on its way out after a swipe. Returns whether there was one. */
    fun finish(): Boolean {
        if (!isFinishing) return false
        rest?.cancel()
        rest = null
        isFinishing = false
        isInProgress = false
        input.backCompleted()
        return true
    }

    internal fun moved(event: NavigationEvent) {
        if (!event.isFromFinger()) return
        finish()
        isInProgress = true
        val isFirst = finger == null
        finger = event
        if (isFirst) input.backStarted(event) else showInNextFrame()
    }

    /**
     * The finger moves between two frames and [goOnFrom] in a frame. What `NavDisplay` hears between frames it draws
     * a frame later, so without this the page would leap when the finger lets go.
     */
    private fun showInNextFrame() {
        if (hasMoved) return
        hasMoved = true
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            withFrameNanos {
                if (hasMoved) finger?.let(input::backProgressed)
                hasMoved = false
            }
        }
    }

    internal fun cancelled() {
        if (finger == null) return
        finger = null
        hasMoved = false
        isInProgress = false
        input.backCancelled()
    }

    internal fun completed() {
        val last = finger
        finger = null
        when {
            last != null -> goOnFrom(last)
            // Without a finger. A page that is on its way out is the one this was meant for.
            !finish() -> close()
        }
    }

    private fun goOnFrom(event: NavigationEvent) {
        // One step ahead if the place of the finger has been drawn already: drawing it again is a standstill.
        val start = if (hasMoved) event.progress else (event.progress + FIRST_STEP).coerceAtMost(1f)
        hasMoved = false
        isFinishing = true
        rest = scope.launch(start = CoroutineStart.UNDISPATCHED) {
            val way = tween<Float>(restOfTheWay(start), easing = LinearEasing).playedInFull()
            launch(start = CoroutineStart.UNDISPATCHED) {
                animate(start, 1f, animationSpec = way) { value, _ ->
                    input.backProgressed(event.at(value))
                    // The page has arrived. What is left is time for stalls that did not happen.
                    if (value >= 1f) cancel()
                }
            }.join()
            // The last step has to be drawn before the page goes.
            withFrameNanos {}
            finish()
        }
    }
}

/** In milliseconds: the page goes on at the pace of a page that closes by itself. */
internal fun restOfTheWay(progress: Float): Int = ((1f - progress.coerceIn(0f, 1f)) * FOLLOW_FINGER).toInt()

/** Android sends the same events for its Back button, but then nothing touches the screen. */
private fun NavigationEvent.isFromFinger(): Boolean = touchX > 0f

private fun NavigationEvent.at(progress: Float) = NavigationEvent(
    swipeEdge = swipeEdge,
    progress = progress,
    touchX = touchX,
    touchY = touchY,
    frameTimeMillis = frameTimeMillis,
)

/** Set by [HandlesSwipeBack]. Null where no page can be swiped away, for example in previews. */
internal val LocalSwipeBack = staticCompositionLocalOf<SwipeBack?> { null }

/** @param close closes the page on top. */
@Composable
fun rememberSwipeBack(close: () -> Unit): SwipeBack {
    val currentClose by rememberUpdatedState(close)
    val scope = rememberCoroutineScope()

    return remember(scope) { SwipeBack(scope) { currentClose() } }
}

/**
 * Gives the phone's back events to [swipeBack] while [isEnabled], unless something in [content] wants them first.
 */
@Composable
fun HandlesSwipeBack(swipeBack: SwipeBack, isEnabled: Boolean, content: @Composable () -> Unit) {
    val phone = checkNotNull(LocalNavigationEventDispatcherOwner.current).navigationEventDispatcher
    val handler = remember(swipeBack) { SwipeBackHandler(swipeBack) }

    SideEffect { handler.isBackEnabled = isEnabled }

    // Before the content: of two handlers the one added last is asked first.
    DisposableEffect(phone, handler) {
        phone.addHandler(handler)
        onDispose { handler.remove() }
    }

    CompositionLocalProvider(LocalSwipeBack provides swipeBack, content = content)
}

private class SwipeBackHandler(private val swipeBack: SwipeBack) :
    NavigationEventHandler<NavigationEventInfo>(NavigationEventInfo.None, isBackEnabled = false) {
    override fun onBackStarted(event: NavigationEvent) = swipeBack.moved(event)
    override fun onBackProgressed(event: NavigationEvent) = swipeBack.moved(event)
    override fun onBackCancelled() = swipeBack.cancelled()
    override fun onBackCompleted() = swipeBack.completed()
}
