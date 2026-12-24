package com.almudier.mygarage.core.presentation.components.input

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import com.almudier.mygarage.core.presentation.R
import com.almudier.mygarage.core.presentation.components.buttons.GarageIconButton
import com.almudier.mygarage.core.presentation.components.buttons.GarageIconButtonStyle
import com.almudier.mygarage.core.presentation.components.display.GarageEmptyState
import com.almudier.mygarage.core.presentation.components.icons.GarageIcons
import com.almudier.mygarage.core.presentation.components.overlay.GarageBottomSheet
import com.almudier.mygarage.core.presentation.preview.GarageThemeWrapper
import com.almudier.mygarage.core.presentation.preview.ThemePreviews
import com.almudier.mygarage.core.presentation.theme.GarageDesignTheme

/** Can't clash with an option: options are never blank. */
private const val NONE_KEY = ""

/**
 * A read-only field that opens a searchable sheet of [options]. Matches are highlighted, the
 * current value is checked, and typing something new offers "Add …" as the first row.
 *
 * @param allowCustom false when only [options] make sense, for example in a filter.
 * @param noneLabel when set, a first row with this text clears the value.
 * @param searchOnOpen opens the keyboard with the sheet. Pass false when picking from the list is more common than typing.
 */
@Composable
fun GarageSearchPickerField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    options: List<String>,
    modifier: Modifier = Modifier,
    allowCustom: Boolean = true,
    searchHint: String = stringResource(if (allowCustom) R.string.picker_search_hint else R.string.picker_search_only_hint),
    placeholder: String? = null,
    noneLabel: String? = null,
    sheetTitle: String = label,
    searchOnOpen: Boolean = allowCustom,
    isError: Boolean = false,
    supportingText: String? = null,
) {
    var showSheet by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    GarageTextField(
        value = value,
        onValueChange = {},
        label = label,
        placeholder = placeholder ?: stringResource(R.string.picker_choose),
        readOnly = true,
        singleLine = false,
        onClick = {
            focusManager.clearFocus()
            showSheet = true
        },
        trailing = { Icon(GarageIcons.ChevronDown, contentDescription = null, Modifier.size(22.dp)) },
        isError = isError,
        supportingText = supportingText,
        modifier = modifier,
    )

    if (showSheet) {
        PickerSheet(
            title = sheetTitle.trimEnd('*', ' '),
            value = value,
            options = options,
            searchHint = searchHint,
            allowCustom = allowCustom,
            noneLabel = noneLabel,
            searchOnOpen = searchOnOpen,
            onPick = {
                onValueChange(it)
                showSheet = false
            },
            onDismiss = { showSheet = false },
        )
    }
}

@Composable
private fun PickerSheet(
    title: String,
    value: String,
    options: List<String>,
    searchHint: String,
    allowCustom: Boolean,
    noneLabel: String?,
    searchOnOpen: Boolean,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = GarageDesignTheme.colors
    var query by remember { mutableStateOf("") }
    val trimmed = query.trim()
    val filtered = remember(trimmed, options) {
        if (trimmed.isEmpty()) options
        else options.filter { it.contains(trimmed, ignoreCase = true) }
            .sortedBy { if (it.startsWith(trimmed, ignoreCase = true)) 0 else 1 }
    }
    val canAddCustom = allowCustom && trimmed.isNotEmpty() && options.none { it.equals(trimmed, ignoreCase = true) }
    val focus = remember { FocusRequester() }

    LaunchedEffect(Unit) { if (searchOnOpen) runCatching { focus.requestFocus() } }

    GarageBottomSheet(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        titleAction = { GarageIconButton(GarageIcons.Close, stringResource(R.string.common_close), onClick = onDismiss) },
    ) {
        GarageTextField(
            value = query,
            onValueChange = { query = it },
            style = GarageTextFieldStyle.SEARCH,
            placeholder = searchHint,
            leading = { Icon(GarageIcons.Search, contentDescription = null, Modifier.size(22.dp)) },
            trailing = if (query.isNotEmpty()) {
                {
                    GarageIconButton(
                        GarageIcons.Close, stringResource(R.string.picker_clear_search),
                        onClick = { query = "" }, style = GarageIconButtonStyle.GHOST,
                    )
                }
            } else null,
            modifier = Modifier.focusRequester(focus),
        )
        if (canAddCustom) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = GarageDesignTheme.spacing.sm)
                    .heightIn(min = 60.dp)
                    .clip(RoundedCornerShape(GarageDesignTheme.radius.sm))
                    .background(colors.primaryMuted)
                    .clickable(role = Role.Button) { onPick(trimmed) }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(GarageDesignTheme.spacing.sm),
            ) {
                Icon(GarageIcons.Add, contentDescription = null, tint = colors.primary, modifier = Modifier.size(22.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.common_add_custom, trimmed), style = GarageDesignTheme.typography.label.copy(color = colors.primary, fontWeight = FontWeight.SemiBold))
                    Text(stringResource(R.string.picker_add_hint), style = GarageDesignTheme.typography.caption)
                }
            }
        }

        if (filtered.isEmpty() && !canAddCustom) {
            GarageEmptyState(GarageIcons.Search, stringResource(R.string.picker_empty))
        } else if (filtered.isNotEmpty()) {
            LazyColumn(Modifier.fillMaxWidth().padding(top = GarageDesignTheme.spacing.xs).weight(1f, fill = false)) {
                if (noneLabel != null && trimmed.isEmpty()) {
                    item(key = NONE_KEY) {
                        PickerRow(AnnotatedString(noneLabel), selected = value.isEmpty(), onClick = { onPick("") })
                        Box(Modifier.fillMaxWidth().height(GarageDesignTheme.stroke.thin).background(colors.line))
                    }
                }
                itemsIndexed(filtered, key = { _, option -> option }) { index, option ->
                    if (index > 0) Box(Modifier.fillMaxWidth().height(GarageDesignTheme.stroke.thin).background(colors.line))
                    PickerRow(
                        text = highlighted(option, trimmed),
                        selected = option.equals(value, ignoreCase = true),
                        onClick = { onPick(option) },
                    )
                }
            }
        }
    }
}

@Composable
private fun PickerRow(text: AnnotatedString, selected: Boolean, onClick: () -> Unit) {
    val colors = GarageDesignTheme.colors

    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(GarageDesignTheme.spacing.sm),
    ) {
        Text(
            text,
            style = GarageDesignTheme.typography.label.copy(
                color = if (selected) colors.primary else colors.text,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            modifier = Modifier.weight(1f),
        )
        if (selected) Icon(GarageIcons.Check, contentDescription = null, tint = colors.primary, modifier = Modifier.size(22.dp))
    }
}

/** Bolds and tints the part of [text] that matches [query]. */
@Composable
private fun highlighted(text: String, query: String): AnnotatedString {
    val start = if (query.isEmpty()) -1 else text.indexOf(query, ignoreCase = true)
    if (start < 0) return AnnotatedString(text)
    val primary = GarageDesignTheme.colors.primary

    return buildAnnotatedString {
        append(text.substring(0, start))
        withStyle(SpanStyle(color = primary, fontWeight = FontWeight.SemiBold)) { append(text.substring(start, start + query.length)) }
        append(text.substring(start + query.length))
    }
}

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun GarageSearchPickerFieldPreview() {
    Column(Modifier.padding(16.dp)) {
        GarageSearchPickerField("", onValueChange = {}, label = "Service", options = emptyList())
        PickerRow(highlighted("Engine oil replacement", "oil"), selected = false, onClick = {})
        PickerRow(highlighted("Oil filter replacement", ""), selected = true, onClick = {})
    }
}
