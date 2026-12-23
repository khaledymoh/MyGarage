package com.almudier.mygarage.core.presentation.preview

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.tooling.preview.PreviewWrapperProvider
import com.almudier.mygarage.core.presentation.theme.GarageDesignTheme
import com.almudier.mygarage.core.presentation.theme.GarageTheme

/**
 * A wrapper for Compose Previews that applies the [GarageTheme] and a background color.
 */
@Composable
fun PreviewWrapper(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    GarageTheme(darkTheme = darkTheme) {
        Box(modifier = Modifier.background(GarageDesignTheme.colors.background)) {
            content()
        }
    }
}

/**
 * A [PreviewWrapperProvider] that applies the [GarageTheme] and a background color, light or dark
 * as the preview asks, so [ThemePreviews] shows both.
 * Use this with the [PreviewWrapper] annotation.
 *
 * Example:
 * ```
 * @Preview
 * @PreviewWrapper(wrapper = GarageThemeWrapper::class)
 * @Composable
 * fun MyPreview() { ... }
 * ```
 */
class GarageThemeWrapper : PreviewWrapperProvider {
    @Composable
    override fun Wrap(content: @Composable () -> Unit) {
        GarageTheme(darkTheme = isSystemInDarkTheme()) {
            Box(modifier = Modifier.background(GarageDesignTheme.colors.background)) {
                content()
            }
        }
    }
}

/**
 * MultiPreview annotation that generates both Light and Dark mode previews.
 */
@Preview(name = "Light Mode", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "Dark Mode", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
annotation class ThemePreviews
