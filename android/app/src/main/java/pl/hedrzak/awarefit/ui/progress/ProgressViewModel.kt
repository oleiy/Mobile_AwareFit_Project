package pl.hedrzak.awarefit.ui.progress

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import pl.hedrzak.awarefit.appContainer
import pl.hedrzak.awarefit.data.repository.ExerciseRepository
import pl.hedrzak.awarefit.data.repository.WorkoutRepository
import pl.hedrzak.awarefit.domain.calc.recordHistory
import pl.hedrzak.awarefit.domain.calc.trainedBalance
import pl.hedrzak.awarefit.domain.model.PersonalRecord
import pl.hedrzak.awarefit.domain.model.TrainedBalance
import pl.hedrzak.awarefit.ui.todayFlow

data class ProgressUiState(
    val isLoading: Boolean = true,
    val hasWorkouts: Boolean = false,
    /** Od najnowszego, tylko kilka. */
    val recentRecords: List<PersonalRecord> = emptyList(),
    val weekBalance: TrainedBalance = TrainedBalance(),
)

private const val RECENT_RECORDS = 4
internal const val WEEK_DAYS = 7

class ProgressViewModel(workouts: WorkoutRepository, exercises: ExerciseRepository) : ViewModel() {
    val uiState: StateFlow<ProgressUiState> =
        combine(workouts.observeHistory(), exercises.observeMuscleProfile(), todayFlow()) { history, profile, today ->
            ProgressUiState(
                isLoading = false,
                hasWorkouts = history.isNotEmpty(),
                recentRecords = recordHistory(history).take(RECENT_RECORDS),
                weekBalance = trainedBalance(history, profile, WEEK_DAYS, today),
            )
        }.flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProgressUiState())

    companion object {
        val Factory = viewModelFactory {
            initializer { ProgressViewModel(appContainer.workoutRepository, appContainer.exerciseRepository) }
        }
    }
}
