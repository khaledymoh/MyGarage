package com.almudier.mygarage.core.presentation.components.buttons

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.almudier.mygarage.core.presentation.components.icons.GarageIcons
import com.almudier.mygarage.core.presentation.motion.GarageMotion
import com.almudier.mygarage.core.presentation.motion.pressScale
import com.almudier.mygarage.core.presentation.motion.settleWhenSelected
import com.almudier.mygarage.core.presentation.preview.GarageThemeWrapper
import com.almudier.mygarage.core.presentation.preview.ThemePreviews
import com.almudier.mygarage.core.presentation.theme.GarageAccent
import com.almudier.mygarage.core.presentation.theme.GarageDesignTheme

/** A round choice. */
@Composable
fun GarageChip(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: GarageChipStyle = GarageChipStyle.Filter,
    size: GarageChipSize = GarageChipSize.REGULAR,
    leading: (@Composable () -> Unit)? = null,
    label: @Composable () -> Unit,
) {
    val colors = GarageDesignTheme.colors
    val accent = (style as? GarageChipStyle.Tinted)?.accent
    val fill by animateColorAsState(
        when {
            !selected -> GarageDesignTheme.controlFill
            accent != null -> accent.container
            else -> colors.primary
        },
        GarageMotion.quick(), label = "chipFill",
    )
    val content by animateColorAsState(
        when {
            !selected -> colors.text
            accent != null -> accent.content
            else -> colors.onPrimary
        },
        GarageMotion.quick(), label = "chipContent",
    )
    val interaction = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .toggleable(
                value = selected,
                interactionSource = interaction,
                indication = null,
                role = Role.Checkbox,
                onValueChange = { onClick() },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .pressScale(interaction)
                .settleWhenSelected(selected)
                .heightIn(min = size.height)
                .clip(CircleShape)
                .drawBehind { drawRect(fill) }
                .then(
                    if (selected && accent != null) {
                        Modifier.border(GarageDesignTheme.stroke.thick, accent.content, CircleShape)
                    } else {
                        Modifier
                    },
                )
                .indication(interaction, ripple())
                .padding(horizontal = if (leading == null) 12.dp else 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val textStyle = GarageDesignTheme.typography.label.copy(color = content, fontSize = 15.sp)
            CompositionLocalProvider(LocalContentColor provides content, LocalTextStyle provides textStyle) {
                leading?.invoke()
                label()
            }
        }
    }
}

/** Convenience overload: text label with an optional leading dot or icon. An unselected tinted chip keeps its icon's colour. */
@Composable
fun GarageChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: GarageChipStyle = GarageChipStyle.Filter,
    size: GarageChipSize = GarageChipSize.REGULAR,
    dot: Color? = null,
    icon: ImageVector? = null,
) {
    GarageChip(
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        style = style,
        size = size,
        leading = when {
            dot != null -> ({ GarageDot(dot) })
            icon != null -> ({
                val tint = (style as? GarageChipStyle.Tinted)?.accent?.content ?: LocalContentColor.current
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            })
            else -> null
        },
    ) { Text(text, maxLines = 1) }
}

/** How a [GarageChip] looks when selected. */
@Immutable
sealed interface GarageChipStyle {
    /** Selected = filled with the primary colour. */
    data object Filter : GarageChipStyle

    /** Selected = tinted with [accent] and edged. Used when the choices have colours of their own. */
    data class Tinted(val accent: GarageAccent) : GarageChipStyle
}

/** The height of a [GarageChip]. Both sizes have a 48dp touch target. */
enum class GarageChipSize(internal val height: Dp) {
    /** A row of filters above a list. */
    REGULAR(40.dp),

    /** A choice in a form or a sheet. */
    LARGE(44.dp),
}

/** A small coloured dot that marks a category in a legend. */
@Composable
fun GarageDot(color: Color, modifier: Modifier = Modifier, size: Dp = 8.dp) {
    Box(modifier.size(size).clip(CircleShape).background(color))
}

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun GarageChipPreview() {
    val colors = GarageDesignTheme.colors

    FlowRow(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        GarageChip("All", selected = true, onClick = {})
        GarageChip("Upgrades", selected = false, onClick = {})
        GarageChip("Filters", selected = false, onClick = {}, icon = GarageIcons.Filters)
        GarageChip("Maintenance", selected = true, onClick = {}, style = GarageChipStyle.Tinted(colors.accent1), icon = GarageIcons.Maintenance)
        GarageChip("Upgrade", selected = false, onClick = {}, style = GarageChipStyle.Tinted(colors.accent2), icon = GarageIcons.Upgrade)
        GarageChip("Any time", selected = true, onClick = {}, size = GarageChipSize.LARGE)
        GarageChip("Detailing", selected = false, onClick = {}, style = GarageChipStyle.Tinted(colors.accent3), dot = colors.accent3.chart)
    }
}
