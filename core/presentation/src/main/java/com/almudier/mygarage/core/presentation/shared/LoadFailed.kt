package com.almudier.mygarage.core.presentation.shared

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.almudier.mygarage.core.presentation.R
import com.almudier.mygarage.core.presentation.components.buttons.GarageButton
import com.almudier.mygarage.core.presentation.components.buttons.GarageButtonSize
import com.almudier.mygarage.core.presentation.components.buttons.GarageButtonStyle
import com.almudier.mygarage.core.presentation.components.display.GarageEmptyState
import com.almudier.mygarage.core.presentation.components.icons.GarageIcons
import com.almudier.mygarage.core.presentation.preview.GarageThemeWrapper
import com.almudier.mygarage.core.presentation.preview.ThemePreviews

/** Takes the place of content that couldn't be loaded, so a failure never looks like missing or empty data. */
@Composable
fun LoadFailed(title: String, text: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    GarageEmptyState(
        icon = GarageIcons.Error,
        title = title,
        text = text,
        action = {
            GarageButton(
                stringResource(R.string.common_try_again),
                onClick = onRetry,
                style = GarageButtonStyle.SECONDARY,
                size = GarageButtonSize.SMALL,
            )
        },
        modifier = modifier,
    )
}

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun LoadFailedPreview() =
    LoadFailed("Couldn't load this car", "Nothing was changed. Check your connection and try again.", onRetry = {})

@Preview(fontScale = 1.3f)
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun LoadFailedLargeFontPreview() =
    LoadFailed("Couldn't load this car", "Nothing was changed. Check your connection and try again.", onRetry = {})
