package com.almudier.mygarage.settings.presentation.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Garage
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.almudier.mygarage.core.domain.maintenance.DefaultServiceIntervals
import com.almudier.mygarage.core.domain.maintenance.ServiceInterval
import com.almudier.mygarage.core.domain.settings.AppearanceMode
import com.almudier.mygarage.core.presentation.components.buttons.GarageIconButton
import com.almudier.mygarage.core.presentation.components.display.GarageSectionHeader
import com.almudier.mygarage.core.presentation.components.display.GarageSectionHeaderStyle
import com.almudier.mygarage.core.presentation.components.icons.GarageIcons
import com.almudier.mygarage.core.presentation.components.layout.GarageChevron
import com.almudier.mygarage.core.presentation.components.layout.GarageListGroup
import com.almudier.mygarage.core.presentation.components.layout.GarageListIcon
import com.almudier.mygarage.core.presentation.components.layout.GarageListItem
import com.almudier.mygarage.core.presentation.components.layout.GarageTone
import com.almudier.mygarage.core.presentation.components.navigation.LocalMainBottomBarInset
import com.almudier.mygarage.core.presentation.components.overlay.GarageBottomSheet
import com.almudier.mygarage.core.presentation.components.overlay.GarageDialog
import com.almudier.mygarage.core.presentation.components.overlay.GarageDialogButton
import com.almudier.mygarage.core.presentation.preview.GarageThemeWrapper
import com.almudier.mygarage.core.presentation.preview.ThemePreviews
import com.almudier.mygarage.core.presentation.theme.GarageDesignTheme
import com.almudier.mygarage.settings.R

private val Currencies = listOf("JOD", "SAR", "AED", "USD", "EUR", "GBP")

@Composable
fun SettingsScreen(viewModel: SettingsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SettingsScreenContent(
        dialog = state.dialog,
        sheet = state.sheet,
        currency = state.currency,
        appearance = state.appearance,
        intervals = state.intervals,
        signingOut = state.signingOut,
        onEvent = viewModel::onEvent,
    )
}

@Composable
fun SettingsScreenContent(
    dialog: SettingsContract.Dialog?,
    sheet: SettingsContract.Sheet?,
    currency: String,
    appearance: AppearanceMode?,
    intervals: List<ServiceInterval>,
    onEvent: (SettingsContract.Intent) -> Unit,
    signingOut: Boolean = false,
) {
    val colors = GarageDesignTheme.colors
    val spacing = GarageDesignTheme.spacing
    Column(
        Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.nr)
            .padding(bottom = LocalMainBottomBarInset.current + spacing.xl),
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        Text(stringResource(R.string.settings_title), style = GarageDesignTheme.typography.h1, modifier = Modifier.padding(top = spacing.sm, bottom = spacing.xs))

        Section(R.string.settings_reminders)
        GarageListGroup(Modifier.fillMaxWidth()) {
            GarageListItem(
                leading = { GarageListIcon(GarageIcons.Clock) },
                headline = { Text(stringResource(R.string.settings_intervals)) },
                supporting = { Text(stringResource(R.string.settings_intervals_hint)) },
                trailing = { Text(pluralStringResource(R.plurals.settings_intervals_count, intervals.size, intervals.size), Modifier.weight(1f, fill = false)); GarageChevron() },
                onClick = { onEvent(SettingsContract.Intent.OpenSheet(SettingsContract.Sheet.INTERVALS)) },
            )
        }

        Section(R.string.settings_units)
        GarageListGroup(Modifier.fillMaxWidth()) {
            GarageListItem(
                leading = { GarageListIcon(GarageIcons.Money) },
                headline = { Text(stringResource(R.string.settings_currency)) },
                trailing = { Text(currency, Modifier.weight(1f, fill = false)); GarageChevron() },
                onClick = { onEvent(SettingsContract.Intent.OpenSheet(SettingsContract.Sheet.CURRENCY)) },
            )
            GarageListItem(
                leading = { GarageListIcon(GarageIcons.Ruler) },
                headline = { Text(stringResource(R.string.settings_distance)) },
                trailing = { Text(stringResource(R.string.settings_km)) },
            )
            GarageListItem(
                leading = { GarageListIcon(GarageIcons.Calendar) },
                headline = { Text(stringResource(R.string.settings_date_format)) },
                trailing = { Text("12 Oct 2026") },
            )
            GarageListItem(
                leading = { GarageListIcon(GarageIcons.Moon) },
                headline = { Text(stringResource(R.string.settings_appearance)) },
                trailing = { Text(appearance?.let { stringResource(it.label) }.orEmpty(), Modifier.weight(1f, fill = false)); GarageChevron() },
                onClick = { onEvent(SettingsContract.Intent.OpenSheet(SettingsContract.Sheet.APPEARANCE)) },
            )
        }

        Section(R.string.settings_data)
        GarageListGroup(Modifier.fillMaxWidth()) {
            GarageListItem(
                leading = { GarageListIcon(GarageIcons.Download) },
                headline = { Text(stringResource(R.string.settings_export)) },
                supporting = { Text(stringResource(R.string.settings_coming_soon)) },
            )
            GarageListItem(
                leading = { GarageListIcon(GarageIcons.Upload) },
                headline = { Text(stringResource(R.string.settings_import)) },
                supporting = { Text(stringResource(R.string.settings_coming_soon)) },
            )
            GarageListItem(
                leading = { GarageListIcon(GarageIcons.Delete, background = colors.dangerMuted) },
                headline = { Text(stringResource(R.string.settings_clear)) },
                supporting = { Text(stringResource(R.string.settings_clear_hint)) },
                tone = GarageTone.Danger,
                onClick = { onEvent(SettingsContract.Intent.Show(SettingsContract.Dialog.CLEAR)) },
            )
        }

        Section(R.string.settings_account)
        GarageListGroup(Modifier.fillMaxWidth()) {
            GarageListItem(
                leading = { GarageListIcon(GarageIcons.SignOut, background = colors.dangerMuted) },
                headline = { Text(stringResource(R.string.settings_sign_out)) },
                tone = GarageTone.Danger,
                onClick = { onEvent(SettingsContract.Intent.Show(SettingsContract.Dialog.SIGN_OUT)) },
            )
        }

        Section(R.string.settings_about)
        GarageListGroup(Modifier.fillMaxWidth()) {
            GarageListItem(
                leading = { GarageListIcon(Icons.Rounded.Garage, tint = colors.primary) },
                headline = { Text(stringResource(R.string.settings_about_title)) },
                supporting = { Text(stringResource(R.string.settings_about_text)) },
            )
        }
    }

    when (sheet) {
        SettingsContract.Sheet.CURRENCY -> GarageBottomSheet(
            onDismissRequest = { onEvent(SettingsContract.Intent.OpenSheet(null)) },
            title = { Text(stringResource(R.string.settings_currency)) },
        ) {
            GarageListGroup(Modifier.fillMaxWidth(), contained = false) {
                Currencies.forEach { code ->
                    GarageListItem(
                        headline = { Text(code) },
                        trailing = { if (code == currency) Icon(GarageIcons.Check, contentDescription = null, tint = colors.primary) },
                        onClick = { onEvent(SettingsContract.Intent.SetCurrency(code)) },
                    )
                }
            }
        }
        SettingsContract.Sheet.INTERVALS -> GarageBottomSheet(
            onDismissRequest = { onEvent(SettingsContract.Intent.OpenSheet(null)) },
            title = { Text(stringResource(R.string.settings_intervals)) },
        ) {
            Text(stringResource(R.string.settings_intervals_sheet_hint), style = GarageDesignTheme.typography.body.copy(color = colors.dim), modifier = Modifier.padding(bottom = spacing.sm))
            GarageListGroup(Modifier.fillMaxWidth(), contained = false) {
                intervals.forEach { interval ->
                    GarageListItem(
                        headline = { Text(interval.name) },
                        trailing = {
                            GarageIconButton(GarageIcons.Remove, null, onClick = {
                                onEvent(SettingsContract.Intent.SetIntervalMonths(interval.id, interval.months - 1))
                            }, enabled = interval.months > 1)
                            Text(
                                pluralStringResource(R.plurals.settings_months, interval.months, interval.months),
                                color = colors.text,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.width(56.dp),
                            )
                            GarageIconButton(GarageIcons.Add, null, onClick = {
                                onEvent(SettingsContract.Intent.SetIntervalMonths(interval.id, interval.months + 1))
                            })
                        },
                    )
                }
            }
        }
        SettingsContract.Sheet.APPEARANCE -> GarageBottomSheet(
            onDismissRequest = { onEvent(SettingsContract.Intent.OpenSheet(null)) },
            title = { Text(stringResource(R.string.settings_appearance)) },
        ) {
            AppearanceOptions(appearance, onSelect = { onEvent(SettingsContract.Intent.SetAppearance(it)) })
        }
        null -> Unit
    }

    dialog?.let { current ->
        val signOut = current == SettingsContract.Dialog.SIGN_OUT
        GarageDialog(
            onDismissRequest = { onEvent(SettingsContract.Intent.Dismiss) },
            icon = if (signOut) GarageIcons.SignOut else GarageIcons.Delete,
            tone = if (signOut) GarageTone.Default else GarageTone.Danger,
            title = { Text(stringResource(if (signOut) R.string.settings_sign_out_title else R.string.settings_clear_title)) },
            text = { Text(stringResource(if (signOut) R.string.settings_sign_out_text else R.string.settings_clear_text)) },
            dismissButton = { GarageDialogButton(stringResource(com.almudier.mygarage.core.presentation.R.string.common_cancel), onClick = { onEvent(SettingsContract.Intent.Dismiss) }) },
            confirmButton = {
                GarageDialogButton(
                    stringResource(if (signOut) R.string.settings_sign_out else R.string.settings_clear_confirm),
                    onClick = { onEvent(SettingsContract.Intent.Confirm) },
                    tone = if (signOut) GarageTone.Default else GarageTone.Danger,
                    emphasized = true,
                    loading = signOut && signingOut,
                )
            },
        )
    }
}

@Composable
private fun Section(title: Int) {
    GarageSectionHeader(
        stringResource(title),
        Modifier.padding(top = GarageDesignTheme.spacing.xs),
        style = GarageSectionHeaderStyle.Label,
    )
}

@get:StringRes
private val AppearanceMode.label: Int
    get() = when (this) {
        AppearanceMode.System -> R.string.settings_same_as_phone
        AppearanceMode.Light -> R.string.settings_light
        AppearanceMode.Dark -> R.string.settings_dark
    }

@Composable
private fun AppearanceOptions(selected: AppearanceMode?, onSelect: (AppearanceMode) -> Unit) {
    GarageListGroup(Modifier.fillMaxWidth().selectableGroup(), contained = false) {
        listOf(AppearanceMode.Light, AppearanceMode.Dark, AppearanceMode.System).forEach { mode ->
            val isSelected = mode == selected
            GarageListItem(
                headline = { Text(stringResource(mode.label)) },
                supporting = if (mode == AppearanceMode.System) {
                    { Text(stringResource(R.string.settings_same_as_phone_hint)) }
                } else {
                    null
                },
                trailing = {
                    if (isSelected) Icon(GarageIcons.Check, contentDescription = null, tint = GarageDesignTheme.colors.primary)
                },
                modifier = Modifier.selectable(isSelected, role = Role.RadioButton, onClick = { onSelect(mode) }),
            )
        }
    }
}

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun SettingsScreenPreview() {
    SettingsScreenContent(dialog = null, sheet = null, currency = "JOD", appearance = AppearanceMode.System, intervals = DefaultServiceIntervals, onEvent = {})
}

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun AppearanceOptionsPreview() {
    Column(Modifier.background(GarageDesignTheme.colors.surface).padding(GarageDesignTheme.spacing.nr)) {
        AppearanceOptions(AppearanceMode.Light, onSelect = {})
    }
}
