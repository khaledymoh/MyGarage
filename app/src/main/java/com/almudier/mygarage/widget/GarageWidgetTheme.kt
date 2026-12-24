package com.almudier.mygarage.widget

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.glance.unit.ColorProvider
import com.almudier.mygarage.core.domain.maintenance.MonthSpend
import com.almudier.mygarage.core.domain.vehicle.RecordType
import com.almudier.mygarage.core.presentation.theme.GarageColors
import com.almudier.mygarage.core.presentation.theme.GARAGE_COLORS_DARK
import com.almudier.mygarage.core.presentation.theme.GARAGE_COLORS_LIGHT
import androidx.glance.color.ColorProvider as DayNightColorProvider

/** Height of a line of text, with the padding Android adds around it, as a share of the font size. */
private const val LINE_HEIGHT = 1.35f

/** A colour of the app's palettes that follows the phone's light or dark mode: `themed { it.hero }`. */
internal fun themed(pick: (GarageColors) -> Color): ColorProvider =
    DayNightColorProvider(day = pick(GARAGE_COLORS_LIGHT), night = pick(GARAGE_COLORS_DARK))

/** Sizes of the approved mockups. Text sizes are in sp. */
internal object WidgetSizes {
    val PADDING = 10.dp
    val MESSAGE_PADDING = 16.dp
    val HERO_PADDING_X = 14.dp
    val HERO_PADDING_Y = 12.dp
    val SMALL_TEXT_INSET = 4.dp
    val HERO_HEIGHT = 134.dp
    val HERO_GAP = 6.dp
    val TILE_GAP = 8.dp
    val TILE_HEIGHT = 40.dp
    val TILE_ICON = 17.dp
    val TILE_ICON_GAP = 5.dp
    val TILE_PADDING = 6.dp
    val LIST_GAP = 4.dp
    val LIST_INSET = 6.dp
    val MEDIUM_LIST_START = 14.dp
    val STRIP_HEIGHT = 48.dp
    val STRIP_INSET = 8.dp
    val COLUMN_GAP = 12.dp
    val BAR_GAP = 6.dp
    val BAR_SEGMENT_GAP = 2.dp
    val BAR_MIN_SEGMENT = 4.dp
    val BAR_HEIGHT = 56.dp
    val STUB_HEIGHT = 3.dp
    val MONTH_GAP = 4.dp
    val MESSAGE_ICON = 44.dp
    val MESSAGE_ICON_GAP = 14.dp
    val MESSAGE_LINE_GAP = 2.dp

    const val NAME = 15f

    /** A long name shrinks to this, whatever the font scale, before its end is left out. */
    const val NAME_MIN = 12f
    const val BODY = 14f
    const val MONTH = 12f
    const val TOTAL_SMALL = 28f
    const val TOTAL_MEDIUM = 27f
    const val TOTAL_LARGE = 30f
    const val TILE_MIN = 10f
}

// ---- text

/** Rough width of [text] as a share of the font size, a little on the wide side: phones use different fonts. */
private fun widthInEm(text: String): Float = text.sumOf { char ->
    when (char) {
        ' ', '\u00A0' -> 0.27
        in "iljtfrI.,:;'’|!()-" -> 0.32
        in "mwMW" -> 0.9
        in 'A'..'Z' -> 0.68
        else -> 0.58
    }
}.toFloat()

internal fun textWidth(text: String, size: Float, fontScale: Float): Dp = (widthInEm(text) * size * fontScale).dp

internal fun lineHeight(size: Float, fontScale: Float): Dp = (size * LINE_HEIGHT * fontScale).dp

/**
 * The font size at which [text] is complete on one line of [width] and no higher than [height]: [normal], or smaller.
 * Glance can't size text by itself.
 */
internal fun fittingSize(text: String, normal: Float, width: Dp, fontScale: Float, height: Dp = Dp.Infinity): Float {
    val byWidth = if (text.isEmpty()) normal else width.value / (widthInEm(text) * fontScale)
    val byHeight = height.value / (LINE_HEIGHT * fontScale)
    return minOf(normal, byWidth, byHeight).coerceAtLeast(1f)
}

/** One size for several texts that belong together, so no line looks different from the next. */
internal fun fittingSize(texts: List<String>, normal: Float, width: Dp, fontScale: Float): Float =
    texts.minOfOrNull { fittingSize(it, normal, width, fontScale) } ?: normal

/** How many lines [text] takes when it wraps between words. A word wider than [width] never fits. */
internal fun lineCount(text: String, size: Float, width: Dp, fontScale: Float): Int {
    var lines = 1
    var line = ""
    text.split(' ').forEach { word ->
        val longer = if (line.isEmpty()) word else "$line $word"
        when {
            textWidth(longer, size, fontScale) <= width -> line = longer
            line.isEmpty() -> return Int.MAX_VALUE
            textWidth(word, size, fontScale) > width -> return Int.MAX_VALUE
            else -> {
                lines++
                line = word
            }
        }
    }
    return lines
}

// ---- what fits

internal enum class WidgetLayout { SMALL, MEDIUM, LARGE }

/**
 * The layout for a widget of [size]. Large starts at 300dp high, because two rows of a home screen can be 244dp. It falls
 * back to medium when a large font leaves no room for a single service.
 */
internal fun widgetLayout(size: DpSize, fontScale: Float): WidgetLayout = when {
    size.width < 230.dp -> WidgetLayout.SMALL
    size.height < 300.dp || largeRoom(size, fontScale, tilesFit = false).services == 0 -> WidgetLayout.MEDIUM
    else -> WidgetLayout.LARGE
}

/** @property totalHeight the most the total may take. */
internal data class SmallRoom(
    val showName: Boolean,
    val showLabel: Boolean,
    val totalHeight: Dp,
    val stripHeight: Dp,
    val stripTextSize: Float,
)

/** Leaves out "Total spent", then the name. The total and the strip stay, and shrink if they must. */
internal fun smallRoom(size: DpSize, fontScale: Float): SmallRoom {
    val height = size.height - WidgetSizes.PADDING * 2
    val stripText = minOf(WidgetSizes.BODY, ((height / 2 - WidgetSizes.STRIP_INSET) / 2).value / (LINE_HEIGHT * fontScale))
    val strip = (lineHeight(stripText, fontScale) * 2 + WidgetSizes.STRIP_INSET).coerceAtLeast(min(WidgetSizes.STRIP_HEIGHT, height * 0.4f))
    val free = height - strip - WidgetSizes.SMALL_TEXT_INSET * 2
    val name = lineHeight(WidgetSizes.NAME, fontScale)
    val label = lineHeight(WidgetSizes.BODY, fontScale)
    val total = lineHeight(WidgetSizes.TOTAL_SMALL, fontScale)
    val showLabel = name + label + total <= free
    val showName = name + total <= free
    return SmallRoom(
        showName = showName,
        showLabel = showLabel,
        totalHeight = free - (if (showName) name else 0.dp) - (if (showLabel) label else 0.dp),
        stripHeight = strip,
        stripTextSize = stripText,
    )
}

/** @property totalHeight the most the total may take. */
internal data class MediumRoom(val showLabel: Boolean, val showMonth: Boolean, val totalHeight: Dp, val services: Int)

/** Leaves out services down to one, "Total spent", then this month's spend. */
internal fun mediumRoom(size: DpSize, fontScale: Float): MediumRoom {
    val height = size.height - WidgetSizes.PADDING * 2
    val free = height - WidgetSizes.HERO_PADDING_Y * 2
    val name = lineHeight(WidgetSizes.NAME, fontScale)
    val line = lineHeight(WidgetSizes.BODY, fontScale)
    val total = lineHeight(WidgetSizes.TOTAL_MEDIUM, fontScale)
    val showLabel = name + line + total + line <= free
    val showMonth = name + total + line <= free
    return MediumRoom(
        showLabel = showLabel,
        showMonth = showMonth,
        totalHeight = free - name - (if (showLabel) line else 0.dp) - (if (showMonth) line else 0.dp),
        services = (height / (line * 2 + 8.dp)).toInt().coerceIn(1, 3),
    )
}

/** @property services how many services fit; 0 when not even one does. */
internal data class LargeRoom(val heroHeight: Dp, val showTiles: Boolean, val services: Int)

/** Leaves out services down to one, then the type tiles. [tilesFit] says whether their prices fit side by side. */
internal fun largeRoom(size: DpSize, fontScale: Float, tilesFit: Boolean): LargeRoom {
    val hero = (
        WidgetSizes.HERO_PADDING_Y * 2 + WidgetSizes.HERO_GAP + lineHeight(WidgetSizes.NAME, fontScale) +
            lineHeight(WidgetSizes.TOTAL_LARGE, fontScale) + lineHeight(WidgetSizes.BODY, fontScale) * 2
        ).coerceAtLeast(WidgetSizes.HERO_HEIGHT)
    val free = size.height - WidgetSizes.PADDING * 2 - hero - WidgetSizes.LIST_GAP
    val row = lineHeight(WidgetSizes.BODY, fontScale) + 13.dp
    val most = if (size.height >= 400.dp) 5 else 4
    val belowTiles = free - WidgetSizes.TILE_GAP - tileHeight(fontScale)
    val showTiles = tilesFit && belowTiles >= row
    val services = ((if (showTiles) belowTiles else free) / row).toInt().coerceIn(0, most)
    return LargeRoom(hero, showTiles, services)
}

/** The font size of a car's name: smaller when it is long, but not so small that it can't be read; then its end is left out. */
internal fun nameSize(name: String, width: Dp, fontScale: Float): Float =
    fittingSize(name, WidgetSizes.NAME, width, fontScale).coerceAtLeast(minOf(WidgetSizes.NAME, WidgetSizes.NAME_MIN / fontScale))

internal fun tileHeight(fontScale: Float): Dp =
    (lineHeight(WidgetSizes.BODY, fontScale) + WidgetSizes.TILE_PADDING * 2).coerceAtLeast(WidgetSizes.TILE_HEIGHT)

/** The font size of the three type tiles in [width], or null when a price would be too small to read. */
internal fun tileTextSize(prices: List<String>, width: Dp, fontScale: Float): Float? {
    val tile = (width - WidgetSizes.TILE_GAP * (prices.size - 1)) / prices.size
    val text = tile - WidgetSizes.TILE_PADDING * 2 - WidgetSizes.TILE_ICON - WidgetSizes.TILE_ICON_GAP
    return fittingSize(prices, WidgetSizes.BODY, text, fontScale).takeIf { it * fontScale >= WidgetSizes.TILE_MIN }
}

/** Width of one month of the chart, with the gap to the next: 30dp, less in a narrow widget so the total keeps its room. */
internal fun monthWidth(heroWidth: Dp): Dp = (heroWidth * 0.09f).coerceIn(20.dp, 30.dp)

/** @property textScale how much of their normal size the title and the hint keep. */
internal data class MessageRoom(val showIcon: Boolean, val textScale: Float)

/** Leaves out the icon when the texts would have to shrink much for it. [iconBeside] or above the texts. */
internal fun messageRoom(size: DpSize, fontScale: Float, title: String, hint: String, iconBeside: Boolean): MessageRoom {
    val width = size.width - WidgetSizes.MESSAGE_PADDING * 2
    val height = size.height - WidgetSizes.MESSAGE_PADDING * 2
    val icon = WidgetSizes.MESSAGE_ICON + WidgetSizes.MESSAGE_ICON_GAP
    fun fits(scale: Float, width: Dp, height: Dp, mostTitleLines: Int = Int.MAX_VALUE): Boolean {
        val titleLines = lineCount(title, WidgetSizes.NAME * scale, width, fontScale)
        if (titleLines > mostTitleLines) return false
        val hintLines = lineCount(hint, WidgetSizes.BODY * scale, width, fontScale)
        if (titleLines == Int.MAX_VALUE || hintLines == Int.MAX_VALUE) return false
        return lineHeight(WidgetSizes.NAME * scale, fontScale) * titleLines + WidgetSizes.MESSAGE_LINE_GAP +
            lineHeight(WidgetSizes.BODY * scale, fontScale) * hintLines <= height
    }
    val scales = (20 downTo 6).map { it / 20f }
    val textWidth = if (iconBeside) width - icon else width
    val textHeight = if (iconBeside) height else height - icon
    val iconScales = scales.filter { it >= 0.85f }
    // A slightly smaller title on one line looks better than one that leaves a single word on the second.
    val withIcon = iconScales.firstOrNull { it >= 0.9f && fits(it, textWidth, textHeight, mostTitleLines = 1) }
        ?: iconScales.firstOrNull { fits(it, textWidth, textHeight) }
    if (withIcon != null) return MessageRoom(showIcon = true, textScale = withIcon)
    return MessageRoom(showIcon = false, textScale = scales.firstOrNull { fits(it, width, height) } ?: scales.last())
}

// ---- bars

/**
 * Heights of a month's bar parts, for the types it has spend for. With the gaps between them, the highest month, [highest],
 * fills [height] and the others are in proportion. A small part keeps a minimum height, taken from the largest one.
 */
internal fun barHeights(month: MonthSpend, highest: Double, height: Dp): Map<RecordType, Dp> {
    val spent = month.byType.filterValues { it > 0 }
    if (spent.isEmpty() || highest <= 0) return emptyMap()
    val bar = height * (month.total / highest).toFloat() - WidgetSizes.BAR_SEGMENT_GAP * (spent.size - 1)
    val heights = spent.mapValues { (_, value) -> (bar * (value / month.total).toFloat()).coerceAtLeast(WidgetSizes.BAR_MIN_SEGMENT) }
    val over = heights.values.fold(0.dp) { sum, part -> sum + part } - bar
    val largest = spent.maxBy { it.value }.key
    return heights + (largest to (heights.getValue(largest) - over).coerceAtLeast(WidgetSizes.BAR_MIN_SEGMENT))
}
