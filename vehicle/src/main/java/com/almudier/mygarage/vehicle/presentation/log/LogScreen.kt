package com.almudier.mygarage.vehicle.presentation.log

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.almudier.mygarage.core.domain.maintenance.cost
import com.almudier.mygarage.core.domain.vehicle.MaintenanceItem
import com.almudier.mygarage.core.domain.vehicle.MaintenanceRecord
import com.almudier.mygarage.core.domain.vehicle.RecordType
import com.almudier.mygarage.core.presentation.components.buttons.GarageButton
import com.almudier.mygarage.core.presentation.components.buttons.GarageButtonSize
import com.almudier.mygarage.core.presentation.components.buttons.GarageButtonStyle
import com.almudier.mygarage.core.presentation.components.buttons.GarageChip
import com.almudier.mygarage.core.presentation.components.buttons.GarageIconButton
import com.almudier.mygarage.core.presentation.components.buttons.GarageIconButtonStyle
import com.almudier.mygarage.core.presentation.components.display.GarageEmptyState
import com.almudier.mygarage.core.presentation.components.icons.GarageIcons
import com.almudier.mygarage.core.presentation.components.input.GarageTextField
import com.almudier.mygarage.core.presentation.components.input.GarageTextFieldStyle
import com.almudier.mygarage.core.presentation.components.navigation.GarageTabTitle
import com.almudier.mygarage.core.presentation.components.navigation.LocalMainBottomBarInset
import com.almudier.mygarage.core.presentation.motion.GarageMotion
import com.almudier.mygarage.core.presentation.motion.enterStagger
import com.almudier.mygarage.core.presentation.motion.headsSharedRows
import com.almudier.mygarage.core.presentation.motion.rememberPartsToShow
import com.almudier.mygarage.core.presentation.motion.rememberPlayOnce
import com.almudier.mygarage.core.presentation.preview.GarageThemeWrapper
import com.almudier.mygarage.core.presentation.preview.ThemePreviews
import com.almudier.mygarage.core.presentation.shared.LocalCurrency
import com.almudier.mygarage.core.presentation.shared.formatMoney
import com.almudier.mygarage.core.presentation.shared.pluralLabel
import com.almudier.mygarage.core.presentation.theme.GarageDesignTheme
import com.almudier.mygarage.vehicle.R
import com.almudier.mygarage.vehicle.api.LogRoute
import com.almudier.mygarage.vehicle.presentation.components.RecordsLoadFailed
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val LINE_MILLIS = 500
private const val LINE_ROWS = 10

/** The rows that fill the first page are built a few per frame, so they don't hold up the tab switch. */
private const val ROWS_PER_FRAME = 3
private const val FIRST_PAGE_ROWS = 15

private val MONTH_NAME = DateTimeFormatter.ofPattern("MMMM", Locale.ENGLISH)
private val MONTH_AND_YEAR = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)

@Composable
fun LogScreen(route: LogRoute, viewModel: LogViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(route.vehicleId) { viewModel.onEvent(LogContract.Intent.Load(route.vehicleId)) }

    LogScreenContent(
        records = state.records,
        filters = state.filters,
        draft = state.draft,
        isSearching = state.isSearching,
        requestCount = state.requestCount,
        isLoading = state.isLoading,
        loadFailed = state.loadFailed,
        onEvent = viewModel::onEvent,
    )
}

@Composable
fun LogScreenContent(
    records: List<MaintenanceRecord>,
    filters: LogFilters,
    draft: LogFilters?,
    isSearching: Boolean,
    requestCount: Int,
    isLoading: Boolean,
    loadFailed: Boolean,
    onEvent: (LogContract.Intent) -> Unit,
    today: LocalDate = remember { LocalDate.now() },
) {
    val spacing = GarageDesignTheme.spacing
    val results = remember(records, filters, today) { filters.apply(records, today) }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        LogTopRow(isSearching, filters.query, onEvent, Modifier.padding(horizontal = spacing.nr))
        // New chips for a request: they start out with its type chosen instead of changing over from the last one.
        key(requestCount) {
            TypeChips(filters.types, onSelect = { onEvent(LogContract.Intent.QuickType(it)) })
        }
        when {
            isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = GarageDesignTheme.colors.primary)
            }
            loadFailed -> RecordsLoadFailed(onRetry = { onEvent(LogContract.Intent.Retry) }, Modifier.padding(top = spacing.xl))
            records.isEmpty() -> GarageEmptyState(
                icon = GarageIcons.Log,
                title = stringResource(R.string.log_empty_car_title),
                text = stringResource(R.string.log_empty_car_text),
                modifier = Modifier.padding(top = spacing.xl),
            )
            results.isEmpty() -> GarageEmptyState(
                icon = GarageIcons.Search,
                title = stringResource(R.string.log_empty_title),
                text = if (filters.query.isNotBlank()) stringResource(R.string.log_empty_search, filters.query.trim()) else stringResource(R.string.log_empty_filters),
                action = {
                    GarageButton(
                        stringResource(R.string.log_clear_filters),
                        onClick = { onEvent(LogContract.Intent.ClearFilters) },
                        style = GarageButtonStyle.SECONDARY,
                        size = GarageButtonSize.SMALL,
                    )
                },
                modifier = Modifier.padding(top = spacing.xl),
            )
            else -> Timeline(results, filters, today, requestCount, onOpen = { onEvent(LogContract.Intent.OpenRecord(it)) })
        }
    }

    if (draft != null) FilterSheet(records, draft, today, onEvent)
}

/** The tab's title with search and filters. Searching swaps the title for the field. */
@Composable
private fun LogTopRow(isSearching: Boolean, query: String, onEvent: (LogContract.Intent) -> Unit, modifier: Modifier = Modifier) {
    // Only a tap on search brings up the keyboard, not coming back to a tab that was searching.
    var focusField by remember { mutableStateOf(false) }
    val close = { onEvent(LogContract.Intent.CloseSearch) }

    BackHandler(enabled = isSearching, onBack = close)

    AnimatedContent(
        isSearching,
        modifier,
        transitionSpec = { fadeIn(GarageMotion.standard()) togetherWith fadeOut(GarageMotion.quick()) },
        contentAlignment = Alignment.CenterStart,
        label = "logTopRow",
    ) { field ->
        if (field) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 64.dp),
                horizontalArrangement = Arrangement.spacedBy(GarageDesignTheme.spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SearchField(query, onEvent, onClose = close, takeFocus = focusField, onFocused = { focusField = false }, Modifier.weight(1f))
                FilterButton(onEvent)
            }
        } else {
            GarageTabTitle(stringResource(R.string.log_title)) {
                GarageIconButton(
                    GarageIcons.Search,
                    stringResource(R.string.log_search),
                    onClick = {
                        focusField = true
                        onEvent(LogContract.Intent.OpenSearch)
                    },
                )
                FilterButton(onEvent)
            }
        }
    }
}

@Composable
private fun FilterButton(onEvent: (LogContract.Intent) -> Unit) {
    GarageIconButton(GarageIcons.Filters, stringResource(R.string.log_filters), onClick = { onEvent(LogContract.Intent.OpenFilters) })
}

@Composable
private fun SearchField(
    query: String,
    onEvent: (LogContract.Intent) -> Unit,
    onClose: () -> Unit,
    takeFocus: Boolean,
    onFocused: () -> Unit,
    modifier: Modifier,
) {
    val focus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        if (takeFocus) {
            focus.requestFocus()
            onFocused()
        }
    }

    GarageTextField(
        value = query,
        onValueChange = { onEvent(LogContract.Intent.Query(it)) },
        style = GarageTextFieldStyle.SEARCH,
        placeholder = stringResource(R.string.log_search_placeholder),
        leading = { Icon(GarageIcons.Search, contentDescription = null, Modifier.size(22.dp)) },
        trailing = {
            GarageIconButton(GarageIcons.Close, stringResource(R.string.log_close_search), onClick = onClose, style = GarageIconButtonStyle.GHOST)
        },
        modifier = modifier.focusRequester(focus),
    )
}

@Composable
private fun TypeChips(selected: Set<RecordType>, onSelect: (RecordType?) -> Unit) {
    val spacing = GarageDesignTheme.spacing

    Row(
        Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = spacing.nr).padding(bottom = spacing.xxs),
        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        GarageChip(stringResource(R.string.log_all), selected = selected.isEmpty(), onClick = { onSelect(null) })
        RecordType.entries.forEach { type ->
            GarageChip(stringResource(type.pluralLabel), selected = selected == setOf(type), onClick = { onSelect(type) })
        }
    }
}

/** The one-time entrance of the Log: rows rise in and the line that joins them is drawn downward. */
@Stable
private class LogEntrance(play: Boolean) {
    val line = Animatable(if (play) 0f else 1f)

    /** False once the entrance is over, so rows scrolled or filtered into view later just appear. */
    val isPlaying by derivedStateOf { line.value < 1f }

    fun lineProgress(row: Int): Float = if (isPlaying) (line.value * LINE_ROWS - row).coerceIn(0f, 1f) else 1f
}

@Composable
private fun rememberLogEntrance(play: Boolean): LogEntrance {
    val entrance = remember { LogEntrance(play) }

    LaunchedEffect(entrance) { entrance.line.animateTo(1f, tween(LINE_MILLIS, easing = GarageMotion.EASE_OUT)) }

    return entrance
}

@Composable
private fun Timeline(results: List<MaintenanceRecord>, filters: LogFilters, today: LocalDate, requestCount: Int, onOpen: (String) -> Unit) {
    // A new state instead of a scroll: the first frame is already at the top, and no row of the old list animates away.
    val listState = key(requestCount) { rememberLazyListState() }
    val months = remember(results) { results.groupBy { runCatching { YearMonth.from(LocalDate.parse(it.date)) }.getOrNull() } }
    val play = rememberPlayOnce()
    val entrance = rememberLogEntrance(play)
    val firstRows = rememberPartsToShow(FIRST_PAGE_ROWS, gradual = play, perFrame = ROWS_PER_FRAME)
    val rowLimit = if (firstRows < FIRST_PAGE_ROWS) firstRows else Int.MAX_VALUE
    val positions = remember { TimelinePositions() }
    val spacing = GarageDesignTheme.spacing

    LazyColumn(
        Modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(start = spacing.nr, end = spacing.nr, bottom = LocalMainBottomBarInset.current + spacing.xl),
    ) {
        if (filters.isActive) {
            item(key = "results") {
                TotalRow(
                    pluralStringResource(R.plurals.log_results, results.size, results.size),
                    results.sumOf { it.cost },
                    move(),
                    isHeading = false,
                )
            }
        }
        var firstRow = 0
        months.forEach { (month, records) ->
            val rowsBefore = firstRow
            firstRow += records.size
            if (rowsBefore >= rowLimit) return@forEach
            stickyHeader(key = "month-$month") {
                TotalRow(
                    monthTitle(month, today),
                    records.sumOf { it.cost },
                    move().zIndex(1f).headsSharedRows().background(GarageDesignTheme.colors.background).padding(top = if (rowsBefore == 0) 0.dp else spacing.xs),
                )
            }
            itemsIndexed(records.take(rowLimit - rowsBefore), key = { _, record -> record.id }) { index, record ->
                val row = rowsBefore + index
                TimelineRow(
                    record = record,
                    previousId = records.getOrNull(index - 1)?.id,
                    nextId = records.getOrNull(index + 1)?.id,
                    positions = positions,
                    onClick = { onOpen(record.id) },
                    modifier = move().timelinePosition(positions, record.id).enterStagger(row, entrance.isPlaying),
                    highlight = filters.query,
                    lineProgress = { toNext -> entrance.lineProgress(if (toNext) row + 1 else row) },
                )
            }
        }
    }
}

/** Filtering: what leaves fades out, the rest slides together. */
@Composable
private fun LazyItemScope.move(): Modifier = Modifier.animateItem(
    fadeInSpec = GarageMotion.standard(),
    placementSpec = GarageMotion.moveSpring(IntOffset(1, 1)),
    fadeOutSpec = GarageMotion.quick(),
)

@Composable
private fun TotalRow(title: String, total: Double, modifier: Modifier = Modifier, isHeading: Boolean = true) {
    val typography = GarageDesignTheme.typography
    val style = if (isHeading) typography.h3.copy(fontSize = 18.sp) else typography.body.copy(color = GarageDesignTheme.colors.dim)

    Row(
        modifier.fillMaxWidth().heightIn(min = 44.dp),
        horizontalArrangement = Arrangement.spacedBy(GarageDesignTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = style, modifier = Modifier.weight(1f).semantics { if (isHeading) heading() })
        Text(formatMoney(total, LocalCurrency.current), style = style)
    }
}

/** "October", with the year when it isn't this one. */
@Composable
private fun monthTitle(month: YearMonth?, today: LocalDate): String = when {
    month == null -> stringResource(R.string.log_no_date)
    month.year == today.year -> month.format(MONTH_NAME)
    else -> month.format(MONTH_AND_YEAR)
}

private val PREVIEW_RECORDS = listOf(
    MaintenanceRecord("1", "v", "2026-10-15", 0, "Tune Lab", 50.0, items = listOf(MaintenanceItem("Resonator install")), type = RecordType.UPGRADE),
    MaintenanceRecord("2", "v", "2026-10-12", 0, "", 5.0, items = listOf(MaintenanceItem("Car wash")), type = RecordType.DETAILING),
    MaintenanceRecord("3", "v", "2026-10-12", 48600, "Bavaria Motors", 50.0, items = listOf(MaintenanceItem("Brake oil"))),
    MaintenanceRecord("4", "v", "2026-10-12", 0, "", 5.0, items = listOf(MaintenanceItem("Car wash")), type = RecordType.DETAILING),
    MaintenanceRecord("5", "v", "2026-10-12", 0, "Tune Lab", 900.0, items = listOf(MaintenanceItem("Valvetronic catback exhaust")), type = RecordType.UPGRADE),
    MaintenanceRecord("6", "v", "2026-09-27", 0, "", 4.0, items = listOf(MaintenanceItem("Car wash")), type = RecordType.DETAILING),
    MaintenanceRecord("7", "v", "2025-12-22", 0, "Tune Lab", 1115.0, items = List(9) { MaintenanceItem("Diffuser") }, type = RecordType.UPGRADE),
)

@Composable
private fun LogPreviewContent(
    records: List<MaintenanceRecord> = PREVIEW_RECORDS,
    filters: LogFilters = LogFilters(),
    isLoading: Boolean = false,
    loadFailed: Boolean = false,
) {
    LogScreenContent(
        records,
        filters,
        draft = null,
        isSearching = filters.query.isNotEmpty(),
        requestCount = 0,
        isLoading,
        loadFailed,
        onEvent = {},
        today = LocalDate.of(2026, 10, 16),
    )
}

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun LogScreenPreview() = LogPreviewContent()

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun LogScreenFilteredPreview() = LogPreviewContent(filters = LogFilters(types = setOf(RecordType.UPGRADE)))

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun LogScreenSearchPreview() = LogPreviewContent(filters = LogFilters(query = "wash"))

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun LogScreenNoResultsPreview() = LogPreviewContent(filters = LogFilters(query = "ceramic"))

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun LogScreenEmptyPreview() = LogPreviewContent(records = emptyList())

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun LogScreenLoadingPreview() = LogPreviewContent(records = emptyList(), isLoading = true)

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun LogScreenLoadFailedPreview() = LogPreviewContent(records = emptyList(), loadFailed = true)

@Preview(fontScale = 1.3f)
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun LogScreenLongTextPreview() = LogPreviewContent(
    PREVIEW_RECORDS.map { it.copy(totalCost = (it.totalCost ?: 0.0) * 137.25, items = listOf(MaintenanceItem("Full front and rear brake discs with ceramic pads"))) },
)
