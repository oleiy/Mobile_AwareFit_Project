package pl.hedrzak.awarefit.ui.history

import android.database.SQLException
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pl.hedrzak.awarefit.appContainer
import pl.hedrzak.awarefit.data.repository.WorkoutRepository
import pl.hedrzak.awarefit.domain.calc.HistoryMonth
import pl.hedrzak.awarefit.domain.calc.PeriodFilter
import pl.hedrzak.awarefit.domain.calc.filteredBy
import pl.hedrzak.awarefit.domain.calc.historyMonths
import pl.hedrzak.awarefit.ui.component.MonthOption

data class HistoryUiState(
    val isLoading: Boolean = true,
    /** Od najnowszego, już po filtrze. */
    val months: List<HistoryMonth> = emptyList(),
    /** Wszystkie miesiące z treningami; puste = historia jest pusta. */
    val monthOptions: List<MonthOption> = emptyList(),
    val filter: PeriodFilter? = null,
    val hasSaveError: Boolean = false,
)

private const val FILTER = "filter"

class HistoryViewModel(
    private val workouts: WorkoutRepository,
    private val writeScope: CoroutineScope,
    private val savedState: SavedStateHandle,
) : ViewModel() {
    /** Usuwanie, które się nie udało; „Ponów” próbuje jeszcze raz. */
    private val failedDelete = MutableStateFlow<(suspend () -> Unit)?>(null)

    val uiState: StateFlow<HistoryUiState> =
        combine(
            workouts.observeHistory().map { historyMonths(it) },
            savedState.getStateFlow<String?>(FILTER, null).map { PeriodFilter.decode(it) },
            failedDelete,
        ) { months, filter, failed ->
            HistoryUiState(
                isLoading = false,
                months = if (filter == null) months else months.mapNotNull { it.filteredBy(filter) },
                monthOptions = months.map { MonthOption(it.month, it.workouts.size) },
                filter = filter,
                hasSaveError = failed != null,
            )
        }.flowOn(Dispatchers.Default)
            // Po przerwie nie oddajemy starej listy: przewinięcie do wybranego treningu trafiłoby w nią.
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000, replayExpirationMillis = 0), HistoryUiState())

    fun onFilterChange(filter: PeriodFilter?) {
        savedState[FILTER] = filter?.encode()
    }

    fun onDelete(workoutId: Long) = delete { workouts.deleteWorkout(workoutId) }

    fun onDeleteExercise(workoutExerciseId: Long) = delete { workouts.deleteExercise(workoutExerciseId) }

    private fun delete(block: suspend () -> Unit) {
        failedDelete.value = null
        writeScope.launch {
            try {
                block()
            } catch (_: SQLException) {
                failedDelete.value = block
            }
        }
    }

    fun onSaveRetry() {
        failedDelete.value?.let(::delete)
    }

    fun onSaveErrorDismiss() {
        failedDelete.value = null
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { HistoryViewModel(appContainer.workoutRepository, appContainer.writeScope, createSavedStateHandle()) }
        }
    }
}
