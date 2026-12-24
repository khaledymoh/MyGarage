package com.almudier.mygarage.core.presentation.components.display

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.almudier.mygarage.core.presentation.preview.GarageThemeWrapper
import com.almudier.mygarage.core.presentation.preview.ThemePreviews
import com.almudier.mygarage.core.presentation.theme.GarageDesignTheme

/** The part of the drawing's coordinate system that is shown. */
private const val VIEW_LEFT = 19f
private const val VIEW_TOP = 21f
private const val VIEW_WIDTH = 70f
private const val VIEW_HEIGHT = 58f

/** The opening of the garage. */
private const val DOOR_LEFT = 32f
private const val DOOR_TOP = 44f
private const val DOOR_WIDTH = 44f
private const val DOOR_HEIGHT = 32f

private const val SLAT_HEIGHT = 3.8f
private const val SLAT_PITCH = 4.6f
private const val SHOWN_SLATS = 3

/** Behind the roof while the door is open; they fill the opening when it is closed. */
private const val HIDDEN_SLATS = 4
private const val LIP_TOP = 57f
private const val LIP_HEIGHT = 1.3f

/** How far the open door hangs above the ground. */
private const val DOOR_TRAVEL = DOOR_TOP + DOOR_HEIGHT - LIP_TOP - LIP_HEIGHT

private val LIGHT_ART = ArtColors(
    inside = Color(0xFF18212D),
    car = Color(0xFF26323F),
    slats = listOf(Color(0xFFC3CEDA), Color(0xFFB2BFCD), Color(0xFFA1B0C0)),
    lip = Color(0xFF1569CF),
    frame = Color(0xFF66727F),
    roof = Color(0xFF1569CF),
)

private val DARK_ART = ArtColors(
    inside = Color(0xFF05080D),
    car = Color(0xFF141E2D),
    slats = listOf(Color(0xFF3A4860), Color(0xFF2C384C), Color(0xFF222C3D)),
    lip = Color(0xFF8CC4FF),
    frame = Color(0xFF93A1B7),
    roof = Color(0xFFEDF2FA),
)

private const val HEADLIGHT_RADIUS = 13f

/** The light around a headlight, at full strength in the middle. Drawn in the headlight's own coordinates. */
private val HEADLIGHT = Brush.radialGradient(
    0f to Color(0xD99CCBFF),
    0.5f to Color(0x4D5AA9FF),
    1f to Color(0x005AA9FF),
    center = Offset.Zero,
    radius = HEADLIGHT_RADIUS,
)

/**
 * The app's garage with a car inside, in the colours of the theme in use. Decorative: it says
 * nothing to TalkBack. It keeps its own shape, so give it a width or a height.
 *
 * @param door how far the door is open, from 0 (closed) to 1. Read while drawing, like [lights].
 * @param lights how bright the headlights are, from 0 (off) to 1.
 */
@Composable
fun GarageArt(modifier: Modifier = Modifier, door: () -> Float = { 1f }, lights: () -> Float = { 1f }) {
    val colors = if (GarageDesignTheme.colors.isDark) DARK_ART else LIGHT_ART
    val paths = remember { ArtPaths() }

    Spacer(
        modifier.aspectRatio(VIEW_WIDTH / VIEW_HEIGHT).drawBehind {
            val scale = size.width / VIEW_WIDTH
            withTransform({
                scale(scale, scale, pivot = Offset.Zero)
                translate(-VIEW_LEFT, -VIEW_TOP)
            }) { drawGarage(colors, paths, door(), lights()) }
        },
    )
}

private class ArtColors(
    val inside: Color,
    val car: Color,
    val slats: List<Color>,
    val lip: Color,
    val frame: Color,
    val roof: Color,
)

private class ArtPaths {
    val car = path("M35 76V66C35 62.5 37 60.8 40 60.4L44 59.2H64L68 60.4C71 60.8 73 62.5 73 66V76Z")
    val lenses = path("M36.5 62.6 49 65.4 48.4 68.2 37.6 66.8ZM71.5 62.6 59 65.4 59.6 68.2 70.4 66.8Z")
    val roof = path("M23 46 54 25.5 85 46")

    private fun path(data: String): Path = PathParser().parsePathString(data).toPath()
}

private fun DrawScope.drawGarage(colors: ArtColors, paths: ArtPaths, door: Float, lights: Float) {
    clipRect(DOOR_LEFT, DOOR_TOP, DOOR_LEFT + DOOR_WIDTH, DOOR_TOP + DOOR_HEIGHT) {
        drawRect(colors.inside, Offset(DOOR_LEFT, DOOR_TOP), Size(DOOR_WIDTH, DOOR_HEIGHT))
        drawPath(paths.car, colors.car)
        drawHeadlight(43.5f, lights)
        drawHeadlight(64.5f, lights)
        drawPath(paths.lenses, Color.White, alpha = lights)
        translate(top = (1f - door) * DOOR_TRAVEL) { drawDoor(colors) }
    }
    val bottom = DOOR_TOP + DOOR_HEIGHT
    drawLine(colors.frame, Offset(DOOR_LEFT, DOOR_TOP), Offset(DOOR_LEFT, bottom), 2f)
    drawLine(colors.frame, Offset(DOOR_LEFT + DOOR_WIDTH, DOOR_TOP), Offset(DOOR_LEFT + DOOR_WIDTH, bottom), 2f)
    drawLine(colors.frame, Offset(24f, bottom), Offset(84f, bottom), 1.4f, StrokeCap.Round)
    drawPath(paths.roof, colors.roof, style = Stroke(6.4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.drawHeadlight(x: Float, brightness: Float) {
    withTransform({
        translate(x, 65.6f)
        scale(1f, 0.5f, pivot = Offset.Zero)
    }) { drawCircle(HEADLIGHT, HEADLIGHT_RADIUS, Offset.Zero, alpha = brightness) }
}

private fun DrawScope.drawDoor(colors: ArtColors) {
    val top = DOOR_TOP - HIDDEN_SLATS * SLAT_PITCH
    // The gaps between the slats: the car must not show through them.
    drawRect(colors.inside, Offset(DOOR_LEFT, top), Size(DOOR_WIDTH, LIP_TOP - top))
    for (slat in -HIDDEN_SLATS until SHOWN_SLATS) {
        drawRect(colors.slats[slat.coerceAtLeast(0)], Offset(DOOR_LEFT, DOOR_TOP + slat * SLAT_PITCH), Size(DOOR_WIDTH, SLAT_HEIGHT))
    }
    drawRect(colors.lip, Offset(DOOR_LEFT, LIP_TOP), Size(DOOR_WIDTH, LIP_HEIGHT))
}

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun GarageArtPreview() {
    Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        GarageArt(Modifier.width(110.dp), door = { 0f }, lights = { 0f })
        GarageArt(Modifier.width(110.dp), door = { 0.5f }, lights = { 0f })
        GarageArt(Modifier.width(110.dp))
    }
}
