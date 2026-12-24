package com.almudier.mygarage.vehicle.presentation.insights

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.almudier.mygarage.core.domain.maintenance.cost
import com.almudier.mygarage.core.domain.maintenance.firstRecordDate
import com.almudier.mygarage.core.domain.maintenance.totalsByType
import com.almudier.mygarage.core.domain.vehicle.EMPTY_VEHICLE
import com.almudier.mygarage.core.domain.vehicle.MaintenanceItem
import com.almudier.mygarage.core.domain.vehicle.MaintenanceRecord
import com.almudier.mygarage.core.domain.vehicle.RecordType
import com.almudier.mygarage.core.domain.vehicle.Vehicle
import com.almudier.mygarage.core.presentation.components.display.BarSegment
import com.almudier.mygarage.core.presentation.components.display.GarageEmptyState
import com.almudier.mygarage.core.presentation.components.display.GarageProgressBar
import com.almudier.mygarage.core.presentation.components.display.GarageSectionHeader
import com.almudier.mygarage.core.presentation.components.display.GarageStackedBar
import com.almudier.mygarage.core.presentation.components.icons.GarageIcons
import com.almudier.mygarage.core.presentation.components.layout.GarageCard
import com.almudier.mygarage.core.presentation.components.navigation.GarageTab
import com.almudier.mygarage.core.presentation.components.navigation.GarageTabTitle
import com.almudier.mygarage.core.presentation.components.navigation.GarageTabs
import com.almudier.mygarage.core.presentation.components.navigation.LocalMainBottomBarInset
import com.almudier.mygarage.core.presentation.components.snackbar.SnackbarManager
import com.almudier.mygarage.core.presentation.motion.rememberCountUp
import com.almudier.mygarage.core.presentation.motion.rememberPlayOnce
import com.almudier.mygarage.core.presentation.mvi.BaseMviViewModel
import com.almudier.mygarage.core.presentation.mvi.UiEffect
import com.almudier.mygarage.core.presentation.mvi.UiIntent
import com.almudier.mygarage.core.presentation.mvi.UiState
import com.almudier.mygarage.core.presentation.navigation.Navigator
import com.almudier.mygarage.core.presentation.preview.GarageThemeWrapper
import com.almudier.mygarage.core.presentation.preview.ThemePreviews
import com.almudier.mygarage.core.presentation.shared.Amount
import com.almudier.mygarage.core.presentation.shared.AmountSize
import com.almudier.mygarage.core.presentation.shared.LocalCurrency
import com.almudier.mygarage.core.presentation.shared.accent
import com.almudier.mygarage.core.presentation.shared.formatMoney
import com.almudier.mygarage.core.presentation.shared.icon
import com.almudier.mygarage.core.presentation.shared.pluralLabel
import com.almudier.mygarage.core.presentation.text.toErrorMessageRes
import com.almudier.mygarage.core.presentation.theme.GarageDesignTheme
import com.almudier.mygarage.vehicle.R
import com.almudier.mygarage.vehicle.api.InsightsRoute
import com.almudier.mygarage.vehicle.api.VehicleProfileRoute
import com.almudier.mygarage.vehicle.presentation.common.CarRecordsLoader
import com.almudier.mygarage.vehicle.presentation.components.RecordsLoadFailed
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

private val CARD_GAP = 10.dp

enum class InsightsPeriod { THIS_YEAR, ALL_TIME }

object InsightsContract {
    data class State(
        val vehicle: Vehicle = EMPTY_VEHICLE,
        val records: List<MaintenanceRecord> = emptyList(),
        val period: InsightsPeriod = InsightsPeriod.THIS_YEAR,
        val isLoading: Boolean = true,
        /** Loading ended without any records to show. */
        val loadFailed: Boolean = false,
    ) : UiState

    sealed interface Intent : UiIntent {
        data class Load(val vehicleId: String) : Intent
        data object Retry : Intent
        data class SetPeriod(val period: InsightsPeriod) : Intent
        data object OpenProfile : Intent
        data object SwitchCar : Intent
    }

    sealed interface Effect : UiEffect
}

@HiltViewModel
class InsightsViewModel @Inject constructor(
    private val navigator: Navigator,
    private val loader: CarRecordsLoader,
    private val snackbarManager: SnackbarManager,
) : BaseMviViewModel<InsightsContract.Intent, InsightsContract.State, InsightsContract.Effect>(InsightsContract.State()) {
    private var vehicleId: String? = null
    private var loadJob: Job? = null

    override fun onEvent(intent: InsightsContract.Intent) {
        when (intent) {
            is InsightsContract.Intent.Load -> load(intent.vehicleId)
            InsightsContract.Intent.Retry -> vehicleId?.let(::follow)
            is InsightsContract.Intent.SetPeriod -> setState { copy(period = intent.period) }
            InsightsContract.Intent.OpenProfile -> vehicleId?.let { navigator.navigate(VehicleProfileRoute(it)) }
            InsightsContract.Intent.SwitchCar -> loader.switchCar()
        }
    }

    private fun load(id: String) {
        if (vehicleId == id) return
        vehicleId = id
        follow(id)
    }

    private fun follow(id: String) {
        loadJob?.cancel()
        setState { copy(isLoading = true, loadFailed = false) }
        loadJob = loader.observe(id)
            .onEach { data ->
                if (data == null) {
                    viewModelScope.launch { loader.onCarMissing() }
                    return@onEach
                }
                setState { copy(vehicle = data.vehicle, records = data.records, isLoading = false) }
            }
            .catch {
                setState { copy(isLoading = false, loadFailed = isLoading) }
                snackbarManager.showError(it.toErrorMessageRes())
            }
            .launchIn(viewModelScope)
    }
}

@Composable
fun InsightsScreen(route: InsightsRoute, viewModel: InsightsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(route.vehicleId) { viewModel.onEvent(InsightsContract.Intent.Load(route.vehicleId)) }

    InsightsContent(state.records, state.period, state.isLoading, state.loadFailed, viewModel::onEvent)
}

@Composable
fun InsightsContent(
    records: List<MaintenanceRecord>,
    period: InsightsPeriod,
    isLoading: Boolean,
    loadFailed: Boolean,
    onEvent: (InsightsContract.Intent) -> Unit,
    today: LocalDate = remember { LocalDate.now() },
) {
    val spacing = GarageDesignTheme.spacing

    if (isLoading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = GarageDesignTheme.colors.primary) }
        return
    }

    val inPeriod = remember(records, period, today) {
        if (period == InsightsPeriod.ALL_TIME) records
        else records.filter { runCatching { LocalDate.parse(it.date).year == today.year }.getOrDefault(false) }
    }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.nr)
            .padding(bottom = LocalMainBottomBarInset.current + spacing.xl),
    ) {
        GarageTabTitle(stringResource(R.string.insights_title))
        if (loadFailed) {
            GarageCard(Modifier.fillMaxWidth().padding(top = spacing.xxs)) { RecordsLoadFailed(onRetry = { onEvent(InsightsContract.Intent.Retry) }) }
            return@Column
        }
        GarageTabs(Modifier.padding(top = spacing.xxs, bottom = CARD_GAP)) {
            GarageTab(stringResource(R.string.insights_this_year), period == InsightsPeriod.THIS_YEAR, { onEvent(InsightsContract.Intent.SetPeriod(InsightsPeriod.THIS_YEAR)) })
            GarageTab(stringResource(R.string.insights_all_time), period == InsightsPeriod.ALL_TIME, { onEvent(InsightsContract.Intent.SetPeriod(InsightsPeriod.ALL_TIME)) })
        }
        if (inPeriod.isEmpty()) {
            GarageCard(Modifier.fillMaxWidth()) {
                GarageEmptyState(GarageIcons.Insights, stringResource(R.string.insights_empty_title), text = stringResource(R.string.insights_empty_text))
            }
            return@Column
        }
        BreakdownCard(inPeriod)
        StatTiles(inPeriod, today, Modifier.padding(top = CARD_GAP))
        BuildList(inPeriod)
        TopPlaces(inPeriod)
    }
}

/** The period's total and how it splits between the record types. */
@Composable
private fun BreakdownCard(records: List<MaintenanceRecord>) {
    val typography = GarageDesignTheme.typography
    val totals = remember(records) { totalsByType(records) }

    GarageCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 8.dp)) {
        Text(stringResource(R.string.insights_breakdown), style = typography.label.copy(fontSize = 15.sp, lineHeight = 20.sp))
        Amount(totals.values.sum(), size = AmountSize.TITLE, animated = true)
        GarageStackedBar(
            RecordType.entries.map { BarSegment(totals.getValue(it).toFloat(), it.accent.chart) },
            Modifier.padding(top = 12.dp, bottom = 6.dp),
        )
        RecordType.entries.forEach { type ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = 36.dp),
                horizontalArrangement = Arrangement.spacedBy(CARD_GAP),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(type.icon, contentDescription = null, tint = type.accent.chart, modifier = Modifier.size(20.dp))
                Text(stringResource(type.pluralLabel), style = typography.body, modifier = Modifier.weight(1f))
                Amount(totals.getValue(type), animated = true)
            }
        }
    }
}

@Composable
private fun StatTiles(records: List<MaintenanceRecord>, today: LocalDate, modifier: Modifier = Modifier) {
    val first = firstRecordDate(records) ?: today
    val months = (ChronoUnit.MONTHS.between(first.withDayOfMonth(1), today.withDayOfMonth(1)) + 1).coerceAtLeast(1)
    val washes = remember(records) { records.filter { it.type == RecordType.DETAILING } }

    Row(modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(CARD_GAP)) {
        StatTile(stringResource(R.string.insights_per_month), stringResource(R.string.insights_per_month_caption), Modifier.weight(1f).fillMaxHeight()) {
            Amount(records.sumOf { it.cost } / months, size = AmountSize.LARGE, animated = true)
        }
        StatTile(
            stringResource(R.string.insights_washes),
            stringResource(R.string.insights_washes_caption, formatMoney(washes.sumOf { it.cost }, LocalCurrency.current)),
            Modifier.weight(1f).fillMaxHeight(),
        ) {
            CountingNumber(washes.size)
        }
    }
}

@Composable
private fun StatTile(label: String, caption: String, modifier: Modifier, value: @Composable () -> Unit) {
    val style = GarageDesignTheme.typography.caption.copy(lineHeight = 20.sp)

    GarageCard(modifier.semantics(mergeDescendants = true) {}, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)) {
        Text(label, style = style)
        value()
        Text(caption, style = style)
    }
}

/** A plain count that moves to its new value like an animated [Amount]. */
@Composable
private fun CountingNumber(value: Int) {
    val shown by rememberCountUp(value.toDouble(), play = rememberPlayOnce())

    Text(
        shown.roundToInt().toString(),
        style = GarageDesignTheme.typography.number,
        modifier = Modifier.clearAndSetSemantics { text = AnnotatedString(value.toString()) },
    )
}

/** Every upgrade item, the most expensive first. */
@Composable
private fun BuildList(records: List<MaintenanceRecord>) {
    val items = remember(records) {
        records.filter { it.type == RecordType.UPGRADE }.flatMap { it.items }
            .map { it.service to it.cost + it.laborCost }.sortedByDescending { it.second }
    }
    if (items.isEmpty()) return

    Section(stringResource(R.string.insights_build_list)) {
        Text(pluralStringResource(R.plurals.insights_build_parts, items.size, items.size))
    }
    RankedBars(items, RecordType.UPGRADE.accent.chart)
}

@Composable
private fun TopPlaces(records: List<MaintenanceRecord>) {
    val places = remember(records) {
        records.filter { it.workshop.isNotBlank() }.groupBy { it.workshop.trim() }
            .map { (place, visits) -> place to visits.sumOf { it.cost } }
            .sortedByDescending { it.second }.take(4)
    }
    if (places.isEmpty()) return

    Section(stringResource(R.string.insights_top_places))
    RankedBars(places, GarageDesignTheme.colors.primary)
}

@Composable
private fun Section(title: String, trailing: (@Composable () -> Unit)? = null) {
    Box(Modifier.heightIn(min = 44.dp), contentAlignment = Alignment.CenterStart) { GarageSectionHeader(title, trailing = trailing) }
}

/** Names with their amounts, each with a bar as long as its share of the largest, which comes first. */
@Composable
private fun RankedBars(entries: List<Pair<String, Double>>, color: Color) {
    val largest = entries.first().second.coerceAtLeast(1.0)

    GarageCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 10.dp)) {
        entries.forEach { (name, amount) ->
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(GarageDesignTheme.spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(name, style = GarageDesignTheme.typography.label, modifier = Modifier.weight(1f))
                Amount(amount)
            }
            GarageProgressBar((amount / largest).toFloat(), color, Modifier.padding(top = 6.dp, bottom = 6.dp))
        }
    }
}

private val PREVIEW_RECORDS = listOf(
    MaintenanceRecord("1", "v", "2026-10-12", 0, "Tune Lab", 900.0, items = listOf(MaintenanceItem("Valvetronic catback exhaust", 800.0, 100.0)), type = RecordType.UPGRADE),
    MaintenanceRecord("2", "v", "2026-10-12", 48600, "Bavaria Motors", 50.0, items = listOf(MaintenanceItem("Brake fluid", 35.0, 15.0))),
    MaintenanceRecord("3", "v", "2026-09-27", 0, "Sparkle Wash", 22.0, items = listOf(MaintenanceItem("Car wash", 22.0)), type = RecordType.DETAILING),
    MaintenanceRecord(
        "4", "v", "2026-09-22", 0, "Tune Lab", 860.0,
        items = listOf(MaintenanceItem("Downpipe", 290.0), MaintenanceItem("Tune", 250.0), MaintenanceItem("Exhaust tips", 220.0), MaintenanceItem("Front lip", 100.0)),
        type = RecordType.UPGRADE,
    ),
)

@Composable
private fun InsightsPreviewContent(records: List<MaintenanceRecord> = PREVIEW_RECORDS, isLoading: Boolean = false, loadFailed: Boolean = false) {
    InsightsContent(records, InsightsPeriod.THIS_YEAR, isLoading, loadFailed, onEvent = {}, today = LocalDate.of(2026, 10, 16))
}

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun InsightsPreview() = InsightsPreviewContent()

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun InsightsOneRecordPreview() = InsightsPreviewContent(PREVIEW_RECORDS.drop(1).take(1))

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun InsightsEmptyPreview() = InsightsPreviewContent(emptyList())

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun InsightsLoadingPreview() = InsightsPreviewContent(isLoading = true)

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun InsightsLoadFailedPreview() = InsightsPreviewContent(emptyList(), loadFailed = true)

@Preview(fontScale = 1.3f)
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun InsightsLongTextPreview() = InsightsPreviewContent(
    PREVIEW_RECORDS.map { record ->
        record.copy(
            workshop = "Bavaria Motors Specialist Service Centre",
            totalCost = (record.totalCost ?: 0.0) * 137.25,
            items = record.items.map { it.copy(service = "Full front and rear brake discs with ceramic pads", cost = it.cost * 137.25) },
        )
    },
)
