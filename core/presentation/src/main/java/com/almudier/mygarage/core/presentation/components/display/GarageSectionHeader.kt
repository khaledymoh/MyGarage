package com.almudier.mygarage.core.presentation.components.display

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.almudier.mygarage.core.presentation.preview.GarageThemeWrapper
import com.almudier.mygarage.core.presentation.preview.ThemePreviews
import com.almudier.mygarage.core.presentation.theme.GarageDesignTheme

/**
 * The heading of a section, with an optional trailing slot (count, total, action). Above a card it is
 * [inset] a little to sit with the card's round corner; pass `false` inside a card, to line up with its content.
 */
@Composable
fun GarageSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    style: GarageSectionHeaderStyle = GarageSectionHeaderStyle.TITLE,
    inset: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = GarageDesignTheme.colors
    val typography = GarageDesignTheme.typography
    val titleStyle = when (style) {
        GarageSectionHeaderStyle.TITLE -> typography.h3
        GarageSectionHeaderStyle.LABEL -> typography.label.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = colors.dim)
    }

    Row(
        modifier.fillMaxWidth().padding(horizontal = if (inset) GarageDesignTheme.spacing.xxs else 0.dp),
        horizontalArrangement = Arrangement.spacedBy(GarageDesignTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = titleStyle, modifier = Modifier.weight(1f).semantics { heading() })
        if (trailing != null) {
            CompositionLocalProvider(
                LocalTextStyle provides typography.label.copy(fontSize = 15.sp, color = colors.dim),
                LocalContentColor provides colors.dim,
                content = trailing,
            )
        }
    }
}

enum class GarageSectionHeaderStyle {
    /** Starts a section of content. */
    TITLE,

    /** Names a group of rows that explain themselves, as in Settings. */
    LABEL,
}

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun GarageSectionHeaderPreview() {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        GarageSectionHeader("Service reminders")
        GarageSectionHeader("Items", trailing = { Text("9 items") })
        GarageSectionHeader("Units and format", style = GarageSectionHeaderStyle.LABEL)
    }
}
