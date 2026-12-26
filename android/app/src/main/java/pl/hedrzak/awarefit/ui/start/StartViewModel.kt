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
import pl.hedrzak.awarefit.domain.calc.LatestWeight
import pl.hedrzak.awarefit.domain.calc.daysAround
import pl.hedrzak.awarefit.domain.calc.greetingTopic
import pl.hedrzak.awarefit.domain.calc.latestWeight
import pl.hedrzak.awarefit.domain.calc.trainedBalance
import pl.hedrzak.awarefit.domain.calc.trainingDates
import pl.hedrzak.awarefit.domain.calc.weeklyStreak
import pl.hedrzak.awarefit.domain.calc.workoutsInWeek
import pl.hedrzak.awarefit.domain.model.ActiveSession
import pl.hedrzak.awarefit.domain.model.PlanSummary
import pl.hedrzak.awarefit.domain.model.TrainedBalance
import pl.hedrzak.awarefit.ui.dayPartFlow
import pl.hedrzak.awarefit.ui.progress.WEEK_DAYS
import pl.hedrzak.awarefit.ui.todayFlow

/** Trening, który właśnie trwa. */
data class OngoingWorkout(
    /** Puste = trening jeszcze bez nazwy. */
    val title: String?,
    val isPaused: Boolean,
    val completedCount: Int,
    val exerciseCount: Int,
    val doneSetCount: Int,
)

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
    val systemNames: Map<Long, String> = emptyMap(),
    val streakWeeks: Int = 0,
    val thisWeek: Int = 0,
    val weeklyGoal: Int = 0,
    /** Dni do przewijania, z dzisiejszym w środku listy. */
    val days: List<CalendarDay> = emptyList(),
    /** Puste = nie ma jeszcze żadnego pomiaru wagi. */
    val weight: LatestWeight? = null,
    val hasWorkouts: Boolean = false,
    /** Serie na partie z ostatnich 7 dni. */
    val balance: TrainedBalance = TrainedBalance(),
) {
    /** W dzień bez planu karta proponuje najbliższy. */
    val shownPlan: PlanSummary? get() = plan ?: next?.plan
}

/** Cztery tygodnie wstecz i dwa naprzód; starsze dni pokazuje kalendarz w Progresie. */
private const val DAYS_BEFORE = 28
private const val DAYS_AFTER = 14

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
            balance = trainedBalance(list, profile, WEEK_DAYS, today),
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
        measurements.observeHistory().map { latestWeight(it) },
        person,
        sessions.observeSession().map { it?.toOngoing() }.distinctUntilChanged(),
    ) { overview, training, weight, person, ongoing ->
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
            systemNames = overview.systems.associate { it.id to it.name },
            streakWeeks = weeklyStreak(dates, today),
            thisWeek = workoutsInWeek(dates, today),
            weeklyGoal = person.weeklyGoal,
            days = daysAround(dates, today, DAYS_BEFORE, DAYS_AFTER),
            weight = weight,
            hasWorkouts = dates.isNotEmpty(),
            balance = training.balance,
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StartUiState())

    private fun ActiveSession.toOngoing() = OngoingWorkout(
        title = title,
        isPaused = runningSince == null,
        completedCount = completedExerciseCount,
        exerciseCount = exercises.size,
        doneSetCount = doneSetCount,
    )

    private class Person(val name: String?, val weeklyGoal: Int, val dayPart: DayPart)

    /** Obie listy mają tę samą kolejność treningów. */
    private class Training(
        val today: LocalDate,
        val dates: List<LocalDate>,
        private val plans: List<Pair<Long?, Long>>,
        val balance: TrainedBalance,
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
