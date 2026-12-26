package pl.hedrzak.awarefit.domain.calc

import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow
import pl.hedrzak.awarefit.domain.model.RecordType
import pl.hedrzak.awarefit.domain.model.Workout

/** Tyle ostatnich treningów pokazuje wykres ćwiczenia (J14). */
private const val SHOWN_WORKOUTS = 8

/** Ten sam rodzaj wyniku z kolejnych treningów, od najstarszego. */
data class ExerciseProgress(val type: RecordType, val points: List<BestResult>) {
    val last: BestResult get() = points.last()

    /** Z jednego treningu nie widać jeszcze postępu. */
    val hasTrend: Boolean get() = points.size > 1

    val change: Double get() = last.value - points.first().value
    val changePercent: Double get() = change / points.first().value * 100
}

/** Najlepszy wynik z każdego z [limit] ostatnich treningów; rodzaje, których ćwiczenie nie ma, są pominięte. */
fun exerciseProgress(performances: List<ExercisePerformance>, limit: Int = SHOWN_WORKOUTS): List<ExerciseProgress> {
    // Ćwiczenie mogło wystąpić w treningu kilka razy.
    val workouts = performances.groupBy { it.workoutId }.values.sortedWith(compareBy({ it.first().startedAt }, { it.first().workoutId }))
        .map { items ->
            items.first().startedAt to bestsOf(items.first().exercise.logType, items.flatMap { it.exercise.doneSets }.map { it.values })
        }
    return listOf(
        RecordType.ONE_REP_MAX,
        RecordType.WEIGHT,
        RecordType.VOLUME,
        RecordType.REPS,
        RecordType.TIME,
        RecordType.DISTANCE,
    ).mapNotNull { type ->
        workouts.mapNotNull { (startedAt, bests) -> bests[type]?.let { BestResult(it, startedAt) } }
            .takeLast(limit)
            .takeIf { it.isNotEmpty() }
            ?.let { ExerciseProgress(type, it) }
    }
}

/** Ćwiczenie z największej liczby treningów, a przy remisie to robione ostatnio. */
fun mostTrainedExerciseId(workouts: List<Workout>): Long? =
    workouts.flatMap { workout -> workout.exercises.map { it.exerciseId }.distinct().map { it to workout.startedAt } }
        .groupBy({ it.first }, { it.second })
        .maxWithOrNull(compareBy({ it.value.size }, { it.value.max() }))
        ?.key

/** Okrągłe linie osi obejmujące [min] i [max], najwyżej pięć; oś nie musi zaczynać się od zera. */
fun axisValuesBetween(min: Double, max: Double): List<Double> {
    // Przy równych wynikach linia ma iść środkiem.
    val low = if (min == max) min * 0.95 else min
    val high = if (min == max) max * 1.05 else max
    val rough = (high - low) / 3
    val magnitude = 10.0.pow(floor(log10(rough)))
    val step = listOf(1.0, 2.0, 2.5, 5.0, 10.0).first { it * magnitude >= rough - 1e-12 } * magnitude
    val first = floor(low / step + 1e-9).toInt()
    val last = ceil(high / step - 1e-9).toInt()
    return (first..last).map { it * step }
}
