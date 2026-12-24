package com.almudier.mygarage.core.presentation.components.input

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.almudier.mygarage.core.presentation.R
import com.almudier.mygarage.core.presentation.components.buttons.GarageButton
import com.almudier.mygarage.core.presentation.components.buttons.GarageButtonSize
import com.almudier.mygarage.core.presentation.components.buttons.GarageButtonStyle
import com.almudier.mygarage.core.presentation.components.buttons.GarageIconButton
import com.almudier.mygarage.core.presentation.components.icons.GarageIcons
import com.almudier.mygarage.core.presentation.components.overlay.GarageBottomSheet
import com.almudier.mygarage.core.presentation.motion.GarageMotion
import com.almudier.mygarage.core.presentation.preview.GarageThemeWrapper
import com.almudier.mygarage.core.presentation.preview.ThemePreviews
import com.almudier.mygarage.core.presentation.theme.GarageDesignTheme
import com.almudier.mygarage.core.presentation.theme.OnSurface
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

private const val DAYS_IN_WEEK = 7
private const val YEAR_COLUMNS = 4
private const val YEARS_BACK = 60
private const val YEARS_AHEAD = 10

private val DAY_HEIGHT = 46.dp
private val MONTH_TITLE = DateTimeFormatter.ofPattern("LLLL yyyy", Locale.ENGLISH)
private val DAY_DESCRIPTION = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH)

/**
 * A sheet to pick a day, opened on the month of [selected] (today's when null). Tapping the month's
 * name shows the years, for dates far back. Show it conditionally, like [GarageBottomSheet].
 */
@Composable
fun GarageDateSheet(selected: LocalDate?, onPick: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    GarageBottomSheet(onDismissRequest = onDismiss, title = { Text(stringResource(R.string.date_sheet_title)) }) {
        DateSheetContent(selected, onPick, onDismiss, Modifier.weight(1f, fill = false))
    }
}

@Composable
private fun DateSheetContent(
    selected: LocalDate?,
    onPick: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    startWithYears: Boolean = false,
) {
    val today = remember { LocalDate.now() }
    var picked by remember { mutableStateOf(selected ?: today) }
    var month by remember { mutableStateOf(YearMonth.from(picked)) }
    var choosingYear by remember { mutableStateOf(startWithYears) }

    Column(modifier.verticalScroll(rememberScrollState())) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 52.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            GarageIconButton(GarageIcons.ChevronLeft, stringResource(R.string.date_previous_month), onClick = { month = month.minusMonths(1) }, enabled = !choosingYear)
            Box(
                Modifier
                    .heightIn(min = 48.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClickLabel = stringResource(R.string.date_choose_year)) { choosingYear = !choosingYear }
                    .padding(horizontal = GarageDesignTheme.spacing.nr),
                contentAlignment = Alignment.Center,
            ) { Text(month.format(MONTH_TITLE), style = GarageDesignTheme.typography.h3) }
            GarageIconButton(GarageIcons.ChevronRight, stringResource(R.string.date_next_month), onClick = { month = month.plusMonths(1) }, enabled = !choosingYear)
        }
        if (choosingYear) {
            Years(month.year, today.year) {
                month = month.withYear(it)
                choosingYear = false
            }
        } else {
            Month(month, picked, onPick = { picked = it })
        }
        Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GarageButton(
                stringResource(R.string.common_cancel), onClick = onDismiss,
                Modifier.weight(1f), style = GarageButtonStyle.SECONDARY, size = GarageButtonSize.SHEET,
            )
            GarageButton(stringResource(R.string.date_confirm), onClick = { onPick(picked) }, Modifier.weight(1f), size = GarageButtonSize.SHEET)
        }
    }
}

@Composable
private fun Month(month: YearMonth, picked: LocalDate, onPick: (LocalDate) -> Unit) {
    val firstDay = remember { WeekFields.of(Locale.getDefault()).firstDayOfWeek }
    // The sheet only ever grows: if it also shrank, the arrows would move away under the finger.
    val weeks = weeksOf(month, firstDay).size
    var tallest by remember { mutableStateOf(weeks) }
    if (weeks > tallest) tallest = weeks
    val height by animateDpAsState(DAY_HEIGHT * tallest, GarageMotion.standard(), label = "monthHeight")
    val towardsEnd = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1 else 1

    Row(Modifier.fillMaxWidth().padding(top = GarageDesignTheme.spacing.xxs).clearAndSetSemantics {}) {
        repeat(DAYS_IN_WEEK) { index ->
            Box(Modifier.weight(1f).height(DAY_HEIGHT), contentAlignment = Alignment.Center) {
                Text(shortName(firstDay.plus(index.toLong())), style = GarageDesignTheme.typography.caption, maxLines = 1)
            }
        }
    }
    AnimatedContent(
        month,
        Modifier.fillMaxWidth().height(height),
        transitionSpec = {
            val side = if (targetState > initialState) towardsEnd else -towardsEnd
            (slideInHorizontally(GarageMotion.standard()) { side * it / 6 } + fadeIn(GarageMotion.standard())) togetherWith
                (slideOutHorizontally(GarageMotion.quick()) { -side * it / 6 } + fadeOut(GarageMotion.quick()))
        },
        label = "month",
    ) { shown ->
        Column {
            weeksOf(shown, firstDay).forEach { week ->
                Row(Modifier.fillMaxWidth()) {
                    week.forEach { day ->
                        Box(Modifier.weight(1f).height(DAY_HEIGHT), contentAlignment = Alignment.Center) {
                            if (day != null) Day(day, selected = day == picked, onClick = { onPick(day) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Day(day: LocalDate, selected: Boolean, onClick: () -> Unit) {
    val colors = GarageDesignTheme.colors
    val fill by animateColorAsState(if (selected) colors.primary else colors.primary.copy(alpha = 0f), GarageMotion.quick(), label = "dayFill")
    val content by animateColorAsState(if (selected) colors.onPrimary else colors.text, GarageMotion.quick(), label = "dayContent")

    Box(
        Modifier
            .size(DAY_HEIGHT)
            .clip(CircleShape)
            .drawBehind { drawRect(fill) }
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = day.format(DAY_DESCRIPTION) },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            day.dayOfMonth.toString(),
            style = GarageDesignTheme.typography.bodyLarge.copy(color = content, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal),
            maxLines = 1,
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}

@Composable
private fun Years(selected: Int, thisYear: Int, onPick: (Int) -> Unit) {
    val colors = GarageDesignTheme.colors
    val years = remember(thisYear) { (thisYear - YEARS_BACK..thisYear + YEARS_AHEAD).toList() }
    val grid = rememberLazyGridState(initialFirstVisibleItemIndex = (years.indexOf(selected) - 2 * YEAR_COLUMNS).coerceAtLeast(0))

    LazyVerticalGrid(
        GridCells.Fixed(YEAR_COLUMNS),
        Modifier.fillMaxWidth().padding(top = GarageDesignTheme.spacing.xxs).height(DAY_HEIGHT * (DAYS_IN_WEEK - 1)),
        state = grid,
    ) {
        items(years, key = { it }) { year ->
            Box(
                Modifier
                    .padding(horizontal = GarageDesignTheme.spacing.xxs, vertical = 3.dp)
                    .heightIn(min = 48.dp)
                    .clip(CircleShape)
                    .background(if (year == selected) colors.primary else colors.surface)
                    .selectable(selected = year == selected, role = Role.RadioButton, onClick = { onPick(year) }),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    year.toString(),
                    style = GarageDesignTheme.typography.bodyLarge.copy(color = if (year == selected) colors.onPrimary else colors.text),
                )
            }
        }
    }
}

private fun shortName(day: DayOfWeek) = day.getDisplayName(TextStyle.SHORT, Locale.ENGLISH).take(2)

/** The days of [month] in rows of seven, with null for the cells before its first and after its last day. */
private fun weeksOf(month: YearMonth, firstDay: DayOfWeek): List<List<LocalDate?>> {
    val before = Math.floorMod(month.atDay(1).dayOfWeek.value - firstDay.value, DAYS_IN_WEEK)
    val cells = List<LocalDate?>(before) { null } + (1..month.lengthOfMonth()).map(month::atDay)
    return cells.chunked(DAYS_IN_WEEK) { week -> List(DAYS_IN_WEEK) { week.getOrNull(it) } }
}

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun GarageDateSheetPreview() {
    OnSurface {
        Column(Modifier.background(GarageDesignTheme.colors.surface).padding(16.dp)) {
            DateSheetContent(LocalDate.of(2026, 10, 16), onPick = {}, onDismiss = {})
        }
    }
}

@ThemePreviews
@PreviewWrapper(wrapper = GarageThemeWrapper::class)
@Composable
private fun GarageDateSheetYearsPreview() {
    OnSurface {
        Column(Modifier.background(GarageDesignTheme.colors.surface).padding(16.dp)) {
            DateSheetContent(LocalDate.of(2026, 10, 16), onPick = {}, onDismiss = {}, startWithYears = true)
        }
    }
}
