package pl.hedrzak.awarefit.ui.progress

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.toRoute
import java.time.YearMonth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import pl.hedrzak.awarefit.appContainer
import pl.hedrzak.awarefit.data.repository.ExerciseRepository
import pl.hedrzak.awarefit.data.repository.UserRepository
import pl.hedrzak.awarefit.data.repository.WorkoutRepository
import pl.hedrzak.awarefit.domain.calc.MonthSummary
import pl.hedrzak.awarefit.domain.calc.monthSummary
import pl.hedrzak.awarefit.domain.calc.recordHistory
import pl.hedrzak.awarefit.ui.navigation.MonthSummaryRoute
import pl.hedrzak.awarefit.ui.todayFlow

class MonthSummaryViewModel(
    workouts: WorkoutRepository,
    exercises: ExerciseRepository,
    users: UserRepository,
    savedState: SavedStateHandle,
) : ViewModel() {
    private val month = YearMonth.parse(savedState.toRoute<MonthSummaryRoute>().month)

    /** Puste = jeszcze się wczytuje. */
    val summary: StateFlow<MonthSummary?> = combine(
        workouts.observeHistory(),
        exercises.observeMuscleProfile(),
        users.observeSettings().map { it.weeklyGoal }.distinctUntilChanged(),
        todayFlow(),
    ) { history, profile, weeklyGoal, today ->
        monthSummary(history, recordHistory(history), profile, month, weeklyGoal, today)
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    companion object {
        val Factory = viewModelFactory {
            initializer {
                MonthSummaryViewModel(
                    appContainer.workoutRepository,
                    appContainer.exerciseRepository,
                    appContainer.userRepository,
                    createSavedStateHandle(),
                )
            }
        }
    }
}
