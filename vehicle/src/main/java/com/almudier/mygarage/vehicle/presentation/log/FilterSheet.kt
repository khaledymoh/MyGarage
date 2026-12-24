package com.almudier.mygarage.vehicle.presentation.log

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.almudier.mygarage.core.domain.vehicle.MaintenanceItem
import com.almudier.mygarage.core.domain.vehicle.MaintenanceRecord
import com.almudier.mygarage.core.domain.vehicle.RecordType
import com.almudier.mygarage.core.presentation.components.buttons.GarageButton
import com.almudier.mygarage.core.presentation.components.buttons.GarageChip
import com.almudier.mygarage.core.presentation.components.buttons.GarageChipSize
import com.almudier.mygarage.core.presentation.components.buttons.GarageChipStyle
import com.almudier.mygarage.core.presentation.components.buttons.GarageTextButton
import com.almudier.mygarage.core.presentation.components.display.GarageSectionHeader
import com.almudier.mygarage.core.presentation.components.input.GarageFieldPair
import com.almudier.mygarage.core.presentation.components.input.GarageSearchPickerField
import com.almudier.mygarage.core.presentation.components.input.GarageTextField
import com.almudier.mygarage.core.presentation.components.layout.GarageCard
import com.almudier.mygarage.core.presentation.components.overlay.GarageBottomSheet
import com.almudier.mygarage.core.presentation.motion.GarageMotion
import com.almudier.mygarage.core.presentation.preview.GarageThemeWrapper
import com.almudier.mygarage.core.presentation.preview.ThemePreviews
import com.almudier.mygarage.core.presentation.shared.accent
import com.almudier.mygarage.core.presentation.shared.icon
import com.almudier.mygarage.core.presentation.shared.label
import com.almudier.mygarage.core.presentation.theme.GarageDesignTheme
import com.almudier.mygarage.vehicle.R
import java.time.LocalDate

/** Every way to narrow the Log: type, service, dates and mileage. Changes stay in [draft] until "Show results". */
@Composable
fun FilterSheet(
    records: List<MaintenanceRecord>,
    draft: LogFilters,
    today: LocalDate,
    onEvent: (LogContract.Intent) -> Unit,
) {
    GarageBottomSheet(
        onDismissRequest = { onEvent(LogContract.Intent.CloseFilters) },
        modifier = Modifier.verticalScroll(rememberScrollState()),
        title = { Text(stringResource(R.string.log_filters)) },
        titleAction = {
            GarageTextButton(stringResource(R.string.log_reset), onClick = { onEvent(LogContract.Intent.EditDraft(LogFilters(query = draft.query))) })
        },
    ) {
        FilterFields(records, draft, today, onEvent)
    }
}

@Composable
private fun FilterFields(
    records: List<MaintenanceRecord>,
    draft: LogFilters,
    today: LocalDate,
    onEvent: (LogContract.Intent) -> Unit,
) {
    val spacing = GarageDesignTheme.spacing
    val services = remember(records) { serviceNames(records) }
    val count = remember(records, draft, today) { draft.apply(records, today).size }
    fun edit(change: LogFilters.() -> LogFilters) = onEvent(LogContract.Intent.EditDraft(draft.change()))

    FilterTitle(R.string.log_type)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(spacing.xs)) {
        RecordType.entries.forEach { type ->
            GarageChip(
                text = stringResource(type.label),
                selected = type in draft.types,
                onClick = { edit { copy(types = if (type in types) types - type else types + type) } },
                style = GarageChipStyle.Tinted(type.accent),
                size = GarageChipSize.LARGE,
                icon = type.icon,
            )
        }
    }
    GarageSearchPickerField(
        value = draft.service,
        onValueChange = { edit { copy(service = it) } },
        label = stringResource(R.string.log_service),
        options = services,
        placeholder = stringResource(R.string.log_service_hint),
        allowCustom = false,
        noneLabel = stringResource(R.string.log_service_hint),
        modifier = Modifier.padding(top = spacing.sm),
    )
    FilterTitle(R.string.log_when, Modifier.padding(top = 10.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(
            DateRange.ANY to R.string.log_when_any,
            DateRange.LAST_30_DAYS to R.string.log_when_30,
            DateRange.LAST_3_MONTHS to R.string.log_when_90,
            DateRange.THIS_YEAR to R.string.log_when_year,
        ).forEach { (range, label) ->
            GarageChip(
                stringResource(label),
                selected = draft.dateRange == range,
                onClick = { edit { copy(dateRange = range) } },
                size = GarageChipSize.LARGE,
            )
        }
    }
    FilterTitle(R.string.log_mileage, Modifier.padding(top = 6.dp))
    GarageFieldPair(
        first = {
            MileageField(R.string.log_min, R.string.log_min_hint, draft.minKm, onChange = { edit { copy(minKm = it) } })
        },
        second = {
            MileageField(R.string.log_max, R.string.log_max_hint, draft.maxKm, onChange = { edit { copy(maxKm = it) } })
        },
        modifier = Modifier.padding(top = spacing.xxs),
    )
    GarageButton(onClick = { onEvent(LogContract.Intent.ApplyDraft) }, modifier = Modifier.fillMaxWidth().padding(top = 18.dp)) {
        AnimatedContent(
            count,
            transitionSpec = { fadeIn(GarageMotion.standard()) togetherWith fadeOut(GarageMotion.quick()) },
            label = "resultCount",
        ) { shown -> Text(pluralStringResource(R.plurals.log_show_results, shown, shown)) }
    }
}

@Composable
private fun FilterTitle(title: Int, modifier: Modifier = Modifier) {
    GarageSectionHeader(stringResource(title), modifier.padding(vertical = GarageDesignTheme.spacing.xxs), inset = false)
}

@Composable
private fun MileageField(label: Int, placeholder: Int, value: String, onChange: (String) -> Unit) {
    GarageTextField(
        value = value,
        onValueChange = { onChange(it.filter(Char::isDigit)) },
        label = stringResource(label),
        placeholder = stringResource(placeholder),
        trailing = { Text(stringResource(R.string.log_km)) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
    )
}

/** Names of the services in [records], each once however it was capitalised, in alphabetical order. */
private fun serviceNames(records: List<MaintenanceRecord>): List<String> =
    records.asSequence().flatMap { it.items }.map { it.service.trim() }.filter { it.isNotEmpty() }
        .distinctBy { it.lowercase() }.sortedBy { it.lowercase() }.toList()

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun FilterFieldsPreview() {
    val records = listOf(MaintenanceRecord("1", "v", "2026-10-15", 0, "", 50.0, items = listOf(MaintenanceItem("Brake oil"))))
    val today = LocalDate.of(2026, 10, 16)

    Column(Modifier.padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        GarageCard { FilterFields(records, LogFilters(), today, onEvent = {}) }
        GarageCard {
            FilterFields(
                records,
                LogFilters(types = setOf(RecordType.UPGRADE), service = "Brake oil", dateRange = DateRange.THIS_YEAR, minKm = "40000", maxKm = "120000"),
                today,
                onEvent = {},
            )
        }
    }
}
