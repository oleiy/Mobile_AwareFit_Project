package pl.hedrzak.awarefit.ui.progress

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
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
import pl.hedrzak.awarefit.domain.calc.CalendarMonth
import pl.hedrzak.awarefit.domain.calc.DatedVolume
import pl.hedrzak.awarefit.domain.calc.HistoryWorkout
import pl.hedrzak.awarefit.domain.calc.VolumePeriod
import pl.hedrzak.awarefit.domain.calc.VolumeSeries
import pl.hedrzak.awarefit.domain.calc.calendarMonth
import pl.hedrzak.awarefit.domain.calc.datedVolumes
import pl.hedrzak.awarefit.domain.calc.historyMonths
import pl.hedrzak.awarefit.domain.calc.recordHistory
import pl.hedrzak.awarefit.domain.calc.trainedBalance
import pl.hedrzak.awarefit.domain.calc.volumeSeries
import pl.hedrzak.awarefit.domain.model.PersonalRecord
import pl.hedrzak.awarefit.domain.model.TrainedBalance
import pl.hedrzak.awarefit.domain.model.Workout
import pl.hedrzak.awarefit.ui.todayFlow

data class ProgressUiState(
    val isLoading: Boolean = true,
    val hasWorkouts: Boolean = false,
    val volume: VolumeSeries? = null,
    val calendar: CalendarMonth? = null,
    /** Treningi dnia otwartego w kalendarzu; puste = arkusz zamknięty. */
    val dayWorkouts: List<HistoryWorkout> = emptyList(),
    /** Od najnowszego, tylko kilka. */
    val recentRecords: List<PersonalRecord> = emptyList(),
    val weekBalance: TrainedBalance = TrainedBalance(),
)

private const val RECENT_RECORDS = 4
internal const val WEEK_DAYS = 7
private const val PERIOD = "period"
private const val MONTH = "month"
private const val DAY = "day"
private const val NO_DAY = Long.MIN_VALUE

/** Okres, miesiąc i otwarty dzień przeżywają obrót i zmianę zakładki. */
class ProgressViewModel(
    workouts: WorkoutRepository,
    exercises: ExerciseRepository,
    private val savedState: SavedStateHandle,
) : ViewModel() {
    private val choice = combine(
        savedState.getStateFlow(PERIOD, VolumePeriod.WEEKS_8.name),
        savedState.getStateFlow<String?>(MONTH, null),
        savedState.getStateFlow(DAY, NO_DAY),
    ) { period, month, day ->
        Triple(VolumePeriod.valueOf(period), month?.let(YearMonth::parse), day)
    }

    /** Liczone raz po zmianie historii, nie przy każdym dotknięciu. */
    private val history = workouts.observeHistory().map { list ->
        Computed(
            list = list,
            workouts = historyMonths(list).flatMap { it.workouts },
            volumes = datedVolumes(list),
            records = recordHistory(list),
        )
    }

    val uiState: StateFlow<ProgressUiState> =
        combine(history, exercises.observeMuscleProfile(), todayFlow(), choice) {
                computed, profile, today, (period, chosenMonth, day) ->
            val zone = ZoneId.systemDefault()
            fun dateOf(time: Long) = Instant.ofEpochMilli(time).atZone(zone).toLocalDate()
            val month = chosenMonth ?: YearMonth.from(today)
            val dates = computed.volumes.map { it.date }
            ProgressUiState(
                isLoading = false,
                hasWorkouts = computed.list.isNotEmpty(),
                volume = volumeSeries(computed.volumes, period, today),
                calendar = calendarMonth(dates, computed.records.map { dateOf(it.startedAt) }, month, today),
                dayWorkouts = if (day == NO_DAY) {
                    emptyList()
                } else {
                    computed.workouts.filter { dateOf(it.workout.startedAt).toEpochDay() == day }
                        .sortedBy { it.workout.startedAt }
                },
                recentRecords = computed.records.take(RECENT_RECORDS),
                weekBalance = trainedBalance(computed.list, profile, WEEK_DAYS, today),
            )
        }.flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProgressUiState())

    fun onPeriodSelected(period: VolumePeriod) {
        savedState[PERIOD] = period.name
    }

    fun onMonthSelected(month: YearMonth) {
        savedState[MONTH] = month.toString()
    }

    fun onDaySelected(date: LocalDate) {
        savedState[DAY] = date.toEpochDay()
    }

    fun onDayDismiss() {
        savedState[DAY] = NO_DAY
    }

    private class Computed(
        val list: List<Workout>,
        val workouts: List<HistoryWorkout>,
        val volumes: List<DatedVolume>,
        val records: List<PersonalRecord>,
    )

    companion object {
        val Factory = viewModelFactory {
            initializer {
                ProgressViewModel(
                    appContainer.workoutRepository,
                    appContainer.exerciseRepository,
                    createSavedStateHandle(),
                )
            }
        }
    }
}
