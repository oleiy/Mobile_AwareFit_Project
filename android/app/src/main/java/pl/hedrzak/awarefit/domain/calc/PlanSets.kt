package pl.hedrzak.awarefit.domain.calc

import pl.hedrzak.awarefit.domain.model.PlanSet
import pl.hedrzak.awarefit.domain.model.PlanSummary
import pl.hedrzak.awarefit.domain.model.PlanSummaryExercise
import kotlin.math.roundToInt

/** Zero nie jest celem, a jedna wpisana liczba powtórzeń znaczy „dokładnie tyle”. RIR 0 to prawdziwa wartość. */
fun PlanSet.normalized(): PlanSet {
    val min = repsMin.positive()
    val max = repsMax.positive()
    return copy(
        repsMin = min ?: max,
        repsMax = max ?: min,
        durationSeconds = durationSeconds.positive(),
        distanceM = distanceM.positive(),
    )
}

/** „Od” większe niż „do”. */
val PlanSet.hasRepsError: Boolean
    get() = normalized().let { it.repsMin != null && it.repsMax != null && it.repsMin > it.repsMax }

/** Serie w tygodniu: plan liczy się tyle razy, ile ma dni, a bez dnia raz. */
fun weeklySetCount(plans: List<PlanSummary>): Int = plans.sumOf { it.setCount * maxOf(1, it.weekdays.size) }

private const val SET_SECONDS = 60
private const val DURATION_STEP_MINUTES = 5

/** Szacowany czas planu: serie razem z przerwami, zaokrąglony do 5 minut; 0 = plan bez serii. */
fun planDurationMinutes(exercises: List<PlanSummaryExercise>): Int {
    val seconds = exercises.sumOf { it.sets.size * (SET_SECONDS + it.restSeconds) }
    if (seconds == 0) return 0
    return maxOf(1, (seconds / 60.0 / DURATION_STEP_MINUTES).roundToInt()) * DURATION_STEP_MINUTES
}

/** Wspólny cel serii ćwiczenia: od najmniejszej do największej wartości; puste pole = żadna seria go nie ma. */
data class PlanTarget(
    val reps: IntRange?,
    val rir: IntRange?,
    val durationSeconds: IntRange?,
    val distanceM: IntRange?,
)

fun planTarget(sets: List<PlanSet>): PlanTarget {
    val ready = sets.map { it.normalized() }
    return PlanTarget(
        reps = (ready.mapNotNull { it.repsMin } + ready.mapNotNull { it.repsMax }).range(),
        rir = ready.mapNotNull { it.rir }.range(),
        durationSeconds = ready.mapNotNull { it.durationSeconds }.range(),
        distanceM = ready.mapNotNull { it.distanceM }.range(),
    )
}

private fun Int?.positive(): Int? = this?.takeIf { it > 0 }

private fun List<Int>.range(): IntRange? = if (isEmpty()) null else min()..max()
