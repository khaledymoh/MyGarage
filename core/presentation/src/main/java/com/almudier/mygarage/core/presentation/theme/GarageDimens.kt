package com.almudier.mygarage.core.presentation.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class GarageSpacing(
    val xxs: Dp,
    val xs: Dp,
    val sm: Dp,
    val nr: Dp,
    val md: Dp,
    val lr: Dp,
    val xl: Dp,
    val xxl: Dp,
)

@Immutable
data class GarageRadius(
    /** Bars in charts. */
    val xxs: Dp,
    /** Thumbnails. */
    val xs: Dp,
    /** Fields and tiles inside a card. */
    val sm: Dp,
    /** Fields joined in one box. */
    val group: Dp,
    /** Cards and list groups. */
    val md: Dp,
    /** Large cards: the hero card, car photos. */
    val lg: Dp,
    /** Sheets and dialogs. */
    val xl: Dp,
    /** Buttons, chips, icon tiles. */
    val full: Dp,
)

@Immutable
data class GarageStroke(
    val thin: Dp,
    val medium: Dp,
    /** The edge of a selected, focused or invalid element. */
    val thick: Dp,
)

internal val GARAGE_SPACING = GarageSpacing(
    xxs = 4.dp,
    xs = 8.dp,
    sm = 12.dp,
    nr = 16.dp,
    md = 20.dp,
    lr = 24.dp,
    xl = 32.dp,
    xxl = 48.dp,
)

internal val GARAGE_RADIUS = GarageRadius(
    xxs = 3.dp,
    xs = 12.dp,
    sm = 16.dp,
    group = 18.dp,
    md = 20.dp,
    lg = 24.dp,
    xl = 28.dp,
    full = 1000.dp,
)

internal val GARAGE_STROKE = GarageStroke(
    thin = 1.dp,
    medium = 1.5.dp,
    thick = 2.dp,
)

val LocalGarageSpacing = staticCompositionLocalOf { GARAGE_SPACING }

val LocalGarageRadius = staticCompositionLocalOf { GARAGE_RADIUS }

val LocalGarageStroke = staticCompositionLocalOf { GARAGE_STROKE }
