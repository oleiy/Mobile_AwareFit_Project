package pl.hedrzak.awarefit.domain.model

import java.io.Serializable
import pl.hedrzak.awarefit.domain.calc.DEFAULT_REST_SECONDS
import pl.hedrzak.awarefit.domain.calc.setHint

/** Wartość wpisywana w tabeli serii. */
enum class SetField { WEIGHT, LOAD, REPS, TIME, DISTANCE, RIR }

/** Tryb zapisu serii; numery są takie jak w tabeli `log_type`. Kolejność pól to kolejność kolumn. */
enum class LogType(val id: Long, val fields: List<SetField>) {
    WEIGHT_REPS(1, listOf(SetField.WEIGHT, SetField.REPS)),
    REPS(2, listOf(SetField.REPS)),
    TIME(3, listOf(SetField.TIME)),
    DISTANCE_WEIGHT(4, listOf(SetField.DISTANCE, SetField.WEIGHT)),
    LOAD_REPS(5, listOf(SetField.LOAD, SetField.REPS)),
    TIME_WEIGHT(6, listOf(SetField.TIME, SetField.WEIGHT)),
    DISTANCE_TIME(7, listOf(SetField.DISTANCE, SetField.TIME)),
    ;

    /** Bieg liczymy w kilometrach, a spacer z ciężarem w metrach. */
    val isDistanceInKm: Boolean get() = this == DISTANCE_TIME

    companion object {
        fun of(id: Long): LogType = entries.first { it.id == id }
    }
}

data class SetValues(
    /** W trybie [LogType.LOAD_REPS]: dodatkowy ciężar. */
    val weightKg: Double? = null,
    val assistKg: Double? = null,
    val reps: Int? = null,
    val durationSeconds: Int? = null,
    val distanceM: Int? = null,
    val rir: Int? = null,
) : Serializable

/** Serie w edytorze zapisują się w stanie ekranu, stąd [Serializable]. */
data class WorkoutSet(
    val id: Long,
    val isDone: Boolean,
    val values: SetValues,
    /** Seria o tym samym numerze z ostatniego treningu z tym ćwiczeniem. */
    val previous: SetValues? = null,
    /** Kopia celu z planu; puste = seria bez celu. */
    val target: PlanSet? = null,
) : Serializable {
    /** To, co ✓ wpisze w puste pola. */
    val hint: SetValues? get() = setHint(previous, target)
}

data class WorkoutExercise(
    val id: Long,
    val exerciseId: Long,
    val name: String,
    val logType: LogType,
    val sets: List<WorkoutSet>,
    val isCardio: Boolean = false,
    /** Partie główne; cardio ich nie ma. */
    val groupNames: List<String> = emptyList(),
    /** Puste = ćwiczenie nie ma rysunku. */
    val imagePath: String? = null,
    val restSeconds: Int = DEFAULT_REST_SECONDS,
    /** Liczba serii w planie, niezależna od serii usuniętych i dodanych w treningu; 0 = ćwiczenie spoza planu. */
    val plannedSetCount: Int = 0,
    val note: String? = null,
    /** Pominięte w trwającym treningu; zatwierdzone serie zostają (W-9). */
    val isSkipped: Boolean = false,
) : Serializable {
    /** Kolumny tabeli serii. Przy cardio nie pytamy o powtórzenia w zapasie. */
    val setFields: List<SetField> get() = if (isCardio) logType.fields else logType.fields + SetField.RIR

    val doneSets: List<WorkoutSet> get() = sets.filter { it.isDone }
    val targets: List<PlanSet> get() = sets.mapNotNull { it.target }
    val isCompleted: Boolean get() = !isSkipped && sets.isNotEmpty() && sets.all { it.isDone }

    /** Czeka na wykonanie: ani ukończone, ani pominięte. */
    val isWaiting: Boolean get() = !isSkipped && !isCompleted
}

/** Zapisany trening; ma tylko zatwierdzone serie. */
data class Workout(
    val id: Long,
    val title: String,
    /** Kopie nazw z chwili startu; bez nazwy planu to pusty trening. */
    val planName: String?,
    val systemName: String?,
    val note: String?,
    val startedAt: Long,
    val durationSeconds: Long,
    val exercises: List<WorkoutExercise>,
    /** Z ostatniego pomiaru przed treningiem; potrzebna w trybie [LogType.LOAD_REPS]. */
    val bodyWeightKg: Double?,
    /** Puste = pusty trening albo plan już usunięto. */
    val planId: Long? = null,
) {
    val setCount: Int get() = exercises.sumOf { it.sets.size }
}

/** Przerwa między seriami. Odlicza do [endsAt] albo stoi z [leftSeconds]; zakończona ma [endsAt] w przeszłości. */
data class Rest(
    /** Ćwiczenie w treningu, po którego serii ruszyła przerwa. */
    val workoutExerciseId: Long?,
    val totalSeconds: Int,
    val endsAt: Long?,
    val leftSeconds: Int? = null,
) {
    val isPaused: Boolean get() = endsAt == null
}

/** Trwający trening. */
data class ActiveSession(
    val workoutId: Long,
    val title: String?,
    /** Kopie nazw z chwili startu; bez nazwy planu to pusty trening. */
    val planName: String? = null,
    val systemName: String? = null,
    val note: String? = null,
    val startedAt: Long,
    /** Czas naliczony do ostatniego wstrzymania. */
    val durationSeconds: Long,
    /** Puste = stoper wstrzymany. */
    val runningSince: Long?,
    val exercises: List<WorkoutExercise>,
    /** Z ostatniego pomiaru przed treningiem; potrzebna w trybie [LogType.LOAD_REPS]. */
    val bodyWeightKg: Double?,
    val rest: Rest? = null,
    /** Rekordy pobite dotąd w tym treningu. */
    val records: List<PersonalRecord> = emptyList(),
) {
    /** Numer pierwszego ćwiczenia do zrobienia, a gdy takiego nie ma, ostatniego; 0 = brak ćwiczeń. */
    val currentExerciseNumber: Int
        get() = exercises.indexOfFirst { it.isWaiting }.let { if (it < 0) exercises.size else it + 1 }

    val isFromPlan: Boolean get() = planName != null
    val completedExerciseCount: Int get() = exercises.count { it.isCompleted }

    /** Następne ćwiczenie do zrobienia po podanym, a gdy dalej takiego nie ma, pierwsze ominięte wcześniej. */
    fun nextUnfinishedExercise(afterId: Long): WorkoutExercise? {
        val index = exercises.indexOfFirst { it.id == afterId }
        return exercises.drop(index + 1).find { it.isWaiting } ?: exercises.find { it.isWaiting }
    }

    val doneSetCount: Int get() = exercises.sumOf { it.doneSets.size }
    val pendingSetCount: Int get() = exercises.sumOf { it.sets.size } - doneSetCount
}
