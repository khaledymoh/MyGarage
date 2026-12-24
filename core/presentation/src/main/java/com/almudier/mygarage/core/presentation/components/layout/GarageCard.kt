package com.almudier.mygarage.core.presentation.components.layout

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.almudier.mygarage.core.presentation.motion.pressScale
import com.almudier.mygarage.core.presentation.preview.GarageThemeWrapper
import com.almudier.mygarage.core.presentation.preview.ThemePreviews
import com.almudier.mygarage.core.presentation.theme.GarageDesignTheme
import com.almudier.mygarage.core.presentation.theme.OnSurface

/**
 * The base surface. It adds only fill, corner and padding; [content] is a slot.
 *
 * @param radius for a card that is larger than its [style] expects, such as one with a photo.
 */
@Composable
fun GarageCard(
    modifier: Modifier = Modifier,
    style: GarageCardStyle = GarageCardStyle.FILLED,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    radius: Dp = style.radius,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = GarageDesignTheme.colors
    val stroke = GarageDesignTheme.stroke
    val shape = RoundedCornerShape(radius)
    val fill = when (style) {
        GarageCardStyle.FILLED -> colors.surface
        GarageCardStyle.RAISED -> colors.surface1
        GarageCardStyle.HERO -> colors.hero
        GarageCardStyle.DASHED -> Color.Transparent
    }
    val interaction = remember { MutableInteractionSource() }
    val column: @Composable () -> Unit = {
        Column(
            modifier = modifier
                .then(if (onClick != null) Modifier.pressScale(interaction) else Modifier)
                .clip(shape)
                .background(fill)
                .then(
                    when {
                        selected -> Modifier.border(stroke.thick, colors.primary, shape)
                        style == GarageCardStyle.DASHED -> Modifier.dashedBorder(stroke.medium, colors.outline, radius)
                        else -> Modifier
                    },
                )
                .then(
                    if (onClick != null) {
                        Modifier.clickable(interactionSource = interaction, indication = ripple(), onClick = onClick)
                    } else {
                        Modifier
                    },
                )
                .padding(contentPadding),
            verticalArrangement = verticalArrangement,
            content = content,
        )
    }

    when (style) {
        GarageCardStyle.FILLED -> OnSurface(column)
        GarageCardStyle.HERO -> CompositionLocalProvider(LocalContentColor provides colors.onHero, content = column)
        else -> column()
    }
}

enum class GarageCardStyle {
    /** Default surface. */
    FILLED,

    /** A nested surface inside another card. */
    RAISED,

    /** The one strongly coloured card of a screen, for its main number. */
    HERO,

    /** A placeholder for adding something (attach a receipt, add another item). */
    DASHED,
}

private val GarageCardStyle.radius: Dp
    @Composable get() = when (this) {
        GarageCardStyle.RAISED -> GarageDesignTheme.radius.sm
        GarageCardStyle.HERO -> GarageDesignTheme.radius.lg
        else -> GarageDesignTheme.radius.md
    }

fun Modifier.dashedBorder(width: Dp, color: Color, cornerRadius: Dp): Modifier = drawBehind {
    val strokePx = width.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(strokePx / 2, strokePx / 2),
        size = Size(size.width - strokePx, size.height - strokePx),
        cornerRadius = CornerRadius(cornerRadius.toPx()),
        style = Stroke(width = strokePx, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))),
    )
}

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun GarageCardPreview() {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        GarageCard(Modifier.fillMaxWidth()) {
            Text("Filled card", style = GarageDesignTheme.typography.h3)
            GarageCard(Modifier.fillMaxWidth().padding(top = 8.dp), style = GarageCardStyle.RAISED) {
                Text("Raised, nested", style = GarageDesignTheme.typography.body)
            }
        }
        GarageCard(Modifier.fillMaxWidth(), style = GarageCardStyle.HERO) {
            Text("Hero", style = GarageDesignTheme.typography.h3, color = GarageDesignTheme.colors.onHero)
        }
        GarageCard(Modifier.fillMaxWidth(), selected = true) { Text("Selected", style = GarageDesignTheme.typography.h3) }
        GarageCard(Modifier.fillMaxWidth(), style = GarageCardStyle.DASHED, onClick = {}) {
            Text("Attach receipt or photo", style = GarageDesignTheme.typography.label)
        }
    }
}
