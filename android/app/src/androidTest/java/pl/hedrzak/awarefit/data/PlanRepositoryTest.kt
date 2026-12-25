package pl.hedrzak.awarefit.data

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import pl.hedrzak.awarefit.data.db.AppDatabase
import pl.hedrzak.awarefit.data.photo.ExercisePhotos
import pl.hedrzak.awarefit.data.photo.ProfilePhotos
import pl.hedrzak.awarefit.data.repository.PlanRepository
import pl.hedrzak.awarefit.data.repository.SystemSaveResult
import pl.hedrzak.awarefit.data.repository.UserRepository
import pl.hedrzak.awarefit.domain.model.Plan
import pl.hedrzak.awarefit.domain.model.PlanSet
import pl.hedrzak.awarefit.domain.validation.NameError

@RunWith(AndroidJUnit4::class)
class PlanRepositoryTest {
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private lateinit var database: AppDatabase
    private lateinit var plans: PlanRepository

    @Before
    fun open() = runBlocking {
        context.deleteDatabase(TEST_FILE)
        database = AppDatabase.create(context, TEST_FILE)
        val users = UserRepository(database, ProfilePhotos(context, TEST_FILE), ExercisePhotos(context, TEST_FILE))
        plans = PlanRepository(database, users)
        users.enterAsGuest()
    }

    @After
    fun close() {
        database.close()
        context.deleteDatabase(TEST_FILE)
    }

    @Test
    fun nazwa_systemu_jest_jedyna() = runBlocking {
        val id = createSystem("Siła")
        assertEquals(SystemSaveResult.Invalid(NameError.TAKEN), plans.saveSystem(0, " SIŁA ", ""))
        assertEquals(SystemSaveResult.Invalid(NameError.BLANK), plans.saveSystem(0, " ", ""))
        // Własna nazwa po zmianie wielkości liter to nie powtórka.
        assertEquals(SystemSaveResult.Saved(id), plans.saveSystem(id, " SIŁA ", " Trzy dni "))
        val system = plans.observeSystem(id).first()!!
        assertEquals("SIŁA" to "Trzy dni", system.name to system.description)
    }

    @Test
    fun plan_zapisuje_sie_i_wczytuje_bez_zmian() = runBlocking {
        val systemId = createSystem("Push Pull Legs")
        // To samo ćwiczenie dwa razy.
        val exercises = plans.getNewExercises(listOf(1, 2)) + plans.getNewExercises(listOf(1))
        val draft = Plan(
            systemId = systemId,
            name = " Push A ",
            weekdays = setOf(4, 1),
            exercises = exercises.mapIndexed { index, it ->
                it.copy(
                    id = -1L - index,
                    restSeconds = if (index == 0) 120 else null,
                    note = if (index == 1) "Powoli" else null,
                    sets = listOf(PlanSet(-1, repsMin = 6, repsMax = 8, rir = 2), PlanSet(-2, repsMin = 10)),
                )
            },
        )
        val id = plans.savePlan(draft)

        val saved = plans.getPlan(id)!!
        assertEquals("Push A", saved.name)
        assertEquals(setOf(1, 4), saved.weekdays)
        assertEquals(listOf(1L, 2L, 1L), saved.exercises.map { it.exerciseId })
        assertEquals(listOf(120, null, null), saved.exercises.map { it.restSeconds })
        assertEquals("Powoli", saved.exercises[1].note)
        assertEquals(PlanSet(repsMin = 10, repsMax = 10), saved.exercises[2].sets[1].copy(id = 0))

        val summary = plans.observeSystem(systemId).first()!!.plans.single()
        assertEquals(listOf(1, 4), summary.weekdays)
        assertEquals(3 to 6, summary.exerciseCount to summary.setCount)
        assertTrue(summary.groupNames.isNotEmpty())
        assertEquals(listOf(120, 180, 180), summary.exercises.map { it.restSeconds })
        assertEquals(listOf(6, 10), summary.exercises[1].sets.map { it.repsMin })
    }

    @Test
    fun zakladka_pokazuje_wybrany_albo_ostatnio_dodany_system() = runBlocking {
        suspend fun shown() = plans.observeOverview().first().selectedSystem?.name
        val first = createSystem("A")
        createSystem("B")
        assertEquals("B", shown())
        plans.selectSystem(first)
        assertEquals("A", shown())
        // Nowy plan bez systemu ma być od razu widoczny.
        val looseId = plans.savePlan(Plan(name = "Luźny"))
        assertNull(shown())
        assertEquals(listOf(looseId), plans.observeOverview().first().selectedPlans.map { it.id })
        // Bez planów poza systemem i bez wyboru pokazuje się pierwszy system.
        plans.deletePlan(looseId)
        assertEquals("A", shown())
    }

    @Test
    fun edycja_planu_zmienia_istniejace_wiersze() = runBlocking {
        val exercises = plans.getNewExercises(listOf(1, 2, 3)).mapIndexed { index, it ->
            it.copy(id = -1L - index, sets = listOf(PlanSet(-1, repsMin = 5), PlanSet(-2, repsMin = 6), PlanSet(-3, repsMin = 7)))
        }
        val id = plans.savePlan(Plan(name = "Plan", exercises = exercises))
        val before = plans.getPlan(id)!!
        val (first, removed, last) = before.exercises

        val added = plans.getNewExercises(listOf(4)).single().copy(id = -1, sets = listOf(PlanSet(-1)))
        val changed = last.copy(note = "Nowa", sets = listOf(last.sets[2].copy(repsMin = 9, repsMax = 9), last.sets[0], PlanSet(-1, rir = 0)))
        assertEquals(id, plans.savePlan(before.copy(name = "Inny", exercises = listOf(changed, first, added))))

        val after = plans.getPlan(id)!!
        assertEquals(listOf(last.id, first.id), after.exercises.take(2).map { it.id })
        assertTrue(after.exercises[2].id > last.id)
        assertEquals(first, after.exercises[1])
        assertEquals(listOf(last.sets[2].id, last.sets[0].id), after.exercises[0].sets.take(2).map { it.id })
        assertEquals(listOf(9, 5, null), after.exercises[0].sets.map { it.repsMin })
        assertEquals(0, after.exercises[0].sets[2].rir)
        assertEquals(0, count("SELECT COUNT(*) FROM plan_exercise WHERE id = ${removed.id}"))
        assertEquals(3 + 3 + 1, count("SELECT COUNT(*) FROM plan_set"))
    }

    @Test
    fun usuniecie_systemu_usuwa_jego_plany_a_innych_nie() = runBlocking {
        val systemId = createSystem("Do usunięcia")
        val exercise = plans.getNewExercises(listOf(1)).single().copy(id = -1, sets = listOf(PlanSet(-1)))
        val inside = plans.savePlan(Plan(systemId = systemId, name = "W systemie", weekdays = setOf(1), exercises = listOf(exercise)))
        val outside = plans.savePlan(Plan(name = "Luźny"))

        plans.deleteSystem(systemId)

        val overview = plans.observeOverview().first()
        assertTrue(overview.systems.isEmpty())
        assertEquals(listOf(outside), overview.loosePlans.map { it.id })
        assertNull(plans.getPlan(inside))
        assertEquals(0, count("SELECT (SELECT COUNT(*) FROM plan_set) + (SELECT COUNT(*) FROM plan_day) + (SELECT COUNT(*) FROM plan_exercise)"))

        plans.deletePlan(outside)
        assertTrue(plans.observeOverview().first().loosePlans.isEmpty())
    }

    @Test
    fun usuniecie_planu_zostawia_trening() = runBlocking {
        val exercise = plans.getNewExercises(listOf(1)).single().copy(id = -1, sets = listOf(PlanSet(-1)))
        val id = plans.savePlan(Plan(name = "Plan", exercises = listOf(exercise)))
        database.openHelper.writableDatabase.execSQL(
            "INSERT INTO workout (owner_user_id, plan_id, plan_name, title, started_at, duration_seconds) VALUES (1, $id, 'Plan', 'T', 1, 1)",
        )
        plans.deletePlan(id)
        assertEquals(1, count("SELECT COUNT(*) FROM workout WHERE plan_id IS NULL AND plan_name = 'Plan'"))
    }

    private suspend fun createSystem(name: String): Long = (plans.saveSystem(0, name, "") as SystemSaveResult.Saved).id

    private fun count(sql: String): Int = database.openHelper.readableDatabase.query(sql).use {
        it.moveToFirst()
        it.getInt(0)
    }

    private companion object {
        const val TEST_FILE = "plan_test.db"
    }
}
