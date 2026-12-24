package com.almudier.mygarage.garage.presentation.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.almudier.mygarage.core.domain.maintenance.DEFAULT_SERVICE_INTERVALS
import com.almudier.mygarage.core.domain.maintenance.ReminderState
import com.almudier.mygarage.core.domain.maintenance.ReminderStatus
import com.almudier.mygarage.core.domain.maintenance.ServiceInterval
import com.almudier.mygarage.core.domain.maintenance.cost
import com.almudier.mygarage.core.domain.maintenance.reminderStatuses
import com.almudier.mygarage.core.domain.vehicle.MaintenanceItem
import com.almudier.mygarage.core.domain.vehicle.MaintenanceRecord
import com.almudier.mygarage.core.domain.vehicle.RecordType
import com.almudier.mygarage.core.domain.vehicle.Vehicle
import com.almudier.mygarage.core.presentation.R as CoreR
import com.almudier.mygarage.core.presentation.components.buttons.GarageIconButton
import com.almudier.mygarage.core.presentation.components.display.GarageBadge
import com.almudier.mygarage.core.presentation.components.display.LateSpinner
import com.almudier.mygarage.core.presentation.components.icons.GarageIcons
import com.almudier.mygarage.core.presentation.components.layout.GarageCard
import com.almudier.mygarage.core.presentation.components.layout.GarageChevron
import com.almudier.mygarage.core.presentation.components.layout.GarageScaffold
import com.almudier.mygarage.core.presentation.components.navigation.GarageTabTitle
import com.almudier.mygarage.core.presentation.motion.enterStagger
import com.almudier.mygarage.core.presentation.motion.garageSharedElement
import com.almudier.mygarage.core.presentation.motion.rememberPlayOnce
import com.almudier.mygarage.core.presentation.preview.GarageThemeWrapper
import com.almudier.mygarage.core.presentation.preview.ThemePreviews
import com.almudier.mygarage.core.presentation.shared.AddCarBar
import com.almudier.mygarage.core.presentation.shared.CarVisual
import com.almudier.mygarage.core.presentation.shared.FirstCarIntro
import com.almudier.mygarage.core.presentation.shared.LoadFailed
import com.almudier.mygarage.core.presentation.shared.LocalCurrency
import com.almudier.mygarage.core.presentation.shared.carPhotoKey
import com.almudier.mygarage.core.presentation.shared.displayName
import com.almudier.mygarage.core.presentation.shared.formatMoney
import com.almudier.mygarage.core.presentation.shared.makeAndYear
import com.almudier.mygarage.core.presentation.shared.reminderColor
import com.almudier.mygarage.core.presentation.shared.reminderDueText
import com.almudier.mygarage.core.presentation.theme.GarageDesignTheme
import com.almudier.mygarage.garage.R
import java.time.LocalDate

@Composable
fun GarageScreen(viewModel: GarageViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    GarageScreenContent(
        vehicles = state.vehicles,
        records = state.records,
        intervals = state.intervals,
        isLoading = state.isLoading,
        loadFailed = state.loadFailed,
        onEvent = viewModel::onEvent,
    )
}

@Composable
fun GarageScreenContent(
    vehicles: List<Vehicle>,
    records: Map<String, List<MaintenanceRecord>>,
    intervals: List<ServiceInterval>,
    isLoading: Boolean,
    loadFailed: Boolean,
    onEvent: (GarageContract.Intent) -> Unit,
    today: LocalDate = remember { LocalDate.now() },
) {
    val spacing = GarageDesignTheme.spacing

    if (vehicles.isEmpty()) {
        when {
            isLoading -> LateSpinner()
            loadFailed -> CarsLoadFailed(onEvent)
            else -> FirstCarIntro(onAddCar = { onEvent(GarageContract.Intent.AddVehicle) }) { SettingsButton(onEvent) }
        }
        return
    }

    val play = rememberPlayOnce()

    GarageScaffold(
        bottomBar = { AddCarBar(stringResource(R.string.garage_add_button), onClick = { onEvent(GarageContract.Intent.AddVehicle) }) },
    ) { barPadding ->
        LazyColumn(
            Modifier.fillMaxSize().statusBarsPadding(),
            contentPadding = PaddingValues(start = spacing.nr, end = spacing.nr, bottom = barPadding.calculateBottomPadding() + spacing.xs),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            item(key = "title") {
                Column {
                    GarageTabTitle(stringResource(CoreR.string.garage_title)) { SettingsButton(onEvent) }
                    Text(
                        stringResource(R.string.garage_subtitle),
                        style = GarageDesignTheme.typography.body.copy(color = GarageDesignTheme.colors.dim),
                    )
                }
            }
            itemsIndexed(vehicles, key = { _, vehicle -> vehicle.id }) { index, vehicle ->
                val vehicleRecords = records[vehicle.id]
                val due = remember(vehicleRecords, intervals, today) {
                    reminderStatuses(intervals, vehicleRecords.orEmpty(), today)
                        .firstOrNull { it.state == ReminderState.DUE_SOON || it.state == ReminderState.OVERDUE }
                }
                VehicleCard(
                    vehicle = vehicle,
                    records = vehicleRecords,
                    dueService = due,
                    onClick = { onEvent(GarageContract.Intent.OpenVehicle(vehicle.id)) },
                    modifier = Modifier.enterStagger(index, play),
                )
            }
        }
    }
}

/** The garage when its cars couldn't be loaded. It offers no new car, because there may be cars already. */
@Composable
private fun CarsLoadFailed(onEvent: (GarageContract.Intent) -> Unit) {
    val spacing = GarageDesignTheme.spacing

    GarageScaffold {
        Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = spacing.nr)) {
            GarageTabTitle(stringResource(CoreR.string.garage_title)) { SettingsButton(onEvent) }
            LoadFailed(
                stringResource(R.string.garage_load_failed_title),
                stringResource(R.string.garage_load_failed_text),
                onRetry = { onEvent(GarageContract.Intent.Retry) },
                modifier = Modifier.padding(top = spacing.xl),
            )
        }
    }
}

@Composable
private fun SettingsButton(onEvent: (GarageContract.Intent) -> Unit) {
    GarageIconButton(GarageIcons.Settings, stringResource(CoreR.string.common_settings), onClick = { onEvent(GarageContract.Intent.OpenSettings) })
}

/**
 * A car on the Garage screen: its picture, name, all-time spend and the service that is due.
 *
 * @param records null while they load or when they couldn't be loaded: the total is left out instead of starting at zero.
 */
@Composable
private fun VehicleCard(
    vehicle: Vehicle,
    records: List<MaintenanceRecord>?,
    dueService: ReminderStatus?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val typography = GarageDesignTheme.typography
    val radius = GarageDesignTheme.radius.lg
    val secondary = typography.body.copy(color = GarageDesignTheme.colors.dim)

    GarageCard(modifier.fillMaxWidth(), onClick = onClick, contentPadding = PaddingValues(), radius = radius) {
        CarVisual(
            vehicle,
            Modifier.garageSharedElement(carPhotoKey(vehicle.id)).fillMaxWidth().height(200.dp),
            shape = RoundedCornerShape(topStart = radius, topEnd = radius),
        )
        Column(Modifier.padding(start = 16.dp, end = 12.dp, top = 14.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(vehicle.displayName, style = typography.number)
                    Text(vehicle.makeAndYear, style = secondary)
                }
                if (records != null) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            formatMoney(records.sumOf { it.cost }, LocalCurrency.current),
                            style = typography.label.copy(fontWeight = FontWeight.SemiBold),
                        )
                        Text(pluralStringResource(CoreR.plurals.records_count, records.size, records.size), style = secondary)
                    }
                }
                GarageChevron()
            }
            if (dueService != null) {
                GarageBadge(
                    text = "${dueService.interval.name} ${reminderDueText(dueService)}",
                    color = reminderColor(dueService.state),
                    icon = GarageIcons.Clock,
                )
            }
        }
    }
}

private val PREVIEW_CARS = listOf(
    Vehicle("bmw", "BMW", "330e", 2020, "M Sport", 48600, "21-88330", color = "White"),
    Vehicle("ford", "Ford", "Fusion", 2017, "Titanium", 142350, "", color = "Blue"),
)

private val PREVIEW_RECORDS = mapOf(
    "bmw" to listOf(
        MaintenanceRecord("1", "bmw", "2026-05-06", 48000, "Bavaria Motors", 35.0, items = listOf(MaintenanceItem("Oil change"))),
        MaintenanceRecord("2", "bmw", "2026-09-22", 0, "Tune Lab", 2152.0, items = listOf(MaintenanceItem("Tune")), type = RecordType.UPGRADE),
    ),
    "ford" to emptyList(),
)

@Composable
private fun GaragePreviewContent(
    vehicles: List<Vehicle> = PREVIEW_CARS,
    records: Map<String, List<MaintenanceRecord>> = PREVIEW_RECORDS,
    isLoading: Boolean = false,
    loadFailed: Boolean = false,
) {
    GarageScreenContent(vehicles, records, DEFAULT_SERVICE_INTERVALS, isLoading, loadFailed, onEvent = {}, today = LocalDate.of(2026, 10, 16))
}

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun GarageScreenPreview() = GaragePreviewContent()

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun GarageScreenEmptyPreview() = GaragePreviewContent(vehicles = emptyList())

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun GarageScreenLoadingPreview() = GaragePreviewContent(vehicles = emptyList(), isLoading = true)

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun GarageScreenLoadFailedPreview() = GaragePreviewContent(vehicles = emptyList(), loadFailed = true)

@Preview
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun GarageScreenRecordsLoadingPreview() = GaragePreviewContent(records = emptyMap())

@Preview(fontScale = 1.3f)
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun GarageScreenLongTextPreview() = GaragePreviewContent(
    vehicles = listOf(Vehicle("bmw", "Mercedes-Benz", "E 300 de Estate", 2023, "AMG Line Premium Plus", 48600, "", color = "")),
    records = PREVIEW_RECORDS.mapValues { (_, list) -> list.map { it.copy(totalCost = 123456.75) } },
)
