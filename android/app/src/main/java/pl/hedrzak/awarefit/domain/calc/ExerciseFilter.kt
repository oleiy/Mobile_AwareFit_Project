package pl.hedrzak.awarefit.domain.calc

import pl.hedrzak.awarefit.domain.model.Exercise
import pl.hedrzak.awarefit.domain.model.ExerciseCatalog
import pl.hedrzak.awarefit.domain.model.MuscleFunction
import java.text.Collator
import java.text.Normalizer
import java.util.Locale

data class ExerciseFilter(
    val query: String = "",
    val groupIds: Set<Long> = emptySet(),
    val isCardio: Boolean = false,
    val functionId: Long? = null,
    val hidesHome: Boolean = false,
) {
    val hasSelection: Boolean get() = groupIds.isNotEmpty() || isCardio
}

private val combiningMarks = Regex("\\p{Mn}+")

/** Do porównywania tekstu: małe litery bez polskich znaków. „ł” nie rozkłada się samo. */
fun normalizeForSearch(text: String): String =
    Normalizer.normalize(text.lowercase(Locale.ROOT), Normalizer.Form.NFD)
        .replace(combiningMarks, "")
        .replace('ł', 'l')

/**
 * Kilka partii (i cardio) się sumuje, a wyszukiwanie i funkcja zawężają wynik.
 * Każde ćwiczenie występuje raz, alfabetycznie po polsku.
 */
fun filterExercises(exercises: List<Exercise>, filter: ExerciseFilter): List<Exercise> {
    val words = normalizeForSearch(filter.query).split(' ').filter { it.isNotBlank() }
    val collator = Collator.getInstance(Locale.forLanguageTag("pl-PL"))
    return exercises.filter { exercise ->
        val isSelected = !filter.hasSelection ||
            (filter.isCardio && exercise.isCardio) ||
            exercise.primaryGroupIds.any { it in filter.groupIds }
        val hasFunction = filter.functionId == null || filter.functionId in exercise.functionIds
        val name = normalizeForSearch(exercise.name)
        !(filter.hidesHome && exercise.isHome) && isSelected && hasFunction && words.all { it in name }
    }.sortedWith { a, b -> collator.compare(sortName(a), sortName(b)) }
}

// Cudzysłów na początku nazwy („Hydrant”) nie może wypychać jej przed literę A.
private fun sortName(exercise: Exercise) = exercise.name.trimStart { !it.isLetterOrDigit() }

/** Czy wybrana funkcja zostaje po zmianie partii: tylko gdy jej partia nadal jest zaznaczona. */
fun keptFunction(functionId: Long?, groupIds: Set<Long>, functions: Map<Long, MuscleFunction>): Long? =
    functionId?.takeIf { functions[it]?.groupId in groupIds }

/** Funkcja w podpisie ćwiczenia: wybrana w filtrze, potem z zaznaczonej partii, potem pierwsza. */
fun shownFunction(
    exercise: Exercise,
    filter: ExerciseFilter,
    functions: Map<Long, MuscleFunction>,
): MuscleFunction? {
    val own = exercise.functionIds.mapNotNull { functions[it] }
    return own.find { it.id == filter.functionId }
        ?: own.find { it.groupId in filter.groupIds }
        ?: own.firstOrNull()
}

/** Funkcje zaznaczonych partii, dla których jest co pokazać. */
fun availableFunctions(
    catalog: ExerciseCatalog,
    groupIds: Set<Long>,
    hidesHome: Boolean = false,
): List<MuscleFunction> {
    if (groupIds.isEmpty()) return emptyList()
    val used = catalog.exercises
        .filter { exercise -> !(hidesHome && exercise.isHome) && exercise.primaryGroupIds.any { it in groupIds } }
        .flatMapTo(HashSet()) { it.functionIds }
    return catalog.functions.filter { it.groupId in groupIds && it.id in used }
}
