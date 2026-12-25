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
import pl.hedrzak.awarefit.data.repository.ExerciseRepository
import pl.hedrzak.awarefit.data.repository.PlanRepository
import pl.hedrzak.awarefit.data.repository.SessionRepository
import pl.hedrzak.awarefit.data.repository.StartResult
import pl.hedrzak.awarefit.data.repository.SystemSaveResult
import pl.hedrzak.awarefit.data.repository.UserRepository
import pl.hedrzak.awarefit.domain.model.ActiveSession
import pl.hedrzak.awarefit.domain.model.LogType
import pl.hedrzak.awarefit.domain.model.Plan
import pl.hedrzak.awarefit.domain.model.PlanSet
import pl.hedrzak.awarefit.domain.model.RecordType
import pl.hedrzak.awarefit.domain.model.SetField
import pl.hedrzak.awarefit.domain.model.SetValues

@RunWith(AndroidJUnit4::class)
class SessionRepositoryTest {
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private lateinit var database: AppDatabase
    private lateinit var users: UserRepository
    private lateinit var sessions: SessionRepository
    private lateinit var plans: PlanRepository

    @Before
    fun open() = runBlocking {
        context.deleteDatabase(TEST_FILE)
        connect()
        users.enterAsGuest()
    }

    @After
    fun close() {
        database.close()
        context.deleteDatabase(TEST_FILE)
    }

    private fun connect() {
        database = AppDatabase.create(context, TEST_FILE)
        users = UserRepository(database, ProfilePhotos(context, TEST_FILE), ExercisePhotos(context, TEST_FILE))
        sessions = SessionRepository(database, users)
        plans = PlanRepository(database, users)
    }

    @Test
    fun drugi_trening_nie_startuje_bez_zgody() = runBlocking {
        assertEquals(StartResult.STARTED, sessions.startEmpty())
        val first = session().workoutId
        assertEquals(StartResult.CONFLICT, sessions.startEmpty())
        assertEquals(first, session().workoutId)

        assertEquals(StartResult.STARTED, sessions.startEmpty(replaceActive = true))
        assertTrue(session().workoutId != first)
        assertEquals(1, count("SELECT COUNT(*) FROM workout"))
    }

    @Test
    fun trening_z_planu_ma_jego_serie_cele_i_przerwy() = runBlocking {
        save(1L to listOf(SetValues(weightKg = 100.0, reps = 5, rir = 1)))
        sessions.startEmpty()
        sessions.addExercises(listOf(2))
        sessions.setRestSeconds(session().exercises.single().id, 90)
        sessions.discard()

        val planId = createPlan()
        assertEquals(StartResult.STARTED, sessions.startPlan(planId))
        val session = session()
        assertEquals(listOf("Push A", "Push A", "PPL"), listOf(session.title, session.planName, session.systemName))
        // Przerwa: z planu, domyślna użytkownika, 3:00.
        assertEquals(listOf(120, 90, 180), session.exercises.map { it.restSeconds })
        assertEquals(listOf(2, 1, 1), session.exercises.map { it.sets.size })
        assertEquals(1, count("SELECT COUNT(*) FROM workout_exercise WHERE note = 'Powoli'"))

        val (range, single) = session.exercises[0].sets
        assertEquals(PlanSet(repsMin = 6, repsMax = 8, rir = 2), range.target)
        assertNull(session.exercises[1].sets.single().target)
        // Ciężar i powtórzenia ✓ przyjmuje z poprzedniego treningu, a RIR z planu.
        assertNull(sessions.confirmSet(range.id))
        sessions.updateSet(single.id) { it.copy(weightKg = 90.0) }
        assertNull(sessions.confirmSet(single.id))
        assertEquals(
            listOf(SetValues(weightKg = 100.0, reps = 5, rir = 2), SetValues(weightKg = 90.0, reps = 10)),
            session().exercises[0].sets.map { it.values },
        )
        assertEquals(StartResult.CONFLICT, sessions.startPlan(planId))
        assertEquals(StartResult.PLAN_MISSING, sessions.startPlan(planId + 1, replaceActive = true))
        assertEquals(session.workoutId, session().workoutId)
    }

    @Test
    fun usuniecie_planu_nie_zmienia_treningu() = runBlocking {
        val planId = createPlan()
        sessions.startPlan(planId)
        val before = session()
        val set = before.exercises[0].sets[0]
        sessions.updateSet(set.id) { SetValues(weightKg = 100.0, reps = 7) }
        sessions.confirmSet(set.id)
        val done = session()

        plans.deleteSystem(plans.getPlan(planId)!!.systemId!!)
        assertEquals(done, session())
        assertTrue(sessions.save("Push A", 60))
        assertEquals(1, count("SELECT COUNT(*) FROM workout WHERE plan_name = 'Push A' AND system_name = 'PPL' AND plan_id IS NULL"))
        assertEquals(1, count("SELECT COUNT(*) FROM workout_set WHERE target_reps_max = 8 AND is_done = 1"))
    }

    @Test
    fun plan_bez_cwiczen_zaczyna_pusty_trening_z_nazwa() = runBlocking {
        assertEquals(StartResult.STARTED, sessions.startPlan(plans.savePlan(Plan(name = "Luźny"))))
        val session = session()
        assertEquals(emptyList<Any>(), session.exercises)
        assertEquals("Luźny" to null, session.planName to session.systemName)
    }

    @Test
    fun zmiana_planu_w_trakcie_nie_rusza_treningu() = runBlocking {
        val planId = createPlan()
        sessions.startEmpty()
        val emptyId = session().workoutId
        assertEquals(StartResult.STARTED, sessions.startPlan(planId, replaceActive = true))
        val before = session()
        assertTrue(before.workoutId != emptyId)
        assertEquals(1, count("SELECT COUNT(*) FROM workout"))

        val plan = plans.getPlan(planId)!!
        plans.savePlan(plan.copy(name = "Inny", exercises = plan.exercises.take(1).map { it.copy(restSeconds = 30, sets = it.sets.take(1)) }))
        val after = session()
        assertEquals("Push A", after.planName)
        assertEquals(before.exercises.map { it.sets to it.restSeconds }, after.exercises.map { it.sets to it.restSeconds })
        assertEquals(before.exercises.map { it.plannedSetCount }, after.exercises.map { it.plannedSetCount })
    }

    @Test
    fun liczba_serii_planu_nie_zalezy_od_celow_i_zmian_w_treningu() = runBlocking {
        val exercise = plans.getNewExercises(listOf(PLANK_ID)).single()
        val planId = plans.savePlan(
            Plan(name = "Plan", exercises = listOf(exercise.copy(id = -1, sets = listOf(PlanSet(-1, durationSeconds = 60), PlanSet(-2), PlanSet(-3))))),
        )
        sessions.startPlan(planId)
        val sets = session().exercises.single().sets
        assertEquals(listOf(PlanSet(durationSeconds = 60), null, null), sets.map { it.target })
        sessions.deleteSet(sets[2].id)
        assertEquals(3, session().exercises.single().plannedSetCount)
        assertNull(sessions.confirmSet(sets[0].id))
        assertEquals(60, session().exercises.single().sets[0].values.durationSeconds)
        assertNotNull(session().rest)
        // Po ostatniej serii planu nie ma na co odpoczywać.
        sessions.updateSet(sets[1].id) { it.copy(durationSeconds = 50) }
        assertNull(sessions.confirmSet(sets[1].id))
        assertNull(session().rest)
    }

    private suspend fun createPlan(): Long {
        val system = plans.saveSystem(0, "PPL", "") as SystemSaveResult.Saved
        val exercises = plans.getNewExercises(listOf(1, 2, 3)).mapIndexed { index, it ->
            it.copy(
                id = -1L - index,
                restSeconds = if (index == 0) 120 else null,
                note = if (index == 0) "Powoli" else null,
                sets = when (index) {
                    0 -> listOf(PlanSet(-1, repsMin = 6, repsMax = 8, rir = 2), PlanSet(-2, repsMin = 10))
                    1 -> listOf(PlanSet(-1))
                    else -> emptyList()
                },
            )
        }
        return plans.savePlan(Plan(systemId = system.id, name = "Push A", exercises = exercises))
    }

    @Test
    fun zapis_usuwa_niezatwierdzone_serie_i_puste_cwiczenia() = runBlocking {
        sessions.startEmpty()
        sessions.addExercises(listOf(1, 2, 1))
        val (bench, skipped, again) = session().exercises
        sessions.addSet(bench.id)
        sessions.addSet(bench.id)
        val (first, second, third) = session().exercises.first().sets
        // Druga seria zostaje pusta, więc po zapisie trzecia ma dostać jej miejsce.
        listOf(first, third, again.sets.single()).forEach {
            sessions.updateSet(it.id) { SetValues(weightKg = 100.0, reps = 8) }
            assertNull(sessions.confirmSet(it.id))
        }

        assertTrue(sessions.save("  Klatka  ", 125))

        assertNull(sessions.observeSession().first())
        assertEquals(1, count("SELECT COUNT(*) FROM workout WHERE title = 'Klatka' AND duration_seconds = 125"))
        assertEquals(0, count("SELECT COUNT(*) FROM workout_set WHERE id = ${second.id}"))
        assertEquals(0, count("SELECT COUNT(*) FROM workout_exercise WHERE id = ${skipped.id}"))
        assertEquals(1, count("SELECT position FROM workout_set WHERE id = ${third.id}"))
        assertEquals(1, count("SELECT position FROM workout_exercise WHERE id = ${again.id}"))
        assertEquals(3, count("SELECT COUNT(*) FROM workout_set"))
    }

    @Test
    fun poprzednio_bierze_ostatni_trening_i_numer_serii() = runBlocking {
        save(1L to listOf(SetValues(weightKg = 90.0, reps = 10)))
        save(1L to listOf(SetValues(weightKg = 100.0, reps = 8, rir = 2), SetValues(weightKg = 95.0, reps = 8)))
        // Późniejszy trening bez tego ćwiczenia niczego nie zmienia.
        save(2L to listOf(SetValues(weightKg = 20.0, reps = 12)))

        sessions.startEmpty()
        sessions.addExercises(listOf(1, 3, 1))
        val bench = session().exercises.first()
        sessions.addSet(bench.id)
        sessions.addSet(bench.id)

        val (first, other, again) = session().exercises
        assertEquals(listOf(100.0, 95.0, null), first.sets.map { it.previous?.weightKg })
        assertNull(other.sets.single().previous)
        assertNull(again.sets.single().previous)

        // Puste pola przyjmują podpowiedź, wpisane zostają.
        sessions.updateSet(first.sets[1].id) { it.copy(reps = 6) }
        assertNull(sessions.confirmSet(first.sets[0].id))
        assertNull(sessions.confirmSet(first.sets[1].id))
        assertEquals(SetField.WEIGHT, sessions.confirmSet(first.sets[2].id))
        val sets = session().exercises.first().sets
        assertEquals(SetValues(weightKg = 100.0, reps = 8, rir = 2), sets[0].values)
        assertEquals(SetValues(weightKg = 95.0, reps = 6), sets[1].values)
        assertEquals(SetValues(), sets[2].values)
    }

    @Test
    fun zatwierdzenie_serii_zaczyna_przerwe_a_cofniecie_ja_konczy() = runBlocking {
        sessions.startEmpty()
        sessions.addExercises(listOf(1, 2))
        val (bench, other) = session().exercises
        sessions.addSet(bench.id)
        val (first, second) = session().exercises.first().sets
        listOf(first, second).forEach { set ->
            sessions.updateSet(set.id) { SetValues(weightKg = 100.0, reps = 8) }
        }
        assertNull(session().rest)
        sessions.setRestSeconds(bench.id, 90)
        sessions.confirmSet(first.id)
        assertEquals(90, session().rest?.totalSeconds)
        assertEquals(bench.id, session().rest?.workoutExerciseId)
        sessions.confirmSet(second.id)

        // Wcześniejsza seria nie jest tą, po której trwa przerwa.
        sessions.shiftRest(-15)
        val resting = session().rest
        sessions.reopenSet(first.id)
        sessions.confirmSet(first.id)
        assertEquals(resting, session().rest)
        sessions.reopenSet(first.id)
        sessions.reopenSet(second.id)
        assertNull(session().rest)

        sessions.confirmSet(first.id)
        sessions.deleteExercise(other.id)
        assertNotNull(session().rest)
        sessions.deleteExercise(bench.id)
        assertNull(session().rest)
    }

    @Test
    fun przerwa_wstrzymuje_sie_i_przezywa_zamkniecie_aplikacji() = runBlocking {
        sessions.startEmpty()
        sessions.addExercises(listOf(1))
        val set = session().exercises.single().sets.single()
        sessions.updateSet(set.id) { SetValues(weightKg = 100.0, reps = 8) }
        sessions.confirmSet(set.id)
        sessions.pauseRest()
        sessions.shiftRest(15)

        database.close()
        connect()

        val paused = checkNotNull(session().rest)
        assertTrue(paused.isPaused)
        assertEquals(195, paused.totalSeconds)
        assertEquals(195, paused.leftSeconds)
        sessions.resumeRest()
        assertFalse(checkNotNull(session().rest).isPaused)
        sessions.endRest()
        assertNull(session().rest)
    }

    @Test
    fun przerwa_zakonczona_dawno_temu_znika() = runBlocking {
        sessions.startEmpty()
        sessions.addExercises(listOf(1))
        val set = session().exercises.single().sets.single()
        sessions.updateSet(set.id) { SetValues(weightKg = 100.0, reps = 8) }
        sessions.confirmSet(set.id)
        sessions.endExpiredRest()
        assertNotNull(session().rest)

        database.openHelper.writableDatabase.execSQL(
            "UPDATE active_session SET rest_ends_at = ${System.currentTimeMillis() - 121_000}",
        )
        sessions.endExpiredRest()
        assertNull(session().rest)
    }

    @Test
    fun czas_przerwy_zostaje_domyslny_dla_cwiczenia() = runBlocking {
        sessions.startEmpty()
        sessions.addExercises(listOf(1))
        assertEquals(180, session().exercises.single().restSeconds)
        sessions.setRestSeconds(session().exercises.single().id, 120)
        sessions.setRestSeconds(session().exercises.single().id, 75)
        sessions.addExercises(listOf(1, 2))
        assertEquals(listOf(75, 75, 180), session().exercises.map { it.restSeconds })
    }

    @Test
    fun stoper_wstrzymuje_sie_i_przyjmuje_korekte() = runBlocking {
        sessions.startEmpty()
        sessions.setDuration(3520)
        assertEquals(3520L, session().durationSeconds)
        assertNotNull(session().runningSince)

        sessions.setRunning(false)
        assertNull(session().runningSince)
        assertTrue(session().durationSeconds in 3520L..3525L)
        sessions.setDuration(60)
        assertNull(session().runningSince)
        sessions.setRunning(true)
        assertEquals(60L, session().durationSeconds)
        assertNotNull(session().runningSince)
    }

    /** Zapisany trening z podanymi seriami. */
    private suspend fun save(vararg exercises: Pair<Long, List<SetValues>>) {
        sessions.startEmpty()
        sessions.addExercises(exercises.map { it.first })
        exercises.forEachIndexed { index, (_, sets) ->
            val exerciseId = session().exercises[index].id
            repeat(sets.size - 1) { sessions.addSet(exerciseId) }
            session().exercises[index].sets.zip(sets).forEach { (set, values) ->
                sessions.updateSet(set.id) { values }
                assertNull(sessions.confirmSet(set.id))
            }
        }
        assertTrue(sessions.save("Trening", 60))
    }

    @Test
    fun pustego_treningu_nie_da_sie_zapisac() = runBlocking {
        sessions.startEmpty()
        sessions.addExercises(listOf(1))

        assertFalse(sessions.save("Pusty", 10))

        assertEquals(1, session().exercises.size)
        sessions.discard()
        assertNull(sessions.observeSession().first())
        listOf("workout", "workout_exercise", "workout_set").forEach {
            assertEquals(it, 0, count("SELECT COUNT(*) FROM $it"))
        }
    }

    @Test
    fun cwiczenie_w_sesji_ma_partie_glowne_i_rysunek() = runBlocking {
        val arnoldki = count("SELECT id FROM exercise WHERE name_pl = 'Arnoldki'").toLong()
        val bieganie = count("SELECT id FROM exercise WHERE name_pl = 'Bieganie'").toLong()
        sessions.startEmpty()
        sessions.addExercises(listOf(arnoldki, bieganie, arnoldki))

        val (first, cardio, repeated) = session().exercises
        assertEquals(listOf("Barki"), first.groupNames)
        assertEquals(first.groupNames, repeated.groupNames)
        assertTrue(first.imagePath != null)
        assertTrue(cardio.isCardio && cardio.groupNames.isEmpty())
    }

    @Test
    fun seria_bez_wartosci_wskazuje_brakujace_pole() = runBlocking {
        sessions.startEmpty()
        sessions.addExercises(listOf(1))
        val setId = session().exercises.single().sets.single().id

        assertEquals(SetField.WEIGHT, sessions.confirmSet(setId))
        sessions.updateSet(setId) { it.copy(weightKg = 60.0) }
        assertEquals(SetField.REPS, sessions.confirmSet(setId))
        assertFalse(session().exercises.single().isCompleted)
    }

    @Test
    fun zatwierdzona_seria_jest_zablokowana_do_cofniecia() = runBlocking {
        sessions.startEmpty()
        sessions.addExercises(listOf(1))
        val setId = session().exercises.single().sets.single().id
        sessions.updateSet(setId) { SetValues(weightKg = 60.0, reps = 5) }
        sessions.confirmSet(setId)

        sessions.updateSet(setId) { it.copy(reps = 50) }
        assertEquals(5, session().exercises.single().sets.single().values.reps)

        sessions.reopenSet(setId)
        sessions.updateSet(setId) { it.copy(reps = 6) }
        assertEquals(6, session().exercises.single().sets.single().values.reps)
    }

    @Test
    fun usuniecie_serii_zachowuje_kolejnosc_pozostalych() = runBlocking {
        sessions.startEmpty()
        sessions.addExercises(listOf(1))
        val exerciseId = session().exercises.single().id
        repeat(2) { sessions.addSet(exerciseId) }
        val (first, second, third) = session().exercises.single().sets
        sessions.updateSet(second.id) { SetValues(weightKg = 60.0, reps = 5) }
        sessions.confirmSet(second.id)

        sessions.deleteSet(second.id)
        assertEquals(listOf(first.id, third.id), session().exercises.single().sets.map { it.id })
        assertEquals(1, count("SELECT position FROM workout_set WHERE id = ${third.id}"))

        sessions.deleteSet(first.id)
        sessions.deleteSet(third.id)
        assertTrue(session().exercises.single().sets.isEmpty())
    }

    @Test
    fun usuniecie_cwiczenia_zostawia_pozostale_po_kolei() = runBlocking {
        sessions.startEmpty()
        sessions.addExercises(listOf(1, 2, 3))
        val (first, second, third) = session().exercises

        sessions.deleteExercise(second.id)
        assertEquals(listOf(first.id, third.id), session().exercises.map { it.id })
        assertEquals(1, count("SELECT position FROM workout_exercise WHERE id = ${third.id}"))
        assertEquals(0, count("SELECT COUNT(*) FROM workout_set WHERE workout_exercise_id = ${second.id}"))
    }

    @Test
    fun zamiana_zostaje_na_miejscu_i_pyta_o_zatwierdzone_serie() = runBlocking {
        sessions.startEmpty()
        sessions.addExercises(listOf(1, 2))
        val exercise = session().exercises.first()
        sessions.addSet(exercise.id)
        val setId = exercise.sets.single().id
        sessions.updateSet(setId) { SetValues(weightKg = 60.0, reps = 5) }
        sessions.confirmSet(setId)

        assertFalse(sessions.replaceExercise(exercise.id, 3))
        assertEquals(1L, session().exercises.first().exerciseId)
        assertEquals(1, session().doneSetCount)
        assertNotNull(session().rest)

        assertTrue(sessions.replaceExercise(exercise.id, 3, dropDoneSets = true))
        assertNull(session().rest)
        assertEquals(listOf(3L, 2L), session().exercises.map { it.exerciseId })
        val sets = session().exercises.first().sets
        assertEquals(2, sets.size)
        assertTrue(sets.all { !it.isDone && it.values == SetValues() })
    }

    @Test
    fun da_sie_zapisac_kazdy_uzywany_tryb() = runBlocking {
        val values = mapOf(
            LogType.WEIGHT_REPS to SetValues(weightKg = 32.5, reps = 10, rir = 2),
            LogType.REPS to SetValues(reps = 20),
            LogType.TIME to SetValues(durationSeconds = 90),
            LogType.DISTANCE_WEIGHT to SetValues(distanceM = 50, weightKg = 40.0),
            LogType.LOAD_REPS to SetValues(assistKg = 20.0, reps = 6),
            LogType.DISTANCE_TIME to SetValues(distanceM = 5200, durationSeconds = 1800),
        )
        sessions.startEmpty()
        sessions.addExercises(
            values.keys.map { count("SELECT MIN(id) FROM exercise WHERE log_type_id = ${it.id}").toLong() },
        )
        session().exercises.forEach { exercise ->
            val set = exercise.sets.single()
            sessions.updateSet(set.id) { values.getValue(exercise.logType) }
            assertNull(exercise.logType.name, sessions.confirmSet(set.id))
            val saved = session().exercises.first { it.id == exercise.id }.sets.single()
            assertEquals(values.getValue(exercise.logType), saved.values)
        }
        assertTrue(sessions.save("Wszystko", 60))
        assertEquals(6, count("SELECT COUNT(*) FROM workout_set WHERE is_done = 1"))
    }

    @Test
    fun zamkniecie_bazy_w_trakcie_nie_gubi_wartosci() = runBlocking {
        sessions.startEmpty()
        sessions.addExercises(listOf(1))
        val before = session()
        sessions.updateSet(before.exercises.single().sets.single().id) { it.copy(weightKg = 82.5) }
        database.close()

        connect()

        assertEquals(before.workoutId, session().workoutId)
        assertEquals(before.runningSince, session().runningSince)
        assertEquals(82.5, session().exercises.single().sets.single().values.weightKg)
    }

    @Test
    fun przerwa_i_masa_ciala_pochodza_z_danych_uzytkownika() = runBlocking {
        execute("INSERT INTO exercise_preference (user_id, exercise_id, rest_seconds) VALUES (1, 2, 90)")
        execute("INSERT INTO measurement (owner_user_id, measured_at, weight_kg) VALUES (1, 1000, 80)")
        // Nowszy pomiar bez wagi nie może jej wyzerować, a przyszły się nie liczy.
        execute("INSERT INTO measurement (owner_user_id, measured_at, waist_cm) VALUES (1, 2000, 90)")
        execute("INSERT INTO measurement (owner_user_id, measured_at, weight_kg) VALUES (1, 9999999999999, 120)")
        sessions.startEmpty()
        sessions.addExercises(listOf(1, 2))

        assertEquals(180, count("SELECT rest_seconds FROM workout_exercise WHERE exercise_id = 1"))
        assertEquals(90, count("SELECT rest_seconds FROM workout_exercise WHERE exercise_id = 2"))
        assertEquals(80.0, session().bodyWeightKg)
    }

    @Test
    fun ostatnio_uzywane_maja_tylko_zatwierdzone_cwiczenia() = runBlocking {
        sessions.startEmpty()
        sessions.addExercises(listOf(5, 3, 7))
        listOf(0, 1).forEach { index ->
            val set = session().exercises[index].sets.single()
            sessions.updateSet(set.id) { SetValues(weightKg = 10.0, reps = 5, durationSeconds = 5, distanceM = 5) }
            assertNull(sessions.confirmSet(set.id))
        }
        assertEquals(listOf(5L, 3L), ExerciseRepository(database, users, ExercisePhotos(context, TEST_FILE)).observeRecentIds(5).first())
    }

    @Test
    fun rekord_pada_dopiero_po_przebiciu_zapisanego_wyniku() = runBlocking {
        save(1L to listOf(SetValues(weightKg = 100.0, reps = 5)))
        // Pierwsze wykonanie jest tylko punktem odniesienia.
        save(2L to listOf(SetValues(weightKg = 50.0, reps = 5)))
        sessions.startEmpty()
        sessions.addExercises(listOf(1, 3))
        val set = session().exercises[0].sets.single()

        sessions.updateSet(set.id) { SetValues(weightKg = 102.5, reps = 3) }
        assertEquals(emptyList<Any>(), session().records)
        assertNull(sessions.confirmSet(set.id))
        val record = session().records.single()
        assertEquals(listOf(RecordType.WEIGHT, 102.5, 100.0, set.id), listOf(record.type, record.value, record.previous, record.setId))

        sessions.reopenSet(set.id)
        sessions.updateSet(set.id) { SetValues(weightKg = 100.0, reps = 5) }
        assertNull(sessions.confirmSet(set.id))
        assertEquals(emptyList<Any>(), session().records)
    }

    private suspend fun confirmFirst(exercise: Int, values: SetValues = SetValues(weightKg = 60.0, reps = 6)) {
        val set = session().exercises[exercise].sets.first { !it.isDone }
        sessions.updateSet(set.id) { values }
        assertNull(sessions.confirmSet(set.id))
    }

    @Test
    fun pominiecie_zostawia_zatwierdzone_serie_i_mozna_je_cofnac() = runBlocking {
        sessions.startPlan(createPlan())
        val (first, second, third) = session().exercises
        confirmFirst(0)
        sessions.setSkipped(first.id, isSkipped = true)
        assertEquals(listOf(true, false, false), session().exercises.map { it.isSkipped })
        assertEquals(1, session().doneSetCount)
        // Przerwa po serii trwa dalej, bo zostały następne ćwiczenia.
        assertNotNull(session().rest)
        sessions.setSkipped(first.id, isSkipped = false)
        assertFalse(session().exercises[0].isSkipped)

        sessions.setSkipped(first.id, isSkipped = true)
        sessions.setSkipped(second.id, isSkipped = true)
        sessions.setSkipped(third.id, isSkipped = true)
        assertNull(session().rest)

        assertTrue(sessions.save("Push A", 60))
        assertEquals(1, count("SELECT COUNT(*) FROM workout_exercise"))
        assertEquals(1, count("SELECT COUNT(*) FROM workout_set WHERE is_done = 1 AND weight_kg = 60"))
    }

    @Test
    fun po_ostatniej_serii_poza_pominietymi_nie_ma_przerwy() = runBlocking {
        sessions.startPlan(createPlan())
        sessions.setSkipped(session().exercises[0].id, isSkipped = true)
        sessions.setSkipped(session().exercises[1].id, isSkipped = true)
        val last = session().exercises[2]
        last.sets.forEach { set ->
            sessions.updateSet(set.id) { SetValues(weightKg = 10.0, reps = 5, durationSeconds = 30, distanceM = 100) }
            assertNull(sessions.confirmSet(set.id))
        }
        assertNull(session().rest)
    }

    @Test
    fun kolejnosc_i_notatki_zapisuja_sie_w_treningu() = runBlocking {
        sessions.startEmpty()
        sessions.addExercises(listOf(1, 2, 3))
        val (first, second, third) = session().exercises.map { it.id }
        sessions.reorderExercises(listOf(third, first))
        assertEquals(listOf(third, first, second), session().exercises.map { it.id })

        sessions.setExerciseNote(first, "  Wąski chwyt ")
        sessions.setNote(" Dobra energia ")
        assertEquals("Wąski chwyt", session().exercises[1].note)
        assertEquals("Dobra energia", session().note)
        sessions.setExerciseNote(first, " ")
        sessions.setNote("")
        assertNull(session().exercises[1].note)
        assertNull(session().note)
    }

    @Test
    fun do_planu_trafiaja_tylko_wykonane_zamiany_i_dodane_cwiczenia() = runBlocking {
        save(1L to listOf(SetValues(weightKg = 100.0, reps = 5)))
        val planId = createPlan()
        val before = plans.getPlan(planId)!!
        sessions.startPlan(planId)
        assertNull(sessions.observeChangedPlanName().first())
        val (first, second, third) = session().exercises

        // Zamienione i wykonane, zamienione bez żadnej serii, dodane i wykonane, dodane bez serii.
        sessions.replaceExercise(first.id, 5)
        sessions.setSkipped(second.id, isSkipped = true)
        sessions.replaceExercise(third.id, 6)
        sessions.addExercises(listOf(7, 4))
        assertNull(sessions.observeChangedPlanName().first())
        confirmFirst(0)
        assertEquals("Push A", sessions.observeChangedPlanName().first())
        sessions.setRestSeconds(first.id, 45)
        sessions.setExerciseNote(first.id, "Tylko dzisiaj")
        sessions.addSet(session().exercises[3].id)
        confirmFirst(3)
        confirmFirst(3)
        assertTrue(sessions.save("Push A", 60, updatesPlan = true))

        val after = plans.getPlan(planId)!!
        assertEquals(before.exercises.map { it.id }, after.exercises.take(3).map { it.id })
        assertEquals(listOf(5L, before.exercises[1].exerciseId, before.exercises[2].exerciseId, 7L), after.exercises.map { it.exerciseId })
        // Miejsce w planie zachowuje cele i przerwę, a notatka dotyczyła dawnego ćwiczenia.
        assertEquals(before.exercises[0].sets, after.exercises[0].sets)
        assertEquals(before.exercises[0].restSeconds, after.exercises[0].restSeconds)
        assertNull(after.exercises[0].note)
        assertEquals(2, after.exercises[3].sets.size)
        assertEquals(before.exercises.drop(1), after.exercises.subList(1, 3))
        // Wcześniejszy trening zostaje, jaki był.
        assertEquals(1, count("SELECT COUNT(*) FROM workout_exercise WHERE exercise_id = 1"))
    }

    @Test
    fun po_zamianie_zostaje_tylko_przerwa_ustawiona_w_planie() = runBlocking {
        sessions.startEmpty()
        sessions.addExercises(listOf(2, 5))
        sessions.setRestSeconds(session().exercises[0].id, 240)
        sessions.setRestSeconds(session().exercises[1].id, 60)

        sessions.startPlan(createPlan(), replaceActive = true)
        val (first, second) = session().exercises
        assertEquals(listOf(120, 240), listOf(first.restSeconds, second.restSeconds))
        sessions.replaceExercise(first.id, 5)
        sessions.replaceExercise(second.id, 5)
        assertEquals(listOf(120, 60), session().exercises.take(2).map { it.restSeconds })
    }

    @Test
    fun zamiana_na_inny_tryb_czysci_cele_w_planie() = runBlocking {
        val planId = createPlan()
        sessions.startPlan(planId)
        sessions.replaceExercise(session().exercises[0].id, PLANK_ID)
        confirmFirst(0, SetValues(durationSeconds = 60))
        assertTrue(sessions.save("Push A", 60, updatesPlan = true))
        val changed = plans.getPlan(planId)!!.exercises[0]
        assertEquals(PLANK_ID, changed.exerciseId)
        assertEquals(listOf(PlanSet(), PlanSet()), changed.sets.map { it.copy(id = 0) })
    }

    @Test
    fun bez_zgody_albo_bez_planu_nic_sie_w_nim_nie_zmienia() = runBlocking {
        val planId = createPlan()
        val before = plans.getPlan(planId)
        sessions.startPlan(planId)
        sessions.replaceExercise(session().exercises[0].id, 5)
        confirmFirst(0)
        assertTrue(sessions.save("Push A", 60))
        assertEquals(before, plans.getPlan(planId))

        sessions.startPlan(planId)
        sessions.replaceExercise(session().exercises[0].id, 5)
        confirmFirst(0)
        plans.deletePlan(planId)
        assertNull(sessions.observeChangedPlanName().first())
        assertTrue(sessions.save("Push A", 60, updatesPlan = true))
        assertEquals(0, count("SELECT COUNT(*) FROM plan_exercise"))
    }

    @Test
    fun cwiczenie_usuniete_z_planu_w_trakcie_nie_wraca_jako_dodane() = runBlocking {
        val planId = createPlan()
        sessions.startPlan(planId)
        confirmFirst(0)
        val plan = plans.getPlan(planId)!!
        plans.savePlan(plan.copy(exercises = plan.exercises.drop(1)))
        assertNull(sessions.observeChangedPlanName().first())
        assertTrue(sessions.save("Push A", 60, updatesPlan = true))
        assertEquals(2, plans.getPlan(planId)!!.exercises.size)
    }

    private suspend fun session(): ActiveSession = sessions.observeSession().first().also { assertNotNull(it) }!!

    private fun execute(sql: String) = database.openHelper.writableDatabase.execSQL(sql)

    private fun count(sql: String): Int = database.openHelper.writableDatabase.query(sql).use {
        it.moveToFirst()
        it.getInt(0)
    }

    private companion object {
        const val TEST_FILE = "session-test.db"

        /** Deska przodem: tryb z samym czasem. */
        const val PLANK_ID = 64L
    }
}
