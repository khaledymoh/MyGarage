package com.almudier.mygarage.vehicle.presentation.profile

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.almudier.mygarage.core.domain.maintenance.cost
import com.almudier.mygarage.core.domain.maintenance.totalsByType
import com.almudier.mygarage.core.domain.settings.AppSettingsRepository
import com.almudier.mygarage.core.domain.vehicle.EMPTY_VEHICLE
import com.almudier.mygarage.core.domain.vehicle.MaintenanceItem
import com.almudier.mygarage.core.domain.vehicle.MaintenanceRecord
import com.almudier.mygarage.core.domain.vehicle.RecordType
import com.almudier.mygarage.core.domain.vehicle.Vehicle
import com.almudier.mygarage.core.domain.vehicle.VehicleRepository
import com.almudier.mygarage.core.presentation.R as CoreR
import com.almudier.mygarage.core.presentation.components.buttons.GarageIconButton
import com.almudier.mygarage.core.presentation.components.buttons.GarageIconButtonStyle
import com.almudier.mygarage.core.presentation.components.display.GarageSectionHeader
import com.almudier.mygarage.core.presentation.components.display.LateSpinner
import com.almudier.mygarage.core.presentation.components.icons.GarageIcons
import com.almudier.mygarage.core.presentation.components.layout.GarageCard
import com.almudier.mygarage.core.presentation.components.layout.GarageListGroup
import com.almudier.mygarage.core.presentation.components.layout.GarageListItem
import com.almudier.mygarage.core.presentation.components.layout.GarageScaffold
import com.almudier.mygarage.core.presentation.components.layout.GarageTone
import com.almudier.mygarage.core.presentation.components.navigation.GarageTopBar
import com.almudier.mygarage.core.presentation.components.navigation.GarageTopBarTitle
import com.almudier.mygarage.core.presentation.components.overlay.GarageDialog
import com.almudier.mygarage.core.presentation.components.overlay.GarageDialogButton
import com.almudier.mygarage.core.presentation.components.snackbar.SnackbarManager
import com.almudier.mygarage.core.presentation.motion.enterStagger
import com.almudier.mygarage.core.presentation.motion.garageSharedElement
import com.almudier.mygarage.core.presentation.motion.rememberPlayOnce
import com.almudier.mygarage.core.presentation.mvi.BaseMviViewModel
import com.almudier.mygarage.core.presentation.mvi.UiEffect
import com.almudier.mygarage.core.presentation.mvi.UiIntent
import com.almudier.mygarage.core.presentation.mvi.UiState
import com.almudier.mygarage.core.presentation.navigation.Navigator
import com.almudier.mygarage.core.presentation.preview.GarageThemeWrapper
import com.almudier.mygarage.core.presentation.preview.ThemePreviews
import com.almudier.mygarage.core.presentation.shared.Amount
import com.almudier.mygarage.core.presentation.shared.CarVisual
import com.almudier.mygarage.core.presentation.shared.LocalCurrency
import com.almudier.mygarage.core.presentation.shared.RecordTypeIcon
import com.almudier.mygarage.core.presentation.shared.carPhotoKey
import com.almudier.mygarage.core.presentation.shared.displayName
import com.almudier.mygarage.core.presentation.shared.formatMoney
import com.almudier.mygarage.core.presentation.shared.pluralLabel
import com.almudier.mygarage.core.presentation.text.formatNumber
import com.almudier.mygarage.core.presentation.text.toErrorMessageRes
import com.almudier.mygarage.core.presentation.theme.GarageDesignTheme
import com.almudier.mygarage.garage.api.GarageRoute
import com.almudier.mygarage.vehicle.R
import com.almudier.mygarage.vehicle.api.VehicleFormRoute
import com.almudier.mygarage.vehicle.api.VehicleProfileRoute
import com.almudier.mygarage.vehicle.presentation.common.CarRecordsLoader
import com.almudier.mygarage.vehicle.presentation.components.RecordsLoadFailed
import com.almudier.mygarage.vehicle.presentation.profile.VehicleProfileContract.Intent
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

object VehicleProfileContract {
    data class State(
        /** While [isLoading] this is the car as last seen, or empty. */
        val vehicle: Vehicle = EMPTY_VEHICLE,
        val records: List<MaintenanceRecord> = emptyList(),
        val isLoading: Boolean = true,
        /** Loading ended without any records to show. */
        val loadFailed: Boolean = false,
        val showDelete: Boolean = false,
        val isDeleting: Boolean = false,
    ) : UiState

    sealed interface Intent : UiIntent {
        data class Load(val vehicleId: String) : Intent
        data object Retry : Intent
        data object Back : Intent
        data object Edit : Intent
        data object AskDelete : Intent
        data object CancelDelete : Intent
        data object ConfirmDelete : Intent
    }

    sealed interface Effect : UiEffect
}

@HiltViewModel
class VehicleProfileViewModel @Inject constructor(
    private val navigator: Navigator,
    private val loader: CarRecordsLoader,
    private val vehicleRepository: VehicleRepository,
    private val appSettings: AppSettingsRepository,
    private val snackbarManager: SnackbarManager,
) : BaseMviViewModel<Intent, VehicleProfileContract.State, VehicleProfileContract.Effect>(VehicleProfileContract.State()) {
    private var vehicleId: String? = null
    private var loadJob: Job? = null

    override fun onEvent(intent: Intent) {
        when (intent) {
            is Intent.Load -> load(intent.vehicleId)
            Intent.Retry -> retry()
            Intent.Back -> navigator.back(from = VehicleProfileRoute::class)
            Intent.Edit -> vehicleId?.let { navigator.navigate(VehicleFormRoute(it)) }
            Intent.AskDelete -> setState { copy(showDelete = !isLoading && !loadFailed) }
            Intent.CancelDelete -> setState { copy(showDelete = false) }
            Intent.ConfirmDelete -> delete()
        }
    }

    private fun load(id: String) {
        if (vehicleId == id) return
        vehicleId = id
        loader.knownCar(id)?.let { car -> setState { copy(vehicle = car) } }
        follow(id)
    }

    private fun retry() {
        val id = vehicleId ?: return
        setState { copy(isLoading = true, loadFailed = false) }
        follow(id)
    }

    private fun follow(id: String) {
        loadJob?.cancel()
        loadJob = loader.observe(id)
            .onEach { data ->
                if (data == null) {
                    viewModelScope.launch { loader.onCarMissing() }
                    return@onEach
                }
                setState { copy(vehicle = data.vehicle, records = data.records, isLoading = false) }
            }
            .catch {
                setState { copy(vehicle = if (isLoading) loader.knownCar(id) ?: vehicle else vehicle, isLoading = false, loadFailed = isLoading) }
                snackbarManager.showError(it.toErrorMessageRes())
            }
            .launchIn(viewModelScope)
    }

    private fun delete() {
        val id = vehicleId ?: return
        if (uiState.value.isDeleting) return
        setState { copy(showDelete = false, isDeleting = true) }
        viewModelScope.launch {
            loadJob?.cancel()
            vehicleRepository.deleteVehicle(id)
                .onSuccess {
                    appSettings.selectVehicle(null)
                    navigator.replaceAll(GarageRoute)
                }
                .onFailure {
                    setState { copy(isDeleting = false) }
                    snackbarManager.showError(it.toErrorMessageRes())
                    // The car is still there: follow it again.
                    follow(id)
                }
        }
    }
}

@Composable
fun VehicleProfileScreen(route: VehicleProfileRoute, viewModel: VehicleProfileViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(route.vehicleId) { viewModel.onEvent(Intent.Load(route.vehicleId)) }

    VehicleProfileContent(
        vehicle = state.vehicle,
        records = state.records,
        isLoading = state.isLoading,
        loadFailed = state.loadFailed,
        showDelete = state.showDelete,
        isDeleting = state.isDeleting,
        onEvent = viewModel::onEvent,
    )
}

@Composable
fun VehicleProfileContent(
    vehicle: Vehicle,
    records: List<MaintenanceRecord>,
    isLoading: Boolean,
    loadFailed: Boolean,
    showDelete: Boolean,
    isDeleting: Boolean,
    onEvent: (Intent) -> Unit,
) {
    val spacing = GarageDesignTheme.spacing
    val play = rememberPlayOnce()

    GarageScaffold(
        topBar = {
            GarageTopBar(
                navigationIcon = { GarageIconButton(GarageIcons.ArrowBack, stringResource(R.string.profile_back), onClick = { onEvent(Intent.Back) }) },
                title = { GarageTopBarTitle(vehicle.displayName) },
                actions = {
                    GarageIconButton(GarageIcons.Edit, stringResource(R.string.profile_edit), onClick = { onEvent(Intent.Edit) })
                    GarageIconButton(
                        GarageIcons.Delete,
                        stringResource(R.string.profile_delete),
                        onClick = { onEvent(Intent.AskDelete) },
                        style = GarageIconButtonStyle.DANGER,
                        enabled = !isLoading && !loadFailed && !isDeleting,
                    )
                },
            )
        },
    ) { barPadding ->
        if (vehicle.id.isBlank() && !loadFailed) {
            LateSpinner()
            return@GarageScaffold
        }
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(top = barPadding.calculateTopPadding() + spacing.xxs)
                .padding(horizontal = spacing.nr)
                .navigationBarsPadding()
                .padding(bottom = spacing.lr),
        ) {
            if (vehicle.id.isNotBlank()) {
                CarVisual(vehicle, Modifier.garageSharedElement(carPhotoKey(vehicle.id)).fillMaxWidth().height(190.dp))
            }
            if (isLoading) {
                LateSpinner(Modifier.fillMaxWidth().padding(top = 120.dp))
                return@Column
            }
            if (loadFailed) {
                GarageCard(Modifier.fillMaxWidth().padding(top = 10.dp)) { RecordsLoadFailed(onRetry = { onEvent(Intent.Retry) }) }
                return@Column
            }
            Specs(vehicle, Modifier.padding(top = 10.dp).enterStagger(0, play))
            Column(Modifier.enterStagger(1, play)) {
                Box(Modifier.heightIn(min = 44.dp), contentAlignment = Alignment.CenterStart) {
                    GarageSectionHeader(stringResource(R.string.profile_at_a_glance))
                }
                AtAGlance(records)
            }
        }
    }

    if (showDelete) DeleteDialog(vehicle, records, onEvent)
}

/** The facts about the car, two in a row, with lines between them like a small table. */
@Composable
private fun Specs(vehicle: Vehicle, modifier: Modifier) {
    val none = stringResource(R.string.profile_none)

    GarageListGroup(modifier.fillMaxWidth(), dividerInset = 0.dp) {
        SpecPair(
            stringResource(R.string.profile_last_odometer) to stringResource(R.string.profile_km, formatNumber(vehicle.mileage)),
            stringResource(R.string.profile_plate) to vehicle.plate.ifBlank { none },
        )
        SpecPair(
            stringResource(R.string.profile_color) to vehicle.color.ifBlank { none },
            stringResource(R.string.profile_year) to if (vehicle.year > 0) vehicle.year.toString() else none,
        )
        if (vehicle.vin.isNotBlank()) Spec(stringResource(R.string.profile_vin), vehicle.vin, Modifier.fillMaxWidth())
    }
}

@Composable
private fun SpecPair(start: Pair<String, String>, end: Pair<String, String>) {
    val line = GarageDesignTheme.colors.line
    val stroke = GarageDesignTheme.stroke.thin

    Row(
        Modifier.height(IntrinsicSize.Min).drawBehind {
            drawLine(line, Offset(size.width / 2, 0f), Offset(size.width / 2, size.height), stroke.toPx())
        },
    ) {
        Spec(start.first, start.second, Modifier.weight(1f))
        Spec(end.first, end.second, Modifier.weight(1f))
    }
}

@Composable
private fun Spec(label: String, value: String, modifier: Modifier) {
    val typography = GarageDesignTheme.typography

    Column(modifier.padding(horizontal = GarageDesignTheme.spacing.nr, vertical = 10.dp).semantics(mergeDescendants = true) {}) {
        Text(label, style = typography.caption)
        Text(value, style = typography.bodyLarge.copy(fontWeight = FontWeight.Medium))
    }
}

/** How often and how much, for each record type. */
@Composable
private fun AtAGlance(records: List<MaintenanceRecord>) {
    val totals = remember(records) { totalsByType(records) }

    GarageListGroup(Modifier.fillMaxWidth()) {
        RecordType.entries.forEach { type ->
            GarageListItem(
                modifier = Modifier.heightIn(min = 62.dp),
                leading = { RecordTypeIcon(type, size = 36.dp) },
                headline = { Text(stringResource(type.pluralLabel)) },
                supporting = { Text(countText(type, records.filter { it.type == type })) },
                trailing = { Amount(totals.getValue(type)) },
            )
        }
    }
}

@Composable
private fun countText(type: RecordType, records: List<MaintenanceRecord>): String = when (type) {
    RecordType.MAINTENANCE -> pluralStringResource(R.plurals.profile_visits, records.size, records.size)
    RecordType.DETAILING -> pluralStringResource(R.plurals.profile_washes, records.size, records.size)
    RecordType.UPGRADE -> {
        val items = records.sumOf { it.items.size }
        listOf(
            pluralStringResource(CoreR.plurals.records_count, records.size, records.size),
            pluralStringResource(R.plurals.profile_items, items, items),
        ).joinToString()
    }
}

@Composable
private fun DeleteDialog(vehicle: Vehicle, records: List<MaintenanceRecord>, onEvent: (Intent) -> Unit) {
    val name = listOf(vehicle.manufacturer, vehicle.displayName).filter { it.isNotBlank() }.joinToString(" ")

    GarageDialog(
        onDismissRequest = { onEvent(Intent.CancelDelete) },
        icon = GarageIcons.Delete,
        title = { Text(stringResource(R.string.profile_delete_title, name)) },
        text = {
            Text(
                if (records.isEmpty()) {
                    stringResource(R.string.profile_delete_text_no_records)
                } else {
                    pluralStringResource(
                        R.plurals.profile_delete_text,
                        records.size,
                        records.size,
                        formatMoney(records.sumOf { it.cost }, LocalCurrency.current),
                    )
                },
            )
        },
        dismissButton = { GarageDialogButton(stringResource(CoreR.string.common_cancel), onClick = { onEvent(Intent.CancelDelete) }) },
        confirmButton = {
            GarageDialogButton(
                stringResource(R.string.profile_delete),
                onClick = { onEvent(Intent.ConfirmDelete) },
                tone = GarageTone.DANGER,
                emphasized = true,
            )
        },
    )
}

private val PREVIEW_CAR = Vehicle("v", "BMW", "330e", 2020, "M Sport", 98000, "21-88330", vin = "WBA5P7C0XXXXX4821", color = "White")

private val PREVIEW_RECORDS = listOf(
    MaintenanceRecord("1", "v", "2026-10-12", 98000, "Bavaria Motors", 50.0, items = listOf(MaintenanceItem("Brake oil"))),
    MaintenanceRecord("2", "v", "2026-10-12", 0, "Tune Lab", 2115.0, items = List(12) { MaintenanceItem("Part $it") }, type = RecordType.UPGRADE),
    MaintenanceRecord("3", "v", "2026-10-12", 0, "", 22.0, items = listOf(MaintenanceItem("Car wash")), type = RecordType.DETAILING),
)

@Composable
private fun ProfilePreviewContent(
    vehicle: Vehicle = PREVIEW_CAR,
    records: List<MaintenanceRecord> = PREVIEW_RECORDS,
    isLoading: Boolean = false,
    loadFailed: Boolean = false,
    showDelete: Boolean = false,
) {
    VehicleProfileContent(vehicle, records, isLoading, loadFailed, showDelete, isDeleting = false, onEvent = {})
}

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun VehicleProfilePreview() = ProfilePreviewContent()

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun VehicleProfileDeletePreview() = ProfilePreviewContent(showDelete = true)

@Preview
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun VehicleProfileLoadingPreview() = ProfilePreviewContent(isLoading = true)

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun VehicleProfileLoadFailedPreview() = ProfilePreviewContent(records = emptyList(), loadFailed = true)

@Preview
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun VehicleProfileNoDetailsPreview() =
    ProfilePreviewContent(PREVIEW_CAR.copy(plate = "", vin = "", color = "", year = 0), records = emptyList())

@Preview(fontScale = 1.3f)
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun VehicleProfileLongTextPreview() = ProfilePreviewContent(
    PREVIEW_CAR.copy(manufacturer = "Mercedes-Benz", model = "E 300 de Estate", trim = "AMG Line Premium Plus", color = "Obsidian black metallic"),
    PREVIEW_RECORDS.map { it.copy(totalCost = 123456.75) },
)
