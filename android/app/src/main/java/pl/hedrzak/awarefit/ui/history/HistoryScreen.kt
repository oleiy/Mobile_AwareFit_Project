package pl.hedrzak.awarefit.ui.history

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.calc.HistoryMonth
import pl.hedrzak.awarefit.ui.component.AwareButton
import pl.hedrzak.awarefit.ui.component.EmptyState
import pl.hedrzak.awarefit.ui.component.IconLabel
import pl.hedrzak.awarefit.ui.component.MonthHeaderWithBars
import pl.hedrzak.awarefit.ui.component.NoFilterResults
import pl.hedrzak.awarefit.ui.component.PeriodFilterBar
import pl.hedrzak.awarefit.ui.component.SaveErrorEffect
import pl.hedrzak.awarefit.ui.component.ScrolledEffect
import pl.hedrzak.awarefit.ui.format.formatNumber
import pl.hedrzak.awarefit.ui.workout.WorkoutEditActions

/** Zakładka Historia: zapisane treningi od najnowszego, pogrupowane miesiącami (H1–H5, H9–H11). */
@Composable
fun HistoryScreen(
    /** Przejście do zakładki Trening, gdzie wybiera się plan albo pusty trening. */
    onStartClick: () -> Unit,
    snackbar: SnackbarHostState,
    editActions: WorkoutEditActions,
    onScrolledChange: (Boolean) -> Unit,
    /** Trening wskazany w kalendarzu Progresu; lista przewija się do niego raz i go rozwija. */
    focusedWorkoutId: Long? = null,
    onFocused: () -> Unit = {},
    viewModel: HistoryViewModel = viewModel(factory = HistoryViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SaveErrorEffect(state.hasSaveError, snackbar, viewModel::onSaveRetry, viewModel::onSaveErrorDismiss)
    // Przed wyjściem z funkcji, żeby pozycja listy przetrwała ponowne wczytanie.
    val list = rememberLazyListState()
    val emptyScroll = rememberScrollState()
    ScrolledEffect(onScrolledChange) {
        when {
            state.isLoading || state.months.isNotEmpty() -> list.firstVisibleItemIndex > 0 || list.firstVisibleItemScrollOffset > 0
            // Listy wtedy nie ma, a jej dawna pozycja zostaje w pamięci.
            else -> emptyScroll.value > 0
        }
    }
    var seenId by rememberSaveable { mutableLongStateOf(Long.MAX_VALUE) }
    var seenFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var expandedIds by rememberSaveable { mutableStateOf(emptySet<Long>()) }
    if (state.isLoading) return
    if (state.monthOptions.isEmpty()) {
        EmptyState(
            icon = R.drawable.ic_nav_history,
            title = stringResource(R.string.history_empty_title),
            body = stringResource(R.string.history_empty_body),
            scrollState = emptyScroll,
            action = {
                AwareButton(onStartClick) { IconLabel(R.drawable.ic_play, stringResource(R.string.history_empty_start)) }
            },
        )
        // Pierwszy zapisany trening też ma być „nowy”.
        SideEffect { seenId = 0 }
        return
    }
    val newestId = state.months.maxOfOrNull { month -> month.workouts.maxOf { it.workout.id } } ?: 0
    // Jeden efekt: wybrany w kalendarzu trening ma pierwszeństwo przed skokiem do najnowszego.
    val filter = state.filter?.encode()
    LaunchedEffect(newestId, focusedWorkoutId, filter) {
        if (focusedWorkoutId != null) {
            // Każdy miesiąc to nagłówek i po nim jego treningi.
            val rows = state.months.flatMap { month -> listOf(null) + month.workouts.map { it.workout.id } }
            val index = rows.indexOf(focusedWorkoutId)
            if (index >= 0) {
                expandedIds += focusedWorkoutId
                list.scrollToItem(index)
                seenId = newestId
                seenFilter = filter
                onFocused()
            } else if (state.filter != null) {
                // Filtr ukrywa trening wybrany w kalendarzu.
                viewModel.onFilterChange(null)
            }
        } else {
            // Lista trzyma się widocznego wiersza, więc nowy trening pojawiłby się nad ekranem.
            // Po zmianie filtra to inna lista, więc też zaczyna się od góry.
            if (newestId > seenId || filter != seenFilter) list.scrollToItem(0)
            seenId = newestId
            seenFilter = filter
        }
    }
    Column(Modifier.fillMaxSize()) {
        PeriodFilterBar(
            filter = state.filter,
            months = state.monthOptions,
            countText = { pluralStringResource(R.plurals.workout_count, it, it) },
            onChange = viewModel::onFilterChange,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp),
        )
        if (state.months.isEmpty()) {
            NoFilterResults(R.string.history_no_results_title) { viewModel.onFilterChange(null) }
            return@Column
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            state = list,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
        ) {
            state.months.forEach { month ->
                item(key = month.month.toString()) {
                    MonthHeaderWithBars(
                        month.month,
                        monthText(month),
                        // Na liście najnowszy jest pierwszy, a na słupkach ostatni.
                        month.workouts.asReversed().map { it.volumeKg },
                        Modifier.padding(top = 12.dp, bottom = 12.dp),
                    )
                }
                items(month.workouts, key = { it.workout.id }) { item ->
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    val id = item.workout.id
                    val isExpanded = id in expandedIds
                    WorkoutRow(
                        item,
                        state.groups,
                        isExpanded = isExpanded,
                        onToggle = {
                            if (isExpanded) {
                                // Zwijana od dołu długi trening uciekłby nad ekran, więc wracamy na jej początek.
                                val row = list.layoutInfo.visibleItemsInfo.find { it.key == id }
                                if (row != null && row.offset < 0) list.requestScrollToItem(row.index)
                                expandedIds -= id
                            } else {
                                expandedIds += id
                            }
                        },
                        actions = WorkoutActions(
                            onEdit = { editActions.onEdit(id) },
                            onAddExercise = { editActions.onAddExercise(id) },
                            onDelete = { viewModel.onDelete(id) },
                            onEditSets = { editActions.onEditSets(id, it) },
                            onSwap = { exercise, isSimilar -> editActions.onSwap(id, exercise, isSimilar) },
                            onDeleteExercise = viewModel::onDeleteExercise,
                        ),
                    )
                }
            }
        }
    }
}

/** „5 treningów, 43 367 kg”; bez kilogramów, gdy w miesiącu ich nie było. */
@Composable
private fun monthText(month: HistoryMonth): String {
    val count = month.workouts.size
    return listOfNotNull(
        pluralStringResource(R.plurals.workout_count, count, count),
        if (month.volumeKg > 0) stringResource(R.string.value_kg, formatNumber(month.volumeKg, maxDecimals = 0)) else null,
    ).joinToString()
}
