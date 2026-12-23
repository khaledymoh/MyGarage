package com.almudier.mygarage.vehicle.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.almudier.mygarage.core.presentation.preview.GarageThemeWrapper
import com.almudier.mygarage.core.presentation.preview.ThemePreviews
import com.almudier.mygarage.core.presentation.shared.LoadFailed
import com.almudier.mygarage.vehicle.R

/** Takes the place of a car's records when they couldn't be loaded, so a failure never looks like a car without records. */
@Composable
fun RecordsLoadFailed(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    LoadFailed(stringResource(R.string.records_load_failed_title), stringResource(R.string.records_load_failed_text), onRetry, modifier)
}

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun RecordsLoadFailedPreview() = RecordsLoadFailed(onRetry = {})

@Preview(fontScale = 1.3f)
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun RecordsLoadFailedLargeFontPreview() = RecordsLoadFailed(onRetry = {})
