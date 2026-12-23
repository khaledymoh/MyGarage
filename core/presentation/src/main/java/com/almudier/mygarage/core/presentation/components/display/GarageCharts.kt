package com.almudier.mygarage.core.presentation.components.display

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.almudier.mygarage.core.presentation.motion.rememberBarMotion
import com.almudier.mygarage.core.presentation.motion.rememberPlayOnce
import com.almudier.mygarage.core.presentation.preview.GarageThemeWrapper
import com.almudier.mygarage.core.presentation.preview.ThemePreviews
import com.almudier.mygarage.core.presentation.theme.GarageAccent
import com.almudier.mygarage.core.presentation.theme.GarageDesignTheme
import kotlinx.coroutines.flow.map

/** One part of a bar. [value] can be in any unit; only its share of the bar or chart matters. */
@Immutable
data class BarSegment(val value: Float, val color: Color)

private val ProgressHeight = 6.dp
private val StackedHeight = 12.dp
private val StackedGap = 3.dp
private val StackedMinSegment = 10.dp
private val ColumnGap = 7.dp
private val ColumnSegmentGap = 2.dp
private val ColumnMinSegment = 5.dp
private val ColumnStub = 3.dp
private val ColumnRadius = 4.dp
private val MaxColumnWidth = 36.dp

/** Thin linear progress. [progress] is clamped to 0..1. It grows from zero the first time it is shown. */
@Composable
fun GarageProgressBar(progress: Float, color: Color, modifier: Modifier = Modifier) {
    val track = GarageDesignTheme.colors.line
    val radius = GarageDesignTheme.radius.xxs
    val motion = rememberBarMotion(listOf(progress.coerceIn(0f, 1f)), play = rememberPlayOnce())
    Canvas(modifier.fillMaxWidth().height(ProgressHeight)) {
        val corner = CornerRadius(radius.toPx())
        drawRoundRect(track, cornerRadius = corner)
        val width = size.width * motion[0]
        if (width > 0f) {
            drawRoundRect(color, topLeft = Offset(startX(0f, width), 0f), size = Size(width, size.height), cornerRadius = corner)
        }
    }
}

/**
 * One horizontal bar split into segments, which grow from the start edge the first time it is
 * shown. A small segment keeps a minimum width, so it never disappears next to a large one.
 */
@Composable
fun GarageStackedBar(segments: List<BarSegment>, modifier: Modifier = Modifier) {
    val track = GarageDesignTheme.colors.line
    val radius = GarageDesignTheme.radius.xxs
    val total = segments.sumOf { it.value.coerceAtLeast(0f).toDouble() }.toFloat()
    val shares = segments.map { if (total > 0f) it.value.coerceAtLeast(0f) / total else 0f }
    val motion = rememberBarMotion(shares, play = rememberPlayOnce())
    Canvas(modifier.fillMaxWidth().height(StackedHeight)) {
        val corner = CornerRadius(radius.toPx())
        if (total <= 0f) {
            drawRoundRect(track, cornerRadius = corner)
            return@Canvas
        }
        val gap = StackedGap.toPx()
        // The lengths on their way to their shares. They add up to less than 1 only while the bar grows.
        val lengths = shares.indices.map { motion[it] }
        val grown = lengths.sum()
        if (grown <= 0f) return@Canvas
        val available = size.width - gap * (lengths.count { it > 0f } - 1)
        val fullWidths = lengths.mapIndexed { i, length ->
            val minWidth = if (shares[i] > 0f) StackedMinSegment.toPx() * (length / shares[i]).coerceAtMost(1f) else 0f
            (length / grown * available).coerceAtLeast(minWidth)
        }
        val scale = available / fullWidths.sum() * grown.coerceAtMost(1f)
        var x = 0f
        segments.forEachIndexed { i, segment ->
            val width = fullWidths[i] * scale
            if (width > 0f) {
                drawRoundRect(segment.color, topLeft = Offset(startX(x, width), 0f), size = Size(width, size.height), cornerRadius = corner)
                x += width + gap
            }
        }
    }
}

/** Mirrors a horizontal position when the layout runs right to left. */
private fun DrawScope.startX(x: Float, width: Float) =
    if (layoutDirection == LayoutDirection.Rtl) size.width - x - width else x

/**
 * Vertical stacked columns with labels underneath. Each column lists segments bottom → top. An
 * empty column shows a thin stub in [stubColor]. The columns grow from the base the first time the
 * chart is shown. The colours are parameters so the chart also works on the hero card.
 *
 * @param highlightIndex the column whose label stands out.
 */
@Composable
fun GarageBarChart(
    columns: List<List<BarSegment>>,
    labels: List<String>,
    modifier: Modifier = Modifier,
    highlightIndex: Int? = null,
    chartHeight: Dp = 96.dp,
    stubColor: Color = GarageDesignTheme.colors.outline,
    labelColor: Color = GarageDesignTheme.colors.dim,
    highlightColor: Color = GarageDesignTheme.colors.text,
) {
    val groupSize = columns.maxOfOrNull { it.size }?.coerceAtLeast(1) ?: 1
    val highest = columns.maxOfOrNull { column -> column.sumOf { it.value.toDouble() } }?.toFloat()?.coerceAtLeast(1f) ?: 1f
    val shares = columns.flatMap { column -> List(groupSize) { i -> (column.getOrNull(i)?.value ?: 0f) / highest } }
    val motion = rememberBarMotion(shares, play = rememberPlayOnce(), groupSize = groupSize)
    val outline = remember { Path() }
    Column(modifier.fillMaxWidth()) {
        Canvas(Modifier.fillMaxWidth().height(chartHeight)) {
            if (columns.isEmpty()) return@Canvas
            val gap = ColumnGap.toPx()
            val slot = (size.width - gap * (columns.size - 1)) / columns.size
            val width = slot.coerceAtMost(MaxColumnWidth.toPx())
            val corner = CornerRadius(ColumnRadius.toPx())
            val segmentGap = ColumnSegmentGap.toPx()
            val minHeight = ColumnMinSegment.toPx()
            val tallest = size.height - segmentGap * (groupSize - 1)
            columns.forEachIndexed { column, segments ->
                val x = startX(column * (slot + gap) + (slot - width) / 2, width)
                val heights = segments.indices.map { i ->
                    val share = motion[column * groupSize + i]
                    if (share > 0f) (share * tallest).coerceAtLeast(minHeight) else 0f
                }
                val shown = heights.count { it > 0f }
                if (shown > 0) {
                    val top = size.height - heights.sum() - segmentGap * (shown - 1)
                    outline.rewind()
                    outline.addRoundRect(RoundRect(x, top, x + width, size.height, corner))
                    clipPath(outline) {
                        var bottom = size.height
                        segments.forEachIndexed { i, segment ->
                            if (heights[i] > 0f) {
                                drawRect(segment.color, Offset(x, bottom - heights[i]), Size(width, heights[i]))
                                bottom -= heights[i] + segmentGap
                            }
                        }
                    }
                }
                if (segments.none { it.value > 0f }) {
                    val stub = ColumnStub.toPx()
                    drawRoundRect(stubColor, Offset(x, size.height - stub), Size(width, stub), CornerRadius(stub / 2))
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(ColumnGap)) {
            labels.forEachIndexed { i, label ->
                val highlighted = i == highlightIndex
                Text(
                    label,
                    modifier = Modifier.weight(1f),
                    style = GarageDesignTheme.typography.caption.copy(
                        fontSize = 12.sp,
                        fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (highlighted) highlightColor else labelColor,
                        textAlign = TextAlign.Center,
                    ),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Visible,
                )
            }
        }
    }
}

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun GarageChartsPreview() {
    val colors = GarageDesignTheme.colors
    val months = listOf(
        emptyList(),
        emptyList(),
        listOf(0f, 1160f, 17f),
        listOf(50f, 950f, 10f),
    )
    fun columns(pick: (GarageAccent) -> Color) = months.map { month ->
        month.zip(listOf(colors.accent1, colors.accent2, colors.accent3)) { value, accent -> BarSegment(value, pick(accent)) }
    }
    val labels = listOf("Jul", "Aug", "Sep", "Oct")
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        GarageProgressBar(0.88f, colors.warning)
        GarageStackedBar(listOf(BarSegment(50f, colors.accent1.chart), BarSegment(2115f, colors.accent2.chart), BarSegment(22f, colors.accent3.chart)))
        GarageStackedBar(emptyList())
        GarageBarChart(columns { it.chart }, labels, highlightIndex = 3)
        GarageBarChart(
            columns { it.onHero },
            labels,
            Modifier.background(colors.hero).padding(16.dp),
            highlightIndex = 3,
            stubColor = colors.onHero.copy(alpha = 0.6f),
            labelColor = colors.onHero,
            highlightColor = colors.onHero,
        )
    }
}
