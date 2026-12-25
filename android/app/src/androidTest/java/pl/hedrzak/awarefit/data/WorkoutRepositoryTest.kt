package pl.hedrzak.awarefit.data

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import pl.hedrzak.awarefit.data.db.AppDatabase
import pl.hedrzak.awarefit.data.photo.ProfilePhotos
import pl.hedrzak.awarefit.data.repository.SessionRepository
import pl.hedrzak.awarefit.data.repository.UserRepository
import pl.hedrzak.awarefit.data.repository.WorkoutRepository
import pl.hedrzak.awarefit.domain.model.SetValues

@RunWith(AndroidJUnit4::class)
class WorkoutRepositoryTest {
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private lateinit var database: AppDatabase
    private lateinit var sessions: SessionRepository
    private lateinit var workouts: WorkoutRepository

    @Before
    fun open() = runBlocking {
        context.deleteDatabase(TEST_FILE)
        database = AppDatabase.create(context, TEST_FILE)
        val users = UserRepository(database, ProfilePhotos(context, TEST_FILE))
        sessions = SessionRepository(database, users)
        workouts = WorkoutRepository(database, users)
        users.enterAsGuest()
    }

    @After
    fun close() {
        database.close()
        context.deleteDatabase(TEST_FILE)
    }

    @Test
    fun trwajacy_trening_wchodzi_do_historii_dopiero_po_zapisie() = runBlocking {
        start(1, 2)
        confirm(0, SetValues(weightKg = 100.0, reps = 5, rir = 2))
        val activeId = sessions.observeSession().first()!!.workoutId
        assertTrue(workouts.observeHistory().first().isEmpty())
        assertTrue(workouts.observeHistoryOf(1).first().isEmpty())
        // Usuwanie z historii nie może skasować trwającego treningu.
        workouts.deleteWorkout(activeId)
        assertNotNull(sessions.observeSession().first())

        sessions.save("Push", 600)
        val saved = workouts.observeHistory().first().single()
        assertEquals(listOf(activeId, "Push", 600L), listOf(saved.id, saved.title, saved.durationSeconds))
        assertNull(saved.planName)
        assertEquals(listOf(1L), saved.exercises.map { it.exerciseId })
        assertEquals(SetValues(weightKg = 100.0, reps = 5, rir = 2), saved.exercises.single().sets.single().values)
        // Ćwiczenie bez zatwierdzonej serii nie ma historii.
        assertTrue(workouts.observeHistoryOf(2).first().isEmpty())
    }

    @Test
    fun historia_jest_od_najnowszego_i_nie_pokazuje_cudzych_treningow() = runBlocking {
        val ids = List(3) { save("Trening $it", 1) }
        execute("UPDATE workout SET started_at = 5000 WHERE id = ${ids[0]}")
        execute("UPDATE workout SET started_at = 1000 WHERE id = ${ids[1]}")
        execute("UPDATE workout SET started_at = 3000 WHERE id = ${ids[2]}")
        execute("INSERT INTO user (id, is_guest, username, password_hash, created_at) VALUES (2, 0, 'inny', 'x', 0)")
        execute("UPDATE workout SET owner_user_id = 2 WHERE id = ${ids[2]}")

        assertEquals(listOf(ids[0], ids[1]), workouts.observeHistory().first().map { it.id })
        assertEquals(listOf(ids[0], ids[1]), workouts.observeHistoryOf(1).first().map { it.id })
        workouts.deleteWorkout(ids[2])
        assertEquals(3, count("SELECT COUNT(*) FROM workout"))
    }

    @Test
    fun masa_ciala_pochodzi_z_ostatniego_pomiaru_przed_treningiem() = runBlocking {
        val ids = List(2) { save("Trening $it", 1) }
        execute("UPDATE workout SET started_at = 1500 WHERE id = ${ids[0]}")
        execute("UPDATE workout SET started_at = 500 WHERE id = ${ids[1]}")
        execute("INSERT INTO measurement (owner_user_id, measured_at, weight_kg) VALUES (1, 1000, 80), (1, 2000, 90)")
        execute("INSERT INTO measurement (owner_user_id, measured_at, waist_cm) VALUES (1, 1200, 90)")

        assertEquals(listOf(80.0, null), workouts.observeHistory().first().map { it.bodyWeightKg })
    }

    @Test
    fun usuniecie_treningu_usuwa_jego_cwiczenia_i_serie() = runBlocking {
        val removed = save("Usuwany", 1, 2)
        val kept = save("Zostaje", 1)
        workouts.deleteWorkout(removed)

        assertEquals(listOf(kept), workouts.observeHistory().first().map { it.id })
        assertEquals(1, count("SELECT COUNT(*) FROM workout_exercise"))
        assertEquals(1, count("SELECT COUNT(*) FROM workout_set"))
    }

    private suspend fun start(vararg exerciseIds: Long) {
        sessions.startEmpty()
        sessions.addExercises(exerciseIds.toList())
    }

    private suspend fun confirm(index: Int, values: SetValues) {
        val set = sessions.observeSession().first()!!.exercises[index].sets.single()
        sessions.updateSet(set.id) { values }
        assertNull(sessions.confirmSet(set.id))
    }

    private suspend fun save(title: String, vararg exerciseIds: Long): Long {
        start(*exerciseIds)
        exerciseIds.indices.forEach { confirm(it, SetValues(weightKg = 50.0, reps = 5)) }
        val id = sessions.observeSession().first()!!.workoutId
        assertTrue(sessions.save(title, 60))
        return id
    }

    private fun execute(sql: String) = database.openHelper.writableDatabase.execSQL(sql)

    private fun count(sql: String): Int = database.openHelper.writableDatabase.query(sql).use {
        it.moveToFirst()
        it.getInt(0)
    }

    private companion object {
        const val TEST_FILE = "workout-test.db"
    }
}
