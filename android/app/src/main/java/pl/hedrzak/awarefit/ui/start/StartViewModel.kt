package pl.hedrzak.awarefit.ui.start

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import pl.hedrzak.awarefit.appContainer
import pl.hedrzak.awarefit.data.repository.MeasurementRepository
import pl.hedrzak.awarefit.data.repository.PlanRepository
import pl.hedrzak.awarefit.data.repository.PlannedDay
import pl.hedrzak.awarefit.data.repository.UserRepository
import pl.hedrzak.awarefit.data.repository.WorkoutRepository
import pl.hedrzak.awarefit.domain.calc.CalendarDay
import pl.hedrzak.awarefit.domain.calc.DatedVolume
import pl.hedrzak.awarefit.domain.calc.LatestWeight
import pl.hedrzak.awarefit.domain.calc.VolumePeriod
import pl.hedrzak.awarefit.domain.calc.VolumeSeries
import pl.hedrzak.awarefit.domain.calc.datedVolumes
import pl.hedrzak.awarefit.domain.calc.daysAround
import pl.hedrzak.awarefit.domain.calc.latestWeight
import pl.hedrzak.awarefit.domain.calc.volumeSeries
import pl.hedrzak.awarefit.domain.calc.weeklyStreak
import pl.hedrzak.awarefit.domain.calc.workoutsInWeek
import pl.hedrzak.awarefit.domain.model.PlanSummary
import pl.hedrzak.awarefit.ui.todayFlow

data class StartUiState(
    val isLoading: Boolean = true,
    val today: LocalDate = LocalDate.MIN,
    /** Plan na dziś; puste = na dziś nic nie zaplanowano. */
    val plan: PlanSummary? = null,
    /** Zapisany dzisiaj trening z [shownPlan]; puste = jeszcze go nie było. */
    val doneWorkoutId: Long? = null,
    /** Najbliższy plan po dzisiejszym dniu. */
    val next: PlannedDay? = null,
    val systemNames: Map<Long, String> = emptyMap(),
    val streakWeeks: Int = 0,
    val thisWeek: Int = 0,
    val weeklyGoal: Int = 0,
    /** Dni do przewijania, z dzisiejszym w środku listy. */
    val days: List<CalendarDay> = emptyList(),
    /** Puste = nie ma jeszcze żadnego pomiaru wagi. */
    val weight: LatestWeight? = null,
    /** Puste = nie ma jeszcze żadnego treningu. */
    val volume: VolumeSeries? = null,
) {
    /** W dzień bez planu karta proponuje najbliższy. */
    val shownPlan: PlanSummary? get() = plan ?: next?.plan
}

private const val PERIOD = "period"

/** Cztery tygodnie wstecz i dwa naprzód; starsze dni pokazuje kalendarz w Progresie. */
private const val DAYS_BEFORE = 28
private const val DAYS_AFTER = 14

class StartViewModel(
    plans: PlanRepository,
    workouts: WorkoutRepository,
    measurements: MeasurementRepository,
    users: UserRepository,
    private val savedState: SavedStateHandle,
) : ViewModel() {
    val uiState: StateFlow<StartUiState> = combine(
        plans.observeOverview(),
        workouts.observeHistory().map { list -> History(datedVolumes(list), list.map { it.planId to it.id }) },
        measurements.observeHistory().map { latestWeight(it) },
        users.observeSettings().map { it.weeklyGoal }.distinctUntilChanged(),
        combine(savedState.getStateFlow(PERIOD, VolumePeriod.WEEKS_8.name), todayFlow(), ::Pair),
    ) { overview, history, weight, weeklyGoal, (period, today) ->
        val plan = overview.planFor(today.dayOfWeek.value)
        val next = overview.nextPlanAfter(today)
        val dates = history.volumes.map { it.date }
        StartUiState(
            isLoading = false,
            today = today,
            plan = plan,
            doneWorkoutId = (plan ?: next?.plan)?.let { history.workoutOf(it.id, today) },
            next = next,
            systemNames = overview.systems.associate { it.id to it.name },
            streakWeeks = weeklyStreak(dates, today),
            thisWeek = workoutsInWeek(dates, today),
            weeklyGoal = weeklyGoal,
            days = daysAround(dates, today, DAYS_BEFORE, DAYS_AFTER),
            weight = weight,
            volume = if (dates.isEmpty()) null else volumeSeries(history.volumes, VolumePeriod.valueOf(period), today),
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StartUiState())

    fun onPeriodSelected(period: VolumePeriod) {
        savedState[PERIOD] = period.name
    }

    /** Obie listy mają tę samą kolejność treningów. */
    private class History(val volumes: List<DatedVolume>, private val plans: List<Pair<Long?, Long>>) {
        fun workoutOf(planId: Long, day: LocalDate): Long? =
            plans.indices.firstOrNull { plans[it].first == planId && volumes[it].date == day }?.let { plans[it].second }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = appContainer
                StartViewModel(
                    container.planRepository,
                    container.workoutRepository,
                    container.measurementRepository,
                    container.userRepository,
                    createSavedStateHandle(),
                )
            }
        }
    }
}
