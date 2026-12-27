package pl.hedrzak.awarefit.domain.calc

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import pl.hedrzak.awarefit.domain.model.LogType
import pl.hedrzak.awarefit.domain.model.PersonalRecord
import pl.hedrzak.awarefit.domain.model.SetValues
import pl.hedrzak.awarefit.domain.model.Workout
import pl.hedrzak.awarefit.domain.model.WorkoutExercise

data class HistoryExercise(val exercise: WorkoutExercise, val total: ExerciseTotal)

data class HistoryWorkout(
    val workout: Workout,
    val volumeKg: Double,
    val exercises: List<HistoryExercise>,
    /** Rekordy pobite w tym treningu. */
    val records: List<PersonalRecord> = emptyList(),
)

data class HistoryMonth(val month: YearMonth, val workouts: List<HistoryWorkout>) {
    val volumeKg: Double get() = workouts.sumOf { it.volumeKg }
}

/** Tylko treningi z wybranych dni; puste, gdy w miesiącu nic nie zostaje. */
fun HistoryMonth.filteredBy(filter: PeriodFilter, zone: ZoneId = ZoneId.systemDefault()): HistoryMonth? =
    workouts.filter { filter.contains(it.workout.startedAt, zone) }.takeIf { it.isNotEmpty() }?.let { copy(workouts = it) }

/** Wszystkie zapisane treningi razem, do panelu „Konto”. */
data class TrainingTotals(
    val workoutCount: Int,
    val durationSeconds: Long,
    val volumeKg: Double,
    val recordCount: Int,
    /** Początek najstarszego treningu. */
    val firstStartedAt: Long,
)

/** Puste = nie ma jeszcze zapisanego treningu. */
fun trainingTotals(workouts: List<Workout>): TrainingTotals? {
    if (workouts.isEmpty()) return null
    return TrainingTotals(
        workoutCount = workouts.size,
        durationSeconds = workouts.sumOf { it.durationSeconds },
        volumeKg = workouts.sumOf { workoutVolumeKg(it.exercises, it.bodyWeightKg) },
        recordCount = recordHistory(workouts).size,
        firstStartedAt = workouts.minOf { it.startedAt },
    )
}

/** Jedno wystąpienie ćwiczenia w zapisanym treningu. */
data class ExercisePerformance(
    val workoutId: Long,
    val workoutTitle: String,
    val startedAt: Long,
    val exercise: WorkoutExercise,
    val total: ExerciseTotal,
    val bestSet: SetValues?,
    val records: List<PersonalRecord> = emptyList(),
)

data class ExerciseHistoryMonth(val month: YearMonth, val performances: List<ExercisePerformance>) {
    /** Ćwiczenie mogło wystąpić w treningu kilka razy. */
    val workoutCount: Int get() = performances.distinctBy { it.workoutId }.size
}

/** Treningi pogrupowane miesiącami w strefie telefonu; kolejność zostaje taka jak na wejściu. */
fun historyMonths(
    workouts: List<Workout>,
    zone: ZoneId = ZoneId.systemDefault(),
    allRecords: List<PersonalRecord> = recordHistory(workouts),
): List<HistoryMonth> {
    val records = allRecords.groupBy { it.workoutId }
    return workouts.groupBy { it.startedAt.toMonth(zone) }.map { (month, items) ->
        HistoryMonth(
            month = month,
            workouts = items.map { workout ->
                HistoryWorkout(
                    workout = workout,
                    volumeKg = workoutVolumeKg(workout.exercises, workout.bodyWeightKg),
                    exercises = workout.exercises.map { HistoryExercise(it, exerciseTotal(it, workout.bodyWeightKg)) },
                    records = records[workout.id].orEmpty(),
                )
            },
        )
    }
}

/** Wykonania jednego ćwiczenia, pogrupowane tak samo jak cała historia. */
fun exerciseHistory(
    exerciseId: Long,
    workouts: List<Workout>,
    zone: ZoneId = ZoneId.systemDefault(),
    allRecords: List<PersonalRecord> = recordHistory(workouts),
): List<ExerciseHistoryMonth> {
    val records = allRecords.filter { it.exerciseId == exerciseId }.groupBy { it.workoutId }
    return workouts.flatMap { workout ->
        workout.exercises.filter { it.exerciseId == exerciseId }.map { exercise ->
            ExercisePerformance(
                workoutId = workout.id,
                workoutTitle = workout.title,
                startedAt = workout.startedAt,
                exercise = exercise,
                total = exerciseTotal(exercise, workout.bodyWeightKg),
                bestSet = bestSet(exercise.logType, exercise.doneSets.map { it.values }),
                records = records[workout.id].orEmpty(),
            )
        }
    }.groupBy { it.startedAt.toMonth(zone) }.map { (month, items) -> ExerciseHistoryMonth(month, items) }
}

/** Najlepsza seria: najpierw to, co w danym trybie jest rekordem (ciężar, czas, dystans), potem druga wartość. */
fun bestSet(logType: LogType, sets: List<SetValues>): SetValues? {
    val weight = compareBy<SetValues> { it.weightKg ?: 0.0 }
    val order = when (logType) {
        LogType.WEIGHT_REPS -> weight.thenBy { it.reps ?: 0 }
        LogType.REPS -> compareBy { it.reps ?: 0 }
        LogType.TIME -> compareBy { it.durationSeconds ?: 0 }
        LogType.DISTANCE_WEIGHT -> weight.thenBy { it.distanceM ?: 0 }
        LogType.LOAD_REPS -> compareBy<SetValues> { (it.weightKg ?: 0.0) - (it.assistKg ?: 0.0) }.thenBy { it.reps ?: 0 }
        LogType.TIME_WEIGHT -> weight.thenBy { it.durationSeconds ?: 0 }
        // Ten sam dystans w krótszym czasie jest lepszy.
        LogType.DISTANCE_TIME ->
            compareBy<SetValues> { it.distanceM ?: 0 }.thenByDescending { it.durationSeconds ?: Int.MAX_VALUE }
    }
    return sets.maxWithOrNull(order)
}

private fun Long.toMonth(zone: ZoneId): YearMonth = YearMonth.from(Instant.ofEpochMilli(this).atZone(zone))

/** Dzień każdego treningu, w kolejności listy. */
fun trainingDates(workouts: List<Workout>, zone: ZoneId = ZoneId.systemDefault()): List<LocalDate> =
    workouts.map { Instant.ofEpochMilli(it.startedAt).atZone(zone).toLocalDate() }

/** Objętość każdego treningu z jego dniem; z tego liczy wykres w Progresie. */
fun datedVolumes(workouts: List<Workout>, zone: ZoneId = ZoneId.systemDefault()): List<DatedVolume> = workouts.map {
    DatedVolume(
        date = Instant.ofEpochMilli(it.startedAt).atZone(zone).toLocalDate(),
        volumeKg = workoutVolumeKg(it.exercises, it.bodyWeightKg),
    )
}
