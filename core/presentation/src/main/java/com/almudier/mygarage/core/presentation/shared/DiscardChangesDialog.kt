package com.almudier.mygarage.core.presentation.shared

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.almudier.mygarage.core.presentation.R
import com.almudier.mygarage.core.presentation.components.layout.GarageTone
import com.almudier.mygarage.core.presentation.components.overlay.GarageDialog
import com.almudier.mygarage.core.presentation.components.overlay.GarageDialogButton
import com.almudier.mygarage.core.presentation.preview.GarageThemeWrapper
import com.almudier.mygarage.core.presentation.preview.ThemePreviews

/** Asks before a form with unsaved changes closes. Back and a tap outside mean [onKeepEditing]. */
@Composable
fun DiscardChangesDialog(onKeepEditing: () -> Unit, onDiscard: () -> Unit) {
    GarageDialog(
        onDismissRequest = onKeepEditing,
        title = { Text(stringResource(R.string.discard_title)) },
        text = { Text(stringResource(R.string.discard_text)) },
        dismissButton = { GarageDialogButton(stringResource(R.string.discard_keep_editing), onClick = onKeepEditing) },
        confirmButton = {
            GarageDialogButton(stringResource(R.string.discard_confirm), onClick = onDiscard, tone = GarageTone.DANGER, emphasized = true)
        },
    )
}

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun DiscardChangesDialogPreview() = DiscardChangesDialog(onKeepEditing = {}, onDiscard = {})

@Preview(fontScale = 1.3f)
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun DiscardChangesDialogLargeFontPreview() = DiscardChangesDialog(onKeepEditing = {}, onDiscard = {})
