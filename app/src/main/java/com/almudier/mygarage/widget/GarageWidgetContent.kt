package com.almudier.mygarage.widget

import android.os.Build
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.preview.ExperimentalGlancePreviewApi
import androidx.glance.preview.Preview
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.almudier.mygarage.MainActivity
import com.almudier.mygarage.R
import com.almudier.mygarage.core.domain.maintenance.DEFAULT_SERVICE_INTERVALS
import com.almudier.mygarage.core.domain.maintenance.MonthSpend
import com.almudier.mygarage.core.domain.maintenance.ReminderStatus
import com.almudier.mygarage.core.domain.maintenance.monthlySpend
import com.almudier.mygarage.core.domain.maintenance.reminderStatuses
import com.almudier.mygarage.core.domain.maintenance.totalsByType
import com.almudier.mygarage.core.domain.vehicle.MaintenanceItem
import com.almudier.mygarage.core.domain.vehicle.MaintenanceRecord
import com.almudier.mygarage.core.domain.vehicle.RecordType
import com.almudier.mygarage.core.presentation.shared.accentOf
import com.almudier.mygarage.core.presentation.shared.formatMoney
import com.almudier.mygarage.core.presentation.shared.pluralLabel
import com.almudier.mygarage.core.presentation.shared.reminderColorOf
import com.almudier.mygarage.core.presentation.shared.reminderDueText
import java.time.LocalDate
import java.util.Locale
import java.time.format.TextStyle as MonthNameStyle

@Composable
internal fun GarageWidgetContent(state: GarageWidgetState) {
    val size = LocalSize.current

    when (state) {
        is GarageWidgetState.Ready -> when (widgetLayout(size, fontScale())) {
            WidgetLayout.SMALL -> SmallContent(state, size)
            WidgetLayout.MEDIUM -> MediumContent(state, size)
            WidgetLayout.LARGE -> LargeContent(state, size)
        }
        GarageWidgetState.NoCar -> MessageContent(R.string.widget_no_car, R.string.widget_no_car_hint, size)
        GarageWidgetState.LoadFailed -> MessageContent(R.string.widget_load_failed, R.string.widget_load_failed_hint, size)
    }
}

@Composable
private fun SmallContent(state: GarageWidgetState.Ready, size: DpSize) {
    val fontScale = fontScale()
    val room = smallRoom(size, fontScale)
    val onHero = themed { it.onHero }
    val textWidth = size.width - (WidgetSizes.PADDING + WidgetSizes.SMALL_TEXT_INSET) * 2

    WidgetBox(themed { it.hero }, WidgetSizes.PADDING) {
        Column(GlanceModifier.fillMaxSize()) {
            Column(GlanceModifier.fillMaxWidth().defaultWeight().padding(horizontal = WidgetSizes.SMALL_TEXT_INSET).padding(top = WidgetSizes.SMALL_TEXT_INSET)) {
                if (room.showName) {
                    CarName(state.carName, textWidth)
                    Spacer(GlanceModifier.height((room.totalHeight - lineHeight(WidgetSizes.TOTAL_SMALL, fontScale)).coerceIn(0.dp, 10.dp)))
                }
                if (room.showLabel) TotalLabel(textWidth)
                Total(state, WidgetSizes.TOTAL_SMALL, textWidth, room.totalHeight)
            }
            UrgentStrip(state, size.width - WidgetSizes.PADDING * 2, room)
        }
    }
}

/** The most urgent service, or one line saying why there is none. */
@Composable
private fun UrgentStrip(state: GarageWidgetState.Ready, width: Dp, room: SmallRoom) {
    val context = LocalContext.current
    val fontScale = fontScale()
    val padding = if (width < 120.dp) 8.dp else 12.dp
    val textWidth = width - padding * 2
    val urgent = state.urgent

    Column(
        GlanceModifier.fillMaxWidth().height(room.stripHeight).innerShape(themed { it.surface }).padding(horizontal = padding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (urgent != null) {
            val due = reminderDueText(urgent, context.resources)
            val textSize = fittingSize(listOf(urgent.interval.name, due), room.stripTextSize, textWidth, fontScale)
            Line(urgent.interval.name, textSize, themed { it.text }, FontWeight.Bold)
            Line(due, textSize, urgent.color)
        } else {
            val text = context.getString(if (state.isNothingLogged) R.string.widget_nothing_logged else R.string.widget_all_on_track)
            val oneLine = fittingSize(text, room.stripTextSize, textWidth, fontScale)
            val textSize = generateSequence(room.stripTextSize) { it - 0.5f }
                .takeWhile { it > oneLine }
                .firstOrNull { lineCount(text, it, textWidth, fontScale) <= 2 } ?: oneLine
            Text(
                text,
                style = TextStyle(
                    color = if (state.isNothingLogged) themed { it.dim } else themed { it.good },
                    fontSize = textSize.sp,
                    fontWeight = FontWeight.Medium,
                ),
                maxLines = 2,
            )
        }
    }
}

@Composable
private fun MediumContent(state: GarageWidgetState.Ready, size: DpSize) {
    val room = mediumRoom(size, fontScale())
    val width = size.width - WidgetSizes.PADDING * 2
    val heroWidth = width * 0.515f
    val listWidth = width - heroWidth - WidgetSizes.MEDIUM_LIST_START - WidgetSizes.LIST_INSET

    WidgetBox(themed { it.surface }, WidgetSizes.PADDING) {
        Row(GlanceModifier.fillMaxSize()) {
            val textWidth = heroWidth - WidgetSizes.HERO_PADDING_X * 2
            Column(
                GlanceModifier.width(heroWidth).fillMaxHeight().innerShape(themed { it.hero })
                    .padding(horizontal = WidgetSizes.HERO_PADDING_X, vertical = WidgetSizes.HERO_PADDING_Y),
            ) {
                CarName(state.carName, textWidth)
                Spacer(GlanceModifier.defaultWeight())
                if (room.showLabel) TotalLabel(textWidth)
                Total(state, WidgetSizes.TOTAL_MEDIUM, textWidth, room.totalHeight)
                if (room.showMonth) ThisMonth(state, textWidth)
            }
            Box(
                GlanceModifier.defaultWeight().fillMaxHeight().padding(start = WidgetSizes.MEDIUM_LIST_START, end = WidgetSizes.LIST_INSET),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (state.isNothingLogged) NothingLogged(listWidth) else StackedServices(state.reminders.take(room.services), listWidth)
            }
        }
    }
}

/** Services with the due date under the name. */
@Composable
private fun StackedServices(reminders: List<ReminderStatus>, width: Dp) {
    val resources = LocalContext.current.resources
    val textSize = fittingSize(reminders.flatMap { listOf(it.interval.name, reminderDueText(it, resources)) }, WidgetSizes.BODY, width, fontScale())

    Column(GlanceModifier.fillMaxSize()) {
        reminders.forEachIndexed { index, reminder ->
            if (index > 0) Divider()
            Column(GlanceModifier.fillMaxWidth().defaultWeight(), verticalAlignment = Alignment.CenterVertically) {
                Line(reminder.interval.name, textSize, themed { it.text }, FontWeight.Bold)
                Line(reminderDueText(reminder, resources), textSize, reminder.color)
            }
        }
    }
}

@Composable
private fun LargeContent(state: GarageWidgetState.Ready, size: DpSize) {
    val fontScale = fontScale()
    val width = size.width - WidgetSizes.PADDING * 2
    val prices = RecordType.entries.associateWith { formatMoney(state.byType[it] ?: 0.0, state.currency) }
    val tileText = tileTextSize(prices.values.toList(), width, fontScale)
    val room = largeRoom(size, fontScale, tilesFit = tileText != null)
    val listWidth = width - WidgetSizes.LIST_INSET * 2

    WidgetBox(themed { it.surface }, WidgetSizes.PADDING) {
        Column(GlanceModifier.fillMaxSize()) {
            LargeHero(state, width, room.heroHeight)
            if (room.showTiles && tileText != null) {
                Spacer(GlanceModifier.height(WidgetSizes.TILE_GAP))
                TypeTiles(prices, tileText)
            }
            Spacer(GlanceModifier.height(WidgetSizes.LIST_GAP))
            Box(
                GlanceModifier.fillMaxWidth().defaultWeight().padding(horizontal = WidgetSizes.LIST_INSET),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (state.isNothingLogged) NothingLogged(listWidth) else ServiceRows(state.reminders.take(room.services), listWidth)
            }
        }
    }
}

@Composable
private fun LargeHero(state: GarageWidgetState.Ready, width: Dp, height: Dp) {
    val monthWidth = monthWidth(width)
    val chartWidth = monthWidth * state.months.size
    // Each month carries half a gap on both sides; the last one gives its half back, so the chart ends at the padding.
    val endPadding = WidgetSizes.HERO_PADDING_X - WidgetSizes.BAR_GAP / 2
    val textWidth = width - WidgetSizes.HERO_PADDING_X - endPadding
    val totalWidth = textWidth - chartWidth - 8.dp

    Column(
        GlanceModifier.fillMaxWidth().height(height).innerShape(themed { it.hero })
            .padding(start = WidgetSizes.HERO_PADDING_X, end = endPadding, top = WidgetSizes.HERO_PADDING_Y, bottom = WidgetSizes.HERO_PADDING_Y),
    ) {
        CarName(state.carName, textWidth)
        Row(GlanceModifier.fillMaxWidth().defaultWeight(), verticalAlignment = Alignment.Bottom) {
            Column(GlanceModifier.defaultWeight()) {
                TotalLabel(totalWidth)
                Total(state, WidgetSizes.TOTAL_LARGE, totalWidth, Dp.Infinity)
                ThisMonth(state, totalWidth)
            }
            MonthChart(state.months, monthWidth)
        }
    }
}

@Composable
private fun MonthChart(months: List<MonthSpend>, monthWidth: Dp) {
    val highest = months.maxOf { it.total }
    val names = months.map { it.month.month.getDisplayName(MonthNameStyle.SHORT, Locale.ENGLISH) }
    val nameSize = fittingSize(names, WidgetSizes.MONTH, monthWidth - 4.dp, fontScale())

    Row(verticalAlignment = Alignment.Bottom) {
        months.forEachIndexed { index, month ->
            Column(GlanceModifier.width(monthWidth), horizontalAlignment = Alignment.CenterHorizontally) {
                MonthBar(month, highest, monthWidth - WidgetSizes.BAR_GAP)
                Spacer(GlanceModifier.height(WidgetSizes.MONTH_GAP))
                Line(names[index], nameSize, themed { it.onHero }, modifier = GlanceModifier.fillMaxWidth(), align = TextAlign.Center)
            }
        }
    }
}

/** One month, split by type from bottom to top; a thin pale stub when nothing was spent. */
@Composable
private fun MonthBar(month: MonthSpend, highest: Double, width: Dp) {
    val parts = barHeights(month, highest, WidgetSizes.BAR_HEIGHT).entries.sortedByDescending { it.key.ordinal }

    Column(GlanceModifier.width(width)) {
        if (parts.isEmpty()) {
            // A tint can't be see-through, so the pale colour is mixed here.
            val stub = themed { it.onHero.copy(alpha = 0.65f).compositeOver(it.hero) }
            Spacer(GlanceModifier.width(width).height(WidgetSizes.STUB_HEIGHT).shape(R.drawable.widget_bar, stub))
        }
        parts.forEachIndexed { index, (type, height) ->
            if (index > 0) Spacer(GlanceModifier.height(WidgetSizes.BAR_SEGMENT_GAP))
            val part = GlanceModifier.width(width).height(height)
            val color = themed { it.accentOf(type).onHero }
            Spacer(
                when {
                    parts.size == 1 -> part.shape(R.drawable.widget_bar, color)
                    index == 0 -> part.shape(R.drawable.widget_bar_top, color)
                    index == parts.lastIndex -> part.shape(R.drawable.widget_bar_bottom, color)
                    else -> part.background(color)
                },
            )
        }
    }
}

/** What was spent on each type: icon and price on one line. */
@Composable
private fun TypeTiles(prices: Map<RecordType, String>, textSize: Float) {
    val context = LocalContext.current

    Row(GlanceModifier.fillMaxWidth().height(tileHeight(fontScale()))) {
        prices.entries.forEachIndexed { index, (type, price) ->
            if (index > 0) Spacer(GlanceModifier.width(WidgetSizes.TILE_GAP))
            Row(
                GlanceModifier.defaultWeight().fillMaxHeight().innerShape(themed { it.accentOf(type).container }),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    ImageProvider(type.widgetIcon),
                    contentDescription = context.getString(type.pluralLabel),
                    modifier = GlanceModifier.size(WidgetSizes.TILE_ICON),
                    colorFilter = ColorFilter.tint(themed { it.accentOf(type).content }),
                )
                Spacer(GlanceModifier.width(WidgetSizes.TILE_ICON_GAP))
                Line(price, textSize, themed { it.accentOf(type).onContainer }, FontWeight.Bold)
            }
        }
    }
}

/** Services on one line each: the name, and when it is due at the end. */
@Composable
private fun ServiceRows(reminders: List<ReminderStatus>, width: Dp) {
    val resources = LocalContext.current.resources
    val textSize = fittingSize(
        reminders.map { it.interval.name + reminderDueText(it, resources) },
        WidgetSizes.BODY,
        width - WidgetSizes.COLUMN_GAP,
        fontScale(),
    )

    Column(GlanceModifier.fillMaxSize()) {
        reminders.forEachIndexed { index, reminder ->
            if (index > 0) Divider()
            Row(GlanceModifier.fillMaxWidth().defaultWeight(), verticalAlignment = Alignment.CenterVertically) {
                Line(reminder.interval.name, textSize, themed { it.text }, FontWeight.Bold, GlanceModifier.defaultWeight())
                Spacer(GlanceModifier.width(WidgetSizes.COLUMN_GAP))
                Line(reminderDueText(reminder, resources), textSize, reminder.color)
            }
        }
    }
}

@Composable
private fun NothingLogged(width: Dp) {
    val text = LocalContext.current.getString(R.string.widget_nothing_logged)

    Line(text, fittingSize(text, WidgetSizes.BODY, width, fontScale()), themed { it.dim }, FontWeight.Medium)
}

/** Why there is no car to show, and what a tap does. */
@Composable
private fun MessageContent(title: Int, hint: Int, size: DpSize) {
    val context = LocalContext.current
    val titleText = context.getString(title)
    val hintText = context.getString(hint)
    val wide = size.width >= 230.dp
    val room = messageRoom(size, fontScale(), titleText, hintText, iconBeside = wide)

    WidgetBox(themed { it.surface }, WidgetSizes.MESSAGE_PADDING) {
        if (wide) {
            Row(GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                if (room.showIcon) {
                    MessageIcon()
                    Spacer(GlanceModifier.width(WidgetSizes.MESSAGE_ICON_GAP))
                }
                MessageText(titleText, hintText, room.textScale, GlanceModifier.defaultWeight())
            }
        } else {
            Column(GlanceModifier.fillMaxSize()) {
                if (room.showIcon) MessageIcon()
                Spacer(GlanceModifier.defaultWeight())
                MessageText(titleText, hintText, room.textScale, GlanceModifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun MessageIcon() {
    Box(
        GlanceModifier.size(WidgetSizes.MESSAGE_ICON).shape(R.drawable.widget_circle, themed { it.hero }),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            ImageProvider(R.drawable.widget_icon_car),
            contentDescription = null,
            modifier = GlanceModifier.size(24.dp),
            colorFilter = ColorFilter.tint(themed { it.onHero }),
        )
    }
}

@Composable
private fun MessageText(title: String, hint: String, scale: Float, modifier: GlanceModifier) {
    Column(modifier) {
        Text(title, style = TextStyle(themed { it.text }, (WidgetSizes.NAME * scale).sp, FontWeight.Bold))
        Spacer(GlanceModifier.height(WidgetSizes.MESSAGE_LINE_GAP))
        Text(hint, style = TextStyle(themed { it.dim }, (WidgetSizes.BODY * scale).sp))
    }
}

/** The widget's own surface. A tap anywhere opens the app. */
@Composable
private fun WidgetBox(color: ColorProvider, padding: Dp, content: @Composable () -> Unit) {
    Box(
        GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .shape(R.drawable.widget_background, color)
            .cornerRadius(R.dimen.widget_radius)
            .padding(padding)
            .clickable(actionStartActivity<MainActivity>()),
    ) { content() }
}

@Composable
private fun CarName(name: String, width: Dp) {
    Line(name, nameSize(name, width, fontScale()), themed { it.onHero }, FontWeight.Bold)
}

@Composable
private fun TotalLabel(width: Dp) {
    val text = LocalContext.current.getString(R.string.widget_total_spent)

    Line(text, fittingSize(text, WidgetSizes.BODY, width, fontScale()), themed { it.onHero })
}

@Composable
private fun Total(state: GarageWidgetState.Ready, size: Float, width: Dp, height: Dp) {
    val text = formatMoney(state.total, state.currency)

    Line(text, fittingSize(text, size, width, fontScale(), height), themed { it.onHero }, FontWeight.Bold)
}

@Composable
private fun ThisMonth(state: GarageWidgetState.Ready, width: Dp) {
    val text = LocalContext.current.getString(R.string.widget_this_month, formatMoney(state.thisMonth, state.currency))

    Line(text, fittingSize(text, WidgetSizes.BODY, width, fontScale()), themed { it.onHero }, FontWeight.Medium)
}

@Composable
private fun Line(
    text: String,
    size: Float,
    color: ColorProvider,
    weight: FontWeight = FontWeight.Normal,
    modifier: GlanceModifier = GlanceModifier,
    align: TextAlign = TextAlign.Start,
) {
    Text(text, modifier, TextStyle(color, size.sp, weight, textAlign = align), maxLines = 1)
}

@Composable
private fun Divider() {
    Spacer(GlanceModifier.fillMaxWidth().height(1.dp).background(themed { it.line }))
}

/** `cornerRadius` does nothing below Android 12, so shapes are drawables in a theme colour. */
private fun GlanceModifier.shape(@DrawableRes shape: Int, color: ColorProvider): GlanceModifier =
    background(ImageProvider(shape), colorFilter = ColorFilter.tint(color))

/** A card, tile or strip inside the widget, its corners parallel to those of the widget. */
@Composable
private fun GlanceModifier.innerShape(color: ColorProvider): GlanceModifier {
    val shaped = shape(R.drawable.widget_inner, color)
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return shaped
    val resources = LocalContext.current.resources
    val outer = (resources.getDimension(R.dimen.widget_radius) / resources.displayMetrics.density).dp

    return shaped.cornerRadius((outer - WidgetSizes.PADDING).coerceAtLeast(8.dp))
}

@Composable
private fun fontScale(): Float = LocalContext.current.resources.configuration.fontScale

private val ReminderStatus.color: ColorProvider get() = themed { it.reminderColorOf(state) }

@get:DrawableRes
private val RecordType.widgetIcon: Int
    get() = when (this) {
        RecordType.MAINTENANCE -> R.drawable.widget_icon_maintenance
        RecordType.UPGRADE -> R.drawable.widget_icon_upgrade
        RecordType.DETAILING -> R.drawable.widget_icon_detailing
    }

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 173, heightDp = 172)
@Preview(widthDp = 110, heightDp = 110)
@Composable
private fun SmallWidgetPreview() = GarageWidgetContent(previewState())

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 358, heightDp = 172)
@Preview(widthDp = 373, heightDp = 244)
@Preview(widthDp = 230, heightDp = 110)
@Composable
private fun MediumWidgetPreview() = GarageWidgetContent(previewState())

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 358, heightDp = 364)
@Composable
private fun LargeWidgetPreview() = GarageWidgetContent(previewState())

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 173, heightDp = 172)
@Composable
private fun OnTrackWidgetPreview() = GarageWidgetContent(previewState(oilChange = "2026-10-01"))

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 173, heightDp = 172)
@Preview(widthDp = 358, heightDp = 172)
@Composable
private fun NothingLoggedWidgetPreview() = GarageWidgetContent(previewState(records = emptyList()))

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 173, heightDp = 172)
@Preview(widthDp = 358, heightDp = 172)
@Composable
private fun NoCarWidgetPreview() = GarageWidgetContent(GarageWidgetState.NoCar)

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 173, heightDp = 172)
@Preview(widthDp = 358, heightDp = 172)
@Composable
private fun LoadFailedWidgetPreview() = GarageWidgetContent(GarageWidgetState.LoadFailed)

/** The car of the mockups. The engine oil is overdue unless [oilChange] is recent. */
private fun previewState(
    oilChange: String = "2026-04-10",
    records: List<MaintenanceRecord> = previewRecords(oilChange),
): GarageWidgetState.Ready {
    val today = LocalDate.of(2026, 10, 16)
    return GarageWidgetState.Ready(
        carName = "330e M Sport",
        currency = "JOD",
        byType = totalsByType(records),
        months = monthlySpend(records, 4, today),
        reminders = reminderStatuses(DEFAULT_SERVICE_INTERVALS, records, today),
    )
}

private fun previewRecords(oilChange: String): List<MaintenanceRecord> {
    fun record(date: String, type: RecordType, cost: Double, service: String) =
        MaintenanceRecord(date + service, "car", date, 0, "", cost, items = listOf(MaintenanceItem(service)), type = type)
    return listOf(
        record(oilChange, RecordType.MAINTENANCE, 0.0, "Engine oil"),
        record("2025-11-30", RecordType.MAINTENANCE, 0.0, "Inspection"),
        record("2026-10-10", RecordType.MAINTENANCE, 50.0, "Brake fluid"),
        record("2026-09-05", RecordType.UPGRADE, 1165.0, "Exhaust"),
        record("2026-10-05", RecordType.UPGRADE, 950.0, "Wheels"),
        record("2026-09-06", RecordType.DETAILING, 12.0, "Polish"),
        record("2026-10-06", RecordType.DETAILING, 10.0, "Wash"),
    )
}
