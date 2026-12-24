package com.almudier.mygarage.core.presentation.components.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector2D
import androidx.compose.animation.core.TwoWayConverter
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.almudier.mygarage.core.presentation.motion.GarageMotion
import com.almudier.mygarage.core.presentation.preview.GarageThemeWrapper
import com.almudier.mygarage.core.presentation.preview.ThemePreviews
import com.almudier.mygarage.core.presentation.theme.GarageDesignTheme
import kotlin.math.abs

private val TAB_SPAN_CONVERTER = TwoWayConverter<TabSpan, AnimationVector2D>(
    convertToVector = { AnimationVector2D(it.left, it.width) },
    convertFromVector = { TabSpan(it.v1, it.v2) },
)

private val TAB_HEIGHT = 44.dp

/**
 * Segmented tabs. The container draws the track and the fill behind the selected tab, which slides
 * to a newly chosen one; each tab is a slot added with [GarageTab].
 */
@Composable
fun GarageTabs(
    modifier: Modifier = Modifier,
    content: @Composable GarageTabsScope.() -> Unit,
) {
    val fill = remember { SelectionFill() }
    val color = GarageDesignTheme.colors.primary

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(GarageDesignTheme.controlFill)
            .padding(4.dp)
            .drawBehind {
                val span = fill.position?.value ?: return@drawBehind
                drawRoundRect(color, Offset(span.left, 0f), Size(span.width, size.height), CornerRadius(size.height / 2))
            }
            .selectableGroup(),
    ) {
        GarageTabsScopeImpl(this, fill).content()
    }
}

/** Scope for [GarageTabs]; add tabs with [GarageTab]. */
@Stable
interface GarageTabsScope : RowScope

/** Where the selected tab sits in the track, in pixels from its left edge. */
private data class TabSpan(val left: Float, val width: Float)

@Stable
private class SelectionFill {
    /** Null until the first layout; the selected tab fills itself until then. */
    var position by mutableStateOf<Animatable<TabSpan, AnimationVector2D>?>(null)
        private set

    suspend fun moveTo(span: TabSpan) {
        val current = position
        when {
            current == null -> position = Animatable(span, TAB_SPAN_CONVERTER)
            // The track was resized, for example on rotation: nothing was chosen, so nothing slides.
            abs(current.targetValue.width - span.width) > 1f -> current.snapTo(span)
            else -> current.animateTo(span, GarageMotion.moveSpring())
        }
    }
}

private class GarageTabsScopeImpl(row: RowScope, val fill: SelectionFill) : GarageTabsScope, RowScope by row

@Composable
fun GarageTabsScope.GarageTab(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    label: @Composable () -> Unit,
) {
    val colors = GarageDesignTheme.colors
    val fill = (this as GarageTabsScopeImpl).fill
    val content by animateColorAsState(if (selected) colors.onPrimary else colors.dim, GarageMotion.quick(), label = "tabContent")
    var span by remember { mutableStateOf<TabSpan?>(null) }

    LaunchedEffect(selected, span) {
        val current = span
        if (selected && current != null) fill.moveTo(current)
    }

    Row(
        modifier = modifier
            .weight(1f)
            .heightIn(min = TAB_HEIGHT)
            .onPlaced { span = TabSpan(it.positionInParent().x, it.size.width.toFloat()) }
            .clip(CircleShape)
            .then(if (selected && fill.position == null) Modifier.background(colors.primary) else Modifier)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = GarageDesignTheme.spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val style = GarageDesignTheme.typography.label.copy(color = content, fontWeight = FontWeight.SemiBold)
        CompositionLocalProvider(LocalContentColor provides content, LocalTextStyle provides style) {
            leading?.invoke()
            label()
        }
    }
}

/** Convenience: a text tab. */
@Composable
fun GarageTabsScope.GarageTab(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    GarageTab(selected = selected, onClick = onClick) {
        Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun GarageTabsPreview() {
    var selected by remember { mutableIntStateOf(0) }

    Column(Modifier.padding(16.dp)) {
        GarageTabs {
            listOf("This year", "All time").forEachIndexed { i, label -> GarageTab(label, selected == i, { selected = i }) }
        }
    }
}
