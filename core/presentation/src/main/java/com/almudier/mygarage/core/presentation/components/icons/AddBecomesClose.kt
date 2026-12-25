package com.almudier.mygarage.core.presentation.components.icons

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.util.lerp
import kotlin.math.sqrt

/** Half a line of [GarageIcons.Add] and of [GarageIcons.Close], as parts of the icon's size. */
private const val ADD_ARM = 7f / 24f
private val CLOSE_ARM = 6f * sqrt(2f) / 24f

/**
 * Draws [GarageIcons.Add] turning into [GarageIcons.Close]: the first at a [progress] of 0, the second at 1. Both icons are
 * two crossed lines, so this has to follow when one of them is drawn differently.
 */
internal fun DrawScope.drawAddBecomingClose(progress: Float, center: Offset, iconSize: Float, color: Color) {
    val arm = iconSize * lerp(ADD_ARM, CLOSE_ARM, progress)
    val stroke = iconSize * BOLD / 24f

    rotate(45f * progress, center) {
        drawLine(color, center - Offset(arm, 0f), center + Offset(arm, 0f), stroke, StrokeCap.Round)
        drawLine(color, center - Offset(0f, arm), center + Offset(0f, arm), stroke, StrokeCap.Round)
    }
}
