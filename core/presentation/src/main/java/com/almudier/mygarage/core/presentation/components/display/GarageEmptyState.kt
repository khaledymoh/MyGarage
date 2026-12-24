package com.almudier.mygarage.core.presentation.components.display

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import com.almudier.mygarage.core.presentation.components.buttons.GarageButton
import com.almudier.mygarage.core.presentation.components.buttons.GarageButtonSize
import com.almudier.mygarage.core.presentation.components.buttons.GarageButtonStyle
import com.almudier.mygarage.core.presentation.components.icons.GarageIcons
import com.almudier.mygarage.core.presentation.preview.GarageThemeWrapper
import com.almudier.mygarage.core.presentation.preview.ThemePreviews
import com.almudier.mygarage.core.presentation.theme.GarageDesignTheme

/** Shown when a list or chart has nothing yet. Always offer a next step through [action]. */
@Composable
fun GarageEmptyState(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    text: String? = null,
    action: (@Composable () -> Unit)? = null,
) {
    val colors = GarageDesignTheme.colors
    val typography = GarageDesignTheme.typography

    Column(
        modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(64.dp).clip(CircleShape).background(GarageDesignTheme.controlFill),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = colors.dim, modifier = Modifier.size(28.dp))
        }
        Text(
            title,
            style = typography.h3.copy(textAlign = TextAlign.Center),
            modifier = Modifier.padding(top = GarageDesignTheme.spacing.sm).semantics { heading() },
        )
        if (text != null) {
            Text(
                text,
                style = typography.body.copy(color = colors.dim, textAlign = TextAlign.Center),
                modifier = Modifier.widthIn(max = 320.dp).padding(top = GarageDesignTheme.spacing.xxs),
            )
        }
        if (action != null) Box(Modifier.padding(top = GarageDesignTheme.spacing.nr)) { action() }
    }
}

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun GarageEmptyStatePreview() {
    GarageEmptyState(GarageIcons.Search, "No records found", text = "Nothing matches \"ceramic\" in this car's detailing records.") {
        GarageButton("Clear search", onClick = {}, style = GarageButtonStyle.SECONDARY, size = GarageButtonSize.SMALL)
    }
}
