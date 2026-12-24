package com.almudier.mygarage.core.presentation.components.snackbar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.almudier.mygarage.core.presentation.components.buttons.floatingShadow
import com.almudier.mygarage.core.presentation.components.icons.GarageIcons
import com.almudier.mygarage.core.presentation.preview.GarageThemeWrapper
import com.almudier.mygarage.core.presentation.preview.ThemePreviews
import com.almudier.mygarage.core.presentation.theme.GarageDesignTheme
import kotlinx.coroutines.flow.collectLatest

/** Inverted, so it stands out from the page in both themes; errors use the danger colour. */
@Composable
private fun GarageSnackbar(message: String, type: GarageSnackbarType) {
    val colors = GarageDesignTheme.colors
    val error = type == GarageSnackbarType.ERROR
    val content = if (error) colors.onDanger else colors.background
    val icon = when (type) {
        GarageSnackbarType.ERROR -> GarageIcons.Error
        GarageSnackbarType.SUCCESS -> GarageIcons.Check
        GarageSnackbarType.INFO -> GarageIcons.Info
    }

    Row(
        Modifier
            .fillMaxWidth()
            .padding(GarageDesignTheme.spacing.nr)
            .heightIn(min = 52.dp)
            .floatingShadow(RoundedCornerShape(GarageDesignTheme.radius.sm))
            .clip(RoundedCornerShape(GarageDesignTheme.radius.sm))
            .background(if (error) colors.danger else colors.text)
            .padding(horizontal = GarageDesignTheme.spacing.nr, vertical = GarageDesignTheme.spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(GarageDesignTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(22.dp))
        Text(message, style = GarageDesignTheme.typography.label.copy(color = content), modifier = Modifier.weight(1f))
    }
}

enum class GarageSnackbarType { ERROR, SUCCESS, INFO }

private data class GarageSnackbarVisuals(
    override val message: String,
    val type: GarageSnackbarType,
) : SnackbarVisuals {
    override val actionLabel: String? = null
    override val withDismissAction: Boolean = false
    override val duration: SnackbarDuration = SnackbarDuration.Short
}

@Composable
fun GarageSnackbarHost(
    manager: SnackbarManager,
    modifier: Modifier = Modifier,
) {
    val hostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(manager) {
        manager.events.collectLatest { event ->
            hostState.showSnackbar(GarageSnackbarVisuals(context.getString(event.messageRes), event.type))
        }
    }

    SnackbarHost(hostState = hostState, modifier = modifier) { data ->
        val type = (data.visuals as? GarageSnackbarVisuals)?.type ?: GarageSnackbarType.INFO
        GarageSnackbar(data.visuals.message, type)
    }
}

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun GarageSnackbarPreview() {
    Column {
        GarageSnackbar("Maintenance visit saved", GarageSnackbarType.SUCCESS)
        GarageSnackbar("No internet connection. Check it and try again.", GarageSnackbarType.ERROR)
        GarageSnackbar("Import isn't available yet", GarageSnackbarType.INFO)
    }
}
