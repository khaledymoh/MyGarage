package com.almudier.mygarage.core.presentation.components.input

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.almudier.mygarage.core.presentation.components.icons.GarageIcons
import com.almudier.mygarage.core.presentation.extension.clearFocusOnKeyboardDismiss
import com.almudier.mygarage.core.presentation.preview.GarageThemeWrapper
import com.almudier.mygarage.core.presentation.preview.ThemePreviews
import com.almudier.mygarage.core.presentation.theme.GarageDesignTheme

enum class GarageTextFieldStyle { Boxed, Search }

/**
 * Generic text input with the label inside the box. Leading and trailing are slots,
 * so units ("km", "JOD"), icons and clear buttons are the caller's choice.
 * Pass [onClick] together with `readOnly = true` for picker fields (dates, selects).
 *
 * Inside a [GarageFieldGroup] it has no edge of its own, and the group's row shows the message:
 * [supportingText] is then only read out by TalkBack.
 */
@Composable
fun GarageTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    style: GarageTextFieldStyle = GarageTextFieldStyle.Boxed,
    label: String? = null,
    placeholder: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    supportingText: String? = null,
    isError: Boolean = false,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    singleLine: Boolean = true,
    textStyle: TextStyle = GarageDesignTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    onClick: (() -> Unit)? = null,
) {
    val colors = GarageDesignTheme.colors
    val stroke = GarageDesignTheme.stroke
    val typography = GarageDesignTheme.typography
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val search = style == GarageTextFieldStyle.Search
    val joinedShape = LocalJoinedFieldShape.current.takeUnless { search }
    val joined = joinedShape != null
    val shape = when {
        search -> CircleShape
        joinedShape != null -> joinedShape
        else -> RoundedCornerShape(GarageDesignTheme.radius.sm)
    }
    val edge = when {
        isError -> colors.danger
        focused -> colors.primary
        search || joined -> Color.Transparent
        else -> colors.outline
    }

    Column(modifier.alpha(if (enabled) 1f else 0.45f)) {
        Box {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .clearFocusOnKeyboardDismiss()
                    .semantics { if (isError && supportingText != null) error(supportingText) },
                enabled = enabled && onClick == null,
                readOnly = readOnly,
                singleLine = singleLine,
                maxLines = if (singleLine) 1 else 6,
                textStyle = textStyle.copy(color = colors.text),
                keyboardOptions = keyboardOptions,
                visualTransformation = visualTransformation,
                interactionSource = interaction,
                cursorBrush = SolidColor(colors.primary),
                decorationBox = { inner ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = if (search) 52.dp else 60.dp)
                            .clip(shape)
                            .background(if (search) GarageDesignTheme.controlFill else if (joined) Color.Transparent else colors.surface)
                            .border(if (focused || isError) stroke.thick else stroke.thin, edge, shape)
                            .padding(
                                start = GarageDesignTheme.spacing.nr,
                                end = if (search) GarageDesignTheme.spacing.xxs else GarageDesignTheme.spacing.nr,
                                top = if (search) 0.dp else 7.dp,
                                bottom = if (search) 0.dp else 7.dp,
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(GarageDesignTheme.spacing.sm),
                    ) {
                        CompositionLocalProvider(LocalContentColor provides colors.dim) { leading?.invoke() }
                        Column(Modifier.weight(1f)) {
                            if (label != null && !search) {
                                Text(label, style = typography.caption.copy(color = if (isError) colors.danger else if (joined && focused) colors.primary else colors.dim))
                            }
                            Box {
                                if (value.isEmpty() && placeholder != null) {
                                    Text(
                                        placeholder,
                                        style = textStyle.copy(color = colors.dim, fontWeight = FontWeight.Normal),
                                        maxLines = if (singleLine) 1 else Int.MAX_VALUE,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                inner()
                            }
                        }
                        CompositionLocalProvider(
                            LocalContentColor provides colors.dim,
                            LocalTextStyle provides typography.body.copy(color = colors.dim),
                        ) { trailing?.invoke() }
                    }
                },
            )
            if (onClick != null) {
                // This covers the field, so it has to say what the field says.
                val description = listOfNotNull(label, value.ifEmpty { placeholder }).joinToString()
                Box(
                    Modifier
                        .matchParentSize()
                        .clip(shape)
                        .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                        .semantics {
                            contentDescription = description
                            if (isError && supportingText != null) error(supportingText)
                        },
                )
            }
        }
        if (supportingText != null && !joined) {
            Text(
                supportingText,
                style = typography.caption.copy(color = if (isError) colors.danger else colors.dim),
                modifier = Modifier.padding(start = GarageDesignTheme.spacing.nr, top = GarageDesignTheme.spacing.xxs),
            )
        }
    }
}

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun GarageTextFieldPreview() {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        GarageTextField("", {}, label = "Visit notes", placeholder = "Optional")
        GarageTextField("Bavaria Motors", {}, label = "Workshop")
        GarageTextField(
            "98,000", {}, label = "Mileage",
            trailing = { Text("km") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
        GarageTextField(
            "47,900", {}, label = "Current mileage", isError = true,
            supportingText = "Must be at least 48,600 km, the mileage of the latest service",
        )
        GarageTextField(
            "12 Oct 2026", {}, label = "Date", readOnly = true, onClick = {},
            trailing = { Icon(GarageIcons.Calendar, null, Modifier.size(22.dp)) },
        )
        GarageFieldPair(
            first = { GarageTextField("", {}, label = "Min", placeholder = "0", trailing = { Text("km") }) },
            second = { GarageTextField("", {}, label = "Max", placeholder = "Any", trailing = { Text("km") }) },
        )
        GarageTextField("Kept", {}, label = "Disabled", enabled = false)
        GarageTextField(
            "", {}, style = GarageTextFieldStyle.Search, placeholder = "Search this car's records",
            leading = { Icon(GarageIcons.Search, null, Modifier.size(22.dp)) },
        )
    }
}
