package pl.hedrzak.awarefit.data

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import pl.hedrzak.awarefit.data.db.AppDatabase
import pl.hedrzak.awarefit.data.photo.ExercisePhotos
import pl.hedrzak.awarefit.data.photo.ProfilePhotos
import pl.hedrzak.awarefit.data.repository.SessionRepository
import pl.hedrzak.awarefit.data.repository.UserRepository
import pl.hedrzak.awarefit.data.repository.WorkoutRepository
import pl.hedrzak.awarefit.domain.model.SetValues
import pl.hedrzak.awarefit.domain.model.WorkoutSet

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
        val users = UserRepository(database, ProfilePhotos(context, TEST_FILE), ExercisePhotos(context, TEST_FILE))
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

    @Test
    fun zmiana_danych_treningu_przestawia_go_w_historii() = runBlocking {
        val first = save("Pierwszy", 1)
        val second = save("Drugi", 1)
        assertEquals(listOf(second, first), workouts.observeHistory().first().map { it.id })

        val startedAt = workouts.getWorkout(second)!!.startedAt - DAY
        assertTrue(workouts.updateWorkout(second, " Push B ", " Lekko ", startedAt, durationSeconds = 3500, exercisesOf(second)))
        val changed = workouts.observeHistory().first().last()
        assertEquals(
            listOf(second, "Push B", "Lekko", startedAt, 3500L),
            listOf(changed.id, changed.title, changed.note, changed.startedAt, changed.durationSeconds),
        )
        // Bez podanego czasu zostaje poprzedni, a pusta notatka znika.
        workouts.updateWorkout(second, "Push B", " ", startedAt, durationSeconds = null, exercisesOf(second))
        val again = workouts.getWorkout(second)!!
        assertEquals(listOf(null, 3500L), listOf(again.note, again.durationSeconds))
        assertFalse(workouts.updateWorkout(99, "Nie ma", "", startedAt, null, exercisesOf(second)))
    }

    @Test
    fun edycja_serii_zmienia_dodaje_i_usuwa_bez_ruszania_celow() = runBlocking {
        val id = save("Push", 1)
        val exercise = workouts.getWorkout(id)!!.exercises.single()
        workouts.saveSets(exercise.id, exercise.sets + set(-1, 60.0) + set(-2, 70.0))
        execute("UPDATE workout_set SET target_reps_min = 8")
        val saved = workouts.getWorkout(id)!!.exercises.single().sets
        assertEquals(listOf(50.0, 60.0, 70.0), saved.map { it.values.weightKg })

        assertTrue(workouts.saveSets(exercise.id, listOf(saved[0], saved[2].copy(values = SetValues(75.0, reps = 6, rir = 1)))))
        val after = workouts.observeHistory().first().single().exercises.single().sets
        assertEquals(listOf(saved[0].id, saved[2].id), after.map { it.id })
        assertEquals(SetValues(75.0, reps = 6, rir = 1), after[1].values)
        assertTrue(after.all { it.isDone })
        assertEquals(2, count("SELECT COUNT(*) FROM workout_set WHERE target_reps_min = 8"))
        assertEquals(1, count("SELECT MAX(position) FROM workout_set"))
    }

    @Test
    fun dodane_cwiczenie_stoi_na_koncu_a_usuniecie_ostatniego_usuwa_trening() = runBlocking {
        val id = save("Push", 1, 2)
        assertTrue(workouts.addExercise(id, 3, listOf(set(-1, 40.0))))
        val exercises = workouts.getWorkout(id)!!.exercises
        assertEquals(listOf(1L, 2L, 3L), exercises.map { it.exerciseId })
        assertEquals(40.0, exercises.last().sets.single().values.weightKg)

        workouts.deleteExercise(exercises[0].id)
        assertEquals(listOf(2L, 3L), workouts.observeHistory().first().single().exercises.map { it.exerciseId })
        assertEquals(0, count("SELECT MIN(position) FROM workout_exercise"))
        workouts.deleteExercise(exercises[1].id)
        workouts.deleteExercise(exercises[2].id)
        assertTrue(workouts.observeHistory().first().isEmpty())
        assertEquals(0, count("SELECT COUNT(*) FROM workout"))
    }

    @Test
    fun edycja_trwajacego_treningu_zostawia_niezatwierdzone_serie_i_stoper() = runBlocking {
        start(1, 2)
        confirm(0, SetValues(weightKg = 50.0, reps = 5))
        val exerciseId = sessions.observeSession().first()!!.exercises[0].id
        sessions.addSet(exerciseId)
        val id = sessions.observeSession().first()!!.workoutId
        // W edycji są tylko zatwierdzone serie, tak jak w podsumowaniu.
        val exercise = workouts.getWorkout(id)!!.exercises.single()
        workouts.saveSets(exercise.id, listOf(set(-1, 55.0), set(-2, 60.0)))
        workouts.updateWorkout(id, "Push", "Notatka", 1000, durationSeconds = 1800, exercisesOf(id))
        // Ćwiczenie z trwającego treningu usuwa repozytorium sesji.
        workouts.deleteExercise(exercise.id)

        val session = sessions.observeSession().first()!!
        assertEquals(listOf(false, true, true), session.exercises[0].sets.map { it.isDone })
        assertEquals(listOf("Push", "Notatka", 1000L, 1800L), listOf(session.title, session.note, session.startedAt, session.durationSeconds))
        assertTrue(session.runningSince!! > 1000)
        assertTrue(sessions.save("Push", 1800))
        assertEquals(listOf(55.0, 60.0), workouts.observeHistory().first().single().exercises.single().sets.map { it.values.weightKg })
    }

    @Test
    fun rekordy_trwajacego_treningu_licza_sie_wzgledem_wczesniejszych_dat() = runBlocking {
        val earlier = save("Wczesny", 1)
        val later = save("Późny", 1)
        execute("UPDATE workout SET started_at = 1000 WHERE id = $earlier")
        execute("UPDATE workout SET started_at = 9000 WHERE id = $later")
        execute("UPDATE workout_set SET weight_kg = 90 WHERE workout_exercise_id = (SELECT id FROM workout_exercise WHERE workout_id = $later)")
        start(1)
        confirm(0, SetValues(weightKg = 60.0, reps = 5))
        assertTrue(sessions.observeSession().first()!!.records.isEmpty())
        val active = sessions.observeSession().first()!!.workoutId
        workouts.updateWorkout(active, "Dawny", "", 5000, null, exercisesOf(active))
        assertTrue(sessions.observeSession().first()!!.records.isNotEmpty())
    }

    @Test
    fun cudzego_treningu_nie_da_sie_zmienic() = runBlocking {
        val id = save("Cudzy", 1)
        val exercise = workouts.getWorkout(id)!!.exercises.single()
        execute("INSERT INTO user (id, is_guest, username, password_hash, created_at) VALUES (2, 0, 'inny', 'x', 0)")
        execute("UPDATE workout SET owner_user_id = 2")

        assertNull(workouts.getWorkout(id))
        assertFalse(workouts.updateWorkout(id, "Mój", "", 0, 1, listOf(exercise)))
        assertFalse(workouts.saveSets(exercise.id, listOf(set(-1, 1.0))))
        assertFalse(workouts.addExercise(id, 2, listOf(set(-1, 1.0))))
        workouts.deleteExercise(exercise.id)
        assertEquals(1, count("SELECT COUNT(*) FROM workout_set WHERE weight_kg = 50"))
        assertEquals(1, count("SELECT COUNT(*) FROM workout WHERE title = 'Cudzy' AND duration_seconds = 60"))
    }

    @Test
    fun edycja_zapisuje_asyste_dystans_i_czas() = runBlocking {
        val id = save("Pull", 1)
        val values = listOf(
            SetValues(assistKg = 20.0, reps = 8),
            SetValues(distanceM = 5000, durationSeconds = 1500),
        )
        assertTrue(workouts.addExercise(id, 2, values.mapIndexed { i, it -> WorkoutSet(-1L - i, isDone = true, it) }))
        val added = workouts.getWorkout(id)!!.exercises[1]
        assertEquals(values, added.sets.map { it.values })

        // Zmiana asysty na ciężar nie może zostawić obu.
        val changed = SetValues(weightKg = 5.0, reps = 8)
        assertTrue(workouts.saveSets(added.id, listOf(added.sets[0].copy(values = changed))))
        assertEquals(listOf(changed), workouts.getWorkout(id)!!.exercises[1].sets.map { it.values })
    }

    @Test
    fun edycja_calego_treningu_zmienia_usuwa_i_dodaje_cwiczenia_naraz() = runBlocking {
        val id = save("Push", 1, 2, 3)
        val (first, second, third) = exercisesOf(id)
        val changed = first.copy(sets = listOf(first.sets[0].copy(values = SetValues(80.0, reps = 3)), set(-1, 85.0)))
        val added = third.copy(id = -2, exerciseId = 4, sets = listOf(set(-3, 20.0)))
        val saved = workouts.getWorkout(id)!!
        assertTrue(workouts.updateWorkout(id, "Push", "", saved.startedAt, null, listOf(changed, third, added)))

        val after = exercisesOf(id)
        assertEquals(listOf(1L, 3L, 4L), after.map { it.exerciseId })
        assertEquals(listOf(first.id, third.id), after.take(2).map { it.id })
        assertEquals(listOf(80.0, 85.0), after[0].sets.map { it.values.weightKg })
        assertEquals(third.sets, after[1].sets)
        assertEquals(0, count("SELECT COUNT(*) FROM workout_set WHERE workout_exercise_id = ${second.id}"))
        assertEquals(3, count("SELECT COUNT(DISTINCT position) FROM workout_exercise WHERE workout_id = $id"))
    }

    @Test
    fun edycja_trwajacego_treningu_zostawia_cwiczenie_bez_zatwierdzonej_serii() = runBlocking {
        start(1, 2, 3)
        confirm(0, SetValues(weightKg = 50.0, reps = 5))
        confirm(1, SetValues(weightKg = 60.0, reps = 5))
        val id = sessions.observeSession().first()!!.workoutId
        val shown = exercisesOf(id)
        assertEquals(listOf(1L, 2L), shown.map { it.exerciseId })

        assertTrue(workouts.updateWorkout(id, "", "", 1000, null, shown.drop(1)))
        val left = sessions.observeSession().first()!!.exercises
        assertEquals(listOf(2L, 3L), left.map { it.exerciseId })
        assertFalse(left[1].sets.single().isDone)
    }

    @Test
    fun zamiana_w_zapisanym_treningu_zostaje_na_miejscu_z_nowymi_seriami() = runBlocking {
        val id = save("Push", 1, 2)
        val other = save("Push", 1)
        val first = exercisesOf(id).first()
        execute("UPDATE workout_exercise SET note = 'Dawna' WHERE id = ${first.id}")
        assertTrue(workouts.replaceExercise(first.id, 3, listOf(set(-1, 20.0), set(-2, 22.5))))

        val after = exercisesOf(id)
        assertEquals(listOf(3L, 2L), after.map { it.exerciseId })
        assertEquals(listOf(20.0, 22.5), after[0].sets.map { it.values.weightKg })
        assertNull(after[0].note)
        assertEquals(listOf(1L), exercisesOf(other).map { it.exerciseId })
        assertFalse(workouts.replaceExercise(999, 3, listOf(set(-1, 20.0))))
    }

    @Test
    fun zamiana_w_podsumowaniu_usuwa_tez_niezatwierdzone_serie() = runBlocking {
        start(1)
        confirm(0, SetValues(weightKg = 50.0, reps = 5))
        val exerciseId = sessions.observeSession().first()!!.exercises[0].id
        sessions.addSet(exerciseId)
        assertTrue(workouts.replaceExercise(exerciseId, 3, listOf(set(-1, 20.0))))
        val exercise = sessions.observeSession().first()!!.exercises.single()
        assertEquals(3L, exercise.exerciseId)
        assertEquals(listOf(true), exercise.sets.map { it.isDone })
    }

    @Test
    fun edycja_calego_treningu_zapisuje_notatki_i_zamiane() = runBlocking {
        val id = save("Push", 1, 2)
        val (first, second) = exercisesOf(id)
        val replaced = first.copy(exerciseId = 3, note = null, sets = listOf(set(-1, 30.0)))
        val noted = second.copy(note = " Wąski chwyt ")
        val added = second.copy(id = -2, exerciseId = 4, note = "Nowe", sets = listOf(set(-3, 20.0)))
        assertTrue(workouts.updateWorkout(id, "Push", "", 1000, null, listOf(replaced, noted, added)))

        val after = exercisesOf(id)
        assertEquals(listOf(3L, 2L, 4L), after.map { it.exerciseId })
        assertEquals(listOf(null, "Wąski chwyt", "Nowe"), after.map { it.note })
        assertEquals(listOf(30.0), after[0].sets.map { it.values.weightKg })
        workouts.updateWorkout(id, "Push", "", 1000, null, after.map { it.copy(note = null) })
        assertEquals(listOf(null, null, null), exercisesOf(id).map { it.note })
    }

    private suspend fun exercisesOf(workoutId: Long) = workouts.getWorkout(workoutId)!!.exercises

    private fun set(id: Long, weightKg: Double) = WorkoutSet(id, isDone = true, SetValues(weightKg = weightKg, reps = 5))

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
        const val DAY = 86_400_000L
    }
}
