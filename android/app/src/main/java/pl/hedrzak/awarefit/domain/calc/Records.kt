package pl.hedrzak.awarefit.domain.calc

import kotlin.math.exp
import kotlin.math.roundToLong
import pl.hedrzak.awarefit.domain.model.LogType
import pl.hedrzak.awarefit.domain.model.PersonalRecord
import pl.hedrzak.awarefit.domain.model.RecordType
import pl.hedrzak.awarefit.domain.model.SetValues
import pl.hedrzak.awarefit.domain.model.Workout
import pl.hedrzak.awarefit.domain.model.WorkoutExercise

/** Ponad tyle powtórzeń wzór na 1RM przestaje być wiarygodny. */
private const val MAX_1RM_REPS = 10

/** Mniejsza różnica to błąd zaokrąglenia, a nie rekord. */
private const val TOLERANCE = 0.001

/** Szacowane 1RM ze wzoru Wathena, do 0,1 kg; puste = serii nie da się przeliczyć. */
fun oneRepMax(weightKg: Double?, reps: Int?): Double? {
    if (weightKg == null || weightKg <= 0 || reps == null || reps !in 1..MAX_1RM_REPS) return null
    // Dla jednego powtórzenia wzór zawyża wynik, a ciężar jest znany.
    if (reps == 1) return weightKg
    val value = 100 * weightKg / (48.8 + 53.8 * exp(-0.075 * reps))
    return (value * 10).roundToLong() / 10.0
}

/** Wynik serii w podanym rodzaju rekordu; puste = ten tryb albo ta seria go nie ma. */
fun recordValue(logType: LogType, type: RecordType, values: SetValues): Double? {
    val hasNoLoad = (values.weightKg ?: 0.0) == 0.0 && (values.assistKg ?: 0.0) == 0.0
    val value = when (type) {
        RecordType.WEIGHT -> values.weightKg.takeIf {
            when (logType) {
                LogType.WEIGHT_REPS, LogType.LOAD_REPS -> (values.reps ?: 0) > 0
                LogType.DISTANCE_WEIGHT, LogType.TIME_WEIGHT -> true
                LogType.REPS, LogType.TIME, LogType.DISTANCE_TIME -> false
            }
        }
        RecordType.ONE_REP_MAX ->
            if (logType == LogType.WEIGHT_REPS) oneRepMax(values.weightKg, values.reps) else null
        RecordType.VOLUME ->
            if (logType == LogType.WEIGHT_REPS) setVolumeKg(logType, values, bodyWeightKg = null) else null
        RecordType.REPS -> values.reps?.toDouble()
            // Z ciężarem albo asystą liczba powtórzeń nie jest porównywalna.
            .takeIf { logType == LogType.REPS || logType == LogType.LOAD_REPS && hasNoLoad }
        RecordType.TIME -> values.durationSeconds?.toDouble()
            .takeIf { logType == LogType.TIME || logType == LogType.TIME_WEIGHT }
        RecordType.DISTANCE -> values.distanceM?.toDouble()
            .takeIf { logType == LogType.DISTANCE_WEIGHT || logType == LogType.DISTANCE_TIME }
    }
    return value?.takeIf { it > 0 }
}

/** Najlepszy wynik i chwila, w której padł; przy remisie wygrywa wcześniejszy. */
data class BestResult(val value: Double, val startedAt: Long)

typealias Bests = Map<RecordType, Double>

/** Najlepsze wyniki z podanych serii jednego ćwiczenia. */
fun bestsOf(logType: LogType, sets: List<SetValues>): Bests = buildMap {
    RecordType.entries.forEach { type ->
        sets.mapNotNull { recordValue(logType, type, it) }.maxOrNull()?.let { put(type, it) }
    }
}

/**
 * Rekordy jednego treningu, najwyżej jeden każdego rodzaju na ćwiczenie. Rodzaj bez wcześniejszego
 * wyniku w [previous] nie daje rekordu, bo pierwsze wykonanie to dopiero punkt odniesienia (W-5).
 */
fun workoutRecords(
    workoutId: Long,
    startedAt: Long,
    exercises: List<WorkoutExercise>,
    previous: Map<Long, Bests>,
): List<PersonalRecord> =
    // To samo ćwiczenie może wystąpić w treningu kilka razy.
    exercises.groupBy { it.exerciseId }.flatMap { (exerciseId, occurrences) ->
        val exercise = occurrences.first()
        val sets = occurrences.flatMap { it.doneSets }
        val bests = previous[exerciseId].orEmpty()
        RecordType.entries.mapNotNull { type ->
            val before = bests[type] ?: return@mapNotNull null
            val results = sets.mapNotNull { set -> recordValue(exercise.logType, type, set.values)?.let { set.id to it } }
            val best = results.maxOfOrNull { it.second } ?: return@mapNotNull null
            // Przy remisie rekord ma wcześniejsza seria.
            val (setId, value) = results.first { it.second >= best - TOLERANCE }
            if (value <= before + TOLERANCE) return@mapNotNull null
            PersonalRecord(
                type = type,
                exerciseId = exerciseId,
                exerciseName = exercise.name,
                logType = exercise.logType,
                value = value,
                previous = before,
                setId = setId,
                workoutId = workoutId,
                startedAt = startedAt,
            )
        }
    }

/** Wszystkie rekordy, od najnowszego treningu. Liczone od nowa po kolei, więc zmiana starego treningu zmienia późniejsze. */
fun recordHistory(workouts: List<Workout>): List<PersonalRecord> {
    val bests = mutableMapOf<Long, Map<RecordType, Double>>()
    return workouts.sortedWith(compareBy({ it.startedAt }, { it.id })).map { workout ->
        val records = workoutRecords(workout.id, workout.startedAt, workout.exercises, bests)
        workout.exercises.forEach { exercise ->
            val current = bests[exercise.exerciseId].orEmpty()
            val new = bestsOf(exercise.logType, exercise.doneSets.map { it.values })
            bests[exercise.exerciseId] = current + new.filter { (type, value) -> value > (current[type] ?: 0.0) }
        }
        records
    }.asReversed().flatten()
}

/** Rekordy jednego ćwiczenia z jednego treningu razem; kolejność zostaje. */
fun List<PersonalRecord>.byExercise(): List<List<PersonalRecord>> =
    groupBy { it.workoutId to it.exerciseId }.values.toList()

/** Obecnie najlepsze wyniki ćwiczenia z datami, także z pierwszego wykonania. */
fun currentBests(exerciseId: Long, workouts: List<Workout>): Map<RecordType, BestResult> {
    val results = workouts.sortedWith(compareBy({ it.startedAt }, { it.id })).flatMap { workout ->
        workout.exercises.filter { it.exerciseId == exerciseId }.flatMap { exercise ->
            bestsOf(exercise.logType, exercise.doneSets.map { it.values })
                .map { (type, value) -> type to BestResult(value, workout.startedAt) }
        }
    }
    return RecordType.entries.mapNotNull { type ->
        results.filter { it.first == type }.maxByOrNull { it.second.value }
    }.toMap()
}
