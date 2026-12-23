package com.almudier.mygarage.core.presentation.components.display

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.almudier.mygarage.core.presentation.R
import com.almudier.mygarage.core.presentation.preview.GarageThemeWrapper
import com.almudier.mygarage.core.presentation.preview.ThemePreviews
import com.almudier.mygarage.core.presentation.theme.GarageDesignTheme

/**
 * The app logo for the theme in use. It is chosen in code and not with a night resource, because
 * the user can pick a theme that differs from the phone's.
 */
@Composable
fun GarageLogo(modifier: Modifier = Modifier) {
    val art = if (GarageDesignTheme.colors.isDark) R.drawable.garage_logo else R.drawable.garage_logo_light
    Image(painterResource(art), contentDescription = null, modifier = modifier)
}

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun GarageLogoPreview() {
    GarageLogo(Modifier.padding(16.dp).size(width = 204.dp, height = 170.dp))
}
