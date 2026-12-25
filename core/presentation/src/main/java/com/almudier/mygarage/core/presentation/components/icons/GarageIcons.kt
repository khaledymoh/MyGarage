package com.almudier.mygarage.core.presentation.components.icons

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.almudier.mygarage.core.presentation.preview.GarageThemeWrapper
import com.almudier.mygarage.core.presentation.preview.ThemePreviews
import com.almudier.mygarage.core.presentation.theme.GarageDesignTheme

/** For an icon that is drawn large. */
private const val THIN = 1.4f
private const val REGULAR = 1.9f
internal const val BOLD = 2.1f
private const val TAB = 1.8f
private const val TAB_SELECTED = 2.2f

private const val DASH = "M3 10.5L12 3l9 7.5V21h-6v-6H9v6H3z"
private const val LOG = "M8 6h12M8 12h12M8 18h12M4 6h.01M4 12h.01M4 18h.01"
private const val INSIGHTS = "M5 20V11M12 20V4M19 20v-6"
private const val SETTINGS = "M9 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0z" +
    "M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 1 1-2.83 2.83l-.06-.06a1.65 1.65 0 0 0-2.8 1.17V21a2 2 0 1 1-4 0v-.09" +
    "a1.65 1.65 0 0 0-2.9-1.08l-.06.06a2 2 0 1 1-2.83-2.83l.06-.06A1.65 1.65 0 0 0 3.09 14H3a2 2 0 1 1 0-4h.09" +
    "a1.65 1.65 0 0 0 1.17-2.8l-.06-.06a2 2 0 1 1 2.83-2.83l.06.06A1.65 1.65 0 0 0 10 3.09V3a2 2 0 1 1 4 0v.09" +
    "a1.65 1.65 0 0 0 2.9 1.08l.06-.06a2 2 0 1 1 2.83 2.83l-.06.06A1.65 1.65 0 0 0 20.91 10H21a2 2 0 1 1 0 4h-.09a1.65 1.65 0 0 0-1.51 1z"

/**
 * The app's own line icons, drawn on a 24 grid with round caps. Use them instead of Material icons
 * so every screen has one icon style; add a missing one here from its path data.
 */
object GarageIcons {
    val Add = lineIcon("Add", "M12 5v14M5 12h14", stroke = BOLD)
    val ArrowBack = lineIcon("ArrowBack", "M20 12H4M10 6l-6 6 6 6", stroke = BOLD, autoMirror = true)
    val Calendar = lineIcon("Calendar", "M6 5h12a2 2 0 0 1 2 2v12a2 2 0 0 1 -2 2h-12a2 2 0 0 1 -2 -2v-12a2 2 0 0 1 2 -2zM4 10h16M8 3v4M16 3v4")
    val Camera = lineIcon("Camera", "M4 8h4l2-3h4l2 3h4v11H4z" + circle(12f, 13f, 3.5f))
    val Car = lineIcon(
        "Car",
        "M19 17h2c.6 0 1-.4 1-1v-3c0-.9-.7-1.7-1.5-1.9C18.7 10.6 16 10 16 10s-1.3-1.4-2.2-2.3c-.5-.4-1.1-.7-1.8-.7H5c-.6 0-1.1.4-1.4.9" +
            "l-1.4 2.9A3.7 3.7 0 0 0 2 12v4c0 .6.4 1 1 1h2M9 17h6" + circle(7f, 17f, 2f) + circle(17f, 17f, 2f),
        stroke = THIN,
    )
    val Check = lineIcon("Check", "M5 12.5l4.5 4.5L19 7.5", stroke = 2.4f)
    val ChevronDown = lineIcon("ChevronDown", "M6 9l6 6 6-6")
    val ChevronLeft = lineIcon("ChevronLeft", "M15 6l-6 6 6 6", stroke = BOLD, autoMirror = true)
    val ChevronRight = lineIcon("ChevronRight", "M9 6l6 6-6 6", autoMirror = true)
    val Clock = lineIcon("Clock", circle(12f, 12f, 9f) + "M12 7v5l3 2")
    val Close = lineIcon("Close", "M6 6l12 12M18 6L6 18", stroke = BOLD)
    val Delete = lineIcon("Delete", "M4 7h16M9 7V4h6v3M6 7l1 14h10l1-14M10 11v6M14 11v6")
    val Detailing = lineIcon("Detailing", "M12 22a7 7 0 0 0 7-7c0-2-1-3.9-3-5.5s-3.5-4-4-6.5c-.5 2.5-2 4.9-4 6.5C6 11.1 5 13 5 15a7 7 0 0 0 7 7z")
    val Download = lineIcon("Download", "M12 4v11M7 11l5 5 5-5M5 20h14")
    val Edit = lineIcon("Edit", "M4 20h4L19 9l-4-4L4 16zM13 7l4 4", stroke = BOLD)
    val Error = lineIcon("Error", circle(12f, 12f, 9f) + "M12 7.5v5.5M12 16.5h.01")
    val Filters = lineIcon("Filters", "M4 7h10M18 7h2M4 17h2M10 17h10" + circle(16f, 7f, 2f) + circle(8f, 17f, 2f), stroke = BOLD)
    val Info = lineIcon("Info", circle(12f, 12f, 9f) + "M12 11v5.5M12 7.5h.01")
    val Maintenance = lineIcon(
        "Maintenance",
        "M14.7 6.3a1 1 0 0 0 0 1.4l1.6 1.6a1 1 0 0 0 1.4 0l3.77-3.77a6 6 0 0 1-7.94 7.94l-6.91 6.91a2.12 2.12 0 0 1-3-3" +
            "l6.91-6.91a6 6 0 0 1 7.94-7.94l-3.76 3.76z",
    )
    val Money = lineIcon("Money", "M5 6h14a2 2 0 0 1 2 2v8a2 2 0 0 1 -2 2h-14a2 2 0 0 1 -2 -2v-8a2 2 0 0 1 2 -2z" + circle(12f, 12f, 2.5f) + "M6.5 12h.01M17.5 12h.01")
    val Moon = lineIcon("Moon", "M20 14.5A8.5 8.5 0 0 1 9.5 4a8.5 8.5 0 1 0 10.5 10.5z")
    val Remove = lineIcon("Remove", "M6 12h12", stroke = BOLD)
    val Ruler = lineIcon("Ruler", "M4.5 8h15a1.5 1.5 0 0 1 1.5 1.5v5a1.5 1.5 0 0 1 -1.5 1.5h-15a1.5 1.5 0 0 1 -1.5 -1.5v-5a1.5 1.5 0 0 1 1.5 -1.5zM7 8v3M11 8v4M15 8v3M19 8v3")
    val Search = lineIcon("Search", circle(11f, 11f, 6.5f) + "M16 16l4 4", stroke = BOLD)
    val SignOut = lineIcon("SignOut", "M10 4H5v16h5M14 8l4 4-4 4M18 12H9", autoMirror = true)
    val Swap = lineIcon("Swap", "M4 9h15M15 5l4 4-4 4M20 16H5M9 12l-4 4 4 4", stroke = BOLD)
    val Upgrade = lineIcon("Upgrade", "M13 2L3 14h9l-1 8 10-12h-9l1-8z")
    val Upload = lineIcon("Upload", "M12 16V5M7 9l5-5 5 5M5 20h14")

    val Dash = lineIcon("Dash", DASH, stroke = TAB)
    val DashSelected = lineIcon("DashSelected", DASH, stroke = TAB_SELECTED)
    val Log = lineIcon("Log", LOG, stroke = TAB)
    val LogSelected = lineIcon("LogSelected", LOG, stroke = TAB_SELECTED)
    val Insights = lineIcon("Insights", INSIGHTS, stroke = TAB)
    val InsightsSelected = lineIcon("InsightsSelected", INSIGHTS, stroke = TAB_SELECTED)
    val Settings = lineIcon("Settings", SETTINGS, stroke = TAB)
    val SettingsSelected = lineIcon("SettingsSelected", SETTINGS, stroke = TAB_SELECTED)
}

/** Path data of a circle; path data has no circle command. */
private fun circle(cx: Float, cy: Float, r: Float) =
    "M${cx - r} ${cy}a$r $r 0 1 0 ${2 * r} 0a$r $r 0 1 0 ${-2 * r} 0z"

private fun lineIcon(name: String, path: String, stroke: Float = REGULAR, autoMirror: Boolean = false): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
        autoMirror = autoMirror,
    ).addPath(
        pathData = addPathNodes(path),
        stroke = SolidColor(Color.Black),
        strokeLineWidth = stroke,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
    ).build()

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun GarageIconsPreview() {
    FlowRow(
        Modifier.padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        with(GarageIcons) {
            listOf(
                Add, ArrowBack, Calendar, Camera, Car, Check, ChevronDown, ChevronLeft, ChevronRight, Clock, Close, Delete,
                Detailing, Download, Edit, Error, Filters, Info, Maintenance, Money, Moon, Remove, Ruler, Search, SignOut,
                Swap, Upgrade, Upload, Dash, DashSelected, Log, LogSelected, Insights, InsightsSelected, Settings, SettingsSelected,
            )
        }.forEach { Icon(it, contentDescription = it.name, tint = GarageDesignTheme.colors.text, modifier = Modifier.size(28.dp)) }
    }
}
