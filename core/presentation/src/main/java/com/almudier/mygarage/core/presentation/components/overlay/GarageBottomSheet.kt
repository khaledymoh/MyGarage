package com.almudier.mygarage.core.presentation.components.overlay

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.almudier.mygarage.core.presentation.components.buttons.GarageTextButton
import com.almudier.mygarage.core.presentation.preview.GarageThemeWrapper
import com.almudier.mygarage.core.presentation.preview.ThemePreviews
import com.almudier.mygarage.core.presentation.theme.GarageDesignTheme
import com.almudier.mygarage.core.presentation.theme.OnSurface

private val PAGE_ABOVE_SHEET = 64.dp

/**
 * Bottom sheet for filters and short choices. Show it conditionally (`if (open) GarageBottomSheet(...)`).
 * [title] and [titleAction] (e.g. a "Reset" text action) sit on the header row. With
 * [dismissible] false it can't be swiped away, tapped outside or closed with back, and has no
 * drag handle: use it only for states the user must act on.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GarageBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    title: (@Composable () -> Unit)? = null,
    titleAction: (@Composable () -> Unit)? = null,
    dismissible: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = GarageDesignTheme.colors
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { dismissible || it != SheetValue.Hidden },
    )
    val dismiss = { if (dismissible) onDismissRequest() }

    BackUntilWindowHasFocus(dismiss)
    ModalBottomSheet(
        onDismissRequest = dismiss,
        sheetState = sheetState,
        sheetGesturesEnabled = dismissible,
        properties = ModalBottomSheetProperties(shouldDismissOnBackPress = dismissible),
        shape = RoundedCornerShape(topStart = GarageDesignTheme.radius.xl, topEnd = GarageDesignTheme.radius.xl),
        containerColor = colors.surface,
        contentColor = colors.text,
        scrimColor = colors.scrim,
        dragHandle = if (dismissible) {
            {
                Box(
                    Modifier
                        .padding(top = 10.dp, bottom = 6.dp)
                        .size(width = 36.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(colors.outline),
                )
            }
        } else {
            null
        },
    ) {
        OnSurface {
            Column(
                modifier
                    .leavePageVisible()
                    .fillMaxWidth()
                    // No drag handle on a non-dismissible sheet: give the content that space instead.
                    .padding(
                        start = GarageDesignTheme.spacing.nr,
                        end = GarageDesignTheme.spacing.nr,
                        top = if (dismissible) 0.dp else 20.dp,
                    )
                    .navigationBarsPadding()
                    .padding(bottom = GarageDesignTheme.spacing.md),
            ) {
                if (title != null || titleAction != null) SheetTitleRow(title, titleAction)
                OwnWindowBack { content() }
            }
        }
    }
}

/** Keeps a tall sheet from covering the whole screen, so it still reads as a sheet over the page. */
private fun Modifier.leavePageVisible() = layout { measurable, constraints ->
    val limited = if (constraints.hasBoundedHeight) {
        val maxHeight = (constraints.maxHeight - PAGE_ABOVE_SHEET.roundToPx()).coerceAtLeast(constraints.minHeight)
        constraints.copy(maxHeight = maxHeight)
    } else {
        constraints
    }
    val placeable = measurable.measure(limited)
    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
}

@Composable
private fun SheetTitleRow(title: (@Composable () -> Unit)?, action: (@Composable () -> Unit)?) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(bottom = GarageDesignTheme.spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(GarageDesignTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f).semantics { heading() }) {
            CompositionLocalProvider(LocalTextStyle provides GarageDesignTheme.typography.h2) { title?.invoke() }
        }
        action?.invoke()
    }
}

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun GarageBottomSheetTitlePreview() {
    OnSurface {
        Column(Modifier.background(GarageDesignTheme.colors.surface).padding(16.dp)) {
            SheetTitleRow(title = { Text("Filters") }, action = { GarageTextButton("Reset", onClick = {}) })
            SheetTitleRow(title = { Text("Appearance") }, action = null)
        }
    }
}
