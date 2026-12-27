package pl.hedrzak.awarefit.ui.history

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import pl.hedrzak.awarefit.appContainer
import pl.hedrzak.awarefit.data.repository.ExerciseRepository
import pl.hedrzak.awarefit.data.repository.WorkoutRepository
import pl.hedrzak.awarefit.domain.calc.HistoryMonth
import pl.hedrzak.awarefit.domain.calc.PeriodFilter
import pl.hedrzak.awarefit.domain.calc.filteredBy
import pl.hedrzak.awarefit.domain.calc.historyMonths
import pl.hedrzak.awarefit.domain.model.MuscleGroup
import pl.hedrzak.awarefit.ui.RetryableWrite
import pl.hedrzak.awarefit.ui.component.MonthOption

data class HistoryUiState(
    val isLoading: Boolean = true,
    /** Od najnowszego, już po filtrze. */
    val months: List<HistoryMonth> = emptyList(),
    /** Wszystkie miesiące z treningami; puste = historia jest pusta. */
    val monthOptions: List<MonthOption> = emptyList(),
    val filter: PeriodFilter? = null,
    /** Wszystkie partie, do zaznaczania na sylwetce. */
    val groups: List<MuscleGroup> = emptyList(),
    val hasSaveError: Boolean = false,
)

private const val FILTER = "filter"

class HistoryViewModel(
    private val workouts: WorkoutRepository,
    exercises: ExerciseRepository,
    writeScope: CoroutineScope,
    private val savedState: SavedStateHandle,
) : ViewModel() {
    private val writes = RetryableWrite(writeScope)

    val uiState: StateFlow<HistoryUiState> =
        combine(
            workouts.observeHistory().map { historyMonths(it) },
            exercises.observeMuscleGroups(),
            savedState.getStateFlow<String?>(FILTER, null).map { PeriodFilter.decode(it) },
            writes.hasFailed,
        ) { months, groups, filter, hasFailed ->
            HistoryUiState(
                isLoading = false,
                months = if (filter == null) months else months.mapNotNull { it.filteredBy(filter) },
                monthOptions = months.map { MonthOption(it.month, it.workouts.size) },
                filter = filter,
                groups = groups,
                hasSaveError = hasFailed,
            )
        }.flowOn(Dispatchers.Default)
            // Po przerwie nie oddajemy starej listy: przewinięcie do wybranego treningu trafiłoby w nią.
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000, replayExpirationMillis = 0), HistoryUiState())

    fun onFilterChange(filter: PeriodFilter?) {
        savedState[FILTER] = filter?.encode()
    }

    fun onDelete(workoutId: Long) = writes.run { workouts.deleteWorkout(workoutId) }

    fun onDeleteExercise(workoutExerciseId: Long) = writes.run { workouts.deleteExercise(workoutExerciseId) }

    fun onSaveRetry() = writes.retry()

    fun onSaveErrorDismiss() = writes.dismiss()

    companion object {
        val Factory = viewModelFactory {
            initializer {
                HistoryViewModel(
                    appContainer.workoutRepository,
                    appContainer.exerciseRepository,
                    appContainer.writeScope,
                    createSavedStateHandle(),
                )
            }
        }
    }
}
