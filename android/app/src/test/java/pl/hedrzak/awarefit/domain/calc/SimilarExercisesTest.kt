package pl.hedrzak.awarefit.domain.calc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import pl.hedrzak.awarefit.domain.model.Exercise
import pl.hedrzak.awarefit.domain.model.ExerciseCatalog
import pl.hedrzak.awarefit.domain.model.MuscleFunction

class SimilarExercisesTest {
    private fun exercise(id: Long, name: String, vararg functionIds: Long, isHome: Boolean = false) =
        Exercise(id, name, functionIds.isEmpty(), listOf(1), functionIds.toList(), imagePath = null, isHome = isHome)

    private val catalog = ExerciseCatalog(
        exercises = listOf(
            exercise(1, "Wyciskanie sztangi leżąc", 10, 11),
            exercise(2, "Wyciskanie hantli", 10),
            exercise(3, "Łuki z linkami", 10),
            exercise(4, "Żuraw", 10, 11),
            exercise(5, "Pompki", 10, isHome = true),
            exercise(6, "Przysiad", 20),
            exercise(7, "Bieg"),
        ),
        groups = emptyList(),
        functions = listOf(MuscleFunction(10, 1, "przywodzenie poziome"), MuscleFunction(11, 1, "zgięcie ramienia")),
    )

    private fun ids(exercises: List<Exercise>) = exercises.map { it.id }

    @Test
    fun `podobne mają wspólną funkcję, a te z większą liczbą wspólnych są pierwsze`() {
        val similar = similarExercises(catalog, 1)!!
        assertEquals(listOf(4L, 3L, 2L), ids(similar.exercises))
        assertEquals(listOf(10L, 11L), similar.functions.map { it.id })
    }

    @Test
    fun `domowe są osobno, chyba że zamieniane też jest domowe`() {
        assertEquals(listOf(5L), ids(similarExercises(catalog, 1)!!.homeExercises))
        val home = similarExercises(catalog, 5)!!
        assertEquals(listOf(3L, 2L, 1L, 4L), ids(home.exercises))
        assertEquals(emptyList<Long>(), ids(home.homeExercises))
    }

    @Test
    fun `cardio nie ma funkcji, więc nie ma podobnych`() {
        val cardio = similarExercises(catalog, 7)!!
        assertEquals(emptyList<MuscleFunction>(), cardio.functions)
        assertEquals(emptyList<Exercise>(), cardio.exercises + cardio.homeExercises)
        assertNull(similarExercises(catalog, 99))
    }
}
