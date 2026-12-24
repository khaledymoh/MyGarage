package com.almudier.mygarage.update

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.almudier.mygarage.R
import com.almudier.mygarage.core.presentation.components.buttons.GarageButton
import com.almudier.mygarage.core.presentation.components.buttons.GarageButtonStyle
import com.almudier.mygarage.core.presentation.components.display.GarageArt
import com.almudier.mygarage.core.presentation.components.overlay.GarageBottomSheet
import com.almudier.mygarage.core.presentation.preview.GarageThemeWrapper
import com.almudier.mygarage.core.presentation.preview.ThemePreviews
import com.almudier.mygarage.core.presentation.theme.GarageDesignTheme

private const val CHROME_PACKAGE = "com.android.chrome"

/**
 * Offers a newer release. A required update can't be dismissed (no swipe, back or tap outside);
 * an optional one has "Later".
 */
@Composable
fun UpdateSheet(update: AppUpdate, onLater: () -> Unit) {
    val context = LocalContext.current

    GarageBottomSheet(onDismissRequest = onLater, dismissible = !update.required) {
        UpdateContent(update.versionName, update.required, onUpdate = { openInChrome(context, update.url) }, onLater = onLater)
    }
}

@Composable
private fun UpdateContent(versionName: String, required: Boolean, onUpdate: () -> Unit, onLater: () -> Unit) {
    val spacing = GarageDesignTheme.spacing
    val typography = GarageDesignTheme.typography

    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        GarageArt(Modifier.width(96.dp))
        Text(
            stringResource(if (required) R.string.update_required_title else R.string.update_available_title),
            style = typography.h2.copy(textAlign = TextAlign.Center),
            modifier = Modifier.padding(top = spacing.sm),
        )
        Text(
            stringResource(if (required) R.string.update_required_text else R.string.update_available_text, versionName),
            style = typography.body.copy(color = GarageDesignTheme.colors.dim, textAlign = TextAlign.Center),
            modifier = Modifier.padding(top = spacing.xs, bottom = spacing.md),
        )
        GarageButton(stringResource(R.string.update_action), onClick = onUpdate, modifier = Modifier.fillMaxWidth())
        if (!required) {
            GarageButton(
                stringResource(R.string.update_later),
                onClick = onLater,
                style = GarageButtonStyle.SECONDARY,
                modifier = Modifier.padding(top = spacing.xs).fillMaxWidth(),
            )
        }
    }
}

/**
 * Opens [url] in Chrome itself (not a tab inside another app or a browser chooser), so the APK
 * download and its install prompt happen in a full browser. Falls back to any browser.
 */
private fun openInChrome(context: Context, url: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(Intent(intent).setPackage(CHROME_PACKAGE))
    } catch (_: ActivityNotFoundException) {
        runCatching { context.startActivity(intent) }
    }
}

@Composable
private fun UpdatePreviewContent(required: Boolean) {
    Box(Modifier.background(GarageDesignTheme.colors.surface).padding(GarageDesignTheme.spacing.nr)) {
        UpdateContent("1.4.0", required, onUpdate = {}, onLater = {})
    }
}

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun UpdateAvailablePreview() = UpdatePreviewContent(required = false)

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun UpdateRequiredPreview() = UpdatePreviewContent(required = true)
