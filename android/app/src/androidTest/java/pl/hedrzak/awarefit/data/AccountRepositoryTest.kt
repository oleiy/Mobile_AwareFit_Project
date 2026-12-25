package pl.hedrzak.awarefit.data

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.time.LocalDate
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
import pl.hedrzak.awarefit.data.repository.GuestDataRepository
import pl.hedrzak.awarefit.data.repository.PlanRepository
import pl.hedrzak.awarefit.data.repository.SessionRepository
import pl.hedrzak.awarefit.data.repository.SystemSaveResult
import pl.hedrzak.awarefit.data.repository.UserRepository
import pl.hedrzak.awarefit.data.repository.WorkoutRepository
import pl.hedrzak.awarefit.domain.model.Gender
import pl.hedrzak.awarefit.domain.model.GuestData
import pl.hedrzak.awarefit.domain.model.Plan
import pl.hedrzak.awarefit.domain.model.SetValues
import pl.hedrzak.awarefit.domain.validation.EmailError
import pl.hedrzak.awarefit.domain.validation.UsernameError

private const val TEST_FILE = "test-konta.db"
private const val PASSWORD = "Haslo-testowe1"

@RunWith(AndroidJUnit4::class)
class AccountRepositoryTest {
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private lateinit var database: AppDatabase
    private lateinit var users: UserRepository
    private lateinit var guestData: GuestDataRepository
    private lateinit var plans: PlanRepository
    private lateinit var sessions: SessionRepository
    private lateinit var workouts: WorkoutRepository

    @Before
    fun open() {
        context.deleteDatabase(TEST_FILE)
        database = AppDatabase.create(context, TEST_FILE)
        users = UserRepository(database, ProfilePhotos(context, TEST_FILE), ExercisePhotos(context, TEST_FILE))
        guestData = GuestDataRepository(database, users)
        plans = PlanRepository(database, users)
        sessions = SessionRepository(database, users)
        workouts = WorkoutRepository(database, users)
    }

    @After
    fun close() {
        database.close()
        context.deleteDatabase(TEST_FILE)
    }

    @Test
    fun pierwsze_uruchomienie_nikogo_nie_loguje_a_gosc_zostaje() = runBlocking {
        assertFalse(users.restoreLogin(isNewLaunch = true))
        assertNull(user())
        users.enterAsGuest()
        assertTrue(users.restoreLogin(isNewLaunch = true))
        assertTrue(user()!!.isGuest)
        assertEquals(1, count("SELECT COUNT(*) FROM user"))
    }

    @Test
    fun konto_zalozone_przed_wejsciem_jako_gosc_nie_zajmuje_jego_numeru() = runBlocking {
        assertNull(users.register("Ola_1", PASSWORD))
        assertEquals("Ola_1", user()!!.username)
        assertEquals(1, count("SELECT COUNT(*) FROM user WHERE id = 1 AND is_guest = 1"))
        assertEquals(2, count("SELECT COUNT(*) FROM user_settings"))
    }

    @Test
    fun logowanie_sprawdza_nazwe_i_haslo_a_baza_nie_zna_hasla() = runBlocking {
        users.register("Ola_1", PASSWORD)
        users.enterAsGuest()
        assertFalse(users.logIn("Ola_1", PASSWORD.lowercase(), isRemembered = true))
        assertFalse(users.logIn("Ola_2", PASSWORD, isRemembered = true))
        assertTrue(user()!!.isGuest)
        // Wielkość liter i spacje w nazwie nie mają znaczenia, w haśle mają.
        assertTrue(users.logIn(" ola_1 ", PASSWORD, isRemembered = true))
        assertEquals("Ola_1", user()!!.username)
        assertEquals(0, count("SELECT COUNT(*) FROM user WHERE password_hash LIKE '%$PASSWORD%'"))
    }

    @Test
    fun bez_pozostan_zalogowany_konto_konczy_sie_z_uruchomieniem() = runBlocking {
        users.register("Ola_1", PASSWORD)
        assertTrue(users.restoreLogin(isNewLaunch = true))

        users.logIn("Ola_1", PASSWORD, isRemembered = false)
        // Zamknięcie w tle przez system to nie nowe uruchomienie.
        assertTrue(users.restoreLogin(isNewLaunch = false))
        assertFalse(users.restoreLogin(isNewLaunch = true))
        assertNull(user())
    }

    @Test
    fun po_wylogowaniu_nikt_nie_jest_zalogowany_a_konto_zostaje() = runBlocking {
        users.register("Ola_1", PASSWORD)
        users.logOut()
        assertNull(user())
        assertFalse(users.restoreLogin(isNewLaunch = false))
        assertFalse(users.restoreLogin(isNewLaunch = true))
        assertTrue(users.logIn("Ola_1", PASSWORD, isRemembered = true))
    }

    @Test
    fun wylogowanie_zatrzymuje_stoper_treningu() = runBlocking {
        users.register("Ola_1", PASSWORD)
        sessions.startEmpty()
        val hourAgo = System.currentTimeMillis() - 3_600_000
        database.openHelper.writableDatabase.execSQL("UPDATE active_session SET running_since = $hourAgo")
        users.logOut()
        assertEquals(0, count("SELECT COUNT(*) FROM active_session WHERE running_since IS NOT NULL"))
        assertTrue(count("SELECT duration_seconds FROM workout") in 3600..3660)

        users.logIn("Ola_1", PASSWORD, isRemembered = true)
        assertNull(sessions.observeSession().first()!!.runningSince)
    }

    @Test
    fun nazwa_i_email_sa_jedyne() = runBlocking {
        users.register("Ola_1", PASSWORD)
        assertEquals(UsernameError.TAKEN, users.register(" OLA_1 ", PASSWORD))
        val ola = user()!!
        val full = ola.copy(email = " ola@example.com ", firstName = " Ola ", lastName = " ", gender = Gender.FEMALE, birthDate = LocalDate.of(2001, 3, 9))
        assertTrue(users.saveProfile(full).isSaved)
        assertEquals(ola.copy(email = "ola@example.com", firstName = "Ola", gender = Gender.FEMALE, birthDate = LocalDate.of(2001, 3, 9)), user())
        // Własny e-mail i nazwa to nie powtórka.
        assertTrue(users.saveProfile(user()!!.copy(username = "OLA_1")).isSaved)

        assertNull(users.register("Jan_1", PASSWORD))
        val result = users.saveProfile(user()!!.copy(username = "ola_1", email = "OLA@example.com"))
        assertEquals(UsernameError.TAKEN to EmailError.TAKEN, result.usernameError to result.emailError)
        assertEquals("Jan_1" to null, user()!!.username to user()!!.email)
    }

    @Test
    fun przeniesienie_dopisuje_dane_i_niczego_nie_nadpisuje() = runBlocking {
        users.enterAsGuest()
        val guestSystem = createSystem("PPL")
        val guestPlan = plans.savePlan(Plan(name = "Push gościa", systemId = guestSystem))
        saveWorkout("Trening gościa")
        execute("INSERT INTO exercise_preference VALUES (1, 1, 60), (1, 2, 90)")
        execute("INSERT INTO notification (owner_user_id, type, event_key, title, created_at) VALUES (1, 't', 'a', 'A', 0), (1, 't', 'b', 'B', 0)")
        execute("INSERT INTO measurement (owner_user_id, measured_at, weight_kg) VALUES (1, 0, 80)")
        insertOwnExercise(ownerId = 1)
        sessions.startEmpty()
        val running = sessions.observeSession().first()!!.workoutId

        users.register("Ola_1", PASSWORD)
        val accountId = user()!!.id
        createSystem("ppl")
        plans.savePlan(Plan(name = "Push konta"))
        execute("INSERT INTO exercise_preference VALUES ($accountId, 1, 120)")
        execute("INSERT INTO notification (owner_user_id, type, event_key, title, created_at) VALUES ($accountId, 't', 'a', 'Konto', 0)")

        // Trening gościa: zapisany i trwający.
        assertEquals(GuestData(2, 1, 1, 1, 1), guestData.getGuestData())
        assertTrue(guestData.moveToAccount())

        assertTrue(guestData.getGuestData().isEmpty)
        val overview = plans.observeOverview().first()
        // Powtórzona nazwa dostaje numer; kolejność według daty utworzenia, a system gościa jest starszy.
        assertEquals(listOf("PPL (2)", "ppl"), overview.systems.map { it.name })
        assertEquals(guestPlan, overview.systems.first().plans.single().id)
        assertEquals(listOf("Push konta", "Push gościa"), texts("SELECT name FROM plan WHERE owner_user_id = $accountId ORDER BY position"))
        assertEquals("Trening gościa", workouts.observeHistory().first().single().title)
        assertEquals(running, sessions.observeSession().first()!!.workoutId)
        assertEquals(listOf("120", "90"), texts("SELECT rest_seconds FROM exercise_preference ORDER BY exercise_id"))
        assertEquals(listOf("Konto", "B"), texts("SELECT title FROM notification ORDER BY event_key"))
        assertEquals(1, count("SELECT COUNT(*) FROM exercise WHERE owner_user_id = $accountId"))

        users.enterAsGuest()
        assertNull(sessions.observeSession().first())
        assertEquals(0, count("SELECT COUNT(*) FROM exercise_preference WHERE user_id = 1"))
        assertNull(plans.observeOverview().first().selectedSystem)
    }

    @Test
    fun puste_konto_przejmuje_wybrany_system_goscia() = runBlocking {
        users.enterAsGuest()
        val first = createSystem("A")
        createSystem("B")
        plans.selectSystem(first)
        users.register("Ola_1", PASSWORD)
        assertTrue(guestData.moveToAccount())
        assertEquals("A", plans.observeOverview().first().selectedSystem?.name)
    }

    @Test
    fun dwa_trwajace_treningi_wstrzymuja_cale_przeniesienie() = runBlocking {
        users.enterAsGuest()
        createSystem("PPL")
        sessions.startEmpty()
        val guestWorkout = sessions.observeSession().first()!!.workoutId
        users.register("Ola_1", PASSWORD)
        sessions.startEmpty()
        val accountWorkout = sessions.observeSession().first()!!.workoutId

        assertFalse(guestData.moveToAccount())
        assertEquals(GuestData(workoutCount = 1, systemCount = 1), guestData.getGuestData())
        assertEquals(accountWorkout, sessions.observeSession().first()!!.workoutId)
        users.enterAsGuest()
        assertEquals(guestWorkout, sessions.observeSession().first()!!.workoutId)

        // Po zakończeniu jednego z nich przeniesienie się udaje.
        sessions.discard()
        users.logIn("Ola_1", PASSWORD, isRemembered = true)
        assertTrue(guestData.moveToAccount())
        assertEquals(accountWorkout, sessions.observeSession().first()!!.workoutId)
    }

    @Test
    fun gosc_nie_przenosi_danych_sam_do_siebie() = runBlocking {
        users.enterAsGuest()
        createSystem("PPL")
        assertFalse(guestData.moveToAccount())
        assertEquals(1, guestData.getGuestData().systemCount)
    }

    @Test
    fun konta_nie_widza_nawzajem_swoich_danych() = runBlocking {
        users.register("Ola_1", PASSWORD)
        val system = createSystem("PPL")
        val plan = plans.savePlan(Plan(name = "Push", systemId = system))
        saveWorkout("Trening Oli")
        val workout = workouts.observeHistory().first().single().id
        sessions.startEmpty()

        users.register("Jan_1", PASSWORD)
        assertTrue(plans.observeOverview().first().systems.isEmpty())
        assertNull(plans.getPlan(plan))
        assertTrue(workouts.observeHistory().first().isEmpty())
        assertNull(sessions.observeSession().first())
        // Ta sama nazwa systemu jest wolna, a cudzych danych nie da się usunąć po numerze.
        createSystem("PPL")
        plans.deletePlan(plan)
        plans.deleteSystem(system)
        workouts.deleteWorkout(workout)

        users.logIn("Ola_1", PASSWORD, isRemembered = true)
        assertEquals("Push", plans.getPlan(plan)?.name)
        assertEquals("Trening Oli", workouts.observeHistory().first().single().title)
        assertNotNull(sessions.observeSession().first())
    }

    @Test
    fun usuniecie_konta_wymaga_hasla_i_zostawia_pozostale() = runBlocking {
        users.enterAsGuest()
        createSystem("Gościa")
        // Gościa nie da się usunąć.
        assertFalse(users.deleteAccount(PASSWORD))
        users.register("Jan_1", PASSWORD)
        createSystem("Jana")
        users.register("Ola_1", PASSWORD)
        createSystem("Oli")
        saveWorkout("Trening Oli")
        insertOwnExercise(ownerId = user()!!.id)
        sessions.startEmpty()

        assertFalse(users.deleteAccount("inne"))
        assertEquals("Ola_1", user()!!.username)
        assertTrue(users.deleteAccount(PASSWORD))

        assertNull(user())
        assertNull(sessions.observeSession().first())
        assertFalse(users.restoreLogin(isNewLaunch = false))
        assertEquals(listOf("Gościa", "Jana"), texts("SELECT name FROM training_system ORDER BY name"))
        listOf("workout", "workout_exercise", "workout_set", "active_session").forEach {
            assertEquals(it, 0, count("SELECT COUNT(*) FROM $it"))
        }
        assertEquals(0, count("SELECT COUNT(*) FROM exercise WHERE owner_user_id IS NOT NULL"))
        // Zwolniona nazwa może wrócić, ale do nowego, pustego konta.
        assertNull(users.register("Ola_1", PASSWORD))
        assertTrue(plans.observeOverview().first().systems.isEmpty())
    }

    private suspend fun user() = users.observeCurrentUser().first()

    private suspend fun createSystem(name: String): Long = (plans.saveSystem(0, name, "") as SystemSaveResult.Saved).id

    private suspend fun saveWorkout(title: String) {
        sessions.startEmpty()
        sessions.addExercises(listOf(1))
        val set = sessions.observeSession().first()!!.exercises.single().sets.single()
        sessions.updateSet(set.id) { SetValues(weightKg = 50.0, reps = 8) }
        assertNull(sessions.confirmSet(set.id))
        assertTrue(sessions.save(title, 60))
    }

    private fun insertOwnExercise(ownerId: Long) = execute(
        "INSERT INTO exercise (id, name_pl, equipment_id, movement_pattern_id, log_type_id, owner_user_id) " +
            "VALUES (1000000, 'Moje', 1, 1, 1, $ownerId)",
    )

    private fun execute(sql: String) = database.openHelper.writableDatabase.execSQL(sql)

    private fun count(sql: String): Int = texts(sql).single().toInt()

    private fun texts(sql: String): List<String> = database.openHelper.writableDatabase.query(sql).use {
        buildList { while (it.moveToNext()) add(it.getString(0)) }
    }
}
