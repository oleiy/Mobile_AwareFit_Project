package pl.hedrzak.awarefit.ui.progress

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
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
import pl.hedrzak.awarefit.domain.calc.trainedBalance
import pl.hedrzak.awarefit.domain.model.TrainedBalance
import pl.hedrzak.awarefit.ui.todayFlow

data class ShareUiState(
    val isLoading: Boolean = true,
    val days: Int = WEEK_DAYS,
    val balance: TrainedBalance = TrainedBalance(),
)

private const val DAYS = "days"

class ShareViewModel(
    workouts: WorkoutRepository,
    exercises: ExerciseRepository,
    private val savedState: SavedStateHandle,
) : ViewModel() {
    val uiState: StateFlow<ShareUiState> = combine(
        workouts.observeHistory(),
        exercises.observeMuscleProfile(),
        todayFlow(),
        savedState.getStateFlow(DAYS, WEEK_DAYS),
    ) { history, profile, today, days ->
        ShareUiState(isLoading = false, days = days, balance = trainedBalance(history, profile, days, today))
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ShareUiState())

    fun onDaysSelected(days: Int) {
        savedState[DAYS] = days
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                ShareViewModel(appContainer.workoutRepository, appContainer.exerciseRepository, createSavedStateHandle())
            }
        }
    }
}
