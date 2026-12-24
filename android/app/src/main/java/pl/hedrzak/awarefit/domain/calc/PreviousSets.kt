package pl.hedrzak.awarefit.domain.calc

import pl.hedrzak.awarefit.domain.model.PlanSet
import pl.hedrzak.awarefit.domain.model.SetValues

/**
 * Wartości, które ✓ przyjmie w pustych polach. Cel z planu ma pierwszeństwo przed poprzednim wynikiem,
 * a zakres powtórzeń nie jest liczbą, więc zostawia pole puste (W-8).
 */
fun setHint(previous: SetValues?, target: PlanSet?): SetValues? {
    if (target == null) return previous
    val base = previous ?: SetValues()
    return base.copy(
        reps = if (target.repsMin != null || target.repsMax != null) {
            target.repsMin.takeIf { it == target.repsMax }
        } else {
            base.reps
        },
        rir = target.rir ?: base.rir,
        durationSeconds = target.durationSeconds ?: base.durationSeconds,
        distanceM = target.distanceM ?: base.distanceM,
    )
}

/**
 * Puste pola wypełnione podpowiedzią z poprzedniego treningu; wpisane zostają bez zmian.
 * Dodatkowy ciężar i asysta to jedno pole, więc wpisanie jednego wyklucza podpowiedź drugiego.
 */
fun SetValues.withHints(previous: SetValues?): SetValues {
    if (previous == null) return this
    val hasLoad = weightKg != null || assistKg != null
    return SetValues(
        weightKg = if (hasLoad) weightKg else previous.weightKg,
        assistKg = if (hasLoad) assistKg else previous.assistKg,
        reps = reps ?: previous.reps,
        durationSeconds = durationSeconds ?: previous.durationSeconds,
        distanceM = distanceM ?: previous.distanceM,
        rir = rir ?: previous.rir,
    )
}

/**
 * Serie z poprzedniego treningu dla każdego ćwiczenia w [exerciseIds]. Gdy ćwiczenie powtarza się
 * w treningu, drugie wystąpienie porównujemy z drugim, trzecie z trzecim.
 */
fun <T> matchPrevious(exerciseIds: List<Long>, previous: Map<Long, List<List<T>>>): List<List<T>> {
    val seen = mutableMapOf<Long, Int>()
    return exerciseIds.map { id ->
        val occurrence = seen.getOrDefault(id, 0)
        seen[id] = occurrence + 1
        previous[id]?.getOrNull(occurrence).orEmpty()
    }
}
