package com.almudier.mygarage.core.presentation.components.input

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.almudier.mygarage.core.presentation.motion.GarageMotion
import com.almudier.mygarage.core.presentation.preview.GarageThemeWrapper
import com.almudier.mygarage.core.presentation.preview.ThemePreviews
import com.almudier.mygarage.core.presentation.theme.GarageDesignTheme
import com.almudier.mygarage.core.presentation.theme.OnSurface
import kotlin.math.roundToInt

/** From this font scale on, two fields side by side are too narrow for a date or an amount. */
private const val STACK_FONT_SCALE = 1.2f

/** Set inside a [GarageFieldRow]: the part of the group's outline that the field touches. */
internal val LocalJoinedFieldShape = compositionLocalOf<Shape?> { null }

/** [GarageTextField]s that belong together, joined in one box. Its children are [GarageFieldRow]s. */
@Composable
fun GarageFieldGroup(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val colors = GarageDesignTheme.colors
    val stroke = GarageDesignTheme.stroke.thin
    val shape = RoundedCornerShape(GarageDesignTheme.radius.group)

    OnSurface {
        Column(
            modifier.fillMaxWidth().clip(shape).background(colors.surface).border(stroke, colors.outline, shape).padding(stroke),
            content = content,
        )
    }
}

/**
 * One row of a [GarageFieldGroup], with a line below it unless it [isLast].
 *
 * @param message what is wrong with the row's fields. It opens under them, across the whole row.
 * @param end a second field beside [start]. At large font sizes it goes below it instead.
 * @param showEnd false closes [end], and [start] takes its space.
 */
@Composable
fun GarageFieldRow(
    modifier: Modifier = Modifier,
    isFirst: Boolean = false,
    isLast: Boolean = false,
    message: String? = null,
    showEnd: Boolean = true,
    end: (@Composable () -> Unit)? = null,
    start: @Composable () -> Unit,
) {
    val lineColor = GarageDesignTheme.colors.outline
    val stroke = GarageDesignTheme.stroke.thin

    Column(
        modifier.fillMaxWidth().drawBehind {
            if (!isLast) {
                val y = size.height - stroke.toPx() / 2
                drawLine(lineColor, Offset(0f, y), Offset(size.width, y), stroke.toPx())
            }
        },
    ) {
        Fields(
            touchesTop = isFirst,
            touchesBottom = isLast && message == null,
            hasError = message != null,
            showEnd = showEnd && end != null,
            start = start,
            end = end ?: {},
        )
        // Kept while the message closes.
        var shownMessage by remember { mutableStateOf("") }
        if (message != null) shownMessage = message
        AnimatedVisibility(
            visible = message != null,
            enter = expandVertically(GarageMotion.standard()) + fadeIn(GarageMotion.standard()),
            exit = shrinkVertically(GarageMotion.quick()) + fadeOut(GarageMotion.quick()),
        ) {
            Text(
                shownMessage,
                style = GarageDesignTheme.typography.caption.copy(color = GarageDesignTheme.colors.danger),
                modifier = Modifier
                    .padding(start = GarageDesignTheme.spacing.nr, end = GarageDesignTheme.spacing.nr, top = 6.dp, bottom = GarageDesignTheme.spacing.xs)
                    .semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

/** [start] and [end] side by side, or stacked at large font sizes, with the line between them. */
@Composable
private fun Fields(
    touchesTop: Boolean,
    touchesBottom: Boolean,
    hasError: Boolean,
    showEnd: Boolean,
    start: @Composable () -> Unit,
    end: @Composable () -> Unit,
) {
    val stacked = LocalDensity.current.fontScale >= STACK_FONT_SCALE
    val share = animateFloatAsState(if (showEnd) 1f else 0f, GarageMotion.standard(), label = "endShare")
    val endOpen by remember { derivedStateOf { share.value > 0f } }
    val composeEnd = showEnd || endOpen
    val lineColor = GarageDesignTheme.colors.outline
    val stroke = GarageDesignTheme.stroke.thin
    var startHeight by remember { mutableIntStateOf(0) }

    Layout(
        content = {
            val startShape = joinedShape(
                topStart = touchesTop,
                topEnd = touchesTop && (stacked || !composeEnd),
                bottomStart = touchesBottom && (!stacked || !composeEnd),
                bottomEnd = touchesBottom && !composeEnd,
            )
            CompositionLocalProvider(LocalJoinedFieldShape provides startShape) { Box { start() } }
            if (composeEnd) {
                val endShape = joinedShape(
                    topStart = false,
                    topEnd = touchesTop && !stacked,
                    bottomStart = touchesBottom && stacked,
                    bottomEnd = touchesBottom,
                )
                CompositionLocalProvider(LocalJoinedFieldShape provides endShape) { Box { end() } }
            }
        },
        modifier = Modifier.fillMaxWidth().clipToBounds().drawBehind {
            if (!composeEnd) return@drawBehind
            if (stacked) {
                drawLine(lineColor, Offset(0f, startHeight.toFloat()), Offset(size.width, startHeight.toFloat()), stroke.toPx())
            } else if (!hasError) {
                // The error edge of either field replaces the line.
                val fromStart = size.width - size.width / 2 * share.value
                val x = if (layoutDirection == LayoutDirection.Rtl) size.width - fromStart else fromStart
                drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), stroke.toPx())
            }
        },
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val startField = measurables[0]
        val endField = measurables.getOrNull(1)
        if (stacked) {
            val row = Constraints(minWidth = width, maxWidth = width)
            val first = startField.measure(row)
            val second = endField?.measure(row)
            startHeight = first.height
            layout(width, first.height + ((second?.height ?: 0) * share.value).roundToInt()) {
                first.placeRelative(0, 0)
                second?.placeRelative(0, first.height)
            }
        } else {
            val endWidth = width / 2
            val startWidth = if (endField == null) width else width - (endWidth * share.value).roundToInt()
            val height = maxOf(startField.minIntrinsicHeight(startWidth), endField?.minIntrinsicHeight(endWidth) ?: 0)
            val first = startField.measure(Constraints.fixed(startWidth, height))
            val second = endField?.measure(Constraints.fixed(endWidth, height))
            layout(width, height) {
                first.placeRelative(0, 0)
                second?.placeRelative(startWidth, 0)
            }
        }
    }
}

@Composable
private fun joinedShape(topStart: Boolean, topEnd: Boolean, bottomStart: Boolean, bottomEnd: Boolean): Shape {
    val radius = GarageDesignTheme.radius.group - GarageDesignTheme.stroke.thin
    fun corner(rounded: Boolean) = if (rounded) radius else 0.dp

    return RoundedCornerShape(corner(topStart), corner(topEnd), corner(bottomEnd), corner(bottomStart))
}

/** Two [GarageTextField]s that belong together, such as a minimum and a maximum, joined in one box. */
@Composable
fun GarageFieldPair(first: @Composable () -> Unit, second: @Composable () -> Unit, modifier: Modifier = Modifier) {
    GarageFieldGroup(modifier) { GarageFieldRow(isFirst = true, isLast = true, start = first, end = second) }
}

@Composable
private fun PreviewGroups() {
    Column(Modifier.padding(16.dp)) {
        GarageFieldGroup {
            GarageFieldRow(
                isFirst = true,
                start = { GarageTextField("16 Oct 2026", {}, label = "Date") },
                end = { GarageTextField("98000", {}, label = "Mileage", trailing = { Text("km") }, visualTransformation = GroupedDigits) },
            )
            GarageFieldRow(isLast = true) { GarageTextField("", {}, label = "Visit notes", placeholder = "Optional") }
        }
        GarageFieldGroup(Modifier.padding(top = 16.dp)) {
            GarageFieldRow(isFirst = true, message = "Choose a service") {
                GarageTextField("", {}, label = "Service", placeholder = "Not chosen", isError = true)
            }
            GarageFieldRow(
                isLast = true,
                message = "Enter the parts cost",
                start = { GarageTextField("", {}, label = "Parts", placeholder = "0", isError = true, trailing = { Text("JOD") }) },
                end = { GarageTextField("", {}, label = "Labor", placeholder = "0", trailing = { Text("JOD") }) },
            )
        }
        GarageFieldPair(
            first = { GarageTextField("", {}, label = "Min", placeholder = "0", trailing = { Text("km") }) },
            second = { GarageTextField("", {}, label = "Max", placeholder = "Any", trailing = { Text("km") }) },
            modifier = Modifier.padding(top = 16.dp),
        )
    }
}

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun GarageFieldGroupPreview() = PreviewGroups()

@Preview(fontScale = 1.3f)
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun GarageFieldGroupLargeFontPreview() = PreviewGroups()
