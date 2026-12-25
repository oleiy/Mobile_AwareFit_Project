package pl.hedrzak.awarefit.ui.component

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.calc.PeriodFilter
import pl.hedrzak.awarefit.ui.format.DateInputError
import pl.hedrzak.awarefit.ui.format.RangeInput
import pl.hedrzak.awarefit.ui.format.formatDateInput
import pl.hedrzak.awarefit.ui.format.formatDateRange
import pl.hedrzak.awarefit.ui.format.formatMonth
import pl.hedrzak.awarefit.ui.format.formatShortMonth
import pl.hedrzak.awarefit.ui.format.parseRangeInput

/** Wybrany filtr jest szerszy, żeby zmieściły się daty. */
private const val SELECTED_WEIGHT = 1.5f

/** Miesiąc na liście wyboru i to, co w nim jest („5 treningów”). */
data class MonthOption(val month: YearMonth, val count: Int)

/**
 * Filtr miesiąca albo zakresu dat nad listą (H6–H8, H12). Wybór jednego zastępuje drugi,
 * a ✕ pojawia się tylko przy włączonym filtrze.
 */
@Composable
fun PeriodFilterBar(
    filter: PeriodFilter?,
    /** Miesiące, w których coś jest, od najnowszego. */
    months: List<MonthOption>,
    countText: @Composable (Int) -> String,
    onChange: (PeriodFilter?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isMonthOpen by rememberSaveable { mutableStateOf(false) }
    var isRangeOpen by rememberSaveable { mutableStateOf(false) }
    val monthButton = @Composable { width: Modifier ->
        FilterButton(
            text = (filter as? PeriodFilter.Month)?.let { formatShortMonth(it.month) } ?: stringResource(R.string.filter_month),
            isSelected = filter is PeriodFilter.Month,
            onClick = { isMonthOpen = true },
            modifier = width,
        )
    }
    val rangeButton = @Composable { width: Modifier ->
        FilterButton(
            text = (filter as? PeriodFilter.Range)?.let { formatDateRange(it.from, it.to) } ?: stringResource(R.string.filter_range),
            isSelected = filter is PeriodFilter.Range,
            onClick = { isRangeOpen = true },
            modifier = width,
        )
    }
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        // Przy dużym tekście nazwy nie mieszczą się obok siebie.
        if (LocalDensity.current.fontScale >= 1.3f) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                monthButton(Modifier.fillMaxWidth())
                rangeButton(Modifier.fillMaxWidth())
            }
        } else {
            monthButton(Modifier.weight(if (filter is PeriodFilter.Month) SELECTED_WEIGHT else 1f))
            rangeButton(Modifier.weight(if (filter is PeriodFilter.Range) SELECTED_WEIGHT else 1f))
        }
        if (filter != null) {
            IconButton({ onChange(null) }) {
                Icon(painterResource(R.drawable.ic_close), stringResource(R.string.filter_clear))
            }
        }
    }
    if (isMonthOpen) {
        MonthSheet(
            selected = (filter as? PeriodFilter.Month)?.month,
            months = months,
            countText = countText,
            onSelect = { month ->
                isMonthOpen = false
                onChange(month?.let { PeriodFilter.Month(it) })
            },
            onDismiss = { isMonthOpen = false },
        )
    }
    if (isRangeOpen) {
        RangeDialog(
            filter = filter,
            firstYear = months.lastOrNull()?.month?.year ?: LocalDate.now().year,
            onSave = { from, to ->
                isRangeOpen = false
                onChange(PeriodFilter.Range(from, to))
            },
            onDismiss = { isRangeOpen = false },
        )
    }
}

/** Lista po filtrze jest pusta (H12). */
@Composable
fun NoFilterResults(@StringRes title: Int, isScrollable: Boolean = true, onClear: () -> Unit) {
    EmptyState(
        icon = R.drawable.ic_calendar,
        title = stringResource(title),
        body = stringResource(R.string.filter_no_results_body),
        modifier = Modifier.fillMaxWidth(),
        isScrollable = isScrollable,
        action = { FilledTonalButton(onClear) { Text(stringResource(R.string.exercises_clear_filters)) } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MonthSheet(
    selected: YearMonth?,
    months: List<MonthOption>,
    countText: @Composable (Int) -> String,
    onSelect: (YearMonth?) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        SheetHeader(stringResource(R.string.filter_month), onDismiss)
        LazyColumn(Modifier.selectableGroup().padding(bottom = 16.dp)) {
            item(key = "all") { MonthRow(stringResource(R.string.filter_all_months), null, selected == null) { onSelect(null) } }
            items(months, key = { it.month.toString() }) { option ->
                MonthRow(formatMonth(option.month), countText(option.count), option.month == selected) { onSelect(option.month) }
            }
        }
    }
}

@Composable
private fun MonthRow(title: String, subtitle: String?, isSelected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .selectable(isSelected, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(isSelected, onClick = null)
        Column {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/**
 * Standardowy wybór zakresu Material 3 na pełnym ekranie; jeden dotknięty dzień to zakres jednodniowy.
 * Wpisywanie dat ma pola aplikacji, bo wbudowane w kalendarz wyglądają inaczej niż w pozostałych formularzach.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RangeDialog(filter: PeriodFilter?, firstYear: Int, onSave: (LocalDate, LocalDate) -> Unit, onDismiss: () -> Unit) {
    val today = remember { LocalDate.now() }
    val state = rememberDateRangePickerState(
        initialSelectedStartDateMillis = filter?.from?.toPickerMillis(),
        initialSelectedEndDateMillis = filter?.to?.coerceAtMost(today)?.toPickerMillis(),
        initialDisplayedMonthMillis = (filter?.from ?: today).toPickerMillis(),
        yearRange = firstYear..today.year,
        selectableDates = remember(today) {
            object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = !utcTimeMillis.toPickerDate().isAfter(today)
            }
        },
    )
    var isTyping by rememberSaveable { mutableStateOf(false) }
    var fromText by rememberSaveable { mutableStateOf("") }
    var toText by rememberSaveable { mutableStateOf("") }
    val input = parseRangeInput(fromText, toText, firstYear, today)
    val from = if (isTyping) input.from else state.selectedStartDateMillis?.toPickerDate()
    val to = if (isTyping) input.to else state.selectedEndDateMillis?.toPickerDate() ?: from

    // Przełączenie przenosi wybrane daty, więc nie trzeba podawać ich drugi raz.
    fun onModeToggle() {
        if (isTyping) {
            state.setSelection(from?.toPickerMillis(), to?.toPickerMillis())
            from?.let { state.displayedMonthMillis = it.withDayOfMonth(1).toPickerMillis() }
        } else {
            fromText = from?.let(::formatDateInput).orEmpty()
            toText = to?.let(::formatDateInput).orEmpty()
        }
        isTyping = !isTyping
    }

    Dialog(onDismiss, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        dialogWindow()
        AwareScaffold(
            topBar = {
                AwareTopBar(
                    title = stringResource(R.string.filter_range),
                    navigationIcon = {
                        IconButton(onDismiss) { Icon(painterResource(R.drawable.ic_close), stringResource(R.string.action_close)) }
                    },
                    actions = {
                        TextButton(
                            onClick = { if (from != null && to != null) onSave(from, to) },
                            enabled = from != null && to != null,
                        ) { Text(stringResource(R.string.filter_apply)) }
                    },
                )
            },
        ) { padding ->
            Column(Modifier.padding(padding)) {
                RangeHeadline(from, to, isTyping, ::onModeToggle)
                if (isTyping) {
                    RangeFields(fromText, toText, input, firstYear, onFromChange = { fromText = it }, onToChange = { toText = it })
                } else {
                    DateRangePicker(
                        state = state,
                        title = null,
                        headline = null,
                        showModeToggle = false,
                        // Na pełnym ekranie tło ekranu, nie okna; na nim widać też pasek zakresu.
                        colors = DatePickerDefaults.colors(containerColor = Color.Transparent),
                    )
                }
            }
        }
    }
}

/** Wybrany zakres i przełącznik między kalendarzem a wpisywaniem. */
@Composable
private fun RangeHeadline(from: LocalDate?, to: LocalDate?, isTyping: Boolean, onModeToggle: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            if (from == null || to == null) stringResource(R.string.filter_range_hint) else formatDateRange(from, to),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.weight(1f),
        )
        IconButton(onModeToggle) {
            Icon(
                painterResource(if (isTyping) R.drawable.ic_calendar else R.drawable.ic_edit),
                stringResource(if (isTyping) R.string.filter_range_pick else R.string.filter_range_type),
            )
        }
    }
}

@Composable
private fun RangeFields(
    fromText: String,
    toText: String,
    input: RangeInput,
    firstYear: Int,
    onFromChange: (String) -> Unit,
    onToChange: (String) -> Unit,
) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    FieldRow(
        Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        listOf(
            {
                DateField(
                    fromText,
                    onFromChange,
                    stringResource(R.string.filter_range_from),
                    input.fromError?.text(firstYear),
                    isLast = false,
                    it.focusRequester(focus),
                )
            },
            {
                DateField(
                    toText,
                    onToChange,
                    stringResource(R.string.filter_range_to),
                    input.toError?.text(firstYear),
                    isLast = true,
                    it,
                )
            },
        ),
    )
}

@Composable
private fun DateInputError.text(firstYear: Int): String = when (this) {
    DateInputError.INVALID -> stringResource(R.string.date_error_invalid)
    DateInputError.FUTURE -> stringResource(R.string.date_error_future)
    DateInputError.TOO_EARLY -> stringResource(R.string.date_error_early, firstYear)
    DateInputError.BEFORE_START -> stringResource(R.string.date_error_order)
}

// Kalendarz Material 3 liczy dni w UTC, niezależnie od strefy telefonu.
internal fun LocalDate.toPickerMillis(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

internal fun Long.toPickerDate(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()
