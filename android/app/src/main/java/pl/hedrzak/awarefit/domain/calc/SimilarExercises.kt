package pl.hedrzak.awarefit.domain.calc

import pl.hedrzak.awarefit.domain.model.Exercise
import pl.hedrzak.awarefit.domain.model.ExerciseCatalog
import pl.hedrzak.awarefit.domain.model.MuscleFunction

/** Ćwiczenia, którymi można zastąpić podane, bo pracuje w nich ten sam mięsień w tej samej funkcji. */
data class SimilarExercises(
    val replaced: Exercise,
    /** Funkcje zamienianego ćwiczenia; puste, np. przy cardio. */
    val functions: List<MuscleFunction>,
    /** Najpierw te, które mają więcej wspólnych funkcji, a potem alfabetycznie. */
    val exercises: List<Exercise>,
    /** Typowo domowe, ukryte tak jak w słowniku. */
    val homeExercises: List<Exercise>,
)

/** Puste = nie ma takiego ćwiczenia. */
fun similarExercises(catalog: ExerciseCatalog, exerciseId: Long): SimilarExercises? {
    val replaced = (catalog.exercises + catalog.archived).find { it.id == exerciseId } ?: return null
    fun sharedCount(exercise: Exercise) = exercise.functionIds.count { it in replaced.functionIds }
    // Filtr bez warunków daje kolejność alfabetyczną, a sortowanie po niej jej nie psuje.
    val similar = filterExercises(catalog.exercises.filter { it.id != exerciseId && sharedCount(it) > 0 }, ExerciseFilter())
        .sortedByDescending(::sharedCount)
    // Kto ćwiczy w domu, temu domowe zamienniki są potrzebne od razu.
    val (hidden, shown) = similar.partition { it.isHome && !replaced.isHome }
    val byId = catalog.functions.associateBy { it.id }
    return SimilarExercises(replaced, replaced.functionIds.mapNotNull { byId[it] }, shown, hidden)
}
