package pl.hedrzak.awarefit.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ExerciseFilterTest {
    private val chest = MuscleGroup("chest", "Klatka", setOf(1L), false, null)
    private val triceps = MuscleGroup("triceps", "Triceps", setOf(9L), false, null)
    private val groups = listOf(chest, triceps)

    private val bench = CatalogExercise(
        1, "Wyciskanie sztangi leżąc", false,
        listOf(MuscleUse(1, true, "Klatka"), MuscleUse(9, false, "Triceps")),
        listOf(FunctionUse(1, "Przywodzenie poziome", true)),
    )
    private val pushdown = CatalogExercise(
        2, "Prostowanie ramion na wyciągu", false,
        listOf(MuscleUse(9, true, "Triceps")),
        listOf(FunctionUse(9, "Prostowanie łokcia", true)),
    )
    private val bike = CatalogExercise(3, "Rower stacjonarny", true, emptyList(), emptyList())
    private val all = listOf(bench, pushdown, bike)

    private fun ids(filter: ExerciseFilter) =
        filterExercises(all, groups, filter).map { section -> section.exercises.map { it.id } }

    @Test
    fun searchIgnoresCaseAndPolishLetters() {
        assertEquals(listOf(listOf(1L)), ids(ExerciseFilter(query = "LEZAC wycisk")))
    }

    @Test
    fun muscleFilterCountsOnlyPrimaryMuscle() {
        assertEquals(listOf(listOf(2L)), ids(ExerciseFilter(groups = setOf("triceps"))))
    }

    @Test
    fun severalGroupsGiveSeparateSections() {
        assertEquals(listOf(listOf(1L), listOf(2L)), ids(ExerciseFilter(groups = setOf("chest", "triceps"))))
    }

    @Test
    fun cardioAndFunctionFilters() {
        assertEquals(listOf(listOf(3L)), ids(ExerciseFilter(cardio = true)))
        assertEquals(
            listOf(listOf(1L)),
            ids(ExerciseFilter(groups = setOf("chest"), function = "Przywodzenie poziome")),
        )
        assertEquals(listOf("Prostowanie łokcia"), availableFunctions(all, groups, setOf("triceps")))
    }
}
