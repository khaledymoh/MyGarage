package com.almudier.mygarage.core.presentation.components.buttons

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.almudier.mygarage.core.presentation.components.icons.GarageIcons
import com.almudier.mygarage.core.presentation.motion.pressScale
import com.almudier.mygarage.core.presentation.preview.GarageThemeWrapper
import com.almudier.mygarage.core.presentation.preview.ThemePreviews
import com.almudier.mygarage.core.presentation.theme.GarageDesignTheme

/** Generic round action button. The label is a slot, so callers decide what goes inside. */
@Composable
fun GarageButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: GarageButtonStyle = GarageButtonStyle.PRIMARY,
    size: GarageButtonSize = GarageButtonSize.REGULAR,
    enabled: Boolean = true,
    loading: Boolean = false,
    leading: (@Composable () -> Unit)? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val colors = GarageDesignTheme.colors
    val (container, contentColor) = when (style) {
        GarageButtonStyle.PRIMARY -> colors.primary to colors.onPrimary
        GarageButtonStyle.SECONDARY -> GarageDesignTheme.controlFill to colors.text
        GarageButtonStyle.DANGER -> colors.danger to colors.onDanger
    }
    val interaction = remember { MutableInteractionSource() }
    val labelStyle = GarageDesignTheme.typography.label.copy(
        color = contentColor,
        fontSize = if (size == GarageButtonSize.REGULAR) 18.sp else 16.sp,
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center,
    )

    Row(
        modifier = modifier
            .pressScale(interaction)
            .heightIn(min = size.minHeight)
            .alpha(if (enabled) 1f else 0.4f)
            .clip(CircleShape)
            .background(container)
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = contentColor),
                enabled = enabled && !loading,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = size.horizontalPadding, vertical = GarageDesignTheme.spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(GarageDesignTheme.spacing.xs, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor, LocalTextStyle provides labelStyle) {
            if (loading) {
                CircularProgressIndicator(Modifier.size(22.dp), color = contentColor, strokeWidth = 2.dp)
            } else {
                leading?.invoke()
                content()
            }
        }
    }
}

/** Convenience overload for a text label with an optional leading icon. */
@Composable
fun GarageButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: GarageButtonStyle = GarageButtonStyle.PRIMARY,
    size: GarageButtonSize = GarageButtonSize.REGULAR,
    enabled: Boolean = true,
    loading: Boolean = false,
    leadingIcon: ImageVector? = null,
) {
    GarageButton(
        onClick = onClick,
        modifier = modifier,
        style = style,
        size = size,
        enabled = enabled,
        loading = loading,
        leading = leadingIcon?.let { icon -> { Icon(icon, contentDescription = null, Modifier.size(22.dp)) } },
    ) {
        Text(text, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

enum class GarageButtonStyle {
    /** The main action. Once per screen. */
    PRIMARY,
    SECONDARY,

    /** An action that deletes something. */
    DANGER,
}

/** Minimum heights; a button grows when its label wraps at a large font size. */
enum class GarageButtonSize(internal val minHeight: Dp, internal val horizontalPadding: Dp) {
    /** The action pinned at the bottom of a screen. */
    REGULAR(60.dp, 24.dp),

    /** Side by side at the bottom of a sheet. */
    SHEET(56.dp, 16.dp),

    /** Buttons that sit side by side, as in dialogs. */
    MEDIUM(52.dp, 16.dp),

    /** An action inside a card. */
    SMALL(48.dp, 20.dp),
}

/** A quiet action in the primary colour: "Reset" in a sheet's title row, "Add another item" under a list. */
@Composable
fun GarageTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
) {
    val color = GarageDesignTheme.colors.primary

    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .alpha(if (enabled) 1f else 0.4f)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = GarageDesignTheme.spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(GarageDesignTheme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIcon != null) Icon(leadingIcon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
        Text(text, style = GarageDesignTheme.typography.label.copy(color = color, fontWeight = FontWeight.SemiBold))
    }
}

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun GarageButtonPreview() {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        GarageButton("Add your first car", onClick = {}, Modifier.fillMaxWidth(), leadingIcon = GarageIcons.Add)
        GarageButton("Car profile", onClick = {}, Modifier.fillMaxWidth(), style = GarageButtonStyle.SECONDARY)
        GarageButton("Delete vehicle", onClick = {}, Modifier.fillMaxWidth(), style = GarageButtonStyle.DANGER)
        GarageButton("Save changes", onClick = {}, Modifier.fillMaxWidth(), enabled = false)
        GarageButton("Save", onClick = {}, Modifier.fillMaxWidth(), loading = true)
        GarageButton("Log it", onClick = {}, size = GarageButtonSize.SMALL)
        GarageTextButton("Add another item", onClick = {}, leadingIcon = GarageIcons.Add)
    }
}
