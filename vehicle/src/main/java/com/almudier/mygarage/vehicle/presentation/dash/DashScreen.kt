package com.almudier.mygarage.vehicle.presentation.dash

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.almudier.mygarage.core.domain.maintenance.DEFAULT_SERVICE_INTERVALS
import com.almudier.mygarage.core.domain.maintenance.MonthSpend
import com.almudier.mygarage.core.domain.maintenance.ServiceInterval
import com.almudier.mygarage.core.domain.maintenance.monthlySpend
import com.almudier.mygarage.core.domain.maintenance.reminderStatuses
import com.almudier.mygarage.core.domain.maintenance.totalsByType
import com.almudier.mygarage.core.domain.vehicle.MaintenanceItem
import com.almudier.mygarage.core.domain.vehicle.MaintenanceRecord
import com.almudier.mygarage.core.domain.vehicle.RecordType
import com.almudier.mygarage.core.domain.vehicle.Vehicle
import com.almudier.mygarage.core.presentation.R as CoreR
import com.almudier.mygarage.core.presentation.components.buttons.GarageButton
import com.almudier.mygarage.core.presentation.components.buttons.GarageButtonSize
import com.almudier.mygarage.core.presentation.components.display.BarSegment
import com.almudier.mygarage.core.presentation.components.display.GarageBarChart
import com.almudier.mygarage.core.presentation.components.display.GarageEmptyState
import com.almudier.mygarage.core.presentation.components.display.GarageSectionHeader
import com.almudier.mygarage.core.presentation.components.display.LateSpinner
import com.almudier.mygarage.core.presentation.components.icons.GarageIcons
import com.almudier.mygarage.core.presentation.components.layout.GarageCard
import com.almudier.mygarage.core.presentation.components.layout.GarageCardStyle
import com.almudier.mygarage.core.presentation.components.layout.GarageListGroup
import com.almudier.mygarage.core.presentation.components.navigation.LocalMainBottomBarInset
import com.almudier.mygarage.core.presentation.motion.enterStagger
import com.almudier.mygarage.core.presentation.motion.pressScale
import com.almudier.mygarage.core.presentation.motion.rememberPartsToShow
import com.almudier.mygarage.core.presentation.motion.rememberPlayOnce
import com.almudier.mygarage.core.presentation.preview.GarageThemeWrapper
import com.almudier.mygarage.core.presentation.preview.ThemePreviews
import com.almudier.mygarage.core.presentation.shared.Amount
import com.almudier.mygarage.core.presentation.shared.AmountSize
import com.almudier.mygarage.core.presentation.shared.LocalCurrency
import com.almudier.mygarage.core.presentation.shared.RecordRow
import com.almudier.mygarage.core.presentation.shared.accent
import com.almudier.mygarage.core.presentation.shared.formatMoney
import com.almudier.mygarage.core.presentation.shared.icon
import com.almudier.mygarage.core.presentation.shared.pluralLabel
import com.almudier.mygarage.core.presentation.shared.reminderColor
import com.almudier.mygarage.core.presentation.shared.reminderDueText
import com.almudier.mygarage.core.presentation.theme.GarageDesignTheme
import com.almudier.mygarage.vehicle.R
import com.almudier.mygarage.vehicle.api.DashRoute
import com.almudier.mygarage.vehicle.presentation.components.CarHeader
import com.almudier.mygarage.vehicle.presentation.components.RecordsLoadFailed
import java.time.LocalDate
import java.time.format.TextStyle as MonthNameStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

private const val CHART_MONTHS = 4
private const val SHOWN_REMINDERS = 3
private const val LATEST_RECORDS = 3

/** The parts of the page below the spend card: type tiles, reminders and latest records. */
private const val PARTS = 3

private val CARD_GAP = 10.dp
private val SECTION_HEIGHT = 44.dp

@Composable
fun DashScreen(route: DashRoute, onShowLog: () -> Unit, viewModel: DashViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val showLog by rememberUpdatedState(onShowLog)

    LaunchedEffect(route.vehicleId) { viewModel.onEvent(DashContract.Intent.Load(route.vehicleId)) }

    LaunchedEffect(viewModel) {
        viewModel.uiEffect.collect { effect ->
            when (effect) {
                DashContract.Effect.ShowLog -> showLog()
            }
        }
    }

    DashScreenContent(
        vehicle = state.vehicle,
        records = state.records,
        intervals = state.intervals,
        isLoading = state.isLoading,
        loadFailed = state.loadFailed,
        onEvent = viewModel::onEvent,
    )
}

@Composable
fun DashScreenContent(
    vehicle: Vehicle,
    records: List<MaintenanceRecord>,
    intervals: List<ServiceInterval>,
    isLoading: Boolean,
    loadFailed: Boolean,
    onEvent: (DashContract.Intent) -> Unit,
    today: LocalDate = remember { LocalDate.now() },
) {
    val spacing = GarageDesignTheme.spacing

    if (vehicle.id.isBlank() && !loadFailed) {
        LateSpinner()
        return
    }

    val play = rememberPlayOnce()

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.nr)
            .padding(bottom = LocalMainBottomBarInset.current + spacing.xl),
    ) {
        if (vehicle.id.isNotBlank()) {
            CarHeader(
                vehicle = vehicle,
                onOpenProfile = { onEvent(DashContract.Intent.OpenProfile) },
                onSwitchCar = { onEvent(DashContract.Intent.SwitchCar) },
            )
        }
        if (loadFailed) {
            GarageCard(Modifier.fillMaxWidth().padding(top = 6.dp)) { RecordsLoadFailed(onRetry = { onEvent(DashContract.Intent.Retry) }) }
            return@Column
        }
        if (isLoading) {
            LateSpinner(Modifier.fillMaxWidth().padding(top = 160.dp))
            return@Column
        }
        SpendCard(records, today, Modifier.padding(top = 6.dp))
        Spacer(Modifier.height(CARD_GAP))
        if (records.isEmpty()) {
            GarageCard(Modifier.fillMaxWidth()) {
                GarageEmptyState(
                    icon = GarageIcons.Log,
                    title = stringResource(R.string.dash_empty_title),
                    text = stringResource(R.string.dash_empty_text),
                    action = {
                        GarageButton(
                            stringResource(R.string.dash_empty_action),
                            onClick = { onEvent(DashContract.Intent.AddRecord) },
                            size = GarageButtonSize.SMALL,
                        )
                    },
                )
            }
            return@Column
        }
        val parts = rememberPartsToShow(PARTS, gradual = play)
        TypeTiles(records, onOpen = { onEvent(DashContract.Intent.OpenLog(it)) })
        if (parts < 2) return@Column
        SectionTitle(stringResource(R.string.dash_reminders))
        Reminders(records, intervals, today)
        if (parts < 3) return@Column
        SectionTitle(stringResource(R.string.dash_latest))
        GarageListGroup(Modifier.fillMaxWidth()) {
            records.take(LATEST_RECORDS).forEachIndexed { index, record ->
                RecordRow(
                    record,
                    onClick = { onEvent(DashContract.Intent.OpenRecord(record.id)) },
                    modifier = Modifier.enterStagger(index, play),
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Box(Modifier.heightIn(min = SECTION_HEIGHT), contentAlignment = Alignment.CenterStart) { GarageSectionHeader(title) }
}

/** Everything spent on the car, this month's share, and the last months as bars split by type. */
@Composable
private fun SpendCard(records: List<MaintenanceRecord>, today: LocalDate, modifier: Modifier = Modifier) {
    val colors = GarageDesignTheme.colors
    val total = remember(records) { totalsByType(records).values.sum() }
    val months = remember(records, today) { monthlySpend(records, CHART_MONTHS, today) }
    val text = GarageDesignTheme.typography.body.copy(color = colors.onHero, fontSize = 15.sp, lineHeight = 20.sp)

    GarageCard(
        modifier.fillMaxWidth(),
        style = GarageCardStyle.HERO,
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 106.dp).height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(GarageDesignTheme.spacing.sm),
            verticalAlignment = Alignment.Bottom,
        ) {
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text(stringResource(R.string.dash_total_title), style = text)
                    Amount(total, size = AmountSize.HERO, color = colors.onHero, animated = true)
                }
                Text(
                    if (records.isEmpty()) stringResource(R.string.dash_records_none)
                    else stringResource(R.string.dash_this_month, formatMoney(months.last().total, LocalCurrency.current)),
                    style = text.copy(fontWeight = FontWeight.Medium),
                )
            }
            MonthChart(months)
        }
    }
}

@Composable
private fun MonthChart(months: List<MonthSpend>) {
    val colors = GarageDesignTheme.colors
    // The month names grow with the font size, so their columns do too.
    val width = 109.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)

    GarageBarChart(
        columns = months.map { month -> RecordType.entries.map { BarSegment(month.byType.getValue(it).toFloat(), it.accent.onHero) } },
        labels = months.map { it.month.month.getDisplayName(MonthNameStyle.SHORT, Locale.ENGLISH) },
        modifier = Modifier.width(width),
        chartHeight = 72.dp,
        stubColor = colors.onHero.copy(alpha = 0.65f),
        labelColor = colors.onHero,
        highlightColor = colors.onHero,
    )
}

/** All-time spend of each record type, in its own colour. A tap shows those records in the Log. */
@Composable
private fun TypeTiles(records: List<MaintenanceRecord>, onOpen: (RecordType) -> Unit) {
    val totals = remember(records) { totalsByType(records) }
    // No IntrinsicSize here: after a text size change its first pass gives the auto-sized amount too little height, which
    // drops it to the smallest size for good. The tiles are equally high without it.
    Row(horizontalArrangement = Arrangement.spacedBy(CARD_GAP)) {
        RecordType.entries.forEach { type -> TypeTile(type, totals.getValue(type), onClick = { onOpen(type) }, Modifier.weight(1f)) }
    }
}

@Composable
private fun TypeTile(type: RecordType, amount: Double, onClick: () -> Unit, modifier: Modifier) {
    val accent = type.accent
    val typography = GarageDesignTheme.typography
    val interaction = remember { MutableInteractionSource() }

    Column(
        modifier
            .pressScale(interaction)
            .heightIn(min = 80.dp)
            .clip(RoundedCornerShape(GarageDesignTheme.radius.md))
            .background(accent.container)
            .clickable(
                interactionSource = interaction,
                indication = ripple(),
                onClickLabel = stringResource(R.string.dash_show_in_log),
                role = Role.Button,
                onClick = onClick,
            )
            .padding(GarageDesignTheme.spacing.sm),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Icon(type.icon, contentDescription = stringResource(type.pluralLabel), tint = accent.content, modifier = Modifier.size(24.dp))
        Box(Modifier.padding(top = GarageDesignTheme.spacing.xs)) {
            FittingText(formatMoney(amount, LocalCurrency.current), typography.h3.copy(color = accent.onContainer))
        }
    }
}

/** One line that shrinks instead of being cut: a tile is a third of the screen wide, and an amount can be long. */
@Composable
private fun FittingText(text: String, style: TextStyle) {
    // The smallest size is out of reach on purpose: sp grows with the phone's text size, so any readable floor cuts the end off.
    Text(text, style = style, maxLines = 1, autoSize = TextAutoSize.StepBased(minFontSize = 1.sp, maxFontSize = style.fontSize, stepSize = 0.5.sp))
}

/** The most urgent services by time, no odometer needed, and how long ago the car was washed. */
@Composable
private fun Reminders(records: List<MaintenanceRecord>, intervals: List<ServiceInterval>, today: LocalDate) {
    val reminders = remember(records, intervals, today) { reminderStatuses(intervals, records, today).take(SHOWN_REMINDERS) }
    val tiles = reminders.map { Reminder(it.interval.name, reminderDueText(it), reminderColor(it.state)) } +
        Reminder(stringResource(R.string.dash_car_wash), lastWashText(records, today), GarageDesignTheme.colors.dim)

    Column(verticalArrangement = Arrangement.spacedBy(CARD_GAP)) {
        tiles.chunked(2).forEach { pair ->
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(CARD_GAP)) {
                pair.forEach { ReminderTile(it, Modifier.weight(1f).fillMaxHeight()) }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

private data class Reminder(val name: String, val status: String, val color: Color)

@Composable
private fun ReminderTile(reminder: Reminder, modifier: Modifier) {
    val typography = GarageDesignTheme.typography

    GarageCard(
        modifier.semantics(mergeDescendants = true) {},
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = GarageDesignTheme.spacing.sm),
    ) {
        Text(reminder.name, style = typography.label.copy(fontWeight = FontWeight.SemiBold))
        Text(reminder.status, style = typography.caption.copy(color = reminder.color, lineHeight = 20.sp))
    }
}

@Composable
private fun lastWashText(records: List<MaintenanceRecord>, today: LocalDate): String {
    val last = remember(records) {
        records.filter { it.type == RecordType.DETAILING }.mapNotNull { runCatching { LocalDate.parse(it.date) }.getOrNull() }.maxOrNull()
    } ?: return stringResource(CoreR.string.reminder_no_record)
    val days = ChronoUnit.DAYS.between(last, today).coerceAtLeast(0).toInt()

    return if (days == 0) stringResource(R.string.dash_wash_today) else pluralStringResource(R.plurals.dash_wash_days_ago, days, days)
}

private val PREVIEW_VEHICLE = Vehicle("v", "BMW", "330e", 2020, "M Sport", 48600, "21-88330", color = "Grey")

private val PREVIEW_RECORDS = listOf(
    MaintenanceRecord("1", "v", "2026-10-15", 0, "Tune Lab", 50.0, items = listOf(MaintenanceItem("Resonator install")), type = RecordType.UPGRADE),
    MaintenanceRecord("2", "v", "2026-10-12", 0, "", 5.0, items = listOf(MaintenanceItem("Car wash")), type = RecordType.DETAILING),
    MaintenanceRecord("3", "v", "2026-10-12", 48600, "Bavaria Motors", 50.0, items = listOf(MaintenanceItem("Brake oil"))),
    MaintenanceRecord("4", "v", "2026-10-12", 0, "Tune Lab", 900.0, items = listOf(MaintenanceItem("Valvetronic catback exhaust")), type = RecordType.UPGRADE),
    MaintenanceRecord("5", "v", "2026-09-22", 0, "Tune Lab", 1165.0, items = listOf(MaintenanceItem("Diffuser")), type = RecordType.UPGRADE),
    MaintenanceRecord("6", "v", "2026-09-06", 0, "", 17.0, items = listOf(MaintenanceItem("Car wash")), type = RecordType.DETAILING),
)

@Composable
private fun DashPreviewContent(
    vehicle: Vehicle = PREVIEW_VEHICLE,
    records: List<MaintenanceRecord> = PREVIEW_RECORDS,
    isLoading: Boolean = false,
    loadFailed: Boolean = false,
) {
    DashScreenContent(vehicle, records, DEFAULT_SERVICE_INTERVALS, isLoading, loadFailed, onEvent = {}, today = LocalDate.of(2026, 10, 16))
}

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun DashScreenPreview() = DashPreviewContent()

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun DashScreenLoadingPreview() = DashPreviewContent(isLoading = true)

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun DashScreenLoadFailedPreview() = DashPreviewContent(records = emptyList(), loadFailed = true)

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun DashScreenEmptyPreview() = DashPreviewContent(records = emptyList())

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun DashScreenOneRecordPreview() = DashPreviewContent(records = PREVIEW_RECORDS.take(1))

@Preview(name = "Font 1.3", fontScale = 1.3f)
@Preview(name = "Font 2.0", fontScale = 2f)
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun DashScreenLargeTextPreview() = DashPreviewContent()

@Preview(name = "Font 2.0", widthDp = 380, fontScale = 2f)
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun TypeTilesLongAmountPreview() = TypeTiles(
    records = RecordType.entries.map { PREVIEW_RECORDS[0].copy(type = it, totalCost = 290283.75) },
    onOpen = {},
)

@Preview(fontScale = 1.3f)
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun DashScreenLongTextPreview() = DashPreviewContent(
    vehicle = PREVIEW_VEHICLE.copy(manufacturer = "Mercedes-Benz", model = "E 300 de Estate", trim = "AMG Line Premium Plus"),
    records = PREVIEW_RECORDS.map { it.copy(totalCost = (it.totalCost ?: 0.0) * 137.25, items = listOf(MaintenanceItem("Full front and rear brake discs with ceramic pads"))) },
)
