package com.almudier.mygarage.core.presentation.components.layout

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.almudier.mygarage.core.presentation.components.buttons.GarageButton
import com.almudier.mygarage.core.presentation.components.display.GarageLogo
import com.almudier.mygarage.core.presentation.preview.GarageThemeWrapper
import com.almudier.mygarage.core.presentation.preview.ThemePreviews
import com.almudier.mygarage.core.presentation.theme.GarageDesignTheme

/**
 * Full-screen intro layout: the app logo, title, supporting text, one action pinned at the bottom
 * and a footer line. Used by sign-in and welcome. The logo gives up its space first, so the text
 * and the action stay whole on small screens and at large font sizes.
 */
@Composable
fun GarageHeroLayout(
    title: String,
    text: String,
    modifier: Modifier = Modifier,
    footer: String? = null,
    action: @Composable () -> Unit,
) {
    val colors = GarageDesignTheme.colors
    val typography = GarageDesignTheme.typography
    Column(
        modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = GarageDesignTheme.spacing.nr, vertical = GarageDesignTheme.spacing.lr),
    ) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            GarageLogo(Modifier.sizeIn(maxWidth = 338.dp, maxHeight = 280.dp).fillMaxSize())
        }
        Text(title, style = typography.display)
        Text(
            text,
            style = typography.bodyLarge.copy(color = colors.dim),
            modifier = Modifier.padding(top = GarageDesignTheme.spacing.xs, bottom = GarageDesignTheme.spacing.xl),
        )
        action()
        if (footer != null) {
            Text(
                footer,
                style = typography.caption.copy(textAlign = TextAlign.Center),
                modifier = Modifier.fillMaxWidth().padding(top = GarageDesignTheme.spacing.sm),
            )
        }
    }
}

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun GarageHeroLayoutPreview() {
    GarageHeroLayout(
        title = "Your garage, on every device.",
        text = "Sign in with Google to keep your vehicles, service history and receipts backed up and in sync.",
        footer = "We only use your Google account to sync your garage.",
    ) {
        GarageButton("Continue with Google", onClick = {}, modifier = Modifier.fillMaxWidth())
    }
}
