package com.almudier.mygarage.vehicle.presentation.log

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.almudier.mygarage.core.domain.maintenance.cost
import com.almudier.mygarage.core.domain.vehicle.MaintenanceItem
import com.almudier.mygarage.core.domain.vehicle.MaintenanceRecord
import com.almudier.mygarage.core.domain.vehicle.RecordType
import com.almudier.mygarage.core.presentation.motion.garageSharedBounds
import com.almudier.mygarage.core.presentation.motion.garageSharedElement
import com.almudier.mygarage.core.presentation.motion.garageSharedRow
import com.almudier.mygarage.core.presentation.preview.GarageThemeWrapper
import com.almudier.mygarage.core.presentation.preview.ThemePreviews
import com.almudier.mygarage.core.presentation.shared.Amount
import com.almudier.mygarage.core.presentation.shared.RecordPart
import com.almudier.mygarage.core.presentation.shared.RecordTypeIcon
import com.almudier.mygarage.core.presentation.shared.formatShortDate
import com.almudier.mygarage.core.presentation.shared.highlightMatch
import com.almudier.mygarage.core.presentation.shared.placeInList
import com.almudier.mygarage.core.presentation.shared.recordTitle
import com.almudier.mygarage.core.presentation.shared.sharedKey
import com.almudier.mygarage.core.presentation.theme.GarageDesignTheme

private val IconSize = 40.dp
private val RowMinHeight = 60.dp
private val LineWidth = 2.dp

/**
 * Where the Log's rows are right now, also while they slide. A row draws its line to where its
 * neighbours really are, so the line stays joined however a filter moves them.
 */
@Stable
class TimelinePositions {
    private val centers = mutableStateMapOf<String, Float>()

    /** The vertical middle of row [id] in the list, or null when it is not composed. */
    operator fun get(id: String): Float? = centers[id]

    internal operator fun set(id: String, center: Float) {
        centers[id] = center
    }

    internal fun remove(id: String) {
        centers.remove(id)
    }
}

/** Reports the row's place to [positions]. Goes after `animateItem` and before any entrance effect. */
@Composable
fun Modifier.timelinePosition(positions: TimelinePositions, id: String): Modifier {
    DisposableEffect(positions, id) { onDispose { positions.remove(id) } }
    return onGloballyPositioned { positions[id] = it.positionInParent().y + it.size.height / 2f }
}

/**
 * A record on the Log's joined line. The line runs from its icon to the icons of [previousId] and
 * [nextId]. Give the row [timelinePosition] with the same [positions].
 *
 * Both neighbours draw the part between them: a row that is fading in or out is clipped to its own
 * bounds, and the other one then fills the gap.
 *
 * @param previousId the record above it in the same month, null for the first one.
 * @param nextId the record below it in the same month, null for the last one.
 * @param lineProgress how much of the line is drawn, from the top down: of the part that leads to
 * the next row when `toNext`, else of the part that comes from the previous one. Read while drawing.
 */
@Composable
fun TimelineRow(
    record: MaintenanceRecord,
    previousId: String?,
    nextId: String?,
    positions: TimelinePositions,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlight: String? = null,
    lineProgress: (toNext: Boolean) -> Float = { 1f },
) {
    val lineColor = GarageDesignTheme.colors.connector
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = RowMinHeight)
            .drawBehind {
                val own = positions[record.id] ?: return@drawBehind
                val middle = size.height / 2
                val x = if (layoutDirection == LayoutDirection.Rtl) size.width - IconSize.toPx() / 2 else IconSize.toPx() / 2
                fun line(from: Float, to: Float, progress: Float) {
                    val top = from + IconSize.toPx() / 2
                    val bottom = minOf(to - IconSize.toPx() / 2, from + (to - from) * progress)
                    if (bottom > top) drawLine(lineColor, Offset(x, top), Offset(x, bottom), LineWidth.toPx())
                }
                // A neighbour that isn't composed is outside the list, so any length past the edge will do.
                if (previousId != null) {
                    val previous = positions[previousId]?.let { middle + it - own } ?: -size.height
                    line(from = previous, to = middle, progress = lineProgress(false))
                }
                if (nextId != null) {
                    val next = positions[nextId]?.let { middle + it - own } ?: (size.height * 2)
                    line(from = middle, to = next, progress = lineProgress(true))
                }
            }
            // After the line, which stays while the row is away.
            .garageSharedRow(sharedKey(record.id, RecordPart.Container), record.placeInList)
            .clickable(role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        RecordTypeIcon(record.type, size = IconSize, iconModifier = Modifier.garageSharedElement(sharedKey(record.id, RecordPart.Icon)))
        Column(Modifier.weight(1f).padding(vertical = GarageDesignTheme.spacing.xs)) {
            Text(
                highlightMatch(recordTitle(record), highlight),
                style = GarageDesignTheme.typography.label,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(formatShortDate(record.date), style = GarageDesignTheme.typography.caption)
        }
        Amount(record.cost, Modifier.garageSharedBounds(sharedKey(record.id, RecordPart.Amount)))
    }
}

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun TimelineRowPreview() {
    val records = listOf(
        MaintenanceRecord("1", "v", "2026-10-15", 0, "", 50.0, items = listOf(MaintenanceItem("Resonator install")), type = RecordType.Upgrade),
        MaintenanceRecord("2", "v", "2026-10-12", 0, "", 123456.75, items = listOf(MaintenanceItem("Full front and rear brake discs with ceramic pads"))),
        MaintenanceRecord("3", "v", "2026-10-12", 0, "", 5.0, items = listOf(MaintenanceItem("Car wash")), type = RecordType.Detailing),
    )
    val positions = remember { TimelinePositions() }
    Column(Modifier.padding(16.dp)) {
        records.forEachIndexed { index, record ->
            TimelineRow(
                record,
                previousId = records.getOrNull(index - 1)?.id,
                nextId = records.getOrNull(index + 1)?.id,
                positions = positions,
                onClick = {},
                modifier = Modifier.timelinePosition(positions, record.id),
                highlight = "install",
            )
        }
    }
}
