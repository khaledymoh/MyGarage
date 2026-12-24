package com.almudier.mygarage.core.presentation.motion

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import kotlin.math.abs

/** A row with less of its height in sight than this counts as scrolled away. */
private const val LEAST_IN_SIGHT = 0.25f

/** Past every edge of the screen, in pixels. */
private const val FAR_AWAY = 100_000f

/**
 * Knows whether a page can grow out of the list row that opens it, and shrink back into it. The page's
 * route asks this when its transition starts: the list isn't on the screen then, so it can't be asked.
 *
 * Give the same object to [GarageSharedTransitionHost] and to the nav graph of the opened page.
 */
class SharedRows {
    private val rows = mutableMapOf<GarageSharedKey, RowInPlace>()
    private val bars = mutableSetOf<Bar>()
    private var opened: Opened? = null
    private var card: Opened? = null

    /** Whether the page of [key] grows out of its row, which has to be in sight now. Ask in its `transitionSpec`. */
    fun opens(key: GarageSharedKey): Boolean {
        // No longer there once the page is open, and what it was then still counts.
        val row = rows[key] ?: return opened?.key == key
        val bounds = row.bounds() ?: return opened?.key == key
        opened = if (isInSight(bounds)) Opened(key, row.place) else null
        return opened != null
    }

    /** Whether the page of [key] shrinks into its row: it grew out of it, and the row is still in the same place. */
    fun returns(key: GarageSharedKey): Boolean {
        val from = opened?.takeIf { it.key == key } ?: return false
        val now = card?.takeIf { it.key == key } ?: return true
        return now.place == from.place
    }

    internal fun rowShows(key: GarageSharedKey, row: RowInPlace) {
        rows[key] = row
    }

    /** Two tabs can hold the same item, so a row only takes itself out. */
    internal fun rowLeaves(key: GarageSharedKey, row: RowInPlace) {
        if (rows[key] === row) rows -= key
    }

    internal fun cardShows(key: GarageSharedKey, place: Any?) {
        card = Opened(key, place)
    }

    internal fun cardLeaves(key: GarageSharedKey) {
        if (card?.key == key) card = null
    }

    internal fun barShows(bar: Bar) {
        bars += bar
    }

    internal fun barLeaves(bar: Bar) {
        bars -= bar
    }

    /**
     * What may be drawn of the container of [key] while it is at [container], above everything else: not what
     * the bars hide of the row at rest, or it would lie over them until it has landed. Null for all of it.
     */
    internal fun visiblePartOf(key: GarageSharedKey, container: Rect): Path? {
        val row = rows[key]?.bounds() ?: return null
        val hidden = hiddenOnTheWay(coveredAbove(row), distance = abs(container.top - row.top))
        val over = barsOver(row)
        if (hidden == 0f && over.isEmpty()) return null
        // Drawn one frame after it is asked for, when the container has moved on: only what must be cut may depend on it.
        val top = if (hidden == 0f) -FAR_AWAY else container.top + hidden
        val visible = Path().apply { addRect(Rect(-FAR_AWAY, top, FAR_AWAY, FAR_AWAY)) }
        over.forEach { bar -> bar.outline()?.let { visible.op(visible, it, PathOperation.Difference) } }
        return visible
    }

    private fun isInSight(row: Rect): Boolean {
        val top = row.top + coveredAbove(row)
        val bottom = barsOver(row).mapNotNull { it.bounds()?.top }.minOrNull()?.coerceAtMost(row.bottom) ?: row.bottom
        return bottom - top >= row.height * LEAST_IN_SIGHT
    }

    /** How much of the top of [row] lies under something. */
    private fun coveredAbove(row: Rect): Float =
        bars.filter { it.isAbove }
            .mapNotNull { it.bounds() }
            .filter { it.top <= row.top && it.bottom > row.top }
            .maxOfOrNull { it.bottom - row.top } ?: 0f

    private fun barsOver(row: Rect): List<Bar> = bars.filter { !it.isAbove && it.bounds()?.overlaps(row) == true }

    private data class Opened(val key: GarageSharedKey, val place: Any?)

    /**
     * A row in its list. [place] is whatever decides where it stands there; [bounds] is where that is on the
     * screen, also while the row itself travels, or null when it isn't laid out.
     */
    internal class RowInPlace(val place: Any, val bounds: () -> Rect?)

    /** Something rows scroll under. [isAbove] for a header, which covers their whole width. */
    internal class Bar(val isAbove: Boolean, val bounds: () -> Rect?, val outline: () -> Path? = { null })
}

/**
 * How much of the top of a container is cut off when it is still [distance] away from its row, which has
 * [covered] of its top under a header. The container starts above that header, so it only slides under it at the end.
 */
internal fun hiddenOnTheWay(covered: Float, distance: Float): Float = (covered - distance).coerceAtLeast(0f)

internal val LocalSharedRows = staticCompositionLocalOf<SharedRows?> { null }
