package pl.hedrzak.awarefit.domain.calc

import org.junit.Assert.assertEquals
import org.junit.Test
import pl.hedrzak.awarefit.domain.model.Exercise
import pl.hedrzak.awarefit.domain.model.ExerciseCatalog
import pl.hedrzak.awarefit.domain.model.MuscleFunction

private const val CHEST = 1L
private const val TRICEPS = 7L

class ExerciseFilterTest {
    private fun exercise(
        id: Long,
        name: String,
        groups: List<Long> = emptyList(),
        functions: List<Long> = emptyList(),
        isCardio: Boolean = false,
    ) = Exercise(id, name, isCardio, groups, functions, imagePath = null)

    private val bench = exercise(1, "Wyciskanie sztangi leżąc", listOf(CHEST), listOf(1))
    private val dips = exercise(2, "Pompki na poręczach", listOf(CHEST, TRICEPS), listOf(2, 24))
    private val pushdown = exercise(3, "Prostowanie ramion na wyciągu", listOf(TRICEPS), listOf(24))
    private val running = exercise(4, "Bieg na bieżni", isCardio = true)
    private val row = exercise(5, "Łódź na drążku", listOf(2), listOf(6))
    private val all = listOf(bench, dips, pushdown, running, row)

    private fun ids(filter: ExerciseFilter) = filterExercises(all, filter).map { it.id }

    @Test
    fun `wyszukiwanie nie wymaga polskich znaków ani wielkich liter`() {
        assertEquals(listOf(1L), ids(ExerciseFilter(query = "LEZAC")))
        assertEquals(listOf(5L), ids(ExerciseFilter(query = "lodz")))
        assertEquals(listOf(4L), ids(ExerciseFilter(query = "biezni")))
    }

    @Test
    fun `słowa mogą być w dowolnej kolejności`() {
        assertEquals(listOf(1L), ids(ExerciseFilter(query = "  sztangi wyciskanie ")))
    }

    @Test
    fun `kilka partii daje jedną listę bez powtórzeń po polsku alfabetycznie`() {
        assertEquals(listOf(2L, 3L, 1L), ids(ExerciseFilter(groupIds = setOf(CHEST, TRICEPS))))
    }

    @Test
    fun `litera Ł stoi po L a przed M`() {
        val names = filterExercises(
            listOf(exercise(1, "Martwy ciąg"), exercise(2, "Łódź"), exercise(3, "Lina")),
            ExerciseFilter(),
        ).map { it.name }
        assertEquals(listOf("Lina", "Łódź", "Martwy ciąg"), names)
    }

    @Test
    fun `cudzysłów nie zmienia miejsca na liście`() {
        val names = filterExercises(
            listOf(exercise(1, "„Muszelka” z gumą"), exercise(2, "Aktywny zwis"), exercise(3, "Pompki")),
            ExerciseFilter(),
        ).map { it.name }
        assertEquals(listOf("Aktywny zwis", "„Muszelka” z gumą", "Pompki"), names)
    }

    @Test
    fun `cardio łączy się z partiami`() {
        assertEquals(listOf(4L), ids(ExerciseFilter(isCardio = true)))
        assertEquals(listOf(4L, 2L, 1L), ids(ExerciseFilter(groupIds = setOf(CHEST), isCardio = true)))
    }

    @Test
    fun `funkcja i wyszukiwanie zawężają wynik partii`() {
        assertEquals(listOf(2L, 3L), ids(ExerciseFilter(groupIds = setOf(CHEST, TRICEPS), functionId = 24)))
        assertEquals(listOf(3L), ids(ExerciseFilter(query = "wyciag", groupIds = setOf(TRICEPS), functionId = 24)))
        assertEquals(emptyList<Long>(), ids(ExerciseFilter(query = "bieg", groupIds = setOf(CHEST))))
    }

    @Test
    fun `ukrycie domowych działa razem z filtrami i zawęża listę funkcji`() {
        val pushUps = exercise(6, "Pompki", listOf(CHEST), listOf(3)).copy(isHome = true)
        val exercises = all + pushUps
        fun ids(filter: ExerciseFilter) = filterExercises(exercises, filter).map { it.id }
        assertEquals(listOf(6L, 2L), ids(ExerciseFilter(query = "pompki")))
        assertEquals(listOf(2L), ids(ExerciseFilter(query = "pompki", hidesHome = true)))
        assertEquals(listOf(2L, 1L), ids(ExerciseFilter(groupIds = setOf(CHEST), hidesHome = true)))

        val catalog = ExerciseCatalog(exercises, emptyList(), listOf(MuscleFunction(3, CHEST, "przywodzenie")))
        assertEquals(1, availableFunctions(catalog, setOf(CHEST)).size)
        assertEquals(0, availableFunctions(catalog, setOf(CHEST), hidesHome = true).size)
    }

    @Test
    fun `podpis pokazuje funkcję zgodną z filtrem`() {
        val functions = listOf(MuscleFunction(2, CHEST, "a"), MuscleFunction(24, TRICEPS, "b")).associateBy { it.id }
        assertEquals(2L, shownFunction(dips, ExerciseFilter(), functions)?.id)
        assertEquals(24L, shownFunction(dips, ExerciseFilter(groupIds = setOf(TRICEPS)), functions)?.id)
        assertEquals(24L, shownFunction(dips, ExerciseFilter(functionId = 24), functions)?.id)
    }

    @Test
    fun `funkcja znika razem ze swoją partią`() {
        val functions = mapOf(24L to MuscleFunction(24, TRICEPS, "b"))
        assertEquals(24L, keptFunction(24, setOf(CHEST, TRICEPS), functions))
        assertEquals(null, keptFunction(24, setOf(CHEST), functions))
    }

    @Test
    fun `lista funkcji zawiera tylko funkcje zaznaczonych partii z ćwiczeniami`() {
        val catalog = ExerciseCatalog(
            exercises = all,
            groups = emptyList(),
            functions = listOf(
                MuscleFunction(1, CHEST, "przywodzenie poziome"),
                MuscleFunction(3, CHEST, "bez ćwiczeń"),
                MuscleFunction(24, TRICEPS, "wyprost łokcia"),
            ),
        )
        assertEquals(listOf(1L), availableFunctions(catalog, setOf(CHEST)).map { it.id })
        assertEquals(emptyList<Long>(), availableFunctions(catalog, emptySet()).map { it.id })
    }
}
