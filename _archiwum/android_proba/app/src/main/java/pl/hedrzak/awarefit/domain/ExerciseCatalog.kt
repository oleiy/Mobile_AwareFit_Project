package pl.hedrzak.awarefit.domain

import java.text.Normalizer

/** Partia na kafelku. Trzy części barku są jedną partią "Barki". */
data class MuscleGroup(
    val key: String,
    val name: String,
    val muscleIds: Set<Long>,
    val lowerBody: Boolean,
    val imagePath: String?,
)

data class MuscleUse(val muscleId: Long, val primary: Boolean, val label: String)

data class FunctionUse(val muscleId: Long, val name: String, val primary: Boolean)

data class CatalogExercise(
    val id: Long,
    val name: String,
    val isCardio: Boolean,
    val muscles: List<MuscleUse>,
    val functions: List<FunctionUse>,
)

data class ExerciseFilter(
    val query: String = "",
    val groups: Set<String> = emptySet(),
    val cardio: Boolean = false,
    val function: String? = null,
) {
    val active get() = groups.isNotEmpty() || cardio || function != null
}

/** Sekcja listy; group jest puste, gdy nie dzielimy po partiach. */
data class ExerciseSection(val group: MuscleGroup?, val exercises: List<CatalogExercise>)

private val marks = Regex("\\p{Mn}+")

/** Porównywanie bez wielkości liter i polskich znaków: "lezac" znajduje "leżąc". */
fun String.searchKey(): String =
    Normalizer.normalize(lowercase(), Normalizer.Form.NFD).replace(marks, "").replace('ł', 'l').trim()

/** Partia ćwiczenia to tylko ta, w której pracuje ono jako główna. */
private fun CatalogExercise.trains(group: MuscleGroup) =
    muscles.any { it.primary && it.muscleId in group.muscleIds }

private fun CatalogExercise.has(function: String, group: MuscleGroup) =
    functions.any { it.name == function && it.muscleId in group.muscleIds }

fun filterExercises(
    all: List<CatalogExercise>,
    groups: List<MuscleGroup>,
    filter: ExerciseFilter,
): List<ExerciseSection> {
    val words = filter.query.searchKey().split(' ').filter { it.isNotEmpty() }
    val matching = all.filter { exercise ->
        val key = exercise.name.searchKey()
        words.all { it in key }
    }
    val selected = groups.filter { it.key in filter.groups }

    val sections = buildList {
        selected.forEach { group ->
            val inGroup = matching.filter { exercise ->
                exercise.trains(group) && (filter.function == null || exercise.has(filter.function, group))
            }
            add(ExerciseSection(group, inGroup))
        }
        if (filter.cardio) add(ExerciseSection(null, matching.filter { it.isCardio }))
        if (selected.isEmpty() && !filter.cardio) add(ExerciseSection(null, matching))
    }
    return sections.filter { it.exercises.isNotEmpty() }
}

/** Funkcje dostępne dla zaznaczonych partii (tylko te, które mają ćwiczenia). */
fun availableFunctions(
    all: List<CatalogExercise>,
    groups: List<MuscleGroup>,
    selected: Set<String>,
): List<String> {
    val ids = groups.filter { it.key in selected }.flatMapTo(HashSet()) { it.muscleIds }
    return all.flatMap { exercise ->
        val mainMuscles = exercise.muscles.filter { it.primary && it.muscleId in ids }.map { it.muscleId }
        exercise.functions.filter { it.muscleId in mainMuscles }.map { it.name }
    }.distinct().sorted()
}
