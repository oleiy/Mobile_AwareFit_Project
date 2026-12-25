package pl.hedrzak.awarefit.ui.start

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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import pl.hedrzak.awarefit.appContainer
import pl.hedrzak.awarefit.data.repository.PlanRepository
import pl.hedrzak.awarefit.data.repository.WorkoutRepository
import pl.hedrzak.awarefit.domain.calc.CalendarDay
import pl.hedrzak.awarefit.domain.calc.VolumePeriod
import pl.hedrzak.awarefit.domain.calc.VolumeSeries
import pl.hedrzak.awarefit.domain.calc.datedVolumes
import pl.hedrzak.awarefit.domain.calc.daysAround
import pl.hedrzak.awarefit.domain.calc.volumeSeries
import pl.hedrzak.awarefit.domain.calc.weeklyStreak
import pl.hedrzak.awarefit.domain.calc.workoutsInWeek
import pl.hedrzak.awarefit.domain.model.PlanSummary
import pl.hedrzak.awarefit.ui.todayFlow

data class StartUiState(
    val isLoading: Boolean = true,
    /** Plan na dziś; puste = na dziś nic nie zaplanowano. */
    val plan: PlanSummary? = null,
    /** Puste = plan bez systemu. */
    val systemName: String? = null,
    val streakWeeks: Int = 0,
    val thisWeek: Int = 0,
    /** Dni do przewijania, z dzisiejszym w środku listy. */
    val days: List<CalendarDay> = emptyList(),
    /** Puste = nie ma jeszcze żadnego treningu. */
    val volume: VolumeSeries? = null,
)

private const val PERIOD = "period"

/** Cztery tygodnie wstecz i dwa naprzód; starsze dni pokazuje kalendarz w Progresie. */
private const val DAYS_BEFORE = 28
private const val DAYS_AFTER = 14

class StartViewModel(
    plans: PlanRepository,
    workouts: WorkoutRepository,
    private val savedState: SavedStateHandle,
) : ViewModel() {
    val uiState: StateFlow<StartUiState> = combine(
        plans.observeOverview(),
        workouts.observeHistory().map { datedVolumes(it) },
        savedState.getStateFlow(PERIOD, VolumePeriod.WEEKS_8.name),
        todayFlow(),
    ) { overview, volumes, period, today ->
        val plan = overview.planFor(today.dayOfWeek.value)
        val dates = volumes.map { it.date }
        StartUiState(
            isLoading = false,
            plan = plan,
            systemName = overview.systems.find { it.id == plan?.systemId }?.name,
            streakWeeks = weeklyStreak(dates, today),
            thisWeek = workoutsInWeek(dates, today),
            days = daysAround(dates, today, DAYS_BEFORE, DAYS_AFTER),
            volume = if (volumes.isEmpty()) null else volumeSeries(volumes, VolumePeriod.valueOf(period), today),
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StartUiState())

    fun onPeriodSelected(period: VolumePeriod) {
        savedState[PERIOD] = period.name
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                StartViewModel(appContainer.planRepository, appContainer.workoutRepository, createSavedStateHandle())
            }
        }
    }
}
