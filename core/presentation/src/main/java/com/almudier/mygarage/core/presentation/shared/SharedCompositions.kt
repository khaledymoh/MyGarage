package com.almudier.mygarage.core.presentation.shared

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.almudier.mygarage.core.domain.vehicle.RecordType
import com.almudier.mygarage.core.domain.vehicle.Vehicle
import com.almudier.mygarage.core.presentation.R
import com.almudier.mygarage.core.presentation.components.buttons.GarageIconButton
import com.almudier.mygarage.core.presentation.components.buttons.GarageIconButtonStyle
import com.almudier.mygarage.core.presentation.components.display.rememberPhotoModel
import com.almudier.mygarage.core.presentation.components.icons.GarageIcons
import com.almudier.mygarage.core.presentation.components.input.GarageFieldGroup
import com.almudier.mygarage.core.presentation.components.input.GarageFieldRow
import com.almudier.mygarage.core.presentation.motion.GarageMotion
import com.almudier.mygarage.core.presentation.motion.pressScale
import com.almudier.mygarage.core.presentation.preview.GarageThemeWrapper
import com.almudier.mygarage.core.presentation.preview.ThemePreviews
import com.almudier.mygarage.core.presentation.theme.GarageDesignTheme

/** The Maintenance, Upgrade and Detailing choice on the add screen. */
@Composable
fun RecordTypeTabs(selected: RecordType, onSelect: (RecordType) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        RecordType.entries.forEach { type ->
            RecordTypeTile(type, selected = type == selected, onClick = { onSelect(type) }, Modifier.weight(1f))
        }
    }
}

@Composable
private fun RecordTypeTile(type: RecordType, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val colors = GarageDesignTheme.colors
    val accent = type.accent
    val shape = RoundedCornerShape(GarageDesignTheme.radius.md)
    val interaction = remember { MutableInteractionSource() }
    val fill by animateColorAsState(if (selected) accent.container else GarageDesignTheme.controlFill, GarageMotion.quick(), label = "typeFill")
    val content by animateColorAsState(if (selected) accent.content else colors.text, GarageMotion.quick(), label = "typeContent")
    val edge by animateColorAsState(if (selected) accent.content else accent.content.copy(alpha = 0f), GarageMotion.quick(), label = "typeEdge")
    Column(
        modifier
            .pressScale(interaction)
            .heightIn(min = 84.dp)
            .clip(shape)
            .drawBehind { drawRect(fill) }
            .border(GarageDesignTheme.stroke.thick, edge, shape)
            .selectable(selected = selected, interactionSource = interaction, indication = ripple(), role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = GarageDesignTheme.spacing.xxs, vertical = GarageDesignTheme.spacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
    ) {
        Icon(type.icon, contentDescription = null, tint = content, modifier = Modifier.size(26.dp))
        val style = GarageDesignTheme.typography.caption.copy(color = content, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        Text(
            stringResource(type.label),
            style = style,
            textAlign = TextAlign.Center,
            maxLines = 1,
            // Shrinks at large font sizes: "Maintenance" would otherwise break inside the word.
            autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = style.fontSize),
        )
    }
}

/** The car picture: the user's photo, or a silhouette on a neutral fill. */
@Composable
fun CarVisual(
    vehicle: Vehicle,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(GarageDesignTheme.radius.sm),
) {
    val photo = vehicle.photoUri
    BoxWithConstraints(
        modifier = modifier.clip(shape).background(GarageDesignTheme.controlFill),
        contentAlignment = Alignment.Center,
    ) {
        if (photo != null) {
            AsyncImage(
                model = rememberPhotoModel(photo),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        } else {
            Icon(
                Icons.Rounded.DirectionsCar,
                contentDescription = null,
                tint = GarageDesignTheme.colors.dim,
                modifier = Modifier.size(minOf(maxWidth * 0.55f, maxHeight * 0.6f)),
            )
        }
    }
}

/**
 * Attach a receipt or photo, as a row of a [GarageFieldGroup]: a button when empty, a thumbnail
 * with a remove button when attached. [photo] is a content URI or a `data:` URI, like [Vehicle.photoUri].
 */
@Composable
fun AttachmentField(
    photo: String?,
    onPick: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    label: String = stringResource(R.string.attachment_receipt),
) {
    val colors = GarageDesignTheme.colors
    val spacing = GarageDesignTheme.spacing
    Row(
        modifier
            .fillMaxWidth()
            .animateContentSize(GarageMotion.standard())
            .heightIn(min = if (photo == null) 52.dp else 60.dp)
            .clickable(role = Role.Button, onClick = onPick)
            .padding(start = spacing.nr, end = if (photo == null) spacing.nr else spacing.xxs, top = spacing.xs, bottom = spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (photo == null) {
            Icon(GarageIcons.Camera, contentDescription = null, tint = colors.text, modifier = Modifier.size(22.dp))
        } else {
            AsyncImage(
                model = rememberPhotoModel(photo),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(GarageDesignTheme.radius.xs)).background(colors.surface1),
            )
        }
        Text(
            if (photo == null) label else stringResource(R.string.attachment_attached),
            style = GarageDesignTheme.typography.label,
            modifier = Modifier.weight(1f),
        )
        if (photo != null) {
            GarageIconButton(GarageIcons.Close, stringResource(R.string.attachment_remove), onClick = onRemove, style = GarageIconButtonStyle.Ghost)
        }
    }
}

/** A receipt or photo image, cropped to fill [modifier]. */
@Composable
fun ReceiptPreview(photo: String, modifier: Modifier = Modifier, contentScale: ContentScale = ContentScale.Crop) {
    AsyncImage(
        model = rememberPhotoModel(photo),
        contentDescription = null,
        contentScale = contentScale,
        modifier = modifier.clip(RoundedCornerShape(GarageDesignTheme.radius.sm)).background(GarageDesignTheme.colors.surface1),
    )
}

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun SharedCompositionsPreview() {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        RecordTypeTabs(RecordType.Upgrade, onSelect = {})
        CarVisual(Vehicle("v", "BMW", "330e", 2020, "M Sport", 48600, "", color = "Grey"), Modifier.fillMaxWidth().height(120.dp))
        GarageFieldGroup {
            GarageFieldRow(isFirst = true) { AttachmentField(photo = null, onPick = {}, onRemove = {}) }
            GarageFieldRow(isLast = true) { AttachmentField(photo = "content://receipt", onPick = {}, onRemove = {}) }
        }
    }
}
