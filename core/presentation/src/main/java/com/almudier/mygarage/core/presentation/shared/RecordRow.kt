package com.almudier.mygarage.core.presentation.shared

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.almudier.mygarage.core.domain.vehicle.MaintenanceItem
import com.almudier.mygarage.core.domain.vehicle.MaintenanceRecord
import com.almudier.mygarage.core.domain.vehicle.RecordType
import com.almudier.mygarage.core.presentation.R
import com.almudier.mygarage.core.presentation.components.layout.GarageListGroup
import com.almudier.mygarage.core.presentation.components.layout.GarageListIcon
import com.almudier.mygarage.core.presentation.components.layout.GarageListItem
import com.almudier.mygarage.core.presentation.motion.garageSharedBounds
import com.almudier.mygarage.core.presentation.motion.garageSharedElement
import com.almudier.mygarage.core.presentation.motion.garageSharedRow
import com.almudier.mygarage.core.presentation.preview.GarageThemeWrapper
import com.almudier.mygarage.core.presentation.preview.ThemePreviews
import com.almudier.mygarage.core.presentation.theme.GarageDesignTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val shortDate = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)

/** "12 Oct" from an ISO date; the raw value if it can't be parsed. */
fun formatShortDate(isoDate: String): String =
    runCatching { LocalDate.parse(isoDate).format(shortDate) }.getOrDefault(isoDate)

/** First item's name, plus "+N" when the record has more items. */
@Composable
fun recordTitle(record: MaintenanceRecord): String {
    val first = record.items.firstOrNull()?.service?.takeIf { it.isNotBlank() }
        ?: record.workshop.ifBlank { stringResource(record.type.label) }
    val more = record.items.size - 1
    return if (more > 0) stringResource(R.string.record_more_items, first, more) else first
}

/**
 * A record in a list: type icon, title, date and amount with currency. [highlight] marks a search
 * match in the title. The row grows into the card of the record's page when it opens; the icon and the amount
 * travel inside it.
 */
@Composable
fun RecordRow(
    record: MaintenanceRecord,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlight: String? = null,
) {
    GarageListItem(
        modifier = modifier.garageSharedRow(sharedKey(record.id, RecordPart.Container), record.placeInList),
        onClick = onClick,
        leading = { RecordTypeIcon(record.type, iconModifier = Modifier.garageSharedElement(sharedKey(record.id, RecordPart.Icon))) },
        headline = {
            Text(highlightMatch(recordTitle(record), highlight), maxLines = 2, overflow = TextOverflow.Ellipsis)
        },
        supporting = { Text(formatShortDate(record.date)) },
        trailing = { Amount(record.totalCost ?: 0.0, Modifier.garageSharedBounds(sharedKey(record.id, RecordPart.Amount))) },
    )
}

/** A record type's icon in a circle of its colour. */
@Composable
fun RecordTypeIcon(type: RecordType, modifier: Modifier = Modifier, size: Dp = 40.dp, iconModifier: Modifier = Modifier) {
    GarageListIcon(type.icon, modifier, tint = type.accent.content, background = type.accent.container, size = size, iconModifier = iconModifier)
}

/** [text] with the part that matches [query] marked. */
@Composable
fun highlightMatch(text: String, query: String?): AnnotatedString {
    val term = query?.trim().orEmpty()
    val start = if (term.isEmpty()) -1 else text.indexOf(term, ignoreCase = true)
    if (start < 0) return AnnotatedString(text)
    val mark = GarageDesignTheme.colors.primaryMuted
    return buildAnnotatedString {
        append(text.substring(0, start))
        withStyle(SpanStyle(background = mark, fontWeight = FontWeight.SemiBold)) { append(text.substring(start, start + term.length)) }
        append(text.substring(start + term.length))
    }
}

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun RecordRowPreview() {
    Column {
        GarageListGroup {
            RecordRow(
                MaintenanceRecord("1", "v", "2026-10-12", 48600, "Bavaria Motors", 35.0, items = listOf(MaintenanceItem("Brake fluid", 20.0, 15.0))),
                onClick = {}, highlight = "brake",
            )
            RecordRow(
                MaintenanceRecord("2", "v", "2026-10-12", 0, "Tune Lab", 650.0, items = listOf(MaintenanceItem("Valvetronic catback exhaust", 560.0, 90.0)), type = RecordType.Upgrade),
                onClick = {},
            )
            RecordRow(
                MaintenanceRecord("3", "v", "2026-09-27", 0, "", 5.0, items = listOf(MaintenanceItem("Car wash", 5.0)), type = RecordType.Detailing),
                onClick = {},
            )
        }
    }
}
