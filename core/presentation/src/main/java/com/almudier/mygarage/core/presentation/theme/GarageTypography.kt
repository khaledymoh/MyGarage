package com.almudier.mygarage.core.presentation.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp

/** Tabular figures keep columns of numbers aligned and stop counting totals from jittering. */
private const val TABULAR_FIGURES = "tnum"

@Immutable
data class GarageTypography(
    /** The app name on intro screens (40sp). */
    val hero: TextStyle,
    /** Intro headlines (30sp). */
    val display: TextStyle,
    /** Title of a tab or root screen (28sp). */
    val h1: TextStyle,
    /** Title of a pushed screen, sheet or dialog (22sp). */
    val h2: TextStyle,
    /** Title of a section or an item (17sp). */
    val h3: TextStyle,
    /** Field values and lead paragraphs (17sp). */
    val bodyLarge: TextStyle,
    val body: TextStyle,
    /** Emphasised body: row headlines and amounts (16sp medium). */
    val label: TextStyle,
    /** Secondary text; the smallest size for anything that must be read (14sp). */
    val caption: TextStyle,
    /** The big total of a screen (34sp). */
    val numberHero: TextStyle,
    /** The value of a small stat tile (20sp). */
    val number: TextStyle,
)

private fun style(size: Int, lineHeight: Int, weight: FontWeight, color: Color) = TextStyle(
    color = color,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    fontFamily = GARAGE_FONT,
    fontWeight = weight,
    fontFeatureSettings = TABULAR_FIGURES,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
)

internal fun buildGarageTypography(colors: GarageColors) = GarageTypography(
    hero = style(40, 46, FontWeight.SemiBold, colors.text),
    display = style(30, 38, FontWeight.SemiBold, colors.text),
    h1 = style(28, 34, FontWeight.SemiBold, colors.text),
    h2 = style(22, 28, FontWeight.SemiBold, colors.text),
    h3 = style(17, 22, FontWeight.SemiBold, colors.text),
    bodyLarge = style(17, 24, FontWeight.Normal, colors.text),
    body = style(16, 22, FontWeight.Normal, colors.text),
    label = style(16, 22, FontWeight.Medium, colors.text),
    caption = style(14, 18, FontWeight.Normal, colors.dim),
    numberHero = style(34, 40, FontWeight.SemiBold, colors.text),
    number = style(20, 26, FontWeight.SemiBold, colors.text),
)

val LocalGarageTypography = compositionLocalOf { buildGarageTypography(GARAGE_COLORS_LIGHT) }
