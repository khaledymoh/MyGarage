package com.almudier.mygarage.core.presentation.components.buttons

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.almudier.mygarage.core.presentation.components.icons.GarageIcons
import com.almudier.mygarage.core.presentation.motion.pressScale
import com.almudier.mygarage.core.presentation.preview.GarageThemeWrapper
import com.almudier.mygarage.core.presentation.preview.ThemePreviews
import com.almudier.mygarage.core.presentation.theme.GarageDesignTheme

/**
 * Round icon-only button.
 *
 * @param pressEffect how the button moves while it is pressed.
 */
@Composable
fun GarageIconButton(
    onClick: () -> Unit,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    style: GarageIconButtonStyle = GarageIconButtonStyle.TONAL,
    size: GarageIconButtonSize = GarageIconButtonSize.REGULAR,
    enabled: Boolean = true,
    pressEffect: @Composable Modifier.(InteractionSource) -> Modifier = { pressScale(it) },
    icon: @Composable () -> Unit,
) {
    val colors = GarageDesignTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val tint = when (style) {
        GarageIconButtonStyle.DANGER -> colors.danger
        GarageIconButtonStyle.FILLED -> colors.onPrimary
        else -> colors.text
    }
    val fill = when (style) {
        GarageIconButtonStyle.FILLED -> colors.primary
        GarageIconButtonStyle.GHOST -> Color.Transparent
        else -> GarageDesignTheme.controlFill
    }

    Box(
        modifier = modifier
            .pressEffect(interaction)
            .size(size.container)
            .alpha(if (enabled) 1f else 0.4f)
            .then(if (size == GarageIconButtonSize.LARGE) Modifier.floatingShadow(CircleShape) else Modifier)
            .clip(CircleShape)
            .background(fill)
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = tint),
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { if (contentDescription != null) this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides tint) { icon() }
    }
}

enum class GarageIconButtonStyle {
    /** A filled circle that stands out from the page or card behind it. */
    TONAL,

    /** No fill: for actions inside a row or a field. */
    GHOST,

    /** [TONAL] with the icon in the danger colour. */
    DANGER,

    /** The primary colour. */
    FILLED,
}

enum class GarageIconButtonSize(internal val container: Dp, internal val icon: Dp) {
    REGULAR(48.dp, 22.dp),

    /** Fits a list row. The touch target is still 48dp, so leave a little room around it. */
    COMPACT(44.dp, 22.dp),

    /** The floating Add button. It casts a shadow. */
    LARGE(64.dp, 28.dp),
}

/** The soft shadow of elements that float over scrolling content. */
internal fun Modifier.floatingShadow(shape: Shape): Modifier =
    shadow(10.dp, shape, ambientColor = Color.Black.copy(alpha = 0.35f), spotColor = Color.Black.copy(alpha = 0.35f))

/**
 * Convenience overload for an [ImageVector] icon.
 *
 * @param iconModifier for the icon alone, for example when it travels to another screen.
 */
@Composable
fun GarageIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: GarageIconButtonStyle = GarageIconButtonStyle.TONAL,
    size: GarageIconButtonSize = GarageIconButtonSize.REGULAR,
    enabled: Boolean = true,
    iconModifier: Modifier = Modifier,
    pressEffect: @Composable Modifier.(InteractionSource) -> Modifier = { pressScale(it) },
) {
    GarageIconButton(
        onClick = onClick,
        contentDescription = contentDescription,
        modifier = modifier,
        style = style,
        size = size,
        enabled = enabled,
        pressEffect = pressEffect,
    ) {
        Icon(icon, contentDescription = null, iconModifier.size(size.icon))
    }
}

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun GarageIconButtonPreview() {
    Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        GarageIconButton(GarageIcons.ArrowBack, "Back", onClick = {})
        GarageIconButton(GarageIcons.Edit, "Edit", onClick = {}, enabled = false)
        GarageIconButton(GarageIcons.Delete, "Delete", onClick = {}, style = GarageIconButtonStyle.DANGER)
        GarageIconButton(GarageIcons.Close, "Close", onClick = {}, style = GarageIconButtonStyle.GHOST)
        GarageIconButton(GarageIcons.Remove, "Fewer", onClick = {}, size = GarageIconButtonSize.COMPACT)
        GarageIconButton(GarageIcons.Add, "Add", onClick = {}, style = GarageIconButtonStyle.FILLED, size = GarageIconButtonSize.LARGE)
    }
}
