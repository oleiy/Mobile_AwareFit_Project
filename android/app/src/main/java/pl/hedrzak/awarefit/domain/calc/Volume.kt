package pl.hedrzak.awarefit.domain.calc

import pl.hedrzak.awarefit.domain.model.LogType
import pl.hedrzak.awarefit.domain.model.SetValues
import pl.hedrzak.awarefit.domain.model.WorkoutExercise

/** Suma ćwiczenia w jednostce, która ma sens dla jego trybu. */
sealed interface ExerciseTotal {
    data class Volume(val kg: Double) : ExerciseTotal
    data class Reps(val count: Int) : ExerciseTotal
    data class Time(val seconds: Long) : ExerciseTotal
    data class Distance(val meters: Long) : ExerciseTotal
}

/** Objętość serii w kilogramach; puste = tryb jej nie ma albo brakuje masy ciała. */
fun setVolumeKg(logType: LogType, values: SetValues, bodyWeightKg: Double?): Double? {
    val reps = values.reps ?: return null
    return when (logType) {
        LogType.WEIGHT_REPS -> values.weightKg?.times(reps)
        LogType.LOAD_REPS -> bodyWeightKg?.let {
            // Asysta większa niż masa ciała nie może odejmować objętości.
            (it + (values.weightKg ?: 0.0) - (values.assistKg ?: 0.0)).coerceAtLeast(0.0) * reps
        }
        else -> null
    }
}

/** Liczą się tylko zatwierdzone serie. */
fun exerciseTotal(exercise: WorkoutExercise, bodyWeightKg: Double?): ExerciseTotal {
    val done = exercise.doneSets.map { it.values }
    val volumes = done.mapNotNull { setVolumeKg(exercise.logType, it, bodyWeightKg) }
    return when (exercise.logType) {
        LogType.WEIGHT_REPS -> ExerciseTotal.Volume(volumes.sum())
        LogType.LOAD_REPS ->
            if (bodyWeightKg != null) ExerciseTotal.Volume(volumes.sum()) else repsTotal(done)
        LogType.REPS -> repsTotal(done)
        LogType.TIME, LogType.TIME_WEIGHT -> ExerciseTotal.Time(done.sumOf { (it.durationSeconds ?: 0).toLong() })
        LogType.DISTANCE_WEIGHT, LogType.DISTANCE_TIME ->
            ExerciseTotal.Distance(done.sumOf { (it.distanceM ?: 0).toLong() })
    }
}

private fun repsTotal(sets: List<SetValues>) = ExerciseTotal.Reps(sets.sumOf { it.reps ?: 0 })

fun workoutVolumeKg(exercises: List<WorkoutExercise>, bodyWeightKg: Double?): Double =
    exercises.sumOf { (exerciseTotal(it, bodyWeightKg) as? ExerciseTotal.Volume)?.kg ?: 0.0 }
