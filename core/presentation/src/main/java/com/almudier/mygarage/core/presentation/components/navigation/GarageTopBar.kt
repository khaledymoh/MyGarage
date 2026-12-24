package com.almudier.mygarage.core.presentation.components.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.almudier.mygarage.core.presentation.components.buttons.GarageIconButton
import com.almudier.mygarage.core.presentation.components.buttons.GarageIconButtonStyle
import com.almudier.mygarage.core.presentation.components.icons.GarageIcons
import com.almudier.mygarage.core.presentation.preview.GarageThemeWrapper
import com.almudier.mygarage.core.presentation.preview.ThemePreviews
import com.almudier.mygarage.core.presentation.theme.GarageDesignTheme

/** Top bar for pushed screens. Navigation, title and actions are slots. */
@Composable
fun GarageTopBar(
    modifier: Modifier = Modifier,
    navigationIcon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    containerColor: Color = GarageDesignTheme.colors.background,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(containerColor)
            .statusBarsPadding()
            .heightIn(min = 64.dp)
            .padding(horizontal = GarageDesignTheme.spacing.nr, vertical = GarageDesignTheme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(GarageDesignTheme.spacing.sm),
    ) {
        navigationIcon?.invoke()
        Box(Modifier.weight(1f)) {
            CompositionLocalProvider(LocalTextStyle provides GarageDesignTheme.typography.h2) {
                title?.invoke()
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = actions,
        )
    }
}

/** The screen name. It wraps to a second line rather than being cut at large font sizes. */
@Composable
fun GarageTopBarTitle(title: String) {
    Text(title, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.semantics { heading() })
}

/**
 * The large title of a tab, with optional round buttons at its end. It adds no side padding, so it
 * lines up with the content of the screen that holds it.
 */
@Composable
fun GarageTabTitle(title: String, modifier: Modifier = Modifier, actions: @Composable RowScope.() -> Unit = {}) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 64.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(GarageDesignTheme.spacing.xs),
    ) {
        Text(title, style = GarageDesignTheme.typography.h1, modifier = Modifier.weight(1f).semantics { heading() })
        actions()
    }
}

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun GarageTopBarPreview() {
    Column {
        GarageTabTitle("Log", Modifier.padding(horizontal = 16.dp)) {
            GarageIconButton(GarageIcons.Search, "Search", onClick = {})
            GarageIconButton(GarageIcons.Filters, "Filters", onClick = {})
        }
        GarageTopBar(
            navigationIcon = { GarageIconButton(GarageIcons.Close, "Close", onClick = {}) },
            title = { GarageTopBarTitle("Add log") },
        )
        GarageTopBar(
            navigationIcon = { GarageIconButton(GarageIcons.ArrowBack, "Back", onClick = {}) },
            title = { GarageTopBarTitle("Upgrade") },
            actions = {
                GarageIconButton(GarageIcons.Edit, "Edit", onClick = {})
                GarageIconButton(GarageIcons.Delete, "Delete", onClick = {}, style = GarageIconButtonStyle.DANGER)
            },
        )
    }
}
