package com.almudier.mygarage.core.presentation.components.overlay

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.almudier.mygarage.core.presentation.components.buttons.GarageButton
import com.almudier.mygarage.core.presentation.components.buttons.GarageButtonSize
import com.almudier.mygarage.core.presentation.components.buttons.GarageButtonStyle
import com.almudier.mygarage.core.presentation.components.icons.GarageIcons
import com.almudier.mygarage.core.presentation.components.layout.GarageTone
import com.almudier.mygarage.core.presentation.preview.GarageThemeWrapper
import com.almudier.mygarage.core.presentation.preview.ThemePreviews
import com.almudier.mygarage.core.presentation.theme.GarageDesignTheme
import com.almudier.mygarage.core.presentation.theme.OnSurface

private val DIALOG_MARGIN = 24.dp
private val DIALOG_MAX_WIDTH = 420.dp

/**
 * Confirm dialog for destructive or account actions. Title, text and buttons are slots;
 * use [GarageDialogButton] for the actions.
 */
@Composable
fun GarageDialog(
    onDismissRequest: () -> Unit,
    title: @Composable () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    text: (@Composable () -> Unit)? = null,
    dismissButton: (@Composable () -> Unit)? = null,
    tone: GarageTone = GarageTone.DANGER,
) {
    val windowWidth = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() }

    BackUntilWindowHasFocus(onDismissRequest)
    // The platform's own width is too narrow for two buttons side by side on most phones.
    Dialog(onDismissRequest = onDismissRequest, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        OwnWindowBack {
            GarageDialogContent(title, confirmButton, modifier.width(min(windowWidth - DIALOG_MARGIN * 2, DIALOG_MAX_WIDTH)), icon, text, dismissButton, tone)
        }
    }
}

@Composable
private fun GarageDialogContent(
    title: @Composable () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier,
    icon: ImageVector?,
    text: (@Composable () -> Unit)?,
    dismissButton: (@Composable () -> Unit)?,
    tone: GarageTone,
) {
    val colors = GarageDesignTheme.colors
    val typography = GarageDesignTheme.typography
    val shape = RoundedCornerShape(GarageDesignTheme.radius.xl)

    OnSurface {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .clip(shape)
                .background(colors.surface)
                .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // The text scrolls so the buttons stay on screen at large font sizes.
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (icon != null) {
                    val danger = tone == GarageTone.DANGER
                    Box(
                        Modifier
                            .padding(bottom = GarageDesignTheme.spacing.nr)
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(if (danger) colors.dangerMuted else colors.primaryMuted),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(icon, contentDescription = null, tint = if (danger) colors.danger else colors.primary, modifier = Modifier.size(24.dp))
                    }
                }
                CompositionLocalProvider(LocalTextStyle provides typography.h2.copy(textAlign = TextAlign.Center), content = title)
                if (text != null) {
                    Box(Modifier.padding(top = GarageDesignTheme.spacing.xs)) {
                        CompositionLocalProvider(
                            LocalTextStyle provides typography.body.copy(color = colors.dim, textAlign = TextAlign.Center),
                            content = text,
                        )
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(top = GarageDesignTheme.spacing.md).height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (dismissButton != null) {
                    Box(Modifier.weight(1f).fillMaxHeight(), propagateMinConstraints = true) { dismissButton() }
                }
                Box(Modifier.weight(1f).fillMaxHeight(), propagateMinConstraints = true) { confirmButton() }
            }
        }
    }
}

/**
 * An action of a [GarageDialog]. The [emphasized] one is filled, in the danger colour for a
 * [GarageTone.DANGER] action. While [loading] it shows a spinner and ignores taps.
 */
@Composable
fun GarageDialogButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tone: GarageTone = GarageTone.DEFAULT,
    emphasized: Boolean = false,
    loading: Boolean = false,
) {
    GarageButton(
        text = text,
        onClick = onClick,
        modifier = modifier,
        style = when {
            !emphasized -> GarageButtonStyle.SECONDARY
            tone == GarageTone.DANGER -> GarageButtonStyle.DANGER
            else -> GarageButtonStyle.PRIMARY
        },
        size = GarageButtonSize.MEDIUM,
        loading = loading,
    )
}

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun GarageDialogPreview() {
    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        listOf(false, true).forEach { deleting ->
            GarageDialogContent(
                title = { Text("Delete this upgrade?") },
                text = { Text("This removes the upgrade and its 9 items (1,115 JOD). This can't be undone.") },
                confirmButton = { GarageDialogButton("Delete upgrade", {}, tone = GarageTone.DANGER, emphasized = true, loading = deleting) },
                dismissButton = { GarageDialogButton("Cancel", {}) },
                modifier = Modifier,
                icon = GarageIcons.Delete,
                tone = GarageTone.DANGER,
            )
        }
    }
}
