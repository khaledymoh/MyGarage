package com.almudier.mygarage.core.presentation.components.display

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.almudier.mygarage.core.presentation.components.buttons.GarageDot
import com.almudier.mygarage.core.presentation.components.icons.GarageIcons
import com.almudier.mygarage.core.presentation.preview.GarageThemeWrapper
import com.almudier.mygarage.core.presentation.preview.ThemePreviews
import com.almudier.mygarage.core.presentation.theme.GarageDesignTheme

/** Small status label. Color and icon are parameters: "Due soon", "Overdue", "Synced"… */
@Composable
fun GarageBadge(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    style: GarageBadgeStyle = GarageBadgeStyle.TINTED,
    icon: ImageVector? = null,
) {
    val typography = GarageDesignTheme.typography

    if (style == GarageBadgeStyle.DOT) {
        Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            GarageDot(color)
            Text(text, style = typography.caption)
        }
        return
    }

    Row(
        modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        Text(text, style = typography.caption.copy(color = color, fontWeight = FontWeight.Medium))
    }
}

enum class GarageBadgeStyle { TINTED, DOT }

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun GarageBadgePreview() {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        GarageBadge("Oil due in 3 weeks", GarageDesignTheme.colors.warning, icon = GarageIcons.Clock)
        GarageBadge("Overdue 4 days", GarageDesignTheme.colors.danger, icon = GarageIcons.Error)
        GarageBadge("Synced", GarageDesignTheme.colors.good, style = GarageBadgeStyle.DOT)
    }
}
