package com.almudier.mygarage.core.presentation.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class GarageColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    /** A control or tile that sits on [surface]. */
    val surface1: Color,
    /** Pressed state on surfaces. */
    val surface2: Color,
    val primary: Color,
    /** Soft primary fill; [primary] text stays readable on it. */
    val primaryMuted: Color,
    /** Text and icons drawn on [primary]. */
    val onPrimary: Color,
    /** The one strongly coloured card of a screen. */
    val hero: Color,
    val onHero: Color,
    /** Dividers and empty bar tracks. */
    val line: Color,
    /** The line that joins the steps of a timeline. */
    val connector: Color,
    /** Edges that must be seen: fields, sheet handles, dashed cards. */
    val outline: Color,
    val text: Color,
    /** Secondary text and icons. Readable on every surface. */
    val dim: Color,
    val good: Color,
    /** Due-soon reminders. */
    val warning: Color,
    val danger: Color,
    /** Text and icons drawn on [danger]. */
    val onDanger: Color,
    val dangerMuted: Color,
    /** Behind dialogs and sheets. */
    val scrim: Color,
    val accent1: GarageAccent,
    val accent2: GarageAccent,
    val accent3: GarageAccent,
)

/**
 * One category colour in all its uses. The design system does not know what a category means;
 * features map their own types to an accent.
 */
@Immutable
data class GarageAccent(
    /** Soft fill behind an icon or a tile. */
    val container: Color,
    /** Icons, edges and small text on [container] or on a surface. */
    val content: Color,
    /** The main text of a tile filled with [container]. */
    val onContainer: Color,
    /** Bars and other marks on a surface. */
    val chart: Color,
    /** Bars and other marks on [GarageColors.hero]. */
    val onHero: Color,
)

/** The light palette. In a composition read [GarageDesignTheme.colors]; use this only where there is no theme, such as the widget. */
val GARAGE_COLORS_LIGHT = GarageColors(
    isDark = false,
    background = Color(0xFFF0F2F4),
    surface = Color(0xFFFFFFFF),
    surface1 = Color(0xFFF0F2F4),
    surface2 = Color(0xFFE9ECEF),
    primary = Color(0xFF1569CF),
    primaryMuted = Color(0xFFEAF2FC),
    onPrimary = Color(0xFFFFFFFF),
    hero = Color(0xFF1569CF),
    onHero = Color(0xFFFFFFFF),
    line = Color(0xFFE3E7EB),
    connector = Color(0xFFCDD4DB),
    outline = Color(0xFF7D8792),
    text = Color(0xFF171A1E),
    dim = Color(0xFF59626C),
    good = Color(0xFF0A6355),
    warning = Color(0xFF8A4700),
    danger = Color(0xFFB3261E),
    onDanger = Color(0xFFFFFFFF),
    dangerMuted = Color(0xFFFBE4E2),
    scrim = Color(0x80000000),
    accent1 = GarageAccent(
        container = Color(0xFFD7F0EA), content = Color(0xFF0A6355), onContainer = Color(0xFF0A6355),
        chart = Color(0xFF0E9079), onHero = Color(0xFF6FE8CF),
    ),
    accent2 = GarageAccent(
        container = Color(0xFFFFE6C7), content = Color(0xFF8A4700), onContainer = Color(0xFF8A4700),
        chart = Color(0xFFD97B0B), onHero = Color(0xFFFFC05C),
    ),
    accent3 = GarageAccent(
        container = Color(0xFFE4E1FB), content = Color(0xFF4F40B0), onContainer = Color(0xFF4F40B0),
        chart = Color(0xFF6F5FDB), onHero = Color(0xFFDDD5FF),
    ),
)

/** The dark palette; see [GARAGE_COLORS_LIGHT]. */
val GARAGE_COLORS_DARK = GarageColors(
    isDark = true,
    background = Color(0xFF131519),
    surface = Color(0xFF1E2126),
    surface1 = Color(0xFF292D34),
    surface2 = Color(0xFF343942),
    primary = Color(0xFF6FAAF0),
    primaryMuted = Color(0xFF1B2F47),
    onPrimary = Color(0xFF0C2038),
    hero = Color(0xFF1F4270),
    onHero = Color(0xFFFFFFFF),
    line = Color(0xFF2E333A),
    connector = Color(0xFF323A47),
    outline = Color(0xFF6E7783),
    text = Color(0xFFE2E5E9),
    dim = Color(0xFFA3AAB4),
    good = Color(0xFF7FD0BD),
    warning = Color(0xFFEBB565),
    danger = Color(0xFFF2A199),
    onDanger = Color(0xFF3A0F0B),
    dangerMuted = Color(0xFF3B2624),
    scrim = Color(0x80000000),
    accent1 = GarageAccent(
        container = Color(0xFF1F3430), content = Color(0xFF7FD0BD), onContainer = Color(0xFFE2E5E9),
        chart = Color(0xFF7FD0BD), onHero = Color(0xFF7FD0BD),
    ),
    accent2 = GarageAccent(
        container = Color(0xFF3A2E1C), content = Color(0xFFEBB565), onContainer = Color(0xFFE2E5E9),
        chart = Color(0xFFEBB565), onHero = Color(0xFFEBB565),
    ),
    accent3 = GarageAccent(
        container = Color(0xFF2C2A3F), content = Color(0xFFB8B0E0), onContainer = Color(0xFFE2E5E9),
        chart = Color(0xFFB8B0E0), onHero = Color(0xFFC6BFEA),
    ),
)

val LocalGarageColors = compositionLocalOf { GARAGE_COLORS_LIGHT }

/**
 * Fill of controls (icon buttons, chips, secondary buttons, search fields) for the surface they
 * sit on. On the page it is [GarageColors.surface]; cards, sheets and dialogs switch it to
 * [GarageColors.surface1] so a control never disappears into its container.
 */
val LocalGarageControlFill = compositionLocalOf { Color.Unspecified }
