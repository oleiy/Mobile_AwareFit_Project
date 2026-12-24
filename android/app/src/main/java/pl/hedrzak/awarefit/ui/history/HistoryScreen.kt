package pl.hedrzak.awarefit.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import pl.hedrzak.awarefit.ui.component.MonthHeader
import pl.hedrzak.awarefit.ui.component.SaveErrorEffect
import pl.hedrzak.awarefit.ui.format.formatNumber

/** Zakładka Historia: zapisane treningi od najnowszego, pogrupowane miesiącami (H1–H5, H9–H11). */
@Composable
fun HistoryScreen(
    /** Przejście do zakładki Trening, gdzie wybiera się plan albo pusty trening. */
    onStartClick: () -> Unit,
    snackbar: SnackbarHostState,
    viewModel: HistoryViewModel = viewModel(factory = HistoryViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SaveErrorEffect(state.hasSaveError, snackbar, viewModel::onSaveRetry, viewModel::onSaveErrorDismiss)
    if (state.isLoading) return
    if (state.months.isEmpty()) {
        EmptyState(
            icon = R.drawable.ic_nav_history,
            title = stringResource(R.string.history_empty_title),
            body = stringResource(R.string.history_empty_body),
            action = {
                AwareButton(onStartClick) { IconLabel(R.drawable.ic_play, stringResource(R.string.history_empty_start)) }
            },
        )
        return
    }
    val list = rememberLazyListState()
    // Lista trzyma się widocznego wiersza, więc nowy trening pojawiłby się nad ekranem.
    val newestId = state.months.maxOf { month -> month.workouts.maxOf { it.workout.id } }
    var seenId by rememberSaveable { mutableLongStateOf(newestId) }
    LaunchedEffect(newestId) {
        if (newestId > seenId) list.scrollToItem(0)
        seenId = newestId
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        state = list,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        state.months.forEach { month ->
            item(key = month.month.toString()) { MonthHeader(month.month, monthText(month)) }
            items(month.workouts, key = { it.workout.id }) { item ->
                WorkoutCard(item, onDelete = { viewModel.onDelete(item.workout.id) })
            }
        }
    }
}

/** „5 treningów · 43 367 kg”; bez kilogramów, gdy w miesiącu ich nie było. */
@Composable
private fun monthText(month: HistoryMonth): String {
    val count = month.workouts.size
    return listOfNotNull(
        pluralStringResource(R.plurals.workout_count, count, count),
        if (month.volumeKg > 0) stringResource(R.string.value_kg, formatNumber(month.volumeKg, maxDecimals = 0)) else null,
    ).joinToString(" · ")
}
