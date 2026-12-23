package com.almudier.mygarage.core.presentation.components.layout

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.almudier.mygarage.core.presentation.components.icons.GarageIcons
import com.almudier.mygarage.core.presentation.preview.GarageThemeWrapper
import com.almudier.mygarage.core.presentation.preview.ThemePreviews
import com.almudier.mygarage.core.presentation.theme.GarageDesignTheme
import com.almudier.mygarage.core.presentation.theme.OnSurface
import kotlinx.coroutines.flow.map

enum class GarageTone { Default, Danger }

private val RowInset = 14.dp

/** Side padding of the rows in a [GarageListGroup]; its dividers follow it. */
private val LocalRowInset = compositionLocalOf { RowInset }

/**
 * A row with four slots: leading · headline · supporting · trailing.
 * Settings rows, key/value facts and legend lines are all this primitive filled differently.
 * [dense] is for rows of plain facts that can't be tapped.
 *
 * When space is short [trailing] wraps before a word of the headline breaks. Next to a chevron, give
 * its text `Modifier.weight(1f, fill = false)` so the chevron keeps its place.
 */
@Composable
fun GarageListItem(
    headline: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    supporting: (@Composable () -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    tone: GarageTone = GarageTone.Default,
    dense: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val colors = GarageDesignTheme.colors
    val typography = GarageDesignTheme.typography
    val headlineColor = if (tone == GarageTone.Danger) colors.danger else colors.text
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = if (dense) 44.dp else 56.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = LocalRowInset.current, vertical = if (dense) 8.dp else 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(GarageDesignTheme.spacing.sm),
    ) {
        if (leading != null) {
            CompositionLocalProvider(LocalContentColor provides headlineColor, content = leading)
        }
        TextAndTrailing(Modifier.weight(1f)) {
            Column {
                CompositionLocalProvider(
                    LocalContentColor provides headlineColor,
                    LocalTextStyle provides typography.label.copy(color = headlineColor),
                    content = headline,
                )
                if (supporting != null) {
                    CompositionLocalProvider(
                        LocalContentColor provides colors.dim,
                        LocalTextStyle provides typography.caption,
                        content = supporting,
                    )
                }
            }
            if (trailing != null) {
                CompositionLocalProvider(
                    LocalContentColor provides colors.dim,
                    LocalTextStyle provides typography.body.copy(color = colors.dim),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(GarageDesignTheme.spacing.xs),
                    ) { trailing() }
                }
            }
        }
    }
}

/** The headline column and the optional trailing slot; the column never gets narrower than its longest word. */
@Composable
private fun TextAndTrailing(modifier: Modifier, content: @Composable () -> Unit) {
    val spacing = GarageDesignTheme.spacing.sm
    Layout(content, modifier) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val text = measurables[0]
        val trailing = measurables.getOrNull(1)?.let {
            val room = constraints.maxWidth - spacing.roundToPx() - text.minIntrinsicWidth(constraints.maxHeight)
            it.measure(loose.copy(maxWidth = room.coerceAtLeast(0)))
        }
        val taken = trailing?.let { it.width + spacing.roundToPx() } ?: 0
        val column = text.measure(loose.copy(maxWidth = (constraints.maxWidth - taken).coerceAtLeast(0)))
        val height = maxOf(column.height, trailing?.height ?: 0, constraints.minHeight)
        layout(constraints.maxWidth, height) {
            column.placeRelative(0, (height - column.height) / 2)
            trailing?.let { it.placeRelative(constraints.maxWidth - it.width, (height - it.height) / 2) }
        }
    }
}

/** Convention leading tile for list rows: an icon in a circle. [iconModifier] is for the icon alone, [modifier] for the circle. */
@Composable
fun GarageListIcon(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
    background: Color = GarageDesignTheme.controlFill,
    size: Dp = 36.dp,
    iconModifier: Modifier = Modifier,
) {
    Box(
        modifier.size(size).clip(CircleShape).background(background),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = iconModifier.size(20.dp))
    }
}

/** Trailing chevron for rows that navigate. */
@Composable
fun GarageChevron() {
    Icon(
        GarageIcons.ChevronRight,
        contentDescription = null,
        tint = GarageDesignTheme.colors.dim,
        modifier = Modifier.size(20.dp),
    )
}

private class DividerPositions { var ys: List<Float> = emptyList() }

/**
 * Rows with a divider between consecutive children. [contained] puts them on a card; without it
 * they sit straight on the sheet that holds them, aligned with its other content.
 *
 * @param dividerInset space at both ends of the dividers.
 */
@Composable
fun GarageListGroup(
    modifier: Modifier = Modifier,
    contained: Boolean = true,
    dividerInset: Dp = if (contained) RowInset else 0.dp,
    content: @Composable () -> Unit,
) {
    val colors = GarageDesignTheme.colors
    val stroke = GarageDesignTheme.stroke.thin
    val shape = RoundedCornerShape(GarageDesignTheme.radius.md)
    val dividers = remember { DividerPositions() }
    val inset = if (contained) RowInset else 0.dp
    val rows: @Composable () -> Unit = {
        CompositionLocalProvider(LocalRowInset provides inset, content = content)
    }
    Layout(
        content = { if (contained) OnSurface(rows) else rows() },
        modifier = modifier
            .then(if (contained) Modifier.clip(shape).background(colors.surface) else Modifier)
            .drawBehind {
                dividers.ys.forEach { y ->
                    drawLine(colors.line, Offset(dividerInset.toPx(), y), Offset(size.width - dividerInset.toPx(), y), stroke.toPx())
                }
            },
    ) { measurables, constraints ->
        val childConstraints = constraints.copy(minHeight = 0)
        val placeables = measurables.map { it.measure(childConstraints) }
        val gap = stroke.roundToPx().coerceAtLeast(1)
        val width = if (constraints.hasBoundedWidth) constraints.maxWidth else placeables.maxOfOrNull { it.width } ?: 0
        val height = placeables.sumOf { it.height } + gap * (placeables.size - 1).coerceAtLeast(0)
        layout(width, height.coerceAtLeast(constraints.minHeight)) {
            var y = 0
            val ys = ArrayList<Float>(placeables.size)
            placeables.forEachIndexed { index, placeable ->
                if (index > 0) {
                    ys += y + gap / 2f
                    y += gap
                }
                placeable.place(0, y)
                y += placeable.height
            }
            dividers.ys = ys
        }
    }
}

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun GarageListItemPreview() {
    val colors = GarageDesignTheme.colors
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        GarageListGroup {
            GarageListItem(
                headline = { Text("Appearance") },
                leading = { GarageListIcon(GarageIcons.Moon) },
                trailing = { Text("Dark"); GarageChevron() },
                onClick = {},
            )
            GarageListItem(
                headline = { Text("Service intervals") },
                supporting = { Text("Counted by time, not mileage") },
                leading = { GarageListIcon(GarageIcons.Clock) },
                trailing = { Text("5 set"); GarageChevron() },
                onClick = {},
            )
            GarageListItem(
                headline = { Text("Sign out") },
                leading = { GarageListIcon(GarageIcons.SignOut, background = colors.dangerMuted) },
                tone = GarageTone.Danger,
                onClick = {},
            )
        }
        GarageListGroup {
            GarageListItem(headline = { Text("Mileage", color = colors.dim) }, trailing = { Text("48,600 km", color = colors.text) }, dense = true)
            GarageListItem(headline = { Text("Workshop", color = colors.dim) }, trailing = { Text("Bavaria Motors", color = colors.text) }, dense = true)
        }
        GarageListGroup(contained = false) {
            GarageListItem(headline = { Text("Light") }, trailing = { Icon(GarageIcons.Check, null, tint = colors.primary) }, onClick = {})
            GarageListItem(headline = { Text("Same as phone") }, supporting = { Text("Changes with your phone setting") }, onClick = {})
        }
    }
}
