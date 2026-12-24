package com.almudier.mygarage.core.presentation.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse

/**
 * The app theme. [darkTheme] has no default: the caller decides which theme is in use, since the
 * user's choice can differ from the phone's setting.
 *
 * It also fills [MaterialTheme], so the few Material components used directly (date picker, text
 * selection, progress) match.
 */
@Composable
fun GarageTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) GARAGE_COLORS_DARK else GARAGE_COLORS_LIGHT
    val typography = remember(colors) { buildGarageTypography(colors) }
    val materialColors = remember(colors) { colors.toMaterial() }
    val materialTypography = remember(typography) { typography.toMaterial() }

    MaterialTheme(colorScheme = materialColors, typography = materialTypography) {
        CompositionLocalProvider(
            LocalGarageColors provides colors,
            LocalGarageTypography provides typography,
            LocalGarageControlFill provides colors.surface,
            LocalContentColor provides colors.text,
            content = content,
        )
    }
}

/** Marks [content] as sitting on a card, sheet or dialog: controls inside use the nested fill. */
@Composable
internal fun OnSurface(content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalGarageControlFill provides GarageDesignTheme.colors.surface1,
        LocalContentColor provides GarageDesignTheme.colors.text,
        content = content,
    )
}

object GarageDesignTheme {
    val colors: GarageColors
        @Composable get() = LocalGarageColors.current

    /** See [LocalGarageControlFill]. */
    val controlFill: Color
        @Composable get() = LocalGarageControlFill.current.takeOrElse { colors.surface }

    val typography: GarageTypography
        @Composable get() = LocalGarageTypography.current

    val spacing: GarageSpacing
        @Composable get() = LocalGarageSpacing.current

    val radius: GarageRadius
        @Composable get() = LocalGarageRadius.current

    val stroke: GarageStroke
        @Composable get() = LocalGarageStroke.current
}

private fun GarageColors.toMaterial(): ColorScheme {
    val base = if (isDark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryMuted,
        onPrimaryContainer = primary,
        secondary = primary,
        onSecondary = onPrimary,
        secondaryContainer = primaryMuted,
        onSecondaryContainer = primary,
        tertiary = primary,
        onTertiary = onPrimary,
        background = background,
        onBackground = text,
        surface = surface,
        onSurface = text,
        surfaceVariant = surface1,
        onSurfaceVariant = dim,
        surfaceTint = surface,
        surfaceContainerLowest = surface,
        surfaceContainerLow = surface,
        surfaceContainer = surface,
        surfaceContainerHigh = surface,
        surfaceContainerHighest = surface1,
        error = danger,
        onError = onDanger,
        errorContainer = dangerMuted,
        onErrorContainer = danger,
        outline = outline,
        outlineVariant = line,
        inverseSurface = text,
        inverseOnSurface = background,
        inversePrimary = hero,
        scrim = Color.Black,
    )
}

private fun GarageTypography.toMaterial() = Typography(
    displayLarge = hero.withoutColor(),
    displayMedium = hero.withoutColor(),
    displaySmall = display.withoutColor(),
    headlineLarge = h1.withoutColor(),
    headlineMedium = h1.withoutColor(),
    headlineSmall = h2.withoutColor(),
    titleLarge = h2.withoutColor(),
    titleMedium = h3.withoutColor(),
    titleSmall = label.withoutColor(),
    bodyLarge = body.withoutColor(),
    bodyMedium = body.withoutColor(),
    bodySmall = caption.withoutColor(),
    labelLarge = label.withoutColor(),
    labelMedium = caption.withoutColor(),
    labelSmall = caption.withoutColor(),
)

/** Material components colour text through [LocalContentColor], which a coloured style would override. */
private fun androidx.compose.ui.text.TextStyle.withoutColor() = copy(color = Color.Unspecified)
