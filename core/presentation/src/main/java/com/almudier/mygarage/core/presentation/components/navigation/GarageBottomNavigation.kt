package com.almudier.mygarage.core.presentation.components.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.sp
import com.almudier.mygarage.core.presentation.components.buttons.GarageIconButton
import com.almudier.mygarage.core.presentation.components.buttons.GarageIconButtonSize
import com.almudier.mygarage.core.presentation.components.buttons.GarageIconButtonStyle
import com.almudier.mygarage.core.presentation.components.buttons.floatingShadow
import com.almudier.mygarage.core.presentation.components.icons.GarageIcons
import com.almudier.mygarage.core.presentation.motion.GarageMotion
import com.almudier.mygarage.core.presentation.preview.GarageThemeWrapper
import com.almudier.mygarage.core.presentation.preview.ThemePreviews
import com.almudier.mygarage.core.presentation.theme.GarageDesignTheme

/** Height of the floating bottom bar, so tab content can pad its last item above it. */
val LocalMainBottomBarInset = staticCompositionLocalOf { 0.dp }

private val BarHeight = 64.dp
private val BottomGap = 24.dp

/** Space kept between the bar and the system navigation area when that area is tall (3-button mode). */
private val SystemBarGap = 8.dp

private const val UNSETTLED_SCALE = 0.9f

/**
 * Floating bottom bar: a rounded bar with the tab items from [content] (use [GarageNavItem]) and a
 * separate round [action] beside it. It has no background of its own, so screen content scrolls
 * behind it.
 */
@Composable
fun GarageBottomNavigation(
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val systemBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = GarageDesignTheme.spacing.nr)
            .padding(bottom = max(BottomGap, systemBar + SystemBarGap)),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier
                .weight(1f)
                .heightIn(min = BarHeight)
                .floatingShadow(CircleShape)
                .clip(CircleShape)
                .background(GarageDesignTheme.colors.surface)
                .padding(horizontal = 6.dp)
                .selectableGroup(),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
        action?.invoke()
    }
}

/** One tab of [GarageBottomNavigation]. Choosing it changes its colour and lets the icon settle into place. */
@Composable
fun RowScope.GarageNavItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    selectedIcon: ImageVector = icon,
) {
    val colors = GarageDesignTheme.colors
    val color by animateColorAsState(if (selected) colors.primary else colors.dim, GarageMotion.quick(), label = "navItemColor")
    val iconScale = remember { Animatable(1f) }
    var wasSelected by remember { mutableStateOf(selected) }
    LaunchedEffect(selected) {
        if (selected && !wasSelected) {
            iconScale.snapTo(UNSETTLED_SCALE)
            iconScale.animateTo(1f, GarageMotion.touchSpring())
        }
        wasSelected = selected
    }
    Column(
        modifier = modifier
            .weight(1f)
            .heightIn(min = BarHeight)
            .selectable(
                selected = selected,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = 32.dp),
                role = Role.Tab,
                onClick = onClick,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
    ) {
        Icon(
            if (selected) selectedIcon else icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(24.dp).graphicsLayer {
                scaleX = iconScale.value
                scaleY = iconScale.value
            },
        )
        Text(
            label,
            style = GarageDesignTheme.typography.caption.copy(
                color = color,
                fontSize = 12.sp,
                lineHeight = 15.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Visible,
        )
    }
}

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun GarageBottomNavigationPreview() {
    GarageBottomNavigation(
        Modifier.padding(top = 24.dp),
        action = {
            GarageIconButton(GarageIcons.Add, "Add record", onClick = {}, style = GarageIconButtonStyle.Filled, size = GarageIconButtonSize.Large)
        },
    ) {
        GarageNavItem(true, {}, GarageIcons.Dash, "Dash", selectedIcon = GarageIcons.DashSelected)
        GarageNavItem(false, {}, GarageIcons.Log, "Log")
        GarageNavItem(false, {}, GarageIcons.Insights, "Insights")
        GarageNavItem(false, {}, GarageIcons.Settings, "Settings")
    }
}
