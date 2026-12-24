package pl.hedrzak.awarefit.domain.calc

import pl.hedrzak.awarefit.domain.model.SetValues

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
