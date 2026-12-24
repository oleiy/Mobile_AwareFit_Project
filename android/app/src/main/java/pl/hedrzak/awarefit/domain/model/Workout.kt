package pl.hedrzak.awarefit.domain.model

import pl.hedrzak.awarefit.domain.calc.DEFAULT_REST_SECONDS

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
)

data class WorkoutSet(
    val id: Long,
    val isDone: Boolean,
    val values: SetValues,
    /** Seria o tym samym numerze z ostatniego treningu z tym ćwiczeniem. */
    val previous: SetValues? = null,
)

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
) {
    /** Kolumny tabeli serii. Przy cardio nie pytamy o powtórzenia w zapasie. */
    val setFields: List<SetField> get() = if (isCardio) logType.fields else logType.fields + SetField.RIR

    val doneSets: List<WorkoutSet> get() = sets.filter { it.isDone }
    val isCompleted: Boolean get() = sets.isNotEmpty() && sets.all { it.isDone }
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
    val startedAt: Long,
    /** Czas naliczony do ostatniego wstrzymania. */
    val durationSeconds: Long,
    /** Puste = stoper wstrzymany. */
    val runningSince: Long?,
    val exercises: List<WorkoutExercise>,
    /** Z ostatniego pomiaru przed treningiem; potrzebna w trybie [LogType.LOAD_REPS]. */
    val bodyWeightKg: Double?,
    val rest: Rest? = null,
) {
    /** Numer pierwszego nieukończonego ćwiczenia, a gdy wszystkie są gotowe, ostatniego; 0 = brak ćwiczeń. */
    val currentExerciseNumber: Int
        get() = exercises.indexOfFirst { !it.isCompleted }.let { if (it < 0) exercises.size else it + 1 }

    val doneSetCount: Int get() = exercises.sumOf { it.doneSets.size }
    val pendingSetCount: Int get() = exercises.sumOf { it.sets.size } - doneSetCount
}
