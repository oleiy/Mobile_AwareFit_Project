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
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import pl.hedrzak.awarefit.appContainer
import pl.hedrzak.awarefit.data.repository.ExerciseRepository
import pl.hedrzak.awarefit.data.repository.MeasurementRepository
import pl.hedrzak.awarefit.data.repository.UserRepository
import pl.hedrzak.awarefit.data.repository.WorkoutRepository
import pl.hedrzak.awarefit.domain.calc.CalendarMonth
import pl.hedrzak.awarefit.domain.calc.DatedVolume
import pl.hedrzak.awarefit.domain.calc.ExerciseProgress
import pl.hedrzak.awarefit.domain.calc.HistoryWorkout
import pl.hedrzak.awarefit.domain.calc.MetricTrend
import pl.hedrzak.awarefit.domain.calc.TrendPeriod
import pl.hedrzak.awarefit.domain.calc.VolumePeriod
import pl.hedrzak.awarefit.domain.calc.VolumeSeries
import pl.hedrzak.awarefit.domain.calc.byExercise
import pl.hedrzak.awarefit.domain.calc.calendarMonth
import pl.hedrzak.awarefit.domain.calc.datedVolumes
import pl.hedrzak.awarefit.domain.calc.exerciseHistory
import pl.hedrzak.awarefit.domain.calc.exerciseProgress
import pl.hedrzak.awarefit.domain.calc.historyMonths
import pl.hedrzak.awarefit.domain.calc.measurementTrends
import pl.hedrzak.awarefit.domain.calc.mostTrainedExerciseId
import pl.hedrzak.awarefit.domain.calc.recordHistory
import pl.hedrzak.awarefit.domain.calc.trainedBalance
import pl.hedrzak.awarefit.domain.calc.volumeSeries
import pl.hedrzak.awarefit.domain.model.LogType
import pl.hedrzak.awarefit.domain.model.PersonalRecord
import pl.hedrzak.awarefit.domain.model.TrainedBalance
import pl.hedrzak.awarefit.domain.model.Workout
import pl.hedrzak.awarefit.ui.todayFlow

/** Ćwiczenie na karcie postępu. */
data class ChartedExercise(
    val id: Long,
    val name: String,
    val logType: LogType,
    val isCardio: Boolean,
    val muscles: List<String>,
    val imagePath: String?,
    /** Puste = brak treningów z tym ćwiczeniem. */
    val progress: List<ExerciseProgress>,
)

data class ProgressUiState(
    val isLoading: Boolean = true,
    val hasWorkouts: Boolean = false,
    val volume: VolumeSeries? = null,
    val calendar: CalendarMonth? = null,
    val weeklyGoal: Int = 0,
    /** Treningi dnia otwartego w kalendarzu; puste = arkusz zamknięty. */
    val dayWorkouts: List<HistoryWorkout> = emptyList(),
    val exercise: ChartedExercise? = null,
    /** Od najnowszego, tylko kilka; rekordy jednego ćwiczenia z treningu razem. */
    val recentRecords: List<List<PersonalRecord>> = emptyList(),
    val weekBalance: TrainedBalance = TrainedBalance(),
)

/** Karta pomiarów. [hasMeasurements] dotyczy wagi i obwodów z całej historii, nie tylko z okresu. */
data class BodyChanges(val period: TrendPeriod, val hasMeasurements: Boolean, val trends: List<MetricTrend>)

private const val RECENT_RECORDS = 3
internal const val WEEK_DAYS = 7
private const val PERIOD = "period"
private const val MONTH = "month"
private const val DAY = "day"
private const val EXERCISE = "exercise"
private const val TREND_PERIOD = "trendPeriod"
private const val NO_DAY = Long.MIN_VALUE

/** Okresy, miesiąc, otwarty dzień i wybrane ćwiczenie przeżywają obrót i zmianę zakładki. */
class ProgressViewModel(
    workouts: WorkoutRepository,
    exercises: ExerciseRepository,
    users: UserRepository,
    measurements: MeasurementRepository,
    private val savedState: SavedStateHandle,
) : ViewModel() {
    private val choice = combine(
        savedState.getStateFlow(PERIOD, VolumePeriod.WEEKS_8.name),
        savedState.getStateFlow<String?>(MONTH, null),
        savedState.getStateFlow(DAY, NO_DAY),
        users.observeSettings(),
    ) { period, month, day, settings ->
        Choice(VolumePeriod.valueOf(period), month?.let(YearMonth::parse), day, settings.weeklyGoal)
    }

    /** Liczone raz po zmianie historii, nie przy każdym dotknięciu. */
    private val history = workouts.observeHistory().map { list ->
        val records = recordHistory(list)
        Computed(
            list = list,
            workouts = historyMonths(list, allRecords = records).flatMap { it.workouts },
            volumes = datedVolumes(list),
            records = records,
        )
    }.flowOn(Dispatchers.Default).shareIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), replay = 1)

    /** Bez wyboru to ćwiczenie z największą liczbą treningów, bo jego wykres mówi najwięcej. */
    private val exercise = combine(history, savedState.getStateFlow<Long?>(EXERCISE, null)) { computed, chosenId ->
        val details = chosenId?.let { exercises.getDetails(it) }
            ?: mostTrainedExerciseId(computed.list)?.let { exercises.getDetails(it) }
            ?: return@combine null
        ChartedExercise(
            id = details.id,
            name = details.name,
            logType = details.logType,
            isCardio = details.isCardio,
            muscles = details.primaryMuscles,
            imagePath = details.imagePaths.firstOrNull(),
            progress = exerciseProgress(
                exerciseHistory(details.id, computed.list, allRecords = computed.records).flatMap { it.performances },
            ),
        )
    }

    val uiState: StateFlow<ProgressUiState> =
        combine(history, exercises.observeMuscleProfile(), todayFlow(), choice, exercise) {
                computed, profile, today, (period, chosenMonth, day, weeklyGoal), exercise ->
            val zone = ZoneId.systemDefault()
            fun dateOf(time: Long) = Instant.ofEpochMilli(time).atZone(zone).toLocalDate()
            val month = chosenMonth ?: YearMonth.from(today)
            val dates = computed.volumes.map { it.date }
            ProgressUiState(
                isLoading = false,
                hasWorkouts = computed.list.isNotEmpty(),
                volume = volumeSeries(computed.volumes, period, today),
                calendar = calendarMonth(dates, computed.records.map { dateOf(it.startedAt) }, month, today),
                weeklyGoal = weeklyGoal,
                dayWorkouts = if (day == NO_DAY) {
                    emptyList()
                } else {
                    computed.workouts.filter { dateOf(it.workout.startedAt).toEpochDay() == day }
                        .sortedBy { it.workout.startedAt }
                },
                exercise = exercise,
                recentRecords = computed.records.byExercise().take(RECENT_RECORDS),
                weekBalance = trainedBalance(computed.list, profile, WEEK_DAYS, today),
            )
        }.flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProgressUiState())

    /** Puste = jeszcze się wczytuje. */
    val bodyChanges: StateFlow<BodyChanges?> = combine(
        measurements.observeHistory(),
        savedState.getStateFlow(TREND_PERIOD, TrendPeriod.MONTHS_3.name),
        todayFlow(),
    ) { entries, name, today ->
        val period = TrendPeriod.valueOf(name)
        BodyChanges(
            period = period,
            hasMeasurements = measurementTrends(entries, TrendPeriod.ALL, today).isNotEmpty(),
            trends = measurementTrends(entries, period, today),
        )
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun onTrendPeriodSelected(period: TrendPeriod) {
        savedState[TREND_PERIOD] = period.name
    }

    fun onPeriodSelected(period: VolumePeriod) {
        savedState[PERIOD] = period.name
    }

    /** Pasek dni na Starcie pokazuje dziś, więc strzałka z niego też prowadzi do bieżącego miesiąca. */
    fun onCurrentMonthRequested() = onMonthSelected(YearMonth.now())

    fun onMonthSelected(month: YearMonth) {
        savedState[MONTH] = month.toString()
    }

    fun onDaySelected(date: LocalDate) {
        savedState[DAY] = date.toEpochDay()
    }

    fun onDayDismiss() {
        savedState[DAY] = NO_DAY
    }

    fun onExerciseSelected(id: Long) {
        savedState[EXERCISE] = id
    }

    private data class Choice(val period: VolumePeriod, val month: YearMonth?, val day: Long, val weeklyGoal: Int)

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
                    appContainer.userRepository,
                    appContainer.measurementRepository,
                    createSavedStateHandle(),
                )
            }
        }
    }
}
