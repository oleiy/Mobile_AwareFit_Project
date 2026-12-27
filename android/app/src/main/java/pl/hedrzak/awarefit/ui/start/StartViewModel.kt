package pl.hedrzak.awarefit.ui.start

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import java.time.LocalDate
import kotlin.random.Random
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
import pl.hedrzak.awarefit.data.repository.MeasurementRepository
import pl.hedrzak.awarefit.data.repository.PlanRepository
import pl.hedrzak.awarefit.data.repository.PlannedDay
import pl.hedrzak.awarefit.data.repository.SessionRepository
import pl.hedrzak.awarefit.data.repository.UserRepository
import pl.hedrzak.awarefit.data.repository.WorkoutRepository
import pl.hedrzak.awarefit.domain.calc.CalendarDay
import pl.hedrzak.awarefit.domain.calc.DayPart
import pl.hedrzak.awarefit.domain.calc.MetricTrend
import pl.hedrzak.awarefit.domain.calc.VolumePeriod
import pl.hedrzak.awarefit.domain.calc.VolumeSeries
import pl.hedrzak.awarefit.domain.calc.byExercise
import pl.hedrzak.awarefit.domain.calc.datedVolumes
import pl.hedrzak.awarefit.domain.calc.daysAround
import pl.hedrzak.awarefit.domain.calc.greetingTopic
import pl.hedrzak.awarefit.domain.calc.recentWeight
import pl.hedrzak.awarefit.domain.calc.recordHistory
import pl.hedrzak.awarefit.domain.calc.trainingDates
import pl.hedrzak.awarefit.domain.calc.volumeSeries
import pl.hedrzak.awarefit.domain.calc.weeklyStreak
import pl.hedrzak.awarefit.domain.calc.workoutsInWeek
import pl.hedrzak.awarefit.domain.model.ActiveSession
import pl.hedrzak.awarefit.domain.model.MuscleGroup
import pl.hedrzak.awarefit.domain.model.PersonalRecord
import pl.hedrzak.awarefit.domain.model.PlanSummary
import pl.hedrzak.awarefit.domain.model.Workout
import pl.hedrzak.awarefit.ui.dayPartFlow
import pl.hedrzak.awarefit.ui.todayFlow

/** Trening, który właśnie trwa. */
data class OngoingWorkout(
    /** Puste = trening jeszcze bez nazwy. */
    val title: String?,
    val isFromPlan: Boolean,
    val isPaused: Boolean,
    val completedCount: Int,
    val exerciseCount: Int,
    val doneSetCount: Int,
    /** Partie główne ćwiczeń, z powtórkami. */
    val groupNames: List<String>,
)

/** Najważniejszy rekord ćwiczenia z jednego treningu; pozostałe są na ekranie wszystkich rekordów. */
data class RecentRecord(val record: PersonalRecord, val imagePath: String?)

data class StartUiState(
    val isLoading: Boolean = true,
    val today: LocalDate = LocalDate.MIN,
    val greeting: Greeting = Greeting(),
    /** Puste = żaden trening nie trwa. */
    val ongoing: OngoingWorkout? = null,
    /** Plan na dziś; puste = na dziś nic nie zaplanowano. */
    val plan: PlanSummary? = null,
    /** Zapisany dzisiaj trening z [shownPlan]; puste = jeszcze go nie było. */
    val doneWorkoutId: Long? = null,
    /** Najbliższy plan po dzisiejszym dniu. */
    val next: PlannedDay? = null,
    /** Wszystkie partie, do zaznaczania na sylwetce. */
    val groups: List<MuscleGroup> = emptyList(),
    val streakWeeks: Int = 0,
    val thisWeek: Int = 0,
    val weeklyGoal: Int = 0,
    /** Dni do przewijania, z dzisiejszym w środku listy. */
    val days: List<CalendarDay> = emptyList(),
    /** Objętość ostatnich tygodni; puste = nie ma jeszcze żadnego treningu. */
    val volume: VolumeSeries? = null,
    /** Puste = nie ma jeszcze żadnego pomiaru wagi. */
    val weight: MetricTrend? = null,
    /** Od najnowszego, tylko kilka. */
    val records: List<RecentRecord> = emptyList(),
) {
    /** W dzień bez planu karta proponuje najbliższy. */
    val shownPlan: PlanSummary? get() = plan ?: next?.plan
}

/** Cztery tygodnie wstecz i dwa naprzód; starsze dni pokazuje kalendarz w Progresie. */
private const val DAYS_BEFORE = 28
private const val DAYS_AFTER = 14

/** Resztę pokazuje „Wszystkie”. */
private const val RECENT_RECORDS = 3

/** Więcej niż wersji każdego tekstu powitania. */
private const val GREETING_PICKS = 1000

class StartViewModel(
    plans: PlanRepository,
    workouts: WorkoutRepository,
    measurements: MeasurementRepository,
    users: UserRepository,
    sessions: SessionRepository,
    exercises: ExerciseRepository,
) : ViewModel() {
    /** Osobno, żeby zatwierdzenie serii w trwającym treningu nie liczyło od nowa całej historii. */
    private val training = combine(
        workouts.observeHistory(),
        exercises.observeMuscleProfile(),
        todayFlow(),
    ) { list, profile, today ->
        Training(
            today = today,
            dates = trainingDates(list),
            plans = list.map { it.planId to it.id },
            volume = if (list.isEmpty()) null else volumeSeries(datedVolumes(list), VolumePeriod.WEEKS_8, today),
            records = recentRecords(list),
            groups = profile.groups,
        )
    }

    private val person = combine(
        users.observeCurrentUser().map { it?.firstName ?: it?.username }.distinctUntilChanged(),
        users.observeSettings().map { it.weeklyGoal }.distinctUntilChanged(),
        dayPartFlow(),
        ::Person,
    )

    /** Losowane raz na otwarcie aplikacji, żeby tekst nie zmieniał się przy obrocie i powrocie na Start. */
    private val greetingPick = Random.nextInt(GREETING_PICKS)

    val uiState: StateFlow<StartUiState> = combine(
        plans.observeOverview(),
        training,
        measurements.observeHistory(),
        person,
        sessions.observeSession().map { it?.toOngoing() }.distinctUntilChanged(),
    ) { overview, training, measured, person, ongoing ->
        val today = training.today
        val dates = training.dates
        val plan = overview.planFor(today.dayOfWeek.value)
        val next = overview.nextPlanAfter(today)
        val doneWorkoutId = (plan ?: next?.plan)?.let { training.workoutOf(it.id, today) }
        StartUiState(
            isLoading = false,
            today = today,
            greeting = Greeting(
                name = person.name,
                dayPart = person.dayPart,
                topic = greetingTopic(
                    isOngoing = ongoing != null,
                    isPlanDone = doneWorkoutId != null,
                    hasPlanToday = plan != null,
                    hasNextPlan = next != null,
                    trainedToday = today in dates,
                ),
                // Następnego dnia inny tekst, nawet gdy aplikacja cały czas działa.
                pick = greetingPick + today.dayOfYear,
            ),
            ongoing = ongoing,
            plan = plan,
            doneWorkoutId = doneWorkoutId,
            next = next,
            groups = training.groups,
            streakWeeks = weeklyStreak(dates, today),
            thisWeek = workoutsInWeek(dates, today),
            weeklyGoal = person.weeklyGoal,
            days = daysAround(dates, today, DAYS_BEFORE, DAYS_AFTER),
            volume = training.volume,
            weight = recentWeight(measured, today),
            records = training.records,
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StartUiState())

    private fun recentRecords(list: List<Workout>): List<RecentRecord> {
        val images = list.flatMap { it.exercises }.associate { it.exerciseId to it.imagePath }
        return recordHistory(list).byExercise().take(RECENT_RECORDS).map { it.first() }
            .map { RecentRecord(it, images[it.exerciseId]) }
    }

    private fun ActiveSession.toOngoing() = OngoingWorkout(
        title = title,
        isFromPlan = isFromPlan,
        isPaused = runningSince == null,
        completedCount = completedExerciseCount,
        exerciseCount = exercises.size,
        doneSetCount = doneSetCount,
        groupNames = exercises.flatMap { it.groupNames },
    )

    private class Person(val name: String?, val weeklyGoal: Int, val dayPart: DayPart)

    /** Obie listy mają tę samą kolejność treningów. */
    private class Training(
        val today: LocalDate,
        val dates: List<LocalDate>,
        private val plans: List<Pair<Long?, Long>>,
        val volume: VolumeSeries?,
        val records: List<RecentRecord>,
        val groups: List<MuscleGroup>,
    ) {
        fun workoutOf(planId: Long, day: LocalDate): Long? =
            plans.indices.firstOrNull { plans[it].first == planId && dates[it] == day }?.let { plans[it].second }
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
                    container.sessionRepository,
                    container.exerciseRepository,
                )
            }
        }
    }
}
