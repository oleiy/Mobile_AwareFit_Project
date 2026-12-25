package pl.hedrzak.awarefit.data

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import pl.hedrzak.awarefit.data.db.AppDatabase
import pl.hedrzak.awarefit.data.photo.ExercisePhotos
import pl.hedrzak.awarefit.data.photo.ProfilePhotos
import pl.hedrzak.awarefit.data.repository.ExerciseRepository
import pl.hedrzak.awarefit.data.repository.UserRepository
import pl.hedrzak.awarefit.domain.calc.ExerciseFilter
import pl.hedrzak.awarefit.domain.calc.filterExercises

@RunWith(AndroidJUnit4::class)
class ExerciseRepositoryTest {
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private lateinit var database: AppDatabase
    private lateinit var repository: ExerciseRepository

    @Before
    fun open() = runBlocking {
        context.deleteDatabase(TEST_FILE)
        database = AppDatabase.create(context, TEST_FILE)
        val users = UserRepository(database, ProfilePhotos(context, TEST_FILE), ExercisePhotos(context, TEST_FILE))
        users.enterAsGuest()
        repository = ExerciseRepository(database, users, ExercisePhotos(context, TEST_FILE))
    }

    @After
    fun close() {
        database.close()
        context.deleteDatabase(TEST_FILE)
    }

    @Test
    fun filtr_partii_i_funkcji_zgadza_sie_z_baza() = runBlocking {
        val catalog = repository.observeCatalog().first()
        val chest = catalog.groups.first { it.name == "Klatka piersiowa" }.id
        val triceps = catalog.groups.first { it.name == "Triceps" }.id
        val primary = "SELECT DISTINCT em.exercise_id FROM exercise_muscle em JOIN muscle m ON m.id = em.muscle_id " +
            "WHERE em.weight = 1 AND m.group_id IN ($chest, $triceps)"

        val both = ExerciseFilter(groupIds = setOf(chest, triceps))
        assertEquals(count("SELECT COUNT(*) FROM ($primary)"), filterExercises(catalog.exercises, both).size)

        val function = catalog.functions.first { it.groupId == triceps }.id
        assertEquals(
            count(
                "SELECT COUNT(*) FROM ($primary) p JOIN exercise_function f " +
                    "ON f.exercise_id = p.exercise_id AND f.muscle_function_id = $function",
            ),
            filterExercises(catalog.exercises, both.copy(functionId = function)).size,
        )
        assertEquals(25, filterExercises(catalog.exercises, ExerciseFilter(isCardio = true)).size)
    }

    @Test
    fun domowe_sa_oznaczone_a_silowniane_zostaja() = runBlocking {
        val exercises = repository.observeCatalog().first().exercises
        assertEquals(94, exercises.count { it.isHome })
        val visible = filterExercises(exercises, ExerciseFilter(hidesHome = true)).map { it.name }
        assertEquals(exercises.size - 94, visible.size)
        assertTrue("Pompki" !in visible && "Burpee („padnij, powstań”)" !in visible)
        assertTrue(visible.containsAll(listOf("Podciąganie nachwytem", "Dipy na klatkę", "Deska przodem (plank)")))
    }

    @Test
    fun balans_liczy_barki_raz_z_najwieksza_waga() = runBlocking {
        val profile = repository.observeMuscleProfile().first()
        assertEquals(listOf(14, 30), listOf(profile.groups.size, profile.functions.size))
        val shoulders = profile.groups.first { it.name == "Barki" }.id
        val several = "SELECT em.exercise_id FROM exercise_muscle em JOIN muscle m ON m.id = em.muscle_id " +
            "WHERE m.group_id = $shoulders GROUP BY em.exercise_id HAVING COUNT(*) > 1 AND MAX(em.weight) = 1"
        assertTrue(count("SELECT COUNT(*) FROM ($several)") > 0)
        val exerciseId = count("$several LIMIT 1").toLong()
        assertEquals(1.0, profile.groupWeights.getValue(exerciseId).getValue(shoulders), 0.0)
        assertEquals(setOf(0.5, 1.0), profile.groupWeights.values.flatMap { it.values }.toSet())
    }

    @Test
    fun szczegoly_i_zrodla_maja_dane() = runBlocking {
        val details = repository.getDetails(1)!!
        assertEquals(listOf("Klatka piersiowa"), details.primaryMuscles)
        assertTrue("Bark przód" in details.secondaryMuscles)
        assertEquals(listOf("frame-1.svg", "frame-3.svg"), details.imagePaths.map { it.substringAfterLast('/') })
        assertEquals(4, details.instructionSteps.size)
        assertEquals(76, repository.getAttributions().size)
    }

    private fun count(sql: String): Int =
        database.openHelper.readableDatabase.query(sql).use {
            it.moveToFirst()
            it.getInt(0)
        }

    private companion object {
        const val TEST_FILE = "exercise-test.db"
    }
}
